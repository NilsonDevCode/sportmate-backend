package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import com.sportmate.backend.auth.application.dto.AuthTokenResponseDto;
import com.sportmate.backend.auth.application.dto.LoginRequestDto;
import com.sportmate.backend.auth.application.dto.MunicipalChallengeDto;
import com.sportmate.backend.auth.application.dto.MunicipalEnrollmentDto;
import com.sportmate.backend.auth.application.dto.MunicipalPasswordRequestDto;
import com.sportmate.backend.auth.application.dto.MunicipalTotpRequestDto;
import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
import com.sportmate.backend.auth.domain.model.CredentialAttemptState;
import com.sportmate.backend.auth.domain.model.MunicipalChallengeContext;
import com.sportmate.backend.auth.infrastructure.persistence.repository.MunicipalAuthRepository;
import com.sportmate.backend.auth.infrastructure.security.service.MunicipalMfaCipher;
import com.sportmate.backend.auth.infrastructure.security.service.TotpEnrollmentService;
import com.sportmate.backend.auth.infrastructure.security.service.TotpService;
import com.sportmate.backend.user.application.constant.UserAccountConstant;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.util.Arrays;
import java.util.OptionalLong;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Coordinates municipal login, mandatory password replacement and second-factor verification. */
@Service
public class MunicipalAuthService {

    private static final byte CLEAR_BYTE = 0;
    private final AuthCredentialService credentials;
    private final AuthSessionService sessions;
    private final MunicipalChallengeService challenges;
    private final MunicipalAuthRepository repository;
    private final UserRepository users;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService attempts;
    private final TotpService totp;
    private final MunicipalMfaCipher cipher;
    private final TotpEnrollmentService enrollment;
    private final Clock clock;

    public MunicipalAuthService(AuthCredentialService credentials, AuthSessionService sessions,
            MunicipalChallengeService challenges, MunicipalAuthRepository repository,
            UserRepository users, PasswordPolicy passwordPolicy, PasswordEncoder passwordEncoder,
            LoginAttemptService attempts, TotpService totp, MunicipalMfaCipher cipher,
            TotpEnrollmentService enrollment, Clock clock) {
        this.credentials = credentials;
        this.sessions = sessions;
        this.challenges = challenges;
        this.repository = repository;
        this.users = users;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.attempts = attempts;
        this.totp = totp;
        this.cipher = cipher;
        this.enrollment = enrollment;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = CredentialAttemptException.class)
    public MunicipalChallengeDto login(LoginRequestDto request) {
        UUID id = credentials.authenticate(request);
        UserEntity user = users.findLockedById(id).orElseThrow(this::invalidState);
        if (user.getRole() != UserRoleEnum.MUNICIPAL_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, MunicipalAuthConstant.MUNICIPAL_ONLY);
        }
        if (user.getMunicipalAccessState() != MunicipalAccessStateEnum.READY) {
            repository.reset(id);
        }
        return challenges.issue(user);
    }

    @Transactional
    public MunicipalChallengeDto changeInitialPassword(MunicipalPasswordRequestDto request) {
        UserEntity user = challenges.lock(request.challengeToken()).user();
        requireState(user, MunicipalAccessStateEnum.PASSWORD_CHANGE_REQUIRED);
        validateReplacement(user, request);
        user.completeMunicipalPasswordChange(passwordEncoder.encode(request.newPassword()), clock.instant());
        sessions.logoutAll(user.getId());
        repository.reset(user.getId());
        return challenges.issue(user);
    }

    @Transactional
    public MunicipalEnrollmentDto enroll(String challengeToken) {
        MunicipalChallengeContext context = challenges.lock(challengeToken);
        requireState(context.user(), MunicipalAccessStateEnum.MFA_ENROLLMENT_REQUIRED);
        byte[] secret = enrollmentSecret(context);
        try {
            return new MunicipalEnrollmentDto(enrollment.createUri(context.user().getEmail(), secret));
        } finally {
            Arrays.fill(secret, CLEAR_BYTE);
        }
    }

    @Transactional(noRollbackFor = CredentialAttemptException.class)
    public AuthTokenResponseDto verify(MunicipalTotpRequestDto request) {
        MunicipalChallengeContext context = challenges.lock(request.challengeToken());
        requireVerifiable(context);
        CredentialAttemptState attempt = attempts.beginAccountAttempt(
                MunicipalAuthConstant.MFA_ATTEMPT_PREFIX + context.user().getId());
        long step = verifyCode(context, request.code(), attempt);
        completeVerification(context.user(), step);
        attempts.clearAccountAttempts(attempt);
        return sessions.startVerifiedMunicipalSession(context.user());
    }

    private void validateReplacement(UserEntity user, MunicipalPasswordRequestDto request) {
        passwordPolicy.validateNewPassword(request.newPassword(), request.newPasswordConfirmation());
        if (passwordEncoder.matches(request.newPassword(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    UserAccountConstant.PASSWORD_UNCHANGED_MESSAGE);
        }
    }

    private byte[] enrollmentSecret(MunicipalChallengeContext context) {
        UUID id = context.user().getId();
        byte[] encrypted = context.authentication().encryptedSecret();
        if (encrypted != null) {
            return cipher.decrypt(id, encrypted);
        }
        byte[] secret = totp.generateSecret();
        repository.saveSecret(id, cipher.encrypt(id, secret));
        return secret;
    }

    private void requireVerifiable(MunicipalChallengeContext context) {
        MunicipalAccessStateEnum state = context.user().getMunicipalAccessState();
        if ((state != MunicipalAccessStateEnum.MFA_ENROLLMENT_REQUIRED && state != MunicipalAccessStateEnum.READY)
                || context.authentication().encryptedSecret() == null) {
            throw invalidState();
        }
    }

    private long verifyCode(MunicipalChallengeContext context, String code, CredentialAttemptState attempt) {
        byte[] secret = cipher.decrypt(context.user().getId(), context.authentication().encryptedSecret());
        try {
            OptionalLong step = totp.verify(secret, code, clock.instant(), context.authentication().lastUsedStep());
            if (step.isEmpty()) {
                throw attempts.recordAccountFailure(attempt, HttpStatus.UNAUTHORIZED,
                        MunicipalAuthConstant.INVALID_CODE);
            }
            return step.getAsLong();
        } finally {
            Arrays.fill(secret, CLEAR_BYTE);
        }
    }

    private void completeVerification(UserEntity user, long step) {
        if (user.getMunicipalAccessState() == MunicipalAccessStateEnum.MFA_ENROLLMENT_REQUIRED) {
            user.completeMunicipalMfaEnrollment(clock.instant());
        }
        repository.consume(user.getId(), step);
    }

    private void requireState(UserEntity user, MunicipalAccessStateEnum expected) {
        if (user.getMunicipalAccessState() != expected) {
            throw invalidState();
        }
    }

    private ResponseStatusException invalidState() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, MunicipalAuthConstant.INVALID_STATE);
    }
}

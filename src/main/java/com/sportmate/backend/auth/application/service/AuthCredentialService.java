package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import com.sportmate.backend.auth.application.dto.LoginRequestDto;
import com.sportmate.backend.auth.application.dto.RegisterRequestDto;
import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
import com.sportmate.backend.auth.domain.model.CredentialAttemptState;
import com.sportmate.backend.geography.application.service.ResidenceValidationService;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AccountStatusException;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Handles citizen registration and credential authentication. */
@Service
public class AuthCredentialService {

    private final UserRepository userRepository;
    private final ResidenceValidationService residenceValidationService;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final Clock clock;
    private final LoginAttemptService loginAttemptService;

    public AuthCredentialService(
            UserRepository userRepository,
            ResidenceValidationService residenceValidationService,
            PasswordPolicy passwordPolicy,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            Clock clock,
            LoginAttemptService loginAttemptService
    ) {
        this.userRepository = userRepository;
        this.residenceValidationService = residenceValidationService;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.clock = clock;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional
    public UUID register(RegisterRequestDto request) {
        String email = normalizeEmail(request.email());
        validateRegistration(request, email);
        UserEntity user = createUser(request, email);
        return persistUser(user);
    }

    @Transactional(noRollbackFor = CredentialAttemptException.class)
    public UUID authenticate(LoginRequestDto request) {
        String email = normalizeEmail(request.email());
        Optional<UserEntity> lockedUser = userRepository.findLockedByEmail(email);
        CredentialAttemptState attempt = loginAttemptService.beginAccountAttempt(email);
        authenticateCredentials(email, request.password(), attempt);
        UUID userId = lockedUser.filter(UserEntity::isEnabled).map(UserEntity::getId)
                .orElseThrow(() -> recordInvalidCredentials(attempt));
        loginAttemptService.clearAccountAttempts(attempt);
        return userId;
    }

    private void validateRegistration(RegisterRequestDto request, String email) {
        passwordPolicy.validateNewPassword(
                request.password(),
                request.passwordConfirmation()
        );
        validateEmailAvailability(email);
        residenceValidationService.validateResidence(
                request.municipalityId(), request.localityId(), request.postalCode()
        );
    }

    private void validateEmailAvailability(String email) {
        if (userRepository.existsByEmail(email)) {
            throw createDuplicateEmailException();
        }
    }

    private UserEntity createUser(RegisterRequestDto request, String email) {
        return new UserEntity(
                email,
                passwordEncoder.encode(request.password()),
                normalizeName(request.firstName()),
                normalizeName(request.lastName()),
                request.municipalityId(),
                request.localityId(),
                request.postalCode(),
                clock.instant()
        );
    }

    private UUID persistUser(UserEntity user) {
        try {
            return userRepository.saveAndFlush(user).getId();
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateEmailViolation(exception)) {
                throw createDuplicateEmailException();
            }
            throw exception;
        }
    }

    private boolean isDuplicateEmailViolation(Throwable exception) {
        Throwable cause = exception;
        while (cause != null) {
            if (cause instanceof ConstraintViolationException violation
                    && UserSchemaConstant.UNIQUE_EMAIL_CONSTRAINT.equals(
                            violation.getConstraintName()
                    )) {
                return true;
            }
            cause = cause.getCause();
        }
        return false;
    }

    private void authenticateCredentials(String email, String password, CredentialAttemptState attempt) {
        if (!passwordPolicy.isSupported(password)) {
            throw recordInvalidCredentials(attempt);
        }
        try {
            authenticationManager.authenticate(
                    UsernamePasswordAuthenticationToken.unauthenticated(email, password)
            );
        } catch (BadCredentialsException | AccountStatusException | UsernameNotFoundException exception) {
            throw recordInvalidCredentials(attempt);
        }
    }

    private CredentialAttemptException recordInvalidCredentials(CredentialAttemptState attempt) {
        return loginAttemptService.recordAccountFailure(attempt, HttpStatus.UNAUTHORIZED,
                AuthCredentialConstant.INVALID_CREDENTIALS_MESSAGE);
    }

    private String normalizeEmail(String email) {
        if (email == null || email.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, AuthCredentialConstant.INVALID_EMAIL_MESSAGE
            );
        }
        String normalizedEmail = email.strip().toLowerCase(Locale.ROOT);
        if (normalizedEmail.length() > UserSchemaConstant.EMAIL_LENGTH) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, AuthCredentialConstant.INVALID_EMAIL_MESSAGE
            );
        }
        return normalizedEmail;
    }

    private String normalizeName(String name) {
        if (name == null || name.isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, AuthCredentialConstant.INVALID_NAME_MESSAGE
            );
        }
        return name.strip();
    }

    private ResponseStatusException createDuplicateEmailException() {
        return new ResponseStatusException(
                HttpStatus.CONFLICT, AuthCredentialConstant.EMAIL_ALREADY_REGISTERED_MESSAGE
        );
    }
}

package com.sportmate.backend.user.application.service;

import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
import com.sportmate.backend.auth.application.service.AuthSessionService;
import com.sportmate.backend.auth.application.service.PasswordPolicy;
import com.sportmate.backend.user.application.constant.UserAccountConstant;
import com.sportmate.backend.user.application.dto.ChangePasswordRequestDto;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Changes a user's password and invalidates previous authentication sessions. */
@Service
public class UserPasswordService {

    private final UserAccountSecurityService accountSecurityService;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final AuthSessionService authSessionService;
    private final Clock clock;

    public UserPasswordService(
            UserAccountSecurityService accountSecurityService,
            PasswordPolicy passwordPolicy,
            PasswordEncoder passwordEncoder,
            AuthSessionService authSessionService,
            Clock clock
    ) {
        this.accountSecurityService = accountSecurityService;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.authSessionService = authSessionService;
        this.clock = clock;
    }

    @Transactional(noRollbackFor = CredentialAttemptException.class)
    public void changeOwnPassword(UUID userId, ChangePasswordRequestDto request) {
        UserEntity user = accountSecurityService.lockEnabledUser(userId);
        validateNewPassword(request);
        accountSecurityService.verifyCurrentPassword(user, request.currentPassword());

        String passwordHash = passwordEncoder.encode(request.newPassword());
        user.changePasswordHash(passwordHash, clock.instant());
        authSessionService.logoutAll(userId);
    }

    private void validateNewPassword(ChangePasswordRequestDto request) {
        passwordPolicy.validateNewPassword(
                request.newPassword(),
                request.newPasswordConfirmation()
        );

        if (request.newPassword().equals(request.currentPassword())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    UserAccountConstant.PASSWORD_UNCHANGED_MESSAGE
            );
        }
    }
}

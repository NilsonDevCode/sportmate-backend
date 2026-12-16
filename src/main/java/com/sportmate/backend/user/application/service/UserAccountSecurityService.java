package com.sportmate.backend.user.application.service;

import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
import com.sportmate.backend.auth.application.service.LoginAttemptService;
import com.sportmate.backend.auth.application.service.PasswordPolicy;
import com.sportmate.backend.auth.domain.model.CredentialAttemptState;
import com.sportmate.backend.user.application.constant.UserAccountConstant;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Verifies account availability and current credentials for sensitive actions. */
@Service
public class UserAccountSecurityService {

    private final UserRepository repository;
    private final PasswordPolicy passwordPolicy;
    private final PasswordEncoder passwordEncoder;
    private final LoginAttemptService loginAttemptService;

    public UserAccountSecurityService(
            UserRepository repository,
            PasswordPolicy passwordPolicy,
            PasswordEncoder passwordEncoder,
            LoginAttemptService loginAttemptService
    ) {
        this.repository = repository;
        this.passwordPolicy = passwordPolicy;
        this.passwordEncoder = passwordEncoder;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public UserEntity lockEnabledUser(UUID userId) {
        return repository.findLockedById(userId)
                .filter(UserEntity::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED,
                        UserAccountConstant.ACCOUNT_UNAVAILABLE_MESSAGE
                ));
    }

    @Transactional(propagation = Propagation.MANDATORY,
            noRollbackFor = CredentialAttemptException.class)
    public void verifyCurrentPassword(UserEntity user, String currentPassword) {
        CredentialAttemptState attempt = loginAttemptService.beginAccountAttempt(user.getEmail());
        if (!passwordPolicy.isSupported(currentPassword)
                || !passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw loginAttemptService.recordAccountFailure(attempt, HttpStatus.FORBIDDEN,
                    UserAccountConstant.INVALID_CURRENT_PASSWORD_MESSAGE);
        }
        loginAttemptService.clearAccountAttempts(attempt);
    }
}

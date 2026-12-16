package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.infrastructure.persistence.repository.MunicipalAuthRepository;
import com.sportmate.backend.auth.infrastructure.security.service.TemporaryPasswordService;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Resets municipal credentials for the future authorized local administration console.
 * This service is not exposed through the HTTP API.
 */
@Service
public class MunicipalCredentialAdministrationService {

    private static final String ACCOUNT_NOT_FOUND_MESSAGE =
            "Municipal account not found";

    private static final String ACCOUNT_NOT_ELIGIBLE_MESSAGE =
            "Credential reset requires an enabled municipal account";

    private final UserRepository users;
    private final MunicipalAuthRepository municipalAuthentication;
    private final AuthSessionService sessions;
    private final TemporaryPasswordService temporaryPasswords;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    public MunicipalCredentialAdministrationService(
            UserRepository users,
            MunicipalAuthRepository municipalAuthentication,
            AuthSessionService sessions,
            TemporaryPasswordService temporaryPasswords,
            PasswordEncoder passwordEncoder,
            Clock clock
    ) {
        this.users = users;
        this.municipalAuthentication = municipalAuthentication;
        this.sessions = sessions;
        this.temporaryPasswords = temporaryPasswords;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /** Returns the new temporary password to the local caller; never log it. */
    @Transactional
    public String resetPassword(UUID userId) {
        UserEntity user = lockMunicipalAccount(userId);
        String temporaryPassword = temporaryPasswords.generate();
        user.resetMunicipalPassword(passwordEncoder.encode(temporaryPassword), clock.instant());
        invalidateAuthentication(userId);
        return temporaryPassword;
    }

    /** Preserves the existing password and forces a new TOTP enrollment. */
    @Transactional
    public void resetMfa(UUID userId) {
        UserEntity user = lockMunicipalAccount(userId);
        user.resetMunicipalMfa(clock.instant());
        invalidateAuthentication(userId);
    }

    private UserEntity lockMunicipalAccount(UUID userId) {
        UserEntity user = users.findLockedById(userId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, ACCOUNT_NOT_FOUND_MESSAGE));
        if (!user.isEnabled() || user.getRole() != UserRoleEnum.MUNICIPAL_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, ACCOUNT_NOT_ELIGIBLE_MESSAGE);
        }
        return user;
    }

    private void invalidateAuthentication(UUID userId) {
        municipalAuthentication.reset(userId);
        sessions.logoutAll(userId);
    }
}

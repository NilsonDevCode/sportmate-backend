package com.sportmate.backend.auth.infrastructure.security.service;

import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import com.sportmate.backend.auth.infrastructure.persistence.repository.RefreshTokenRepository;
import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import java.time.Clock;
import java.util.UUID;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.server.resource.BearerTokenErrorCodes;
import org.springframework.stereotype.Component;

/** Rejects access tokens whose account or session is no longer valid. */
@Component
public class JwtSessionValidator implements OAuth2TokenValidator<Jwt> {

    private static final long NO_MATCHES = 0L;
    private static final OAuth2Error INVALID_SESSION = new OAuth2Error(
            BearerTokenErrorCodes.INVALID_TOKEN, AuthTokenConstant.INVALID_SESSION_MESSAGE, null
    );

    private final RefreshTokenRepository repository;
    private final Clock clock;

    public JwtSessionValidator(RefreshTokenRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Override
    public OAuth2TokenValidatorResult validate(Jwt token) {
        UserRoleEnum role = parseRole(token.getClaims().get(JwtSecurityConstant.ROLE_CLAIM));
        if (role == null) {
            return invalidSession();
        }
        UUID userId = parseUuid(token.getClaims().get(JwtClaimNames.SUB));
        UUID sessionId = parseUuid(token.getClaims().get(JwtSecurityConstant.SESSION_ID_CLAIM));
        if (userId == null || sessionId == null) {
            return invalidSession();
        }
        return repository.countActiveSession(userId, sessionId, role,
                MunicipalAccessStateEnum.READY, clock.instant())
                > NO_MATCHES ? OAuth2TokenValidatorResult.success() : invalidSession();
    }

    private UserRoleEnum parseRole(Object claim) {
        if (!(claim instanceof String value)) {
            return null;
        }
        try {
            return UserRoleEnum.valueOf(value);
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private UUID parseUuid(Object claim) {
        if (!(claim instanceof String value)) {
            return null;
        }
        try {
            UUID uuid = UUID.fromString(value);
            return uuid.toString().equals(value) ? uuid : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    private OAuth2TokenValidatorResult invalidSession() {
        return OAuth2TokenValidatorResult.failure(INVALID_SESSION);
    }
}

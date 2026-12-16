package com.sportmate.backend.auth.infrastructure.security.service;

import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import com.sportmate.backend.auth.infrastructure.security.properties.JwtProperties;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.stereotype.Component;

/** Issues signed access tokens using the configured RSA key. */
@Component
public class JwtTokenService {

    private static final String JWT_TYPE = "JWT";
    private final JwtEncoder encoder;
    private final JwtProperties properties;

    public JwtTokenService(JwtEncoder encoder, JwtProperties properties) {
        this.encoder = encoder;
        this.properties = properties;
    }

    public Jwt issue(
            UUID userId, UserRoleEnum role, UUID sessionId,
            Instant issuedAt, Instant sessionExpiresAt
    ) {
        Instant expiresAt = calculateExpiration(issuedAt, sessionExpiresAt);
        JwtClaimsSet claims = createClaims(userId, role, sessionId, issuedAt, expiresAt);
        JwsHeader header = JwsHeader.with(SignatureAlgorithm.RS256).type(JWT_TYPE).build();
        return encoder.encode(JwtEncoderParameters.from(header, claims));
    }

    private Instant calculateExpiration(Instant issuedAt, Instant sessionExpiresAt) {
        Instant accessExpiresAt = issuedAt.plus(properties.accessTokenDuration());
        return accessExpiresAt.isBefore(sessionExpiresAt) ? accessExpiresAt : sessionExpiresAt;
    }

    private JwtClaimsSet createClaims(
            UUID userId, UserRoleEnum role, UUID sessionId,
            Instant issuedAt, Instant expiresAt
    ) {
        return JwtClaimsSet.builder()
                .issuer(properties.issuer())
                .audience(List.of(properties.audience()))
                .subject(userId.toString())
                .id(UUID.randomUUID().toString())
                .issuedAt(issuedAt)
                .expiresAt(expiresAt)
                .claim(JwtSecurityConstant.ROLE_CLAIM, role.name())
                .claim(JwtSecurityConstant.SESSION_ID_CLAIM, sessionId.toString())
                .build();
    }
}

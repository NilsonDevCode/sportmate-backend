package com.sportmate.backend.auth.infrastructure.security.configuration;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.source.ImmutableJWKSet;
import com.sportmate.backend.auth.infrastructure.security.properties.JwtProperties;
import com.sportmate.backend.auth.infrastructure.security.properties.RefreshTokenProperties;
import com.sportmate.backend.auth.infrastructure.security.service.JwtSessionValidator;
import java.security.KeyPair;
import java.security.interfaces.RSAPrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jose.jws.SignatureAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

/** Configures JWT signing and validation. */
@Configuration
@EnableConfigurationProperties({JwtProperties.class, RefreshTokenProperties.class})
public class JwtConfiguration {

    @Bean
    public JwtEncoder jwtEncoder(KeyPair jwtKeyPair) {
        RSAKey rsaKey = new RSAKey.Builder((RSAPublicKey) jwtKeyPair.getPublic())
                .privateKey((RSAPrivateKey) jwtKeyPair.getPrivate())
                .algorithm(JWSAlgorithm.RS256)
                .build();
        return new NimbusJwtEncoder(new ImmutableJWKSet<>(new JWKSet(rsaKey)));
    }

    @Bean
    public JwtDecoder jwtDecoder(
            KeyPair jwtKeyPair, JwtProperties properties,
            JwtSessionValidator sessionValidator, Clock clock
    ) {
        NimbusJwtDecoder decoder = NimbusJwtDecoder
                .withPublicKey((RSAPublicKey) jwtKeyPair.getPublic())
                .signatureAlgorithm(SignatureAlgorithm.RS256)
                .build();
        decoder.setJwtValidator(createValidator(properties, sessionValidator, clock));
        return decoder;
    }

    private OAuth2TokenValidator<Jwt> createValidator(
            JwtProperties properties, JwtSessionValidator sessionValidator, Clock clock
    ) {
        OAuth2TokenValidator<Jwt> claimsValidator = new DelegatingOAuth2TokenValidator<>(
                JwtValidators.createDefaultWithIssuer(properties.issuer()),
                createAudienceValidator(properties),
                createExpirationValidator(clock)
        );
        return token -> {
            OAuth2TokenValidatorResult result = claimsValidator.validate(token);
            return result.hasErrors() ? result : sessionValidator.validate(token);
        };
    }

    private OAuth2TokenValidator<Jwt> createAudienceValidator(JwtProperties properties) {
        return new JwtClaimValidator<List<String>>(
                JwtClaimNames.AUD,
                audience -> audience != null && audience.contains(properties.audience())
        );
    }

    private OAuth2TokenValidator<Jwt> createExpirationValidator(Clock clock) {
        return new JwtClaimValidator<Instant>(
                JwtClaimNames.EXP,
                expiration -> expiration != null && clock.instant().isBefore(expiration)
        );
    }
}

package com.sportmate.backend.auth.infrastructure.security.properties;

import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Defines externally configured JWT properties.
 */
@Validated
@ConfigurationProperties(
        prefix = JwtSecurityConstant.JWT_PROPERTIES_PREFIX
)
public record JwtProperties(
        @NotBlank String issuer,
        @NotBlank String audience,
        @NotNull Duration accessTokenDuration
) {

    @AssertTrue
    public boolean isAccessTokenDurationValid() {
        return accessTokenDuration != null
                && !accessTokenDuration.isZero()
                && !accessTokenDuration.isNegative();
    }
}
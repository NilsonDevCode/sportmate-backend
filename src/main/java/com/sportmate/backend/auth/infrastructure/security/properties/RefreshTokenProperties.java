package com.sportmate.backend.auth.infrastructure.security.properties;

import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/**
 * Defines externally configured refresh token properties.
 */
@Validated
@ConfigurationProperties(
        prefix = JwtSecurityConstant.REFRESH_TOKEN_PROPERTIES_PREFIX
)
public record RefreshTokenProperties(
        @NotNull Duration duration
) {

    @AssertTrue
    public boolean isDurationValid() {
        return duration != null
                && !duration.isZero()
                && !duration.isNegative();
    }
}
package com.sportmate.backend.auth.infrastructure.security.properties;

import com.sportmate.backend.auth.application.constant.LoginAttemptConstant;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

/** Defines configurable account and address attempt limits. */
@Validated
@ConfigurationProperties(prefix = LoginAttemptConstant.PROPERTIES_PREFIX)
public record LoginAttemptProperties(
        @Positive int maxFailedAttempts,
        @NotNull Duration lockDuration,
        @NotNull Duration failureWindow,
        @Positive int maxIpAttempts,
        @NotNull Duration ipWindow
) {

    @AssertTrue
    public boolean isDurationConfigurationValid() {
        return isPositive(lockDuration)
                && isPositive(failureWindow)
                && isPositive(ipWindow);
    }

    private boolean isPositive(Duration duration) {
        return duration != null && !duration.isNegative() && !duration.isZero();
    }
}

package com.sportmate.backend.auth.application.constant;

import java.time.Duration;

/** Defines the municipal pre-authentication contract. */
public final class MunicipalAuthConstant {

    public static final Duration CHALLENGE_DURATION = Duration.ofMinutes(5);
    public static final int TOTP_DIGITS = 6;
    public static final int TOTP_PERIOD_SECONDS = 30;
    public static final String TOTP_PATTERN = "[0-9]{" + TOTP_DIGITS + "}";
    public static final String MFA_ATTEMPT_PREFIX = "mfa:";
    public static final String INVALID_CHALLENGE = "Invalid or expired municipal challenge";
    public static final String INVALID_STATE = "Municipal authentication step is not available";
    public static final String INVALID_CODE = "Invalid or already used authentication code";
    public static final String MUNICIPAL_ONLY = "Municipal credentials required";
    public static final String REDACTED = "[municipal authentication data redacted]";

    private MunicipalAuthConstant() {
        // no-op
    }
}

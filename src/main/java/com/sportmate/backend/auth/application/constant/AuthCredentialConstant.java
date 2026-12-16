package com.sportmate.backend.auth.application.constant;

/**
 * Defines credential validation rules and authentication messages.
 */
public final class AuthCredentialConstant {

    public static final int MIN_PASSWORD_LENGTH = 8;
    public static final int MAX_PASSWORD_BYTES = 72;

    public static final String INVALID_PASSWORD_MESSAGE =
            "Password does not meet the security requirements";

    public static final String PASSWORD_CONFIRMATION_MISMATCH_MESSAGE =
            "Password confirmation does not match";

    public static final String INVALID_CREDENTIALS_MESSAGE =
            "Invalid email or password";

    public static final String EMAIL_ALREADY_REGISTERED_MESSAGE =
            "Email is already registered";

    public static final String INVALID_EMAIL_MESSAGE =
            "Invalid email address";

    public static final String INVALID_NAME_MESSAGE =
            "Invalid user name";

    private AuthCredentialConstant() {
        // no-op
    }
}

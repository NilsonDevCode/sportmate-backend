package com.sportmate.backend.auth.application.constant;

/** Defines the authentication token contract and validation rules. */
public final class AuthTokenConstant {

    public static final int REFRESH_TOKEN_RANDOM_BYTES = 32;
    public static final int REFRESH_TOKEN_LENGTH = 43;
    public static final String REFRESH_TOKEN_PATTERN =
            "[A-Za-z0-9_-]{" + REFRESH_TOKEN_LENGTH + "}";
    public static final String TOKEN_TYPE = "Bearer";
    public static final String INVALID_REFRESH_TOKEN_MESSAGE = "Invalid refresh token";
    public static final String INVALID_SESSION_MESSAGE = "Invalid authentication session";
    public static final String MUNICIPAL_AUTHENTICATION_UNAVAILABLE_MESSAGE =
            "Municipal authentication is not available yet";

    private AuthTokenConstant() {
        // no-op
    }
}

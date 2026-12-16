package com.sportmate.backend.shared.presentation.constant;

/** Defines shared HTTP response header values. */
public final class ApiHttpConstant {

    public static final String NO_CACHE = "no-cache";
    public static final String BEARER_CHALLENGE = "Bearer";
    public static final String INVALID_TOKEN_CHALLENGE = "Bearer error=\"invalid_token\"";
    public static final String INVALID_REQUEST_CHALLENGE = "Bearer error=\"invalid_request\"";

    private ApiHttpConstant() {
        // no-op
    }
}

package com.sportmate.backend.auth.presentation.constant;

/**
 * Defines authentication REST API routes.
 */
public final class AuthApiConstant {

    public static final String BASE_PATH = "/api/v1/auth";

    public static final String REGISTER_PATH = "/register";
    public static final String LOGIN_PATH = "/login";
    public static final String REFRESH_PATH = "/refresh";
    public static final String LOGOUT_PATH = "/logout";
    public static final String LOGOUT_ALL_PATH = "/logout-all";

    public static final String REGISTER_ENDPOINT =
            BASE_PATH + REGISTER_PATH;

    public static final String LOGIN_ENDPOINT =
            BASE_PATH + LOGIN_PATH;

    public static final String REFRESH_ENDPOINT =
            BASE_PATH + REFRESH_PATH;

    public static final String LOGOUT_ENDPOINT =
            BASE_PATH + LOGOUT_PATH;

    public static final String LOGOUT_ALL_ENDPOINT =
            BASE_PATH + LOGOUT_ALL_PATH;

    private AuthApiConstant() {
        // no-op
    }
}
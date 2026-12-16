package com.sportmate.backend.user.presentation.constant;

/**
 * Defines the user profile REST API routes.
 */
public final class UserApiConstant {

    public static final String BASE_PATH = "/api/v1/users";
    public static final String ME_PATH = "/me";
    public static final String CHANGE_PASSWORD_PATH = ME_PATH + "/change-password";
    public static final String DELETION_PATH = ME_PATH + "/deletion";

    public static final String ME_ENDPOINT = BASE_PATH + ME_PATH;
    public static final String CHANGE_PASSWORD_ENDPOINT = BASE_PATH + CHANGE_PASSWORD_PATH;
    public static final String DELETION_ENDPOINT = BASE_PATH + DELETION_PATH;

    private UserApiConstant() {
        // no-op
    }
}

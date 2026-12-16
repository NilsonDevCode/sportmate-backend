package com.sportmate.backend.auth.presentation.constant;

/** Restricts municipal pre-authentication to four explicitly authorized POST routes. */
public final class MunicipalAuthApiConstant {

    public static final String BASE_PATH = AuthApiConstant.BASE_PATH + "/municipal";
    public static final String LOGIN_PATH = "/login";
    public static final String PASSWORD_PATH = "/change-initial-password";
    public static final String ENROLL_PATH = "/mfa/enrollment";
    public static final String VERIFY_PATH = "/mfa/verify";
    public static final String LOGIN_ENDPOINT = BASE_PATH + LOGIN_PATH;
    public static final String PASSWORD_ENDPOINT = BASE_PATH + PASSWORD_PATH;
    public static final String ENROLL_ENDPOINT = BASE_PATH + ENROLL_PATH;
    public static final String VERIFY_ENDPOINT = BASE_PATH + VERIFY_PATH;

    private MunicipalAuthApiConstant() {
        // no-op
    }
}

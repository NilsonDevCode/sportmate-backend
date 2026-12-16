package com.sportmate.backend.auth.infrastructure.security.constant;

/**
 * Defines shared JWT security constants.
 */
public final class JwtSecurityConstant {

    public static final String RSA_ALGORITHM = "RSA";

    public static final int RSA_KEY_SIZE = 3072;
    public static final int MIN_RSA_KEY_SIZE = 2048;

    public static final String ROLE_CLAIM = "role";
    public static final String SESSION_ID_CLAIM = "sid";
    public static final String ROLE_PREFIX = "ROLE_";

    public static final String JWT_PROPERTIES_PREFIX =
            "sportmate.security.jwt";

    public static final String REFRESH_TOKEN_PROPERTIES_PREFIX =
            "sportmate.security.refresh-token";

    private JwtSecurityConstant() {
        // no-op
    }
}
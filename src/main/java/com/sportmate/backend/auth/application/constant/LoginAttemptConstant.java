package com.sportmate.backend.auth.application.constant;

/** Defines credential attempt protection constants. */
public final class LoginAttemptConstant {

    public static final String PROPERTIES_PREFIX = "sportmate.security.login";
    public static final String CLEANUP_DELAY_PROPERTY =
            "${sportmate.security.login.cleanup-delay}";
    public static final String ACCOUNT_KEY_PREFIX = "account:";
    public static final String IP_KEY_PREFIX = "ip:";
    public static final String HASH_ALGORITHM = "SHA-256";
    public static final String HASH_UNAVAILABLE_MESSAGE = "SHA-256 is unavailable";
    public static final String LOCKED_MESSAGE = "Too many attempts. Try again later";
    public static final int EMPTY_ATTEMPT_COUNT = 0;
    public static final int ATTEMPT_INCREMENT = 1;
    public static final long MIN_RETRY_SECONDS = 1L;

    private LoginAttemptConstant() {
        // no-op
    }
}

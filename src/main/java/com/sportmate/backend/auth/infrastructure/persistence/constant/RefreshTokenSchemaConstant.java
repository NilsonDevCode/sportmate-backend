package com.sportmate.backend.auth.infrastructure.persistence.constant;

/**
 * Defines the physical schema used by refresh token persistence.
 */
public final class RefreshTokenSchemaConstant {

    public static final String REFRESH_TOKENS_TABLE =
            "refresh_tokens";

    public static final String SESSION_ID_COLUMN = "session_id";
    public static final String USER_ID_COLUMN = "user_id";
    public static final String TOKEN_HASH_COLUMN = "token_hash";
    public static final String EXPIRES_AT_COLUMN = "expires_at";
    public static final String CONSUMED_AT_COLUMN = "consumed_at";
    public static final String REVOKED_AT_COLUMN = "revoked_at";

    public static final String UNIQUE_TOKEN_HASH_CONSTRAINT =
            "uq_refresh_tokens_hash";

    public static final int TOKEN_HASH_LENGTH = 64;

    private RefreshTokenSchemaConstant() {
        // no-op
    }
}
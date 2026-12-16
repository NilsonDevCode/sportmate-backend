package com.sportmate.backend.auth.infrastructure.persistence.repository;

/** Defines parameterized SQL for atomic credential attempt persistence. */
final class CredentialAttemptQueryConstant {

    static final String KEY_COLUMN = "attempt_key";
    static final String COUNT_COLUMN = "attempt_count";
    static final String EXPIRATION_COLUMN = "expires_at";

    static final String LOCK_OR_CREATE = """
            INSERT INTO credential_attempts (attempt_key, attempt_count, expires_at)
            VALUES (?, ?, ?)
            ON CONFLICT (attempt_key) DO UPDATE
            SET attempt_key = EXCLUDED.attempt_key
            RETURNING attempt_key, attempt_count, expires_at
            """;

    static final String UPDATE = """
            UPDATE credential_attempts SET attempt_count = ?, expires_at = ?
            WHERE attempt_key = ?
            """;

    static final String DELETE_BY_KEY = """
            DELETE FROM credential_attempts WHERE attempt_key = ?
            """;

    static final String DELETE_EXPIRED = """
            DELETE FROM credential_attempts WHERE expires_at <= ?
            """;

    private CredentialAttemptQueryConstant() {
        // no-op
    }
}

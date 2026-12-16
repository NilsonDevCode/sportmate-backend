package com.sportmate.backend.auth.infrastructure.persistence.repository;

/** Contains SQL used under the account row lock. */
final class MunicipalAuthQueryConstant {

    static final String USER_ID = "user_id";
    static final String CHALLENGE_HASH = "challenge_hash";
    static final String EXPIRES_AT = "challenge_expires_at";
    static final String FINGERPRINT = "credential_fingerprint";
    static final String SECRET = "encrypted_secret";
    static final String LAST_STEP = "last_used_step";

    static final String FIND_OWNER = """
            SELECT user_id FROM municipal_authentication WHERE challenge_hash = ?
            """;
    static final String FIND = """
            SELECT user_id, challenge_hash, challenge_expires_at,
                   credential_fingerprint, encrypted_secret, last_used_step
            FROM municipal_authentication WHERE user_id = ?
            """;
    static final String SAVE_CHALLENGE = """
            INSERT INTO municipal_authentication
                (user_id, challenge_hash, challenge_expires_at, credential_fingerprint)
            VALUES (?, ?, ?, ?)
            ON CONFLICT (user_id) DO UPDATE SET
                challenge_hash = EXCLUDED.challenge_hash,
                challenge_expires_at = EXCLUDED.challenge_expires_at,
                credential_fingerprint = EXCLUDED.credential_fingerprint
            """;
    static final String SAVE_SECRET = """
            UPDATE municipal_authentication SET encrypted_secret = ?, last_used_step = NULL
            WHERE user_id = ?
            """;
    static final String CONSUME = """
            UPDATE municipal_authentication SET challenge_hash = NULL,
                challenge_expires_at = NULL, credential_fingerprint = NULL, last_used_step = ?
            WHERE user_id = ?
            """;
    static final String CLEAR_CHALLENGE = """
            UPDATE municipal_authentication SET challenge_hash = NULL,
                challenge_expires_at = NULL, credential_fingerprint = NULL
            WHERE user_id = ?
            """;
    static final String RESET = "DELETE FROM municipal_authentication WHERE user_id = ?";

    private MunicipalAuthQueryConstant() {
        // no-op
    }
}

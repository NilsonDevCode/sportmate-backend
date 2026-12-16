ALTER TABLE refresh_tokens
    ADD COLUMN issued_role VARCHAR(30) NOT NULL DEFAULT 'CITIZEN';

ALTER TABLE refresh_tokens
    ADD CONSTRAINT ck_refresh_tokens_issued_role
    CHECK (issued_role IN ('CITIZEN', 'MUNICIPAL_ADMIN'));

CREATE TABLE municipal_authentication (
    user_id UUID PRIMARY KEY REFERENCES users (id) ON DELETE CASCADE,
    challenge_hash VARCHAR(64) UNIQUE,
    challenge_expires_at TIMESTAMPTZ,
    credential_fingerprint VARCHAR(64),
    encrypted_secret BYTEA,
    last_used_step BIGINT,
    CONSTRAINT ck_municipal_challenge_complete CHECK (
        (challenge_hash IS NULL AND challenge_expires_at IS NULL AND credential_fingerprint IS NULL)
        OR (challenge_hash IS NOT NULL AND challenge_expires_at IS NOT NULL AND credential_fingerprint IS NOT NULL)
    ),
    CONSTRAINT ck_municipal_last_step CHECK (
        last_used_step IS NULL OR (last_used_step >= 0 AND encrypted_secret IS NOT NULL)
    )
);

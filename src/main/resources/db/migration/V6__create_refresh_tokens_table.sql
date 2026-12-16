CREATE TABLE refresh_tokens (
    id UUID PRIMARY KEY,
    session_id UUID NOT NULL,
    user_id UUID NOT NULL,
    token_hash VARCHAR(64) NOT NULL,
    created_at TIMESTAMPTZ NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    consumed_at TIMESTAMPTZ,
    revoked_at TIMESTAMPTZ,

    CONSTRAINT fk_refresh_tokens_user
        FOREIGN KEY (user_id)
        REFERENCES users (id)
        ON DELETE CASCADE,

    CONSTRAINT uq_refresh_tokens_hash
        UNIQUE (token_hash),

    CONSTRAINT ck_refresh_tokens_hash
        CHECK (token_hash ~ '^[a-f0-9]{64}$'),

    CONSTRAINT ck_refresh_tokens_expiration
        CHECK (expires_at > created_at),

    CONSTRAINT ck_refresh_tokens_consumed_at
        CHECK (
            consumed_at IS NULL
            OR consumed_at >= created_at
        ),

    CONSTRAINT ck_refresh_tokens_revoked_at
        CHECK (
            revoked_at IS NULL
            OR revoked_at >= created_at
        )
);

CREATE INDEX idx_refresh_tokens_user
    ON refresh_tokens (user_id);

CREATE INDEX idx_refresh_tokens_session
    ON refresh_tokens (session_id);

CREATE INDEX idx_refresh_tokens_expiration
    ON refresh_tokens (expires_at);

CREATE UNIQUE INDEX uq_refresh_tokens_active_session
    ON refresh_tokens (session_id)
    WHERE consumed_at IS NULL
      AND revoked_at IS NULL;
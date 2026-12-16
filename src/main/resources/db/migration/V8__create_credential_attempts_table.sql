CREATE TABLE credential_attempts (
    attempt_key VARCHAR(72) PRIMARY KEY,
    attempt_count INTEGER NOT NULL,
    expires_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_credential_attempt_count CHECK (attempt_count >= 0),
    CONSTRAINT ck_credential_attempt_key CHECK (attempt_key ~ '^(account:|ip:)[a-f0-9]{64}$')
);

CREATE INDEX idx_credential_attempt_expiration ON credential_attempts (expires_at);

CREATE TABLE users (
    id UUID PRIMARY KEY,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    role VARCHAR(30) NOT NULL,
    municipality_id BIGINT,
    locality_id BIGINT,
    postal_code VARCHAR(5),
    enabled BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,

    CONSTRAINT uq_users_email
        UNIQUE (email),

    CONSTRAINT fk_users_municipality
        FOREIGN KEY (municipality_id)
        REFERENCES municipalities (id),

    CONSTRAINT fk_users_locality
        FOREIGN KEY (municipality_id, locality_id)
        REFERENCES localities (municipality_id, id),

    CONSTRAINT ck_users_email_normalized
        CHECK (email = LOWER(BTRIM(email))),

    CONSTRAINT ck_users_role
        CHECK (
            role IN (
                'CITIZEN',
                'MUNICIPAL_ADMIN',
                'SUPER_ADMIN'
            )
        ),

    CONSTRAINT ck_users_first_name
        CHECK (CHAR_LENGTH(BTRIM(first_name)) > 0),

    CONSTRAINT ck_users_last_name
        CHECK (CHAR_LENGTH(BTRIM(last_name)) > 0),

    CONSTRAINT ck_users_postal_code
        CHECK (
            postal_code IS NULL
            OR postal_code ~ '^[0-9]{5}$'
        ),

    CONSTRAINT ck_users_locality_municipality
        CHECK (
            locality_id IS NULL
            OR municipality_id IS NOT NULL
        ),

    CONSTRAINT ck_users_postal_municipality
        CHECK (
            postal_code IS NULL
            OR municipality_id IS NOT NULL
        ),

    CONSTRAINT ck_users_updated_at
        CHECK (updated_at >= created_at)
);

CREATE INDEX idx_users_municipality
    ON users (municipality_id);

CREATE INDEX idx_users_locality
    ON users (locality_id);
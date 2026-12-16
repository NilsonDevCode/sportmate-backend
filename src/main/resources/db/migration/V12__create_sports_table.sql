CREATE TABLE sports (
    id BIGINT PRIMARY KEY,
    code VARCHAR(48) NOT NULL,
    name VARCHAR(100) NOT NULL,
    category VARCHAR(32) NOT NULL,
    CONSTRAINT uq_sports_code UNIQUE (code),
    CONSTRAINT ck_sports_id_positive CHECK (id > 0),
    CONSTRAINT ck_sports_code_format CHECK (code ~ '^[A-Z][A-Z0-9_]*$'),
    CONSTRAINT ck_sports_name CHECK (name = BTRIM(name) AND CHAR_LENGTH(name) > 0),
    CONSTRAINT ck_sports_category CHECK (category IN (
        'TEAM_SPORTS',
        'RACKET_SPORTS',
        'ATHLETICS_ENDURANCE',
        'WATER_SPORTS',
        'CYCLING',
        'COMBAT_SPORTS',
        'OUTDOOR_SPORTS',
        'STRENGTH_CONDITIONING',
        'WELLNESS_MOVEMENT',
        'PRECISION_SPORTS',
        'URBAN_SPORTS',
        'WINTER_SPORTS',
        'OTHER_SPORTS'
    ))
);

CREATE UNIQUE INDEX uq_sports_name ON sports (LOWER(name));

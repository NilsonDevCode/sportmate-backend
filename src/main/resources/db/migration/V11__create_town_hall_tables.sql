CREATE TABLE town_halls (
    id UUID PRIMARY KEY,
    municipality_id BIGINT NOT NULL REFERENCES municipalities (id),
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_town_halls_id_municipality UNIQUE (id, municipality_id),
    CONSTRAINT ck_town_halls_updated_at CHECK (updated_at >= created_at)
);

CREATE UNIQUE INDEX uq_town_halls_active_municipality
    ON town_halls (municipality_id) WHERE active;
CREATE INDEX idx_town_halls_municipality ON town_halls (municipality_id);

-- The composite key ensures that only municipal users can hold a membership.
ALTER TABLE users ADD CONSTRAINT uq_users_id_role UNIQUE (id, role);

CREATE TABLE town_hall_memberships (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL,
    member_role VARCHAR(30) NOT NULL,
    town_hall_id UUID NOT NULL,
    -- The municipality is repeated here to enforce both geographical foreign keys.
    municipality_id BIGINT NOT NULL,
    management_scope VARCHAR(16) NOT NULL,
    locality_id BIGINT,
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_town_hall_memberships_user UNIQUE (user_id),
    CONSTRAINT ck_town_hall_memberships_role CHECK (member_role = 'MUNICIPAL_ADMIN'),
    CONSTRAINT ck_town_hall_memberships_scope CHECK (
        (management_scope = 'MUNICIPALITY' AND locality_id IS NULL)
        OR (management_scope = 'LOCALITY' AND locality_id IS NOT NULL)
    ),
    CONSTRAINT fk_town_hall_memberships_hall_municipality
        FOREIGN KEY (town_hall_id, municipality_id) REFERENCES town_halls (id, municipality_id),
    CONSTRAINT fk_town_hall_memberships_locality
        FOREIGN KEY (municipality_id, locality_id) REFERENCES localities (municipality_id, id),
    CONSTRAINT fk_town_hall_memberships_user_role
        FOREIGN KEY (user_id, member_role) REFERENCES users (id, role) ON DELETE CASCADE,
    CONSTRAINT ck_town_hall_memberships_updated_at CHECK (updated_at >= created_at)
);

CREATE INDEX idx_town_hall_memberships_town_hall ON town_hall_memberships (town_hall_id);

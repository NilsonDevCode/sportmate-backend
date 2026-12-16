CREATE TABLE events (
    id UUID PRIMARY KEY,
    organizer_type VARCHAR(16) NOT NULL,
    organizer_user_id UUID REFERENCES users (id) ON DELETE SET NULL,
    town_hall_id UUID,
    sport_id BIGINT NOT NULL REFERENCES sports (id),
    municipality_id BIGINT NOT NULL REFERENCES municipalities (id),
    locality_id BIGINT NOT NULL,
    title VARCHAR(120) NOT NULL,
    description VARCHAR(2000) NOT NULL,
    maps_url VARCHAR(2048) NOT NULL,
    capacity INTEGER NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    status VARCHAR(16) NOT NULL,
    revision BIGINT NOT NULL,
    cancellation_reason VARCHAR(500),
    created_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT fk_events_hall_territory FOREIGN KEY (town_hall_id, municipality_id)
        REFERENCES town_halls (id, municipality_id),
    CONSTRAINT fk_events_locality FOREIGN KEY (municipality_id, locality_id)
        REFERENCES localities (municipality_id, id),
    CONSTRAINT ck_events_organizer CHECK (
        (organizer_type = 'PRIVATE' AND town_hall_id IS NULL)
        OR (organizer_type = 'MUNICIPAL' AND town_hall_id IS NOT NULL AND organizer_user_id IS NULL)
    ),
    CONSTRAINT ck_events_capacity CHECK (capacity > 0),
    CONSTRAINT ck_events_revision CHECK (revision >= 0),
    CONSTRAINT ck_events_status CHECK (
        (status = 'PUBLISHED' AND cancellation_reason IS NULL)
        OR (status = 'CANCELLED' AND cancellation_reason IS NOT NULL AND BTRIM(cancellation_reason) <> '')
    ),
    CONSTRAINT ck_events_text CHECK (BTRIM(title) <> '' AND BTRIM(description) <> ''),
    CONSTRAINT ck_events_updated_at CHECK (updated_at >= created_at)
);
CREATE INDEX idx_events_territory_date ON events (municipality_id, locality_id, starts_at);
CREATE INDEX idx_events_hall_date ON events (town_hall_id, starts_at);
CREATE INDEX idx_events_organizer ON events (organizer_user_id);
CREATE INDEX idx_events_sport_date ON events (sport_id, starts_at);

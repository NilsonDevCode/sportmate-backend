CREATE TABLE event_registrations (
    id UUID PRIMARY KEY,
    event_id UUID NOT NULL REFERENCES events (id) ON DELETE CASCADE,
    user_id UUID REFERENCES users (id) ON DELETE SET NULL,
    status VARCHAR(24) NOT NULL,
    registered_at TIMESTAMPTZ NOT NULL,
    updated_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT uq_event_registrations_event_user UNIQUE (event_id, user_id),
    CONSTRAINT ck_event_registrations_status CHECK (status IN ('CONFIRMED', 'CANCELLED', 'PENDING_RECONFIRMATION')),
    CONSTRAINT ck_event_registrations_updated_at CHECK (updated_at >= registered_at)
);
CREATE INDEX idx_event_registrations_capacity ON event_registrations (event_id, status);
CREATE INDEX idx_event_registrations_user ON event_registrations (user_id);

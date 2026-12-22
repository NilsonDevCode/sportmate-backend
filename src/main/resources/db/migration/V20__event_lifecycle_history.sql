ALTER TABLE events ADD COLUMN ends_at TIMESTAMPTZ;
UPDATE events SET ends_at = starts_at + INTERVAL '1 hour';
ALTER TABLE events ALTER COLUMN ends_at SET NOT NULL;
ALTER TABLE events ADD CONSTRAINT ck_events_dates CHECK (ends_at > starts_at);
ALTER TABLE events DROP CONSTRAINT ck_events_status;
ALTER TABLE events ADD CONSTRAINT ck_events_status CHECK (
    (status IN ('PUBLISHED', 'IN_PROGRESS', 'COMPLETED') AND cancellation_reason IS NULL)
    OR (status = 'CANCELLED' AND cancellation_reason IS NOT NULL AND BTRIM(cancellation_reason) <> '')
);
CREATE INDEX idx_events_lifecycle ON events(status, starts_at, ends_at);
ALTER TABLE notifications DROP CONSTRAINT notifications_event_id_fkey;
CREATE TABLE event_deletion_audit (
    event_id UUID PRIMARY KEY,
    actor_user_id UUID NOT NULL,
    previous_status VARCHAR(16) NOT NULL CHECK (previous_status IN ('COMPLETED', 'CANCELLED')),
    occurred_at TIMESTAMPTZ NOT NULL
);

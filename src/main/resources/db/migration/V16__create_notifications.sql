ALTER TABLE event_registrations ADD COLUMN reconfirmation_revision BIGINT;
-- Earlier phases did not produce pending registrations. Preserve any manually seeded pending rows.
UPDATE event_registrations r SET reconfirmation_revision = e.revision
FROM events e WHERE r.event_id = e.id AND r.status = 'PENDING_RECONFIRMATION';
ALTER TABLE event_registrations ADD CONSTRAINT ck_registration_reconfirmation CHECK (
    (status = 'PENDING_RECONFIRMATION' AND reconfirmation_revision IS NOT NULL AND reconfirmation_revision >= 0)
    OR (status <> 'PENDING_RECONFIRMATION' AND reconfirmation_revision IS NULL)
);
CREATE TABLE notifications (
    id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    event_id UUID NOT NULL REFERENCES events(id) ON DELETE CASCADE,
    type VARCHAR(32) NOT NULL CHECK (type IN ('EVENT_CHANGED', 'EVENT_CANCELLED')),
    title VARCHAR(120) NOT NULL,
    reason VARCHAR(500) NOT NULL,
    previous_starts_at TIMESTAMPTZ NOT NULL,
    starts_at TIMESTAMPTZ NOT NULL,
    event_revision BIGINT NOT NULL CHECK (event_revision >= 0),
    created_at TIMESTAMPTZ NOT NULL,
    read_at TIMESTAMPTZ,
    push_due_at TIMESTAMPTZ NOT NULL,
    push_claim UUID,
    push_completed_at TIMESTAMPTZ,
    CONSTRAINT uq_notification_revision UNIQUE (user_id, event_id, event_revision, type)
);
CREATE INDEX idx_notifications_inbox ON notifications(user_id, created_at DESC, id);
CREATE INDEX idx_notifications_unread ON notifications(user_id) WHERE read_at IS NULL;
CREATE INDEX idx_notifications_push ON notifications(push_due_at, id) WHERE push_completed_at IS NULL;
CREATE TABLE notification_devices (
    session_id UUID PRIMARY KEY,
    user_id UUID NOT NULL REFERENCES users(id) ON DELETE CASCADE,
    installation_id VARCHAR(128) NOT NULL UNIQUE,
    updated_at TIMESTAMPTZ NOT NULL
);
CREATE INDEX idx_notification_devices_user ON notification_devices(user_id);

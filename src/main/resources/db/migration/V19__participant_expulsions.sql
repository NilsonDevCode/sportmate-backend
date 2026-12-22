-- Keep the existing registration state contract. An immutable expulsion record
-- distinguishes removal by the organizer from voluntary cancellation.
-- No foreign keys: successful actions remain auditable after account/event deletion.
CREATE TABLE participant_expulsions (
    registration_id UUID PRIMARY KEY,
    event_id UUID NOT NULL,
    participant_user_id UUID NOT NULL,
    actor_user_id UUID NOT NULL,
    previous_status VARCHAR(24) NOT NULL CHECK (previous_status IN ('CONFIRMED', 'PENDING_RECONFIRMATION')),
    occurred_at TIMESTAMPTZ NOT NULL,
    CONSTRAINT ck_participant_expulsion_not_self CHECK (participant_user_id <> actor_user_id)
);
CREATE INDEX idx_participant_expulsions_event ON participant_expulsions(event_id, occurred_at);

ALTER TABLE notifications DROP CONSTRAINT notifications_type_check;
ALTER TABLE notifications ADD CONSTRAINT notifications_type_check
    CHECK (type IN ('EVENT_CHANGED', 'EVENT_CANCELLED', 'PARTICIPANT_EXPELLED'));

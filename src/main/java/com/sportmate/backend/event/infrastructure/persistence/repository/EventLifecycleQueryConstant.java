package com.sportmate.backend.event.infrastructure.persistence.repository;

public final class EventLifecycleQueryConstant {

    public static final String LOCK_CITIZEN_EVENTS = """
            SELECT e.id FROM events e
            WHERE e.organizer_user_id = ? OR EXISTS (
                SELECT 1 FROM event_registrations r WHERE r.event_id = e.id AND r.user_id = ?)
            ORDER BY e.id FOR UPDATE OF e
            """;
    public static final String LOCK_HALL_EVENTS = "SELECT id FROM events WHERE town_hall_id = ? ORDER BY id FOR UPDATE";

    private EventLifecycleQueryConstant() {
        // no-op
    }
}

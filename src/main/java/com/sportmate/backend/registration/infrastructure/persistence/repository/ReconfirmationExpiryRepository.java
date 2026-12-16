package com.sportmate.backend.registration.infrastructure.persistence.repository;

import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class ReconfirmationExpiryRepository {

    private static final int BATCH_SIZE = 100;
    private static final String EXPIRE_DUE = """
            WITH due AS (
                SELECT e.id FROM events e WHERE e.starts_at <= ? AND EXISTS (
                    SELECT 1 FROM event_registrations r WHERE r.event_id = e.id AND r.status = 'PENDING_RECONFIRMATION')
                ORDER BY e.id LIMIT ? FOR UPDATE OF e SKIP LOCKED
            )
            UPDATE event_registrations r SET status = 'CANCELLED', reconfirmation_revision = NULL, updated_at = ?
            FROM due WHERE r.event_id = due.id AND r.status = 'PENDING_RECONFIRMATION'
            """;

    private final JdbcTemplate jdbc;

    public ReconfirmationExpiryRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public int expireDue(Instant now) {
        return jdbc.update(EXPIRE_DUE, now.atOffset(ZoneOffset.UTC), BATCH_SIZE, now.atOffset(ZoneOffset.UTC));
    }
}

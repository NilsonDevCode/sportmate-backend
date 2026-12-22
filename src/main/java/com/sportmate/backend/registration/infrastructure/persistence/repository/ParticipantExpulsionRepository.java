package com.sportmate.backend.registration.infrastructure.persistence.repository;

import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Successful expulsion audit and durable re-registration guard. */
@Repository
public class ParticipantExpulsionRepository {

    private static final String EXISTS = "SELECT EXISTS (SELECT 1 FROM participant_expulsions WHERE registration_id = ?)";
    private static final String INSERT = """
            INSERT INTO participant_expulsions(registration_id,event_id,participant_user_id,actor_user_id,previous_status,occurred_at)
            VALUES (?,?,?,?,?,?)
            """;

    private final JdbcTemplate jdbc;

    public ParticipantExpulsionRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public boolean exists(UUID registrationId) {
        return Boolean.TRUE.equals(jdbc.queryForObject(EXISTS, Boolean.class, registrationId));
    }

    public void append(UUID actorId, EventRegistrationEntity registration, Instant now) {
        jdbc.update(INSERT, registration.getId(), registration.getEventId(), registration.getUserId(), actorId,
                registration.getStatus().name(), now.atOffset(ZoneOffset.UTC));
    }
}

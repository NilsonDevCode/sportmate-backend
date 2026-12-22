package com.sportmate.backend.event.application.service;

import java.time.Instant;
import java.time.ZoneOffset;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventTemporalService {
    private static final String REFRESH = """
            UPDATE events SET status = CASE WHEN ends_at <= ? THEN 'COMPLETED' ELSE 'IN_PROGRESS' END,
                updated_at = GREATEST(updated_at, ?)
            WHERE id IN (SELECT id FROM events WHERE (status = 'PUBLISHED' AND starts_at <= ?)
                OR (status = 'IN_PROGRESS' AND ends_at <= ?) ORDER BY id FOR UPDATE)
                AND ((status = 'PUBLISHED' AND starts_at <= ?) OR (status = 'IN_PROGRESS' AND ends_at <= ?))
            """;
    private final JdbcTemplate jdbc;
    public EventTemporalService(JdbcTemplate jdbc) { this.jdbc = jdbc; }
    @Transactional(propagation = Propagation.MANDATORY)
    public void refresh(Instant now) {
        var date = now.atOffset(ZoneOffset.UTC);
        jdbc.update(REFRESH, date, date, date, date, date, date);
    }
}

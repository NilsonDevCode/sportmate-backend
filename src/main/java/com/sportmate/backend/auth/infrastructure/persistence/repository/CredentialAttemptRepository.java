package com.sportmate.backend.auth.infrastructure.persistence.repository;

import com.sportmate.backend.auth.application.constant.LoginAttemptConstant;
import com.sportmate.backend.auth.domain.model.CredentialAttemptState;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Objects;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Persists counters using PostgreSQL row-level locking in the caller's transaction. */
@Repository
public class CredentialAttemptRepository {

    private final JdbcTemplate jdbcTemplate;

    public CredentialAttemptRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public CredentialAttemptState lockOrCreate(String key, Instant expiresAt) {
        return Objects.requireNonNull(jdbcTemplate.queryForObject(
                CredentialAttemptQueryConstant.LOCK_OR_CREATE,
                (result, rowNumber) -> new CredentialAttemptState(
                        result.getString(CredentialAttemptQueryConstant.KEY_COLUMN),
                        result.getInt(CredentialAttemptQueryConstant.COUNT_COLUMN),
                        result.getObject(CredentialAttemptQueryConstant.EXPIRATION_COLUMN,
                                OffsetDateTime.class).toInstant()
                ),
                key, LoginAttemptConstant.EMPTY_ATTEMPT_COUNT, toDatabaseTime(expiresAt)
        ));
    }

    public void update(CredentialAttemptState state) {
        jdbcTemplate.update(CredentialAttemptQueryConstant.UPDATE,
                state.count(), toDatabaseTime(state.expiresAt()), state.key());
    }

    public void delete(String key) {
        jdbcTemplate.update(CredentialAttemptQueryConstant.DELETE_BY_KEY, key);
    }

    public void deleteExpired(Instant now) {
        jdbcTemplate.update(CredentialAttemptQueryConstant.DELETE_EXPIRED, toDatabaseTime(now));
    }

    private OffsetDateTime toDatabaseTime(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}

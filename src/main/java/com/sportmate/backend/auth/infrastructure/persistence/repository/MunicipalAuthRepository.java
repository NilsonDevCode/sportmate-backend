package com.sportmate.backend.auth.infrastructure.persistence.repository;

import com.sportmate.backend.auth.domain.model.MunicipalAuthentication;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Persists municipal challenges and MFA material; writes require the user lock. */
@Repository
public class MunicipalAuthRepository {

    private final JdbcTemplate jdbcTemplate;

    public MunicipalAuthRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    public Optional<UUID> findOwner(String challengeHash) {
        return jdbcTemplate.query(MunicipalAuthQueryConstant.FIND_OWNER,
                (result, row) -> result.getObject(MunicipalAuthQueryConstant.USER_ID, UUID.class),
                challengeHash).stream().findFirst();
    }

    public Optional<MunicipalAuthentication> find(UUID userId) {
        return jdbcTemplate.query(MunicipalAuthQueryConstant.FIND,
                (result, row) -> map(result), userId).stream().findFirst();
    }

    public void saveChallenge(UUID userId, String hash, Instant expiresAt, String fingerprint) {
        jdbcTemplate.update(MunicipalAuthQueryConstant.SAVE_CHALLENGE,
                userId, hash, expiresAt.atOffset(ZoneOffset.UTC), fingerprint);
    }

    public void saveSecret(UUID userId, byte[] encryptedSecret) {
        jdbcTemplate.update(MunicipalAuthQueryConstant.SAVE_SECRET, encryptedSecret, userId);
    }

    public void consume(UUID userId, long step) {
        jdbcTemplate.update(MunicipalAuthQueryConstant.CONSUME, step, userId);
    }

    public void clearChallenge(UUID userId) {
        jdbcTemplate.update(MunicipalAuthQueryConstant.CLEAR_CHALLENGE, userId);
    }

    public void reset(UUID userId) {
        jdbcTemplate.update(MunicipalAuthQueryConstant.RESET, userId);
    }

    private MunicipalAuthentication map(ResultSet result) throws SQLException {
        OffsetDateTime expiresAt = result.getObject(
                MunicipalAuthQueryConstant.EXPIRES_AT, OffsetDateTime.class);
        return new MunicipalAuthentication(
                result.getObject(MunicipalAuthQueryConstant.USER_ID, UUID.class),
                result.getString(MunicipalAuthQueryConstant.CHALLENGE_HASH),
                expiresAt == null ? null : expiresAt.toInstant(),
                result.getString(MunicipalAuthQueryConstant.FINGERPRINT),
                result.getBytes(MunicipalAuthQueryConstant.SECRET),
                result.getObject(MunicipalAuthQueryConstant.LAST_STEP, Long.class)
        );
    }
}

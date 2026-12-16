package com.sportmate.backend.notification.infrastructure.persistence.repository;

import com.sportmate.backend.notification.application.constant.NotificationConstant;
import com.sportmate.backend.notification.domain.model.PushClaim;
import com.sportmate.backend.notification.domain.model.PushDevice;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class PushRepository {

    private final JdbcTemplate jdbc;

    public PushRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void bind(UUID userId, UUID sessionId, String installationId, Instant now) {
        jdbc.update(PushQueryConstant.DETACH, installationId, sessionId);
        jdbc.update(PushQueryConstant.UPSERT, sessionId, userId, installationId, utc(now));
    }

    public void unbind(UUID userId, UUID sessionId) {
        jdbc.update(PushQueryConstant.REMOVE, userId, sessionId);
    }

    public List<PushDevice> activeDevices(UUID userId, Instant now) {
        return jdbc.query(PushQueryConstant.ACTIVE_SESSIONS, (row, index) -> new PushDevice(
                row.getObject(PushQueryConstant.SESSION_ID, UUID.class), row.getString(PushQueryConstant.INSTALLATION_ID)), userId, utc(now));
    }

    public void removeUnregistered(UUID userId, PushDevice device) {
        jdbc.update(PushQueryConstant.REMOVE_UNREGISTERED, userId, device.sessionId(), device.installationId());
    }

    public Optional<PushClaim> claim(Instant now) {
        UUID claimId = UUID.randomUUID();
        return jdbc.query(PushQueryConstant.CLAIM, (row, index) -> new PushClaim(
                row.getObject(NotificationQueryConstant.ID, UUID.class), row.getObject(NotificationQueryConstant.USER_ID, UUID.class), claimId),
                claimId, utc(now.plusSeconds(NotificationConstant.LEASE_SECONDS)), utc(now)).stream().findFirst();
    }

    public void complete(PushClaim claim, Instant now) {
        jdbc.update(PushQueryConstant.COMPLETE, utc(now), claim.notificationId(), claim.claimId());
    }

    public void retry(PushClaim claim, Instant now) {
        jdbc.update(PushQueryConstant.RETRY, utc(now.plusSeconds(NotificationConstant.RETRY_SECONDS)),
                claim.notificationId(), claim.claimId());
    }

    public void cleanInactive(Instant now) {
        jdbc.update(PushQueryConstant.CLEAN_INACTIVE, utc(now));
    }

    private OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}

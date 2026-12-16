package com.sportmate.backend.notification.infrastructure.persistence.repository;

import com.sportmate.backend.notification.application.dto.NotificationDto;
import com.sportmate.backend.notification.application.dto.NotificationPageDto;
import com.sportmate.backend.notification.domain.enumeration.NotificationTypeEnum;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
public class NotificationRepository {

    private final JdbcTemplate jdbc;

    public NotificationRepository(JdbcTemplate jdbc) {
        this.jdbc = jdbc;
    }

    public void insert(UUID userId, NotificationDto notification) {
        jdbc.update(NotificationQueryConstant.INSERT, notification.id(), userId, notification.eventId(),
                notification.type().name(), notification.title(), notification.reason(), utc(notification.previousStartsAt()),
                utc(notification.startsAt()), notification.eventRevision(), utc(notification.createdAt()), utc(notification.createdAt()));
    }

    public NotificationPageDto list(UUID userId, int page, int size) {
        List<NotificationDto> content = jdbc.query(NotificationQueryConstant.LIST, (row, index) -> map(row),
                userId, size, (long) page * size);
        return new NotificationPageDto(content, page, jdbc.queryForObject(NotificationQueryConstant.COUNT, Long.class, userId),
                jdbc.queryForObject(NotificationQueryConstant.UNREAD, Long.class, userId));
    }

    public boolean markRead(UUID userId, UUID id, Instant now) {
        return jdbc.update(NotificationQueryConstant.MARK_READ, utc(now), id, userId) > 0;
    }

    private NotificationDto map(ResultSet row) throws SQLException {
        return new NotificationDto(row.getObject(NotificationQueryConstant.ID, UUID.class),
                row.getObject(NotificationQueryConstant.EVENT_ID, UUID.class),
                NotificationTypeEnum.valueOf(row.getString(NotificationQueryConstant.TYPE)),
                row.getString(NotificationQueryConstant.TITLE), row.getString(NotificationQueryConstant.REASON),
                instant(row, NotificationQueryConstant.PREVIOUS_START), instant(row, NotificationQueryConstant.START),
                row.getLong(NotificationQueryConstant.REVISION), instant(row, NotificationQueryConstant.CREATED),
                instant(row, NotificationQueryConstant.READ));
    }

    private Instant instant(ResultSet row, String column) throws SQLException {
        OffsetDateTime value = row.getObject(column, OffsetDateTime.class);
        return value == null ? null : value.toInstant();
    }

    private OffsetDateTime utc(Instant instant) {
        return instant.atOffset(ZoneOffset.UTC);
    }
}

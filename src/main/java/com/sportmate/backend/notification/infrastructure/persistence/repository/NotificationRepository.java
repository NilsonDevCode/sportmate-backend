package com.sportmate.backend.notification.infrastructure.persistence.repository;

import com.sportmate.backend.notification.application.dto.NotificationDto;
import com.sportmate.backend.notification.application.dto.NotificationPageDto;
import com.sportmate.backend.notification.domain.enumeration.NotificationFilterEnum;
import com.sportmate.backend.notification.domain.enumeration.NotificationTypeEnum;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.ResultSetExtractor;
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

    public NotificationPageDto list(UUID userId, int page, int size, NotificationFilterEnum filter, boolean legacy) {
        String types = legacy ? NotificationQueryConstant.LEGACY_TYPES : NotificationQueryConstant.ALL;
        String selection = filterClause(filter);
        String query = NotificationQueryConstant.VISIBLE + types + NotificationQueryConstant.TOTALS + selection
                + NotificationQueryConstant.PAGE_START + selection + NotificationQueryConstant.PAGE_END;
        return jdbc.query(query, (ResultSetExtractor<NotificationPageDto>) rows -> readPage(rows, page),
                userId, size, (long) page * size);
    }

    public long unreadCount(UUID userId) {
        return jdbc.queryForObject(NotificationQueryConstant.UNREAD, Long.class, userId);
    }

    public void markAllRead(UUID userId, Instant now) {
        jdbc.update(NotificationQueryConstant.MARK_ALL_READ, utc(now), userId);
    }

    public boolean delete(UUID userId, UUID id) {
        return jdbc.update(NotificationQueryConstant.DELETE_ONE, id, userId) > 0;
    }

    public void deleteRead(UUID userId) {
        jdbc.update(NotificationQueryConstant.DELETE_READ, userId);
    }

    private NotificationPageDto readPage(ResultSet rows, int page) throws SQLException {
        List<NotificationDto> content = new ArrayList<>();
        rows.next(); // The aggregate always returns one row, even for an empty page.
        long total = rows.getLong(NotificationQueryConstant.TOTAL_ELEMENTS);
        long unread = rows.getLong(NotificationQueryConstant.UNREAD_COUNT);
        do {
            if (rows.getObject(NotificationQueryConstant.ID, UUID.class) != null) {
                content.add(map(rows));
            }
        } while (rows.next());
        return new NotificationPageDto(content, page, total, unread);
    }

    private String filterClause(NotificationFilterEnum filter) {
        return switch (filter) {
            case ALL -> NotificationQueryConstant.ALL;
            case READ -> NotificationQueryConstant.READ_ONLY;
            case UNREAD -> NotificationQueryConstant.UNREAD_ONLY;
        };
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

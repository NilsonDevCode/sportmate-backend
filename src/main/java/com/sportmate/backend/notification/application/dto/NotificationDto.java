package com.sportmate.backend.notification.application.dto;

import com.sportmate.backend.notification.domain.enumeration.NotificationTypeEnum;
import java.time.Instant;
import java.util.UUID;

public record NotificationDto(UUID id, UUID eventId, NotificationTypeEnum type, String title, String reason,
        Instant previousStartsAt, Instant startsAt, long eventRevision, Instant createdAt, Instant readAt, boolean navigable) {
    public NotificationDto(UUID id, UUID eventId, NotificationTypeEnum type, String title, String reason,
            Instant previousStartsAt, Instant startsAt, long eventRevision, Instant createdAt, Instant readAt) {
        this(id, eventId, type, title, reason, previousStartsAt, startsAt, eventRevision, createdAt, readAt, false);
    }
}

package com.sportmate.backend.notification.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.service.EventAccessService;
import com.sportmate.backend.notification.application.constant.NotificationConstant;
import com.sportmate.backend.notification.application.dto.NotificationPageDto;
import com.sportmate.backend.notification.application.dto.NotificationUnreadCountDto;
import com.sportmate.backend.notification.domain.enumeration.NotificationFilterEnum;
import com.sportmate.backend.notification.infrastructure.persistence.repository.NotificationRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationInboxService {

    private final EventAccessService access;
    private final NotificationRepository notifications;
    private final Clock clock;

    public NotificationInboxService(EventAccessService access, NotificationRepository notifications, Clock clock) {
        this.access = access;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public NotificationPageDto list(UUID userId, int page, int size) {
        return listInternal(userId, page, size, NotificationFilterEnum.ALL, false);
    }

    @Transactional
    public NotificationPageDto list(UUID userId, int page, int size, NotificationFilterEnum filter) {
        // Missing filter is the legacy wire contract; new clients explicitly send ALL, READ or UNREAD.
        return listInternal(userId, page, size, filter == null ? NotificationFilterEnum.ALL : filter, filter == null);
    }

    private NotificationPageDto listInternal(UUID userId, int page, int size, NotificationFilterEnum filter, boolean legacy) {
        access.lockCitizen(userId);
        if (page < EventConstant.DEFAULT_PAGE || size < EventConstant.MIN_CAPACITY || size > EventConstant.MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_PAGE);
        }
        return notifications.list(userId, page, size, filter, legacy);
    }

    @Transactional
    public NotificationUnreadCountDto unreadCount(UUID userId) {
        access.lockCitizen(userId);
        return new NotificationUnreadCountDto(notifications.unreadCount(userId));
    }

    @Transactional
    public void markAllRead(UUID userId) {
        access.lockCitizen(userId);
        notifications.markAllRead(userId, clock.instant());
    }

    @Transactional
    public void delete(UUID userId, UUID notificationId) {
        access.lockCitizen(userId);
        if (!notifications.delete(userId, notificationId)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, NotificationConstant.NOT_FOUND);
        }
    }

    @Transactional
    public void deleteRead(UUID userId) {
        access.lockCitizen(userId);
        notifications.deleteRead(userId);
    }

    @Transactional
    public void markRead(UUID userId, UUID notificationId) {
        access.lockCitizen(userId);
        if (!notifications.markRead(userId, notificationId, clock.instant())) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, NotificationConstant.NOT_FOUND);
        }
    }
}

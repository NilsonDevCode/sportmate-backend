package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.event.infrastructure.persistence.repository.EventLifecycleQueryConstant;
import com.sportmate.backend.notification.application.service.EventNotificationService;
import com.sportmate.backend.registration.application.service.EventCapacityService;
import com.sportmate.backend.registration.infrastructure.persistence.repository.EventRegistrationRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Keeps historical events and anonymizes user references through the database foreign keys. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class EventLifecycleService {

    private final JdbcTemplate jdbc;
    private final EventLockService locks;
    private final EventCapacityService capacity;
    private final EventRegistrationRepository registrations;
    private final Clock clock;
    private final EventNotificationService notifications;

    public EventLifecycleService(JdbcTemplate jdbc, EventLockService locks, EventCapacityService capacity,
            EventRegistrationRepository registrations, Clock clock, EventNotificationService notifications) {
        this.jdbc = jdbc;
        this.locks = locks;
        this.capacity = capacity;
        this.registrations = registrations;
        this.clock = clock;
        this.notifications = notifications;
    }

    public void beforeCitizenDeletion(UUID userId) {
        for (UUID id : jdbc.queryForList(EventLifecycleQueryConstant.LOCK_CITIZEN_EVENTS, UUID.class, userId, userId)) {
            EventEntity event = locks.lock(id);
            Instant now = clock.instant();
            if (event.isOpen(now)) {
                removeCitizen(event, userId, now);
            }
        }
    }

    public void beforeTownHallRetirement(UUID hallId) {
        for (UUID id : jdbc.queryForList(EventLifecycleQueryConstant.LOCK_HALL_EVENTS, UUID.class, hallId)) {
            EventEntity event = locks.lock(id);
            Instant now = clock.instant();
            if (event.isOpen(now)) {
                cancelEvent(event, EventConstant.HALL_RETIRED, now);
            }
        }
    }

    private void removeCitizen(EventEntity event, UUID userId, Instant now) {
        if (userId.equals(event.getOrganizerUserId())) {
            cancelEvent(event, EventConstant.ACCOUNT_REMOVED, now);
        } else {
            registrations.findByEventIdAndUserId(event.getId(), userId).filter(capacity::occupies)
                    .ifPresent(registration -> registration.cancel(now));
        }
    }

    private void cancelEvent(EventEntity event, String reason, Instant now) {
        event.cancel(reason, now);
        notifications.cancelled(event, reason, now);
    }
}

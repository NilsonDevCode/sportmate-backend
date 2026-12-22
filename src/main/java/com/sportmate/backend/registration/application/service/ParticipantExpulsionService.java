package com.sportmate.backend.registration.application.service;

import com.sportmate.backend.event.application.service.EventAccessService;
import com.sportmate.backend.event.application.service.EventLockService;
import com.sportmate.backend.event.domain.model.EventOrganizer;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.notification.application.service.EventNotificationService;
import com.sportmate.backend.registration.application.constant.RegistrationConstant;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.registration.infrastructure.persistence.repository.EventRegistrationRepository;
import com.sportmate.backend.registration.infrastructure.persistence.repository.ParticipantExpulsionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ParticipantExpulsionService {

    private final EventAccessService access;
    private final EventLockService locks;
    private final EventRegistrationRepository registrations;
    private final EventCapacityService capacity;
    private final ParticipantExpulsionRepository expulsions;
    private final EventNotificationService notifications;
    private final Clock clock;

    public ParticipantExpulsionService(EventAccessService access, EventLockService locks,
            EventRegistrationRepository registrations, EventCapacityService capacity,
            ParticipantExpulsionRepository expulsions, EventNotificationService notifications, Clock clock) {
        this.access = access;
        this.locks = locks;
        this.registrations = registrations;
        this.capacity = capacity;
        this.expulsions = expulsions;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public void expel(UUID actorId, UUID eventId, UUID registrationId) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        EventEntity event = locks.lock(eventId);
        access.requireOwner(actorId, organizer, event);
        EventRegistrationEntity registration = registrations.findByIdAndEventId(registrationId, eventId)
                .filter(item -> item.getUserId() != null)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, RegistrationConstant.PARTICIPANT_NOT_FOUND));
        if (registration.getUserId().equals(event.getOrganizerUserId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, RegistrationConstant.ORGANIZER_CANNOT_LEAVE);
        }
        // Retrying a completed removal has no side effects, even after the event starts.
        if (expulsions.exists(registrationId)) {
            return;
        }
        Instant now = clock.instant();
        locks.requireOpen(event, now);
        if (!capacity.occupies(registration)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, RegistrationConstant.NOT_REGISTERED);
        }
        expulsions.append(actorId, registration, now);
        registration.cancel(now);
        notifications.participantExpelled(event, registration, now);
    }
}

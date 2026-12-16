package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.dto.EventCancellationRequestDto;
import com.sportmate.backend.event.application.dto.EventDto;
import com.sportmate.backend.event.application.dto.EventRequestDto;
import com.sportmate.backend.event.application.mapper.EventMapper;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.domain.model.EventOrganizer;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.event.infrastructure.persistence.repository.EventRepository;
import com.sportmate.backend.notification.application.service.EventNotificationService;
import com.sportmate.backend.registration.application.service.EventCapacityService;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.registration.infrastructure.persistence.repository.EventRegistrationRepository;
import jakarta.validation.Validator;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventCommandService {

    private final EventAccessService access;
    private final EventLockService locks;
    private final EventValidationService validation;
    private final EventRepository events;
    private final EventRegistrationRepository registrations;
    private final EventCapacityService capacity;
    private final EventMapper mapper;
    private final Validator validator;
    private final Clock clock;
    private final EventNotificationService notifications;

    public EventCommandService(EventAccessService access, EventLockService locks, EventValidationService validation,
            EventRepository events, EventRegistrationRepository registrations, EventCapacityService capacity,
            EventMapper mapper, Validator validator, Clock clock, EventNotificationService notifications) {
        this.access = access;
        this.locks = locks;
        this.validation = validation;
        this.events = events;
        this.registrations = registrations;
        this.capacity = capacity;
        this.mapper = mapper;
        this.validator = validator;
        this.clock = clock;
        this.notifications = notifications;
    }

    @Transactional
    public EventDto create(UUID actorId, EventRequestDto request) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        Instant now = clock.instant();
        validation.validate(request, now);
        access.requireDestination(actorId, organizer, request.municipalityId(), request.localityId());
        EventEntity event = events.saveAndFlush(new EventEntity(organizer, request, now));
        if (organizer.type() == EventOrganizerTypeEnum.PRIVATE) {
            registrations.saveAndFlush(new EventRegistrationEntity(event.getId(), actorId, now));
        }
        return mapper.toDto(event);
    }

    @Transactional
    public EventDto update(UUID actorId, UUID eventId, long expectedRevision, EventRequestDto request) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        EventEntity event = locks.lock(eventId);
        access.requireOwner(actorId, organizer, event);
        Instant now = clock.instant();
        locks.requireOpen(event, now);
        requireRevision(event, expectedRevision);
        validation.validate(request, now);
        access.requireDestination(actorId, organizer, request.municipalityId(), request.localityId());
        requireValidChange(event, request);
        boolean notify = event.hasSignificantChange(request) && capacity.hasOtherParticipants(eventId, event.getOrganizerUserId());
        Instant previousStart = event.getStartsAt();
        if (notify && (request.changeReason() == null || request.changeReason().isBlank())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.CHANGE_REASON_REQUIRED);
        }
        event.update(request, now);
        if (notify) {
            notifications.changed(event, previousStart, request.changeReason().strip(), now);
        }
        return mapper.toDto(event);
    }

    @Transactional
    public EventDto cancel(UUID actorId, UUID eventId, EventCancellationRequestDto request) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        EventEntity event = locks.lock(eventId);
        access.requireOwner(actorId, organizer, event);
        Instant now = clock.instant();
        locks.requireOpen(event, now);
        if (request == null || !validator.validate(request).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_INPUT);
        }
        event.cancel(request.reason(), now);
        notifications.cancelled(event, event.getCancellationReason(), now);
        return mapper.toDto(event);
    }

    private void requireValidChange(EventEntity event, EventRequestDto request) {
        if (request.capacity() < capacity.occupied(event.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, EventConstant.CAPACITY_CONFLICT);
        }
    }

    private void requireRevision(EventEntity event, long expectedRevision) {
        if (event.getRevision() != expectedRevision) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, EventConstant.INVALID_REVISION);
        }
    }
}

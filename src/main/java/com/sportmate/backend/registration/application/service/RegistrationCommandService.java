package com.sportmate.backend.registration.application.service;

import com.sportmate.backend.event.application.service.EventAccessService;
import com.sportmate.backend.event.application.service.EventLockService;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.registration.application.constant.RegistrationConstant;
import com.sportmate.backend.registration.application.dto.RegistrationDto;
import com.sportmate.backend.registration.application.mapper.RegistrationMapper;
import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.registration.infrastructure.persistence.repository.EventRegistrationRepository;
import com.sportmate.backend.registration.infrastructure.persistence.repository.ParticipantExpulsionRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationCommandService {

    private final EventAccessService access;
    private final EventLockService locks;
    private final EventRegistrationRepository registrations;
    private final EventCapacityService capacity;
    private final RegistrationMapper mapper;
    private final Clock clock;
    private final ParticipantExpulsionRepository expulsions;

    public RegistrationCommandService(EventAccessService access, EventLockService locks,
            EventRegistrationRepository registrations, EventCapacityService capacity, RegistrationMapper mapper, Clock clock,
            ParticipantExpulsionRepository expulsions) {
        this.access = access;
        this.locks = locks;
        this.registrations = registrations;
        this.capacity = capacity;
        this.mapper = mapper;
        this.clock = clock;
        this.expulsions = expulsions;
    }

    @Transactional
    public RegistrationDto register(UUID actorId, UUID eventId) {
        access.lockCitizen(actorId);
        EventEntity event = locks.lock(eventId);
        Instant now = clock.instant();
        locks.requireOpen(event, now);
        EventRegistrationEntity existing = registrations.findByEventIdAndUserId(eventId, actorId).orElse(null);
        if (existing != null && expulsions.exists(existing.getId())) {
            throw conflict(RegistrationConstant.EXPELLED);
        }
        if (existing != null && capacity.occupies(existing)) {
            throw conflict(RegistrationConstant.DUPLICATE);
        }
        if (capacity.occupied(eventId) >= event.getCapacity()) {
            throw conflict(RegistrationConstant.FULL);
        }
        return mapper.toDto(confirm(eventId, actorId, existing, now));
    }

    @Transactional
    public void cancel(UUID actorId, UUID eventId) {
        access.lockCitizen(actorId);
        EventEntity event = locks.lock(eventId);
        Instant now = clock.instant();
        locks.requireOpen(event, now);
        if (actorId.equals(event.getOrganizerUserId())) {
            throw conflict(RegistrationConstant.ORGANIZER_CANNOT_LEAVE);
        }
        EventRegistrationEntity registration = registrations.findByEventIdAndUserId(eventId, actorId)
                .filter(capacity::occupies).orElseThrow(() -> conflict(RegistrationConstant.NOT_REGISTERED));
        registration.cancel(now);
    }

    @Transactional
    public RegistrationDto reconfirm(UUID actorId, UUID eventId, long revision) {
        access.lockCitizen(actorId);
        EventEntity event = locks.lock(eventId);
        Instant now = clock.instant();
        locks.requireOpen(event, now);
        EventRegistrationEntity registration = registrations.findByEventIdAndUserId(eventId, actorId)
                .filter(item -> item.getStatus() == RegistrationStatusEnum.PENDING_RECONFIRMATION)
                .filter(item -> Objects.equals(item.getReconfirmationRevision(), revision))
                .orElseThrow(() -> conflict(RegistrationConstant.STALE_RECONFIRMATION));
        registration.reconfirm(now);
        return mapper.toDto(registration);
    }

    private EventRegistrationEntity confirm(UUID eventId, UUID actorId, EventRegistrationEntity existing, Instant now) {
        if (existing == null) {
            return registrations.saveAndFlush(new EventRegistrationEntity(eventId, actorId, now));
        }
        existing.confirm(now);
        return existing;
    }

    private ResponseStatusException conflict(String reason) {
        return new ResponseStatusException(HttpStatus.CONFLICT, reason);
    }
}

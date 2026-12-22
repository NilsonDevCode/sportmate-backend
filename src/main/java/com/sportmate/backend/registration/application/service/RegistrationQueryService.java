package com.sportmate.backend.registration.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.service.EventAccessService;
import com.sportmate.backend.event.application.service.EventLockService;
import com.sportmate.backend.event.domain.model.EventOrganizer;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.registration.application.dto.ParticipantDetailsDto;
import com.sportmate.backend.registration.application.dto.ParticipantDto;
import com.sportmate.backend.registration.application.dto.RegistrationDto;
import com.sportmate.backend.registration.application.dto.RegistrationPageDto;
import com.sportmate.backend.registration.application.mapper.RegistrationMapper;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.registration.infrastructure.persistence.repository.EventRegistrationRepository;
import com.sportmate.backend.registration.infrastructure.persistence.repository.ParticipantDetailsRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class RegistrationQueryService {

    private final EventAccessService access;
    private final EventLockService locks;
    private final EventRegistrationRepository registrations;
    private final RegistrationMapper mapper;
    private final ParticipantDetailsRepository details;
    private final Clock clock;

    public RegistrationQueryService(EventAccessService access, EventLockService locks,
            EventRegistrationRepository registrations, RegistrationMapper mapper, ParticipantDetailsRepository details, Clock clock) {
        this.access = access;
        this.locks = locks;
        this.registrations = registrations;
        this.mapper = mapper;
        this.details = details;
        this.clock = clock;
    }

    @Transactional
    public RegistrationPageDto<ParticipantDto> participants(UUID actorId, UUID eventId, int page, int size) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        EventEntity event = locks.lock(eventId);
        access.requireOwner(actorId, organizer, event);
        Page<EventRegistrationEntity> result = registrations.findAllByEventIdOrderByRegisteredAtAscIdAsc(eventId, paging(page, size));
        return new RegistrationPageDto<>(result.getContent().stream().map(mapper::toParticipant).toList(),
                result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }

    @Transactional
    public RegistrationPageDto<ParticipantDetailsDto> activeParticipants(UUID actorId, UUID eventId, int page, int size) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        EventEntity event = locks.lock(eventId);
        access.requireOwner(actorId, organizer, event);
        return details.list(eventId, actorId, event.isOpen(clock.instant()), paging(page, size));
    }

    @Transactional
    public RegistrationPageDto<RegistrationDto> own(UUID actorId, int page, int size) {
        access.lockCitizen(actorId);
        Page<EventRegistrationEntity> result = registrations.findAllByUserIdOrderByRegisteredAtDescIdAsc(actorId, paging(page, size));
        return new RegistrationPageDto<>(result.getContent().stream().map(mapper::toDto).toList(),
                result.getNumber(), result.getTotalPages(), result.getTotalElements());
    }

    private PageRequest paging(int page, int size) {
        if (page < EventConstant.DEFAULT_PAGE || size < EventConstant.MIN_CAPACITY || size > EventConstant.MAX_PAGE_SIZE) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, EventConstant.INVALID_PAGE);
        }
        return PageRequest.of(page, size);
    }
}

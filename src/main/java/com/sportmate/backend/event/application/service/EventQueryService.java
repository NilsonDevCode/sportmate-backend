package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.dto.EventDto;
import com.sportmate.backend.event.application.dto.EventFilterDto;
import com.sportmate.backend.event.application.dto.EventPageDto;
import com.sportmate.backend.event.application.mapper.EventMapper;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.domain.model.EventOrganizer;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.event.infrastructure.persistence.repository.EventRepository;
import com.sportmate.backend.event.infrastructure.persistence.repository.EventSpecification;
import com.sportmate.backend.townhall.application.dto.MunicipalContextDto;
import com.sportmate.backend.townhall.application.service.MunicipalTerritoryService;
import java.time.Clock;
import java.util.Objects;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventQueryService {

    private final EventRepository events;
    private final EventAccessService access;
    private final MunicipalTerritoryService territory;
    private final EventMapper mapper;
    private final Clock clock;
    private final EventFilterValidationService validation;
    private final EventTemporalService temporal;

    public EventQueryService(EventRepository events, EventAccessService access, MunicipalTerritoryService territory,
            EventMapper mapper, Clock clock, EventFilterValidationService validation, EventTemporalService temporal) {
        this.events = events;
        this.access = access;
        this.territory = territory;
        this.mapper = mapper;
        this.clock = clock;
        this.validation = validation;
        this.temporal = temporal;
    }

    @Transactional
    public EventPageDto list(UUID actorId, EventFilterDto filter) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        EventFilterDto authorized = organizer.type() == EventOrganizerTypeEnum.MUNICIPAL
                ? municipalFilter(actorId, filter) : filter;
        return find(authorized, organizer.townHallId(), null);
    }

    @Transactional
    public EventPageDto listOwn(UUID actorId, int page, int size) {
        return listOwn(actorId, new EventFilterDto(null, null, null, page, size));
    }

    @Transactional
    public EventPageDto listOwn(UUID actorId, EventFilterDto filter) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        if (organizer.type() == EventOrganizerTypeEnum.MUNICIPAL) {
            return find(municipalFilter(actorId, filter), organizer.townHallId(), null);
        }
        return find(filter, null, actorId);
    }

    @Transactional
    public EventDto detail(UUID actorId, UUID eventId) {
        EventOrganizer organizer = access.lockOrganizer(actorId);
        EventEntity event = events.findLockedById(eventId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, EventConstant.NOT_FOUND));
        if (organizer.type() == EventOrganizerTypeEnum.MUNICIPAL) {
            access.requireOwner(actorId, organizer, event);
        }
        event.refreshStatus(clock.instant());
        return mapper.toDto(event);
    }

    private EventFilterDto municipalFilter(UUID actorId, EventFilterDto filter) {
        MunicipalContextDto context = territory.getOwnContext(actorId);
        Long municipalityId = context.townHall().municipalityId();
        Long assigned = context.assignedLocalityId();
        if ((filter.municipalityId() != null && !Objects.equals(municipalityId, filter.municipalityId()))
                || (assigned != null && filter.localityId() != null && !Objects.equals(assigned, filter.localityId()))
                || (filter.organizerType() != null && filter.organizerType() != EventOrganizerTypeEnum.MUNICIPAL)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, EventConstant.FORBIDDEN);
        }
        Long locality = assigned == null ? filter.localityId() : assigned;
        if (locality != null && context.localities().stream().noneMatch(option -> option.id().equals(locality))) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, EventConstant.FORBIDDEN);
        }
        return filter.withMunicipalTerritory(municipalityId, locality);
    }

    private EventPageDto find(EventFilterDto filter, UUID hallId, UUID ownerId) {
        validation.validate(filter);
        temporal.refresh(clock.instant());
        Page<EventEntity> page = events.findAll(EventSpecification.visible(filter, hallId, ownerId, clock.instant()),
                PageRequest.of(filter.page(), filter.size(), Sort.by(Boolean.TRUE.equals(filter.descending()) || (filter.descending() == null && filter.history())
                        ? Sort.Direction.DESC : Sort.Direction.ASC, EventSpecification.STARTS_AT, EventSpecification.ID)));
        return new EventPageDto(page.getContent().stream().map(mapper::toDto).toList(), page.getNumber(),
                page.getTotalPages(), page.getTotalElements());
    }
}

package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.dto.EventBulkDeleteRequestDto;
import com.sportmate.backend.event.domain.enumeration.EventStatusEnum;
import com.sportmate.backend.event.domain.enumeration.EventHistoryScopeEnum;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.domain.model.EventOrganizer;
import com.sportmate.backend.townhall.application.service.MunicipalTerritoryService;
import java.time.Instant;
import com.sportmate.backend.event.infrastructure.persistence.repository.EventRepository;
import java.time.Clock;
import java.time.ZoneOffset;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EventHistoryDeletionService {
    private static final String AUDIT = """
            INSERT INTO event_deletion_audit(event_id, actor_user_id, previous_status, occurred_at)
            VALUES (?, ?, ?, ?)
            """;
    private static final String INVALID_SELECTION = "Selección de eventos no válida";
    private static final String NOT_HISTORICAL = "Solo se pueden eliminar eventos finalizados o cancelados";
    private static final String HISTORICAL = """
            AND ((? AND (status = 'COMPLETED' OR (status IN ('PUBLISHED', 'IN_PROGRESS') AND ends_at <= ?)))
                OR (? AND status = 'CANCELLED')) ORDER BY id
            """;
    private static final String OWN_HISTORY = "SELECT id FROM events WHERE organizer_user_id = ? " + HISTORICAL;
    private static final String HALL_HISTORY = "SELECT id FROM events WHERE town_hall_id = ? AND municipality_id = ? " + HISTORICAL;
    private static final String LOCAL_HISTORY = "SELECT id FROM events WHERE town_hall_id = ? AND municipality_id = ? AND locality_id = ? " + HISTORICAL;
    private final MunicipalTerritoryService territory;
    private final EventAccessService access;
    private final EventLockService locks;
    private final EventRepository events;
    private final JdbcTemplate jdbc;
    private final Clock clock;
    public EventHistoryDeletionService(EventAccessService access, EventLockService locks, EventRepository events,
            JdbcTemplate jdbc, Clock clock, MunicipalTerritoryService territory) {
        this.territory = territory;
        this.access = access; this.locks = locks; this.events = events; this.jdbc = jdbc; this.clock = clock;
    }
    @Transactional
    public void delete(UUID actorId, List<UUID> ids) {
        if (ids == null || ids.isEmpty() || ids.size() > EventBulkDeleteRequestDto.MAX_EVENTS
                || ids.stream().anyMatch(java.util.Objects::isNull) || ids.stream().distinct().count() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_SELECTION);
        }
        var organizer = access.lockOrganizer(actorId);
        var now = clock.instant();
        deleteLocked(actorId, organizer, ids, now);
    }

    @Transactional
    public void clear(UUID actorId, EventHistoryScopeEnum scope) {
        if (scope == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, INVALID_SELECTION);
        }
        var organizer = access.lockOrganizer(actorId);
        var now = clock.instant();
        var date = now.atOffset(ZoneOffset.UTC);
        boolean completed = scope != EventHistoryScopeEnum.CANCELLED;
        boolean cancelled = scope != EventHistoryScopeEnum.COMPLETED;
        List<UUID> ids;
        if (organizer.type() == EventOrganizerTypeEnum.PRIVATE) {
            ids = jdbc.queryForList(OWN_HISTORY, UUID.class, actorId, completed, date, cancelled);
        } else {
            var context = territory.getOwnContext(actorId);
            var municipality = context.townHall().municipalityId();
            var locality = context.assignedLocalityId();
            ids = locality == null
                    ? jdbc.queryForList(HALL_HISTORY, UUID.class, organizer.townHallId(), municipality, completed, date, cancelled)
                    : jdbc.queryForList(LOCAL_HISTORY, UUID.class, organizer.townHallId(), municipality, locality, completed, date, cancelled);
        }
        deleteLocked(actorId, organizer, ids, now);
    }

    private void deleteLocked(UUID actorId, EventOrganizer organizer, List<UUID> ids, Instant now) {
        for (UUID id : ids.stream().sorted().toList()) {
            var event = locks.lock(id);
            access.requireOwner(actorId, organizer, event);
            var status = event.effectiveStatus(now);
            if (status != EventStatusEnum.COMPLETED && status != EventStatusEnum.CANCELLED) {
                throw new ResponseStatusException(HttpStatus.CONFLICT, NOT_HISTORICAL);
            }
            jdbc.update(AUDIT, id, actorId, status.name(), now.atOffset(ZoneOffset.UTC));
            events.delete(event);
        }
        events.flush();
    }
}

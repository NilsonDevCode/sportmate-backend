package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.domain.model.EventOrganizer;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.townhall.application.service.MunicipalTerritoryService;
import com.sportmate.backend.townhall.application.service.TownHallAccountLockService;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Lock order: hall (municipal writes), actor, event. No scope is trusted from clients. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class EventAccessService {

    private static final String MEMBERSHIP_HALL_QUERY = "SELECT town_hall_id FROM town_hall_memberships WHERE user_id = ?";

    private final JdbcTemplate jdbc;
    private final UserRepository users;
    private final TownHallAccountLockService halls;
    private final MunicipalTerritoryService territory;

    public EventAccessService(JdbcTemplate jdbc, UserRepository users, TownHallAccountLockService halls,
            MunicipalTerritoryService territory) {
        this.jdbc = jdbc;
        this.users = users;
        this.halls = halls;
        this.territory = territory;
    }

    public EventOrganizer lockOrganizer(UUID actorId) {
        UUID hallId = jdbc.queryForList(MEMBERSHIP_HALL_QUERY, UUID.class, actorId).stream().findFirst().orElse(null);
        if (hallId != null) {
            halls.lockActiveHall(hallId);
        }
        UserEntity actor = lockEnabledUser(actorId);
        if (actor.getRole() == UserRoleEnum.CITIZEN && hallId == null) {
            return new EventOrganizer(EventOrganizerTypeEnum.PRIVATE, actorId, null);
        }
        if (actor.getRole() == UserRoleEnum.MUNICIPAL_ADMIN && hallId != null) {
            return new EventOrganizer(EventOrganizerTypeEnum.MUNICIPAL, null, hallId);
        }
        throw denied();
    }

    public UserEntity lockCitizen(UUID actorId) {
        UserEntity actor = lockEnabledUser(actorId);
        if (actor.getRole() != UserRoleEnum.CITIZEN) {
            throw denied();
        }
        return actor;
    }

    public void requireOwner(UUID actorId, EventOrganizer organizer, EventEntity event) {
        if (organizer.type() != event.getOrganizerType()) {
            throw denied();
        }
        if (organizer.type() == EventOrganizerTypeEnum.PRIVATE) {
            if (!Objects.equals(actorId, event.getOrganizerUserId())) {
                throw denied();
            }
        } else {
            if (!Objects.equals(organizer.townHallId(), event.getTownHallId())) {
                throw denied();
            }
            territory.requireManagementAccess(actorId, event.getTownHallId(), event.getMunicipalityId(), event.getLocalityId());
        }
    }

    public void requireDestination(UUID actorId, EventOrganizer organizer, Long municipalityId, Long localityId) {
        if (organizer.type() == EventOrganizerTypeEnum.MUNICIPAL) {
            territory.requireManagementAccess(actorId, organizer.townHallId(), municipalityId, localityId);
        }
    }

    private UserEntity lockEnabledUser(UUID actorId) {
        return users.findLockedById(actorId).filter(UserEntity::isEnabled).orElseThrow(this::denied);
    }

    private ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, EventConstant.FORBIDDEN);
    }
}

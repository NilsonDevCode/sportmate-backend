package com.sportmate.backend.townhall.application.service;

import com.sportmate.backend.townhall.application.constant.TownHallAdministrationConstant;
import com.sportmate.backend.townhall.application.dto.MunicipalContextDto;
import com.sportmate.backend.townhall.application.dto.MunicipalLocalityDto;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallMembershipEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallRepository;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Resolves the actor's current authorization from persistence, never from client input. */
@Service
public class MunicipalTerritoryService {

    private final TownHallMembershipRepository memberships;
    private final TownHallRepository townHalls;
    private final UserRepository users;

    public MunicipalTerritoryService(TownHallMembershipRepository memberships,
            TownHallRepository townHalls, UserRepository users) {
        this.memberships = memberships;
        this.townHalls = townHalls;
        this.users = users;
    }

    @Transactional(readOnly = TownHallAdministrationConstant.READ_ONLY_TRANSACTION)
    public MunicipalContextDto getOwnContext(UUID userId) {
        TownHallMembershipEntity membership = requireActiveMembership(userId);
        TownHallDto hall = townHalls.findDetailsById(membership.getTownHallId())
                .filter(TownHallDto::active).orElseThrow(this::denied);
        return new MunicipalContextDto(hall, membership.getManagementScope(),
                membership.getLocalityId(), listAuthorizedLocalities(membership));
    }

    /** Future event writes must call this inside their transaction using stored event territory.
     * Locks the actor to serialize scope changes; null locality is municipal-wide only. */
    @Transactional(propagation = Propagation.MANDATORY)
    public void requireManagementAccess(UUID actorId, UUID townHallId, Long municipalityId, Long localityId) {
        users.findLockedById(actorId).orElseThrow(this::denied);
        TownHallMembershipEntity membership = requireActiveMembership(actorId);
        if (!Objects.equals(townHallId, membership.getTownHallId())
                || !Objects.equals(municipalityId, membership.getMunicipalityId())) {
            throw outsideTerritory();
        }
        validateLocalityAccess(membership, localityId);
    }

    /** Used by local provisioning; the database independently enforces the same constraints. */
    public void validateAssignment(Long municipalityId, MunicipalManagementScopeEnum scope, Long localityId) {
        if (scope == null || (scope == MunicipalManagementScopeEnum.MUNICIPALITY && localityId != null)
                || (scope == MunicipalManagementScopeEnum.LOCALITY && localityId == null)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, TownHallAdministrationConstant.INVALID_SCOPE);
        }
        if (localityId != null && townHalls.findMunicipalLocality(municipalityId, localityId).isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, TownHallAdministrationConstant.INVALID_SCOPE);
        }
    }

    private TownHallMembershipEntity requireActiveMembership(UUID actorId) {
        users.findById(actorId).filter(user -> user.isEnabled() && user.getRole() == UserRoleEnum.MUNICIPAL_ADMIN
                && user.getMunicipalAccessState() == MunicipalAccessStateEnum.READY).orElseThrow(this::denied);
        return memberships.findActiveByUserId(actorId).orElseThrow(this::denied);
    }

    private List<MunicipalLocalityDto> listAuthorizedLocalities(TownHallMembershipEntity membership) {
        if (membership.getManagementScope() == MunicipalManagementScopeEnum.MUNICIPALITY) {
            return townHalls.listMunicipalLocalities(membership.getMunicipalityId());
        }
        return List.of(townHalls.findMunicipalLocality(membership.getMunicipalityId(), membership.getLocalityId())
                .orElseThrow(this::denied));
    }

    private void validateLocalityAccess(TownHallMembershipEntity membership, Long localityId) {
        if (membership.getManagementScope() == MunicipalManagementScopeEnum.LOCALITY
                && !Objects.equals(membership.getLocalityId(), localityId)) {
            throw outsideTerritory();
        }
        if (localityId != null && townHalls.findMunicipalLocality(membership.getMunicipalityId(), localityId).isEmpty()) {
            throw outsideTerritory();
        }
    }

    private ResponseStatusException denied() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, TownHallAdministrationConstant.NO_ACCESS);
    }

    private ResponseStatusException outsideTerritory() {
        return new ResponseStatusException(HttpStatus.FORBIDDEN, TownHallAdministrationConstant.OUTSIDE_TERRITORY);
    }
}

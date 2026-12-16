package com.sportmate.backend.townhall.application.service;

import com.sportmate.backend.townhall.application.constant.TownHallAdministrationConstant;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallMembershipEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallRepository;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Operator writes always lock the hall before locking its staff. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class TownHallAccountLockService {

    private final TownHallRepository halls;
    private final TownHallMembershipRepository memberships;
    private final UserRepository users;

    public TownHallAccountLockService(TownHallRepository halls, TownHallMembershipRepository memberships,
            UserRepository users) {
        this.halls = halls;
        this.memberships = memberships;
        this.users = users;
    }

    public TownHallEntity lockActiveHall(UUID hallId) {
        TownHallEntity hall = halls.findLockedById(hallId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, TownHallAdministrationConstant.HALL_NOT_FOUND));
        if (!hall.isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, TownHallAdministrationConstant.HALL_INACTIVE);
        }
        return hall;
    }

    public UserEntity lockStaff(UUID hallId, UUID userId) {
        UserEntity user = users.findLockedById(userId).orElseThrow(this::staffNotFound);
        if (user.getRole() != UserRoleEnum.MUNICIPAL_ADMIN) {
            throw staffNotFound();
        }
        requireMembership(hallId, userId);
        return user;
    }

    public TownHallMembershipEntity requireMembership(UUID hallId, UUID userId) {
        TownHallMembershipEntity membership = memberships.findByUserId(userId).orElseThrow(this::staffNotFound);
        if (!hallId.equals(membership.getTownHallId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, TownHallAdministrationConstant.HALL_MISMATCH);
        }
        return membership;
    }

    private ResponseStatusException staffNotFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, TownHallAdministrationConstant.STAFF_NOT_FOUND);
    }
}

package com.sportmate.backend.operator.application.service;

import com.sportmate.backend.auth.application.service.AuthSessionService;
import com.sportmate.backend.auth.infrastructure.persistence.repository.MunicipalAuthRepository;
import com.sportmate.backend.event.application.service.EventLifecycleService;
import com.sportmate.backend.operator.application.constant.OperatorConstant;
import com.sportmate.backend.townhall.application.service.MunicipalStaffAdministrationService;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class OperatorAccountService {

    private final UserRepository users;
    private final TownHallMembershipRepository memberships;
    private final MunicipalStaffAdministrationService staff;
    private final AuthSessionService sessions;
    private final MunicipalAuthRepository municipalAuthentication;
    private final EventLifecycleService events;
    private final Clock clock;

    public OperatorAccountService(UserRepository users, TownHallMembershipRepository memberships,
            MunicipalStaffAdministrationService staff, AuthSessionService sessions,
            MunicipalAuthRepository municipalAuthentication, EventLifecycleService events, Clock clock) {
        this.users = users;
        this.memberships = memberships;
        this.staff = staff;
        this.sessions = sessions;
        this.municipalAuthentication = municipalAuthentication;
        this.events = events;
        this.clock = clock;
    }

    public void disable(UUID userId) {
        var membership = memberships.findByUserId(userId);
        if (membership.isPresent()) {
            // Follow the existing hall -> user lock order for municipal writes.
            staff.disable(membership.get().getTownHallId(), userId);
            return;
        }
        disableCitizen(userId);
    }

    public void revokeSessions(UUID userId) {
        UserEntity user = users.findLockedById(userId).orElseThrow(this::notFound);
        if (user.getRole() == UserRoleEnum.MUNICIPAL_ADMIN) {
            municipalAuthentication.clearChallenge(userId);
        }
        sessions.logoutAll(userId);
    }

    private void disableCitizen(UUID userId) {
        UserEntity user = users.findLockedById(userId).orElseThrow(this::notFound);
        if (user.getRole() != UserRoleEnum.CITIZEN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, OperatorConstant.ACCOUNT_NOT_FOUND);
        }
        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, OperatorConstant.ACCOUNT_DISABLED);
        }
        events.beforeCitizenDeletion(userId);
        user.disableCitizenAccount(clock.instant());
        sessions.logoutAll(userId);
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, OperatorConstant.ACCOUNT_NOT_FOUND);
    }
}

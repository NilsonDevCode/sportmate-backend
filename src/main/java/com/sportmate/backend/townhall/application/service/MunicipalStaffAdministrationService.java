package com.sportmate.backend.townhall.application.service;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import com.sportmate.backend.auth.application.service.AuthSessionService;
import com.sportmate.backend.auth.infrastructure.persistence.repository.MunicipalAuthRepository;
import com.sportmate.backend.auth.infrastructure.security.service.TemporaryPasswordService;
import com.sportmate.backend.event.application.service.EventLifecycleService;
import com.sportmate.backend.townhall.application.constant.TownHallAdministrationConstant;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffProvisionDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffRequestDto;
import com.sportmate.backend.townhall.application.mapper.MunicipalStaffMapper;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallMembershipEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import jakarta.validation.Validator;
import java.time.Clock;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.hibernate.exception.ConstraintViolationException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Trusted local operator operations. Never expose these methods via a REST controller. */
@Service
public class MunicipalStaffAdministrationService {

    private final TownHallAccountLockService locks;
    private final MunicipalTerritoryService territory;
    private final TownHallMembershipRepository memberships;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final TemporaryPasswordService passwords;
    private final MunicipalStaffMapper mapper;
    private final Validator validator;
    private final AuthSessionService sessions;
    private final MunicipalAuthRepository authentication;
    private final Clock clock;
    private final EventLifecycleService events;

    public MunicipalStaffAdministrationService(TownHallAccountLockService locks,
            MunicipalTerritoryService territory, TownHallMembershipRepository memberships,
            UserRepository users, PasswordEncoder passwordEncoder, TemporaryPasswordService passwords,
            MunicipalStaffMapper mapper, Validator validator, AuthSessionService sessions,
            MunicipalAuthRepository authentication, Clock clock, EventLifecycleService events) {
        this.locks = locks;
        this.territory = territory;
        this.memberships = memberships;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.passwords = passwords;
        this.mapper = mapper;
        this.validator = validator;
        this.sessions = sessions;
        this.authentication = authentication;
        this.clock = clock;
        this.events = events;
    }

    @Transactional
    public MunicipalStaffProvisionDto create(UUID hallId, MunicipalStaffRequestDto request) {
        TownHallEntity hall = locks.lockActiveHall(hallId);
        MunicipalStaffRequestDto input = validate(hall, request);
        requireEmailAvailable(input.email(), null);
        String temporary = passwords.generate();
        UserEntity user = persist(UserEntity.createMunicipal(input.email(), passwordEncoder.encode(temporary),
                input.firstName(), input.lastName(), clock.instant()));
        TownHallMembershipEntity membership = memberships.saveAndFlush(new TownHallMembershipEntity(
                user.getId(), hallId, hall.getMunicipalityId(), input.managementScope(), input.localityId(), clock.instant()));
        return new MunicipalStaffProvisionDto(mapper.toDto(user, membership), temporary);
    }

    @Transactional
    public MunicipalStaffDto update(UUID hallId, UUID userId, MunicipalStaffRequestDto request) {
        TownHallEntity hall = locks.lockActiveHall(hallId);
        UserEntity user = locks.lockStaff(hallId, userId);
        requireEnabled(user);
        MunicipalStaffRequestDto input = validate(hall, request);
        requireEmailAvailable(input.email(), userId);
        TownHallMembershipEntity membership = locks.requireMembership(hallId, userId);
        updateStaff(user, membership, input);
        return mapper.toDto(user, membership);
    }

    @Transactional(readOnly = TownHallAdministrationConstant.READ_ONLY_TRANSACTION)
    public List<MunicipalStaffDto> list(UUID hallId) {
        return memberships.findAllByTownHallIdOrderByUserId(hallId).stream()
                .map(membership -> mapper.toDto(users.findById(membership.getUserId()).orElseThrow(), membership))
                .toList();
    }

    @Transactional
    public void disable(UUID hallId, UUID userId) {
        locks.lockActiveHall(hallId);
        UserEntity user = locks.lockStaff(hallId, userId);
        requireEnabled(user);
        user.disableMunicipalAccount(clock.instant());
        invalidateAuthentication(userId);
    }

    @Transactional
    public void delete(UUID hallId, UUID userId) {
        locks.lockActiveHall(hallId);
        UserEntity user = locks.lockStaff(hallId, userId);
        deleteStaff(user);
    }

    /** Keep historical institution identity; retire every associated account atomically. */
    @Transactional
    public void retireTownHall(UUID hallId) {
        TownHallEntity hall = locks.lockActiveHall(hallId);
        memberships.findAllByTownHallIdOrderByUserId(hallId).forEach(membership ->
                deleteStaff(locks.lockStaff(hallId, membership.getUserId())));
        events.beforeTownHallRetirement(hallId);
        hall.retire(clock.instant());
    }

    private void updateStaff(UserEntity user, TownHallMembershipEntity membership, MunicipalStaffRequestDto input) {
        user.updateMunicipalIdentity(input.email(), input.firstName(), input.lastName(), clock.instant());
        membership.changeScope(input.managementScope(), input.localityId(), clock.instant());
        persist(user);
        // Preserve the verified authenticator, but revoke sessions and pending challenges.
        authentication.clearChallenge(user.getId());
        sessions.logoutAll(user.getId());
    }

    private MunicipalStaffRequestDto validate(TownHallEntity hall, MunicipalStaffRequestDto request) {
        if (request == null || request.email() == null || request.firstName() == null || request.lastName() == null) {
            throw invalidStaff();
        }
        MunicipalStaffRequestDto normalized = new MunicipalStaffRequestDto(
                request.email().strip().toLowerCase(Locale.ROOT), request.firstName().strip(),
                request.lastName().strip(), request.managementScope(), request.localityId());
        if (!validator.validate(normalized).isEmpty()) {
            throw invalidStaff();
        }
        territory.validateAssignment(hall.getMunicipalityId(), normalized.managementScope(), normalized.localityId());
        return normalized;
    }

    private void requireEmailAvailable(String email, UUID currentId) {
        if (users.findByEmail(email).filter(user -> !user.getId().equals(currentId)).isPresent()) {
            throw duplicateEmail();
        }
    }

    private UserEntity persist(UserEntity user) {
        try {
            return users.saveAndFlush(user);
        } catch (DataIntegrityViolationException exception) {
            if (isDuplicateEmail(exception)) {
                throw duplicateEmail();
            }
            throw exception;
        }
    }

    private boolean isDuplicateEmail(Throwable failure) {
        for (Throwable cause = failure; cause != null; cause = cause.getCause()) {
            if (cause instanceof ConstraintViolationException violation
                    && UserSchemaConstant.UNIQUE_EMAIL_CONSTRAINT.equals(violation.getConstraintName())) {
                return Boolean.TRUE;
            }
        }
        return Boolean.FALSE;
    }

    private void requireEnabled(UserEntity user) {
        if (!user.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, TownHallAdministrationConstant.NO_ACCESS);
        }
    }

    private void invalidateAuthentication(UUID userId) {
        authentication.reset(userId);
        sessions.logoutAll(userId);
    }

    private void deleteStaff(UserEntity user) {
        // Municipal events belong to the institution, not the worker.
        users.delete(user);
        users.flush();
    }

    private ResponseStatusException invalidStaff() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, TownHallAdministrationConstant.INVALID_STAFF);
    }

    private ResponseStatusException duplicateEmail() {
        return new ResponseStatusException(HttpStatus.CONFLICT, AuthCredentialConstant.EMAIL_ALREADY_REGISTERED_MESSAGE);
    }
}

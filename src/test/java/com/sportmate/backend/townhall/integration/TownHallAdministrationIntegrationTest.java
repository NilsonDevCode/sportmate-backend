package com.sportmate.backend.townhall.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.townhall.application.dto.MunicipalContextDto;
import com.sportmate.backend.townhall.application.dto.MunicipalLocalityDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffProvisionDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffRequestDto;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.application.service.MunicipalStaffAdministrationService;
import com.sportmate.backend.townhall.application.service.MunicipalTerritoryService;
import com.sportmate.backend.townhall.application.service.TownHallRegistrationService;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Exercises operator provisioning and territorial policy against real PostgreSQL. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
@Transactional
class TownHallAdministrationIntegrationTest {

    private static final long ELCHE_ID = 3065L;
    private static final long ALICANTE_ID = 3014L;
    private static final long ALTET_ID = 3065000400L;
    private static final long CARRUS_ID = 3065000800L;
    private static final long ALICANTE_LOCALITY_ID = 3014000200L;
    private static final String EMAIL = "staff@example.test";
    private static final String OTHER_EMAIL = "other-staff@example.test";
    private static final String FIRST_NAME = "Test";
    private static final String LAST_NAME = "Staff";
    private static final String REPLACEMENT_PASSWORD = "FixturePassword123!";
    private static final int TWO_STAFF = 2;

    private final TownHallRegistrationService townHalls;
    private final MunicipalStaffAdministrationService staff;
    private final MunicipalTerritoryService territory;
    private final TownHallMembershipRepository memberships;
    private final UserRepository users;
    private final PasswordEncoder passwords;
    private final Clock clock;

    @Autowired
    TownHallAdministrationIntegrationTest(TownHallRegistrationService townHalls,
            MunicipalStaffAdministrationService staff, MunicipalTerritoryService territory,
            TownHallMembershipRepository memberships, UserRepository users, PasswordEncoder passwords, Clock clock) {
        this.townHalls = townHalls;
        this.staff = staff;
        this.territory = territory;
        this.memberships = memberships;
        this.users = users;
        this.passwords = passwords;
        this.clock = clock;
    }

    @Test
    void createsMunicipalAccountAndMembershipWithTemporaryPassword() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        MunicipalStaffProvisionDto created = staff.create(hall.id(), localRequest(EMAIL, ALTET_ID));
        UserEntity user = users.findById(created.staff().userId()).orElseThrow();
        assertEquals(UserRoleEnum.MUNICIPAL_ADMIN, user.getRole());
        assertEquals(MunicipalAccessStateEnum.PASSWORD_CHANGE_REQUIRED, user.getMunicipalAccessState());
        assertTrue(passwords.matches(created.temporaryPassword(), user.getPasswordHash()));
        assertFalse(created.toString().contains(created.temporaryPassword()));
        assertEquals(hall.id(), created.staff().townHallId());
        assertEquals(ALTET_ID, created.staff().localityId().longValue());
        assertEquals(created.staff(), staff.list(hall.id()).getFirst());
    }

    @Test
    void rejectsLocalityOutsideMunicipalTerritoryBeforeCreatingAccount() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> staff.create(hall.id(), localRequest(EMAIL, ALICANTE_LOCALITY_ID)));
        assertEquals(HttpStatus.BAD_REQUEST, failure.getStatusCode());
        assertFalse(users.existsByEmail(EMAIL));
        assertTrue(staff.list(hall.id()).isEmpty());
    }

    @Test
    void rejectsLocalScopeWithoutLocality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> staff.create(hall.id(), localRequest(EMAIL, null)));
        assertEquals(HttpStatus.BAD_REQUEST, failure.getStatusCode());
    }

    @Test
    void rejectsEmailAlreadyUsedByCitizen() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        users.saveAndFlush(new UserEntity(EMAIL, passwords.encode(REPLACEMENT_PASSWORD),
                FIRST_NAME, LAST_NAME, ELCHE_ID, null, null, clock.instant()));
        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> staff.create(hall.id(), generalRequest(EMAIL)));
        assertEquals(HttpStatus.CONFLICT, failure.getStatusCode());
        assertTrue(staff.list(hall.id()).isEmpty());
    }

    @Test
    void permitsSeveralStaffMembersWithDifferentScopes() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        staff.create(hall.id(), generalRequest(EMAIL));
        staff.create(hall.id(), localRequest(OTHER_EMAIL, ALTET_ID));
        assertEquals(TWO_STAFF, staff.list(hall.id()).size());
    }

    @Test
    void generalAdministratorCanManageAllLocalitiesInOwnMunicipality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID actorId = ready(staff.create(hall.id(), generalRequest(EMAIL)));
        MunicipalContextDto context = territory.getOwnContext(actorId);
        assertTrue(context.localities().stream().map(MunicipalLocalityDto::id).anyMatch(id -> id == ALTET_ID));
        assertTrue(context.localities().stream().map(MunicipalLocalityDto::id).anyMatch(id -> id == CARRUS_ID));
        assertDoesNotThrow(() -> territory.requireManagementAccess(actorId, hall.id(), ELCHE_ID, null));
        assertDoesNotThrow(() -> territory.requireManagementAccess(actorId, hall.id(), ELCHE_ID, ALTET_ID));
        assertDoesNotThrow(() -> territory.requireManagementAccess(actorId, hall.id(), ELCHE_ID, CARRUS_ID));
    }

    @Test
    void generalAdministratorCannotManageAnotherTownHall() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        TownHallDto other = townHalls.register(ALICANTE_ID);
        UUID actorId = ready(staff.create(hall.id(), generalRequest(EMAIL)));
        assertForbidden(actorId, other.id(), ALICANTE_ID, ALICANTE_LOCALITY_ID);
    }

    @Test
    void generalAdministratorCannotSpoofLocalityFromAnotherMunicipality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID actorId = ready(staff.create(hall.id(), generalRequest(EMAIL)));
        assertForbidden(actorId, hall.id(), ELCHE_ID, ALICANTE_LOCALITY_ID);
    }

    @Test
    void localAdministratorCanManageOnlyAssignedLocality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID actorId = ready(staff.create(hall.id(), localRequest(EMAIL, ALTET_ID)));
        assertDoesNotThrow(() -> territory.requireManagementAccess(actorId, hall.id(), ELCHE_ID, ALTET_ID));
        assertForbidden(actorId, hall.id(), ELCHE_ID, CARRUS_ID);
    }

    @Test
    void localAdministratorCannotRequestMunicipalityWideManagement() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID actorId = ready(staff.create(hall.id(), localRequest(EMAIL, ALTET_ID)));
        assertForbidden(actorId, hall.id(), ELCHE_ID, null);
    }

    @Test
    void pendingMunicipalAccountCannotAccessManagementContext() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID actorId = staff.create(hall.id(), generalRequest(EMAIL)).staff().userId();
        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> territory.getOwnContext(actorId));
        assertEquals(HttpStatus.FORBIDDEN, failure.getStatusCode());
    }

    @Test
    void disablingStaffPreventsManagementAndDoesNotReactivateAccount() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID actorId = ready(staff.create(hall.id(), generalRequest(EMAIL)));
        staff.disable(hall.id(), actorId);
        assertFalse(users.findById(actorId).orElseThrow().isEnabled());
        assertForbidden(actorId, hall.id(), ELCHE_ID, ALTET_ID);
    }

    @Test
    void permanentStaffDeletionAllowsNewAccountWithNewIdentity() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID firstId = staff.create(hall.id(), generalRequest(EMAIL)).staff().userId();
        staff.delete(hall.id(), firstId);
        assertTrue(users.findById(firstId).isEmpty());
        assertTrue(memberships.findByUserId(firstId).isEmpty());
        UUID nextId = staff.create(hall.id(), localRequest(EMAIL, ALTET_ID)).staff().userId();
        assertNotEquals(firstId, nextId);
    }

    @Test
    void retirementDoesNotPermitNewStaffForOldInstitution() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID firstId = staff.create(hall.id(), generalRequest(EMAIL)).staff().userId();
        staff.create(hall.id(), localRequest(OTHER_EMAIL, ALTET_ID));
        staff.retireTownHall(hall.id());
        assertTrue(users.findById(firstId).isEmpty());
        assertTrue(staff.list(hall.id()).isEmpty());
        assertFalse(townHalls.getDetails(hall.id()).active());
        TownHallDto replacement = townHalls.register(ELCHE_ID);
        assertNotEquals(hall.id(), replacement.id());
        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> staff.create(hall.id(), generalRequest(EMAIL)));
        assertEquals(HttpStatus.CONFLICT, failure.getStatusCode());
    }

    private UUID ready(MunicipalStaffProvisionDto provision) {
        // These service-level fixtures bypass TOTP; the HTTP suite verifies real authentication.
        UserEntity user = users.findById(provision.staff().userId()).orElseThrow();
        user.completeMunicipalPasswordChange(passwords.encode(REPLACEMENT_PASSWORD), clock.instant());
        user.completeMunicipalMfaEnrollment(clock.instant());
        users.flush();
        return user.getId();
    }

    private void assertForbidden(UUID actorId, UUID hallId, Long municipalityId, Long localityId) {
        ResponseStatusException failure = assertThrows(ResponseStatusException.class,
                () -> territory.requireManagementAccess(actorId, hallId, municipalityId, localityId));
        assertEquals(HttpStatus.FORBIDDEN, failure.getStatusCode());
    }

    private MunicipalStaffRequestDto generalRequest(String email) {
        return new MunicipalStaffRequestDto(email, FIRST_NAME, LAST_NAME,
                MunicipalManagementScopeEnum.MUNICIPALITY, null);
    }

    private MunicipalStaffRequestDto localRequest(String email, Long localityId) {
        return new MunicipalStaffRequestDto(email, FIRST_NAME, LAST_NAME,
                MunicipalManagementScopeEnum.LOCALITY, localityId);
    }
}

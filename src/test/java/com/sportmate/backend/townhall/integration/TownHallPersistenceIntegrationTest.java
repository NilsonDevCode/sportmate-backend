package com.sportmate.backend.townhall.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.application.service.TownHallRegistrationService;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallMembershipEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Verifies the municipal model against real PostgreSQL and the INE catalogue. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
@Transactional
class TownHallPersistenceIntegrationTest {

    private static final long ELCHE_ID = 3065L;
    private static final long ALICANTE_ID = 3014L;
    private static final long EL_ALTET_ID = 3065000400L;
    private static final long CARRUS_ID = 3065000800L;
    private static final long ALICANTE_LOCALITY_ID = 3014000200L;
    private static final long UNKNOWN_LOCALITY_ID = Long.MAX_VALUE;
    private static final long UNKNOWN_MUNICIPALITY_ID = Long.MAX_VALUE;
    private static final String ELCHE_CODE = "03065";
    private static final String ELCHE_NAME = "Elx/Elche";
    private static final String EMAIL = "municipal-fixture@example.test";
    private static final String OTHER_EMAIL = "other-municipal-fixture@example.test";
    private static final String FIRST_NAME = "Test";
    private static final String LAST_NAME = "Municipal";
    private static final String PASSWORD = "TestOnlyPassword!";
    private static final String RETIRE_SQL = "UPDATE town_halls SET active = FALSE WHERE id = ?";
    private static final String INSERT_HALL_SQL = """
            INSERT INTO town_halls (id, municipality_id, active, created_at, updated_at)
            VALUES (?, ?, TRUE, CURRENT_TIMESTAMP, CURRENT_TIMESTAMP)
            """;

    private final TownHallRegistrationService townHalls;
    private final TownHallMembershipRepository memberships;
    private final UserRepository users;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;
    private final JdbcTemplate jdbc;

    @Autowired
    TownHallPersistenceIntegrationTest(TownHallRegistrationService townHalls,
            TownHallMembershipRepository memberships, UserRepository users,
            PasswordEncoder passwordEncoder, Clock clock, JdbcTemplate jdbc) {
        this.townHalls = townHalls;
        this.memberships = memberships;
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
        this.jdbc = jdbc;
    }

    @Test
    void registersTownHallUsingOfficialMunicipality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        assertEquals(ELCHE_ID, hall.municipalityId().longValue());
        assertEquals(ELCHE_CODE, hall.municipalityCode());
        assertEquals(ELCHE_NAME, hall.municipalityName());
        assertTrue(hall.active());
        assertEquals(hall, townHalls.getDetails(hall.id()));
        assertTrue(townHalls.listActive().contains(hall));
    }

    @Test
    void rejectsUnknownMunicipality() {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> townHalls.register(UNKNOWN_MUNICIPALITY_ID));
        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void rejectsDuplicateActiveTownHall() {
        townHalls.register(ELCHE_ID);
        ResponseStatusException exception = assertThrows(ResponseStatusException.class,
                () -> townHalls.register(ELCHE_ID));
        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
    }

    @Test
    void databaseRejectsDuplicateActiveMunicipality() {
        townHalls.register(ELCHE_ID);
        assertThrows(DataIntegrityViolationException.class,
                () -> jdbc.update(INSERT_HALL_SQL, UUID.randomUUID(), ELCHE_ID));
    }

    @Test
    void retiredInstitutionIsNotActiveAndNewRegistrationUsesNewId() {
        TownHallDto retired = townHalls.register(ELCHE_ID);
        jdbc.update(RETIRE_SQL, retired.id());
        TownHallDto replacement = townHalls.register(ELCHE_ID);
        assertNotEquals(retired.id(), replacement.id());
        assertFalse(townHalls.getDetails(retired.id()).active());
        assertTrue(townHalls.listActive().contains(replacement));
        assertTrue(townHalls.listAll().contains(townHalls.getDetails(retired.id())));
    }

    @Test
    void permitsMultipleMunicipalUsersInSameInstitution() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UserEntity first = municipalUser(EMAIL);
        UserEntity second = municipalUser(OTHER_EMAIL);
        associate(first.getId(), hall);
        associate(second.getId(), hall);
        assertEquals(hall.id(), memberships.findByUserId(first.getId()).orElseThrow().getTownHallId());
        assertEquals(hall.id(), memberships.findByUserId(second.getId()).orElseThrow().getTownHallId());
    }

    @Test
    void rejectsMembershipForCitizenAtDatabaseLevel() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UserEntity citizen = users.saveAndFlush(new UserEntity(EMAIL, passwordEncoder.encode(PASSWORD),
                FIRST_NAME, LAST_NAME, ELCHE_ID, null, null, clock.instant()));
        assertThrows(DataIntegrityViolationException.class, () -> associate(citizen.getId(), hall));
    }

    @Test
    void rejectsSecondMembershipForSameMunicipalUser() {
        TownHallDto first = townHalls.register(ELCHE_ID);
        TownHallDto second = townHalls.register(ALICANTE_ID);
        UUID userId = municipalUser(EMAIL).getId();
        associate(userId, first);
        assertThrows(DataIntegrityViolationException.class, () -> associate(userId, second));
    }

    @Test
    void persistsMunicipalityScopeWithoutLocality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID userId = municipalUser(EMAIL).getId();
        associate(userId, hall);
        TownHallMembershipEntity membership = memberships.findByUserId(userId).orElseThrow();
        assertEquals(ELCHE_ID, membership.getMunicipalityId().longValue());
        assertEquals(MunicipalManagementScopeEnum.MUNICIPALITY, membership.getManagementScope());
        assertNull(membership.getLocalityId());
    }

    @Test
    void permitsDifferentLocalScopesWithinSameTownHall() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID firstId = municipalUser(EMAIL).getId();
        UUID secondId = municipalUser(OTHER_EMAIL).getId();
        associateLocality(firstId, hall, EL_ALTET_ID);
        associateLocality(secondId, hall, CARRUS_ID);
        TownHallMembershipEntity first = memberships.findByUserId(firstId).orElseThrow();
        TownHallMembershipEntity second = memberships.findByUserId(secondId).orElseThrow();
        assertEquals(hall.id(), first.getTownHallId());
        assertEquals(hall.id(), second.getTownHallId());
        assertEquals(MunicipalManagementScopeEnum.LOCALITY, first.getManagementScope());
        assertEquals(MunicipalManagementScopeEnum.LOCALITY, second.getManagementScope());
        assertEquals(EL_ALTET_ID, first.getLocalityId().longValue());
        assertEquals(CARRUS_ID, second.getLocalityId().longValue());
    }

    @Test
    void rejectsLocalScopeWithoutLocality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID userId = municipalUser(EMAIL).getId();
        assertThrows(DataIntegrityViolationException.class,
                () -> associateLocality(userId, hall, null));
    }

    @Test
    void rejectsMunicipalityScopeWithLocality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID userId = municipalUser(EMAIL).getId();
        assertThrows(DataIntegrityViolationException.class, () -> memberships.saveAndFlush(
                new TownHallMembershipEntity(userId, hall.id(), hall.municipalityId(),
                        MunicipalManagementScopeEnum.MUNICIPALITY, EL_ALTET_ID, clock.instant())));
    }

    @Test
    void rejectsLocalityFromAnotherMunicipality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID userId = municipalUser(EMAIL).getId();
        assertThrows(DataIntegrityViolationException.class,
                () -> associateLocality(userId, hall, ALICANTE_LOCALITY_ID));
    }

    @Test
    void rejectsMunicipalityDifferentFromTownHallMunicipality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID userId = municipalUser(EMAIL).getId();
        assertThrows(DataIntegrityViolationException.class, () -> memberships.saveAndFlush(
                new TownHallMembershipEntity(userId, hall.id(), ALICANTE_ID,
                        MunicipalManagementScopeEnum.LOCALITY, ALICANTE_LOCALITY_ID, clock.instant())));
    }

    @Test
    void rejectsUnknownLocality() {
        TownHallDto hall = townHalls.register(ELCHE_ID);
        UUID userId = municipalUser(EMAIL).getId();
        assertThrows(DataIntegrityViolationException.class,
                () -> associateLocality(userId, hall, UNKNOWN_LOCALITY_ID));
    }

    private UserEntity municipalUser(String email) {
        return users.saveAndFlush(UserEntity.createMunicipal(email, passwordEncoder.encode(PASSWORD),
                FIRST_NAME, LAST_NAME, clock.instant()));
    }

    private void associate(UUID userId, TownHallDto hall) {
        memberships.saveAndFlush(new TownHallMembershipEntity(userId, hall.id(), hall.municipalityId(),
                MunicipalManagementScopeEnum.MUNICIPALITY, null, clock.instant()));
    }

    private void associateLocality(UUID userId, TownHallDto hall, Long localityId) {
        memberships.saveAndFlush(new TownHallMembershipEntity(userId, hall.id(), hall.municipalityId(),
                MunicipalManagementScopeEnum.LOCALITY, localityId, clock.instant()));
    }
}

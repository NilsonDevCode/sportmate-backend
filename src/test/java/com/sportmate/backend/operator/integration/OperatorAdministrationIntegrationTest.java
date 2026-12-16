package com.sportmate.backend.operator.integration;

import com.sportmate.backend.auth.application.dto.AuthTokenResponseDto;
import com.sportmate.backend.auth.application.dto.RegisterRequestDto;
import com.sportmate.backend.auth.application.service.AuthSessionService;
import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.operator.application.constant.OperatorConstant;
import com.sportmate.backend.operator.application.dto.OperatorAuditDto;
import com.sportmate.backend.operator.application.service.OperatorAdministrationService;
import com.sportmate.backend.operator.application.service.OperatorAuditService;
import com.sportmate.backend.operator.domain.enumeration.OperatorActionEnum;
import com.sportmate.backend.operator.domain.enumeration.OperatorOutcomeEnum;
import com.sportmate.backend.operator.presentation.terminal.OperatorRunner;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffProvisionDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffRequestDto;
import com.sportmate.backend.townhall.application.dto.TownHallDto;
import com.sportmate.backend.townhall.application.service.TownHallRegistrationService;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.NONE)
@ActiveProfiles({TestcontainersConfiguration.TEST_PROFILE, OperatorConstant.PROFILE})
@Import(TestcontainersConfiguration.class)
class OperatorAdministrationIntegrationTest {

    private static final long ELCHE = 3065L;
    private static final long ALTET = 3065000400L;
    private static final long INVALID_MUNICIPALITY = Long.MAX_VALUE;
    private static final long SPORT_COUNT = 69L;
    private static final long ONE = 1L;
    private static final long ZERO = 0L;
    private static final int PAGE = 0;
    private static final int INVALID_TARGET_LENGTH = 65;
    private static final String OVERSIZED_TARGET_PART = "x";
    private static final String EMAIL = "operator-fixture@example.test";
    private static final String PASSWORD = "FixturePassword123!";
    private static final String FIRST_NAME = "Test";
    private static final String LAST_NAME = "Operator";
    private static final String POSTAL = "03195";
    private static final String DATABASE = "sportmate_test";
    private static final String DATABASE_SQL = "SELECT current_database()";
    private static final String DELETE_AUDIT = "DELETE FROM operator_audit";
    private static final String DELETE_ATTEMPTS = "DELETE FROM credential_attempts";
    private static final String DELETE_EVENTS = "DELETE FROM events";
    private static final String DELETE_USERS = "DELETE FROM users";
    private static final String DELETE_HALLS = "DELETE FROM town_halls";
    private static final String COUNT_HALLS = "SELECT count(*) FROM town_halls";

    private final OperatorAdministrationService operator;
    private final OperatorAuditService audit;
    private final TownHallRegistrationService halls;
    private final UserRepository users;
    private final AuthSessionService sessions;
    private final JwtDecoder decoder;
    private final PasswordEncoder passwords;
    private final JdbcTemplate jdbc;
    private final ApplicationContext context;

    @Autowired
    OperatorAdministrationIntegrationTest(OperatorAdministrationService operator, OperatorAuditService audit,
            TownHallRegistrationService halls, UserRepository users, AuthSessionService sessions,
            JwtDecoder decoder, PasswordEncoder passwords, JdbcTemplate jdbc, ApplicationContext context) {
        this.operator = operator;
        this.audit = audit;
        this.halls = halls;
        this.users = users;
        this.sessions = sessions;
        this.decoder = decoder;
        this.passwords = passwords;
        this.jdbc = jdbc;
        this.context = context;
    }

    @BeforeEach
    void cleanDatabase() {
        assertEquals(DATABASE, jdbc.queryForObject(DATABASE_SQL, String.class));
        jdbc.update(DELETE_AUDIT);
        jdbc.update(DELETE_ATTEMPTS);
        jdbc.update(DELETE_EVENTS);
        jdbc.update(DELETE_USERS);
        jdbc.update(DELETE_HALLS);
    }

    @Test
    void startsNonWebInfrastructureWithoutAnHttpFilterOrInteractiveRunner() {
        assertFalse(context instanceof WebApplicationContext);
        assertTrue(context.getBeansOfType(SecurityFilterChain.class).isEmpty());
        assertTrue(context.getBeansOfType(OperatorRunner.class).isEmpty());
    }

    @Test
    void registersHallAndRecordsSuccess() {
        TownHallDto hall = operator.registerHall(ELCHE);
        assertTrue(hall.active());
        assertAudit(OperatorActionEnum.REGISTER_TOWN_HALL, hall.id().toString(), OperatorOutcomeEnum.SUCCESS);
    }

    @Test
    void failedHallRegistrationIsAuditedAfterRollback() {
        assertThrows(ResponseStatusException.class, () -> operator.registerHall(INVALID_MUNICIPALITY));
        assertAudit(OperatorActionEnum.REGISTER_TOWN_HALL, Long.toString(INVALID_MUNICIPALITY), OperatorOutcomeEnum.FAILURE);
    }

    @Test
    void successfulMutationRollsBackWhenItsAuditCannotBeStored() {
        assertThrows(RuntimeException.class, () -> audit.execute(OperatorActionEnum.REGISTER_TOWN_HALL,
                Long.toString(ELCHE), () -> halls.register(ELCHE),
                result -> OVERSIZED_TARGET_PART.repeat(INVALID_TARGET_LENGTH)));
        assertEquals(ZERO, jdbc.queryForObject(COUNT_HALLS, Long.class).longValue());
        assertAudit(OperatorActionEnum.REGISTER_TOWN_HALL, Long.toString(ELCHE), OperatorOutcomeEnum.FAILURE);
    }

    @Test
    void provisionsLocalStaffWithoutStoringPasswordInAudit() {
        MunicipalStaffProvisionDto provision = provision();
        assertEquals(ALTET, provision.staff().localityId().longValue());
        assertTrue(passwords.matches(provision.temporaryPassword(),
                users.findById(provision.staff().userId()).orElseThrow().getPasswordHash()));
        assertAudit(OperatorActionEnum.CREATE_MUNICIPAL_ADMIN, provision.staff().userId().toString(), OperatorOutcomeEnum.SUCCESS);
        assertFalse(operator.audit(PAGE).toString().contains(provision.temporaryPassword()));
    }

    @Test
    void resetsMunicipalCredentialsAndAuditsBothOperations() {
        MunicipalStaffProvisionDto provision = provision();
        UUID id = provision.staff().userId();
        String replacement = operator.resetPassword(id);
        assertNotEquals(provision.temporaryPassword(), replacement);
        operator.resetMfa(id);
        assertEquals(MunicipalAccessStateEnum.PASSWORD_CHANGE_REQUIRED,
                users.findById(id).orElseThrow().getMunicipalAccessState());
        assertAudit(OperatorActionEnum.RESET_MUNICIPAL_PASSWORD, id.toString(), OperatorOutcomeEnum.SUCCESS);
        assertAudit(OperatorActionEnum.RESET_MUNICIPAL_MFA, id.toString(), OperatorOutcomeEnum.SUCCESS);
        assertFalse(operator.audit(PAGE).toString().contains(replacement));
    }

    @Test
    void retiresInstitutionAndDeletesItsAccountsWithoutLosingAudit() {
        MunicipalStaffProvisionDto provision = provision();
        UUID hallId = provision.staff().townHallId();
        operator.retireHall(hallId);
        assertFalse(halls.getDetails(hallId).active());
        assertTrue(users.findById(provision.staff().userId()).isEmpty());
        assertAudit(OperatorActionEnum.RETIRE_TOWN_HALL, hallId.toString(), OperatorOutcomeEnum.SUCCESS);
    }

    @Test
    void revocationInvalidatesCitizenJwtWithoutDisablingAccount() {
        AuthTokenResponseDto token = citizen();
        UUID userId = UUID.fromString(decoder.decode(token.accessToken()).getSubject());
        operator.revokeSessions(userId);
        assertThrows(JwtException.class, () -> decoder.decode(token.accessToken()));
        assertTrue(users.findById(userId).orElseThrow().isEnabled());
        assertAudit(OperatorActionEnum.REVOKE_SESSIONS, userId.toString(), OperatorOutcomeEnum.SUCCESS);
    }

    @Test
    void disablingCitizenRevokesSessionsAndRejectsRepeat() {
        AuthTokenResponseDto token = citizen();
        UUID userId = UUID.fromString(decoder.decode(token.accessToken()).getSubject());
        operator.disableUser(userId);
        assertFalse(users.findById(userId).orElseThrow().isEnabled());
        assertThrows(JwtException.class, () -> decoder.decode(token.accessToken()));
        assertThrows(ResponseStatusException.class, () -> operator.disableUser(userId));
        assertAudit(OperatorActionEnum.DISABLE_USER, userId.toString(), OperatorOutcomeEnum.SUCCESS);
        assertAudit(OperatorActionEnum.DISABLE_USER, userId.toString(), OperatorOutcomeEnum.FAILURE);
    }

    @Test
    void statisticsAndUserSearchUsePersistedData() {
        citizen();
        assertEquals(ONE, operator.statistics().citizens());
        assertEquals(ONE, operator.statistics().activeSessions());
        assertEquals(SPORT_COUNT, operator.statistics().sports());
        assertEquals(EMAIL, operator.users(EMAIL, PAGE).getFirst().email());
    }

    private MunicipalStaffProvisionDto provision() {
        TownHallDto hall = operator.registerHall(ELCHE);
        return operator.createStaff(hall.id(), new MunicipalStaffRequestDto(EMAIL, FIRST_NAME,
                LAST_NAME, MunicipalManagementScopeEnum.LOCALITY, ALTET));
    }

    private AuthTokenResponseDto citizen() {
        return sessions.register(new RegisterRequestDto(EMAIL, PASSWORD, PASSWORD,
                FIRST_NAME, LAST_NAME, ELCHE, ALTET, POSTAL));
    }

    private void assertAudit(OperatorActionEnum action, String target, OperatorOutcomeEnum outcome) {
        assertTrue(operator.audit(PAGE).stream().anyMatch(entry -> matches(entry, action, target, outcome)));
    }

    private boolean matches(OperatorAuditDto entry, OperatorActionEnum action, String target, OperatorOutcomeEnum outcome) {
        return entry.action() == action && entry.outcome() == outcome && target.equals(entry.targetId())
                && OperatorConstant.ACTOR.equals(entry.actor());
    }
}

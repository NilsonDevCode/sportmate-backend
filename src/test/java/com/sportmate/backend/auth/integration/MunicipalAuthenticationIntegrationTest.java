package com.sportmate.backend.auth.integration;

import com.sportmate.backend.auth.application.service.MunicipalCredentialAdministrationService;
import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.sport.constant.SportFixtureConstant;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffProvisionDto;
import com.sportmate.backend.townhall.application.dto.MunicipalStaffRequestDto;
import com.sportmate.backend.townhall.application.service.MunicipalStaffAdministrationService;
import com.sportmate.backend.townhall.application.service.TownHallRegistrationService;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.townhall.infrastructure.persistence.entity.TownHallMembershipEntity;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.server.ResponseStatusException;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercises the real password/challenge/TOTP flow with PostgreSQL and signed JWTs. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class MunicipalAuthenticationIntegrationTest extends AuthIntegrationSupport {

    private static final String BASE = "/api/v1/auth/municipal";
    private static final String LOGIN = BASE + "/login";
    private static final String CHANGE = BASE + "/change-initial-password";
    private static final String ENROLL = BASE + "/mfa/enrollment";
    private static final String VERIFY = BASE + "/mfa/verify";
    private static final String EMAIL = "municipal@example.test";
    private static final String MUNICIPAL_ROLE = "MUNICIPAL_ADMIN";
    private static final String PASSWORD_REQUIRED = "PASSWORD_CHANGE_REQUIRED";
    private static final String ENROLL_REQUIRED = "MFA_ENROLLMENT_REQUIRED";
    private static final String READY = "READY";
    private static final String CHALLENGE_JSON = "$.challengeToken";
    private static final String STATE_JSON = "$.state";
    private static final String URI_JSON = "$.otpAuthUri";
    private static final String URI_PREFIX = "otpauth://totp/";
    private static final String CHALLENGE_BODY = """
            {"challengeToken":"%s"}
            """;
    private static final String CHANGE_BODY = """
            {"challengeToken":"%s","newPassword":"%s","newPasswordConfirmation":"%s"}
            """;
    private static final String VERIFY_BODY = """
            {"challengeToken":"%s","code":"%s"}
            """;
    private static final String EXPIRE_CHALLENGE_SQL = """
            UPDATE municipal_authentication SET challenge_expires_at = CURRENT_TIMESTAMP - INTERVAL '1 second'
            """;
    private static final String SET_PREVIOUS_STEP_SQL = """
            UPDATE municipal_authentication SET last_used_step = last_used_step - 2
            """;
    private static final String COUNT_MUNICIPAL_TOKENS_SQL = """
            SELECT COUNT(*) FROM refresh_tokens WHERE issued_role = 'MUNICIPAL_ADMIN'
            """;
    private static final String ENCRYPTED_LENGTH_SQL = """
            SELECT octet_length(encrypted_secret) FROM municipal_authentication
            """;
    private static final int EXPECTED_ENCRYPTED_LENGTH = 48;
    private static final int NO_SESSIONS = 0;
    private static final String INITIAL_CODE = "123456";
    private static final String LOCK_SECONDS = "300";
    private static final String COUNT_MFA_RECORDS_SQL =
            "SELECT COUNT(*) FROM municipal_authentication WHERE user_id = ?";
    private static final String RESET_HTTP_PATH = BASE + "/mfa/reset";
    private static final String EMPTY_BODY = "{}";
    private static final int NO_MFA_RECORDS = 0;
    private static final String CONTEXT_PATH = "/api/v1/town-halls/me";
    private static final String CREATE_STAFF_HTTP_PATH = "/api/v1/town-halls/staff";
    private static final String CONTEXT_HALL_JSON = "$.townHall.id";
    private static final String CONTEXT_MUNICIPALITY_JSON = "$.townHall.municipalityId";
    private static final String CONTEXT_SCOPE_JSON = "$.managementScope";
    private static final String CONTEXT_LOCALITY_JSON = "$.assignedLocalityId";
    private static final String CONTEXT_FIRST_LOCALITY_JSON = "$.localities[0].id";
    private static final String CONTEXT_SECOND_LOCALITY_JSON = "$.localities[1]";
    private static final String GENERAL_SCOPE = "MUNICIPALITY";
    private static final String LOCAL_SCOPE = "LOCALITY";
    private static final long CARRUS_ID = 3065000800L;
    private static final String RETIRE_HALL_SQL = "UPDATE town_halls SET active = FALSE WHERE id = ?";
    private static final String DELETE_MEMBERSHIP_SQL = "DELETE FROM town_hall_memberships WHERE user_id = ?";
    private static final String EVENTS_PATH = "/api/v1/events";
    private static final String EVENT_PATH_SEPARATOR = "/";
    private static final int EVENT_CAPACITY = 10;
    private static final long FOOTBALL_ID = 1L;
    private static final String EVENT_REGISTRATION_SUFFIX = "/registrations";
    private static final String EVENT_ID_JSON = "$.id";
    private static final String EVENT_HALL_JSON = "$.townHallId";
    private static final String EVENT_OCCUPIED_JSON = "$.occupiedPlaces";
    private static final String EVENT_TYPE_JSON = "$.organizerType";
    private static final String EVENT_MUNICIPAL_TYPE = "MUNICIPAL";
    private static final long FUTURE_EVENT_DAYS = 5L;
    private static final String EVENT_BODY = """
            {"sportId":%d,"municipalityId":%d,"localityId":%d,"title":"Futbol",
             "description":"Actividad municipal","mapsUrl":"https://maps.app.goo.gl/example",
             "capacity":%d,"startsAt":"%s","endsAt":"%s"}
            """;
    private final TownHallRegistrationService townHalls;
    private final TownHallMembershipRepository memberships;
    private final MunicipalStaffAdministrationService staffAdministration;
    private final MunicipalCredentialAdministrationService administration;
    private final UserRepository repository;
    private final PasswordEncoder passwordEncoder;

    @Autowired
    MunicipalAuthenticationIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate,
            UserRepository repository, PasswordEncoder passwordEncoder,
            MunicipalCredentialAdministrationService administration, TownHallRegistrationService townHalls,
            TownHallMembershipRepository memberships, MunicipalStaffAdministrationService staffAdministration) {
        super(context, jdbcTemplate);
        this.administration = administration;
        this.townHalls = townHalls;
        this.memberships = memberships;
        this.staffAdministration = staffAdministration;
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Test
    void firstFactorDoesNotIssueOrdinaryTokens() throws Exception {
        provision();
        String challenge = initialLogin();
        profile(challenge).andExpect(status().isUnauthorized());
        refresh(challenge).andExpect(status().isUnauthorized());
        assertEquals(NO_SESSIONS, jdbcTemplate.queryForObject(COUNT_MUNICIPAL_TOKENS_SQL, Integer.class));
    }

    @Test
    void rejectsEnrollmentAndVerificationBeforePasswordChange() throws Exception {
        provision();
        String challenge = initialLogin();
        postJson(ENROLL, CHALLENGE_BODY.formatted(challenge)).andExpect(status().isForbidden());
        verify(challenge, INITIAL_CODE).andExpect(status().isForbidden());
    }

    @Test
    void requiresDifferentMatchingPasswordAndRotatesChallenge() throws Exception {
        provision();
        String old = initialLogin();
        change(old, AuthFixtureConstant.PASSWORD, AuthFixtureConstant.PASSWORD)
                .andExpect(status().isBadRequest());
        change(old, AuthFixtureConstant.NEW_PASSWORD, AuthFixtureConstant.WRONG_PASSWORD)
                .andExpect(status().isBadRequest());
        String next = replacePassword(old);
        assertNotEquals(old, next);
        postJson(ENROLL, CHALLENGE_BODY.formatted(old)).andExpect(status().isUnauthorized());
        municipalLogin(AuthFixtureConstant.PASSWORD).andExpect(status().isUnauthorized());
        assertEquals(ENROLL_REQUIRED, state());
    }

    @Test
    void enrollsAndIssuesRealMunicipalSessionOnlyAfterTotp() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        assertTrue(pending.uri().startsWith(URI_PREFIX));
        assertEquals(EXPECTED_ENCRYPTED_LENGTH, jdbcTemplate.queryForObject(ENCRYPTED_LENGTH_SQL, Integer.class));
        Session session = complete(pending);
        assertEquals(READY, state());
        profile(session.accessToken()).andExpect(status().isOk())
                .andExpect(jsonPath(AuthFixtureConstant.ROLE_JSON).value(MUNICIPAL_ROLE));
        updateProfile(session.accessToken(), AuthFixtureConstant.UPDATE_NAME_BODY).andExpect(status().isForbidden());
        deleteAccount(session.accessToken(), AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isForbidden());
        Session rotated = session(refresh(session.refreshToken()).andExpect(status().isOk()).andReturn());
        profile(rotated.accessToken()).andExpect(status().isOk());
        verify(pending.challenge(), INITIAL_CODE).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsCodeReplayAcrossChallenges() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        String code = MunicipalTotpFixture.currentCode(pending.uri());
        verify(pending.challenge(), code).andExpect(status().isOk());
        String challenge = readyLogin();
        verify(challenge, code).andExpect(status().isUnauthorized());
        postJson(ENROLL, CHALLENGE_BODY.formatted(challenge)).andExpect(status().isForbidden());
    }

    @Test
    void readyLoginStillRequiresTotp() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        complete(pending);
        jdbcTemplate.update(SET_PREVIOUS_STEP_SQL);
        String challenge = readyLogin();
        profile(challenge).andExpect(status().isUnauthorized());
        Session session = session(verify(challenge, MunicipalTotpFixture.currentCode(pending.uri()))
                .andExpect(status().isOk()).andReturn());
        profile(session.accessToken()).andExpect(status().isOk());
    }

    @Test
    void rejectsExpiredChallenge() throws Exception {
        provision();
        String challenge = initialLogin();
        jdbcTemplate.update(EXPIRE_CHALLENGE_SQL);
        change(challenge, AuthFixtureConstant.NEW_PASSWORD, AuthFixtureConstant.NEW_PASSWORD)
                .andExpect(status().isUnauthorized());
    }

    @Test
    void limitsMfaAttemptsEvenAcrossNewChallenges() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        String wrong = MunicipalTotpFixture.wrongCode(pending.uri());
        for (int attempt = NO_SESSIONS; attempt < AuthFixtureConstant.FAILED_BEFORE_LOCK; attempt++) {
            verify(pending.challenge(), wrong).andExpect(status().isUnauthorized());
        }
        verify(pending.challenge(), wrong).andExpect(status().isTooManyRequests())
                .andExpect(header().string(HttpHeaders.RETRY_AFTER, LOCK_SECONDS));
        String next = readString(municipalLogin(AuthFixtureConstant.NEW_PASSWORD)
                .andExpect(status().isOk()).andReturn(), CHALLENGE_JSON);
        String uri = enroll(next);
        verify(next, MunicipalTotpFixture.currentCode(uri)).andExpect(status().isTooManyRequests());
    }

    @Test
    void citizenCannotUseMunicipalLogin() throws Exception {
        register(EMAIL);
        municipalLogin(AuthFixtureConstant.PASSWORD).andExpect(status().isForbidden());
    }

    @Test
    void passwordChangeInvalidatesOutstandingMunicipalChallenge() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        Session session = complete(pending);
        String challenge = readyLogin();
        changePassword(session.accessToken(), AuthFixtureConstant.NEW_PASSWORD,
                AuthFixtureConstant.WRONG_PASSWORD, AuthFixtureConstant.WRONG_PASSWORD)
                .andExpect(status().isNoContent());
        verify(challenge, INITIAL_CODE).andExpect(status().isUnauthorized());
        profile(session.accessToken()).andExpect(status().isUnauthorized());
    }

    @Test
    void administrativePasswordResetRestartsOnboardingAndRevokesSessions() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        Session previous = complete(pending);
        UUID accountId = userId(previous);
        String outstandingChallenge = readyLogin();
        String temporary = administration.resetPassword(accountId);

        assertEquals(PASSWORD_REQUIRED, state());
        assertEquals(accountId, municipalUserId());
        assertTrue(passwordEncoder.matches(temporary, repository.findById(accountId)
                .orElseThrow().getPasswordHash()));
        assertNoMfaRecords(accountId);
        assertSessionRevoked(previous);
        verify(outstandingChallenge, INITIAL_CODE).andExpect(status().isUnauthorized());
        municipalLogin(AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isUnauthorized());
        String challenge = loginRequiringPasswordChange(temporary);
        String nextChallenge = readString(change(challenge, AuthFixtureConstant.WRONG_PASSWORD,
                AuthFixtureConstant.WRONG_PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath(STATE_JSON).value(ENROLL_REQUIRED)).andReturn(), CHALLENGE_JSON);
        Session next = complete(new PendingEnrollment(nextChallenge, enroll(nextChallenge)));
        profile(next.accessToken()).andExpect(status().isOk());
        assertSessionRevoked(previous);
    }

    @Test
    void administrativeMfaResetPreservesPasswordAndInvalidatesPreviousAuthenticator() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        Session previous = complete(pending);
        UUID accountId = userId(previous);
        String oldChallenge = readyLogin();
        String passwordHash = repository.findById(accountId).orElseThrow().getPasswordHash();

        administration.resetMfa(accountId);

        assertEquals(ENROLL_REQUIRED, state());
        assertEquals(passwordHash, repository.findById(accountId).orElseThrow().getPasswordHash());
        assertNoMfaRecords(accountId);
        assertSessionRevoked(previous);
        verify(oldChallenge, INITIAL_CODE).andExpect(status().isUnauthorized());
        String nextChallenge = loginRequiringEnrollment();
        String newUri = enroll(nextChallenge);
        assertNotEquals(pending.uri(), newUri);
        Session next = complete(new PendingEnrollment(nextChallenge, newUri));
        profile(next.accessToken()).andExpect(status().isOk());
        assertSessionRevoked(previous);
    }

    @Test
    void resettingMfaCannotSkipMandatoryPasswordChange() throws Exception {
        provision();
        UUID accountId = municipalUserId();
        String challenge = initialLogin();

        administration.resetMfa(accountId);

        assertEquals(PASSWORD_REQUIRED, state());
        assertNoMfaRecords(accountId);
        change(challenge, AuthFixtureConstant.NEW_PASSWORD, AuthFixtureConstant.NEW_PASSWORD)
                .andExpect(status().isUnauthorized());
        initialLogin();
    }

    @Test
    void passwordResetInvalidatesPendingEnrollment() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        UUID accountId = municipalUserId();

        String temporary = administration.resetPassword(accountId);

        assertEquals(PASSWORD_REQUIRED, state());
        assertNoMfaRecords(accountId);
        verify(pending.challenge(), MunicipalTotpFixture.currentCode(pending.uri()))
                .andExpect(status().isUnauthorized());
        loginRequiringPasswordChange(temporary);
    }

    @Test
    void localMunicipalResetCannotModifyCitizenCredentials() throws Exception {
        Session citizen = register(AuthFixtureConstant.EMAIL);
        UUID accountId = userId(citizen);

        assertResetRejected(accountId, HttpStatus.FORBIDDEN);

        profile(citizen.accessToken()).andExpect(status().isOk());
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isOk());
    }

    @Test
    void administrativeResetCannotReactivateDisabledAccount() throws Exception {
        provision();
        UUID accountId = municipalUserId();
        jdbcTemplate.update(AuthFixtureConstant.DISABLE_USER_SQL, EMAIL);

        assertResetRejected(accountId, HttpStatus.FORBIDDEN);

        municipalLogin(AuthFixtureConstant.PASSWORD).andExpect(status().isUnauthorized());
        assertEquals(PASSWORD_REQUIRED, state());
    }

    @Test
    void administrativeResetRejectsUnknownAccount() {
        assertResetRejected(UUID.randomUUID(), HttpStatus.NOT_FOUND);
    }

    @Test
    void municipalResetIsNotExposedThroughHttpApi() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        Session municipal = complete(pending);
        Session citizen = register(AuthFixtureConstant.EMAIL);

        postJson(RESET_HTTP_PATH, EMPTY_BODY).andExpect(status().isUnauthorized());
        postAuthenticated(RESET_HTTP_PATH, municipal.accessToken(), EMPTY_BODY)
                .andExpect(status().isForbidden());
        postAuthenticated(RESET_HTTP_PATH, citizen.accessToken(), EMPTY_BODY)
                .andExpect(status().isForbidden());
        profile(municipal.accessToken()).andExpect(status().isOk());
    }

    @Test
    void provisionedStaffCompletesRealLoginAndReceivesAssignedScope() throws Exception {
        UUID hallId = townHalls.register(AuthFixtureConstant.ELCHE_ID).id();
        MunicipalStaffProvisionDto created = staffAdministration.create(hallId, new MunicipalStaffRequestDto(EMAIL,
                AuthFixtureConstant.FIRST_NAME, AuthFixtureConstant.LAST_NAME,
                MunicipalManagementScopeEnum.LOCALITY, AuthFixtureConstant.ELCHE_ALTET_ID));
        String challenge = replacePassword(loginRequiringPasswordChange(created.temporaryPassword()));
        Session session = complete(new PendingEnrollment(challenge, enroll(challenge)));
        ownContext(session).andExpect(status().isOk())
                .andExpect(jsonPath(CONTEXT_HALL_JSON).value(hallId.toString()))
                .andExpect(jsonPath(CONTEXT_SCOPE_JSON).value(LOCAL_SCOPE))
                .andExpect(jsonPath(CONTEXT_LOCALITY_JSON).value(AuthFixtureConstant.ELCHE_ALTET_ID));
    }

    @Test
    void municipalAccountWithoutMembershipCannotStartLogin() throws Exception {
        provisionWithoutMembership();
        municipalLogin(AuthFixtureConstant.PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void removedMembershipInvalidatesPendingChallenge() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        jdbcTemplate.update(DELETE_MEMBERSHIP_SQL, municipalUserId());
        verify(pending.challenge(), MunicipalTotpFixture.currentCode(pending.uri()))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void retiredHallInvalidatesAccessAndRefreshEvenWithoutExplicitRevocation() throws Exception {
        Session previous = complete(prepareEnrollment());
        UUID hallId = memberships.findByUserId(municipalUserId()).orElseThrow().getTownHallId();
        jdbcTemplate.update(RETIRE_HALL_SQL, hallId);
        profile(previous.accessToken()).andExpect(status().isUnauthorized());
        refresh(previous.refreshToken()).andExpect(status().isForbidden());
        municipalLogin(AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isUnauthorized());
    }

    @Test
    void generalAdministratorReceivesWholeMunicipalCatalogue() throws Exception {
        Session session = complete(prepareEnrollment());
        UUID hallId = memberships.findByUserId(municipalUserId()).orElseThrow().getTownHallId();
        ownContext(session).andExpect(status().isOk())
                .andExpect(jsonPath(CONTEXT_HALL_JSON).value(hallId.toString()))
                .andExpect(jsonPath(CONTEXT_MUNICIPALITY_JSON).value(AuthFixtureConstant.ELCHE_ID))
                .andExpect(jsonPath(CONTEXT_SCOPE_JSON).value(GENERAL_SCOPE))
                .andExpect(jsonPath(CONTEXT_SECOND_LOCALITY_JSON).exists());
    }

    @Test
    void localAdministratorReceivesOnlyAssignedLocality() throws Exception {
        UUID hallId = provision(MunicipalManagementScopeEnum.LOCALITY, AuthFixtureConstant.ELCHE_ALTET_ID);
        String challenge = replacePassword(initialLogin());
        Session session = complete(new PendingEnrollment(challenge, enroll(challenge)));
        ownContext(session).andExpect(status().isOk())
                .andExpect(jsonPath(CONTEXT_HALL_JSON).value(hallId.toString()))
                .andExpect(jsonPath(CONTEXT_SCOPE_JSON).value(LOCAL_SCOPE))
                .andExpect(jsonPath(CONTEXT_LOCALITY_JSON).value(AuthFixtureConstant.ELCHE_ALTET_ID))
                .andExpect(jsonPath(CONTEXT_FIRST_LOCALITY_JSON).value(AuthFixtureConstant.ELCHE_ALTET_ID))
                .andExpect(jsonPath(CONTEXT_SECOND_LOCALITY_JSON).doesNotExist());
    }

    @Test
    void municipalContextIsNotAvailableToAnonymousOrCitizen() throws Exception {
        mockMvc.perform(get(CONTEXT_PATH)).andExpect(status().isUnauthorized());
        ownContext(register(AuthFixtureConstant.EMAIL)).andExpect(status().isForbidden());
    }

    @Test
    void staffUpdateRevokesSessionsAndPreservesMfa() throws Exception {
        Session previous = complete(prepareEnrollment());
        UUID userId = municipalUserId();
        UUID hallId = memberships.findByUserId(userId).orElseThrow().getTownHallId();
        String oldChallenge = readyLogin();
        staffAdministration.update(hallId, userId, new MunicipalStaffRequestDto(EMAIL,
                AuthFixtureConstant.UPDATED_FIRST_NAME, AuthFixtureConstant.LAST_NAME,
                MunicipalManagementScopeEnum.LOCALITY, CARRUS_ID));
        assertSessionRevoked(previous);
        verify(oldChallenge, INITIAL_CODE).andExpect(status().isUnauthorized());
        assertEquals(READY, state());
        assertEquals(CARRUS_ID, memberships.findByUserId(userId).orElseThrow().getLocalityId().longValue());
        readyLogin();
    }

    @Test
    void staffCreationIsNotExposedToMunicipalClient() throws Exception {
        Session session = complete(prepareEnrollment());
        postAuthenticated(CREATE_STAFF_HTTP_PATH, session.accessToken(), EMPTY_BODY)
                .andExpect(status().isForbidden());
    }

    @Test
    void retirementRemovesMunicipalAccountsAndRevokesTheirSessions() throws Exception {
        Session session = complete(prepareEnrollment());
        UUID userId = municipalUserId();
        UUID hallId = memberships.findByUserId(userId).orElseThrow().getTownHallId();
        staffAdministration.retireTownHall(hallId);
        assertTrue(repository.findById(userId).isEmpty());
        assertTrue(memberships.findByUserId(userId).isEmpty());
        assertSessionRevoked(session);
        assertFalse(townHalls.getDetails(hallId).active());
    }

    @Test
    void municipalCatalogueRequiresCompletedMfa() throws Exception {
        PendingEnrollment pending = prepareEnrollment();
        mockMvc.perform(get(SportFixtureConstant.CATALOGUE_PATH).header(HttpHeaders.AUTHORIZATION,
                AuthFixtureConstant.BEARER_PREFIX + pending.challenge())).andExpect(status().isUnauthorized());
        Session municipal = complete(pending);
        mockMvc.perform(get(SportFixtureConstant.CATALOGUE_PATH).header(HttpHeaders.AUTHORIZATION,
                AuthFixtureConstant.BEARER_PREFIX + municipal.accessToken()))
                .andExpect(status().isOk())
                .andExpect(jsonPath(SportFixtureConstant.ROOT_JSON, hasSize(SportFixtureConstant.SPORT_COUNT)));
    }

    @Test
    void municipalAdministratorCannotCreateSports() throws Exception {
        Session municipal = complete(prepareEnrollment());
        postAuthenticated(SportFixtureConstant.CATALOGUE_PATH, municipal.accessToken(), EMPTY_BODY)
                .andExpect(status().isForbidden());
    }

    private ResultActions ownContext(Session session) throws Exception {
        return mockMvc.perform(get(CONTEXT_PATH).header(HttpHeaders.AUTHORIZATION,
                AuthFixtureConstant.BEARER_PREFIX + session.accessToken()));
    }

    private void assertResetRejected(UUID accountId, HttpStatus expectedStatus) {
        ResponseStatusException passwordFailure = assertThrows(ResponseStatusException.class,
                () -> administration.resetPassword(accountId));
        ResponseStatusException mfaFailure = assertThrows(ResponseStatusException.class,
                () -> administration.resetMfa(accountId));
        assertEquals(expectedStatus, passwordFailure.getStatusCode());
        assertEquals(expectedStatus, mfaFailure.getStatusCode());
    }

    private void assertSessionRevoked(Session previous) throws Exception {
        profile(previous.accessToken()).andExpect(status().isUnauthorized());
        refresh(previous.refreshToken()).andExpect(status().isUnauthorized());
    }

    private void assertNoMfaRecords(UUID accountId) {
        assertEquals(NO_MFA_RECORDS, jdbcTemplate.queryForObject(
                COUNT_MFA_RECORDS_SQL, Integer.class, accountId));
    }

    private UUID municipalUserId() {
        return repository.findByEmail(EMAIL).orElseThrow().getId();
    }

    private String loginRequiringPasswordChange(String password) throws Exception {
        return readString(municipalLogin(password).andExpect(status().isOk())
                .andExpect(jsonPath(STATE_JSON).value(PASSWORD_REQUIRED)).andReturn(), CHALLENGE_JSON);
    }

    private String loginRequiringEnrollment() throws Exception {
        return readString(municipalLogin(AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath(STATE_JSON).value(ENROLL_REQUIRED)).andReturn(), CHALLENGE_JSON);
    }

    @Test
    void municipalJwtCanCreateEventsButCannotRegisterAsCitizen() throws Exception {
        Session session = complete(prepareEnrollment());
        MvcResult result = postAuthenticated(EVENTS_PATH, session.accessToken(), eventBody(CARRUS_ID))
                .andExpect(status().isCreated())
                .andExpect(jsonPath(EVENT_TYPE_JSON).value(EVENT_MUNICIPAL_TYPE))
                .andExpect(jsonPath(EVENT_HALL_JSON).isString())
                .andExpect(jsonPath(EVENT_OCCUPIED_JSON).value(NO_SESSIONS)).andReturn();
        String eventId = readString(result, EVENT_ID_JSON);
        postAuthenticated(EVENTS_PATH + EVENT_PATH_SEPARATOR + eventId + EVENT_REGISTRATION_SUFFIX, session.accessToken(), EMPTY_BODY)
                .andExpect(status().isForbidden());
    }

    @Test
    void localMunicipalJwtCannotCreateEventOutsideAssignedLocality() throws Exception {
        provision(MunicipalManagementScopeEnum.LOCALITY, AuthFixtureConstant.ELCHE_ALTET_ID);
        String challenge = replacePassword(initialLogin());
        Session session = complete(new PendingEnrollment(challenge, enroll(challenge)));
        postAuthenticated(EVENTS_PATH, session.accessToken(), eventBody(CARRUS_ID))
                .andExpect(status().isForbidden());
        postAuthenticated(EVENTS_PATH, session.accessToken(), eventBody(AuthFixtureConstant.ELCHE_ALTET_ID))
                .andExpect(status().isCreated());
    }

    @Test
    void municipalChallengeCannotAccessEventEndpoints() throws Exception {
        provision();
        String challenge = initialLogin();
        mockMvc.perform(get(EVENTS_PATH).header(HttpHeaders.AUTHORIZATION, AuthFixtureConstant.BEARER_PREFIX + challenge))
                .andExpect(status().isUnauthorized());
    }

    private String eventBody(long localityId) {
        return EVENT_BODY.formatted(FOOTBALL_ID, AuthFixtureConstant.ELCHE_ID, localityId, EVENT_CAPACITY,
                Instant.now().plus(FUTURE_EVENT_DAYS, ChronoUnit.DAYS),
                Instant.now().plus(FUTURE_EVENT_DAYS, ChronoUnit.DAYS).plusSeconds(3600));
    }

    private void provision() {
        provision(MunicipalManagementScopeEnum.MUNICIPALITY, null);
    }

    private UUID provision(MunicipalManagementScopeEnum scope, Long localityId) {
        UserEntity user = provisionWithoutMembership();
        UUID hallId = townHalls.register(AuthFixtureConstant.ELCHE_ID).id();
        memberships.saveAndFlush(new TownHallMembershipEntity(user.getId(), hallId,
                AuthFixtureConstant.ELCHE_ID, scope, localityId, Instant.now()));
        return hallId;
    }

    private UserEntity provisionWithoutMembership() {
        return repository.saveAndFlush(UserEntity.createMunicipal(EMAIL,
                passwordEncoder.encode(AuthFixtureConstant.PASSWORD), AuthFixtureConstant.FIRST_NAME,
                AuthFixtureConstant.LAST_NAME, Instant.now()));
    }

    private String initialLogin() throws Exception {
        MvcResult result = municipalLogin(AuthFixtureConstant.PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath(STATE_JSON).value(PASSWORD_REQUIRED))
                .andExpect(jsonPath(AuthFixtureConstant.ACCESS_TOKEN_JSON).doesNotExist())
                .andExpect(jsonPath(AuthFixtureConstant.REFRESH_TOKEN_JSON).doesNotExist())
                .andReturn();
        return readString(result, CHALLENGE_JSON);
    }

    private String readyLogin() throws Exception {
        return readString(municipalLogin(AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isOk())
                .andExpect(jsonPath(STATE_JSON).value(READY))
                .andExpect(jsonPath(AuthFixtureConstant.ACCESS_TOKEN_JSON).doesNotExist())
                .andReturn(), CHALLENGE_JSON);
    }

    private ResultActions municipalLogin(String password) throws Exception {
        return postJson(LOGIN, AuthFixtureConstant.LOGIN_BODY.formatted(EMAIL, password));
    }

    private ResultActions change(String challenge, String password, String confirmation) throws Exception {
        return postJson(CHANGE, CHANGE_BODY.formatted(challenge, password, confirmation));
    }

    private String replacePassword(String challenge) throws Exception {
        return readString(change(challenge, AuthFixtureConstant.NEW_PASSWORD, AuthFixtureConstant.NEW_PASSWORD)
                .andExpect(status().isOk()).andExpect(jsonPath(STATE_JSON).value(ENROLL_REQUIRED))
                .andReturn(), CHALLENGE_JSON);
    }

    private String enroll(String challenge) throws Exception {
        return readString(postJson(ENROLL, CHALLENGE_BODY.formatted(challenge))
                .andExpect(status().isOk()).andReturn(), URI_JSON);
    }

    private PendingEnrollment prepareEnrollment() throws Exception {
        provision();
        String challenge = replacePassword(initialLogin());
        return new PendingEnrollment(challenge, enroll(challenge));
    }

    private ResultActions verify(String challenge, String code) throws Exception {
        return postJson(VERIFY, VERIFY_BODY.formatted(challenge, code));
    }

    private Session complete(PendingEnrollment pending) throws Exception {
        return session(verify(pending.challenge(), MunicipalTotpFixture.currentCode(pending.uri()))
                .andExpect(status().isOk()).andReturn());
    }

    private String state() {
        return repository.findByEmail(EMAIL).orElseThrow().getMunicipalAccessState().name();
    }

    private record PendingEnrollment(String challenge, String uri) {
        private static final String REDACTED = "PendingEnrollment[redacted]";

        @Override
        public String toString() {
            return REDACTED;
        }
    }
}

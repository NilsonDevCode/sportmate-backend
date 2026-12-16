package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifies persisted municipal setup state without enabling municipal sessions. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class MunicipalAccessStateIntegrationTest extends AuthIntegrationSupport {

    private static final String PASSWORD_CHANGE_REQUIRED = "PASSWORD_CHANGE_REQUIRED";
    private static final String MFA_ENROLLMENT_REQUIRED = "MFA_ENROLLMENT_REQUIRED";
    private static final String READY = "READY";
    private static final String INVALID_STATE = "UNKNOWN";
    private static final String UPDATE_STATE_SQL =
            "UPDATE users SET municipal_access_state = ? WHERE email = ?";
    private static final String UPDATE_ROLE_ONLY_SQL =
            "UPDATE users SET role = 'MUNICIPAL_ADMIN' WHERE email = ?";
    private static final String CLEAR_STATE_SQL =
            "UPDATE users SET municipal_access_state = NULL WHERE email = ?";

    private final UserRepository userRepository;

    @Autowired
    MunicipalAccessStateIntegrationTest(
            WebApplicationContext context, JdbcTemplate jdbcTemplate, UserRepository userRepository
    ) {
        super(context, jdbcTemplate);
        this.userRepository = userRepository;
    }

    @Test
    void citizenRegistrationDoesNotRequireMunicipalSetup() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        assertNull(userRepository.findByEmail(AuthFixtureConstant.EMAIL)
                .orElseThrow().getMunicipalAccessState());
    }

    @Test
    void mapsMunicipalSetupStatesFromDatabase() throws Exception {
        prepareMunicipalAccount();
        assertEquals(PASSWORD_CHANGE_REQUIRED, currentState());
        updateState(MFA_ENROLLMENT_REQUIRED);
        assertEquals(MFA_ENROLLMENT_REQUIRED, currentState());
        updateState(READY);
        assertEquals(READY, currentState());
    }

    @Test
    void rejectsMunicipalRoleWithoutSetupState() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbcTemplate.update(UPDATE_ROLE_ONLY_SQL, AuthFixtureConstant.EMAIL));
    }

    @Test
    void rejectsSetupStateForCitizen() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        assertThrows(DataIntegrityViolationException.class, () -> updateState(READY));
    }

    @Test
    void rejectsInvalidOrMissingMunicipalSetupState() throws Exception {
        prepareMunicipalAccount();
        assertThrows(DataIntegrityViolationException.class, () -> updateState(INVALID_STATE));
        assertThrows(DataIntegrityViolationException.class, () ->
                jdbcTemplate.update(CLEAR_STATE_SQL, AuthFixtureConstant.EMAIL));
    }

    @Test
    void readyStateAloneDoesNotGrantMunicipalAuthentication() throws Exception {
        Session previousSession = prepareMunicipalAccount();
        updateState(READY);
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD)
                .andExpect(status().isForbidden());
        profile(previousSession.accessToken()).andExpect(status().isUnauthorized());
        refresh(previousSession.refreshToken()).andExpect(status().isForbidden());
    }

    private Session prepareMunicipalAccount() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        jdbcTemplate.update(AuthFixtureConstant.MUNICIPAL_ROLE_SQL, AuthFixtureConstant.EMAIL);
        return session;
    }

    private String currentState() {
        return userRepository.findByEmail(AuthFixtureConstant.EMAIL)
                .orElseThrow().getMunicipalAccessState().name();
    }

    private void updateState(String state) {
        jdbcTemplate.update(UPDATE_STATE_SQL, state, AuthFixtureConstant.EMAIL);
    }
}

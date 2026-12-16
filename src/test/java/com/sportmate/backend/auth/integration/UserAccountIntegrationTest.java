package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifies self-service account changes and irreversible deletion. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class UserAccountIntegrationTest extends AuthIntegrationSupport {

    @Autowired
    UserAccountIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate) {
        super(context, jdbcTemplate);
    }

    @Test
    void returnsOnlyAuthenticatedProfileWithoutCredentialFields() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        register(AuthFixtureConstant.OTHER_EMAIL);
        profile(session.accessToken()).andExpect(status().isOk())
                .andExpect(jsonPath(AuthFixtureConstant.EMAIL_JSON).value(AuthFixtureConstant.EMAIL))
                .andExpect(jsonPath(AuthFixtureConstant.ROLE_JSON).value(AuthFixtureConstant.CITIZEN_ROLE))
                .andExpect(jsonPath(AuthFixtureConstant.PASSWORD_HASH_JSON).doesNotHaveJsonPath())
                .andExpect(jsonPath(AuthFixtureConstant.PASSWORD_JSON).doesNotHaveJsonPath());
    }

    @Test
    void patchesNameAndPreservesOtherFields() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        updateProfile(session.accessToken(), AuthFixtureConstant.UPDATE_NAME_BODY).andExpect(status().isOk());
        profile(session.accessToken()).andExpect(status().isOk())
                .andExpect(jsonPath(AuthFixtureConstant.FIRST_NAME_JSON).value(AuthFixtureConstant.UPDATED_FIRST_NAME))
                .andExpect(jsonPath(AuthFixtureConstant.LAST_NAME_JSON).value(AuthFixtureConstant.LAST_NAME))
                .andExpect(jsonPath(AuthFixtureConstant.POSTAL_CODE_JSON).value(AuthFixtureConstant.POSTAL_CODE));
    }

    @Test
    void changesResidenceAsCoherentGroup() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        updateProfile(session.accessToken(), AuthFixtureConstant.UPDATE_RESIDENCE_BODY).andExpect(status().isOk());
        profile(session.accessToken()).andExpect(status().isOk())
                .andExpect(jsonPath(AuthFixtureConstant.MUNICIPALITY_JSON).value(AuthFixtureConstant.ELCHE_ID))
                .andExpect(jsonPath(AuthFixtureConstant.LOCALITY_JSON).value(AuthFixtureConstant.BALSARES_ID));
    }

    @Test
    void rejectsInvalidResidenceWithoutChangingStoredProfile() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        updateProfile(session.accessToken(), AuthFixtureConstant.INVALID_RESIDENCE_BODY)
                .andExpect(status().isBadRequest());
        profile(session.accessToken()).andExpect(status().isOk())
                .andExpect(jsonPath(AuthFixtureConstant.LOCALITY_JSON).value(AuthFixtureConstant.ELCHE_ALTET_ID));
    }

    @Test
    void rejectsEmptyProfileUpdate() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        updateProfile(session.accessToken(), AuthFixtureConstant.EMPTY_BODY).andExpect(status().isBadRequest());
    }

    @Test
    void rejectsIncorrectCurrentPassword() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        changePassword(session.accessToken(), AuthFixtureConstant.WRONG_PASSWORD, AuthFixtureConstant.NEW_PASSWORD,
                AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isForbidden());
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isOk());
    }

    @Test
    void rejectsMismatchedNewPasswords() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        changePassword(session.accessToken(), AuthFixtureConstant.PASSWORD, AuthFixtureConstant.NEW_PASSWORD,
                AuthFixtureConstant.WRONG_PASSWORD).andExpect(status().isBadRequest())
                .andExpect(jsonPath(AuthFixtureConstant.ERROR_MESSAGE_JSON).value(AuthFixtureConstant.CONFIRMATION_MESSAGE));
        profile(session.accessToken()).andExpect(status().isOk());
    }

    @Test
    void requiresNewPasswordConfirmation() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        postAuthenticated(AuthFixtureConstant.CHANGE_PASSWORD_PATH, session.accessToken(),
                AuthFixtureConstant.CHANGE_WITHOUT_CONFIRMATION_BODY).andExpect(status().isBadRequest());
        profile(session.accessToken()).andExpect(status().isOk());
    }

    @Test
    void rejectsUnchangedPassword() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        changePassword(session.accessToken(), AuthFixtureConstant.PASSWORD, AuthFixtureConstant.PASSWORD,
                AuthFixtureConstant.PASSWORD).andExpect(status().isBadRequest());
    }

    @Test
    void changingPasswordRevokesAllSessionsAndRequiresNewPassword() throws Exception {
        Session first = register(AuthFixtureConstant.EMAIL);
        Session second = session(login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD)
                .andExpect(status().isOk()).andReturn());
        changePassword(first.accessToken(), AuthFixtureConstant.PASSWORD, AuthFixtureConstant.NEW_PASSWORD,
                AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isNoContent());
        profile(first.accessToken()).andExpect(status().isUnauthorized());
        profile(second.accessToken()).andExpect(status().isUnauthorized());
        refresh(second.refreshToken()).andExpect(status().isUnauthorized());
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isUnauthorized());
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.NEW_PASSWORD).andExpect(status().isOk());
    }

    @Test
    void rejectsDeletionWithWrongPassword() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        deleteAccount(session.accessToken(), AuthFixtureConstant.WRONG_PASSWORD).andExpect(status().isForbidden());
        profile(session.accessToken()).andExpect(status().isOk());
    }

    @Test
    void deletesOnlyOwnAccountAndAllowsNewRegistration() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        Session other = register(AuthFixtureConstant.OTHER_EMAIL);
        UUID oldId = userId(session);
        deleteAccount(session.accessToken(), AuthFixtureConstant.PASSWORD).andExpect(status().isNoContent());
        assertDeleted(oldId);
        profile(session.accessToken()).andExpect(status().isUnauthorized());
        refresh(session.refreshToken()).andExpect(status().isUnauthorized());
        profile(other.accessToken()).andExpect(status().isOk());
        Session recreated = register(AuthFixtureConstant.EMAIL);
        assertNotEquals(oldId, userId(recreated));
    }

    private void assertDeleted(UUID userId) {
        assertEquals(AuthFixtureConstant.EMPTY_COUNT, jdbcTemplate.queryForObject(
                AuthFixtureConstant.USER_COUNT_SQL, Integer.class, AuthFixtureConstant.EMAIL));
        assertEquals(AuthFixtureConstant.EMPTY_COUNT, jdbcTemplate.queryForObject(
                AuthFixtureConstant.SESSION_COUNT_SQL, Integer.class, userId));
    }
}

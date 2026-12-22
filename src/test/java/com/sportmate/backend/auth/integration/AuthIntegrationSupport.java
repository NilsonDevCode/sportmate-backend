package com.sportmate.backend.auth.integration;

import com.jayway.jsonpath.JsonPath;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Reuses real security filters and isolates account data in the test database. */
abstract class AuthIntegrationSupport {

    private static final String DELETE_EXPULSIONS = "DELETE FROM participant_expulsions";

    protected final JdbcTemplate jdbcTemplate;
    private final WebApplicationContext context;
    protected MockMvc mockMvc;

    AuthIntegrationSupport(WebApplicationContext context, JdbcTemplate jdbcTemplate) {
        this.context = context;
        this.jdbcTemplate = jdbcTemplate;
    }

    @BeforeEach
    void setUp() {
        assertEquals(AuthFixtureConstant.TEST_DATABASE_NAME, jdbcTemplate.queryForObject(
                AuthFixtureConstant.DATABASE_NAME_SQL, String.class));
        jdbcTemplate.update(AuthFixtureConstant.DELETE_ATTEMPTS_SQL);
        jdbcTemplate.update(DELETE_EXPULSIONS);
        jdbcTemplate.update("DELETE FROM event_deletion_audit");
        jdbcTemplate.update(AuthFixtureConstant.DELETE_EVENTS_SQL);
        jdbcTemplate.update(AuthFixtureConstant.DELETE_USERS_SQL);
        jdbcTemplate.update(AuthFixtureConstant.DELETE_TOWN_HALLS_SQL);
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity()).build();
    }

    protected String registrationBody(String email, String password, String confirmation,
            long municipalityId, long localityId, String postalCode) {
        return AuthFixtureConstant.REGISTER_BODY.formatted(
                email, password, confirmation, AuthFixtureConstant.FIRST_NAME, AuthFixtureConstant.LAST_NAME,
                municipalityId, localityId, postalCode);
    }

    protected String registrationBody(String email) {
        return registrationBody(email, AuthFixtureConstant.PASSWORD, AuthFixtureConstant.PASSWORD,
                AuthFixtureConstant.ELCHE_ID, AuthFixtureConstant.ELCHE_ALTET_ID,
                AuthFixtureConstant.POSTAL_CODE);
    }

    protected Session register(String email) throws Exception {
        return session(postJson(AuthFixtureConstant.REGISTER_PATH, registrationBody(email))
                .andExpect(status().isCreated()).andReturn());
    }

    protected ResultActions login(String email, String password) throws Exception {
        return postJson(AuthFixtureConstant.LOGIN_PATH,
                AuthFixtureConstant.LOGIN_BODY.formatted(email, password));
    }

    protected ResultActions refresh(String token) throws Exception {
        return postJson(AuthFixtureConstant.REFRESH_PATH,
                AuthFixtureConstant.REFRESH_BODY.formatted(token));
    }

    protected ResultActions logout(String token) throws Exception {
        return postJson(AuthFixtureConstant.LOGOUT_PATH,
                AuthFixtureConstant.REFRESH_BODY.formatted(token));
    }

    protected ResultActions profile(String token) throws Exception {
        return mockMvc.perform(get(AuthFixtureConstant.PROFILE_PATH)
                .header(HttpHeaders.AUTHORIZATION, authorization(token)));
    }

    protected ResultActions updateProfile(String token, String body) throws Exception {
        return mockMvc.perform(patch(AuthFixtureConstant.PROFILE_PATH)
                .header(HttpHeaders.AUTHORIZATION, authorization(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions postJson(String path, String body) throws Exception {
        return mockMvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions postAuthenticated(String path, String token, String body) throws Exception {
        return mockMvc.perform(post(path).header(HttpHeaders.AUTHORIZATION, authorization(token))
                .contentType(MediaType.APPLICATION_JSON).content(body));
    }

    protected ResultActions changePassword(String token, String current, String replacement,
            String confirmation) throws Exception {
        return postAuthenticated(AuthFixtureConstant.CHANGE_PASSWORD_PATH, token,
                AuthFixtureConstant.CHANGE_PASSWORD_BODY.formatted(current, replacement, confirmation));
    }

    protected ResultActions deleteAccount(String token, String password) throws Exception {
        return postAuthenticated(AuthFixtureConstant.DELETION_PATH, token,
                AuthFixtureConstant.DELETION_BODY.formatted(password));
    }

    protected UUID userId(Session session) throws Exception {
        return UUID.fromString(readString(profile(session.accessToken())
                .andExpect(status().isOk()).andReturn(), AuthFixtureConstant.ID_JSON));
    }

    protected Session session(MvcResult result) throws Exception {
        return new Session(readString(result, AuthFixtureConstant.ACCESS_TOKEN_JSON),
                readString(result, AuthFixtureConstant.REFRESH_TOKEN_JSON),
                readString(result, AuthFixtureConstant.ACCESS_EXPIRATION_JSON),
                readString(result, AuthFixtureConstant.REFRESH_EXPIRATION_JSON));
    }

    protected String readString(MvcResult result, String jsonPath) throws Exception {
        return JsonPath.read(result.getResponse().getContentAsString(StandardCharsets.UTF_8), jsonPath);
    }

    private String authorization(String token) {
        return AuthFixtureConstant.BEARER_PREFIX + token;
    }

    protected record Session(String accessToken, String refreshToken,
            String accessExpiration, String refreshExpiration) {

        private static final String REDACTED = "Session[tokens redacted]";

        @Override
        public String toString() {
            return REDACTED;
        }
    }
}

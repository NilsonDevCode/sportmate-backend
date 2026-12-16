package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifies HTTP authorization independently of the future municipal MFA flow. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class RoleAuthorizationIntegrationTest extends AuthIntegrationSupport {

    private static final String MUNICIPAL_AUTHORITY = "ROLE_MUNICIPAL_ADMIN";
    private static final String UNSUPPORTED_AUTHORITY = "ROLE_UNSUPPORTED";
    private static final String MUNICIPAL_ROLE = "MUNICIPAL_ADMIN";
    private static final String UNLISTED_ROUTE = "/api/v1/unlisted-resource";
    private static final String UNLISTED_GEOGRAPHY_ROUTE = "/api/v1/geography/unlisted-resource";
    private static final UUID SYNTHETIC_USER_ID =
            UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
    private static final String FORBIDDEN_CODE = "FORBIDDEN";

    @Autowired
    RoleAuthorizationIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate) {
        super(context, jdbcTemplate);
    }

    @Test
    void rejectsUnlistedRouteWithoutAuthentication() throws Exception {
        mockMvc.perform(get(UNLISTED_ROUTE))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUnlistedGeographyRouteWithoutAuthentication() throws Exception {
        mockMvc.perform(get(UNLISTED_GEOGRAPHY_ROUTE))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void deniesUnlistedRouteEvenWithRealCitizenToken() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        mockMvc.perform(get(UNLISTED_ROUTE)
                        .header(HttpHeaders.AUTHORIZATION, authorization(session)))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath(AuthFixtureConstant.ERROR_CODE_JSON).value(FORBIDDEN_CODE));
    }

    @Test
    void deniesUnlistedHttpMethodEvenWithRealCitizenToken() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        mockMvc.perform(put(AuthFixtureConstant.PROFILE_PATH)
                        .header(HttpHeaders.AUTHORIZATION, authorization(session)))
                .andExpect(status().isForbidden());
    }

    @Test
    void deniesUnsupportedAuthorityBeforeProfileController() throws Exception {
        mockMvc.perform(get(AuthFixtureConstant.PROFILE_PATH)
                        .with(simulatedAuthentication(SYNTHETIC_USER_ID, UNSUPPORTED_AUTHORITY)))
                .andExpect(status().isForbidden())
                .andExpect(result -> assertNull(result.getHandler()));
    }

    @Test
    void deniesMunicipalProfilePatchBeforeController() throws Exception {
        mockMvc.perform(patch(AuthFixtureConstant.PROFILE_PATH)
                        .with(simulatedAuthentication(SYNTHETIC_USER_ID, MUNICIPAL_AUTHORITY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(AuthFixtureConstant.UPDATE_NAME_BODY))
                .andExpect(status().isForbidden())
                .andExpect(result -> assertNull(result.getHandler()));
    }

    @Test
    void deniesMunicipalSelfDeletionBeforeController() throws Exception {
        mockMvc.perform(post(AuthFixtureConstant.DELETION_PATH)
                        .with(simulatedAuthentication(SYNTHETIC_USER_ID, MUNICIPAL_AUTHORITY))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(AuthFixtureConstant.DELETION_BODY.formatted(AuthFixtureConstant.PASSWORD)))
                .andExpect(status().isForbidden())
                .andExpect(result -> assertNull(result.getHandler()));
    }

    @Test
    void permitsOwnProfileWithSimulatedMunicipalAuthentication() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        UUID userId = userId(session);
        jdbcTemplate.update(AuthFixtureConstant.MUNICIPAL_ROLE_SQL, AuthFixtureConstant.EMAIL);
        mockMvc.perform(get(AuthFixtureConstant.PROFILE_PATH)
                        .with(simulatedAuthentication(userId, MUNICIPAL_AUTHORITY)))
                .andExpect(status().isOk())
                .andExpect(jsonPath(AuthFixtureConstant.ID_JSON).value(userId.toString()))
                .andExpect(jsonPath(AuthFixtureConstant.ROLE_JSON).value(MUNICIPAL_ROLE));
    }

    private RequestPostProcessor simulatedAuthentication(UUID userId, String authority) {
        return jwt().jwt(builder -> builder.subject(userId.toString()))
                .authorities(new SimpleGrantedAuthority(authority));
    }

    private String authorization(Session session) {
        return AuthFixtureConstant.BEARER_PREFIX + session.accessToken();
    }
}

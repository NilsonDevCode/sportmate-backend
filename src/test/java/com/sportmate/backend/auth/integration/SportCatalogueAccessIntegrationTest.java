package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import com.sportmate.backend.sport.constant.SportFixtureConstant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.context.WebApplicationContext;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Exercises catalogue access through the existing authentication pipeline. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class SportCatalogueAccessIntegrationTest extends AuthIntegrationSupport {

    private static final String UNKNOWN_AUTHORITY = "ROLE_UNSUPPORTED";
    private static final String MALFORMED_TOKEN = "not-a-jwt";
    private static final String SPORT_DETAIL_PATH = SportFixtureConstant.CATALOGUE_PATH + "/1";
    private static final HttpMethod[] WRITE_METHODS = {
            HttpMethod.POST, HttpMethod.PUT, HttpMethod.PATCH, HttpMethod.DELETE
    };

    @Autowired
    SportCatalogueAccessIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate) {
        super(context, jdbcTemplate);
    }

    @Test
    void rejectsAnonymousCatalogueAccess() throws Exception {
        mockMvc.perform(get(SportFixtureConstant.CATALOGUE_PATH)).andExpect(status().isUnauthorized());
    }

    @Test
    void returnsCompleteCatalogueToAuthenticatedCitizen() throws Exception {
        Session citizen = register(AuthFixtureConstant.EMAIL);
        mockMvc.perform(get(SportFixtureConstant.CATALOGUE_PATH).header(HttpHeaders.AUTHORIZATION,
                AuthFixtureConstant.BEARER_PREFIX + citizen.accessToken()))
                .andExpect(status().isOk()).andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath(SportFixtureConstant.ROOT_JSON, hasSize(SportFixtureConstant.SPORT_COUNT)))
                .andExpect(jsonPath(SportFixtureConstant.FOOTBALL_NAME_JSON, contains(SportFixtureConstant.FOOTBALL_NAME)))
                .andExpect(jsonPath(SportFixtureConstant.FOOTBALL_CATEGORY_JSON, contains(SportFixtureConstant.TEAM_CATEGORY)))
                .andExpect(jsonPath(SportFixtureConstant.FOOTBALL_CATEGORY_NAME_JSON,
                        contains(SportFixtureConstant.TEAM_CATEGORY_NAME)));
    }

    @Test
    void rejectsInvalidBearerToken() throws Exception {
        mockMvc.perform(get(SportFixtureConstant.CATALOGUE_PATH).header(HttpHeaders.AUTHORIZATION,
                AuthFixtureConstant.BEARER_PREFIX + MALFORMED_TOKEN)).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUnrecognizedAuthority() throws Exception {
        mockMvc.perform(get(SportFixtureConstant.CATALOGUE_PATH)
                .with(jwt().authorities(new SimpleGrantedAuthority(UNKNOWN_AUTHORITY))))
                .andExpect(status().isForbidden());
    }

    @Test
    void deniesAllCatalogueWriteMethodsToCitizen() throws Exception {
        Session citizen = register(AuthFixtureConstant.EMAIL);
        for (HttpMethod method : WRITE_METHODS) {
            assertWriteDenied(method, SportFixtureConstant.CATALOGUE_PATH, citizen);
            assertWriteDenied(method, SPORT_DETAIL_PATH, citizen);
        }
    }

    private void assertWriteDenied(HttpMethod method, String path, Session citizen) throws Exception {
        mockMvc.perform(request(method, path).header(HttpHeaders.AUTHORIZATION,
                AuthFixtureConstant.BEARER_PREFIX + citizen.accessToken())
                .contentType(MediaType.APPLICATION_JSON).content(AuthFixtureConstant.EMPTY_BODY))
                .andExpect(status().isForbidden());
    }
}

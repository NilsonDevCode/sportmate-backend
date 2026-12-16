package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Tests transactional races against PostgreSQL without replacing authentication services. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class AuthConcurrencyIntegrationTest extends AuthIntegrationSupport {

    private static final int PARALLEL_REQUESTS = 2;

    @Autowired
    AuthConcurrencyIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate) {
        super(context, jdbcTemplate);
    }

    @Test
    void simultaneousRegistrationCreatesOnlyOneAccount() throws Exception {
        String body = registrationBody(AuthFixtureConstant.EMAIL);
        Responses responses = runTogether(() -> postJson(AuthFixtureConstant.REGISTER_PATH, body).andReturn());
        responses.assertStatusPair(HttpStatus.CREATED, HttpStatus.CONFLICT);
        assertEquals(AuthFixtureConstant.SINGLE_COUNT, jdbcTemplate.queryForObject(
                AuthFixtureConstant.USER_COUNT_SQL, Integer.class, AuthFixtureConstant.EMAIL));
    }

    @Test
    void simultaneousRefreshCannotCreateTwoValidSuccessors() throws Exception {
        Session original = register(AuthFixtureConstant.EMAIL);
        Responses responses = runTogether(() -> refresh(original.refreshToken()).andReturn());
        responses.assertStatusPair(HttpStatus.OK, HttpStatus.UNAUTHORIZED);
        Session rotated = session(responses.withStatus(HttpStatus.OK));
        profile(rotated.accessToken()).andExpect(status().isUnauthorized());
        refresh(rotated.refreshToken()).andExpect(status().isUnauthorized());
    }

    private Responses runTogether(Callable<MvcResult> action) throws Exception {
        CountDownLatch start = new CountDownLatch(AuthFixtureConstant.SINGLE_COUNT);
        try (ExecutorService executor = Executors.newFixedThreadPool(PARALLEL_REQUESTS)) {
            Future<MvcResult> first = executor.submit(() -> awaitAndRun(start, action));
            Future<MvcResult> second = executor.submit(() -> awaitAndRun(start, action));
            start.countDown();
            return new Responses(first.get(AuthFixtureConstant.TIMEOUT_SECONDS, TimeUnit.SECONDS),
                    second.get(AuthFixtureConstant.TIMEOUT_SECONDS, TimeUnit.SECONDS));
        }
    }

    private MvcResult awaitAndRun(CountDownLatch start, Callable<MvcResult> action) throws Exception {
        start.await();
        return action.call();
    }

    private record Responses(MvcResult first, MvcResult second) {

        private void assertStatusPair(HttpStatus successful, HttpStatus rejected) {
            assertEquals(successful.value(), withStatus(successful).getResponse().getStatus());
            assertEquals(rejected.value(), withStatus(rejected).getResponse().getStatus());
        }

        private MvcResult withStatus(HttpStatus status) {
            return first.getResponse().getStatus() == status.value() ? first : second;
        }
    }
}

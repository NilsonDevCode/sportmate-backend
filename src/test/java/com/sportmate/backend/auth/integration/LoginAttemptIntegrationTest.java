package com.sportmate.backend.auth.integration;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Verifies persistent lockouts, shared password-attempt limits and concurrent requests. */
@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class LoginAttemptIntegrationTest extends AuthIntegrationSupport {

    @Autowired
    LoginAttemptIntegrationTest(WebApplicationContext context, JdbcTemplate jdbcTemplate) {
        super(context, jdbcTemplate);
    }

    @Test
    void fourthFailureLocksAccountAndExpiredLockAllowsLogin() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        failThreeTimes();
        assertLocked(login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.WRONG_PASSWORD)
                .andExpect(status().isTooManyRequests()).andReturn());
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isTooManyRequests());
        jdbcTemplate.update(AuthFixtureConstant.EXPIRE_ACCOUNT_WINDOWS_SQL);
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isOk());
        failThreeTimes();
    }

    @Test
    void successfulLoginResetsFailureCounter() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        failThreeTimes();
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isOk());
        failThreeTimes();
    }

    @Test
    void passwordConfirmationSharesTheSameAttemptCounter() throws Exception {
        Session session = register(AuthFixtureConstant.EMAIL);
        failThreeTimes();
        changePassword(session.accessToken(), AuthFixtureConstant.WRONG_PASSWORD,
                AuthFixtureConstant.NEW_PASSWORD, AuthFixtureConstant.NEW_PASSWORD)
                .andExpect(status().isTooManyRequests());
        deleteAccount(session.accessToken(), AuthFixtureConstant.PASSWORD)
                .andExpect(status().isTooManyRequests());
        profile(session.accessToken()).andExpect(status().isOk());
    }

    @Test
    void ipLimitAppliesBeforeBodyValidationAndCanExpire() throws Exception {
        for (int attempt = AuthFixtureConstant.EMPTY_COUNT; attempt < AuthFixtureConstant.IP_LIMIT; attempt++) {
            postJson(AuthFixtureConstant.LOGIN_PATH, AuthFixtureConstant.EMPTY_BODY).andExpect(status().isBadRequest());
        }
        postJson(AuthFixtureConstant.LOGIN_PATH, AuthFixtureConstant.EMPTY_BODY)
                .andExpect(status().isTooManyRequests()).andExpect(header().exists(HttpHeaders.RETRY_AFTER));
        jdbcTemplate.update(AuthFixtureConstant.EXPIRE_IP_WINDOWS_SQL);
        postJson(AuthFixtureConstant.LOGIN_PATH, AuthFixtureConstant.EMPTY_BODY).andExpect(status().isBadRequest());
    }

    @Test
    void concurrentWrongPasswordsCannotExceedAccountLimit() throws Exception {
        register(AuthFixtureConstant.EMAIL);
        List<Integer> statuses = concurrentFailedLogins();
        assertEquals(AuthFixtureConstant.EXPECTED_CONCURRENT_UNAUTHORIZED,
                countStatus(statuses, HttpStatus.UNAUTHORIZED));
        assertEquals(AuthFixtureConstant.EXPECTED_CONCURRENT_LOCKED,
                countStatus(statuses, HttpStatus.TOO_MANY_REQUESTS));
        login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.PASSWORD).andExpect(status().isTooManyRequests());
    }

    private void failThreeTimes() throws Exception {
        for (int attempt = AuthFixtureConstant.EMPTY_COUNT; attempt < AuthFixtureConstant.FAILED_BEFORE_LOCK; attempt++) {
            login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.WRONG_PASSWORD).andExpect(status().isUnauthorized());
        }
    }

    private void assertLocked(MvcResult result) throws Exception {
        long retrySeconds = Long.parseLong(result.getResponse().getHeader(HttpHeaders.RETRY_AFTER));
        assertTrue(retrySeconds > AuthFixtureConstant.EMPTY_COUNT);
        assertTrue(retrySeconds <= AuthFixtureConstant.LOCK_SECONDS);
        assertEquals(AuthFixtureConstant.TOO_MANY_REQUESTS_CODE, readString(result, AuthFixtureConstant.ERROR_CODE_JSON));
    }

    private List<Integer> concurrentFailedLogins() throws Exception {
        CountDownLatch start = new CountDownLatch(AuthFixtureConstant.SINGLE_COUNT);
        try (ExecutorService executor = Executors.newFixedThreadPool(AuthFixtureConstant.CONCURRENT_ATTEMPTS)) {
            List<Future<Integer>> futures = submitAttempts(executor, start);
            start.countDown();
            List<Integer> statuses = new ArrayList<>();
            for (Future<Integer> future : futures) {
                statuses.add(future.get(AuthFixtureConstant.TIMEOUT_SECONDS, TimeUnit.SECONDS));
            }
            return statuses;
        }
    }

    private List<Future<Integer>> submitAttempts(ExecutorService executor, CountDownLatch start) {
        List<Future<Integer>> futures = new ArrayList<>();
        for (int attempt = AuthFixtureConstant.EMPTY_COUNT; attempt < AuthFixtureConstant.CONCURRENT_ATTEMPTS; attempt++) {
            futures.add(executor.submit(() -> {
                start.await();
                return login(AuthFixtureConstant.EMAIL, AuthFixtureConstant.WRONG_PASSWORD)
                        .andReturn().getResponse().getStatus();
            }));
        }
        return futures;
    }

    private long countStatus(List<Integer> statuses, HttpStatus expected) {
        return statuses.stream().filter(value -> value == expected.value()).count();
    }
}

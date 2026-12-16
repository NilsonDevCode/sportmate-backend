package com.sportmate.backend;

import com.sportmate.backend.configuration.TestcontainersConfiguration;
import org.flywaydb.core.Flyway;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.postgresql.PostgreSQLContainer;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles(TestcontainersConfiguration.TEST_PROFILE)
@Import(TestcontainersConfiguration.class)
class SportmateBackendApplicationTests {

    private static final String CURRENT_DATABASE_QUERY =
            "SELECT current_database()";

    private static final int EXPECTED_PENDING_MIGRATIONS = 0;

    private final Flyway flyway;
    private final JdbcTemplate jdbcTemplate;
    private final PostgreSQLContainer postgresqlContainer;

    @Autowired
    SportmateBackendApplicationTests(
            Flyway flyway,
            JdbcTemplate jdbcTemplate,
            PostgreSQLContainer postgresqlContainer
    ) {
        this.flyway = flyway;
        this.jdbcTemplate = jdbcTemplate;
        this.postgresqlContainer = postgresqlContainer;
    }

    @Test
    void contextLoads() {
        // no-op
    }

    @Test
    void connectsToPostgresqlContainer() {
        String databaseName = jdbcTemplate.queryForObject(
                CURRENT_DATABASE_QUERY,
                String.class
        );

        assertEquals(postgresqlContainer.getDatabaseName(), databaseName);
    }

    @Test
    void validatesFlywayMigrations() {
        flyway.validate();

        assertEquals(
                EXPECTED_PENDING_MIGRATIONS,
                flyway.info().pending().length
        );
    }
}

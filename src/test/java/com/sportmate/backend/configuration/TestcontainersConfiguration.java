package com.sportmate.backend.configuration;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

@TestConfiguration(proxyBeanMethods = TestcontainersConfiguration.PROXY_BEAN_METHODS)
public class TestcontainersConfiguration {

    static final boolean PROXY_BEAN_METHODS = false;

    private static final String POSTGRES_IMAGE = "postgres:17";
    private static final String TEST_DATABASE_NAME = "sportmate_test";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresqlContainer() {
        return new PostgreSQLContainer(POSTGRES_IMAGE)
                .withDatabaseName(TEST_DATABASE_NAME);
    }
}

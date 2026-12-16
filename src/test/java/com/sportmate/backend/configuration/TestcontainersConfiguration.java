package com.sportmate.backend.configuration;

import com.sportmate.backend.auth.infrastructure.security.constant.JwtSecurityConstant;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * Provides isolated PostgreSQL and RSA keys for integration tests.
 */
@TestConfiguration(
        proxyBeanMethods = TestcontainersConfiguration.PROXY_BEAN_METHODS
)
public class TestcontainersConfiguration {

    static final boolean PROXY_BEAN_METHODS = false;

    public static final String TEST_PROFILE = "test";

    private static final String POSTGRES_IMAGE = "postgres:17";

    private static final String TEST_DATABASE_NAME = "sportmate_test";

    @Bean
    @ServiceConnection
    PostgreSQLContainer postgresqlContainer() {
        return new PostgreSQLContainer(POSTGRES_IMAGE)
                .withDatabaseName(TEST_DATABASE_NAME);
    }

    @Bean
    public KeyPair jwtKeyPair() throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance(
                JwtSecurityConstant.RSA_ALGORITHM
        );

        generator.initialize(JwtSecurityConstant.RSA_KEY_SIZE);

        return generator.generateKeyPair();
    }
}
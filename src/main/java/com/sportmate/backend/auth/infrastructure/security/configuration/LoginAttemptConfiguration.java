package com.sportmate.backend.auth.infrastructure.security.configuration;

import com.sportmate.backend.auth.infrastructure.security.properties.LoginAttemptProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Enables credential attempt configuration and expired-record cleanup. */
@Configuration
@EnableConfigurationProperties(LoginAttemptProperties.class)
@EnableScheduling
public class LoginAttemptConfiguration {
}

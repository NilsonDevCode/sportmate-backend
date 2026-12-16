package com.sportmate.backend.auth.infrastructure.security.configuration;

import com.sportmate.backend.auth.infrastructure.security.properties.LoginAttemptProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Enables credential attempt configuration. */
@Configuration
@EnableConfigurationProperties(LoginAttemptProperties.class)
public class LoginAttemptConfiguration {
}

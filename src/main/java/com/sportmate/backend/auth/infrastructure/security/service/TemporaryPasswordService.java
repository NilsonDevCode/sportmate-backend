package com.sportmate.backend.auth.infrastructure.security.service;

import java.security.SecureRandom;
import java.util.Base64;
import org.springframework.stereotype.Component;

/** Generates high-entropy initial municipal credentials for the future local CLI. */
@Component
public class TemporaryPasswordService {

    private static final int PASSWORD_RANDOM_BYTES = 24;
    private final SecureRandom random = new SecureRandom();

    public String generate() {
        byte[] bytes = new byte[PASSWORD_RANDOM_BYTES];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}

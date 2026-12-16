package com.sportmate.backend.auth.infrastructure.security.configuration;

import java.security.SecureRandom;
import java.util.Arrays;
import java.util.Base64;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

/** Loads an independent AES key for protecting TOTP secrets at rest. */
@Configuration
public class MunicipalMfaKeyConfiguration {

    private static final String AES = "AES";
    private static final int KEY_BYTES = 32;
    private static final byte CLEAR_BYTE = 0;
    private static final String TEST_PROFILE = "test";
    private static final String NON_TEST_PROFILE = "!test";
    private static final String KEY_PROPERTY = "${SPORTMATE_MFA_ENCRYPTION_KEY}";
    private static final String INVALID_KEY = "MFA encryption key must contain 32 Base64-encoded bytes";

    @Bean
    @Profile(NON_TEST_PROFILE)
    public SecretKey municipalMfaKey(@Value(KEY_PROPERTY) String encodedKey) {
        byte[] bytes = Base64.getDecoder().decode(encodedKey);
        try {
            if (bytes.length != KEY_BYTES) {
                throw new IllegalStateException(INVALID_KEY);
            }
            return new SecretKeySpec(bytes, AES);
        } finally {
            Arrays.fill(bytes, CLEAR_BYTE);
        }
    }

    @Bean
    @Profile(TEST_PROFILE)
    public SecretKey testMunicipalMfaKey() {
        byte[] bytes = new byte[KEY_BYTES];
        new SecureRandom().nextBytes(bytes);
        try {
            return new SecretKeySpec(bytes, AES);
        } finally {
            Arrays.fill(bytes, CLEAR_BYTE);
        }
    }
}

package com.sportmate.backend.auth.infrastructure.security.service;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.UUID;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Exercises authenticated encryption and its binding to the user identity. */
class MunicipalMfaCipherTest {

    private static final String AES = "AES";
    private static final int KEY_LENGTH = 32;
    private static final int FIRST_INDEX = 0;
    private static final int BIT_MASK = 1;
    private static final byte[] SECRET = "12345678901234567890".getBytes(StandardCharsets.US_ASCII);
    private static final UUID OWNER = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
    private static final UUID OTHER = UUID.fromString("550e8400-e29b-41d4-a716-446655440001");
    private final MunicipalMfaCipher cipher = new MunicipalMfaCipher(
            new SecretKeySpec(new byte[KEY_LENGTH], AES));

    @Test
    void encryptsAndDecryptsSecret() {
        byte[] encrypted = cipher.encrypt(OWNER, SECRET);
        assertFalse(Arrays.equals(SECRET, encrypted));
        assertArrayEquals(SECRET, cipher.decrypt(OWNER, encrypted));
    }

    @Test
    void usesFreshNonce() {
        assertFalse(Arrays.equals(cipher.encrypt(OWNER, SECRET), cipher.encrypt(OWNER, SECRET)));
    }

    @Test
    void rejectsAlteredCiphertext() {
        byte[] encrypted = cipher.encrypt(OWNER, SECRET);
        encrypted[FIRST_INDEX] ^= BIT_MASK;
        assertThrows(IllegalStateException.class, () -> cipher.decrypt(OWNER, encrypted));
    }

    @Test
    void rejectsSecretCopiedToAnotherAccount() {
        byte[] encrypted = cipher.encrypt(OWNER, SECRET);
        assertThrows(IllegalStateException.class, () -> cipher.decrypt(OTHER, encrypted));
    }
}

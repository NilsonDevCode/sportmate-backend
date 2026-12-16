package com.sportmate.backend.auth.infrastructure.security.service;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.UUID;
import javax.crypto.Cipher;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import org.springframework.stereotype.Component;

/** Encrypts TOTP secrets with AES-GCM and binds them to their account. */
@Component
public class MunicipalMfaCipher {

    private static final String TRANSFORMATION = "AES/GCM/NoPadding";
    private static final int NONCE_BYTES = 12;
    private static final int TAG_BITS = 128;
    private static final int TAG_BYTES = TAG_BITS / Byte.SIZE;
    private static final String FAILURE = "Unable to process municipal MFA secret";
    private final SecretKey key;
    private final SecureRandom random = new SecureRandom();

    public MunicipalMfaCipher(SecretKey municipalMfaKey) {
        this.key = municipalMfaKey;
    }

    public byte[] encrypt(UUID userId, byte[] secret) {
        byte[] nonce = new byte[NONCE_BYTES];
        random.nextBytes(nonce);
        byte[] ciphertext = process(Cipher.ENCRYPT_MODE, userId, nonce, secret);
        return ByteBuffer.allocate(nonce.length + ciphertext.length)
                .put(nonce).put(ciphertext).array();
    }

    public byte[] decrypt(UUID userId, byte[] encrypted) {
        if (encrypted == null || encrypted.length <= NONCE_BYTES + TAG_BYTES) {
            throw new IllegalStateException(FAILURE);
        }
        ByteBuffer buffer = ByteBuffer.wrap(encrypted);
        byte[] nonce = new byte[NONCE_BYTES];
        byte[] ciphertext = new byte[encrypted.length - NONCE_BYTES];
        buffer.get(nonce).get(ciphertext);
        return process(Cipher.DECRYPT_MODE, userId, nonce, ciphertext);
    }

    private byte[] process(int mode, UUID userId, byte[] nonce, byte[] input) {
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(mode, key, new GCMParameterSpec(TAG_BITS, nonce));
            cipher.updateAAD(userId.toString().getBytes(StandardCharsets.UTF_8));
            return cipher.doFinal(input);
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(FAILURE, exception);
        }
    }
}

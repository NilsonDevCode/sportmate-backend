package com.sportmate.backend.auth.integration;

import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.time.Instant;
import java.util.Locale;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

/** Independent test authenticator; never uses the production TOTP implementation. */
final class MunicipalTotpFixture {

    private static final String ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    private static final String SECRET_PREFIX = "secret=";
    private static final String QUERY_SEPARATOR = "&";
    private static final String HMAC = "HmacSHA1";
    private static final String CODE_FORMAT = "%06d";
    private static final String FAILURE = "Missing or invalid test authenticator secret";
    private static final int BITS_PER_SYMBOL = 5;
    private static final int BYTE_MASK = 255;
    private static final int INITIAL = 0;
    private static final int LAST_BYTE_OFFSET = 1;
    private static final int OFFSET_MASK = 15;
    private static final int POSITIVE_MASK = 0x7FFFFFFF;
    private static final int MODULUS = 1_000_000;
    private static final long PERIOD = 30L;
    private static final long WINDOW = 1L;

    private MunicipalTotpFixture() {
        // no-op
    }

    static String currentCode(String uri) throws GeneralSecurityException {
        return code(uri, currentStep());
    }

    static String wrongCode(String uri) throws GeneralSecurityException {
        long step = currentStep();
        for (int candidate = INITIAL; candidate < MODULUS; candidate++) {
            String value = String.format(Locale.ROOT, CODE_FORMAT, candidate);
            if (!value.equals(code(uri, step - WINDOW)) && !value.equals(code(uri, step))
                    && !value.equals(code(uri, step + WINDOW))) {
                return value;
            }
        }
        throw new IllegalStateException(FAILURE);
    }

    private static long currentStep() {
        return Instant.now().getEpochSecond() / PERIOD;
    }

    private static String code(String uri, long step) throws GeneralSecurityException {
        Mac mac = Mac.getInstance(HMAC);
        mac.init(new SecretKeySpec(decodeSecret(uri), HMAC));
        byte[] hash = mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());
        int offset = hash[hash.length - LAST_BYTE_OFFSET] & OFFSET_MASK;
        int number = ByteBuffer.wrap(hash, offset, Integer.BYTES).getInt() & POSITIVE_MASK;
        return String.format(Locale.ROOT, CODE_FORMAT, number % MODULUS);
    }

    private static byte[] decodeSecret(String uri) {
        for (String part : URI.create(uri).getRawQuery().split(QUERY_SEPARATOR)) {
            if (part.startsWith(SECRET_PREFIX)) {
                return decodeBase32(part.substring(SECRET_PREFIX.length()));
            }
        }
        throw new IllegalArgumentException(FAILURE);
    }

    private static byte[] decodeBase32(String value) {
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        int buffer = INITIAL;
        int bits = INITIAL;
        for (char character : value.toCharArray()) {
            int digit = ALPHABET.indexOf(character);
            if (digit < INITIAL) {
                throw new IllegalArgumentException(FAILURE);
            }
            buffer = (buffer << BITS_PER_SYMBOL) | digit;
            bits += BITS_PER_SYMBOL;
            if (bits >= Byte.SIZE) {
                bits -= Byte.SIZE;
                result.write((buffer >>> bits) & BYTE_MASK);
            }
        }
        return result.toByteArray();
    }
}

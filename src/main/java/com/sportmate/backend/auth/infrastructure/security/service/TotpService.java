package com.sportmate.backend.auth.infrastructure.security.service;

import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.util.Locale;
import java.util.OptionalLong;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.stereotype.Component;

/** Implements RFC 6238 using the JDK HMAC primitive (SHA-1 for authenticator compatibility). */
@Component
public class TotpService {

    private static final String HMAC_ALGORITHM = "HmacSHA1";
    private static final int SECRET_BYTES = 20;
    private static final int FIRST_INDEX = 0;
    private static final int LAST_BYTE_OFFSET = 1;
    private static final int DYNAMIC_OFFSET_MASK = 0x0F;
    private static final int POSITIVE_INTEGER_MASK = 0x7FFFFFFF;
    private static final int CODE_MODULUS = 1_000_000;
    private static final int CLOCK_WINDOW_STEPS = 1;
    private static final String CODE_FORMAT = "%0" + MunicipalAuthConstant.TOTP_DIGITS + "d";
    private static final String FAILURE = "Unable to calculate TOTP";
    private final SecureRandom random = new SecureRandom();

    public byte[] generateSecret() {
        byte[] secret = new byte[SECRET_BYTES];
        random.nextBytes(secret);
        return secret;
    }

    public OptionalLong verify(byte[] secret, String code, Instant now, Long lastUsedStep) {
        if (code == null || !code.matches(MunicipalAuthConstant.TOTP_PATTERN)) {
            return OptionalLong.empty();
        }
        long current = Math.floorDiv(now.getEpochSecond(), MunicipalAuthConstant.TOTP_PERIOD_SECONDS);
        for (long step = current - CLOCK_WINDOW_STEPS; step <= current + CLOCK_WINDOW_STEPS; step++) {
            if (step >= FIRST_INDEX && (lastUsedStep == null || step > lastUsedStep)
                    && matches(code, generateCode(secret, step))) {
                return OptionalLong.of(step);
            }
        }
        return OptionalLong.empty();
    }

    String generateCode(byte[] secret, long step) {
        byte[] hash = calculateHmac(secret, step);
        int offset = hash[hash.length - LAST_BYTE_OFFSET] & DYNAMIC_OFFSET_MASK;
        int number = ByteBuffer.wrap(hash, offset, Integer.BYTES).getInt() & POSITIVE_INTEGER_MASK;
        return String.format(Locale.ROOT, CODE_FORMAT, number % CODE_MODULUS);
    }

    private byte[] calculateHmac(byte[] secret, long step) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGORITHM);
            mac.init(new SecretKeySpec(secret, HMAC_ALGORITHM));
            return mac.doFinal(ByteBuffer.allocate(Long.BYTES).putLong(step).array());
        } catch (GeneralSecurityException exception) {
            throw new IllegalStateException(FAILURE, exception);
        }
    }

    private boolean matches(String actual, String expected) {
        return MessageDigest.isEqual(actual.getBytes(StandardCharsets.US_ASCII),
                expected.getBytes(StandardCharsets.US_ASCII));
    }
}

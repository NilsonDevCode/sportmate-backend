package com.sportmate.backend.auth.infrastructure.security.service;

import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.regex.Pattern;
import org.springframework.stereotype.Component;

/** Generates opaque refresh tokens and computes their storage hashes. */
@Component
public class RefreshTokenService {

    private static final String HASH_ALGORITHM = "SHA-256";
    private static final String HASH_UNAVAILABLE_MESSAGE = "SHA-256 is unavailable";
    private static final Pattern TOKEN_PATTERN = Pattern.compile(
            AuthTokenConstant.REFRESH_TOKEN_PATTERN
    );

    private final SecureRandom secureRandom = new SecureRandom();

    public String generate() {
        byte[] bytes = new byte[AuthTokenConstant.REFRESH_TOKEN_RANDOM_BYTES];
        secureRandom.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public boolean isValidFormat(String token) {
        return token != null
                && token.length() == AuthTokenConstant.REFRESH_TOKEN_LENGTH
                && TOKEN_PATTERN.matcher(token).matches();
    }

    public String hash(String token) {
        try {
            MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);
            return HexFormat.of().formatHex(
                    digest.digest(token.getBytes(StandardCharsets.UTF_8))
            );
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(HASH_UNAVAILABLE_MESSAGE, exception);
        }
    }
}

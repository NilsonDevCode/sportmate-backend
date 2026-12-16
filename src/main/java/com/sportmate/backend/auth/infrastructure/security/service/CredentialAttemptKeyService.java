package com.sportmate.backend.auth.infrastructure.security.service;

import com.sportmate.backend.auth.application.constant.LoginAttemptConstant;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import org.springframework.stereotype.Component;

/** Derives scoped counter keys without persisting clear-text email or address values. */
@Component
public class CredentialAttemptKeyService {

    public String accountKey(String normalizedEmail) {
        return LoginAttemptConstant.ACCOUNT_KEY_PREFIX + hash(normalizedEmail);
    }

    public String ipKey(String remoteAddress) {
        return LoginAttemptConstant.IP_KEY_PREFIX + hash(remoteAddress);
    }

    private String hash(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance(LoginAttemptConstant.HASH_ALGORITHM);
            return HexFormat.of().formatHex(digest.digest(value.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException(LoginAttemptConstant.HASH_UNAVAILABLE_MESSAGE, exception);
        }
    }
}

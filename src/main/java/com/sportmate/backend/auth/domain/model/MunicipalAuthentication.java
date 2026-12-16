package com.sportmate.backend.auth.domain.model;

import java.time.Instant;
import java.util.UUID;

/** Holds persisted challenge and encrypted authenticator data. */
public record MunicipalAuthentication(
        UUID userId,
        String challengeHash,
        Instant challengeExpiresAt,
        String credentialFingerprint,
        byte[] encryptedSecret,
        Long lastUsedStep
) {
    private static final String REDACTED = "MunicipalAuthentication[redacted]";

    @Override
    public String toString() {
        return REDACTED;
    }
}

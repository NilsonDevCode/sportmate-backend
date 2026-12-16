package com.sportmate.backend.auth.domain.model;

import java.time.Instant;

/** Represents the locked state of an account or address attempt window. */
public record CredentialAttemptState(String key, int count, Instant expiresAt) {

    public boolean isExpired(Instant now) {
        return !expiresAt.isAfter(now);
    }

    public boolean hasReachedLimit(int limit) {
        return count >= limit;
    }
}

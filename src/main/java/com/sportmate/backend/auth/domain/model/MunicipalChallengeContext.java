package com.sportmate.backend.auth.domain.model;

import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;

/** Groups an authenticated challenge with its locked account. */
public record MunicipalChallengeContext(UserEntity user, MunicipalAuthentication authentication) {
    private static final String REDACTED = "MunicipalChallengeContext[redacted]";

    @Override
    public String toString() {
        return REDACTED;
    }
}

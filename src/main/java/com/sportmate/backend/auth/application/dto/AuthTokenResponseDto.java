package com.sportmate.backend.auth.application.dto;

import java.time.Instant;

/** Represents the credentials issued for an authentication session. */
public record AuthTokenResponseDto(
        String accessToken,
        String refreshToken,
        String tokenType,
        Instant accessTokenExpiresAt,
        Instant refreshTokenExpiresAt
) {
    private static final String REDACTED_DESCRIPTION =
            "AuthTokenResponseDto[tokens redacted]";

    @Override
    public String toString() {
        return REDACTED_DESCRIPTION;
    }
}

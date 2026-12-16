package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Represents a refresh or logout request. */
public record RefreshTokenRequestDto(
        @NotBlank
        @Size(min = AuthTokenConstant.REFRESH_TOKEN_LENGTH,
                max = AuthTokenConstant.REFRESH_TOKEN_LENGTH)
        @Pattern(regexp = AuthTokenConstant.REFRESH_TOKEN_PATTERN)
        String refreshToken
) {
    private static final String REDACTED_DESCRIPTION =
            "RefreshTokenRequestDto[token redacted]";

    @Override
    public String toString() {
        return REDACTED_DESCRIPTION;
    }
}

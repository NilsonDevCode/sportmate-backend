package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Requests authenticator setup using a restricted challenge. */
public record MunicipalChallengeRequestDto(
        @NotBlank @Pattern(regexp = AuthTokenConstant.REFRESH_TOKEN_PATTERN)
        String challengeToken
) {
    @Override
    public String toString() {
        return MunicipalAuthConstant.REDACTED;
    }
}

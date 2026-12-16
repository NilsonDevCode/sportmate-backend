package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

/** Verifies an authenticator code for a restricted challenge. */
public record MunicipalTotpRequestDto(
        @NotBlank @Pattern(regexp = AuthTokenConstant.REFRESH_TOKEN_PATTERN)
        String challengeToken,
        @NotBlank @Pattern(regexp = MunicipalAuthConstant.TOTP_PATTERN)
        String code
) {
    @Override
    public String toString() {
        return MunicipalAuthConstant.REDACTED;
    }
}

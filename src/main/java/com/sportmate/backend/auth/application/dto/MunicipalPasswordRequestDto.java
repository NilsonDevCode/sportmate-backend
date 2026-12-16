package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Replaces a temporary password after its successful authentication. */
public record MunicipalPasswordRequestDto(
        @NotBlank @Pattern(regexp = AuthTokenConstant.REFRESH_TOKEN_PATTERN)
        String challengeToken,
        @NotBlank @Size(min = AuthCredentialConstant.MIN_PASSWORD_LENGTH,
                max = AuthCredentialConstant.MAX_PASSWORD_BYTES)
        String newPassword,
        @NotBlank @Size(min = AuthCredentialConstant.MIN_PASSWORD_LENGTH,
                max = AuthCredentialConstant.MAX_PASSWORD_BYTES)
        String newPasswordConfirmation
) {
    @Override
    public String toString() {
        return MunicipalAuthConstant.REDACTED;
    }
}

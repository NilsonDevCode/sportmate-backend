package com.sportmate.backend.user.application.dto;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Represents an authenticated user's password change request. */
public record ChangePasswordRequestDto(
        @NotBlank
        @Size(max = AuthCredentialConstant.MAX_PASSWORD_BYTES)
        String currentPassword,

        @NotBlank
        @Size(
                min = AuthCredentialConstant.MIN_PASSWORD_LENGTH,
                max = AuthCredentialConstant.MAX_PASSWORD_BYTES
        )
        String newPassword,

        @NotBlank
        @Size(
                min = AuthCredentialConstant.MIN_PASSWORD_LENGTH,
                max = AuthCredentialConstant.MAX_PASSWORD_BYTES
        )
        String newPasswordConfirmation
) {

    private static final String REDACTED_DESCRIPTION =
            "ChangePasswordRequestDto[credentials redacted]";

    @Override
    public String toString() {
        return REDACTED_DESCRIPTION;
    }
}

package com.sportmate.backend.user.application.dto;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Requires the current password to confirm voluntary account deletion. */
public record DeleteAccountRequestDto(
        @NotBlank
        @Size(max = AuthCredentialConstant.MAX_PASSWORD_BYTES)
        String currentPassword
) {

    private static final String REDACTED_DESCRIPTION =
            "DeleteAccountRequestDto[credentials redacted]";

    @Override
    public String toString() {
        return REDACTED_DESCRIPTION;
    }
}

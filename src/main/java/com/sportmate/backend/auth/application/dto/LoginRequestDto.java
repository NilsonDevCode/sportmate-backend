package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Represents a user authentication request.
 */
public record LoginRequestDto(

        @NotBlank
        @Email
        @Size(max = UserSchemaConstant.EMAIL_LENGTH)
        String email,

        @NotBlank
        @Size(max = AuthCredentialConstant.MAX_PASSWORD_BYTES)
        String password
) {

    private static final String REDACTED_DESCRIPTION =
            "LoginRequestDto[credentials redacted]";

    @Override
    public String toString() {
        return REDACTED_DESCRIPTION;
    }
}
package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.AuthCredentialConstant;
import com.sportmate.backend.geography.constant.GeographySearchConstant;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Represents a public citizen registration request.
 */
public record RegisterRequestDto(

        @NotBlank
        @Email
        @Size(max = UserSchemaConstant.EMAIL_LENGTH)
        String email,

        @NotBlank
        @Size(
                min = AuthCredentialConstant.MIN_PASSWORD_LENGTH,
                max = AuthCredentialConstant.MAX_PASSWORD_BYTES
        )
        String password,

        @NotBlank
        @Size(
                min = AuthCredentialConstant.MIN_PASSWORD_LENGTH,
                max = AuthCredentialConstant.MAX_PASSWORD_BYTES
        )
        String passwordConfirmation,

        @NotBlank
        @Size(max = UserSchemaConstant.FIRST_NAME_LENGTH)
        String firstName,

        @NotBlank
        @Size(max = UserSchemaConstant.LAST_NAME_LENGTH)
        String lastName,

        @NotNull
        @Positive
        Long municipalityId,

        @Positive
        Long localityId,

        @Size(
                min = GeographySearchConstant.POSTAL_CODE_LENGTH,
                max = GeographySearchConstant.POSTAL_CODE_LENGTH
        )
        String postalCode
) {

    private static final String REDACTED_DESCRIPTION =
            "RegisterRequestDto[credentials redacted]";

    @Override
    public String toString() {
        return REDACTED_DESCRIPTION;
    }
}

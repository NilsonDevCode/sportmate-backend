package com.sportmate.backend.user.application.dto;

import com.sportmate.backend.geography.constant.GeographySearchConstant;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/**
 * Represents a complete replacement of the user's residence selection.
 */
public record UserResidenceRequestDto(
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
}

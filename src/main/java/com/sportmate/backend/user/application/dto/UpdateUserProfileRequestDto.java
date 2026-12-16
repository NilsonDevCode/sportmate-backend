package com.sportmate.backend.user.application.dto;

import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Size;

/**
 * Represents a partial update of the authenticated citizen's profile.
 * Null top-level fields are treated as unchanged.
 */
public record UpdateUserProfileRequestDto(
        @Size(max = UserSchemaConstant.FIRST_NAME_LENGTH)
        String firstName,

        @Size(max = UserSchemaConstant.LAST_NAME_LENGTH)
        String lastName,

        @Valid
        UserResidenceRequestDto residence
) {

    public boolean hasChanges() {
        return firstName != null
                || lastName != null
                || residence != null;
    }
}

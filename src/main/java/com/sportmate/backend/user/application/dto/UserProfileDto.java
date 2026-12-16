package com.sportmate.backend.user.application.dto;

import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents the authenticated user's own profile.
 */
public record UserProfileDto(
        UUID id,
        String email,
        String firstName,
        String lastName,
        UserRoleEnum role,
        Long municipalityId,
        Long localityId,
        String postalCode,
        Instant createdAt,
        Instant updatedAt
) {
}

package com.sportmate.backend.operator.application.dto;

import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import java.util.UUID;

public record OperatorUserDto(UUID id, String email, String firstName, String lastName,
        UserRoleEnum role, boolean enabled, UUID townHallId) {
}

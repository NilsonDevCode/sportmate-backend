package com.sportmate.backend.townhall.application.dto;

import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import java.util.UUID;

/** Internal staff details, without password hashes or authentication secrets. */
public record MunicipalStaffDto(UUID userId, UUID townHallId, String email, String firstName,
        String lastName, MunicipalManagementScopeEnum managementScope, Long localityId,
        boolean enabled, MunicipalAccessStateEnum accessState) {
}

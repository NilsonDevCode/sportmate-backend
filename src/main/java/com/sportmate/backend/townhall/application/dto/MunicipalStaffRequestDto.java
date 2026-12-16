package com.sportmate.backend.townhall.application.dto;

import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Internal CLI input for creating or updating a municipal worker. */
public record MunicipalStaffRequestDto(
        @NotBlank @Email @Size(max = UserSchemaConstant.EMAIL_LENGTH) String email,
        @NotBlank @Size(max = UserSchemaConstant.FIRST_NAME_LENGTH) String firstName,
        @NotBlank @Size(max = UserSchemaConstant.LAST_NAME_LENGTH) String lastName,
        @NotNull MunicipalManagementScopeEnum managementScope,
        @Positive Long localityId) {
}

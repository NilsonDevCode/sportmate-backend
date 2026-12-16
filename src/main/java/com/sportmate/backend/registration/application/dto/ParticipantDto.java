package com.sportmate.backend.registration.application.dto;

import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import java.util.UUID;

public record ParticipantDto(UUID registrationId, UUID userId, String firstName, String lastName,
        RegistrationStatusEnum status) {
}

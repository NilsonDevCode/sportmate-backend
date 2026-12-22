package com.sportmate.backend.registration.application.dto;

import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import java.util.UUID;

public record ParticipantDetailsDto(UUID registrationId, String firstName, String lastName,
        String municipalityName, String localityName, RegistrationStatusEnum status, boolean canExpel) {
}

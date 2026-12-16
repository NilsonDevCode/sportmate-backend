package com.sportmate.backend.registration.application.dto;

import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import java.time.Instant;
import java.util.UUID;

public record RegistrationDto(UUID id, UUID eventId, UUID userId, RegistrationStatusEnum status,
        Instant registeredAt, Instant updatedAt, Long reconfirmationRevision) {
}

package com.sportmate.backend.registration.application.mapper;

import com.sportmate.backend.registration.application.dto.ParticipantDto;
import com.sportmate.backend.registration.application.dto.RegistrationDto;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import org.springframework.stereotype.Component;

@Component
public class RegistrationMapper {

    private final UserRepository users;

    public RegistrationMapper(UserRepository users) {
        this.users = users;
    }

    public RegistrationDto toDto(EventRegistrationEntity registration) {
        return new RegistrationDto(registration.getId(), registration.getEventId(), registration.getUserId(),
                registration.getStatus(), registration.getRegisteredAt(), registration.getUpdatedAt(), registration.getReconfirmationRevision());
    }

    public ParticipantDto toParticipant(EventRegistrationEntity registration) {
        if (registration.getUserId() == null) {
            return anonymous(registration);
        }
        return users.findById(registration.getUserId()).map(user -> new ParticipantDto(registration.getId(),
                user.getId(), user.getFirstName(), user.getLastName(), registration.getStatus()))
                .orElseGet(() -> anonymous(registration));
    }

    private ParticipantDto anonymous(EventRegistrationEntity registration) {
        return new ParticipantDto(registration.getId(), null, null, null, registration.getStatus());
    }
}

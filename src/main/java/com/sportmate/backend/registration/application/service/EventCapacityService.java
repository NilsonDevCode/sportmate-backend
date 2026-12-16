package com.sportmate.backend.registration.application.service;

import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.registration.infrastructure.persistence.repository.EventRegistrationRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
public class EventCapacityService {

    private final EventRegistrationRepository registrations;

    public EventCapacityService(EventRegistrationRepository registrations) {
        this.registrations = registrations;
    }

    public long occupied(UUID eventId) {
        return registrations.countByEventIdAndStatusIn(eventId, RegistrationStatusEnum.occupying());
    }

    public boolean hasOtherParticipants(UUID eventId, UUID organizerId) {
        return registrations.findAllByEventIdAndStatusIn(eventId, RegistrationStatusEnum.occupying()).stream()
                .anyMatch(registration -> organizerId == null || !organizerId.equals(registration.getUserId()));
    }

    /** Caller must hold the event row lock. */
    public void cancelAll(UUID eventId, Instant now) {
        registrations.findAllByEventIdAndStatusIn(eventId, RegistrationStatusEnum.occupying())
                .forEach(registration -> registration.cancel(now));
    }

    public boolean occupies(EventRegistrationEntity registration) {
        return RegistrationStatusEnum.occupying().contains(registration.getStatus());
    }
}

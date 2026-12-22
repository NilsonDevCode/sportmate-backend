package com.sportmate.backend.event.application.dto;

import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.domain.enumeration.EventStatusEnum;
import java.time.Instant;
import java.util.UUID;

public record EventDto(UUID id, EventOrganizerTypeEnum organizerType, UUID organizerUserId, UUID townHallId,
        String organizerName, Long sportId, Long municipalityId, Long localityId, EventLocationDto location, String title,
        String description, String mapsUrl, int capacity, long occupiedPlaces, long availablePlaces,
        Instant startsAt, Instant endsAt, EventStatusEnum status, long revision, String cancellationReason) {
}

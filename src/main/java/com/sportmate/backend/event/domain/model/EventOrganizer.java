package com.sportmate.backend.event.domain.model;

import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import java.util.UUID;

public record EventOrganizer(EventOrganizerTypeEnum type, UUID userId, UUID townHallId) {
}

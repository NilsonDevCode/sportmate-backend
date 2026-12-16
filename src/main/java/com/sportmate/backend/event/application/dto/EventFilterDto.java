package com.sportmate.backend.event.application.dto;

import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;

public record EventFilterDto(Long municipalityId, Long localityId, EventOrganizerTypeEnum organizerType,
        int page, int size) {
}

package com.sportmate.backend.event.application.dto;

import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.sport.domain.enumeration.SportCategoryEnum;
import java.time.Instant;

public record EventFilterDto(Long municipalityId, Long localityId, EventOrganizerTypeEnum organizerType,
        int page, int size, Long communityId, Long provinceId, String postalCode, Long sportId,
        SportCategoryEnum category, Instant from, Instant to, Boolean availableOnly, String text) {

    public EventFilterDto(Long municipalityId, Long localityId, EventOrganizerTypeEnum organizerType, int page, int size) {
        this(municipalityId, localityId, organizerType, page, size, null, null, null, null, null, null, null, null, null);
    }

    public EventFilterDto withMunicipalTerritory(Long municipalityId, Long localityId) {
        return new EventFilterDto(municipalityId, localityId, EventOrganizerTypeEnum.MUNICIPAL, page, size,
                communityId, provinceId, postalCode, sportId, category, from, to, availableOnly, text);
    }
}

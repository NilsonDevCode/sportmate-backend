package com.sportmate.backend.townhall.application.dto;

import java.util.UUID;

/** Municipal institution and its geographical identity, without staff data. */
public record TownHallDto(
        UUID id,
        Long municipalityId,
        String municipalityCode,
        String municipalityName,
        Long provinceId,
        String provinceName,
        boolean active
) {
}

package com.sportmate.backend.geography.application.dto;

import java.util.List;

/**
 * Represents a municipality or locality returned by a geographical search.
 */
public record GeographySearchResultDto(
        String type,
        Long municipalityId,
        String municipalityCode,
        String municipalityName,
        Long localityId,
        String localityCode,
        String localityName,
        String localityKind,
        String parentLocalityName,
        Long provinceId,
        String provinceName,
        Long autonomousCommunityId,
        String autonomousCommunityName,
        Long countryId,
        String countryName,
        List<String> postalCodes
) {
}
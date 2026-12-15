package com.sportmate.backend.geography.application.dto;

import java.util.List;

/**
 * Represents a paginated geographical search response.
 */
public record GeographySearchResponseDto(
        List<GeographySearchResultDto> results,
        int page,
        int size,
        boolean hasMore
) {
}
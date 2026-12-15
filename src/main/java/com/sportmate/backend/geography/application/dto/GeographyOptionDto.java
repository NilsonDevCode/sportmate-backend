package com.sportmate.backend.geography.application.dto;

/**
 * Represents a selectable geographical option.
 */
public record GeographyOptionDto(
        Long id,
        String code,
        String name
) {
}
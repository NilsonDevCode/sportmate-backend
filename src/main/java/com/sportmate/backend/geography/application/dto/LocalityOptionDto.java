package com.sportmate.backend.geography.application.dto;

/**
 * Represents a selectable locality with its territorial context.
 */
public record LocalityOptionDto(
        Long id,
        String code,
        String name,
        String kind,
        Long parentId,
        String parentName
) {
}
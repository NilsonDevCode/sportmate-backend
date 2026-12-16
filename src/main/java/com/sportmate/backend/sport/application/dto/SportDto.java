package com.sportmate.backend.sport.application.dto;

import com.sportmate.backend.sport.domain.enumeration.SportCategoryEnum;

/** Public catalogue item; categoryName is the human-readable label. */
public record SportDto(Long id, String code, String name, SportCategoryEnum category,
        String categoryName) {
}

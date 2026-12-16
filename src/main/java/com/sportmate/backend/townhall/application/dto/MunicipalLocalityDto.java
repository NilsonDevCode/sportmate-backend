package com.sportmate.backend.townhall.application.dto;

/** A geographical option available for municipal management. */
public record MunicipalLocalityDto(Long id, String name, String ineCode, Long parentId, String kind) {
}

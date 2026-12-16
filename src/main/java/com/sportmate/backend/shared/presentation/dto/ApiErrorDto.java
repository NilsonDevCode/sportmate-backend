package com.sportmate.backend.shared.presentation.dto;

import java.util.List;

/** Defines a consistent error response without rejected or sensitive values. */
public record ApiErrorDto(int status, String code, String message, List<String> invalidFields) {
}

package com.sportmate.backend.registration.application.dto;

import java.util.List;

public record RegistrationPageDto<T>(List<T> items, int page, int totalPages, long totalElements) {
    public RegistrationPageDto {
        items = List.copyOf(items);
    }
}

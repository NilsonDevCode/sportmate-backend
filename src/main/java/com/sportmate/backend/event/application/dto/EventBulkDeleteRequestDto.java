package com.sportmate.backend.event.application.dto;

import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;
import java.util.UUID;

public record EventBulkDeleteRequestDto(@NotEmpty @Size(max = EventBulkDeleteRequestDto.MAX_EVENTS) List<@NotNull UUID> eventIds) {
    public static final int MAX_EVENTS = 100;
}

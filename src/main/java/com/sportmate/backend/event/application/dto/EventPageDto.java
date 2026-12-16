package com.sportmate.backend.event.application.dto;

import java.util.List;

public record EventPageDto(List<EventDto> events, int page, int totalPages, long totalElements) {
    public EventPageDto {
        events = List.copyOf(events);
    }
}

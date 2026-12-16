package com.sportmate.backend.notification.application.dto;

import java.util.List;

public record NotificationPageDto(List<NotificationDto> content, int page, long totalElements, long unreadCount) {
    public NotificationPageDto {
        content = List.copyOf(content);
    }
}

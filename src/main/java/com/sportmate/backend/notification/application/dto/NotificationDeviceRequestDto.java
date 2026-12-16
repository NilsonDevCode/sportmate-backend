package com.sportmate.backend.notification.application.dto;

import com.sportmate.backend.notification.application.constant.NotificationConstant;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NotificationDeviceRequestDto(@NotBlank @Size(max = NotificationConstant.INSTALLATION_ID_MAX_LENGTH) String installationId) {

    @Override
    public String toString() {
        return NotificationConstant.DEVICE_REDACTED;
    }
}

package com.sportmate.backend.notification.domain.model;

import com.sportmate.backend.notification.application.constant.NotificationConstant;
import java.util.UUID;

public record PushDevice(UUID sessionId, String installationId) {

    @Override
    public String toString() {
        return NotificationConstant.DEVICE_REDACTED;
    }
}

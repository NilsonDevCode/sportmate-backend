package com.sportmate.backend.notification.application.service;

import com.sportmate.backend.event.application.service.EventAccessService;
import com.sportmate.backend.notification.application.constant.NotificationConstant;
import com.sportmate.backend.notification.infrastructure.persistence.repository.PushRepository;
import java.time.Clock;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class NotificationDeviceService {

    private static final Pattern INSTALLATION_ID_PATTERN = Pattern.compile("[A-Za-z0-9_-]+");

    private final EventAccessService access;
    private final PushRepository devices;
    private final Clock clock;

    public NotificationDeviceService(EventAccessService access, PushRepository devices, Clock clock) {
        this.access = access;
        this.devices = devices;
        this.clock = clock;
    }

    @Transactional
    public void bind(UUID userId, UUID sessionId, String installationId) {
        access.lockCitizen(userId);
        if (installationId == null || installationId.isBlank() || installationId.length() > NotificationConstant.INSTALLATION_ID_MAX_LENGTH
                || !INSTALLATION_ID_PATTERN.matcher(installationId).matches()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, NotificationConstant.INVALID_INSTALLATION_ID);
        }
        devices.bind(userId, sessionId, installationId, clock.instant());
    }

    @Transactional
    public void unbind(UUID userId, UUID sessionId) {
        access.lockCitizen(userId);
        devices.unbind(userId, sessionId);
    }
}

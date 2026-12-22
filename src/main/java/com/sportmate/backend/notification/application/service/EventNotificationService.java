package com.sportmate.backend.notification.application.service;

import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.notification.application.constant.NotificationConstant;
import com.sportmate.backend.notification.application.dto.NotificationDto;
import com.sportmate.backend.notification.domain.enumeration.NotificationTypeEnum;
import com.sportmate.backend.notification.infrastructure.persistence.repository.NotificationRepository;
import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.registration.infrastructure.persistence.repository.EventRegistrationRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Called while the event row is locked; the inbox and participant changes commit together. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class EventNotificationService {

    private final EventRegistrationRepository registrations;
    private final NotificationRepository notifications;

    public EventNotificationService(EventRegistrationRepository registrations, NotificationRepository notifications) {
        this.registrations = registrations;
        this.notifications = notifications;
    }

    public void changed(EventEntity event, Instant previousStart, String reason, Instant now) {
        for (EventRegistrationEntity registration : registrations.findAllByEventIdAndStatusIn(event.getId(), RegistrationStatusEnum.occupying())) {
            if (isOtherParticipant(event, registration)) {
                registration.requireReconfirmation(event.getRevision(), now);
                notify(event, registration, NotificationTypeEnum.EVENT_CHANGED, previousStart, reason, now);
            }
        }
    }

    public void cancelled(EventEntity event, String reason, Instant now) {
        for (EventRegistrationEntity registration : registrations.findAllByEventIdAndStatusIn(event.getId(), RegistrationStatusEnum.occupying())) {
            if (isOtherParticipant(event, registration)) {
                notify(event, registration, NotificationTypeEnum.EVENT_CANCELLED, event.getStartsAt(), reason, now);
            }
            registration.cancel(now);
        }
    }

    public void participantExpelled(EventEntity event, EventRegistrationEntity registration, Instant now) {
        notify(event, registration, NotificationTypeEnum.PARTICIPANT_EXPELLED, event.getStartsAt(),
                NotificationConstant.PARTICIPANT_EXPELLED_REASON, now);
    }

    private boolean isOtherParticipant(EventEntity event, EventRegistrationEntity registration) {
        return registration.getUserId() != null && !registration.getUserId().equals(event.getOrganizerUserId());
    }

    private void notify(EventEntity event, EventRegistrationEntity registration, NotificationTypeEnum type,
            Instant previousStart, String reason, Instant now) {
        notifications.insert(registration.getUserId(), new NotificationDto(UUID.randomUUID(), event.getId(), type,
                event.getTitle(), reason, previousStart, event.getStartsAt(), event.getRevision(), now, null));
    }
}

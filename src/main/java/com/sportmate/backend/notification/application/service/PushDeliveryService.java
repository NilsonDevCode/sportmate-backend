package com.sportmate.backend.notification.application.service;

import com.sportmate.backend.notification.application.constant.NotificationConstant;
import com.sportmate.backend.notification.domain.model.PushClaim;
import com.sportmate.backend.notification.domain.model.PushDevice;
import com.sportmate.backend.notification.infrastructure.persistence.repository.PushRepository;
import java.time.Clock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

/** Persistent outbox. Each claim is committed before the external call; delivery is at least once. */
@Service
@Profile(NotificationConstant.NON_TEST_PROFILE)
@ConditionalOnProperty(name = NotificationConstant.PUSH_ENABLED, havingValue = NotificationConstant.ENABLED)
public class PushDeliveryService {

    private static final Logger LOGGER = LoggerFactory.getLogger(PushDeliveryService.class);
    private final PushRepository repository;
    private final PushTransport transport;
    private final Clock clock;

    public PushDeliveryService(PushRepository repository, PushTransport transport, Clock clock) {
        this.repository = repository;
        this.transport = transport;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = NotificationConstant.PUSH_DELAY)
    public void dispatch() {
        repository.cleanInactive(clock.instant());
        for (int index = 0; index < NotificationConstant.PUSH_BATCH_SIZE; index++) {
            PushClaim claim = repository.claim(clock.instant()).orElse(null);
            if (claim == null) {
                return;
            }
            deliver(claim);
        }
    }

    private void deliver(PushClaim claim) {
        try {
            for (PushDevice device : repository.activeDevices(claim.userId(), clock.instant())) {
                if (!transport.send(device.installationId())) {
                    repository.removeUnregistered(claim.userId(), device);
                }
            }
            repository.complete(claim, clock.instant());
        } catch (RuntimeException exception) {
            repository.retry(claim, clock.instant());
            LOGGER.warn(NotificationConstant.PUSH_FAILURE);
        }
    }
}

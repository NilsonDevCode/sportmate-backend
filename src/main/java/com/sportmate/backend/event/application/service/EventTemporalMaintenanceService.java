package com.sportmate.backend.event.application.service;

import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EventTemporalMaintenanceService {
    private static final String DELAY = "60000";
    private final EventTemporalService temporal;
    private final Clock clock;

    public EventTemporalMaintenanceService(EventTemporalService temporal, Clock clock) {
        this.temporal = temporal;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = DELAY)
    @Transactional
    public void refreshDue() {
        temporal.refresh(clock.instant());
    }
}

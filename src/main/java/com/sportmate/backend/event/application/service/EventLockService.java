package com.sportmate.backend.event.application.service;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.event.infrastructure.persistence.repository.EventRepository;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional(propagation = Propagation.MANDATORY)
public class EventLockService {

    private final EventRepository events;

    public EventLockService(EventRepository events) {
        this.events = events;
    }

    public EventEntity lock(UUID eventId) {
        return events.findLockedById(eventId).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, EventConstant.NOT_FOUND));
    }

    public void requireOpen(EventEntity event, Instant now) {
        if (!event.isOpen(now)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, EventConstant.NOT_OPEN);
        }
    }
}

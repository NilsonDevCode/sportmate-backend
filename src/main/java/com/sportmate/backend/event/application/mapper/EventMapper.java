package com.sportmate.backend.event.application.mapper;

import com.sportmate.backend.event.application.dto.EventDto;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.event.infrastructure.persistence.repository.EventLocationRepository;
import com.sportmate.backend.registration.application.service.EventCapacityService;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallRepository;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import org.springframework.stereotype.Component;

@Component
public class EventMapper {

    private static final String MUNICIPAL_PREFIX = "Ayuntamiento de ";
    private static final String REMOVED_ORGANIZER = "Organizador no disponible";
    private static final long NO_PLACES = 0L;

    private final EventCapacityService capacity;
    private final UserRepository users;
    private final TownHallRepository halls;
    private final Clock clock;
    private final EventLocationRepository locations;

    public EventMapper(EventCapacityService capacity, UserRepository users, TownHallRepository halls, Clock clock,
            EventLocationRepository locations) {
        this.capacity = capacity;
        this.users = users;
        this.halls = halls;
        this.clock = clock;
        this.locations = locations;
    }

    public EventDto toDto(EventEntity event) {
        long occupied = capacity.occupied(event.getId());
        long available = event.isOpen(clock.instant()) ? Math.max(NO_PLACES, event.getCapacity() - occupied) : NO_PLACES;
        return new EventDto(event.getId(), event.getOrganizerType(), event.getOrganizerUserId(), event.getTownHallId(),
                organizerName(event), event.getSportId(), event.getMunicipalityId(), event.getLocalityId(),
                locations.find(event.getMunicipalityId(), event.getLocalityId()), event.getTitle(),
                event.getDescription(), event.getMapsUrl(), event.getCapacity(), occupied, available, event.getStartsAt(),
                event.getEndsAt(), event.effectiveStatus(clock.instant()), event.getRevision(), event.getCancellationReason());
    }

    private String organizerName(EventEntity event) {
        if (event.getOrganizerType() == EventOrganizerTypeEnum.MUNICIPAL) {
            return halls.findDetailsById(event.getTownHallId()).map(hall -> MUNICIPAL_PREFIX + hall.municipalityName())
                    .orElse(REMOVED_ORGANIZER);
        }
        return event.getOrganizerUserId() == null ? REMOVED_ORGANIZER : users.findById(event.getOrganizerUserId())
                .map(user -> user.getFirstName()).orElse(REMOVED_ORGANIZER);
    }
}

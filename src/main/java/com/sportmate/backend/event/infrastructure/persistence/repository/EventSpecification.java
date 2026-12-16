package com.sportmate.backend.event.infrastructure.persistence.repository;

import com.sportmate.backend.event.application.dto.EventFilterDto;
import com.sportmate.backend.event.domain.enumeration.EventStatusEnum;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import jakarta.persistence.criteria.Predicate;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.domain.Specification;

public final class EventSpecification {

    public static final String STARTS_AT = "startsAt";
    public static final String ID = "id";
    private static final String MUNICIPALITY_ID = "municipalityId";
    private static final String LOCALITY_ID = "localityId";
    private static final String ORGANIZER_TYPE = "organizerType";
    private static final String ORGANIZER_USER_ID = "organizerUserId";
    private static final String TOWN_HALL_ID = "townHallId";
    private static final String STATUS = "status";

    private EventSpecification() {
        // no-op
    }

    public static Specification<EventEntity> visible(EventFilterDto filter, UUID hallId, UUID ownerId, Instant now) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.municipalityId() != null) {
                predicates.add(builder.equal(root.get(MUNICIPALITY_ID), filter.municipalityId()));
            }
            if (filter.localityId() != null) {
                predicates.add(builder.equal(root.get(LOCALITY_ID), filter.localityId()));
            }
            if (filter.organizerType() != null) {
                predicates.add(builder.equal(root.get(ORGANIZER_TYPE), filter.organizerType()));
            }
            if (hallId != null) {
                predicates.add(builder.equal(root.get(TOWN_HALL_ID), hallId));
            } else if (ownerId != null) {
                predicates.add(builder.equal(root.get(ORGANIZER_USER_ID), ownerId));
            } else {
                predicates.add(builder.equal(root.get(STATUS), EventStatusEnum.PUBLISHED));
                predicates.add(builder.greaterThan(root.<Instant>get(STARTS_AT), now));
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }
}

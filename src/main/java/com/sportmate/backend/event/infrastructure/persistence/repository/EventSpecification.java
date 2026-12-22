package com.sportmate.backend.event.infrastructure.persistence.repository;

import com.sportmate.backend.event.application.dto.EventFilterDto;
import com.sportmate.backend.event.domain.enumeration.EventStatusEnum;
import com.sportmate.backend.event.infrastructure.persistence.entity.EventEntity;
import com.sportmate.backend.geography.infrastructure.persistence.entity.LocalityPostalCodeEntity;
import com.sportmate.backend.geography.infrastructure.persistence.entity.MunicipalityEntity;
import com.sportmate.backend.geography.infrastructure.persistence.entity.ProvinceEntity;
import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import com.sportmate.backend.registration.infrastructure.persistence.entity.EventRegistrationEntity;
import com.sportmate.backend.sport.infrastructure.persistence.entity.SportEntity;
import jakarta.persistence.criteria.CriteriaBuilder;
import jakarta.persistence.criteria.CriteriaQuery;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.Predicate;
import jakarta.persistence.criteria.Root;
import jakarta.persistence.criteria.Subquery;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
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
    private static final String PROVINCE_ID = "provinceId";
    private static final String COMMUNITY_ID = "autonomousCommunityId";
    private static final String POSTAL_CODE = "postalCode";
    private static final String SPORT_ID = "sportId";
    private static final String CATEGORY = "category";
    private static final String CAPACITY = "capacity";
    private static final String EVENT_ID = "eventId";
    private static final String TITLE = "title";
    private static final String DESCRIPTION = "description";
    private static final String TRANSLATE = "translate";
    private static final String ACCENTS = "áéíóúüàèìòùâêîôû";
    private static final String PLAIN = "aeiouuaeiouaeiou";
    private static final String WILDCARD = "%";
    private static final String UNDERSCORE = "_";
    private static final String ESCAPE = "!";
    private static final char ESCAPE_CHARACTER = '!';

    private EventSpecification() {
        // no-op
    }

    public static Specification<EventEntity> visible(EventFilterDto filter, UUID hallId, UUID ownerId, Instant now) {
        return (root, query, builder) -> {
            List<Predicate> predicates = new ArrayList<>();
            addTerritory(predicates, root, query, builder, filter);
            addSport(predicates, root, query, builder, filter);
            addOwnership(predicates, root, builder, hallId, ownerId, now, filter);
            addDateAndText(predicates, root, builder, filter);
            equalIfPresent(predicates, root, builder, STATUS, filter.status());
            if (filter.history()) {
                predicates.add(root.get(STATUS).in(EventStatusEnum.COMPLETED, EventStatusEnum.CANCELLED));
            } else if (filter.status() == null && (hallId != null || ownerId != null)) {
                predicates.add(root.get(STATUS).in(EventStatusEnum.PUBLISHED, EventStatusEnum.IN_PROGRESS));
            }
            if (Boolean.TRUE.equals(filter.availableOnly())) {
                addAvailability(predicates, root, query, builder, now);
            }
            return builder.and(predicates.toArray(Predicate[]::new));
        };
    }

    private static void addTerritory(List<Predicate> predicates, Root<EventEntity> root, CriteriaQuery<?> query,
            CriteriaBuilder builder, EventFilterDto filter) {
        equalIfPresent(predicates, root, builder, MUNICIPALITY_ID, filter.municipalityId());
        equalIfPresent(predicates, root, builder, LOCALITY_ID, filter.localityId());
        equalIfPresent(predicates, root, builder, ORGANIZER_TYPE, filter.organizerType());
        if (filter.provinceId() != null || filter.communityId() != null) {
            predicates.add(builder.exists(municipalityQuery(root, query, builder, filter)));
        }
        if (filter.postalCode() != null) {
            predicates.add(builder.exists(postalQuery(root, query, builder, filter.postalCode())));
        }
    }

    private static Subquery<Long> municipalityQuery(Root<EventEntity> root, CriteriaQuery<?> query,
            CriteriaBuilder builder, EventFilterDto filter) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<MunicipalityEntity> municipality = subquery.from(MunicipalityEntity.class);
        Root<ProvinceEntity> province = subquery.from(ProvinceEntity.class);
        List<Predicate> conditions = new ArrayList<>();
        conditions.add(builder.equal(municipality.get(ID), root.get(MUNICIPALITY_ID)));
        conditions.add(builder.equal(province.get(ID), municipality.get(PROVINCE_ID)));
        equalIfPresent(conditions, province, builder, ID, filter.provinceId());
        equalIfPresent(conditions, province, builder, COMMUNITY_ID, filter.communityId());
        return subquery.select(municipality.get(ID)).where(conditions.toArray(Predicate[]::new));
    }

    private static Subquery<Long> postalQuery(Root<EventEntity> root, CriteriaQuery<?> query,
            CriteriaBuilder builder, String postalCode) {
        Subquery<Long> subquery = query.subquery(Long.class);
        Root<LocalityPostalCodeEntity> postal = subquery.from(LocalityPostalCodeEntity.class);
        // A municipality-only postal association does not establish a specific locality's code.
        return subquery.select(postal.get(ID)).where(builder.equal(postal.get(POSTAL_CODE), postalCode),
                builder.equal(postal.get(MUNICIPALITY_ID), root.get(MUNICIPALITY_ID)),
                builder.equal(postal.get(LOCALITY_ID), root.get(LOCALITY_ID)));
    }

    private static void addSport(List<Predicate> predicates, Root<EventEntity> root, CriteriaQuery<?> query,
            CriteriaBuilder builder, EventFilterDto filter) {
        equalIfPresent(predicates, root, builder, SPORT_ID, filter.sportId());
        if (filter.category() != null) {
            Subquery<Long> subquery = query.subquery(Long.class);
            Root<SportEntity> sport = subquery.from(SportEntity.class);
            subquery.select(sport.get(ID)).where(builder.equal(sport.get(ID), root.get(SPORT_ID)),
                    builder.equal(sport.get(CATEGORY), filter.category()));
            predicates.add(builder.exists(subquery));
        }
    }

    private static void addOwnership(List<Predicate> predicates, Root<EventEntity> root, CriteriaBuilder builder,
            UUID hallId, UUID ownerId, Instant now, EventFilterDto filter) {
        if (hallId != null) {
            predicates.add(builder.equal(root.get(TOWN_HALL_ID), hallId));
        } else if (ownerId != null) {
            predicates.add(builder.equal(root.get(ORGANIZER_USER_ID), ownerId));
        } else if (filter.status() == EventStatusEnum.IN_PROGRESS) {
            predicates.add(builder.equal(root.get(STATUS), EventStatusEnum.IN_PROGRESS));
        } else {
            addOpen(predicates, root, builder, now);
        }
    }

    private static void addOpen(List<Predicate> predicates, Root<EventEntity> root, CriteriaBuilder builder, Instant now) {
        predicates.add(builder.equal(root.get(STATUS), EventStatusEnum.PUBLISHED));
        predicates.add(builder.greaterThan(root.<Instant>get(STARTS_AT), now));
    }

    private static void addDateAndText(List<Predicate> predicates, Root<EventEntity> root, CriteriaBuilder builder,
            EventFilterDto filter) {
        if (filter.from() != null) {
            predicates.add(builder.greaterThanOrEqualTo(root.<Instant>get(STARTS_AT), filter.from()));
        }
        if (filter.to() != null) {
            predicates.add(builder.lessThan(root.<Instant>get(STARTS_AT), filter.to()));
        }
        if (filter.text() != null && !filter.text().isBlank()) {
            String pattern = searchPattern(filter.text());
            predicates.add(builder.or(builder.like(normalized(builder, root.get(TITLE)), pattern, ESCAPE_CHARACTER),
                    builder.like(normalized(builder, root.get(DESCRIPTION)), pattern, ESCAPE_CHARACTER)));
        }
    }

    private static Expression<String> normalized(CriteriaBuilder builder, Expression<String> field) {
        return builder.function(TRANSLATE, String.class, builder.lower(field), builder.literal(ACCENTS), builder.literal(PLAIN));
    }

    private static String searchPattern(String text) {
        String normalized = text.strip().toLowerCase(Locale.ROOT);
        for (int index = 0; index < ACCENTS.length(); index++) {
            normalized = normalized.replace(ACCENTS.charAt(index), PLAIN.charAt(index));
        }
        return WILDCARD + normalized.replace(ESCAPE, ESCAPE + ESCAPE).replace(WILDCARD, ESCAPE + WILDCARD)
                .replace(UNDERSCORE, ESCAPE + UNDERSCORE) + WILDCARD;
    }

    private static void addAvailability(List<Predicate> predicates, Root<EventEntity> root, CriteriaQuery<?> query,
            CriteriaBuilder builder, Instant now) {
        addOpen(predicates, root, builder, now);
        Subquery<Long> occupied = query.subquery(Long.class);
        Root<EventRegistrationEntity> registration = occupied.from(EventRegistrationEntity.class);
        occupied.select(builder.count(registration)).where(builder.equal(registration.get(EVENT_ID), root.get(ID)),
                registration.get(STATUS).in(RegistrationStatusEnum.occupying()));
        predicates.add(builder.gt(root.<Integer>get(CAPACITY), occupied));
    }

    private static void equalIfPresent(List<Predicate> predicates, Root<?> root, CriteriaBuilder builder, String field, Object value) {
        if (value != null) {
            predicates.add(builder.equal(root.get(field), value));
        }
    }
}

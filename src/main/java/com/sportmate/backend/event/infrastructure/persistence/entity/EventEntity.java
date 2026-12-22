package com.sportmate.backend.event.infrastructure.persistence.entity;

import com.sportmate.backend.event.application.constant.EventConstant;
import com.sportmate.backend.event.application.dto.EventRequestDto;
import com.sportmate.backend.event.domain.enumeration.EventOrganizerTypeEnum;
import com.sportmate.backend.event.domain.enumeration.EventStatusEnum;
import com.sportmate.backend.event.domain.model.EventOrganizer;
import com.sportmate.backend.event.infrastructure.persistence.constant.EventSchemaConstant;
import com.sportmate.backend.shared.constant.PersistenceConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = EventSchemaConstant.EVENTS_TABLE)
public class EventEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = PersistenceConstant.ID_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private UUID id;

    @Enumerated(EnumType.STRING)
    @Column(name = EventSchemaConstant.ORGANIZER_TYPE_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE, length = EventSchemaConstant.ORGANIZER_TYPE_LENGTH)
    private EventOrganizerTypeEnum organizerType;

    @Column(name = EventSchemaConstant.ORGANIZER_USER_ID_COLUMN, nullable = PersistenceConstant.NULLABLE)
    private UUID organizerUserId;

    @Column(name = EventSchemaConstant.TOWN_HALL_ID_COLUMN, nullable = PersistenceConstant.NULLABLE)
    private UUID townHallId;

    @Column(name = EventSchemaConstant.SPORT_ID_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Long sportId;

    @Column(name = EventSchemaConstant.MUNICIPALITY_ID_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Long municipalityId;

    @Column(name = EventSchemaConstant.LOCALITY_ID_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Long localityId;

    @Column(name = EventSchemaConstant.TITLE_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE, length = EventConstant.TITLE_LENGTH)
    private String title;

    @Column(name = EventSchemaConstant.DESCRIPTION_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE, length = EventConstant.DESCRIPTION_LENGTH)
    private String description;

    @Column(name = EventSchemaConstant.MAPS_URL_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE, length = EventConstant.MAPS_URL_LENGTH)
    private String mapsUrl;

    @Column(name = EventSchemaConstant.CAPACITY_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private int capacity;

    @Column(name = EventSchemaConstant.STARTS_AT_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant startsAt;

    @Column(name = EventSchemaConstant.ENDS_AT_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant endsAt;

    @Enumerated(EnumType.STRING)
    @Column(name = EventSchemaConstant.STATUS_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE, length = EventSchemaConstant.STATUS_LENGTH)
    private EventStatusEnum status;

    @Column(name = EventSchemaConstant.REVISION_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private long revision;

    @Column(name = EventSchemaConstant.CANCELLATION_REASON_COLUMN, nullable = PersistenceConstant.NULLABLE, length = EventConstant.REASON_LENGTH)
    private String cancellationReason;

    @Column(name = PersistenceConstant.CREATED_AT_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant createdAt;

    @Column(name = PersistenceConstant.UPDATED_AT_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant updatedAt;

    protected EventEntity() {
        // no-op
    }

    public EventEntity(EventOrganizer organizer, EventRequestDto request, Instant now) {
        organizerType = organizer.type();
        organizerUserId = organizer.userId();
        townHallId = organizer.townHallId();
        status = EventStatusEnum.PUBLISHED;
        revision = EventConstant.INITIAL_REVISION;
        createdAt = now;
        updatedAt = now;
        applyDetails(request);
    }

    public boolean isOpen(Instant now) {
        return status == EventStatusEnum.PUBLISHED && startsAt.isAfter(now);
    }

    public boolean hasSignificantChange(EventRequestDto request) {
        return !Objects.equals(sportId, request.sportId())
                || !Objects.equals(municipalityId, request.municipalityId())
                || !Objects.equals(localityId, request.localityId())
                || !endsAt.equals(request.endsAt().truncatedTo(ChronoUnit.MICROS))
                || !startsAt.equals(request.startsAt().truncatedTo(ChronoUnit.MICROS)) || !mapsUrl.equals(request.mapsUrl().strip());
    }

    public void update(EventRequestDto request, Instant now) {
        applyDetails(request);
        revision += EventConstant.REVISION_INCREMENT;
        updatedAt = now;
    }

    public void cancel(String reason, Instant now) {
        status = EventStatusEnum.CANCELLED;
        cancellationReason = reason.strip();
        revision += EventConstant.REVISION_INCREMENT;
        updatedAt = now;
    }

    private void applyDetails(EventRequestDto request) {
        sportId = request.sportId();
        municipalityId = request.municipalityId();
        localityId = request.localityId();
        title = request.title().strip();
        description = request.description().strip();
        mapsUrl = request.mapsUrl().strip();
        capacity = request.capacity();
        startsAt = request.startsAt().truncatedTo(ChronoUnit.MICROS);
        endsAt = request.endsAt().truncatedTo(ChronoUnit.MICROS);
    }

    public UUID getId() {
        return id;
    }

    public EventOrganizerTypeEnum getOrganizerType() {
        return organizerType;
    }

    public UUID getOrganizerUserId() {
        return organizerUserId;
    }

    public UUID getTownHallId() {
        return townHallId;
    }

    public Long getSportId() {
        return sportId;
    }

    public Long getMunicipalityId() {
        return municipalityId;
    }

    public Long getLocalityId() {
        return localityId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public String getMapsUrl() {
        return mapsUrl;
    }

    public int getCapacity() {
        return capacity;
    }

    public Instant getStartsAt() {
        return startsAt;
    }

    public Instant getEndsAt() { return endsAt; }

    public EventStatusEnum effectiveStatus(Instant now) {
        if (status == EventStatusEnum.CANCELLED || status == EventStatusEnum.COMPLETED) return status;
        if (!endsAt.isAfter(now)) return EventStatusEnum.COMPLETED;
        if (!startsAt.isAfter(now)) return EventStatusEnum.IN_PROGRESS;
        return status;
    }

    public void refreshStatus(Instant now) {
        EventStatusEnum next = effectiveStatus(now);
        if (next != status) {
            status = next;
            updatedAt = now.isAfter(updatedAt) ? now : updatedAt;
        }
    }

    public EventStatusEnum getStatus() {
        return status;
    }

    public long getRevision() {
        return revision;
    }

    public String getCancellationReason() {
        return cancellationReason;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

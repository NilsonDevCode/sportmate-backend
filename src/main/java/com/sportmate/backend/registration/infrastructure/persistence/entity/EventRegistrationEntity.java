package com.sportmate.backend.registration.infrastructure.persistence.entity;

import com.sportmate.backend.registration.domain.enumeration.RegistrationStatusEnum;
import com.sportmate.backend.registration.infrastructure.persistence.constant.RegistrationSchemaConstant;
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
import java.util.UUID;

@Entity
@Table(name = RegistrationSchemaConstant.REGISTRATIONS_TABLE)
public class EventRegistrationEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = PersistenceConstant.ID_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private UUID id;

    @Column(name = RegistrationSchemaConstant.EVENT_ID_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private UUID eventId;

    @Column(name = RegistrationSchemaConstant.USER_ID_COLUMN, nullable = PersistenceConstant.NULLABLE)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = RegistrationSchemaConstant.STATUS_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE, length = RegistrationSchemaConstant.STATUS_LENGTH)
    private RegistrationStatusEnum status;

    @Column(name = RegistrationSchemaConstant.REGISTERED_AT_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant registeredAt;

    @Column(name = PersistenceConstant.UPDATED_AT_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant updatedAt;

    @Column(name = RegistrationSchemaConstant.RECONFIRMATION_REVISION_COLUMN, nullable = PersistenceConstant.NULLABLE)
    private Long reconfirmationRevision;

    protected EventRegistrationEntity() {
        // no-op
    }

    public EventRegistrationEntity(UUID eventId, UUID userId, Instant now) {
        this.eventId = eventId;
        this.userId = userId;
        confirm(now);
    }

    public void confirm(Instant now) {
        status = RegistrationStatusEnum.CONFIRMED;
        reconfirmationRevision = null;
        registeredAt = now;
        updatedAt = now;
    }

    public void cancel(Instant now) {
        status = RegistrationStatusEnum.CANCELLED;
        reconfirmationRevision = null;
        updatedAt = now;
    }

    public void requireReconfirmation(long revision, Instant now) {
        status = RegistrationStatusEnum.PENDING_RECONFIRMATION;
        reconfirmationRevision = revision;
        updatedAt = now;
    }

    public void reconfirm(Instant now) {
        status = RegistrationStatusEnum.CONFIRMED;
        reconfirmationRevision = null;
        updatedAt = now;
    }

    public Long getReconfirmationRevision() {
        return reconfirmationRevision;
    }

    public UUID getId() {
        return id;
    }

    public UUID getEventId() {
        return eventId;
    }

    public UUID getUserId() {
        return userId;
    }

    public RegistrationStatusEnum getStatus() {
        return status;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

package com.sportmate.backend.townhall.infrastructure.persistence.entity;

import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import com.sportmate.backend.shared.constant.PersistenceConstant;
import com.sportmate.backend.townhall.infrastructure.persistence.constant.TownHallSchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** Represents a registered municipal institution, independently of its staff. */
@Entity
@Table(name = TownHallSchemaConstant.TOWN_HALLS_TABLE)
public class TownHallEntity {

    private static final boolean INITIAL_ACTIVE = true;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = PersistenceConstant.ID_COLUMN)
    private UUID id;

    @Column(name = GeographySchemaConstant.MUNICIPALITY_ID_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private Long municipalityId;

    @Column(name = TownHallSchemaConstant.ACTIVE_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private boolean active;

    @Column(name = PersistenceConstant.CREATED_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant createdAt;

    @Column(name = PersistenceConstant.UPDATED_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant updatedAt;

    protected TownHallEntity() {
        // no-op
    }

    public TownHallEntity(Long municipalityId, Instant currentTime) {
        this.municipalityId = municipalityId;
        this.active = INITIAL_ACTIVE;
        this.createdAt = currentTime;
        this.updatedAt = currentTime;
    }

    /** Retains the institution for historical references; it can never be reactivated. */
    public void retire(Instant currentTime) {
        active = Boolean.FALSE;
        if (!currentTime.isBefore(updatedAt)) {
            updatedAt = currentTime;
        }
    }

    public UUID getId() {
        return id;
    }

    public Long getMunicipalityId() {
        return municipalityId;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}

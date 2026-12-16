package com.sportmate.backend.townhall.infrastructure.persistence.entity;

import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import com.sportmate.backend.shared.constant.PersistenceConstant;
import com.sportmate.backend.townhall.domain.enumeration.MunicipalManagementScopeEnum;
import com.sportmate.backend.townhall.infrastructure.persistence.constant.TownHallSchemaConstant;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/** Associates a municipal user with exactly one institution at a time. */
@Entity
@Table(name = TownHallSchemaConstant.MEMBERSHIPS_TABLE,
        uniqueConstraints = @UniqueConstraint(
                name = TownHallSchemaConstant.UNIQUE_MEMBER_USER,
                columnNames = TownHallSchemaConstant.USER_ID_COLUMN))
public class TownHallMembershipEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = PersistenceConstant.ID_COLUMN)
    private UUID id;

    @Column(name = TownHallSchemaConstant.USER_ID_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private UUID userId;

    @Enumerated(EnumType.STRING)
    @Column(name = TownHallSchemaConstant.MEMBER_ROLE_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE, length = UserSchemaConstant.ROLE_LENGTH)
    private UserRoleEnum memberRole;

    @Column(name = TownHallSchemaConstant.TOWN_HALL_ID_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private UUID townHallId;

    @Column(name = GeographySchemaConstant.MUNICIPALITY_ID_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private Long municipalityId;

    @Enumerated(EnumType.STRING)
    @Column(name = TownHallSchemaConstant.MANAGEMENT_SCOPE_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE,
            length = TownHallSchemaConstant.MANAGEMENT_SCOPE_LENGTH)
    private MunicipalManagementScopeEnum managementScope;

    @Column(name = GeographySchemaConstant.LOCALITY_ID_COLUMN,
            nullable = PersistenceConstant.NULLABLE)
    private Long localityId;

    @Column(name = PersistenceConstant.CREATED_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant createdAt;

    @Column(name = PersistenceConstant.UPDATED_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE)
    private Instant updatedAt;

    protected TownHallMembershipEntity() {
        // no-op
    }

    public TownHallMembershipEntity(UUID userId, UUID townHallId, Long municipalityId,
            MunicipalManagementScopeEnum managementScope, Long localityId, Instant currentTime) {
        this.userId = userId;
        this.memberRole = UserRoleEnum.MUNICIPAL_ADMIN;
        this.townHallId = townHallId;
        this.municipalityId = municipalityId;
        this.managementScope = managementScope;
        this.localityId = localityId;
        this.createdAt = currentTime;
        this.updatedAt = currentTime;
    }

    public void changeScope(MunicipalManagementScopeEnum scope, Long locality, Instant currentTime) {
        managementScope = scope;
        localityId = locality;
        if (!currentTime.isBefore(updatedAt)) {
            updatedAt = currentTime;
        }
    }

    public UUID getId() {
        return id;
    }

    public UUID getUserId() {
        return userId;
    }

    public UUID getTownHallId() {
        return townHallId;
    }

    public Long getMunicipalityId() {
        return municipalityId;
    }

    public MunicipalManagementScopeEnum getManagementScope() {
        return managementScope;
    }

    public Long getLocalityId() {
        return localityId;
    }
}

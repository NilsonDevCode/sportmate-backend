package com.sportmate.backend.geography.infrastructure.persistence.entity;

import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * Represents an autonomous community or autonomous city.
 */
@Entity
@Immutable
@Table(name = GeographySchemaConstant.AUTONOMOUS_COMMUNITIES_TABLE)
public class AutonomousCommunityEntity {

    @Id
    @Column(name = GeographySchemaConstant.ID_COLUMN)
    private Long id;

    @Column(
            name = GeographySchemaConstant.COUNTRY_ID_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE
    )
    private Long countryId;

    @Column(
            name = GeographySchemaConstant.INE_CODE_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.COMMUNITY_CODE_LENGTH
    )
    private String ineCode;

    @Column(
            name = GeographySchemaConstant.NAME_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.ADMINISTRATIVE_NAME_LENGTH
    )
    private String name;

    protected AutonomousCommunityEntity() {
        // no-op
    }
}

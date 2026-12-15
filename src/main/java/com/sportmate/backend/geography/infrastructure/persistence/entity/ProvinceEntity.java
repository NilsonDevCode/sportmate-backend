package com.sportmate.backend.geography.infrastructure.persistence.entity;

import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * Represents a province or its statistical territorial equivalent.
 */
@Entity
@Immutable
@Table(name = GeographySchemaConstant.PROVINCES_TABLE)
public class ProvinceEntity {

    @Id
    @Column(name = GeographySchemaConstant.ID_COLUMN)
    private Long id;

    @Column(
            name = GeographySchemaConstant.AUTONOMOUS_COMMUNITY_ID_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE
    )
    private Long autonomousCommunityId;

    @Column(
            name = GeographySchemaConstant.INE_CODE_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            unique = GeographySchemaConstant.UNIQUE,
            length = GeographySchemaConstant.PROVINCE_CODE_LENGTH
    )
    private String ineCode;

    @Column(
            name = GeographySchemaConstant.NAME_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.ADMINISTRATIVE_NAME_LENGTH
    )
    private String name;

    protected ProvinceEntity() {
        // no-op
    }
}

package com.sportmate.backend.geography.infrastructure.persistence.entity;

import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * Represents a population entity or a population nucleus.
 */
@Entity
@Immutable
@Table(name = GeographySchemaConstant.LOCALITIES_TABLE)
public class LocalityEntity {

    @Id
    @Column(name = GeographySchemaConstant.ID_COLUMN)
    private Long id;

    @Column(
            name = GeographySchemaConstant.MUNICIPALITY_ID_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE
    )
    private Long municipalityId;

    @Column(
            name = GeographySchemaConstant.INE_CODE_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            unique = GeographySchemaConstant.UNIQUE,
            length = GeographySchemaConstant.LOCALITY_CODE_LENGTH
    )
    private String ineCode;

    @Column(name = GeographySchemaConstant.PARENT_ID_COLUMN)
    private Long parentId;

    @Column(
            name = GeographySchemaConstant.KIND_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.LOCALITY_KIND_LENGTH
    )
    private String kind;

    @Column(
            name = GeographySchemaConstant.OFFICIAL_NAME_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.POPULATION_NAME_LENGTH
    )
    private String officialName;

    @Column(
            name = GeographySchemaConstant.NAME_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.POPULATION_NAME_LENGTH
    )
    private String name;

    @Column(
            name = GeographySchemaConstant.SEARCH_NAME_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            columnDefinition = GeographySchemaConstant.TEXT_COLUMN_DEFINITION
    )
    private String searchName;

    protected LocalityEntity() {
        // no-op
    }
}

package com.sportmate.backend.geography.infrastructure.persistence.entity;

import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * Represents a municipality identified by its official INE code.
 */
@Entity
@Immutable
@Table(name = GeographySchemaConstant.MUNICIPALITIES_TABLE)
public class MunicipalityEntity {

    @Id
    @Column(name = GeographySchemaConstant.ID_COLUMN)
    private Long id;

    @Column(
            name = GeographySchemaConstant.PROVINCE_ID_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE
    )
    private Long provinceId;

    @Column(
            name = GeographySchemaConstant.INE_CODE_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            unique = GeographySchemaConstant.UNIQUE,
            length = GeographySchemaConstant.MUNICIPALITY_CODE_LENGTH
    )
    private String ineCode;

    @Column(
            name = GeographySchemaConstant.CONTROL_DIGIT_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.CONTROL_DIGIT_LENGTH
    )
    private String controlDigit;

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

    protected MunicipalityEntity() {
        // no-op
    }
}

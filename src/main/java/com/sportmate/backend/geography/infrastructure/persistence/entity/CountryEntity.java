package com.sportmate.backend.geography.infrastructure.persistence.entity;

import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * Represents a country in the geographical catalogue.
 */
@Entity
@Immutable
@Table(name = GeographySchemaConstant.COUNTRIES_TABLE)
public class CountryEntity {

    @Id
    @Column(name = GeographySchemaConstant.ID_COLUMN)
    private Long id;

    @Column(
            name = GeographySchemaConstant.CODE_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            unique = GeographySchemaConstant.UNIQUE,
            length = GeographySchemaConstant.COUNTRY_CODE_LENGTH
    )
    private String code;

    @Column(
            name = GeographySchemaConstant.NAME_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySchemaConstant.ADMINISTRATIVE_NAME_LENGTH
    )
    private String name;

    protected CountryEntity() {
        // no-op
    }
}

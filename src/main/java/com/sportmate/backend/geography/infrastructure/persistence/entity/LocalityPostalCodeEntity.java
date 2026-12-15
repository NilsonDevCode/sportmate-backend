package com.sportmate.backend.geography.infrastructure.persistence.entity;

import com.sportmate.backend.geography.constant.GeographySearchConstant;
import com.sportmate.backend.geography.infrastructure.persistence.constant.GeographySchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

/**
 * Represents a postal code associated with a municipality
 * or a specific locality.
 */
@Entity
@Immutable
@Table(name = GeographySchemaConstant.LOCALITY_POSTAL_CODES_TABLE)
public class LocalityPostalCodeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = GeographySchemaConstant.ID_COLUMN)
    private Long id;

    @Column(
            name = GeographySchemaConstant.MUNICIPALITY_ID_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE
    )
    private Long municipalityId;

    @Column(name = GeographySchemaConstant.LOCALITY_ID_COLUMN)
    private Long localityId;

    @Column(
            name = GeographySchemaConstant.POSTAL_CODE_COLUMN,
            nullable = GeographySchemaConstant.NOT_NULLABLE,
            length = GeographySearchConstant.POSTAL_CODE_LENGTH
    )
    private String postalCode;

    protected LocalityPostalCodeEntity() {
        // no-op
    }
}

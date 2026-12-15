package com.sportmate.backend.geography.infrastructure.persistence.entity;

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
@Table(name = "locality_postal_codes")
public class LocalityPostalCodeEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "municipality_id", nullable = false)
    private Long municipalityId;

    @Column(name = "locality_id")
    private Long localityId;

    @Column(name = "postal_code", nullable = false, length = 5)
    private String postalCode;

    protected LocalityPostalCodeEntity() {
        // Required by JPA.
    }
}
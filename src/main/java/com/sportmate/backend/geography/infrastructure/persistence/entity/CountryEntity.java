package com.sportmate.backend.geography.infrastructure.persistence.entity;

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
@Table(name = "countries")
public class CountryEntity {

    @Id
    private Long id;

    @Column(nullable = false, unique = true, length = 2)
    private String code;

    @Column(nullable = false, length = 120)
    private String name;

    protected CountryEntity() {
        // Required by JPA.
    }
}
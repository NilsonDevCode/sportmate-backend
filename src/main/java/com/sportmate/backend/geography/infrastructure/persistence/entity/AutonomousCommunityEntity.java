package com.sportmate.backend.geography.infrastructure.persistence.entity;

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
@Table(name = "autonomous_communities")
public class AutonomousCommunityEntity {

    @Id
    private Long id;

    @Column(name = "country_id", nullable = false)
    private Long countryId;

    @Column(name = "ine_code", nullable = false, length = 2)
    private String ineCode;

    @Column(nullable = false, length = 120)
    private String name;

    protected AutonomousCommunityEntity() {
        // Required by JPA.
    }
}
package com.sportmate.backend.geography.infrastructure.persistence.entity;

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
@Table(name = "provinces")
public class ProvinceEntity {

    @Id
    private Long id;

    @Column(name = "autonomous_community_id", nullable = false)
    private Long autonomousCommunityId;

    @Column(name = "ine_code", nullable = false, unique = true, length = 2)
    private String ineCode;

    @Column(nullable = false, length = 120)
    private String name;

    protected ProvinceEntity() {
        // Required by JPA.
    }
}
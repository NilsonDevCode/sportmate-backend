package com.sportmate.backend.geography.infrastructure.persistence.entity;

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
@Table(name = "localities")
public class LocalityEntity {

    @Id
    private Long id;

    @Column(name = "municipality_id", nullable = false)
    private Long municipalityId;

    @Column(name = "ine_code", nullable = false, unique = true, length = 11)
    private String ineCode;

    @Column(name = "parent_id")
    private Long parentId;

    @Column(nullable = false, length = 12)
    private String kind;

    @Column(name = "official_name", nullable = false, length = 180)
    private String officialName;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "search_name", nullable = false, columnDefinition = "TEXT")
    private String searchName;

    protected LocalityEntity() {
        // Required by JPA.
    }
}
package com.sportmate.backend.geography.infrastructure.persistence.entity;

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
@Table(name = "municipalities")
public class MunicipalityEntity {

    @Id
    private Long id;

    @Column(name = "province_id", nullable = false)
    private Long provinceId;

    @Column(name = "ine_code", nullable = false, unique = true, length = 5)
    private String ineCode;

    @Column(name = "control_digit", nullable = false, length = 1)
    private String controlDigit;

    @Column(name = "official_name", nullable = false, length = 180)
    private String officialName;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(name = "search_name", nullable = false, columnDefinition = "TEXT")
    private String searchName;

    protected MunicipalityEntity() {
        // Required by JPA.
    }
}
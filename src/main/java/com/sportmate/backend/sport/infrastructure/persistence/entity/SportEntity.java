package com.sportmate.backend.sport.infrastructure.persistence.entity;

import com.sportmate.backend.shared.constant.PersistenceConstant;
import com.sportmate.backend.sport.domain.enumeration.SportCategoryEnum;
import com.sportmate.backend.sport.infrastructure.persistence.constant.SportSchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Represents a read-only sport supplied by Flyway. */
@Entity
@Table(name = SportSchemaConstant.SPORTS_TABLE)
public class SportEntity {

    @Id
    @Column(name = PersistenceConstant.ID_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE)
    private Long id;

    @Column(name = SportSchemaConstant.CODE_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE,
            length = SportSchemaConstant.CODE_LENGTH)
    private String code;

    @Column(name = SportSchemaConstant.NAME_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE,
            length = SportSchemaConstant.NAME_LENGTH)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(name = SportSchemaConstant.CATEGORY_COLUMN, nullable = PersistenceConstant.NOT_NULLABLE,
            length = SportSchemaConstant.CATEGORY_LENGTH)
    private SportCategoryEnum category;

    protected SportEntity() {
        // no-op
    }

    public Long getId() {
        return id;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public SportCategoryEnum getCategory() {
        return category;
    }
}

package com.sportmate.backend.user.infrastructure.persistence.entity;

import com.sportmate.backend.geography.constant.GeographySearchConstant;
import com.sportmate.backend.shared.constant.PersistenceConstant;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.constant.UserSchemaConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents a registered SportMate user.
 */
@Entity
@Table(
        name = UserSchemaConstant.USERS_TABLE,
        uniqueConstraints = @UniqueConstraint(
                name = UserSchemaConstant.UNIQUE_EMAIL_CONSTRAINT,
                columnNames = UserSchemaConstant.EMAIL_COLUMN
        )
)
public class UserEntity {

    private static final boolean INITIAL_ACCOUNT_ENABLED = true;

    private static final UserRoleEnum DEFAULT_ROLE =
            UserRoleEnum.CITIZEN;

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = PersistenceConstant.ID_COLUMN)
    private UUID id;

    @Column(
            name = UserSchemaConstant.EMAIL_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE,
            length = UserSchemaConstant.EMAIL_LENGTH
    )
    private String email;

    @Column(
            name = UserSchemaConstant.PASSWORD_HASH_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE,
            length = UserSchemaConstant.PASSWORD_HASH_LENGTH
    )
    private String passwordHash;

    @Column(
            name = UserSchemaConstant.FIRST_NAME_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE,
            length = UserSchemaConstant.FIRST_NAME_LENGTH
    )
    private String firstName;

    @Column(
            name = UserSchemaConstant.LAST_NAME_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE,
            length = UserSchemaConstant.LAST_NAME_LENGTH
    )
    private String lastName;

    @Enumerated(EnumType.STRING)
    @Column(
            name = UserSchemaConstant.ROLE_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE,
            length = UserSchemaConstant.ROLE_LENGTH
    )
    private UserRoleEnum role;

    @Column(
            name = UserSchemaConstant.MUNICIPALITY_ID_COLUMN,
            nullable = PersistenceConstant.NULLABLE
    )
    private Long municipalityId;

    @Column(
            name = UserSchemaConstant.LOCALITY_ID_COLUMN,
            nullable = PersistenceConstant.NULLABLE
    )
    private Long localityId;

    @Column(
            name = UserSchemaConstant.POSTAL_CODE_COLUMN,
            nullable = PersistenceConstant.NULLABLE,
            length = GeographySearchConstant.POSTAL_CODE_LENGTH
    )
    private String postalCode;

    @Column(
            name = UserSchemaConstant.ENABLED_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE
    )
    private boolean enabled;

    @Column(
            name = PersistenceConstant.CREATED_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE
    )
    private Instant createdAt;

    @Column(
            name = PersistenceConstant.UPDATED_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE
    )
    private Instant updatedAt;

    protected UserEntity() {
        // no-op
    }

    public UserEntity(
            String email,
            String passwordHash,
            String firstName,
            String lastName,
            Long municipalityId,
            Long localityId,
            String postalCode,
            Instant currentTime
    ) {
        this.email = email;
        this.passwordHash = passwordHash;
        this.role = DEFAULT_ROLE;
        this.enabled = INITIAL_ACCOUNT_ENABLED;
        this.createdAt = currentTime;

        updateProfile(
                firstName,
                lastName,
                municipalityId,
                localityId,
                postalCode,
                currentTime
        );
    }

    public UUID getId() {
        return id;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public UserRoleEnum getRole() {
        return role;
    }

    public Long getMunicipalityId() {
        return municipalityId;
    }

    public Long getLocalityId() {
        return localityId;
    }

    public String getPostalCode() {
        return postalCode;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void updateProfile(
            String firstName,
            String lastName,
            Long municipalityId,
            Long localityId,
            String postalCode,
            Instant currentTime
    ) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.municipalityId = municipalityId;
        this.localityId = localityId;
        this.postalCode = postalCode;
        updateTimestamp(currentTime);
    }

    public void changePasswordHash(String passwordHash, Instant currentTime) {
        this.passwordHash = passwordHash;
        updateTimestamp(currentTime);
    }

    private void updateTimestamp(Instant currentTime) {
        if (updatedAt == null || !currentTime.isBefore(updatedAt)) {
            this.updatedAt = currentTime;
        }
    }
}

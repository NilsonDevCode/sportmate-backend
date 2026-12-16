package com.sportmate.backend.user.infrastructure.persistence.entity;

import com.sportmate.backend.geography.constant.GeographySearchConstant;
import com.sportmate.backend.shared.constant.PersistenceConstant;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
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

    private static final String INVALID_CITIZEN_TRANSITION = "Invalid citizen account transition";

    private static final boolean INITIAL_ACCOUNT_ENABLED = true;

    private static final UserRoleEnum DEFAULT_ROLE =
            UserRoleEnum.CITIZEN;

    private static final String INVALID_MUNICIPAL_TRANSITION =
            "Invalid municipal access state transition";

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

    @Enumerated(EnumType.STRING)
    @Column(
            name = UserSchemaConstant.MUNICIPAL_ACCESS_STATE_COLUMN,
            nullable = PersistenceConstant.NULLABLE,
            length = UserSchemaConstant.MUNICIPAL_ACCESS_STATE_LENGTH
    )
    private MunicipalAccessStateEnum municipalAccessState;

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

    /** Used by the future local provisioning workflow, never by public registration. */
    public static UserEntity createMunicipal(
            String email, String passwordHash, String firstName, String lastName, Instant currentTime
    ) {
        UserEntity user = new UserEntity(email, passwordHash, firstName, lastName,
                null, null, null, currentTime);
        user.role = UserRoleEnum.MUNICIPAL_ADMIN;
        user.municipalAccessState = MunicipalAccessStateEnum.PASSWORD_CHANGE_REQUIRED;
        return user;
    }

    public void completeMunicipalPasswordChange(String passwordHash, Instant currentTime) {
        requireMunicipalState(MunicipalAccessStateEnum.PASSWORD_CHANGE_REQUIRED);
        changePasswordHash(passwordHash, currentTime);
        municipalAccessState = MunicipalAccessStateEnum.MFA_ENROLLMENT_REQUIRED;
    }

    public void completeMunicipalMfaEnrollment(Instant currentTime) {
        requireMunicipalState(MunicipalAccessStateEnum.MFA_ENROLLMENT_REQUIRED);
        municipalAccessState = MunicipalAccessStateEnum.READY;
        updateTimestamp(currentTime);
    }

    /** Restarts onboarding after an authorized local password reset. */
    public void resetMunicipalPassword(String passwordHash, Instant currentTime) {
        requireEnabledMunicipalAccount();
        changePasswordHash(passwordHash, currentTime);
        municipalAccessState = MunicipalAccessStateEnum.PASSWORD_CHANGE_REQUIRED;
    }

    /** Requires a new authenticator without bypassing a pending password change. */
    public void resetMunicipalMfa(Instant currentTime) {
        requireEnabledMunicipalAccount();
        if (municipalAccessState != MunicipalAccessStateEnum.PASSWORD_CHANGE_REQUIRED) {
            municipalAccessState = MunicipalAccessStateEnum.MFA_ENROLLMENT_REQUIRED;
        }
        updateTimestamp(currentTime);
    }

    private void requireEnabledMunicipalAccount() {
        if (!enabled || role != UserRoleEnum.MUNICIPAL_ADMIN || municipalAccessState == null) {
            throw new IllegalStateException(INVALID_MUNICIPAL_TRANSITION);
        }
    }

    private void requireMunicipalState(MunicipalAccessStateEnum expected) {
        requireEnabledMunicipalAccount();
        if (municipalAccessState != expected) {
            throw new IllegalStateException(INVALID_MUNICIPAL_TRANSITION);
        }
    }

    public void updateMunicipalIdentity(String email, String firstName, String lastName, Instant currentTime) {
        requireEnabledMunicipalAccount();
        this.email = email;
        this.firstName = firstName;
        this.lastName = lastName;
        updateTimestamp(currentTime);
    }

    public void disableMunicipalAccount(Instant currentTime) {
        requireEnabledMunicipalAccount();
        enabled = Boolean.FALSE;
        updateTimestamp(currentTime);
    }

    /** Permanent administrative restriction; no reactivation operation exists. */
    public void disableCitizenAccount(Instant currentTime) {
        if (role != UserRoleEnum.CITIZEN || !enabled) {
            throw new IllegalStateException(INVALID_CITIZEN_TRANSITION);
        }
        enabled = Boolean.FALSE;
        updateTimestamp(currentTime);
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

    public MunicipalAccessStateEnum getMunicipalAccessState() {
        return municipalAccessState;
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

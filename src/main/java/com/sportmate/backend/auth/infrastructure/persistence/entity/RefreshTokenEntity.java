package com.sportmate.backend.auth.infrastructure.persistence.entity;

import com.sportmate.backend.auth.infrastructure.persistence.constant.RefreshTokenSchemaConstant;
import com.sportmate.backend.shared.constant.PersistenceConstant;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;
import java.util.UUID;

/**
 * Represents a refresh token belonging to an authentication session.
 */
@Entity
@Table(
        name = RefreshTokenSchemaConstant.REFRESH_TOKENS_TABLE,
        uniqueConstraints = @UniqueConstraint(
                name = RefreshTokenSchemaConstant.UNIQUE_TOKEN_HASH_CONSTRAINT,
                columnNames = RefreshTokenSchemaConstant.TOKEN_HASH_COLUMN
        )
)
public class RefreshTokenEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = PersistenceConstant.ID_COLUMN)
    private UUID id;

    @Column(
            name = RefreshTokenSchemaConstant.SESSION_ID_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE
    )
    private UUID sessionId;

    @Column(
            name = RefreshTokenSchemaConstant.USER_ID_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE
    )
    private UUID userId;

    @Column(
            name = RefreshTokenSchemaConstant.TOKEN_HASH_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE,
            length = RefreshTokenSchemaConstant.TOKEN_HASH_LENGTH
    )
    private String tokenHash;

    @Column(
            name = PersistenceConstant.CREATED_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE
    )
    private Instant createdAt;

    @Column(
            name = RefreshTokenSchemaConstant.EXPIRES_AT_COLUMN,
            nullable = PersistenceConstant.NOT_NULLABLE
    )
    private Instant expiresAt;

    @Column(
            name = RefreshTokenSchemaConstant.CONSUMED_AT_COLUMN,
            nullable = PersistenceConstant.NULLABLE
    )
    private Instant consumedAt;

    @Column(
            name = RefreshTokenSchemaConstant.REVOKED_AT_COLUMN,
            nullable = PersistenceConstant.NULLABLE
    )
    private Instant revokedAt;

    protected RefreshTokenEntity() {
        // no-op
    }

    public RefreshTokenEntity(
            UUID sessionId,
            UUID userId,
            String tokenHash,
            Instant createdAt,
            Instant expiresAt
    ) {
        this.sessionId = sessionId;
        this.userId = userId;
        this.tokenHash = tokenHash;
        this.createdAt = createdAt;
        this.expiresAt = expiresAt;
    }

    public UUID getId() {
        return id;
    }

    public UUID getSessionId() {
        return sessionId;
    }

    public UUID getUserId() {
        return userId;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }

    public boolean isConsumed() {
        return consumedAt != null;
    }

    public boolean isRevoked() {
        return revokedAt != null;
    }

    public boolean isExpired(Instant currentTime) {
        return !expiresAt.isAfter(currentTime);
    }

    public boolean isActive(Instant currentTime) {
        return !isConsumed()
                && !isRevoked()
                && !isExpired(currentTime);
    }

    public void consume(Instant currentTime) {
        consumedAt = currentTime;
    }
}
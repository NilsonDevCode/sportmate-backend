package com.sportmate.backend.auth.infrastructure.persistence.repository;

import com.sportmate.backend.auth.infrastructure.persistence.entity.RefreshTokenEntity;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Provides persistence operations for authentication refresh tokens. */
public interface RefreshTokenRepository extends JpaRepository<RefreshTokenEntity, UUID> {

    Optional<RefreshTokenEntity> findByTokenHash(String tokenHash);

    @Query(RefreshTokenQueryConstant.FIND_USER_ID_BY_TOKEN_HASH)
    Optional<UUID> findUserIdByTokenHash(
            @Param(RefreshTokenQueryConstant.TOKEN_HASH_PARAMETER) String tokenHash
    );

    @Modifying
    @Query(RefreshTokenQueryConstant.REVOKE_SESSION)
    int revokeSession(
            @Param(RefreshTokenQueryConstant.USER_ID_PARAMETER) UUID userId,
            @Param(RefreshTokenQueryConstant.SESSION_ID_PARAMETER) UUID sessionId,
            @Param(RefreshTokenQueryConstant.REVOKED_AT_PARAMETER) Instant revokedAt
    );

    @Modifying
    @Query(RefreshTokenQueryConstant.REVOKE_ALL_USER_SESSIONS)
    int revokeAllUserSessions(
            @Param(RefreshTokenQueryConstant.USER_ID_PARAMETER) UUID userId,
            @Param(RefreshTokenQueryConstant.REVOKED_AT_PARAMETER) Instant revokedAt
    );

    @Query(RefreshTokenQueryConstant.COUNT_ACTIVE_SESSION)
    long countActiveSession(
            @Param(RefreshTokenQueryConstant.USER_ID_PARAMETER) UUID userId,
            @Param(RefreshTokenQueryConstant.SESSION_ID_PARAMETER) UUID sessionId,
            @Param(RefreshTokenQueryConstant.ROLE_PARAMETER) UserRoleEnum role,
            @Param(RefreshTokenQueryConstant.READY_STATE_PARAMETER) MunicipalAccessStateEnum readyState,
            @Param(RefreshTokenQueryConstant.CURRENT_TIME_PARAMETER) Instant currentTime
    );
}

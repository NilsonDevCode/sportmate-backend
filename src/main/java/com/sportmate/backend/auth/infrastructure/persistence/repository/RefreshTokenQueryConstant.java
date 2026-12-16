package com.sportmate.backend.auth.infrastructure.persistence.repository;

/** Defines parameterized refresh token persistence queries. */
final class RefreshTokenQueryConstant {

    static final String TOKEN_HASH_PARAMETER = "tokenHash";
    static final String USER_ID_PARAMETER = "userId";
    static final String SESSION_ID_PARAMETER = "sessionId";
    static final String REVOKED_AT_PARAMETER = "revokedAt";
    static final String CURRENT_TIME_PARAMETER = "currentTime";
    static final String ROLE_PARAMETER = "role";
    static final String READY_STATE_PARAMETER = "readyState";

    static final String FIND_USER_ID_BY_TOKEN_HASH =
            "SELECT token.userId " +
            "FROM RefreshTokenEntity token " +
            "WHERE token.tokenHash = :" + TOKEN_HASH_PARAMETER;

    static final String REVOKE_SESSION =
            "UPDATE RefreshTokenEntity token " +
            "SET token.revokedAt = :" + REVOKED_AT_PARAMETER + " " +
            "WHERE token.userId = :" + USER_ID_PARAMETER + " " +
            "AND token.sessionId = :" + SESSION_ID_PARAMETER + " " +
            "AND token.revokedAt IS NULL";

    static final String REVOKE_ALL_USER_SESSIONS =
            "UPDATE RefreshTokenEntity token " +
            "SET token.revokedAt = :" + REVOKED_AT_PARAMETER + " " +
            "WHERE token.userId = :" + USER_ID_PARAMETER + " " +
            "AND token.revokedAt IS NULL";

    static final String COUNT_ACTIVE_SESSION =
            "SELECT COUNT(token) FROM RefreshTokenEntity token " +
            "WHERE token.userId = :" + USER_ID_PARAMETER + " " +
            "AND token.sessionId = :" + SESSION_ID_PARAMETER + " " +
            "AND token.consumedAt IS NULL AND token.revokedAt IS NULL " +
            "AND token.expiresAt > :" + CURRENT_TIME_PARAMETER + " " +
            "AND token.issuedRole = :" + ROLE_PARAMETER + " " +
            "AND EXISTS (SELECT account.id FROM UserEntity account " +
            "WHERE account.id = token.userId AND account.enabled = true " +
            "AND account.role = :" + ROLE_PARAMETER + " " +
            "AND (account.municipalAccessState IS NULL OR (account.municipalAccessState = :" +
            READY_STATE_PARAMETER + " AND EXISTS (SELECT membership.id " +
            "FROM TownHallMembershipEntity membership, TownHallEntity hall " +
            "WHERE membership.userId = account.id AND hall.id = membership.townHallId " +
            "AND hall.active = true))))";

    private RefreshTokenQueryConstant() {
        // no-op
    }
}

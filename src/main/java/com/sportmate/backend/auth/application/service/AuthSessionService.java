package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.AuthTokenConstant;
import com.sportmate.backend.auth.application.dto.AuthTokenResponseDto;
import com.sportmate.backend.auth.application.dto.LoginRequestDto;
import com.sportmate.backend.auth.application.dto.RegisterRequestDto;
import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
import com.sportmate.backend.auth.infrastructure.persistence.entity.RefreshTokenEntity;
import com.sportmate.backend.auth.infrastructure.persistence.repository.RefreshTokenRepository;
import com.sportmate.backend.auth.infrastructure.security.properties.RefreshTokenProperties;
import com.sportmate.backend.auth.infrastructure.security.service.JwtTokenService;
import com.sportmate.backend.auth.infrastructure.security.service.RefreshTokenService;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Manages authentication sessions and refresh token rotation. */
@Service
public class AuthSessionService {

    private final AuthCredentialService credentialService;
    private final UserRepository userRepository;
    private final RefreshTokenRepository tokenRepository;
    private final RefreshTokenService refreshTokenService;
    private final JwtTokenService jwtTokenService;
    private final RefreshTokenProperties properties;
    private final Clock clock;
    private final TownHallMembershipRepository memberships;

    public AuthSessionService(
            AuthCredentialService credentialService,
            UserRepository userRepository,
            RefreshTokenRepository tokenRepository,
            RefreshTokenService refreshTokenService,
            JwtTokenService jwtTokenService,
            RefreshTokenProperties properties,
            Clock clock,
            TownHallMembershipRepository memberships
    ) {
        this.credentialService = credentialService;
        this.userRepository = userRepository;
        this.tokenRepository = tokenRepository;
        this.refreshTokenService = refreshTokenService;
        this.jwtTokenService = jwtTokenService;
        this.properties = properties;
        this.clock = clock;
        this.memberships = memberships;
    }

    @Transactional
    public AuthTokenResponseDto register(RegisterRequestDto request) {
        return startCitizenSession(credentialService.register(request));
    }

    @Transactional(noRollbackFor = CredentialAttemptException.class)
    public AuthTokenResponseDto login(LoginRequestDto request) {
        return startCitizenSession(credentialService.authenticate(request));
    }

    @Transactional(noRollbackFor = RefreshTokenReuseException.class)
    public AuthTokenResponseDto refresh(String refreshToken) {
        String hash = requireTokenHash(refreshToken);
        UserEntity user = lockTokenOwner(hash);
        RefreshTokenEntity token = findToken(hash);
        Instant now = currentTime();

        validateRefresh(user, token, now);
        token.consume(now);
        tokenRepository.flush();

        return issueTokens(user, token.getSessionId(), now, token.getExpiresAt());
    }

    @Transactional
    public void logout(String refreshToken) {
        if (!refreshTokenService.isValidFormat(refreshToken)) {
            return;
        }
        String hash = refreshTokenService.hash(refreshToken);
        Optional<UUID> ownerId = tokenRepository.findUserIdByTokenHash(hash);
        if (ownerId.isEmpty() || userRepository.findLockedById(ownerId.get()).isEmpty()) {
            return;
        }
        tokenRepository.findByTokenHash(hash).ifPresent(this::revokeIfCurrent);
    }

    @Transactional
    public void logoutAll(UUID userId) {
        lockUser(userId);
        tokenRepository.revokeAllUserSessions(userId, currentTime());
    }

    private AuthTokenResponseDto startCitizenSession(UUID userId) {
        UserEntity user = lockUser(userId);
        requireCitizen(user);
        Instant now = currentTime();
        return issueTokens(user, UUID.randomUUID(), now, now.plus(properties.duration()));
    }

    /** Internal entry point; caller must have verified MFA and hold the account lock. */
    AuthTokenResponseDto startVerifiedMunicipalSession(UserEntity user) {
        requireSessionEligible(user, UserRoleEnum.MUNICIPAL_ADMIN);
        Instant now = currentTime();
        return issueTokens(user, UUID.randomUUID(), now, now.plus(properties.duration()));
    }

    private UserEntity lockTokenOwner(String hash) {
        UUID userId = tokenRepository.findUserIdByTokenHash(hash)
                .orElseThrow(this::invalidRefreshToken);
        return userRepository.findLockedById(userId)
                .orElseThrow(this::invalidRefreshToken);
    }

    private UserEntity lockUser(UUID userId) {
        return userRepository.findLockedById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.UNAUTHORIZED, AuthTokenConstant.INVALID_SESSION_MESSAGE
                ));
    }

    private RefreshTokenEntity findToken(String hash) {
        return tokenRepository.findByTokenHash(hash).orElseThrow(this::invalidRefreshToken);
    }

    private void validateRefresh(UserEntity user, RefreshTokenEntity token, Instant now) {
        if (token.isRevoked() || token.isExpired(now)) {
            throw invalidRefreshToken();
        }
        if (token.isConsumed()) {
            tokenRepository.revokeSession(user.getId(), token.getSessionId(), now);
            throw new RefreshTokenReuseException();
        }
        requireSessionEligible(user, token.getIssuedRole());
    }

    private void requireCitizen(UserEntity user) {
        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, AuthTokenConstant.INVALID_SESSION_MESSAGE
            );
        }
        if (user.getRole() != UserRoleEnum.CITIZEN) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    AuthTokenConstant.MUNICIPAL_AUTHENTICATION_UNAVAILABLE_MESSAGE
            );
        }
    }

    private void requireSessionEligible(UserEntity user, UserRoleEnum issuedRole) {
        if (!user.isEnabled()) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED, AuthTokenConstant.INVALID_SESSION_MESSAGE
            );
        }
        if (user.getRole() != issuedRole || (issuedRole == UserRoleEnum.MUNICIPAL_ADMIN
                && (user.getMunicipalAccessState() != MunicipalAccessStateEnum.READY
                || memberships.findActiveByUserId(user.getId()).isEmpty()))) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, AuthTokenConstant.INVALID_SESSION_MESSAGE
            );
        }
    }

    private AuthTokenResponseDto issueTokens(
            UserEntity user, UUID sessionId, Instant now, Instant sessionExpiresAt
    ) {
        String refreshToken = refreshTokenService.generate();
        persistToken(user, sessionId, refreshToken, now, sessionExpiresAt);
        Jwt accessToken = jwtTokenService.issue(
                user.getId(), user.getRole(), sessionId, now, sessionExpiresAt
        );
        return new AuthTokenResponseDto(
                accessToken.getTokenValue(), refreshToken, AuthTokenConstant.TOKEN_TYPE,
                accessToken.getExpiresAt(), sessionExpiresAt
        );
    }

    private void persistToken(
            UserEntity user, UUID sessionId, String refreshToken,
            Instant now, Instant sessionExpiresAt
    ) {
        tokenRepository.saveAndFlush(new RefreshTokenEntity(
                sessionId, user.getId(), user.getRole(),
                refreshTokenService.hash(refreshToken), now, sessionExpiresAt
        ));
    }

    private void revokeIfCurrent(RefreshTokenEntity token) {
        Instant now = currentTime();
        if (!token.isExpired(now) && !token.isRevoked()) {
            tokenRepository.revokeSession(token.getUserId(), token.getSessionId(), now);
        }
    }

    private String requireTokenHash(String refreshToken) {
        if (!refreshTokenService.isValidFormat(refreshToken)) {
            throw invalidRefreshToken();
        }
        return refreshTokenService.hash(refreshToken);
    }

    private ResponseStatusException invalidRefreshToken() {
        return new ResponseStatusException(
                HttpStatus.UNAUTHORIZED, AuthTokenConstant.INVALID_REFRESH_TOKEN_MESSAGE
        );
    }

    private Instant currentTime() {
        return clock.instant().truncatedTo(ChronoUnit.SECONDS);
    }
}

package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import com.sportmate.backend.auth.application.dto.MunicipalChallengeDto;
import com.sportmate.backend.auth.domain.model.MunicipalAuthentication;
import com.sportmate.backend.auth.domain.model.MunicipalChallengeContext;
import com.sportmate.backend.auth.infrastructure.persistence.repository.MunicipalAuthRepository;
import com.sportmate.backend.auth.infrastructure.security.service.RefreshTokenService;
import com.sportmate.backend.townhall.infrastructure.persistence.repository.TownHallMembershipRepository;
import com.sportmate.backend.user.domain.enumeration.UserRoleEnum;
import com.sportmate.backend.user.infrastructure.persistence.entity.UserEntity;
import com.sportmate.backend.user.infrastructure.persistence.repository.UserRepository;
import java.time.Clock;
import java.time.Instant;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Issues and validates restricted challenges under the same account lock as sessions. */
@Service
@Transactional(propagation = Propagation.MANDATORY)
public class MunicipalChallengeService {

    private final MunicipalAuthRepository repository;
    private final UserRepository userRepository;
    private final RefreshTokenService tokens;
    private final Clock clock;
    private final TownHallMembershipRepository memberships;

    public MunicipalChallengeService(MunicipalAuthRepository repository,
            UserRepository userRepository, RefreshTokenService tokens, Clock clock,
            TownHallMembershipRepository memberships) {
        this.repository = repository;
        this.userRepository = userRepository;
        this.tokens = tokens;
        this.clock = clock;
        this.memberships = memberships;
    }

    public MunicipalChallengeDto issue(UserEntity user) {
        requireMembership(user.getId());
        String token = tokens.generate();
        Instant expiresAt = clock.instant().plus(MunicipalAuthConstant.CHALLENGE_DURATION);
        repository.saveChallenge(user.getId(), tokens.hash(token), expiresAt, fingerprint(user));
        return new MunicipalChallengeDto(token, expiresAt, user.getMunicipalAccessState());
    }

    public MunicipalChallengeContext lock(String token) {
        if (!tokens.isValidFormat(token)) {
            throw invalidChallenge();
        }
        String hash = tokens.hash(token);
        UUID userId = repository.findOwner(hash).orElseThrow(this::invalidChallenge);
        UserEntity user = userRepository.findLockedById(userId).orElseThrow(this::invalidChallenge);
        MunicipalAuthentication authentication = repository.find(userId).orElseThrow(this::invalidChallenge);
        validate(user, authentication, hash);
        requireMembership(userId);
        return new MunicipalChallengeContext(user, authentication);
    }

    private void validate(UserEntity user, MunicipalAuthentication authentication, String hash) {
        if (!user.isEnabled() || user.getRole() != UserRoleEnum.MUNICIPAL_ADMIN
                || !hash.equals(authentication.challengeHash())
                || authentication.challengeExpiresAt() == null
                || !authentication.challengeExpiresAt().isAfter(clock.instant())
                || !fingerprint(user).equals(authentication.credentialFingerprint())) {
            throw invalidChallenge();
        }
    }

    private void requireMembership(UUID userId) {
        if (memberships.findActiveByUserId(userId).isEmpty()) {
            throw invalidChallenge();
        }
    }

    private String fingerprint(UserEntity user) {
        return tokens.hash(user.getPasswordHash());
    }

    private ResponseStatusException invalidChallenge() {
        return new ResponseStatusException(HttpStatus.UNAUTHORIZED, MunicipalAuthConstant.INVALID_CHALLENGE);
    }
}

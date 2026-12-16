package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.LoginAttemptConstant;
import com.sportmate.backend.auth.application.exception.CredentialAttemptException;
import com.sportmate.backend.auth.domain.model.CredentialAttemptState;
import com.sportmate.backend.auth.infrastructure.persistence.repository.CredentialAttemptRepository;
import com.sportmate.backend.auth.infrastructure.security.properties.LoginAttemptProperties;
import com.sportmate.backend.auth.infrastructure.security.service.CredentialAttemptKeyService;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Coordinates password-attempt lockouts and independent address rate limits. */
@Service
public class LoginAttemptService {

    private final CredentialAttemptRepository repository;
    private final CredentialAttemptKeyService keyService;
    private final LoginAttemptProperties properties;
    private final Clock clock;

    public LoginAttemptService(
            CredentialAttemptRepository repository,
            CredentialAttemptKeyService keyService,
            LoginAttemptProperties properties,
            Clock clock
    ) {
        this.repository = repository;
        this.keyService = keyService;
        this.properties = properties;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY,
            noRollbackFor = CredentialAttemptException.class)
    public CredentialAttemptState beginAccountAttempt(String normalizedEmail) {
        CredentialAttemptState state = lockWindow(
                keyService.accountKey(normalizedEmail), properties.failureWindow());
        requireAvailable(state, properties.maxFailedAttempts());
        return state;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public CredentialAttemptException recordAccountFailure(
            CredentialAttemptState state, HttpStatus failureStatus, String failureMessage
    ) {
        Instant now = clock.instant();
        CredentialAttemptState next = increment(state, properties.failureWindow(), now);
        if (next.hasReachedLimit(properties.maxFailedAttempts())) {
            Instant lockedUntil = now.plus(properties.lockDuration());
            repository.update(new CredentialAttemptState(next.key(), next.count(), lockedUntil));
            return new CredentialAttemptException(properties.lockDuration());
        }
        repository.update(next);
        return new CredentialAttemptException(failureStatus, failureMessage);
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void clearAccountAttempts(CredentialAttemptState state) {
        repository.delete(state.key());
    }

    @Transactional(propagation = Propagation.REQUIRES_NEW,
            noRollbackFor = CredentialAttemptException.class)
    public void checkIpAttempt(String remoteAddress) {
        CredentialAttemptState state = lockWindow(keyService.ipKey(remoteAddress), properties.ipWindow());
        requireAvailable(state, properties.maxIpAttempts());
        repository.update(increment(state, properties.ipWindow(), clock.instant()));
    }

    private CredentialAttemptState lockWindow(String key, Duration window) {
        CredentialAttemptState state = repository.lockOrCreate(key, clock.instant().plus(window));
        Instant now = clock.instant();
        if (state.isExpired(now)) {
            state = new CredentialAttemptState(key, LoginAttemptConstant.EMPTY_ATTEMPT_COUNT,
                    now.plus(window));
            repository.update(state);
        }
        return state;
    }

    private void requireAvailable(CredentialAttemptState state, int limit) {
        Instant now = clock.instant();
        if (!state.isExpired(now) && state.hasReachedLimit(limit)) {
            throw new CredentialAttemptException(Duration.between(now, state.expiresAt()));
        }
    }

    private CredentialAttemptState increment(CredentialAttemptState state, Duration window, Instant now) {
        if (state.isExpired(now)) {
            return new CredentialAttemptState(state.key(), LoginAttemptConstant.ATTEMPT_INCREMENT,
                    now.plus(window));
        }
        return new CredentialAttemptState(state.key(),
                state.count() + LoginAttemptConstant.ATTEMPT_INCREMENT, state.expiresAt());
    }
}

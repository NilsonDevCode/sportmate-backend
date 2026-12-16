package com.sportmate.backend.auth.application.service;

import com.sportmate.backend.auth.application.constant.LoginAttemptConstant;
import com.sportmate.backend.auth.infrastructure.persistence.repository.CredentialAttemptRepository;
import java.time.Clock;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Removes expired attempt counters to limit unnecessary retention. */
@Service
public class CredentialAttemptCleanupService {

    private final CredentialAttemptRepository repository;
    private final Clock clock;

    public CredentialAttemptCleanupService(CredentialAttemptRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = LoginAttemptConstant.CLEANUP_DELAY_PROPERTY,
            initialDelayString = LoginAttemptConstant.CLEANUP_DELAY_PROPERTY)
    @Transactional
    public void removeExpiredAttempts() {
        repository.deleteExpired(clock.instant());
    }
}

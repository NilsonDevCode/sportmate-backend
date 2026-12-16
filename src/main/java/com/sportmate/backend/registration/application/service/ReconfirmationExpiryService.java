package com.sportmate.backend.registration.application.service;

import com.sportmate.backend.registration.infrastructure.persistence.repository.ReconfirmationExpiryRepository;
import com.sportmate.backend.operator.application.constant.OperatorConstant;
import java.time.Clock;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Profile(OperatorConstant.NON_OPERATOR_PROFILE)
public class ReconfirmationExpiryService {

    private static final String EXPIRY_DELAY = "60000";
    private final ReconfirmationExpiryRepository repository;
    private final Clock clock;

    public ReconfirmationExpiryService(ReconfirmationExpiryRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Scheduled(fixedDelayString = EXPIRY_DELAY)
    @Transactional
    public void expire() {
        repository.expireDue(clock.instant());
    }
}

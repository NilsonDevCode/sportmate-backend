package com.sportmate.backend.operator.application.service;

import com.sportmate.backend.operator.application.constant.OperatorConstant;
import com.sportmate.backend.operator.application.dto.OperatorAuditDto;
import com.sportmate.backend.operator.domain.enumeration.OperatorActionEnum;
import com.sportmate.backend.operator.domain.enumeration.OperatorOutcomeEnum;
import com.sportmate.backend.operator.infrastructure.persistence.repository.OperatorRepository;
import java.time.Clock;
import java.util.UUID;
import java.util.function.Function;
import java.util.function.Supplier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

/** Successful mutations and their audit entry commit together; failures are recorded after rollback. */
@Service
public class OperatorAuditService {

    private final OperatorRepository repository;
    private final Clock clock;
    private final TransactionTemplate transaction;

    public OperatorAuditService(OperatorRepository repository, Clock clock, PlatformTransactionManager manager) {
        this.repository = repository;
        this.clock = clock;
        transaction = new TransactionTemplate(manager);
        transaction.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRES_NEW);
    }

    public <T> T execute(OperatorActionEnum action, String target, Supplier<T> operation) {
        return execute(action, target, operation, result -> target);
    }

    public <T> T execute(OperatorActionEnum action, String target, Supplier<T> operation,
            Function<T, String> successTarget) {
        try {
            return transaction.execute(status -> {
                T result = operation.get();
                append(action, successTarget.apply(result), OperatorOutcomeEnum.SUCCESS);
                return result;
            });
        } catch (RuntimeException failure) {
            recordFailure(action, target);
            throw failure;
        }
    }

    public void executeMutation(OperatorActionEnum action, String target, Runnable operation) {
        execute(action, target, () -> {
            operation.run();
            return null;
        });
    }

    private void recordFailure(OperatorActionEnum action, String target) {
        try {
            transaction.executeWithoutResult(status -> append(action, target, OperatorOutcomeEnum.FAILURE));
        } catch (RuntimeException failure) {
            // Avoid propagating database errors containing query arguments or credential data.
            throw new IllegalStateException(OperatorConstant.AUDIT_FAILURE);
        }
    }

    private void append(OperatorActionEnum action, String target, OperatorOutcomeEnum outcome) {
        repository.append(new OperatorAuditDto(UUID.randomUUID(), OperatorConstant.ACTOR,
                action, target, outcome, clock.instant()));
    }
}

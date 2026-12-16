package com.sportmate.backend.operator.application.dto;

import com.sportmate.backend.operator.domain.enumeration.OperatorActionEnum;
import com.sportmate.backend.operator.domain.enumeration.OperatorOutcomeEnum;
import java.time.Instant;
import java.util.UUID;

public record OperatorAuditDto(UUID id, String actor, OperatorActionEnum action,
        String targetId, OperatorOutcomeEnum outcome, Instant occurredAt) {
}

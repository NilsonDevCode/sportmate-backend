package com.sportmate.backend.notification.domain.model;

import java.util.UUID;

public record PushClaim(UUID notificationId, UUID userId, UUID claimId) {
}

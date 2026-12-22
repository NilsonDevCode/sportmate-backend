package com.sportmate.backend.maintenance.application.service;

import com.sportmate.backend.auth.application.service.CredentialAttemptCleanupService;
import com.sportmate.backend.event.application.service.EventTemporalMaintenanceService;
import com.sportmate.backend.maintenance.application.constant.MaintenanceConstant;
import com.sportmate.backend.notification.application.service.PushDeliveryService;
import com.sportmate.backend.registration.application.service.ReconfirmationExpiryService;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

/** Reuses the existing transactional maintenance operations, in bounded batches. */
@Service
@Profile(MaintenanceConstant.JOB_PROFILE)
public class MaintenanceService {

    private final EventTemporalMaintenanceService temporal;
    private final CredentialAttemptCleanupService credentialCleanup;
    private final ReconfirmationExpiryService reconfirmationExpiry;
    private final ObjectProvider<PushDeliveryService> pushDelivery;

    public MaintenanceService(
            CredentialAttemptCleanupService credentialCleanup,
            ReconfirmationExpiryService reconfirmationExpiry,
            ObjectProvider<PushDeliveryService> pushDelivery,
            EventTemporalMaintenanceService temporal
    ) {
        this.temporal = temporal;
        this.credentialCleanup = credentialCleanup;
        this.reconfirmationExpiry = reconfirmationExpiry;
        this.pushDelivery = pushDelivery;
    }

    public void runBatch() {
        credentialCleanup.removeExpiredAttempts();
        temporal.refreshDue();
        reconfirmationExpiry.expire();
        pushDelivery.ifAvailable(PushDeliveryService::dispatch);
    }
}

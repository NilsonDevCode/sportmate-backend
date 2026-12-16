package com.sportmate.backend.maintenance.application.service;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import com.sportmate.backend.auth.application.service.CredentialAttemptCleanupService;
import com.sportmate.backend.notification.application.service.PushDeliveryService;
import com.sportmate.backend.registration.application.service.ReconfirmationExpiryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.support.DefaultListableBeanFactory;

class MaintenanceServiceTest {

    private final CredentialAttemptCleanupService cleanup = mock(CredentialAttemptCleanupService.class);
    private final ReconfirmationExpiryService expiry = mock(ReconfirmationExpiryService.class);
    private final PushDeliveryService push = mock(PushDeliveryService.class);
    private final DefaultListableBeanFactory factory = new DefaultListableBeanFactory();
    private static final String PUSH_BEAN = "pushDelivery";
    private static final String FAILURE = "Fixture failure";

    @Test
    void runsExistingMaintenanceOperationsWithPushDisabled() {
        service().runBatch();
        verify(cleanup).removeExpiredAttempts();
        verify(expiry).expire();
        verifyNoInteractions(push);
    }

    @Test
    void runsExistingPushBatchWhenEnabled() {
        factory.registerSingleton(PUSH_BEAN, push);
        service().runBatch();
        verify(cleanup).removeExpiredAttempts();
        verify(expiry).expire();
        verify(push).dispatch();
    }

    @Test
    void propagatesMaintenanceFailureRatherThanReportingSuccess() {
        doThrow(new IllegalStateException(FAILURE)).when(cleanup).removeExpiredAttempts();
        assertThrows(IllegalStateException.class, () -> service().runBatch());
        verifyNoInteractions(expiry, push);
    }

    private MaintenanceService service() {
        return new MaintenanceService(cleanup, expiry, factory.getBeanProvider(PushDeliveryService.class));
    }
}

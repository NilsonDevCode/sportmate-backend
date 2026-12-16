package com.sportmate.backend.maintenance.infrastructure.configuration;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.context.annotation.AnnotationConfigApplicationContext;
import org.springframework.scheduling.annotation.ScheduledAnnotationBeanPostProcessor;

class LocalSchedulingConfigurationTest {

    private static final String PRODUCTION = "production";
    private static final String MAINTENANCE = "maintenance";
    private static final String OPERATOR = "operator";
    private static final int ONE_PROCESSOR = 1;
    private static final int NO_PROCESSOR = 0;

    @Test
    void localDevelopmentKeepsScheduling() {
        assertProcessors(ONE_PROCESSOR);
    }

    @Test
    void productionUsesExternalScheduling() {
        assertProcessors(NO_PROCESSOR, PRODUCTION);
    }

    @Test
    void maintenanceJobDoesNotStartScheduledLoop() {
        assertProcessors(NO_PROCESSOR, MAINTENANCE);
    }

    @Test
    void operatorDoesNotStartScheduledLoop() {
        assertProcessors(NO_PROCESSOR, OPERATOR);
    }

    private void assertProcessors(int expected, String... profiles) {
        try (AnnotationConfigApplicationContext context = new AnnotationConfigApplicationContext()) {
            context.getEnvironment().setActiveProfiles(profiles);
            context.register(LocalSchedulingConfiguration.class);
            context.refresh();
            assertEquals(expected, context.getBeansOfType(ScheduledAnnotationBeanPostProcessor.class).size());
        }
    }
}

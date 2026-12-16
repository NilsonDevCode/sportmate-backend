package com.sportmate.backend.maintenance.presentation;

import com.sportmate.backend.maintenance.application.constant.MaintenanceConstant;
import com.sportmate.backend.maintenance.application.service.MaintenanceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.context.ConfigurableApplicationContext;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.web.context.WebApplicationContext;

/** Runs one batch, closes the context and exits; failures propagate as a nonzero process exit. */
@Component
@Profile(MaintenanceConstant.JOB_PROFILE)
public class MaintenanceRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(MaintenanceRunner.class);
    private final ConfigurableApplicationContext context;
    private final MaintenanceService maintenanceService;

    public MaintenanceRunner(ConfigurableApplicationContext context, MaintenanceService maintenanceService) {
        this.context = context;
        this.maintenanceService = maintenanceService;
    }

    @Override
    public void run(ApplicationArguments arguments) {
        if (context instanceof WebApplicationContext) {
            throw new IllegalStateException(MaintenanceConstant.NON_WEB_REQUIRED);
        }
        maintenanceService.runBatch();
        LOGGER.info(MaintenanceConstant.COMPLETED);
        System.exit(SpringApplication.exit(context, () -> MaintenanceConstant.SUCCESS_EXIT));
    }
}

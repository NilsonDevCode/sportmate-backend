package com.sportmate.backend.maintenance.infrastructure.configuration;

import com.sportmate.backend.maintenance.application.constant.MaintenanceConstant;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.scheduling.annotation.EnableScheduling;

/** Production uses an externally scheduled one-shot job, never in-process timers. */
@Configuration
@Profile(MaintenanceConstant.LOCAL_SCHEDULING_PROFILE)
@EnableScheduling
public class LocalSchedulingConfiguration {
}

package com.sportmate.backend.maintenance.application.constant;

public final class MaintenanceConstant {

    public static final String LOCAL_SCHEDULING_PROFILE = "!production & !maintenance & !operator";
    public static final String JOB_PROFILE = "maintenance & !operator & !test";
    public static final String NON_WEB_REQUIRED = "Maintenance requires a non-web application context";
    public static final String COMPLETED = "Scheduled maintenance batch completed";
    public static final int SUCCESS_EXIT = 0;

    private MaintenanceConstant() {
        // no-op
    }
}

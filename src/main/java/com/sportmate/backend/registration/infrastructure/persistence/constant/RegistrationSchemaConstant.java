package com.sportmate.backend.registration.infrastructure.persistence.constant;

public final class RegistrationSchemaConstant {
    public static final String REGISTRATIONS_TABLE = "event_registrations";
    public static final String EVENT_ID_COLUMN = "event_id";
    public static final String USER_ID_COLUMN = "user_id";
    public static final String STATUS_COLUMN = "status";
    public static final String REGISTERED_AT_COLUMN = "registered_at";
    public static final int STATUS_LENGTH = 24;

    public static final String RECONFIRMATION_REVISION_COLUMN = "reconfirmation_revision";

    private RegistrationSchemaConstant() {
        // no-op
    }
}

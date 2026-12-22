package com.sportmate.backend.event.infrastructure.persistence.constant;

public final class EventSchemaConstant {
    public static final String ENDS_AT_COLUMN = "ends_at";
    public static final String EVENTS_TABLE = "events";
    public static final String ORGANIZER_TYPE_COLUMN = "organizer_type";
    public static final String ORGANIZER_USER_ID_COLUMN = "organizer_user_id";
    public static final String TOWN_HALL_ID_COLUMN = "town_hall_id";
    public static final String SPORT_ID_COLUMN = "sport_id";
    public static final String MUNICIPALITY_ID_COLUMN = "municipality_id";
    public static final String LOCALITY_ID_COLUMN = "locality_id";
    public static final String TITLE_COLUMN = "title";
    public static final String DESCRIPTION_COLUMN = "description";
    public static final String MAPS_URL_COLUMN = "maps_url";
    public static final String CAPACITY_COLUMN = "capacity";
    public static final String STARTS_AT_COLUMN = "starts_at";
    public static final String STATUS_COLUMN = "status";
    public static final String REVISION_COLUMN = "revision";
    public static final String CANCELLATION_REASON_COLUMN = "cancellation_reason";
    public static final int STATUS_LENGTH = 16;
    public static final int ORGANIZER_TYPE_LENGTH = 16;

    private EventSchemaConstant() {
        // no-op
    }
}

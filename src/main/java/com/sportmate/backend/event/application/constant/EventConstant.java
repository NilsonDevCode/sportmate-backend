package com.sportmate.backend.event.application.constant;

public final class EventConstant {

    public static final int TITLE_LENGTH = 120;
    public static final int DESCRIPTION_LENGTH = 2000;
    public static final int MAPS_URL_LENGTH = 2048;
    public static final int REASON_LENGTH = 500;
    public static final int MIN_CAPACITY = 1;
    public static final long INITIAL_REVISION = 0L;
    public static final long REVISION_INCREMENT = 1L;
    public static final int DEFAULT_PAGE = 0;
    public static final int DEFAULT_PAGE_SIZE = 50;
    public static final int MAX_PAGE_SIZE = 100;
    public static final String DEFAULT_PAGE_TEXT = "0";
    public static final String DEFAULT_SIZE_TEXT = "50";
    public static final String FORBIDDEN = "Event management is not authorized";
    public static final String NOT_FOUND = "Event not found";
    public static final String NOT_OPEN = "Event is cancelled or has already started";
    public static final String INVALID_DATE = "Event must start in the future";
    public static final String INVALID_TERRITORY = "Locality must belong to the selected municipality";
    public static final String INVALID_MAPS = "A valid HTTPS Google Maps link is required";
    public static final String INVALID_INPUT = "Invalid event data";
    public static final String CAPACITY_CONFLICT = "Capacity cannot be lower than occupied places";
    public static final String RECONFIRMATION_REQUIRED = "Changes affecting participants require reconfirmation support";
    public static final String ACCOUNT_REMOVED = "Organizer account removed";
    public static final String HALL_RETIRED = "Municipal organizer retired";
    public static final String INVALID_PAGE = "Invalid page or page size";
    public static final String INVALID_REVISION = "Event has changed; reload before editing";

    private EventConstant() {
        // no-op
    }
}

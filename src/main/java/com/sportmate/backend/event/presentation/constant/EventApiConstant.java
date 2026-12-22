package com.sportmate.backend.event.presentation.constant;

public final class EventApiConstant {

    public static final String BASE_PATH = "/api/v1/events";
    public static final String EVENT_ID = "eventId";
    public static final String DETAIL_PATH = "/{eventId}";
    public static final String OWN_PATH = "/mine";
    public static final String HISTORY_PATH = "/history";
    public static final String BULK_DELETE_PATH = HISTORY_PATH + "/bulk-delete";
    public static final String CLEAR_HISTORY_PATH = HISTORY_PATH + "/clear";
    public static final String HISTORY_ENDPOINT = BASE_PATH + HISTORY_PATH;
    public static final String BULK_DELETE_ENDPOINT = BASE_PATH + BULK_DELETE_PATH;
    public static final String CLEAR_HISTORY_ENDPOINT = BASE_PATH + CLEAR_HISTORY_PATH;
    public static final String STATUS_PARAM = "status";
    public static final String DESCENDING_PARAM = "descending";
    public static final String CANCEL_PATH = DETAIL_PATH + "/cancellation";
    public static final String DETAIL_ENDPOINT = BASE_PATH + DETAIL_PATH;
    public static final String OWN_ENDPOINT = BASE_PATH + OWN_PATH;
    public static final String CANCEL_ENDPOINT = BASE_PATH + CANCEL_PATH;
    public static final String MUNICIPALITY_PARAM = "municipalityId";
    public static final String LOCALITY_PARAM = "localityId";
    public static final String ORGANIZER_PARAM = "organizerType";
    public static final String COMMUNITY_PARAM = "communityId";
    public static final String PROVINCE_PARAM = "provinceId";
    public static final String POSTAL_PARAM = "postalCode";
    public static final String SPORT_PARAM = "sportId";
    public static final String CATEGORY_PARAM = "category";
    public static final String FROM_PARAM = "from";
    public static final String TO_PARAM = "to";
    public static final String AVAILABLE_PARAM = "availableOnly";
    public static final String TEXT_PARAM = "text";
    public static final String PAGE_PARAM = "page";
    public static final String SIZE_PARAM = "size";
    public static final String REVISION_PARAM = "revision";
    public static final boolean OPTIONAL_PARAMETER = false;

    private EventApiConstant() {
        // no-op
    }
}

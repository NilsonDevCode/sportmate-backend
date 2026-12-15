package com.sportmate.backend.geography.presentation.constant;

/**
 * Defines the public geographical REST routes and request parameters.
 */
public final class GeographyApiConstant {

    public static final String BASE_PATH = "/api/v1/geography";
    public static final String COMMUNITY_ID_PARAMETER = "communityId";
    public static final String PROVINCE_ID_PARAMETER = "provinceId";
    public static final String MUNICIPALITY_ID_PARAMETER = "municipalityId";
    public static final String LOCALITY_ID_PARAMETER = "localityId";
    public static final String QUERY_PARAMETER = "query";
    public static final String PAGE_PARAMETER = "page";
    public static final String SIZE_PARAMETER = "size";
    public static final String COUNTRIES_PATH = "/countries";
    public static final String COMMUNITIES_PATH = "/communities";
    public static final String COMMUNITY_PROVINCES_PATH =
            "/communities/{" + COMMUNITY_ID_PARAMETER + "}/provinces";
    public static final String PROVINCE_MUNICIPALITIES_PATH =
            "/provinces/{" + PROVINCE_ID_PARAMETER + "}/municipalities";
    public static final String MUNICIPALITY_LOCALITIES_PATH =
            "/municipalities/{" + MUNICIPALITY_ID_PARAMETER + "}/localities";
    public static final String MUNICIPALITY_POSTAL_CODES_PATH =
            "/municipalities/{" + MUNICIPALITY_ID_PARAMETER + "}/postal-codes";
    public static final String LOCALITY_POSTAL_CODES_PATH =
            "/localities/{" + LOCALITY_ID_PARAMETER + "}/postal-codes";
    public static final String SEARCH_PATH = "/search";
    public static final String DEFAULT_PAGE = "0";
    public static final String DEFAULT_PAGE_SIZE = "20";

    private GeographyApiConstant() {
        // no-op
    }
}

package com.sportmate.backend.sport.constant;

/** Independent catalogue expectations for integration tests. */
public final class SportFixtureConstant {

    public static final String CATALOGUE_PATH = "/api/v1/sports";
    public static final int SPORT_COUNT = 69;
    public static final int CATEGORY_COUNT = 13;
    public static final long FOOTBALL_ID = 1L;
    public static final String FOOTBALL_CODE = "FOOTBALL";
    public static final String FOOTBALL_NAME = "Fútbol";
    public static final String TEAM_CATEGORY = "TEAM_SPORTS";
    public static final String TEAM_CATEGORY_NAME = "Deportes de equipo";
    public static final String AEROBICS_CODE = "AEROBICS";
    public static final String ROOT_JSON = "$";
    public static final String CODES_JSON = "$[*].code";
    public static final String CATEGORY_JSON = "$[*].category";
    public static final String FOOTBALL_NAME_JSON = "$[?(@.code == 'FOOTBALL')].name";
    public static final String FOOTBALL_CATEGORY_JSON = "$[?(@.code == 'FOOTBALL')].category";
    public static final String FOOTBALL_CATEGORY_NAME_JSON = "$[?(@.code == 'FOOTBALL')].categoryName";

    private SportFixtureConstant() {
        // no-op
    }
}

package com.sportmate.backend.geography.infrastructure.persistence.constant;

/**
 * Defines the physical schema used by the geographical catalogue.
 */
public final class GeographySchemaConstant {

    public static final String COUNTRIES_TABLE = "countries";
    public static final String AUTONOMOUS_COMMUNITIES_TABLE = "autonomous_communities";
    public static final String PROVINCES_TABLE = "provinces";
    public static final String MUNICIPALITIES_TABLE = "municipalities";
    public static final String LOCALITIES_TABLE = "localities";
    public static final String LOCALITY_POSTAL_CODES_TABLE = "locality_postal_codes";
    public static final String ID_COLUMN = "id";
    public static final String CODE_COLUMN = "code";
    public static final String NAME_COLUMN = "name";
    public static final String COUNTRY_ID_COLUMN = "country_id";
    public static final String AUTONOMOUS_COMMUNITY_ID_COLUMN = "autonomous_community_id";
    public static final String PROVINCE_ID_COLUMN = "province_id";
    public static final String MUNICIPALITY_ID_COLUMN = "municipality_id";
    public static final String LOCALITY_ID_COLUMN = "locality_id";
    public static final String INE_CODE_COLUMN = "ine_code";
    public static final String CONTROL_DIGIT_COLUMN = "control_digit";
    public static final String OFFICIAL_NAME_COLUMN = "official_name";
    public static final String SEARCH_NAME_COLUMN = "search_name";
    public static final String PARENT_ID_COLUMN = "parent_id";
    public static final String KIND_COLUMN = "kind";
    public static final String POSTAL_CODE_COLUMN = "postal_code";
    public static final String TEXT_COLUMN_DEFINITION = "TEXT";
    public static final int COUNTRY_CODE_LENGTH = 2;
    public static final int COMMUNITY_CODE_LENGTH = 2;
    public static final int PROVINCE_CODE_LENGTH = 2;
    public static final int ADMINISTRATIVE_NAME_LENGTH = 120;
    public static final int MUNICIPALITY_CODE_LENGTH = 5;
    public static final int LOCALITY_CODE_LENGTH = 11;
    public static final int CONTROL_DIGIT_LENGTH = 1;
    public static final int LOCALITY_KIND_LENGTH = 12;
    public static final int POPULATION_NAME_LENGTH = 180;
    public static final boolean NOT_NULLABLE = false;
    public static final boolean UNIQUE = true;

    private GeographySchemaConstant() {
        // no-op
    }
}

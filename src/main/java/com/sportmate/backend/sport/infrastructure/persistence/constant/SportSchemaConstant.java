package com.sportmate.backend.sport.infrastructure.persistence.constant;

/** Defines the fixed sports catalogue schema. */
public final class SportSchemaConstant {

    public static final String SPORTS_TABLE = "sports";
    public static final String CODE_COLUMN = "code";
    public static final String NAME_COLUMN = "name";
    public static final String CATEGORY_COLUMN = "category";
    public static final int CODE_LENGTH = 48;
    public static final int NAME_LENGTH = 100;
    public static final int CATEGORY_LENGTH = 32;

    private SportSchemaConstant() {
        // no-op
    }
}

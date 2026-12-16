package com.sportmate.backend.shared.constant;

/**
 * Defines common persistence mapping constants.
 */
public final class PersistenceConstant {

    public static final String ID_COLUMN = "id";
    public static final String CREATED_AT_COLUMN = "created_at";
    public static final String UPDATED_AT_COLUMN = "updated_at";

    public static final boolean NULLABLE = true;
    public static final boolean NOT_NULLABLE = false;

    private PersistenceConstant() {
        // no-op
    }
}
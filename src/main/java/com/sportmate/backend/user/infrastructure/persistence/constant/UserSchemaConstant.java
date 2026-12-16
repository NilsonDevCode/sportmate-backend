package com.sportmate.backend.user.infrastructure.persistence.constant;

/**
 * Defines the physical schema used by user persistence.
 */
public final class UserSchemaConstant {

    public static final String USERS_TABLE = "users";

    public static final String EMAIL_COLUMN = "email";
    public static final String PASSWORD_HASH_COLUMN = "password_hash";
    public static final String FIRST_NAME_COLUMN = "first_name";
    public static final String LAST_NAME_COLUMN = "last_name";
    public static final String ROLE_COLUMN = "role";
    public static final String MUNICIPAL_ACCESS_STATE_COLUMN = "municipal_access_state";
    public static final String MUNICIPALITY_ID_COLUMN = "municipality_id";
    public static final String LOCALITY_ID_COLUMN = "locality_id";
    public static final String POSTAL_CODE_COLUMN = "postal_code";
    public static final String ENABLED_COLUMN = "enabled";

    public static final String UNIQUE_EMAIL_CONSTRAINT =
            "uq_users_email";

    public static final int EMAIL_LENGTH = 254;
    public static final int PASSWORD_HASH_LENGTH = 255;
    public static final int FIRST_NAME_LENGTH = 100;
    public static final int LAST_NAME_LENGTH = 100;
    public static final int ROLE_LENGTH = 30;
    public static final int MUNICIPAL_ACCESS_STATE_LENGTH = 32;

    private UserSchemaConstant() {
        // no-op
    }
}

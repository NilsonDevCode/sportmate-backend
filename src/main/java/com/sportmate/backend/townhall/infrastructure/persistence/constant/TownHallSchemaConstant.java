package com.sportmate.backend.townhall.infrastructure.persistence.constant;

/** Defines the municipal persistence schema. */
public final class TownHallSchemaConstant {

    public static final String TOWN_HALLS_TABLE = "town_halls";
    public static final String MEMBERSHIPS_TABLE = "town_hall_memberships";
    public static final String ACTIVE_COLUMN = "active";
    public static final String USER_ID_COLUMN = "user_id";
    public static final String MEMBER_ROLE_COLUMN = "member_role";
    public static final String TOWN_HALL_ID_COLUMN = "town_hall_id";
    public static final String MANAGEMENT_SCOPE_COLUMN = "management_scope";
    public static final int MANAGEMENT_SCOPE_LENGTH = 16;
    public static final String UNIQUE_ACTIVE_MUNICIPALITY = "uq_town_halls_active_municipality";
    public static final String UNIQUE_MEMBER_USER = "uq_town_hall_memberships_user";

    private TownHallSchemaConstant() {
        // no-op
    }
}

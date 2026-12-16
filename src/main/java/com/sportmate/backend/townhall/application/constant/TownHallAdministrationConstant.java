package com.sportmate.backend.townhall.application.constant;

/** Municipal administrative and territorial validation messages. */
public final class TownHallAdministrationConstant {

    public static final String HALL_NOT_FOUND = "Town hall not found";
    public static final String HALL_INACTIVE = "Town hall is inactive";
    public static final String STAFF_NOT_FOUND = "Municipal staff not found";
    public static final String INVALID_STAFF = "Invalid municipal staff details";
    public static final String INVALID_SCOPE = "Invalid municipal management scope";
    public static final String OUTSIDE_TERRITORY = "The requested territory is outside the authorized scope";
    public static final String NO_ACCESS = "No active municipal management access";
    public static final String HALL_MISMATCH = "Staff member does not belong to this town hall";
    public static final boolean READ_ONLY_TRANSACTION = true;

    private TownHallAdministrationConstant() {
        // no-op
    }
}

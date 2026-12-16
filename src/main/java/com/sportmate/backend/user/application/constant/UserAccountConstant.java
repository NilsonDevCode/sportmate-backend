package com.sportmate.backend.user.application.constant;

/** Defines common account management validation messages. */
public final class UserAccountConstant {

    public static final String ACCOUNT_UNAVAILABLE_MESSAGE =
            "User account is unavailable";
    public static final String INVALID_CURRENT_PASSWORD_MESSAGE =
            "Current password is incorrect";
    public static final String PASSWORD_UNCHANGED_MESSAGE =
            "New password must differ from current password";
    public static final String ACCOUNT_DELETION_FORBIDDEN_MESSAGE =
            "Only citizens can delete their own account";

    private UserAccountConstant() {
        // no-op
    }
}

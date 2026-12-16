package com.sportmate.backend.user.domain.enumeration;

/** Defines the setup state of a municipal account, not its session authentication state. */
public enum MunicipalAccessStateEnum {
    PASSWORD_CHANGE_REQUIRED,
    MFA_ENROLLMENT_REQUIRED,
    READY
}

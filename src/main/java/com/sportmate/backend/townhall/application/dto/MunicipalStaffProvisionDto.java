package com.sportmate.backend.townhall.application.dto;

/** Returns an initial password once to the trusted local operator. */
public record MunicipalStaffProvisionDto(MunicipalStaffDto staff, String temporaryPassword) {

    private static final String REDACTED = "MunicipalStaffProvisionDto[credentials redacted]";

    @Override
    public String toString() {
        return REDACTED;
    }
}

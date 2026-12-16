package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;

/** Provides the sensitive otpauth URI to be rendered locally in Desktop. */
public record MunicipalEnrollmentDto(String otpAuthUri) {
    @Override
    public String toString() {
        return MunicipalAuthConstant.REDACTED;
    }
}

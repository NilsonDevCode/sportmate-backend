package com.sportmate.backend.auth.application.dto;

import com.sportmate.backend.auth.application.constant.MunicipalAuthConstant;
import com.sportmate.backend.user.domain.enumeration.MunicipalAccessStateEnum;
import java.time.Instant;

/** Returns a restricted, temporary credential, never an access token. */
public record MunicipalChallengeDto(
        String challengeToken,
        Instant expiresAt,
        MunicipalAccessStateEnum state
) {
    @Override
    public String toString() {
        return MunicipalAuthConstant.REDACTED;
    }
}

package com.sportmate.backend.registration.domain.enumeration;

import java.util.Set;

public enum RegistrationStatusEnum {
    CONFIRMED, CANCELLED, PENDING_RECONFIRMATION;

    private static final Set<RegistrationStatusEnum> OCCUPYING = Set.of(CONFIRMED, PENDING_RECONFIRMATION);

    public static Set<RegistrationStatusEnum> occupying() {
        return OCCUPYING;
    }
}

package com.sportmate.backend.registration.presentation.constant;

import com.sportmate.backend.event.presentation.constant.EventApiConstant;

public final class RegistrationApiConstant {

    public static final String REGISTRATION_ENDPOINT = EventApiConstant.DETAIL_ENDPOINT + "/registrations";
    public static final String OWN_REGISTRATION_ENDPOINT = REGISTRATION_ENDPOINT + "/me";
    public static final String RECONFIRM_ENDPOINT = OWN_REGISTRATION_ENDPOINT + "/reconfirmation";
    public static final String PARTICIPANTS_ENDPOINT = EventApiConstant.DETAIL_ENDPOINT + "/participants";
    public static final String REGISTRATION_ID = "registrationId";
    public static final String ACTIVE_PARTICIPANTS_ENDPOINT = PARTICIPANTS_ENDPOINT + "/active";
    public static final String EXPEL_PARTICIPANT_ENDPOINT = PARTICIPANTS_ENDPOINT + "/{registrationId}";
    public static final String OWN_LIST_ENDPOINT = "/api/v1/registrations/me";

    private RegistrationApiConstant() {
        // no-op
    }
}

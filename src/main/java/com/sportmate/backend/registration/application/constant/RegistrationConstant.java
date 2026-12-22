package com.sportmate.backend.registration.application.constant;

public final class RegistrationConstant {

    public static final String PARTICIPANT_NOT_FOUND = "Participant not found in this event";
    public static final String EXPELLED = "User was removed from this event by its organizer";
    public static final String FULL = "Event has no available places";
    public static final String DUPLICATE = "User is already registered";
    public static final String NOT_REGISTERED = "User has no active registration";
    public static final String ORGANIZER_CANNOT_LEAVE = "Organizer must cancel the event instead";

    public static final String STALE_RECONFIRMATION = "Reconfirmation is missing or outdated; reload the registration";

    private RegistrationConstant() {
        // no-op
    }
}

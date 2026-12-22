package com.sportmate.backend.notification.application.constant;

public final class NotificationConstant {

    public static final int INSTALLATION_ID_MAX_LENGTH = 128;
    public static final int PUSH_BATCH_SIZE = 20;
    public static final int CONNECT_TIMEOUT_MILLIS = 10000;
    public static final int READ_TIMEOUT_MILLIS = 10000;
    public static final long LEASE_SECONDS = 300L;
    public static final long RETRY_SECONDS = 300L;
    public static final String PUSH_DELAY = "60000";
    public static final String PUSH_ENABLED = "sportmate.push.enabled";
    public static final String PUSH_PROJECT = "${sportmate.push.project-id}";
    public static final String NON_TEST_PROFILE = "!test";
    public static final String ENABLED = "true";
    public static final String FCM_APP = "sportmate-push";
    public static final String SYNC_KEY = "sync";
    public static final String SYNC_VALUE = "notifications";
    public static final String PARTICIPANT_EXPELLED_REASON = "The organizer removed your registration from this event";
    public static final String NOT_FOUND = "Notification not found";
    public static final String APP_DESTROY_METHOD = "delete";
    public static final String DEVICE_REDACTED = "NotificationDevice[redacted]";
    public static final String INVALID_INSTALLATION_ID = "Invalid notification installation ID";
    public static final String PUSH_FAILURE = "Push delivery failed; retry scheduled";

    private NotificationConstant() {
        // no-op
    }
}

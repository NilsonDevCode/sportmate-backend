package com.sportmate.backend.notification.presentation.constant;

public final class NotificationApiConstant {

    public static final String BASE_PATH = "/api/v1/notifications";
    public static final String NOTIFICATION_ID = "notificationId";
    public static final String READ_PATH = BASE_PATH + "/{notificationId}/read";
    public static final String DEVICE_PATH = BASE_PATH + "/device";

    private NotificationApiConstant() {
        // no-op
    }
}

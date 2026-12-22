package com.sportmate.backend.notification.presentation.constant;

public final class NotificationApiConstant {

    public static final String BASE_PATH = "/api/v1/notifications";
    public static final String NOTIFICATION_ID = "notificationId";
    public static final String FILTER_PARAM = "filter";
    public static final String DETAIL_PATH = BASE_PATH + "/{notificationId}";
    public static final String READ_PATH = DETAIL_PATH + "/read";
    public static final String MARK_ALL_READ_PATH = BASE_PATH + "/read-all";
    public static final String DELETE_READ_PATH = BASE_PATH + "/read";
    public static final String UNREAD_COUNT_PATH = BASE_PATH + "/unread-count";
    public static final String DEVICE_PATH = BASE_PATH + "/device";

    private NotificationApiConstant() {
        // no-op
    }
}

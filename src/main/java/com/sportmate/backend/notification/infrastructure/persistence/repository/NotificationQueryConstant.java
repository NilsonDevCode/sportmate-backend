package com.sportmate.backend.notification.infrastructure.persistence.repository;

final class NotificationQueryConstant {

    static final String INSERT = """
            INSERT INTO notifications(id,user_id,event_id,type,title,reason,previous_starts_at,starts_at,
                event_revision,created_at,push_due_at) VALUES (?,?,?,?,?,?,?,?,?,?,?)
            """;
    static final String VISIBLE = """
            WITH visible AS (
                SELECT id,event_id,type,title,reason,previous_starts_at,starts_at,event_revision,created_at,read_at
                FROM notifications WHERE user_id = ?
            """;
    static final String TOTALS = """
            ), totals AS (
                SELECT count(*) FILTER (WHERE TRUE
            """;
    static final String PAGE_START = """
            ) AS total_elements, count(*) FILTER (WHERE read_at IS NULL) AS unread_count FROM visible
            ), inbox_page AS (SELECT * FROM visible WHERE TRUE
            """;
    static final String PAGE_END = " " + """
            ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?)
            SELECT p.*,t.total_elements,t.unread_count FROM totals t LEFT JOIN inbox_page p ON TRUE
            ORDER BY p.created_at DESC,p.id DESC
            """;
    static final String TOTAL_ELEMENTS = "total_elements";
    static final String UNREAD_COUNT = "unread_count";
    static final String LEGACY_TYPES = " AND type IN ('EVENT_CHANGED', 'EVENT_CANCELLED')";
    static final String READ_ONLY = " AND read_at IS NOT NULL";
    static final String UNREAD_ONLY = " AND read_at IS NULL";
    static final String ALL = "";
    static final String COUNT = "SELECT count(*) FROM notifications WHERE user_id = ?";
    static final String UNREAD = COUNT + UNREAD_ONLY;
    static final String MARK_ALL_READ = "UPDATE notifications SET read_at = ? WHERE user_id = ?" + UNREAD_ONLY;
    static final String DELETE_ONE = "DELETE FROM notifications WHERE id = ? AND user_id = ?";
    static final String DELETE_READ = "DELETE FROM notifications WHERE user_id = ?" + READ_ONLY;
    static final String MARK_READ = "UPDATE notifications SET read_at = COALESCE(read_at, ?) WHERE id = ? AND user_id = ?";
    static final String ID = "id";
    static final String USER_ID = "user_id";
    static final String EVENT_ID = "event_id";
    static final String TYPE = "type";
    static final String TITLE = "title";
    static final String REASON = "reason";
    static final String PREVIOUS_START = "previous_starts_at";
    static final String START = "starts_at";
    static final String REVISION = "event_revision";
    static final String CREATED = "created_at";
    static final String READ = "read_at";

    private NotificationQueryConstant() {
        // no-op
    }
}

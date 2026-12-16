package com.sportmate.backend.notification.infrastructure.persistence.repository;

final class NotificationQueryConstant {

    static final String INSERT = """
            INSERT INTO notifications(id,user_id,event_id,type,title,reason,previous_starts_at,starts_at,
                event_revision,created_at,push_due_at) VALUES (?,?,?,?,?,?,?,?,?,?,?)
            """;
    static final String LIST = """
            SELECT id,event_id,type,title,reason,previous_starts_at,starts_at,event_revision,created_at,read_at
            FROM notifications WHERE user_id = ? ORDER BY created_at DESC,id DESC LIMIT ? OFFSET ?
            """;
    static final String COUNT = "SELECT count(*) FROM notifications WHERE user_id = ?";
    static final String UNREAD = COUNT + " AND read_at IS NULL";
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

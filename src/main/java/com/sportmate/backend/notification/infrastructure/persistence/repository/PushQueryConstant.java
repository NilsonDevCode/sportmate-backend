package com.sportmate.backend.notification.infrastructure.persistence.repository;

final class PushQueryConstant {

    static final String DETACH = "DELETE FROM notification_devices WHERE installation_id = ? AND session_id <> ?";
    static final String UPSERT = """
            INSERT INTO notification_devices(session_id,user_id,installation_id,updated_at) VALUES (?,?,?,?)
            ON CONFLICT(session_id) DO UPDATE SET user_id = excluded.user_id, installation_id = excluded.installation_id, updated_at = excluded.updated_at
            """;
    static final String REMOVE = "DELETE FROM notification_devices WHERE user_id = ? AND session_id = ?";
    static final String REMOVE_UNREGISTERED = REMOVE + " AND installation_id = ?";
    static final String ACTIVE_SESSIONS = """
            SELECT d.session_id,d.installation_id FROM notification_devices d JOIN users u ON u.id = d.user_id
            WHERE d.user_id = ? AND u.enabled AND u.role = 'CITIZEN' AND EXISTS (
                SELECT 1 FROM refresh_tokens r WHERE r.user_id = d.user_id AND r.session_id = d.session_id
                AND r.issued_role = 'CITIZEN' AND r.consumed_at IS NULL AND r.revoked_at IS NULL AND r.expires_at > ?)
            ORDER BY d.session_id
            """;
    static final String CLEAN_INACTIVE = """
            DELETE FROM notification_devices d WHERE NOT EXISTS (
                SELECT 1 FROM refresh_tokens r JOIN users u ON u.id = r.user_id
                WHERE r.user_id = d.user_id AND r.session_id = d.session_id AND u.enabled AND u.role = 'CITIZEN'
                    AND r.issued_role = 'CITIZEN' AND r.consumed_at IS NULL AND r.revoked_at IS NULL AND r.expires_at > ?)
            """;
    static final String CLAIM = """
            UPDATE notifications n SET push_claim = ?, push_due_at = ? WHERE n.id = (
                SELECT id FROM notifications WHERE push_completed_at IS NULL AND push_due_at <= ?
                ORDER BY push_due_at,id LIMIT 1 FOR UPDATE SKIP LOCKED)
            RETURNING n.id,n.user_id
            """;
    static final String COMPLETE = """
            UPDATE notifications SET push_completed_at = ?, push_claim = NULL WHERE id = ? AND push_claim = ?
            """;
    static final String RETRY = """
            UPDATE notifications SET push_due_at = ?, push_claim = NULL WHERE id = ? AND push_claim = ?
            """;
    static final String SESSION_ID = "session_id";
    static final String INSTALLATION_ID = "installation_id";

    private PushQueryConstant() {
        // no-op
    }
}

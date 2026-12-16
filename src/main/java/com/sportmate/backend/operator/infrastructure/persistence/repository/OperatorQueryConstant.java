package com.sportmate.backend.operator.infrastructure.persistence.repository;

final class OperatorQueryConstant {

    static final String INSERT_AUDIT = """
            INSERT INTO operator_audit (id, actor, action, target_id, outcome, occurred_at)
            VALUES (?, ?, ?, ?, ?, ?)
            """;
    static final String LIST_AUDIT = """
            SELECT id, actor, action, target_id, outcome, occurred_at
            FROM operator_audit ORDER BY occurred_at DESC, id LIMIT ? OFFSET ?
            """;
    static final String LIST_USERS = """
            SELECT u.id, u.email, u.first_name, u.last_name, u.role, u.enabled, m.town_hall_id
            FROM users u LEFT JOIN town_hall_memberships m ON m.user_id = u.id
            WHERE strpos(lower(u.email), lower(?)) > 0 OR ? = ''
            ORDER BY u.email, u.id LIMIT ? OFFSET ?
            """;
    static final String FIND_MUNICIPALITIES = """
            SELECT m.id, m.official_name, p.name AS province
            FROM municipalities m JOIN provinces p ON p.id = m.province_id
            WHERE strpos(lower(m.official_name), lower(?)) > 0
            ORDER BY m.official_name, m.id LIMIT ?
            """;
    static final String STATISTICS = """
            SELECT
              (SELECT count(*) FROM users WHERE role = 'CITIZEN') AS citizens,
              (SELECT count(*) FROM users WHERE role = 'MUNICIPAL_ADMIN') AS municipal_admins,
              (SELECT count(*) FROM users WHERE enabled) AS enabled_accounts,
              (SELECT count(*) FROM town_halls WHERE active) AS active_town_halls,
              (SELECT count(*) FROM sports) AS sports,
              (SELECT count(*) FROM events WHERE status = 'PUBLISHED' AND starts_at > ?) AS upcoming_events,
              (SELECT count(*) FROM event_registrations r JOIN events e ON e.id = r.event_id
                  WHERE e.status = 'PUBLISHED' AND e.starts_at > ?
                  AND r.status IN ('CONFIRMED', 'PENDING_RECONFIRMATION')) AS upcoming_registrations,
              (SELECT count(*) FROM event_registrations r JOIN events e ON e.id = r.event_id
                  WHERE e.status = 'PUBLISHED' AND e.starts_at > ?
                  AND r.status = 'PENDING_RECONFIRMATION') AS pending_reconfirmations,
              (SELECT count(DISTINCT t.session_id) FROM refresh_tokens t JOIN users u ON u.id = t.user_id
                  WHERE t.revoked_at IS NULL AND t.consumed_at IS NULL AND t.expires_at > ?
                  AND u.enabled AND t.issued_role = u.role
                  AND (u.role = 'CITIZEN' OR (u.municipal_access_state = 'READY' AND EXISTS (
                      SELECT 1 FROM town_hall_memberships m JOIN town_halls h ON h.id = m.town_hall_id
                      WHERE m.user_id = u.id AND h.active)))) AS active_sessions,
              (SELECT count(*) FROM notifications WHERE push_completed_at IS NULL) AS pending_push_notifications
            """;
    static final String ID = "id";
    static final String ACTOR = "actor";
    static final String ACTION = "action";
    static final String TARGET_ID = "target_id";
    static final String OUTCOME = "outcome";
    static final String OCCURRED_AT = "occurred_at";
    static final String EMAIL = "email";
    static final String FIRST_NAME = "first_name";
    static final String LAST_NAME = "last_name";
    static final String ROLE = "role";
    static final String ENABLED = "enabled";
    static final String HALL_ID = "town_hall_id";
    static final String OFFICIAL_NAME = "official_name";
    static final String PROVINCE = "province";
    static final String CITIZENS = "citizens";
    static final String MUNICIPAL_ADMINS = "municipal_admins";
    static final String ENABLED_ACCOUNTS = "enabled_accounts";
    static final String ACTIVE_HALLS = "active_town_halls";
    static final String SPORTS = "sports";
    static final String UPCOMING_EVENTS = "upcoming_events";
    static final String UPCOMING_REGISTRATIONS = "upcoming_registrations";
    static final String PENDING_RECONFIRMATIONS = "pending_reconfirmations";
    static final String ACTIVE_SESSIONS = "active_sessions";
    static final String PENDING_PUSH = "pending_push_notifications";

    private OperatorQueryConstant() {
        // no-op
    }
}

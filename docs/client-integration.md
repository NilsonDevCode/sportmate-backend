# SportMate — Client integration guide

Contract: [OpenAPI 3.1](openapi.json). This document complements the JSON contract; the backend remains the source of truth. No credentials in example files, URLs, logs or Git.

## Authentication and session lifecycle

- Android: `POST /api/v1/auth/register` or `/login`. Registration requires the same password in `password` and `passwordConfirmation`, and a municipality. Locality and postal code are optional, but validated against the catalogue.
- Desktop: `POST /api/v1/auth/municipal/login`. The response is a restricted `challengeToken`, `expiresAt`, and `state`, not a JWT. For `PASSWORD_CHANGE_REQUIRED`, send the token and both new-password fields to `/change-initial-password` (under `/api/v1/auth/municipal`), then replace the challenge with the returned one. For `MFA_ENROLLMENT_REQUIRED`, request `/mfa/enrollment`, render `otpAuthUri` locally as a QR and enter the six-digit code at `/mfa/verify`. For `READY`, proceed directly to `/mfa/verify`. A normal token pair is returned only after verification. Never persist or log the enrollment URI, temporary password or challenge. MFA reset is operator-only.
- Access token: use `Authorization: Bearer <access-token>`; 15-minute configured lifetime, subject to session expiry. Refresh token: 30-day absolute session lifetime, rotation. Serialize refresh requests per session; store the new pair atomically, never retry a consumed refresh token. Use OS-backed secure storage where available. On invalid/revoked session, clear local credentials and return to login. Logout with the refresh token or revoke all via `/auth/logout-all`. A password change revokes sessions.
- Read actual `accessTokenExpiresAt` and `refreshTokenExpiresAt`. Do not calculate authorization solely from client clocks or role claims.

## Desktop context and Android discovery

After MFA, call `GET /api/v1/town-halls/me`. `managementScope=MUNICIPALITY` exposes the municipality and its locality options. `LOCALITY` returns only the assigned locality; omit the global selector and fix the locality when creating events. Same application and screen components, different state. The API validates the territory regardless of UI. Operator operations are never available from either application.

Android starts with the citizen's preferred geographical filter (not an authorization restriction). Browse with `GET /api/v1/events` and optional filters; use `PRIVATE`, `MUNICIPAL`, or omit `organizerType` for both. Geographic catalogue endpoints are public to support registration; sports and event endpoints need a session. Events use zero-based pages; default 50, maximum 100 for event/registration/notification pages. Geography search defaults to 20. Search `from` is inclusive, `to` exclusive; send ISO-8601 instants. Results from municipal accounts are always restricted to their own hall and allowed territory. Postal matching uses actual locality associations, not a guessed mapping.

## Events and availability

Load the read-only sports catalogue once. Filter by category and by accent-insensitive, case-insensitive name locally in Kotlin; select a `sportId`, never the free-text query. Use `GET /api/v1/geography/...` for valid territory IDs. The form uses `sportId`, `municipalityId`, `localityId`, `title`, `description`, `mapsUrl`, `capacity`, `startsAt`. For a rescheduling affecting participants, also send `changeReason`. Example (synthetic link, date must be in the future at request time):

```json
{
  "sportId": 1,
  "municipalityId": 3065,
  "localityId": 3065000400,
  "title": "Partido amistoso",
  "description": "Fútbol indoor",
  "mapsUrl": "https://www.google.com/maps/search/?api=1&query=El+Altet",
  "capacity": 10,
  "startsAt": "2030-01-20T16:00:00Z"
}
```

Format dates for the event's `location.zoneId`; handle daylight saving gaps and overlaps when converting local date/time to an instant. Open validated Maps URL externally in Android or Desktop. URL validation is not geographical verification. No Maps SDK is required. Organizer and scope derive from authentication; never send a role to grant permissions.

Use `POST /events` to publish and `PUT /events/{eventId}?revision=<event.revision>` to edit (all paths under `/api/v1`). On a conflict, reload detail before retrying. Capacity cannot drop below occupied places. A citizen organizer consumes one place automatically; municipal staff do not register with their staff account. `POST /events/{eventId}/registrations` registers; `DELETE /events/{eventId}/registrations/me` cancels. Refresh the detail on conflict: the server serializes capacity updates. Do not retry blindly or optimistically claim a place before the server confirms it. Organizer-only participant list. Cancellation uses a required `reason` and releases registrations.

## Notifications and reconfirmation

`GET /notifications` returns `content`, `page`, `totalElements`, `unreadCount` (not the same wrapper as events). Mark a notification read with `PUT /notifications/{notificationId}/read`. `CONFIRMED` and `PENDING_RECONFIRMATION` reserve a place; `CANCELLED` does not. Reconfirm with `POST /events/{eventId}/registrations/me/reconfirmation?revision=<reconfirmationRevision>`; use the pending registration revision, not a revision from a subsequent harmless title edit. On stale revision, refresh. Reconfirmations expire at event start; cancellation or expiry frees the reserved place. Firebase sends a generic sync hint, not private event details. Bind a Firebase installation ID to the current session via `PUT /notifications/device` with `installationId`; unbind with `DELETE /notifications/device`. Delivery is optional and requires real Android/FCM setup; inbox sync works without it. On logout/account change, discard old local notifications and credentials.

## Errors and state

Response model: `status`, `code`, `message`, `invalidFields`. Treat 400 as invalid input, 401 as missing/invalid authentication (or invalid credentials depending on route), 403 as denied action, 404 as missing resource, 409 as a business conflict, 429 as throttling; honor `Retry-After` when supplied. Never display raw stack traces or credentials. Use one immutable UI state per screen, explicit loading/empty/error/success states, lifecycle-aware collection on Android, and cancel obsolete search requests. Keep Kotlin DTOs separate from domain/UI models. Do not log request/response bodies of authentication routes.


## F17 — Inbox and participant management

The existing routes and JSON shapes are preserved for deployed clients. New clients must opt in to the complete notification contract using an explicit filter. The inbox remains citizen-only, as before; no municipal inbox is added by this phase.

| Method and path (relative to `/api/v1`) | Contract |
| --- | --- |
| `GET /notifications?filter=ALL&page=0&size=50` | Complete own inbox, including `PARTICIPANT_EXPELLED`. `READ` and `UNREAD` filter by `readAt`. `totalElements` is the filtered total, `unreadCount` is the complete unread count. |
| `GET /notifications/unread-count` | `{ "unreadCount": 0 }` (example). |
| `PUT /notifications/{notificationId}/read` | 204; preserves original `readAt` if already read. |
| `PUT /notifications/read-all` | 204; marks current unread notifications as read. |
| `DELETE /notifications/{notificationId}` | 204; 404 for absent or foreign ID. |
| `DELETE /notifications/read` | 204; deletes read notifications only. |
| `GET /events/{eventId}/participants/active?page=0&size=50` | Authorized organizer only. Active participant list, with `registrationId`, `firstName`, `lastName`, `municipalityName`, `localityName`, `status`, `canExpel`. Municipality and locality are current profile names, nullable when unavailable. No user ID, email, phone, postcode or address in this new response. |
| `DELETE /events/{eventId}/participants/{registrationId}` | Authorized organizer only. 204; 403 if not authorized, 404 if event/participant absent, 409 if the event is closed, organizer targets self or registration is not active. Repeating a completed expulsion is safe while the registration and authority still exist. |

Legacy `GET /notifications` without `filter` returns only `EVENT_CHANGED` and `EVENT_CANCELLED`, and legacy totals exclude the new type. This prevents strict older enum decoders from failing. An expelled citizen on an old client will not see the new notification until updating; the stored notification is available with explicit `filter=ALL` or `UNREAD`. The new unread-count endpoint always counts the entire inbox. Update Android to send `filter` on every page and handle `PARTICIPANT_EXPELLED` as its own display type; the event itself remains active. A stale `EVENT_CHANGED` notification must not permit reconfirmation after an expulsion: consult current registration and handle HTTP 409. Bulk read/delete operations apply to the entire own inbox, not just the current filter or page. Refresh after mutations and on FCM sync; invalidate old pagination and account-bound state on session change.

Legacy `GET /events/{eventId}/participants` and registration statuses remain unchanged. New Android organizers and Desktop administrators use the active route and send `registrationId` (not citizen user ID) to expel. Hide the expulsion action if `canExpel=false`; server-side checks remain authoritative. Refresh participants, registration state and event occupancy on success or conflict. Expulsion cancels the registration and prohibits that account from rejoining the same event, even after deleting the notification. Ordinary voluntary cancellation still permits re-registration. The organizer is not removable. The old registration response continues to expose `CANCELLED`; an expelled citizen attempting to join receives HTTP 409 and a message explaining removal. No reinstatement endpoint is added.

Flyway V19 creates `participant_expulsions`, an append-only successful-expulsion audit and registration-specific guard, and expands the notification type constraint. It stores opaque actor/participant/event/registration IDs, previous status and timestamp, not names or contact data. It has no cascade to notifications or accounts; define audit retention/privacy policy before institutional use. Operator CLI audit is unchanged; rejected attempts are not recorded in this new table. Removing a notification also removes its pending push row. An already claimed delivery may still send a generic sync hint; completion/retry cannot recreate a deleted row. Expulsion, audit, cancellation and persistent notification commit atomically under the existing event lock. No extra storage or dependency is required on clients to manage authoritative notification state.

Deploy the updated REST service and the maintenance job from the same tested image; the job shares notification types and schema. Validate the new schema and both clients in a non-production environment first. Never edit applied migrations or reset production data. Reverting the old image after V19 and new notifications requires a specific compatibility review; do not blindly downgrade the schema or discard audit rows.


## F18 — Event lifecycle and organizer history

- Create/update: supply `startsAt` and `endsAt` as UTC ISO-8601 instants; end must be strictly after start. Both are returned in event responses. Existing events receive a one-hour duration in V20 (migration assumption, review before production).
- `GET /api/v1/events`: citizen discovery defaults to upcoming published events. Municipal listing defaults to active events. Use `status=PUBLISHED` or `status=IN_PROGRESS` for separate tabs.
- `GET /api/v1/events/own`: organizer active events by default; `GET /api/v1/events/history` for completed/cancelled organizer history. Use `status=COMPLETED` or `status=CANCELLED` explicitly for each history tab. The latter is not a participant's personal activity history.
- Filters apply before pagination; `descending=true` reverses order (history defaults to descending); `from` inclusive and `to` exclusive filter event start times. Clients must use server totals.
- `DELETE /api/v1/events/{eventId}` deletes one historical event. `POST /api/v1/events/history/bulk-delete` accepts `{"eventIds":["<uuid>"]}` (1–100 distinct IDs).
- `POST /api/v1/events/history/clear` accepts `{"scope":"COMPLETED"}`, `{"scope":"CANCELLED"}` or `{"scope":"ALL"}`. Confirm with user before sending; all matching authorized events are deleted in one transaction, irrespective of pagination. No matching events is success. All delete operations return 204; refresh the lists on success. Published or in-progress events cannot be deleted. No participant can delete someone else's event.
- Notifications are retained; use `navigable` to disable event navigation, and handle 404 if an event disappears after the notification was loaded.
- Desktop and Android must update DTOs, filters and controls before using the new production contract.
- Local scheduling refreshes lifecycle every 60 seconds when the existing scheduling profile is active. The Cloud Run maintenance job refreshes lifecycle on each invocation; Cloud Scheduler remains PAUSED until separately authorized. On-demand queries also refresh states.

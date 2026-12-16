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

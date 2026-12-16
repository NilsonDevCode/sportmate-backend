# F14 — Quality review and release checklist

## Evidence and scope

Baseline reported by the developer on 16 December 2026: 263 tests passed, zero failures/errors/skips, `BUILD SUCCESS`. Review performed on the available source snapshots and complete-file change sets through F13, not a live checkout of the Windows repository. The tests in this phase are new and must run locally; this is not an independent security audit. Some initial F5 classes/configuration were not supplied in a complete snapshot (the login shape is supported by its tests). No claim of exhaustive hardcode removal or full test coverage.

## Reviewed behavior

| Area | Evidence in source | Assessment |
|---|---|---|
| HTTP authorization | `SecurityConfiguration` explicitly allows known methods/routes and denies other requests | Keep; test the complete route set against OpenAPI. |
| Credentials | `PasswordPolicy`, `AuthSessionService`, `JwtSessionValidator`, `MunicipalChallengeService` | BCrypt byte limit, rotation, account/session checks and restricted MFA challenge are implemented. The current 8-character minimum is the agreed MVP policy, not a claim of compliance with a security standard; reassess before public production. |
| Municipal isolation | `EventAccessService`, `EventQueryService`, `MunicipalTerritoryService` | Reads and writes enforce own institution and locality; context is not trusted from UI. |
| Concurrency | `RegistrationCommandService`, `EventCommandService`, event locks and unique registrations | Preserve locking and transactions; existing concurrency tests must still pass. |
| Reconfirmation | `EventNotificationService`, `RegistrationCommandService`, `ReconfirmationExpiryService` | Pending revision is tracked independently; notifications and registration changes are transactional. |
| Maps | `GoogleMapsLinkValidator` | HTTPS allowlist, path checks, no backend fetch; short-link final destination and physical venue are not verified. |
| Push | `PushDeliveryService`, `PushRepository`, `FirebasePushTransport` | Optional persistent delivery with generic sync hint; actual Firebase delivery, installation lifecycle and failure handling require Android integration. |
| CLI | `OperatorRunner`, `OperatorAuditService`, `application-operator.properties` | Non-web mode, audit success atomic with mutation, audit failures recorded separately; interactive terminal smoke test still needed. |
| Maintainability | Source sets show modules, constructor injection, constants, explicit imports | Preserve tested architecture. No blanket rewrite. Further review of unchanged files, naming and literal usage requires actual repository. |

## Findings and follow-up

1. Deployment blocker: `@Scheduled` jobs for push, expiry and credential cleanup cannot be relied on while Cloud Run scales to zero or has request-only CPU. F15 must choose a reliable execution strategy and account for costs; no public unauthenticated maintenance endpoint.
2. Deployment blocker: IP throttling currently uses `request.getRemoteAddr()`. Validate the effective client address behind Cloud Run's trusted proxy and prevent forged forwarded headers; otherwise shared proxy IPs may cause incorrect throttling. Verify request size limits, secrets, TLS and log redaction in deployed configuration.
3. Performance: `EventMapper.toDto` performs occupancy, organizer and location queries per event; municipal list operations also acquire a hall lock. Correctness is prioritized in MVP. Measure query count and latency with representative data before broad public usage; optimize projections or read paths if measurements justify it.
4. FCM: credentials are not required for local tests. Generic sync hints can be duplicated; do not treat a push as guaranteed delivery. Verify live FID binding and rotation, device account switching, revocation and retries against the actual Android SDK.
5. Data and security: review retention of historical events, read notifications, consumed refresh tokens and audit before public deployment; user-authored text may contain personal data even after foreign-key anonymization. Audit is not tamper-proof against database administrators. Do not use a shared production DB account unnecessarily. Protect and back up the RSA keystore and AES key independently.
6. Documentation: static OpenAPI is kept out of the public API; new tests compare its route set, DTO fields and enum names against the real Spring context/classes. Constraints, nullability, error cases and full wire payloads still need client integration tests; Swagger is a local viewer, not a new exposed route.

## Exit criteria

- [ ] F13 merged into main and branch created from main.
- [ ] `git status -sb`, inspect changed files; ensure `.env`, keystore and credentials are ignored and untracked.
- [ ] `mvnw.cmd clean verify` with Docker: baseline 263 + 3 new tests = 266 expected; zero failures/errors/skips.
- [ ] Open local Swagger viewer; inspect auth, municipal context, event, registration and notification contracts.
- [ ] Run the operator JAR in a real local terminal with the existing local database and `.env`. Use options 2, 13, 14 (page 0) and 0; listing creates normal audit entries. Do not create real accounts or display secrets in logs. Verify expected menu, clean exit, no HTTP server.
- [ ] Verify `git diff --check`, review actual changed files before commit. No production secrets.
- [ ] Merge fast-forward only after local validation. F15 handles deployment-specific blockers; real client end-to-end testing remains for the Android/Desktop projects.

# SportMate — Development standards

Project conventions agreed from the SDOS Kotlin Code Style Guide, adapted to Java for the backend. This is the project's own operational summary, not a claim of reproducing the entire original external guide.

- English identifiers, UpperCamelCase types, lowerCamelCase methods and fields, singular lowercase packages. Use meaningful suffixes (`Dto`, `Mapper`, `Enum`, `Constant`, `Service`, `Repository`, `UseCase` where applicable). Boolean names describe a predicate. No wildcard imports; explicit, sorted imports. Four spaces and UTF-8. Avoid Lombok and generated getters as a substitute for clear contracts.
- No unexplained literals: named constants for lengths, routes, messages, query parameters, schema names, regular expressions, limits and defaults; reuse shared constants when they have the same meaning. Flyway migrations intentionally contain SQL schema/seed literals. Avoid artificial constants for null and enum references. No new hardcoded secrets or local filesystem paths.
- SOLID, SRP, DRY, KISS, YAGNI: small cohesive services, constructor injection, no duplicated business authorization, no unnecessary layers. Keep methods short where practical; split by responsibility rather than arbitrary line count. Keep DTOs separate from JPA entities. Explicit transactional boundaries for mutations, deterministic lock order and database constraints for invariants.
- Security: explicit allowlist; deny unknown endpoints. No role, territory or organizer identity trusted from the client. Never log passwords, tokens, challenge, enrollment URI, encryption keys or database credentials. Do not use production data in tests.
- Database: immutable applied Flyway migrations; new version for changes. PostgreSQL integration and concurrency tests run with Testcontainers. `mvnw.cmd clean verify` before merge. Changes to HTTP contracts must update `docs/openapi.json` and corresponding tests.
- Git: feature branch, full-file changes, validation, one coherent commit, fast-forward merge into main. Do not commit .env or key material. No unrequested infrastructure or dependencies.

These rules require code review. The documentation drift tests verify API routes, record property names and enum values; they are not a comprehensive static linter or a SOLID certification.

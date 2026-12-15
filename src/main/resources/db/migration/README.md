# Database migrations

Flyway manages the SportMate database schema.

## Conventions

- Use versioned SQL migrations.
- Use English names.
- Use snake_case for tables and columns.
- Never modify migrations already applied to shared environments.
- Never create business tables manually.
- Validate migrations using PostgreSQL and Testcontainers.

## Naming

V1__create_geography_tables.sql
V2__create_user_tables.sql
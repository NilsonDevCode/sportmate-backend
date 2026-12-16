# SportMate Backend

Java 25 · Spring Boot 4.2.0 · PostgreSQL · Flyway · Spring Security · Docker · Testcontainers

[English](#english) | [Español](#español)

## English

SportMate is an end-to-end portfolio project for creating, discovering and joining sports events. A single modular backend serves two planned Kotlin clients: native Android for citizens and Compose Desktop for municipal staff. The trusted platform operator uses a local Java CLI, not an administrative HTTP API.

### Features

- Nationwide Spanish geographical catalogue and a fixed, read-only catalogue of 69 sports in 13 categories.
- Citizen accounts, JWT RS256, rotating opaque refresh tokens, revocation, BCrypt and credential-attempt throttling.
- Municipal first-access password change and QR/TOTP MFA, municipality/locality scoped administration.
- Private and municipal events, Google Maps links, concurrent capacity control, attendance reconfirmation and persisted notifications.
- Optional Firebase Cloud Messaging, paginated and filtered event discovery, operator console and persistent audit.

### Architecture

```mermaid
flowchart TD
  A[Android citizen client - planned] --> R[Spring Boot REST API]
  D[Compose Desktop municipal client - planned] --> R
  R --> S[Authentication and authorization]
  R --> B[Business modules]
  O[Trusted local Java operator CLI] --> B
  S --> P[(PostgreSQL)]
  B --> P
  B --> F[Optional Firebase Cloud Messaging]
```

Modular monolith: `auth`, `user`, `geography`, `townhall`, `sport`, `event`, `registration`, `notification`, `operator`. Domain, application, infrastructure and presentation responsibilities are separated where useful. JPA/JDBC with Flyway and explicit transactions; concurrency and scope checks are server-side.

### Local setup (Windows)

Use Java 25, Git, Docker Desktop and the Maven Wrapper. From repository root, configure the local ignored `.env` using `.env.example`, preserving the existing local RSA PKCS12 keystore and AES MFA encryption key. Do not reuse example values as production secrets. If creating a new environment, generate a fresh external RSA keystore and 32-byte random Base64 AES key; follow the existing environment property names. Never place secrets inside the repository. Start the existing PostgreSQL Compose service, then validate and run:

```powershell
docker compose up -d
.\mvnw.cmd clean verify
.\mvnw.cmd spring-boot:run
```

API default: `http://localhost:8080`. `clean verify` runs tests with an isolated Testcontainers database, not production. Baseline F13: 263 successful tests; F14 adds three contract tests (266 expected, pending local validation). Push delivery defaults to disabled; real FCM configuration belongs to deployment/client integration.

### Operator mode

After `clean verify`, open a real PowerShell terminal from repository root with the local `.env` configured:

```powershell
java -jar target\sportmate-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=operator --spring.main.web-application-type=none --sportmate.push.enabled=false
```

Only trusted infrastructure access may run this mode. It manages municipalities, staff, credential resets, users, sessions, statistics and audit without listening for HTTP requests.

### Documentation and testing

- [REST OpenAPI contract](docs/openapi.json) — 38 operations, authentication, request/response schemas and query parameters.
- [Android/Desktop client integration](docs/client-integration.md).
- [Code standards](docs/code-style.md).
- [F14 review and outstanding release checks](docs/F14-review.md).

Local Swagger UI viewer (Docker, no public API documentation endpoint; viewing only):

```powershell
docker run --rm -p 127.0.0.1:8081:8080 -e SWAGGER_JSON=/docs/openapi.json -e SUPPORTED_SUBMIT_METHODS=[] -e VALIDATOR_URL=none --mount "type=bind,source=$($PWD.Path)\docs,target=/docs,readonly" docker.swagger.io/swaggerapi/swagger-ui
```

Open `http://localhost:8081` in your browser. The image must be available locally or downloaded; do not enter real credentials. The contract is versioned independently of the HTTP runtime; the F14 tests check routes, record fields and enum values. Use the actual API/test client to validate requests. Git workflow: feature branch, `clean verify`, one coherent commit, fast-forward merge.

Deployment target: Cloud Run, Neon PostgreSQL, optional FCM, HTTPS without a custom domain. Deployment, real clients and full end-to-end validation are planned, not claimed as completed. Free-tier usage is a goal, not a cost guarantee.

---

## Español

SportMate es un proyecto de portfolio end-to-end para crear, descubrir y participar en eventos deportivos. Un backend modular común dará servicio a dos clientes Kotlin previstos: Android nativo para ciudadanos y Compose Desktop para trabajadores municipales. El operador de la plataforma utiliza una consola Java local sin API HTTP administrativa.

### Funcionalidades

- Catálogo geográfico de España y catálogo fijo de 69 deportes agrupados en 13 categorías.
- Registro ciudadano, JWT RS256, refresh tokens opacos con rotación y revocación, BCrypt y limitación de intentos.
- Primer acceso municipal con cambio obligatorio de contraseña y MFA TOTP mediante QR; ámbitos municipal y local.
- Eventos particulares y municipales, enlaces Google Maps, control concurrente de plazas, reconfirmación y notificaciones persistentes.
- Firebase Cloud Messaging opcional, búsqueda paginada con filtros, consola administrativa y auditoría.

### Arquitectura y ejecución

Monolito modular con separación de responsabilidades de dominio, aplicación, infraestructura y presentación. Java 25, Spring Boot, PostgreSQL, Flyway, Spring Security, JUnit y Testcontainers. Los permisos territoriales y la capacidad se validan en el servidor. No hay reservas de pistas, pagos ni una tercera aplicación gráfica. Las aplicaciones cliente están pendientes de implementación.

Utiliza Java 25, Git, Docker Desktop y Maven Wrapper. Configura el `.env` local ignorado a partir de `.env.example`, conserva el PKCS12 RSA y la clave AES MFA fuera del repositorio. Inicia el servicio PostgreSQL con `docker compose up -d`; ejecuta `.\mvnw.cmd clean verify` y `.\mvnw.cmd spring-boot:run`. Los tests utilizan una base aislada de Testcontainers. F13: 263 pruebas superadas; F14: tres nuevas, 266 previstas. El envío push está desactivado por defecto.

Para abrir la consola privada, utiliza el comando de la sección **Operator mode** en una terminal real, desde la raíz y con la configuración local. No inicia servidor HTTP. Las contraseñas temporales se muestran únicamente cuando corresponde y no deben copiarse a registros de auditoría o repositorios.

### Documentación

- [Contrato REST OpenAPI](docs/openapi.json).
- [Integración de Android y Desktop](docs/client-integration.md).
- [Estándares de desarrollo](docs/code-style.md).
- [Revisión F14 y comprobaciones pendientes](docs/F14-review.md).

Consulta Swagger en local con el comando Docker de la sección inglesa. El visor no añade endpoints públicos. La especificación está versionada en Git y las pruebas comprueban las rutas, propiedades de DTO y valores de enumerados. El flujo de trabajo exige rama feature, `clean verify`, commit y merge fast-forward.

Despliegue previsto en Google Cloud Run, Neon PostgreSQL y FCM opcional, con HTTPS y sin dominio propio. El objetivo es mantenerse dentro de las cuotas gratuitas; la configuración real y validación de costes corresponden a F15. Las aplicaciones Android y Desktop y las pruebas end-to-end reales todavía están pendientes.

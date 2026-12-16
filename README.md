# SportMate Backend

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![Google Cloud](https://img.shields.io/badge/Google_Cloud-4285F4?logo=googlecloud&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-279_passed-brightgreen)
![Deployment](https://img.shields.io/badge/Deployment-Operational-brightgreen)

<p align="center">
  <a href="#english">🇬🇧 English</a> |
  <a href="#español">🇪🇸 Español</a>
</p>

---

## English

SportMate is an end-to-end software engineering portfolio project designed for creating, discovering and joining sports events.

The platform uses a single modular Java backend serving two planned Kotlin applications:

- **SportMate Android:** native Android application for citizens.
- **SportMate Admin:** Compose Desktop application for municipal staff.

A private Java CLI allows the trusted infrastructure operator to manage the platform without exposing administrative HTTP endpoints.

The backend is deployed on Google Cloud Run with a managed PostgreSQL database hosted by Neon.

### Project status

| Component | Status |
|---|---|
| REST API | Operational |
| Production database | Operational |
| Authentication and authorization | Validated |
| Municipal TOTP MFA | Validated |
| Operator CLI | Validated |
| Database maintenance job | Validated |
| Cloud Scheduler | Configured and paused |
| Android application | Planned |
| Compose Desktop application | Planned |
| Firebase push delivery | Pending client integration |

### Technical overview

| Metric | Value |
|---|---:|
| Automated tests passed | 279 |
| REST API operations | 38 |
| Flyway migrations | 18 |
| Application database tables | 18 |
| Sports | 69 |
| Sports categories | 13 |
| Spanish municipalities | 8,132 |
| Localities | 72,126 |

### Technology stack

| Area | Technologies |
|---|---|
| Language | Java 25 |
| Backend | Spring Boot 4.2.0 |
| Architecture | Modular monolith |
| Security | Spring Security, JWT RS256, BCrypt, TOTP |
| Persistence | PostgreSQL, Spring Data JPA, JDBC |
| Database migrations | Flyway |
| Testing | JUnit, Testcontainers |
| Build | Maven Wrapper |
| Containers | Docker, Docker Compose |
| Cloud infrastructure | Google Cloud Run |
| Container registry | Artifact Registry |
| Secrets management | Google Secret Manager |
| Database hosting | Neon PostgreSQL |
| Scheduled maintenance | Cloud Run Jobs, Cloud Scheduler |
| API documentation | OpenAPI, Swagger UI |
| Version control | Git |

### Features

#### Citizen accounts

- Citizen registration and authentication.
- Geographical profile associated with a Spanish municipality and locality.
- Access token authentication and refresh token rotation.
- Multiple device sessions.
- Session revocation and account deletion.

#### Municipal administration

- Municipality and locality scoped administration.
- Mandatory first-access password change.
- TOTP multi-factor authentication.
- Municipal accounts provisioned exclusively by the trusted operator.
- Server-side territorial authorization.

#### Sports events

- Private events created by citizens.
- Municipal events managed by authorized municipal staff.
- Fixed catalogue of 69 sports grouped into 13 categories.
- Geographical location and Google Maps links.
- Concurrent capacity control.
- Event cancellation and attendance reconfirmation.
- Paginated event discovery with geographical, sports and availability filters.
- Persistent notifications with optional Firebase Cloud Messaging integration.

#### Platform administration

- Private Java command-line interface.
- Municipality registration and deactivation.
- Municipal staff management.
- Password and MFA resets.
- Account management and session revocation.
- Platform statistics and persistent audit records.
- No administrative HTTP API.

### Architecture

```mermaid
flowchart TD
    A["Android citizen application - planned"] --> R["Spring Boot REST API"]
    D["Compose Desktop municipal application - planned"] --> R
    R --> S["Authentication and authorization"]
    R --> B["Business modules"]
    O["Trusted local Java operator CLI"] --> B
    S --> P[("PostgreSQL")]
    B --> P
    B --> F["Firebase Cloud Messaging - optional"]
    M["Maintenance process"] --> P
```

SportMate follows a modular monolith architecture with explicit responsibilities across domain, application, infrastructure and presentation layers where appropriate.

The main business modules are:

| Module | Responsibility |
|---|---|
| `auth` | Authentication, sessions, MFA and credential protection |
| `user` | Citizen accounts and profiles |
| `geography` | Spanish territorial catalogue |
| `townhall` | Municipal administration and territorial authorization |
| `sport` | Read-only sports catalogue |
| `event` | Sports event lifecycle |
| `registration` | Attendance, capacity and reconfirmation |
| `notification` | Persistent notifications and optional push delivery |
| `operator` | Private platform administration and auditing |
| `maintenance` | Independent maintenance operations |

The architecture uses explicit transactions, database constraints and server-side authorization to protect business invariants.

Event capacity is controlled through transactional concurrency management.

The MVP deliberately excludes facility bookings, payments and chat. Its responsibility is sports event organization and participation.

### Security

| Mechanism | Implementation |
|---|---|
| Access tokens | JWT RS256, 15-minute lifetime |
| RSA keys | 3072-bit RSA |
| Refresh tokens | Opaque tokens with rotation and revocation |
| Refresh session lifetime | 30 days |
| Password hashing | BCrypt |
| Municipal MFA | TOTP, six-digit codes |
| MFA secret encryption | AES-256-GCM |
| Credential protection | Account and IP-based attempt throttling |
| Session security | Server-side revocation checks |
| Authorization | Role and territorial scope validation |
| Database transport | TLS with `verify-full` |
| Container execution | Non-root user |
| Production credentials | Google Secret Manager |
| Infrastructure permissions | Dedicated service accounts and scoped IAM |

Municipal administrators cannot obtain normal access tokens until the required password change and MFA verification have been completed.

The platform operator is not an API user role. Operator access is restricted to trusted infrastructure and the private CLI.

### Production infrastructure

```mermaid
flowchart TD
    C["Citizen and municipal clients"] -->|HTTPS| R["Cloud Run - sportmate-api"]
    G["Artifact Registry"] --> R
    G --> J["Cloud Run maintenance job"]
    S["Google Secret Manager"] --> R
    S --> J
    R -->|TLS verify-full| P[("Neon PostgreSQL 17")]
    J -->|TLS verify-full| P
    T["Cloud Scheduler"] -->|OAuth 2.0| J
    O["Trusted operator CLI"] -->|TLS verify-full| P
    R --> L["Cloud Logging"]
    J --> L
```

| Resource | Configuration |
|---|---|
| Cloud provider | Google Cloud Platform |
| Deployment region | Europe West 2 - London |
| Application runtime | Cloud Run |
| Database | Neon PostgreSQL 17 |
| Database region | London |
| Container registry | Artifact Registry |
| Secret storage | Google Secret Manager |
| CPU | 1 vCPU |
| Memory | 1 GiB |
| Minimum instances | 0 |
| Maximum instances | 1 |
| API transport | HTTPS |
| Maintenance | Independent Cloud Run Job |
| Scheduler | Hourly schedule, currently paused |

Production deployment uses Docker images tagged with their corresponding source commit.

RSA keys, database credentials and MFA encryption keys are stored outside the Git repository.

The infrastructure is configured to minimize operational costs using scale-to-zero and limited resources. Free-tier usage is a goal, not a guarantee. Billing alerts are configured but do not constitute a hard spending limit.

### Local setup

#### Requirements

- Java 25.
- Git.
- Docker Desktop.
- PowerShell on Windows.
- Maven Wrapper included in the repository.

Configure the ignored local `.env` file using `.env.example`.

For a new environment, generate a fresh external RSA PKCS12 keystore and a random 32-byte Base64 AES encryption key for MFA.

Never reuse example credentials in production or commit private keys to Git.

Start PostgreSQL:

```powershell
docker compose up -d
```

Compile and execute all automated tests:

```powershell
.\mvnw.cmd clean verify
```

Start the backend:

```powershell
.\mvnw.cmd spring-boot:run
```

Local API address:

`http://localhost:8080`

Automated tests use an isolated PostgreSQL Testcontainers environment and do not require access to the production database.

Firebase push delivery is disabled by default.

### Private operator console

After building the application, execute the following command from the repository root with the local environment configured:

```powershell
java -jar target\sportmate-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=operator --spring.main.web-application-type=none --sportmate.push.enabled=false
```

The operator profile starts an interactive command-line interface without an HTTP server.

Production execution requires a separately authorized environment and access to the appropriate production secrets.

Temporary passwords, tokens and TOTP enrollment secrets must never be copied into audit logs or public repositories.

### Testing and quality

The latest validated backend build completed successfully with:

| Result | Count |
|---|---:|
| Tests executed | 279 |
| Failures | 0 |
| Errors | 0 |
| Skipped | 0 |

The automated test suite covers business logic, persistence, authentication, authorization, security mechanisms and API contract consistency.

Production smoke tests additionally validated:

- PostgreSQL connectivity and all 18 Flyway migrations.
- Public HTTPS access and protected endpoint authentication.
- Citizen registration, login and account deletion.
- JWT issuance, refresh token rotation and session revocation.
- Municipal password change and TOTP enrollment.
- Authenticated municipal context retrieval.
- UTF-8 handling of geographical data.
- Operator statistics and persistent auditing.
- Cloud Run maintenance execution and Cloud Scheduler invocation.
- Forwarded IP manipulation checks from the tested client connection.

These checks are not a comprehensive security audit or load test.

### Documentation

| Document | Description |
|---|---|
| [OpenAPI contract](docs/openapi.json) | REST operations, schemas and authentication |
| [Client integration](docs/client-integration.md) | Android and Compose Desktop integration |
| [Code standards](docs/code-style.md) | Naming, organization and development conventions |
| [Production deployment](docs/deployment.md) | Deployment configuration and operational guidance |
| [Geographical data](docs/geography/GEOGRAPHY_DATA.md) | Territorial catalogue sources and import documentation |
| [Geographical import report](docs/geography/geography_import_report.json) | Import results |
| [F14 review](docs/F14-review.md) | Historical documentation and contract review |

### Swagger UI

The OpenAPI specification can be inspected using a local Swagger UI container:

```powershell
docker run --rm -p 127.0.0.1:8081:8080 -e SWAGGER_JSON=/docs/openapi.json -e SUPPORTED_SUBMIT_METHODS=[] -e VALIDATOR_URL=none --mount "type=bind,source=$($PWD.Path)\docs,target=/docs,readonly" docker.swagger.io/swaggerapi/swagger-ui
```

Open `http://localhost:8081` in your browser.

The viewer is local and read-only. It does not expose a public Swagger endpoint on the backend.

### Development workflow

1. Create a feature branch.
2. Implement a coherent functional block.
3. Validate with `clean verify`.
4. Create a descriptive commit.
5. Integrate changes into `main` using a fast-forward merge.

The project follows SDOS Kotlin Code Style conventions adapted to Java, with explicit naming, small responsibilities, descriptive constants and no unnecessary abstractions.

The Git history has been scanned using Gitleaks. A narrowly scoped exception is documented for a verified public RFC 6238 test vector.

### Roadmap

The backend is implemented, deployed and validated through automated tests and production smoke tests.

The next development stages are:

- Native Android citizen application using Kotlin and Jetpack Compose.
- Municipal desktop application using Kotlin and Compose Desktop.
- Firebase Cloud Messaging integration and end-to-end push validation.
- Additional territorial isolation, multi-network IP and load testing.
- Operational hardening and production monitoring.

---

## Español

SportMate es un proyecto de ingeniería de software end-to-end orientado a la creación, búsqueda y participación en eventos deportivos.

La plataforma utiliza un backend modular Java común para dos aplicaciones Kotlin previstas:

- **SportMate Android:** aplicación Android nativa para ciudadanos.
- **SportMate Admin:** aplicación de escritorio para trabajadores municipales mediante Compose Desktop.

El operador autorizado utiliza una consola Java privada, sin exponer endpoints HTTP de superadministración.

El backend está desplegado en Google Cloud Run con una base de datos PostgreSQL gestionada por Neon.

### Estado del proyecto

| Componente | Estado |
|---|---|
| API REST | Operativa |
| Base de datos de producción | Operativa |
| Autenticación y autorización | Validadas |
| MFA municipal mediante TOTP | Validado |
| Consola privada de administración | Validada |
| Mantenimiento de base de datos | Validado |
| Cloud Scheduler | Configurado y pausado |
| Aplicación Android | Pendiente |
| Aplicación Compose Desktop | Pendiente |
| Notificaciones push Firebase | Pendientes de integración |

### Indicadores técnicos

| Indicador | Valor |
|---|---:|
| Pruebas automatizadas superadas | 279 |
| Operaciones REST | 38 |
| Migraciones Flyway | 18 |
| Tablas de la aplicación | 18 |
| Deportes | 69 |
| Categorías deportivas | 13 |
| Municipios españoles | 8.132 |
| Localidades | 72.126 |

### Tecnologías

| Área | Tecnologías |
|---|---|
| Lenguaje | Java 25 |
| Backend | Spring Boot 4.2.0 |
| Arquitectura | Monolito modular |
| Seguridad | Spring Security, JWT RS256, BCrypt, TOTP |
| Persistencia | PostgreSQL, Spring Data JPA, JDBC |
| Migraciones | Flyway |
| Pruebas | JUnit, Testcontainers |
| Compilación | Maven Wrapper |
| Contenedores | Docker, Docker Compose |
| Infraestructura | Google Cloud Run |
| Registro de imágenes | Artifact Registry |
| Gestión de secretos | Google Secret Manager |
| Base de datos remota | Neon PostgreSQL |
| Mantenimiento | Cloud Run Jobs, Cloud Scheduler |
| Documentación | OpenAPI, Swagger UI |
| Control de versiones | Git |

### Funcionalidades

#### Ciudadanos

- Registro e inicio de sesión.
- Perfil asociado a un municipio y localidad.
- Autenticación mediante JWT.
- Renovación y rotación de refresh tokens.
- Gestión de sesiones en múltiples dispositivos.
- Revocación de sesiones y eliminación de cuenta.

#### Administración municipal

- Gestión territorial por municipio completo o localidad.
- Cambio obligatorio de contraseña en el primer acceso.
- Autenticación multifactor mediante TOTP.
- Creación de administradores exclusivamente desde la consola privada.
- Validación de permisos territoriales en el servidor.

#### Eventos deportivos

- Creación de eventos particulares y municipales.
- Catálogo fijo de 69 deportes agrupados en 13 categorías.
- Ubicación geográfica mediante enlaces de Google Maps.
- Control concurrente de plazas.
- Cancelación de eventos y reconfirmación de asistencia.
- Búsqueda paginada mediante filtros geográficos, deportivos y de disponibilidad.
- Notificaciones persistentes e integración opcional con Firebase Cloud Messaging.

#### Administración de la plataforma

- Consola privada Java.
- Registro y baja de ayuntamientos.
- Gestión de administradores municipales.
- Restablecimiento de contraseñas y MFA.
- Gestión de usuarios y revocación de sesiones.
- Estadísticas y auditoría persistente.
- Sin API HTTP de superadministración.

### Arquitectura

Monolito modular con separación de responsabilidades de dominio, aplicación, infraestructura y presentación cuando corresponde.

Los módulos principales son `auth`, `user`, `geography`, `townhall`, `sport`, `event`, `registration`, `notification`, `operator` y `maintenance`.

La autorización territorial, el control de plazas y las reglas de negocio se validan en el backend mediante transacciones y restricciones de base de datos.

El MVP no incluye reservas de instalaciones deportivas, pagos ni chat. Su responsabilidad es facilitar la organización y participación en eventos deportivos.

Los diagramas de arquitectura e infraestructura están disponibles en la sección inglesa.

### Seguridad

- JWT RS256 con claves RSA de 3072 bits.
- Access tokens con una duración de 15 minutos.
- Refresh tokens opacos con rotación, revocación y sesiones de 30 días.
- Contraseñas protegidas mediante BCrypt.
- MFA TOTP obligatorio para administradores municipales.
- Cifrado AES-256-GCM de secretos MFA.
- Protección contra intentos de autenticación por cuenta e IP.
- Autorización basada en roles y ámbito territorial.
- Conexiones HTTPS y PostgreSQL mediante TLS `verify-full`.
- Contenedores ejecutados sin privilegios root.
- Secretos de producción almacenados en Google Secret Manager.
- Cuentas de servicio independientes con permisos IAM específicos.

El operador de la plataforma no constituye un rol de la API. Su acceso se realiza exclusivamente mediante infraestructura autorizada y la consola privada.

### Infraestructura de producción

| Recurso | Configuración |
|---|---|
| Proveedor cloud | Google Cloud Platform |
| Región | Europe West 2 - Londres |
| API | Cloud Run |
| PostgreSQL | Neon PostgreSQL 17 |
| Región de base de datos | Londres |
| Imágenes Docker | Artifact Registry |
| Secretos | Secret Manager |
| CPU | 1 vCPU |
| Memoria | 1 GiB |
| Instancias mínimas | 0 |
| Instancias máximas | 1 |
| Transporte | HTTPS |
| Mantenimiento | Cloud Run Job independiente |
| Programación | Cloud Scheduler, actualmente pausado |

Las imágenes Docker se identifican mediante el commit del código fuente correspondiente.

La infraestructura está configurada para reducir el consumo mediante escalado a cero y recursos limitados.

Las alertas presupuestarias permiten supervisar el gasto, pero no constituyen un límite económico obligatorio ni garantizan un coste cero.

### Ejecución local

Requisitos:

- Java 25.
- Git.
- Docker Desktop.
- PowerShell.
- Maven Wrapper incluido en el repositorio.

Configura el archivo local `.env` a partir de `.env.example`.

Genera las claves RSA y AES necesarias para el entorno local y mantenlas fuera del repositorio. No utilices valores de ejemplo como credenciales de producción.

Inicia PostgreSQL:

```powershell
docker compose up -d
```

Compila el proyecto y ejecuta las pruebas:

```powershell
.\mvnw.cmd clean verify
```

Inicia Spring Boot:

```powershell
.\mvnw.cmd spring-boot:run
```

API local:

`http://localhost:8080`

Las pruebas utilizan una base PostgreSQL aislada mediante Testcontainers, sin acceder a producción.

El envío de notificaciones push permanece desactivado por defecto.

### Consola privada

Desde la raíz del proyecto y con el entorno local configurado:

```powershell
java -jar target\sportmate-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=operator --spring.main.web-application-type=none --sportmate.push.enabled=false
```

La consola no inicia ningún servidor HTTP.

Su ejecución contra producción requiere acceso autorizado a la infraestructura y a los secretos correspondientes.

Las contraseñas temporales, tokens y secretos TOTP no deben almacenarse en registros de auditoría ni repositorios.

### Pruebas y calidad

La última compilación validada del backend obtuvo los siguientes resultados:

| Resultado | Cantidad |
|---|---:|
| Pruebas ejecutadas | 279 |
| Fallos | 0 |
| Errores | 0 |
| Pruebas omitidas | 0 |

Además de las pruebas automatizadas, se realizaron comprobaciones funcionales contra la infraestructura real de producción:

- Conexión con Neon y ejecución de las 18 migraciones.
- Acceso HTTPS y protección de endpoints.
- Registro, autenticación y eliminación de ciudadanos.
- Emisión de JWT, rotación de refresh tokens y revocación de sesiones.
- Cambio obligatorio de contraseña municipal.
- Configuración y verificación MFA mediante TOTP.
- Consulta autenticada del contexto territorial municipal.
- Validación de caracteres UTF-8.
- Consola privada, estadísticas y auditoría.
- Ejecución del mantenimiento mediante Cloud Run y Cloud Scheduler.
- Comprobación de manipulación de cabeceras IP desde la conexión utilizada en las pruebas.

Estas comprobaciones no sustituyen una auditoría de seguridad exhaustiva ni pruebas de carga.

### Documentación

| Documento | Descripción |
|---|---|
| [Contrato OpenAPI](docs/openapi.json) | Operaciones REST, esquemas y autenticación |
| [Integración de clientes](docs/client-integration.md) | Android y Compose Desktop |
| [Estándares de desarrollo](docs/code-style.md) | Convenciones de código |
| [Despliegue en producción](docs/deployment.md) | Infraestructura y configuración |
| [Datos geográficos](docs/geography/GEOGRAPHY_DATA.md) | Fuentes y catálogo territorial |
| [Informe de importación geográfica](docs/geography/geography_import_report.json) | Resultados de importación |
| [Revisión F14](docs/F14-review.md) | Revisión histórica de documentación y contrato |

Swagger UI puede ejecutarse localmente mediante el comando Docker de la sección inglesa. El visor no añade endpoints públicos al backend.

### Metodología de desarrollo

1. Creación de una rama feature.
2. Implementación de un bloque funcional.
3. Validación mediante `clean verify`.
4. Commit descriptivo.
5. Integración fast-forward en `main`.

El código sigue las convenciones SDOS Kotlin Code Style adaptadas a Java, priorizando la separación de responsabilidades, los nombres descriptivos, las constantes explícitas y la ausencia de abstracciones innecesarias.

El historial Git se ha analizado mediante Gitleaks. Existe una excepción específica y documentada para un vector público de prueba del estándar RFC 6238.

### Próximas fases

El backend está implementado, desplegado y validado mediante pruebas automatizadas y comprobaciones funcionales en producción.

Los siguientes objetivos son:

- Aplicación Android nativa con Kotlin y Jetpack Compose.
- Aplicación municipal de escritorio con Kotlin y Compose Desktop.
- Integración de Firebase Cloud Messaging.
- Validación end-to-end de los clientes y las notificaciones push.
- Pruebas adicionales de aislamiento territorial, resolución IP desde distintas redes y carga.
- Monitorización y mejoras operativas de producción.

---

**SportMate — Java & Kotlin Software Engineering Portfolio Project**
# SportMate Backend

<p align="center">
  <strong>End-to-End Cloud Platform for Municipal Sports Management</strong><br>
  Java · Spring Boot · PostgreSQL · Google Cloud
</p>

<p align="center">
  <a href="#english">🇬🇧 English</a> |
  <a href="#español">🇪🇸 Español</a>
</p>

<br>

![Java](https://img.shields.io/badge/Java-25-ED8B00?logo=openjdk&logoColor=white)
![Spring Boot](https://img.shields.io/badge/Spring_Boot-4.2.0-6DB33F?logo=springboot&logoColor=white)
![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17-4169E1?logo=postgresql&logoColor=white)
![Docker](https://img.shields.io/badge/Docker-2496ED?logo=docker&logoColor=white)
![Google Cloud](https://img.shields.io/badge/Google_Cloud-Run-4285F4?logo=googlecloud&logoColor=white)
![Tests](https://img.shields.io/badge/Tests-brightgreen)
![REST API](https://img.shields.io/badge/REST_API-blue)
![Flyway](https://img.shields.io/badge/Flyway-CC0200?logo=flyway&logoColor=white)
![Architecture](https://img.shields.io/badge/Architecture-Modular%20Monolith-334155)
![Multi-Tenancy](https://img.shields.io/badge/Architecture-Multi--Tenant-purple)
![Security](https://img.shields.io/badge/Security-JWT%20%7C%20MFA%20%7C%20RBAC-darkgreen)
![Deployment](https://img.shields.io/badge/Deployment-Operational-brightgreen)
![Status](https://img.shields.io/badge/MVP-Completed-success)

---

## English

<details>
<summary><strong>Table of Contents</strong></summary>

- [Overview](#overview)
- [SportMate Ecosystem](#sportmate-ecosystem)
- [Technical Metrics](#technical-metrics)
- [Platform Architecture](#platform-architecture)
- [Multi-Tenant Architecture](#multi-tenant-architecture)
- [Technology Stack](#technology-stack)
- [Functional Features](#functional-features)
  - [Citizen Accounts](#citizen-accounts)
  - [Municipal Administration](#municipal-administration)
  - [Sports Events](#sports-events)
  - [Registrations and Participants](#registrations-and-participants)
  - [Notifications](#notifications)
  - [Platform Administration](#platform-administration)
- [Modular Backend Architecture](#modular-backend-architecture)
  - [Business Modules](#business-modules)
- [Event Lifecycle](#event-lifecycle)
- [Concurrency and Transactional Integrity](#concurrency-and-transactional-integrity)
- [Authentication and Session Management](#authentication-and-session-management)
- [Security](#security)
- [Production Infrastructure](#production-infrastructure)
  - [Infrastructure Configuration](#infrastructure-configuration)
- [Local Setup](#local-setup)
  - [Requirements](#requirements)
  - [Environment Configuration](#environment-configuration)
  - [Start PostgreSQL](#start-postgresql)
  - [Build and Execute Tests](#build-and-execute-tests)
  - [Start the Backend](#start-the-backend)
- [Private Operator Console](#private-operator-console)
  - [Operator Responsibilities](#operator-responsibilities)
- [Testing and Software Quality](#testing-and-software-quality)
  - [Automated Test Coverage](#automated-test-coverage)
  - [Production Validation](#production-validation)
- [End-to-End Integration](#end-to-end-integration)
- [Documentation](#documentation)
- [Swagger UI](#swagger-ui)
- [Development Standards](#development-standards)
  - [Development Workflow](#development-workflow)
- [Project Scope and Status](#project-scope-and-status)
- [Related Projects](#related-projects)

</details>


### Overview

**SportMate** is a complete end-to-end software engineering project designed to facilitate municipal sports management and citizen participation through a shared cloud platform.

The ecosystem enables citizens and local administrations to create, discover, organize and participate in sports events through independent applications connected to a centralized backend.

This repository contains the Java backend and the private platform administration console.

The platform follows a modular monolith architecture with logical multi-tenancy, centralized business rules, server-side authorization and shared cloud infrastructure.

Its architecture is compatible with a vertical Software as a Service (SaaS) model focused on municipal sports management.

SportMate is a completed functional personal MVP developed as a professional software engineering portfolio project.

---

### SportMate Ecosystem

| Component | Technology | Responsibility | Status |
|---|---|---|---|
| SportMate Backend | Java · Spring Boot | Central REST API and business logic | Operational |
| SportMate Android | Kotlin · Jetpack Compose | Citizen application | Completed |
| SportMate Desktop | Kotlin · Compose Multiplatform | Municipal administration | Completed |
| Operator CLI | Java | Privileged platform administration | Completed |
| Cloud Infrastructure | Google Cloud · Neon | Deployment and persistence | Operational |

The Android and Desktop applications are independent projects integrated with the same REST API.

The private operator CLI allows authorized infrastructure operators to administer the platform without exposing public super-administration HTTP endpoints.

**Developer:** [Nilson Ochoa Martínez](https://github.com/NilsonDevCode)

---

### Technical Metrics

| Indicator | Result |
|---|---:|
| Automated backend tests | **302** |
| Tests passed | **302** |
| Test failures | **0** |
| Test errors | **0** |
| Skipped tests | **0** |
| REST API operations | **48** |
| Flyway migrations | **20** |
| Database schema version | **V20** |
| Sports | **69** |
| Sports categories | **13** |
| Spanish municipalities | **8,132** |
| Localities | **72,126** |
| Independent client applications | **2** |
| Software components | **4** |

Latest reported backend validation:

```text
Tests run: 302
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

---

### Platform Architecture

```mermaid
flowchart TB

    A["SportMate Android<br/>Citizens<br/>Kotlin · Jetpack Compose"]

    D["SportMate Desktop<br/>Municipal administrators<br/>Kotlin · Compose Multiplatform"]

    O["Private Operator CLI<br/>Platform administration<br/>Java"]

    subgraph CLOUD["SportMate Cloud Platform"]

        R["Spring Boot REST API"]

        S["Security Layer<br/>JWT · MFA · RBAC"]

        B["Business Modules<br/>Events · Registrations · Notifications"]

        P[("Neon PostgreSQL 17")]

        M["Independent Maintenance Job"]

        R --> S
        S --> B
        B --> P
        M --> P

    end

    A -->|HTTPS / REST| R
    D -->|HTTPS / REST| R
    O -->|Authorized database access| P

    classDef client fill:#1e40af,color:#fff,stroke:#60a5fa
    classDef backend fill:#166534,color:#fff,stroke:#4ade80
    classDef database fill:#4338ca,color:#fff,stroke:#818cf8
    classDef operator fill:#92400e,color:#fff,stroke:#fbbf24

    class A,D client
    class R,S,B,M backend
    class P database
    class O operator
```

The backend acts as the centralized source of truth for both client applications.

Authentication, authorization, territorial isolation, transactions and business rules are enforced by the server.

Clients consume the REST API without duplicating critical business logic.

---

### Multi-Tenant Architecture

SportMate allows multiple municipalities to operate through shared infrastructure while maintaining independent administrative scopes.

```mermaid
flowchart TB

    O["Authorized Platform Operator"]

    B["Shared SportMate Backend"]

    P[("Shared PostgreSQL Database")]

    O --> B
    B --> P

    B --> A["Municipality A<br/>Independent administrative scope"]

    B --> C["Municipality B<br/>Independent administrative scope"]

    B --> D["Municipality C<br/>Independent administrative scope"]

    A --> A1["Municipal administrators"]
    C --> C1["Municipal administrators"]
    D --> D1["Municipal administrators"]

    U["Citizens"]

    U -->|Discover and join events| B

    classDef platform fill:#166534,color:#fff
    classDef tenant fill:#1e40af,color:#fff
    classDef database fill:#4338ca,color:#fff

    class B platform
    class A,C,D tenant
    class P database
```

Municipal administrators can only manage resources within their authorized municipality or locality.

Citizens may discover and participate in events across different municipalities according to the platform's business rules.

Territorial authorization is enforced by the backend, independently of client-side restrictions.

---

### Technology Stack

| Area | Technologies |
|---|---|
| Language | Java 25 |
| Backend | Spring Boot 4.2.0 |
| Architecture | Modular Monolith |
| API | Spring MVC, REST, OpenAPI |
| Security | Spring Security |
| Authentication | JWT RS256 |
| Authorization | RBAC and territorial scope |
| Multi-factor authentication | TOTP |
| Password hashing | BCrypt |
| Encryption | AES-256-GCM |
| Persistence | PostgreSQL, Spring Data JPA, Hibernate, JDBC |
| Database migrations | Flyway |
| Automated testing | JUnit, Testcontainers |
| Build | Maven Wrapper |
| Containers | Docker, Docker Compose |
| Cloud runtime | Google Cloud Run |
| Container registry | Artifact Registry |
| Secrets management | Google Secret Manager |
| Infrastructure permissions | Google Cloud IAM |
| Managed database | Neon PostgreSQL |
| Maintenance | Cloud Run Jobs, Cloud Scheduler |
| Logging | Google Cloud Logging |
| API documentation | OpenAPI, Swagger UI |
| Version control | Git, GitHub |
| Secret scanning | Gitleaks |

---

### Functional Features

#### Citizen Accounts

- Citizen registration and authentication.
- Geographical profile associated with a Spanish municipality and locality.
- JWT access token authentication.
- Automatic refresh token rotation.
- Multiple device sessions.
- Session revocation.
- Logout and account deletion.

#### Municipal Administration

- Municipality and locality scoped administration.
- Municipal accounts provisioned exclusively by the authorized operator.
- Mandatory first-access password change.
- Mandatory TOTP multi-factor authentication.
- Server-side territorial authorization.
- Management of municipal sports events.
- Participant consultation and management.

#### Sports Events

- Creation of citizen-organized and municipal events.
- Event editing and cancellation.
- Event start and end timestamps.
- Server-authoritative event lifecycle.
- Completed and cancelled event history.
- Authorized event deletion.
- Fixed catalogue of 69 sports and 13 categories.
- Geographical location and Google Maps links.
- Paginated event discovery.
- Geographical, sports and availability filters.
- Transactional capacity management.
- Attendance reconfirmation following relevant event modifications.

#### Registrations and Participants

- Citizen event registration.
- Registration cancellation.
- Concurrent capacity validation.
- Prevention of overbooking.
- Participant lists for authorized organizers.
- Participant name and geographical origin.
- Participant expulsion by authorized event organizers.
- Automatic capacity release when applicable.
- Notification of relevant registration changes.
- Resource ownership and territorial authorization.

Participant management does not expose unnecessary personal information such as email addresses, telephone numbers or private addresses.

#### Notifications

- Persistent account-scoped notifications.
- Notification retrieval through the REST API.
- Read and unread notification states.
- Notification filtering.
- Unread notification counter.
- Mark individual notifications as read.
- Mark all notifications as read.
- Individual notification deletion.
- Clear previously read notifications.
- Centralized synchronization of notification states.
- Validation of notification-related navigation.

Deleting a notification does not delete its associated event, registration or audit record.

The current MVP uses persistent in-app notifications through REST. Firebase Cloud Messaging remains an optional delivery mechanism and is not required for the implemented notification workflow.

#### Platform Administration

- Independent private Java CLI.
- Municipality registration and deactivation.
- Municipal administrator provisioning.
- Municipal administrator management.
- Account management.
- Password resets.
- MFA resets.
- Session revocation.
- Platform statistics.
- Persistent audit records.
- Independent maintenance operations.
- No public super-administration HTTP API.

---

### Modular Backend Architecture

```mermaid
flowchart TB

    API["Presentation Layer<br/>REST Controllers"]

    APP["Application Layer<br/>Use Cases · Services"]

    DOMAIN["Domain Layer<br/>Business Rules · Models"]

    INFRA["Infrastructure Layer<br/>Persistence · Security · External Services"]

    DB[("PostgreSQL")]

    API --> APP
    APP --> DOMAIN
    APP --> INFRA
    INFRA --> DOMAIN
    INFRA --> DB

    classDef layer fill:#1e293b,color:#fff,stroke:#64748b
    classDef storage fill:#4338ca,color:#fff

    class API,APP,DOMAIN,INFRA layer
    class DB storage
```

SportMate follows a modular monolith architecture with explicit responsibilities across domain, application, infrastructure and presentation layers where appropriate.

The design prioritizes maintainability, testability and controlled evolution without introducing unnecessary distributed-system complexity.

#### Business Modules

| Module | Responsibility |
|---|---|
| `auth` | Authentication, sessions, MFA and credential protection |
| `user` | Citizen accounts and profiles |
| `geography` | Spanish territorial catalogue |
| `townhall` | Municipal administration and territorial authorization |
| `sport` | Read-only sports catalogue |
| `event` | Sports event lifecycle, discovery and history |
| `registration` | Attendance, participants, capacity and reconfirmation |
| `notification` | Persistent notifications, read state and deletion |
| `operator` | Private platform administration and auditing |
| `maintenance` | Independent maintenance operations |

The architecture uses explicit transactions, database constraints and server-side authorization to protect business invariants.

---

### Event Lifecycle

```mermaid
stateDiagram-v2

    [*] --> PUBLISHED: Event creation

    PUBLISHED --> IN_PROGRESS: Start time reached

    IN_PROGRESS --> COMPLETED: End time reached

    PUBLISHED --> COMPLETED: End reached before synchronization

    PUBLISHED --> CANCELLED: Authorized cancellation

    IN_PROGRESS --> CANCELLED: Cancellation where permitted

    COMPLETED --> [*]: Authorized history removal

    CANCELLED --> [*]: Authorized history removal
```

The backend determines event lifecycle states using event timestamps and business rules.

The diagram represents the conceptual lifecycle. Exact permitted operations are defined by the implemented business rules and OpenAPI contract.

---

### Concurrency and Transactional Integrity

SportMate prevents overbooking when multiple citizens attempt to register for the same event simultaneously.

```mermaid
sequenceDiagram

    actor A as Citizen A
    actor B as Citizen B

    participant API as Spring Boot API
    participant DB as PostgreSQL

    Note over API,DB: One available place

    par Concurrent registration requests

        A->>API: Register for event

    and

        B->>API: Register for event

    end

    API->>DB: Transactional capacity validation

    DB-->>API: Registration committed

    API-->>A: Registration accepted

    API->>DB: Concurrent request rechecks capacity

    DB-->>API: No available places

    API-->>B: Registration rejected

    Note over A,DB: Exactly one registration succeeds
```

The backend controls event capacity through transactional concurrency management.

The database and application services protect registration consistency independently of client-side availability information.

---

### Authentication and Session Management

```mermaid
sequenceDiagram

    actor U as User

    participant C as Client Application
    participant API as Spring Security
    participant DB as PostgreSQL

    U->>C: Enter credentials

    C->>API: Authentication request

    API->>DB: Validate credentials

    DB-->>API: Authentication data

    opt Municipal administrator

        API-->>C: MFA required

        U->>C: Enter TOTP code

        C->>API: Verify MFA

    end

    API-->>C: Access token and refresh token

    C->>API: Authenticated REST request

    API-->>C: Protected resource

    Note over C,API: Access token expires

    C->>API: Refresh token request

    API->>DB: Validate and rotate session

    DB-->>API: Updated session

    API-->>C: New access and refresh tokens
```

Municipal administrators must complete the required password change and MFA verification before obtaining normal access tokens.

---

### Security

| Mechanism | Implementation |
|---|---|
| Access tokens | Signed JWT RS256 |
| Access token lifetime | 15 minutes |
| RSA keys | 3072-bit RSA |
| Refresh tokens | Opaque tokens |
| Refresh token protection | Hash-based storage |
| Refresh token lifecycle | Rotation and revocation |
| Refresh session lifetime | 30 days |
| Password protection | BCrypt |
| Municipal MFA | Mandatory six-digit TOTP |
| MFA secret encryption | AES-256-GCM |
| Authentication protection | Account and IP-based throttling |
| Session security | Server-side revocation checks |
| Authorization | Role-Based Access Control |
| Resource protection | Ownership validation |
| Municipal isolation | Server-side territorial authorization |
| API transport | HTTPS |
| Database transport | TLS with `verify-full` |
| Container execution | Non-root user |
| Production credentials | Google Secret Manager |
| Infrastructure permissions | Scoped IAM and dedicated service accounts |

The platform operator is not a public API user role.

Privileged operations are restricted to the private Java CLI and authorized infrastructure.

Private keys, passwords, refresh tokens and TOTP enrollment secrets must never be published in source control, screenshots or application logs.

---

### Production Infrastructure

```mermaid
flowchart LR

    C["Android and Desktop Clients"]

    R["Google Cloud Run<br/>Spring Boot API"]

    AR["Artifact Registry"]

    SM["Google Secret Manager"]

    J["Cloud Run Job<br/>Database Maintenance"]

    CS["Cloud Scheduler<br/>Configured and Paused"]

    P[("Neon PostgreSQL 17")]

    O["Authorized Operator CLI"]

    L["Google Cloud Logging"]

    C -->|HTTPS| R

    AR --> R
    AR --> J

    SM --> R
    SM --> J

    R -->|TLS verify-full| P

    J -->|TLS verify-full| P

    CS -.->|OAuth 2.0| J

    O -->|TLS verify-full| P

    R --> L
    J --> L

    classDef cloud fill:#1e40af,color:#fff
    classDef database fill:#4338ca,color:#fff
    classDef security fill:#92400e,color:#fff

    class R,AR,J,CS,L cloud
    class P database
    class SM,O security
```

#### Infrastructure Configuration

| Resource | Configuration |
|---|---|
| Cloud provider | Google Cloud Platform |
| Deployment region | Europe West 2 - London |
| Application runtime | Google Cloud Run |
| Database provider | Neon |
| Database engine | PostgreSQL 17 |
| Database region | London |
| Container registry | Artifact Registry |
| Secret storage | Google Secret Manager |
| CPU | 1 vCPU |
| Memory | 1 GiB |
| Minimum instances | 0 |
| Maximum instances | 1 |
| API transport | HTTPS |
| Database encryption | TLS verify-full |
| Maintenance | Independent Cloud Run Job |
| Scheduler | Configured, validated and paused |

Docker images are tagged with their corresponding source commit.

Production credentials and cryptographic keys are maintained outside the Git repository.

The infrastructure uses scale-to-zero and limited resources to reduce operational costs.

Free-tier usage is a goal, not a guarantee. Budget alerts do not constitute a hard spending limit.

---

### Local Setup

#### Requirements

- Java 25.
- Git.
- Docker Desktop.
- PowerShell on Windows.
- Maven Wrapper included in the repository.

#### Environment Configuration

Configure the ignored local `.env` file using `.env.example`.

Generate a fresh external RSA PKCS12 keystore and a random 32-byte Base64 AES encryption key for local MFA encryption.

Never reuse example credentials in production or commit private keys to Git.

#### Start PostgreSQL

```powershell
docker compose up -d
```

#### Build and Execute Tests

```powershell
.\mvnw.cmd clean verify
```

#### Start the Backend

```powershell
.\mvnw.cmd spring-boot:run
```

Local API address:

```text
http://localhost:8080
```

Automated tests use an isolated PostgreSQL Testcontainers environment and do not require access to the production database.

Firebase push delivery is disabled by default.

---

### Private Operator Console

The platform includes an independent Java command-line administration interface.

The operator console provides privileged administration without exposing administrative HTTP endpoints.

After building the application, execute the following command from the repository root with the local environment configured:

```powershell
java -jar target\sportmate-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=operator --spring.main.web-application-type=none --sportmate.push.enabled=false
```

The operator profile starts an interactive command-line interface without an HTTP server.

#### Operator Responsibilities

- Register and deactivate municipalities.
- Provision municipal administrators.
- Manage accounts.
- Reset passwords.
- Reset MFA configuration.
- Revoke active sessions.
- Retrieve platform statistics.
- Consult persistent audit records.

Production execution requires a separately authorized environment and access to the appropriate production secrets.

---

### Testing and Software Quality

The latest reported backend verification completed successfully.

| Result | Count |
|---|---:|
| Tests executed | **302** |
| Tests passed | **302** |
| Failures | **0** |
| Errors | **0** |
| Skipped | **0** |

#### Automated Test Coverage

- Business logic.
- Authentication.
- Authorization.
- JWT token management.
- Refresh token rotation.
- Session revocation.
- Municipal MFA.
- Territorial isolation.
- Database persistence.
- Transactional integrity.
- Event capacity and concurrency.
- Participant management.
- Notification management.
- Event lifecycle.
- API contract consistency.
- Regression scenarios.

Automated integration tests use PostgreSQL through Testcontainers.

#### Production Validation

Production smoke tests validated:

- PostgreSQL connectivity and Flyway migrations.
- Public HTTPS access.
- Protected endpoint authentication.
- Citizen registration and login.
- Citizen account deletion.
- JWT issuance.
- Refresh token rotation and session revocation.
- Municipal password change.
- Municipal TOTP enrollment and authentication.
- Authenticated territorial context.
- UTF-8 geographical data.
- Operator statistics and auditing.
- Cloud Run maintenance execution.
- Cloud Scheduler invocation.
- Forwarded IP manipulation checks from the tested connection.

The backend has also been extended and redeployed after its initial production deployment to support additional notification, participant management and event lifecycle functionality.

These changes demonstrate the ability to evolve the platform without recreating the production database or replacing the overall architecture.

These checks do not constitute a comprehensive security audit, formal load test or availability guarantee.

---

### End-to-End Integration

```mermaid
sequenceDiagram

    actor M as Municipal Administrator
    actor U as Citizen

    participant D as SportMate Desktop
    participant API as SportMate Backend
    participant DB as PostgreSQL
    participant A as SportMate Android

    M->>D: Create municipal event

    D->>API: Submit event

    API->>DB: Persist event

    API-->>D: Event created

    U->>A: Discover events

    A->>API: Request available events

    API->>DB: Retrieve events

    DB-->>API: Event data

    API-->>A: Available events

    U->>A: Register for event

    A->>API: Registration request

    API->>DB: Validate capacity and register

    API-->>A: Registration confirmed

    M->>D: Consult participants

    D->>API: Request participants

    API->>DB: Retrieve registrations

    API-->>D: Updated participant list
```

Both applications consume the same backend, share the same business rules and retrieve authoritative information from the centralized database.

The implemented workflows include event management, attendance, participant administration and persistent notifications.

---

### Documentation

| Document | Description |
|---|---|
| [OpenAPI Contract](docs/openapi.json) | REST operations, schemas and authentication |
| [Client Integration](docs/client-integration.md) | Android and Desktop integration |
| [Code Standards](docs/code-style.md) | Naming, organization and development conventions |
| [Production Deployment](docs/deployment.md) | Infrastructure and operational guidance |
| [Geographical Data](docs/geography/GEOGRAPHY_DATA.md) | Territorial catalogue sources and import documentation |
| [Geographical Import Report](docs/geography/geography_import_report.json) | Import results |
| [F14 Review](docs/F14-review.md) | Historical documentation and contract review |

---

### Swagger UI

The OpenAPI specification can be inspected using a local Swagger UI container:

```powershell
docker run --rm -p 127.0.0.1:8081:8080 -e SWAGGER_JSON=/docs/openapi.json -e SUPPORTED_SUBMIT_METHODS=[] -e VALIDATOR_URL=none --mount "type=bind,source=$($PWD.Path)\docs,target=/docs,readonly" docker.swagger.io/swaggerapi/swagger-ui
```

Open the following address in your browser:

```text
http://localhost:8081
```

The viewer is local and read-only.

It does not expose a public Swagger endpoint on the backend.

---

### Development Standards

The project follows SDOS Kotlin Code Style conventions adapted to Java.

Development principles include:

- SOLID.
- Single Responsibility Principle.
- KISS.
- Separation of concerns.
- Explicit transaction boundaries.
- Descriptive naming.
- Centralized constants.
- Modular responsibilities.
- Maintainability.
- Testability.
- Avoidance of unnecessary abstractions.

#### Development Workflow

```mermaid
flowchart LR

    A["Requirements"]

    B["Feature Branch"]

    C["Implementation"]

    D["Automated Validation"]

    E["Descriptive Commit"]

    F["Integration"]

    G["Deployment"]

    A --> B --> C --> D --> E --> F --> G

    D -->|Validation failure| C
```

The development process follows coherent functional blocks, automated validation, descriptive commits and controlled integration into `main`.

The Git history has been scanned using Gitleaks.

A narrowly scoped exception is documented for a verified public RFC 6238 test vector.

---

### Project Scope and Status

SportMate has been completed as a functional end-to-end MVP.

| Component | Status |
|---|---|
| Backend development | Completed |
| Android application | Completed |
| Desktop application | Completed |
| Private operator CLI | Completed |
| REST API integration | Completed |
| Production deployment | Operational |
| Database migrations | Validated |
| Authentication and authorization | Validated |
| Municipal MFA | Validated |
| Participant management | Implemented |
| Event lifecycle | Implemented |
| Persistent notification management | Implemented |
| Database maintenance job | Validated |
| Cloud Scheduler | Configured and paused |

The MVP deliberately excludes sports facility bookings, payments and chat.

Its responsibility is municipal sports management, event organization and citizen participation.

Potential future improvements focus on operational maturity rather than incomplete core functionality:

- Extended performance and load testing.
- Independent security assessment.
- Advanced production monitoring.
- Disaster recovery exercises.
- Additional territorial isolation validation.
- Additional notification delivery channels when required.

---

### Related Projects

| Repository | Description |
|---|---|
| [SportMate Backend](https://github.com/NilsonDevCode/sportmate-backend#readme) | Central Java backend and private operator CLI |
| [SportMate](https://github.com/NilsonDevCode/SportMate#readme) | Native Android citizen application |
| [SportMate Desktop](https://github.com/NilsonDevCode/SportMate-Desktop#readme) | Municipal desktop administration application |

---

## Español

<details>
<summary><strong>Índice de Contenidos</strong></summary>

- [Presentación](#presentación)
- [Ecosistema SportMate](#ecosistema-sportmate)
- [Indicadores Técnicos](#indicadores-técnicos)
- [Arquitectura de la Plataforma](#arquitectura-de-la-plataforma)
- [Arquitectura Multitenant](#arquitectura-multitenant)
- [Tecnologías](#tecnologías)
- [Funcionalidades](#funcionalidades)
  - [Ciudadanos](#ciudadanos)
  - [Administración Municipal](#administración-municipal)
  - [Eventos Deportivos](#eventos-deportivos)
  - [Inscripciones y Participantes](#inscripciones-y-participantes)
  - [Notificaciones](#notificaciones)
  - [Administración Global](#administración-global)
- [Arquitectura Modular del Backend](#arquitectura-modular-del-backend)
  - [Módulos de Negocio](#módulos-de-negocio)
- [Ciclo de Vida de los Eventos](#ciclo-de-vida-de-los-eventos)
- [Concurrencia e Integridad Transaccional](#concurrencia-e-integridad-transaccional)
- [Autenticación y Gestión de Sesiones](#autenticación-y-gestión-de-sesiones)
- [Seguridad](#seguridad)
- [Infraestructura de Producción](#infraestructura-de-producción)
  - [Configuración de Infraestructura](#configuración-de-infraestructura)
- [Ejecución Local](#ejecución-local)
  - [Requisitos](#requisitos)
  - [Configuración del Entorno](#configuración-del-entorno)
  - [Iniciar PostgreSQL](#iniciar-postgresql)
  - [Compilar y Ejecutar las Pruebas](#compilar-y-ejecutar-las-pruebas)
  - [Iniciar el Backend](#iniciar-el-backend)
- [Consola Privada de Administración](#consola-privada-de-administración)
  - [Responsabilidades del Operador](#responsabilidades-del-operador)
- [Pruebas y Calidad del Software](#pruebas-y-calidad-del-software)
  - [Áreas Cubiertas por las Pruebas](#áreas-cubiertas-por-las-pruebas)
  - [Validación en Producción](#validación-en-producción)
- [Integración End-to-End](#integración-end-to-end)
- [Documentación](#documentación)
- [Swagger UI](#swagger-ui-1)
- [Estándares de Desarrollo](#estándares-de-desarrollo)
  - [Flujo de Desarrollo](#flujo-de-desarrollo)
- [Alcance y Estado del Proyecto](#alcance-y-estado-del-proyecto)
- [Proyectos Relacionados](#proyectos-relacionados)

</details>

### Presentación

**SportMate** es un proyecto integral de ingeniería de software end-to-end diseñado para facilitar la gestión deportiva municipal y la participación ciudadana mediante una plataforma cloud compartida.

El ecosistema permite que ciudadanos y administraciones locales puedan crear, descubrir, organizar y participar en eventos deportivos mediante aplicaciones independientes conectadas a un backend centralizado.

Este repositorio contiene el backend desarrollado en Java y la consola privada de administración de la plataforma.

SportMate utiliza una arquitectura de monolito modular con aislamiento lógico multitenant, reglas de negocio centralizadas, autorización en el servidor e infraestructura cloud compartida.

Su arquitectura es compatible con un modelo SaaS vertical especializado en gestión deportiva municipal.

SportMate es un MVP personal completo y funcional, desarrollado como proyecto profesional de portfolio de ingeniería de software.

---

### Ecosistema SportMate

| Componente | Tecnología | Responsabilidad | Estado |
|---|---|---|---|
| SportMate Backend | Java · Spring Boot | API REST y lógica de negocio | Operativo |
| SportMate Android | Kotlin · Jetpack Compose | Aplicación ciudadana | Finalizado |
| SportMate Desktop | Kotlin · Compose Multiplatform | Administración municipal | Finalizado |
| Consola privada | Java | Administración global privilegiada | Finalizado |
| Infraestructura cloud | Google Cloud · Neon | Despliegue y persistencia | Operativa |

Las aplicaciones Android y Desktop son proyectos independientes integrados con la misma API REST.

La consola privada permite que operadores autorizados administren la plataforma sin exponer endpoints HTTP públicos de superadministración.

**Desarrollador:** [Nilson Ochoa Martínez](https://github.com/NilsonDevCode)

---

### Indicadores Técnicos

| Indicador | Resultado |
|---|---:|
| Pruebas automatizadas del backend | **302** |
| Pruebas superadas | **302** |
| Fallos | **0** |
| Errores | **0** |
| Pruebas omitidas | **0** |
| Operaciones REST | **48** |
| Migraciones Flyway | **20** |
| Versión del esquema de base de datos | **V20** |
| Deportes | **69** |
| Categorías deportivas | **13** |
| Municipios españoles | **8.132** |
| Localidades | **72.126** |
| Aplicaciones cliente independientes | **2** |
| Componentes de software | **4** |

Última validación reportada del backend:

```text
Tests run: 302
Failures: 0
Errors: 0
Skipped: 0

BUILD SUCCESS
```

---

### Arquitectura de la Plataforma

```mermaid
flowchart TB

    A["SportMate Android<br/>Ciudadanos<br/>Kotlin · Jetpack Compose"]

    D["SportMate Desktop<br/>Administradores municipales<br/>Kotlin · Compose Multiplatform"]

    O["Consola privada<br/>Administración global<br/>Java"]

    subgraph CLOUD["Plataforma Cloud SportMate"]

        R["API REST Spring Boot"]

        S["Seguridad<br/>JWT · MFA · RBAC"]

        B["Módulos de negocio<br/>Eventos · Inscripciones · Notificaciones"]

        P[("Neon PostgreSQL 17")]

        M["Proceso de mantenimiento independiente"]

        R --> S
        S --> B
        B --> P
        M --> P

    end

    A -->|HTTPS / REST| R

    D -->|HTTPS / REST| R

    O -->|Acceso autorizado a datos| P

    classDef client fill:#1e40af,color:#fff,stroke:#60a5fa
    classDef backend fill:#166534,color:#fff,stroke:#4ade80
    classDef database fill:#4338ca,color:#fff,stroke:#818cf8
    classDef operator fill:#92400e,color:#fff,stroke:#fbbf24

    class A,D client
    class R,S,B,M backend
    class P database
    class O operator
```

El backend actúa como fuente centralizada de datos y reglas de negocio para ambas aplicaciones cliente.

La autenticación, autorización, concurrencia, integridad transaccional y separación territorial se validan en el servidor.

---

### Arquitectura Multitenant

SportMate permite incorporar diferentes ayuntamientos sobre una infraestructura compartida, manteniendo ámbitos administrativos independientes.

```mermaid
flowchart TB

    O["Operador autorizado"]

    B["Backend centralizado SportMate"]

    P[("PostgreSQL compartido")]

    O --> B
    B --> P

    B --> A["Ayuntamiento A<br/>Ámbito independiente"]

    B --> C["Ayuntamiento B<br/>Ámbito independiente"]

    B --> D["Ayuntamiento C<br/>Ámbito independiente"]

    A --> A1["Administradores municipales"]
    C --> C1["Administradores municipales"]
    D --> D1["Administradores municipales"]

    U["Ciudadanos"]

    U -->|Descubrir y participar en eventos| B

    classDef platform fill:#166534,color:#fff
    classDef tenant fill:#1e40af,color:#fff
    classDef database fill:#4338ca,color:#fff

    class B platform
    class A,C,D tenant
    class P database
```

Los administradores municipales únicamente pueden gestionar recursos pertenecientes a su municipio o localidad autorizada.

Los ciudadanos pueden descubrir y participar en eventos de diferentes municipios conforme a las reglas de negocio.

El aislamiento territorial se garantiza desde el backend, independientemente de las restricciones visuales de los clientes.

---

### Tecnologías

| Área | Tecnologías |
|---|---|
| Lenguaje | Java 25 |
| Backend | Spring Boot 4.2.0 |
| Arquitectura | Monolito modular |
| API | Spring MVC, REST, OpenAPI |
| Seguridad | Spring Security |
| Autenticación | JWT RS256 |
| Autorización | RBAC y ámbito territorial |
| Autenticación multifactor | TOTP |
| Protección de contraseñas | BCrypt |
| Cifrado | AES-256-GCM |
| Persistencia | PostgreSQL, Spring Data JPA, Hibernate, JDBC |
| Migraciones | Flyway |
| Pruebas automatizadas | JUnit, Testcontainers |
| Compilación | Maven Wrapper |
| Contenedores | Docker, Docker Compose |
| Infraestructura cloud | Google Cloud Run |
| Registro de imágenes | Artifact Registry |
| Gestión de secretos | Google Secret Manager |
| Permisos de infraestructura | Google Cloud IAM |
| Base de datos gestionada | Neon PostgreSQL |
| Mantenimiento | Cloud Run Jobs, Cloud Scheduler |
| Registros | Google Cloud Logging |
| Documentación de API | OpenAPI, Swagger UI |
| Control de versiones | Git, GitHub |
| Detección de secretos | Gitleaks |

---

### Funcionalidades

#### Ciudadanos

- Registro e inicio de sesión.
- Perfil asociado a un municipio y localidad.
- Autenticación mediante JWT.
- Renovación automática de sesiones.
- Rotación de refresh tokens.
- Sesiones en múltiples dispositivos.
- Revocación de sesiones.
- Cierre de sesión.
- Eliminación de cuenta.

#### Administración Municipal

- Gestión territorial por municipio completo o localidad autorizada.
- Alta de administradores mediante el operador autorizado.
- Cambio obligatorio de contraseña en el primer acceso.
- Autenticación multifactor mediante TOTP.
- Validación de permisos territoriales en el servidor.
- Gestión de eventos deportivos municipales.
- Consulta y administración de participantes.

#### Eventos Deportivos

- Creación de eventos particulares y municipales.
- Edición y cancelación de eventos.
- Fechas de inicio y finalización.
- Gestión centralizada del ciclo de vida.
- Historial de eventos finalizados y cancelados.
- Eliminación autorizada de eventos.
- Catálogo fijo de 69 deportes agrupados en 13 categorías.
- Ubicación geográfica mediante enlaces de Google Maps.
- Búsqueda paginada.
- Filtros geográficos, deportivos y de disponibilidad.
- Control transaccional de plazas.
- Reconfirmación de asistencia ante modificaciones relevantes.

#### Inscripciones y Participantes

- Inscripción de ciudadanos en eventos.
- Cancelación de inscripciones.
- Control concurrente de plazas.
- Prevención de sobreinscripciones.
- Listado de participantes para organizadores autorizados.
- Visualización del nombre y procedencia de los participantes.
- Expulsión de participantes por el organizador autorizado.
- Liberación automática de plazas cuando corresponda.
- Notificaciones asociadas a cambios de inscripción.
- Validación de propiedad y ámbito territorial.

La gestión de participantes evita exponer información personal innecesaria como correos electrónicos, números de teléfono o domicilios.

#### Notificaciones

- Notificaciones persistentes asociadas a cada cuenta.
- Consulta de notificaciones mediante REST.
- Estados de lectura y no lectura.
- Filtros por estado.
- Contador de notificaciones pendientes.
- Marcado individual como leído.
- Marcado de todas como leídas.
- Eliminación individual de notificaciones.
- Limpieza del historial de notificaciones leídas.
- Sincronización centralizada del estado de lectura.
- Validación de navegación asociada a notificaciones.

La eliminación de una notificación no elimina el evento, la inscripción ni los registros de auditoría asociados.

El MVP utiliza notificaciones internas persistentes mediante REST. Firebase Cloud Messaging permanece como mecanismo de entrega opcional y no es necesario para el funcionamiento del flujo implementado.

#### Administración Global

- Consola privada Java independiente.
- Registro y desactivación de ayuntamientos.
- Alta de administradores municipales.
- Gestión de administradores.
- Gestión de cuentas.
- Restablecimiento de contraseñas.
- Restablecimiento de MFA.
- Revocación de sesiones.
- Estadísticas globales.
- Auditoría persistente.
- Operaciones independientes de mantenimiento.
- Sin API HTTP pública de superadministración.

---

### Arquitectura Modular del Backend

```mermaid
flowchart TB

    API["Capa de presentación<br/>Controladores REST"]

    APP["Capa de aplicación<br/>Casos de uso · Servicios"]

    DOMAIN["Capa de dominio<br/>Reglas de negocio · Modelos"]

    INFRA["Capa de infraestructura<br/>Persistencia · Seguridad · Servicios externos"]

    DB[("PostgreSQL")]

    API --> APP
    APP --> DOMAIN
    APP --> INFRA
    INFRA --> DOMAIN
    INFRA --> DB

    classDef layer fill:#1e293b,color:#fff,stroke:#64748b
    classDef storage fill:#4338ca,color:#fff

    class API,APP,DOMAIN,INFRA layer
    class DB storage
```

SportMate sigue una arquitectura de monolito modular con separación explícita de responsabilidades de dominio, aplicación, infraestructura y presentación cuando corresponde.

El diseño prioriza la mantenibilidad, la capacidad de realizar pruebas y la evolución controlada del sistema sin introducir complejidad distribuida innecesaria.

#### Módulos de Negocio

| Módulo | Responsabilidad |
|---|---|
| `auth` | Autenticación, sesiones, MFA y protección de credenciales |
| `user` | Cuentas y perfiles ciudadanos |
| `geography` | Catálogo territorial español |
| `townhall` | Administración municipal y autorización territorial |
| `sport` | Catálogo deportivo de solo lectura |
| `event` | Ciclo de vida, búsqueda e historial de eventos |
| `registration` | Inscripciones, participantes, plazas y reconfirmación |
| `notification` | Notificaciones persistentes, lectura y eliminación |
| `operator` | Administración privada y auditoría |
| `maintenance` | Operaciones de mantenimiento independientes |

Las transacciones explícitas, restricciones de base de datos y comprobaciones de autorización protegen las invariantes del negocio.

---

### Ciclo de Vida de los Eventos

```mermaid
stateDiagram-v2

    state "Publicado" as PUBLISHED

    state "En curso" as IN_PROGRESS

    state "Finalizado" as COMPLETED

    state "Cancelado" as CANCELLED

    [*] --> PUBLISHED: Creación

    PUBLISHED --> IN_PROGRESS: Inicio alcanzado

    IN_PROGRESS --> COMPLETED: Fin alcanzado

    PUBLISHED --> COMPLETED: Fin previo a la sincronización

    PUBLISHED --> CANCELLED: Cancelación autorizada

    IN_PROGRESS --> CANCELLED: Cancelación si está permitida

    COMPLETED --> [*]: Eliminación autorizada del historial

    CANCELLED --> [*]: Eliminación autorizada del historial
```

El backend determina el estado de los eventos mediante sus fechas y las reglas de negocio.

El diagrama representa el ciclo de vida conceptual. Las operaciones permitidas se concretan en los contratos REST y las reglas implementadas.

---

### Concurrencia e Integridad Transaccional

SportMate evita las sobreinscripciones cuando varios ciudadanos intentan ocupar simultáneamente las plazas disponibles de un evento.

```mermaid
sequenceDiagram

    actor A as Ciudadano A

    actor B as Ciudadano B

    participant API as API REST Spring Boot

    participant DB as PostgreSQL

    Note over API,DB: Una plaza disponible

    par Peticiones concurrentes

        A->>API: Inscribirse en evento

    and

        B->>API: Inscribirse en evento

    end

    API->>DB: Validación transaccional de plazas

    DB-->>API: Inscripción confirmada

    API-->>A: Inscripción aceptada

    API->>DB: Segunda petición comprueba disponibilidad

    DB-->>API: Sin plazas disponibles

    API-->>B: Inscripción rechazada

    Note over A,DB: Solo una inscripción tiene éxito
```

El backend controla la capacidad de los eventos mediante gestión transaccional de la concurrencia.

La integridad de las inscripciones no depende de la información disponible en la interfaz del cliente.

---

### Autenticación y Gestión de Sesiones

```mermaid
sequenceDiagram

    actor U as Usuario

    participant C as Aplicación cliente

    participant API as Spring Security

    participant DB as PostgreSQL

    U->>C: Introducir credenciales

    C->>API: Solicitud de autenticación

    API->>DB: Validar credenciales

    DB-->>API: Datos de autenticación

    opt Administrador municipal

        API-->>C: MFA obligatorio

        U->>C: Introducir código TOTP

        C->>API: Verificar MFA

    end

    API-->>C: Access token y refresh token

    C->>API: Petición REST autenticada

    API-->>C: Recurso protegido

    Note over C,API: Caduca el access token

    C->>API: Solicitud de renovación

    API->>DB: Validar y rotar sesión

    DB-->>API: Sesión actualizada

    API-->>C: Nuevos tokens
```

Los administradores municipales deben completar el cambio de contraseña requerido y la verificación MFA antes de obtener access tokens normales.

---

### Seguridad

| Mecanismo | Implementación |
|---|---|
| Access tokens | JWT RS256 firmado |
| Duración del access token | 15 minutos |
| Claves RSA | 3072 bits |
| Refresh tokens | Tokens opacos |
| Protección de refresh tokens | Almacenamiento mediante hash |
| Ciclo de vida de refresh tokens | Rotación y revocación |
| Duración de sesión renovable | 30 días |
| Protección de contraseñas | BCrypt |
| MFA municipal | TOTP obligatorio de seis dígitos |
| Cifrado de secretos MFA | AES-256-GCM |
| Protección de autenticación | Limitación de intentos por cuenta e IP |
| Seguridad de sesiones | Comprobación de revocación en servidor |
| Autorización | Control de acceso basado en roles |
| Protección de recursos | Validación de propiedad |
| Aislamiento municipal | Autorización territorial en servidor |
| Transporte API | HTTPS |
| Transporte PostgreSQL | TLS con `verify-full` |
| Ejecución del contenedor | Usuario sin privilegios root |
| Credenciales de producción | Google Secret Manager |
| Permisos de infraestructura | IAM específico y cuentas de servicio independientes |

El operador de la plataforma no constituye un rol público de la API.

Las operaciones privilegiadas se realizan exclusivamente mediante la consola privada y desde infraestructura autorizada.

Las contraseñas, claves privadas, refresh tokens y secretos de registro TOTP nunca deben publicarse en repositorios, capturas de pantalla ni registros de aplicación.

---

### Infraestructura de Producción

```mermaid
flowchart LR

    C["Clientes Android y Desktop"]

    R["Google Cloud Run<br/>API Spring Boot"]

    AR["Artifact Registry"]

    SM["Google Secret Manager"]

    J["Cloud Run Job<br/>Mantenimiento de base de datos"]

    CS["Cloud Scheduler<br/>Configurado y pausado"]

    P[("Neon PostgreSQL 17")]

    O["Consola privada autorizada"]

    L["Google Cloud Logging"]

    C -->|HTTPS| R

    AR --> R
    AR --> J

    SM --> R
    SM --> J

    R -->|TLS verify-full| P

    J -->|TLS verify-full| P

    CS -.->|OAuth 2.0| J

    O -->|TLS verify-full| P

    R --> L
    J --> L

    classDef cloud fill:#1e40af,color:#fff
    classDef database fill:#4338ca,color:#fff
    classDef security fill:#92400e,color:#fff

    class R,AR,J,CS,L cloud
    class P database
    class SM,O security
```

#### Configuración de Infraestructura

| Recurso | Configuración |
|---|---|
| Proveedor cloud | Google Cloud Platform |
| Región de despliegue | Europe West 2 - Londres |
| Entorno de ejecución | Google Cloud Run |
| Proveedor de base de datos | Neon |
| Motor de base de datos | PostgreSQL 17 |
| Región de base de datos | Londres |
| Registro de contenedores | Artifact Registry |
| Gestión de secretos | Google Secret Manager |
| CPU | 1 vCPU |
| Memoria | 1 GiB |
| Instancias mínimas | 0 |
| Instancias máximas | 1 |
| Transporte API | HTTPS |
| Cifrado de base de datos | TLS verify-full |
| Mantenimiento | Cloud Run Job independiente |
| Programación | Cloud Scheduler configurado, validado y pausado |

Las imágenes Docker se identifican mediante el commit del código fuente correspondiente.

Las credenciales y claves criptográficas de producción se mantienen fuera del repositorio Git.

La infraestructura utiliza escalado a cero y recursos limitados para reducir los costes operativos.

El uso de recursos gratuitos es un objetivo, no una garantía. Las alertas presupuestarias no constituyen un límite obligatorio de gasto.

---

### Ejecución Local

#### Requisitos

- Java 25.
- Git.
- Docker Desktop.
- PowerShell en Windows.
- Maven Wrapper incluido en el repositorio.

#### Configuración del Entorno

Configura el archivo local `.env` a partir de `.env.example`.

Genera un almacén RSA PKCS12 externo y una clave AES aleatoria de 32 bytes codificada en Base64 para el cifrado MFA local.

No utilices credenciales de ejemplo en producción ni almacenes claves privadas en Git.

#### Iniciar PostgreSQL

```powershell
docker compose up -d
```

#### Compilar y Ejecutar las Pruebas

```powershell
.\mvnw.cmd clean verify
```

#### Iniciar el Backend

```powershell
.\mvnw.cmd spring-boot:run
```

Dirección de la API local:

```text
http://localhost:8080
```

Las pruebas automatizadas utilizan PostgreSQL aislado mediante Testcontainers y no necesitan acceso a la base de datos de producción.

El envío de notificaciones push mediante Firebase está desactivado por defecto.

---

### Consola Privada de Administración

La plataforma dispone de una interfaz independiente de administración mediante Java CLI.

La consola permite realizar operaciones privilegiadas sin exponer endpoints HTTP de superadministración.

Después de compilar el proyecto, ejecuta el siguiente comando desde la raíz del repositorio y con el entorno local configurado:

```powershell
java -jar target\sportmate-backend-0.0.1-SNAPSHOT.jar --spring.profiles.active=operator --spring.main.web-application-type=none --sportmate.push.enabled=false
```

El perfil de operador inicia una consola interactiva sin servidor HTTP.

#### Responsabilidades del Operador

- Registrar y desactivar ayuntamientos.
- Dar de alta administradores municipales.
- Gestionar cuentas.
- Restablecer contraseñas.
- Restablecer configuraciones MFA.
- Revocar sesiones activas.
- Consultar estadísticas globales.
- Consultar registros persistentes de auditoría.

La ejecución contra producción requiere autorización independiente, acceso a los secretos correspondientes e infraestructura de confianza.

---

### Pruebas y Calidad del Software

La última validación reportada del backend finalizó correctamente.

| Resultado | Cantidad |
|---|---:|
| Pruebas ejecutadas | **302** |
| Pruebas superadas | **302** |
| Fallos | **0** |
| Errores | **0** |
| Omitidas | **0** |

#### Áreas Cubiertas por las Pruebas

- Lógica de negocio.
- Autenticación.
- Autorización.
- Gestión de tokens JWT.
- Rotación de refresh tokens.
- Revocación de sesiones.
- MFA municipal.
- Aislamiento territorial.
- Persistencia.
- Integridad transaccional.
- Concurrencia y capacidad de eventos.
- Gestión de participantes.
- Gestión de notificaciones.
- Ciclo de vida de eventos.
- Coherencia del contrato REST.
- Prevención de regresiones.

Las pruebas de integración utilizan PostgreSQL mediante Testcontainers.

#### Validación en Producción

Además de las pruebas automatizadas, se realizaron comprobaciones funcionales sobre la infraestructura desplegada:

- Conexión con PostgreSQL y migraciones Flyway.
- Acceso HTTPS.
- Autenticación de endpoints protegidos.
- Registro e inicio de sesión de ciudadanos.
- Eliminación de cuentas.
- Emisión de JWT.
- Rotación de refresh tokens.
- Revocación de sesiones.
- Cambio obligatorio de contraseña municipal.
- Configuración y autenticación MFA mediante TOTP.
- Consulta autenticada del contexto territorial.
- Tratamiento de caracteres UTF-8.
- Estadísticas y auditoría del operador.
- Ejecución del mantenimiento mediante Cloud Run.
- Invocación de Cloud Scheduler.
- Comprobación de manipulación de cabeceras IP desde la conexión utilizada.

Después del despliegue inicial, el backend se amplió para incorporar nuevas funcionalidades de notificaciones, participantes y ciclo de vida de eventos.

Las actualizaciones se desplegaron sin recrear la base de datos de producción ni sustituir la arquitectura global.

Estas comprobaciones no sustituyen una auditoría de seguridad independiente, pruebas de carga ni garantías de disponibilidad bajo condiciones reales de uso.

---

### Integración End-to-End

```mermaid
sequenceDiagram

    actor M as Administrador municipal

    actor U as Ciudadano

    participant D as SportMate Desktop

    participant API as SportMate Backend

    participant DB as PostgreSQL

    participant A as SportMate Android

    M->>D: Crear evento municipal

    D->>API: Enviar evento

    API->>DB: Persistir evento

    API-->>D: Evento creado

    U->>A: Descubrir eventos

    A->>API: Consultar eventos disponibles

    API->>DB: Recuperar eventos

    DB-->>API: Datos de eventos

    API-->>A: Eventos disponibles

    U->>A: Inscribirse en evento

    A->>API: Solicitar inscripción

    API->>DB: Validar plazas y registrar

    API-->>A: Inscripción confirmada

    M->>D: Consultar participantes

    D->>API: Solicitar participantes

    API->>DB: Recuperar inscripciones

    API-->>D: Listado actualizado
```

Ambas aplicaciones consumen los servicios del mismo backend, comparten las reglas de negocio y consultan los datos centralizados.

Los flujos implementados abarcan la gestión de eventos, inscripciones, administración de participantes y notificaciones persistentes.

---

### Documentación

| Documento | Descripción |
|---|---|
| [Contrato OpenAPI](docs/openapi.json) | Operaciones REST, esquemas y autenticación |
| [Integración de clientes](docs/client-integration.md) | Integración Android y Desktop |
| [Estándares de desarrollo](docs/code-style.md) | Nombres, organización y convenciones |
| [Despliegue en producción](docs/deployment.md) | Infraestructura y operación |
| [Datos geográficos](docs/geography/GEOGRAPHY_DATA.md) | Fuentes e importación territorial |
| [Informe de importación geográfica](docs/geography/geography_import_report.json) | Resultados de importación |
| [Revisión F14](docs/F14-review.md) | Revisión histórica de documentación y contrato |

---

### Swagger UI

El contrato OpenAPI puede visualizarse mediante un contenedor local de Swagger UI:

```powershell
docker run --rm -p 127.0.0.1:8081:8080 -e SWAGGER_JSON=/docs/openapi.json -e SUPPORTED_SUBMIT_METHODS=[] -e VALIDATOR_URL=none --mount "type=bind,source=$($PWD.Path)\docs,target=/docs,readonly" docker.swagger.io/swaggerapi/swagger-ui
```

Abre la siguiente dirección en el navegador:

```text
http://localhost:8081
```

El visor es local y de solo lectura.

No añade un endpoint Swagger público al backend.

---

### Estándares de Desarrollo

El proyecto sigue las convenciones SDOS Kotlin Code Style adaptadas a Java.

Principios aplicados:

- SOLID.
- Single Responsibility Principle.
- KISS.
- Separación de responsabilidades.
- Límites transaccionales explícitos.
- Nombres descriptivos.
- Constantes centralizadas.
- Modularidad.
- Mantenibilidad.
- Testabilidad.
- Ausencia de abstracciones innecesarias.

#### Flujo de Desarrollo

```mermaid
flowchart LR

    A["Requisitos"]

    B["Rama funcional"]

    C["Implementación"]

    D["Validación automatizada"]

    E["Commit descriptivo"]

    F["Integración"]

    G["Despliegue"]

    A --> B --> C --> D --> E --> F --> G

    D -->|Error de validación| C
```

El desarrollo se organiza mediante bloques funcionales coherentes, validaciones automatizadas, commits descriptivos e integración controlada en `main`.

El historial Git se ha analizado mediante Gitleaks.

Existe una excepción específica y documentada para un vector público de prueba del estándar RFC 6238.

---

### Alcance y Estado del Proyecto

SportMate está finalizado como MVP funcional end-to-end.

| Componente | Estado |
|---|---|
| Desarrollo backend | Finalizado |
| Aplicación Android | Finalizada |
| Aplicación Desktop | Finalizada |
| Consola privada | Finalizada |
| Integración REST | Finalizada |
| Despliegue en producción | Operativo |
| Migraciones de base de datos | Validadas |
| Autenticación y autorización | Validadas |
| MFA municipal | Validado |
| Gestión de participantes | Implementada |
| Ciclo de vida de eventos | Implementado |
| Gestión persistente de notificaciones | Implementada |
| Mantenimiento de base de datos | Validado |
| Cloud Scheduler | Configurado y pausado |

El MVP excluye deliberadamente las reservas de instalaciones deportivas, los pagos y el chat.

Su responsabilidad es facilitar la gestión deportiva municipal, la organización de eventos y la participación ciudadana.

Las posibles evoluciones se centran en aumentar la madurez operativa del producto, no en completar funcionalidades esenciales pendientes:

- Pruebas adicionales de rendimiento y carga.
- Auditoría independiente de seguridad.
- Monitorización avanzada de producción.
- Ejercicios de recuperación ante fallos.
- Validaciones territoriales adicionales.
- Nuevos canales de entrega de notificaciones cuando sean necesarios.

---

### Proyectos Relacionados

| Repositorio | Descripción |
|---|---|
| [SportMate Backend](https://github.com/NilsonDevCode/sportmate-backend#readme) | Backend centralizado Java y consola privada |
| [SportMate](https://github.com/NilsonDevCode/SportMate#readme) | Aplicación Android nativa para ciudadanos |
| [SportMate Desktop](https://github.com/NilsonDevCode/SportMate-Desktop#readme) | Aplicación de escritorio para administración municipal |

---

<p align="center">
  <strong>SportMate — End-to-End Software Engineering Portfolio Project</strong>
</p>

<p align="center">
  Java · Kotlin · Spring Boot · Software Architecture · Cloud · Security
</p>

<p align="center">
  Modular Monolith · Multi-Tenancy · REST API · SaaS-Oriented Architecture
</p>

<p align="center">
  Developed by <a href="https://github.com/NilsonDevCode">Nilson Ochoa Martínez</a>
</p>

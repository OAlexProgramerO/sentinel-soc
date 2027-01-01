# Sentinel SOC

**Defensive Security Operations Center backend · Java 25 LTS · Spring Boot**

Sentinel SOC is a defensive backend and versioned REST API. The long-term goal is to receive authorized security events, normalize them, evaluate explainable detection rules, and support alert triage and incident investigation. V0.6.0 establishes enforceable package-module boundaries around the existing identity, asset, audit, and platform responsibilities. The implementation remains an early foundation: a synthetic asset registry and its audit trail. It does not implement event ingestion or processing, detection rules, alerts, or incident workflows. Asset name and description limits count Unicode code points consistently across the API, Java validation, and PostgreSQL. Invalid asset requests return safe, field-specific details when the field can be identified. Automated tests verify that runtime OpenAPI for existing asset and audit routes, parameters, and responses matches the checked-in contract. PostgreSQL integration tests also verify that the runtime role cannot alter, delete, or truncate populated audit entries. Public liveness and readiness endpoints report only `UP` or `DOWN`; readiness failure returns HTTP 503 without database diagnostics. Configuration validation rejects missing or blank database connection settings; regression tests verify error responses and logs do not disclose exception details. GitHub Actions verifies annotated version tags against `main` and publishes releases after Maven verification; the release workflow is configured to publish `v0.6.0` as a stable (non-prerelease) release. This release classification does not claim production stability. A separate non-blocking audit reports tag, release, and documented-version inconsistencies.

The Angular console `sentinel-console` is a separate future project. This repository contains no frontend and does not depend on `sentinel-console` or other roadmap projects.

## What is implemented

The application is a modular monolith: one Spring Boot process, one versioned HTTP API, and one PostgreSQL database. The current request flow is:

```mermaid
flowchart LR
    Client[API client] --> Security[Spring Security<br/>authenticated principal and permissions]
    Security -->     Controllers[REST adapters and DTO validation]
    Controllers --> AssetService[Asset application service]
    AssetService --> AssetPort[Asset persistence port]
    AssetService --> AuditContract[Audit application contract]
    AuditContract --> AuditService[Audit application service]
    AssetPort --> AssetJdbc[Asset JDBC adapter]
    AuditService --> AuditPort[Audit persistence port]
    AuditPort --> AuditJdbc[Audit JDBC adapter]
    AssetJdbc --> PostgreSQL[(PostgreSQL 17<br/>Flyway-managed schema)]
    AuditJdbc --> PostgreSQL
    AssetService -->|same transaction| AuditService
```

Protected requests require a trusted upstream security adapter to provide a `SentinelPrincipal` and granted role authorities. This repository does **not** configure an identity provider, sign-in flow, token validation, or a production authentication adapter. The diagram describes the application boundary; it does not imply those external identity pieces are included.

An asset mutation and its audit record share a database transaction:

```mermaid
sequenceDiagram
    actor Client
    participant Security as Spring Security
    participant API as AssetController
    participant Service as AssetService
    participant AssetRepo as Asset JDBC adapter
    participant Audit as Audit application contract
    participant AuditRepo as Audit JDBC adapter
    Client->>Security: Authenticated asset:manage request
    Security->>API: Authorized request with SentinelPrincipal
    API->>Service: register / update / deactivate plus actor ID
    Service->>AssetRepo: Change asset
    Service->>Audit: Append event in the active transaction
    Audit->>AuditRepo: Insert audit row
    AuditRepo-->>Service: Both writes commit together
    Service-->>Client: Safe asset response
```

Asset reads and audit-history/event-detail reads use the existing `asset:read` permission. Audit history is bounded and chronologically ordered. The event-detail endpoint looks up one persisted event by UUID and returns only its ID, target asset ID, action, and occurrence time.

## Architecture and package boundaries

The package structure follows implemented capabilities. Future event, detection, alert, and incident capabilities are proposals, not implemented modules.

| Package | Current responsibility |
|---|---|
| `asset.api` | Asset HTTP routes, request validation, and safe response DTOs. |
| `asset.application` | Asset lifecycle use cases, inventory filters, and transaction boundaries; depends on its persistence port and the audit application contract. |
| `asset.domain` | Asset state and lifecycle invariants. |
| `asset.application.port`, `asset.infrastructure` | Asset persistence contract and its parameterized JDBC implementation. |
| `audit.application` | Audit operations, public application contract, bounded query, and audit response types. |
| `audit.application.port`, `audit.infrastructure` | Audit persistence contract and JDBC implementation; owns audit-table SQL. |
| `identity.application`, `identity.application.port`, `identity.infrastructure` | Actor mapping use case, public identity/role contracts, persistence port, and JDBC implementation. No identity provider is configured. |
| `shared.security` | Trusted-principal resolution, Spring Security adaptation, and safe authentication errors. |
| `shared.web`, `api.web` | Request IDs and Problem Details support; the API adapter owns cross-module HTTP exception mapping. |
| `health.api`, `health.application` | Public liveness and database readiness checks. |
| `info.api`, `info.application` | Non-sensitive application name, version, and API base-path information. |
| `shared.configuration` | Application properties and OpenAPI metadata configuration. |

The current write flow is synchronous. There is no message broker or distributed transaction. `AssetService` owns the asset-plus-audit transaction; audit append requires an active transaction. Identity, asset, and audit own separate persistence ports and JDBC adapters. Flyway migrations are the only schema-evolution mechanism. The unused Spring Data JPA/Hibernate dependency was removed; persistence remains JDBC.

## Technology stack

Versions below reflect the current build and local container configuration, rather than the proposed values in the older planning baseline.

| Technology | Current use |
|---|---|
| Java 25 LTS | Build and test runtime; enforced by Maven and used by CI. |
| Spring Boot 4.1.2 | Application configuration, dependency management, packaging, and startup. |
| Spring MVC | Versioned REST controllers and JSON HTTP handling. |
| Spring Security | Stateless request authorization and permission checks. No identity provider or token adapter is configured. |
| Jakarta Bean Validation | Request DTO and query-parameter boundary validation. |
| PostgreSQL 17 | Relational storage for actors, assets, and audit entries; Compose and Testcontainers use `postgres:17-alpine`. |
| Spring JDBC (`JdbcTemplate`) | Current asset and audit repository queries, including parameterized filters and event lookup. |
| Flyway 12.4.0 | Versioned schema migrations under `src/main/resources/db/migration`. |
| PostgreSQL JDBC 42.7.14 / Spring JDBC 7.0.10 | Resolved runtime/query dependencies. |
| Spring Boot Actuator | Health infrastructure; public API checks are `/api/v1/health/live` and `/api/v1/health/ready`. |
| Springdoc OpenAPI 3.2.0 | Runtime API description in enabled local/test profiles; the checked-in contract is `docs/api/openapi.yaml`. |
| Maven Wrapper 3.10.2 | Reproducible build entry point (`mvnw` / `mvnw.cmd`). |
| JUnit Jupiter, Spring Boot Test, Testcontainers | Unit, MVC/security, and PostgreSQL-backed integration tests. PostgreSQL integration tests require Docker; they are skipped when Docker is unavailable. |
| Spotless 3.12.0 and Google Java Format 2.0.0 | Java formatting check in the Maven verification lifecycle. |
| ArchUnit 1.4.1 | Test-scoped module boundary and dependency-direction rules. |
| Docker Compose | Local PostgreSQL and application stack; CI also validates Compose and starts the stack. |

The Maven dependency-management BOM supplies versions for dependencies not independently pinned in `pom.xml`.

## Implemented releases through V0.6.0

| Release | Implemented capability |
|---|---|
| `V0.2.0` | Provider-independent actor/role primitives and synthetic asset registry foundation. These primitives do not provide authentication. |
| `V0.2.1` | Asset validation, active/inactive lifecycle, bounded reads, authorization boundaries, and transactional audit entries for registration, update, and deactivation. |
| `V0.2.2` | Asset inventory filters for exact `assetType` and `status`, bounded case-insensitive literal name search, deterministic pagination, and exact filtered totals. |
| `V0.2.3` | Read-only, bounded audit history for an existing asset. Responses expose action and occurrence time; ordering is chronological with a stable tie-breaker. |
| `V0.2.4` | Optional `eventType`, `from`, and `to` audit-history filters. Date bounds are inclusive ISO-8601 date-times with offsets; filters combine before pagination. |
| `V0.2.5` | Read-only lookup of one asset audit event by UUID, returning event ID, asset ID, action, and occurrence time. |
| `V0.3.0` | Asset name and description limits count Unicode code points consistently with PostgreSQL; integration coverage verifies active/inactive inventory results across deactivation. |
| `V0.3.1` | Updated CI actions to maintained Node.js 24 releases; Maven, tests, Compose validation, and PostgreSQL startup behavior are preserved. |
| `V0.4.0` | Verified ADMIN/ANALYST/AUDITOR permissions across existing asset routes, including deny-by-default handling and safe authorization errors. |
| `V0.4.1` | Aligned release metadata and synchronized README, changelog, roadmap, OpenAPI, and verification documentation; no backend functionality changed. |
| `V0.5.1` | Added safe field-specific validation details for invalid asset parameters and PostgreSQL regression coverage for filtered pagination, transaction rollback, and concurrent lifecycle conflicts. No new SOC capabilities or routes were added. |
| `V0.5.2` | Verified PostgreSQL audit-history ordering and pagination across pages that split records with identical timestamps. The existing `occurred_at ASC, id ASC` query was already deterministic; no runtime behavior changed. |
| `V0.5.3` | Added automated checks for the existing asset API's OpenAPI paths, parameters, schemas, and responses; documented the already-implemented safe `500` response. No endpoints or SOC capabilities were added. |
| `V0.5.5` | Added runtime OpenAPI checks against the checked-in contract and corrected generated parameter constraints and response definitions. No API routes, authorization, database behavior, or SOC capabilities changed. |
| `V0.5.6` | Strengthened PostgreSQL integration coverage to deny `UPDATE`, `DELETE`, and `TRUNCATE` against a populated audit table using the runtime role, and verified the audit row remains intact. No database permissions or application behavior changed. |
| `V0.5.7` | Added tag-triggered GitHub Actions verification and GitHub Release publication for annotated `vMAJOR.MINOR.PATCH` tags whose commits are in `main`. No application behavior or SOC capabilities changed. |
| `V0.5.8` | Added a non-blocking Git release-history audit for tag targets, `main` ancestry, GitHub Releases, documented versions, and prerelease metadata; reports are available as workflow summaries and artifacts. No tags or releases are changed automatically. |
| `V0.5.9` | Added health endpoint tests for liveness, successful readiness, unavailable/invalid database checks, exact response bodies, HTTP status codes, and absence of database diagnostics; corrected health endpoint OpenAPI descriptions and response schemas. Runtime behavior is unchanged. |
| `V0.5.10` | Rejects missing or blank required database settings at startup and adds regression tests for secret-like values in `/api/v1/info`, health/error responses, and logs. Documents required environment variables and safe local setup; database permissions and API behavior are unchanged. |
| `V0.5.11`–`V0.5.13` | Verified HTTP security headers, Problem Details behavior, and request-correlation handling; no API routes or business behavior changed. |
| `V0.6.0` | Separates identity, asset, audit, API, and platform responsibilities; moves persistence behind application ports; exposes audit operations through an application contract; requires audit append to join asset transactions; and adds ArchUnit rules for domain/framework separation, adapter isolation, controller behavior, and module cycles. Existing API and database semantics are preserved. |

### API routes

The API base path is `/api/v1`.

| Route | Access | Behavior |
|---|---|---|
| `GET /info` | Public | Returns non-sensitive application information. |
| `GET /health/live` | Public | Reports process liveness. |
| `GET /health/ready` | Public | Checks database connectivity and reports readiness. |
| `GET /assets` | `asset:read` | Lists assets with optional `assetType`, `status`, and `search`, plus bounded `page`/`size`. |
| `POST /assets` | `asset:manage` | Registers a synthetic asset and appends its audit entry transactionally. |
| `GET /assets/{assetId}` | `asset:read` | Retrieves one asset. |
| `PUT /assets/{assetId}` | `asset:manage` | Updates an active asset and appends its audit entry transactionally. |
| `POST /assets/{assetId}/deactivate` | `asset:manage` | Deactivates an active asset and appends its audit entry transactionally. |
| `GET /assets/{assetId}/audit-history` | `asset:read` | Reads bounded, filtered audit history with exact filtered totals. |
| `GET /assets/audit-events/{eventId}` | `asset:read` | Reads safe details for one audit event; unknown IDs return `404 AUDIT_EVENT_NOT_FOUND`. |

The asset inventory page range is 0–1000 and page size is 1–100. Audit history accepts the same bounds. The event-type filter accepts `ASSET_REGISTERED`, `ASSET_UPDATED`, and `ASSET_DEACTIVATED`. Invalid filters return a safe Problem Details response. See the [OpenAPI contract](docs/api/openapi.yaml) and [asset query](docs/asset-inventory-query.md), [audit history](docs/asset-audit-history.md), and [event detail](docs/asset-audit-event-details.md) contracts for exact semantics.

## Security, authorization, and audit

- Authorization is stateless, least-privilege, and deny-by-default. Unmatched routes are denied.
- The current role mapper recognizes `ROLE_SENTINEL_SOC_ADMIN`, `ROLE_SENTINEL_SOC_ANALYST`, and `ROLE_SENTINEL_SOC_AUDITOR`. Administrators receive `asset:read` and `asset:manage`; analysts and auditors receive `asset:read`.
- Those authorities must come from a trusted authentication adapter. No OIDC provider, sign-in UI, token validation, or role-claim integration is configured in this release.
- Mutating asset operations append one of the existing successful actions (`ASSET_REGISTERED`, `ASSET_UPDATED`, `ASSET_DEACTIVATED`) in the same transaction as the asset change.
- Audit rows reference the actor and target asset. PostgreSQL integration tests verify that the runtime role is denied update, delete, and truncate operations on a populated audit table and that the row remains intact. This is an append-only database permission boundary, not a claim of cryptographic or tamper-proof immutability.
- Audit history responses expose only action and timestamp. Event details additionally expose event ID and target asset ID. Neither response exposes the actor UUID or outcome column.
- Invalid input and domain failures use safe RFC 9457 Problem Details. Structured logs avoid including sensitive request payloads by default.
- Liveness and readiness responses do not disclose database details; readiness checks connectivity only.

See the [threat model](docs/security/threat-model.md), [verification checklist](docs/security/verification-checklist.md), and [open decisions](docs/06-open-decisions.md). These documents are planning and review artifacts; their presence is not a claim that every proposed control has been implemented or certified.

## Run locally

### Requirements

- JDK 25 LTS.
- Docker Engine/Desktop with Docker Compose for the simplest local run and PostgreSQL integration tests.
- The Maven Wrapper is included; a global Maven installation is not required.

### Configuration

The local profile reads `.env` as a properties file. Copy `.env.example` to `.env` and set unique local values; `.env` and `.env.*` are ignored by Git (except the tracked `.env.example`). Never put real credentials in source, tests, or logs.

| Variable | Required when | Default / purpose |
|---|---|---|
| `POSTGRES_ADMIN_PASSWORD` | Running Docker Compose | No default; local PostgreSQL administrator password. |
| `DB_PASSWORD` | Running the application | No default; application database password. |
| `DB_MIGRATION_USERNAME` | Running the application | No local default; database migration account. Docker Compose defaults it to `sentinel_migrator`. |
| `DB_MIGRATION_PASSWORD` | Running the application | No default; database migration account password. |
| `DB_URL` | Production profile | Local default: `jdbc:postgresql://localhost:5432/sentinel_soc`. |
| `DB_USERNAME` | Production profile | Local default: `sentinel_app`. |
| `POSTGRES_PORT`, `SERVER_PORT` | Optional | Local defaults: `5432` and `8080`. |

Production requires nonblank `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_MIGRATION_USERNAME`, and `DB_MIGRATION_PASSWORD`. Optional connection-pool settings use profile-specific defaults. The application rejects missing or blank required database settings during startup; use distinct local values and do not reuse production credentials.

### Start the application and database

From PowerShell:

```powershell
git clone https://github.com/OAlexProgramerO/sentinel-soc.git
Set-Location sentinel-soc
Copy-Item .env.example .env
# Set unique local values for POSTGRES_ADMIN_PASSWORD, DB_PASSWORD, and DB_MIGRATION_PASSWORD in .env.
.\mvnw.cmd clean package
docker compose up --build
```

Or from Bash:

```bash
git clone https://github.com/OAlexProgramerO/sentinel-soc.git
cd sentinel-soc
cp .env.example .env
# Set unique local values for POSTGRES_ADMIN_PASSWORD, DB_PASSWORD, and DB_MIGRATION_PASSWORD in .env.
./mvnw clean package
docker compose up --build
```

The default application and PostgreSQL ports are `8080` and `5432`, bound to localhost. PostgreSQL data is stored in the named `sentinel-postgres-data` volume. Check public endpoints with:

```text
http://localhost:8080/api/v1/health/live
http://localhost:8080/api/v1/health/ready
http://localhost:8080/api/v1/info
```

Protected asset routes cannot be exercised as a signed-in user until a trusted authentication adapter supplies the required principal and role authorities. Starting the local stack does not configure a login or issue credentials. Stop the stack with `docker compose down`; this keeps the named database volume.

### Run verification

```powershell
.\mvnw.cmd clean verify
```

```bash
./mvnw clean verify
```

This compiles with Java 25, runs unit and MVC/security tests, runs PostgreSQL/Testcontainers integration tests when Docker is available, packages the application, and checks Java formatting. When Docker is not available, the PostgreSQL integration tests are skipped; do not treat skipped integration tests as passed. GitHub Actions runs Maven verification, validates the Compose configuration, and starts the application with PostgreSQL.

## Repository map

```text
.
├── .github/workflows/ci.yml       # Maven, Compose, and startup verification
├── .mvn/                          # Maven Wrapper configuration
├── docker/postgres/               # Local database role initialization
├── docs/                          # Architecture, API, security, roadmap, and evidence
├── prompts/                       # Engineering task prompts
├── src/main/java/io/sentinel/soc/
│   ├── asset/{api,application,application.port,domain,infrastructure}/
│   ├── audit/{application,application.port,infrastructure}/
│   ├── api/web/
│   ├── health/{api,application}/
│   ├── identity/{application,application.port,infrastructure}/
│   ├── info/{api,application}/
│   └── shared/{configuration,security,web}/
├── src/main/resources/db/migration/ # Flyway schema history
├── src/test/java/io/sentinel/soc/   # Unit, MVC, security, PostgreSQL tests
├── Dockerfile
├── compose.yaml
├── .env.example
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
└── README.es.md
```

## Current limits and V1.0.0 direction

The V0.6.0 architecture foundation remains a small asset and audit implementation. It does **not** implement event ingestion, source registry, event normalization, detection rules, alerts, incident workflows, a frontend, external integrations, or production deployment. No authentication provider is configured. Repository license, identity provider, event volume/size limits, retention, and deployment target remain open decisions; see [Q-004 and the decision register](docs/06-open-decisions.md).

The following capabilities are proposals, not delivered functionality. The earlier proposed `V0.5.0` detection milestone was not implemented; subsequent `V0.5.x` releases addressed API quality and documentation. Future feature version assignments have not been approved.

| Proposed capability | Status |
|---|---|
| Authorized event ingestion, source registration, and event normalization | Not implemented; schema, source identity, and product decisions remain prerequisites. |
| Versioned detection rules and explainable match evidence | Not implemented; requires an approved event model and ingestion scope. |
| Alert lifecycle and authorized triage | Not implemented; depends on approved detection-to-alert behavior. |
| Incident workflow | Not implemented; scope and closure criteria remain proposals. |
| Operational metrics, retention, backup/restore, and deployment guidance | Not implemented; decisions and operational evidence are pending. |
| Security/performance hardening and release-candidate validation | Not implemented as roadmap milestones; require measured behavior, threat review, and end-to-end installation evidence. |
| Stable `V1.0.0` release | A target only; requires owner-approved requirements and passing verification evidence. |

See the [implementation roadmap](docs/implementation-roadmap.md), [project scope](docs/01-product-scope.md), and [verification record](docs/verification-record.md). Roadmap diagrams and module descriptions are proposals unless explicitly marked implemented.

## License and language

No repository license has been selected. Technical source, API contracts, and engineering documentation are maintained in English. This README contains the complete English guide first and the Spanish translation under `## Español`; the [standalone Spanish guide](README.es.md) is also available.

---

## Español

# Sentinel SOC

**Backend defensivo de Centro de Operaciones de Seguridad · Java 25 LTS · Spring Boot**

Sentinel SOC es un backend defensivo y una API REST versionada. El objetivo a largo plazo es recibir eventos de seguridad autorizados, normalizarlos, evaluar reglas de detección explicables y permitir la clasificación de alertas y la investigación de incidentes. La implementación actual, verificada hasta **V0.6.0**, aplica límites modulares verificables y sigue siendo una base inicial: un registro sintético de activos y su historial de auditoría. No implementa ingesta ni procesamiento de eventos, reglas de detección, alertas ni flujos de incidentes. Los límites del nombre y la descripción cuentan puntos de código Unicode de forma coherente en la API, la validación Java y PostgreSQL. Las solicitudes inválidas de activos devuelven detalles seguros y específicos del campo cuando es posible identificarlo. Las pruebas automáticas verifican que el OpenAPI generado en runtime para las rutas, parámetros y respuestas existentes de activos y auditoría coincida con el contrato versionado. Las pruebas de integración PostgreSQL también verifican que el rol de runtime no pueda modificar, eliminar ni truncar registros de auditoría existentes. Los endpoints públicos de liveness y readiness solo informan `UP` o `DOWN`; un fallo de readiness devuelve HTTP 503 sin diagnósticos de base de datos. La validación de configuración rechaza ajustes de conexión a la base de datos ausentes o en blanco; las pruebas de regresión verifican que las respuestas de error y los logs no revelen detalles de excepciones. GitHub Actions verifica las etiquetas de versión anotadas y válidas contra `main` y publica un GitHub Release después de la verificación Maven; la configuración excluye `v0.6.0` de prerelease, sin afirmar estabilidad de producción. Otra auditoría no bloqueante informa inconsistencias entre etiquetas, releases y versiones documentadas.

La consola Angular `sentinel-console` es un proyecto futuro separado. Este repositorio no contiene frontend y no depende de `sentinel-console` ni de otros proyectos de la hoja de ruta.

## Qué está implementado

La aplicación es un monolito modular: un proceso Spring Boot, una API HTTP versionada y una base de datos PostgreSQL. El flujo actual de una solicitud es:

```mermaid
flowchart LR
    Client[Cliente API] --> Security[Spring Security<br/>principal autenticado y permisos]
    Security --> Controllers[Controladores HTTP y validación de DTO]
    Controllers --> AssetService[Aplicación de activos]
    AssetService --> AssetPort[Puerto de persistencia de activos]
    AssetService --> AuditContract[Contrato de aplicación de auditoría]
    AuditContract --> AuditService[Aplicación de auditoría]
    AssetPort --> AssetJdbc[Adaptador JDBC de activos]
    AuditService --> AuditPort[Puerto de persistencia de auditoría]
    AuditPort --> AuditJdbc[Adaptador JDBC de auditoría]
    AssetJdbc --> PostgreSQL[(PostgreSQL<br/>esquema administrado por Flyway)]
    AuditJdbc --> PostgreSQL
    AssetService -->|misma transacción| AuditService
```

Las solicitudes protegidas requieren que un adaptador de seguridad confiable proporcione un `SentinelPrincipal` y autoridades de rol concedidas. Este repositorio **no** configura proveedor de identidad, inicio de sesión, validación de tokens ni un adaptador de autenticación para producción. El diagrama representa el límite de la aplicación; no implica que esas piezas externas estén incluidas.

La modificación de un activo y su registro de auditoría comparten una transacción de base de datos:

```mermaid
sequenceDiagram
    actor Client as Cliente
    participant Security as Spring Security
    participant API as AssetController
    participant Service as AssetService
    participant AssetRepo as Adaptador JDBC de activos
    participant Audit as Contrato de aplicación de auditoría
    participant AuditRepo as Adaptador JDBC de auditoría
    Client->>Security: Solicitud asset:manage autenticada
    Security->>API: Solicitud autorizada con SentinelPrincipal
    API->>Service: register / update / deactivate más ID del actor
    Service->>AssetRepo: Cambiar activo
    Service->>Audit: Agregar evento en la transacción activa
    Audit->>AuditRepo: Insertar registro de auditoría
    AuditRepo-->>Service: Ambas escrituras se confirman juntas
    Service-->>Client: Respuesta segura del activo
```

Las lecturas de activos, el historial y los detalles de eventos usan el permiso existente `asset:read`. El historial está acotado y ordenado cronológicamente. El endpoint de detalles busca un evento persistido por UUID y devuelve solo su ID, el ID del activo objetivo, la acción y la hora de ocurrencia.

## Arquitectura y límites de paquetes

La estructura de paquetes refleja el código existente. Los documentos de diseño también describen módulos futuros, pero esas propuestas no son módulos implementados.

| Paquete | Responsabilidad actual |
|---|---|
| `asset.api` | Rutas HTTP de activos, validación de solicitudes y DTO de respuesta seguros. |
| `asset.api` | Rutas HTTP de activos, validación de solicitudes y DTO de respuesta seguros. |
| `asset.application` | Casos de uso del ciclo de vida de activos y límites transaccionales; depende de su puerto de persistencia y del contrato de auditoría. |
| `asset.domain` | Estado de activos e invariantes del ciclo de vida. |
| `asset.application.port`, `asset.infrastructure` | Contrato de persistencia de activos e implementación JDBC parametrizada. |
| `audit.application` | Contrato público de auditoría, operaciones de aplicación y consultas acotadas. |
| `audit.application.port`, `audit.infrastructure` | Puerto de persistencia de auditoría y adaptador JDBC; posee el SQL de la tabla de auditoría. |
| `identity.application`, `identity.application.port`, `identity.infrastructure` | Caso de uso de mapeo de actor, contratos públicos de identidad/rol, puerto de persistencia e implementación JDBC. No se configura proveedor de identidad. |
| `shared.security` | Resolución de principal confiable, adaptación de Spring Security y errores de autenticación seguros. |
| `shared.web`, `api.web` | Identificadores de solicitud y Problem Details; el adaptador API posee el mapeo HTTP de errores entre módulos. |
| `health.api`, `health.application` | Comprobaciones públicas de actividad y disponibilidad de la base de datos. |
| `info.api`, `info.application` | Nombre, versión y ruta base de API no sensibles. |
| `shared.configuration` | Propiedades de la aplicación y configuración de metadatos OpenAPI. |

El flujo de escritura actual es síncrono. No hay broker de mensajes ni transacción distribuida. `AssetService` posee la transacción conjunta de activo y auditoría; la escritura de auditoría exige una transacción activa. Identidad, activos y auditoría tienen puertos de persistencia y adaptadores JDBC separados. Flyway es el único mecanismo de evolución del esquema. Se eliminó la dependencia no utilizada de Spring Data JPA/Hibernate; la persistencia sigue usando JDBC.

## Tecnologías

Las versiones siguientes reflejan la compilación y la configuración de contenedores actuales, no los valores propuestos en el documento de planificación anterior.

| Tecnología | Uso actual |
|---|---|
| Java 25 LTS | Runtime de la aplicación y las pruebas; Maven lo exige y también se usa en el contenedor y CI. |
| Spring Boot 4.1.2 | Configuración de aplicación, gestión de dependencias, empaquetado e inicio. |
| Spring MVC | Controladores REST versionados y manejo HTTP/JSON. |
| Spring Security | Autorización de solicitudes sin estado y comprobación de permisos. No hay proveedor de identidad ni adaptador de tokens configurado. |
| Jakarta Bean Validation | Validación en el límite para DTO de solicitudes y parámetros. |
| PostgreSQL | Almacenamiento relacional de actores, activos y auditoría. Docker Compose usa `postgres:17-alpine`. |
| Spring JDBC (`JdbcTemplate`) | Consultas actuales de activos y auditoría, incluidos filtros parametrizados y consulta por ID de evento. |
| Flyway | Migraciones versionadas en `src/main/resources/db/migration`. |
| ArchUnit 1.4.1 | Pruebas arquitectónicas para dependencias entre módulos, dirección de capas, separación de adaptadores y ciclos. |
| Spring Boot Actuator | Infraestructura de salud; las comprobaciones públicas son `/api/v1/health/live` y `/api/v1/health/ready`. |
| Springdoc OpenAPI 3.2.0 | Descripción de API en runtime en perfiles local/test; el contrato versionado está en `docs/api/openapi.yaml`. |
| Maven Wrapper 3.10.2 | Punto de entrada de compilación reproducible (`mvnw` / `mvnw.cmd`). |
| JUnit Jupiter, Spring Boot Test, Testcontainers | Pruebas unitarias, MVC/seguridad e integración con PostgreSQL. Las pruebas de integración requieren Docker y se omiten si no está disponible. |
| Spotless 3.12.0 y Google Java Format 2.0.0 | Comprobación de formato Java en el ciclo de verificación Maven. |
| Docker Compose | Entorno local de PostgreSQL y aplicación; CI también valida Compose e inicia el stack. |

El BOM de gestión de dependencias de Maven proporciona las versiones de las dependencias que no están fijadas por separado en `pom.xml`.

## Versiones implementadas hasta V0.6.0

| Versión | Capacidad implementada |
|---|---|
| `V0.2.0` | Primitivas independientes del proveedor para actores/roles y base del registro sintético de activos. Estas primitivas no proporcionan autenticación. |
| `V0.2.1` | Validación de activos, ciclo activo/inactivo, lecturas acotadas, límites de autorización y auditoría transaccional para registro, actualización y desactivación. |
| `V0.2.2` | Filtros exactos `assetType` y `status`, búsqueda literal acotada sin distinguir mayúsculas/minúsculas, paginación determinista y totales filtrados exactos. |
| `V0.2.3` | Historial de auditoría de solo lectura y acotado para un activo existente. Las respuestas exponen acción y hora; el orden es cronológico con desempate estable. |
| `V0.2.4` | Filtros opcionales `eventType`, `from` y `to` para el historial. Los límites son inclusivos y usan fecha/hora ISO-8601 con desplazamiento; se aplican antes de paginar. |
| `V0.2.5` | Consulta de solo lectura de un evento de auditoría de activo por UUID, que devuelve ID de evento, ID de activo, acción y hora. |
| `V0.3.0` | Los límites del nombre y la descripción cuentan puntos de código Unicode de forma coherente con PostgreSQL; las pruebas de integración verifican los resultados del inventario activo/inactivo al desactivar un activo. |
| `V0.3.1` | Acciones de CI actualizadas a versiones mantenidas con Node.js 24; se conserva el comportamiento de Maven, las pruebas, Compose y PostgreSQL. |
| `V0.4.0` | Verificación de permisos de ADMIN/ANALYST/AUDITOR en las rutas existentes de activos, incluido el rechazo por defecto y errores de autorización seguros. |
| `V0.4.1` | Metadatos de versión alineados y documentación README, changelog, hoja de ruta, OpenAPI y registro de verificación sincronizados; no cambió la funcionalidad del backend. |
| `V0.5.1` | Se añadieron detalles seguros de validación por campo para parámetros inválidos y pruebas PostgreSQL de paginación filtrada, rollback transaccional y conflictos concurrentes del ciclo de vida. No se añadieron capacidades SOC ni rutas nuevas. |
| `V0.5.2` | Se verificaron con PostgreSQL el orden y la paginación del historial de auditoría cuando páginas consecutivas dividen registros con la misma hora. La consulta existente `occurred_at ASC, id ASC` ya era determinista; no cambió el comportamiento en runtime. |
| `V0.5.3` | Se añadieron comprobaciones automáticas de rutas, parámetros, esquemas y respuestas OpenAPI para la API existente de activos; se documentó la respuesta segura `500` que ya existía. No se añadieron endpoints ni capacidades SOC. |
| `V0.5.5` | Se añadieron comprobaciones del OpenAPI de runtime contra el contrato versionado y se corrigieron las restricciones de parámetros y definiciones de respuestas generadas. No cambiaron las rutas API, la autorización, la base de datos ni las capacidades SOC. |
| `V0.5.6` | Se reforzó la cobertura de integración PostgreSQL para denegar `UPDATE`, `DELETE` y `TRUNCATE` sobre una tabla de auditoría con datos usando el rol de runtime, y se verificó que el registro permanece intacto. No cambiaron los permisos de la base de datos ni el comportamiento de la aplicación. |
| `V0.5.7` | Se añadió verificación y publicación de GitHub Release en GitHub Actions para etiquetas de versión anotadas `vMAJOR.MINOR.PATCH` cuyo commit pertenece a `main`. No cambió el comportamiento de la aplicación ni se añadieron capacidades SOC. |
| `V0.5.8` | Se añadió una auditoría no bloqueante del historial de versiones Git para destinos de etiquetas, pertenencia al historial de `main`, GitHub Releases, versiones documentadas y metadatos de prerelease; los informes están disponibles en resúmenes y artefactos de workflows. No se modifican etiquetas ni releases automáticamente. |
| `V0.5.9` | Se añadieron pruebas de health para liveness, readiness correcto, fallos de conexión/validación de base de datos, cuerpos exactos, códigos HTTP y ausencia de diagnósticos de base de datos; se corrigieron las descripciones OpenAPI y los esquemas de respuesta de health. El comportamiento en runtime no cambia. |
| `V0.5.10` | Rechaza ajustes de conexión a la base de datos obligatorios ausentes o en blanco al iniciar y añade pruebas de regresión para valores similares a secretos en `/api/v1/info`, respuestas de health/error y logs. Documenta las variables de entorno requeridas y una configuración local segura; los permisos de base de datos y el comportamiento de la API no cambian. |
| `V0.5.11`–`V0.5.13` | Se verificaron configuración segura, cabeceras HTTP, Problem Details y correlación de solicitudes; no cambiaron rutas ni comportamiento de negocio. |
| `V0.6.0` | Se separan las responsabilidades de identidad, activos, auditoría, API y plataforma; la persistencia queda tras puertos de aplicación; auditoría se comunica mediante un contrato de aplicación y sus escrituras se unen a la transacción de activos. ArchUnit verifica dependencias prohibidas, capas de dominio, adaptadores REST y ciclos. Se preservan la API y la semántica de base de datos. |

### Rutas API

La ruta base de la API es `/api/v1`.

| Ruta | Acceso | Comportamiento |
|---|---|---|
| `GET /info` | Público | Devuelve información no sensible de la aplicación. |
| `GET /health/live` | Público | Informa si el proceso está activo. |
| `GET /health/ready` | Público | Comprueba la conexión a la base de datos e informa disponibilidad. |
| `GET /assets` | `asset:read` | Lista activos con filtros opcionales `assetType`, `status` y `search`, además de `page`/`size` acotados. |
| `POST /assets` | `asset:manage` | Registra un activo sintético y agrega su auditoría en la misma transacción. |
| `GET /assets/{assetId}` | `asset:read` | Consulta un activo. |
| `PUT /assets/{assetId}` | `asset:manage` | Actualiza un activo activo y agrega su auditoría en la misma transacción. |
| `POST /assets/{assetId}/deactivate` | `asset:manage` | Desactiva un activo activo y agrega su auditoría en la misma transacción. |
| `GET /assets/{assetId}/audit-history` | `asset:read` | Consulta historial acotado y filtrado con totales exactos. |
| `GET /assets/audit-events/{eventId}` | `asset:read` | Consulta detalles seguros de un evento; un ID desconocido devuelve `404 AUDIT_EVENT_NOT_FOUND`. |

El rango de páginas del inventario es 0–1000 y el tamaño es 1–100. El historial usa los mismos límites. El filtro de tipo de evento acepta `ASSET_REGISTERED`, `ASSET_UPDATED` y `ASSET_DEACTIVATED`. Los filtros inválidos devuelven una respuesta Problem Details segura. Consulta el [contrato OpenAPI](docs/api/openapi.yaml) y los contratos de [consulta de activos](docs/asset-inventory-query.md), [historial de auditoría](docs/asset-audit-history.md) y [detalles de evento](docs/asset-audit-event-details.md) para conocer la semántica exacta.

## Seguridad, autorización y auditoría

- La autorización es sin estado, de mínimo privilegio y de rechazo predeterminado. Las rutas no reconocidas se deniegan.
- El mapeador reconoce `ROLE_SENTINEL_SOC_ADMIN`, `ROLE_SENTINEL_SOC_ANALYST` y `ROLE_SENTINEL_SOC_AUDITOR`. Los administradores reciben `asset:read` y `asset:manage`; analistas y auditores reciben `asset:read`.
- Esas autoridades deben provenir de un adaptador de autenticación confiable. Esta versión no configura OIDC, pantalla de inicio, validación de tokens ni integración de roles con claims.
- Las operaciones de escritura agregan una acción exitosa (`ASSET_REGISTERED`, `ASSET_UPDATED`, `ASSET_DEACTIVATED`) en la misma transacción que el cambio del activo.
- Los registros de auditoría guardan referencias al actor y al activo objetivo. Las pruebas de integración PostgreSQL verifican que el rol de runtime no puede modificarlos, eliminarlos ni truncarlos cuando la tabla tiene datos, y que el registro permanece intacto. Este límite de permisos no constituye una afirmación de inmutabilidad criptográfica o inviolable.
- El historial solo expone acción y hora. Los detalles del evento también exponen ID del evento e ID del activo objetivo. Ninguna respuesta expone el UUID del actor ni la columna de resultado.
- Los errores de validación y dominio usan Problem Details seguro según RFC 9457. Los logs estructurados evitan incluir payloads sensibles por defecto.
- Las respuestas de actividad y disponibilidad no revelan detalles de la base de datos; disponibilidad solo comprueba conectividad.

Consulta el [modelo de amenazas](docs/security/threat-model.md), la [lista de verificación de seguridad](docs/security/verification-checklist.md) y las [decisiones abiertas](docs/06-open-decisions.md). Estos documentos son artefactos de planificación y revisión; su existencia no significa que todos los controles propuestos estén implementados o certificados.

## Ejecutar localmente

### Requisitos

- JDK 25 LTS.
- Docker Engine/Desktop con Docker Compose para la ejecución local más sencilla y las pruebas de integración PostgreSQL.
- El repositorio incluye Maven Wrapper; no se requiere instalación global de Maven.

### Configuración

El perfil local lee `.env` como un archivo de propiedades. Copia `.env.example` a `.env` y define valores locales únicos; Git ignora `.env` y `.env.*` (excepto el `.env.example` versionado). Nunca incluyas credenciales reales en el código, las pruebas ni los logs.

| Variable | Requerida cuando | Valor predeterminado / propósito |
|---|---|---|
| `POSTGRES_ADMIN_PASSWORD` | Se ejecuta Docker Compose | Sin valor predeterminado; contraseña del administrador de PostgreSQL local. |
| `DB_PASSWORD` | Se ejecuta la aplicación | Sin valor predeterminado; contraseña de la aplicación para la base de datos. |
| `DB_MIGRATION_USERNAME` | Se ejecuta la aplicación | Sin valor predeterminado local; cuenta de migración. Docker Compose usa `sentinel_migrator` por defecto. |
| `DB_MIGRATION_PASSWORD` | Se ejecuta la aplicación | Sin valor predeterminado; contraseña de la cuenta de migración. |
| `DB_URL` | Perfil de producción | Valor local: `jdbc:postgresql://localhost:5432/sentinel_soc`. |
| `DB_USERNAME` | Perfil de producción | Valor local: `sentinel_app`. |
| `POSTGRES_PORT`, `SERVER_PORT` | Opcionales | Valores locales: `5432` y `8080`. |

Producción requiere valores no vacíos para `DB_URL`, `DB_USERNAME`, `DB_PASSWORD`, `DB_MIGRATION_USERNAME` y `DB_MIGRATION_PASSWORD`. Los ajustes opcionales del pool de conexiones usan valores predeterminados específicos del perfil. La aplicación rechaza al iniciar los ajustes obligatorios de base de datos ausentes o en blanco; usa valores locales distintos y no reutilices credenciales de producción.

### Iniciar la aplicación y la base de datos

En PowerShell:

```powershell
git clone https://github.com/OAlexProgramerO/sentinel-soc.git
Set-Location sentinel-soc
Copy-Item .env.example .env
# Asigna valores locales únicos a POSTGRES_ADMIN_PASSWORD, DB_PASSWORD y DB_MIGRATION_PASSWORD en .env.
.\mvnw.cmd clean package
docker compose up --build
```

O en Bash:

```bash
git clone https://github.com/OAlexProgramerO/sentinel-soc.git
cd sentinel-soc
cp .env.example .env
# Asigna valores locales únicos a POSTGRES_ADMIN_PASSWORD, DB_PASSWORD y DB_MIGRATION_PASSWORD en .env.
./mvnw clean package
docker compose up --build
```

Los puertos predeterminados de la aplicación y PostgreSQL son `8080` y `5432`, enlazados a localhost. Los datos de PostgreSQL se guardan en el volumen con nombre `sentinel-postgres-data`. Comprueba las rutas públicas en:

```text
http://localhost:8080/api/v1/health/live
http://localhost:8080/api/v1/health/ready
http://localhost:8080/api/v1/info
```

Las rutas protegidas de activos no se pueden usar como usuario autenticado hasta que un adaptador de autenticación confiable proporcione el principal y las autoridades necesarias. Iniciar el stack local no configura un acceso ni crea credenciales. Detén el stack con `docker compose down`; el volumen de la base de datos se conserva.

### Ejecutar la verificación

```powershell
.\mvnw.cmd clean verify
```

```bash
./mvnw clean verify
```

El comando compila con Java 25, ejecuta pruebas unitarias y MVC/seguridad, ejecuta pruebas de integración PostgreSQL/Testcontainers si Docker está disponible, empaqueta la aplicación y verifica el formato Java. Si Docker no está disponible, las pruebas PostgreSQL se omiten; no deben considerarse aprobadas. GitHub Actions ejecuta Maven, valida la configuración de Compose e inicia la aplicación con PostgreSQL.

## Mapa del repositorio

```text
.
├── .github/workflows/ci.yml       # Verificación Maven, Compose e inicio
├── .mvn/                          # Configuración de Maven Wrapper
├── docker/postgres/               # Inicialización de roles de base local
├── docs/                          # Arquitectura, API, seguridad, hoja de ruta y evidencia
├── prompts/                       # Prompts de ingeniería
├── src/main/java/io/sentinel/soc/
│   ├── asset/{api,application,application.port,domain,infrastructure}/
│   ├── audit/{application,application.port,infrastructure}/
│   ├── api/web/
│   ├── health/{api,application}/
│   ├── identity/{application,application.port,infrastructure}/
│   ├── info/{api,application}/
│   └── shared/{configuration,security,web}/
├── src/main/resources/db/migration/ # Historial del esquema Flyway
├── src/test/java/io/sentinel/soc/   # Pruebas unitarias, MVC, seguridad y PostgreSQL
├── Dockerfile
├── compose.yaml
├── .env.example
├── pom.xml
├── mvnw / mvnw.cmd
├── README.md
└── README.es.md
```

## Límites actuales y dirección hacia V1.0.0

La base de arquitectura V0.6.0 sigue siendo una implementación pequeña de activos y auditoría. **No** implementa ingesta de eventos, registro de fuentes, normalización de eventos, reglas de detección, alertas, flujos de incidentes, frontend, integraciones externas ni despliegue de producción. No hay proveedor de autenticación configurado. La licencia, el proveedor de identidad, los límites de volumen/tamaño de eventos, la retención y el destino de despliegue siguen abiertos; consulta [Q-004 y el registro de decisiones](docs/06-open-decisions.md).

Las siguientes capacidades son propuestas, no funcionalidad entregada. La propuesta anterior de detección para `V0.5.0` no se implementó; las versiones `V0.5.x` posteriores se centraron en calidad de API y documentación. No se han aprobado versiones futuras para asignar a nuevas funcionalidades.

| Capacidad propuesta | Estado |
|---|---|
| Ingesta autorizada de eventos, registro de fuentes y normalización | No implementado; el esquema, la identidad de fuentes y decisiones del producto siguen siendo requisitos previos. |
| Reglas de detección versionadas y evidencia explicable | No implementado; requiere un modelo de eventos aprobado y definir el alcance de ingesta. |
| Ciclo de vida y clasificación autorizada de alertas | No implementado; depende de aprobar el comportamiento entre detección y alertas. |
| Flujo de incidentes | No implementado; el alcance y los criterios de cierre siguen siendo propuestas. |
| Métricas operativas, retención, respaldo/restauración y guía de despliegue | No implementado; faltan decisiones y evidencia operativa. |
| Fortalecimiento de seguridad/rendimiento y validación de candidato a release | No implementado como hitos de la hoja de ruta; requiere mediciones, revisión de amenazas y evidencia de instalación de extremo a extremo. |
| Versión estable `V1.0.0` | Es solo un objetivo; requiere requisitos aprobados por el propietario y evidencia de verificación satisfactoria. |

Consulta la [hoja de ruta de implementación](docs/implementation-roadmap.md), el [alcance del proyecto](docs/01-product-scope.md) y el [registro de verificación](docs/verification-record.md). Los diagramas y descripciones de módulos de la hoja de ruta son propuestas salvo que se indiquen explícitamente como implementados.

## Licencia e idioma

No se ha seleccionado una licencia para el repositorio. El código fuente, los contratos API y la documentación de ingeniería se mantienen en inglés. El README raíz contiene primero la guía completa en inglés y luego su traducción bajo `## Español`.

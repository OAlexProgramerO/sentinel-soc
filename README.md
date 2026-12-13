# Sentinel SOC

**Defensive Security Operations Center backend · Java 21 · Spring Boot**

> **Project status:** `V0.2.5` Asset Audit Event Details is implemented. The asset registry supports optional exact `assetType` and `status` filters, bounded case-insensitive name search, and exact filtered totals. Per-asset audit history supports optional `eventType`, `from`, and `to` filters with safe validation, bounded pagination, and chronological ordering. A read-only lookup by event ID returns its ID, asset ID, action, and occurrence time while omitting actor identity and internal outcome data. Java 21 / Spring Boot, PostgreSQL/Flyway, provider-independent actor and proposed-role primitives, and fail-closed authorization remain the implemented foundation. No identity provider or sign-in flow is configured; Q-004 remains owner-pending. Event ingestion, detection, alerts, and incidents are not implemented.

Sentinel SOC is a proposed defensive backend/API for authorized event ingestion and normalization, explainable rule-based detection, alert triage, incident investigation, and auditability. It is a portfolio project; it is not an enterprise SIEM, EDR, XDR, or production-certified SOC platform.

This repository owns the backend and API. The future Angular + TypeScript console, `sentinel-console`, is a separate project. `telemetry-vault` and other roadmap projects are independent and are not runtime dependencies.

## V1.0.0 target

Demonstrate a reproducible workflow using synthetic data: authorized source → validation/normalization → deterministic versioned rule evaluation → explainable alert → analyst triage → optional incident → audit evidence. The first release must be achievable by one developer and locally runnable without paid cloud services.

The scope and acceptance criteria are proposals awaiting owner review. Ingestion volume, maximum event/batch sizes, retention, identity provider, deployment target, and repository license remain open decisions. See [open decisions](docs/06-open-decisions.md).

## Foundation architecture

A modular monolith with a versioned REST API and PostgreSQL/Flyway is the implemented foundation. The asset API provides synthetic asset registration, bounded reads, active record updates, and deactivation with transactional audit entries. Its inventory listing supports exact `assetType` and `status` filters, bounded case-insensitive name search, deterministic pagination, and an exact filtered total. Per-asset audit history supports exact event filtering and inclusive UTC-normalized time bounds while preserving bounded pagination and chronological ordering. A read-only audit event lookup returns its ID, asset ID, action, and occurrence time under the existing asset-read permission. Provider-independent actor/role primitives do not provide authentication; an identity provider, event-domain behavior, external integration, and production deployment are not included. See the [asset query contract](docs/asset-inventory-query.md), [asset audit history scope](docs/asset-audit-history.md), [audit event detail contract](docs/asset-audit-event-details.md), [architecture overview](docs/architecture/overview.md), [technology baseline](docs/technology-baseline.md), and [ADRs](docs/adr/).

## Getting started

Use Java 21 and the Maven Wrapper. Run `./mvnw clean verify` (Windows: `mvnw.cmd clean verify`). To start the local stack, copy `.env.example` to `.env`, set unique values for all three password variables, run `mvnw.cmd clean package`, then run `docker compose up --build`. The app and database ports bind to localhost; PostgreSQL data persists in a named volume. The PostgreSQL integration test uses Testcontainers and is skipped when Docker is unavailable. Read [repository instructions](AGENTS.md), [verification record](docs/verification-record.md), and the relevant documents under `docs/` before extending the foundation.

## Repository structure

```text
.
├── .github/workflows/ci.yml
├── .mvn/
├── AGENTS.md
├── CHANGELOG.md
├── Dockerfile
├── README.md
├── compose.yaml
├── docker/postgres/init-roles.sh
├── mvnw / mvnw.cmd
├── pom.xml
├── docs/
│   ├── 00-project-charter.md
│   ├── 01-product-scope.md
│   ├── 02-functional-requirements.md
│   ├── 03-quality-and-security.md
│   ├── 04-architecture-hypothesis.md
│   ├── 05-versioning-and-roadmap.md
│   ├── 06-open-decisions.md
│   ├── adr/
│   ├── api/
│   ├── architecture/
│   ├── backlog.md
│   ├── asset-inventory-query.md
│   ├── asset-audit-history.md
│   ├── asset-audit-event-details.md
│   ├── diagnosis.md
│   ├── verification-record.md
│   ├── implementation-roadmap.md
│   ├── security/
│   └── technology-baseline.md
├── prompts/CODEX_MASTER_PROMPT.md
└── src/
    ├── main/java/io/sentinel/soc/
    ├── main/resources/
    └── test/java/io/sentinel/soc/
```

## Engineering principles

- Defensive, authorized use only; synthetic demo data.
- Clear module ownership and auditable actions.
- Validate security controls with tests and evidence; do not claim certification without it.
- Keep technical content in English. This README is intentionally bilingual and synchronized.

---

## Español

# Sentinel SOC

**Backend defensivo de Centro de Operaciones de Seguridad · Java 21 · Spring Boot**

> **Estado del proyecto:** `V0.2.5` Detalles de Eventos de Auditoría de Activos está implementado. El registro admite filtros opcionales exactos `assetType` y `status`, búsqueda de nombres acotada sin distinción entre mayúsculas y minúsculas y totales filtrados exactos. El historial de cada activo admite filtros opcionales `eventType`, `from` y `to` con validación segura, paginación acotada y orden cronológico. Una consulta de solo lectura por ID de evento devuelve su ID, el ID del activo, la acción y la hora de ocurrencia, y omite la identidad del actor y los datos internos del resultado. Java 21 / Spring Boot, PostgreSQL/Flyway, primitivas independientes del proveedor para actores y roles propuestos, y autorización de rechazo predeterminado siguen siendo la base implementada. No hay proveedor de identidad ni flujo de inicio de sesión configurado; Q-004 sigue pendiente del propietario. Aún no están implementadas la ingesta de eventos, detección, alertas ni incidentes.

Sentinel SOC es un backend/API defensivo propuesto para recibir y normalizar eventos autorizados, aplicar detecciones explicables basadas en reglas, clasificar alertas, investigar incidentes y mantener auditoría. Es un proyecto de portafolio; no es una plataforma SIEM, EDR, XDR empresarial ni un SOC certificado para producción.

Este repositorio contiene el backend y la API. La futura consola Angular + TypeScript, `sentinel-console`, es un proyecto separado. `telemetry-vault` y otros proyectos de la hoja de ruta son independientes y no son dependencias de ejecución.

## Objetivo V1.0.0

Demostrar un flujo reproducible con datos sintéticos: fuente autorizada → validación/normalización → evaluación determinista de reglas versionadas → alerta explicable → clasificación por analistas → incidente opcional → evidencia de auditoría. La primera versión debe ser alcanzable para una persona y ejecutarse localmente sin servicios pagos en la nube.

El alcance y los criterios de aceptación son propuestas pendientes de revisión del propietario. El volumen de ingesta, tamaños máximos de eventos/lotes, retención, proveedor de identidad, destino de despliegue y licencia del repositorio siguen abiertos. Consulta las [decisiones abiertas](docs/06-open-decisions.md).

## Arquitectura de la base

La base implementada usa un monolito modular con API REST versionada y PostgreSQL/Flyway. La API de activos permite registrar activos sintéticos, realizar lecturas acotadas, actualizar registros activos y desactivarlos con entradas de auditoría transaccionales. El listado del inventario admite filtros exactos `assetType` y `status`, búsqueda de nombres acotada sin distinguir mayúsculas y minúsculas, paginación determinista y un total filtrado exacto. El historial de auditoría por activo admite filtros exactos de evento y límites de tiempo inclusivos normalizados a UTC, conservando la paginación acotada y el orden cronológico. La consulta de solo lectura de un evento de auditoría devuelve su ID, el ID del activo, la acción y la hora de ocurrencia con el permiso existente de lectura de activos. Las primitivas independientes del proveedor para actores/roles no proporcionan autenticación; no se incluyen proveedor de identidad, comportamiento de dominio de eventos, integraciones externas ni despliegue de producción. Consulta el [contrato de consultas de activos](docs/asset-inventory-query.md), el [alcance del historial de auditoría de activos](docs/asset-audit-history.md), el [contrato de detalles de eventos de auditoría](docs/asset-audit-event-details.md), el [resumen de arquitectura](docs/architecture/overview.md), la [base tecnológica](docs/technology-baseline.md) y los [ADR](docs/adr/).

## Cómo empezar

Usa Java 21 y Maven Wrapper. Ejecuta `./mvnw clean verify` (Windows: `mvnw.cmd clean verify`). Para iniciar el entorno local, copia `.env.example` a `.env`, establece valores únicos para las tres variables de contraseña, ejecuta `mvnw.cmd clean package` y luego `docker compose up --build`. Los puertos de la aplicación y la base de datos se enlazan a localhost; los datos de PostgreSQL persisten en un volumen con nombre. La prueba de integración PostgreSQL usa Testcontainers y se omite cuando Docker no está disponible. Antes de ampliar la base, lee las [instrucciones del repositorio](AGENTS.md), el [registro de verificación](docs/verification-record.md) y los documentos pertinentes de `docs/`.

## Estructura del repositorio

```text
.
├── .github/workflows/ci.yml
├── .mvn/
├── AGENTS.md
├── CHANGELOG.md
├── Dockerfile
├── README.md
├── compose.yaml
├── docker/postgres/init-roles.sh
├── mvnw / mvnw.cmd
├── pom.xml
├── docs/
│   ├── 00-project-charter.md
│   ├── 01-product-scope.md
│   ├── 02-functional-requirements.md
│   ├── 03-quality-and-security.md
│   ├── 04-architecture-hypothesis.md
│   ├── 05-versioning-and-roadmap.md
│   ├── 06-open-decisions.md
│   ├── adr/
│   ├── api/
│   ├── architecture/
│   ├── backlog.md
│   ├── asset-inventory-query.md
│   ├── asset-audit-history.md
│   ├── asset-audit-event-details.md
│   ├── diagnosis.md
│   ├── verification-record.md
│   ├── implementation-roadmap.md
│   ├── security/
│   └── technology-baseline.md
├── prompts/CODEX_MASTER_PROMPT.md
└── src/
    ├── main/java/io/sentinel/soc/
    ├── main/resources/
    └── test/java/io/sentinel/soc/
```

## Principios de ingeniería

- Uso defensivo y autorizado; datos sintéticos para demostraciones.
- Límites modulares claros y acciones auditables.
- Validar los controles de seguridad mediante pruebas y evidencia; no afirmar certificaciones sin respaldo.
- El contenido técnico se escribe en inglés. Este README es intencionalmente bilingüe y sincronizado.

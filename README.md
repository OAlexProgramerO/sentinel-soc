# Sentinel SOC

**Defensive Security Operations Center backend · Java 21 · Spring Boot**

> **Project status:** `V0.0.1` — initial Phase 0 planning and architecture baseline. No application feature is implemented yet.

Sentinel SOC is a proposed defensive backend/API for authorized event ingestion and normalization, explainable rule-based detection, alert triage, incident investigation, and auditability. It is a portfolio project; it is not an enterprise SIEM, EDR, XDR, or production-certified SOC platform.

This repository owns the backend and API. The future Angular + TypeScript console, `sentinel-console`, is a separate project. `telemetry-vault` and other roadmap projects are independent and are not runtime dependencies.

## V1.0.0 target

Demonstrate a reproducible workflow using synthetic data: authorized source → validation/normalization → deterministic versioned rule evaluation → explainable alert → analyst triage → optional incident → audit evidence. The first release must be achievable by one developer and locally runnable without paid cloud services.

The scope and acceptance criteria are proposals awaiting owner review. Ingestion volume, maximum event/batch sizes, retention, identity provider, deployment target, and repository license remain open decisions. See [open decisions](docs/06-open-decisions.md).

## Architecture proposal

A modular monolith with a versioned REST API is proposed. PostgreSQL is the relational candidate; bounded synchronous processing is preferred until measurements justify a queue. No microservices, broker, search cluster, cloud deployment, or real external integration is selected. See [architecture overview](docs/architecture/overview.md), [technology baseline](docs/technology-baseline.md), and [ADRs](docs/adr/).

## Getting started

This planning workspace does not yet contain an application or build wrapper. Read [repository instructions](AGENTS.md), [diagnosis](docs/diagnosis.md), the documents under `docs/`, and [the Phase 0 assignment](prompts/CODEX_MASTER_PROMPT.md). Review proposed decisions before beginning implementation at `V0.1.0`.

## Repository structure

```text
.
├── .github/workflows/ci.yml
├── AGENTS.md
├── CHANGELOG.md
├── README.md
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
│   ├── diagnosis.md
│   ├── verification-record.md
│   ├── implementation-roadmap.md
│   ├── security/
│   └── technology-baseline.md
└── prompts/CODEX_MASTER_PROMPT.md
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

> **Estado del proyecto:** `V0.0.1` — versión inicial de la planificación y arquitectura de la Fase 0. Aún no hay funcionalidades de aplicación implementadas.

Sentinel SOC es un backend/API defensivo propuesto para recibir y normalizar eventos autorizados, aplicar detecciones explicables basadas en reglas, clasificar alertas, investigar incidentes y mantener auditoría. Es un proyecto de portafolio; no es una plataforma SIEM, EDR, XDR empresarial ni un SOC certificado para producción.

Este repositorio contiene el backend y la API. La futura consola Angular + TypeScript, `sentinel-console`, es un proyecto separado. `telemetry-vault` y otros proyectos de la hoja de ruta son independientes y no son dependencias de ejecución.

## Objetivo V1.0.0

Demostrar un flujo reproducible con datos sintéticos: fuente autorizada → validación/normalización → evaluación determinista de reglas versionadas → alerta explicable → clasificación por analistas → incidente opcional → evidencia de auditoría. La primera versión debe ser alcanzable para una persona y ejecutarse localmente sin servicios pagos en la nube.

El alcance y los criterios de aceptación son propuestas pendientes de revisión del propietario. El volumen de ingesta, tamaños máximos de eventos/lotes, retención, proveedor de identidad, destino de despliegue y licencia del repositorio siguen abiertos. Consulta las [decisiones abiertas](docs/06-open-decisions.md).

## Propuesta de arquitectura

Se propone un monolito modular con una API REST versionada. PostgreSQL es la opción relacional candidata; se prefiere el procesamiento síncrono y acotado hasta que las mediciones justifiquen una cola. No se seleccionaron microservicios, broker, clúster de búsqueda, despliegue en nube ni integraciones externas reales. Consulta el [resumen de arquitectura](docs/architecture/overview.md), la [base tecnológica](docs/technology-baseline.md) y los [ADR](docs/adr/).

## Cómo empezar

Este espacio de planificación aún no contiene una aplicación ni un wrapper de compilación. Lee las [instrucciones del repositorio](AGENTS.md), el [diagnóstico](docs/diagnosis.md), los documentos de `docs/` y la [asignación de Fase 0](prompts/CODEX_MASTER_PROMPT.md). Revisa las decisiones propuestas antes de comenzar la implementación en `V0.1.0`.

## Estructura del repositorio

```text
.
├── .github/workflows/ci.yml
├── AGENTS.md
├── CHANGELOG.md
├── README.md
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
│   ├── diagnosis.md
│   ├── verification-record.md
│   ├── implementation-roadmap.md
│   ├── security/
│   └── technology-baseline.md
└── prompts/CODEX_MASTER_PROMPT.md
```

## Principios de ingeniería

- Uso defensivo y autorizado; datos sintéticos para demostraciones.
- Límites modulares claros y acciones auditables.
- Validar los controles de seguridad mediante pruebas y evidencia; no afirmar certificaciones sin respaldo.
- El contenido técnico se escribe en inglés. Este README es intencionalmente bilingüe y sincronizado.

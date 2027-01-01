# Architecture overview

## Current system

Sentinel SOC is a single Spring Boot deployment backed by PostgreSQL. The V0.6.0 change hardens the existing modular monolith; it does not add event ingestion, detection, alerts, incidents, distributed services, or new API routes.

The implemented business capabilities are asset management, provider-independent identity/authorization contracts, and audit history. Health, information, shared security/configuration, and HTTP error mapping support those capabilities.

## Module responsibility and ownership

| Module | Owns | Public operations and adapters | Explicit exclusions |
|---|---|---|---|
| Identity & Access (`identity`) | Actor subject mapping, known application roles, role-to-permission policy | `ActorIdentityService` and application-level identity/role contracts; `JdbcActorIdentityRepository` owns actor SQL | No identity provider, sign-in/token validation adapter, credentials, or source identities |
| Asset Management (`asset`) | Asset lifecycle and asset records | `AssetService`; `AssetRepository` application port implemented by `JdbcAssetRepository`; asset REST adapter | Does not write audit tables or import audit/identity persistence adapters |
| Audit (`audit`) | Append-only audit records and bounded asset-audit reads | `AssetAuditOperations` application contract; `AssetAuditService`; `AssetAuditRepository` port implemented by `JdbcAssetAuditRepository` | No dependency on asset or identity modules; no ordinary mutation API |
| Platform / Shared (`shared`, `health`, `info`) | Configuration, request correlation, safe readiness, application information, Spring Security adapter support | Configuration/security components; health and information application operations and REST adapters | No business-module repositories or asset/audit persistence implementation |
| API / REST adapters (`*.api`, `api.web`) | HTTP routing, request validation, response mapping, Problem Details mapping | Controllers remain beside their owning modules; `api.web.GlobalExceptionHandler` centralizes HTTP exception mapping | No repository access and no transaction ownership in controllers |

Audit entries and actors are stored in the shared PostgreSQL database/schema, but their SQL is owned by their respective modules. The existing Flyway migrations are retained; this milestone does not rewrite migration history or change table/data semantics.

## Dependency direction

```mermaid
flowchart LR
  rest[REST adapters] --> assetApp[Asset application]
  rest --> platform[Platform and shared adapters]
  assetApp --> assetDomain[Asset domain]
  assetApp --> assetPort[Asset persistence port]
  assetApp --> auditContract[Audit application contract]
  assetPort -. implemented by .-> assetJdbc[Asset JDBC adapter]
  auditContract --> auditApp[Audit application service]
  auditApp --> auditPort[Audit persistence port]
  auditPort -. implemented by .-> auditJdbc[Audit JDBC adapter]
  identityApp[Identity application] --> identityPort[Identity persistence port]
  identityPort -. implemented by .-> identityJdbc[Identity JDBC adapter]
  assetJdbc --> postgres[(PostgreSQL)]
  auditJdbc --> postgres
  identityJdbc --> postgres
```

`identity` does not depend on asset or audit. Audit has no dependency on asset or identity. Asset communicates with audit only through `AssetAuditOperations` and audit application data types. The trusted Spring Security principal and role mapper consume identity application contracts; those adapters do not access identity persistence.

## Module communication and transaction ownership

An asset mutation runs through `AssetService`, which owns the Spring transaction. It persists the asset through the asset-owned repository port and then calls `AssetAuditOperations.appendAssetEvent`. The audit service marks append as `Propagation.MANDATORY`: it must join the caller's transaction, so an audit failure rolls back the asset mutation and an asset failure cannot leave a success audit row. No broker, asynchronous event, or distributed transaction is involved.

Asset inventory and audit-history pages execute page and count queries in a repeatable-read transaction so the items and exact total share one database snapshot. The audit application service also declares repeatable-read for its history operation when called independently. Actor resolution uses its own identity application transaction and an identity-owned JDBC adapter.

`SentinelPrincipal` currently contains the internal actor UUID and a validated external subject supplied by a trusted upstream adapter. `AuthenticatedActorResolver` uses that actor UUID for asset mutations. `ActorIdentityService` exists as a provider-independent actor mapping use case but is not called by the current request authentication path. This repository does not configure or claim a production identity provider.

## Persistence and security

- PostgreSQL 17 is used by local Compose and Testcontainers.
- Flyway 12.4.0 owns versioned schema evolution; migration and runtime roles remain separate.
- Business persistence uses Spring JDBC (`JdbcTemplate`). The unused Spring Data JPA/Hibernate dependency and ineffective `spring.jpa` settings were removed; schema creation/update remains exclusively migration-controlled.
- The runtime role cannot `UPDATE`, `DELETE`, or `TRUNCATE` audit entries. Existing integration tests verify those denials against populated data. This is a database permission boundary, not a cryptographic immutability guarantee.
- No migration or database grant was changed in V0.6.0.
- UTC timestamps, parameterized filters, bounded paging, and existing API authorization behavior are retained.

## API compatibility

The `/api/v1` routes, request/response fields, authorization, error codes, and Problem Details behavior are unchanged. Controllers continue to delegate to application operations. Existing runtime OpenAPI checks compare the generated asset/audit route surface with `docs/api/openapi.yaml`; MVC tests cover request validation, authorization, error mapping, and request correlation.

The separate `sentinel-console` project remains outside this repository. Event ingestion, detection, alert management, and incident response remain future capabilities.

## Architecture enforcement

`ModuleBoundaryTest` uses ArchUnit 1.4.1. It rejects application-to-infrastructure dependencies, domain dependencies on Spring/web/database frameworks, cross-module dependencies on persistence adapters, REST controller persistence/transaction ownership, and module cycles. The test scans production classes only; focused application, API, authorization, and PostgreSQL integration tests verify behavior.

## Trade-offs

- **Modular monolith over microservices:** one process and local transactions are appropriate for the current single-developer scope and unknown workload. The cost is shared deployment/release cadence; split only after measured scaling, isolation, or ownership needs.
- **Package boundaries plus ArchUnit over Maven submodules:** package modules preserve a compact build while making prohibited dependencies fail tests. Java package visibility is not a security sandbox, so the build rule is the enforcement mechanism.
- **Ports only at persistence and cross-module boundaries:** the asset, identity, and audit adapters now sit behind explicit ports. The audit contract prevents asset code from owning audit persistence. Other one-module helpers remain direct where another abstraction would add no boundary value.
- **One PostgreSQL schema/database:** this preserves referential and transaction integrity without distributed infrastructure. Logical ownership is enforced in code and tests, not separate database schemas.
- **Synchronous writes:** audit consistency is a local ACID transaction. No event broker is justified by current throughput/recovery evidence.

## Related documents

- [Module dependency map](module-dependency-map.md)
- [Component view](component-view.mmd)
- [C4 container view](c4-container.mmd)
- [Persistence decision](../adr/0002-persistence.md)
- [Architecture boundary decision](../adr/0007-module-boundaries.md)
- [Audit transaction decision](../adr/0008-audit-ownership-and-transactions.md)
- [Open decisions](../06-open-decisions.md)

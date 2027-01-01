# Module responsibility and dependency map

## Current modules

| Module | Internal packages | Owned persistence | Exposed cross-module contract |
|---|---|---|---|
| `identity` | `application`, `application.port`, `infrastructure` | `sentinel.actors` | Identity/role application types; actor-resolution use case |
| `asset` | `api`, `application`, `application.port`, `domain`, `infrastructure` | `sentinel.assets` | Asset REST contract; asset application operations |
| `audit` | `application`, `application.port`, `infrastructure` | `sentinel.audit_entries` | `AssetAuditOperations` and its application data types |
| `health` | `api`, `application` | None | Safe liveness/readiness API |
| `info` | `api`, `application` | None | Non-sensitive application information API |
| `shared` | `configuration`, `security`, `web` | None | Narrow configuration, trusted-principal, request-correlation, and Problem Details support |
| `api` | `web` | None | Central HTTP exception mapping |

`api`, `health`, and `info` have no infrastructure package because the current scope does not need one. No empty packages are maintained.

## Allowed dependency direction

```text
REST adapters (asset.api, health.api, info.api, api.web)
    -> owning application operations / published application contracts

asset.application
    -> asset.domain
    -> asset.application.port
    -> audit.application.AssetAuditOperations

audit.application
    -> audit.application.port

identity.application
    -> identity.application.port

asset.infrastructure
    -> asset.application.port + asset.domain
audit.infrastructure
    -> audit.application.port + audit.application data types
identity.infrastructure
    -> identity.application.port + identity application types

Spring JDBC adapters -> PostgreSQL
```

The API adapters may map stable module application/domain errors to HTTP responses. Platform security adapters may consume identity application contracts. These are inbound integration edges; business modules do not import API or shared adapter implementations.

## Forbidden dependencies (automated)

`ModuleBoundaryTest` fails the Maven test phase if production code:

- makes an application package depend on any infrastructure package;
- makes domain code depend on Spring, servlet, JPA/Hibernate, PostgreSQL, or JDBC types;
- makes a business module depend on another module's infrastructure adapter;
- creates an asset/audit/identity cycle or any top-level module cycle;
- makes REST controllers depend on persistence adapters or own `@Transactional` methods;
- places a `@Repository` adapter outside an infrastructure package.

The cross-module application contract is the intended route for module communication. Tests are excluded from architecture import so persistence integration tests can exercise adapters directly.

## Data ownership and transaction map

| Operation | Owner | Transaction |
|---|---|---|
| Register/update/deactivate asset | Asset application | `AssetService` transaction includes the asset write and audit append |
| Append audit event | Audit application contract | Requires an existing transaction (`Propagation.MANDATORY`) |
| Read asset audit history | Audit application | Repeatable-read snapshot for page and count; invoked under the asset use case's repeatable-read transaction |
| Resolve/create actor mapping | Identity application | Identity use-case transaction; JDBC belongs to identity infrastructure |
| Apply database schema | Platform/deployment operation through Flyway | Versioned migrations and separate migration credentials |

The migration set is not partitioned by module yet. All modules use the existing `sentinel` schema with module-owned SQL adapters; migration history and runtime role privileges are preserved.

## Future module policy

Event sources/ingestion, normalization, detection, alerts, incidents, and search are proposals, not implemented modules. If introduced, each must own its domain and persistence, depend on other modules only through application contracts, add a boundary test, and document transaction consistency before adding tables or routes. No broker, cache, search service, or distributed deployment is implied.

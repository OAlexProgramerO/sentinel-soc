# Architecture overview

**Status:** The modular-monolith foundation is implemented in `V0.1.0`; most domain modules and workflows below remain proposals for later milestones. See [implementation roadmap](../implementation-roadmap.md) and [verification record](../verification-record.md).

## Recommendation

Use a **modular monolith** with a versioned REST API and PostgreSQL. Organize the application around domain capabilities and enforce module boundaries. Within each module, use pragmatic application/domain/persistence separation only where it prevents framework or storage choices from controlling business rules. This keeps a single developer's local workflow and transaction model manageable while preserving a path to split a module if measured scaling or ownership needs arise.

Microservices would add network, deployment, identity, observability, and distributed consistency work without a known workload or independent team. A flat layered application is simpler initially but makes cross-feature coupling easier. A fully abstract ports-and-adapters structure everywhere risks empty interfaces; use ports only at genuine external boundaries or where tests need substitution.

## Modules and ownership

| Module | Responsibilities and owned records | Public operations | Dependencies and consistency |
|---|---|---|---|
| Identity and access | User/subject references, roles, permissions, source identities | Authorize authenticated principal; administer grants | External OIDC is identity authority; no domain module owns credentials. Changes audited. |
| Assets | Monitored asset metadata and lifecycle | Create/read/update/deactivate assets | Identity authorization. No dependency on event processing. |
| Event sources and ingestion | Source configuration, ingestion identity binding, accepted submission | Authenticate source, accept bounded batch | Calls normalization and processing application operation. Idempotency scoped by source. |
| Normalization | Canonical event validation and mapping | Normalize supported event schema | No database/framework dependency in core mapping. Version schema explicitly. |
| Detection | Rule and immutable revision, evaluation result/evidence | Evaluate event against enabled revisions | Reads canonical event; outputs deterministic match evidence. |
| Alerts | Alert and lifecycle history | Create from match, query, transition | Depends on detection result contract and audit operation. State transition + history atomic. |
| Incidents | Case, alert links, notes/evidence references, timeline | Open/link/update/close case | Depends on alert identity and audit; no direct event writes. |
| Audit | Append-only audit records | Append and authorized bounded read | Called by sensitive operations; application role cannot update/delete records. |
| Search/operations | Bounded read models, health, metrics | Query authorized data and health | Read-only projections; no mutation ownership. |

## Transactions and event execution

For the initial release, process a bounded submission synchronously: validate and normalize, persist the event, evaluate rules, persist match/alert and audit facts in a local transaction where practical. A malformed event is rejected with a safe validation response; an unexpected persistence failure rolls back the accepted workflow. Batch semantics must be explicit (recommend per-event results and bounded batch size) before API implementation. No broker or distributed transaction is proposed.

## Data and API boundaries

PostgreSQL is the relational candidate. Module-owned tables may share one database/schema initially, but writes must go through the owning module's application operations. Use UTC timestamps, explicit API offsets, stable opaque identifiers, bounded pagination, allow-listed filters, and separate request/response DTOs. JSONB is reserved for bounded normalized attributes that cannot be usefully modeled as stable columns. Migrations are versioned.

The future `sentinel-console` consumes `/api/v1`; it is a separate project and is not a runtime dependency. No third-party source integration is included without a documented approval.

## Failure and test strategy

- Identity provider unavailable: fail closed for protected operations; health does not reveal credentials or topology.
- Invalid or oversized input: reject before persistence; bounded reason codes, no raw payload echo.
- Duplicate source event: stable idempotency result without duplicate detection/alert creation.
- Rule evaluation or transaction failure: do not return accepted status; retry policy is client-visible and safe because of idempotency.
- Alert/incident transition conflict: return a conflict with current safe state and no partial history.
- Test modules with unit tests, persistence/API integration tests, authorization negative tests, architecture boundary checks, and synthetic end-to-end flow.

## Scaling triggers

Revisit asynchronous processing only after a measured ingestion target, latency objective, database capacity test, or recovery requirement cannot be met by bounded synchronous processing. Split services only when independent scaling, security isolation, or team ownership justifies the distributed cost.

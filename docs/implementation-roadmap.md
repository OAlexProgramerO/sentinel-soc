# Implementation roadmap

This document separates delivered work from unscheduled proposals. Proposed capabilities are not commitments or evidence of implementation. Owner-pending decisions and measured workload may change future scope and sequencing.

## Delivered

| Release | Delivered work |
|---|---|
| `V0.2.0` | Provider-independent actor/role primitives and the synthetic asset registry foundation. These primitives do not provide authentication. |
| `V0.2.1` | Asset validation and lifecycle, bounded reads, authorization boundaries, and transactional auditing for asset registration, updates, and deactivation. |
| `V0.2.2` | Exact asset type/status filters, bounded literal search, deterministic pagination, and exact filtered totals. |
| `V0.2.3` | Bounded read-only audit history for an existing asset, with chronological ordering and stable tie-breaking. |
| `V0.2.4` | Audit-history event-type and inclusive time-range filters, applied before pagination. |
| `V0.2.5` | Read-only lookup of an asset audit event by UUID, with a safe response containing the event ID, target asset ID, action, and timestamp. |
| `V0.3.0` | Consistent Unicode code-point length validation for asset names and descriptions, plus integration coverage for active/inactive inventory results after deactivation. This release did not implement ingestion. |
| `V0.3.1` | GitHub Actions maintenance, preserving Maven verification, PostgreSQL integration, Compose validation, and application startup checks. |
| `V0.4.0` | Verification of existing asset-route permissions for ADMIN, ANALYST, and AUDITOR, including deny-by-default and safe authorization errors. |
| `V0.4.1` | Release metadata and project documentation synchronization; no backend behavior changed. |
| `V0.5.1` | Safe field-specific validation details and PostgreSQL regression coverage for filtered pagination, transaction rollback, and concurrent lifecycle conflicts. |
| `V0.5.2` | PostgreSQL verification of deterministic audit-history ordering and pagination across tied timestamps. The existing query already ordered by `occurred_at ASC, id ASC`; no runtime change was needed. |
| `V0.5.3` | Automated OpenAPI contract checks for existing asset routes, parameters, schemas, and responses; documented the already-implemented safe `500` Problem Details response. No endpoints or SOC capabilities were added. |
| `V0.5.11`–`V0.5.13` | Verified HTTP security headers, Problem Details behavior, and request-correlation handling; no API routes or business behavior changed. |
| `V0.6.0` | Enforceable modular boundaries for identity, assets, audit, platform, and REST adapters; persistence ports and an audit application contract; ArchUnit rules; API and database semantics preserved. The requested GitHub Release is stable, while the product remains pre-1.0. |

The current Java baseline is Java 25 LTS with Spring Boot 4.1.2. Java 21 references in historical release notes describe the baseline at the time and are not the current project requirement.

## Proposed, not implemented or scheduled

The earlier proposed `V0.5.0` detection milestone was not delivered. Releases `V0.5.1` through `V0.5.3` instead addressed API quality, audit pagination verification, and OpenAPI contract verification. The following capabilities have no approved release numbers or schedule:

| Proposed capability | Prerequisites or open considerations |
|---|---|
| Authorized event ingestion, source registration, and normalization | Event schema, size limits, source identity, and product scope require owner approval. |
| Versioned detection rules and explainable match evidence | Requires an approved event model and ingestion scope. |
| Alert lifecycle and authorized triage | Requires approved detection-to-alert behavior and authorization requirements. |
| Incident workflow | Incident scope, lifecycle, and closure criteria remain proposals. |
| Operational metrics, retention, backup/restore, and deployment guidance | Requires decisions on retention and deployment, plus operational evidence. |
| Security/performance hardening and release-candidate validation | Requires measured behavior, threat review, and end-to-end installation evidence. |
| Stable `V1.0.0` release | A target only; requires owner-approved requirements and passing verification evidence. |

No tag, release, deployment, or push is implied by these proposals; each remains subject to explicit owner authorization.

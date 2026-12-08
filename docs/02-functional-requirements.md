# 02 — Functional Requirements

Priorities are a **Phase 0 proposal**. Final product commitments remain subject to owner review. Acceptance criteria are decomposed into stories in `docs/backlog.md`.

## Actors

| Actor | Responsibility | Boundary |
|---|---|---|
| SOC Administrator | Manage identity mappings, sources, rules and approved configuration | Privileged operations are audited |
| SOC Analyst | Review events, triage alerts, investigate incidents | Server-side permission and resource policy |
| Observer/Auditor | Read authorized operational and audit records | Read-only |
| Event Source | Submit events | Machine identity with narrow source scope |

## Functional requirements

### Identity and authorization

- **FR-IAM-001 (Must):** authenticate through a maintained mechanism; no custom token/password protocol.
- **FR-IAM-002 (Must):** enforce explicit server-side permissions and deny by default.
- **FR-IAM-003 (Must):** test both allowed and denied privileged/resource access.
- **FR-IAM-004 (Should):** support disablement/revocation for users and source identities.
- **FR-IAM-005 (Must):** audit agreed sensitive identity and permission changes.

### Assets and sources

- **FR-AST-001 (Should):** maintain minimal monitored asset records. V0.2 implements a synthetic asset registry with bounded pagination, active-asset updates, and deactivation; each successful mutation appends an audit entry in the same transaction.
- **FR-AST-002 (Should):** represent source identity and ingestion scope.
- **FR-AST-003 (Must):** exclude secrets and unnecessary personal data from metadata.

### Events and detection

- **FR-EVT-001 (Must):** accept events only from authorized source identities.
- **FR-EVT-002 (Must):** validate structure, types, fields, nesting and configured size limits.
- **FR-EVT-003 (Must):** normalize supported input to a versioned canonical schema.
- **FR-EVT-004 (Must):** preserve source occurrence time and server receipt time separately.
- **FR-EVT-005 (Must):** enforce source-scoped idempotency and define conflicting duplicate behavior.
- **FR-EVT-006 (Should):** provide bounded authorized event search.
- **FR-EVT-007 (Must):** safely reject malformed input without echoing payload or internal details.
- **FR-DET-001 (Must):** evaluate deterministic enabled versioned rules.
- **FR-DET-002 (Must):** retain rule revision and bounded match evidence for each detection.

### Alerts, incidents and audit

- **FR-ALT-001 (Must):** create a stable alert from a qualifying detection.
- **FR-ALT-002 (Must):** enforce valid alert state transitions.
- **FR-ALT-003 (Should):** support assignment, priority, close/reopen with permission and reasons.
- **FR-ALT-004 (Must):** audit significant alert lifecycle changes.
- **FR-INC-001 (Should):** create incidents and associate alerts.
- **FR-INC-002 (Should):** maintain timeline, notes, and evidence references.
- **FR-INC-003 (Must if incident lifecycle is included):** enforce documented transitions and closure rules.
- **FR-AUD-001 (Must):** record actor, action, target, UTC time, and outcome for agreed sensitive actions.
- **FR-AUD-002 (Must):** deny ordinary application mutation/deletion of audit history.
- **FR-AUD-003 (Should):** provide bounded authorized read-only audit search.

### Operations

- **FR-OPS-001 (Must):** expose safe liveness/readiness checks.
- **FR-OPS-002 (Must):** document environment-based local/test/deployment configuration.
- **FR-OPS-003 (Must):** use versioned migrations when persistence is implemented.
- **FR-OPS-004 (Must):** emit structured logs without secrets or raw payloads by default.
- **FR-OPS-005 (Should):** expose useful bounded operational metrics.
- **FR-OPS-006 (Must):** provide deterministic synthetic demonstration data.

## Cross-cutting acceptance

Every implemented route has an explicit policy; collection queries are bounded; errors are consistent and safe; timestamps use UTC storage and explicit API offsets; tests use synthetic data and no unauthorized external service. No feature is described as implemented until code and evidence exist.

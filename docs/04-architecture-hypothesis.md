# 04 — Architecture Hypothesis and Design Questions

The initial proposal is a modular monolith with a versioned REST API. `docs/architecture/overview.md` compares it with microservices and pragmatic layered/ports-and-adapters approaches and defines module ownership, dependencies, transaction boundaries, failures, and test strategy.

Candidate modules: identity/access, assets, event sources/ingestion, normalization, detection, alerts, incidents, audit, and read-only search/operations. No module may import another module's persistence entities or form a dependency cycle.

The proposal uses bounded synchronous processing and PostgreSQL as a relational candidate. Add asynchronous messaging only after measured workload/recovery needs justify delivery, retry, backpressure, ordering, poison-message, replay, and operations cost. JSONB is limited to bounded source-specific fields. Migrations are versioned; production schema is never generated automatically.

The future `sentinel-console` remains separate. API operations must come from accepted use cases, use DTOs, explicit authentication/authorization, bounded pagination/filtering, RFC 3339 timestamps, and documented compatibility policy.

Material decisions are recorded as proposed ADRs in `docs/adr/`. Owner decisions on identity, retention, workload, deployment, and exact versions remain open.

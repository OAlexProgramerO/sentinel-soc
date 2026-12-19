# V1.0.0 backlog proposal

Priorities reflect a coherent single-developer demonstration. All acceptance criteria are proposed pending owner confirmation of product-level decisions in `docs/06-open-decisions.md`.

## EPIC E1 — Foundation and contract

- **ST-001 [Must]:** As a developer, I can build and run the API locally with Java 25 LTS and a wrapper. **Accept:** clean checkout builds from documented commands on Windows and Linux; no global Maven/Gradle is required.
- **ST-002 [Must]:** As an operator, I can check liveness/readiness safely. **Accept:** endpoints expose only status and readiness; unavailable database returns not-ready without topology/secrets.
- **ST-003 [Must]:** As a client developer, I can validate against a versioned contract. **Accept:** every implemented endpoint is in OpenAPI; CI validates syntax and breaking changes are reviewed.
- **ST-004 [Must]:** As a maintainer, I can evolve schema safely. **Accept:** migration applies on clean PostgreSQL; ORM does not create/update production schema.

## EPIC E2 — Identity and assets

- **ST-010 [Must]:** As an analyst/admin, I authenticate using the approved maintained identity provider. **Accept:** invalid/expired identity denied; no custom password/token protocol exists.
- **ST-011 [Must]:** As an administrator, I grant role permissions. **Accept:** all protected operations deny by default and role tests cover allowed and denied cases.
- **ST-012 [Should]:** As an operator, I register/deactivate synthetic monitored assets and scoped sources. **Accept:** identifiers/status are validated, secrets are never returned, and changes are audited.
- **ST-013 [Must for V0.2.1]:** As an asset API maintainer, I can rely on the existing synthetic registry's bounded contract and auditable lifecycle. **Accept:** API authorization and error behavior, request and pagination boundaries, lifecycle conflicts, PostgreSQL constraints/indexes, and transactional actor-attributed audit entries have positive and negative verification; provider and source integration remain out of scope. See `docs/asset-registry-hardening.md`.
- **ST-014 [Must for V0.2.2]:** As an authorized asset reader, I can filter the bounded inventory by existing asset type and lifecycle status and search existing names. **Accept:** exact supported enum values, bounded literal case-insensitive name matching, filters applied before page slicing, exact filtered `totalElements`, stable existing ordering, safe errors, and PostgreSQL-backed combination tests. No new asset fields, external search service, or speculative indexes. See `docs/asset-inventory-query.md`.
- **ST-015 [Must for V0.2.3]:** As an authorized asset reader, I can view a specific asset's audit history. **Accept:** existing asset required; bounded page/size and exact total; chronological `occurred_at ASC, id ASC` order; expose only action and timestamp; existing `asset:read` permission; safe 404 and empty-history behavior; PostgreSQL-backed tests. Reuse the current append-only audit table without a schema or index change. See `docs/asset-audit-history.md`.

## EPIC E3 — Event intake and normalization

- **ST-020 [Must]:** As an authorized source, I submit a bounded event. **Accept:** schema, required fields, size and identity are checked; invalid requests return safe errors and persist no accepted event.
- **ST-021 [Must]:** As an analyst, I can trace normalized event time and ingestion time. **Accept:** schema version and UTC timestamps are stored separately and API offsets are explicit.
- **ST-022 [Must]:** As a source, I can retry safely. **Accept:** same source/event ID creates one event and one evaluation; conflicting content gets 409.
- **ST-023 [Should]:** As an analyst, I search events. **Accept:** only allow-listed filters, capped date range/page size, and authorization are enforced.

## EPIC E4 — Detection and alerting

- **ST-030 [Must]:** As an analyst, I can explain an alert. **Accept:** deterministic rule revision, match result, and bounded evidence are linked to every generated alert.
- **ST-031 [Must]:** As an analyst, I transition alert state. **Accept:** only diagrammed transitions pass; close/reopen reason and actor/time are recorded; conflict has no partial write.
- **ST-032 [Should]:** As an analyst, I assign and prioritize alerts. **Accept:** permission checked, values validated, each change audited.

## EPIC E5 — Incidents and audit

- **ST-040 [Should]:** As an analyst, I open an incident from alerts. **Accept:** authorized alert references link once and incident timeline records creator/time.
- **ST-041 [Should]:** As an analyst, I add notes and resolve/close/reopen an incident. **Accept:** size limits and required reasons enforced; state changes append timeline/audit records.
- **ST-042 [Must]:** As an auditor, I can reconstruct sensitive changes. **Accept:** actor, action, target, time, outcome exist for agreed sensitive operations; ordinary application role cannot edit/delete audit rows.
- **ST-043 [Should]:** As an auditor, I query audit records read-only. **Accept:** permission required and query bounded.

## EPIC E6 — Operations and release evidence

- **ST-050 [Must]:** As a developer, I run synthetic demonstration data. **Accept:** generator is deterministic and contains no real logs or secrets.
- **ST-051 [Must]:** As an operator, I inspect useful signals. **Accept:** structured logs redact secrets/payloads; metrics have bounded labels; health is safe.
- **ST-052 [Must]:** As a maintainer, I get automated verification. **Accept:** CI builds/tests, validates OpenAPI, checks dependency/security baseline with least privilege, and has no deployment permissions.
- **ST-053 [Should]:** As an operator, I can back up and restore. **Accept:** documented local procedure is exercised on synthetic data and restore integrity is checked.

## Could / Won't

- **Could:** basic aggregate operational report, a second synthetic source mapping, extra performance profile after workload is approved.
- **Won't for V1.0.0:** real external integrations, endpoint agents/response, machine-learning detections, multi-tenant isolation, distributed broker, console, cloud deployment, enterprise SIEM/EDR claims.

## Suggested sequence

E1 → E2 → E3 → E4 → E5 → E6. Incident work may be reduced if owner chooses to defer incident lifecycle; in that case preserve audit and alert workflow and update scope/README together.

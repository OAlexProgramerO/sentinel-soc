# V0.2.1 Asset Registry Hardening

## Objective

Stabilize the existing synthetic asset registry through focused API, validation, pagination, lifecycle, persistence, audit, and authorization verification. Keep the modular monolith, current API paths, and proposed role model. This milestone does not add a new product subsystem.

## Current behavior

- `POST /api/v1/assets` registers an active asset with a server-generated UUID.
- `GET /api/v1/assets` returns a bounded page; `GET /api/v1/assets/{assetId}` returns one record.
- `PUT /api/v1/assets/{assetId}` replaces the editable fields of an active asset.
- `POST /api/v1/assets/{assetId}/deactivate` transitions an active asset to inactive.
- Successful create, update, and deactivate operations append actor-attributed audit records in the same database transaction.
- Assets have no external identifiers or secrets. Inactive assets cannot be updated or deactivated again; deletion and reactivation are not supported.
- Asset read/manage permissions are proposed in Q-016. A trusted authentication adapter and identity provider are not configured; Q-004 remains owner-pending.
- Asset name and description limits are 128 and 1000 Unicode code points respectively at the request and domain boundaries, matching PostgreSQL `VARCHAR(n)` and the OpenAPI contract.

## Validation limits

The code point constraint handles supplementary Unicode characters without counting a surrogate pair twice. Required-name and no-control-character rules remain separate constraints. The same size limits are applied by Bean Validation and the asset domain model before JDBC persistence.

## Scope and exclusions

This milestone may correct proven contract, boundary-validation, pagination, lifecycle, query-index, audit, authorization, or verification gaps in the existing registry. Preserve the current routes unless compatibility evidence justifies a documented migration.

Event ingestion, source credentials and source registry, detection, alerts, incidents, provider-specific authentication, external integrations, and production deployment remain out of scope. Do not add a login flow or claim production authentication or certification.

## Acceptance criteria

- Each existing asset route has API-level positive and negative tests for its contract and authorization boundary.
- Invalid input and pagination boundaries produce safe client errors; list queries remain bounded and deterministically ordered.
- Lifecycle conflicts do not add success audit rows; successful audit rows identify the actor, action, and asset in the same transaction.
- PostgreSQL constraints, migration behavior, and runtime audit-table privileges have integration evidence.
- The OpenAPI contract, README, changelog, backlog, roadmap, and verification record describe only implemented behavior and explicit limitations.
- Java 21 verification, PostgreSQL/Testcontainers CI, Compose startup smoke checks, and repository hygiene checks pass before tagging `v0.2.1`.

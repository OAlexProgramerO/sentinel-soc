# V0.2.4 Asset Audit History Filters

## Scope

The authenticated, read-only endpoint retrieves an existing asset's history and supports optional filters. It reuses the audit module's ownership of `sentinel.audit_entries`, the existing asset-read permission, the API's Problem Details behavior, and its bounded pagination conventions.

## Contract decisions

- Route: `GET /api/v1/assets/{assetId}/audit-history`.
- Query parameters: zero-based `page` from 0 through 1000 (default 0) and `size` from 1 through 100 (default 25).
- Optional `eventType` is an exact, case-sensitive `AssetAuditAction`: `ASSET_REGISTERED`, `ASSET_UPDATED`, or `ASSET_DEACTIVATED`. Unsupported or empty values are rejected safely.
- Optional `from` and `to` are ISO-8601 date-times with an explicit UTC offset. Both bounds are inclusive; either may be omitted. A malformed value or `from` later than `to` is rejected safely. Equal bounds select records at that exact instant.
- When supplied together, all filters combine with logical AND before pagination.
- Invalid or empty `eventType`, malformed/unzoned `from` or `to`, and a `from` instant later than `to` return the existing safe `400 INVALID_PARAMETER` response. Equal bounds are valid and include entries at that instant.
- Order records chronologically by `occurred_at ASC`, then `id ASC` for deterministic ties.
- Return the exact filtered `totalElements` and existing page metadata so clients can navigate history consistently with the asset inventory.
- Return only the audit action and occurrence timestamp for each row. Do not expose the actor UUID, audit-row UUID, target identifier, outcome, or other database fields.
- Return the existing safe `ASSET_NOT_FOUND` response when the asset does not exist; an existing asset with no records returns an empty page.
- Apply the existing `asset:read` authorization, which includes the proposed analyst and auditor roles. This capability does not add authentication or change role policy.
- Read the asset, page, and exact count in one read-only repeatable-read transaction.

## Persistence and trade-offs

The audit application contract exposes the bounded history query; the audit module owns the `AssetAuditRepository` port and its JDBC adapter. The existing table already constrains audit targets to assets, records the required action and UTC timestamp, and has an index on `(target_id, occurred_at DESC)`. PostgreSQL can scan that index backwards for chronological access. The existing schema therefore supports the bounded query without a migration or new index. The UUID tie-breaker provides stable ordering for equal timestamps; additional index tuning is deferred until representative query plans show a need.

Audit rows are append-only for the runtime database role. History reads reuse that boundary and do not modify existing entries. Responses intentionally omit actor identity and outcome even though those values remain in persistence.

## Verification

Focused unit, API, and PostgreSQL integration tests cover supported/unsupported event types, offset normalization, malformed and reversed ranges, inclusive boundaries, combined filtering, page bounds, ordering, exact totals, empty and missing assets, safe response fields, and authorization. OpenAPI documents the same filter semantics. Java 21 local verification passed with Docker-dependent tests skipped; hosted verification passed all tests including PostgreSQL integration. See the [verification record](verification-record.md).

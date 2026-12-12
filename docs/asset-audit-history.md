# V0.2.3 Asset Audit History

## Scope

Add optional filters to the authenticated, read-only endpoint for one existing asset. Reuse `sentinel.audit_entries`, `AuditEntryRepository`, the existing asset-read permission, the asset API's Problem Details behavior, and its bounded pagination conventions.

## Contract decisions

- Route: `GET /api/v1/assets/{assetId}/audit-history`.
- Query parameters: zero-based `page` from 0 through 1000 (default 0) and `size` from 1 through 100 (default 25).
- Optional `eventType` is an exact, case-sensitive `AssetAuditAction`: `ASSET_REGISTERED`, `ASSET_UPDATED`, or `ASSET_DEACTIVATED`. Unsupported or empty values are rejected safely.
- Optional `from` and `to` are ISO-8601 date-times with an explicit UTC offset. Both bounds are inclusive; either may be omitted. A malformed value or `from` later than `to` is rejected safely. Equal bounds select records at that exact instant.
- When supplied together, all filters combine with logical AND before pagination.
- Order records chronologically by `occurred_at ASC`, then `id ASC` for deterministic ties.
- Return the exact filtered `totalElements` and existing page metadata so clients can navigate history consistently with the asset inventory.
- Return only the audit action and occurrence timestamp for each row. Do not expose the actor UUID, audit-row UUID, target identifier, outcome, or other database fields.
- Return the existing safe `ASSET_NOT_FOUND` response when the asset does not exist; an existing asset with no records returns an empty page.
- Apply the existing `asset:read` authorization, which includes the proposed analyst and auditor roles. This capability does not add authentication or change role policy.
- Read the asset, page, and exact count in one read-only repeatable-read transaction.

## Persistence and trade-offs

The existing table already constrains audit targets to assets, records the required action and UTC timestamp, and has an index on `(target_id, occurred_at DESC)`. PostgreSQL can scan that index backwards for chronological access. The existing schema therefore supports the bounded query without a migration or new index. The UUID tie-breaker provides stable ordering for equal timestamps; additional index tuning is deferred until representative query plans show a need.

Audit rows are append-only for the runtime database role. History reads reuse that boundary and do not modify existing entries. Responses intentionally omit actor identity and outcome even though those values remain in persistence.

## Verification

Acceptance requires service and API tests for page bounds, ordering, exact totals, empty and missing assets, safe response fields, anonymous and insufficient-role denial, plus PostgreSQL-backed integration tests using the existing migrations. Update OpenAPI and the bilingual README only after behavior is implemented and validated.

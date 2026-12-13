# V0.2.5 Asset Audit Event Details

## Scope

Add an authenticated, read-only lookup for one existing asset audit event. Reuse the audit table and `AuditEntryRepository`; do not add schema, modules, or authentication behavior.

## Contract decisions

- Route: `GET /api/v1/assets/audit-events/{eventId}`.
- `eventId` is the UUID stored as the audit row primary key.
- Return the event ID, target asset ID, audit action, and UTC occurrence timestamp. Do not return actor identity, outcome, or other internal persistence fields.
- Use the existing `asset:read` authorization applied to `/api/v1/assets/**`.
- Return the existing safe Problem Details shape with `404 AUDIT_EVENT_NOT_FOUND` when no asset audit event has that ID.
- Keep the operation read-only and use parameterized lookup by primary key.

## Example

```http
GET /api/v1/assets/audit-events/10000000-0000-4000-8000-000000000001
```

```json
{
  "id": "10000000-0000-4000-8000-000000000001",
  "assetId": "20000000-0000-4000-8000-000000000002",
  "action": "ASSET_UPDATED",
  "occurredAt": "2026-12-12T12:00:00Z"
}
```

Anonymous callers receive `401 UNAUTHENTICATED`; authenticated callers without `asset:read` receive `403 ACCESS_DENIED`. The response intentionally excludes actor UUID and outcome.

## Verification

Focused service, MVC, and PostgreSQL integration tests cover a successful lookup, a missing event, and denied authorization. The live Springdoc description and repository OpenAPI contract both include the route and safe response fields.

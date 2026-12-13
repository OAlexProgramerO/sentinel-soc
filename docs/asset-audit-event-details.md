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

## Verification

Focused tests cover a successful lookup, a missing event, and denied authorization. The OpenAPI contract documents the route and safe response fields.

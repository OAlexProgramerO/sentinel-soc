# Event lifecycle

## Canonical event

Required envelope: `eventId` (source-scoped stable identifier), `sourceId`, `schemaVersion`, `eventType`, `occurredAt` (RFC 3339 offset), `receivedAt` (server UTC), and a bounded `attributes` object. The exact field allow-list and source mappings are approved before an adapter is implemented. Do not include credentials, unrestricted host/user details, or arbitrary attachments.

## Processing

```mermaid
sequenceDiagram
  participant S as Authorized source
  participant I as Ingestion API
  participant N as Validator/normalizer
  participant D as Detection evaluator
  participant A as Alert operation
  participant DB as PostgreSQL
  S->>I: Submit bounded event + idempotency key
  I->>N: Validate identity, size, schema
  N-->>I: Canonical event or safe rejection
  I->>DB: Check source-scoped uniqueness and persist event
  I->>D: Evaluate enabled immutable rule revisions
  D-->>I: Deterministic matches with evidence
  I->>A: Create alert for each qualifying match
  A->>DB: Persist alert and append audit in transaction
  I-->>S: Accepted, duplicate, or rejected result
```

The initial recommendation is synchronous processing in a bounded transaction. Whether the entire workflow can share one transaction depends on implementation and must be tested; do not report acceptance before durable completion. Keep batch limits and maximum attribute size as explicit configuration backed by benchmark and abuse tests.

## Idempotency and failures

- Unique key: `(source_id, source_event_id)`; enforce in the database and require the source to keep identifiers stable.
- Repeated identical submission returns the original accepted outcome without duplicate evaluation or alert creation.
- Same key with materially different content returns a conflict and creates an operational signal without echoing the payload.
- Invalid schema/size/authentication receives a safe 4xx response and is not persisted as an accepted event.
- Database or evaluator failure returns a retryable server response; retry is safe due to the uniqueness constraint. If persistence commits before evaluation in the eventual design, a durable processing state and recovery mechanism become mandatory.
- No external message broker or remote source integration is part of the initial baseline.

## Retention and privacy

Retention periods remain owner-pending. Define separate limits for event attributes, alerts, incidents/notes, and audit. Delete or minimize raw/source payload after normalization unless a documented use case requires bounded retention. Apply query indexes only to agreed filters, keep JSON attributes size-limited, disallow client-supplied SQL expressions, and review backups for retention/deletion behavior. Store UTC internally; API timestamps carry offsets.

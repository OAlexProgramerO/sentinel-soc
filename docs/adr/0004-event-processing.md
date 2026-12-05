# ADR-0004: Synchronous bounded event processing

- **Status:** Proposed
- **Context:** No throughput, latency, or availability target exists; a synthetic workflow is the initial goal.
- **Decision:** Start synchronously with bounded input and source-scoped database idempotency. Add no broker until benchmark and recovery requirements justify it.
- **Alternatives:** Broker-based asynchronous pipeline improves buffering/independent scaling but adds delivery, retry, ordering, poison-message, replay, and operations burdens. In-memory async work risks loss on restart.
- **Consequences:** Requests must have size/time limits and retry-safe semantics. If processing outgrows a transaction, introduce durable processing state/outbox before asynchronous delivery.

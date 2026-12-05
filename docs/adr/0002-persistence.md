# ADR-0002: PostgreSQL and versioned migrations

- **Status:** Proposed
- **Context:** Events, alerts, incidents, and audit need relational integrity and bounded query patterns.
- **Decision:** Evaluate PostgreSQL as initial database; use versioned Flyway migrations and prohibit production ORM schema creation/update.
- **Alternatives:** Embedded H2 is easy for demos but differs from production semantics. Document databases weaken needed relations. Separate event/search stores add operational cost.
- **Consequences:** A local PostgreSQL environment and backup/restore guidance are needed. Exact supported major and Flyway compatibility remain pending verification. JSONB only for bounded flexible attributes.

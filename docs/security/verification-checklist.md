# Security verification checklist

**Reference checked:** OWASP ASVS **5.0.0**, official stable release, 2026-12-05. [Official project](https://asvs.owasp.org/) · [Downloads](https://asvs.owasp.org/downloads/)

This is a prioritized engineering checklist informed by ASVS 5.0.0, not a complete ASVS mapping, certification, or compliance assertion. Confirm exact requirement identifiers against the official release when implementation tests are authored; do not infer identifiers from older versions.

| Priority | Control objective | Planned evidence | Threat link |
|---|---|---|---|
| P0 | Authenticate through maintained OIDC; validate issuer/audience/expiry; deny invalid identity | Security configuration review and negative API tests | SEC-01 |
| P0 | Server-side role and resource authorization; deny by default | Permission matrix tests including cross-resource denial | SEC-02 |
| P0 | Authenticate event sources; support revocation, narrow scope, and source-scoped idempotency | Ingestion authorization, duplicate/replay/conflict tests | SEC-03 |
| P0 | Enforce request, batch, nesting, field, time, and query limits | Boundary tests and bounded load test | SEC-04, SEC-08 |
| P0 | Use parameterized persistence and allow-listed filters/sorting | Integration tests and static review | SEC-08 |
| P0 | Protect secrets and sensitive event data in configuration, errors, logs, metrics, and backups | Secret scan; redaction tests; safe error tests; backup access review | SEC-06, SEC-09, SEC-10 |
| P0 | Immutable rule revisions and explainable decision evidence | Authorization and end-to-end traceability tests | SEC-05 |
| P0 | Append-only audit behavior for sensitive actions; least-privileged DB grants | Mutation-denial tests and grant review | SEC-07 |
| P0 | TLS outside local development; secure session/token handling | Deployment configuration review and transport test | SEC-01, SEC-03 |
| P1 | CI least privilege, reviewed/pinned actions, dependency and static checks | Workflow policy review and retained CI results | SEC-11 |
| P1 | Safe health/readiness routes and no sensitive diagnostic output | Endpoint tests and config review | SEC-12 |
| P1 | Separate migration and runtime database privileges; versioned migrations | Migration test and role/grant review | SEC-07, SEC-09 |
| P1 | Define retention, deletion, backup, restore, and safe shutdown behavior | Approved policy, restore exercise, lifecycle tests | SEC-09 |
| P2 | Reassess abuse controls and performance after workload targets are approved | Recorded benchmark and risk review | SEC-04 |

No ASVS verification level is claimed. Requirement-level mapping and evidence links should be maintained as controls become implemented.

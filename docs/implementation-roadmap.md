# Implementation roadmap

This is a dependency-aware proposal, not a schedule promise. Owner-pending decisions and measured workload may change sequencing.

| Milestone | Entry criteria | Tasks | Exit evidence |
|---|---|---|---|
| `V0.1.0` Foundation | Phase 0 architecture review; select Maven/DB/auth assumptions | Create Java 21 Spring Boot skeleton and wrapper; add safe profiles/health; migration setup; minimal API error model; least-privilege CI; startup test | Clean Windows/Linux build, startup test, migration test, workflow success |
| `V0.2.0` Identity/assets | Identity provider and role matrix approved | Provider-independent actor/role primitives, deny-by-default asset authorization, synthetic asset registry | Positive/negative authorization tests; audited changes. OIDC/provider integration remains owner-pending; source registry deferred. |
| `V0.2.1` Asset Registry Hardening | Existing synthetic registry and PostgreSQL CI available | Verify and harden the current routes, validation, bounded deterministic pagination, lifecycle, persistence, audit, and authorization | Java 21 verification; PostgreSQL/Testcontainers integration and CI startup pass; documentation matches behavior; annotated `v0.2.1` tag |
| `V0.2.2` Asset inventory query | Existing bounded asset list and persisted type/status/name fields | Add optional exact type/status filters and bounded literal name search; preserve page bounds/order and report filtered total count | API/service boundary tests; PostgreSQL filter/count tests; OpenAPI and bilingual README match; Java 21 and hosted CI pass; annotated `v0.2.2` tag |
| `V0.2.3` Asset audit history | Transactional asset audit rows and asset-read authorization already exist | Add a read-only, bounded chronological history endpoint for one existing asset; return action/time only and reuse existing persistence | Safe response and authorization tests; missing/empty history and pagination tests; PostgreSQL integration; OpenAPI and bilingual README match; Java 21 and hosted CI pass; annotated `v0.2.3` tag |
| `V0.3.0` Ingestion | Event schema, size limits, source identity approved | Synthetic source; validation/normalization; idempotency; bounded event query | Duplicate/conflict/boundary tests and documented event contract |
| `V0.4.0` Authorization verification | Existing asset API and trusted role-authority contract | Verify read/manage permissions across existing routes and safe deny-by-default responses | Role-permission matrix and negative authorization tests; hosted CI passes |
| `V0.4.1` Documentation maintenance | Existing implementation and V0.4.0 evidence | Synchronize release metadata, README guides, changelog, roadmap, OpenAPI, and verification record | Documentation diff review; Maven verification; annotated tag and GitHub Release |
| `V0.5.0` Detection | Canonical schema accepted | Versioned deterministic rules; immutable revisions; evidence model | Rule unit tests and explainable match result |
| `V0.6.0` Alerts | Rule-to-alert behavior approved | Alert creation, state machine, assignment/priority if retained, audit events | Transition/authorization/audit tests |
| `V0.7.0` Incidents/audit | Incident scope and closure criteria approved | Incident links, notes, timeline, authorized audit query | Synthetic case workflow and audit reconstruction tests |
| `V0.8.0` Operations | Retention/deployment assumptions decided | Metrics, synthetic dataset, backup/restore instructions, operational guide | Safe health/log evidence and exercised local restore |
| `V0.9.0` Hardening | Core flow complete | Threat review, dependency/static checks, performance baseline, fix findings | Recorded results; no unresolved critical/high findings without accepted treatment |
| `V0.10.0` Release candidate | Must stories implemented | Freeze contract, run end-to-end and install validation, review docs | Reproducible candidate and limitations list |
| `V1.0.0` Stable target | All owner-approved acceptance criteria pass | Resolve blocking findings; publish runbook and release notes after approval | Test evidence, security review, API/doc consistency, owner acceptance |

No tag, release, deployment, or push is part of this plan without explicit owner authorization.

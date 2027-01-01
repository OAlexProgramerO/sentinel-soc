# Open decisions register

Status meanings: **Proposed** is a reversible engineering recommendation; **Owner-pending** changes product scope, operations, data policy, or external commitments; **Deferred** is out of initial scope unless evidence changes.

| ID | Decision | Recommendation | Impact | Status |
|---|---|---|---|---|
| Q-001 | First event sources | Synthetic generator plus one documented adapter | Defines demo boundary | Owner-pending |
| Q-002 | Event volume, maximum payload/batch, latency | Benchmark synthetic workload before fixing limits | Capacity and synchronous design | Owner-pending |
| Q-003 | Retention by event/alert/incident/audit category | Define separate periods and deletion behavior; avoid indefinite raw payload retention | Privacy, storage, backup | Owner-pending |
| Q-004 | Identity provider and local demo | OIDC through Spring Security; select provider/configuration before IAM work | Auth, local reproducibility | Owner-pending |
| Q-005 | Database and version | Use PostgreSQL 17 (`postgres:17-alpine`) in local Compose and Testcontainers; Flyway 12.4.0 and PostgreSQL JDBC 42.7.14 resolve from the Boot BOM | Persistence and local setup | Resolved for V0.6.0; immutable image digest remains deferred |
| Q-006 | Event processing | Bounded synchronous transaction; measure before broker | Failure/retry model | Proposed |
| Q-007 | Multi-tenancy | Single demo organization; defer tenant isolation | Data model/security | Deferred |
| Q-008 | Audit immutability | Append-only application access and restricted DB grants; no cryptographic immutability claim | Evidence assurance | Proposed |
| Q-009 | Deployment target | Local reproducibility; deployment out of Phase 0 | Operations/CI | Deferred |
| Q-010 | Repository license | Do not select without owner choice | Reuse rights | Owner-pending |
| Q-011 | Security assurance claim | Use ASVS 5.0.0 as reference; no certification/full-compliance claim | Public claims | Proposed |
| Q-012 | Console integration | `/api/v1` contract consumed by separate `sentinel-console` | API compatibility | Proposed |
| Q-013 | Runtime languages | English technical artifacts; deliberate i18n later if requested | Product scope | Deferred |
| Q-014 | Incident scope/state | Include basic incidents only if owner accepts proposed states and closure rules | V1 scope | Owner-pending |
| Q-015 | Workspace identity | The V0.0.1 checkout was verified as the designated official repository, on branch `main`, with `origin` set to the official GitHub repository; it had no prior commits | Release provenance | Resolved for V0.0.1; future checkouts must still be verified |
| Q-016 | V0.2 role and asset permissions | Proposed: `SOC_ADMIN` manages assets; `SOC_ANALYST` and `SOC_AUDITOR` read assets; unknown roles receive no asset permissions. Assign roles only from a trusted authentication adapter. | Provider group mapping and asset disclosure | Proposed; owner approval pending |
| Q-017 | Minimal V0.2 asset fields and lifecycle | Proposed: server-generated UUID, name, enumerated type, optional bounded description, active/inactive status, and UTC timestamps; omit external IDs and secrets. Permit deactivation without deletion or reactivation in this milestone. | API compatibility and inventory semantics | Proposed; owner approval pending |
| Q-018 | Source registry scope | Defer source registry and source credentials until source identity, first source, ingestion scope, and provider are decided. V0.2 asset records do not imply event-ingestion authorization. | Avoids an unauthenticated source identity model | Owner-pending |
| Q-019 | V0.2 identity integration boundary | Keep actor and proposed-role primitives provider-independent until Q-004 selects a provider; deployable authentication/claim mapping is not supplied by these primitives. | Prevents an unreviewed identity-provider commitment | Proposed; owner approval pending |
| Q-020 | V0.2.2 asset inventory query semantics | Use exact uppercase type/status enums; combine filters before existing bounded pagination; search only the existing name with a 128-code-point, trimmed, case-insensitive literal substring; expose exact filtered `totalElements` from the same repeatable-read snapshot as the page; retain `created_at DESC, id ASC`. Do not add indexes until representative query-plan evidence justifies them. | Stable client behavior and predictable query cost; repeatable-read snapshot adds brief transaction scope | Implemented for V0.2.2; revisit query cost with workload evidence |
| Q-021 | Java LTS runtime baseline | Upgrade the project runtime from Java 21 to Java 25 LTS, the latest LTS as of 2026-12-18. Keep Spring Boot 4.1.2 and verify compatibility through its supported Java range; enforce Java 25 in Maven, CI, and the application container. | Contributors and deployments must use JDK 25; older JDKs are intentionally rejected | Resolved per owner request; local Maven verification passed, hosted CI pending |
| Q-022 | V0.6.0 GitHub Release classification | Publish the owner-requested `v0.6.0` GitHub Release with pre-release disabled while preserving pre-release defaults for other `v0.x.y` tags | One stable GitHub Release below 1.0.0; does not assert production stability | Resolved per owner request; see ADR-0009 |
| Q-023 | Enforceable module architecture | Keep the modular monolith; use application ports, a published audit application contract, and ArchUnit rules rather than Maven submodules or distributed services | Prohibited dependency directions fail the test phase without changing deployment topology | Implemented for V0.6.0; see ADR-0007 and ADR-0008 |

## Phase 0 recommendations

| ID | Resolved for planning | Status |
|---|---|---|
| D-001 | Initial topology: modular monolith | Proposed in ADR-0001 |
| D-002 | Initial processing: bounded synchronous execution | Proposed in ADR-0004 |
| D-003 | Persistence: PostgreSQL 17 with Flyway 12.4.0 and versioned migrations | Implemented; see ADR-0002 and technology baseline |
| D-004 | Identity: OIDC through maintained Spring Security integration | Proposed in ADR-0003; provider remains owner-pending |
| D-005 | Build: Maven Wrapper; exact wrapper generation deferred | Proposed in ADR-0005 |
| D-006 | Security reference: OWASP ASVS 5.0.0 | Accepted for verification planning |
| D-007 | Console: separate `sentinel-console` repository | Accepted by the project charter |

Architecture recommendations are documented in ADRs as proposed, not falsely labeled as owner-approved. Update decision statuses when the owner responds.

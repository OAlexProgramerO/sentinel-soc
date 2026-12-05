# Threat model

**Status:** Proposed design, not an implementation assessment. Method: STRIDE. Likelihood and impact use Low/Medium/High planning ratings. Verification items map to `docs/security/verification-checklist.md`; no control is claimed as implemented.

## Assets and trust boundaries

Assets: identity/session claims, source credentials, event and normalized data, rule revisions, detection evidence, alerts/incidents/notes, audit records, database/backups, configuration/secrets, build artifacts. Boundaries: public client to API; event source to ingestion; API to OIDC provider; application to database; CI to repository/artifacts; operator to deployment environment.

| Threat/scenario | Asset and STRIDE | Likelihood / impact | Mitigation | Residual risk and evidence |
|---|---|---|---|---|
| Stolen/replayed user session or disabled account still accepted (Spoofing) | User identity; client/API | Medium / High | OIDC, short provider-managed sessions/tokens, issuer/audience checks, revocation/disable policy, TLS | Provider/session settings remain deployment-dependent. Test invalid, expired, wrong-audience, and disabled subjects (SEC-01). |
| Overprivileged analyst or object-level access bypass (Elevation/Tampering) | Alerts/incidents/notes; API boundary | Medium / High | Explicit permission matrix, deny-by-default, resource-level policy, audit privileged changes | Policy bugs remain possible. Positive/negative role and cross-resource tests (SEC-02). |
| Compromised source credential submits forged or replayed events (Spoofing/Repudiation) | Ingestion and event data; source/API | Medium / High | Unique source identity, narrow scope, rotation/revocation, TLS, source-scoped idempotency | Credential theft cannot be eliminated. Test revocation, replay, duplicate and conflict behavior (SEC-03). |
| Malformed, oversized, or deeply nested payload exhausts parser/storage (DoS) | API capacity and database | Medium / High | Request/batch/field limits, safe parser depth, timeouts, rate/abuse limits at chosen edge, bounded queries | Deployment edge controls are pending. Boundary and load tests (SEC-04). |
| Rule author changes or activates unsafe/incorrect detection logic (Tampering/Repudiation) | Rule revisions and alert evidence | Medium / High | Immutable revisions, authorization, validation, activation audit, deterministic evaluator, no executable rule code | Insider/admin error remains. Test revision immutability and evidence trace (SEC-05). |
| Alert/incident notes expose secrets or harmful content (Information disclosure) | Investigation records | Medium / Medium | Input limits, output encoding at clients, sensitive-data guidance, restricted access, redaction | Human-entered content remains sensitive. Test access and logging redaction (SEC-06). |
| Audit rows altered or deleted by application/db operator (Tampering) | Audit evidence | Low / High | Append-only API, restricted DB role, separate migration role, backups, integrity checks where required | Same-admin database tampering remains possible; no cryptographic immutability claim. Verify grants and mutation denial (SEC-07). |
| SQL injection or expensive user-selected filters (Tampering/DoS) | Database and records | Medium / High | Parameterized queries, allow-listed filters/sorts, maximum page and time range, least privilege | Query regressions remain. API tests and static review (SEC-08). |
| Backup/configuration leak or unsafe restore (Information disclosure/Tampering) | Events, identities, audit, secrets | Medium / High | Encrypted restricted backups, secret manager/environment injection, restore test, separate migration/application DB roles | Exact environment controls/retention pending. Document and test restore before V1 (SEC-09). |
| Secrets, payloads, or internal error details leak via logs/metrics (Information disclosure) | Secrets and event data | Medium / High | Structured allow-listed fields, no raw body logging, redaction, safe Problem Details, bounded labels | Framework defaults need review. Test error/log output (SEC-10). |
| Dependency compromise or CI token misuse (Tampering) | Source/build artifacts | Medium / High | Minimal workflow permissions, pinned/reviewed actions, dependency updates/scanning, no deploy secrets, protected review | Upstream compromise persists. Inspect workflow permissions and scan results (SEC-11). |
| Health/API reveals internal topology or readiness leaks dependencies (Information disclosure) | Deployment metadata | Low / Medium | Safe liveness/readiness details, no environment dump, management routes restricted | Operational misconfiguration remains. Endpoint disclosure tests (SEC-12). |

## Security choices and open limits

Use OIDC through maintained Spring Security integration; select provider before IAM implementation. Require TLS outside local development. Keep database runtime credentials least-privileged and migrations separately authorized. Retention/deletion, rate-limit placement, backup target, and deployment network boundaries require owner decisions. Threat model must be revisited when real integrations, multi-tenancy, or deployment are proposed.

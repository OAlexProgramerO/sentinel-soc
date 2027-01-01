# Change log

All notable changes are documented here. The project follows Semantic Versioning principles; milestones before 1.0.0 are not stable production releases.

## [0.6.0] - Unreleased

Architectural evolution of the modular monolith.

See the [V0.6.0 release notes](docs/release-notes/v0.6.0.md) for compatibility, verification, and known limitations.

### Changed

- Separated asset, audit, identity, API adapter, and shared platform responsibilities. Added application-owned persistence ports and JDBC adapters for assets, audit, and actor identity.
- Moved audit operations behind an explicit application contract and made audit append require the active asset transaction. Audit-history reads declare repeatable-read isolation.
- Moved cross-module HTTP exception mapping into the API adapter. Removed the unused Spring Data JPA/Hibernate dependency; PostgreSQL and Flyway schema semantics remain unchanged.
- Set project and OpenAPI metadata to `0.6.0`. Configured the release workflow to classify exactly `v0.6.0` as a stable GitHub Release while retaining prerelease behavior for other `v0.x.y` tags.

### Tests

- Added ArchUnit rules for domain/framework separation, application/infrastructure direction, adapter boundaries, repository ownership, and module cycles.
- Added audit application tests and retained API, authorization, error handling, request-correlation, and OpenAPI contract coverage.
- `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 212 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker is unavailable locally. Spotless and packaging passed. Docker-backed integration and hosted CI remain pending.

### Documentation

- Updated the architecture overview, module ownership/dependency map, C4 views, technology baseline, bilingual READMEs, roadmap, open decisions, and ADRs 0007–0009.

## [0.5.13] - 2026-12-31

API request correlation verification.

### Tests

- Added coverage for generated request IDs, accepted and lowercased valid IDs, and replacement of missing, empty, malformed, nil, and control-character IDs.
- Verified request ID isolation across concurrent requests, MDC cleanup, and matching correlation in response headers, Problem Details, and structured logs.
- Verified malformed correlation metadata and internal diagnostics are not exposed through response metadata or logs. No production defect or API behavior change was required.

### Documentation

- Documented existing request-ID validation, normalization, replacement, and MDC lifecycle behavior with MVC and filter-level test evidence.

## [0.5.12] - 2026-12-30

API error-handling verification.

### Tests

- Expanded MVC regression tests for Problem Details response fields, status, media type, request ID header/body correlation, and deterministic unexpected-error output.
- Verified that unexpected exception diagnostics and oversized submitted filter values are not returned in HTTP responses or application logs. Test markers are synthetic and are not credentials.
- No production behavior, routes, authorization, dependencies, or database behavior changed; no verified implementation defect required a fix.

### Documentation

- Documented the verified API error response behavior, optional request-path `instance`, and non-disclosure test coverage in the security quality requirements.

## [0.5.11] - 2026-12-29

HTTP security configuration verification.

### Changed

- Added the explicit `Referrer-Policy: no-referrer` response header.
- Retained existing CSP, frame denial, and MIME sniffing protections. Verified Spring Security's HSTS behavior applies only to secure requests; no duplicate HSTS configuration was introduced.
- No authorization rules, role permissions, CORS allowlist, endpoints, or business behavior changed.

### Tests

- Expanded HTTP response tests to assert exact CSP, frame, MIME, and referrer headers.
- Verified HSTS is present on secure requests and absent on plain HTTP.
- Verified unconfigured CORS origins are rejected for normal and preflight requests.

### Documentation

- Documented response header policy, the empty-by-default CORS allowlist, and the TLS termination boundary for HSTS in the security quality requirements.

### Validation

- Focused `SecurityWebMvcTest` passed: 16 tests, 0 failures, 0 errors, 0 skips.
- Java 25 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 192 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker Desktop is unavailable locally.
- Hosted CI is the release gate for Docker-backed integration tests, Maven verification, and publication; local skipped integration tests are not counted as passed.

## [0.5.10] - 2026-12-28

Configuration security verification.

### Fixed

- Added validated database configuration properties so missing or blank database URL, usernames, and passwords fail during application startup.
- Disabled Spring Boot's unused generated in-memory development user, which logged a generated password despite the application's stateless security configuration disabling form login and HTTP Basic. Existing route authorization is unchanged.

### Tests

- Added configuration tests for missing and blank required settings, plus acceptance of a complete configuration.
- Added HTTP and log regression checks that use synthetic test-only markers to verify `/api/v1/info`, health/error responses, and application logs do not disclose exception diagnostics.
- No real credentials were added to tests or logs; no API, database permission, or migration changes were made.

### Documentation

- Documented required environment variables, local defaults, safe `.env` setup, and Git exclusion behavior in both README sections.

### Validation

- `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 190 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker Desktop is unavailable locally.
- Docker Compose configuration validation passed. CI generates and masks per-run ephemeral credentials rather than printing fixed values; `.env`, `.env.*`, and local variants are ignored by Git, and no local secret files are tracked.
- Hosted [GitHub Actions Build and verify run 52344726362](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/52344726362) passed all 190 tests, including all 24 PostgreSQL integration tests, Compose validation, and application/PostgreSQL startup checks. Database test credentials were masked in CI output. Tag-triggered release verification and publication remain required.

## [0.5.9] - 2026-12-27

Health endpoint verification.

### Tests

- Added HTTP-level checks for successful liveness and readiness responses, public accessibility, JSON response structure, and status codes.
- Exercised unavailable database connections through the actual readiness service and verified the HTTP 503 body contains only the safe `DOWN` status.
- Added coverage for database validity checks that raise `SQLException`; readiness remains false without exposing exception content.
- No runtime behavior, endpoints, authentication, authorization, database permissions, or migrations changed.

### Documentation

- Corrected the implemented liveness/readiness OpenAPI summaries and described the existing HTTP 503 JSON response schema.

### Validation

- Focused health checks passed: 17 tests, 0 failures, 0 errors, 0 skips.
- Local `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 178 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker Desktop is unavailable locally.
- Hosted [GitHub Actions run 52138679630](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/52138679630) passed: 178 tests, 0 failures, 0 errors, 0 skips, including all 24 PostgreSQL/Testcontainers tests. Docker Compose validation and application/PostgreSQL startup also passed; readiness returned `{"status":"UP"}`.

## [0.5.8] - 2026-12-26

Git release-history integrity audit.

### Added

- Added a reusable audit that checks annotated version tags and their local/remote targets, membership in official `main` history, published GitHub Releases, documented versions, and prerelease metadata consistency.
- Added focused unit tests and a non-blocking GitHub Actions workflow for main pushes, pull requests, scheduled runs, and manual dispatch. The workflow publishes a Markdown report as a job summary and downloadable artifact; it does not create, move, or delete tags or releases.
- Added a post-publication audit report to the existing verified-tag release workflow.
- No application behavior, API, authorization, database behavior, or SOC capabilities changed.

### Validation

- Python unit tests passed: 7 tests, 0 failures.
- Workflow YAML parsed; trigger, permission, and job-dependency checks are recorded in the verification record.
- The baseline remote audit reported the documented-but-untagged `v0.2.0` and `v0.2.3`, and inconsistent prerelease metadata for `v0.5.7`. No historical tags or releases were changed.

## [0.5.7] - 2026-12-25

Automated GitHub Release publication for verified version tags.

### Added

- Added a dedicated GitHub Actions workflow for pushed annotated `vMAJOR.MINOR.PATCH` tags.
- The workflow checks out the exact tagged commit, verifies it is in the official `main` history, sets up Java 25, and runs `mvnw clean verify` before release publication.
- Separated read-only verification permissions from the release job's minimum `contents: write` permission. Existing releases are left unchanged; publication failures fail the workflow.
- No application behavior, authorization, database behavior, endpoints, or SOC capabilities changed.

### Validation

- Temurin JDK 25 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed with Docker/Testcontainers enabled; all PostgreSQL integration tests ran without skips.
- GitHub Actions tag-triggered verification and publication are verified for `v0.5.7` before release completion.

## [0.5.6] - 2026-12-24

PostgreSQL append-only audit permission verification.

### Tests

- Strengthened the existing PostgreSQL integration test to attempt `UPDATE`, `DELETE`, and `TRUNCATE` against a populated audit table using the application login, which inherits `sentinel_runtime`.
- Asserted that each statement fails with PostgreSQL permission-denied SQLSTATE `42501` and that the seeded audit entry remains unchanged.
- Retained the existing successful asset lifecycle test, which verifies that registration, update, and deactivation still append audit entries.
- No permissions, migrations, runtime application behavior, or API capabilities changed.

### Validation

- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 176 tests, 0 failures, 0 errors, and 0 skips, including all 24 PostgreSQL/Testcontainers tests.
- Docker Compose configuration and isolated PostgreSQL/application startup passed; readiness returned `UP` and `/api/v1/info` returned version `0.5.3`.

## [0.5.5] - 2026-12-23

Runtime OpenAPI consistency release.

### Fixed

- Corrected runtime OpenAPI metadata for asset query constraints and documented response codes/content types so it matches the checked-in contract.

### Tests

- Added MVC tests that load `/v3/api-docs` and compare the implemented asset routes, operations, parameters, response codes, content types, and response schema types with `docs/api/openapi.yaml`.
- Kept SnakeYAML at runtime scope; verified the packaged application includes the SnakeYAML runtime JAR.

### Validation

- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 176 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker is unavailable locally.
- Hosted CI, including PostgreSQL integration and application startup, is verified separately before release.

## [0.5.4] - 2026-12-22

Documentation-only update.

### Changed

- Synchronized both README guides with the implementation verified through V0.5.3, including deterministic audit-history pagination and automated OpenAPI contract checks.
- Corrected the implementation roadmap to distinguish delivered releases from unimplemented, unscheduled proposals. Clarified that the earlier V0.5.0 detection proposal was not delivered and corrected the V0.3.0 description.
- No application behavior, API routes, authorization, or database behavior changed.

## [0.5.3] - 2026-12-21

### Fixed

- Documented the shared safe `500` Problem Details response for every implemented asset and audit operation; the global exception handler already returned this response.

### Tests

- Added automated OpenAPI contract checks for implemented asset routes, path/query parameters and constraints, success schemas, documented status codes, and Problem Details error content.

### Validation

- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 173 tests, 0 failures, 0 errors, and 0 skips, including all 24 PostgreSQL/Testcontainers tests.

## [0.5.2] - 2026-12-20

### Tests

- Added PostgreSQL-backed API coverage for page boundaries that split audit entries sharing the same timestamp, asserting stable `id ASC` ordering across successive pages.
- Confirmed the existing audit-history query already orders by `occurred_at ASC, id ASC`; no persistence or runtime behavior change was needed.

### Validation

- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 170 tests, 0 failures, 0 errors, and 0 skips, including all 24 PostgreSQL/Testcontainers tests.

## [0.5.1] - 2026-12-19

### Changed

- Upgraded the enforced Java runtime baseline to Java 25 LTS across Maven, the application container, CI, and current documentation.
- Updated the OpenAPI contract to describe V0.5.1 and the safe field-level validation details returned by the existing asset API.

### Fixed

- Made invalid path, query, and filter parameters report deterministic field-specific errors when the field can be identified, without including submitted values.

### Tests

- Added regression coverage for PostgreSQL audit rollback on asset updates and deactivation, filtered pagination at sparse/max offsets, and conditional lifecycle conflicts.
- Expanded MVC coverage for safe validation details and content types.

### Validation

- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 170 tests, 0 failures, 0 errors, and 0 skips, including all 24 PostgreSQL/Testcontainers tests.
- Docker Compose configuration, Dockerfile image build, PostgreSQL startup, readiness, and `/api/v1/info` reporting `0.5.1` passed with an isolated validation project.
- The OpenAPI 3.1 YAML parsed successfully and `git diff --check` passed.

## [0.4.1] - 2026-12-18

Documentation maintenance release.

### Changed

- Aligned the Maven build, runtime application information, OpenAPI contract, and test expectations with release `0.4.1`.
- Updated the English and Spanish README status, standalone Spanish guide, implementation roadmap, and verification record to reflect delivered `V0.4.0` authorization coverage without implying that detection or ingestion features exist.
- Kept all backend behavior, authorization policy, security controls, database behavior, and CI workflows unchanged.

### Validation

- Java 21 `mvnw.cmd clean verify` passed locally with 165 tests, 0 failures, 0 errors, and 22 Docker-dependent PostgreSQL/Testcontainers tests skipped because Docker is unavailable. Packaging and Spotless passed.
- Hosted [GitHub Actions run 50425830163](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/50425830163) passed Maven verification, Compose validation, PostgreSQL/application startup, and test report upload.

## [0.4.0] - 2026-12-17

Authorization verification release.

### Added

- Added role-to-permission and HTTP authorization matrix coverage for ADMIN, ANALYST, and AUDITOR across existing asset read and management routes.
- Verified deny-by-default behavior for unknown authenticated routes and safe Problem Details authorization responses without exception, trace, or route disclosure.
- No authorization policy or backend functionality changed; tests model the existing trusted-adapter contract by mapping role authorities to permissions.

### Validation

- Java 21 `mvnw.cmd clean verify` passed locally: 165 tests, 0 failures, 0 errors, 21 Docker-dependent PostgreSQL tests skipped because Docker is unavailable. Hosted [GitHub Actions run 50170975359](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/50170975359) passed all 165 tests without skips, including PostgreSQL integration tests; Compose validation and PostgreSQL/application startup passed. CI logs contained no authorization exception/trace disclosures in test responses.

## [0.3.1] - 2026-12-16

GitHub Actions maintenance release.

### Changed

- Upgraded `actions/checkout` to `v6`, `actions/setup-java` to `v6`, and `actions/upload-artifact` to `v7`, maintained releases that run on Node.js 24.
- Preserved Maven verification, test report upload, Docker Compose validation, and PostgreSQL application startup behavior.

### Validation

- Java 21 `mvnw.cmd clean verify` passed locally: 160 tests, 0 failures, 0 errors, and 21 Docker-dependent PostgreSQL tests skipped because Docker is unavailable locally.
- Hosted [GitHub Actions run 49929450361](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49929450361) passed all 160 tests without skips, Compose validation, and PostgreSQL/application startup. Its log has no Node.js 20 or deprecated-action warnings.

## [0.3.0] - 2026-12-15

Asset registry validation and lifecycle query release.

### Changed

- Asset name and description limits now count Unicode code points, matching PostgreSQL `VARCHAR` and the OpenAPI `maxLength` semantics. Valid supplementary Unicode characters are no longer rejected because Java counts their UTF-16 surrogate units separately.
- Confirmed the inventory's existing exact `ACTIVE`/`INACTIVE` status filter and extended PostgreSQL integration coverage to verify inventory results across deactivation.

### Validation

- Java 21 `mvnw.cmd clean verify` passed locally: 160 tests, 0 failures, 0 errors, and 21 Docker-dependent PostgreSQL tests skipped because Docker is unavailable locally. Hosted [GitHub Actions run 49664263581](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49664263581) passed all 160 tests, including the PostgreSQL integration tests.
- Source registration, event ingestion, and detection remain out of scope; decision Q-018 remains owner-pending.

## [0.2.5] - 2026-12-13

Asset audit event details release.

### Added

- Added read-only `GET /api/v1/assets/audit-events/{eventId}` to retrieve one asset audit event by its UUID.
- Returned the event ID, target asset ID, action, and occurrence timestamp while omitting actor identity and internal outcome fields.
- Applied the existing `asset:read` permission and safe `404 AUDIT_EVENT_NOT_FOUND` handling for unknown event IDs.
- Documented the endpoint in the OpenAPI contract and endpoint guide.

### Validation

- Java 21 `mvnw.cmd clean verify` passed: 150 tests, 0 failures, 0 errors; 19 Docker-dependent integration tests were skipped locally. Hosted [GitHub Actions run 49170885718](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49170885718) passed all 150 tests without skips.

## [0.2.4] - 2026-12-12

Asset audit history filtering release.

### Added

- Added optional exact `eventType` filtering to the per-asset audit history endpoint.
- Added inclusive `from` and `to` ISO-8601 offset date-time filters; all supplied filters combine before pagination.
- Added safe validation for unsupported event types, malformed or unzoned timestamps, and reversed ranges while preserving exact filtered totals, bounded pagination, and chronological ordering.
- Retained the read-only per-asset history response with only the audit action and occurrence timestamp.
- Documented the filters in the endpoint contract and OpenAPI specification.

### Validation

- Required Java 21 verification and hosted GitHub Actions passed for `0.2.4`. See [the verification record](docs/verification-record.md).

## [0.2.2] - 2026-12-10

Asset inventory query and filtering release.

### Added

- Added optional exact `assetType` and lifecycle `status` filters to the authorized asset inventory query.
- Added bounded case-insensitive literal substring search against the existing asset name.
- Added exact `totalElements` for records matching filters before pagination while preserving existing page bounds and deterministic ordering.

### Validation status

- Local Java 21 verification passed: 105 tests, 0 failures, 0 errors, and 12 Docker-dependent PostgreSQL tests skipped because Docker is unavailable locally. Hosted GitHub Actions passed all tests and started the application with PostgreSQL; see [the verification record](docs/verification-record.md).

## [0.2.1] - 2026-12-09

Asset Registry hardening release. The changes verify and document the existing synthetic asset registry; they do not add event ingestion, detection, alerting, incident management, or an identity provider.

### Changed

- Standardized asset validation and request-parameter failures as Sentinel Problem Details with stable error codes and request IDs.
- Aligned asset API error responses and input bounds in the OpenAPI contract with the implemented controllers and validation behavior.
- Added a versioned PostgreSQL index for the bounded asset page ordering and removed the unused asset status/name index without rewriting an applied migration.

### Tests and security evidence

- Expanded asset API tests for boundaries, missing records, lifecycle conflicts, authorization failures, and the full create/read/update/deactivate flow.
- Verified successful asset lifecycle audit attribution and the runtime database role's append-only access to audit history.
- The application does not authenticate users itself. Identity provider decision Q-004 and proposed role approval Q-016 remain pending; source registration Q-018 remains deferred.

### Validation

- Release-gate commands and CI evidence are recorded in [the verification record](docs/verification-record.md).

## [0.2.0] - Superseded development baseline (unreleased)

### Added

- Added provider-independent actor identity mapping and proposed role-to-permission primitives. No identity provider, sign-in flow, or OIDC integration is included; Q-004 remains owner-pending.
- Added a bounded synthetic asset registry API with create, read, update, and deactivate operations. Successful mutations append audit entries transactionally; asset deletion and reactivation are not provided.
- Added PostgreSQL migrations, least-privilege runtime grants, unit, MVC, and PostgreSQL integration coverage for the identity and asset foundation.

### Limitations

- Role names and permissions remain proposals pending owner approval (Q-016). An upstream trusted authentication adapter must supply the typed principal and trusted authorities; this milestone does not authenticate requests by itself.
- Source registration and ingestion credentials remain deferred (Q-018). No event-ingestion authorization is implied by asset registration.

### Validation

- Java 21 `clean verify` passed locally: 47 tests, 0 failures, 0 errors, 8 Docker-dependent PostgreSQL integration tests skipped. GitHub Actions run [48179428305](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48179428305) passed all tests, PostgreSQL/Testcontainers, Compose validation and startup, readiness/API smoke checks, teardown, and report upload.

## [0.1.0] - Unreleased

The Foundation implementation is merged into `main` but has not been formally released or tagged as `v0.1.0`.

### Added

- Added a Java 21 and Spring Boot modular-monolith application skeleton with local, test, and production configuration profiles.
- Added application information and liveness/readiness endpoints, safe Problem Details handling, request IDs, Spring Security defaults, PostgreSQL/Flyway wiring, and an initial schema migration.
- Added a non-root Java runtime image, localhost-bound Docker Compose stack, separate migration/application database roles, and CI startup smoke-check steps.
- Added unit, MVC security, and PostgreSQL Testcontainers integration tests, plus Maven Wrapper and GitHub Actions verification.

### Validation

- `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed on JDK 21: 17 tests, 0 failures, 0 errors, 3 PostgreSQL integration tests skipped because Docker was unavailable; packaging and Spotless passed.
- GitHub Actions run [47931173582](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/47931173582) passed on the recovery branch, including its PostgreSQL/Testcontainers tests.
- GitHub Actions run [47933781330](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/47933781330) passed Maven verification, Compose configuration, PostgreSQL/application startup and readiness/API smoke checks, teardown, and test report upload.

### Limitations

- This is a backend foundation, not a functioning SOC workflow. Event ingestion, detection, alerts, incidents, OIDC, and production deployment remain out of scope. Docker startup and readiness were verified by the GitHub Actions run above.
- It is not production-certified and makes no OWASP ASVS compliance claim.

## [0.0.1] - 2026-12-05

This is the first official planning baseline. Sentinel SOC application implementation has not started. Application builds and runtime tests have not been performed. Technology choices remain proposals subject to documented owner decisions and implementation compatibility verification.

### Added

- Established the initial Phase 0 baseline for product scope, requirements, architecture, security, API, backlog, roadmap, and CI.

### Documentation

- Added the synchronized English and Spanish project README and the initial V0.0.1 release documentation.
- Added the project charter, functional and quality requirements, diagnosis, backlog, roadmap, technology baseline, and verification record.

### Architecture

- Documented the proposed modular monolith, module boundaries, data model, event lifecycle, and alert/incident state machines.
- Added five proposed Architecture Decision Records covering architecture, persistence, identity, event processing, and testing/operations.

### Security

- Added a proposed STRIDE threat model and an OWASP ASVS 5.0.0-oriented verification checklist. No implementation assurance or ASVS compliance is claimed.

### DevOps

- Added a least-privilege CI workflow that reports the planning-only state and runs Maven verification only when an application wrapper and build descriptor exist.

### Known Limitations

- This release contains planning documents only; the SOC application has not been implemented.
- Application compilation, runtime tests, penetration testing, and security scanning have not been performed.
- Proposed technology choices and product requirements await the decisions recorded in `docs/06-open-decisions.md` and implementation compatibility checks.

## [0.0.0] - Unreleased

- Started Sentinel SOC product and architecture planning.
- Added initial charter, scope, functional and quality/security requirements, architecture hypothesis, versioning plan, and open-decision register.
- Established English as the project working language with a synchronized bilingual root README.
- Added Phase 0 diagnosis, proposed modular monolith architecture, module/data/event diagrams, state machines, threat model, ASVS-oriented checklist, and proposed OpenAPI contract.
- Added five proposed ADRs, V1.0.0 backlog, implementation roadmap, and technology baseline with verification limits, plus an explicit verification record.
- No application skeleton was created because the build tool, identity provider, and final persistence choice remain proposed or owner-pending.

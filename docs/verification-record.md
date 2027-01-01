# Verification record

## V0.6.0 architectural evolution — 2027-01-01

- The pre-change assessment confirmed a clean `main` worktree aligned with `origin/main`, with no existing `v0.6.0` tag or GitHub Release. The actual dependency baseline was Spring Boot 4.1.2, Java 25.0.2 for Maven, Maven Wrapper 3.10.2, PostgreSQL 17, Flyway 12.4.0, Spring JDBC 7.0.10, and PostgreSQL JDBC 42.7.14.
- The prior implementation baseline passed 200 tests with 0 failures/errors; all 24 PostgreSQL/Testcontainers tests were skipped because the local Docker engine was unavailable.
- After the module-boundary changes, local `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 212 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped. All 10 `ModuleBoundaryTest` rules passed. Spotless and packaging passed.
- The first final verification attempt failed only on Spotless formatting in moved Java files. Applied the repository formatter and reran the complete clean verification successfully; no tests were weakened or skipped by configuration.
- Docker availability check failed because `dockerDesktopLinuxEngine` was unavailable. The 24 PostgreSQL/Testcontainers tests did not execute locally and are not counted as passed. Hosted CI must execute these tests before release.
- Existing API, authorization, security, error-handling, OpenAPI contract, and application tests passed in the full suite. No database migration or permission grant was changed. No endpoint change was introduced.
- Hosted [main Build and verify run 53177185691](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/53177185691) passed on the tagged commit, including Maven tests, Compose validation, and PostgreSQL/application startup. The [release-history audit run 53177185775](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/53177185775) also passed.
- Tag-triggered [Verify and publish release run 53177413075](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/53177413075) passed all jobs: tag/main ancestry validation, release-history audit tests, Java 25 Maven clean verification (212 tests, 0 failures/errors/skips, including all 24 PostgreSQL integration tests and 10 architecture rules), stable release publication, and the post-publication audit report.
- Published [GitHub Release v0.6.0](https://github.com/OAlexProgramerO/sentinel-soc/releases/tag/v0.6.0) is not a prerelease (`isPrerelease=false`). Annotated tag object `ef85c4976c28253fd6e6360b44b89485d9579926` points to commit `c612358cac520407b75152f13cb44a45b6cc76f1`.

## V0.5.13 API request correlation verification — 2026-12-31

- Before editing, confirmed a clean `main` worktree aligned with `origin/main` at `aff17a5ff9923690b4752277bfcbdffd379f9a15`; no local or remote `v0.5.13` tag or GitHub Release existed.
- Existing request-ID handling already preserved valid UUIDs in lowercase, replaced missing or invalid values with generated UUIDs, propagated the chosen ID to the response/request attribute/MDC, and removed the MDC key after request processing. No verified production defect required changing runtime behavior.
- Expanded filter tests for generated IDs, valid uppercase normalization, invalid/missing/empty/nil/control-character inputs, request metadata, MDC cleanup, and concurrent requests held simultaneously to verify per-request ID isolation.
- Expanded MVC coverage to assert generated UUID response headers and that a malformed control-character request ID is replaced consistently in the Problem Details body and structured logs without exposing the supplied value or internal exception diagnostic.
- Documented the established correlation policy and test evidence in the security quality requirements and changelog.
- Focused Java 25 `RequestIdFilterTest` and `SecurityWebMvcTest`: 26 tests, 0 failures, 0 errors, 0 skips.
- Java 25 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 200 tests reported, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker is unavailable locally. PostgreSQL integration did not execute locally and is not counted as passed. Spotless and packaging passed.
- Maven console and Surefire reports contained no synthetic malformed-ID marker, internal diagnostic marker, database hostname, or password-like text. `git diff --check` passed.
- Hosted CI remains the release gate for Docker-backed integration tests, Maven verification, and tagged pre-release publication.

## V0.5.12 API error-handling verification — 2026-12-30

- Before editing, confirmed a clean `main` worktree aligned with `origin/main` at `5a3167fc65d5062918ab1d7c157cdb5365afa7db`; no local or remote `v0.5.12` tag or GitHub Release existed.
- Existing handlers already returned fixed Problem Details for expected and unexpected failures, propagated request IDs, and logged only the request ID and unexpected exception class. No verified implementation defect required a production behavior change.
- Strengthened MVC tests to assert exact Problem Details fields and media types for representative validation, authentication, authorization, and unexpected-error responses; check request ID header/body correlation; verify identical repeated unexpected-error bodies for the same request ID; and reject leakage of synthetic SQL, credential-like diagnostics, or oversized submitted filter values.
- Updated the security quality requirements and changelog with the verified behavior. No endpoints, authorization rules, dependencies, database behavior, or business behavior changed.
- Focused Java 25 `SecurityWebMvcTest` and `AssetControllerWebMvcTest`: 78 tests, 0 failures, 0 errors, 0 skips.
- Java 25 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 193 tests reported, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker is unavailable locally. PostgreSQL integration did not execute locally and is not counted as passed. Spotless and packaging passed.
- Maven console and Surefire reports contained no synthetic request marker, diagnostic marker, database hostname, password-like text, or SQL statement. `git diff --check` passed.
- Hosted CI remains the release gate for Docker-backed integration tests, Maven verification, and tagged pre-release publication.

## V0.5.11 HTTP security verification — 2026-12-29

- Before editing, confirmed `main` and `origin/main` were aligned at `0a2c5eaa5891972d55a364397005b4396d24e900`, with a clean worktree and official `origin` URL. No local or remote `v0.5.11` tag or GitHub Release existed.
- Existing Spring Security configuration already set CSP to `default-src 'none'; frame-ancestors 'none'; base-uri 'none'`, denied framing, enabled `nosniff`, and configured CORS only for `/api/v1/**` with an empty default origin allowlist, no credentials, and bounded methods/headers. Default Spring Security HSTS was already conditional on secure requests. No authorization change or duplicate HSTS setup was needed.
- Added explicit `Referrer-Policy: no-referrer`. Expanded MVC response tests to assert exact CSP, frame, MIME, and referrer headers; HSTS appears on a secure request and is absent on HTTP. Requests from an unconfigured origin, including CORS preflight, are rejected.
- Documented the API-only CSP rationale, effective CORS limits, conditional HSTS behavior, and TLS-terminating edge responsibility in `docs/03-quality-and-security.md`. No production certification or full security compliance claim is made.
- Focused Java 25 `SecurityWebMvcTest`: 16 tests, 0 failures, 0 errors, 0 skips.
- Java 25 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 192 tests reported, 0 failures, 0 errors, and 24 skips. All 24 skipped tests are `FoundationPostgresIntegrationTest`; Docker Desktop is unavailable locally, so PostgreSQL integration did not execute locally and is not counted as passed. Spotless and packaging passed.
- `git diff --check` passed. Hosted CI supplies the Docker-backed integration evidence and gates the tagged release publication.

## V0.5.10 configuration security verification — 2026-12-28

- Before editing, confirmed `main` and `origin/main` were aligned at `44603d3d8b2b0fc51941039f7441cd047b9505a9`, matching the published v0.5.9 baseline. No local or remote `v0.5.10` tag or GitHub Release existed.
- Existing configuration required database secrets to be present in environment placeholders, but blank values passed into datasource configuration without explicit validation. Existing error and readiness handlers logged only exception types and returned generic/safe bodies, but lacked regression tests covering sensitive-looking diagnostics at both HTTP and logging boundaries.
- Spring Boot's unused fallback in-memory user also logged its generated development password when the stateless security filter chain disabled form login and HTTP Basic. Disabled that unused autoconfiguration; protected route authorization and API behavior remain unchanged.
- Added validated `sentinel.database` properties for URL, runtime username/password, and migration username/password. Local defaults remain limited to non-sensitive URL/username values; passwords have no defaults. The production profile requires all five properties. The test profile retains synthetic database-only values.
- Added configuration tests rejecting missing or blank values for each required setting and accepting a complete nonblank configuration. Added HTTP/log tests using a synthetic marker to verify `/api/v1/info`, readiness failure, internal API errors, and captured application logs omit the marker, JDBC host, and password diagnostic.
- `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 190 tests, 0 failures, 0 errors, and 24 skipped. `FoundationPostgresIntegrationTest` accounts for all 24 skips because the local Docker Desktop engine is unavailable; PostgreSQL integration did not execute locally and is not counted as passed.
- Docker Compose model validation passed with validation-only environment values. `git check-ignore` confirmed `.env`, `.env.local`, and `.env.production` are ignored, and `git ls-files` confirmed none are tracked. `git diff --check` passed.
- Maven and Surefire outputs contained no synthetic secret marker, password diagnostic, or generated Spring Security development password. No actual credentials were used in tests or validation. Hosted PostgreSQL integration and GitHub publication remain unverified by this local run.
- Review of the baseline CI logs found fixed validation-only strings printed in step environment summaries (not real credentials). Updated CI to generate per-run random test credentials and mask them before subsequent Compose steps; verification of that log change is pending the next hosted workflow run.
- Hosted [main Build and verify run 52344726362](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/52344726362) passed on `73cc6afe69e991a3eab2b6405a28bdfcb43ceb65`: 190 tests, 0 failures/errors/skips, including all 24 PostgreSQL integration tests. Compose validation, PostgreSQL/application startup, readiness, and `/api/v1/info` smoke checks passed.
- CI log review confirmed per-run database values were masked and found no prior fixed validation values, test-only secret marker, or generated Spring Security password. The separate [release-history audit run 52344726300](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/52344726300) also passed. Tag-triggered Maven verification and GitHub Release publication remain pending.

## V0.5.9 health endpoint verification — 2026-12-27

- Confirmed clean `main` at `2ed299a89dd065df02f608e377cb08f8cb232b6f`, equal to `origin/main`; `v0.5.9` was absent locally, remotely, and from GitHub Releases before edits.
- Existing health behavior was already safe: liveness returned only `UP`; readiness mapped database validation to `UP`/`DOWN` and HTTP 200/503; `ReadinessService` caught `SQLException` and logged only its exception type. No runtime behavior change was justified.
- Existing coverage had a liveness HTTP check, a readiness failure HTTP check, a PostgreSQL-backed readiness success check, and service tests for invalid/unavailable connections. It lacked readiness success/error response assertions at the MVC boundary and an `SQLException` from `Connection.isValid`.
- Added MVC tests using the real `ReadinessService` with a deterministic mocked `DataSource`: liveness returns HTTP 200 and exactly `{"status":"UP"}` without opening a connection; successful readiness returns HTTP 200 and exactly `{"status":"UP"}`; an unavailable connection with a synthetic JDBC URL, hostname, username, password, and SQL text returns HTTP 503 and exactly `{"status":"DOWN"}`. Added a service regression test for an exception during connection validation.
- The checked-in OpenAPI called implemented health routes “Proposed” and omitted the JSON schema for the existing readiness 503 response. Updated operation descriptions and documented the safe `Health` response for both readiness statuses.
- Focused `SecurityWebMvcTest` and `ReadinessServiceTest`: 17 tests passed, 0 failures/errors/skips. Full `mvnw.cmd --batch-mode --no-transfer-progress clean verify`: 178 tests, 0 failures/errors, 24 PostgreSQL/Testcontainers tests skipped because the local Docker Desktop daemon is unavailable. The Docker endpoint check confirmed the daemon could not be reached; the skipped PostgreSQL tests are not counted as passed.
- Parsed the OpenAPI YAML and verified the expected health paths, 200/503 response codes, JSON media types, and `Health` schema references; `git diff --check` passed.
- Hosted [main CI run 52138679630](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/52138679630) passed: 178 tests, 0 failures, 0 errors, and 0 skips, including all 24 PostgreSQL/Testcontainers tests against Docker Engine 29.4.2. Docker Compose validation and PostgreSQL/application startup passed; the readiness endpoint returned `{"status":"UP"}`.
- Hosted [release-history audit run 52138679543](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/52138679543) passed and uploaded its report artifact.

## V0.5.8 Git release-history integrity audit — 2026-12-26

- Confirmed before editing that `main` and `origin/main` were aligned at `70abf4fa8f5bd0d93cbcb898714fd1f7da72f49c`; `v0.5.8` did not exist locally, remotely, or as a GitHub Release.
- The baseline remote audit found 3 unresolved inconsistencies: documented `v0.2.0` and `v0.2.3` have no remote tags or published releases; `v0.5.7` is marked stable while most published `v0.5.x` releases are prereleases. The other inspected tags were annotated, matched locally/remotely, pointed into `main`, and had published releases. No historical tags or releases were changed.
- Added a reusable Python audit and seven focused unit tests covering local/remote annotated and lightweight tags, peeled tag targets, paginated GitHub Releases, documented-version extraction, ancestry/target inconsistencies, prerelease metadata, and report clarity.
- Added a non-blocking workflow for `main` pushes, pull requests, weekly schedule, and manual dispatch. It publishes the generated Markdown report as a workflow summary and artifact. The existing tag workflow runs the audit unit tests before Maven verification and generates a post-publication audit report.
- `python -m unittest discover -s scripts/tests -v` passed: 7 tests, 0 failures. Python syntax checks passed. Both workflow files parsed as YAML. The initial workflow-assertion check used an incorrect step index and failed; inspection showed the test step at index 3, and the assertions were corrected before rerunning validation.
- This audit confirms tag agreement and reachability from `main`, not immutability against a coordinated move of both local and remote tags; Git contains no independent expected-SHA manifest.
- No Java sources or dependency manifests changed; the tag-triggered release workflow remains responsible for Java 25 Maven verification before publication.

## V0.5.7 GitHub Release automation — 2026-12-25

- Release audit completed before edits. Local `main` and remote `origin/main` were aligned at `32bfd4cca8b670df8fd3672f64c12bdc3d973ccc`. Local branches included a stale `feature/v0.1.0-foundation` branch whose upstream is gone and `recovery/v0.1.0-foundation-clean`; the only remote branch was `main`.
- All current published version tags were present both locally and remotely. In particular, `v0.5.5` is annotated at tag object `c86a182f1aab58e4412a50aa6b9051685868a8e5`, targeting `43255bd3ac820bbf5450661e9b6a5c3e577b8967`; `v0.5.6` is annotated at tag object `bdc1da0c15cba2be758fe43ca0dcc7224d66140f`, targeting `32bfd4cca8b670df8fd3672f64c12bdc3d973ccc`.
- GitHub Releases `v0.5.5` and `v0.5.6` both exist, are published prereleases, and refer to their corresponding tags. Historical tag/release gaps found: `v0.1.0`, `v0.2.0`, and `v0.2.3` have no local/remote tags or GitHub Releases. These older gaps were not backfilled. `v0.5.0` is an unimplemented proposal, not a missing release.
- Added `.github/workflows/release.yml`, triggered by pushed `v*` tags. It accepts annotated `vMAJOR.MINOR.PATCH` tags, checks out that exact tag with full history, verifies its commit is an ancestor of official `main`, sets up Java 25, and runs `./mvnw --batch-mode --no-transfer-progress clean verify` before release publication.
- Verification and publication run as separate jobs: verification has `contents: read`; publication alone has `contents: write`. An existing release is left unchanged; GitHub CLI publication errors fail the workflow. Version `0.x` releases preserve the established prerelease convention. The workflow does not create or push tags.
- Root README English and Spanish sections and standalone Spanish README now describe V0.5.7 release automation. No application code, API, authorization, or database behavior changed.
- Python/PyYAML 6.0.3 parsed the workflow, and assertions confirmed the `v*` trigger, exact-ref checkout, verify-before-publish job dependency, and `contents: read` / `contents: write` permission split.
- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 176 tests, 0 failures, 0 errors, 0 skips. All 24 PostgreSQL/Testcontainers tests executed with Docker Engine 29.8.2 available.
- `git diff --check` passed. The final tag-triggered GitHub Actions result and release URL are confirmed after the `v0.5.7` tag push.

# V0.5.6 PostgreSQL append-only audit permission verification — 2026-12-24

- Strengthened the existing PostgreSQL integration test rather than duplicating it. The test creates a unique asset and audit entry through the application service, confirms the connection is `sentinel_app` and a member of `sentinel_runtime`, then attempts a targeted `UPDATE`, targeted `DELETE`, and table `TRUNCATE`.
- All three attempts were rejected with PostgreSQL SQLSTATE `42501`; the original audit entry remained unchanged. The existing PostgreSQL application-service lifecycle test also continues to verify that register, update, and deactivate each append a successful audit entry.
- The focused Testcontainers test passed against PostgreSQL 18.7: 1 test, 0 failures, 0 errors, 0 skips.
- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed against PostgreSQL 18.7: 176 tests, 0 failures, 0 errors, 0 skips, including all 24 PostgreSQL/Testcontainers tests.
- Docker Compose configuration validation and isolated local startup passed with PostgreSQL 17 and the application image. `/api/v1/health/ready` returned `UP`; `/api/v1/info` reported the unchanged runtime version `0.5.3`. The isolated stack, network, and data volume were removed after the check.
- No production code, grants, migrations, authorization behavior, or database logic changed.

## V0.5.5 runtime OpenAPI consistency — 2026-12-23

- Added MVC tests that retrieve runtime `/v3/api-docs` and compare the implemented asset routes, operations, parameter names/constraints, response codes, content types, response schema types, and response headers with `docs/api/openapi.yaml`.
- The new checks demonstrated that runtime OpenAPI omitted the documented `search` maximum length, error response codes/content types, and the `Location` response header. Added Springdoc annotations to describe those existing API constraints and responses; no API behavior, authorization, database behavior, or routes changed.
- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 176 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker is unavailable locally.
- Confirmed SnakeYAML remains declared with `runtime` scope and packaged as `BOOT-INF/lib/snakeyaml-2.6.jar`. Hosted CI and publication are verified separately before release.

## V0.5.4 documentation consistency — 2026-12-22

- Updated the English/Spanish README guides and implementation roadmap to distinguish delivered V0.5.3 behavior from unimplemented proposals. Corrected the V0.3.0 description and clarified that the earlier V0.5.0 detection proposal was not delivered.
- `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 173 tests, 0 failures, 0 errors, and 24 PostgreSQL/Testcontainers tests skipped because Docker is unavailable.
- Documentation-only change: application code, API behavior, and runtime version metadata remain unchanged at `0.5.3`. Hosted CI and publication are verified separately before release.

## V0.5.3 OpenAPI contract verification — 2026-12-21

- Confirmed `C:\Github\sentinel-soc` on `main`, clean and aligned with `origin/main` at `dd73a2978acd638e038722f4577c8a09159e5e00`.
- Added automated checks that compare implemented `AssetController` operations to documented asset paths/methods, path parameters and UUID constraints, query parameter names/types/defaults/ranges/enums/formats, success response schemas, and documented status codes/error media types.
- The new response check found the OpenAPI contract omitted `500` for all implemented asset and audit routes, although the global exception handler returns a safe `application/problem+json` response for unexpected exceptions. Added a reusable `InternalServerError` response and referenced it from each existing asset operation; no endpoint, authorization, or database behavior changed.
- A first full verification ran while Docker Desktop was stopped and skipped the 24 PostgreSQL tests. After starting Docker Desktop, Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 173 tests, 0 failures, 0 errors, and 0 skips, including all 24 PostgreSQL/Testcontainers tests.
- The initial hosted run failed during application startup because declaring SnakeYAML as test-scoped removed it from the packaged runtime classpath. Changed the dependency scope to `runtime`; the repeated local clean verification passed with 173 tests and no skips, and an isolated Docker Compose PostgreSQL/application smoke test returned readiness `UP` and API version `0.5.3`.
- OpenAPI metadata and the `/api/v1/info` test expectation report version `0.5.3`. Hosted CI and publication are verified separately before release.

## V0.5.2 audit-history pagination stability — 2026-12-20

- Confirmed `C:\Github\sentinel-soc` on `main`, clean and aligned with `origin/main` at `de5558758e81a0ecebd7aece08c163d54e9a631b`.
- `AuditEntryRepository` already orders audit history by `occurred_at ASC, id ASC`, as specified in the existing audit-history contract. No production query or data-structure change was justified.
- Extended the PostgreSQL-backed HTTP integration test to use page size 1 with two entries sharing a timestamp, inserted in reverse UUID order. Successive pages return the entries in ascending UUID order, followed by the later timestamp.
- The first focused test invocation was skipped because Docker Desktop was stopped. After starting Docker Desktop, the focused test passed with 0 failures and 0 skips. Full Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 170 tests, 0 failures, 0 errors, and 0 skips, including all 24 PostgreSQL/Testcontainers tests.
- OpenAPI metadata now reports `0.5.2`. Hosted CI and publication are verified separately before release.

## V0.5.1 API quality and reliability — 2026-12-19

- Confirmed `C:\Github\sentinel-soc` on `main`, starting at `a400257de316d012a6823e02cc13ac73f88dae98`, equal to `origin/main`; preserved the existing Java 25 baseline changes and all unrelated repository content.
- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 170 tests, 0 failures, 0 errors, and 0 skips. All 24 PostgreSQL/Testcontainers integration tests passed against PostgreSQL 18.7. The system `java` command resolves JDK 21, so JDK 25 was explicitly prepended to `PATH` for this verification.
- Docker Compose configuration and the `eclipse-temurin:25-jre-alpine` application image built successfully. An isolated Compose project started PostgreSQL 17 and the application; `/api/v1/health/ready` returned `UP` and `/api/v1/info` reported version `0.5.1`. The isolated containers, network, and validation volume were removed afterward.
- PyYAML parsed the OpenAPI 3.1 contract and confirmed version `0.5.1`; `git diff --check` passed.
- An initial PostgreSQL deactivation-rollback assertion compared Java nanoseconds with PostgreSQL's microsecond timestamp precision and failed. The assertion was corrected to compare against the timestamp read back from PostgreSQL; update and deactivation rollback tests then passed, followed by the complete clean verification above.
- This entry records local evidence; hosted CI and publication are verified separately before release.

## Java 25 LTS runtime upgrade — 2026-12-18

- Confirmed Java 25 is the latest LTS and is within the supported runtime range of the project's Spring Boot 4.1 line.
- Updated the Maven compiler/enforcer, Docker runtime image, GitHub Actions JDK, and current project documentation to Java 25 LTS. Historical Java 21 verification records remain unchanged.
- Temurin JDK 25.0.2 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 165 tests, 0 failures, 0 errors, and 22 PostgreSQL/Testcontainers tests skipped because Docker is unavailable. Packaging and Spotless passed.
- Maven Wrapper selects JDK 25.0.2 from `JAVA_HOME`; the standalone `java` command still resolves JDK 21 because of PATH ordering, so direct Java invocations require JDK 25 to take precedence.
- Maven emitted non-blocking HTTP 401 metadata warnings from configured Flyway/Red Gate feeds. Mockito and Spotless also emitted Java instrumentation/deprecation warnings; they did not fail verification.
- Container image build and Docker-backed integration tests were not verified locally because no Docker environment is available.

## V0.4.1 documentation maintenance — 2026-12-18

- Confirmed the official `C:\Github\sentinel-soc` checkout on `main`, aligned with `origin/main`, before the maintenance work.
- Aligned Maven, runtime build metadata, OpenAPI metadata/example, and test expectations with `0.4.1`. No backend authorization, database, application, security, or CI behavior was changed.
- Updated synchronized English/Spanish README status, the standalone Spanish README, CHANGELOG, implementation roadmap, and this verification record. The roadmap now identifies V0.4.0 as delivered authorization verification and V0.4.1 as documentation maintenance; detection remains proposed from V0.5.0 onward.
- Temurin JDK 21.0.11 `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed: 165 tests, 0 failures, 0 errors, 22 Docker-dependent PostgreSQL/Testcontainers tests skipped locally because Docker is unavailable. Packaging produced `sentinel-soc-0.4.1.jar`; Spotless passed.
- Docker Compose validation passed with temporary validation-only credentials. `git diff --check` passed.
- Hosted [GitHub Actions run 50425830163](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/50425830163) passed Maven verification, Compose validation, PostgreSQL/application startup, and test report upload.
- Final evidence commit hosted [GitHub Actions run 50426010030](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/50426010030) passed Maven verification, Compose validation, PostgreSQL/application startup, and test report upload.

## V0.4.0 authorization matrix verification — 2026-12-17

- Starting checkout was official `C:\\Github\\sentinel-soc`, `main`, clean and aligned with `origin/main` at `602ae09d94e2b3a9cd08ef92992d52d29f1427f0`.
- The 403 discrepancy was in the test fixture/context, not production permission mapping: the role-mapper contract turns trusted `ROLE_SENTINEL_SOC_*` authorities into `asset:read`/`asset:manage`, and the standalone security MVC slice does not mount `AssetController`. Read routes reached in that slice return 404 after passing authorization; no production security rule needed adjustment. End-to-end assertions were added to the existing PostgreSQL integration context, supplying permissions through the existing `SentinelRoleMapper`.
- Added matrix coverage for ADMIN, ANALYST, and AUDITOR against existing inventory, asset detail, audit history, audit event detail, create, update, and deactivate operations. Read-only roles can read and receive safe 403 Problem Details for management routes. Unknown authenticated routes remain denied; exception/trace and route internals are not exposed. No role, provider, source, or processing policy was changed; Q-001, Q-004, Q-018, and ADR-0004 remain untouched.
- Local Java 21 `mvnw.cmd clean verify` passed: 165 tests, 0 failures, 0 errors, 21 Docker-dependent PostgreSQL tests skipped locally because Docker is unavailable; Spotless and packaging passed. Hosted [GitHub Actions run 50170975359](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/50170975359) passed all 165 tests without skips, Compose validation, and PostgreSQL/application startup.
- `git diff --check` passed. README English/Spanish sections are synchronized. Final documentation commit CI, annotated tag, and release are pending.

## V0.3.1 GitHub Actions maintenance — 2026-12-16

- Confirmed the official `main` checkout at `17a6aead5cecda471f57c7dc76ef75d7e26abd9e` with a clean worktree and `origin` set to `https://github.com/OAlexProgramerO/sentinel-soc.git` before the CI maintenance changes.
- Updated the only workflow's JavaScript actions to maintained Node.js 24 lines: `actions/checkout@v6`, `actions/setup-java@v6`, and `actions/upload-artifact@v7`. Verified no other workflow referenced affected actions. CI behavior remains Maven verification, test report upload, Compose validation, and PostgreSQL/application startup.
- Local Java 21 `mvnw.cmd clean verify` passed on `0.3.1`: 160 tests, 0 failures, 0 errors, 21 Docker-dependent PostgreSQL tests skipped locally; Spotless and packaging passed.
- Hosted [GitHub Actions run 49929450361](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49929450361) passed on CI commit `9279d1db7fd63b74a1427498d21ce64294ab1992`: all 160 tests passed without skips, Compose validation and PostgreSQL/application startup passed. Log review found no Node.js 20 or affected-action deprecation warnings.
- Final-version local Java 21 `mvnw.cmd clean verify` passed: 160 tests, 0 failures, 0 errors, 21 Docker-dependent tests skipped locally. The first hosted run found a stale expected application version in a PostgreSQL-backed test; the assertion was aligned to `0.3.1`. A subsequent Maven Central HTTP 429 caused one retried run to fail before tests, and the later final-head [GitHub Actions run 49930862037](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49930862037) passed all 160 tests without skips, Compose validation, and PostgreSQL/application startup. The final run log had no Node.js 20 or affected-action deprecation warnings.
- OpenAPI version and example, Maven version, test assertion, changelog, and synchronized README sections reflect `0.3.1`. Workflow changes and release metadata were separately verified with `git diff --check`; README Spanish sections were compared for synchronization.
- The annotated `v0.3.1` tag and GitHub Release are published after the successful final-head CI run.

## V0.2.5 asset audit event details — 2026-12-13

- Starting repository was `C:\Github\sentinel-soc`, branch `main`, clean at `62891e73c6461d8ec51552525cbfedc3709d3f15`, with `origin` at `https://github.com/OAlexProgramerO/sentinel-soc.git`; local `main` matched `origin/main`.
- The implementation reuses `AssetAuditEntry` and `AuditEntryRepository.findById`, with no schema change. The response exposes event ID, asset ID, action, and occurrence time and excludes actor identity and outcome; the existing `/api/v1/assets/**` asset-read rule protects the route.
- Required Temurin JDK 21.0.11.10 `mvnw.cmd clean verify` passed on version `0.2.5`: 150 tests, 0 failures, 0 errors, 19 Docker-dependent integration tests skipped locally. The artifact was packaged as `sentinel-soc-0.2.5.jar`; Spotless passed.
- MVC tests cover successful lookup, missing-event 404, anonymous 401, and unprivileged 403. The PostgreSQL-backed integration test verifies persisted lookup and missing event behavior; it is among the Docker-dependent tests run in hosted CI.
- Hosted [GitHub Actions run 49170885718](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49170885718) passed on versioned commit `877999854874eb08a302e3a60d35580d89798d8c`: all 150 tests passed with no failures, errors, or skips, including all 19 PostgreSQL/Testcontainers integration tests. Docker Compose validation and PostgreSQL/application startup passed.
- PyYAML parsed OpenAPI 3.1 and verified the version, path, operation, and response schema. Redocly validated the contract with 24 recommended-rule warnings and no errors. The bilingual README structure and local endpoint-document reference passed checks; `git diff --check` passed.
- The final documentation commit, annotated tag, and GitHub Release are pending.

## V0.2.4 asset audit history filters — 2026-12-12

- Starting repository was `C:\Github\sentinel-soc`, branch `main`, clean at `0acf98b392ee129ea32eabe0e0c060031ec9a14f`, with `origin` at `https://github.com/OAlexProgramerO/sentinel-soc.git`; `main` matched `origin/main`. Previous tagged release is `v0.2.2`.
- The existing history endpoint, filter/service/repository code, and audit-history unit, MVC, and PostgreSQL integration tests were inspected. The change reuses the existing action enum, audit table, UTC timestamp, bounded pagination, repeatable-read transaction, and deterministic order; no schema or infrastructure changes were made.
- Local Temurin JDK 21.0.11.10 `mvnw.cmd clean verify` passed on the final-version working tree: 142 tests, 0 failures, 0 errors, and 17 Docker-dependent PostgreSQL/Testcontainers tests skipped locally. The JAR was packaged as `sentinel-soc-0.2.4.jar`; Spotless passed after applying the formatter to two version assertion lines.
- Hosted [GitHub Actions run 48986048095](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48986048095) passed on final-version commit `ab71ae304e2b19ed2212e8bab25540a47adf4291`: all 142 tests passed with no failures, errors, or skips, including all 17 PostgreSQL/Testcontainers tests. Compose validation and PostgreSQL/application startup passed. Spotless and packaging passed.
- PyYAML parsed OpenAPI 3.1; Redocly validation passed with 22 recommended-rule warnings and no errors. README English-before-Spanish structure and local links were checked; `git diff --check` passed.
- Final documentation commit CI, annotated tag, and GitHub Release are pending.

## V0.2.3 baseline — 2026-12-11

- Verified `C:\Github\sentinel-soc`, branch `main`, clean at `1b85900b679330c42a1ea2d3f26ed48944d4000f`, and `origin` at `https://github.com/OAlexProgramerO/sentinel-soc.git`; local `main` matched `origin/main` and tag `v0.2.2`.
- Read the repository instructions, README and Spanish section, master prompt, relevant asset/security/API documents, backlog, roadmap, verification record, asset controller/service/repositories, security matcher, V2 audit migration, and existing service/MVC/PostgreSQL tests.
- Baseline `mvnw.cmd clean verify` passed with Temurin JDK 21.0.11.10: 105 tests, 0 failures, 0 errors, and 12 PostgreSQL/Testcontainers tests skipped because local Docker is unavailable. Spotless and packaging passed. Ambient `JAVA_HOME` initially selected JDK 25 and was rejected by the Java 21 Enforcer; setting `JAVA_HOME` to the installed JDK 21 made the required verification pass.
- The existing audit table stores action, target, opaque actor, outcome, and UTC timestamp; its foreign key retains referenced assets and its `(target_id, occurred_at DESC)` index supports the bounded chronological query by backward scan. The runtime role already has SELECT but cannot update/delete/truncate audit rows. No schema change or index addition is required.

## V0.2.2 baseline — 2026-12-10

- Verified `C:\Github\sentinel-soc`, branch `main`, clean worktree, `origin` at `https://github.com/OAlexProgramerO/sentinel-soc.git`, and `origin/main` at V0.2.1 commit `5b7c3351ec0ebe693233f3051de89dbfbb940496` before changes.
- Inspected the README, changelog, backlog, roadmap, verification record, asset hardening contract, ADR-0003 and ADR-0006, OpenAPI asset paths, controllers, DTOs, service, repository, domain enums, V1–V3 migrations, tests, CI workflow, and master prompt.
- Baseline `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed on Temurin JDK 21.0.11.10: 69 tests, 0 failures, 0 errors, 11 Docker-dependent PostgreSQL tests skipped because Docker is unavailable locally. Packaging and Spotless passed. Maven emitted non-blocking HTTP 401 metadata warnings for configured Flyway and Red Gate feeds.
- The existing inventory supports only bounded `page`/`size`, deterministic `created_at DESC, id ASC` ordering, and `hasNext`; there are no type, status, name-search, or total-count query parameters. Existing persisted `asset_type`, `status`, and `name` fields support the scoped V0.2.2 filters without a schema migration.

## V0.2.2 asset inventory query and filtering — 2026-12-10

- Implemented exact optional `assetType` and lifecycle `status` filters, bounded case-insensitive literal name substring search (128 Unicode code points), and an exact filtered `totalElements` response field. Filters are combined before pagination; the existing bounded page size and deterministic ordering are preserved. The count and page queries share a repeatable-read snapshot. No migration or new index was justified by the existing schema and available workload evidence.
- Local V0.2.2 snapshot verification on Temurin JDK 21.0.11.10: `mvnw.cmd --batch-mode --no-transfer-progress spotless:apply clean verify` passed with 105 tests, 0 failures, 0 errors, and 12 PostgreSQL/Testcontainers tests skipped because Docker is unavailable locally. Spotless and packaging passed; the artifact was `sentinel-soc-0.2.2-SNAPSHOT.jar`.
- Snapshot commit `a2f186abbc3762916c9cab9f6bd9358b456208c5` passed [GitHub Actions run 48652159291](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48652159291). Hosted Maven verification ran all 105 tests with 0 failures, errors, or skips, including all 12 PostgreSQL/Testcontainers integration tests. Docker Compose validation and application/PostgreSQL startup passed; readiness/API checks ran and test reports were uploaded.
- The final-version working tree was verified with Temurin JDK 21.0.11.10 using `mvnw.cmd --batch-mode --no-transfer-progress spotless:apply clean verify`: 105 tests, 0 failures, 0 errors, and 12 local Docker-dependent skips; Spotless and packaging passed and produced `sentinel-soc-0.2.2.jar`. An initial invocation selected the host's JDK 25 `JAVA_HOME` and was rejected by the Java 21 Enforcer rule; selecting the installed JDK 21 explicitly resolved the toolchain mismatch.
- Release-version commit `a67122a93105f16787ab374ace34802fa6d1830b` passed [GitHub Actions run 48652962606](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48652962606). Hosted Maven verification ran 105 tests with 0 failures, errors, or skips, including all 12 PostgreSQL/Testcontainers integration tests, verified by the uploaded Surefire reports. Docker Compose validation and application/PostgreSQL startup passed; readiness/API checks ran and test reports were uploaded.
- PyYAML parsed the OpenAPI 3.1 specification and CI workflow. Redocly validated the OpenAPI contract with 22 recommended-rule warnings and no errors. Sixteen Markdown relative links resolved; the README contains its complete English section followed by one synchronized `## Español` section. The English-language technical documentation scan found only policy references to the Spanish README section name, not Spanish prose.
- A high-confidence secret-pattern review found no private key, cloud access key, or literal credential. Matches were limited to environment-variable references in the Maven wrapper and PostgreSQL role initialization script. This is a pattern review, not a full secret-scanner result. `git diff --check` passed. GitHub Actions reported non-blocking action deprecation notices.
- The annotated [`v0.2.2` tag](https://github.com/OAlexProgramerO/sentinel-soc/tree/v0.2.2) points to `1b85900b679330c42a1ea2d3f26ed48944d4000f`; the [GitHub Release](https://github.com/OAlexProgramerO/sentinel-soc/releases/tag/v0.2.2) was published on 2026-12-10.

## V0.2.1 asset registry hardening — 2026-12-09

- Release candidate commit `25810197d311a10455e320c7d0c1ccfb26ef11d4` on `main` uses project version `0.2.1`. `origin` is `https://github.com/OAlexProgramerO/sentinel-soc.git`.
- `mvnw.cmd --batch-mode --no-transfer-progress spotless:apply clean verify` passed locally on Temurin JDK 21.0.11.10. Maven compiled and packaged `sentinel-soc-0.2.1.jar`; 69 tests passed with 0 failures and 0 errors. Eleven Docker-dependent PostgreSQL tests were skipped locally because the Docker daemon is unavailable. Spotless passed.
- GitHub Actions run [48421720617](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48421720617) passed on the release candidate. It ran all 69 tests with 0 skips; `FoundationPostgresIntegrationTest` ran 11 tests with 0 failures, errors, or skips. The workflow also validated Compose configuration, started PostgreSQL and the application, passed the readiness and `/api/v1/info` smoke checks, stopped the stack, and uploaded reports.
- CI found that the Dockerfile still referenced the previous `0.2.0-SNAPSHOT` artifact filename. Commit `7d79bab` changed the copy to the versioned application JAR pattern; hosted run [48421304911](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48421304911) passed after rerun. That run's first attempt ended before compilation because Maven Central returned HTTP 429 while downloading Maven; the rerun completed successfully. The exact `0.2.1` artifact was then verified by run `48421720617`.
- The initial PostgreSQL HTTP lifecycle run [48418892388](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48418892388) found that its test principal had only `asset:manage` and therefore correctly received 403 on the list route. Commit `cfbe92f` mapped the administrator role through `SentinelRoleMapper`; run [48419242645](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48419242645) passed. Subsequent tests also verify unmapped principals fail closed and the runtime database role cannot mutate audit history.
- PyYAML parsed the OpenAPI 3.1 document and GitHub Actions workflow. Redocly accepted the OpenAPI contract with 22 recommended-rule warnings and no validation errors. All local Markdown links in the 28 checked files resolve. The README has one `## Español` section following its complete English section; the matching project status and technical meaning are synchronized. A targeted Spanish-language scan found no Spanish technical-documentation matches outside the README.
- A high-confidence secret-pattern review found no private key, cloud access key, or literal production credential. Matches were limited to parameterized password variables in `docker/postgres/init-roles.sh`; `.env.example` contains blank password values. This is a pattern review, not a full secret-scanner result. `git diff --check` passed.
- No identity provider or sign-in flow is configured; Q-004 remains owner-pending. Proposed role approval Q-016 and source registration Q-018 remain unresolved/deferred. No production authentication, OWASP ASVS compliance, penetration test, or full security scan is claimed. GitHub Actions also reports non-blocking deprecation notices for Node.js 20-based actions and `setup-java@v4`.

## V0.2.0 identity and assets implementation — 2026-12-08

- Implemented provider-independent actor/role primitives and the bounded synthetic asset registry. Identity provider integration and role approval remain pending (Q-004 and Q-016); source registry remains deferred (Q-018).
- `mvnw.cmd --batch-mode --no-transfer-progress spotless:apply clean verify` passed on Temurin JDK 21.0.11.10: 47 tests, 0 failures, 0 errors, 8 PostgreSQL integration tests skipped because Docker is unavailable locally. Packaging and Spotless passed.
- GitHub Actions run [48179428305](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48179428305) passed on `533b4666649e539de063b97c154801796758ec9e`: Java 21 Maven verification, all 47 tests including PostgreSQL/Testcontainers with no skips, Compose configuration, application/PostgreSQL startup, readiness and API smoke checks, teardown, and report upload.
- The first hosted run [48179146976](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/48179146976) exposed an integration test that counted actors created by other methods sharing the same PostgreSQL container. Commit `533b466` scoped the count to this test's two issuer-qualified subjects; the complete hosted workflow then passed.
- OpenAPI 3.1 YAML parsed with PyYAML, all local component references resolved, the CI workflow YAML parsed, repository Markdown relative references resolved, and `git diff --check` passed. README contains one `## Español` section after its English section; technical implementation and docs use English.
- Secret-pattern review found only known validation-only CI values, environment-variable references, and non-production test database credentials. No private key or committed production credential was found. This is a pattern review, not a complete secret-scanner result.
- Local Docker was unavailable. PostgreSQL lifecycle, audit rollback, and runtime audit-mutation denial were validated by hosted CI, not locally. No identity provider, sign-in/token validation, production deployment, penetration test, or full security scan is claimed.

## V0.2.0 baseline review — 2026-12-08

- Verified the repository root `C:\Github\sentinel-soc`, `main` at `ab23278a00ca97e28c8c4e60e8919a2ae6963359`, and `origin` at `https://github.com/OAlexProgramerO/sentinel-soc.git`. The local `main` was fast-forwarded from origin; the worktree was clean before this review.
- GitHub Actions run [47934671378](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/47934671378) passed on the V0.1.0 merge commit, including Maven verification, PostgreSQL/Testcontainers, Compose startup, readiness/API smoke checks, teardown, and test-report publication.
- Local baseline `mvnw.cmd --batch-mode --no-transfer-progress clean verify` passed on Temurin JDK 21.0.11: 17 tests, 0 failures, 0 errors, and 3 PostgreSQL tests skipped because the local Docker daemon is unavailable. Packaging and Spotless passed.
- Identity provider decision Q-004 remains owner-pending. OIDC integration is not part of this implementation unless the owner first selects the provider/configuration.

## Foundation recovery validation — 2026-12-07

- Repository: `C:\Github\sentinel-soc`, branch `recovery/v0.1.0-foundation-clean`, official `origin` URL verified. The recovery branch is published; pull request #2 is open against `main`.
- At the start of this validation, the recovery branch had been deleted remotely and PR #2 was closed without merging. The branch was restored from the verified local head and PR #2 reopened; no published commit was rewritten.
- `mvnw.cmd --batch-mode --no-transfer-progress clean verify` on Temurin JDK 21.0.11 passed. Maven reported 17 tests, 0 failures, 0 errors, and 3 skipped; the skipped tests require a local Docker daemon. The application JAR was packaged and Spotless passed.
- GitHub Actions run [47931173582](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/47931173582) passed on recovery head `8a3b53ac15bc13e597f01d31b85269525180532a`; the CI log shows the PostgreSQL/Testcontainers integration test class passed with 3 tests and no skips.
- GitHub Actions run [47933781330](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/47933781330) passed on head `f8c71784495c184e3768d8a52fcb55b98e4a564e`: Java 21 Maven verification, all 17 tests, PostgreSQL/Testcontainers, Compose validation, PostgreSQL/application container startup, readiness and `/api/v1/info` smoke checks, teardown, and Maven report upload.
- Docker Compose model validation also passed locally with validation-only credentials using `docker compose --env-file <temporary-validation-file> -f compose.yaml config --quiet`. The local Docker daemon was unavailable, so no local container startup was performed.
- Redocly CLI validated `docs/api/openapi.yaml` as a valid OpenAPI description with 16 non-blocking recommended-rule warnings. Warnings include intentionally unspecified license metadata and local-development server URL, plus documentation/style recommendations.
- A high-confidence pattern scan found no private keys, AWS access keys, or committed credential values. Its only password-pattern match was Maven Wrapper code that passes optional environment variables to `wget`; no credential values were present.
- `git diff --check` passed before the documentation updates. CI executed Maven `verify`, including compilation, tests, packaging, and Spotless.
- Local Docker API was unavailable. Container startup and PostgreSQL-backed readiness were verified in GitHub Actions, not locally. A full penetration/dependency security scan has not been run, and V0.1.0 has not been formally released.
- The failed earlier Windows build used JDK 25 and was correctly rejected by the Maven Enforcer rule; rerunning with installed JDK 21 passed.

Date: 2026-12-05

## Repository and documentation

- Verified the Git root, `main` branch, and `origin` URL against the official repository. The checkout had no commits before release preparation and contained the Phase 0 package as untracked files.
- Confirmed the root README has an English section followed by one `## Español` section, with matching project status and structure. Corrected a duplicated malformed tree entry in both sections.
- Confirmed all mandatory Phase 0 documents exist, including five ADRs, security documents, backlog, roadmap, OpenAPI contract, and CI workflow.
- Automated local Markdown link checks passed for the README, changelog, instructions, and documentation.
- A high-confidence Spanish-language scan found no Spanish matches in technical artifacts outside the intentional Spanish README section.
- A lightweight secret-pattern scan found no private keys, likely credential assignments, or AWS access-key patterns. This is a pattern scan, not a full secret-scanner guarantee.

## Contract and CI

- OpenAPI YAML parsed with PyYAML 6.0.3. All six paths were present and all local component `$ref` pointers resolved. A full OpenAPI schema validator was unavailable.
- GitHub Actions YAML parsed with PyYAML 6.0.3. The workflow has `contents: read`, reports the Phase 0 state without a build descriptor, and gates Java/Maven steps on the future application files. `actionlint` was unavailable.
- `git diff --check` passed for the reviewed release changes.

## Not run

- No `pom.xml`, Maven wrapper, application source, or installed Maven/Gradle command is present. Application compilation and runtime tests were not performed.
- No diagram renderer, penetration test, dependency scan, or full security scan was run. No application-build or security assurance is claimed.
- Spring Boot compatibility and OWASP ASVS 5.0.0 references are recorded in `docs/technology-baseline.md` and `docs/security/verification-checklist.md`; proposed versions and choices remain subject to owner decisions and implementation compatibility checks.

## V0.3.0 asset registry validation and lifecycle query — 2026-12-15

- Starting point was clean `main` at `33faa2c`; `origin` is the official `https://github.com/OAlexProgramerO/sentinel-soc.git`. The existing inventory `status` filter already supported exact `ACTIVE` and `INACTIVE` values, and lifecycle/state/query tests were already present. No duplicate filter implementation was added.
- Implemented a small asset-module improvement: name and description lengths now count Unicode code points rather than Java UTF-16 code units, aligning API validation with PostgreSQL `VARCHAR` and OpenAPI `maxLength`. Added unit, MVC, and PostgreSQL integration boundary coverage, plus an integration assertion that deactivation moves an asset from the ACTIVE query to the INACTIVE query.
- Java 21 `mvnw.cmd clean verify` passed on version `0.3.0`: 160 tests, 0 failures, 0 errors; 21 Docker-dependent PostgreSQL tests skipped locally because Docker is unavailable. Spotless and packaging passed. Hosted [GitHub Actions run 49664263581](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49664263581) passed all 160 tests with no skips, including PostgreSQL integration tests; Compose validation and application/PostgreSQL startup passed.
- Hosted [GitHub Actions run 49664654896](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/49664654896) passed on release documentation commit `2cdf43bb3191837740a726d986c4a78530ac95d8`: all 160 tests passed without skips, and Compose validation and application/PostgreSQL startup passed. The subsequent verification-record edit is documentation-only; its final-head CI run is checked before tagging.
- Q-018 remains owner-pending. No source registration, ingestion, credentials, ingestion identity, detection, or alert functionality was implemented.

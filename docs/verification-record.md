# Verification record

## Foundation recovery validation — 2026-12-07

- Repository: `C:\Github\sentinel-soc`, branch `recovery/v0.1.0-foundation-clean`, official `origin` URL verified. The recovery branch is published; pull request #2 is open against `main`.
- At the start of this validation, the recovery branch had been deleted remotely and PR #2 was closed without merging. The branch was restored from the verified local head and PR #2 reopened; no published commit was rewritten.
- `mvnw.cmd --batch-mode --no-transfer-progress clean verify` on Temurin JDK 21.0.11 passed. Maven reported 17 tests, 0 failures, 0 errors, and 3 skipped; the skipped tests require a local Docker daemon. The application JAR was packaged and Spotless passed.
- GitHub Actions run [47931173582](https://github.com/OAlexProgramerO/sentinel-soc/actions/runs/47931173582) passed on recovery head `8a3b53ac15bc13e597f01d31b85269525180532a`; the CI log shows the PostgreSQL/Testcontainers integration test class passed with 3 tests and no skips.
- Docker Compose model validation passed locally with validation-only credentials using `docker compose --env-file <temporary-validation-file> -f compose.yaml config --quiet`. This does not start containers. The recovery branch now includes CI Compose startup checks; their result is pending.
- `git diff --check` passed before the documentation updates. CI executed Maven `verify`, including compilation, tests, packaging, and Spotless.
- Local Docker API was unavailable. A local containerized application startup and local PostgreSQL/Flyway run were therefore not performed. No full OpenAPI schema validation, complete secret scan, or V0.1.0 release has been verified or published in this record.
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

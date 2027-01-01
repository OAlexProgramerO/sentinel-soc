# Technology baseline

**Verified:** 2027-01-01 against the checked-out build, resolved Maven dependencies, Docker Compose file, and CI workflow. This records actual configuration, not a claim that every runtime component is production-ready.

## Resolved project versions

| Area | Configured/resolved version | Evidence |
|---|---|---|
| Java build runtime | Eclipse Temurin **25.0.2** | `mvnw.cmd -version`; Maven enforcer requires Java `[25,26)`. |
| Java on shell `PATH` | Eclipse Temurin **21.0.11** | `java -version`. It is not the runtime selected by this checkout's Maven Wrapper; local verification must run with `JAVA_HOME` pointing at JDK 25. |
| Spring Boot | **4.1.2** | Parent version in `pom.xml`; Maven verification passed. |
| Maven Wrapper / Maven | **3.10.2** | `.mvn/wrapper/maven-wrapper.properties` and `mvnw.cmd -version`. |
| PostgreSQL | **17** (`postgres:17-alpine`) | `compose.yaml` and the Testcontainers integration image. |
| Flyway | **12.4.0** | Resolved `flyway-core` and `flyway-database-postgresql` dependency versions. |
| PostgreSQL JDBC driver | **42.7.14** | Resolved Maven dependency version. |
| Spring JDBC | **7.0.10** | Resolved Maven dependency version; persistence uses `JdbcTemplate`. |
| Springdoc OpenAPI | **3.2.0** | Explicit `springdoc.version` in `pom.xml`; the contract is OpenAPI 3.1. |
| ArchUnit | **1.4.1** | Explicit test dependency; dependency retrieval and architecture tests passed. |
| Spotless / Google Java Format | **3.12.0 / 2.0.0** | Explicit Maven plugin configuration. |

Spring-managed versions are resolved through the Spring Boot 4.1.2 dependency-management BOM. The active persistence implementation uses Spring JDBC, not JPA/Hibernate. The unused Spring Data JPA starter and its `spring.jpa` settings were removed; versioned Flyway migrations remain the only schema-management mechanism.

## Build and verification

Maven Wrapper remains the build tool. Maven is preferred over Gradle here because the repository is a small Spring Boot application and the standard Maven lifecycle is sufficient; introducing Gradle would not improve current maintainability. The wrapper pins Maven behavior and avoids relying on a global Maven installation.

The local command is `mvnw.cmd clean verify` on Windows and `./mvnw clean verify` on Unix-like systems. Use JDK 25 as `JAVA_HOME`; the Maven enforcer rejects other major versions. CI installs Temurin 25. In the verified workstation, the standalone `java` executable resolves to JDK 21 while Maven Wrapper selects Temurin 25.0.2 through `JAVA_HOME`; this environment difference is recorded rather than hidden.

Verification includes JUnit Jupiter, Spring Boot MVC/security test support, PostgreSQL/Testcontainers, OpenAPI contract tests, and ArchUnit architecture rules. Testcontainers requires a working Docker daemon. If Docker is unavailable, the PostgreSQL tests are skipped and are not considered passed.

## Compatibility, limitations, and source records

- The Spring Boot 4.1.2 build and the Java 25 compiler/runtime passed the repository's verification baseline. The project requires Java 25 even though the Maven Wrapper can be installed independently.
- PostgreSQL is pinned to major version 17 in both Compose and Testcontainers. Patch images follow the upstream `17-alpine` tag; a fully immutable image digest is not currently pinned.
- Flyway and the PostgreSQL driver resolve from the Boot BOM. Their actual resolved versions are recorded above; no manual version override is added.
- No OIDC provider, event source, broker, distributed cache, search engine, deployment platform, or external database is configured.
- The Maven run emitted authentication warnings while probing two configured private-feed metadata endpoints, but dependencies resolved and the baseline build completed successfully. These warnings did not establish whether those feeds are required in a clean, uncached environment.
- Spring Boot version/source: [Spring Boot 4.1.2 release](https://github.com/spring-projects/spring-boot/releases/tag/v4.1.2) and [4.1 system requirements](https://docs.spring.io/spring-boot/4.1/system-requirements.html).
- Java support policy: [Oracle Java SE roadmap](https://www.oracle.com/java/technologies/java-se-support-roadmap.html) and [Eclipse Temurin releases](https://adoptium.net/temurin/releases/).
- Database and migrations: [PostgreSQL 17 documentation](https://www.postgresql.org/docs/17/) and [Flyway documentation](https://documentation.red-gate.com/flyway).
- API contract: [OpenAPI Specification 3.1](https://spec.openapis.org/oas/v3.1.0).
- Architecture testing: [ArchUnit user guide](https://www.archunit.org/userguide/html/000_Index.html).
- OWASP ASVS **5.0.0** remains a verification reference, not a certification claim. See [OWASP ASVS](https://asvs.owasp.org/).

## Deferred choices

Identity-provider selection and deployment, event limits and retention, backup destination, immutable container digests, and runtime dependency scanning remain open. No repository license has been selected. Do not infer operational support or security assurance from the presence of a library.

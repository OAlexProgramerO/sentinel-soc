# Technology baseline

**Verification date:** 2026-12-05. This is a proposed baseline for implementation planning, not a claim that dependencies have already been installed or tested. The owner-mandated runtime baseline is Java 21.

## Proposed selections

| Area | Recommendation | Version/status | Reason and operational note |
|---|---|---|---|
| Runtime | Eclipse Temurin JDK | 21 LTS line; patch pinned by implementation CI and local toolchain | Java 21 is owner-mandated. The workspace has Temurin 21 installed, but the patch build is not established as the project-wide pin. |
| Framework | Spring Boot | **4.2.0** (released 2026-11-19) | Released 2026-11-19. Java 21 is within the documented Java 17–27 range; Spring Framework 7.1.0+ is required. Recheck support window and third-party compatibility before adoption. [System requirements](https://docs.spring.io/spring-boot/system-requirements.html) · [Release](https://github.com/spring-projects/spring-boot/releases/tag/v4.2.0) · [Supported versions](https://github.com/spring-projects/spring-boot/wiki#supported-versions) |
| Build | Maven Wrapper | Version pending wrapper generation | Maven has a lower contributor learning/setup burden and a conventional Spring Boot path; Gradle is also viable and officially supported. Use wrapper to pin build behavior and avoid machine-global Maven. Compare Maven 3.6.3+ / Gradle 8.14+ or 9.x for Boot 4.2.0. |
| Database | PostgreSQL | Exact major pending a supported-version review when implementation begins | Relational constraints and transactions fit the initial workflow. Keep JSONB limited to bounded source-specific attributes. Self-hosted local use avoids a paid service. |
| Persistence | Spring Data JPA/Hibernate | Exact managed versions come from the selected Boot BOM | Use repositories only where they simplify persistence; domain decisions remain outside persistence entities. Disable schema auto-update outside disposable tests. |
| Migrations | Flyway | Exact compatible version pending dependency resolution | Versioned forward migrations; production schema changes never rely on ORM auto-generation. Validate Boot 4 compatibility before pinning. |
| Authentication | Spring Security with OIDC provider integration | Provider/deployment choice owner-pending; exact library version managed by Boot BOM | Do not build passwords, tokens, or cryptography. Prefer an established OIDC identity provider; authorization remains server-side and deny-by-default. No provider is selected yet. |
| API | Spring MVC + OpenAPI 3.1 contract | OpenAPI document authored in repository; generator/validator exact version pending | API-first contract checked in CI. Keep DTOs separate from persistence models. |
| Validation/errors | Jakarta Bean Validation and RFC 9457 Problem Details | Version managed by Boot BOM | Consistent validation and safe client errors. |
| Observability | Spring Boot Actuator, Micrometer, structured logs | Exact versions managed by Boot BOM | Expose only safe liveness/readiness and bounded operational metrics. Do not log raw event payloads by default. |
| Tests | JUnit Jupiter, Spring Boot Test; Testcontainers only if local integration environment requires it | Exact versions managed by Boot BOM; container requirement deferred | Deterministic synthetic tests. Avoid making Docker mandatory until implementation needs PostgreSQL integration coverage. |
| Formatting/static checks | Maven formatter/checkstyle decision pending implementation prototype | Pin plugin versions before CI adoption | Keep automated style checks simple, documented, and reproducible. |
| Dependency/security checks | GitHub Actions dependency review/code scanning or equivalent | Workflow action references pinned to reviewed major or immutable SHA | Least privilege; no deployment workflow in Phase 0. |

## Build tool comparison

Maven offers a familiar lifecycle, concise Spring Boot examples, and straightforward wrapper use. Gradle offers expressive build logic and can be faster for larger builds, but its flexibility is not needed for a single small modular application. **Recommendation: Maven Wrapper**, subject to a minimal implementation prototype. Do not choose based on performance assumptions before measuring this repository.

## Compatibility and verification limits

- Spring Boot 4.2.0 was released 2026-11-19. Official system requirements list Java 17 through 27 and build support for Maven 3.6.3+ and Gradle 8.14+ / 9.x; Java 21 is compatible. The official project wiki identifies 4.0 and 4.1 as actively maintained, so support status for 4.2 should be rechecked before implementation.
- A framework release's system requirements do not prove every third-party library has compatible Boot 4 support. Resolve this through dependency management and a clean build before adopting integrations.
- PostgreSQL, Flyway, OIDC provider, OpenAPI tooling, and CI action versions are deliberately not pinned here without an implementation-level compatibility check. They remain pending, not implicitly approved.
- Verify licenses, support windows, release notes, and advisories at the time exact versions are pinned. Use official upstream project documentation as the source of truth.
- OWASP ASVS **5.0.0** is the current stable version shown by the official OWASP project page on 2026-12-05. It is a verification reference, not a certification claim. [OWASP ASVS](https://asvs.owasp.org/)

## License and operations

No repository license is selected; do not add one without owner direction. Keep local development self-contained and avoid paid services. Local database orchestration may use a documented container or native installation after the owner confirms contributor expectations. Production deployment is outside this phase.

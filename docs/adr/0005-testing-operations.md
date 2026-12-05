# ADR-0005: Maven Wrapper and deterministic verification

- **Status:** Proposed
- **Context:** Single Java application, contributors should not need a global Maven install.
- **Decision:** Use Maven Wrapper after validating the minimal Spring Boot build. CI runs wrapper build/tests, OpenAPI validation, and dependency/security checks with least privilege.
- **Alternatives:** Gradle Wrapper is fully viable and may suit complex build logic, which is not currently needed. Manual global tools are less reproducible.
- **Consequences:** Wrapper distribution/version must be pinned and checked in; exact formatter/static-analysis plugins require a compatible prototype. No application skeleton is added until architecture review and build choice are accepted.

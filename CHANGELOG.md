# Change log

All notable changes are documented here. The project follows Semantic Versioning principles; milestones before 1.0.0 are not stable production releases.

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

# 00 — Project Charter

## Project identity

| Field | Definition |
|---|---|
| Name | Sentinel SOC |
| Type | Defensive security operations backend/API platform |
| Owner-mandated stack | Java 25 LTS + Spring Boot |
| Initial status | `V0.0.0` — planning and architecture |
| Stable-release target | `V1.0.0` |
| Planned repository | `OAlexProgramerO/sentinel-soc` |
| Relative roadmap size | L — macro project |
| Working language | English; `README.md` is bilingual |

## Purpose

Build a demonstrable platform representing a focused Security Operations Center (SOC) workflow: ingest security events, validate and normalize them into a canonical model, apply defensive detections, generate alerts, and support investigation and incident tracking. Security-relevant actions must produce audit evidence.

The project is also a software-engineering portfolio piece. It should demonstrate sound architecture, secure design, data modeling, API design, testing, automation, and maintainable documentation. It must not claim enterprise capabilities that have not been implemented and evidenced.

## Problem statement

Security events from different sources often arrive in inconsistent formats. An analyst needs a coherent way to review signals, prioritize alerts, record investigation decisions, and track incidents. Sentinel SOC aims to demonstrate this workflow in a modular, extensible, and reproducible backend platform.

## Initial user roles

- **SOC Administrator:** manages users, roles, event sources, and operational configuration.
- **SOC Analyst:** reviews events and alerts, investigates evidence, and assigns or updates alerts and incidents according to granted permissions.
- **Observer/Auditor:** reads authorized operational data and audit evidence without changing SOC operations.

These roles are initial hypotheses. The Phase 0 analysis must define concrete permissions and use cases without assuming that these are the only roles the product may ever need.

## Success criteria

`V1.0.0` should demonstrate a reproducible end-to-end workflow using synthetic data, from event ingestion to alert and incident handling. In addition:

- Architecture and material design decisions are documented.
- The API has a documented and tested contract.
- Access control is enforced server-side, not merely by a future user interface.
- Sensitive actions are auditable.
- Testing, database migration, configuration, and reproducible deployment strategies exist.
- A developer can run the system locally by following the README.

## Constraints and assumptions

- Java 25 LTS is the owner-approved runtime baseline.
- Spring Boot is the required backend framework.
- The Angular console will be a separate project named `sentinel-console`.
- Real organizational, customer, user, or infrastructure data is out of scope for the public demo.
- The first stable release should not require paid cloud services to run locally.
- Ingestion volume, retention periods, event sources, availability targets, and regulatory requirements are not yet defined; treat them as open decisions.
- All project-authored technical content must be in English, except that `README.md` intentionally contains complete English and Spanish sections.

## Phase 0 definition of done

- The proposed `V1.0.0` scope is prioritized and has explicit exclusions.
- Functional and non-functional requirements are testable.
- An architecture has been selected, with rejected alternatives explained in ADRs.
- C4 context/container/component views and a conceptual data model exist.
- A practical threat model and prioritized security controls exist.
- An initial OpenAPI contract exists; proposed operations are clearly labeled as proposals.
- Testing, CI, configuration, and local development strategies are documented.
- A sequenced backlog covers `V0.1.0` through `V1.0.0`.
- A minimal technical skeleton compiles and has a smoke test, if such a skeleton is justified by the architecture work.
- Open questions are recorded with impact, recommendation, and owner decision status.

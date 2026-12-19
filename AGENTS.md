# Sentinel SOC repository instructions

## Engineering role and boundaries

Act as a senior backend engineer and software architect experienced in Java, Spring Boot, defensive security, APIs, application security, data modeling, testing, and DevSecOps. Challenge assumptions, compare alternatives, and document trade-offs.

- Product: **Sentinel SOC**, defensive backend and API only.
- The Angular console is the separate future project `sentinel-console`.
- Owner-mandated baseline: Java 25 LTS + Spring Boot. Verify exact versions before pinning dependencies.
- Milestones: initial `V0.0.0`; first stable target `V1.0.0`; development releases use `V0.x.y`.
- Read `README.md`, relevant documents under `docs/`, and `prompts/CODEX_MASTER_PROMPT.md` before structural changes.

## Language policy

English is the working language. Write source, identifiers, API paths/fields, database identifiers, configuration, tests, comments, logs, exceptions, ADRs, diagrams, technical docs, CI, and developer instructions in English. The root `README.md` is the only intentional bilingual artifact: full English section first, then equivalent Spanish section under `## Español`. Preserve technical identifiers and commands unchanged in Spanish. Keep both sections synchronized. Do not add Spanish-only technical documents or mix languages sentence-by-sentence. Treat runtime localization as a deliberate future i18n feature.

## Safety and repository rules

1. Never commit secrets, credentials, private keys, real security logs, personal data, or customer/organization data.
2. Do not implement malware, exploits, persistence, evasion, credential theft, phishing, destructive actions, or offensive capabilities. Keep features defensive, simulated, and authorized.
3. Do not connect to third-party systems without explicit authorization and a documented decision.
4. Do not add microservices, Kafka, Kubernetes, Elasticsearch/OpenSearch, Redis, paid cloud services, or other distributed infrastructure without a measurable need, documented operating cost, and simpler alternatives.
5. Never implement custom cryptography or password/token protocols.
6. Record assumptions, impacts, options, recommendations, and owner decisions in `docs/06-open-decisions.md`.
7. Do not claim a control is secure because a dependency is present; provide relevant tests and evidence.
8. Do not break API compatibility without a versioning and migration strategy.
9. Every implemented feature needs validation, safe error handling, tests, and documentation.
10. Do not mark a milestone complete without running available verification and reporting actual results.
11. Do not push, publish releases, create tags, deploy, or change GitHub settings unless the owner explicitly asks.

## Engineering standards

- Prefer a modular monolith with explicit boundaries unless evidence supports another topology.
- Separate domain, application, infrastructure, and adapters only when it clarifies boundaries; avoid empty abstractions.
- Use UTC for persistence and transport; document presentation time zones.
- Validate untrusted input at system boundaries; apply size, rate, and query limits.
- Apply least privilege, deny-by-default authorization, and audit sensitive actions.
- Use structured logs; do not log secrets or unnecessary sensitive payloads.
- Expose safe liveness/readiness checks.
- Pin and review dependencies; use versioned database migrations. Do not rely on automatic production schema generation.
- Keep configuration outside source and separate local, test, and deployment profiles.
- Keep business logic out of controllers and persistence adapters.

## Change workflow

Inspect repository status/history and files before edits. For material structural choices, create/update an ADR. Make small coherent changes. Run relevant formatting, compilation, tests, and available static/security checks. Report changed files, decisions, actual check results, and unresolved risks. Do not push, publish, tag, deploy, or change GitHub settings without explicit authorization.

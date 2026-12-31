# 03 — Quality and Security Requirements

## Quality objectives

| Attribute | Proposed measurable evidence |
|---|---|
| Security | Negative authorization tests for every role boundary; request/query bounds; redaction tests; dependency review |
| Reliability | Deterministic processing; duplicate/retry tests; transaction consistency; safe restart behavior |
| Maintainability | Explicit module ownership, no dependency cycles, English technical artifacts, automated formatting/static checks |
| Testability | Unit, persistence/API integration, authorization, architecture and synthetic end-to-end tests |
| Operability | Clean local startup, safe health, structured logs, migrations, backup/restore guidance |
| Performance | Agree workload first; record bounded ingestion/search benchmark before release; no invented throughput claim |
| Portability | Java 25 LTS; document and verify local commands for Windows and Linux |

## Security requirements

Use least privilege, deny-by-default, boundary validation, data minimization, safe error mapping, audited sensitive actions, maintained dependencies, and explicit residual-risk reporting. TLS is required outside local development. Keep credentials out of source and logs; separate database runtime and migration privileges. Limit request bodies, batches, fields, parsing complexity, and query cost. Use parameterized queries and allow-listed sort/filter fields.

### API error responses

Controller and security-filter errors use `application/problem+json` with stable status, title, detail, error code, and request correlation ID fields. Validation errors may include field names and fixed validation messages, but do not include submitted values. Unexpected controller exceptions return a generic internal-error detail; the application log records the correlation ID and exception class without the exception message or stack trace. MVC-generated Problem Details may include the request path in the optional `instance` member; query strings and request bodies are not included. Do not put credentials or other secrets in URLs.

MVC tests verify response structure and media type for representative validation, authentication, authorization, and unexpected-error cases, plus correlation-header propagation, deterministic unexpected-error responses, and non-disclosure of synthetic diagnostic and submitted-input markers. These tests are evidence for the covered cases, not a security certification.

### Request correlation

The API accepts `X-Request-Id` only when it is a UUID matching the request-ID filter's existing format and policy; accepted values are normalized to lowercase. Missing or malformed values, including values with control characters, are replaced with a generated UUID before being used as the response header, request attribute, Problem Details correlation field, or logging MDC value. The filter removes its MDC value after request processing. Tests cover generated and accepted IDs, rejected malformed values, response/error/log correlation, and concurrent requests with distinct IDs.

### HTTP response security

The API response security headers are enforced by the Spring Security filter chain and covered by MVC response tests:

- Content Security Policy: `default-src 'none'; frame-ancestors 'none'; base-uri 'none'`. The backend serves API/documentation responses rather than an application UI; the policy remains a restrictive defense-in-depth response header, not a frontend policy.
- Frame protection: `X-Frame-Options: DENY`, with CSP `frame-ancestors 'none'`.
- MIME sniffing: `X-Content-Type-Options: nosniff`.
- Referrer handling: `Referrer-Policy: no-referrer`.
- HSTS: Spring Security's default `max-age=31536000 ; includeSubDomains` is emitted only when the servlet request is secure; plain HTTP responses do not receive it. A TLS-terminating deployment where the application does not observe HTTPS must set HSTS at its trusted TLS edge. This repository does not configure a deployment edge or forwarded-protocol trust.

CORS is restricted to `/api/v1/**`, does not allow credentials, and uses only explicitly configured origins; the default allowlist is empty. Allowed methods and headers are bounded in `SecurityConfiguration`. MVC tests verify an origin outside that allowlist is rejected for both a normal request and a preflight request. No origin is added by this verification.

Threats and planned evidence are in `docs/security/threat-model.md`; prioritized controls reference OWASP ASVS 5.0.0 in `docs/security/verification-checklist.md`. This is not a claim of full standard coverage or certification.

## Test strategy

- Unit: normalization, rule evaluation, and state transitions.
- Persistence integration: migrations, constraints, idempotency, repository behavior.
- API/contract: validation, errors, pagination, status codes, and OpenAPI alignment.
- Authorization: positive, negative, revocation, and object-level checks.
- Architecture: allowed dependency directions and cycle prevention.
- End-to-end: synthetic event through explainable alert and optional incident/audit.
- Performance: benchmark agreed payload, batch, and search sizes.
- Security/static/dependency: reviewed workflow, source/dependency checks, safe configuration tests.

Tests are deterministic, use synthetic fixtures, and must not contact unauthorized external services.

## Operations

Use separate local/test/deployment profiles and external configuration. Logs are structured and redact sensitive fields; do not log raw event bodies. Liveness reports process state only; readiness gives a safe status. Metrics use bounded labels and avoid source/user identifiers. Define migrations, retention, deletion, backup/restore, and graceful shutdown before stable release. Run instructions and deployment target remain pending until the implementation and owner decisions settle.

# 05 — Versioning and Roadmap

Use displayed milestones `V0.0.0`, `V0.1.0`, etc.; Git tag convention is `vX.Y.Z` only after owner authorization.

- **MAJOR:** incompatible changes after stable 1.0.0.
- **MINOR:** backward-compatible capability or meaningful milestone.
- **PATCH:** compatible fix, documentation correction, or hardening.
- During 0.x, contracts may evolve but breaking changes still require documentation.

`V0.0.0` is planning. Proposed implementation milestones `V0.1.0` through `V1.0.0`, entry/exit evidence, and actionable tasks are in `docs/implementation-roadmap.md` and `docs/backlog.md`.

`V1.0.0` requires owner-approved Must criteria to pass, a reproducible synthetic end-to-end flow, authorization negative tests, auditable sensitive actions, explicit retention behavior, successful CI, and documentation matching implementation. Stability depends on evidence, not a date. No tag, release, push, or deployment is implied.

# 01 — Product Scope

## V1.0.0 vision

Sentinel SOC is a defensive backend API that demonstrates a bounded, reproducible workflow from authorized synthetic/approved event intake through explainable detection, alert triage, incident investigation, and audit review. It is a portfolio project, not a production-certified SOC platform.

## Proposed personas and permissions

| Capability | Administrator | Analyst | Observer/Auditor | Event source |
|---|---:|---:|---:|---:|
| Manage identity mappings, roles, sources and rules | Yes, audited | No | No | No |
| Submit events for its own source identity | No | No | No | Yes, scoped |
| Read authorized events/alerts/incidents | Yes | Yes | Read-only | No |
| Transition alerts, create incidents, add notes | Yes, audited | Yes, audited | No | No |
| Read audit records | Yes | No | Yes, read-only | No |
| Change audit history | No application role | No | No | No |

The final resource-level policy and identity-provider choice remain owner-pending. The API must enforce access; a future UI is not a security boundary.

## Prioritized V1.0.0 scope proposal

**Must:** maintained authentication; deny-by-default server authorization; bounded authorized ingestion; validation and versioned normalization; source-scoped idempotency; deterministic versioned rules and explainable evidence; alert creation and state transitions; audit of sensitive actions; safe health; externalized config; migrations; structured redacted logging; deterministic synthetic data; API contract and automated verification.

**Should:** minimal asset/source administration; bounded event/alert search; assignment and prioritization; basic incident lifecycle, timeline, notes and authorized audit query; local backup/restore exercise and basic metrics.

**Could:** additional synthetic source mappings and simple operational summaries after workload criteria are agreed.

**Won't for V1.0.0:** Angular console in this repository; endpoint agents or remote commands; automated response; malware/offensive functions; machine-learning detections; real third-party integrations; multi-tenancy; brokers/distributed services; cloud deployment; enterprise SIEM/EDR/XDR or certification claims.

Every proposed Must story has measurable acceptance criteria in `docs/backlog.md`. Final inclusion remains subject to owner review.

## Workflows

1. **Intake:** source identity → bounded request → schema validation → canonical normalization → durable event and dedupe key → safe result.
2. **Detection:** normalized event → immutable enabled rule revision → deterministic evaluation → evidence with rule/revision → alert and audit.
3. **Triage:** new alert → authorized transition → reason/assignment/priority → optional incident and notes → resolution/closure → auditable timeline.
4. **Administration:** authorized change → validate permission and input → commit change → append audit evidence.

Detailed sequence and state diagrams are in `docs/architecture/`.

## Domain terms

- **Source identity:** machine principal authorized to submit for one configured event source.
- **Normalized event:** bounded event represented using a versioned canonical schema.
- **Rule revision:** immutable, numbered definition used for evaluation.
- **Detection evidence:** bounded fields sufficient to explain a match.
- **Alert:** triage item created from a qualifying detection.
- **Incident:** investigation record linking alerts and notes/evidence references.
- **Audit record:** actor/action/resource/time/outcome record for a sensitive operation.

## Assumptions and open items

No source formats, volume/latency targets, payload limits, retention periods, provider, license, or deployment target are approved yet. Keep them in `docs/06-open-decisions.md`; do not invent external integrations or retain raw payload indefinitely.

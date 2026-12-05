# Alert and incident transition rules

These diagrams are proposed V1 behavior. Every accepted transition records actor, prior state, next state, time, reason where required, and resource identifier in an append-only audit/timeline record. Invalid transitions return conflict and do not partially update state.

- Alert close requires a non-empty reason. Reopen requires a reason and permission. Assignment/priority changes are audited.
- Incident resolution requires a reason and at least one linked alert or documented evidence reference. Closure requires an authorized review. Reopening requires a reason.
- The exact `CONTAINED` state and reviewer permission require owner confirmation; remove the state if the product does not need it.
- Test every allowed edge, every disallowed edge, missing reasons, unauthorized actors, and audit atomicity.

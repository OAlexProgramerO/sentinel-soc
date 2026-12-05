# Module dependency map

## Allowed dependencies

- REST adapters may call application operations in any domain module; modules do not call REST adapters.
- Ingestion may call normalization, detection evaluation, alert creation, and audit append through application-level contracts.
- Detection may read canonical event data and active rule revisions; it may return evidence but cannot mutate incidents.
- Alerts may consume detection results and may be linked by the incident application operation.
- Incidents may reference alert identifiers and append audit facts; they do not write alert-owned state.
- All modules may use shared value types for identifiers, UTC timestamps, and pagination only when those types contain no feature behavior.
- Infrastructure adapters implement persistence and OIDC boundaries for their owning module.

## Forbidden dependencies

- No module imports another module's persistence entities/repositories.
- No domain package depends on Spring MVC, JPA, database drivers, or external OIDC SDK types.
- No cyclic module dependencies; alert-to-incident links are initiated by incident operations using alert application APIs.
- Search is read-only and cannot become a backdoor writer.
- Audit records are not edited through ordinary application operations.
- No `sentinel-console`, `telemetry-vault`, broker, cache, search cluster, or cloud SDK runtime dependency in the initial baseline.

Architecture tests should encode these rules once implementation packages exist.

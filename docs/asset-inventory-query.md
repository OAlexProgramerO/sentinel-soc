# V0.2.2 Asset Inventory Query Contract

**Status:** Implemented on `main`; hosted PostgreSQL validation and final release gates are pending. Existing callers may continue using the current `page` and `size` parameters without filters.

## Query parameters

The authenticated `GET /api/v1/assets` operation retains its existing bounded pagination and accepts these optional filters:

| Parameter | Accepted values | Behavior |
|---|---|---|
| `assetType` | `WORKSTATION`, `SERVER`, `APPLICATION`, `NETWORK_DEVICE` | Exact, case-sensitive match. Omission includes every type; an empty or unsupported value is a safe `400` response. |
| `status` | `ACTIVE`, `INACTIVE` | Exact, case-sensitive match. Omission includes both lifecycle states; an empty or unsupported value is a safe `400` response. |
| `search` | Up to 128 Unicode code points | Case-insensitive substring search against `name` only. Leading and trailing Java whitespace is trimmed; an empty or whitespace-only term is treated as omitted. Matching is literal, so `%`, `_`, quotes, and SQL-like text are not wildcard or SQL syntax. |
| `page` | `0` through `1000`; default `0` | Existing zero-based page number. |
| `size` | `1` through `100`; default `25` | Existing maximum page size. |

Filters are combined with logical AND and applied before pagination. Results retain the existing deterministic ordering, `created_at DESC, id ASC`. The page response includes `totalElements`, the exact number of records matching all filters before pagination; `hasNext` is true only when another matching page exists. The page and count queries run in one repeatable-read transaction so concurrent writes cannot make the two results describe different snapshots. The new field is additive; existing response fields and routes remain unchanged.

Examples:

```http
GET /api/v1/assets?assetType=SERVER&status=ACTIVE&page=0&size=25
GET /api/v1/assets?search=finance&page=0&size=25
GET /api/v1/assets?assetType=WORKSTATION&status=INACTIVE&search=lab&page=1&size=10
```

## Security and persistence considerations

The route keeps the existing asset-read authorization. Enum validation rejects unsupported values without echoing submitted values. Search input is length-bounded and sent to PostgreSQL as a bind parameter; SQL syntax is never formed from user input. Search applies only to the existing asset name field; no schema field or advanced search dependency is introduced.

The existing `(created_at DESC, id ASC)` index supports the deterministic page order. V0.2.2 does not add filter or substring indexes without representative workload evidence. Exact filtered counts and case-insensitive substring search may scan many rows as inventory size grows; review `EXPLAIN (ANALYZE, BUFFERS)` against representative data before considering indexes or changing the count contract. Repeatable-read keeps the two queries consistent but holds a transaction snapshot for the duration of the request.

## Acceptance evidence

- Controller and service validation cover exact enum values, empty values, and pagination bounds.
- PostgreSQL-backed tests cover combined filters, case-insensitive name search, literal search terms, filtered page counts, empty matches, ordering, and both lifecycle states.
- Anonymous and insufficiently privileged requests remain denied; the existing authorized read permission continues to apply.
- OpenAPI and the synchronized root README describe only behavior that has passed verification.

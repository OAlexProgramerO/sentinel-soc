# ADR-0001: Modular monolith and API boundary

- **Status:** Proposed
- **Context:** One developer, focused backend/API, unknown scale, need for auditable cross-domain workflow.
- **Decision:** Use a single deployable modular monolith with REST `/api/v1`. Keep console in `sentinel-console`.
- **Alternatives:** Microservices add deployment and distributed consistency costs without a scaling/team need. Flat layers simplify startup but weaken module ownership. Full hexagonal layering everywhere creates low-value abstractions.
- **Consequences:** Local transactions and operations stay simple; package boundaries require architecture tests. Modules share runtime and release cadence. Reconsider when independent scale/security/team boundaries are evidenced.

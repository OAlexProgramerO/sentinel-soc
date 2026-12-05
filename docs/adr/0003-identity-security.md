# ADR-0003: External identity and server-side authorization

- **Status:** Proposed; identity provider is owner-pending
- **Context:** The API needs authenticated analyst/admin use and a separate machine identity for sources.
- **Decision:** Integrate a maintained OIDC provider through Spring Security; map external subjects to local roles/permissions and deny by default. Never implement custom password/token/cryptographic protocols.
- **Alternatives:** Local password store adds credential lifecycle and recovery responsibilities. API keys are not a human identity system and require rotation/storage controls.
- **Consequences:** Provider choice, local demo configuration, and source credential design must be decided before IAM implementation. Protected operations fail closed when identity cannot be verified.

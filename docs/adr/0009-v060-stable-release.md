# ADR-0009: Publish V0.6.0 as a stable GitHub Release

- **Status:** Accepted for V0.6.0
- **Context:** The existing tag-triggered release workflow marked every `v0.x.y` GitHub Release as a pre-release. The V0.6.0 owner requirement explicitly calls for a stable GitHub Release even though the version remains below 1.0.0.
- **Decision:** Treat exactly `v0.6.0` as a stable GitHub Release after the annotated tag passes the release workflow. Continue to mark other `v0.x.y` tags as pre-releases by default unless their release requirements explicitly say otherwise. Do not change SemVer or claim production certification.
- **Alternatives:** Publish `v0.6.0` as a pre-release (contradicts the owner requirement); remove pre-release classification for every future `0.x` release (would change the established development-release convention); or move the product to `1.0.0` (outside requested scope).
- **Consequences:** The tag workflow has a narrow exception and the release history audit will report the actual metadata. V0.6.0 is a stable GitHub Release, not a claim that the pre-1.0 product is production-stable. Release notes must state compatibility, evidence, and limitations.

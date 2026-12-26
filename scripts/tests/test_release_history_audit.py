import unittest

from scripts.release_history_audit import (
    LocalTag,
    Release,
    RemoteTag,
    audit_history,
    documented_versions,
    parse_local_tags,
    parse_releases,
    parse_remote_tags,
    render_report,
)


class ReleaseHistoryAuditTest(unittest.TestCase):
    def test_parses_annotated_and_lightweight_local_tags(self):
        tags, invalid = parse_local_tags(
            "v1.2.3\ttag\tTAG_OBJECT\tCOMMIT\n"
            "v1.2.4\tcommit\tCOMMIT_ONLY\t\n"
            "v1.2\ttag\tBAD\tTARGET\n"
        )

        self.assertEqual(
            tags["v1.2.3"],
            LocalTag("TAG_OBJECT", "COMMIT", True),
        )
        self.assertEqual(
            tags["v1.2.4"],
            LocalTag("COMMIT_ONLY", "COMMIT_ONLY", False),
        )
        self.assertEqual(invalid, ["v1.2"])

    def test_parses_remote_peeled_tag_targets_and_lightweight_tags(self):
        tags, invalid = parse_remote_tags(
            "TAG_OBJECT\trefs/tags/v1.2.3\n"
            "COMMIT\trefs/tags/v1.2.3^{}\n"
            "COMMIT_ONLY\trefs/tags/v1.2.4\n"
            "BAD\trefs/tags/v1.2\n"
        )

        self.assertEqual(tags["v1.2.3"], RemoteTag("TAG_OBJECT", "COMMIT", True))
        self.assertEqual(
            tags["v1.2.4"],
            RemoteTag("COMMIT_ONLY", "COMMIT_ONLY", False),
        )
        self.assertEqual(invalid, ["v1.2"])

    def test_reads_documented_versions_but_excludes_unreleased_changelog_entries(self):
        readme = (
            "| `V0.2.0` | Implemented capability |\n"
            "| `V0.2.3` | Implemented capability |\n"
            "## Español\n"
            "| `V9.9.9` | Translated duplicate |\n"
        )
        changelog = (
            "## [0.2.0] - Superseded development baseline (unreleased)\n"
            "## [0.2.3] - 2026-01-03\n"
            "## [0.5.8] - 2026-01-04\n"
        )

        self.assertEqual(
            documented_versions(readme, changelog),
            {
                "v0.2.0": {"README implemented releases"},
                "v0.2.3": {"README implemented releases", "dated CHANGELOG release"},
                "v0.5.8": {"dated CHANGELOG release"},
            },
        )

    def test_finds_missing_documented_tags_missing_releases_and_inconsistent_metadata(self):
        local_tags = {
            "v0.5.5": LocalTag("OBJ55", "COMMIT55", True),
            "v0.5.6": LocalTag("OBJ56", "COMMIT56", True),
            "v0.5.7": LocalTag("OBJ57", "COMMIT57", True),
            "v0.5.8": LocalTag("OBJ58", "COMMIT58", True),
        }
        remote_tags = {
            "v0.5.5": RemoteTag("OBJ55", "COMMIT55", True),
            "v0.5.6": RemoteTag("OBJ56", "COMMIT56", True),
            "v0.5.7": RemoteTag("OBJ57", "COMMIT57", True),
            "v0.5.8": RemoteTag("OBJ58", "COMMIT58", True),
        }
        releases = [
            Release("v0.5.5", "Release 0.5.5", False, True, "2025-12-31"),
            Release("v0.5.6", "Release 0.5.6", False, True, "2026-01-01"),
            Release("v0.5.7", "Release 0.5.7", False, False, "2026-01-02"),
        ]
        findings = audit_history(
            local_tags,
            remote_tags,
            releases,
            {"v0.5.9": {"README implemented releases"}},
            "MAIN",
            lambda commit, main: commit != "COMMIT57",
        )
        codes_by_version = {(finding.code, finding.version) for finding in findings}

        self.assertIn(("TAG_WITHOUT_PUBLISHED_RELEASE", "v0.5.8"), codes_by_version)
        self.assertIn(("DOCUMENTED_VERSION_WITHOUT_TAG", "v0.5.9"), codes_by_version)
        self.assertIn(("TAG_NOT_ON_MAIN", "v0.5.7"), codes_by_version)
        self.assertIn(("INCONSISTENT_PRERELEASE_METADATA", "v0.5.7"), codes_by_version)

    def test_reports_target_mismatch_lightweight_tags_and_releases_without_tags(self):
        findings = audit_history(
            {
                "v1.0.0": LocalTag("LOCAL_TAG", "LOCAL_COMMIT", True),
                "v1.0.1": LocalTag("LIGHTWEIGHT", "COMMIT", False),
            },
            {
                "v1.0.0": RemoteTag("REMOTE_TAG", "REMOTE_COMMIT", True),
                "v1.0.1": RemoteTag("LIGHTWEIGHT", "COMMIT", False),
            },
            [Release("v1.0.2", "Orphan release", False, False, "")],
            {},
            "MAIN",
            lambda commit, main: True,
        )
        codes_by_version = {(finding.code, finding.version) for finding in findings}

        self.assertIn(("TAG_OBJECT_MISMATCH", "v1.0.0"), codes_by_version)
        self.assertIn(("TAG_TARGET_MISMATCH", "v1.0.0"), codes_by_version)
        self.assertIn(("LIGHTWEIGHT_TAG", "v1.0.1"), codes_by_version)
        self.assertIn(("RELEASE_WITHOUT_REMOTE_TAG", "v1.0.2"), codes_by_version)

    def test_parses_paginated_release_api_payload(self):
        self.assertEqual(
            parse_releases(
                [
                    [{"tag_name": "v1.0.0", "name": "First", "prerelease": False}],
                    [{"tag_name": "v1.0.1", "name": "Second", "prerelease": True}],
                ]
            ),
            [
                Release("v1.0.0", "First", False, False, ""),
                Release("v1.0.1", "Second", False, True, ""),
            ],
        )

    def test_renders_clear_report_and_explains_sha_verification_limit(self):
        report = render_report(
            "owner/repository",
            "MAIN_COMMIT",
            {"v1.0.0": LocalTag("TAG_OBJECT", "TARGET_COMMIT", True)},
            {"v1.0.0": RemoteTag("TAG_OBJECT", "TARGET_COMMIT", True)},
            [Release("v1.0.0", "Release", False, False, "2026-01-01")],
            {"v1.0.0": {"README implemented releases"}},
            [],
            {"TARGET_COMMIT": True},
            generated_at="2026-01-01T00:00:00+00:00",
        )

        self.assertIn("**Result:** **PASS**", report)
        self.assertIn("`TARGET_COMMI`", report)
        self.assertIn("| yes |", report)
        self.assertIn("local and remote tag object/peeled target agree", report)
        self.assertIn("`v1.0.0`", report)


if __name__ == "__main__":
    unittest.main()

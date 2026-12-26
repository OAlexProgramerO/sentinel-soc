#!/usr/bin/env python3
"""Audit version tags, GitHub Releases, and documented release versions."""

from __future__ import annotations

import argparse
import json
import os
import re
import subprocess
import sys
from collections import Counter, defaultdict
from dataclasses import dataclass
from datetime import datetime, timezone
from pathlib import Path
from typing import Callable, Iterable


VERSION_TAG = re.compile(r"^v(0|[1-9]\d*)\.(0|[1-9]\d*)\.(0|[1-9]\d*)$")
README_VERSION_ROW = re.compile(r"^\|\s*`V(\d+\.\d+\.\d+)`\s*\|")
CHANGELOG_RELEASE_HEADING = re.compile(
    r"^## \[(\d+\.\d+\.\d+)\] - \d{4}-\d{2}-\d{2}$"
)


@dataclass(frozen=True)
class LocalTag:
    object_id: str
    target_commit: str
    annotated: bool


@dataclass(frozen=True)
class RemoteTag:
    object_id: str
    target_commit: str
    annotated: bool


@dataclass(frozen=True)
class Release:
    tag: str
    name: str
    draft: bool
    prerelease: bool
    published_at: str


@dataclass(frozen=True)
class Finding:
    code: str
    version: str
    detail: str


def version_sort_key(version: str) -> tuple[int, int, int]:
    match = VERSION_TAG.fullmatch(version if version.startswith("v") else f"v{version}")
    if match is None:
        return (0, 0, 0)
    return tuple(int(part) for part in match.groups())


def parse_local_tags(output: str) -> tuple[dict[str, LocalTag], list[str]]:
    tags: dict[str, LocalTag] = {}
    invalid: list[str] = []
    for line in output.splitlines():
        fields = line.split("\t")
        if len(fields) < 3:
            continue
        name, object_type, object_id = fields[:3]
        peeled_id = fields[3] if len(fields) > 3 else ""
        if not name.startswith("v"):
            continue
        if VERSION_TAG.fullmatch(name) is None:
            invalid.append(name)
            continue
        annotated = object_type == "tag"
        tags[name] = LocalTag(
            object_id=object_id,
            target_commit=peeled_id if annotated else object_id,
            annotated=annotated,
        )
    return tags, invalid


def parse_remote_tags(output: str) -> tuple[dict[str, RemoteTag], list[str]]:
    raw: dict[str, str] = {}
    peeled: dict[str, str] = {}
    invalid: set[str] = set()
    for line in output.splitlines():
        fields = line.split("\t", 1)
        if len(fields) != 2:
            continue
        object_id, ref = fields
        if not ref.startswith("refs/tags/v"):
            continue
        peeled_suffix = "^{}"
        if ref.endswith(peeled_suffix):
            name = ref[len("refs/tags/") : -len(peeled_suffix)]
            peeled[name] = object_id
        else:
            name = ref[len("refs/tags/") :]
            raw[name] = object_id
        if VERSION_TAG.fullmatch(name) is None:
            invalid.add(name)

    tags: dict[str, RemoteTag] = {}
    for name, object_id in raw.items():
        if VERSION_TAG.fullmatch(name) is None:
            continue
        is_annotated = name in peeled
        tags[name] = RemoteTag(
            object_id=object_id,
            target_commit=peeled.get(name, object_id),
            annotated=is_annotated,
        )
    return tags, sorted(invalid)


def parse_releases(pages: object) -> list[Release]:
    records: list[object] = []
    if isinstance(pages, list):
        for page in pages:
            if isinstance(page, list):
                records.extend(page)
            else:
                records.append(page)
    elif isinstance(pages, dict):
        records.append(pages)

    releases: list[Release] = []
    for record in records:
        if not isinstance(record, dict) or not record.get("tag_name"):
            continue
        releases.append(
            Release(
                tag=str(record["tag_name"]),
                name=str(record.get("name") or ""),
                draft=bool(record.get("draft", False)),
                prerelease=bool(record.get("prerelease", False)),
                published_at=str(record.get("published_at") or ""),
            )
        )
    return releases


def documented_versions(readme: str, changelog: str) -> dict[str, set[str]]:
    documented: dict[str, set[str]] = defaultdict(set)
    english_readme = readme.split("\n## Español", maxsplit=1)[0]
    for line in english_readme.splitlines():
        match = README_VERSION_ROW.match(line)
        if match:
            documented[f"v{match.group(1)}"].add("README implemented releases")
    for line in changelog.splitlines():
        match = CHANGELOG_RELEASE_HEADING.match(line)
        if match:
            documented[f"v{match.group(1)}"].add("dated CHANGELOG release")
    return dict(documented)


def audit_history(
    local_tags: dict[str, LocalTag],
    remote_tags: dict[str, RemoteTag],
    releases: Iterable[Release],
    documented: dict[str, set[str]],
    main_commit: str,
    is_ancestor: Callable[[str, str], bool],
    invalid_tags: Iterable[str] = (),
) -> list[Finding]:
    findings: list[Finding] = []
    published: dict[str, Release] = {}
    drafts: dict[str, Release] = {}
    for release in releases:
        target = drafts if release.draft else published
        target[release.tag] = release
        if VERSION_TAG.fullmatch(release.tag) is None:
            findings.append(
                Finding("INVALID_RELEASE_TAG", release.tag, "Release tag is not vMAJOR.MINOR.PATCH.")
            )

    for tag in sorted(set(invalid_tags)):
        findings.append(
            Finding("INVALID_VERSION_TAG", tag, "Version-like tag is not vMAJOR.MINOR.PATCH.")
        )

    all_versions = sorted(
        set(local_tags) | set(remote_tags) | set(published) | set(drafts),
        key=lambda tag: version_sort_key(tag),
    )
    for version in all_versions:
        local = local_tags.get(version)
        remote = remote_tags.get(version)
        if local is None and remote is not None:
            findings.append(
                Finding("TAG_NOT_FETCHED_LOCALLY", version, "Remote version tag is absent locally.")
            )
        if remote is None and local is not None:
            findings.append(
                Finding("TAG_NOT_ON_REMOTE", version, "Local version tag is absent from origin.")
            )
        if local is not None and not local.annotated:
            findings.append(
                Finding("LIGHTWEIGHT_TAG", version, "Version tag is not annotated.")
            )
        if remote is not None and not remote.annotated:
            findings.append(
                Finding("REMOTE_LIGHTWEIGHT_TAG", version, "Remote version tag is not annotated.")
            )
        if local is not None and remote is not None:
            if local.object_id != remote.object_id:
                findings.append(
                    Finding(
                        "TAG_OBJECT_MISMATCH",
                        version,
                        "Local and remote tag objects differ; the tag may have moved or been recreated.",
                    )
                )
            if local.target_commit != remote.target_commit:
                findings.append(
                    Finding(
                        "TAG_TARGET_MISMATCH",
                        version,
                        "Local and remote tags resolve to different commits.",
                    )
                )

        target_commit = remote.target_commit if remote else (
            local.target_commit if local else ""
        )
        if target_commit:
            try:
                reachable = is_ancestor(target_commit, main_commit)
            except RuntimeError as error:
                findings.append(
                    Finding(
                        "ANCESTRY_CHECK_FAILED",
                        version,
                        f"Could not verify target {target_commit} against main: {error}",
                    )
                )
            else:
                if not reachable:
                    findings.append(
                        Finding(
                            "TAG_NOT_ON_MAIN",
                            version,
                            f"Target commit {target_commit} is not an ancestor of official main {main_commit}.",
                        )
                    )

        if remote is not None and version not in published:
            detail = (
                "Only a draft GitHub Release exists."
                if version in drafts
                else "Version tag has no published GitHub Release."
            )
            findings.append(Finding("TAG_WITHOUT_PUBLISHED_RELEASE", version, detail))

        if version in published and remote is None:
            findings.append(
                Finding(
                    "RELEASE_WITHOUT_REMOTE_TAG",
                    version,
                    "Published GitHub Release has no corresponding remote version tag.",
                )
            )

    for version, sources in sorted(
        documented.items(), key=lambda entry: version_sort_key(entry[0])
    ):
        if version not in remote_tags:
            findings.append(
                Finding(
                    "DOCUMENTED_VERSION_WITHOUT_TAG",
                    version,
                    "Documented by "
                    + ", ".join(sorted(sources))
                    + "; no corresponding remote version tag exists.",
                )
            )

    releases_by_line: dict[str, list[Release]] = defaultdict(list)
    for release in published.values():
        match = VERSION_TAG.fullmatch(release.tag)
        if match:
            releases_by_line[f"{match.group(1)}.{match.group(2)}"].append(release)
    for line, line_releases in sorted(releases_by_line.items()):
        if len(line_releases) < 2:
            continue
        counts = Counter(release.prerelease for release in line_releases)
        most_common = counts.most_common()
        if len(most_common) > 1 and most_common[0][1] == most_common[1][1]:
            findings.append(
                Finding(
                    "AMBIGUOUS_PRERELEASE_CONVENTION",
                    f"v{line}.x",
                    "Published releases in this major/minor line split evenly between prerelease and stable metadata.",
                )
            )
            continue
        expected = most_common[0][0]
        for release in line_releases:
            if release.prerelease != expected:
                state = "prerelease" if release.prerelease else "stable"
                expected_state = "prerelease" if expected else "stable"
                findings.append(
                    Finding(
                        "INCONSISTENT_PRERELEASE_METADATA",
                        release.tag,
                        f"Marked {state}, while most published releases in v{line}.x are marked {expected_state}.",
                    )
                )

    return sorted(findings, key=lambda finding: (version_sort_key(finding.version), finding.code))


def render_report(
    repository: str,
    main_commit: str,
    local_tags: dict[str, LocalTag],
    remote_tags: dict[str, RemoteTag],
    releases: Iterable[Release],
    documented: dict[str, set[str]],
    findings: list[Finding],
    main_membership: dict[str, bool | None],
    generated_at: str | None = None,
) -> str:
    release_list = list(releases)
    published = {release.tag: release for release in release_list if not release.draft}
    versions = sorted(
        set(local_tags) | set(remote_tags) | set(published) | set(documented),
        key=version_sort_key,
    )
    generated = generated_at or datetime.now(timezone.utc).isoformat()
    status = "WARN" if findings else "PASS"
    lines = [
        "# Git Release History Integrity Audit",
        "",
        f"- **Generated (UTC):** {generated}",
        f"- **Repository:** `{repository}`",
        f"- **Official `main` commit:** `{main_commit}`",
        f"- **Result:** **{status}** - {len(findings)} finding(s)",
        "",
        "## Version inventory",
        "",
        "| Version | Local tag | Remote tag | Target commit | On `main` | Published release | Prerelease |",
        "|---|---|---|---|---|---|---|",
    ]
    for version in versions:
        local = local_tags.get(version)
        remote = remote_tags.get(version)
        release = published.get(version)
        tag_state = (
            "annotated" if local and local.annotated else "lightweight" if local else "missing"
        )
        remote_state = (
            "annotated" if remote and remote.annotated else "lightweight" if remote else "missing"
        )
        target = remote.target_commit if remote else local.target_commit if local else ""
        membership = main_membership.get(target)
        on_main = "yes" if membership is True else "no" if membership is False else "unknown"
        if release is not None:
            prerelease = "yes" if release.prerelease else "no"
            release_state = "published"
        else:
            prerelease = "-"
            release_state = "missing"
        if version in documented:
            release_state += "; documented"
        lines.append(
            f"| `{version}` | {tag_state} | {remote_state} | "
            f"`{target[:12]}` | {on_main} | {release_state} | {prerelease} |"
        )

    lines.extend(["", "## Findings", ""])
    if findings:
        lines.extend(
            [
                "| Code | Version | Detail |",
                "|---|---|---|",
            ]
        )
        for finding in findings:
            safe_detail = finding.detail.replace("|", "\\|").replace("\n", " ")
            lines.append(f"| `{finding.code}` | `{finding.version}` | {safe_detail} |")
    else:
        lines.append("No release-history integrity issues detected.")
    lines.extend(
        [
            "",
            "## Interpretation",
            "",
            "- A version tag is considered consistent when its local and remote tag object/peeled target agree, it is annotated, and its target commit is reachable from official `main`.",
            "- A published release is matched by its exact `tag_name`; drafts do not satisfy the published-release check.",
            "- Documented versions are collected from the English implemented-release table in `README.md` and dated release headings in `CHANGELOG.md`. Explicitly unreleased headings are excluded.",
            "- Prerelease consistency is compared within each major/minor line that has at least two published releases; the majority status is the observed convention.",
            "- Git does not contain an independent expected-SHA manifest. Matching local/remote tag objects and `main` ancestry cannot prove that both sides were never moved together to another commit on `main`.",
            "",
        ]
    )
    return "\n".join(lines)


def run(command: list[str], cwd: Path) -> str:
    result = subprocess.run(
        command,
        cwd=cwd,
        check=True,
        capture_output=True,
        text=True,
        encoding="utf-8",
    )
    return result.stdout


def collect_audit(root: Path, repository: str, remote_name: str) -> tuple[str, str]:
    run(
        [
            "git",
            "fetch",
            "--no-tags",
            remote_name,
            f"refs/heads/main:refs/remotes/{remote_name}/main",
        ],
        root,
    )
    local_output = run(
        [
            "git",
            "for-each-ref",
            "--format=%(refname:strip=2)%09%(objecttype)%09%(objectname)%09%(*objectname)",
            "refs/tags",
        ],
        root,
    )
    remote_output = run(["git", "ls-remote", "--tags", remote_name], root)
    main_commit = run(
        ["git", "rev-parse", f"refs/remotes/{remote_name}/main"],
        root,
    ).strip()
    api_output = run(
        [
            "gh",
            "api",
            "--paginate",
            "--slurp",
            f"repos/{repository}/releases?per_page=100",
        ],
        root,
    )
    pages = json.loads(api_output)
    releases = parse_releases(pages)
    local_tags, local_invalid = parse_local_tags(local_output)
    remote_tags, remote_invalid = parse_remote_tags(remote_output)
    readme = (root / "README.md").read_text(encoding="utf-8")
    changelog = (root / "CHANGELOG.md").read_text(encoding="utf-8")

    def is_ancestor(commit: str, main: str) -> bool:
        result = subprocess.run(
            ["git", "merge-base", "--is-ancestor", commit, main],
            cwd=root,
            check=False,
            capture_output=True,
            text=True,
            encoding="utf-8",
        )
        if result.returncode not in (0, 1):
            raise RuntimeError(result.stderr.strip() or f"git exited {result.returncode}")
        return result.returncode == 0

    documented = documented_versions(readme, changelog)
    main_membership: dict[str, bool | None] = {}
    for tag in set(local_tags) | set(remote_tags):
        target = (
            remote_tags[tag].target_commit
            if tag in remote_tags
            else local_tags[tag].target_commit
        )
        if target and target not in main_membership:
            try:
                main_membership[target] = is_ancestor(target, main_commit)
            except RuntimeError:
                main_membership[target] = None

    findings = audit_history(
        local_tags,
        remote_tags,
        releases,
        documented,
        main_commit,
        is_ancestor,
        set(local_invalid) | set(remote_invalid),
    )
    report = render_report(
        repository,
        main_commit,
        local_tags,
        remote_tags,
        releases,
        documented,
        findings,
        main_membership,
    )
    return report, main_commit


def save_report(report: str, destination: Path) -> None:
    destination.parent.mkdir(parents=True, exist_ok=True)
    destination.write_text(report, encoding="utf-8", newline="\n")
    summary_path = os.environ.get("GITHUB_STEP_SUMMARY")
    if summary_path:
        with Path(summary_path).open("a", encoding="utf-8", newline="\n") as summary:
            summary.write(report)


def main() -> int:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--repo", required=True, help="GitHub repository in OWNER/NAME form.")
    parser.add_argument("--remote", default="origin", help="Git remote to audit (default: origin).")
    parser.add_argument(
        "--report",
        type=Path,
        default=Path("reports/release-history-audit.md"),
        help="Markdown report destination.",
    )
    args = parser.parse_args()
    root = Path(__file__).resolve().parents[1]
    try:
        report, _ = collect_audit(root, args.repo, args.remote)
    except (OSError, subprocess.CalledProcessError, json.JSONDecodeError, RuntimeError) as error:
        detail = str(error)
        if isinstance(error, subprocess.CalledProcessError):
            detail = f"{error.cmd!r} failed: {error.stderr.strip()}"
        report = "\n".join(
            [
                "# Git Release History Integrity Audit",
                "",
                f"- **Generated (UTC):** {datetime.now(timezone.utc).isoformat()}",
                f"- **Repository:** `{args.repo}`",
                "- **Result:** **INCOMPLETE** - audit data could not be collected.",
                f"- **Collection error:** {detail}",
                "",
                "No release-history conclusions were produced. Check Git remote access and GitHub CLI authentication, then rerun the documented audit command.",
                "",
            ]
        )
        save_report(report, args.report)
        print(report, end="")
        return 2

    save_report(report, args.report)
    print(report, end="")
    return 0


if __name__ == "__main__":
    sys.exit(main())

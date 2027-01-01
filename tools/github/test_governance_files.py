"""Offline checks of repository governance files and CI merge-gate workflow."""
import os
import re
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


class GovernanceFilesTest(unittest.TestCase):
    def test_codeowners_covers_whole_repository(self):
        text = (ROOT / ".github/CODEOWNERS").read_text(encoding="utf-8")
        lines = [l.strip() for l in text.splitlines() if l.strip() and not l.strip().startswith("#")]
        self.assertEqual(["* @huangsijun17 @mydanyi"], lines)

    def test_community_health_files_exist(self):
        required = [
            "GOVERNANCE.md", "CONTRIBUTING.md", "CONTRIBUTING.zh-CN.md",
            "SECURITY.md", "SECURITY.zh-CN.md", "SUPPORT.md", "SUPPORT.zh-CN.md",
            "CODE_OF_CONDUCT.md", "CODE_OF_CONDUCT.zh-CN.md",
            ".github/PULL_REQUEST_TEMPLATE.md",
            ".github/ISSUE_TEMPLATE/bug_report.yml", ".github/ISSUE_TEMPLATE/documentation.yml",
            ".github/ISSUE_TEMPLATE/feature_request.yml", ".github/ISSUE_TEMPLATE/config.yml",
            "docs/github-settings.json", "docs/github-settings.md",
            "tools/github/apply_github_settings.py", "tools/docs/check_markdown_links.py",
        ]
        for rel in required:
            path = ROOT / rel
            self.assertTrue(path.is_file() and path.stat().st_size > 0, rel)

    def test_issue_forms_are_valid_yaml(self):
        try:
            import yaml  # type: ignore
        except ImportError:
            self.skipTest("PyYAML not installed")
        for name in ["bug_report.yml", "documentation.yml", "feature_request.yml", "config.yml"]:
            data = yaml.safe_load((ROOT / ".github/ISSUE_TEMPLATE" / name).read_text(encoding="utf-8"))
            self.assertIsInstance(data, dict, name)

    def test_external_actions_are_full_commit_pins(self):
        wfdir = ROOT / ".github/workflows"
        for path in sorted(wfdir.glob("*.yml")):
            for action in re.findall(r"^\s*-?\s*uses:\s*(\S+)", path.read_text(encoding="utf-8"), re.M):
                if action.startswith("./"):
                    continue
                self.assertRegex(action, r"^[\w.-]+/[\w./-]+@[0-9a-f]{40}$", f"{path.name}: {action}")

    def test_required_summary_aggregates_only_fast_and_checks_success(self):
        text = (ROOT / ".github/workflows/ci.yml").read_text(encoding="utf-8")
        jobs_part = text.split("\njobs:\n", 1)[1]
        jobs = set(re.findall(r"^  ([\w-]+):\s*$", jobs_part, re.M))
        self.assertEqual({"fast", "build", "required"}, jobs)
        summary = jobs_part.split("\n  required:\n", 1)[1]
        needs_line = re.search(r"needs:\s*\[([^\]]*)\]", summary).group(1)
        needs = {x.strip() for x in needs_line.split(",")}
        # Merge gate is the fast lane only; the 45-minute full build stays manual.
        self.assertEqual({"fast"}, needs)
        self.assertNotIn("build", needs)
        self.assertIn("name: CI required", summary)
        self.assertIn("if: always()", summary)
        self.assertIn("toJSON(needs)", summary)
        self.assertIn("success", summary)

    def test_fast_runs_on_pr_and_dispatch_while_full_build_stays_manual(self):
        text = (ROOT / ".github/workflows/ci.yml").read_text(encoding="utf-8")
        self.assertIn("\n  pull_request:\n", text)
        self.assertIn("\n  push:\n    branches:\n      - \"agent/**\"\n", text)
        self.assertIn("\n  workflow_dispatch:\n", text)
        jobs_part = text.split("\njobs:\n", 1)[1]
        fast = jobs_part.split("\n  build:\n", 1)[0]
        build = jobs_part.split("\n  build:\n", 1)[1].split("\n  required:\n", 1)[0]
        self.assertNotIn("if:", fast.split("runs-on:", 1)[0])
        self.assertIn("check_markdown_links.py", fast)
        self.assertIn("tools/github", fast)
        self.assertIn("if: github.event_name == 'workflow_dispatch'", build)

    def test_ci_concurrency_separates_events_but_cancels_same_event(self):
        text = (ROOT / ".github/workflows/ci.yml").read_text(encoding="utf-8")
        self.assertIn(
            "group: ci-${{ github.workflow }}-${{ github.event_name }}-${{ github.ref }}",
            text,
        )
        self.assertIn("cancel-in-progress: true", text)

    def test_governance_docs_mention_two_rulesets(self):
        text = (ROOT / "GOVERNANCE.md").read_text(encoding="utf-8")
        self.assertIn("two separate rulesets", text)
        self.assertIn("CI required", text)

    def test_every_docs_directory_has_a_readme(self):
        docs = ROOT / "docs"
        missing = []
        for dirpath, dirnames, filenames in os.walk(docs):
            dirnames[:] = [d for d in dirnames if not d.startswith(".")]
            path = Path(dirpath)
            if path == docs:
                continue
            has_content = any((path / f).is_file() and f != "README.md" for f in filenames) or dirnames
            if has_content and not (path / "README.md").is_file():
                missing.append(path.relative_to(ROOT).as_posix())
        self.assertEqual([], missing, "docs sub-directories without README.md")

    def test_pr_path_filter_cannot_skip_required_check(self):
        """A path-filtered PR would never create `CI required`; the workflow must always trigger."""
        try:
            import yaml  # type: ignore
        except ImportError:
            self.skipTest("PyYAML not installed")
        data = yaml.safe_load((ROOT / ".github/workflows/ci.yml").read_text(encoding="utf-8"))
        on = data.get("on")
        if on is None:
            on = data.get(True)
        pr = on["pull_request"]
        if isinstance(pr, dict):
            self.assertNotIn("paths", pr)
            self.assertNotIn("paths-ignore", pr)
        jobs = data["jobs"]
        self.assertEqual(["fast"], jobs["required"]["needs"])
        self.assertEqual("always()", jobs["required"]["if"])
        self.assertNotIn("if", jobs["fast"])
        self.assertEqual("github.event_name == 'workflow_dispatch'", jobs["build"]["if"])

    def test_migration_map_right_column_targets_exist(self):
        text = (ROOT / "docs/reference/MIGRATION_MAP.md").read_text(encoding="utf-8")
        rows = re.findall(r"^\| `(docs/[^`\s]+)` \| `(docs/[^`\s]+)` \|$", text, re.M)
        self.assertGreaterEqual(len(rows), 475)
        missing = [(a, b) for a, b in rows if not (ROOT / b).exists()]
        self.assertEqual([], missing, "MIGRATION_MAP right column points at missing files")
        for old, new in rows:
            self.assertFalse(new.startswith("docs/plans/") and not (ROOT / new).exists(), new)
        for name in ["PHASE12-capability-packages.md", "SURVIVAL-M1-2026-09-08.md", "T127F-recipes-plan.md",
                     "T127G-worldgen-content-plan.md", "TEN-TASKS-2026-09-08.md"]:
            self.assertIn(f"| `docs/PLANS/{name}` | `docs/archive/plans/{name}` |", text)

    def test_checked_in_evidence_lives_outside_frozen_archive(self):
        """Maintained evidence must stay under docs/evidence; archive holds only frozen material."""
        evidence = ROOT / "docs/evidence"
        for rel in ["README.md", "data/PXL-PIXEL-LOCK.tsv", "data/tint-targets.tsv",
                    "data/material-family-primary-colours.tsv", "screenshots/visual-families-manifest.json",
                    "reports/B02-CLOSURE-EVIDENCE-2026-10-29.md",
                    "reports/B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md",
                    "reports/B04-MECHANICAL-SAFE-STAGE-2026-10-12.md"]:
            self.assertTrue((evidence / rel).is_file(), rel)
        archive = ROOT / "docs/archive"
        for rel in ["data/PXL-PIXEL-LOCK.tsv", "data/tint-targets.tsv", "data/material-family-primary-colours.tsv",
                    "screenshots", "B02-CLOSURE-EVIDENCE-2026-10-29.md",
                    "B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md", "B04-MECHANICAL-SAFE-STAGE-2026-10-12.md"]:
            self.assertFalse((archive / "reports" / rel).exists(), f"maintained artifact left in frozen archive: {rel}")
        for rel in ["tools/pxl/PxlPixelLock.java", "tools/pxl/VerifyPixelLock.java",
                    "qa/derive-visual-families.js", "qa/run-visual-qa.sh"]:
            src = (ROOT / rel).read_text(encoding="utf-8")
            self.assertIn("docs/evidence/", src, rel)
            self.assertNotIn("docs/archive/reports/screenshots", src, rel)
            self.assertNotIn("docs/archive/reports/data/", src, rel)

    def test_apply_script_uses_dedicated_dependabot_endpoint(self):
        src = (ROOT / "tools/github/apply_github_settings.py").read_text(encoding="utf-8")
        self.assertIn("/automated-security-fixes", src)
        self.assertNotIn('SECURITY_KEYS = ["secret_scanning", "secret_scanning_push_protection", "dependabot_security_updates"]', src)
        snapshot = (ROOT / "docs/github-settings.json").read_text(encoding="utf-8")
        self.assertIn('"dependabot_security_updates"', snapshot)


if __name__ == "__main__":
    unittest.main()

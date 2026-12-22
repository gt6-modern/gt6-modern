"""Offline checks of repository governance files and CI merge-gate workflow."""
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
        self.assertIn("\n  workflow_dispatch:\n", text)
        jobs_part = text.split("\njobs:\n", 1)[1]
        fast = jobs_part.split("\n  build:\n", 1)[0]
        build = jobs_part.split("\n  build:\n", 1)[1].split("\n  required:\n", 1)[0]
        self.assertNotIn("if:", fast.split("runs-on:", 1)[0])
        self.assertIn("check_markdown_links.py", fast)
        self.assertIn("tools/github", fast)
        self.assertIn("if: github.event_name == 'workflow_dispatch'", build)

    def test_governance_docs_mention_two_rulesets(self):
        text = (ROOT / "GOVERNANCE.md").read_text(encoding="utf-8")
        self.assertIn("two separate rulesets", text)
        self.assertIn("CI required", text)


if __name__ == "__main__":
    unittest.main()

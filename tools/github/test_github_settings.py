"""Validate the recorded governance snapshot; these tests do not query live GitHub."""
import json
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]


class GitHubSettingsTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.data = json.loads((ROOT / "docs/github-settings.json").read_text(encoding="utf-8"))

    def ruleset(self, name):
        matches = [r for r in self.data["rulesets"] if r["name"] == name]
        self.assertEqual(1, len(matches), name)
        return matches[0]

    def test_repository_and_security_settings(self):
        repo = self.data["repository"]
        self.assertEqual("public", repo["visibility"])
        self.assertEqual("main", repo["default_branch"])
        self.assertFalse(repo["allow_merge_commit"])
        for key in ["allow_squash_merge", "allow_rebase_merge", "allow_auto_merge",
                    "allow_update_branch"]:
            self.assertTrue(repo[key], key)
        self.assertIs(repo["delete_branch_on_merge"], False)
        for key in ["secret_scanning", "secret_scanning_push_protection", "dependabot_security_updates"]:
            self.assertEqual("enabled", repo["security_and_analysis"][key]["status"], key)
        self.assertTrue(self.data["private_vulnerability_reporting"]["enabled"])
        # Deliberate differences from texel: no Discussions, no environments, no formal releases yet.
        self.assertFalse(repo["has_discussions"])
        self.assertEqual([], self.data["environments"])
        self.assertFalse(self.data["immutable_releases"]["enabled"])

    def test_actions_permissions(self):
        self.assertTrue(self.data["actions"]["permissions"]["sha_pinning_required"])
        self.assertEqual(
            {"default_workflow_permissions": "read", "can_approve_pull_request_reviews": False},
            self.data["actions"]["workflow_permissions"],
        )

    def test_codeql_is_not_required(self):
        self.assertEqual("not_configured", self.data["codeql"]["state"])
        governance = self.ruleset("Default branch governance")
        rule_types = {r["type"] for r in governance["rules"]}
        self.assertNotIn("code_scanning", rule_types)

    def test_approvals_are_bypassable_only_for_org_admins(self):
        """审批与状态检查必须分属两个规则集。

        GitHub 不允许任何人批准自己的 PR，所以「作者一个人也能合」只能靠 bypass；
        而 bypass 会绕过所在规则集的全部规则——把审批和状态检查放一起，管理员就能
        连红灯 CI 一起合过去。因此审批规则集可被 OrganizationAdmin 绕过，且不含
        required_status_checks；状态检查规则集无任何 bypass。
        """
        approvals = self.ruleset("Default branch approvals")
        self.assertEqual("branch", approvals["target"])
        self.assertEqual("active", approvals["enforcement"])
        self.assertEqual({"ref_name": {"include": ["~DEFAULT_BRANCH"], "exclude": []}},
                         approvals["conditions"])
        self.assertEqual([{"actor_id": None, "actor_type": "OrganizationAdmin", "bypass_mode": "always"}],
                         approvals["bypass_actors"])
        rules = {r["type"]: r.get("parameters", {}) for r in approvals["rules"]}
        self.assertEqual({"pull_request", "copilot_code_review"}, set(rules))
        review = rules["pull_request"]
        self.assertEqual(1, review["required_approving_review_count"])
        for key in ["require_code_owner_review", "dismiss_stale_reviews_on_push",
                    "required_review_thread_resolution"]:
            self.assertTrue(review[key], key)
        self.assertFalse(review["require_last_push_approval"])
        self.assertEqual(["rebase", "squash"], sorted(review["allowed_merge_methods"]))
        self.assertTrue(rules["copilot_code_review"]["review_on_push"])
        # 状态检查不在这一个规则集里，否则会被 bypass 一并带走。
        self.assertNotIn("required_status_checks", rules)

    def test_governance_ruleset_has_no_bypass(self):
        governance = self.ruleset("Default branch governance")
        self.assertEqual("branch", governance["target"])
        self.assertEqual("active", governance["enforcement"])
        self.assertEqual({"ref_name": {"include": ["~DEFAULT_BRANCH"], "exclude": []}},
                         governance["conditions"])
        self.assertEqual([], governance["bypass_actors"])
        rules = {r["type"]: r.get("parameters", {}) for r in governance["rules"]}
        self.assertEqual({"deletion", "non_fast_forward", "required_status_checks"}, set(rules))
        checks = rules["required_status_checks"]
        self.assertTrue(checks["strict_required_status_checks_policy"])
        self.assertEqual([{"context": "CI required", "integration_id": 15368}],
                         checks["required_status_checks"])
        self.assertNotIn("code_scanning", rules)

    def test_version_tag_ruleset(self):
        tags = self.ruleset("Protect version tags")
        self.assertEqual("tag", tags["target"])
        self.assertEqual("active", tags["enforcement"])
        self.assertEqual({"ref_name": {"include": ["refs/tags/v*"], "exclude": []}},
                         tags["conditions"])
        self.assertEqual([], tags["bypass_actors"])
        self.assertEqual({"deletion", "non_fast_forward"}, {r["type"] for r in tags["rules"]})

    def test_deleted_rules_from_renamed_ruleset_moved_to_governance(self):
        approvals = self.ruleset("Default branch approvals")
        self.assertEqual({"copilot_code_review", "pull_request"},
                         {r["type"] for r in approvals["rules"]})
        names = {r["name"] for r in self.data["rulesets"]}
        self.assertEqual(3, len(names))
        self.assertNotIn("Copilot review for default branch", names)
        self.assertIn("Default branch approvals", self.data["existing_ruleset_names"])
        self.assertIn("Copilot review for default branch",
                      self.data["existing_ruleset_names"]["Default branch approvals"])


if __name__ == "__main__":
    unittest.main()

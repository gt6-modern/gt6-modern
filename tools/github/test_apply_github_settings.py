"""Behaviour tests for tools/github/apply_github_settings.py.

These tests drive the real planning/apply code against an in-memory fake of the
GitHub API (``gh`` monkeypatched), so no network or live repository is touched.
They prove:

* Dependabot security updates are enabled through the dedicated
  ``/automated-security-fixes`` endpoint, never through the repository PATCH
  body (which does not accept ``security_and_analysis.dependabot_security_updates``);
* repository PATCH only carries secret scanning / push protection;
* the pre-existing "Copilot review for default branch" ruleset is renamed in
  place to "Default branch approvals", and the two new rulesets are created;
* after applying, readback plans zero further actions (idempotent).
"""
import copy
import importlib.util
import json
import tempfile
import unittest
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MODULE_PATH = ROOT / "tools/github/apply_github_settings.py"


def load_module():
    spec = importlib.util.spec_from_file_location("apply_github_settings_under_test", MODULE_PATH)
    module = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(module)
    return module


DESIRED = json.loads((ROOT / "docs/github-settings.json").read_text(encoding="utf-8"))


def initial_live_state():
    """Simulate stale governance settings, including automatic head-branch deletion."""
    repo = {
        "allow_auto_merge": False,
        "allow_merge_commit": True,
        "allow_rebase_merge": True,
        "allow_squash_merge": True,
        "allow_update_branch": False,
        "default_branch": "main",
        "delete_branch_on_merge": True,
        "has_discussions": False,
        "has_wiki": False,
        "visibility": "public",
        "web_commit_signoff_required": False,
        "security_and_analysis": {
            "secret_scanning": {"status": "disabled"},
            "secret_scanning_push_protection": {"status": "disabled"},
            "dependabot_security_updates": {"status": "disabled"},
        },
    }
    return {
        "repo": repo,
        "actions_permissions": {"allowed_actions": "all", "enabled": True, "sha_pinning_required": False},
        "actions_workflow_permissions": {
            "can_approve_pull_request_reviews": False,
            "default_workflow_permissions": "read",
        },
        "private_vulnerability_reporting": {"enabled": False},
        "automated_security_fixes": {"enabled": False},
        "rulesets": [
            {
                "id": 24245684,
                "name": "Copilot review for default branch",
                "target": "branch",
                "enforcement": "active",
                "conditions": {"ref_name": {"include": ["~DEFAULT_BRANCH"], "exclude": []}},
                "bypass_actors": [],
                "rules": [
                    {"type": "deletion"},
                    {"type": "non_fast_forward"},
                    {"type": "copilot_code_review", "parameters": {"review_on_push": False, "review_draft_pull_requests": True}},
                ],
            }
        ],
    }


class FakeGitHub:
    def __init__(self, state):
        self.state = copy.deepcopy(state)
        self.calls = []
        self.next_id = 90000001

    def __call__(self, method, path, body=None, allow_404=False):
        self.calls.append((method, path, copy.deepcopy(body)))
        st = self.state
        if path == "repos/gt6-modern/gt6-modern":
            if method == "GET":
                return copy.deepcopy(st["repo"])
            if method == "PATCH":
                for k, v in body.items():
                    if k == "security_and_analysis":
                        for sk, sv in v.items():
                            st["repo"]["security_and_analysis"].setdefault(sk, {}).update(sv)
                    else:
                        st["repo"][k] = v
                return copy.deepcopy(st["repo"])
        if path.endswith("/actions/permissions"):
            if method == "GET":
                return copy.deepcopy(st["actions_permissions"])
            st["actions_permissions"].update(body)
            return copy.deepcopy(st["actions_permissions"])
        if path.endswith("/actions/permissions/workflow"):
            if method == "GET":
                return copy.deepcopy(st["actions_workflow_permissions"])
            st["actions_workflow_permissions"].update(body)
            return copy.deepcopy(st["actions_workflow_permissions"])
        if path.endswith("/private-vulnerability-reporting"):
            if method == "GET":
                return copy.deepcopy(st["private_vulnerability_reporting"])
            st["private_vulnerability_reporting"].update(body)
            return copy.deepcopy(st["private_vulnerability_reporting"])
        if path.endswith("/automated-security-fixes"):
            if method == "GET":
                return copy.deepcopy(st["automated_security_fixes"])
            st["automated_security_fixes"].update(body)
            return copy.deepcopy(st["automated_security_fixes"])
        if path.endswith("/rulesets"):
            if method == "GET":
                return [{"id": r["id"], "name": r["name"]} for r in st["rulesets"]]
            if method == "POST":
                new = copy.deepcopy(body)
                new["id"] = self.next_id
                self.next_id += 1
                st["rulesets"].append(new)
                return copy.deepcopy(new)
        if "/rulesets/" in path:
            rid = int(path.rsplit("/", 1)[1])
            if method == "GET":
                for r in st["rulesets"]:
                    if r["id"] == rid:
                        return copy.deepcopy(r)
                return None
            if method == "PUT":
                for i, r in enumerate(st["rulesets"]):
                    if r["id"] == rid:
                        new = copy.deepcopy(body)
                        new["id"] = rid
                        st["rulesets"][i] = new
                        return copy.deepcopy(new)
        raise AssertionError(f"unexpected call {method} {path} {body}")


class ApplyGithubSettingsTest(unittest.TestCase):
    def test_dependabot_uses_dedicated_endpoint_not_repository_patch(self):
        mod = load_module()
        fake = FakeGitHub(initial_live_state())
        mod.gh = fake
        desired = copy.deepcopy(DESIRED)

        # Replace the initial stale ruleset by a converged live copy later; first check plan kinds.
        actions = mod.plan(desired, fake.state)
        kinds = [k for k, _ in actions]
        self.assertIn("put_dependabot_security_updates", kinds)
        self.assertIn("patch_security", kinds)

        # Apply only the security/dependabot slice through the real apply() with a temp backup dir.
        with tempfile.TemporaryDirectory() as tmp:
            mod.BACKUP_DIR = Path(tmp) / "backups"
            mod.apply(desired, fake.state, actions)

        patch_calls = [call for call in fake.calls if call[0] == "PATCH" and call[1].endswith("repos/gt6-modern/gt6-modern")]
        self.assertEqual(1, len(patch_calls))
        patch_body = patch_calls[0][2]
        sec = patch_body.get("security_and_analysis", {})
        # repository PATCH must never carry dependabot_security_updates
        self.assertNotIn("dependabot_security_updates", json.dumps(patch_body))
        self.assertEqual({"status": "enabled"}, sec["secret_scanning"])
        self.assertEqual({"status": "enabled"}, sec["secret_scanning_push_protection"])
        self.assertTrue(patch_body.get("allow_update_branch"))
        self.assertFalse(patch_body.get("allow_merge_commit", True))
        self.assertIs(patch_body["delete_branch_on_merge"], False)
        # Dependabot goes through its own endpoint with {"enabled": true}
        dependabot_calls = [call for call in fake.calls if call[1].endswith("/automated-security-fixes")]
        self.assertEqual(1, len(dependabot_calls))
        self.assertEqual("PUT", dependabot_calls[0][0])
        self.assertEqual({"enabled": True}, dependabot_calls[0][2])
        self.assertTrue(fake.state["automated_security_fixes"]["enabled"])
        # The readback of Dependabot comes from its own endpoint, not from the repo PATCH response.
        self.assertTrue(mod.read_state(desired)["automated_security_fixes"]["enabled"])
        self.assertNotIn("put_dependabot_security_updates", [k for k, _ in mod.plan(desired, mod.read_state(desired))])

    def test_rulesets_rename_in_place_create_new_and_converge(self):
        mod = load_module()
        fake = FakeGitHub(initial_live_state())
        mod.gh = fake
        desired = copy.deepcopy(DESIRED)
        actions = mod.plan(desired, fake.state)
        with tempfile.TemporaryDirectory() as tmp:
            mod.BACKUP_DIR = Path(tmp) / "backups"
            mod.apply(desired, fake.state, actions)
            backup = list((Path(tmp) / "backups").rglob("state.json"))
            self.assertEqual(1, len(backup))
            self.assertEqual(24245684, json.loads(backup[0].read_text(encoding="utf-8"))["rulesets"][0]["id"])
        names = {r["name"]: r["id"] for r in fake.state["rulesets"]}
        self.assertEqual({"Default branch approvals", "Default branch governance", "Protect version tags"}, set(names))
        self.assertEqual(24245684, names["Default branch approvals"], "pre-existing ruleset is renamed in place")
        approvals = next(r for r in fake.state["rulesets"] if r["name"] == "Default branch approvals")
        self.assertEqual({"copilot_code_review", "pull_request"}, {r["type"] for r in approvals["rules"]})
        self.assertTrue(any(r["type"] == "pull_request" for r in approvals["rules"]))
        governance = next(r for r in fake.state["rulesets"] if r["name"] == "Default branch governance")
        self.assertEqual([], governance["bypass_actors"])
        checks = next(r for r in governance["rules"] if r["type"] == "required_status_checks")["parameters"]
        self.assertEqual([{"context": "CI required", "integration_id": 15368}], checks["required_status_checks"])

        # Idempotent: a fresh planning pass against the fake readback finds nothing to do.
        remaining = mod.plan(desired, mod.read_state(desired))
        self.assertEqual([], remaining)
        # And a second apply issues zero mutating calls.
        before = len(fake.calls)
        mod.apply(desired, fake.state, remaining)
        mutating = [c for c in fake.calls[before:] if c[0] != "GET"]
        self.assertEqual([], mutating)

    def test_plan_is_empty_when_live_already_matches_desired(self):
        mod = load_module()
        fake = FakeGitHub(initial_live_state())
        mod.gh = fake
        desired = copy.deepcopy(DESIRED)
        actions = mod.plan(desired, fake.state)
        with tempfile.TemporaryDirectory() as tmp:
            mod.BACKUP_DIR = Path(tmp) / "backups"
            mod.apply(desired, fake.state, actions)
        converged = mod.read_state(desired)
        self.assertEqual([], mod.plan(desired, converged))

    def test_dependabot_disabled_in_desired_turns_it_off_again(self):
        mod = load_module()
        state = initial_live_state()
        state["automated_security_fixes"]["enabled"] = True
        state["repo"]["security_and_analysis"]["secret_scanning"]["status"] = "enabled"
        state["repo"]["security_and_analysis"]["secret_scanning_push_protection"]["status"] = "enabled"
        desired = copy.deepcopy(DESIRED)
        desired["repository"]["security_and_analysis"]["dependabot_security_updates"]["status"] = "disabled"
        actions = mod.plan(desired, state)
        self.assertIn(("put_dependabot_security_updates", "enabled: True -> False"), actions)


if __name__ == "__main__":
    unittest.main()

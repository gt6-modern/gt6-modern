#!/usr/bin/env python3
"""Converge GitHub repository governance settings to docs/github-settings.json.

Default mode is a dry run that prints the planned differences and writes
nothing.  ``--apply`` saves a complete backup of the current state under
``.local/github-backups/<UTC timestamp>/`` before changing anything, then
applies repository options, Actions permissions, security settings and the
rulesets declared in the snapshot. Dependabot security updates use their own
endpoint (``/automated-security-fixes``), because the repository PATCH endpoint
does not accept ``dependabot_security_updates``. ``--check`` only compares.

Requires the authenticated GitHub CLI (``gh``) with admin permission on the
repository.  The script only PATCHes/PUTs declared settings and creates or
updates rulesets by name; it never deletes branches, environments or rulesets.

Usage::

    python tools/github/apply_github_settings.py           # dry run
    python tools/github/apply_github_settings.py --apply   # converge
    python tools/github/apply_github_settings.py --check   # verify readback
"""
from __future__ import annotations

import argparse
import copy
import datetime as dt
import json
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
SNAPSHOT = ROOT / "docs" / "github-settings.json"
BACKUP_DIR = ROOT / ".local" / "github-backups"
REPO = "gt6-modern/gt6-modern"
OWNER, NAME = REPO.split("/")

REPO_KEYS = [
    "allow_auto_merge", "allow_merge_commit", "allow_rebase_merge",
    "allow_squash_merge", "allow_update_branch", "default_branch",
    "delete_branch_on_merge", "has_discussions", "has_wiki", "visibility",
    "web_commit_signoff_required",
]
# Repository PATCH accepts only these security_and_analysis keys. Dependabot
# security updates are configured through /automated-security-fixes instead.
SECURITY_KEYS = ["secret_scanning", "secret_scanning_push_protection"]


def gh(method: str, path: str, body: dict | None = None, allow_404: bool = False):
    cmd = ["gh", "api", "-X", method, path]
    if body is not None:
        cmd += ["--input", "-"]
    proc = subprocess.run(cmd, input=None if body is None else json.dumps(body),
                          text=True, capture_output=True, encoding="utf-8")
    if proc.returncode != 0:
        if allow_404 and ("HTTP 404" in proc.stderr or "Not Found" in proc.stderr):
            return None
        raise SystemExit(f"gh api {method} {path} failed:\n{proc.stderr.strip()}")
    out = proc.stdout.strip()
    return json.loads(out) if out else None


def read_state(desired: dict) -> dict:
    repo = gh("GET", f"repos/{REPO}")
    perms = gh("GET", f"repos/{REPO}/actions/permissions")
    wf = gh("GET", f"repos/{REPO}/actions/permissions/workflow")
    pvr = gh("GET", f"repos/{REPO}/private-vulnerability-reporting", allow_404=True)
    dependabot = gh("GET", f"repos/{REPO}/automated-security-fixes", allow_404=True) or {"enabled": False}
    listed = gh("GET", f"repos/{REPO}/rulesets") or []
    rulesets = []
    for item in listed:
        detail = gh("GET", f"repos/{REPO}/rulesets/{item['id']}")
        rulesets.append(detail)
    return {
        "repo": repo,
        "actions_permissions": perms,
        "actions_workflow_permissions": wf,
        "private_vulnerability_reporting": pvr or {"enabled": False},
        "automated_security_fixes": {"enabled": bool(dependabot.get("enabled", False))},
        "rulesets": rulesets,
    }


def normalize_ruleset(rs: dict) -> dict:
    rules = []
    for rule in rs.get("rules", []):
        rules.append({"type": rule["type"], "parameters": rule.get("parameters", {}) or {}})
    rules.sort(key=lambda r: r["type"])
    bypass = []
    for b in rs.get("bypass_actors", []) or []:
        entry = {"actor_type": b.get("actor_type"), "bypass_mode": b.get("bypass_mode")}
        if b.get("actor_id") is not None:
            entry["actor_id"] = b.get("actor_id")
        bypass.append(entry)
    bypass.sort(key=lambda b: (b["actor_type"] or "", b["bypass_mode"] or ""))
    cond = rs.get("conditions", {}).get("ref_name", {})
    return {
        "name": rs["name"], "target": rs["target"], "enforcement": rs.get("enforcement"),
        "conditions": {"ref_name": {"include": sorted(cond.get("include", [])),
                                    "exclude": sorted(cond.get("exclude", []))}},
        "bypass_actors": bypass, "rules": rules,
    }


def desired_ruleset(rs: dict) -> dict:
    wanted = copy.deepcopy(rs)
    for b in wanted.get("bypass_actors", []):
        if b.get("actor_id") is None:
            b.pop("actor_id", None)
    return normalize_ruleset(wanted)


def ruleset_matches(live: dict, wanted: dict) -> bool:
    live_n = normalize_ruleset(live)
    want_n = desired_ruleset(wanted)
    if {k: live_n[k] for k in ("name", "target", "enforcement", "conditions", "bypass_actors")} != \
       {k: want_n[k] for k in ("name", "target", "enforcement", "conditions", "bypass_actors")}:
        return False
    if len(live_n["rules"]) != len(want_n["rules"]):
        return False
    live_rules = {r["type"]: r["parameters"] for r in live_n["rules"]}
    want_rules = {r["type"]: r["parameters"] for r in want_n["rules"]}
    if set(live_rules) != set(want_rules):
        return False
    for rtype, wp in want_rules.items():
        lp = live_rules[rtype]
        for key, value in wp.items():
            if key in ("allowed_merge_methods", "required_status_checks"):
                lv = lp.get(key)
                if key == "allowed_merge_methods":
                    if sorted(lv or []) != sorted(value):
                        return False
                else:
                    norm = lambda arr: sorted((c.get("context"), c.get("integration_id")) for c in (arr or []))
                    if norm(lv) != norm(value):
                        return False
            elif lp.get(key) != value:
                return False
    return True


def plan(desired: dict, live: dict) -> list[tuple[str, str]]:
    actions: list[tuple[str, str]] = []
    repo = live["repo"]
    for key in REPO_KEYS:
        if key in desired["repository"] and repo.get(key) != desired["repository"][key]:
            actions.append(("patch_repo", f"{key}: {repo.get(key)!r} -> {desired['repository'][key]!r}"))
    for key in SECURITY_KEYS:
        want = desired["repository"]["security_and_analysis"][key]["status"]
        have = (repo.get("security_and_analysis", {}).get(key) or {}).get("status")
        if have != want:
            actions.append(("patch_security", f"{key}: {have!r} -> {want!r}"))
    want_dependabot = desired["repository"]["security_and_analysis"]["dependabot_security_updates"]["status"] == "enabled"
    have_dependabot = live.get("automated_security_fixes", {}).get("enabled", False)
    if have_dependabot != want_dependabot:
        actions.append(("put_dependabot_security_updates",
                        f"enabled: {have_dependabot!r} -> {want_dependabot!r}"))
    for key in ("allowed_actions", "enabled", "sha_pinning_required"):
        have = live["actions_permissions"].get(key)
        want = desired["actions"]["permissions"][key]
        if have != want:
            actions.append(("put_actions", f"{key}: {have!r} -> {want!r}"))
    for key, want in desired["actions"]["workflow_permissions"].items():
        have = live["actions_workflow_permissions"].get(key)
        if have != want:
            actions.append(("put_workflow_perms", f"{key}: {have!r} -> {want!r}"))
    pvr = live["private_vulnerability_reporting"].get("enabled", False)
    if pvr != desired["private_vulnerability_reporting"]["enabled"]:
        actions.append(("put_pvr", f"enabled: {pvr} -> {desired['private_vulnerability_reporting']['enabled']}"))
    live_by_name = {r["name"]: r for r in live["rulesets"]}
    # The pre-existing ruleset is renamed in place so its ID and history survive.
    rename_from = None
    for old_name in desired.get("existing_ruleset_names", {}):
        if old_name in live_by_name and old_name not in {r["name"] for r in desired["rulesets"]}:
            rename_from = old_name
    # existing_ruleset_names maps the target name -> note naming the old ruleset.
    legacy_to_new = {}
    for new_name, note in desired.get("existing_ruleset_names", {}).items():
        for old_name in live_by_name:
            if old_name != new_name and old_name in str(note) and new_name not in live_by_name:
                legacy_to_new[new_name] = old_name
    for want in desired["rulesets"]:
        name = want["name"]
        current = live_by_name.get(name)
        if current is None and name in legacy_to_new:
            old_name = legacy_to_new[name]
            actions.append(("put_ruleset", f"rename {old_name} (id {live_by_name[old_name]['id']}) -> {name}"))
            current = None
        elif current is None:
            actions.append(("post_ruleset", name))
        elif not ruleset_matches(current, want):
            actions.append(("put_ruleset", f"{name} (id {current['id']})"))
    return actions


def ruleset_body(desired_rs: dict) -> dict:
    body = {
        "name": desired_rs["name"], "target": desired_rs["target"],
        "enforcement": desired_rs["enforcement"], "conditions": desired_rs["conditions"],
        "bypass_actors": desired_rs["bypass_actors"], "rules": desired_rs["rules"],
    }
    return body


def apply(desired: dict, live: dict, actions: list[tuple[str, str]]) -> None:
    stamp = dt.datetime.now(dt.timezone.utc).strftime("%Y%m%dT%H%M%SZ")
    backup = BACKUP_DIR / stamp
    backup.mkdir(parents=True, exist_ok=True)
    (backup / "state.json").write_text(json.dumps(live, indent=2, sort_keys=True), encoding="utf-8")
    print(f"backup saved: {backup}")
    kinds = {k for k, _ in actions}
    if "patch_repo" in kinds or "patch_security" in kinds:
        body = {}
        for key in REPO_KEYS:
            if key in desired["repository"] and live["repo"].get(key) != desired["repository"][key]:
                body[key] = desired["repository"][key]
        sec = {k: desired["repository"]["security_and_analysis"][k] for k in SECURITY_KEYS
               if (live["repo"].get("security_and_analysis", {}).get(k) or {}).get("status") != desired["repository"]["security_and_analysis"][k]["status"]}
        if sec:
            body["security_and_analysis"] = sec
        if body:
            gh("PATCH", f"repos/{REPO}", body)
            print("updated repository settings:", ", ".join(sorted(body)))
    if "put_dependabot_security_updates" in kinds:
        want = desired["repository"]["security_and_analysis"]["dependabot_security_updates"]["status"] == "enabled"
        gh("PUT", f"repos/{REPO}/automated-security-fixes", {"enabled": want})
        print("updated Dependabot security updates (automated-security-fixes)")
    if "put_actions" in kinds:
        gh("PUT", f"repos/{REPO}/actions/permissions", desired["actions"]["permissions"])
        print("updated Actions permissions")
    if "put_workflow_perms" in kinds:
        gh("PUT", f"repos/{REPO}/actions/permissions/workflow", desired["actions"]["workflow_permissions"])
        print("updated Actions workflow permissions")
    if "put_pvr" in kinds:
        gh("PUT", f"repos/{REPO}/private-vulnerability-reporting", {"enabled": desired["private_vulnerability_reporting"]["enabled"]})
        print("updated private vulnerability reporting")
    live_by_name = {r["name"]: r for r in live["rulesets"]}
    for want in desired["rulesets"]:
        name = want["name"]
        current = live_by_name.get(name)
        if current is not None:
            if not ruleset_matches(current, want):
                gh("PUT", f"repos/{REPO}/rulesets/{current['id']}", ruleset_body(want))
                print("updated ruleset:", name)
        else:
            old_name = None
            for new_name, note in desired.get("existing_ruleset_names", {}).items():
                if new_name != name:
                    continue
                for candidate in live_by_name:
                    if candidate != name and candidate in str(note):
                        old_name = candidate
                        break
            if old_name:
                rs_id = live_by_name[old_name]["id"]
                gh("PUT", f"repos/{REPO}/rulesets/{rs_id}", ruleset_body(want))
                print(f"updated and renamed ruleset {old_name} (id {rs_id}) -> {name}")
            else:
                gh("POST", f"repos/{REPO}/rulesets", ruleset_body(want))
                print("created ruleset:", name)


def main() -> int:
    ap = argparse.ArgumentParser()
    g = ap.add_mutually_exclusive_group()
    g.add_argument("--apply", action="store_true")
    g.add_argument("--check", action="store_true")
    args = ap.parse_args()
    desired = json.loads(SNAPSHOT.read_text(encoding="utf-8"))
    live = read_state(desired)
    pending = plan(desired, live)
    if not pending:
        print("in sync with docs/github-settings.json")
        return 0
    print(f"planned changes ({len(pending)}):")
    for kind, detail in pending:
        print(f"  {kind}: {detail}")
    if args.apply:
        apply(desired, live, pending)
        remaining = plan(desired, read_state(desired))
        if remaining:
            print("WARNING: readback still differs:")
            for kind, detail in remaining:
                print(f"  {kind}: {detail}")
            return 1
        print("readback matches docs/github-settings.json")
    elif args.check:
        return 1
    else:
        print("dry run only; re-run with --apply to change settings")
    return 0


if __name__ == "__main__":
    sys.exit(main())

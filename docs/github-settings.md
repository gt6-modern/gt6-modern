# GitHub settings and merge rules

This document defines the merge rules, governance configuration and rollout
procedure for `gt6-modern/gt6-modern`, adapted from the sibling repository
`gt6-modern/texel`. The normalized desired configuration lives in
[`docs/github-settings.json`](github-settings.json) and is checked offline by
[`tools/github/test_github_settings.py`](../tools/github/test_github_settings.py).
Those tests validate the declared snapshot, not live GitHub drift.

Live state is read and changed with `gh api`; pre-change JSON is always saved
outside the repository before any write.

## Current state before rollout (read back on 2026-12-22)

| Setting | Before | Target |
| --- | --- | --- |
| `allow_merge_commit` | `true` | **`false`** |
| `allow_squash_merge` / `allow_rebase_merge` | `true` / `true` | `true` / `true` |
| `allow_auto_merge` / `allow_update_branch` | `false` / `false` | **`true`** / **`true`** |
| `delete_branch_on_merge` | `false` | **`false`** |
| Default-branch rulesets | `Copilot review for default branch` (id 24245684): `deletion`, `non_fast_forward`, `copilot_code_review` | Three rulesets, see below |
| `actions` token | `read`, cannot approve PR reviews | unchanged |
| `sha_pinning_required` | `false` | **`true`** |
| secret scanning / push protection / Dependabot security updates | `disabled` / `disabled` / `disabled` | **enabled** (repository PATCH enables secret scanning and push protection only; Dependabot security updates are enabled via the dedicated `PUT /repos/{owner}/{repo}/automated-security-fixes` endpoint) |
| private vulnerability reporting | not enabled | **enabled** |
| Environments / Discussions / releases | none / disabled / none | not introduced (see snapshot `reason` fields) |

The target disables automatic head-branch deletion repository-wide so
long-lived package branches (`agent/<owner>/<Bxx-name>`) survive batch PR merges
and can be synced with `main` for the next batch. Delete obsolete short-lived
branches manually.

## Two rulesets for the default branch

| Ruleset | Rules | Bypass actors |
| --- | --- | --- |
| `Default branch approvals` | `pull_request` (1 approving review, CODEOWNER review required, stale approvals dismissed on push, conversations resolved, allowed methods `squash` and `rebase`), existing `copilot_code_review` rule kept with `review_on_push: true` | `OrganizationAdmin`, `bypass_mode: always` |
| `Default branch governance` | `deletion`, `non_fast_forward`, `required_status_checks` (`CI required`, integration id `15368`, strict policy `true`) | **none** |
| `Protect version tags` (target `tag`) | `deletion`, `non_fast_forward` for `refs/tags/v*` | none |

Why split: GitHub never lets an author approve their own pull request, so a
single maintainer can only merge their own PR if an administrator bypass is
allowed. A bypass applies to **every rule in its own ruleset**; if approvals
and required checks shared one ruleset, an administrator could also merge red
CI. With the split, an organization administrator can bypass only the approval
requirement, while `CI required` blocks everybody, administrators included.
Copilot review moves into the approval ruleset so pushes are re-reviewed there;
the governance ruleset stays free of bypass actors and contains no
`code_scanning` rule (CodeQL is not required).

`CI required` is produced by the `required` job in
[`.github/workflows/ci.yml`](../.github/workflows/ci.yml): it needs only the
`fast` lane, runs even when that dependency failed (`if: always()`), and exits
non-zero unless every dependency result is `success`. `fast` runs on
`pull_request`, on `push` to package/sub-task branches under `agent/**`, and on
`workflow_dispatch`. The full `build` job (`Java 21 /
Gradle`, about 45 minutes) stays manual via `workflow_dispatch` and is **not**
part of `CI required`, so the merge gate stays fast and predictable; run it on
demand for release validation or full-build changes. All external actions are
pinned to full commit SHAs.

The workflow has **no `paths` / `paths-ignore` filter** on `pull_request`: a
path filter would skip the entire workflow for excluded changes (previously
`!**/*.pxl`), so no `CI required` check would be created and a strict required
check would block that PR indefinitely. The workflow always triggers; whether a
job runs is decided inside the workflow (`fast` always, `build` only for
`workflow_dispatch`).

## Applying the settings

Rollout order matters: the `required` / `CI required` job and the SHA pins must
be on `main` **before** the `Default branch governance` ruleset is activated.
Otherwise every pull request is blocked waiting for a check that never appears.

```console
# 1. Dry run (default): prints the planned changes, writes nothing.
python tools/github/apply_github_settings.py

# 2. Apply: backs up complete current JSON to .local/github-backups/<timestamp>/
#    then converges repository options, rulesets, Actions, security settings and
#    Dependabot security updates (dedicated automated-security-fixes endpoint).
python tools/github/apply_github_settings.py --apply

# 3. Read back and confirm.
python tools/github/apply_github_settings.py --check
gh api repos/gt6-modern/gt6-modern --jq '{allow_merge_commit,allow_squash_merge,allow_rebase_merge,allow_auto_merge,allow_update_branch,delete_branch_on_merge}'
gh api repos/gt6-modern/gt6-modern/rulesets --jq '.[] | "\(.id) \(.name) \(.enforcement)"'
```

The script is idempotent: a second `--apply` makes no change. It never
deletes repositories, branches, rulesets or environments; it only PATCHes or
PUTs the declared settings and renames the existing ruleset in place.

### Rollback

1. Stop applying. Restore from `.local/github-backups/<timestamp>/`:
   - repository options: `PATCH /repos/{owner}/{repo}` with `allow_merge_commit`, `allow_auto_merge`, `allow_update_branch`, `delete_branch_on_merge` and security settings as originally returned;
   - rulesets: `PUT /repos/{owner}/{repo}/rulesets/{id}` with the saved body for the renamed ruleset, and `DELETE` the two rulesets this rollout created (`Default branch governance`, `Protect version tags`);
   - Actions: `PUT /repos/{owner}/{repo}/actions/permissions` and `/actions/permissions/workflow` with the saved bodies;
   - Dependabot security updates: `PUT /repos/{owner}/{repo}/automated-security-fixes` with `{"enabled": false}` if it was originally disabled.
2. Emergency recovery of a blocked required check: an administrator saves both
   default-branch rulesets, removes only the blocking rule from `Default branch
   governance`, keeps all approval/deletion/force-push rules active, merges the
   repair through a reviewed PR, then restores the saved rule (including
   integration id 15368 and strict policy) and compares every field. Never move
   rules between the two rulesets: the governance ruleset must stay bypass-free.
3. Record every relaxation and restoration in the pull request or an incident
   note.

## Differences from texel

- `main` is the default branch (texel uses `master`).
- No release workflow exists yet, so there are no environments, immutable
  releases or release reviewers; version tag protection is still configured for
  future `v*` tags.
- Discussions stays disabled; support points at the structured issue forms.
- CodeQL default setup and CodeQL code-scanning requirement are not part of this
  rollout; the repository's Java/Gradle build and many Python scripts need a
  separate evaluation.
- `require_extra_approval_for_unattributed_changes` is not configured: the
  pre-existing Copilot rule is preserved as-is apart from `review_on_push`.

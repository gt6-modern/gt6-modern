# Governance

GT6 Modern is maintained by the GT6 Modern organization. Decisions are made in
public issues and pull requests whenever confidentiality does not require
otherwise. The Owner-approved delivery plan in
[`docs/plans/PROJECT-DELIVERY-2026-10-03.md`](docs/plans/PROJECT-DELIVERY-2026-10-03.md)
and the current claim board in [`docs/coordination/CLAIMS.md`](docs/coordination/CLAIMS.md)
govern implementation scope; this file governs how changes reach `main`.

Default-branch changes require a pull request, all required checks, resolved
review conversations and **one approval, which must be from a CODEOWNER**. Both
maintainers are owners of the whole repository. The author's own approval
cannot count, so every merge requires the other maintainer's participation.
Required status checks must run against an up-to-date base; updating a branch
dismisses stale reviews and may require another approval. Squash and Rebase
are supported; merge commits are disabled. No routine ruleset bypass is
configured for status checks.

Approval and status checks are enforced by **two separate rulesets** on the
default branch. The approvals ruleset allows an organization administrator to
bypass it, so a maintainer can merge their own pull request when no other
CODEOWNER is available to approve. The governance ruleset has no bypass actors:
`CI required`, conversation resolution, branch deletion and force-push
protection apply to everyone, administrators included. The exact settings,
rationale and recovery procedures are in
[`docs/github-settings.md`](docs/github-settings.md).

## Recovering a blocked required check

If workflow syntax, an Action pinning policy, or a missing check prevents a
required check from appearing, an administrator must repair the ruleset. Save
its complete current JSON first, record the incident, and temporarily remove
only the blocking `required_status_checks` rule. Keep PR, approval,
conversation, deletion and force-push protection active. Removing
`required_status_checks` also removes its strict/up-to-date-base requirement.

Merge the repair through a reviewed PR, confirm real checks, restore the saved
rule including integration ID and strict policy, and compare the complete rule
fields.

## Changing these rules

Governance settings are declared in
[`docs/github-settings.json`](docs/github-settings.json) and applied with
`tools/github/apply_github_settings.py`. Any change to a ruleset, merge option
or security setting is a reviewed PR that updates the snapshot, passes the
offline tests in `tools/github/`, and is applied with a recorded API readback.

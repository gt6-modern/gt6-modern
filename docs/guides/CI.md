# Continuous integration

The GitHub Actions workflow in `.github/workflows/ci.yml` protects the modern
build baseline. The fast lane runs on every pull request (`pull_request`, no
path filter: the workflow always triggers so `CI required` is always created),
on pushes to package/sub-task branches under `agent/**`, and on manual
`workflow_dispatch`. A third job, `required` (`CI required`), aggregates
**only** the fast lane into the single status check required by the
default-branch governance ruleset ([`../github-settings.md`](../github-settings.md)).
The full build stays manual. The wrapper JAR is pinned and verified by SHA256
instead of Gradle's automatic wrapper validation.

## Jobs

| Job | Name | Trigger | Scope |
| --- | --- | --- | --- |
| `fast` | L1 fast lane / pure Java | `pull_request`, `push` to `agent/**`, `workflow_dispatch` | governance snapshot/application tests, docs link check (including migration-map targets and per-directory READMEs), core architecture guard and domain tests, migration/localization tool tests |
| `required` | CI required | always, `needs: [fast]` | fails unless the fast lane result is `success`; this alone is the merge gate |
| `build` | Java 21 / Gradle | `workflow_dispatch` only (manual, not required) | full `./gradlew build :migration-tools:verifyGeneratedArtifacts`, repository attribute and worldgen audit driver checks, raw JUnit XML artifact |

The `CI required` merge gate covers only the fast lane (a few minutes), not
the roughly 45-minute full build. Package integration branches under `agent/**`
run the fast lane on push and on their pull requests as candidate evidence;
they do not replace the required check against an up-to-date `main` on the
integration PR. Run the full build on demand for release validation, generator
or dependency changes, and before claiming a complete package acceptance;
record its result separately. If the policy ever changes, update
`.github/workflows/ci.yml`, `docs/github-settings.json`, `tools/github/` and
this guide together.

Generated artifacts that embed their own location are regenerated together
with the tools that read them, and they live in the maintained evidence area
`docs/evidence/` (not in the frozen archive): `node qa/derive-visual-families.js`
rewrites `docs/evidence/screenshots/visual-families-manifest.json` (its `policy`
text embeds the `docs/evidence/screenshots/` path, and
`VisualFamiliesManifestTest` checks byte-exact freshness); the PXL tables under
`docs/evidence/data/` do not embed their own path and only the reader constants
moved; `qa/run-visual-qa.sh` publishes family PNGs and the capture attestation
into `docs/evidence/screenshots/`. See [`../evidence/README.md`](../evidence/README.md).
The archive keeps only static historical reports and data.

## Environment

- GitHub-hosted Ubuntu 24.04 runner.
- Eclipse Temurin Java 21.
- Checked-in Gradle wrapper.
- Git is required. CI reports its version and verifies checkout attributes
  before Java/Gradle setup.
- The initial checkout uses `submodules: false`; a separate step verifies the
  `legacy-reference` gitlink and checks out the read-only source at
  `3703e40308c8c030763fd6297dea8b210d2a77b1` with LF line endings. It never runs
  legacy builds or scripts. Local source-dependent tasks and tests may skip
  when the source tree is absent (D129); a present but invalid source tree must
  not be hidden by availability guards. CI requires the pinned source.
- Read-only repository token permissions.
- Gradle's basic GitHub Actions cache provider; the checked-in wrapper JAR is
  verified by a SHA256 pin step instead of automatic wrapper validation.

The actions selected during T003 are pinned to full commit SHAs with the major
version kept as a trailing comment:

- `actions/checkout@d23441a48e516b6c34aea4fa41551a30e30af803 # v6`
- `actions/setup-java@b6effb05e454b25005698d916606bdc6ffcbf961 # v5`
- `gradle/actions/setup-gradle@e8fca55a592a1b6a1217db26eec54c8faaf5aceb # v6`

The same pins are used by `.github/workflows/b02-native-acceptance.yml`, and
`tools/github/test_governance_files.py` fails if any external `uses:` is not a
40-character commit SHA. Do not silently change these versions during
unrelated tasks.

## Required commands

`fast` runs:

```bash
python3 -m unittest discover -s tools/github -p "test_*.py"
python3 tools/docs/check_markdown_links.py
./gradlew --configure-on-demand :core:check :core:test :migration-tools:test :localization-tools:test --stacktrace
```

The governance tests are offline (`tools/github/test_apply_github_settings.py`
drives the settings application logic against a stubbed `gh`); they validate
the declared snapshot, action pins, README coverage, migration-map targets,
required-check aggregation and the readiness of the workflow — they never query
live GitHub.

`build` runs:

```bash
bash qa/test-repository-attributes.sh
bash qa/test-worldgen-audit-driver-contract.sh
./gradlew build :migration-tools:verifyGeneratedArtifacts --stacktrace
```

`build` depends on `check`, which runs `test` for each module. The module task
paths are `:core:test`, `:neoforge:test`, `:migration-tools:test`, and
`:localization-tools:test`. The tools modules live under `tools/migration` and
`tools/localization`.

Local acceptance also runs with the complete pinned legacy checkout
(`3703e40308c8c030763fd6297dea8b210d2a77b1`), so source-dependent checks execute
instead of skipping. Report both the module denominator and the legacy-source
availability with any test count; only a run with the complete verified pinned
source can support a claim that all legacy-derived checks executed.

## Merge gate

Repository merge options disable merge commits and enable squash, rebase,
auto-merge and update-branch; automatic branch deletion on merge stays
disabled so long-lived `agent/**` package branches survive batch PR merges.
The default branch has two rulesets: approvals (one non-author CODEOWNER review, stale-review
dismissal, conversation resolution; `OrganizationAdmin` bypass allowed) and
governance (deletion, non-fast-forward and required status check
`CI required` with strict up-to-date base; **no bypass**). Exact values, the
rationale for the split, the application script and the rollback procedure are
in [`../github-settings.md`](../github-settings.md).

## Asset checkout and digest contract

`.gitattributes` pins `.mcmeta` text to LF and marks PNG, OGG, WAV, DDS and JAR
files as binary. `bash qa/test-repository-attributes.sh` checks the attributes
and exercises add/checkout in isolated temporary repositories under
`core.autocrlf=false`, `true` and `input`, without rewriting repository assets.
Do not use repository-wide renormalization to apply this change.

Working-tree digests describe the actual checkout or generated output being
checked. They do not establish legacy provenance: committed legacy ledger
fingerprints must use pinned Git blob bytes, as documented by
`LegacyGitBlobDigests` (D165), independent of checkout line endings. The shared
digest-helper consolidation in #279 is separate from this checkout contract.

Record a GitHub-hosted green result only for an actual successful workflow
run on its exact commit. Local builder results and a manually dispatchable
workflow definition are not substitutes for that execution evidence.

# Continuous integration

The GitHub Actions workflow in `.github/workflows/ci.yml` protects the modern
build baseline. It has no automatic triggers: it runs only via manual
`workflow_dispatch` (on-demand). The wrapper JAR is pinned and verified by
SHA256 instead of Gradle's automatic wrapper validation.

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

The workflow uses the current official major versions selected during T003:

- `actions/checkout@v6`
- `actions/setup-java@v5`
- `gradle/actions/setup-gradle@v6`

Do not silently change these versions during unrelated tasks.

## Required commands

The workflow runs one Gradle invocation. `build` depends on `check`, which runs
`test` for each module:

```bash
./gradlew build --no-daemon --stacktrace
```

The module task paths are `:core:test`, `:neoforge:test`,
`:migration-tools:test`, and `:localization-tools:test`. The tools modules live
under `tools/migration` and `tools/localization`.

Local acceptance also runs with the complete pinned legacy checkout
(`3703e40308c8c030763fd6297dea8b210d2a77b1`), so source-dependent checks execute
instead of skipping. Report both the module denominator and the legacy-source
availability with any test count; only a run with the complete verified pinned
source can support a claim that all legacy-derived checks executed.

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

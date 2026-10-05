# Continuous integration

The GitHub Actions workflow in `.github/workflows/ci.yml` protects the modern
build baseline. It has no automatic triggers: it runs only via manual
`workflow_dispatch` (on-demand). The wrapper JAR is pinned and verified by
SHA256 instead of Gradle's automatic wrapper validation.

## Environment

- GitHub-hosted Ubuntu 24.04 runner.
- Eclipse Temurin Java 21.
- Checked-in Gradle wrapper.
- The read-only `legacy-reference` submodule is intentionally not checked out
  (`submodules: false`). CI checks tracked artifacts and modern code without
  re-deriving them from legacy sources (D129). Source-dependent tasks and tests
  explicitly skip when the source tree is absent; tracked-data-only tests still
  execute. A present but invalid legacy source tree must not be hidden by these
  availability guards.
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
availability with any test count; a no-submodule CI run cannot support a claim
that all legacy-derived checks executed.

Record a GitHub-hosted green result only for an actual successful workflow
run on its exact commit. Local builder results and a manually dispatchable
workflow definition are not substitutes for that execution evidence.

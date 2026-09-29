# Continuous integration

The GitHub Actions workflow in `.github/workflows/ci.yml` protects the modern
build baseline. It has no automatic triggers: it runs only via manual
`workflow_dispatch` (on-demand). The wrapper JAR is pinned and verified by
SHA256 instead of Gradle's automatic wrapper validation.

## Environment

- GitHub-hosted Ubuntu 24.04 runner.
- Eclipse Temurin Java 21.
- Checked-in Gradle wrapper.
- The read-only `legacy-reference` submodule is intentionally **not** checked
  out (`submodules: false`): CI proves the tracked generated artifacts are
  self-consistent without re-deriving them from legacy sources. Tests that
  directly re-read legacy sources carry a `LegacyReferenceAvailability`
  guard and report as skipped in this environment (D129, issue #309).
- Read-only repository token permissions.
- Gradle's basic GitHub Actions cache provider; the checked-in wrapper JAR is
  verified by a SHA256 pin step instead of automatic wrapper validation.

The workflow uses the current official major versions selected during T003:

- `actions/checkout@v6`
- `actions/setup-java@v5`
- `gradle/actions/setup-gradle@v6`

Do not silently change these versions during unrelated tasks.

## Required commands

The workflow runs a single Gradle invocation — `build` depends on `check`,
which runs `test` for every module, so one pass covers both:

```bash
./gradlew build --no-daemon --stacktrace
```

Because the submodule is not checked out, tests that re-read legacy sources
are skipped here; the same command with the submodule present (developer
checkouts, the pinned builder container) runs them. Both states must be green
(D129, issue #309).

A GitHub-hosted green result can only be recorded after this repository is
published to a GitHub remote and the workflow is allowed to run. Until then,
the workflow definition is validated by running the same commands in the
pinned Java 21 builder.

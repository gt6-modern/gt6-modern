# Continuous integration

The GitHub Actions workflow in `.github/workflows/ci.yml` protects the modern
build baseline. It has no automatic triggers: it runs only via manual
`workflow_dispatch` (on-demand). The wrapper JAR is pinned and verified by
SHA256 instead of Gradle's automatic wrapper validation.

## Environment

- GitHub-hosted Ubuntu 24.04 runner.
- Eclipse Temurin Java 21.
- Checked-in Gradle wrapper.
- Read-only recursive initialization of `legacy-reference`.
- Read-only repository token permissions.
- Gradle's basic GitHub Actions cache provider; the checked-in wrapper JAR is
  verified by a SHA256 pin step instead of automatic wrapper validation.

The workflow uses the current official major versions selected during T003:

- `actions/checkout@v6`
- `actions/setup-java@v5`
- `gradle/actions/setup-gradle@v6`

Do not silently change these versions during unrelated tasks.

## Required commands

The workflow runs the same acceptance commands required locally:

```bash
./gradlew test --no-daemon --stacktrace
./gradlew build --no-daemon --stacktrace
```

A GitHub-hosted green result can only be recorded after this repository is
published to a GitHub remote and the workflow is allowed to run. Until then,
the workflow definition is validated by running the same commands in the
pinned Java 21 builder.

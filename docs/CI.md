# Continuous integration

The GitHub Actions workflow in `.github/workflows/ci.yml` protects the modern
build baseline on every push and pull request and can also be started
manually.

## Environment

- GitHub-hosted Ubuntu 24.04 runner.
- Eclipse Temurin Java 21.
- Checked-in Gradle wrapper.
- `:migration-tools:materializeLegacyReference` fetches the pinned
  `GregTech6/gregtech6` commit into the Gradle cache on demand (no submodule).
- Read-only repository token permissions.
- Gradle's basic GitHub Actions cache provider and automatic wrapper JAR
  validation.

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

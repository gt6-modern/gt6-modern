# GT6 Modern

GT6 Modern is a staged behavioral port of GregTech 6 to Minecraft 1.21.1,
NeoForge and Java 21. The legacy project is a behavioral specification; this
repository uses a modern architecture instead of compiling the 1.7.10 source.

## Modules

- `core`: pure Java 21 gameplay/domain logic with no Minecraft or NeoForge
  dependencies.
- `neoforge`: Minecraft 1.21.1 and NeoForge integration; depends on `core`.

No GT6 gameplay content is present at the T000 bootstrap milestone.

## Build

Use Java 21 and the checked-in Gradle wrapper:

```bash
./gradlew test
./gradlew build
```

Pinned versions are recorded in `docs/BUILD_VERSIONS.md`.

## Legacy behavioral reference

The read-only GT6 source used for behavioral comparison is pinned as the
`legacy-reference` Git submodule. Initialize it after cloning with:

```bash
git submodule update --init --recursive
```

The exact repository, commit, verification commands and read-only rules are
recorded in `docs/LEGACY_REFERENCE.md`. The legacy tree is not part of the
modern Gradle build.

## Execution plan

Work proceeds one task at a time according to `docs/PORTING_PLAN.md` and
`AGENTS.md`. Do not begin the next task until the active task has met every
acceptance criterion and its completion report is finished.

Localization is an architectural foundation. See `docs/LOCALIZATION.md`.

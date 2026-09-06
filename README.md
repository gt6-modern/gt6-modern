# GT6 Modern

GT6 Modern is a staged behavioral port of GregTech 6 to Minecraft 1.21.1,
NeoForge and Java 21. The legacy project is a behavioral specification; this
repository uses a modern architecture instead of compiling the 1.7.10 source.

## Modules

- `core`: pure Java 21 gameplay/domain logic with no Minecraft or NeoForge
  dependencies.
- `neoforge`: Minecraft 1.21.1 and NeoForge integration; depends on `core`.

The set of GT6 content that exists in the repository changes with each
completed task; the current task status and milestones are tracked in
`docs/PORTING_PLAN.md` rather than snapshotted here.

## Build

Use Java 21 and the checked-in Gradle wrapper:

```bash
./gradlew test
./gradlew build
```

On the Linux Docker build host, run the complete isolated acceptance environment with:

```bash
bash qa/run-acceptance.sh
```

This adds datagen consistency, a script-driven real dedicated-server world,
save/stop/restart assertions and an Xvfb headless-client resource smoke test.
See `qa/README.zh_CN.md` for the Chinese operating guide and the boundary
between automated and milestone-only manual testing.

Pinned versions are recorded in `docs/topics/BUILD_VERSIONS.md`.
The GitHub Actions baseline and its local-equivalent commands are documented
in `docs/topics/CI.md`.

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

Localization is an architectural foundation. See `docs/topics/LOCALIZATION.md`.

The development-only legacy localization importer lives in
`tools/localization`. It can turn the pinned TeamNED GT6 Chinese source into a
separate standard resource pack plus an audit report; third-party translations
are not bundled in the base mod.
Localization and the pure-core domain catalogs are foundational early tasks;
their current scope and status are defined in `docs/PORTING_PLAN.md`. Legacy
and community translation import remains a separate later task. What each
completed phase delivered is recorded in that plan and the task reports, not
as time-stamped counts here.

## License and provenance

GT6 Modern's project-original code is licensed under `AGPL-3.0-or-later`; see
`LICENSE`. The pinned GregTech 6 reference remains under
`LGPL-3.0-or-later` and carries its own license texts in the read-only
`legacy-reference/` submodule; GT6 Modern does not bundle copies of upstream
license texts. Third-party licensing details are in
`THIRD_PARTY_NOTICES.md`. Assets use separate terms and must be recorded in
`docs/topics/ASSET_PROVENANCE.md` before import.

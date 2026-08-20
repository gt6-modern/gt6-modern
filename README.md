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

On the Linux Docker build host, run the complete isolated acceptance environment with:

```bash
bash qa/run-acceptance.sh
```

This adds datagen consistency, a script-driven real dedicated-server world,
save/stop/restart assertions and an Xvfb headless-client resource smoke test.
See `qa/README.zh_CN.md` for the Chinese operating guide and the boundary
between automated and milestone-only manual testing.

Pinned versions are recorded in `docs/BUILD_VERSIONS.md`.
The GitHub Actions baseline and its local-equivalent commands are documented
in `docs/CI.md`.

## Legacy behavioral reference

The read-only GT6 source used for behavioral comparison is pinned by commit
(`legacy_reference_commit` in `gradle.properties`) and is fetched on demand
into the Gradle cache by `:migration-tools:materializeLegacyReference`; it is
not vendored and is not a Git submodule. No manual clone step is needed for
normal builds — the migration generate/verify tasks and tests depend on the
materialization task automatically.

The exact repository, commit, cache location and read-only rules are recorded
in `docs/LEGACY_REFERENCE.md`. The legacy tree never enters the modern Gradle
build.

## Execution plan

Work proceeds one task at a time according to `docs/PORTING_PLAN.md` and
`AGENTS.md`. Do not begin the next task until the active task has met every
acceptance criterion and its completion report is finished.

Localization is an architectural foundation. See `docs/LOCALIZATION.md`.

The development-only legacy localization importer lives in
`tools/localization`. It can turn the pinned TeamNED GT6 Chinese source into a
separate standard resource pack plus an audit report; third-party translations
are not bundled in the base mod.
The T005 bootstrap includes complete `en_us` and `zh_cn` catalogs plus normal
build validation; legacy/community translation import remains a later task.

Phase 1 T010–T014 now includes pure-core stable IDs, registries, a verified
Iron/Copper/Tin/Bronze catalog, seven starter forms and exact checked material
quantities/conversions. These are domain definitions only; Minecraft Items and
registration belong to Phase 2.

## License and provenance

GT6 Modern's project-original code is licensed under `AGPL-3.0-or-later`; see
`LICENSE`. The pinned GregTech 6 reference remains under
`LGPL-3.0-or-later` and keeps its own license texts in the upstream
repository / on-demand materialized cache; GT6 Modern does not bundle copies
of upstream license texts. Third-party licensing details are in
`THIRD_PARTY_NOTICES.md`. Assets use separate terms and must be recorded in
`docs/ASSET_PROVENANCE.md` before import.

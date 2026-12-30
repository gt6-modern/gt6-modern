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
[the current claim board](docs/coordination/CLAIMS.md#current-delivery-board) and
[delivery plan](docs/plans/PROJECT-DELIVERY-2026-10-03.md). The documentation
portal is [`docs/README.md`](docs/README.md); participation and merge rules are
in [`CONTRIBUTING.md`](CONTRIBUTING.md) and [`GOVERNANCE.md`](GOVERNANCE.md).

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

Pinned versions are recorded in `docs/guides/BUILD_VERSIONS.md`.
The GitHub Actions baseline and its local-equivalent commands are documented
in `docs/guides/CI.md`.

## Legacy behavioral reference

The read-only GT6 source used for behavioral comparison is pinned as the
`legacy-reference` Git submodule. Initialize it after cloning with:

```bash
git submodule update --init --recursive
```

The exact repository, commit, verification commands and read-only rules are
recorded in `docs/guides/LEGACY_REFERENCE.md`. The legacy tree is not part of the
modern Gradle build.

## Execution plan

Read `AGENTS.md`, then the [active delivery plan](docs/plans/PROJECT-DELIVERY-2026-10-03.md)
and [current claim board](docs/coordination/CLAIMS.md#current-delivery-board).
Work is grouped into B00–B13 (fourteen base-content implementation packages;
B11 vanilla cross-version compatibility and B12 gameplay-age reclassification
are two-phase, research/decision first), B14 (mandatory mod compatibility,
runtime-soft), B15–B16 (material-colour/resource and audio closeout), and B19
(release hardening). B17–B18 are reserved. There is no repository-wide numeric
cap on ACTIVE packages.
Claim an existing package row before coding; verify dependencies, preserve valid
in-flight owners and declare exact write scope with shared-file conflicts resolved.
Historical plans and claim tables are archived and do not authorize new tasks.
The retained behavioral scope is documented in `docs/reference/PORTING_PLAN.md`.

Localization is an architectural foundation. See `docs/architecture/LOCALIZATION.md`.

The development-only legacy localization importer lives in
`tools/localization`. It can turn the pinned TeamNED GT6 Chinese source into a
separate standard resource pack plus an audit report; third-party translations
are not bundled in the base mod.
Localization and the pure-core domain catalogs are foundational early tasks;
their existing implementations and translation importer are retained. Remaining
shared text and presentation work belongs to B10; each delivery package owns
its own new player-visible text. Use the active delivery plan for scope and
the current claim board for status, without creating a separate translation
task. Historical phase evidence remains in `docs/reference/PORTING_PLAN.md` and reports.

## License and provenance

GT6 Modern's project-original code is licensed under `AGPL-3.0-or-later`; see
`LICENSE`. The pinned GregTech 6 reference remains under
`LGPL-3.0-or-later` and carries its own license texts in the read-only
`legacy-reference/` submodule; GT6 Modern does not bundle copies of upstream
license texts. Third-party licensing details are in
`THIRD_PARTY_NOTICES.md`. Assets use separate terms and must be recorded in
`docs/assets/ASSET_PROVENANCE.md` before import.

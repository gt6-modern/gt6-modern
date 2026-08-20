# Legacy GT6 reference

The legacy source is a read-only behavioral specification for GT6 Modern. It
is not a compilation target and must not be mechanically ported into the
modern source tree.

## Pinned source

| Field | Value |
|---|---|
| Repository | `https://github.com/GregTech6/gregtech6.git` |
| Commit | `3703e40308c8c030763fd6297dea8b210d2a77b1` |
| Upstream branch at pin time | `master` |
| Commit subject | `Fixed #159` |
| Gradle properties | `legacy_reference_commit` / `legacy_reference_url` |

The commit hash, rather than the branch name, is authoritative. Upstream
branch movement must not silently change the project reference.

## On-demand materialization (D075)

The pinned snapshot is **not vendored** in this repository and is **not a Git
submodule**. The `:migration-tools:materializeLegacyReference` Gradle task
fetches the pinned commit on first use into the Gradle cache and reuses it
afterwards:

- Cache location: `<gradle-user-home>/caches/gt6-legacy/<commit>/`
  (for example `~/.gradle/caches/gt6-legacy/3703e40…`).
- The checkout is configured with `core.autocrlf=false` so file bytes are
  identical on every platform, keeping generated evidence hashes stable.
- The task is a dependency of every `generate*` / `verify*` migration task
  and of `:migration-tools:test`, so normal local and CI builds obtain the
  reference automatically; no manual clone step is required.

Manual materialization (optional):

```bash
./gradlew :migration-tools:materializeLegacyReference
```

To inspect the materialized tree:

```bash
CACHE="$HOME/.gradle/caches/gt6-legacy/3703e40308c8c030763fd6297dea8b210d2a77b1"
git -C "$CACHE" rev-parse HEAD   # must print the pinned commit
```

## Verify the exact reference

The generators verify the pinned commit themselves: `generateLegacyInventory`
and `verifyLegacyInventory` fail unless the scanned tree reports the exact
`legacy_reference_commit` (recorded in the generated inventory and in every
downstream catalog), so drift is detected by the normal build.

## Read-only rules

- Never edit or commit inside the materialized cache; treat it as disposable.
- Never run the legacy Gradle wrapper as part of the modern build.
- Never add the cache directory to a Gradle source set or project include.
- Inspect only the exact files and symbols required by the active porting task.
- Record inspected symbols and migration classifications in
  `docs/LEGACY_MAPPING.md` when a task ports behavior.
- Keep imported code and asset provenance traceable; T002 establishes the
  project-wide licensing/provenance baseline.

## Build isolation

`settings.gradle` includes only `core`, `neoforge`, `localization-tools`
and `migration-tools`. The materialized legacy tree lives outside the
repository and outside every modern source set. Run modern validation only
from the GT6 Modern repository root:

```bash
./gradlew test
./gradlew build
```

## License texts

The upstream repository carries its own license texts (`LICENSE`,
`LICENSE.assets` / `COPYING.assets`, `LICENSE.logos` / `COPYING.logos`).
GT6 Modern does not bundle copies of those texts; they are available in the
upstream repository and in the on-demand materialized cache.

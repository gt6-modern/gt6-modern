# B10 Crusher catalog shells 20021–20024 — stage evidence (2026-12-22)

## Task

B10 — public material presentation. Stage branch `agent/captain/b10-crusher-rows-20261222`, forked from
main `9eefa30201e638684e632b8830c884b2d5800121` and, after independent review, merged with `origin/main`
`2b1e2387c` (2026-12-24 docs restructure and later package work). Decision **D198** (the initial D197 draft
was renumbered because main took D197 for the B03 boiler decision in #876). This is reviewable stage PR #867,
not a B10 completion claim.

## Problem found on main

`MachineBlockAssetsProvider.BASIC_PROCESSING_TEXTURES` stated that rows 20021–20024 "keep the T111
dedicated crusher visual family". The T111 family is the separate `gt6modern:kinetic_crusher` block
(`Gt6Blocks.KINETIC_CRUSHER`, `CrusherBlock`, `MachineStateModelProvider`), not the four catalog rows.
The rows are real, placed blocks: the pinned legacy source registers them as `MultiTileEntityBasicMachine`
with `NBT_TEXTURE "crusher"` (`Loader_MultiTileEntities.java:1300-1303`), and B02 #824's survival recipe
`bronze_crusher_20021` outputs `gt6modern:machine/basic_processing/20021`. Yet their generated idle
models were `minecraft:block/cube_all` + `minecraft:block/iron_block` — the only placeholder models left
under `models/block/machine/**` — with a single anonymous blockstate variant and no active model.

## Legacy references (pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`)

- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1300-1303` — 20021–20024, `NBT_TEXTURE "crusher"`, KU energy.
- `src/main/java/gregapi/tileentity/machines/MultiTileEntityBasicMachine.java:175-203` — textures
  `machines/basicmachines/<texture>/{colored,overlay,overlay_active,overlay_running}/{bottom,top,left,front,right,back}`.
- `MultiTileEntityBasicMachine.java:1014` — `BlockTextureMulti.get(BlockTextureDefault.get(mTexturesMaterial[side], mRGBa), BlockTextureDefault.get(activeLayer[side]))`.
- `src/main/java/gregapi/tileentity/base/TileEntityBase07Paintable.java:50-57` — `mRGBa = UNCOLORED` by default (paint channel only changes it).
- `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/crusher/**` — source of the art.

## Change

- `MachineBlockAssetsProvider`: `BASIC_PROCESSING_TEXTURES` maps 20021–20024 to `"crusher"`; new package-private
  `basicProcessingDirectory(texture)` returns `gt6modern:block/machine/crusher/` for `crusher` and
  `gt6modern:block/machine/basicmachines/<name>/` for everything else; `basicMachineJson` uses it.
  The comment explaining why the rows were "absent" is corrected.
- Review follow-up (CodeRabbit, PR #867): those four rows had inherited the standard item display
  transforms through `cube_all → cube → block/block`; the new element model had no `parent`, so the
  BlockItem that parents the idle model would render untransformed in inventory/hand/ground.
  `basicMachineJson` now sets `parent: minecraft:block/block` for `crusher` only: it supplies the
  vanilla display set and adds no geometry, so world rendering is unchanged. The other basic_processing
  families keep their pre-existing parentless shape (out of this stage's window).
- `tests`: `MachineBlockAssetsProviderTest.crusherShellRowsUseImportedCrusherLayersInFacingStateShape`.

No asset, PXL source, registration, recipe or runtime code changes. The 26 files under
`textures/block/machine/crusher/` were re-verified byte-identical (SHA-256) to the pinned legacy
`machines/basicmachines/crusher/` tree.

## Generated impact (`origin/main...HEAD`, first run: `written: 10528`; second run: `written: 0`)

Expected, all from the four rows × (blockstate, model, item model):

| File | Change |
| --- | --- |
| `models/block/machine/basic_processing/20021–20024.json` | placeholder cube_all → two-element `cutout_mipped` model (colored + static overlay) with `parent: minecraft:block/block` |
| `models/block/machine/basic_processing/20021–20024_active.json` | new: colored + `overlay_active` model, same parent |
| `blockstates/machine/basic_processing/20021–20024.json` | single `""` variant → eight `facing` × `machine_state` variants |
| `docs/evidence/screenshots/visual-families-manifest.json` | derived: `plain-cube` 403→399, `machine-oriented` 1280→1284; total 9,767 unchanged; representatives/screenshots unchanged |

To confirm: none. `models/item/machine/basic_processing/2002x.json` are unchanged (already parent the idle model).

## Validation

Run from `E:\src\gt6-modern` with JDK 21 (BellSoft Liberica 21.0.12.1), Gradle 9.2.1 wrapper main launched
directly by Java (the MSYS `gradlew` script mangles the `-classpath` path; same wrapper, same tasks),
`GRADLE_USER_HOME=.gradle-cache`, `--offline --no-daemon`. During this hosting session the shell's
filesystem policy changed from workspace-write to danger-full-access (approval), which was required
because sandbox-restricted writes to `.git/objects/21` and to some `src/generated` PNGs were denied.

| Check | Result |
| --- | --- |
| `:neoforge:test --tests "*MachineBlockAssetsProviderTest" --tests "*VisualFamiliesManifestTest" --tests "*GeneratedTextureReferenceIntegrityTest"` | BUILD SUCCESSFUL; 23 + 6 + 1 = 30 tests, 0 failures/errors (XML `MachineBlockAssetsProviderTest.xml`, `VisualFamiliesManifestTest.xml`, `GeneratedTextureReferenceIntegrityTest.xml`) |
| `:neoforge:runData` (first, after the wiring) | BUILD SUCCESSFUL in 10m 33s; `HashCache … written: 10528`; `git status` shows exactly the 4 blockstates + 4 idle models modified and 4 `_active` models added |
| `:neoforge:runData` (second) | BUILD SUCCESSFUL in 6m 11s; `HashCache … old count: 50591, new count: 50592, written: 0` |
| `node qa/derive-visual-families.js` then `--check` | regenerated; `--check` prints `fresh: manifest matches the deterministic derivation` (12 families, 9767 blocks, 0 skipped); diff: `plain-cube` 403→399, `machine-oriented` 1280→1284 only |
| `test build` | BUILD SUCCESSFUL in 14m 3s, 61 actionable tasks; `:neoforge:test` 584 suites / 2,845 tests / 0 failures / 0 errors; `validateLocales` passed; `verifyPackagedData` 9610 loot tables matched; `verifyPxl` 4872 committed artifacts pixel-identical |
| `:core:test :migration-tools:test :localization-tools:test` | BUILD SUCCESSFUL, all UP-TO-DATE in this invocation; existing result XMLs: core 508 suites / 2,781 tests, migration-tools 120 suites / 429 tests, localization-tools 2 suites / 3 tests, 0 failures/errors |

No GameTest, dedicated-server run or real-client capture was executed for this stage; the change is
data-generation and static resource shape only. Visual evidence for `machine-oriented` and sibling
families stays the tracked 2026-10-26 captures (hashes unchanged); a fresh client screenshot of the
crusher shells was not taken. The existing `MachineBlockEntity` basic-processing runtime and
`MachineVisualState` sync were not modified and remain covered by their own tests; no new runtime
behaviour is claimed here.

## Test reachability

- Added production method `MachineBlockAssetsProvider.basicProcessingDirectory(String)` (package-private
  static; the class already had 10+ public methods/over 200 lines and its existing coverage is unchanged):
  covered by `MachineBlockAssetsProviderTest.crusherShellRowsUseImportedCrusherLayersInFacingStateShape`
  (called for the crusher rows and for the four sampled other families).
- Changed `MachineBlockAssetsProvider` `BASIC_PROCESSING_TEXTURES` (new rows) and `basicMachineJson`
  (now calls `basicProcessingDirectory`): covered by the same test method (texture root of every face in
  both idle and active models, plus the four other-family samples), and by the existing
  `exactlyThirteenCustomGearboxesHaveDedicatedThreeResourceDispatch`, `crossingRowsUseTheElevenBoxTintedTableShape`,
  `miniPortalRowsUseThirteenSourceBoxes` etc. passing unchanged.
- Test file growth: `MachineBlockAssetsProviderTest` +132 lines (981 → 1,113), one method.

## Risks / limits

- No paint-channel parity (`mRGBa` stays `UNCOLORED` white → no tint), no `overlay_running`, no
  `OUTPUT_BLOCKED` state on these rows — same as all other `basic_processing` rows (D145/D198).
- `kinetic_crusher` (dedicated id) and the four catalog shells coexist as before; this stage neither
  introduces nor resolves any duplicate-identity question and does not close B10 or issue #416.


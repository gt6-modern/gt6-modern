# B10 Crusher catalog shells 20021–20024 — stage evidence (2026-12-22)

## Task

B10 — public material presentation. Stage branch `agent/captain/b10-crusher-rows-20261222`, forked from
main `9eefa30201e638684e632b8830c884b2d5800121`, merged with `origin/main` `2b1e2387c` (2026-12-24 docs
restructure), `2ab2fc24f` and later `400a113db` (2026-12-25 B02/B03 work). Decision **D201**: the initial
D197 draft collided with the B03 boiler decision (#876), D198 with the B02 Titanium witness decision
(#909/#914), and D199 with the B03 FluidBed decision (#918) that landed first, so the entry took D201.
This is reviewable stage PR #867, not a B10 completion claim.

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

## Generated impact (`git diff origin/main...HEAD`)

Expected, all from the four rows × (blockstate, model): 12 files under `neoforge/src/generated/`, all expected / none to confirm.

| File | Change |
| --- | --- |
| `models/block/machine/basic_processing/20021–20024.json` | placeholder cube_all → two-element `cutout_mipped` model (colored + static overlay) with `parent: minecraft:block/block` |
| `models/block/machine/basic_processing/20021–20024_active.json` | new: colored + `overlay_active` model, same parent |
| `blockstates/machine/basic_processing/20021–20024.json` | single `""` variant → eight `facing` × `machine_state` variants |

Item models `models/item/machine/basic_processing/2002x.json` are unchanged (already parent the idle model).
The derived manifest `docs/evidence/screenshots/visual-families-manifest.json` changes outside `src/generated`:
`plain-cube` 403→399, `machine-oriented` 1280→1284, total 9,767 unchanged; representatives/screenshots unchanged.
Review follow-up parent adds one line to the same eight crusher models; no additional generated file.

## Validation

Run from `E:\src\gt6-modern` on the merge of `origin/main` `2b1e2387c` with JDK 21 (BellSoft Liberica 21.0.12.1),
Gradle 9.2.1 wrapper main launched directly by Java (the MSYS `gradlew` script mangles the `-classpath` path;
same wrapper and tasks), `GRADLE_USER_HOME=.gradle-cache`, `--offline --no-daemon`. Workspace writes were run
under the session's approved danger-full-access policy because the restricted token could not write some
`.git/objects` fan-out directories or generated PNGs.

| Check | Result |
| --- | --- |
| `:neoforge:test --tests "*MachineBlockAssetsProviderTest" --tests "*VisualFamiliesManifestTest" --tests "*GeneratedTextureReferenceIntegrityTest"` (final tree) | BUILD SUCCESSFUL in 1m 31s; 23 + 6 + 1 = 30 tests, 0 failures / 0 errors |
| `:neoforge:runData` (first after merge, fresh HashCache from merged main + parent fix) | BUILD SUCCESSFUL in 11m 34s; `HashCache … old count: 50591, new count: 50633, written: 52`; tracked content diff is exactly the 8 regenerated crusher models (the other writes rewrote merged-main outputs identically) |
| `:neoforge:runData` (second) | BUILD SUCCESSFUL in 7m; `HashCache … old count: 50632, new count: 50633, written: 0` |
| `node qa/derive-visual-families.js` then `--check` (post-restructure path) | regenerated; `--check` prints `fresh: manifest matches the deterministic derivation` (12 families, 9767 blocks, 0 skipped) |
| `test build :migration-tools:verifyGeneratedArtifacts` | BUILD SUCCESSFUL in 12m 54s, 61 actionable tasks; `:neoforge:test` 586 suites / 3,062 tests, `:core:test` 509 suites / 2,966 tests, migration-tools 122 suites / 435 tests, localization-tools 2 suites / 3 tests — all 0 failures / 0 errors; `verifyPxl` 4,872 artifacts pixel-identical; `verifyPackagedData` 9,610 loot tables matched; `verifyGeneratedArtifacts` passed |
| `python tools/docs/check_markdown_links.py` | live markdown files checked: 86; live broken references: 0 |
| `python -m unittest discover -s tools/github -p "test_*.py"` | 23 tests, OK |
| after merging `origin/main` `2ab2fc24f` and renumbering D198→D201: `:neoforge:test --tests "*MachineBlockAssetsProviderTest" --tests "*VisualFamiliesManifestTest" --tests "*GeneratedTextureReferenceIntegrityTest"` | BUILD SUCCESSFUL in 9m 37s (30 tests, 0 failures; XMLs refreshed); generated resources unchanged by the merge |

No GameTest, dedicated-server run or real-client capture was executed for this stage; the change is
data-generation and static resource shape only. Visual evidence for `machine-oriented` and sibling
families stays the tracked 2026-10-26 captures (hashes unchanged); a fresh client screenshot of the
crusher shells was not taken. The existing `MachineBlockEntity` basic-processing runtime and
`MachineVisualState` sync were not modified and remain covered by their own tests; no new runtime
behaviour is claimed here.

### CodeRabbit review finding on PR #867 (addressed in the review-fix commit on this branch)

The bot's one Minor finding was valid: the four rows lost the item display transforms they used to
inherit from `cube_all → cube → block/block` when they moved to the parentless element model. Fixed by
setting `parent: minecraft:block/block` for `crusher` only (no geometry change; world rendering
unchanged) and asserting that parent for both idle and active models. Existing other basic_processing
families were already parentless before this PR and are left untouched (recorded as a pre-existing gap
in D201).

## Test reachability

- Added production method `MachineBlockAssetsProvider.basicProcessingDirectory(String)` (package-private
  static; the class already had 10+ public methods/over 200 lines and its existing coverage is unchanged):
  covered by `MachineBlockAssetsProviderTest.crusherShellRowsUseImportedCrusherLayersInFacingStateShape`
  (called for the crusher rows and for the four sampled other families).
- Changed `MachineBlockAssetsProvider` `BASIC_PROCESSING_TEXTURES` (new rows) and `basicMachineJson`
  (texture root via `basicProcessingDirectory`; `parent: minecraft:block/block` for `crusher` only):
  covered by the same test method (parent, texture root of every face in both idle and active models,
  plus the four other-family samples), and by the existing basic-machine and custom-family tests passing unchanged.
- Test file growth: `MachineBlockAssetsProviderTest` +137 lines (981 → 1,118), one new method with 28 assertion
  call sites (each loops over 4 rows / 2 modes / 6 faces).

## Risks / limits

- No paint-channel parity (`mRGBa` stays `UNCOLORED` white → no tint), no `overlay_running`, no
  `OUTPUT_BLOCKED` state on these rows — same as all other `basic_processing` rows (D145/D201).
- `kinetic_crusher` (dedicated id) and the four catalog shells coexist as before; this stage neither
  introduces nor resolves any duplicate-identity question and does not close B10 or issue #416.


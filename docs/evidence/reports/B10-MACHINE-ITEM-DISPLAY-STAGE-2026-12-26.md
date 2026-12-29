# B10 machine BlockItem display transforms — stage evidence (2026-12-26)

## Task

B10 — public material presentation. Stage branch `agent/captain/b10-machine-item-display-20261226`,
base `main` `f64869eed`; **merged to main as `52d9fd5b9` via PR #1038** (squash). Decision **D209**.
Not a B10 completion claim.

## Problem found on main

A Minecraft 1.21.1 item model that only names `parent` inherits its `display` transforms from the
model at the end of the parent chain. A generated world model made only of `elements` with no
`parent` ends that chain at itself and inherits nothing, so its BlockItem rendered untransformed
(unscaled, unrotated, full-size) in the inventory, on the ground and in both hands. `s7CubeOverlayJson`
already fixed this for S7 rows by adding `parent: minecraft:block/block`, and D201 did the same for
the four `crusher` rows; a scan of main found **1,354 generated item models** still affected:

| Directory under `models/item/` | Flagged |
| --- | --- |
| `machine/storage_item` | 528 |
| `machine/basic_processing` | 243 |
| `machine/burning_box_generator` | 108 |
| `machine/energy_converter` | 93 |
| `machine/fluid_tank` | 88 |
| `machine/placeable` | 46 |
| `machine/multiblock_processor` | 30 |
| `machine/steam_engine` | 28 |
| `machine/boiler_tank` | 26 |
| `machine/multiblock_storage` | 25 |
| `machine/crystal_charger` | 22 |
| `machine/sensor` | 21 |
| `machine/battery_box` | 20 |
| `machine/portal` | 19 |
| `machine/multiblock_energy` | 18 |
| `machine/laser_chain` | 15 |
| `machine/autotool` | 10 |
| `machine/fluid_pump` | 4 |
| `machine/nuclear_reactor` | 3 |
| `machine/tool_machine` | 2 |
| `bumblelyzer` + `bumblelyzer_tier_2..5` (root) | 5 |
| **Total** | **1,354** |

The other 630 generated machine item models already inherit through `minecraft:block/block` (364),
`cube_all` (216), `cube_bottom_top` (47) or `cube` (3) and were left untouched.

## Change (D209)

- New package-private `StandardItemDisplay` holds the six `minecraft:block/block` 1.21.1 display
  contexts (`gui`, `ground`, `fixed`, `thirdperson_righthand`, `firstperson_righthand`,
  `firstperson_lefthand`) and returns a fresh copy.
- `MachineBlockAssetsProvider.itemJson(id, worldModel)` adds that `display` object only when the
  idle world model it is saving has `elements`, no `parent` and no own `display`; the item model
  keeps `parent: gt6modern:block/...`. `run()` computes each idle world model once and reuses the
  same object for the block model file and the item decision; the special-cased directories
  (`advanced_button`, `usb_switch`, storage/bookshelf/bottle-crate, `keylocked_safe`, hopper,
  `drawer_mass`, `material_storage`, `native_wood`, `bookshelf`) pass their own world model.
- `BumbliaryAssetsProvider.itemModelJson(path, blockModel)` does the same for the five `bumblelyzer`
  tiers; the two `bumbliary` variants already inherit through `BeeCubeModel` and stay parent-only.
- World block models, blockstates, textures, PXL sources/locks, registration, runtime and the
  visual-family manifest are unchanged. An item model's own `display` takes precedence over its
  parent's, and `minecraft:block/block` contributes no element, so world rendering is unchanged.
- New `MachineItemDisplayAssetsTest` (6 test methods).

## Generated impact (`runData`: written: 1,354 item models; world/shape output 0 changes)

Expected, all from the 1,354 item models:

| File | Change |
| --- | --- |
| `models/item/machine/**` (1,349 files) | added top-level `display` object with the six standard contexts |
| `models/item/bumblelyzer.json`, `bumblelyzer_tier_2..5.json` | added top-level `display` object |

To confirm: none. `git diff --stat` outside `src/main/java` shows exactly those 1,354 files;
`visual-families-manifest.json` unchanged and `node qa/derive-visual-families.js --check` fresh.

## Validation

Host Gradle 9.2.1 wrapper main via JDK 21 (`GRADLE_USER_HOME=.gradle-cache`, offline):

| Check | Result |
| --- | --- |
| `:neoforge:compileJava` | BUILD SUCCESSFUL in 1m 11s |
| `:neoforge:runData` | BUILD SUCCESSFUL; after clearing the two ignored datagen hash caches (`neoforge/src/generated/resources/.cache`, `neoforge/build/resources/main/.cache`) it wrote all 1,354 item models; `git status` 1,354 modified generated files, 0 other generated changes |
| `node qa/derive-visual-families.js --check` | fresh (exit 0), same 12 families |
| Targeted `:neoforge:test` | 12 classes, 62 tests, 0 failures / 0 errors |
| Updated `MachineItemDisplayAssetsTest` after review | BUILD SUCCESSFUL in 1m 18s; 6 tests, 0 failures / 0 errors |
| Full gate after review fixes | BUILD SUCCESSFUL in 15m 36s, 61 actionable tasks (11 executed, 50 up-to-date) |

### Full gate (working tree, after review fixes)

`test build :migration-tools:verifyGeneratedArtifacts`:

- `:neoforge:test` 608 suites / 3,153 tests, 0 failures / 0 errors (`MachineItemDisplayAssetsTest` 6/6);
  `:core:test` 514 / 2,986; `:migration-tools:test` 151 / 465; `:localization-tools:test` 2 / 3 — all 0 failures / 0 errors.
- `:neoforge:validateLocales`, `:neoforge:verifyPackagedData` (9,610 packaged loot tables match),
  `:neoforge:verifyPxl` (4,877 committed artifacts pixel-identical), `:migration-tools:verifyGeneratedArtifacts`
  passed. `:neoforge:build` built the jar.

## Test reachability

`MachineItemDisplayAssetsTest` has 6 test methods / 23 assertion calls; the methods below are the
ones that call the production code directly or the artifact assertions that cover its output.

- `MachineBlockAssetsProvider.itemJson(ResourceLocation, JsonObject)` (changed to package-private):
  called directly by `MachineItemDisplayAssetsTest.itemJsonAddsStandardDisplayOnlyForAParentlessElementWorldModel`
  (parentless element → display added; `minecraft:block/block` parent → none; cube palette → none;
  world model with own display → none) and through `run()` by
  `providerRunsEmitDisplayOnFlaggedItemsAndLeaveInheritingItemsParentOnly`.
- `MachineBlockAssetsProvider.run()` idle-world-model reuse (the generated artifact path): the two
  direct-run tests above plus `everyItemModelFacingAParentlessElementModelCarriesTheStandardBlockDisplay`
  (full scan of generated `models/item/**`; dangling gt6modern chains now fail the test instead of
  being skipped), `machineItemModelsKeepTheirWorldParentAndWorldModelsStayParentless`,
  `representativeFlaggedItemsCarryTheSixContextsAndAStockParent` (10 pinned items).
- `BumbliaryAssetsProvider.itemModelJson(String, JsonObject)` (package-private): called directly by
  `bumbliaryItemModelJsonAddsDisplayOnlyForTheParentlessBumblelyzerTierModel` and through `run()` by
  `providerRunsEmitDisplayOnFlaggedItemsAndLeaveInheritingItemsParentOnly`; the five generated tiers
  are also covered by the full scan and the `bumblelyzer` / `bumblelyzer_tier_5` pins.
- `StandardItemDisplay.display()`: called by `itemJson`, `itemModelJson` and every direct assertion
  in the methods above (`itemJsonAddsStandardDisplayOnlyForAParentlessElementWorldModel`,
  `bumbliaryItemModelJsonAddsDisplayOnlyForTheParentlessBumblelyzerTierModel`,
  `providerRunsEmitDisplayOnFlaggedItemsAndLeaveInheritingItemsParentOnly`, and the six-context value
  assertions in `representativeFlaggedItemsCarryTheSixContextsAndAStockParent`).
- Existing `MachineBlockAssetsProviderTest`, `BeeBlockAssetsTest`, `DrawerMassAssetsTest`,
  `ChestLockerAssetsTest`, `MaterialStorageAssetsTest`, `B04HopperAssetsTest`, `ItemBarrelBoxAssetsTest`,
  `LootChestAssetsTest`, `FluidStorageAssetsTest`, `BaleBlockAssetsTest` and `VisualFamiliesManifestTest`
  all passed unchanged.

## Risks / TODO

- Datagen hash caches under `neoforge/build/resources/main/.cache` and
  `neoforge/src/generated/resources/.cache` are git-ignored; after reverting generated JSON without
  deleting them, `runData` can silently skip rewriting identical-looking outputs. Delete both before
  regenerating after a rollback.
- B10 remains open: real-client evidence for 4 withdrawn visual families, remaining placeholder
  sweep rows, StarterTranslations governance (#393) and final closeout are not part of this stage.

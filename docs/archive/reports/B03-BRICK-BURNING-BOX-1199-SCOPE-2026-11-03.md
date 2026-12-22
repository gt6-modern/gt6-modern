# B03 brick solid burning box 1199 — proposed scope

Status: documentation registration only; no product implementation until independent ordinary review and scope merge. Base `9d510b0cef7adfc0461447ffec627ac64b835def`; parent grants serialized B03 CLAIMS window. Product branch `agent/dot/b03-brick-burning-box-1199`. This stage does not complete B03.

## Source and boundary

Pinned GT6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `gregtech/loaders/b/Loader_MultiTileEntities.java:519`: 1199 `MultiTileEntityGeneratorBrick`, Furnace fuel, efficiency 2500/10000, output 16 HU, recipe `BBB/BBB/BFB`, eight Brick ingots and `craftingFirestarter`, output one. `MultiTileEntityGeneratorBrick` inherits `MultiTileEntityGeneratorSolid`; inspect its tick, tool, inventory, persistence, collision and rendering behavior, source rounding and recipe flags before implementation. Do not infer proportional heat by floating point: establish the pinned Furnace recipe's units and integer rounding. Existing M1 coal heat is a bronze 7500/10000 anchor. Do not silently expand M1's eleven registered fuel rows into all vanilla/legacy fuels; document actual supplied identities and unsupported compatibility inputs.

Ignition, front clearance/oxygen and fluid blocking, exact debit, paid ash and pending-output backpressure, active hazard, non-front automation, upward 16 HU output and versioned save/load are within this stage. Exercise actual furnace fuel paid by player and real boiler1202 then turbine1512 consumption; no synthetic heat. Include existing 1102/1202 regression and saved-data compatibility. Preserve legacy wear/return semantics of each accepted firestarter: old `LoaderItemData.java:517–518` lists vanilla fire charge and flint-and-steel; old Flint and Tinder and modded matches/lighters are separate candidates, not assumed obtainable. Resolve actual registered items and brick-ingot identity, check crafting remainder and real paid vanilla menu TAKE. Do not claim unsupported upstream manufacture, every legacy firestarter/fuel, or full survival self-sufficiency.

## Exact proposed product paths

1. `core/src/main/java/org/gt6modern/core/machine/SolidBurningBox.java` — bounded parameterization for 1199, preserve no-argument 1102 behavior, snapshot compatibility.
2. `core/src/main/java/org/gt6modern/core/fuel/SolidFuels.java` — if necessary only source-derived efficiency scaling; preserve existing 1102 values and fuel rows.
3. `core/src/test/java/org/gt6modern/core/machine/SurvivalSteamTest.java` — 1199 rate, rounding, fuel, ash, pressure and 1102 regressions.
4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SurvivalSteamRuntime.java` — 1199 adapter only; retain 1102/1202 semantics and persistence.
5. `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` — only 1199 owner dispatch, save/load and energy/capability hooks proven necessary; preserve all other hosts.
6. `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java` — only 1199 interaction, collision and existing steam predicates/hooks required for this host; preserve all other hosts.
7. `neoforge/src/test/java/org/gt6modern/neoforge/machine/SurvivalSteamRuntimeTest.java` — source and persisted-state regressions.
8. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B03BrickBurningBoxGameTests.java` — new native paid acquisition, use, rejection, actual boiler consumer and persistence/lifecycle cases.
9. `neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java` — named 1199 recipe method/call only; reuse existing registration/helpers.
10. `neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java` — preserve old assertions, update exact total and cover new recipe.
11. `neoforge/src/test/java/org/gt6modern/neoforge/data/B03LiquidMotorManufacturingRecipeProviderTest.java` — update exact provider output count only if output is in its B03 folder; preserve all motor/HOT assertions.
12. `neoforge/src/test/java/org/gt6modern/neoforge/data/B03BrickBurningBoxRecipeProviderTest.java` — new source ingredient/identity/flags, valid alternatives and stable bytes.
13. `tools/migration/src/test/java/org/gt6modern/tools/migration/B03BrickBurningBoxSourceParityTest.java` — new independent pinned-source/ingredients/rate/flags/interaction proof.
14. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/brick_burning_box_1199.json` — one generated recipe.
15. `docs/reports/B03-BRICK-BURNING-BOX-1199-STAGE.md` — exact source and method reachability, actual results and explicit exclusions.

No `Gt6DataGenerators`, `MachineBlockAssetsProvider`, `Gt6Blocks`, `Gt6Items`, localization, rendering, material catalog, B04 pipe/plasma, #561 axle/gearbox, or deferred Lead/tint edits. New recipe goes into the existing provider; product work must stop for a separately reviewed scope amendment if a necessary extra identity, tool, schema, shared entry, localization or other path is found. Parent must serialize any discovered shared product overlap with B04 before editing; current B04 is read-only audit, not an active shared-file handoff. Existing #520 owns data-generator and machine-asset entries, both explicitly excluded; #561 owns registration/axle and gearbox recipe paths, explicitly excluded.

## Acceptance

Red source/provider and behavioral tests before changes; exact integer source parity, paid firestarter consumption/remainder, 1199 acquisition, insertion/ignition/output/ash, negative front/inputs and actual HU-to-boiler/turbine chain; save/reload and physical unload where applicable. Existing 1102/1202 source and runtime/native tests remain green. Track every production method/test reachability under AGENTS; no structural clone or unrelated refactor. Generate twice, first only the one new recipe and no existing changed payload, second zero changes. Run focused tests, Java 21 full `test` and `build`, targeted native GameTests, and independent latest-head ordinary Codex review. Report each run, hashes, skipped/unexecuted tests and limitations; #569 author-reported full GameTest crash remains separate and is not a reason to stop unrelated targeted tests. No security review request.

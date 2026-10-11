# B04 direct live-clock Progressmeter provider stage

## Task

B04 — Storage, transport and automatic control: bounded direct live-clock providers for existing Progressmeter 31018. This stage exposes existing fermentation-barrel clocks and vanilla block-spawner countdown without changing their execution. B04 remains ACTIVE; this report does not declare COMPLETE_ON_MAIN.

The ten code/test/config and three documentation paths are registered in CLAIMS-only main `d87116787c45983f6277301998902c22ee836a19`. The source baseline is clean predecessor head `3ec2ebffc18ae62e91fc49e9069debb1e561ce03`, tree `589ab4ee6c818802810289a841bd268f240472ce`. Prior pipe/core-projection evidence remains historical and is compared per runtime ID rather than reused as this candidate's result.

**Evidence cutoff: 2026-10-10 11:44 UTC.** This stage candidate passes focused/targeted checks, full Java test/build, Python and protected-path checks. The complete native gate retains four required prerequisite failures. Exact-source publication/backup and independent review remain pending; no new published head or whole-package completion is claimed.

## Changed

### Production boundary

Five production/config paths change:

- `core/src/main/java/org/gt6modern/core/machine/BarrelOperatingState.java`: only pure scalar `sealedTicks()` and `maximumTicks()` getters. Existing arithmetic, mode, recipe selection, completion and snapshots stay unchanged; core imports no Minecraft/NeoForge type.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BronzeDrumBlockEntity.java`: package-visible read-only `SensorReading progressSensorReading()` over the existing operating state.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogFluidStorageBlockEntity.java`: the same projection for barrels, returning ZERO for Cells. It does not expose mutable state or change tank/session/ticker/save behavior.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`: explicit branches for these two existing hosts and vanilla `SpawnerBlockEntity`, after the existing source guards. Existing mass/electric/item/fluid providers remain.
- `neoforge/src/main/resources/META-INF/accesstransformer.cfg`: append the exact `public net.minecraft.world.level.BaseSpawner spawnDelay` field and purpose comment. Preserve the biome-temperature accessor; no wildcard, reflection, mixin or build/plugin change.

### Tests

Five Java test paths form the rest of the code window:

- New `core/.../B04BarrelProgressTest.java`: 14 tests for discovery, increments, full/completion/reset, saved progress/ephemeral maximum, tool/invalid-recipe/gas/zero-yield behavior, work ceiling, zero rate, long extremes, overflow and pure reads.
- New `neoforge/src/test/.../B04ClockProgressMeasurementsTest.java`: seven tests for all 36 barrel identities, all 40 excluded Cells, logistics, high raw values and sensor saturation, signed spawner delays, removed-source guards and actual tap-session read purity across both hosts.
- Existing `B04SensorProgressMeasurementsTest.java`: narrowly rename `spawnerYieldsZero` to `spawnerYieldsSpawnDelay` and assert 20/Long.MAX_VALUE. Existing ordinary-chest/non-mass and other unsupported assertions remain unchanged.
- New `neoforge/src/main/.../B04ClockProgressSensorGameTests.java`: five operating native cases.
- New `neoforge/src/main/.../B04ClockProgressSensorLifecycleGameTests.java`: six lifecycle native cases.

There is no new sensor identity, registry, recipe, locale, generated resource, panel renderer, runtime/post dispatcher, routing algorithm or persistent schema. Sensor identity dispatch remains 19/21.

## Legacy references

Legacy source is read-only `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`; these paths are relative to `legacy-reference/src/main/java/`:

- `gregtech/tileentity/sensors/MultiTileEntityProgressmeter.java:43–58`: progress interface first; vanilla block-spawner current countdown with maximum Long.MAX_VALUE; unsupported source 0/0.
- `gregapi/tileentity/tank/TileEntityBase08Barrel.java:55,60–84,189–207,278–279`: authoritative sealed/max clocks, saved sealed time, ephemeral maximum/recipe, discovery/full/completion transitions and direct getters.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:2136–2171`: wood/plastic/metal/logistics fluid-barrel identities, including dedicated Bronze/Invar/Stainless hosts.
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160`: post sampling, signed-int saturation, ring value average/latest maximum, modes and 16-bit display.
- `gregapi/tileentity/machines/MultiTileEntityBasicMachine.java:815–851,1018–1019`: inspected only to bound the remaining provider task; blocked raw-work and successful-output semantics prevent treating the old tick-only proposal as implemented parity.

Pinned NeoForge 21.1.230 / Minecraft 1.21.1 source-jar `BaseSpawner` and `SpawnerBlockEntity` establish the private live int, public logic getter, natural nearby-player server countdown and vanilla short-valued `Delay` serialization. The exact field access is validated at transformed compilation and native runtime, as detailed below.

## Behavior preserved

### Barrel identity and clocks

The 36 fluid-barrel definitions are 14 wood, one plastic, 20 metal and one logistics. `BronzeDrumBlockEntity` hosts 32102 Bronze, 32064 Invar and 32716 Stainless; the other 33 use `CatalogFluidStorageBlockEntity`. They do not include the 13 item-storage MassStorageBarrel identities from the earlier provider stage. All 40 Cells are excluded because their legacy inheritance is not the barrel progress contract. Logistics 32072 remains an eligible barrel even though ordinary no-seal operation yields 0/0.

Value/max are the existing live sealedTicks/maximumTicks. Initial discovery sets the ceiling without advancing value; later successful sealed ticks increment; the full tick remains visible before completion transforms fluid and resets both clocks. Reads do not synthesize elapsed time, normalize a zero maximum to one, reselect recipes, recompute maxima or substitute a completion latch. Existing overflow/reset and fluid admission policies are retained, not redesigned as new legacy parity.

Existing `gt6modern_barrel` mode/sealed_ticks persistence remains. Maximum and selected recipe are deliberately not saved: fresh world/item restoration can expose N/0, then real discovery exposes N/recomputedMax without advancing N. A sensor read cannot perform this discovery or end a busy transaction. Repeated measurements preserve the source and its fluid identity/components/count.

### Spawner live countdown

The provider reads current `getSpawner().spawnDelay` with raw maximum Long.MAX_VALUE. It preserves -1, 0, 20, 40000 and Integer.MAX_VALUE. Vanilla's save/load retains its own short representation; sampling through NBT would incorrectly narrow high live values and is not used. Reload evidence uses representable 1234 and verifies real TAG_SHORT. Nearby-player detection governs natural countdown; no player pauses it. Minecart/trial spawners are not added.

### Existing sensor pipeline

Existing missing/removed/non-FULL checks stay ahead of provider reads. Normal server Post samples the live source through the existing loaded-neighbor lookup; no sensing force-load is introduced. Signed-int saturation, ring average of value/latest maximum, mode math, display, six-face output/input exclusion, compact synchronization and persisted panel/ring settings remain. Spawner Long.MAX_VALUE is saturated to Integer.MAX_VALUE by the existing pipeline, not by the provider.

## Intentional differences

None introduced by this stage. Existing barrel execution/admission/persistence and vanilla's own short serialization are retained. D167's item/fluid-pipe accounting decision is unchanged. D130 remains the accepted basic-processing execution contract; it does not turn blocked tick counts into the pinned legacy raw-work quantity.

## Validation

Fresh focused `:core:test` selects 23 tests, all PASS, including 14 new clock tests and nine existing barrel/drum regressions. Fresh focused `:neoforge:test` selects 279 tests, all PASS, including seven new clock adapter tests and retained barrel, Progressmeter, sensor renderer/panel/codec and pipe regressions. The command exits 0 with no initial focused test failure. The AT change triggers a genuine rebuild of 5,364 Minecraft source files. The separately applied operating and lifecycle holders each pass `:neoforge:compileJava`; these compile checks do not rerun focused tests.

The official-command operating capture passes 5/5; the separate lifecycle capture passes 6/6. Each has matching method metadata and lime success marker, sends normal `stop`, and ends at process exit 0. They are development captures, not a full official native gate.

The complete official `qa/gametest_gate.py run` finishes with 799 discovered/accounted cases: 795 PASS and four required prerequisite FAIL, driver exit 1. The native report has no capture-integrity error or timeout. Exact per-ID comparison against the predecessor's788 cases/784 PASS/four FAIL records 11 added clock IDs, zero removed IDs and zero old-ID status changes. All 11 clock cases pass together with 14 pipe, seven electric, five predecessor Progressmeter and 16 pressure cases.

The four retained required failures are:

- `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`
- `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`
- `verifytreeproductsafteractualserverrestart`
- `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`

The restart case still fails at the same-JVM prerequisite guard. This run is not an independent server-restart experiment, and no new restart regression or full-green native gate is claimed. The other three are the existing normal-terrain prerequisites.

Full Gradle `test build` exits 0 with 3,968 Java tests PASS and zero failures/errors/skips. Of these, 3,965 run freshly: core 1,940, NeoForge 1,697 and migration-tools 328. The three localization-tools tests are UP-TO-DATE/reused and are reported separately. The full build includes the existing catalog/reviewed-content/generator verification, locale validation and machine-UI extraction gate; these are automated checks, not a manual client observation.

Fresh `python3 -m unittest discover -s qa/tests -p test_gametest_gate.py` passes all 53 tests, exit 0. The final protected-path comparison covers 89,304 paths and reports zero drift, including generated resources. All validation JVMs have exited.

The focused run used the provider/unit/config candidate; the operating and lifecycle holders were added and compiled sequentially before the complete native and full Java/build gates. No targeted fixture failure or repair occurred; both holders passed unchanged. Initial memory-admission waits held launch and are not test failures. Generated/rejected drafts that were never applied or run are not test failures. No fresh pass is inferred from a generated method count or predecessor report.

The validation records include `focused-result.json`, separate operating/lifecycle `targeted-result.json`, `native-result.json`, the 799-row `native-per-id-comparison.json`, `test-results.json`, `protected-source-drift.json`, native XML/discovery/COMPLETE artifacts, full command logs and exit files. They are bound to the actual ten code/test/config postimages; documentation appends do not alter that tested implementation.

Final validation summary SHA-256: `822a2669a896d547990d853798cea86985b6bc9d64699094eb61341bb52fe767`. The retained model provenance contains 123 files / 2,393,225 bytes; its manifest SHA-256 is `1d206a06c1bcf22bd1bb81e721b69d53c8936c4abee1a8eab57973792a91c9a4`. These identify the evidence for this candidate without inventing a publication commit.

### Evidence boundaries of the native cases

The two fermentation cases use actual loaded recipes: catalog 32070 consumes 2 mB thick potion and produces 1 mB weakness via `gt6modern:fermenter/potion_thick_to_potion_weakness`; Bronze 32102 consumes 2 mB milk and produces 2 mB spoiledmilk via `gt6modern:fermenter/f05_food_l605`. They observe natural discovery 0/41, every increment through 41/41, completion 0/0 and exact output. HIGHEST Post observes the source, and the following HIGHEST Pre checks the production LOWEST Post commit. FULL 41/41 and inclusive FULL 0/0 both yield 15; DISPLAY afterward yields 0. Percent/greater/display, compact server-side panel projections and physical signal/input exclusion are covered. No manual provider ticker, manual sensor commit or scheduler registration substitutes for these operating timing assertions.

The representative/busy case covers wood 32008, plastic 32715, catalog metal 32070, logistics 32072, Bronze 32102/Invar 32064/Stainless 32716 and excluded Cell 32600. It uses real catalog/bronze tap sessions and verifies repeated-read, drain/restore, NBT and fluid purity. The live-spawner case uses transformed access for the five signed/high-int values and verifies read/NBT purity. These synchronous checks have a different evidence boundary from naturally elapsed ticks.

The natural-spawner case starts at 40000, verifies three no-nearby-player ticks unchanged, then 39999/39998/39997 under three ordinary server ticks with a uniquely registered nearby FakePlayer, followed by three paused ticks after removal. The player is simulated. This is not a human multiplayer session, client visual observation or arbitrary-player-distance experiment.

The six lifecycle entrypoints are `catalogClockPhysicalLifecycle`, `drumClockPhysicalLifecycle`, `spawnerClockPhysicalLifecycle`, `catalogClockNonFullNeighbor`, `drumClockNonFullNeighbor` and `spawnerClockNonFullNeighbor`. Physical fixtures use ordinary ticking and production Post sampling. Barrel world/item shells preserve naturally earned N/0 and fluid state separately from the later physical-unload proof. Physical teardown requires non-FULL availability plus removed old source/sensor; final NBT/panel/ring/raw/dirty snapshots are taken only after teardown and held inert. Fresh chunk/source/sensor recovery restores final N/0 before actual recipe discovery N/1024; eight later ticks check dirty/index increments against elapsed server time. Replacement checks reject removed source identities and keep old sensor/provider snapshots inert. Spawner save/reconstruction retains actual short Delay 1234.

The separate non-FULL cases retain source identities and remove their FULL accessibility. After confirming the source `getChunkNow == null`, the fixture explicitly calls `SensorPostTickEvents.register(sensor)` once, then observes 45 natural zero/zero sensor Post samples without a new UNKNOWN ticket. The owner chunk is FULL-only and does not normally block-tick; these cases establish the sampling/no-force-load boundary using explicit fixture registration, not natural host registration. Explicit FULL restoration returns the same source and values. They do not stand in for actual block-entity teardown/reconstruction. These deliberately arranged chunks do not establish every possible ticket layout, and no real server-process restart is claimed.

Manual client visual acceptance is waived by the user. Automated panel/renderer/codec/resource coverage and real server synchronization remain required and are reported by the actual focused/full results. Native server-side compact panel projections are not a claim that a human client observed them.

## Documentation updated

- Append-only `docs/LEGACY_MAPPING.md`: direct-clock source classifications and the still-pending basic-processing work-unit boundary.
- Append-only `docs/PARITY_MATRIX.md`: current scope, behavior, source binding and actual validation.
- New `docs/reports/B04-CLOCK-PROGRESS-SENSORS-STAGE-2026-10-10.md`: this stage report.
- `docs/DECISIONS.md` is unchanged; no new decision is needed. D167 and B00 aggregate totals are unchanged. All existing bytes of the two appended documents are preserved as exact prefixes.

## Risks / TODO

The four native prerequisite failures above remain required and visible; the native gate is not all green. Exact-source publication/backup and independent review are still pending. This report supplies candidate evidence, not merge or COMPLETE_ON_MAIN approval.

Basic-processing Progressmeter remains unimplemented here. In pinned legacy, output blockage clears mMinEnergy and exposes raw work/work; successful full emission exposes 1/1 before the next idle state. The earlier registered all-other-phases progressTicks/durationTicks proposal is recorded in CLAIMS as unimplemented/paused; it requires an owner contract before implementation. A legitimate future provider must obtain phase/work quantities and the real transient completion event from the owner, or document an explicitly accepted sensor-unit difference. This stage does not modify B02 processing or B07 controllers to approximate it.

Bridge/extender forwarding and B03 battery/shaft/laser, B07 multiblock delegation and B08 radiation/neutron source boundaries remain open. Definition coverage does not mean all-definition native-world acquisition/acceptance. Existing vanilla `setChanged()` comparator second-hop behavior is unchanged.

## Next task

Finish this stage's exact-source publication/backup and independent review, then plan the corrected basic-processing owner contract and remaining forwarded-provider dependencies within B04. Do not treat the stage as whole-package completion or implement those next dependencies from this report.

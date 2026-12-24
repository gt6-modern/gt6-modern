# B04 — Complete container source-consumer stage

## Task

B04 — storage, transport and automatic control (retained T127D/T127E; historical P12-E08): complete the currently claimed five-sensor container source-consumer group. Historical catalog/control work remains under the existing B04 package; no new delivery package or aggregate task is created.

**State: ACTIVE / validated stage candidate with four actual required native prerequisites; exact-source backup/publication and independent exact-head review pending. Not COMPLETE_ON_MAIN.** This report does not declare B04 complete.

- Predecessor: PR381 head `12660947df51e7e83a61be4a7093c48b88aa0108`, tree `f4a09c71ed5c7587dd0568d51033614e49a4a422`.
- Scope/decision reservation: CLAIMS-only main [`74b6dd88f89b559042249abe6d8c03b2ca3e5558`](https://github.com/gt6-modern/gt6-modern/commit/74b6dd88f89b559042249abe6d8c03b2ca3e5558). It registers exactly three production, four new test and four document paths, and reserves D169/D170.
- Legacy source: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.
- Modern API source: Minecraft 1.21.1 in the pinned `neoforge-21.1.230-sources.jar` artifact.
- The earlier planning report left the six spring quantities undecided. The subsequent claim explicitly selects the modern source-style contract below; that earlier pending choice is no longer the current decision.

## Changed

The seven code/test paths below are applied together and bound by final hashes under Validation. Focused arithmetic/platform, targeted native, complete native, full test/build, Python and protected-source results are recorded separately. Exact-source backup/publication and independent exact-head review remain pending.

### Exact implementation and test window

1. `core/src/main/java/org/gt6modern/core/machine/sensor/SensorContainerMeasurements.java`: new pure callback-based dense/sparse item and tank arithmetic; raw long accumulation and one final unit division; no Minecraft/NeoForge/source identity.
2. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorContainerMeasurements.java`: preserve the old `measure(kind, items, fluids)` signature as a thin core delegate; add the bounded selected-Target source, loaded/live/loot, full Dump quantity and exact block-state integration.
3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`: only the private container measurement connection passes the selected target and necessary direct context. Existing sampling, Post dispatch, ring/mode/maximum and notification behavior stay unchanged.
4. `core/src/test/java/org/gt6modern/core/machine/sensor/B04ContainerSensorMeasurementsTest.java`: new formula, long, sparse/native-limit and kind-rejection unit evidence.
5. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesTest.java`: new platform adapter/source/guard/purity unit evidence.
6. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesGameTests.java`: new real sensor/source/route/loot/Dump operating evidence.
7. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourceLifecycleGameTests.java`: new complete-pair/source/relay availability, replacement and recovery evidence.

The four documentation paths are listed below. No resolver, Weight, MachineBlockEntity, transport/public facade, pool/provider algorithm, persistence schema, registration, resource or worldgen change is included. The current five sensors remain Itemometer31004, Stackometer31005, Fluidometer31006, Bucketometer31007 and KiloBucketometer31022; total identity dispatch stays 19/21.

### Core and platform ownership

Core owns quantity sums, positive-stack counts, exposed-slot maxima, tank amount/capacity totals and kind-unit conversion. All sums are raw `long`; tank totals are divided after the sum, never independently per tank. The existing SensorState owns the later signed-int clamp and existing average/display/output behavior. Three isolated INT_MAX quantities therefore have a raw sum of **6,442,450,941**, distinct from the eventual displayed/state clamp.

The NeoForge adapter owns exact registered identities, block state, selected target, platform callbacks and source/route guards. It reuses existing `Target`, `inventoryTarget`, `items(Target)` and `fluids(Target)` rather than adding a source-interface family, registry, recursive visitor, snapshot array or cross-tick cache. Reusing a physical inventory terminal for identification does not authorize bypassing the selected opaque route facade.

### Exact eleven fluid-block identities

A non-null fluid handler is authoritative, including empty contents or zero tanks. Only a null handler permits block fallback. Its maximum is always **0**, and it uses the existing selected legal loaded target. It never infers a volume from an arbitrary water tag, waterlogged state or unrelated `LiquidBlock`.

| Exact block identity | Fluidometer value | Bucketometer value | KiloBucketometer value | Boundary |
| --- | ---: | ---: | ---: | --- |
| Vanilla `Blocks.WATER` | Source 1,000; other states 0 | Source 1; other states 0 | 0 | No vanilla Kilo fallback |
| Vanilla `Blocks.LAVA` | Source 1,000; other states 0 | Source 1; other states 0 | 0 | No vanilla Kilo fallback |
| GT registered river | Source 1,000; other states 0 | Source 1; other states 0 | 0 | Legacy river drain is source-only |
| GT registered ocean | 1,000 for source and flowing states | 1 for source and flowing states | 0 | Legacy simulated drain is independent of `canDrain` |
| GT registered swamp | 1,000 for source and flowing states | 1 for source and flowing states | 0 | Same inherited drain contract |
| `liquid_extra_heavy_oil` | LEVEL0 source 1,000; other states 0 | Source 1; other states 0 | 0 | D169 |
| `liquid_heavy_oil` | LEVEL0 source 1,000; other states 0 | Source 1; other states 0 | 0 | D169 |
| `liquid_medium_oil` | LEVEL0 source 1,000; other states 0 | Source 1; other states 0 | 0 | D169 |
| `liquid_light_oil` | LEVEL0 source 1,000; other states 0 | Source 1; other states 0 | 0 | D169 |
| `gas_natural_gas` | LEVEL0 source 1,000; other states 0 | Source 1; other states 0 | 0 | D169 |
| `watergeothermal` | LEVEL0 source 1,000; other states 0 | Source 1; other states 0 | 0 | D169 |

The three surfaces and six spring bodies are compared by their existing registration identities, not by display name or broad class membership. The table gives sensor values, not pickup permission. The eleven-identity native case checks explicit source/state sensor quantities and read purity; modern source-only pickup consistency is a static API conclusion, not a claim that this holder executes a pickup. Ocean/swamp flowing-state readings intentionally follow legacy simulated drain even though source eligibility for pickup is separate. A direct or Universal selected fluid block can supply fallback; a nontransparent TANK/BOTH facade does not gain a remote block-source fallback just because water exists behind it. Real tanks continue to provide tank information.

### Full Dump quantity without changing its provider

The current public Dump facade displays capped/native stacks. Sensor quantity must instead reach the existing pool's complete quantity for an exposed active slot, **after** the original handler/slot/visibility/source/relay/cover/active/removed gates qualify that read. A closed or zero-slot facade must not become a path to the pool. The existing sparse cursor supplies only active slots for quantity reads; hidden slots contribute zero. Itemometer maximum still sums every exposed native slot limit, including tombstones. Stackometer maximum is the exposed slot count, with value counting positive visible entries only.

Avoiding tombstone stack reads does not make all work O(active): native capacity metadata still costs **O(savedSlots)**. Public stack display, native 1/16/64 limits, extraction/transfer, pool int saturation, stable historical slot IDs, save data, dirty behavior and schema remain unchanged. The operating candidate independently accounts for six fixture-owned slots, two tombstones and one reactivated entry: quantity delta 1,043 = 7 + 3 + 33 + 1,000, native-limit delta 162, active-entry delta four and saved-slot delta six. The first operating Dump case passes with these deltas; final combined-source regression remains required. The isolated-unit raw 3 × INT_MAX oracle does not authorize loading that amount into the overworld-global native pool. Native cases use a modest **1,043-item fixture-owned UUID-tagged total including one 1,000-item entry**, preserve unrelated contents, and clean only their own items. They must stabilize the real Dump's automatic output with a legitimate obstruction rather than a cached reading or disabled sensor.

### Complete read-only loot and double-chest sampling

[D170](../../reference/DECISIONS.md#d170--b04-complete-container-read-only-availability-sampling-2026-10-10) rejects pending loot before slot/quantity/content access. The terminal loot key is checked first. For an exact chest, the existing loaded-endpoint path handles partner availability and obtains the native handler. Public `InvWrapper.getInv` and `CompoundContainer.contains` identity checks then establish the actual participating halves; the partner loot key is checked before `getSlots`, `getStackInSlot`, `isEmpty` or quantity sampling. Acquiring that handler and inspecting wrapper/compound identity are not content reads. The far-half loot key is therefore not claimed to be checked before capability acquisition. No arbitrary neighboring chest, reflective field traversal or generic container graph is introduced.

Pending loot on **either actual participating half**, or a required partner that is non-FULL/missing/removed/stale, makes the **entire Itemometer/Stackometer sample 0/0**. A resolved near half must not be read before discovering a pending far half. The converse order is equally important. Never report a partial value with a full 54-slot maximum or quietly downgrade to 27 slots. On recovery, resolve current identities afresh and resume ordinary samples.

The original facade remains the reading route for opaque INV/BOTH contexts; physical terminal discovery supplies identity checks only. This preserves side, source/relay cover and other availability rules. A legitimate loaded no-BE inventory source such as **COMPOSTER** stays on its native facade path. A rejected/masked required BE is a different case and cannot be revived through another capability query.

A valid full chest retains 54 exposed slots for Itemometer/Stackometer. Itemometer maximum is the native slot-limit sum, including the platform's current default container maximum rather than assuming 64. Weight remains independent: it reads the adjacent 27-slot half, with no new dependency on the far half. The near 1/far 3 oracle is Itemometer 4, Stackometer 2, full 54 capacity, while Weight continues to describe near 1 only.

Reading never clears a loot key or forces `unpackLootTable`. Normal opening may resolve contents. The required native opening path uses a connected simulated creative ServerPlayer, ordinary `useWithoutItem` and `ChestMenu`; it is not a human/survival multiplayer test. After vanilla generates the loot, production sampling must recover naturally, with key/seed/content changes attributable to opening rather than to the sensor.

### Lifecycle and sampling contract

Unavailable complete-container reads produce a **normal 0/0 sample**, not D168's environmental skip. Existing ring/index and `lastReading` advance, current maximum becomes zero and average history can retain earlier value until normal samples replace it. FULL remains **15 at 0 >= 0**; percentage and all other modes follow the existing implementation. A guard is not a blanket redstone-off operation.

Direct/eight-profile routing retains input-opposite, extender front/second, bridge opposite-side and no-chain behavior. Loaded legal no-BE blocks remain distinguishable from rejected/masked BEs. No provider tick, drain, pickup, inventory open, chunk ticket or force-load is added by measurement. Existing container normal-tick scheduling remains; this is not full legacy all-sensor Post parity.

Native proof must separate: controlled non-FULL measurement-layer observations; natural ordinary block ticks; actual removed/old-instance replacement; and physical unload/rebuild with fresh instances. Calls to `onChunkUnloaded`/`clearRemoved` in an operating fixture establish only the explicit active/lifecycle-hook gate; independent physical chunk unload/rebuild belongs to the lifecycle holder. At least 45 naturally elapsed source/relay/partner non-FULL observations must retain the unavailable state without the measurement path forcing it FULL. The earlier known host attachment refresh/comparator/callback boundaries are not generalized into a whole-world no-load guarantee. Real redstone consumers and ring/current-max/mode behavior require ordinary sampling evidence rather than only direct helper calls.

## Legacy references

All pinned links use `3703e40308c8c030763fd6297dea8b210d2a77b1`; paths are relative to the legacy `src/main/java/` directory.

- [MultiTileEntityFluidometer.java:46–76](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityFluidometer.java#L46-L76), [MultiTileEntityBucketometer.java:46–76](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityBucketometer.java#L46-L76), [MultiTileEntityKiloBucketometer.java:45–72](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityKiloBucketometer.java#L45-L72): tank precedence, long totals, unit division, vanilla special-case asymmetry and block maximum 0.
- [MultiTileEntityItemometer.java:43–72](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityItemometer.java#L43-L72), [MultiTileEntityStackometer.java:43–72](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/sensors/MultiTileEntityStackometer.java#L43-L72): sided/fallback quantities, positive stack count, slot maxima and `Display_Fluid` exclusion.
- [MultiTileEntityEnderGarbageDump.java:118–124](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/inventories/MultiTileEntityEnderGarbageDump.java#L118-L124), line168: full global quantity, stable inventory size and INT_MAX legacy limit. `gregapi/data/CS.java:1368–1392,1474–1485` supplies stable garbage slots/merge and reload context. `TileEntityBase06Covers.java:320–322,375` supplies cover slot override and default ascending accessible slots.
- `MultiTileEntityExtender.java:143–149,190–219,248–255,331–336,422`; `MultiTileEntityBridge.java:127–138,308–313,399`: transparency, inventory/tank facade and access-face rules.
- [BlockWaterlike.java:64–87](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/blocks/fluids/BlockWaterlike.java#L64-L87), line192; [BlockRiver.java:98–101](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/blocks/fluids/BlockRiver.java#L98-L101); `BlockOcean` and `BlockSwamp` inherit drain without an override.
- [BlockBaseFluid.java:78–105](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/block/fluid/BlockBaseFluid.java#L78-L105), [Loader_Blocks.java:146–153](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/a/Loader_Blocks.java#L146-L153), [Loader_Worldgen.java:782–787](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_Worldgen.java#L782-L787), `WorldgenFluidSpring.java:75`, `MultiTileEntityFluidSpring.java:113–119`: 125 mB quanta, six metadata15 bodies = 2,000 mB and metadata7/+8 refill behavior.
- [MultiTileEntitySensorTE.java:124–160](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/tileentity/machines/MultiTileEntitySensorTE.java#L124-L160): Post sampling, signed-int binding, history average, current maximum and FULL 0 >= 0.

The actual pinned NeoForge source artifact was read without launching a JVM: `CapabilityHooks.java:68–73` (COMPOSTER and chest registration), `InvWrapper.java:37–43,148–159`, Minecraft `RandomizableContainerBlockEntity.java:29,55–57`, `RandomizableContainer.java:81–99`, `CompoundContainer.java:16–33,60–62`, `DoubleBlockCombiner.java:36–51` and `LiquidBlock.java:66–77,110–112,193–199`. These establish lazy loot access, whole-chest wrapping, public identity inspection, partner lookup and source-only pickup; source inspection is not a native execution result.

## Behavior preserved

- Five existing sensor identities and formulas; raw long totals; sum-before-divide; final clamp/average/current maximum in existing SensorState.
- Authoritative non-null fluid handlers, block fallback maximum 0 and the vanilla Kilo asymmetry.
- Existing eight relay profiles, side selection, original opaque facades, cover gates, loaded/live checks and one-hop masking.
- Existing full-container 54 versus Weight near 27 distinction and native slot-limit maxima.
- Current normal-tick container versus Post transport/progress/pressure scheduling; mode/ring/latest maximum/notifications are not redesigned.
- Dump public display/transfer/pool/schema behavior and B01 spring providers/worldgen/pickup stay unchanged.

## Intentional differences

1. **D169 is newly explicit:** Modern six-spring source 1,000 mB differs from pinned generated finite metadata15=2,000 mB. Non-source modern bodies read 0 rather than reconstructing every old finite amount. D106 is background for the existing source-style model; it did not approve this sensor value or complete finite parity.
2. **D170 is newly explicit:** Pending loot or an unavailable required complete-chest partner yields one normal 0/0 sample. This read-only boundary changes the formerly reachable lazy-loot/partner access path; it is not attributed to a legacy guard. FULL output 15 and average residual are real consequences, not discarded edge cases. D168 skip remains environmental only.
3. **Existing differences retained:** Modern exposed slot limits, including native default container limits, need not equal legacy inventoryStackLimit. Full 54 container versus near 27 Weight and modern container normal-tick timing are preserved existing contracts, not new claims of universal legacy parity.
4. **Named unsupported boundary:** Unknown third-party `IFluidBlock` compatibility and a modern `Display_Fluid` carrier remain unresolved. No generic compatibility/name/tag mechanism is added. The six owned springs are explicitly included rather than misclassified as third-party pending work.

## Validation

### Final current result

**Evidence cutoff: 2026-10-10 15:49 UTC.** The official complete native gate reports **867 unique cases: 863 PASS / four actual required prerequisite FAIL**, COMPLETE present, driver/summary exit 1. **All 21 new container cases PASS together on the final combined source in this capture**. All 846 predecessor IDs remain and every old status is unchanged; exactly 21 IDs are added. The three normal-terrain failures and same-JVM restart failure remain required failures, not a whitelist, full-green result or independent-process restart proof.

Full Gradle `test build` exits 0 with **4,033 Java tests PASS**, zero failures/errors/skips: **4,030 fresh** (core 1,960 + migration 328 + NeoForge 1,742) and **three reused UP-TO-DATE localization tests**. **53 Python tests freshly PASS**, exit 0. The final **89,319-path protected-source comparison has zero drift**, with generated resources stable. This is not an all-fresh Java run and no datagen rewrite is claimed.

Final validation receipt `final-validation.json` SHA-256: `83a4d182c5e69148b60351fe9398cc129f583aea8e42db4d3e9e8a73d0d49839`. Publication and independent review still need to bind the exact candidate commit; predecessor clean review is not inherited.

| Gate | Actual result |
| --- | --- |
| Focused core sensor tests | 121/121 fresh PASS across nine suites: 20 new + 101 existing, exit 0, zero failures/errors/skips |
| Focused NeoForge adapter/regression tests | Repaired focused-r3 338/338 fresh PASS: 24 new + 314 existing, exit 0, zero failures/errors/skips |
| Targeted native operating | Composite first-six unchanged PASS + final-two r2 PASS; both captures normal stop/process exit 0 |
| Targeted native lifecycle | Separate official capture 13/13 PASS, metadata/lime markers, normal stop/process exit 0 |
| Complete native | 867 unique: 863 PASS/four required prerequisite FAIL, all 21 new PASS together; COMPLETE, driver/summary exit 1 |
| Per-ID comparison to 846 predecessor cases | All 846 retained with unchanged status; exactly 21 new IDs, all PASS |
| Final Gradle test/build | Exit 0; 4,033 Java PASS = 4,030 fresh + three reused localization tests; no failures/errors/skips |
| Project Python checks | 53/53 fresh PASS, exit 0 |
| Protected source/generated resources | 89,319 checked paths, zero drift; generated resources stable |
| Exact-source backup/publication and independent exact-head review | Pending |

The validator uses the pinned Gradle 9.2.1 distribution with `--no-daemon --no-configuration-cache --no-parallel --max-workers=1`. The actual full command ends in `test build`; no wrapper invocation or all-fresh localization run is implied. Focused core uses `:core:test --tests 'org.gt6modern.core.machine.sensor.*'`; focused NeoForge uses the 38 explicit selected suite filters retained in `run-container-platform-focused-r3.sh`. The complete native run uses the existing official QA driver and required reporter, with actual per-ID comparison rather than a fixed failure-count allowance.

### Final source binding

The final receipt binds the following seven paths. In particular, the unit hash includes the normal test-event registration repair, and the operating hash includes only the approved nullable-BE assertion correction after its first native attempt. Production code was not loosened for either fixture repair.

| Validated repository path | Final SHA-256 |
| --- | --- |
| `core/src/main/java/org/gt6modern/core/machine/sensor/SensorContainerMeasurements.java` | `428f65903941d76a519d21c11aeaa3ec337d96673dfe9e0cc02cf05315e3c37e` |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorContainerMeasurements.java` | `2364d8a590b935e463976101707d88993f608cd2333b3dda0ecd94c4f6fb8849` |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java` | `bef60a03a6ed06b622eb2daf82a156f1d27dfc6dc9114a7e6a97dda9f3824e22` |
| `core/src/test/java/org/gt6modern/core/machine/sensor/B04ContainerSensorMeasurementsTest.java` | `c795343544ef8166812945adf70993d91d73fe889844863ae080649fc4aca768` |
| `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesTest.java` | `b83e39344e87eddcc274d4184b86a37742612ea0c915f32ccc9b36a9ff8ca8f3` |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesGameTests.java` | `3182252dac3b8073e466b0cb83dff9b1bab9e245ff15d074269dc3ea74e14f0f` |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourceLifecycleGameTests.java` | `c45552c967df77c587c9a9a5e2682d4f12ef69bc14fa339f138a085d09f75de3` |

The local source copy has no top-level Git metadata. These hashes bind the tested source; they do not invent a new Git commit, backup version, publication result or independent review.

### Execution history retained

1. **Core focused:** The initial run applied only the two new core files and passed 121 fresh tests. It was not a full-group gate. Receipt `core-focused-result.json` SHA-256 `1ce44d4fe8275ada9a6d2ac890752fc214c70f3a5dde0c3a80d4102d9d0d65b5`.
2. **NeoForge r1:** Main `compileJava` passed. `compileTestJava` failed at new unit line 536 because `CountingPool` extended final `EnderGarbageItemPool`. The 24 new units and selected regressions did not execute; targeted lifecycle 13 was not started in that attempt. The repair used the real final pool by composition and handler access observations; it did not remove production `final` or change the provider.
3. **NeoForge r2:** Corrected test compilation passed, then 338 tests executed: **337 PASS / one FAIL**, exit 1. `unknownBlocksAreNotFluidSources` constructed a new `LiquidBlock` after registry freeze and failed with an intrusive-holder `IllegalStateException` at line 393 before its unknown-source exclusions executed. This was a fixture setup failure, not passing evidence for those assertions. Receipt `platform-focused-r2-result.json` SHA-256 `49dced1826fa03778e045605edf86e61d8cb81fcd159e979626e242252f91ddb`.
4. **NeoForge r3:** The unknown test block is registered through the normal test registration event, retaining the original exclusion assertions. **338/338 freshly PASS**, including all 24 new + 314 old cases; exit 0. Receipt `platform-focused-r3-result.json` SHA-256 `4f595a8c29be7d2b4204de301d851e21adc58086286e37825f2654644fbc6032`.
5. **Operating native r1:** First six cases PASS: five-sensor/eight-profile matrix; exact eleven fluid identities/states; nonfluid/empty-tank precedence; Dump full quantity/gates; normal single-container loot opening; natural ring/latest-max/lamp. Seventh `legalNoBlockEntityComposterRemainsReadable` FAILs because `GameTestHelper.getBlockEntity` requires an existing BE while the fixture expects no BE. The eighth, live facing, is NOT RUN. Normal stop/process exit 0 does not turn the capture's test status into PASS. Receipt `native-operating/targeted-result.json`; initial holder SHA-256 `ff711545b68bb4b3e473f619054ef25cf142516c526f882777a29f4bc6f91b7f`.
6. **Operating native r2:** A one-line nullable level lookup corrects that assertion. The final two cases PASS with metadata/lime markers and normal stop/process exit 0. First-six bodies/helpers stay byte-identical, so operating acceptance is composite **6 + 2**, not a freshly rerun eight-case group. Receipt `native-operating-r2/targeted-result.json` SHA-256 `7be1f8c0af41aa8e5d816d8e80a823024aeda93c3eec6426774cabd2c47bb0dc`.
7. **Lifecycle:** All **13/13** PASS in a separate official capture, with metadata/lime markers and normal stop/process exit 0. Receipt `native-lifecycle/targeted-result.json` SHA-256 `5f02dde4f8562b2fdf6156db464afad10924c76bdb56bead56903500b337f150`. It covers full 54/near 27 distinction, both pending-half orders, partner/source/relay non-FULL windows, physical reconstruction, removed/replacement identities and no-BE fluid transitions. Controlled runtime sampling remains distinct from whole-MBE/no-load assertions and from independent physical/natural-block-tick evidence.
8. **Complete native and full build:** The successful selected record is composite **6 + 2 + 13 = 21**; the later complete native gate freshly reruns all 21 together on final combined source. Final Gradle/Python/protected-source checks then complete with the results above. Earlier failures remain historical facts, not omitted attempts.

### Complete native artifacts and actual failures

Reporter artifacts are `full/native-report/discovered.tsv`, `results.xml`, `summary.json` and `COMPLETE`; actual old/new comparison is `full/native-per-id-comparison.json`. Receipt `full/native-result.json` SHA-256 `4353c0d74eb3baa38185558d22351552f28460e9083f6fbdb3fb920bcfe98df8`; summary SHA-256 `68928002ca9ebfed4f190b7aff3d2d8e9a7fae417c61bd386d0d9989c441f6fb`. The report is complete, without timeout. All old IDs/statuses are retained, including these four required failures:

| Required case ID | Actual prerequisite failure |
| --- | --- |
| `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` | Natural layer lifecycle requires normal terrain rather than flat fixtures |
| `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` | Natural ore lifecycle requires normal terrain rather than flat fixtures |
| `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` | Natural gate requires normal terrain |
| `verifytreeproductsafteractualserverrestart` | Verification rejects prepare/verify in the same JVM; an actual stop/restart is required |

No required flags or comparison rules are relaxed. No independent-process restart was run for this group. The complete capture is not all-green.

### Coverage and proof boundaries

- Core and platform cases cover full item/positive-stack quantities, mixed native limits, long totals, sum-before-divide, sparse active/tombstone access, zero-slot/hidden gates, authoritative zero-tank handlers, exact block classification and unsupported-kind rejection. Isolated 3 × INT_MAX raw sum is not a native global-pool fixture.
- The native eleven-identity case checks each source/LEVEL 0,1,7,8,15 state through direct and both Universal routes with explicit unit oracles and repeated read-purity checks. Modern pickup consistency comes from the inspected pinned LiquidBlock API. The new holder does not execute pickupBlock or drain and does not prove legacy finite-fluid parity.
- Native Dump uses six fixture-owned slots, two tombstones and one reactivated entry; quantity delta 1,043 = 7 + 3 + 33 + 1,000, native-limit delta 162, active delta four and saved-slot delta six. Original source/relay gates, pool/NBT purity and scoped cleanup pass. Explicit `onChunkUnloaded`/`clearRemoved` calls prove active-hook gating only; physical unload/rebuild is separate lifecycle evidence.
- Native single chest/barrel and both double-chest pending orders preserve unresolved loot until ordinary connected mock creative ServerPlayer `useWithoutItem`/`ChestMenu` opening. This is normal simulated-player menu behavior, not human/survival multiplayer. Complete 54 Item/Stack and near 27 Weight retain separate semantics.
- Non-FULL source/relay/partner windows have at least 45 naturally elapsed controlled production-sampling observations. They do not establish that the unchanged entire `MachineBlockEntity.serverTick` or arbitrary comparator callbacks cannot load a neighbor. Natural recovery and removed/new-instance physical reconstruction are independent evidence, with panel/ring/facing/source persistence and old-instance inactivity checks.
- Five sensor hosts, direct/eight-profile matrices, six directions/live facing, normal ring/current-max/mode and real lamp behavior pass. D170 0/0 advances sampling and FULL remains 15; this is not D168 skip.
- Full test/build reruns core 1,960, migration 328 and NeoForge 1,742 freshly; localization three is reused. `full/test-results.json` SHA-256 is `5b7d86b304f5177c6c8baa5cca4c776e3b92f65e129c387a10d105b718a3f3b6`. Python output records 53 tests/OK. `full/protected-source-drift.json` records 89,319 checked paths and an empty drift list, with generated resources stable.

### Predecessor comparison baseline only

PR381 head `12660947df51e7e83a61be4a7093c48b88aa0108` had 846 native cases (842 PASS/four actual required prerequisite FAIL), 3,989 Java passes (1,718 fresh NeoForge + 2,271 reused) and 53 fresh Python passes. Those receipts are the baseline for the actual comparison, not a substitute for this stage's 867-native/4,033-Java/53-Python results or its pending independent exact-head review.

The documentation preparation reads source and receipts and writes isolated Markdown only. It launches no JVM/Gradle/tests and does not supply a second independent runtime-validation claim.

## Documentation updated

- `docs/LEGACY_MAPPING.md`: EOF-only named mapping, exact source identities and supported/pending boundaries.
- `docs/PARITY_MATRIX.md`: EOF-only stage scope, actual focused/full evidence and remaining publication/review status.
- `docs/DECISIONS.md`: EOF-only D169 spring quantity and D170 whole-container read-only sampling decisions.
- `docs/reports/B04-CONTAINER-SENSOR-SOURCES-STAGE-2026-10-10.md`: this new report.

All old bytes remain a prefix of the three ledger candidates. Shared B01/B04 EOF edits must be integrated serially on current preimages; another owner's independent append is retained, never replaced by a whole-file old candidate. B00 aggregate ledgers/counts and all historical statements remain untouched. Decision reservations must be rechecked against current main/branch before publication.

## Risks / TODO

- The complete native gate retains four actual required terrain/restart prerequisites; it is not full-green or independent-process restart proof. The 21 new cases and every old status are accounted for.
- Exact-source backup/publication and independent exact-head review remain pending. No commit, backup version or review completion is presumed by this documentation candidate.
- D169 intentionally does not restore legacy finite-fluid quantities. Modern source-state quantity/purity has native evidence; pickup consistency is a static API conclusion, not a newly executed pickup.
- D170 intentionally changes unavailable/pending complete-container samples to normal 0/0, retaining FULL 15 and average history. Controlled non-FULL tests and mock players carry the proof boundaries recorded above.
- Dump capacity metadata remains O(savedSlots); this stage does not redesign storage or claim O(active) total complexity.
- B04 remains ACTIVE. BasicProcessing phase/work stays paused under B02; B03 battery/energy/rotation and named Brass/Bronze telemetry, B07 valid part-to-controller routing, B08 neutron sources, fluid-pipe residual thermal telemetry, portal cross-world/lifecycle and other package acceptance remain outside this group. A tank temperature is not proof of empty-pipe retained heat.

## Next task

Finish this same B04 container source-consumer group's exact-source backup/task-branch publication and independent review, then stop this functional stage. Do not begin another provider/sensor package or claim whole-B04 completion from this report.

## P2 review repair — declared pairs must not use half-only wrappers

### Scope and published baseline

**Status: same B04 container source-consumer stage, P2 repair validated; exact-source backup/publication and independent exact-head re-review pending.** The preceding candidate was published as PR381 head `887fe4fde481b2d93d367160fc56965b606c6389`. The prior report above is preserved verbatim, including its evidence cutoff, then-pending publication state, source hashes, failed attempts and validation totals. It remains historical evidence for that source, not proof of this newly identified case or an independent clean review.

The [Codex P2 finding](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4238282348), posted 2026-10-10 16:10:29 UTC against that exact head, identifies `SensorContainerMeasurements.checkedChestEndpoint` lines 262–263. This correction remains in the same group; no battery/provider follow-on is started.

### Finding and bounded correction

The source can remain LEFT/RIGHT while its loaded partner has incompatible block identity, chest type or facing. Existing `CatalogItemPipeRuntime.chestEndpoint` supplies a near-half `InvWrapper` for those transport cases. The sensor's non-CompoundContainer branch previously returned that wrapper unconditionally, silently measuring 27 slots instead of D170 whole-container 0/0.

The corrected sensor branch accepts a non-compound wrapper only when the terminal state is genuinely SINGLE; otherwise it rejects the handler so the existing ordinary path submits 0/0. Compound participant/loot checks and original opaque route facades remain unchanged. The transport endpoint keeps its own half-container behavior. Resolver, Weight, core formulas, runtime cadence, sources, schema and D169/D170 meanings are untouched. This enforces an existing decision and creates no new intentional difference.

Inspected context: published `SensorContainerMeasurements.java:251–285`; `CatalogItemPipeRuntime.java:453–490`, with loaded mismatch branches 473–481 returning the near-half wrapper; pinned modern `DoubleBlockCombiner.java:30–56`, whose incompatible-pair fallback is a Single result. Pinned legacy `MultiTileEntityItemometer.java:43–72` and `MultiTileEntityStackometer.java:43–72` remain count/max provenance. This rule belongs in the existing NeoForge complete-container consumer, not new core or transport policy.

### Regression and proof boundary

One new `malformedLoadedDoubleChestNeverFallsBackToNearHalf` GameTest is added to the existing lifecycle holder. Its original 13 tests/helpers remain byte-identical in the 60,966-byte prefix before the class closing brace. The 24 fixtures are two chest block types × two near LEFT/RIGHT states × three routes (direct, Universal 30255, opaque INV 30000) × Itemometer/Stackometer. Four partner incompatibilities per fixture cover different block identity, partner SINGLE, same partner type as near, and wrong facing: 96 strict malformed whole-container 0/0 assertions.

Before real sensor sampling, each variant establishes both positions in the same actual FULL chunk, a native near-only 27-slot wrapper and loot key null/seed 0. These preconditions isolate the complete-pair defect from non-FULL/pending-loot rejection. The same case passes genuine SINGLE 27, repaired complete 54 and Weight-near controls.

The public four-argument `setBlock` call (flags 2, recursion depth 0) deliberately holds the malformed transient state without ordinary neighbor-shape correction. This proves the consumer's behavior on that loaded state; it does not claim naturally broken chest-pair transitions. No new production test seam, ticket framework, source/provider or cache is introduced.

### Final P2 source binding

| Existing repository path | Published preimage SHA-256 | Validated P2 SHA-256 |
| --- | --- | --- |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorContainerMeasurements.java` | `2364d8a590b935e463976101707d88993f608cd2333b3dda0ecd94c4f6fb8849` | `0116043c47c8441e301557d04035a307fe610ebaf8f917f2c2b1eb72b21732ef` |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourceLifecycleGameTests.java` | `c45552c967df77c587c9a9a5e2682d4f12ef69bc14fa339f138a085d09f75de3` | `4bf4a9bfe5fdddc2fe1f541e78202b999dd2168016c74292442d0c0102dc1229` |

Only these two existing Java paths and EOF additions to the same four existing documentation paths belong to the repair. All published/B01 document prefixes are retained under the serial EOF protocol. No new decision ID, report path, package, B00 aggregate change or stage-publication commit is presumed.

### Actual P2 validation

**Evidence cutoff: 2026-10-10 16:39 UTC.** P2 `final-validation.json` SHA-256 **`24dd0f09402386d0ce0c5b696ce3d3bc2ac4731a73f6576aa455336208816235`** binds both source hashes above and the following results.

| Gate | Actual P2 result |
| --- | --- |
| NeoForge focused/regression | 338/338 fresh PASS, compile/test exit 0, zero failures/errors/skips |
| New single targeted native case | PASS, matching official metadata/lime marker, normal stop/process exit 0 |
| Complete native | 868 unique / 864 PASS / four unchanged actual required prerequisite FAIL, COMPLETE, driver/summary exit 1 |
| Comparison with published native 867 | Exactly one added ID, `malformedloadeddoublechestneverfallsbacktonearhalf`, PASS; none removed; all 867 old statuses unchanged |
| Full Gradle test/build | Exit0; 4,033 Java PASS = 1,742 fresh NeoForge + 2,291 reused (core 1,960 + migration 328 + localization 3), zero failures/errors/skips |
| Python | 53/53 fresh PASS, exit 0 |
| Protected source/generated resources | 89,320 checked paths, zero drift, generated resources stable |
| Backup/publication/re-review | Pending for this exact repaired source |

The new targeted receipt is `native-malformed/targeted-result.json`, SHA-256 `3b76d4e35f19ee8693d09806f5b70bbd233b51f4d6bc00699904e400335e4f0f`. Fresh P2 `focused-result.json` has SHA-256 `4f595a8c29be7d2b4204de301d851e21adc58086286e37825f2654644fbc6032`, with the P2 source binding establishing its context. The old 13 lifecycle cases were not repeated in a separate new targeted capture; all run again in the complete native gate, alongside the new case and all original 21 container cases.

P2 complete-native receipt `full/native-result.json` SHA-256 `27f0eb6c9892c51ef8a7e0e5a70c044b9cd430b86cbf2ae9c45a9d018528a218`; reporter summary SHA-256 `a9e523333546f1b833a91cfb684034e4a9f3094e18a415ec3e7283d34fb27a62`. Official `discovered.tsv`, `results.xml`, `summary.json`, `COMPLETE` and per-ID comparison are retained; the capture completes without timeout. The unchanged failures are the same three normal-terrain prerequisites and same-JVM restart verification listed above. They remain actual required failures, not a fixed allowance or full-green result; no independent-process restart is established.

The published-stage baseline remains 867 native/4,033 Java with 4,030 fresh +three reused/Python 53/protected 89,319. Its result is not rewritten or reused as a claim that these P2 checks ran. The P2 full Java total is also 4,033, but only NeoForge 1,742 is fresh; the 2,291 core/migration/localization tests are reused UP-TO-DATE. No all-fresh Java or datagen rewrite claim is made.

### Remaining status

The documented P2 behavior has focused, targeted, complete-native and build/source-protection evidence on the exact hashes above. Exact-source backup/publication and independent exact-head re-review remain pending. The review comment is not claimed resolved and no new head/backup version is invented. B04 stays ACTIVE; unrelated source/provider work and all earlier named package boundaries remain outside this correction.

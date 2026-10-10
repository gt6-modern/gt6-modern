# B04 — Pipe pressure sensors stage (2026-10-10)

## Task

B04 — storage, transport and automatic control: a bounded functional stage for the existing Gibblometer (31001) and KiloGibblometer (31023), reading real catalog fluid pipes. **ACTIVE / WIP; validated candidate with three known native terrain prerequisites, awaiting exact-source backup, publication and independent review.** This does not complete B04, all pressure providers, all sensors, or the fluid-pipe acquisition surface.

The initial stage used the 12-code-file / three-document window coordinated on main `56afe59d`. The necessary native weather-fixture isolation adds one test-holder path under the expanded **13-code/test-file / three-document** window registered on main `27c4eb61dbc310d04e79cf23fb7c6a0c6510bd69`. Earlier weight-stage head `3d3ec1bd5d641a1da663ccd7ec09a4b21d936976` and its [clean independent review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6093861781) certify the weight changes only. The completed weight-v3 backup is not a pressure-stage backup.

## Changed

Seven production files:

1. `core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java`: exact two-kind dispatch and signed raw-unit conversion.
2. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`: read-only long-valued sum of all channels and capacity times channel count.
3. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`: narrow optional actual-pipe pressure provider.
4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPressureMeasurements.java`: live loaded-neighbor lookup and conversion.
5. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`: pressure-family dispatch and post sampling.
6. `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`: pressure post commit, persistence dirtying, display updates and bounded explicit notifications with deferred dust retry.
7. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPostTickEvents.java`: pressure dispatch in the existing server-post registry.

Six test files:

- `core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorMeasurementKindTest.java`
- `core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorPressureKindTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04PipePressureReadingsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorPressureMeasurementsTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PressureSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolSmelteryRainGameTests.java`: dedicated native batch with before/after weather snapshot restoration; the existing rain-test body, 650-tick timeout and source-scaled water assertion remain unchanged. This is test isolation, not a production smeltery change.

The core owns pure classification/conversion. NeoForge owns actual pipe data, loaded-world resolution, lifecycle, post-phase delivery and platform notifications. Existing panel controls, resources, registry identities and versioned persistence are reused. No generic fluid capability, new pressure simulation, new renderer or new schema is introduced. Implementation candidates were generated with Viito CodeBuddy-CN/deepseek-v4.1-flash and reviewed/integrated separately; model output is not validation evidence.

## Legacy references

Pinned source: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, paths relative to `legacy-reference/src/main/java/`:

- `gregtech/tileentity/sensors/MultiTileEntityGibblometer.java:40–41`, `getCurrentValue` / `getCurrentMax`: provider long values divided by 1,000; absent provider returns zero.
- `gregtech/tileentity/sensors/MultiTileEntityKiloGibblometer.java:40–41`: same contract divided by 1,000,000.
- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:513–514`, `getGibblValue` / `getGibblMax`: sum of tank amounts and `mCapacity * mTanks.length`. Adjacent `getProgressValue` at 516 uses transferred amount, a different measurement.
- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:235–258`: source flow occurs in its pre-tick path.
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160,282–284`: server-post sampling, default rate one, ring averaging, current maximum, display/comparison modes and signal-change handling.
- `gregapi/util/UT.java:1565`, `Code.bindInt`: signed-int saturation after sensor-specific long division.

## Behavior preserved

- The existing 280 fluid-pipe definitions supply 1/4/9 actual channels. The reading is all-channel stored fluid against per-channel capacity times channel count, regardless of individual channel fluid identity. It is not physical pascals, transferred flow or arbitrary `IFluidHandler` contents. Runtime-family coverage does not prove every entry's survival acquisition.
- Aggregate in long first, then divide once by 1,000 or 1,000,000 using Java signed truncation; the existing `SensorState` subsequently clamps to signed int. There is no per-channel rounding or pre-division int clamp. Current catalog total capacities reach 24,000,000,000 raw units; nonuple totals reach 18,000,000,000. Checked addition/multiplication detect violations rather than fabricating an absent reading.
- The adjacent source is resolved with `getChunkNow` and the loaded chunk's existing block-entity map. Missing/unloaded/removed/wrong-type/non-fluid providers produce `(0,0)`. The reader retains no provider object and never ticks the pipe, advances its flow clock, resets telemetry, mutates channels or requests a generic capability.
- Pressure commits once in the existing `ServerTickEvent.Post` LOWEST phase on each ordinary server tick after normal pipe flow. It does not enter the EU/LU flow family or TPS's 20-tick cadence. Existing host identity/removal/chunk guards govern registry validity.
- Existing ring samples, current maximum, settings/facings and compact/current display state remain on their established persistence/synchronization paths. Each pressure sample dirties the host. Six physical output queries preserve input-face exclusion: input gives zero, the other five use the existing sensor output.
- Pressure's explicit notifier resolves direct and comparator second-hop targets through loaded chunks. Actual vanilla dust callbacks are guarded by the dependency closure of real dust cells; a transient six-bit face mask retries deferred callbacks on later pressure posts, including unchanged-output posts. No pending bits and no signal change means no dust traversal.
- This explicit-notifier boundary is not a guarantee that the entire post callback cannot load a chunk in every layout. Normal host `setChanged()` retains vanilla comparator side effects. Callbacks receive the real level, and lamp/other consumer behavior is not universally covered by the dust closure. Deferred dust may retain old power while a required dependency is unloaded; immediate clearing in every unloaded layout is not claimed.

## Intentional differences

None newly proposed. The stage retains existing platform/lifecycle contracts and introduces no new gameplay-divergence decision. Basic-machine, boiler, smeltery and multiblock pressure integration remains unimplemented here.

## Validation

Evidence cutoff: **2026-10-10 05:48 UTC; final code-validation results.**

- Focused core: **54 PASS reported FROM-CACHE** in the latest invocation; the same candidate had an earlier fresh 54-test pass. Cached execution is not presented as a new fresh run.
- Focused NeoForge: **125 fresh PASS**.
- Official-command targeted native development capture: **six PASS**, normal process exit 0. Exact targets: `gibblsingle`, `gibblquadruple`, `gibblnonuple`, `kilogibblsingle`, `kilogibblquadruple`, `kilogibblnonuple`. Method metadata and lime markers agree for all six.
- These six cases exercise both actual sensor families and 1/4/9-channel production pipes, mixed fluids and sum-before-divide, raw quantities above int range, two vertical orientations, ordinary server-post sampling, real lamp behavior and all six physical output faces.
- Three additional targeted native cases pass: scheduled flow/read-only conservation; sensor physical unload/save/restore; and removal/replacement. Together with the six tier cases, this is **nine targeted PASS**, not a combined-gate result.
- The final three targeted cases also pass with matching official method metadata/lime markers and normal server exit 0: source DISPLAY and GREATER lifecycle cases, and actual dust deferred-notification recovery. This brings the targeted total to **12 PASS**. The final native-holder SHA-256 is `de82f3278458db3b182150087e56c3c2ebbaf058076e9ce883e25338db387828`; this is a file identity, not a published commit or a full-gate certificate.
- Source lifecycle evidence deliberately has two phases. With the sensor region continuously FULL, its adjacent source remains non-FULL for 45 ticks: natural post sampling reports zero and does not force the source back to FULL. Keeping the sensor FULL at ticket level 33 can leave its source loaded at level 34 even though `getChunkNow` is null. Therefore this first phase is not described as physical teardown. Releasing both regions’ tickets then proves that the old sensor and pipe are truly removed; fresh restoration recovers saved configuration and source quantities, registers the fresh sensor through one production server tick and resumes measurement on natural post callbacks.
- The initial source fixture failed because it treated `getChunkNow` null as proof of complete unload. The fixture was corrected against the Minecraft chunk-ticket contract; that failed assertion does not establish a production no-load defect. The dust case demonstrates dependency FULL inaccessibility/recovery, actual EAST pending-bit set-to-cleared transition and consumer recovery. It does not claim that the dependency chunk object was physically destroyed.
- The first complete combined native capture is **758 total / 753 PASS / five FAIL**. All 12 pressure cases pass and no previous case ID is removed. Four failures are retained terrain/restart prerequisites; one previous case regresses: `smelteryopenwarmrainaddssourcescaledwateronitssixhundredtickphase`. At that point this was a new red result, not a full pass or a no-regression result. Isolation establishes that the original smeltery case passes alone. Running it with the solar case through two markers in one batch reproduces the smeltery failure and a solar roof-recovery mismatch (expected 32, actual 16), without any pressure test participating. This supports a shared-weather test interaction, not a proven one-way causal claim. The necessary repair gives the smeltery test its own batch and snapshots/restores weather before/after that batch; its original body, timeout and water assertion remain unchanged. The repaired two-marker control passes **2/2** through one `runthese` invocation using distinct `defaultBatch` and `tool_smeltery_rain` batches, matching official method metadata/lime markers and normal process exit 0. The first control observation was INVALID because the real runner cleared forced chunks at the batch transition, leaving a completed marker non-FULL; it was not a test failure. The corrected observer only reloaded the already-completed solar marker chunk before reading it, without retriggering the test or changing weather. The completed second combined-native capture is **758 total / 755 PASS / three required FAIL**, native driver exit 1, all three requiring normal terrain. All 12 pressure cases, the isolated smeltery case and the solar case pass. Against the previous weight 746-case report, no previous ID regresses; the sole old-ID status change is `verifytreeproductsafteractualserverrestart` from FAIL to PASS. This is an actual pass on the existing world, not a fresh-world run or a separately controlled restart experiment. The initial 758/753/5 report, failing pair control and INVALID observer capture remain separate historical results.
- Full `./gradlew test build` completes with **exit 0; 3,874 Java tests PASS**, no failures/errors/skips: **3,871 fresh** (core 1,914; NeoForge 1,629; migration 328) and **three reused UP-TO-DATE localization tests**. All **53 Python tests freshly PASS**, exit 0. Automated panel/compact-packet/rendering/resource regressions remain included in these code gates.
- **89,285 protected paths have zero drift** before/after the final code gates, including unchanged generated resources. This protects other owners’ content; it is not an all-280 acquisition claim.
- The three final required native failures are `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` and `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, each requiring normal terrain rather than the current flat fixture. These prerequisites are not waived. Previous weight full gates, backup and review are not substituted for pressure evidence. No full-green native, real-multiplayer or manual client-visual claim is made; the manual visual waiver does not waive automated renderer/sync/resource checks.

## Documentation updated

- This report.
- Append-only `LEGACY_MAPPING.md` heading: **B04 pipe pressure sensor source mapping (2026-10-10)**.
- Append-only `PARITY_MATRIX.md` heading: **B04 pipe pressure sensor stage (2026-10-10)**.

Existing weight review addenda and all other owners' entries are preserved. `DECISIONS.md` is unchanged.

## Risks / TODO

Exact-source pressure backup, publication and exact-head independent review remain pending. The three required normal-terrain native prerequisites remain open. Targeted source lifecycle and dust results establish their tested layouts and accessibility/teardown boundaries; they do not establish universal no-load behavior for every post-notification consumer layout.

The two pressure kinds bring the implemented sensor-kind inventory to 18 of 21 for their supported provider subsets. Progressmeter (31018), Geiger Counter (31020) and Tachometer (31019) remain unsupported. Basic-machine input tanks, boiler steam, smeltery and multiblock pressure sources remain separate provider work. Whole-B04 acceptance, real multiplayer and outstanding acquisition/provider gaps remain open.

## Next task

Finish this pressure stage's outstanding acceptance and independent-review boundary. A later B04 Progressmeter stage may consume source-matched ready providers under its own approved window; no such implementation is included here.

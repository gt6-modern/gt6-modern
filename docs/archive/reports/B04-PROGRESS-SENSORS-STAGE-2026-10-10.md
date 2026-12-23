# B04 — Progressmeter two-provider functional stage

## Task

B04 storage, transport and automatic control: enable the existing Progressmeter 31018 for real mass storage and catalog redstone wire. B04 remains ACTIVE under its existing owner and [PR #381](https://github.com/gt6-modern/gt6-modern/pull/381). This is a functional-stage candidate, not package completion or merge approval.

Scope is the registered ten-code/test-file plus three-document window. Claims registration is recorded by the coordinator on main `29e460d028ba3f8de881ec008e41a59b13733947`. The source baseline is pressure-correction head `24e6eeef076d03044bb7e78de62f261785c11b55`, which has a [clean independent pressure review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6095143308) and verified v5 backup. Those are baseline evidence, not progress-candidate validation.

## Changed

The ten-code/test-file window is:

1. `core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java`
2. `core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorMeasurementKindTest.java`
3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java` (new)
4. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java` (new)
5. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`
6. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPostTickEvents.java`
7. `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
8. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ProgressSensorRuntimeTest.java` (new)
9. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ProgressSensorGameTests.java` (new)
10. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PressureSensorGameTests.java` (private-name reflection adaptation only)

Core owns the exact Progressmeter identity/classification and divisor 1; it does not import Minecraft APIs. NeoForge owns adjacent loaded-chunk/existing-block-entity lookup, provider adaptation, post registration/commit and native physical-consumer tests. Existing core `SensorState` owns averaging, saturation and modes. No provider implementation, registry, MachineBlock, renderer, public API, common datagen or generated resource is changed.

The host adds a progress post wrapper and shares the reviewed pressure notifier via six private identifier renames: pending face mask, missing-dependency array, 100-post countdown array, neighbor notifier, retry helper and dependency checker. Pressure entrypoints and algorithms remain; the pressure test file only updates ten reflection/error-string literals. The prior 16 pressure cases must remain in the combined regression gate.

## Legacy references

All references are under `legacy-reference/src/main/java/`, pinned to GregTech6 commit `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregtech/tileentity/sensors/MultiTileEntityProgressmeter.java:43–58`: `ITileEntityProgress` value/max first, vanilla spawner second, otherwise zero.
- `gregapi/tileentity/inventories/MultiTileEntityMassStorage.java:553–554`: stored slot-1 whole count / `mMaxStorage`.
- `gregapi/tileentity/connectors/MultiTileEntityWireRedstoneInsulated.java:174–175`: `(1000*mRedstone)/MAX_RANGE`, max 16000.
- `gregapi/tileentity/connectors/MultiTileEntityWireRedstone.java:35`: bare wire extends the insulated class and inherits its progress methods.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:1895–1902`: bare 27000/27050/27500 and insulated 27006/27056/27506, covering RedAlloy, Signalum and Lumium.
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160,282–284`: every-tick server-post sampling, signed-int clamp, ring average, latest maximum, mode logic and 16-bit displayed value.

## Behavior preserved

### Exact real providers

Mass storage reads `massStorage().wholeCount()` and `capacity()`. Fractional `partialUnits` are excluded. Insertion-slot items are not added to the reading: ordinary modern insertion is already reflected in whole storage and must not be counted twice. Transfer-cover permissions do not suppress this raw telemetry.

All six modern `REDSTONE_WIRE` definitions expose the existing `CatalogRedstoneRuntime`; the adapter reads `progressValue()` and max 16000. Bare 27000 is not an insulated fixture. Both bare and insulated legacy classes share the relevant source contract. Fractional attenuation is preserved rather than rounding to the 0–15 physical signal. Even a level 15 input does not redefine the maximum to15000.

The adapter checks exact measurement kind, server side, input-side position, loaded chunk and an existing nonremoved block entity. It does not request capabilities, create block entities, tick providers, advance transfer clocks, mutate their inventories or cache source instances. Missing, removed, unloaded/non-FULL-accessible and unimplemented providers yield `(0,0)`.

### Sampling, persistence and physical output

Progress registers for every server post and is dispatched before the TPS modulo 20 branch. Ordinary sensor tick does not sample progress a second time. The provider pair passes through existing `SensorState` clamp, ring average, latest maximum and mode behavior. Existing configuration, display and sync schemas remain in use.

The host dirties persisted samples unconditionally and sends the existing client update when the displayed value changes. Explicit notification runs on signal change and retries pending dust even when output is unchanged. Existing physical weak-power/input-face semantics are retained; no strong-power feature is added.

The shared pressure notifier retains per-face missing dependencies and a 100-blocked-post refresh. Direct unavailable neighbors stay pending. Dependency arrival, expiry or changed signal permits the reviewed topology refresh; resolved faces clear their state. First/full topology scans remain O(reachable dust), without a hard per-scan bound or new benchmark claim.

Loaded-chunk measurement and explicit notifier queries do not establish a universal no-force-loading guarantee for the entire post. Normal `setChanged()` retains vanilla's implicit comparator callbacks and known second-hop layout boundary. Likewise, a source becoming non-FULL-accessible is not itself proof of actual chunk/block-entity teardown. Native observations must distinguish these cases.

## Intentional differences

No newly approved gameplay divergence. This is partial provider coverage: vanilla spawner and the other legacy providers/forwarding paths remain unimplemented and return zero. This limitation is recorded as `DROP_PENDING`, not full progress parity.

Existing generic panel and `~` symbol are reused. The pinned sensor uses a light-blue scale symbol, so reuse is not a claim of pixel-identical legacy presentation. No new user-visible strings, locales, assets or persistent schema are introduced.

## Validation

**Evidence cutoff: 2026-10-10 08:08 UTC. Validated stage candidate with four required native prerequisites; exact-source backup, publication and independent review pending.** No test totals or passing results are inferred from previous pressure/weight candidates, generated test source or the number of test methods.

At this cutoff:

- The first focused attempt compiled successfully. Core 34/34 passed; NeoForge 154/155 passed. The sole failure was the insertion-slot unit fixture assuming a host with no level performed active automatic insertion, not a demonstrated production measurement failure.
- The fixture correction uses an active standalone runtime to accept insertion, checks empty slot 0/whole 3, then uses normal save/load into a real host and measures 3/capacity. Native tests retain responsibility for real world activation. The failed first capture is retained. The corrected helper suite passes 17/17 freshly; the other 138 first-run NeoForge passes remain applicable. There was no second fresh 155-test invocation.
- The applied native holder contains five scenarios: whole/fractional mass insertion, vertical-source six-face behavior, attenuated two-wire progress, mass-storage physical unload/save/restore plus host replacement, and source non-FULL 45-tick observation/recovery. The latter registers once through serverTick after the source becomes non-FULL. Holder SHA-256 is `b55a9393eb0c6478d662dba5d9b2cc8a4fe935e4d426ba718b82d1c6de077537`. All five pass in the official-command targeted development capture, with matching method metadata and lime markers, a sent normal stop command and process exit 0. This does not replace the full combined native gate.
- The full official native gate (`python3 qa/gametest_gate.py run --repo-root <checkout> --report-dir <evidence>/full/native-report --timeout 1800`) completes with 767 cases: 763 PASS and four required prerequisite failures, driver exit 1. All five new progress cases and all 16 pressure cases PASS together. Compared with the pressure-correction 762-case report: zero removed IDs, zero old-ID status changes and exactly five new IDs.
- The four failures are `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`, `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, and `verifytreeproductsafteractualserverrestart`. These retain three normal-terrain prerequisites and the same-JVM restart guard. This run is not full-green native and does not establish an actual restart.
- The current candidate's 16 pressure cases verify the common notification algorithm, including deferred unchanged-output recovery; the five new progress cases verify progress's real output and lifecycle paths. No separate progress-only deferred-dust fixture is added. These are current-candidate results, not reused historical pressure passes.
- Full Gradle `test build` exits 0: **3,907 Java tests PASS**, with no failures/errors/skips. **3,904 freshly execute**: core 1,917, NeoForge 1,659 and migration 328. The three localization tests are UP-TO-DATE/reused. The official full gate used the installed Gradle 9.2.1 launcher with the pinned Java 21 runtime and equivalent `test build` tasks; the exact invocation is retained with the validation evidence.
- **53 Python tests freshly PASS**, exit 0.
- **89,290 protected paths show zero drift** across final validation, including generated resources. Source-binding records preserve the pressure baseline, ten-file candidate and the two approved pre-full changes: insertion fixture correction and five-case native holder. No later runtime change is included in these results.
- Exact-source backup, publication and independent review for progress remain pending.

The initial focused failure and corrected-helper rerun remain separate captures. The later full suite freshly executes all core/NeoForge/migration tests, so its results are not inferred by summing the focused attempts. Targeted-five and combined-native reports likewise remain distinct. Historical normal-world/restart proofs do not erase the four current prerequisite failures.

The focused suites cover exact 19/21 identity dispatch, unsupported-source rejection, whole/partial/insertion telemetry, wire integer/fractional scaling, provider read purity, every-post/non-20 timing and existing mode/averaging/latest-max behavior. Native cases exercise registered sensors, real connected consumers, vertical-source/six-face queries, persistence/update decode, removal/replacement and source recovery. The source non-FULL case observes a continuously present sensor for 45 ticks and then recovery; the separate lifecycle case requires physical removal of the old sensor/source hosts before persisted restoration. Non-FULL accessibility is not relabeled physical teardown.

Current-candidate pressure cases retain the shared notifier's deferred unchanged-output recovery proof. No separate progress-only deferred-dust fixture is claimed. Existing panel/codec/renderer/resource suites remain in the full gate; no real-multiplayer result is claimed.

## Documentation updated

- Append-only stage mapping in `docs/LEGACY_MAPPING.md`.
- Append-only candidate-bound evidence in `docs/PARITY_MATRIX.md`.
- This new `docs/reports/B04-PROGRESS-SENSORS-STAGE-2026-10-10.md`.

Earlier pressure/weight ledger bytes and chronology are preserved. `docs/DECISIONS.md` is unchanged. B00 retains aggregate-ledger ownership; this stage does not rewrite global completion state.

## Risks / TODO

- Exact-source backup, publication and independent review of the progress candidate remain pending.
- The combined native gate retains three normal-terrain prerequisites and the same-JVM restart guard. No new actual-restart or real-multiplayer proof is supplied.
- Spawner requires exact signed delay access; truncated serialized Delay or ticking the spawner is not an acceptable substitute.
- Item-pipe transfer count, fluid-pipe transferred progress, electric packet progress, barrel duration and processing normalization need their own source-matched contracts. Fluid stored-pressure telemetry is not fluid progress. No fake or generic fallback is introduced.
- Bridge/extender forwarding remains separate B04 work. Battery/axle stay B03, multiblock delegation B07 and radiation B08.
- Sensor identity dispatch becomes 19/21, with Tachometer 31019 and Geiger Counter 31020 still unsupported. This does not establish universal progress providers, all-provider acquisition, real multiplayer or full B04 acceptance.

## Next task

Complete exact-source backup/publication and independent review of this bounded stage. Remaining B04 providers and forwarding stay scoped pending; do not begin another provider stage from this report.

# B04 — catalog fluid-pipe retained temperature stage

The initial stage sections below record PR382 head `f2db5be827d81d0fc467f252d0fe5fe3b31d1baf`. The final post-review addendum records the later P2 repair and its fresh, separately bound validation.

## Task

B04 — 储存运输与自动控制. Complete the existing280 catalog fluid-pipe temperature provider → Thermometer → control/lifecycle chain. This is a stage within the same B04 package, not a new package or COMPLETE_ON_MAIN claim.

The13-path reservation and D171 were approved in CLAIMS-only main `cfd765389c34a19267cf4eb7b80c7a3f432f250b`. The user merged PR381 on2026-10-11; the implementation baseline here is main `c59939ea8cd71eb0cf3ad5f7eec3232df42ef7ef`. That main differs from the frozen battery implementation `378c314ad839ed633af7f485afd81f6bd362c769` only in CLAIMS. The earlier thermal seven-file candidate/evidence was preserved and carried forward; the merged PR381 branch is not reopened.

## Changed

- `core/.../transport/CatalogFluidPipeThermalState.java`: pure retained-temperature state, initial293K, current-observation first/later-positive-channel law and one-Kelvin empty approach to ambient.
- `neoforge/.../transport/CatalogFluidPipeRuntime.java`: observe each full stack immediately before its existing transfer phase, after existing runtime guards; expose raw current/catalog maximum without state mutation on reads.
- `neoforge/.../transport/CatalogTransportBlockEntity.java`: optional public reading only for real catalog fluid-pipe runtimes.
- `neoforge/.../machine/SensorEnvironmentMeasurements.java`: consume this provider after existing Tool Smeltery/Mold providers and before environmental fallback.
- Three unit-test paths: `CatalogFluidPipeThermalStateTest`, `B04FluidPipeThermalRuntimeTest`, `B04FluidPipeTemperatureMeasurementsTest`.
- Two native holders: `B04FluidPipeThermalGameTests` (16 cases) and `B04FluidPipeThermalLifecycleGameTests` (five cases).
- EOF-only additions to `LEGACY_MAPPING.md`, `PARITY_MATRIX.md`, `DECISIONS.md`, plus this report. No earlier B01/B04 ledger entry is removed or rewritten.

All semantic production/test/helper changes originated from the approved `api.viito.cc` / `CodeBuddy-CN/deepseek-v4.1-flash` route. The author reviewed and mechanically integrated output; exact requests, complete raw responses, rejected/canceled/truncated drafts and applied-diff records remain in the private recovery evidence.

## Legacy references

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, paths relative to `src/main/java/`:

- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:74–75,83–91,105–145,229–258,279–336,519–520`: initial/current/max state, loading/saving, provider scheduling, pre-transfer channel temperature and empty cooling.
- `gregapi/data/CS.java:135`:293K environment constant.
- `gregapi/data/FL.java:788–804`:fluid temperature resolution.
- `gregapi/util/WD.java:403–413`:ambient projection.
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–138`:legacy Post sampling.
- `gregtech/tileentity/sensors/MultiTileEntityThermometer.java:44–66`:current/max provider and environmental fallback.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:1846–1885`:40 material bases and pipe registrations.

## Behavior preserved

A genuinely new runtime starts at293K. Within each admitted real flow observation, the first occupied channel replaces the previous retained value, including a colder value. Later occupied channels contribute the current maximum. A fully empty observation moves exactly1K toward the pipe-position biome ambient without overshoot. Temperature is sampled before each channel's existing cauldron/ordinary distribution, so draining the final contents in that tick does not erase the retained pre-transfer temperature.

GT catalog temperatures are authoritative; noncatalog fluids use the platform's full-stack temperature API. The maximum is the pipe definition's maximum temperature, independent of the current value. There is no average, history-peak retention, current=max substitution or new clamp. All280 existing identities and200 single/40 quadruple/40 nonuple layouts remain unchanged.

Read, capability fill/drain, SIMULATE and sensor queries do not advance thermal state. Existing transfer amounts, received-side masks, component-sensitive identity, progress, saved flow epoch and D167 medium rejection remain intact. The provider wins over neighboring lava/fire; existing Tool Smeltery/Mold precedence, relay profiles, sensor normalization/modes and D168 unavailable-sample retention are unchanged.

## Intentional differences

[D171](../../reference/DECISIONS.md#d171--b04-catalog-fluid-pipe-retained-temperature-timing-and-lifetime-2026-10-10) explicitly retains the current catalog provider phase, at most once per gameTime after unavailable/client/duplicate-time guards, and the existing Thermometer normal cadence. It does not recreate the legacy global PRE/PR2→POST schedule or convert all sensors to Post. Natural consumer ordering permits the most recently completed provider epoch.

Current temperature is ephemeral, matching the legacy field's lifetime: legacy NBT temperature input configures maximum, and writing does not save current `mTemperature`. A newly reconstructed BE/runtime therefore begins293K even with restored hot contents; its next admitted flow observes those contents. Same-instance load is not fresh reconstruction. Loading a new runtime in its saved last-flow gameTime does not bypass duplicate guarding.

No leakage, damage, meltdown, new accepted medium, persistent thermal schema or cross-package scheduler is introduced. Complete thermal-hazard parity is not claimed.

## Validation

### Java/Python/build evidence and exact binding

| Run | Result | Binding / reuse |
| --- | --- | --- |
| Original focused thermal run |113 fresh Java PASS:core16 + NF97 (18 new/79 existing) |Original seven-file thermal candidate; initial256MiB GC failure retained, successful1GiB retry |
| Original full `test build` |4078 Java fresh PASS, zero failures/errors/skips; buildexit0 |core1976/NF1771/migration328/localization3; tree `746978a09b3f2155004dacf1c02e22d2d02b53d5` |
| Original Python |53 fresh PASS |Same original candidate; unchanged scripts reused as evidence |
| Current native-holder compilation/focused r2 |Compile PASS,34 Java fresh PASS (core16/NF7+11), zero failures/errors/skips; exit0 |Current nine-file code candidate tree `4fda6a612e71d5d731fc8050a0bca7a2178a5d4f`,67586 entries |
| Current targeted native r1 |21/21 PASS in one run; exact identity binding and official lime markers; normalstop/exit0 |Same nine-file code tree; not a replacement for the complete native gate |
| Current complete native |903 discovered /899 PASS /four unchanged actual required prerequisite FAIL; all21 new cases PASS, official compare exit0 with all882 prior IDs/statuses retained and no changed, unexpected or missing failures |Official complete capture and per-ID comparison, detailed below |
| Current packaged JAR |37258288bytes; SHA256 `c1e7490b195d200a0f60b7f7234317dd4eed02152d1be688171afe0e1a877fac`; `:neoforge:jar` exit0, main/nested-core thermal classes match compiled bytes |Final code plus documentation; previous JAR is retained as historical evidence only |

The34 fresh focused cases are already part of4078, not an extra aggregate34. Old full execution is not relabeled as a fresh run of the new main/docs/native-holder tree. No unchanged full Java/Python gate was repeated merely to refresh a date. The current two native holders were compiled and actually executed, and the final JAR is separately rebound.

Current compile/focused command used Java21.0.12.1/Gradle9.2.1, isolated task home/project cache, `--no-daemon --no-configuration-cache --no-parallel --max-workers=1`,1GiB Gradle heap, and these targets:

```text
:neoforge:compileJava
:core:test --tests org.gt6modern.core.transport.CatalogFluidPipeThermalStateTest
:neoforge:test --tests org.gt6modern.neoforge.transport.B04FluidPipeThermalRuntimeTest
              --tests org.gt6modern.neoforge.machine.B04FluidPipeTemperatureMeasurementsTest
```

### Native scope

1. All280 detached definitions and all280 actual registered placements:initial293K, independent frozen maximum table and exact channel counts. This is placement coverage, not survival acquisition.
2. Seven other transport kinds expose no thermal provider. Read/SIMULATE100 loops preserve full NBT/components/masks/dirty callback counts; actual fill/drain and duplicate gameTime do not advance temperature.
3. Six natural-flow cases observe real BE ticks from Post callbacks:steam373→distilled300; molten tin505/ordinary drum transfer with conservation and last-drain retention; plain-water cauldron1000; mixed1001/ordinary1/progress1; four-channel hot-first and nine-channel hot-last.
4. Four controlled whole-MBE normal-cadence consumer cases cover six input faces/provider before lava, all eight existing relay profiles, Universal live routing/rotation, averaging/ring/latest maximum/modes/display/output.
5. One natural source→Thermometer→actual world-redstone→controller1025/shutter→real water drum chain passes two stop/resume cycles. A survival FakePlayer installs the actual cover items with `gameMode.useItemOn`; consumption and installed identities are asserted.
6. Four lifecycle cases cover source/relay non-FULL, removed-in-map and missing-required-BE states across45 distinct naturally advancing gameTimes per observation window. The actual SensorRuntime sampling layer is invoked once each time; raw/panel/ring/output remain frozen, tickets are checked and recovery advances one sample. These controlled sampling-layer fixtures do not establish no-load behavior for the unchanged whole-MBE neighboring-redstone refresh.
7. One real same-JVM save/unload/newLevelChunk/newBE case preserves named fluid components/amounts, nonzero450mB progress, flow epoch, masks, inverted shutter, panel and relay settings. Forty-five unloaded observations pass; new identities expose293 immediately and next legal flow505 with another250mB transfer. Old removed runtime/handlers remain frozen/inactive. A separate isolated same-saved-gameTime reconstruction tests the duplicate guard without changing world time or claiming process restart.

### Native execution and observer boundary

The targeted driver runs official per-method GameTest commands sequentially in one dedicated server, with5GiB runtime/256MiB Gradle heaps. It accepts a terminal marker only after the new command is acknowledged and exact metadata binds that target's structure position. The official new run resets the marker; no unbound old color can pass. Once bound, the observer retains the identity even if a fixture replaces the structure block. Its120-second observation window accommodates the existing longest1200-tick tests without altering their timeout or assertions.

Temporary forced chunks cover only x/z−16 through31 around the structure/marker. Source/relay non-FULL, stale and physical-unload fixtures are near900000/901000/902000 and do not intersect that region. Forced chunks were removed before normal server shutdown. The old temporary fixed-memory extra-margin assertion was replaced by logging after review established it was not a repository/native-gate requirement; configured heaps and single-chain execution remained unchanged.

The complete native command uses the unchanged repository gate and wrapper:

```text
python3 qa/gametest_gate.py run --repo-root <source> --report-dir <fresh-full-native-r1> --timeout 1800
python3 qa/gametest_gate.py compare --actual <current-summary> --baseline <battery-882-summary>
```

It uses the existing512MiB Gradle/5GiB runtime full-gate profile with no parallelism and one worker. The baseline is the actual complete battery capture on PR381 head `378c314ad839ed633af7f485afd81f6bd362c769`:882 discovered/878PASS/four required prerequisiteFAIL. Prior pass counts are not substituted for current results, and required prerequisite failures remain failures.

**Complete capture at2026-10-11T03:58:41Z:**903 unique discovered,899 passed and four required failed. COMPLETE, XML and summary agree; driver/summary exit1 is retained, no timeout/reporting errors, duration944.706seconds. Official compare exits0:21 added passing IDs, no missing baseline ID, changed/unexpected/fixed failure or required-flag change. All882 predecessor statuses and normalized failure messages are unchanged. This is a successful no-new-failure comparison, not an all-green native gate.

| Required failed ID | Actual unchanged prerequisite message (native position prefix removed by the official comparer) |
| --- | --- |
| `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` |Natural layer lifecycle requires normal terrain, not flat fixtures |
| `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` |Natural ore lifecycle requires normal terrain, not flat fixtures |
| `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` |natural gate requires normal terrain |
| `verifytreeproductsafteractualserverrestart` |restart verification refuses same-JVM prepare/verify; stop and restart required |

### Preserved failures and repairs

- The original256MiB focused Java attempt failed with GC/OOM; the successful1GiB rerun and both raw logs are retained.
- The restored dependency-recovery compile polling was canceled and had no final exit receipt; it remains interrupted/unknown, never a pass.
- Native-holder compile r1 failed on one package-private `MachineBlockEntity.sensorIsPostTickMeasurement` call. The approved model supplied a narrow reflection helper retaining the assertion; no production visibility or scheduler was changed. Compile/focused r2 passed.
- Model refusals, cancellations, retries and incomplete responses are retained with exact requests/fullraw. Static model repairs removed an overstrong artificial `clearRemoved` handler expectation and a nonexistent BronzeDrum FACING property before execution. Production was not strengthened to satisfy those incorrect fixtures.
- Targeted thermal r1 passed all21 without a runtime source/test repair. The observer's earlier PR380 metadata/identity failures are provenance for the reused harness correction, not thermal product failures or thermal passes.

## Documentation updated

EOF-only additions to `LEGACY_MAPPING.md`, `PARITY_MATRIX.md` and approved D171 in `DECISIONS.md`; this dated report. Existing B01 and all B04 historical rows are retained. 67573 protected baseline blobs outside the13-path window match byte-for-byte, including exact main CLAIMS and generated resources; the three preexisting ledgers are preserved as byte-identical prefixes. Pinned legacy remains read-only and retains its verified3703 commit/tree. Final source/recovery hashes are recorded in the external stage manifest, avoiding a self-referential report hash.

## Risks / TODO

- Required full-native prerequisite failures are reported above; they are not waived by successful targeted cases.
- Exact-source recovery/publication and independent exact-head review are separate remaining gates at this report's cutoff.
- Other temperature providers, complete thermal hazards, BasicProcessing phase/work progress, rotation/neutron telemetry, valid multiblock delegation, portal cross-world lifecycle and whole-package multiplayer/acquisition acceptance remain outside this stage.
- The user waived manual client visual validation. Automated native checks were retained. Same-JVM reconstruction does not establish a separate-process restart.

## Next task

Continue the same B04 package's remaining source/consumer and end-to-end acceptance boundaries after this stage's independent review. No further feature is implemented by this report.

## Post-review P2 repair — 2026-10-11

Independent Codex review of PR382 head `f2db5be827d81d0fc467f252d0fe5fe3b31d1baf` reported [one P2 hot-path lookup issue](https://github.com/gt6-modern/gt6-modern/pull/382#discussion_r4240281855): every occupied channel called the linear681-fluid reverse lookup. This revision replaces only that helper and imports with the existing registry identity-key map and catalog-ID map. Flowing fluids use their real source only to identify a catalog candidate; a catalog hit retains the source's `isSame(original)` predicate. Fallback still invokes the original fluid's temperature type with the original full stack on every observation. No cache, global registration change, temperature memoization, lifecycle hook or gameplay decision is introduced.

The original11 runtime test methods remain. Two added regressions compare all681 registered source/flowing pairs against the previous identity lookup and catalog temperature, and verify three component-dependent reads on the same real non-GT flowing-water identity. The latter records the exact original stack references, mutates components between observations and restores the temporary unit-fixture FluidType field in `finally`. No registry is unfrozen and no Unsafe fixture is applied.

The repair's executed code tree is `e3921cab01d26e1e918fc715ae3504fa8afc0ef9`. Only the runtime helper and existing NF test file differ from the independently reviewed tree; all67585 other entries match. Later changes to this report are documentation only.

- Fresh compile and focused Java:36 PASS (core16, NF runtime13, sensor7), zero failures/errors/skips; exit0. All681 source/flowing temperatures and the dynamic full-stack regression pass.
- Fresh targeted native:21/21 PASS against the repaired helper, with21 exact metadata bindings and official lime markers. Forced chunks were removed, normal stop succeeded, and server/driver exited0. The original two native holders and their assertions are unchanged; only the temporary observer output directory differs from the proven driver.
- Rebuilt JAR:37258321bytes, SHA256 `6016f42e966dc4f8f31f4f121a520f028adf748ee1a7ad4b61f9d8c0b16d1424`; main thermal/runtime/native classes and nested core thermal class match current compiled bytes.

The original4078 Java/53 Python and903 native results above remain valid historical evidence with their original bindings. They were not rerun or relabeled as fresh full gates on this revision. The two new regression methods are additional focused coverage, not a claim that a new full4080-test run occurred. The903 capture still includes four unchanged required prerequisite failures.

Publication of the repair and independent exact-head re-review remain pending at this addendum's cutoff. All reviewed preimages, original Codex feedback, exact model requests/full responses and the discarded initial fixture proposal are retained alongside the new validation evidence.

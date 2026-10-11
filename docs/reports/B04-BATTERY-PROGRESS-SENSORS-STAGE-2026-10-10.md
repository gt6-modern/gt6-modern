# B04 battery-buffer Progressmeter sources — 2026-10-10

## Task

**B04 — Storage, transport and automatic control**, retained T093–T095 control/sensor scope, T081 lifecycle and T127D/T129 integration boundaries.

This report records the validated stage candidate at 2026-10-10 19:53 UTC. Source-bound backup/publication and independent exact-head review are pending at this evidence cutoff. The stage consumes the existing internal buffers of all 40 battery-box/crystal-charger hosts, directly and through the two existing Universal relays. It neither implements nor unlocks B03.

## Changed

The approved window is one production adapter, three new test holders and three documentation paths. `SensorProgressMeasurements.measureSource` adds one dedicated `BatteryBoxBlockEntity` leaf returning `energyStored()` and `bufferMax()`. Both class and method source lists identify this as the internal machine buffer, not installed-item charge.

No new pure formula is required: the existing provider supplies the authoritative pair, and the existing core `SensorReading`/`SensorState` already owns representation, signed-int saturation, averaging and modes. No provider, resolver, runtime, core, persistence schema, registry or resource change is included.

`B04BatteryProgressMeasurementsTest` currently contains 11 model-generated unit cases. The four exact legacy classes each contain ten catalog entries, with dedicated-host resolution and independent voltage ×320×4/16 maxima. All 40 empty and persisted nonzero buffers are checked. Additional cases cover full outer-NBT/item-component read purity, null/removed/kind rejection, representative modes, averaging/latest maximum, high-tier raw longs followed by actual int saturation, inherited reload clamping and real passive-cell/converter/basic-processing exclusions. All 11 pass in the focused run and again in the fresh full NeoForge run.

The operating holder adds eight GameTests: two natural EU/LU receive/scan/emit → source → real 31018 sensor → lamp tests, and six controlled source/routing/numerical/purity tests. The lifecycle holder adds three controlled non-FULL availability windows and three physically saved/unloaded/reconstructed host tests. All 14 pass in their first targeted captures and again together in the complete native run.

## Legacy references

All references are pinned to [`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`](https://github.com/GregTech6/gregtech6/tree/3703e40308c8c030763fd6297dea8b210d2a77b1).

- `gregapi/tileentity/energy/TileEntityBase10EnergyBatBox.java:209–216`: capacitor getters sum installed battery charge/capacity, whereas progress is exactly `mEnergy` / `mInput * 320 * invsize()`.
- The same file, lines100–154 and175–193: per-second battery scan, output timing and whole-packet reception rounding; the latter may put the live buffer above the nominal ceiling.
- `gregtech/tileentity/energy/storage/MultiTileEntityBatteryBox.java`, `MultiTileEntityBatteryBoxLarge.java`, `MultiTileEntityCrystalCharger.java`, `MultiTileEntityCrystalChargerLarge.java`: inheritance shares this progress contract without overrides.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:892–896,968–973`: four ten-tier families, EU/LU identity and4/16 slots.
- `gregtech/tileentity/sensors/MultiTileEntityProgressmeter.java:43–62`: direct selected progress pair without rescaling or installed-cell aggregation.
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160`: Post sampling, signed-int binding before averaging, latest maximum and mode rules.
- `gregtech/tileentity/extenders/MultiTileEntityExtender.java:143–149` and `MultiTileEntityBridge.java:127–133`: Universal transparency; INV transparency only for item-pipe terminals.

## Behavior preserved

- `MultiTileEntityBatteryBox` IDs10080–10089 and `MultiTileEntityCrystalCharger` IDs10130–10139 have4 slots; their Large classes IDs10090–10099 and10140–10149 have16. Actual catalog IDs, including historical suffixed IDs, remain unchanged.
- Empty inventory still has the constructor-defined nonzero maximum. Tier0 small/large maxima are10,240/40,960; tier9 maxima are2,684,354,560/10,737,418,240.
- Readings use the raw long machine buffer and its nominal maximum. Stopped state, emitted lifetime total, reception budget, cell charge, source facing and energy cover gates do not redefine that pair. Reading does not tick, scan, transfer, save or query a capability.
- Actual live reception overshoot remains visible. Existing provider loading still clamps persisted energy to its existing maximum; this stage does not redefine that persistence behavior.
- The existing sensor pipeline separately saturates value/max to signed int. Raw values below the raw maximum can compare FULL when both saturate toINT_MAX. The latest maximum is not averaged. Missing/removed0/0 remains a normal sample with FULL15, not the D168 environmental skip behavior.
- Existing Universal30255/30755 delegation reuses the same leaf and resolver. The six non-Universal profiles continue to reject these hosts as progress targets. No additional hop, portal traversal or source cache is introduced.

## Intentional differences

None introduced. Existing provider persistence and core sensor saturation are inherited unchanged. No DECISIONS entry is added.

## Validation

### Published predecessor and recovery

The comparison baseline is PR381 head `c3fc3773f6a2c5b473172e7fb512710df126b3b1`, tree `98bbf8bf940661860881b4b353569f82cbf6fffb`. Its actual results are868 discovered,864PASS and four actual required prerequisite FAIL; Java4033PASS =1742 fresh NeoForge+2291 reused; Python53PASS. Those remain predecessor evidence, not this stage's results.

The former shared workspace disappeared before this stage. The independently retained v14 recovery ZIP was validated at232,713,000 bytes, SHA-256 `77b0cf9b8b719bc5c962e34782ca33c087bf5c02a72f13bcbe913dac3180ad74`, with clean CRC. Its final recovery manifest plus the retained034dc787 baseline restored all67,575 repository blobs by exact SHA-256 and declared mode, with no missing or mismatching file. The pinned legacy tree was separately restored and verified. This was source recovery; it does not recreate old runtime worlds, caches or fresh validation.

### Current execution

- Focused pinned Gradle run: 289 fresh PASS across 27 suites, including all 11 new unit cases; exit 0. Main and test compilation both succeeded.
- Operating targeted-r1: 8/8 PASS, exact native test-ID metadata plus lime markers, normal stop and process exit 0.
- Lifecycle targeted-r1: 6/6 PASS with the same native result contract, normal stop and process exit 0. All dimensions saved in both captures. These are two targeted captures, not a whole-suite green claim.
- Full pinned Gradle `test build`: exit 0; 4,044 Java tests freshly PASS, zero failures/errors/skips: core 1,960, migration 328, NeoForge 1,753 and localization three. All four `test` tasks executed; dependency/compilation reuse is not counted as reused tests.
- Official Python QA: 53 fresh PASS against the combined four-Java-file candidate.
- Official complete-native gate: **882 discovered / 878 PASS / four actual required FAIL**, COMPLETE present, driver/summary exit 1, no timeout or reporter errors. The unchanged official comparator exits 0 with `ok=true`: all 14 added IDs PASS; every one of the 868 predecessor IDs remains with unchanged status and normalized failure message; no unexpected/changed/missing failure or required-flag change. This is not an all-green native result.
- Built runtime JAR: 37,184,793 bytes, SHA-256 `ce7a60b1640ee333b79bac0b96a0dc7924664ef273c3566df6542e17b9118b7f`. No new-head independent review is yet claimed.

The four required failures remain genuine prerequisite failures:

1. `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`: normal terrain is required, rather than the flat GameTest fixture.
2. `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`: the normal-world ore lifecycle prerequisite is absent.
3. `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`: the natural tree-product gate requires normal terrain.
4. `verifytreeproductsafteractualserverrestart`: the verifier rejects prepare/verify in the same JVM; an actual server restart is required.

They are neither allowlisted nor counted as PASS. No new battery/sensor failure, missing predecessor ID or changed prerequisite message was observed. Existing battery/portable-item/1005 and prior B04 tests retain their actual prior statuses in the full per-ID comparison.

The validation receipts retain exact source hashes, JAR hash, commands, full Gradle XML/logs, both targeted captures, all full native discovery/results/summary/console files and the official comparison. Top-level `.git` is absent in the recovered workspace, so the official capture honestly reports `git_revision=unavailable`; the final source manifest and publication receipt provide the separate source/tree/commit binding. No source or test semantic correction was needed after the first real compilation or either targeted run.

### Evidence classes and bounded coverage

- `batteryEuNaturalBufferPostConsumer` and `crystalLuNaturalBufferPostConsumer` use real registered tier-0 hosts and portable cells. A one-time 400-unit NBT seed is setup; subsequent external packet reception is actual production reception at Pre, and cell scanning/emission runs through ordinary server ticks. At least 42 independently checked Post samples and 42 elapsed ticks must observe reception, cell scanning, emission and buffer movement. A source-buffer oracle, three-entry averaging ring, exactly-one dirty/index advance, real output query and redstone lamp are asserted. Source/cell/sink totals are conserved against actual accepted energy, and sink gain equals emitted units. No provider tick or synthetic Post event is invoked in these two tests.
- The other six operating cases use synchronous controlled fixtures and real sensor commits. They test all eight actual relay IDs, both Universal EU/LU routes, six physical source directions, extender front/second rotation, no-chain/replacement/stale-identity behavior, stopped/covered reads, source NBT/components and dirty/budget purity, all four top-tier raw-long families, real packet-rounded overshoot, inherited reload clamp, averaging/latest maximum and representative modes/setpoints. The six-face source queries and eight-profile matrix are separate checks, not a claimed eight-by-six Cartesian native matrix.
- Three non-FULL tests retain loaded identities through supported FULL-only ticket fixtures. Positive world readings establish the route before absence. Each sensor is registered once after absence is proven; subsequent samples and recovery use natural Post events. The missing source or relay/source chunk stays non-FULL for at least 45 elapsed ticks/commits with no query-triggered load. Raw 0/0, advancing ring/dirty state and FULL 15 are retained. These are controlled availability fixtures, not physical unload evidence.
- Three separate physical tests perform actual `save(true)`, release owned forced tickets, observe missing FULL chunks and removed old block entities, then obtain fresh chunks/entities. Persisted buffer, four named item components, mode/stopped/emitted state, source covers and sensor settings survive. Old snapshots remain frozen; the restored ticking sensor self-registers and recovers naturally. This is same-JVM physical reconstruction, not independent-process restart or multiplayer evidence.
- Capability-call counts are not dynamically instrumented. The production leaf's two scalar getters are separately inspected to establish the absence of capability lookup, ticking or inventory traversal; dynamic tests establish unchanged source state, dirty flag and receiving budget.

The pinned Gradle invocation uses Java 21.0.12.1 and Gradle 9.2.1, `--no-daemon --no-configuration-cache --no-parallel --max-workers=1`, an isolated project cache/home and `-Dorg.gradle.jvmargs=-Xmx512m`. The focused selectors are `org.gt6modern.neoforge.machine.B04*`, `B00Battery*` and `PortableBatteryItemTest`; the aggregate tasks are `test build`. The official complete-native command is the unchanged `python3 qa/gametest_gate.py run --timeout 1800 --report-dir <fresh-dir>`, followed by its `compare` subcommand against the published predecessor's complete actual summary. `JAVA_TOOL_OPTIONS=-Xmx5g` supplies the documented server/test heap setting; dependency-cache reuse is separate from fresh test execution.

### Development findings

The first unit model draft was rejected before execution for missing import, ItemStack identity comparison and incorrect signed-int expectations. Further static repairs corrected NamespacedId conversion, exact legacyClass assertions, confusion between Block and BlockEntity types and a converter fixture value above its real 64-unit capacity. Native static review corrected actual APIs, the six non-Universal IDs, independent Post timing/oracles and colliding lifecycle fixture chunks before execution. All requests, complete responses and rejected candidates are retained. Those rejected drafts are not execution evidence; the actual successful runs above use the final four Java files. The native generation interruption and unknown original v5 outcome/usage are retained honestly, with the later explicitly authorized exact-parameter response separately preserved.

## Documentation updated

Named EOF entries in `LEGACY_MAPPING.md` and `PARITY_MATRIX.md` record this stage while preserving every historical byte and B00 aggregate owner/totals. This report is the only new document. `DECISIONS.md` is unchanged; sensor kinds remain 19/21.

Main coordination commit `68decd4a1d3031392183d340959072ff3eab50b5` registered this seven-path window by compare-and-swap on the existing B04 row; its official readback matched exactly. The project coordinator approved B04's read-only use of B00-restored endpoints. B03 stays GATED.

## Risks / TODO

Freeze the final source/JAR evidence, preserve the inherited recovery backup, publish this exact candidate and obtain exact-head Codex review. Do not convert required prerequisite failures into an allowlist or describe the native gate as all-green while failures remain.

BasicProcessing phase/work and transient completion, rotation/neutron telemetry, valid multiblock delegation, other thermal providers, portal cross-world lifecycle and whole-package multiplayer/acquisition acceptance remain outside this stage.

## Next task

Stop after this complete source-consumer group and exact-head independent review. Do not merge, mark B04 complete or begin another package.

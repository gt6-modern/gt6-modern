# B04 catalog pipe Progressmeter provider stage

## Task

B04 — Storage, transport and automatic control: existing Progressmeter31018 reads real catalog ITEM_PIPE and FLUID_PIPE accounting. Historical T083/T084 provide the retained capacity/conservation boundary. This is a reviewable functional stage under the existing B04 owner, not B04 completion or a merge authorization.

Pinned legacy: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`. Predecessor PR381 head `bd58aedea8a7ad90232e005bc14b168a728da1ad`, tree `7be1ca216c521a8bae276c04e9874e04a0142428`, has a [clean review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6095989741) and verified Libraryv7 backup. These are predecessor facts, not current-stage acceptance. CLAIMS-only main `7440e960de84232684bea8bc3d4143e046f65039` registers the ten-Java/four-document scope. Local validation runs from the intentionally Git-free reconstructed source; frozen-source bindings identify its content.

## Changed

Four production files, all within NeoForge:
- `transport/CatalogItemPipeRuntime.java`: a pure `progressReading(gameTime)` projection of the existing charged stack-movement budget, scaled by64.
- `transport/CatalogFluidPipeRuntime.java`: provider-owned outgoing-volume counter, pure getter, reset after existing real-tick guards, increments on committed transaction slices, and fluid-local schema2 with atomic schema1 migration.
- `transport/CatalogTransportBlockEntity.java`: two narrow optional read-only bridges. Runtime mutation APIs remain package-private; top-level schema and ticker are unchanged.
- `machine/SensorProgressMeasurements.java`: real item/fluid source branches and family-specific epoch documentation. Item selects the actual source ServerLevel time; no authoritative server level means unavailable. Existing mass/redstone/electric branches and loaded-chunk/source-identity handling remain.

Focused test files are `B04ItemPipeProgressTest`, `B04FluidPipeProgressTest`, `B04SensorProgressMeasurementsTest` and `B04ProgressSensorRuntimeTest`. Existing unsupported ITEM_PIPE fixtures become explicitly unsupported LOGISTICS_WIRE fixtures; the ordinary chest ZERO regression remains. Native holders are `transport/B04PipeProgressSensorGameTests.java` and `transport/B04PipeProgressSensorLifecycleGameTests.java`, retaining package-private collaboration under D163.

No core production, transport algorithm, capability registration, resource/localization/generated output, sensor schema, post-dispatch or deferred-notifier change. Progressmeter is already dispatched, so sensor identity coverage stays19/21.

## Legacy references

All source paths below are relative to pinned `src/main/java/`:
- `gregtech/tileentity/sensors/MultiTileEntityProgressmeter.java:43–58`: reads progress interface value/max before spawner fallback; unavailable source yields zero.
- `gregapi/tileentity/connectors/MultiTileEntityPipeItem.java:93,111`: persisted `gt.mtransfer`; `:191–210`: global SERVER_TIME modulo20 first-PRE reset and modulo10 second-PRE routing; `:243,249–250`: successful stack-movement count/rating; `:277–278`: value and maximum ×64.
- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:107,145`: persisted `gt.mtransfer`; `:235–246,256–258`: alternating spatial PRE registration and per-invocation reset; `:286,297,303,309`: counted magic/gas/plasma/acid leakage; `:348–363`: uncounted direct cauldron drain; `:417,421,428`: actual source removals accepted by ordinary destinations; `:432–444`: counted removal flush, followed by uncounted garbage discard; `:516–517`: transferred amount / total nominal volume.

The current item contract is core `CatalogItemPipeState.remainingCapacity/recordTransfer/windowOf/snapshot/restore`; the current fluid rejection boundary is platform `CatalogFluidPipeRuntime.accepts` through core `NativeTransportRuntime.accepts`, backed by the [catalog-fluid stage report](B04-CATALOG-FLUID-STAGE-2026-10-09.md#intentional-differences).

## Behavior preserved

Item telemetry counts successful stack movements, not item quantity, inventory occupancy or capability insertion/extraction. Each traversed real path node is charged by existing routing. `((long)capacity - remainingCapacity(gameTime)) * 64L` uses long arithmetic; reads do not reset/dirty/save/change the provider or simulate a route. Current-window, negative/backward-time and reload behavior stay aligned with the existing floorDiv20 budget.

Fluid telemetry counts only successful committed source-output slices, including the same path used by removal flush. Incoming fill, public capability extraction, offered/simulated/rejected/rolled-back quantities, cauldron direct drain and final discard do not add to it. Existing per-channel identity/components, pressure planning, int-slicing, rollback, cover gates and routing order remain. The maximum is nominal capacity × channel count, without clamping the raw counter to it.

Real fluid tick reset occurs after unavailable/client/duplicate-time guards. A duplicate timestamp preserves the reading; a distinct timestamp, including a gap/backward time, follows the existing provider tick contract. Schema2 saves a required nonnegative long counter alongside existing channel/mask/last-flow state. Schema1 supplies zero telemetry, and malformed/unknown state is rejected before atomic commit. Same-time reconstruction retains saved telemetry; the next actual distinct-time tick resets it.

Existing sensor post-only commit, modes, averaging/latest maximum, synchronization and six-face/input exclusion remain. Missing, removed, unsupported and non-FULL-accessible targets read `(0,0)` without a generic provider substitute. A loaded idle supported provider returns zero/rating. The earlier vanilla `setChanged()` comparator second-hop limitation remains; this stage does not claim arbitrary-layout no-forced-load behavior.

## Intentional differences

[D167](../../reference/DECISIONS.md#d167--b04-catalog-pipe-progressmeter-follows-each-providers-existing-accounting-lifetime-2026-10-10) preserves modern item per-level gameTime/lazy successful-movement windows instead of recreating legacy global SERVER_TIME/PRE resets. An expired read projects zero while retaining the saved earlier budget; querying its old window can still recover that reading until a later transfer replaces it. No eager tick reset or schema change is introduced.

FULL-accessible but non-ticking providers differ deliberately: item projects the current window; fluid retains persisted raw latest-epoch telemetry; electric remains raw transient latest-epoch telemetry and reconstructs fresh traffic state. Getters do not normalize fluid/electric epochs.

The actual catalog-fluid admission policy continues to reject unsupported temperature and proof combinations. Its stage report cites D119, but D119 itself addresses Bronze Drum; this report does not turn it into a blanket pipe decision. Legacy hazardous leakage has no executed modern equivalent to count. No synthetic loss, new hazards or full leakage parity is introduced. Existing D159 distinct transport lanes and modern semantic saves remain, with no 1.7.10 world-save compatibility promise.

## Validation

**Evidence cutoff:2026-10-10 09:56UTC.** Current-stage terminal evidence:
- Initial `:neoforge:compileJava` and focused test invocation exit0. **241/241 NeoForge focused tests freshly PASS**, no initial focused RED. The captured suite includes seven item-progress tests, eight fluid-progress tests, 28 measurement tests and18 runtime tests, together with existing routing, pressure, fluid transaction, persistence, panel and other sensor regressions.
- Four brittle source-text-shape tests were excluded before any execution. The eight retained fluid tests cover real storage/serialization/telemetry state. Injected NBT fixtures establish save/load behavior, not actual routed output; native tests own executed-flow evidence. Rejected generated drafts never applied or run are not failed tests.
- The operating holder compiles in a separate `:neoforge:compileJava` invocation. Official-command targeted native operating capture passes **8/8**, with exact method metadata and lime markers, normal stop and exit0; no initial native failure. This is a development capture, not the combined gate. The first focused start was held by the memory gate before execution, not a test failure.
- After the lifecycle holder and minimal nine-channel case were separately compiled, official-command targeted captures pass **5/5 lifecycle** and **1/1 nine-channel**. Together with the first8, all14 new cases have targeted PASS evidence, with exact method metadata/lime markers and normal stop/exit0 in all three servers. No targeted fixture/test failure occurred. These captures are not the combined gate.
- The full official native gate completes with **788 cases:784 PASS/four required prerequisite FAIL**, driver exit1. All14 new pipe cases, seven electric cases, five predecessor progress cases and16 pressure cases PASS together. All774 predecessor IDs remain and exactly14 IDs are added. The only old-ID status change is `verifytreeproductsafteractualserverrestart`, PASS→FAIL at the same-JVM prerequisite guard. The prior electric-stage existing-world PASS was not an independent restart experiment; this run neither establishes an independent restart nor demonstrates a new restart regression. The other three failures remain `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` and `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`. No full-green native claim is made.
- Full Gradle `test build` exits0: **3,938 Java tests PASS**, zero failures/errors/skips; **1,690 fresh NeoForge** and **2,248 UP-TO-DATE/reused** tests (core1,917, migration328, localization3). **53 Python tests freshly PASS**, exit0. **89,298 protected paths show zero drift**, including generated resources.
- Commands use the installed Gradle9.2.1/JDK21 recovery toolchain: `:neoforge:compileJava`, the focused `:neoforge:test --tests ...` selection above, `python3 qa/gametest_gate.py run --timeout 1800`, full `test build`, and Python test discovery. The native driver exits1 for the four required prerequisites; the test/build and Python commands exit0. Memory-gate waits occurred before launch and are not behavioral failures. No initial focused/targeted fixture failure occurred.
- Source-bound validation artifacts comprise `focused-result.json`, three official targeted result files, `full/native-result.json`, `full/native-per-id-comparison.json`, `full/test-results.json`, `full/python-tests.log` and `full/protected-source-drift.json`. The final operating holder SHA256 is `774306aeefb3696c1b2b86136a189ea275b4d9f33566193dd120bd5f946c1420`; lifecycle holder and all ten Java paths are bound in the final validation manifest.

### Native proof boundaries

Operating holder: all eight cases PASS in the targeted capture above; all also PASS in the combined gate.
- Two item cases invoke real source/middle/outlet tickers in opposite controlled orders in one epoch. Actual handlers route one item plus one full stack, charging two movements at each traversed node. Ordinary Post commits feed a real registered31018 and lamp; subsequent naturally elapsed20-window expiry preserves the saved lazy budget. Explicit future-time pure queries are separate from that natural elapsed-window observation.
- The fluid Post case uses actual provider output and a real lamp on non20 boundaries, duplicates the real ticker in the same epoch, externally drains remaining stock without clearing the counter, then observes the next naturally ticking idle reset. Explicit real-ticker calls are not an assertion of every natural BE ordering.
- Five synchronous real-handler/real-ticker cases cover3,000,000,150 long output,50 limited-room output, mixed cauldron plus150 pipe output, cauldron-only zero progress and450 output from a nonfirst channel of a four-channel pipe. These are executed world transactions, not elapsed-tick or sensor-mode matrix proofs.
- The five-case lifecycle holder passes its targeted capture; all also PASS in the combined gate. Two remote cases remove a level0 FULL-only source ticket while retaining live source/sensor identities, register the ordinary sensor ticker only after source non-FULL, and observe45 natural Post ticks of `(0,0)` with no UNKNOWN ticket/FULL reload and unchanged saved source state across pure reads. On restoring FULL accessibility, item projects zero after window expiry while fluid retains its positive raw epoch; actual provider ticker calls at genuine level times reroute afterward. This is a retained-identity accessibility test, not physical destruction/reconstruction.
- Two physical lifecycle cases feed/drain actual handlers from a Pre producer while registered provider ticking and ordinary Post build a positive averaging ring. Detached save/load shells establish the same-window item budget/raw fluid reading and sensor panel/ring roundtrip separately. Then actual save/unforce waits for old hosts to become removed, holds30 ticks, loads a fresh chunk/BE and checks the saved/frozen panel/ring plus source state, ordinary idle zero/rating, and genuine rerouting. Removed/replaced sensors stay frozen; stale source handlers are inert. The ring at eventual physical save need not remain positive after idle ticks during unloading; the positive detached roundtrip and last-saved physical restoration are distinct claims.
- The fifth lifecycle case uses synchronous real `setBlock(AIR)` removal of a150-capacity fluid source:100 actually reaches the nearly full receiver and the final50 discarded contributes nothing. This exercises the real onRemove path, not a normal player-break interaction.
- Existing shared sensor mode/output-face regressions are retained; this stage does not duplicate an exhaustive new-provider modes/six-face matrix. Representative new-provider Post, consumer, panel/ring and lifecycle checks supply the integration boundary. The separate nine-channel targeted case fills eight channels with distinct held identities at100 each and routes the ninth from300 to150 into an existing100 receiver (ending250), yielding150/2700. It uses actual handlers and a synchronous real provider ticker; it is not an elapsed-tick or sensor-panel scenario. The prior eight operating methods are unchanged.

No previous stage's results or generated method count substitutes for current candidate results. Native flat-world terrain/restart prerequisite verdicts above are preserved exactly, without allowlisting, relabeling or claiming independent restart from an existing-world pass.

## Documentation updated

Append-only B04 entries in `LEGACY_MAPPING.md`, `PARITY_MATRIX.md` and `DECISIONS.md` (D167), plus this report. All historical bytes/results and B00 aggregate-ledger ownership are preserved. D167 was unused in the local ledger and remote main `7440e960de84232684bea8bc3d4143e046f65039` at09:22UTC; publication must recheck concurrent numbering.

## Risks / TODO

- Current-stage exact-source backup/publication and independent review remain pending; the terminal validation above retains four required native prerequisites. Stage delivery does not establish COMPLETE_ON_MAIN.
- No blanket all-catalog native/acquisition, real multiplayer, fluid hazards or global legacy scheduler parity.
- Spawner/process/forwarded progress, named Brass/Bronze progress, Geiger31020/Tachometer31019 and B03/B07/B08 remain outside this stage.

## Next task

Finish current B04 exact-source backup/publication and independent review. Do not start another delivery package or merge this PR.


## PR381 core-projection review correction (2026-10-10)

Published pipe-stage head `70f729` received [Codex P1 review](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4237279810): the pure item current-window ×64 projection belongs in core under the repository architecture boundary. The accepted correction is registered by CLAIMS-only main `0d3cbd39e6597e234979518dc6b64cba6e75e5a9`.

The corrected three-code/test scope is `core/src/main/java/org/gt6modern/core/transport/CatalogItemPipeState.java`, `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java` and new `core/src/test/java/org/gt6modern/core/transport/B04ItemPipeProgressProjectionTest.java`. Public core `progressReading(long)` owns the same `SensorReading` formula; the existing package-private NeoForge getter delegates once. No Minecraft/NeoForge dependency enters core. Actual ServerLevel time, host lookup, post commit, dirty callbacks and serialization remain platform responsibilities.

The source semantics remain pinned `MultiTileEntityPipeItem.java:243,249–250,277–278`, with the existing D167 timing difference unchanged. There is no new gameplay difference, schema or ticker change; D167 itself is not edited. The existing seven NeoForge item tests and all14 pipe native cases remain unchanged. Direct core tests exercise the projection without a Minecraft bootstrap.

**Correction evidence cutoff: 2026-10-10 10:44 UTC.** Fresh focused core **31/31** (nine new projection tests plus 22 existing state tests) and NeoForge **241/241** PASS; compilation succeeds. The new core tests cover empty/partial/full and rejected-overflow readings, old/current/future and negative/extreme-time windows, full snapshot purity and Integer.MAX_VALUE capacity scaling. All seven existing NeoForge item tests remain unchanged. The full official native rerun completes at **788 cases: 784 PASS/four required prerequisite FAIL**, driver exit 1. All 14 pipe, seven electric, five predecessor progress and 16 pressure cases PASS. Against the original pipe-stage 788-case run, IDs added/removed and status changes are all zero. The four failures remain the three normal-terrain prerequisites and same-JVM restart guard; no independent restart or full-green native claim is made. No extra targeted native rerun is claimed for this correction; the unchanged fixtures have fresh combined-gate evidence.

Full Gradle `test build` exits 0 with **3,947 Java tests PASS**, zero failures/errors/skips: **3,944 fresh** (core 1,926, NeoForge 1,690, migration 328) and three UP-TO-DATE localization tests. **53 Python tests freshly PASS**, exit 0. **89,300 protected paths show zero drift**, including generated resources. These results belong to the corrected source candidate; the original stage's results remain historical evidence. The original stage's validation chronology, source/fixture/natural-versus-manual limitations and four required native prerequisites above are preserved. Corrected-head source backup/publication and independent re-review remain pending; this correction does not complete B04 or authorize a merge.

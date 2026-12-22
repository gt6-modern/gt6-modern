# B04 existing sensor sources one-hop delegation stage

## Task

B04 — Connect existing sensor measurement sources through one extender/bridge hop (retained P12-E08 behavior).

**Status: validated stage candidate with four required native prerequisites; exact-source backup/publication and independent review pending.** The approved scope covers Electrometer/Laserometer, Gibblometer/KiloGibblometer, all four Weightometers, Thermometer/Luminometer, and the existing five item/fluid container sensors. It restores source selection and inventory fallback semantics for providers already present. It does not implement every legacy provider or complete B04.

PR381 predecessor head is `2a0e7ba860347b3f5c6032a9d1b5a821732be575`, tree `937889b69135339e3ef3053235fecdbb01dcfa49`. CLAIMS-only main `a9825aab8ab0cca9e021c5c062f3e7b5b5724d4e` registers the original six production, four new test and four document paths and reserves the approved D168 decision. CLAIMS-only main `08508a6d7db11a53007f0f440d530d01a678dc74` adds only `MachineBlockEntity.commitSensorTransportPost`, bringing the scope to seven production + four new test + four document paths, 15 in total. All prior history and other owners' append-only documentation remain. Sensor identity dispatch stays 19/21; no B00 aggregate or package-completion count changes.

## Changed

The following implementation is bound to the final eleven Java file hashes below. Focused, targeted, complete native, aggregate Java/Python and protected-source evidence are recorded in Validation. This is a bounded stage candidate, not a whole-B04 completion declaration.

| Path under `neoforge/src/` | Candidate responsibility |
| --- | --- |
| `main/java/org/gt6modern/neoforge/machine/ExtenderTargetResolver.java` | Narrow one-hop sensor context, shared loaded validation, masked-context-safe item/fluid helpers and a physical inventory terminal for nontransparent weight fallback. Keep the five-field `Target`, existing progress qualification/non-null-BE contract, routing faces and facade outcomes. |
| `main/java/org/gt6modern/neoforge/machine/SensorTransportMeasurements.java` | Select one source, then read existing catalog EU/LU telemetry through a leaf; do not reset epochs, copy/transfer energy or tick a provider. |
| `main/java/org/gt6modern/neoforge/machine/SensorPressureMeasurements.java` | Select one source before the existing catalog pressure leaf; keep all-channel long summation before unit conversion. |
| `main/java/org/gt6modern/neoforge/machine/SensorWeightMeasurements.java` | Preserve transparent dedicated-provider precedence; nontransparent inventory remains gated while terminal identity restores pending-loot, sparse Dump quantity and raw half-chest behavior. |
| `main/java/org/gt6modern/neoforge/machine/SensorEnvironmentMeasurements.java` | Consume supplied source state/nullable BE and target coordinates, without rediscovering a deliberately masked BE; keep provider maximum and loaded-only individual neighbor scan. |
| `main/java/org/gt6modern/neoforge/machine/SensorRuntime.java` | Consume the context for environment and container families; implement D168 light skip and preserve existing normal/Post phases, arithmetic, panel/modes and output handling. Direct/self item capabilities retain the original path; transparent items use loaded endpoint rules. |
| `main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` | Only the `commitSensorTransportPost` notification tail: reuse the existing guarded changed-signal helper and unchanged-signal pending retry. Preserve sampling, unconditional dirty/client-display behavior and every byte outside this method, including all P1-reviewed frontier-cache/retry helpers. |
| `test/java/org/gt6modern/neoforge/machine/B04ForwardedSensorMeasurementsTest.java` | Unit seams for masked targets, profile/face qualification, invalid/unattached sources, leaves and inventory weight precedence; not a substitute for loaded-world evidence. |
| `main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorGameTests.java` | Native operating/profile/face matrix, real existing flow/pressure/environment sources, natural phase/consumer checks. |
| `main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorInventoryGameTests.java` | Native container and weight matrix, Dump/loot/double-chest edge cases and capability/cover boundaries. |
| `main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorLifecycleGameTests.java` | Replaced/stale/masked source contexts, controlled non-FULL observations and separate physical unload/reconstruction/panel recovery. |

Documentation consists only of EOF additions to `docs/LEGACY_MAPPING.md`, `docs/PARITY_MATRIX.md`, `docs/DECISIONS.md` and this new report. No core change is needed: existing pure measurement, saturation and sensor-state math remains in core; world/BE/capability/source selection belongs in NeoForge. The only MBE change is that transport Post notification tail. ExtenderRuntime/provider tickers, other MBE methods/helpers/cache/dispatcher, schema, public registry, capability registration, recipes and generated resources remain outside this stage.

## Legacy references

All paths below are relative to `legacy-reference/src/main/java/` at fixed `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`. Legacy source remains read-only LGPL-3.0-or-later; modern code remains AGPL-3.0-or-later.

- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160`: choose the delegator before reading, update ring/current maximum and modes, and issue changed-output notifications. The separate part/controller replacement is not implemented here.
- `gregapi/tileentity/base/TileEntityBase01Root.java:210,219–225,288–292`: opposite access face, first-hop delegation, no-chain nullable-BE context and unloaded-chunk TE guard. `gregapi/tileentity/delegate/DelegatorTileEntity.java:39–66,80–82` keeps world/position/side independently of BE identity.
- `gregtech/tileentity/extenders/MultiTileEntityExtender.java:143–149,190–219,248–255,331–336,405–422`; `MultiTileEntityBridge.java:127–138,308–313,382–399`: Universal transparency, INV item-pipe qualification, ordinary inventory/tank fallback and exact outbound direction. `MultiTileEntityFilter.java:90` / `MultiTileEntityFilterPrefix.java:101` return self; `gregtech/tileentity/portals/MultiTileEntityMiniPortal.java:328–335` distinguishes paired delegation from unpaired self. `MultiTileEntityMiniPortalTwilight.java:65–94` seeds target selection with the 512² horizontal bound, which the corrected same-level test fixture must satisfy.
- `gregtech/tileentity/sensors/MultiTileEntityElectrometer.java:50–75`; `MultiTileEntityLaserometer.java:40–49`: existing wire last-cycle values/maxima. The IC2 branch is optional compatibility scope, not permission to substitute generic modern capabilities. There is no new Flowometer identity.
- `MultiTileEntityGibblometer.java:40–41`; `MultiTileEntityKiloGibblometer.java:40–41`; `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:513–514`: actual pressure-provider total and capacity, divided only after summing.
- `MultiTileEntityWeightometerLight.java:43–67`, `MultiTileEntityWeightometerMedium.java:43–67`, `MultiTileEntityWeightometerHeavy.java:43–67`, `MultiTileEntityWeightometerSuperHeavy.java:43–67`: dedicated weight before sided/raw inventory, ordered double accumulation, saturation stop and four units with maximum 65535.
- `gregtech/tileentity/tools/MultiTileEntitySmeltery.java:355–361,388`: current temperature/source maximum and contents-only weight. `gregtech/tileentity/inventories/MultiTileEntityEnderGarbageDump.java:118–124`: actual full-quantity item entries.
- `MultiTileEntityItemometer.java:43–72`; `MultiTileEntityStackometer.java:43–72`; `MultiTileEntityFluidometer.java:46–76`; `MultiTileEntityBucketometer.java:46–76`; `MultiTileEntityKiloBucketometer.java:45–71`: delegated sided inventory/tank inputs and the additional fluid-block branches that remain outside this stage.
- `MultiTileEntityThermometer.java:44–66`; `gregapi/util/WD.java:442–450`: temperature-provider precedence and target-position environment. `MultiTileEntityLuminometer.java:40–46`: direct world/position light query and maximum 15, regardless of nullable BE.

## Behavior preserved

### One-hop selection and existing sources

The sensor input's opposite is the relay access face. Extender uses second when access equals front, and front otherwise, including equal front/second. Bridge uses access.opposite. Terminal access is outbound.opposite. Universal 30255/30755 selects the validated terminal; INV/BOTH 30000/30002/30500/30502 becomes transparent only for actual catalog ITEM_PIPE or Brass item pipe. Other INV/BOTH targets keep relay self/context. TANK 30001/30501 keeps self and need not resolve outbound merely to measure environment.

Legal empty positions retain coordinates. A second relay/filter/paired portal is masked as a BE while retaining validated coordinates for temperature/light. No capability helper may revive that BE, and no leaf may re-enter world selection. Unknown non-environment providers keep their existing absence values. An unpaired portal does not gain routing. Existing Progressmeter selection/leaf/provider epochs remain regression obligations.

Wire values remain actual existing EU/LU latest-cycle telemetry. Pressure is existing pipe occupancy over full capacity, not the pipe's transfer count or an arbitrary drum. Repeated reads may not advance/reset providers. Weight/container/environment retain normal-tick sampling; flow/pressure/progress retain their existing Post phase. Ring averaging/latest maximum, signed-int saturation, compact panel state, output modes and input-face exclusion are not redesigned. In particular, absent 0/0 still permits FULL output 15; no universal missing-source shutdown is introduced.

### Weight and container boundaries

Transparent Universal can read actual smeltery contents weight, including authoritative empty zero with pending input excluded. The native smeltery uses legal 16 U copper contents plus five pending ingots; the super-heavy unit legitimately truncates this nonempty contents weight to zero. No over-capacity state is fabricated. A separate actual chest supplies independent nonzero/nonsaturated readings for all four tiers. Nontransparent INV/BOTH does not gain that dedicated provider. Its physical inventory terminal is used only after retaining relay capability/cover qualification. The terminal pending-loot key is checked before any item read. Double-chest weight reads the adjacent raw half, independently of the far half's availability; ordinary transport/container facades retain their accepted combined-inventory behavior.

Dump weight uses the existing sparse active-slot/full-quantity contract beyond native display-stack size, without resetting the pool, changing serialization or dirtying it. The pool is overworld-global even when a fixture uses another test level. Tests must use identifiable UUID-tagged fixture items and remove only those items; replacing/clearing global state is not an acceptable isolation method.

Five container sensors retain existing units, sum-before-divide, slot limits and capability visibility. Source-cover semantics are not uniform: the QuadDrawer item shutter nulls item capability, while a real fluid-pipe transfer shutter still exposes readable amount/capacity and blocks transfer. The pipe fixture asserts raw capacity 24,000,000,000, exposed native INT_MAX capacity and 1,999,999 mB actual fill; a separate relay shutter distinguishes Universal transparency from TANK fallback. Nontransparent inventory/fluid facades already performed useful forwarding and are preserved. Transparent item endpoints must retain existing catalog/Brass, loaded double-chest partner and supported no-BE endpoint rules. Direct/self item queries must preserve the previous supplied-context capability path. This is source-wiring parity for the implemented inputs; it does not prove all container reads are side-effect-free or recover legacy full Dump item counts.

### Environmental context and lifecycle fixture interpretation

Temperature uses a real provider before environment and derives its maximum from the true source block. Legal air/fire/lava/light positions do not require a BE. The existing helper considers individual loaded neighbors; it is not changed to require all six neighbors. Repeated reads do not tick or heat the provider; an existing temperature getter may lazily initialize a material object, so absolute zero-initialization purity is not asserted.

Normal-stage non-FULL fixtures intentionally exercise the production measurement layer: reflection obtains the actual MBE's private `SensorRuntime sensor`, then the package `tick(Level, BlockPos, Direction)` is invoked and `sampledThisTick()` is inspected. The 45 observations occur over naturally elapsed server ticks, but sampling is controlled at that layer. They are not 45 ordinary full-MBE ticks. The unchanged MBE `serverTick` calls `attachments.refreshHostState`, which queries `level.getSignal` at six neighbors and can load an unavailable neighbor. Therefore no whole-MBE/no-world-callback no-load guarantee follows from these tests. Source-only, relay-only and double-chest-partner non-FULL availability checks must keep reporting their exact layer and may not load the target to prove it absent.

Independent physical unload/rebuild/recovery remains a separate natural-block-tick test, requiring removed old instances and reconstructed new instances, preserved facings/panel/ring and sampling resumed against the new source without historical backfill. A retained BE with `getChunkNow == null` does not establish physical removal or reconstruction.

Loot restoration uses the existing `helper.makeMockServerPlayerInLevel`, an `EmbeddedChannel`-backed connection, `useWithoutItem` and actual `ChestMenu` opening. This is a simulated connected creative player exercising the normal menu route. It does not establish noncreative survival or human multiplayer behavior. All 13 inventory targeted cases passed against the bound `df5d4c1f…` source. Their controlled non-FULL and mock-player limits remain; all 13 cases subsequently pass again in the complete native capture on the corrected combined source.

## Intentional differences

**D168 is a new intentional behavior boundary.** An unavailable first Luminometer position or selected transparent target produces no sample: retain previous raw reading, ring/index, current value/maximum and sample-derived display/redstone. Resume with one ordinary sample when a valid source returns, without backfill. User actions and other existing updates are not frozen.

This changes fixed GT6's continued world query/ring update and the modern direct Luminometer's former light-engine-cache read without a loaded-position gate. First-neighbor unavailability cannot reliably identify whether the missing block was a relay, so the change is not confined to a known forwarding branch. Existing no-load decisions did not automatically approve this pause policy. The inspected modern brightness getter reads existing light-engine storage; it is not asserted to unconditionally force-load. The exact missing-chunk light value or loading behavior of the 1.7.10 vanilla method has not been established here.

Thermometer's direct unavailable skip stays; delegated unavailability gets the same result. Loaded legitimate empty or no-chain-masked environmental coordinates remain measurable. [D168](../../reference/DECISIONS.md#d168--b04-environmental-sensor-loaded-measurement-boundary-2026-10-10) records the approved consequence. Existing normal/Post phase differences from legacy are retained, not newly repaired. No new balance/formula or provider accounting decision replaces D167. The extra transport-host method extends the already accepted pressure/progress loaded-only notification and deferred retry boundary to flow; it does not create a separate numbered decision or modify D168.

## Validation

**Evidence cutoff: 2026-10-10 14:28 UTC.** Evidence capture key: `b04-sensor-delegation-validation-20261010-1314`. The sole validator has executed the focused and targeted attempts below; the MBE correction has focused-r2, operating-r3 and lifecycle-r3 evidence, and the final portal fixture has a separate portal-r4 pass. The complete native capture, aggregate Java/Python results and final zero-drift comparison are terminal and recorded below; all validation JVMs have exited. Documentation preparation only read the receipts/source and modified isolated document candidates, without JVM, Gradle, GameTest or shared-tree writes. Counts labeled predecessor are not current-stage passes.

### Comparison baseline only

The preceding [forwarded Progressmeter stage](B04-FORWARDED-PROGRESS-SENSORS-STAGE-2026-10-10.md#validation), cutoff 12:50 UTC, records 811 discovered/reported native IDs, 808 PASS and three required normal-terrain-prerequisite FAIL, driver exit 1:

- `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`
- `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`
- `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`

Its `verifytreeproductsafteractualserverrestart` is existing-world PASS; it is not an independent cross-process restart run. Its 3,981 Java PASS consist of 1,710 fresh NeoForge and 2,271 reused (core 1,940, migration 328, localization three), with 53 Python freshly PASS. Use the actual latest complete capture to compare every discovered ID and every prior status. Do not turn the number three, the older number four, or existing-world restart status into an acceptance whitelist.

### Executed results and publication gates

| Gate | Observed result / remaining requirement |
| --- | --- |
| Initial focused NeoForge selectors | **314/314 freshly PASS**, including eight new measurement unit tests. This predates the MBE correction. The same focused set was rerun afterward: **focused-r2 314/314 freshly PASS**. |
| Operating-r1 | First **10 PASS**; case 11 light fixture overwrites official structure metadata, so that case/capture is **INVALID**, not PASS or an ordinary product FAIL. Last three **NOT RUN**. RCON stop refused, exit 111; collector Ctrl-C exit 130; normal stop unconfirmed; subsequent world-lock release confirmed. |
| Corrected operating-r2 | **14/14 PASS**, exact metadata/lime markers, normal stop and process exit 0; source `fc3aa6e181b0ffbe1b5cd2d2302621a25853ca733d197c4bf1026dcadb914e69`. After MBE correction, **operating-r3 again passes all 14**, exact metadata/lime markers and normal stop/exit 0. |
| Inventory targeted | **13/13 PASS**, exact metadata/lime markers, normal stop and process exit 0; unchanged source `df5d4c1faeb196b783064a8f12b0da24fd4201a4d6b0c522d0d3ed670e2ee4f3`. Retained for targeted evidence reuse; all 13 pass again in the final combined full native capture. |
| Lifecycle-r1 | First mask case PASS; second source-non-FULL **FAIL**, `sensor max 32 != 0`; six **NOT RUN**. Normal stop/process exit 0. Source `e2da2ff4e5c2a0d811a7062de646bd2a695bf95254eafb17acf085da75e57f74`. |
| Lifecycle-r2 readiness repair | First mask case PASS; second source-non-FULL **FAIL**, `missing still non-FULL`; six **NOT RUN**. Normal stop/process exit 0. Source `db459ef826b92cc5ce2a4d93016ff8d229efa2e2b20b7083c8e08cd27fb699cf`. |
| MBE correction and corrected-source reruns | Applied MBE `d6231a98…`: **focused-r2 314/314 freshly PASS**, **operating-r3 14/14 PASS**. Lifecycle-r3 **first seven PASS / eighth FAIL**, normal stop/exit 0, with unchanged `db459…` source/expectations. |
| Final portal fixture targeted rerun | Corrected lifecycle `7989ee18…`; **portal-r4 1/1 PASS**, exact metadata/lime marker, normal stop/exit 0. Only the formerly failed eighth case reran; all preceding methods/helpers are byte-identical. |
| Composite targeted coverage | **35 distinct methods with successful evidence = operating-r3 14 + inventory 13 + lifecycle-r3 first7 + portal-r4 one**. This is not one all-35 run, nor an all-eight lifecycle rerun on the final file. Inventory's targeted run predates MBE correction; all 35 methods also pass together in the later complete native gate on the final combined source. |
| Official `python3 qa/gametest_gate.py run --repo-root <repo> --report-dir <fresh-report> --timeout 1800` | **COMPLETE: 846 unique discovered/reported IDs, 842 PASS / four required prerequisite FAIL**, exit 1. Discovered.tsv, results.xml, summary and COMPLETE are present and consistent; all 35 new cases PASS. No reporter errors or timeout. |
| Full native old-ID comparison | Exactly **35 added / zero removed** against 811 predecessors; exactly one old-ID transition, `verifytreeproductsafteractualserverrestart` existing-world PASS→same-JVM prerequisite FAIL. |
| Full `./gradlew test` / `./gradlew build` | **PASS**, exit 0: **3,989 Java tests**, zero failures/errors/skips. **1,718 fresh NeoForge** + **2,271 reused UP-TO-DATE** (core 1,940, migration 328, localization three). |
| `python3 -m unittest discover -s qa/tests -p test_gametest_gate.py` | **53/53 freshly PASS**, exit 0. |
| Protected-source/resources comparison | Final comparison: **89,313 protected paths / zero drift**, generated resources stable. The earlier 89,310-path check remains historical; no datagen rewrite is claimed. |
| Exact-source publication/backup and independent review | **Pending**. |

### Complete native gate and exact old-ID comparison

The official driver completed at `2026-10-10T14:18:04Z` (recorded duration 489.123 seconds) and exited **1** for the actual required failures. `COMPLETE` contains `complete`; summary status is `complete`, `errors` is empty and `timed_out` is false. `discovered.tsv`, `results.xml` and summary each contain **846 unique IDs with identical sets**. The native JVM has exited. This is a complete capture, not a full-green result.

The final combined source passes **all 35 new delegation cases in that one complete gate**, including all 14 operating, all 13 inventory and all eight lifecycle cases with the corrected portal endpoint. This full run supplies integrated evidence beyond the earlier composite targeted 14+13+7+1. Previous sensor groups all retain PASS: forwarded Progressmeter12, direct clock11, pipe14, electric7, predecessor Progressmeter5 and pressure16, including cached-frontier/unchanged-output retry regressions.

Against the actual 811-ID predecessor, exactly 35 IDs are added, none are removed, and exactly one old status changes:

| Existing required ID | Previous status | Current status and exact prerequisite classification |
| --- | --- | --- |
| `verifytreeproductsafteractualserverrestart` | Existing-world PASS | **FAIL**: `restart verification refuses same-JVM prepare/verify; stop and restart required`. No independent restart was executed by this stage. |
| `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` | FAIL | **FAIL**, unchanged: `natural gate requires normal terrain`. |
| `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` | FAIL | **FAIL**, unchanged: `Natural ore lifecycle requires normal terrain, not flat fixtures`. |
| `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` | FAIL | **FAIL**, unchanged: `Natural layer lifecycle requires normal terrain, not flat fixtures`. |

These four remain actual required failures and account for the native exit 1. The only added failure status is the existing restart prerequisite returning to FAIL in a same-JVM run; it is not a newly discovered sensor-product defect. The previous existing-world PASS was already explicitly not independent-process restart evidence. Do not say all old statuses were unchanged, count the prerequisite as a pass, or infer an independent restart/full-green completion.

Exact receipts are `full/native-result.json`, `full/native-per-id-comparison.json`, `full/native-driver.exit` and `full/native-report/{discovered.tsv,results.xml,COMPLETE,summary.json,console.log}`. The independent aggregate results below are read from their own XML/log/exit receipts, not inferred from the native result.

### Aggregate Java and Python results

`./gradlew test build` finishes **BUILD SUCCESSFUL**, process exit 0, with **3,989 Java tests PASS**, no failures, errors or skips. Actual module XML totals and task-log execution states agree:

| Module | Tests | Execution in this aggregate run |
| --- | --- | --- |
| NeoForge | 1,718 | Fresh `:neoforge:test` |
| core | 1,940 | `:core:test UP-TO-DATE`, reused |
| migration tools | 328 | `:migration-tools:test UP-TO-DATE`, reused |
| localization tools | 3 | `:localization-tools:test UP-TO-DATE`, reused |
| Total | 3,989 | **1,718 fresh + 2,271 reused**, not 3,989 fresh |

The separate `python3 -m unittest discover -s qa/tests -p test_gametest_gate.py` run reports **53 tests / OK**, exit 0. Final protected-source comparison checks **89,313 paths with no drift**, `generated_stable: true`. This preserves unchanged/generated paths without claiming a new datagen execution. The initial 314-test focused run and the post-MBE-correction 314-test focused-r2 are both fresh separate focused evidence; neither replaces the full 1,718-test NeoForge run.

Receipts: `full/full-test-build.log`, `full/full-test-build.exit`, `full/test-results.json`, module `build/test-results/test/TEST-*.xml` (tools modules under `tools/localization` and `tools/migration`), `full/python-tests.log`, `full/python-tests.exit`, `full/protected-source-drift.json`. All execution processes are finished. Native's required-prerequisite exit 1 remains separate from aggregate/Python exit 0.

### Targeted IDs and what their passes establish

Operating-r2 passes these 14 methods: `forwardedmixedlongpressureprofiles`, `forwardedpressuresixinputsandlivefacings`, `forwardedeuextenderpost`, `forwardedeubridgepost`, `forwardedluextenderpost`, `forwardedlubridgepost`, `forwardedsmelterytemperature`, `forwardedmoldtemperature`, `forwardedbasintemperature`, `forwardedtemperatureprofilecontexts`, `forwardedextenderlightcoordinates`, `forwardedbridgelightcoordinates`, `forwardedgibblextenderpost`, `forwardedkilobridgepost`.

The mixed four-channel pressure fixture uses actual public-handler fills and independent raw 2,201,201,200 / capacity 24,000,000,000, distinguishing sum-before-divide for both units. Flow injects real packets into the actual existing sink, then observes natural source telemetry (7 EU / 16 LU), production Post and a physical lamp; it does not establish player-originated traffic. Pressure probes likewise use real injected fill and natural Pre/Post observations. Profile/orientation/environment matrices and repeated thermal purity reads are synchronous; the initial thermal ticks and light dark→15→14→dark sequences are natural normal ticks.

Inventory passes these 13 methods:

1. `universalrelayfourweighttiersreadrealchest`
2. `universalsmelteryproviderwinsbutinventoryrelaydoesnot`
3. `inventoryrelaycontainerreadingsandrelaycoverboundary`
4. `tankrelaythreecontainerunitsandrelaycoverboundary`
5. `forwardeddumpfullquantityandcovergates`
6. `forwardedlootchestremainssealeduntilnormalopen`
7. `forwardedlootbarrelremainssealeduntilnormalopen`
8. `forwardedweightkeepsnearhalfwhilecontainerfacadecombines`
9. `forwardeduniversalweightneverloadsotherchesthalf`
10. `forwardedinventoryweightneverloadsotherchesthalf`
11. `forwardedinventorysourcecoverkeepsbothrelaypathshonest`
12. `forwardedfluidsourcecoverpreservesinfowhilerelaycovergatesfallback`
13. `directcontainerbaselinesmatchinventoryandtankrelayreadings`

The Dump fixture retains eight owned sparse tombstones and an owned 1,000-item identity, compares full quantity against an independent single-item-composition oracle and against the native display-count oracle, and preserves provider/pool NBT and dirty callbacks while reading. All six inventory-capable profiles cover real pending chest/barrel loot, normal simulated-creative opening and recovered weight. Near-one/far-three chest weight remains one while the facade is 54 slots, Itemometer four and Stackometer two. Far-half non-FULL tests use the controlled measurement layer for at least 45 natural callbacks. These passes do not extend to every direct container source or human/survival multiplayer.

Lifecycle's eight-case set is `forwardedrelayandfiltermaskkeepenvironmentcoordinates`, `forwardedsourcenonfullpolicies`, `forwardedrelaynonfullpolicies`, `forwardedextenderweightphysicalreload`, `forwardedbridgeweightphysicalreload`, `directenvironmentnonfullskipsandnaturallyresumes`, `forwardedreplacementandselfloopuseliveidentity`, `forwardedportalpairingmasksonlypairedtarget`. R1/r2 ran only the first two and left six unrun. R3 ran all eight: the first seven PASS and the last FAIL. After the range-only fixture repair, portal-r4 reran only the last case and PASSed. The first seven and all helpers are byte-identical in the final source; these are composite results, not one clean eight-case run.

### Executed failures and the approved transport correction

1. **Operating metadata failure:** The initial source `93e549225629e951a445c6683a6659d6c12604fc1a49752c85291cec74a9fc65` passes ten cases, then its light-box floor at relative y=0 overwrites the official structure metadata host at relative 0,0,0. `forwardedextenderlightcoordinates` is unclassifiable/INVALID, with bridge-light and both pressure-Post cases unrun. The isolated stop connection is refused (111); cancellation exits the collector with 130. The raw capture and cancellation receipt are retained, and lock availability is checked before another run. Two generated literal floor changes y=0→1 repair the fixture. Fresh operating-r2 then passes all 14 normally. The initial capture must not be retrospectively called normal-stop-zero.
2. **Lifecycle first failure:** R1 mask/environment PASS is followed by source-non-FULL FAIL, `sensor max 32 != 0` (server log line 147), leaving six unrun. The test had waited fixed idle4 after one registration without proving an actual natural Post had committed. The repair checks host validity before registering once and waits for continued absence, valid registration, a positive natural-Post dirty count and raw 0/0. It does not weaken maxima, shorten the 45-step window, add registration retries or manually commit.
3. **Lifecycle readiness rerun still fails:** The same first mask case passes under r2, but source-non-FULL fails with `missing still non-FULL` (log line 515), again leaving six unrun and stopping normally. The readiness repair exposes the source being loaded rather than establishing a passing window. It is not a successful production fix.
4. **Concrete source-backed cause:** Idle EU in FULL mode initially has raw 0/32 and output 0. Losing the provider correctly produces 0/0, which makes FULL output 15. The transport host's explicit `level.updateNeighborsAt` enumerates six direct neighbors through vanilla `level.getBlockState`→FULL/create-allowed chunk acquisition. In the corner fixture, sensor `(488008,200,488016)` has its north immediate neighbor `(488008,200,488015)` inside the missing source's chunk; relay is `(488009,200,488016)`, source `(488009,200,488015)`. This reachable source/geometry route explains why a subsequent read can see the source's 32 maximum again. No runtime stack/event trace was captured, so exact event timing is not asserted. The corner already avoids the documented straight comparator second hop but cannot avoid the explicit six-face notifier.
5. **Approved production correction:** CLAIMS `08508a6d…` adds only `MachineBlockEntity.commitSensorTransportPost`. Its trailing direct notifications are replaced by the same ServerLevel changed-signal `notifySensorPostNeighbours` / unchanged-signal pending `retrySensorPostDust` branch used by pressure/progress. Six inserted lines replace two old lines. The sampling/display/dirty prefix and every byte outside this method remain unchanged, including cached missing-frontier/dependency rewalk logic and pending retry. MBE preimage is `679319a1c3b2d29730444adfdb8b030a978c9b2bac3f6401c1210e5752f1c930`; approved candidate is `d6231a98074ce0a42dd0acbebf972200cecdb6936af01be0485e115c622688aa`; patch is `20de22958fe0e291d5d6bce87f563b8dac8ab11ae3ae5efa03a0a9e825107cef`. The sole validator applied this exact candidate; focused-r2 and operating-r3 passed, and lifecycle-r3 passed the original source/relay non-FULL transitions plus the first seven cases. The eighth case exposed a separate range-invalid test endpoint, described below.
6. **Preserved regression and limits:** Pre-seeding the runtime to raw 0/0 before registration was proposed but rejected and never implemented. The first actual FULL output transition and unchanged `db459…` lifecycle assertions remain. Unconditional `setChanged` retains its existing vanilla comparator/straight-second-neighbor limitation, and arbitrary third-party callbacks are not guaranteed load-free. Reusing the loaded-only helper is bounded host integration, not a change to readings, cadence, provider epochs or D168.

### First-executed portal fixture failure and exact correction

Lifecycle-r3 retains all eight outcomes: first seven PASS, then `forwardedportalpairingmasksonlypairedtarget` FAIL (`explicit same-level paired endpoint`), normal stop/process exit 0. This is the eighth case's first actual execution, since r1/r2 had stopped at the second case. It is a fixture range defect, not a portal algorithm defect.

The old source and remote endpoint differ by dx=4010,dz=4972, so horizontal squared distance is **40,800,884**. Existing `PortalLinkLogic` / `PortalPairing` accepts candidates within the seeded **512² = 262,144** bound; the intended target could not qualify. The minimal generated repair replaces the remote endpoint declaration/comment with `f.sourcePos.east(256)`, squared distance **65,536**. It does not alter PortalRuntime, channel/activation order, pairing range, registry cleanup or any measurement assertion.

Final lifecycle SHA-256 is `7989ee1846f21f88b4656406d6dcddb918364f60e23c2b98f2464d5af73c5b40`, from `db459ef826b92cc5ce2a4d93016ff8d229efa2e2b20b7083c8e08cd27fb699cf`; incremental patch `7b61927b3356c7dbc27d144689cd2f6796457f8057975dec01d620ee50ed424e`. The seven passing methods/helpers and all eighth-method bytes except the declaration/comment are preserved exactly. The initial generation call was authorization-denied; after exact authorization was supplied, the same parameters retried once and succeeded, with both raw responses retained. This is not a model outage or quality retry.

`native-portal-r4/targeted-result.json` records only this corrected last case: PASS, exact metadata/lime marker, normal stop/process exit 0. The fixture still uses one physical portal BE and explicit same-level A/B runtime endpoints, with actual target identity, masked context and remote non-FULL/no-UNKNOWN-ticket checks. It does not prove cross-dimensional discovery or two-physical-portal lifecycle.

### Retained development history

The following are known **static rejected or repaired unrun drafts**, not executed test failures. They must remain distinct from later actual compile/native results.

1. Initial resolver draft was discarded; a subsequent `sensorTarget(MachineBlockEntity, Direction)` was replaced to preserve loaded self validation, Universal unavailable-null/masked-context behavior, and TANK self without an outbound dependency. Masked BE must not be revived through capability queries.
2. Generated `isFluidFamily()` and `hasExtenderRuntime(...)` calls were invented APIs and were repaired before candidate acceptance. Two initial unit drafts were rejected for wrong packages/factories, nonexistent catalog types, incorrect face expectations/weight units and vacuous profile checks. Smaller unit fragments replaced them; invented weight enum names were replaced with `kind.isWeightFamily()`.
3. Static review found that applying `loadedItemEndpoint` to every direct item container could alter existing composter/chest behavior. The precise direct/self capability-path repair was applied in runtime source `3ce2582b14f32b496ecad1ce6aca8b1fc9e3217ce8336d82a227e8402be6a1a7`, used by the interim focused/native runs.
4. Initial operating fixture was rejected for incorrect relay mutations/facings, null-side real fluid-handler use, and wrong bridge expected direction. Revisions require the same relay instance, real filled sources and exact accepted amounts, including equal-front/second orientation.
5. Inventory fixture revisions address wrong weight/material units, vacuous facade expectations, ticking a replaced/removed sensor, replacing a relay while purportedly toggling its cover, reuse of a filled drum, and invented Dump APIs. The final Dump fixture must retain the global pool and clean only its own UUID entries. Loot menu opening and non-FULL half-chest evidence require the specific boundaries described above.
6. Initial lifecycle fragment was rejected for invented classes/packages/annotations and failure to use the real fixture. No-chain revisions corrected source identity updates, relay orientation setters, temperature maximum lookup, correct first-relay targeting and real enum/item factories. Normal-stage non-FULL sampling is explicitly at `SensorRuntime.tick`, not full `MachineBlockEntity.serverTick`.

All original requests/raw responses, rejected candidates, applied fixture repairs, receipts and diagnostic material are retained. The final result records every failed/invalid attempt, applied repair, targeted/full result and the final eleven source bindings; these histories are not replaced by the successful latest captures. Inventory also retains one authorization-review rejection and the exact same call succeeding after supplied authorization and one retry; it is not a model service outage or runtime test failure. A normal server stop/exit 0 alone is not a native pass. A rejected unrun draft is not a runtime failure. A memory-admission wait is not a test execution. No current-stage success is inferred from a prior stage or from a model response. The original `interim-validation-result.json` is retained unchanged: its last `next` text predates the subsequent `08508a6d…` authorization; that historical sentence does not cancel the recorded scope expansion. Evidence includes `focused-result.json`, `focused-r2-result.json`, each targeted receipt/server log including operating-r3/lifecycle-r3/portal-r4, `native-operating/observer-cancellation-receipt.json`, the source-bindings array and transport-diagnosis method/platform excerpts.

### Current exact-source bindings

The eleven scoped Java files below were read from the accepted combined tree at this cutoff. These hashes identify the source used by the complete native and aggregate validation; hashes alone do not establish test outcomes. Full paths are the same approved paths in Changed above.

| Java file | SHA-256 |
| --- | --- |
| `ExtenderTargetResolver.java` | `540efb9feb5775c1637cb2a96b388ac8217e34c20a53ba3c5e7a77a264cac81c` |
| `SensorEnvironmentMeasurements.java` | `eed81fa546aa92a847ab95c3984a867ae70019fdd1f316fb0713d1ec16026b23` |
| `SensorPressureMeasurements.java` | `8be2e9fc4601ba97c660fc34d364b9867e61e3934b489ed6e2e42c230255bb13` |
| `SensorRuntime.java` | `3ce2582b14f32b496ecad1ce6aca8b1fc9e3217ce8336d82a227e8402be6a1a7` |
| `SensorTransportMeasurements.java` | `00104607e3295ff7e0c2806ec7e9ffc45aadaadb68a1db9b34065398a7310de3` |
| `SensorWeightMeasurements.java` | `f4624d965e7d47c810f23ed581db8fb08eb69d7fbf3311a5908fc8e4676413bf` |
| `B04ForwardedSensorMeasurementsTest.java` | `5ab774a91fb5824c6d4febdb654ff862b3cc43254e652deed996becadc65ae4b` |
| `B04ForwardedSensorGameTests.java` | `fc3aa6e181b0ffbe1b5cd2d2302621a25853ca733d197c4bf1026dcadb914e69` |
| `B04ForwardedSensorInventoryGameTests.java` | `df5d4c1faeb196b783064a8f12b0da24fd4201a4d6b0c522d0d3ed670e2ee4f3` |
| `B04ForwardedSensorLifecycleGameTests.java` | `7989ee1846f21f88b4656406d6dcddb918364f60e23c2b98f2464d5af73c5b40` |
| `MachineBlockEntity.java` | `d6231a98074ce0a42dd0acbebf972200cecdb6936af01be0485e115c622688aa` |

### Final evidence binding

Final `validation-result.json`, created `2026-10-10T14:28:32.339681+00:00`, has SHA-256 **`4df0ff289bd4e383f5787ac2b6c1537031d1425048803539bb7ff7c762b134e6`**. Its baseline is the stated PR381 head/tree, its `validated_code_paths` matches all eleven Java hashes above, and its native/Java/Python/drift results match the raw receipts inspected for this report. It records `docs_applied: false` and backup/publication/review pending at capture time. Documentation preparation does not change that execution result or claim publication.

The preceding draft/attempt receipts remain retained, including the immutable interim result whose historical `next` sentence predates the later MBE scope approval. The initial operating metadata-invalid raw capture, stop refusal/cancellation, both failing lifecycle absence attempts, successful real-host correction, first-executed portal failure, authorization-review retries and final portal correction remain part of the evidence history. There was no runtime pre-seed workaround and no new portal-range production behavior.

## Documentation updated

- `docs/LEGACY_MAPPING.md`: append this bounded existing-source mapping and explicit D168 classification.
- `docs/PARITY_MATRIX.md`: append current-stage status, phase/fixture limits and source boundaries.
- `docs/DECISIONS.md`: append approved D168; retain D167 and every earlier decision verbatim.
- `docs/reports/B04-FORWARDED-SENSOR-SOURCES-STAGE-2026-10-10.md`: this report.

These candidates preserve the three document preimages byte-for-byte and are not shared-tree application or publication. Final integration must preserve newer B01/B04 EOF additions and recheck D168 ownership; no whole-document overwrite of other owners' changes is permitted.

## Risks / TODO

1. Exact-source backup/publication and independent review remain pending. The complete native gate retains three terrain prerequisites and one same-JVM restart prerequisite as actual FAIL; this stage supplies no independent restart or full-green claim. Whole-package acceptance remains open.
2. Fluidometer/Bucketometer vanilla fluid-block sources and applicable IFluidBlock-equivalent semantics are not implemented by capability forwarding. TANK self must not accidentally inherit a remote block fallback. Full Dump Itemometer counts and general Itemometer/Stackometer pending-loot read guards also remain separate direct-source gaps.
3. Fluid-pipe retained thermal state/cooldown is not provided by merely reading a fluid attribute or temperature admission limit. Named Brass/Bronze telemetry remains absent where no real provider exists.
4. BasicProcessing remains paused for B02's authoritative phase/work and transient completion contract. BatteryBox's existing stored/max getters require its separately coordinated handoff. Axle/GearBox telemetry and nuclear sensors belong to B03/B08 source contracts. One-hop routing does not implement them.
5. B07 part/controller routing needs a valid, current owner binding contract; no packed-position shortcut or unchecked stale controller access. Portal cross-world pairing, discovery and physical lifecycle remain independent work.
6. No human multiplayer, full legacy all-sensor Post, independent-process restart or whole-MBE no-force-load guarantee is introduced. Manual client visual review remains waived only to the previously approved extent; automated panel/renderer/resource/codec/synchronization regressions remain required.

## Next task

B04 — After this stage's backup/publication/independent-review gates, evaluate the separately scoped direct-container-source completeness group (fluid-block inputs, Dump item counts and pending-loot read semantics). Do not implement it under this 15-path window. Other provider-owner and portal boundaries above remain separate; B04 stays ACTIVE.

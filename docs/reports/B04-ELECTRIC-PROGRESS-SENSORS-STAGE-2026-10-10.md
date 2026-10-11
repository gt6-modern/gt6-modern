# B04 — Electric-wire/cable Progressmeter provider stage

## Task

B04 storage, transport and automatic control: extend existing Progressmeter 31018 to catalog electric wires and cables. B04 remains ACTIVE under its existing owner and [PR #381](https://github.com/gt6-modern/gt6-modern/pull/381). This is one additional provider family, not another sensor identity or whole-package completion; dispatch remains 19 of 21 sensor identities.

The coordinator identifies the source baseline as `4c66f428de3b3819b0b6817cc3c9f5414c7514d9`, tree `26aa01dd9d246dcdd02b6e44f74faf40ac5ba3e5`, with [clean independent review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6095634332) and verified Library v6 backup. Main CLAIMS-only commit `e8cc43237bb6f6bba7f788e4f852998d4b5aa10a` registers this exact five-Java-file/three-document stage. These source and publication bindings are coordinator-provided; the isolated checkout intentionally has no Git metadata. Baseline review and validation do not certify this candidate.

## Changed

The bounded Java window is:

1. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`
2. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java`
3. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ProgressSensorRuntimeTest.java`
4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ElectricProgressSensorGameTests.java` (new)
5. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ElectricProgressSensorLifecycleGameTests.java` (new)

The sole production edit adds the existing `energyRuntime().state()` provider after the unchanged redstone branch, reading `packetsThisTick()` and `packetBandwidth()`. Both supported kinds are included: 480 `ELECTRIC_WIRE` and 150 `ELECTRIC_CABLE` catalog definitions. The formerly broad unsupported-transport unit fixture becomes explicitly `ITEM_PIPE` because electric transport now has a provider.

Existing pure-core `ElectricWireState` owns packet accounting/epoch advancement; `SensorState` owns saturation, averaging, latest maximum and modes. NeoForge owns the read-only provider adaptation and tests against registered hosts, routing and post delivery. No core implementation, transport provider, endpoint, host, server-post scheduler, capability, registry, UI, resource, generated output or save schema changes are included.

## Legacy references

Pinned GregTech6 commit `3703e40308c8c030763fd6297dea8b210d2a77b1`, under `legacy-reference/src/main/java/`:

- `gregtech/tileentity/sensors/MultiTileEntityProgressmeter.java:43–58`: `getCurrentValue` / `getCurrentMax` delegate to `ITileEntityProgress` before the separate spawner path.
- `gregapi/tileentity/connectors/MultiTileEntityWireElectric.java:232–233`: `getProgressValue` / `getProgressMax` return `mTransferredAmperes` / `mAmperage`, independently of side.
- The same electric class: `transferElectricity:170–188`, `addToEnergyTransferred:191–199`, `onTick2:145–155`, and NBT methods at 111–123 establish routing accounting, above-rating visibility, ordinary ticker reset and transient transferred counters. Electrometer tooling uses `mWattageLast`, a different quantity.
- `gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160,282–284`: ordinary server-post sampling, signed-int saturation, ring average, latest maximum, modes and 16-bit display.
- `gregapi/GT_API_Proxy.java:478–503`: sensor second-post queue runs during server END.

## Behavior preserved

### Raw amperage, rating and provider epoch

The reading is raw accounted packet count (amperes) divided by rated packet bandwidth. It is not EU, wattage, stored energy or remaining bandwidth. Values above rating remain visible before existing sensor saturation/mode processing. The sensor follows the current provider's routing accounting, including propagated upstream overload billing; it does not reconstruct values from receiver energy or substitute the offered packet count. Simulation/rejection must not create live traffic.

The source getter is pure: it does not route, burn, decay, advance time, copy-for-tick, or normalize a stale reading. The exact observable value belongs to the provider's latest accounting epoch. A FULL-accessible source that is not ticking can retain an older epoch until its own ticker or executed routing advances it. This is not a guarantee of world-current-tick freshness.

Ordinary live electric transport ticking invokes `advanceTick(gameTime)` even without traffic. A new epoch clears transient packet counters; repeated advancement within the same epoch preserves them. Executed routing advances before accounting, while simulation uses a copy. Receipt followed by the real ticker in that same epoch and the reverse order therefore retain the same reading. The sensor introduces no independent clock or idle-reset policy.

Existing wrong-kind, server-side, loaded-chunk and nonremoved-host checks remain. Missing/removed/non-FULL-accessible and unsupported sources return `(0,0)`; an accessible idle electric provider returns zero with its actual nonzero rating. Mass-storage and all six redstone-wire mappings are retained.

### Existing sampling, output and lifetime

Existing Progressmeter dispatch samples every server post, including non-20 ticks; ordinary sensor ticking does not also commit a sample. Existing signed-int clamps, average/latest-maximum behavior, percent/full/not-full/setpoint modes and 16-bit display are reused. Configuration and sampled ring state persist through the sensor's existing save/load schema. Electric traffic counters are transient and start at zero on physical provider reconstruction; new routed traffic supplies subsequent readings.

Native ticker-order scenarios explicitly call the real transport ticker in the same epoch on either side of receipt. They do not demonstrate every possible naturally scheduled block-entity ordering. The following idle-clear phase observes ordinary natural ticking and post dispatch. Synchronous manual-commit mode/average cases are separate white-box integration scenarios, not elapsed-tick experiments.

Source non-FULL observation must be kept distinct from physical unload/removal and fresh block-entity reconstruction. Existing output-face/input exclusion, vertical orientation and real-consumer behavior remain the host's responsibility. The shared deferred notifier is unchanged, including its 100-blocked-post refresh, O(reachable-dust) full scans and vanilla `setChanged()` comparator second-hop boundary. Loaded source lookup does not imply universal post no-force-loading.

## Intentional differences

None introduced. Existing partial-provider and presentation boundaries remain: the generic panel/`~` glyph is reused, with no new player-visible strings or artwork. This adds the electric family without claiming complete Progressmeter parity.

## Validation

**Evidence cutoff: 2026-10-10 08:58 UTC. Validated stage candidate with three required native prerequisites; exact-source backup, publication and independent review pending.** All results below belong to this five-Java-file electric candidate. Predecessor passes and generated method counts are not new acceptance evidence.

- The first focused `:neoforge:test` invocation passes **166/166 freshly executed tests**, zero failures/errors/skips, exit 0. It compiles the first four changed paths and runs 14 selected progress, pressure, weight, container, world/transport, persistence, codec and renderer suites. There is no initial focused failure. The fifth lifecycle holder is applied afterward outside the JVM window; separate `:neoforge:compileJava` exits 0 without rerunning the 166 tests.
- The official-command targeted native run passes **7/7**, with exact method metadata and lime markers for every target, normal stop sent and process exit 0. This is a targeted development capture, not the combined native gate. There is no initial targeted failure. Earlier erroneous generated candidates were rejected before application/execution and are not test failures.
- The complete official native gate (`python3 qa/gametest_gate.py run`, under the serialized validation supervisor) finishes with **774 cases: 771 PASS and three required normal-terrain prerequisite failures**, driver exit 1. All seven electric cases, five predecessor progress cases and 16 pressure cases PASS together. All 767 predecessor IDs remain; exactly seven new IDs are added. The only old-ID status change is `verifytreeproductsafteractualserverrestart`, FAIL→PASS on the current existing world. This is not an independent-restart experiment, a restart fix, or a new restart guarantee.
- Failures remain `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` and `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`. They require normal terrain rather than this flat fixture; no full-green native claim is made.
- Full `test build` exits 0 with **3,918 Java tests PASS**, zero failures/errors/skips: **1,670 fresh NeoForge** tests and **2,248 UP-TO-DATE/reused** tests (core 1,917, migration 328, localization three). The installed Gradle 9.2.1 launcher and pinned Java 21 run the equivalent full `test build` tasks; exact launcher/options are retained with the terminal validation evidence. Reused module results are not described as freshly rerun core acceptance.
- **53 Python tests freshly PASS**, exit 0.
- **89,293 protected paths show zero drift**, including generated resources. Final source bindings retain the five Java paths, their pre/post hashes and the separate lifecycle application. The sole production change is the read-only electric-provider branch; providers, hosts and dispatch remain unchanged.

The adapter suite covers all 630 electric definitions' empty/charged/removed readings, source-accounting seams, partial acceptance/rejection/simulation, raw epoch retention/read purity, saturation and above-rating values. Calls to `accountAccepted` are explicit unit-fixture accounting seams, not native routing proof. Runtime cases exercise actual adapter readings through the existing state seam, modes, average/latest maximum and persisted samples.

The native operating holder (SHA-256 `f889679a7106820374e09c3a8f0eb139913db9c65ceabdd15364e45a6c8dcc03`) passes real wire/cable routing into a native EU endpoint, post/consumer timing, partial/simulated/refused/above-bandwidth scenarios, six faces and modes. Real same-epoch ticker calls establish the two ordering arrangements; the subsequent idle phase uses ordinary natural ticking. Synchronous manual commits remain distinct from elapsed-tick observations.

The two-case lifecycle holder (SHA-256 `90b24df6d042a00ce81f48c542ab17c4bc6a26a833bd8d82a476bf17a5f5614f`) passes distinct accessibility and teardown scenarios. A FULL-only sensor observes its non-FULL source for 45 natural posts at `(0,0)`; restoring source FULL accessibility without ticking exposes the same retained raw `1/rating`. The physical teardown case removes and reconstructs hosts: provider counters restart at zero/rating, sensor panel/ring state survives, old sensor identities from two generations remain inert, and old source handlers reject traffic. A NORMAL-post producer uses production routing before production LOWEST sampling. This does not equate non-FULL accessibility with actual destruction of a block entity.

The 16 pressure cases pass on this current candidate and retain the shared notifier's deferred dust-recovery coverage; no new electric-only deferred-dust case is claimed. The targeted, combined-native and full Java captures remain separate. No real-multiplayer result or new controlled-restart result is supplied.

## Documentation updated

- Append-only electric-provider mapping in `docs/LEGACY_MAPPING.md`.
- Append-only electric-stage scope/evidence in `docs/PARITY_MATRIX.md`.
- This new `docs/reports/B04-ELECTRIC-PROGRESS-SENSORS-STAGE-2026-10-10.md`.

Historical document bytes and candidate chronology are preserved. `docs/DECISIONS.md` is unchanged because no new gameplay divergence is introduced. B00 retains aggregate-ledger ownership.

## Risks / TODO

- Exact-source backup/publication and independent review remain pending at the evidence cutoff. The combined native gate retains three required normal-terrain prerequisites; no new controlled-restart proof is supplied.
- Real-multiplayer and full B04 acceptance are not established by this stage.
- Remaining Progressmeter providers include item-pipe transfer count, fluid transferred amount, barrel/process duration, vanilla spawner and bridge/extender forwarding. Stored-fluid pressure is not transferred-fluid progress. Battery/axle stays B03, multiblock delegation B07 and radiation B08.
- Sensor identity dispatch remains 19/21; Tachometer 31019 and Geiger Counter 31020 remain outside this stage. All-definition adapter coverage does not establish all-definition acquisition or native-world coverage.

## Next task

Complete this electric-provider candidate's exact-source backup/publication and independent review. Do not begin another provider family from this report.

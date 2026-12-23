# B04 Tachometer axle-source stage — 2026-10-19

## Task

B04 — storage, transport and automatic control: real axle → Tachometer31019 → redstone consumer. This internal functional stage follows reviewed B03 axle provider PR463 (`2786350f1cbbbbf9d77d585ee947f5c945e14184`) and the precise merged scope registration PR469 (`df0501171db26c2462e924e82ae77521132545e0`). Implementation branch: `agent/dot/b04-tachometer-axle`, based on that exact registration merge.

This stage is axle-source integration. It does not complete B04, implement a gearbox provider, or close the Tachometer's survival acquisition chain. No substitute recipe is added.

## Changed

- `core/.../sensor/SensorMeasurementKind.java`: exact `MultiTileEntityTachometer` classification, divisor1, transport-flow family only. Twenty of the21 real sensor catalog identities now resolve; Geiger Counter31020 remains unsupported.
- `neoforge/.../machine/SensorTransportMeasurements.java`: use the existing optional `CatalogTransportBlockEntity.axleRotationReading()` without creating another provider or timing mechanism.
- The four registered existing tests adjust mapping/classification/routing expectations and verify Tachometer's ordinary-tick/dirty contract.
- New `B04TachometerMeasurementsTest`, `B04TachometerGameTests`, and `B04TachometerLifecycleGameTests` cover real axle profiles, invalid sources, actual crank/motor/pump control, signed/short/refused/simulated offers, six input orientations, save/compact sync, forwarding, replacement/overload, unavailable chunks, physical reconstruction and separate-server restart.

The existing sensor runtime, MachineBlockEntity, Post dispatcher, axle state/runtime, energy algorithms, assets, generated outputs and recipes are unchanged.

## Legacy references

Read-only baseline: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, verified from the local pinned checkout.

- `src/main/java/gregtech/tileentity/sensors/MultiTileEntityTachometer.java:42–56`: axle `mTransferredLast`; maximum `mPower * mSpeed`; distinct gearbox branch.
- `src/main/java/gregapi/tileentity/connectors/MultiTileEntityAxle.java:90–96,105–130,166–167`: host-tick publication/reset, accepted-power accounting and source-side spin-up; progress power is a different measure.
- `src/main/java/gregapi/tileentity/machines/MultiTileEntitySensorTE.java:124–160`: server-Post sampling, persisted averaging, eight modes and redstone.
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1998`:31019 identity and the real Tachometer acquisition recipe requiring the Tacho Meter, Brass gears, TinAlloy double plate and RedAlloy fine wire.
- `src/main/java/gregtech/tileentity/energy/transformers/MultiTileEntityGearBox.java:182–217`: separate transfer accounting; the Tachometer gearbox maximum is `mMaxThroughPut * 16`. A catalog shell alone is not this provider.

## Behavior preserved

- Read real previous-host-tick RU units, `abs(speed) * acceptedPower`, against `maxSpeed * maxPower`. This is neither RPM nor a packet count. Reading does not advance/reset accounting or infer freshness from wall/game time.
- Existing normal sensor ticks register the host but do not sample, advance history or mark persisted sampling dirty. The natural server Post commits every sample, including unchanged zero/idle values.
- Real idle axles expose zero with a positive rated maximum; missing, wrong, removed and quarantined sources expose0/0. Existing FULL comparison therefore retains15 for0≥0.
- Existing one-hop universal extender/bridge resolution and loaded/live identity checks are reused. Inventory/fluid profiles gain no mechanical forwarding; chains and loops do not recurse.
- The same mode, setpoint, averaging, hexadecimal, input/front, redstone face and compact numeric contracts apply. Full history persists; raw readings and axle transfer authority are transient.

## Intentional differences

None added by this stage. Existing modern platform and loading decisions remain in force. Unsupported gearbox/acquisition work is an explicit incomplete boundary, not an intentional gameplay substitute.

## Validation

Validation used the root-coordinated exclusive cloud JVM lane, Java21 and the existing managed Gradle9.2.1 launcher. Gradle stayed at1GiB with one worker/no parallel; dedicated servers stayed at2560m with an unchanged2GiB available-memory/free-disk floor. No user-computer or manual client observation is claimed.

### Passing source-bound results

| Source / evidence | Result | Scope |
| --- | --- | --- |
| r1, `focused-r1` | **322 PASS**, zero failure/error/skip, exit0 |129 core +193 NeoForge focused tests; all16 tasks freshly executed. |
| r4, `native-r6` | **31/31 PASS**, save/stop exit0 |6 new operating cases +4 new lifecycle/availability +6 B03 transfer +2 B03 lifecycle +2 existing EU/LU +8 existing transport lifecycle +3 shared panel cases. |
| r5, `compile-r5` | **PASS**, exit0 | Official compilation and acceptance-server preparation after the restart-only marker isolation fix. |
| r5, `restart-r7-a` and `restart-r7-b` | **2/2 PASS**, both save/stop exit0 | Actual physical eviction, saved history, two independent dedicated-server JVMs, disk restoration and natural Post recovery. |

The focused command was exactly:

`python3 ../../toolchains/gradle-managed.py :core:test --tests '*sensor*' --tests '*RotationalAxleStateTest' :neoforge:compileJava :neoforge:compileTestJava :neoforge:test --tests '*TachometerMeasurementsTest' --tests '*B04*Sensor*Test' --tests '*B03AxleRuntimeTest' --no-daemon --console=plain --max-workers=1 --no-parallel -Dorg.gradle.jvmargs=-Xmx1g`

Source snapshots: r1 patch SHA256 `909812702207a1c541503f2fb0a1a6d9e34d3c3c94c27d34cbbb42d3b61f6eef`; r4 `7ca0bac8e10780e0c227581bc5394785103dc62bf08436bc62c846a845e30095`; r5 `3621315cbb3402840ef8016bb3995c7239eede5a3cf302fea514dc03cc4490ff`. Per-file hashes accompany each snapshot. Production and unit-test bytes are identical across these snapshots. The31-case result belongs to r4: r5 only changes the restart marker isolation/border prerequisite and this report; normal-case logic is unchanged. Final report-only edits do not claim a new local full-suite run.

After official `:neoforge:compileJava :neoforge:prepareAcceptanceServerRun -Pgt6AcceptanceRoot=<isolated-runtime>` preparation, the equivalent direct launcher reused this worktree's exact official child-server argv,98 classpath entries, own VM/program argfiles, classes/resources/core jar, profile and server properties. Each start reverified71897 input-file hashes and the frozen source. Only the resident Gradle parent topology was removed; server heap, test selection/timeouts, world settings and resource guards were retained. No B01 classpath or compiled output was used. The final A/B prepared proof SHA256 is `f7037b98fd594b6c7f0ffbba575d465d26406751d2b715d67aa7de024623cdb0`.

Lifecycle registration uses `-Dneoforge.enableGameTest=true -Dgt6modern.tachometerLifecycleTests=true`. The external driver runs native GameTests through the actual server command, checks the exact structure metadata and official lime/red result marker, and saves/flushes/stops each process. Restart A and B are the manual-only commands `restartAPersistRealHistoryAfterPhysicalEviction` and `restartBVerifyDiskHistoryAndNaturalPostRecovery`, in independent JVMs sharing one disposable world. B does not recreate fixtures, inject NBT, manually tick hosts or invoke Post dispatch.

A recorded process `29ecd047-8d58-4a57-8337-97e3dc844b70`, start `83:2026-10-19T06:48:19.760Z`; B recorded `c28f6e2d-aff2-43cd-a316-6881be0b8647`, start `82:2026-10-19T06:50:15.620Z`. Both reference the same persisted run `ff314ce0-99a5-4580-a946-1517f39f1454`, with A_PREPARED then B_VERIFIED. Minimum available memory was2828578816 bytes for native31,2841452544 for A and2779459584 for B, all above2GiB. Final same-session RSS samples contain no Java process after each exit.

Raw evidence, commands, source/input manifests, RCON marker/metadata receipts, process proof and sanitized RSS samples are retained in `/workspace/shared/b04-tachometer-20261019/`, principally `focused-r1`, `native-r6`, `compile-r5`, `restart-r7-a`, `restart-r7-b`, and `restart-r7-process-proof.json`.

### Retained failures and corrections

- Initial independent review found restart B could see three zero Post samples while persisted visual rotation remained latched. It now waits for the provider's natural `rotation()==0` before requiring spin-up. No provider reset or production change was made; re-review cleared it.
- The original official native launch hit the unchanged memory floor before any case. A later prepared-launch preflight compared post-server normalized properties with the initial template and stopped before any JVM/case; the proof now binds the byte-identical original/prepared launch templates and retains both hashes. Neither event is a product PASS.
- Source r2 / `native-r4-prepared`: **8 PASS,1 FAIL,1 server-crash interruption,21 NOT_RUN**. Two new fixtures incorrectly stopped the real pump, which intentionally rejects RU while stopped. The signed case failed real prefill; the lifecycle producer's failure escaped Post and crashed the server. These failure/stack/crash logs and the old world are retained, not relabeled as setup-only failure. Fixtures now leave the pump enabled; callback discrepancies schedule an actual GameTest failure in its own context rather than throwing out of the event bus.
- Source r3 / `native-r5`: **30 PASS,1 FAIL**, save/stop exit0. The remaining signed-case assertion incorrectly equated the sensor's previous Post sample32 with the axle's current host-tick publication. The corrected same-callback snapshot proves short/full offers do not change the provider epoch: real0→8176→8192RU admission, exactly1 of2 packets accepted, full-buffer refusal0, unchanged exact publication, then natural sensor16→0. No short/refusal assertion was weakened. It passed in r4/native-r6.
- Source r4 / `restart-r6-a`: **A FAIL**, save/stop exit0, **B NOT_RUN**. A marker FULL ticket only two chunks from the source prevented complete holder eviction. Official `DistanceManager.addRegionTicket` uses level33; `ChunkLevel.MAX_LEVEL=33+RADIUS_AROUND_FULL_CHUNK`; `ChunkMap.updateChunkScheduling` only schedules removal beyond that level. The r5 marker is exactlyR+1 chunks away, so its propagated source level isMAX_LEVEL+1. A checks the world border. Actual source eviction, both old-host `removed` checks, frozen5ticks, persistence and separate-JVM assertions remain intact; the corrected A/B passed with the marker still loaded.

Independent static reviews cleared the successive corrections, including the official scheduler and ticket-radius source checks. `git diff --check` passes. Full mandatory `test`/`build`, latest-published-head Codex review, necessary hosted CI and conflict/merge gates are tracked on the product PR; no duplicate local full-suite or final-main completion is claimed.

## Documentation updated

This report is the stage evidence destination. Root-serialized stage-only EOF additions to `LEGACY_MAPPING.md` and `PARITY_MATRIX.md` accompany publication; no new `DECISIONS.md` entry is required.

## Risks / TODO

- Tachometer31019 survival crafting remains unclosed; no cheap recipe bypass.
- Gearbox measurement awaits a genuine B03 gearbox provider.
- Manual client visual observations remain **NOT_OBSERVED** under the Owner exemption. Automated numeric/resource checks do not claim manual visuals.
- MP01 is the separate later real-multiplayer acceptance task.
- No B04/package-complete or current-main delivery claim precedes review, CI and merge gates.

## Next task

Continue the next registered B04 functional stage after this axle-source stage's integration gates; do not expand this window into gearbox implementation or acquisition substitutes.

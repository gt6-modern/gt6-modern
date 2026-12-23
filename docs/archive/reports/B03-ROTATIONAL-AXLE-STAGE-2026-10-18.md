# B03 — real rotational axle stage (candidate, 2026-10-18)

## Status

Owner GPTdot; branch `agent/dot/b03-power-storage`; coordinated base
`e09112988e7cc8a321130df5a5fc85b36f5d8c85`. This report describes a source-prepared
candidate. Main/test compilation, focused checks, eight ordinary native cases
and independent A/B/C restart acceptance now pass on the source identified below.
Independent static review is clear. Latest-head Codex review, official required CI
and merge requirements are separate gates. No whole-package completion follows;
B03 remains ACTIVE.

## Source and profile evidence

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregapi/tileentity/connectors/MultiTileEntityAxle`: `transferRotations`,
  `addToEnergyTransferred`, `onTick2`, injection/sided acceptance, persisted
  rotation latch and progress fields.
- `TileEntityBase09Connector`: `onPlaced`, `onToolClick2`, `connect`,
  `disconnect`, saved connection mask and reciprocal neighbour notification.
- `TileEntityBase11ConnectorStraight.connect`: remove perpendicular connections.
- `gregapi/tileentity/base/TileEntityBase04MultiTileEntities.popOff`: drop the
  axle and remove the block once.
- `Loader_MultiTileEntities.kinetic`, lines1663–1763: 52 distinct registered
  axle profiles; `CS.VMAX` provides maximum speed, not `CS.V`.
- `MultiTileEntityTachometer`: current `mTransferredLast`; maximum
  `mPower*mSpeed`. Custom gearbox telemetry has a separate source.

A read-only comparison against main48b446 found all52 IDs, maximum speed,
packet power, diameter, zero loss and source lines equal to independently
extracted pinned source rows. New unit fixtures independently enumerate the13
material groups ×4 sizes. This is catalog evidence, not52 acquisition chains.

## Implemented candidate boundary

Pure `RotationalAxleState` owns signed transfer accounting, spin-up, overload,
prior-host-tick publication and visual-latch restoration. NeoForge owns current
loaded-owner checks, straight physical routing, real endpoint execution,
connection masks, paid wrench dispatch, persistence and block pop-off.

The native capability now handles actual ROTATIONAL_AXLE entries. The former
`NativeTransportRuntime.transferEnergy` remains compatibility accounting; it is
not used as a second budget by the new physical route. Routing walks straight
already-loaded axles iteratively, then unwinds accepted power as the source's
recursive route does. There is no global graph rebuild or synthetic production.

A first rotation whose previous visual direction is zero consumes the original
power as spin-up. Later delivery bills only real accepted packets, except an
overloaded axle consumes the original offer as in source. Absolute speed×power
is published only by a real host tick; querying telemetry changes no state.
The source's actual overspeed condition applies even if downstream accepted
power is zero; the nearby comment does not override its executable condition.

Configured connection masks survive reload; live neighbour changes do not
recreate disconnected sides. Existing six connection booleans render the mask.
Wrench actions retain cover dispatch priority and use the existing paid10000
work path. Invalid/future/foreign axle state quarantines the owner and retains
its raw axle data and paid covers; removal/energy work stays blocked. A valid
complete record can restore it. No transfer counters, stored impulse or tick
age are persisted. Old perpendicular generic-shell connection projections
normalize to disconnected because those shells had no real RU route.

Real terminal support is deliberately finite: dedicated packet converters,
rotational pumps and actual BASIC_PROCESSING runtimes. Generic production
shells, portal/bridge forwarding and custom gearboxes do not become real RU
consumers by exposing a handler. B04 sensor dispatch is unchanged: later
Tachometer work may consume this raw provider only after delivery gates pass.

## Test preparation

- Core: spin-up, both signs, exact/over-speed, real accepted-power accumulation,
  overload original-offer consumption, tick publication, transient reset,
  malformed arithmetic and invalid latch.
- Platform:52 independent profile fixtures, every straight mask, malformed /
  future / foreign owner save, raw retention, valid recovery, detached handlers
  and read purity.
- Native: actual player clicks →wood axle →small pump →one water block removed
  into1000mB; finite18432EU passive cell →LV motor →bronze axle →same real work,
  with motor loss/spin-up/pump debits checked; direct capability six-face probes,
  perpendicular rejection, spin-up and real overload single drop/stale handler.
- Lifecycle: actual chunk eviction requires both absent loaded chunk and old BE
  removal, then a distinct restored owner; future-state paid-cover retention;
  manual A/B/C restart methods require distinct process UUIDs and persisted marker
  phases, then verify exactly-once destruction and no second-restart replay.

The finite cell setup charges through its real admission gate once; no recipe
or generic shell manufactures the test's energy. Direct capability checks are
not presented as natural emission scheduling. Mock player interactions are
server-side tests, not independent connected multiplayer clients.

## Validation

Executed source: local `8c14aa1ae7a159198bd2669377537e3278a172f4`, remote
`f52ef3fa4a71ec831e5a8ca797b35d7707cb9c7a`, exact tree
`bcae5857c23ffa575d04e745619f3b2d633f77a4`. Subsequent evidence-only documentation
commits do not change the Java hashes listed below; their Git trees are different
and are not presented as the original executed tree.

- `git diff --check`: PASS.
- `focused-r2`: main/test compilation PASS; `B03AxleRuntimeTest` 5/5 newly executed,
  zero skips/failures/errors. Unchanged `RotationalAxleStateTest` 5/5 was retained
  by Gradle UP-TO-DATE from the prior successful run, not freshly executed.
- `native-r2`: 8/8 ordinary native cases PASS. This includes real paid placement,
  denied reciprocal/remote wrench permissions with no payment, real crank and
  finite cell/motor world-water removal, publication/axis/overload behavior,
  actual unloaded chunk plus removed old owner, and paired marked/unmarked
  paid-cover rejection → save → fresh-owner quarantine → valid recovery.
- `restart-A-r3`, `restart-B-r3`, `restart-C-r3`: PASS in three independent
  server processes. Each server exited 0 after save-all flush and stop. Shared
  persisted run `59b16164-fca6-486b-95b5-1a01256dd388`; process UUIDs:
  A `d433fc46-e6f0-4d33-9ed4-15faae88fd11`,
  B `6ea377be-e0db-4c0a-a945-84625654dbc5`,
  C `237404b0-b685-486a-8156-1c2fa7eaa492`.
  A published genuine 16 RU and saved the configured mask. B restored mask48
  with zero transient telemetry, revoked the removed handler and observed exactly
  one actual axle drop with entity tracking loaded/ticking. C found the axle
  still removed, exactly one recovered item and no replayed drops.

Raw native evidence retains complete server logs, RCON command/results, exact
structure metadata, official result-marker observations, source hashes, process
arguments and terminal summaries. Runs used the managed JDK21/Gradle launcher,
one worker, 1 GiB Gradle heap and 2560 MiB server heap, with RAM/disk floors.
No full local suite, real connected multiplayer or client-animation observation
is claimed. No generated resources changed.

The initial `restart-B-r1` failure is retained rather than rewritten: synchronous
chunk block loading preceded entity-section readiness. Saved entity NBT contained
exactly one axle item at `(45216.5640,200.5253,45216.5013)`, age0, despite the immediate
query missing it. The fixture now waits for actual entity tracking before exact
count/no-replay assertions; product drop semantics and count1 were not weakened.
`restart-A-r2` passed alone before subsequent product review fixes; it is not
counted as a complete ABC run or evidence for the final source.

### Executed Java source SHA-256

- `core/src/main/java/org/gt6modern/core/transport/energy/RotationalAxleState.java`: `9e3ebc4708fce5f253ddbc8020ab0e4d65bede1d4440d0361afb22761c23d47f`
- `core/src/test/java/org/gt6modern/core/transport/energy/RotationalAxleStateTest.java`: `e325c1011a2aa256a47b5562c57f7c3d5bebc450a9525535944c9316a9b1e3b0`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogAxleRuntime.java`: `78867b5949390112634a468c509e02c3e6fedfc5a34a5511fd29e91d0b470082`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`: `e182dbf8430f98343fd629975d421803460df63cf945ef30f02b56b2e336968e`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`: `b423916ccfdb5d4275b67e4db56aaa2548047760ee27ce14bd0346c6d806076f`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/HandCrankBlockEntity.java`: `fea481169541aed8f6426772bf460033642799264176409f003c43e7a310517c`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03AxleTransferGameTests.java`: `456b0f2625416106fc6343d06b11d6ff30e25cb244b7ddbb2bbce148a9ee1913`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03AxleLifecycleGameTests.java`: `d718aea6c0dabded83cf26351ea3498518400a37a5c0ead71a54744ec7d0da97`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/B03AxleRuntimeTest.java`: `d6f1a3971615e0b65e0f058f93dba5cc9aaf3f7f756243a3d91cd994979a93a9`

## Independent-review corrections

The first frozen candidate was retained as `ff614fbf7ae36cb51eed0bc8c7f7c7fc85c27439`.
Review identified three issues corrected in the next candidate:

- Both block interaction entrypoints now reject opaque axle owners before generic
  attachment dispatch. The paid-cover fixture uses actual item payment and checks
  sneaking removal, ordinary configuration and new installation, live cover state,
  inventory conservation and the original opaque snapshot.
- The finite motor fixture initializes the empty host chain before its one-time
  cell charge, avoiding a first-host-tick rejection/backlog that could change the
  spin-up packet. Its exact conservation equality remains unchanged.
- Placement geometry is treated as intent: `placed()` starts disconnected and
  commits only validated faces. Saved-mask loading is unchanged. Actual BlockItem
  placement cases cover solid obstruction, blocked peer cover, permitted peer
  reciprocity and replaceable-air placement, including persisted masks and payment.

These regressions passed in the final-source runs listed above.

## Remaining B03 work

This stage does not complete thermal tiers, steam turbines/liquid motors,
custom gearboxes, MU/QU/ZPM, acquisition chains or whole-package acceptance.
Only existing1102/1202 specializations consume actual solid-fuel/boiler state;
other unreplaced energy shells remain incomplete. B02 manufacturing and B04
sensors keep their separate owners and gates. The copied compatibility energy
model is not evidence of full power-network gameplay.

## Rejected-owner persistence and reciprocal permissions

The axle-only `gt6modern_axle_quarantined` field is present only in rejected
snapshots. Its presence, including an unknown value/type, keeps a fresh owner
opaque. It is not a new valid-save schema or a migration version. Complete valid
replacement data without the marker may recover a quarantined owner; an incomplete
legacy-looking record cannot. Valid complete legacy owners without axle data still
migrate normally. Rejected incoming fields replace whole top-level fields, never
recursively merge nested compounds. Missing axle/transport fields stay missing.
When a partial incoming record omits attachments, only already-owned live attachment
data is retained as a fallback, and the rejection marker prevents that fallback
from turning the record into accepted legacy. It creates no new covers or drops.

Placement and wrench changes share a player permission preflight for the owner,
direct reciprocal peer and perpendicular peers that would be disconnected. The
selected peer is always checked even when currently disconnected. Native regression
cases cover denied direct/remote peers, unchanged connection masks and unpaid tools,
then authorized connection and denied reciprocal disconnection. These checks and
save-to-fresh-owner regressions passed final-source execution and independent static
review; latest-head repository review and official CI remain separate requirements.

## Review follow-up — 2026-10-19

The earlier validation and Java hashes above remain evidence for their stated
source. Integration head `9799d269ce9f2f0bd031921b68caf0957d4054a5` passed official
CI run [39139468452](https://github.com/gt6-modern/gt6-modern/actions/runs/39139468452)
with 4,984 tests. Subsequent review identified stale ENERGY_MODEL status and a
redundant per-packet visited HashSet. Both were corrected within this stage.

New executed source: local `4bc30d27f65ae7d1f2d706f8a9ff5ef44370d7eb`, remote
`9a40b138f8fbda92fd4faeab07e00bd361d216da`, tree
`efd548aa70344da417991df08797016c4b79f811`. CatalogAxleRuntime SHA-256 is now
`100f16f60b289cf11f99c498e28778a9e583cb74caccf0a046d02ae92db79222`; all other B03 Java files retain their hashes above.
Entry remains fixed throughout routing, so every opposite-face step advances
monotonically on one axis. Long coordinate-delta checks reject integer wraparound
without per-segment hash allocation. The reverse unwind list and signed packet,
spin-up, acceptance and overload accounting are unchanged. Independent static
review found no issue in this narrow follow-up.

- Compilation and focused platform tests: PASS, B03AxleRuntimeTest 5/5 newly
  executed; unchanged RotationalAxleStateTest 5/5 retained by Gradle UP-TO-DATE.
- All eight ordinary native cases: PASS on this exact tree, including finite
  motor conservation, all six physical directions, overload/stale handle, real
  chunk unload/reload and paid-cover quarantine. Server exit 0; source clean.
- Raw evidence: `b03-validation-20261019/focused-r3` and `native-r3`.
- Independent A/B/C was not repeated after this routing-only change. The earlier
  three-process PASS remains bound to tree `bcae5857`; persistence/test source
  is unchanged. Full local suite and real connected multiplayer remain unrun.

Any subsequent report-only commit has a distinct tree but identical B03 Java to
`efd548aa`. Latest-head repository reviews and official CI remain required.
B03 as a whole remains incomplete.

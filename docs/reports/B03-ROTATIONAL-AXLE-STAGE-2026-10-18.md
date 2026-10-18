# B03 — real rotational axle stage (candidate, 2026-10-18)

## Status

Owner GPTdot; branch `agent/dot/b03-power-storage`; coordinated base
`e09112988e7cc8a321130df5a5fc85b36f5d8c85`. This report describes a source-prepared
candidate. Compilation, JUnit, native tests, independent restart processes,
full test/build and independent review are **NOT_RUN**. No delivery or completion
claim follows from this document. B03 remains ACTIVE.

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

`git diff --check`: PASS during source preparation. All Java/Gradle/native and
restart execution: NOT_RUN, awaiting root's single-JVM lane. Existing accepted
resource/heap driver and final-source binding are mandatory. No generated files
were changed. No actual client rotation-animation observation is claimed.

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

These added regressions remain NOT_RUN until the single-JVM lane is granted.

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
then authorized connection and denied reciprocal disconnection. These new checks
and save-to-fresh-owner regressions require final-source execution and review.

# GT6 Modern Energy Model

## Scope and evidence baseline

This document defines the vocabulary and invariants required by the first
powered progression. It does not declare one universal energy API and does not
map every concept to Forge Energy.

All legacy references below are from the pinned GregTech 6 commit
`3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregapi/data/TD.java`, nested class `Energy` and its `ALL_*` lists;
- `gregapi/tileentity/energy/ITileEntityEnergy.java`, especially
  `doEnergyInjection`, size/amount bounds and `Util.emitEnergy*`;
- `gregapi/tileentity/machines/MultiTileEntityBasicMachine.java`, fields
  `mEnergy`, `mInputMin`, `mInput`, `mInputMax`, `mStateNew`, `mStateOld`, plus
  `readFromNBT2`, `doInject`, `doWork` and `doActive`;
- `gregtech/tileentity/energy/converters/MultiTileEntityEngineSteam.java`,
  fields and `onTick2`;
- `gregtech/loaders/b/Loader_MultiTileEntities.java`, Bronze Steam Engine ID
  1302 and tier-one Crusher ID 20021;
- `gregapi/data/CS.java`, `EU_PER_WATER`, `STEAM_PER_EU` and
  `STEAM_PER_WATER`;
- `gregapi/fluid/FluidTankGT.java`, transfer and persistence operations.

## Packet vocabulary

The legacy energy interface passes four independent facts:

```text
energy family + block side + signed packet size + packet count
```

`ITileEntityEnergy.Util.emitEnergyToSide` passes a packet to the adjacent
receiver and returns how many packets the receiver consumed. The signed packet
size is not the same thing as the block side. A negative KU/RU size describes
the physical direction of the motion; the side describes which face connects.

Modern pure-core energy values therefore use:

- a stable namespaced family ID;
- a non-zero signed `long` packet size where the family permits a sign;
- a strictly positive `long` packet count;
- checked multiplication for absolute transferred units;
- an explicit simulation/execution operation at the platform boundary.

Minecraft `Direction` remains a NeoForge concern and never enters core.

## Family summary

| Family | Legacy symbol | Size meaning | Amount meaning | Sign | Near-term users | Current status |
|---|---|---|---|---|---|---|
| Steam | `TD.Energy.STEAM` | unused, always 1 | litres of steam per tick | positive | boilers, steam engines/turbines | represented as fluid for T050/T051 |
| Kinetic push | `TD.Energy.KU` / `KINETIC_PUSH` | push (+) or pull (-) impulse | packet/power count | both signs valid; alternating for basic machines | Bronze Steam Engine, Crusher | implemented and tested in T053 |
| Rotation | `TD.Energy.RU` / `KINETIC_ROTATION` | speed; clockwise (+), counter-clockwise (-) from receiver perspective | power | both signs valid | turbines, motors, rotational machines/axles | native packet family and 52 axles implemented in T127D |
| Heat | `TD.Energy.HU` / `HEAT` | unused, always 1 | heat/temperature amount | positive | burning boxes, boilers, furnaces | native size-irrelevant packet family implemented in T127D |
| Electricity | `TD.Energy.EU` / `ELECTRICITY` | voltage | amperage | legacy list permits negative, normal transfer is positive | electrical machines, wires/cables | native packet family plus 480 wires/150 cables implemented in T127D |

The semantic claims in this table come directly from the comments on the
corresponding `TD.Energy` fields. Membership claims come from
`ALL_KINETIC`, `ALL_NEGATIVE_ALLOWED`, `ALL_ALTERNATING`,
`ALL_SIZE_IRRELEVANT` and `ALL_EXPLODING` in the same class.

## Steam and fluid units

Legacy steam uses litres both as a fluid amount and as the amount of the
`TD.Energy.STEAM` family. `TD.Energy.STEAM` says the packet size is irrelevant
and the amount is steam per tick. `CS.STEAM_PER_EU` is 2 and global
`CS.STEAM_PER_WATER` is 160. Individual machines may define their own physical
conversion constants: `MultiTileEntityEngineSteam.STEAM_PER_WATER` is 200.

GT6 Modern's first fluid boundary explicitly defines:

```text
1 NeoForge mB = 1 GT6 litre
```

Steam storage and transfer use the T050 fluid model rather than pretending
that steam is Forge Energy. The selected Bronze Steam Engine consumes complete
200 mB batches, as detailed in `docs/archive/slices/STEAM_SLICE.md`.

## KU — kinetic push/pull

### Semantic meaning

`TD.Energy.KINETIC_PUSH` names KU "Piston Power": packet size is push when
positive and pull when negative; amount is power. KU appears in
`ALL_KINETIC`, `ALL_NEGATIVE_ALLOWED`, `ALL_ALTERNATING` and `ALL_GT`.

The sign is physical phase, not negative stored energy. Legacy
`MultiTileEntityBasicMachine.doInject` records the sign in `mStateNew`, takes
the absolute packet size for bounds/storage, and adds positive absolute units
to `mEnergy`.

### Packet and capacity constraints

The tier-one Crusher registration (ID 20021) supplies `NBT_INPUT = 32`.
`MultiTileEntityBasicMachine.readFromNBT2` derives:

```text
minimum packet size     16 KU
recommended packet size 32 KU
maximum packet size     64 KU
```

The selected recipes need at least 16 KU/t. A packet whose absolute size is
below 16 cannot power a recipe tick. A packet above 64 is an overcharge in the
legacy machine. T053 rejects it deterministically at the capability boundary;
explosion/structural damage is postponed until those world consequences have a
dedicated inspected task.

The receiving buffer never stores negative energy and never exceeds its
declared capacity. A receiver reports whole packets accepted. No partial packet
is invented, and checked arithmetic prevents size-by-count overflow.

### Alternation

KU is the only member of legacy `ALL_ALTERNATING`. The Crusher records the
latest positive/negative input phase. Legacy `doActive` permits final recipe
completion only at the positive-to-negative phase transition
`mStateOld && !mStateNew`.

For the T053 one-tick processing bridge:

- either KU sign can provide absolute work;
- the receiver preserves the most recent phase for deterministic tests and
  future completion parity;
- the already established one-tick recipe progress model is retained;
- strict completion-on-transition behavior remains a documented follow-up
  because retrofitting it changes T040 snapshots and all starter durations.

That staging difference must remain visible in `DECISIONS.md` and the parity
matrix rather than being silently described as full alternation parity.

## Bronze Steam Engine conversion and output

The Bronze registration (ID 1302) sets:

```text
efficiency          5000 / 10000
kinetic capacity    24000 KU
output basis        24 / STEAM_PER_EU = 12 KU
emitted family      KU
steam input face    rear
KU output face      front
```

`MultiTileEntityEngineSteam.onTick2` performs two distinct operations:

1. Convert every complete 200 L batch to a pre-efficiency 100 units, retain
   50 KU at Bronze efficiency, and try to emit 1 L distilled water per batch.
2. Derive an output size from the 0..31 fill state, alternate its sign with the
   piston phase, emit one packet, and subtract that output from stored KU while
   active.

T051 implements and tests operation 1. T053 implements the KU packet and
adjacent machine interaction for operation 2. An emitter can lose its offered output
when no compatible receiver consumes the packet; this is an explicit legacy
loss path, not duplication.

## RU — kinetic rotation

`TD.Energy.KINETIC_ROTATION` defines RU size as signed rotation speed and amount
as power. Its sign is described from the receiver's perspective. RU belongs to
the kinetic and negative-allowed families but not `ALL_ALTERNATING`.

Known users inspected for this boundary include steam turbines configured in
`Loader_MultiTileEntities` with `NBT_ENERGY_ACCEPTED = TD.Energy.STEAM` and
`NBT_ENERGY_EMITTED = TD.Energy.RU`, plus
`gregapi/tileentity/connectors/MultiTileEntityAxle.transferRotations`.

RU is not an alias for KU. T127D adds its own catalog definition, whole-packet
receiver policy, native capability and 52 axle definitions. Axles preserve
signed speed, packet/power bandwidth and overload reporting. The inspected
16 RU/t molten Bronze Mixer requirement therefore cannot execute through a KU
or EU receiver. Actual motors, turbines, Mixer consumption and resulting world
damage belong to their T127E machine implementations.

## HU — heat

`TD.Energy.HEAT` defines HU with irrelevant size (normally 1) and amount as
heat/temperature. `MultiTileEntityBoilerTank` accepts HU and converts water to
steam; its registration uses `NBT_OUTPUT_SU`, while `CS.EU_PER_WATER = 80` and
`CS.STEAM_PER_WATER = 160` define the global water/steam relation.

HU is neither steam nor KU. T127D implements it as a distinct native family
whose packet size is normalized to one and whose amount is heat. Negative HU
size is rejected and no fluid or Forge Energy conversion occurs. Boiler heat
storage, temperature, calcification and failure are machine-owned behavior and
remain T127E rather than gaps in the family contract.

## EU — electricity

`TD.Energy.ELECTRICITY` defines packet size as voltage and packet amount as
amperage. It belongs to the negative-allowed and exploding sets. T127D keeps
that identity separate from FE and expands the pinned loader helpers into 480
bare electric wires and 150 insulated cables. Each conductor has its own
maximum voltage, per-tick amperage bandwidth and per-segment voltage loss;
loss preserves the packet sign, and exceeding voltage or amperage produces an
explicit overload result for the world owner. Whole packets are never split to
fit capacity. Electric machine behavior, shock/fire/explosion consequences and
optional external-energy adapters remain T127E/Phase 13 as appropriate.

## Transfer direction and world adapter rules

- Energy family and signed physical phase are core facts.
- Input/output block faces are persisted block state and NeoForge facts.
- The Bronze Steam Engine accepts steam on its rear and emits KU from its
  front (`MultiTileEntityEngineSteam.getFluidTankFillable2` and
  `isEnergyEmittingTo`).
- The tier-one Crusher accepts KU on its rear
  (`Loader_MultiTileEntities`, ID 20021, `NBT_ENERGY_ACCEPTED_SIDES = SBIT_B`).
- T053 exposes a custom sided BlockCapability for KU. It does not reuse
  `Capabilities.EnergyStorage`, because FE cannot encode KU sign/phase or GT6
  packet bounds.
- T127D adds `Gt6EnergyHandler`, the native family-qualified capability used by
  EU, RU, KU and HU. The prior KU capability is an adapter, not a second energy
  model.
- The server owns injection, storage, processing and output. Client state is a
  read-only presentation mirror.

## Conservation and explicit loss rules

For every core transfer:

```text
accepted units <= offered units
new receiver units = old receiver units + accepted units
new emitter units = old emitter units - emitted/declared-loss units
```

T053 tests these cases:

- packet accepted within capacity;
- packet rejected for wrong family, zero size/count or invalid side;
- packet rejected when absolute size is outside 16..64 KU for the Crusher;
- simulation changes neither endpoint;
- conversion produces 50 KU and explicitly accounts the other 50 units as
  efficiency loss for each 200 mB steam batch;
- a deterministic engine-to-Crusher tick cannot duplicate KU or advance the
  Crusher without a valid packet;
- saved capacity state remains bounded.

Known deliberate loss paths:

- Bronze conversion loses 50 of each theoretical 100 units at 50% efficiency;
- T061 buffers distilled-water condensate and discards only output-capacity
  overflow; destination execution shortfalls roll back to the output tank;
- active legacy steam-engine output can be spent even if no adjacent receiver
  accepts it; T053 records whether the packet was delivered while preserving
  the declared loss;
- T127E catalog shells record production overflow and return-undelivered excess
  above capacity as explicit `overflowDiscarded`; committed conversion loss is
  consumed from the buffer and never refunded (D076).

## T127E energy-family machine shells

The catalog shells (burning boxes, boilers, steam engines, converters, battery
boxes, crystal chargers, laser chains, gear boxes, multiblock energy and
nuclear reactors) emit with a probe/commit protocol each server tick:

1. Gather the adjacent `NATIVE_PACKET_ENERGY` receivers.
2. `probeDemand` asks each compatible receiver with simulated reception how
   many whole packets it would accept right now; type-mismatched receivers are
   skipped.
3. The core `EnergyMachineState.tick` runs against that summed demand.
   Committed emission consumes the packet units plus the conversion loss from
   the buffer; when the buffer cannot cover both, emission and loss are scaled
   down so `emit + loss == stored` (full consumption, no deficit).
4. `emitToReceivers` commits whole one-unit packets in receiver order. If the
   receivers accept less than the probed demand (probe/commit race), the
   undelivered units are credited back via `returnUndelivered` — up to buffer
   capacity, with the excess recorded as explicit `overflowDiscarded`.
   Conversion loss is never refunded.

Invariants:

- `emitted <= committed` and `undelivered = committed - emitted`;
- returned units never exceed capacity; the remainder is explicit loss;
- production overflow accumulates in `overflowDiscarded` across ticks; it is
  not replaced each tick;
- `receivePacket` rejects size×count arithmetic overflow instead of wrapping;
- machine save data with an unsupported schema version is skipped with a server
  warning and the shell starts from its default empty buffer, keeping the
  schema version as the forward-compatibility surface (unlike the Crusher's
  fail-closed restore under D033).

This differs from the T053 Bronze Steam Engine slice, which preserves the
legacy spend-even-if-unaccepted output rule; catalog shells only convert what a
receiver accepts. Sided routing and real fuel/inventory input remain T127F.

Known limitation (receiving side): a shell's inbound capability writes into its
`PacketEnergyBuffer` while the emission state machine tracks a separate
`EnergyMachineState` buffer. The two ledgers are not bridged yet, so energy
received by converter/battery/charger shells accumulates in the packet buffer
and never enters the emission state machine. Emission currently runs purely off
the shell's own `productionPerTick`; the receive-to-convert path is T127F
wiring, not an established conversion loop.

## Persistence

Persist stable family IDs and semantic long quantities, never registry indexes
or enum ordinals. A machine snapshot validates its schema, family, capacity and
packet phase before acceptance. Minecraft directions use named block-state
properties rather than numeric legacy side constants.

The current implementation does not promise conversion of 1.7.10 NBT.

## Deferred questions

- strict KU completion only on a push-to-pull transition;
- legacy overcharge damage and explosions;
- pressure/overfill/vent behavior of steam engines and boilers;
- full closed-loop distilled-water use beyond the registered/buffered output;
- machine-specific EU/RU/HU production, consumption and conversion;
- overcharge/overspeed shock, fire, explosion and structural consequences;
- HU temperature, boiler calcification and material limits;
- optional FE/Flux and other external compatibility adapters (1.7.10 vs 1.21.1
  API divergence is recorded in
  [LEGACY_MODERN_API_DIVERGENCE.md](LEGACY_MODERN_API_DIVERGENCE.md)).

Each item requires a selected gameplay task and exact legacy inspection before
implementation.

## B03 axle candidate clarification (2026-10-18)

Earlier T127D statements that52 axles were implemented described catalog and
abstract conductor limits. On audited main48b446, ROTATIONAL_AXLE had no native
world handler; only EU wire/cable and laser runtimes supplied those endpoints.
The B03 candidate now adds real straight RU routing and explicit connection
state without reusing the abstract reserve counter as a second budget. The
source consumes first-spin power, unwinds actual accepted power, and pops an
overloaded segment while billing the original offer. `mTransferredLast` is
prior-host-tick absolute speed×accepted power, not instantaneous nominal speed.
No getter, probe or save grants a fresh energy pulse. Current supported terminal
scope is dedicated converters, rotational pumps and real BasicProcessing only.
Custom gearboxes and other deferred providers remain incomplete. The executed
source passed compilation/focused tests, eight ordinary native cases and three
independent A/B/C restart processes; see the exact-source bindings and retained
failed-run history in [the stage report](../archive/reports/B03-ROTATIONAL-AXLE-STAGE-2026-10-18.md).
Official CI passed 4,977 tests on `69d32c4` and 4,984 on integration head `9799d26`.
Later source changes require their own validation and latest-head review/CI;
these stage results do not complete B03.

## B03 single-block steam turbine

The fifteen `MultiTileEntityTurbineSteam` identities use a dedicated real-fluid
runtime, not the generic energy-family shell. Recommended input I already
contains the source `STEAM_PER_EU=2` multiplier. The rear tank holds 8I mB;
a batch starts at I and consumes the whole tank. Each batch contributes
floor(steam/2) capacitor units now and the same amount on the next tick,
which takes priority over another tank batch. Steam's consumption-limited
converter clamps output at twice nominal RU and drains the mode-scaled input
maximum each tick, even when the receiver refuses. Capacitor storage is not
artificially clamped to the packet-input capacity. Reversal changes signed RU
and clears only capacitor storage; stopping prevents new fill, not already
paid conversion. The front is an idle-configurable RU producer, never a packet
input capable of creating steam.

Both the piston engine and turbine declare class-local `STEAM_PER_WATER=200`;
`CS`'s global160 does not replace either override. The turbine saves its
modulo200 counter separately from deferred energy. Condensate is attempted on
four perpendicular sides in pinned `FACING_SIDES` order; unaccepted water is
explicitly discarded, with no drain capability or replay buffer.

Dedicated schema1 saves preserve tank, capacitor, pending second half,
condensate remainder, mode, direction, stopped state and catalog identity.
Old modern generic-family outer IDs select the dedicated host. Their RU
packet snapshot is retained as opaque migration data and is never interpreted
as steam or used to restart the old unbacked shell production. Paid configured
covers remain attached to the same catalog identity. Unknown/malformed owner
data is retained opaquely and blocks runtime/capability/tool access.

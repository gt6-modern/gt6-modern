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
| Rotation | `TD.Energy.RU` / `KINETIC_ROTATION` | speed; clockwise (+), counter-clockwise (-) from receiver perspective | power | both signs valid | turbines, motors, rotational machines/axles | documented, not implemented |
| Heat | `TD.Energy.HU` / `HEAT` | unused, always 1 | heat/temperature amount | positive in the first slice | burning boxes, boilers, furnaces | documented, not implemented |
| Electricity | `TD.Energy.EU` / `ELECTRICITY` | voltage | amperage | legacy list permits negative, normal transfer is positive | later electrical machines | out of current scope |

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
200 mB batches, as detailed in `docs/STEAM_SLICE.md`.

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

## RU — kinetic rotation (documented boundary)

`TD.Energy.KINETIC_ROTATION` defines RU size as signed rotation speed and amount
as power. Its sign is described from the receiver's perspective. RU belongs to
the kinetic and negative-allowed families but not `ALL_ALTERNATING`.

Known users inspected for this boundary include steam turbines configured in
`Loader_MultiTileEntities` with `NBT_ENERGY_ACCEPTED = TD.Energy.STEAM` and
`NBT_ENERGY_EMITTED = TD.Energy.RU`, plus
`gregapi/tileentity/connectors/MultiTileEntityAxle.transferRotations`.

RU is not an alias for KU. It will receive a separate family policy when a
rotational machine or axle becomes the selected progression need.

T062 introduces the stable `gt6modern:kinetic_rotation` identity only so the
inspected 16 RU/t molten Bronze Mixer recipe can state its real requirement.
It adds no RU buffer, capability or transfer behavior; therefore the recipe
cannot accidentally execute on the existing KU-powered Crusher path.

## HU — heat (documented boundary)

`TD.Energy.HEAT` defines HU with irrelevant size (normally 1) and amount as
heat/temperature. `MultiTileEntityBoilerTank` accepts HU and converts water to
steam; its registration uses `NBT_OUTPUT_SU`, while `CS.EU_PER_WATER = 80` and
`CS.STEAM_PER_WATER = 160` define the global water/steam relation.

HU is neither steam nor KU and is not routed through the T053 kinetic
capability. Boiler heat storage, temperature, calcification and failure require
their own inspected slice before implementation.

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
  the declared loss.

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
- RU axle topology and receiver-relative sign;
- HU temperature, boiler calcification and material limits;
- EU voltage/amperage and external compatibility.

Each item requires a selected gameplay task and exact legacy inspection before
implementation.

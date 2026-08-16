# First Steam Progression Slice

## Selected legacy machine

T051 selects the normal Bronze Steam Engine registered by
`gregtech/loaders/b/Loader_MultiTileEntities.java` as multi-tile ID 1302 and
implemented by
`gregtech/tileentity/energy/converters/MultiTileEntityEngineSteam.java`.

The pinned registration configures:

- efficiency: 5000 / 10000 (50%);
- internal kinetic capacity: 24000 KU;
- configured output basis: `24 / STEAM_PER_EU` = 12 KU;
- emitted family: `TD.Energy.KU`;
- steam input: rear face;
- kinetic output: front face.

## Exact conversion implemented in T051

The legacy class uses a local conversion batch of 200 L steam. Global
`CS.STEAM_PER_EU` is 2, so every complete batch represents 100 energy units
before efficiency. The Bronze engine retains 50%:

```text
200 L steam -> 50 KU stored + 50 units conversion loss
             + 1 L distilled-water condensate
```

GT6 Modern uses 1 mB = 1 GT6 litre at this boundary. A server tick converts as
many complete 200 mB batches as the current steam tank and remaining 24000 KU
capacity permit. It never consumes a partial batch. No steam is consumed while
the machine is stopped or while fewer than 200 mB are available.

T050 deliberately registers only water and steam. Distilled water is therefore
accounted as `condensateDiscardedMb` and discarded, matching the legacy
engine's behavior when no adjacent receiver accepts its distilled-water output.
Its registration and recoverable output wait for the first real requirement in
T060/T061.

## Intentional staging differences

- T051 converted and stored KU without emission. T053 now emits the first
  signed KU family through a front-sided custom capability; this line remains
  historical staging context.
- When the 24000 KU buffer has insufficient room for another 50 KU batch, the
  modern core pauses without consuming steam. Legacy can overfill, clamp and
  eventually stop/vent. The safe pause avoids unmodelled overpressure loss;
  revisiting pressure/venting requires its own inspected gameplay slice.
- Rendering is a static project-original placeholder. The legacy piston,
  temperature color and sound animation are not copied.
- T053 advances push/pull phase per offered packet rather than at the legacy
  render-timer cadence, and rejects overcharge instead of damaging the block.

## Validation invariants

- conversion and loss sum to the 100-unit theoretical value per batch;
- steam consumption equals exactly 200 mB per completed batch;
- partial steam remains in the tank;
- water cannot enter the steam-only rear capability;
- other sides cannot fill the tank;
- stop state prevents filling and conversion;
- save/reload preserves steam, stored KU and stop state without repeating a
  conversion.

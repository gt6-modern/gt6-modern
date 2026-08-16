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

T060 registers distilled water. T061 adds a separate 1,000 mB condensate tank,
drain-only access on the four sides around the front/rear axis, and bounded
automatic transfer to adjacent fluid handlers. Each conversion reports exact
condensate production, storage and overflow loss. A full output tank preserves
legacy's explicit trash path for the unaccepted remainder.

## Intentional staging differences

- T051 converted and stored KU without emission. T053 now emits the first
  signed KU family through a front-sided custom capability; this line remains
  historical staging context.
- When the 24000 KU buffer has insufficient room for another 50 KU batch, the
  modern core pauses without consuming steam. Legacy can overfill, clamp and
  eventually stop/vent. The safe pause avoids unmodelled overpressure loss;
  revisiting pressure/venting requires its own inspected gameplay slice.
- Legacy immediately offers a temporary distilled-water stack to adjacent side
  receivers and trashes the remainder. The modern engine keeps up to 1,000 mB
  across chunk unload/reload so destination execution shortfalls can roll back
  without loss; only capacity overflow remains explicit condensate loss.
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
- save/reload preserves steam, condensate, stored KU and stop state without
  repeating a conversion;
- rear input cannot drain, side output cannot fill, and the front has no fluid
  capability;
- failed multi-tank commits and destination shortfalls restore their source
  contents exactly.

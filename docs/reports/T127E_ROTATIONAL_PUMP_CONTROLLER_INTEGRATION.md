# T127E rotational-pump integration record

The integrated controller specializes exactly legacy IDs 16001–16004 from
`MachineFamily.FLUID_PUMP`. They use `RotationalPumpBlock` and the dedicated
`RotationalPumpBlockEntity`; the generic family BlockEntity owns none of those
four catalog rows.

## Preserved behavior

- The four tiers accept signed `kinetic_rotation` packets only on the rear face,
  at 32/128/512/2048 RU with the legacy `input/2..input*2` packet window. Work
  starts at 8192 RU and a final whole packet may cross the gate.
- The pump exports its buffered tank first, including while stopped, through
  only the four faces perpendicular to its facing axis. Those exposed fluid
  handlers are drain-only.
- A front standalone fluid block seeds an inclusive ±64 horizontal scan. The
  scan uses canonical source/flowing identity, vertical-first reset, four-way
  breadth expansion and LIFO removal. Every inspection and side-capability
  lookup checks `Level.hasChunkAt` first.
- Source blocks yield 1000 mB and cost 2048 RU. Flowing blocks yield no fluid,
  are still cleared, and cost 16 RU. A non-pumpable front costs 1 RU. The
  adapter rolls back every partial destination fill before attempting a world
  mutation, and never removes waterlogged host blocks.
- Tier, RU, pause/activity and the 1000 mB tank are saved under a strict
  machine identity. The runtime frontier and legacy `mNextCheck` are not saved;
  reload forces a fresh scan. All six facings are blockstate-owned and a facing
  change discards the old frontier.

## Intentional difference

Legacy oversized RU packets enter the shared overload/explosion path. That
subsystem is not ported yet, so the current capability safely rejects oversized
packets without consuming them. Normal in-window packet behavior is preserved.

## Verification

- Pure-core and NeoForge focused tests cover the four catalog tiers, signed and
  overflow-safe packet reception, exact energy costs, ±64 bounds in all four
  directions, LIFO/vertical reset, strict NBT, partial-fill rollback and
  waterlogged-host rejection.
- Registered GameTests cover rear-only RU, source and flowing-water removal,
  four perpendicular outputs before the stopped gate, empty-hand-only pause,
  six-way facing reset, save/reload with buffered fluid, unloaded-chunk guards,
  and a changing destination that must conserve the real world source.
- The integrated branch passed the complete `test build --rerun-tasks` gate and
  the recursive GameTest suite. Datagen also completed after rebuilding its
  development classpath; unrelated existing locale ordering/newline drift was
  not included in this task.

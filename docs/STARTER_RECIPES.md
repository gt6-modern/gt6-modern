# Starter processing recipes

Phase 3 selects the GT6 `Crusher` as the first processor. T103 extends the
starter set to four standard GT6-owned ore inputs and enables their
normal/deepslate world-generation families. Both host variants share the same
common material tag and therefore the same reviewed semantic machine route.

Phase 6 adds the first separate fluid-only Mixer definition. Its exact values,
serialization path and RU execution boundary are documented in
`docs/FLUID_RECIPES.md`.

| Modern recipe ID | Input | Guaranteed output | Duration | Power |
|---|---:|---:|---:|---:|
| `gt6modern:crusher/copper_ore` | 1 Copper Ore | 2 Crushed Copper Ore | 128 ticks | 16 KU/t |
| `gt6modern:crusher/gold_ore` | 1 Gold Ore | 2 Crushed Gold Ore | 384 ticks | 16 KU/t |
| `gt6modern:crusher/iron_ore` | 1 Iron Ore | 2 Iron Dust | 384 ticks | 16 KU/t |
| `gt6modern:crusher/tin_ore` | 1 Tin Ore | 2 Crushed Tin Ore | 128 ticks | 16 KU/t |

## Legacy provenance and calculation

All rows derive from the pinned GT6 reference commit documented in
`LEGACY_REFERENCE.md`:

- `gregapi/data/RM.java`: `RM.Crusher` is an item-only map with one minimum
  item input and no fluid inputs.
- `gregtech/loaders/c/Loader_Recipes_Handlers.java`: installs
  `RecipeMapHandlerCrushing` into `RM.Crusher`.
- `gregapi/recipes/handlers/RecipeMapHandlerCrushing.java`, lines 50–85:
  standard ore uses one input, output multiplier 2 (two guaranteed identical
  output entries), `mEUt = 16`, and duration
  `128 * primaryOutputStackSize * max(1, toolQuality + 1)`.
- `gregapi/oredict/OreDictMaterial.java`: default crushing target is the same
  material at `U`; ore and processing multipliers default to 1; tool quality
  defaults to 0.
- `gregapi/data/MT.java`: Iron and Gold set tool quality 2, Copper sets 0, and
  Tin keeps the default 0. Therefore Iron/Gold use 384 ticks and Copper/Tin use
  128 ticks.
- `gregtech/GT6_Main.java`, lines 145–150: Iron's crushed forms are explicitly
  disabled. The crushing handler therefore follows its next fallback and emits
  Iron Dust. Copper, Gold and Tin retain the normal Crushed Ore output.
- `gregtech/loaders/b/Loader_MultiTileEntities.java`, Crusher registrations:
  the selected basic machines consume kinetic energy (`TD.Energy.KU`).

The two identical 100%-chance legacy output slots are consolidated into one
stack of count 2. This changes representation, not observable yield. Host-rock
byproducts and raw-ore/fortune behavior remain outside this starter `ore` form,
as already recorded by D008.

T043 executes this complete set in the world-side Crusher BlockEntity. T053/D025
removes the temporary 16 KU/t production harness: the machine now starts and
advances only when its rear KU receiver can consume the recipe's exact 16 KU for
that tick. Raw-power overload and strict alternating-phase completion remain
documented follow-ups.

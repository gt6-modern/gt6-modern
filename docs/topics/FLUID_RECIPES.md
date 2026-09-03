# First fluid-processing recipe

T062 adds one actual GT6 recipe, not a generated family:

| Recipe ID | Map / selector | Inputs | Output | Duration | Energy |
|---|---|---|---|---:|---:|
| `gt6modern:mixer/molten_bronze` | Mixer / 2 | 3 mB molten Copper + 1 mB molten Tin | 4 mB molten Bronze | 4 ticks | 16 RU/t |

## Legacy provenance

- `gregtech/loaders/c/Loader_Recipes_Alloys.java`, `run`, selects
  `molten.copper`, `molten.tin` and `molten.bronze` at exact 3:1:4 amounts.
- Its two-input `mix` helper invokes
  `RM.Mixer.addRecipe1(T, 16, Math.max(output, input sum), ST.tag(2), ...)`.
  Therefore the recipe consumes 16 units/tick for 4 ticks and uses selector 2.
- `gregapi/recipes/Recipe.java`, the matching `addRecipe1` overload, confirms
  the first numeric argument is energy per tick and the second is duration.
- `gregtech/loaders/b/Loader_MultiTileEntities.java`, Mixer ID 20181, accepts
  `TD.Energy.RU`. RU is rotation and is not interchangeable with Crusher KU.

## Modern boundary

Pure core owns the immutable fluid-only recipe, family-qualified energy
requirement and order-independent deterministic index. Available volumes with
the same fluid identity are summed using checked arithmetic. Matching requires
the exact map, selector and energy family, sufficient volume and at least the
declared power.

NeoForge owns the strict JSON codec and transactional server data reload under:

```text
data/<namespace>/gt6modern/fluid_processing_recipes/*.json
```

One invalid file rejects the entire replacement and leaves the last valid
index published. Datagen emits the selected recipe; the original T062
dedicated-server gate reported exactly one loaded fluid-processing recipe.

T062 did not add a powered Mixer block. P12-E03/D129 now supplies the catalog
Mixer and the rest of `basic_processing` with the shared native-family runtime,
queries this fluid-only index alongside generalized recipes, and persists its
selector. The selector-2 Bronze path therefore remains RU rather than being
routed through KU. A complete player-facing selector GUI remains P12-E10.

D129 also resolves the runtime join for the later generated fluid-only batches.
All 124 currently loaded rows have at least one compatible catalog consumer;
the 11 D080 rows whose maps have no EU machine retain their legacy rate but bind
to the only catalog family for that map: HU for Smelter, Drying and
SteamCracking, and RU for Centrifuge.

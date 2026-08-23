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
index published. Datagen emits the selected recipe and the dedicated server
must report exactly one loaded fluid-processing recipe.

T062 does not add a powered Mixer block. RU transfer, axles and Mixer machine
lifecycle have not been implemented; routing this 16 RU/t requirement through
the existing KU capability would change GT6 physics. The recipe is ready for
that future inspected machine slice without lying about present playability.

# Fluid catalog

## T127C complete catalog

T127C supersedes the earlier runtime scope limit with 681 GT6-owned identities:
637 liquids, 42 gases and 2 plasmas. The generated catalog now owns exact
legacy state, material-unit amount, temperature (including recursively resolved
material references), density, viscosity, luminosity, tags, aliases and source
provenance. NeoForge maps those properties to the complete registered fluid,
type and bucket surface. All 152 fixed 250 mB `MultiItemBottles` identities have
conservation-tested full/empty item capabilities. See D072 and
`T127C_COMPLETE_FLUID_REPORT_2026-08-18.zh_CN.md` for the current audit.

The following section records the original Phase 6 vertical slice and remains
useful as provenance for its first recipe/machine consumers. Its four-fluid
scope limit and provisional adapter density/viscosity values are historical;
the generated T127C catalog is authoritative for current runtime properties.

## Phase 6 starter slice

Phase 6 adds only the four identities required by an inspected machine output
and one real GT6 alloy recipe. Water and steam remain the T050 identities.

| Modern ID | Legacy name | Phase | Nominal temperature | Semantic tags | Immediate use |
|---|---|---:|---:|---|---|
| `gt6modern:distilled_water` | `ic2distilledwater` | liquid | 300 K | water, distilled | Bronze Steam Engine condensate |
| `gt6modern:molten_copper` | `molten.copper` | liquid | 1357 K | molten, metal | Bronze alloy input |
| `gt6modern:molten_tin` | `molten.tin` | liquid | 505 K | molten, metal | Bronze alloy input |
| `gt6modern:molten_bronze` | `molten.bronze` | liquid | 1357 K | molten, metal | Bronze alloy output |

## Provenance

- `gregapi/data/FL.java`, `DistW`: legacy identity
  `ic2distilledwater` and liquid/water classification.
- `gregapi/data/MT.java`, `DistWater`: RGBA 110/110/255/255, liquid
  range 273–373 K and density 1.0.
- `gregtech/loaders/a/Loader_Fluids.java`, `Loader_Fluids.run`: registers
  `ic2distilledwater` as Distilled Water.
- `gregapi/data/MT.java`, `Cu`, `Sn` and `Bronze`: exact melting points,
  solid colors and Bronze's 3:1 material composition.
- `gregtech/loaders/c/Loader_Recipes_Alloys.java`: the selected Mixer recipe
  consumes `molten.copper` plus `molten.tin` and emits `molten.bronze`.

The modern snake-case IDs are persistent identities, not aliases resolved by
load order. Legacy names are retained as migration/provenance metadata in core.

## Platform properties and scope

The NeoForge adapter registers source and flowing forms plus one bucket for
each new fluid so transfer can be tested without a future pipe network. No
fluid block is registered in this phase, so these fluids are containers and
machine contents, not world-placeable liquids.

NeoForge requires density and viscosity tuning values even for non-placeable
fluids. Distilled water uses 1000/1000; molten metals use the conventional
adapter values 3000/6000. These values control only future platform movement
and are not claimed as exact GT6 material data. Core owns the inspected phase,
temperature, color and semantic tags.

Generated tags are deliberately narrow:

- `gt6modern:steam`, `gt6modern:distilled_water`, `gt6modern:molten_metal`;
- `c:molten_copper`, `c:molten_tin`, `c:molten_bronze`.

Distilled water is not added to a broad common water tag: recipes that require
ordinary water must not silently accept the purified product.

## Tank and transfer boundary

T061 stores steam and condensate in distinct pure-core tanks. Conversion drains
the exact steam batch and fills every recoverable condensate unit in one
rollback-capable transaction. The platform exposes one-way ports: rear steam
input, front reserved for KU, and distilled-water output on the other four
faces. Automatic output is capped at 24 mB per tick, the maximum condensate a
full 4,800 mB steam tank can produce in one conversion tick.

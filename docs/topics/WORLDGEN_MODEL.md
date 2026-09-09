# GT6 Modern World-Generation Model

## Phase 10 task boundaries

T100 defines only immutable, Minecraft-free ore-vein semantics in `core`.
T101 adds the pure placement plan and the NeoForge 1.21.1 adapter, but does not
register a configured feature, placed feature or biome modifier and therefore
does not change an existing or newly generated world. T102 owns fixed-seed
determinism/distribution/performance evidence, and T103 owns the first reviewed
content batch and activation data.

## Verified legacy large-vein semantics

The pinned `WorldgenOresLarge` definition contains:

- a default-enabled flag and per-world/dimension configuration override;
- a random selection weight;
- minimum and maximum height inputs;
- density and horizontal size controls;
- minimum distance from spawn;
- optional surface indicator rocks;
- four material roles: `top`, `bottom`, `between` and `spread`;
- membership in one or more dimension/environment lists.

The legacy generator chooses one enabled large vein by weight for candidate
origins on a three-chunk grid. A selected base Y is below the configured upper
height. Bottom and spread occupy offsets down to base Y - 1, while top and
spread reach base Y + 5. T100 therefore keeps a signed inclusive lower bound
for the base and an exclusive upper bound for all generated layers, and
requires at least six levels between the configured bounds. The model exposes
the actual minimum generated Y separately so T101 cannot lose the lower layer.

Legacy large-vein registrations do not carry a per-vein biome whitelist.
Biome names are used mainly to recognize special modded environments and to
reject void/space environments when a provider is otherwise unknown. The
modern scope supports exact dimension/biome IDs and tags without inventing a
biome preference for every vein.

## Pure-core types

- `OreVeinId`: stable namespaced definition identity.
- `OreVeinHeightRange`: signed minimum base Y, exclusive maximum layer Y and
  the derived one-block-lower generated bound.
- `OreVeinMaterials`: optional `top`, `bottom`, `between` and `spread` roles,
  with at least one role required.
- `WorldgenLocation`: dimension/biome IDs and tag snapshots supplied by an
  adapter.
- `WorldgenPlacementScope`: dimension and biome inclusion/exclusion rules.
- `OreVeinDefinition`: weight, density, size, distance, indicator and material
  semantics.
- `OreVeinCatalog`: duplicate rejection, stable ordering, scope filtering and
  standard half-open weighted selection from a caller-supplied roll.
- `OreVeinRegion`: stable grid-cell identity and candidate enumeration across
  positive and negative chunk coordinates.
- `OreVeinPlacementPlanner`: seed-, dimension-, catalog-, spacing- and
  region-derived selection, base height and footprint.
- `OreVeinPlacement`: current-chunk-clipped ordered bottom/top/between/spread
  attempts using position-stable density rolls.

No core type imports Minecraft or NeoForge APIs.

## T101 modern adapter

`gt6modern:large_ore_vein` is a registered Minecraft 1.21.1 `Feature`. Its
configuration names a code-validated ore-vein catalog and a 1-64 chunk grid
spacing. Three chunks is the legacy scheduling baseline, not a final balance
choice; T102 can change the value without replacing the generator.

For every candidate that can intersect the current chunk, the adapter:

1. verifies that the active catalog is biome-agnostic, then snapshots the
   current dimension identity from a biome position inside the available
   chunk; it never force-loads a candidate origin in a neighbouring chunk;
2. derives one region identity from world seed, dimension, catalog, spacing and
   region coordinates, independently of chunk generation order;
3. applies spawn-distance rejection once to the whole region using the modern
   shared spawn point;
4. replays the planned attempts only inside the currently generated chunk and
   build-height interval;
5. replaces a block only when it belongs to
   `minecraft:stone_ore_replaceables` or
   `minecraft:deepslate_ore_replaceables`.

The block resolver accepts only GT6 Modern-owned ore identities after the host
check. A stone host maps to `gt6modern:<material>_ore`; a deepslate host maps to
`gt6modern:deepslate_<material>_ore`. No material, including Copper, Iron or
Gold, falls back to a vanilla ore block. A missing owned variant returns no
placement. D099 later adds an exact vanilla-Netherrack branch only for the
three reviewed Nether small-ore carriers; D100 (W-I2) extends that exact
Netherrack host with the normal `netherrack_<m>_ore` carriers for the Nether
bedrock-ore catalog primaries (the legacy `BlocksGT.oreNetherrack` lane);
there is still no broad Netherrack,
Blackstone, Basalt or untagged mod-rock fallback. T103 registers all eight
normal/deepslate Copper/Iron/Gold/Tin blocks. Biome-scoped
catalogs fail explicitly until a future design can sample stable candidate
biomes without querying unavailable world-generation neighbours.

## T103 starter catalog

`gt6modern:starter_overworld` uses the legacy three-chunk grid, a 16-block
spawn exclusion and four direct-metal surrogate definitions:

| Vein | Base-Y range / maximum layer exclusive | Weight | Density | Size | Current four roles |
|---|---:|---:|---:|---:|---|
| Copper 
| `[-48, -16)` | 80 | 4 | 24 | Copper |
| Gold 
| `[-40, -8)` | 5 | 3 | 16 | Gold |
| Iron 
| `[-32, 16)` | 120 | 4 | 24 | Iron |
| Tin 
| `[-8, 64)` | 170 | 5 | 24 | Tin |

The weights, density and size come from the reviewed legacy Copper, Gold, Iron
and Cassiterite registrations. Heights are individual signed-Y remaps. Direct
metals temporarily replace compound roles not yet migrated; this is explicit
surrogate content, not a claim that Pyrite, Chalcopyrite, Limonite, Stannite or
Cassiterite have already been ported. Indicator rocks remain disabled.

## Modern rewrite decisions

T103 implements the following reviewed gates for the first real starter vein:

1. **GT6-owned replacement.** D055 supersedes D049-D052. Copper, iron and gold
   material roles use GT6 Modern normal/deepslate block families. T102 records
   an unmodified vanilla baseline, then measures the replacement configuration;
   coexistence is no longer the target. T103 enables GT6 veins only in the same
   data change that removes the eight vanilla Overworld copper/iron/gold placed
   features, preventing both double generation and a resource gap.
2. **Signed world height.** Minecraft 1.21.1 Overworld terrain reaches negative
   Y, while legacy `WorldgenOresLarge` clamps `MinHeight` to zero. Modern
   definitions may use negative Y. D055 retains the earlier shallow/deep/cross-layer
   remapping per vein rather than one mechanical global shift.
3. **Stable dimensions.** Numeric 1.7.10 dimension IDs and provider-name probes
   are not persisted. T101 adapts modern dimension keys/dimension-type tags and
   biome keys/tags; optional mod-dimension content remains isolated from the
   adapter.
4. **Host rocks and block identity.** Stone, deepslate, netherrack and optional
   modded host rocks require explicit replaceable targets and corresponding
   GT6 ore/drop semantics. The first batch is Overworld-only and replaces only
   the vanilla stone and deepslate ore-replaceable tags; untagged mod rocks are
   not touched. Every enabled material needs both owned host variants.
5. **Existing chunks.** World generation is for new chunks by default. No
   retro-generation or rewriting of an existing test/player world is allowed
   without a separate migration design and owner approval.
6. **Atomic vanilla feature removal.** T101 activates no worldgen. T103 removes
   `ore_iron_upper`, `ore_iron_middle`, `ore_iron_small`, `ore_gold_extra`,
   `ore_gold`, `ore_gold_lower`, `ore_copper` and `ore_copper_large` from the
   Overworld underground-ores step while enabling GT6 veins. Vanilla blocks
   remain registered, and Nether Gold features remain untouched. Minecraft's
   independent noise-router Copper/Iron veins are not placed features; D057
   restores only their four native ore/raw states to Granite or Tuff during
   `raw_generation`, before structures and modded placed features run.
7. **Drops and processing.** Natural progression starts from GT6-owned ore
   blocks and GT6 processing. Vanilla ore/raw items still exist for old worlds,
   commands and other mods, but any machine compatibility inputs for them are
   a later explicit decision. Nether Gold remains isolated from Overworld Gold.
8. **External inspection.** D053 adds Amulet as a read-only view over a
   disposable world copy. Independent fixed-seed reports remain authoritative;
   an editor screenshot never substitutes for deterministic counts or save
   invariants.

Existing `gt6modern:copper_ore`, `gt6modern:iron_ore` and
`gt6modern:tin_ore` registrations become the stone-host members of the active
GT6 family under D055. They are no longer deprecated compatibility-only IDs.
T103 registers `gt6modern:gold_ore` and all four
`gt6modern:deepslate_<material>_ore` members before replacement worldgen is
enabled. Missing members still deliberately fail closed.

## Accepted activation and deferred behavior

T103 now supplies the catalog, configured/placed features, vanilla removal,
noise-vein cleanup, all eight block resources and four Crusher routes. Two
fixed-seed replacement runs produced one exact digest, 70,691 GT6 ore blocks,
25 vein identities and zero tracked vanilla ore/raw blocks. The audit generates
the complete bounded chunk set before scanning final state and fixes Minecraft
background generation to one thread only inside the reproducibility lane.

Compound-mineral roles, indicator rocks, final drop/Fortune semantics, final
GT6 ore textures and real-play abundance tuning remain deferred. The current
169-chunk sample contains no Gold block because legacy weight 5 is rare; pure
catalog tests prove Gold is selected elsewhere in the same deterministic map.
Amulet UI inspection was deferred by the owner. Generated standard resources
prove the eight identities are package-visible, but no editor-open/save claim
is made.

## T127G W-A1 coal-family/bauxite slice

D088 extends the starter catalog to seven definitions with three real-role
veins (legacy `Loader_Worldgen.java` L886/L887/L890):

| Vein | Base-Y range / maximum layer exclusive | Weight | Density | Size | Four roles |
|---|---:|---:|---:|---:|---|
| Bauxite 
| `[0, 64)` | 80 | 4 | 24 | Bauxite x3 + Ilmenite spread |
| Coal 
| `[0, 48)` | 80 | 6 | 32 | Coal x3 + Lignite spread |
| Lignite 
| `[0, 96)` | 160 | 8 | 32 | Lignite x3 + Coal spread |

All three stay at or above the deepslate boundary (the shallowest legacy
family keeps the shallowest modern bands, above T103's cassiterite `[-8,64)`);
bottom/spread passes still reach base Y − 1, which resolves to the registered
deepslate variants. Bauxite/Ilmenite carry `ORE_FORMS`, so the vein's real
role materials place eight host-aware ore blocks (14 → 18 total). The two
vanilla Overworld coal placed features are removed atomically with activation
(the D055/D057 replacement policy), and the audit policy adds a hard zero
gate on vanilla coal blocks plus tracking of the new GT6 ore blocks. The
remaining 24 material-missing Overworld large veins stay arbitrated to the
W-A2/W-A3 material batches.

## T127G task 4 W-A2/W-A3 balance

D089 migrates the remaining 24 Overworld-class registrations
(`Loader_Worldgen.java` L888–L916), completing the Overworld large-vein set at
31 definitions. Weight/density/size are verbatim; the four roles are the real
legacy materials backed by the new core `LargeVeinMaterials` catalog (71 T120
identities incl. MT.Th), seven ORE_FORMS-granted bulk metals and Rutile — 88
ORE_FORMS families place 176 host-aware ore blocks.

Heights follow one rule anchored on the seven T103/W-A1 precedents: base
g(minY) with g(5)=−60, g(10)=−48, g(20)=−40, g(30)=−24, g(40)=−8, g(50)=0,
g(70)=24; width ceil(1.6·(maxY−minY)); top capped at 96:

| Vein (legacy band) | Modern range | Vein (legacy band) | Modern range |
|---|---|---|---|
| apatite [40,60] 
| `[-8, 24)` | diamond [5,20] 
| `[-60, -36)` |
| lapis [20,50] 
| `[-40, 8)` | beryllium [5,30] 
| `[-60, -20)` |
| iodinesalt [50,60] 
| `[0, 16)` | beryllium2 [5,30] 
| `[-60, -20)` |
| rocksalt [50,60] 
| `[0, 16)` | galena [30,60] 
| `[-24, 24)` |
| asbestos [10,40] 
| `[-48, 0)` | quartz [40,80] 
| `[-8, 56)` |
| sapphire [10,40] 
| `[-48, 0)` | peridot [10,40] 
| `[-48, 0)` |
| sapphire2 [10,40] 
| `[-48, 0)` | platinum [40,50] 
| `[-8, 8)` |
| garnet [10,40] 
| `[-48, 0)` | molybdenum [20,50] 
| `[-40, 8)` |
| pitchblende [10,40] 
| `[-48, 0)` | tungstate [20,50] 
| `[-40, 8)` |
| monazite [20,40] 
| `[-40, -8)` | manganese [20,30] 
| `[-40, -24)` |
| titanium [10,40] 
| `[-48, 0)` | nickel [10,40] 
| `[-48, 0)` |
| redstone [10,40] 
| `[-48, 0)` | tetrahedrite [70,120] 
| `[24, 96)` |

The nine legacy `[10,40]` veins share one band exactly as legacy co-located
them (iron keeps its T103 `[-32,16)` outlier — overlapping bands are the
authentic legacy semantics under weight competition). The vanilla Overworld
diamond (4 features), lapis (2) and redstone (2) placed features are removed
atomically with activation; vanilla emerald stays because the legacy beryllium
vein is not the emerald ore species. `WorldgenAuditPolicy.GT6_REPLACEMENT_ORES`
is now derived from the core material registry, and every registered ore family
has stone and deepslate block names in both generated locales (the Task 3
Minor-3 gap).

## T127G task 5 W-C bedrock-ore slice

D091 migrates the bedrock ores — a different legacy generator family from the
large veins: `WorldgenOresBedrock` rolls **every matching chunk independently**
(`random.nextInt(probability) == 0`, WorldgenOresBedrock.java L141-142) instead
of competing on a regional weight grid. The deposit itself is a fixed shape:
an unminable bedrock-ore footprint in the floor layer (6×6 center, 1/6 large +
2/6 small rolls plus one guaranteed center block), a muffin-shaped extractable
ore blob directly above it (tD1/tD2 band bounds, 1/6 ore + 2/6 small rolls),
and 5-7 upward small-ore worm trails toward the water level.

Core model (all Minecraft-free): `BedrockOreDefinition` (probability, primary
material, indicator rocks, semantic indicator-flower pair, placement scope),
`BedrockOreCatalog` (registration order preserved — it is the roll order —
plus the per-chunk roll loop), and `BedrockOrePlacementPlanner` (roll-for-roll
footprint planning with `BlockKind` marking every legacy block kind).
`gt6modern:overworld_bedrock_ores` carries the 33 unconditional GEN_FLOOR
registrations of `Loader_Worldgen.java` L725–L757 with probability, primary
and flower pair verbatim (12 new primaries in core `BedrockOreMaterials`;
the other 21 already existed). The duplicate legacy name at L743
(`ore.bedrock.stibnite` with an Arsenopyrite primary) keeps its legacy primary
under the distinct modern id `bedrock/arsenopyrite`.

Modern adapter: `gt6modern:bedrock_ore` is a registered Feature configured
only with the catalog id. Per chunk it checks the legacy "requires existing
bedrock" gate at the chunk center of the floor layer (1.21.1 deepslate-bedrock
boundary: the deposit anchors at `minBuildHeight` where vanilla 1.21.1 places
its bedrock floor — the legacy fixed Y=0 is NOT mechanically copied), rolls
the catalog with a chunk-coordinate-derived seed, then places only the `ORE`
muffin positions through the existing host-aware `OreBlockResolver`
(deepslate-hosted at those depths). No vanilla feature is removed: nothing in
vanilla 1.21.1 occupies the bedrock-floor niche.

T127G-MC-BEDROCK-FLOWERS closes the clean-install flower half of D091(b). The 17 used
`FlowersA`/`FlowersB` metadata pairs are stable generated-only block identities
with exact legacy CC0 textures and bilingual names; the six pure-Nether NONE
sentinels resolve to no block. After a deposit wins and its muffin plan runs,
the same RNG continues through the legacy 4/8/16 attempt rings and surface
scan. Plains flowers accept only Grass Block/Mycelium and desert flowers only
Sand/Red Sand. Target space keeps the full relevant `WD.easyRep` translation:
ordinary replaceable blocks plus `#minecraft:leaves`. The legacy 1/4
indicator-rock result remains reserved (and
empty) so flowers retain their 3/4 arbitration while rock placement is still
deferred. There are no BlockItems, loot tables, recipes or general growth
mechanics. Modern placement clips samples to the generating chunk to avoid
cross-chunk worldgen access; legacy outer-ring samples could cross that edge.
The legacy center-biome `BIOMES_WASTELANDS` suppression names optional 1.7.10
mod biomes with no reviewed modern successor tag; it is recorded separately as
`compat-bedrock-flower-wastelands` / `PHASE_13_COMPAT` rather than being claimed
by this clean-install slice.

Remaining deferrals (recorded in D091 and follow-ups): the unminable
bedrock-ore floor blocks (machine-domain block + extractor interaction) and
indicator rocks. The small-ore handoff has been active since D092 and the
indicator-flower handoff is active through T127G-MC-BEDROCK-FLOWERS. The
HEX-conditional `ore.bedrock.hexorium` (L772) and the seven
non-vanilla-dimension pure entries stay deferred. The L775 custom-slot config
model is `MODEL_READY`, but its NeoForge runtime adapter remains deferred. D100
(W-I2) migrates the six pure-Nether registrations
(L758–L763, ancientdebris excluded as D098 parity-by-absence) and the
GEN_FLOOR Nether membership into the `gt6modern:nether_bedrock_ores`
catalog with the explicit Nether water level 31 as the trail bound; the
dimension-specific host selection at legacy L195-L196 makes its normal and
small muffin/trail carriers exact-Netherrack rather than deepslate. The
non-vanilla GEN_FLOOR lists (Moon/Twilight/...) stay deferred.

# GT6 Modern World-Generation Model

## Phase 10 task boundaries

T100 defines only immutable, Minecraft-free ore-vein semantics in `core`.
T101 adds the pure placement plan and the NeoForge 1.21.1 adapter, but does not
register a configured feature, placed feature or biome modifier and therefore
does not change an existing or newly generated world. T102 owns fixed-seed
determinism/distribution/performance evidence, and T103 owns the first reviewed
content batch and activation data.

## Verified legacy large-vein semantics

The pinned `WorldgenOresLarge` definition contains:

- a default-enabled flag and per-world/dimension configuration override;
- a random selection weight;
- minimum and maximum height inputs;
- density and horizontal size controls;
- minimum distance from spawn;
- optional surface indicator rocks;
- four material roles: `top`, `bottom`, `between` and `spread`;
- membership in one or more dimension/environment lists.

The legacy generator chooses one enabled large vein by weight for candidate
origins on a three-chunk grid. A selected base Y is below the configured upper
height. Bottom and spread occupy offsets down to base Y - 1, while top and
spread reach base Y + 5. T100 therefore keeps a signed inclusive lower bound
for the base and an exclusive upper bound for all generated layers, and
requires at least six levels between the configured bounds. The model exposes
the actual minimum generated Y separately so T101 cannot lose the lower layer.

Legacy large-vein registrations do not carry a per-vein biome whitelist.
Biome names are used mainly to recognize special modded environments and to
reject void/space environments when a provider is otherwise unknown. The
modern scope supports exact dimension/biome IDs and tags without inventing a
biome preference for every vein.

## Pure-core types

- `OreVeinId`: stable namespaced definition identity.
- `OreVeinHeightRange`: signed minimum base Y, exclusive maximum layer Y and
  the derived one-block-lower generated bound.
- `OreVeinMaterials`: optional `top`, `bottom`, `between` and `spread` roles,
  with at least one role required.
- `WorldgenLocation`: dimension/biome IDs and tag snapshots supplied by an
  adapter.
- `WorldgenPlacementScope`: dimension and biome inclusion/exclusion rules.
- `OreVeinDefinition`: weight, density, size, distance, indicator and material
  semantics.
- `OreVeinCatalog`: duplicate rejection, stable ordering, scope filtering and
  standard half-open weighted selection from a caller-supplied roll.
- `OreVeinRegion`: stable grid-cell identity and candidate enumeration across
  positive and negative chunk coordinates.
- `OreVeinPlacementPlanner`: seed-, dimension-, catalog-, spacing- and
  region-derived selection, base height and footprint.
- `OreVeinPlacement`: current-chunk-clipped ordered bottom/top/between/spread
  attempts using position-stable density rolls.

No core type imports Minecraft or NeoForge APIs.

## T101 modern adapter

`gt6modern:large_ore_vein` is a registered Minecraft 1.21.1 `Feature`. Its
configuration names a code-validated ore-vein catalog and a 1-64 chunk grid
spacing. Three chunks is the legacy scheduling baseline, not a final balance
choice; T102 can change the value without replacing the generator.

For every candidate that can intersect the current chunk, the adapter:

1. verifies that the active catalog is biome-agnostic, then snapshots the
   current dimension identity from a biome position inside the available
   chunk; it never force-loads a candidate origin in a neighbouring chunk;
2. derives one region identity from world seed, dimension, catalog, spacing and
   region coordinates, independently of chunk generation order;
3. applies spawn-distance rejection once to the whole region using the modern
   shared spawn point;
4. replays the planned attempts only inside the currently generated chunk and
   build-height interval;
5. replaces a block only when it belongs to
   `minecraft:stone_ore_replaceables` or
   `minecraft:deepslate_ore_replaceables`.

The block resolver accepts only GT6 Modern-owned ore identities after the host
check. A stone host maps to `gt6modern:<material>_ore`; a deepslate host maps to
`gt6modern:deepslate_<material>_ore`. No material, including Copper, Iron or
Gold, falls back to a vanilla ore block. A missing owned variant returns no
placement. D099 later adds an exact vanilla-Netherrack branch only for the
three reviewed Nether small-ore carriers; D100 (W-I2) extends that exact
Netherrack host with the normal `netherrack_<m>_ore` carriers for the Nether
bedrock-ore catalog primaries (the legacy `BlocksGT.oreNetherrack` lane);
there is still no broad Netherrack,
Blackstone, Basalt or untagged mod-rock fallback. T103 registers all eight
normal/deepslate Copper/Iron/Gold/Tin blocks. Biome-scoped
catalogs fail explicitly until a future design can sample stable candidate
biomes without querying unavailable world-generation neighbours.

## T103 starter catalog

`gt6modern:starter_overworld` uses the legacy three-chunk grid, a 16-block
spawn exclusion and four direct-metal surrogate definitions:

| Vein | Base-Y range / maximum layer exclusive | Weight | Density | Size | Current four roles |
|---|---:|---:|---:|---:|---|
| Copper 
| `[-48, -16)` | 80 | 4 | 24 | Copper |
| Gold 
| `[-40, -8)` | 5 | 3 | 16 | Gold |
| Iron 
| `[-32, 16)` | 120 | 4 | 24 | Iron |
| Tin 
| `[-8, 64)` | 170 | 5 | 24 | Tin |

The weights, density and size come from the reviewed legacy Copper, Gold, Iron
and Cassiterite registrations. Heights are individual signed-Y remaps. Direct
metals temporarily replace compound roles not yet migrated; this is explicit
surrogate content, not a claim that Pyrite, Chalcopyrite, Limonite, Stannite or
Cassiterite have already been ported. Indicator rocks remain disabled.

## Modern rewrite decisions

T103 implements the following reviewed gates for the first real starter vein:

1. **GT6-owned replacement.** D055 supersedes D049-D052. Copper, iron and gold
   material roles use GT6 Modern normal/deepslate block families. T102 records
   an unmodified vanilla baseline, then measures the replacement configuration;
   coexistence is no longer the target. T103 enables GT6 veins only in the same
   data change that removes the eight vanilla Overworld copper/iron/gold placed
   features, preventing both double generation and a resource gap.
2. **Signed world height.** Minecraft 1.21.1 Overworld terrain reaches negative
   Y, while legacy `WorldgenOresLarge` clamps `MinHeight` to zero. Modern
   definitions may use negative Y. D055 retains the earlier shallow/deep/cross-layer
   remapping per vein rather than one mechanical global shift.
3. **Stable dimensions.** Numeric 1.7.10 dimension IDs and provider-name probes
   are not persisted. T101 adapts modern dimension keys/dimension-type tags and
   biome keys/tags; optional mod-dimension content remains isolated from the
   adapter.
4. **Host rocks and block identity.** Stone, deepslate, netherrack and optional
   modded host rocks require explicit replaceable targets and corresponding
   GT6 ore/drop semantics. The first batch is Overworld-only and replaces only
   the vanilla stone and deepslate ore-replaceable tags; untagged mod rocks are
   not touched. Every enabled material needs both owned host variants.
5. **Existing chunks.** World generation is for new chunks by default. No
   retro-generation or rewriting of an existing test/player world is allowed
   without a separate migration design and owner approval.
6. **Atomic vanilla feature removal.** T101 activates no worldgen. T103 removes
   `ore_iron_upper`, `ore_iron_middle`, `ore_iron_small`, `ore_gold_extra`,
   `ore_gold`, `ore_gold_lower`, `ore_copper` and `ore_copper_large` from the
   Overworld underground-ores step while enabling GT6 veins. Vanilla blocks
   remain registered, and Nether Gold features remain untouched. Minecraft's
   independent noise-router Copper/Iron veins are not placed features; D057
   restores only their four native ore/raw states to Granite or Tuff during
   `raw_generation`, before structures and modded placed features run.
7. **Drops and processing.** Natural progression starts from GT6-owned ore
   blocks and GT6 processing. Vanilla ore/raw items still exist for old worlds,
   commands and other mods, but any machine compatibility inputs for them are
   a later explicit decision. Nether Gold remains isolated from Overworld Gold.
8. **External inspection.** D053 adds Amulet as a read-only view over a
   disposable world copy. Independent fixed-seed reports remain authoritative;
   an editor screenshot never substitutes for deterministic counts or save
   invariants.

Existing `gt6modern:copper_ore`, `gt6modern:iron_ore` and
`gt6modern:tin_ore` registrations become the stone-host members of the active
GT6 family under D055. They are no longer deprecated compatibility-only IDs.
T103 registers `gt6modern:gold_ore` and all four
`gt6modern:deepslate_<material>_ore` members before replacement worldgen is
enabled. Missing members still deliberately fail closed.

## Accepted activation and deferred behavior

T103 now supplies the catalog, configured/placed features, vanilla removal,
noise-vein cleanup, all eight block resources and four Crusher routes. Two
fixed-seed replacement runs produced one exact digest, 70,691 GT6 ore blocks,
25 vein identities and zero tracked vanilla ore/raw blocks. The audit generates
the complete bounded chunk set before scanning final state and fixes Minecraft
background generation to one thread only inside the reproducibility lane.

Compound-mineral roles, indicator rocks, final drop/Fortune semantics, final
GT6 ore textures and real-play abundance tuning remain deferred. The current
169-chunk sample contains no Gold block because legacy weight 5 is rare; pure
catalog tests prove Gold is selected elsewhere in the same deterministic map.
Amulet UI inspection was deferred by the owner. Generated standard resources
prove the eight identities are package-visible, but no editor-open/save claim
is made.

## T127G W-A1 coal-family/bauxite slice

D088 extends the starter catalog to seven definitions with three real-role
veins (legacy `Loader_Worldgen.java` L886/L887/L890):

| Vein | Base-Y range / maximum layer exclusive | Weight | Density | Size | Four roles |
|---|---:|---:|---:|---:|---|
| Bauxite 
| `[0, 64)` | 80 | 4 | 24 | Bauxite x3 + Ilmenite spread |
| Coal 
| `[0, 48)` | 80 | 6 | 32 | Coal x3 + Lignite spread |
| Lignite 
| `[0, 96)` | 160 | 8 | 32 | Lignite x3 + Coal spread |

All three stay at or above the deepslate boundary (the shallowest legacy
family keeps the shallowest modern bands, above T103's cassiterite `[-8,64)`);
bottom/spread passes still reach base Y − 1, which resolves to the registered
deepslate variants. Bauxite/Ilmenite carry `ORE_FORMS`, so the vein's real
role materials place eight host-aware ore blocks (14 → 18 total). The two
vanilla Overworld coal placed features are removed atomically with activation
(the D055/D057 replacement policy), and the audit policy adds a hard zero
gate on vanilla coal blocks plus tracking of the new GT6 ore blocks. The
remaining 24 material-missing Overworld large veins stay arbitrated to the
W-A2/W-A3 material batches.

## T127G task 4 W-A2/W-A3 balance

D089 migrates the remaining 24 Overworld-class registrations
(`Loader_Worldgen.java` L888–L916), completing the Overworld large-vein set at
31 definitions. Weight/density/size are verbatim; the four roles are the real
legacy materials backed by the new core `LargeVeinMaterials` catalog (71 T120
identities incl. MT.Th), seven ORE_FORMS-granted bulk metals and Rutile — 88
ORE_FORMS families place 176 host-aware ore blocks.

Heights follow one rule anchored on the seven T103/W-A1 precedents: base
g(minY) with g(5)=−60, g(10)=−48, g(20)=−40, g(30)=−24, g(40)=−8, g(50)=0,
g(70)=24; width ceil(1.6·(maxY−minY)); top capped at 96:

| Vein (legacy band) | Modern range | Vein (legacy band) | Modern range |
|---|---|---|---|
| apatite [40,60] 
| `[-8, 24)` | diamond [5,20] 
| `[-60, -36)` |
| lapis [20,50] 
| `[-40, 8)` | beryllium [5,30] 
| `[-60, -20)` |
| iodinesalt [50,60] 
| `[0, 16)` | beryllium2 [5,30] 
| `[-60, -20)` |
| rocksalt [50,60] 
| `[0, 16)` | galena [30,60] 
| `[-24, 24)` |
| asbestos [10,40] 
| `[-48, 0)` | quartz [40,80] 
| `[-8, 56)` |
| sapphire [10,40] 
| `[-48, 0)` | peridot [10,40] 
| `[-48, 0)` |
| sapphire2 [10,40] 
| `[-48, 0)` | platinum [40,50] 
| `[-8, 8)` |
| garnet [10,40] 
| `[-48, 0)` | molybdenum [20,50] 
| `[-40, 8)` |
| pitchblende [10,40] 
| `[-48, 0)` | tungstate [20,50] 
| `[-40, 8)` |
| monazite [20,40] 
| `[-40, -8)` | manganese [20,30] 
| `[-40, -24)` |
| titanium [10,40] 
| `[-48, 0)` | nickel [10,40] 
| `[-48, 0)` |
| redstone [10,40] 
| `[-48, 0)` | tetrahedrite [70,120] 
| `[24, 96)` |

The nine legacy `[10,40]` veins share one band exactly as legacy co-located
them (iron keeps its T103 `[-32,16)` outlier — overlapping bands are the
authentic legacy semantics under weight competition). The vanilla Overworld
diamond (4 features), lapis (2) and redstone (2) placed features are removed
atomically with activation; vanilla emerald stays because the legacy beryllium
vein is not the emerald ore species. `WorldgenAuditPolicy.GT6_REPLACEMENT_ORES`
is now derived from the core material registry, and every registered ore family
has stone and deepslate block names in both generated locales (the Task 3
Minor-3 gap).

## T127G W-F2a vanilla clay pit

D091 ports only `Loader_Worldgen`'s `pit.clay.vanilla` registration. Pure core
owns three pieces that do not require Minecraft types:

- `ClayPitShape` is the exact legacy `SHAPE[i][j]` orientation: the first index
  advances world X, the second advances world Z, and the mask contains 2,032
  columns in its 48×48 bounding square;
- `ClayPitCandidate` anchors the mask at scheduling chunk minimum minus 16,
  samples biome eligibility at local block `+7,+7`, and performs stable
  seed/chunk selection at the configured chance/divider;
- `ClayPitColumnScanner` preserves the pre-start skip and post-start stop/place
  table for target clay, dirt, sand, rock/gravel, non-solid and other solids.

A 48-block footprint anchored at `chunk*16-16` can intersect only scheduling
chunks `current-1`, `current`, and `current+1` on each axis. The modern feature
therefore replays exactly nine candidates for every invocation and intersects
each mask with the current 16×16 chunk before any block read or write. No
candidate mutates its other eight touched chunks; those parts are replayed when
the respective chunks generate, making output independent of chunk order.

Candidate-centre biome eligibility cannot use `WorldGenLevel.getBiome` because
the selected scheduling chunk may be adjacent and not yet generated. The
NeoForge adapter instead calls the active `ChunkGenerator`'s `BiomeSource`
with quart coordinates and the server `RandomState` climate sampler. This is a
coordinate-only query and preserves the legacy `[7][7]` sampling position. The
bundled `gt6modern:clay_pit_eligible` biome tag contains vanilla Plains,
Sunflower Plains, Meadow and `#minecraft:is_savanna`; data packs may extend it
for modern mod biomes without a code change. This is a modern translation of
the vanilla-relevant legacy families, not a claim of automatic name-by-name
compatibility with every optional biome in the old string sets. The biome
modifier independently limits activation to `#minecraft:is_overworld`.

The configured feature uses chance 1/divider 320, at most seven counted or
placed target layers, and the legacy scan interval from the highest water block
Y +16 through Y −8 inclusive. Minecraft's modern `getSeaLevel()` is the liquid
fill boundary, so the adapter subtracts one first; the standard Overworld
therefore preserves the legacy Y=78..54 interval. The pre-loop cover probe
remains the legacy fixed Y=71
(clamped only when a custom dimension excludes that height). Dirt, Coarse Dirt
or Podzol under logs, leaves, pumpkins or melons is protected before a column
starts. Clay, the dirt family or sand can start the pit; after it starts,
Overworld base stone and gravel can deepen it, while gaps and unsupported solid
blocks stop it. The feature reports success when any replayed candidate passes
the selection and biome gates, matching legacy `generate` even when no terrain
block is replaced.

The old `checkForMajorWorldgen` conflict probe is deliberately absent: there is
no isolated, deterministic 1.21.1 equivalent that can be queried without
coupling this feature to neighbouring or future structure state. D091 records
this as an intentional difference. The optional PFAA-loaded 1/512 divider and
legacy shared-`Random` seed stream are also outside this vanilla-only slice.
## T127G task 6 W-B small-ore slice

D092 migrates the small ores — a third scheduling family: **no probability
gate, no weight competition, no grid**. Every matching chunk generates
`max(1, amount/2 + rnd(1+amount)/2)` single small-ore blocks per definition
(WorldgenOresSmall.java L59-63) at uniform random x/z and band y, consuming
one shared per-chunk roll stream in catalog registration order (x → y → z
draw order per block). Small ores are the early-game acquisition path: coal
(amount 36) dominates early fuel, copper/tin/cassiterite (16) the early
metals, down to amount-1 singles (scheelite/amber/pollucite/zeolite).

Core model: SmallOreDefinition (modern Y band, verbatim amount, primary,
scope), SmallOreCatalog (order-preserving per-chunk planning),
OverworldSmallOres (37 fixed unconditional entries from Loader_Worldgen.java
L800–L835 + L848, L875 Nikolite and 53 registered GEN_GEMS expansions: 91
definitions total). Heights follow one uniform rule
`y' = y − 64` (relative depth preserved across the 1.7.10 0..255 → 1.21.1
signed bands) with the bottom clamped at −60; e.g. copper [60,120) →
[−4,56), diamond [5,10) → [−59,−54), craponite [5,250) → [−59,186).

Block family: the reviewed Overworld primaries derive host-aware
`small_<m>_ore` / `deepslate_small_<m>_ore` blocks at legacy hardness 1.0
(Loader_Ores.java L69) with `c:small_ores/<m>` item tags; drops stay the D008 self-drop
placeholder (the legacy crushed/gem-quality selector of Drops_SmallOre.java
is deferred with the loot batch). 7 new T120-locked primaries (amber,
craponite, eudialyte, malachite, pollucite, pyrite, sulfur) and ORE_FORMS
extraTags for bulk zinc/bismuth close the material gaps; the exact
registry-diff method (task 5's report overcounted by matching component
references) is the lesson recorded in D092.

Adapter: `gt6modern:small_ore` rolls per chunk with the same (seed,
dimension, catalog, chunk) mixing family as the bedrock ores and resolves
host-aware through OreBlockResolver.resolveSmall. The Overworld catalog still
uses stone/deepslate as its dimension-native rock hosts; D099 adds exact
vanilla Netherrack for the reviewed Nether slice and D122 adds exact End Stone
for the End slice. Broad host tags and other mod rocks remain absent and
produce no fallback carrier; the exact Gravel/Sand closure is recorded below. D091
handoff: the bedrock-ore deposits' SMALL_ORE positions (muffin scatter +
trails) are the same legacy family and now place through it — part of the
D091(b) deferral closes; the unminable floor blocks and indicator
flowers/rocks remain deferred, as do the 23 condition-gated entries and the
End/Aether-only entries. All 61 materials in the legacy RANDOM_SMALL_GEM_ORE
flag census now migrate in legacy-id order. Blue/Green/Yellow Jasper ids
8427-8429 follow Rainforest Jasper 8426 and precede Tiger Eye 8430.
T127G-MAT-RANDOM-GEM-AVENTURINE-A adds Brown 8446,
Yellow 8447, then Green 8448 at `[-59,186)`, amount 1. Aventurine-B follows
with Black 8449, Blue 8450 and Red 8451 at the same band and amount; both
batches follow numeric legacy id rather than display name or colour.

## T127G-W-I1 Nether small-ore host lane (D099)

The focused W-I1 slice contains exactly the three unconditional pure-Nether
registrations at `Loader_Worldgen.java` L849-L851, in that order:

- Niter: legacy Y `[10,120)`, amount 32;
- Efrine: legacy Y `[90,120)`, amount 8;
- Cinnabar: legacy Y `[5,250)`, amount 16.

`NetherSmallOres` reuses the D092 `SmallOreCatalog` count formula and x→y→z
draw order, scopes the catalog only to `minecraft:the_nether`, and preserves
those Y values without remapping. The legacy and modern reviewed Nether bands
both use `0..127` as the reviewed terrain body inside the larger modern build
envelope. Values above 127 remain legal, unremapped planner attempts through
Y=249; ordinary above-terrain positions contain air or another non-Netherrack
host, so exact-Netherrack host resolution rejects them at placement. They are
not clipped at Y=127 by the modern build height.

The resolver's new `NETHERRACK` host is deliberately an exact
`minecraft:netherrack` check. It maps only the three reviewed paths:
`netherrack_small_niter_ore`, `netherrack_small_efrine_ore`, and
`netherrack_small_cinnabar_ore`. Blackstone, Basalt and modded Nether blocks
do not qualify. Efrine joins the material registry with its legacy id/color,
MeteoricSteel-relative heat and ORE_FORMS/DUST_FORMS/MAGNETIC_PASSIVE tags;
its no-composition `metalore` constructor maps to the modern SIMPLE kind. It
therefore has normal stone/deepslate ORE_FORMS blocks but no Overworld small
carrier.

Activation is additive: the configured and placed feature
`gt6modern:nether_small_ores` is attached to `#minecraft:is_nether` at
`underground_ores`. No modifier removes vanilla Nether Gold, Quartz or Ancient
Debris. T128 resolution batch 010 closes only these three audit keys. The 17
shared-Nether membership proposals described in the 2026-08-24 W-I recce,
along with the remaining Nether large-vein/floor/decor work, stay deferred.

T127G-MC-SMALL-ORE-ALT-HOSTS closes the four vanilla alternate-host lanes
named by `WD.setSmallOre` without changing any catalog definition, Y band,
amount or dimension membership. Exact vanilla Gravel and Sand resolve
`gravel_small_<m>_ore` / `sand_small_<m>_ore` for the 127 distinct primaries
in the active vanilla-dimension `SMALL_ORE` producer union, for 254 alternate
carriers. Netherrack
eligibility remains the reviewed 39-material D099/D100
set, and End Stone eligibility remains the nine-material D122 set. Suspicious
Gravel, Red Sand, Sandstone, Basalt, Blackstone, tags and unknown materials
fail closed. Gravel/Sand carriers retain falling-block behavior, shovel tags
and legacy strengths 0.6/0.8 and 0.4/0.6; Netherrack and End Stone keep pickaxe
tags and strengths 0.5/0.5 and 1.0/2.0. Loot remains D092's explosion-safe
self-drop placeholder; the legacy `Drops_SmallOre` gem/crushed selector stays
with the loot batch.

T127G-MAT-RANDOM-GEM-JASPER-WARM adds only the three registered flag carriers
Red Jasper 8309, Ocean Jasper 8425 and Rainforest Jasper 8426. They retain the
legacy MATERIAL_ARRAY order and use `[-59,186)` with amount 1. Their separate
Mountain/Jungle/Ocean-Beach stone-layer sites remain outside this slice.

## Stone layers (W-F first slice, D093)

The legacy stone-layer pass (`WorldgenStoneLayers`, "MUST BE FIRST") is the
fourth scheduling family: per column, a 3D Worley cellular noise (X/Z 0.009,
Y 0.075 — the Y axis is ~8x steeper, which is what makes the output read as
horizontal strata) indexes into the ordered `StoneLayer.LAYERS` list; there
are no per-layer weights, Y bands or thickness parameters — relative
frequency is exactly the share of list entries, thickness emerges from the
noise frequencies. The ported `StoneLayerNoise` is bit-identical to
`NoiseGenerator.java` (200,000-point randomized float-bit diff: zero
mismatches; the CELL_3D gradient table was extracted from the legacy source
programmatically, not hand-transcribed).

First body slice registered 8 rock families: basalt, andesite, marble,
limestone, granite_black, granite_red, granite and diorite. The Granite
remainder audit later corrected the list identity: pinned L367 is semantic
sulfur with a Granite fallback, not a separate plain-Granite layer. The
Granite material/block remains the required fallback host, while only
`granite_sulfur` owns that source row. Komatiite/Kimberlite and the
schist/shale/slate/quartzite
tails plus the ~115 mod-hosted or vanilla-stone-collapsed entries stay with
the next layer batches; `StoneLayerOres` (244 sites = 42 in the DEEPSLATE
special layer + 46 in the bothsides/topbottom interface map + 156 inline
in-layer, counted at Loader_Worldgen.java pinned commit) and the
layer-interface conversion ores are task 8; W-F4 activates random small gems,
and T127G-MC-STONE-INDICATOR-ROCKS activates the distinct 1/128 surface marker
lane. D118 activates the sulfur and lignite mNoDeep entries;
T127G-MAT-KNO3-NODEEP completes the adjacent KNO3 entry through the same
clean-install path.
layer-interface conversion ores are task 8; indicator rocks remain a later
slice, while W-F4 activates random small gems. D118 subsequently activates the
sulfur and lignite mNoDeep entries; T127G-MAT-KNO3-NODEEP completes the
adjacent KNO3 entry. The L270-L295 remainder audit then adds the runtime-ready
Talc L273 and five bare Marble fallback shares L279-L283, bringing the current
slice to 36 entries; Chalk L275-L276 remains runtime-material-deferred.
Vanilla-stone relation (D093): the modern feature replaces exactly the
`minecraft:stone_ore_replaceables` (stone/granite/diorite/andesite) and
`deepslate_ore_replaceables` (deepslate/tuff) hosts — legacy replaced
1.7.10 `Blocks.stone` (which included the granite/diorite/andesite metadata
variants), and the layer blocks themselves rejoin those tags so the later
GT ore features place inside replaced GT stone (mirroring legacy ordering).
The 8 legacy `REPLACEABLE_BLOCKS` vanilla ores are expressed by the
D088/D089 feature removals instead; kept vanilla ores (emerald) survive.
Deepslate hosts resolve to `deepslate_<rock>` blocks — the 1.21.1
generalization of legacy's Y<24 DEEPSLATE special case. 8 rock materials
register T120-verbatim in core `StoneLayerMaterials` (no form tags this
batch); 16 blocks/16 items self-drop (D008 policy).

Task 8 (D095) adds the ore pass. For every replaceable host the feature
now keeps the legacy 7-slot stratum window (processing-time invariant
`tScan[k]` = stratum at Y+k-3, so the window spans Y-3..Y+3 with slot 3
the block's own stratum; fix-round B-1 corrected the initial k-2 anchor)
and consults the pure core `StoneLayerOreSelector` before stone
replacement: stratum interiors would use the layer's inline table (all 8
migrated rocks still have empty tables — the 156 inline sites defer with
their layers), stratum interfaces use the directed conversion map, and
deepslate-family hosts use the DEEPSLATE special table first, falling
through to the stratum tables when no site fires (D095(a): the physical-host
split generalizes the legacy selected-layer mNoDeep gate for the modern
deepslate zone; D118 also restores that original gate when the current
window slot is the DEEPSLATE sentinel). Chances keep the exact
legacy semantics: every site's chance is U/n with U = 648648000
(CS.java L120), re-derived by the same integer division as the compiled
constants, and the roll order is band short-circuit → one
nextInt(U) → biome check → first-success/fall-through (a failed host-aware
block resolution falls through, so small-variant sites of materials
outside the 57-material small-ore catalog behave like legacy's missing
oreSmall registration). Interface `set` placement keeps the band-edge
rule (small at the first/last Y of the band, 50/50 nextBoolean in the
interior). The migrated slice is the 36 unconditional DEEPSLATE sites
(L62-L97; the 6 mod-gated slots are absent as in a clean install) plus
the interface entries whose both rock endpoints are migrated layers — 11
site lines over 9 directed entries (limestone↔basalt, granite_black↔
marble, granite_black→basalt topbottom single-direction,
granite_black↔granite, granite_black↔granite_red). Biome gating is 19
`gt6modern:stone_layer_biomes/*` tags carrying the reviewed 1.7.10 →
1.21.1 successor mapping of the legacy BIOMES_* name sets (the
mod-hosted VOLCANIC/MAGICAL/RADIOACTIVE groups are intentionally empty —
clean-install parity). 8 primaries register T120-verbatim
(amethyst/topaz/tanzanite/blue_topaz/mithril/pink_diamond/brown and
yellow limonite; Mithril's fictional Magic component follows the D081
precedent), extending the ore-block surface 332 → 348. Still deferred
with the next layer batches: the 156 inline sites, the interface pairs of
unmigrated rocks and the per-layer config gating.
W-F4/PR #21 already activates the 1/100 random-small-
gem fallback through the production selector/orchestrator path.

T127G-MC-STONE-INDICATOR-ROCKS keeps one state object per X/Z column. Bedrock,
stone-layer hosts, natural migrated layer blocks, cobble/mossy cobble and the
legacy clay/sand/grass/ground successor families arm it. The first air or
easy-replaceable surface consumes exactly one `nextInt(128)` when armed and
dry; only a hit consumes `nextBoolean`, with a true result preferring the most
recent successfully placed `generateIndicators` ore and otherwise falling
back to the latest physical layer-rock identity. That surface always clears
the arm and remembered ore, including misses and failed platform placement.
The no-BlockItem marker persists one validated modern material id, returns the
existing `rock_gt` form, and rolls back atomically if its payload cannot be
initialized. Random-small-gem placements do not update the indicator payload,
matching the separate legacy branch.

D118 appends the clean-install-live Granite-hosted sulfur (L367) and lignite
(L371) entries. T127G-MAT-KNO3-NODEEP inserts the adjacent KNO3 L369 identity
between them without inventing sulfur/nitrate/lignite stone-layer blocks or
the optional-MIN nitrate target. The Granite
remainder audit subsequently removes the obsolete plain-Granite placeholder
that had double-counted L367 and restores the two clean-install-ready fallback
shares at L343/L358. The result is 30 definitions over 30 unique legacy source
rows (the pre-audit state was 29 definitions over only 28 unique rows). The
raw layer identity remains sulfur, potassium nitrate or lignite above the
noDeep boundary, but initial seven-window slots replace any of these entries
with the DEEPSLATE sentinel unconditionally and rolling slots do
so only when their candidate Y is strictly below 24 (WorldgenStoneLayers
L75-L78/L193-L196). A sentinel current slot consults the DEEPSLATE special
ore table even on an ordinary stone-family host, then falls through
the established selector/random-gem/replacement order. Final replacement is
vanilla Deepslate while the sentinel is active; otherwise the clean-install
fallback is the registered Granite host. Runtime `potassium_nitrate` keeps the
expressible MT.KNO3 semantics and unlocks stable ledger id
`sl-nodeep-potassium-nitrate`.

The Schist remainder at pinned `Loader_Worldgen.java` L406-L434 is represented
by the non-runtime `SchistStoneLayerAuditCatalog`: 12 ordered layer adds, zero
interface directions and 8 inline sites (6 clean-install and 2 HBM-gated).
Gneiss/Pinkschist/Grayschist have a vanilla-stone clean-install fallback but
their materials are absent; Greenschist/Blueschist lack both their materials
and the dedicated legacy `BlocksGT.SchistGreen`/`SchistBlue` hosts. Seven site
materials already have modern ore carriers, but no site can execute without a
ready parent layer. The catalog therefore adds no production definition and
does not invent a Schist host. It classifies a subset of the existing grouped
ledger remainders (94 layer adds / 31 interface directions / 85 inline sites)
without changing the 219-row ruling summary.

The vanilla-stone fallback is not modern model readiness: the current
`StoneLayerDefinition` host-family invariant cannot express a distinct
Schist/Gneiss semantic material on `minecraft:stone`. Those six entries carry
an explicit `MODEL_UNSUPPORTED_MATERIAL_HOST_MISMATCH` ruling even if their
semantic materials are later registered; production is deliberately not
relaxed by this audit.
The later T127G-SL-REM-LIMESTONE slice appends exactly the four clean-install
Limestone fallback shares at L303-L306 (`limestone_pfaa_medium_0`,
`limestone_min`, `limestone_eb_3`, `limestone_bop_rocks`), bringing the live
runtime list from 29 to 33 definitions without adding inline sites or foreign
host bindings. The live grouped ledger remainder is therefore
`sl-group-site-remainder = 90 = 123 - 33`. This supersedes D096's historical
blanket deferral for these four bare optional-host rows only; Dolomite L298 and
other not-yet-ready optional-host entries remain deferred.
T127G-SL-REM-BASALTIC-L209-253 appends five more Basalt definitions, bringing
the current slice from 29 to 34. These are the five consecutive L232-L236
optional-host registrations, preserved as five independent frequency shares
in source order. `StoneLayer.java` L65-L93 selects the valid GT6 fallback
block whenever `ST.invalid(aStone)` is true, so the clean-install meaning of
each row is the already-registered Basalt/deepslate-Basalt host pair; no
ProjectRed, BluePower, PFAA, MIN or Enhanced Biomes block is invented. The
batch-local catalog also locks the surrounding natural section at 16 adds =
4 previously migrated + 5 new + 7 deferred, and 17 inline sites = 9 previously
migrated + 8 deferred. All eight deferred sites remain absent at runtime.
The L270-L295 exact remainder audit adds six clean-install Marble-fallback
shares after the prior slices: Talc L273 keeps its distinct semantic material,
while L279-L283 remain Marble. This requires ordinary material/fallback-host
separation without setting `mNoDeep`; validation still rejects cross-namespace
material/host pairs and malformed deepslate fallback pairs. Talc therefore
never enters the DEEPSLATE sentinel path. The optional 1.7.10 hosts remain
Phase 13 compatibility scope. Chalk L275-L276 and Dioptase L286 stay
runtime-material-deferred, so the current totals are 35 layer definitions and
71 inline sites.
## Overworld surface rocks (W-F1, D094)

`overworld.rocks` is a surface scheduler, not an ore-vein indicator in this
slice. Its core planner samples `amount=2` local x/z pairs with replacement,
collapses duplicates, walks local x outer/local z inner, applies a 1/3 gate,
asks the platform for a valid Y, and only then draws the payload. With the
default amount, successful placements are Stone `rock_gt` 1/2, vanilla Flint
11/24, Meteoric Iron `rock_gt` 1/32 and Meteoric Iron `ore_raw` 1/96. The
planner has its own stable `(world seed, dimension, feature id, chunk x/z)`
identity, so generating chunks in another order cannot change the result.

Data packs may set amount only in the closed 1..256 range. This finite safety
policy is aligned with the replacement-sampled chunk grid's 256-cell hard
capacity; it does not imply that 256 samples necessarily occupy every cell.
Larger draw counts remain rejected before chunk generation, probability stays
strictly positive, and the bundled configuration remains amount 2/probability 3.

The platform checks the chunk's 4×4 noise-biome samples at sea level against
`gt6modern:surface_rock_eligible`. The bundled list is deliberately vanilla:
badlands, taiga, savanna, forest, mountain/hill, desert, swamp/mangrove swamp,
and plains/sunflower plains. It then scans from `WORLD_SURFACE_WG` to sea
level − 1. Farmland and fluid stop a column; logs, leaves and non-full cover
are skipped; the first solid contact must be in `surface_rock_ground`
(`#minecraft:dirt`, `#minecraft:sand`, gravel), with dry replaceable space
above. The feature runs at `vegetal_decoration`, after terrain/ore passes.

The carrier is one block-only `gt6modern:surface_rock` with a closed four-value
BlockState. It is 4/16 high, non-colliding and non-occluding, has no BlockItem,
and maps its payload through validated material/form stacks. Empty-hand use
removes it and gives one payload; ordinary break returns
`1 + nextInt(1 + Fortune)` with no Silk branch; loss of sturdy support or
fluid above/horizontally removes it through the normal single-drop path.
Arbitrary indicator ItemStacks remain outside W-F1 rather than reopening the
legacy unchecked-NBT carrier.

The server audit writes `surface-rocks.json` before its normal summary. The
file contains sorted coordinates, per-payload totals and a SHA-256 digest over
`x,y,z,payload`; replacement-mode Linux and PowerShell runners require a
non-zero count and exact equality across two isolated runs. This is the
authoritative runtime gate for W-F1—the ore-only digest is not evidence that
surface rocks generated.

## Stone-layer balance + fluid springs (task 9, D096)

The layer list originally grew 8 → 27 entries (a two-slice concatenation with per-family legacy order kept inside each slice; fix-round I-2 adds the L299 limestone entry). The later Granite audit corrects the initial L367 placeholder and restores L343/L358 as described above. Legacy frequency is
entry share with no weight field, and many of the 123 legacy entries share one
rock material — so duplicate materials became legal in the modern
`StoneLayerDefinition`, each entry distinguished by a suffixed layer id
(`basalt_primary`, `limestone_tungsten`, …) that serves as the audit identity.
Nineteen of the initial duplicate-family entries migrate every legacy
registration whose fallback host is one of the 8 registered families AND whose
inline `StoneLayerOres` table survives a clean install, initially carrying 71
sites verbatim (U/n divisor, legacy Y band under the y−64 remap, biome groups,
`generateIndicators = T`). Later reviewed remainder slices bring the current
runtime list to 47 definitions. The selector's interior branch runs the current
layer's inline table exactly like legacy `tScan[3].mOres` (wide-window
normal/small, no band-edge 50/50).

T127G-MAT-RANDOM-GEM-FLUORITES activates the L239 `FluoriteWhite` site under
the canonical modern id `white_fluorite`. T127G-MAT-STONE-SITES registers six T120-verbatim identities (bromargyrite,
dioptase, dolomite, phosphorite, red_phosphorus, alexandrite) through the same
reviewed form pipeline. Five further exact inline sites become active, bringing
the current table to 77 sites: L262 Bromargyrite, L286 Dioptase, L380 Phosphorite,
L381 PhosphorusRed and the clean-install-live inverted-HBM L402 Alexandrite.
The existing L299 entry now carries Dolomite as its semantic material while
retaining Limestone as the absent-UB host fallback; its Bone site and the other
Dolomite entries/interfaces remain deferred. Dioptase's independent
RANDOM_SMALL_GEM_ORE flag proves its L878 catalog membership at legacy
`(5,250,1)` / modern `[-59,186)`. All six site materials have the
stone/deepslate normal and small carriers required by production placement; the
complete current host-aware ore-block surface is 840 after combining the
stone-site and fluorite carrier slices.

The seven Overworld `WorldgenFluidSpring` registrations are active as
`gt6modern:fluid_spring`: verbatim probabilities and payloads (four oils
1/400 + 6000 mB, natural gas 1/200 + 3000, geothermal water 1/100 + 500,
lava 1/200 + 1000), T127C fluid identities, the bedrock gate at the
`minBuildHeight` center, the capped Y0-6 body (six new `LiquidBlock`s bound
to the T127C fluids; the lava spring writes the vanilla block), deepslate
wall sealing, and the one-per-chunk bedrock-ore mutual exclusion expressed
through feature order (the `add_overworld_fluid_springs` modifier sorts
between the bedrock-ore and small-ore modifiers, mirroring the legacy
"after Bedrock Ores" registration order) only — a block probe was tried and rejected because the task-8 stone-layer deepslate-zone ores are indistinguishable from a deposit; the ≈0.015%-of-chunks co-occurrence is accepted. The infinite
spring TE is active through W-E1, and W-E2 continues the post-body RNG stream
into the six-sample, 138..62 scan, 1/9 coin indicator-grass planner with the
legacy type 1/2/3 → yellow/brown/green mapping. The nine foreign-dimension
springs and finite-fluid metadata branch remain deferred. The audit tracks the six body
blocks in `GT6_SPRING_FLUID_BODIES` so the deterministic digest covers
spring generation; both drivers count them separately from the ore total.


## Overworld decoration: trees, logs, plants, water (task 10, D097)

### P12-G06 / D140 acquisition implementation (2026-09-08)

This subsection supersedes the historical D097/D109 String-only bush,
plain tree-product slot, default-only Glowtus item and full-cube stick
limitations described below. Package-wide acceptance is recorded separately
from implementation and the incremental RED/GREEN results.

- The nine existing natural/sapling planners now emit species-aware logs and
  generated (nonpersistent) leaves. Rubber alone may create its existing32762
  hole; Maple/Rainbowood horizontal drilling uses32761/32760. Leaf decay and
  sapling/stick/fruit lotteries retain the source species ranges/probabilities.
- Source tree products run on a continuously advancing600loaded-tick phase,
  including while ready, with the three original leaf thresholds/rolls.
  Existing resin12050, maplesap/rainbowsap, SapBag32736 and source-facing
  consumption are reused. D140 records the explicit modern transactional
  Tap/portable250mB bridge and optional external rubber-sap absence.
- Growing-log stripping yields one of nine `<species>_beam` blocks with axis
  plus bark/cinnamon. The four ground-log variants disappear when stripped,
  yielding dry bark/rotten wood dust/mossy wood dust/ice dust. E04 owns the
  shared actual-action and scaled typed tool-budget adapter.
- Source `CS.BushesGT` includes String and eight existing GT food berries,
  not String alone. Natural clusters and saved/player items retain berry
  identity; sides attach to exactly one core, inherit identity/growth speed,
  use source geometry and disappear after core loss. Existing128tick growth
  and stage/sub-progress persistence remain.
- Existing sticks use source thin/non-colliding geometry, hand collection,
  support/liquid removal and biome-material/fortune drops. Existing Glowtus
  retains16CC0 colors/light15 with source1/64lily geometry, source-water
  placement/support and16color-preserving item identities. Both remain the
  original IDs; no second carrier or Phase13 compatibility identity is added.

The manual server gates distinguish ordinary untouched terrain observation,
direct production-ticker advancement, BE/chunk reconstruction and a genuine
stop/restart of the same world. None can substitute for the others.

The W-G/H batch ports the 22 remaining Overworld decoration registrations
of Loader_Worldgen.java L576-L633 (no Nether decor, no TC flowers —
PHASE_13).

**Surface water (3).** One Feature, `gt6modern:surface_water`, whose
configuration selects the pass; three placed features + three biome
modifiers whose ids sort ocean < river < swamp, mirroring the legacy
registration-order contract (each class file carries the warning
comment). Each pass classifies every column top-first (sea level down to
Y1) through the pure `SurfaceWaterColumnPlanner`: the first
opaque-render block stops the scan, every water cell above it is
rewritten with the pass's `LiquidBlock` (sea_water / riverwater /
water_dirty, bound to the T127C fluids; no BlockItems). The swamp pass
additionally accepts cells that are already GT surface water in
swamp-tagged columns — the legacy `BlockWaterlike` branch that lets
swamp water overwrite river/ocean water. Y anchoring is
`WorldGenLevel#getSeaLevel()` (63), not the legacy hardcoded 62. The
features run at the `lakes` decoration step (the aquifer water already
exists, the ore passes have not run yet). The legacy first-cell
placement gate (a 1.7.10 flow-tick guard) collapses to plain setBlock
flag-2 writes (D097(g)).

CW-1/D127 separates water-family identity from write eligibility. A block
whose `getFluidState()` belongs to `FluidTags.WATER` keeps the column scan
continuous, but only bare `Blocks.WATER` is a replacement target. Seagrass,
tall seagrass, kelp, kelp plants, bubble columns and waterlogged structural
hosts therefore remain byte-for-byte/block-entity-identical while bare water
below them is still reached. The vanilla waterlogged host continues to report
vanilla water because that fluid state is owned by the vanilla block; the pass
does not replace the host block or attempt to redirect its internal fluid.

**Deep-ocean pylons (1).** `gt6modern:deep_ocean_pylon` rolls the
chunk-local anchor (3+rnd9, 30+rnd9, 3+rnd9) — the legacy absolute
Y30-38 band — requires water at the anchor, and reads the cellular
noise at (minX+8, 32, minZ+8) through the bit-identical
`StoneLayerNoise` port. Noise 12/13 places the dark prismarine
double-pyramid with per-body 1/8 Garnierite rolls at the upper mirrored
cells; 14/15 runs the same 203-roll/406-cell plan for light prismarine
and embeds registered Pyrolusite at successful upper mirrored cells
(D117). The lower body write still precedes the optional upper ore
write at the shared Y=0 coordinate, so that ore is not overwritten;
0-11 places nothing. The pure `DeepOceanPylonPlanner` emits each body
in the exact legacy RNG order.

**Black sand (1) and turf (1).** `gt6modern:black_sand` (1/64 chunk
roll; river-tagged and not ocean-beach/swamp-tagged) and
`gt6modern:turf` (1/32; swamp) walk the 48x48 `ClayPitShape`
footprint from (minX-16, minZ-16) and replace at most two cells per
column between seaLevel-12 and seaLevel+1 through the shared pure
`DecorColumnReplacement` ladder (already-generated counting, the
wood/gourd guard, the rock pass-through). Black sand targets
dirt/coarse/gravel/sand/clay with the noise-selected GT sand variant
(`StoneLayerNoise` at (minX/4, 360, minZ/4), option count 3 — the
family has THREE metas, BlockSands.java L34-L36; the task brief's
16-variant claim is corrected in D097(a)); turf targets the dirt family
with peat. Legacy GT gravel/sand-hosted ore targets have no modern
counterparts (D097(e)); `checkForMajorWorldgen` yields are empty
(D097(c)).

**Ground logs (4).** `gt6modern:ground_log` iterates the four variants
(dry/rotten/mossy/frozen) with their (amount, probability) pairs and
biome-tag unions over the ported `WorldgenOnSurface` sky-ray
(`OnSurfaceTargetScan`: amount random target cells, 1/probability
rolls, the min(height-2, seaLevel-1) .. min(height-1, 2*minH+16) scan
window, farmland stop, fluid contacts reaching the placement callback).
The contact gates and formations are the pure `GroundLogShape`: three
nextInt(3) axis cases (vertical pillar, X row, Z row) with optional
fifth cells, the rotten water-surface ladder (the short-circuited
aY<tY disjunctions) and the mossy mushroom rolls (one boolean per
candidate cell, red/brown coin). The log blocks are
`RotatedPillarBlock`s oriented per the axis case.

**Trees (9).** `gt6modern:gt6_tree` grows the species at sky-ray
contacts on grass/dirt: the nine sapling `grow` shapes are ported
verbatim into the pure `TreeShapePlanner` (dy relative to the legacy
contact cell; the trunk overwrites the sapling cell above the ground;
product-filter rings, the bluespruce circular cone i*i+j*j < k*k*0.2
and its podzol skirt, the coconut diagonal-cross arms, the hazel fixed
height 4). The legacy pre-growth canPlaceTree sweeps are plan
preconditions. The rubber resin-hole slot places a plain log (TE
deferred, D091/D097(d)); the coconut exclusion ladder and the
rainbowood 1/8192 fallback roll are chunk-gated; rainbowood's biome tag
is empty (the Thaumcraft "Enchanted Forest" has no vanilla member), so
only the fallback roll can fire.

`T127G-MC-TREE-GROWTH` exposes those same nine catalog identities as
dedicated `<species>_sapling` blocks. `TreeGrowthCycle` keeps the legacy
`BlockBaseSapling` gates: light 9, a zero-of-seven random-tick roll, stage 0
to stage 1 before any growth attempt, and a 45% bonemeal success roll.
`Gt6SaplingBlock` is server-authoritative and reuses `TreeShapePlanner`; it
preflights every registered log/leaves output cell before replacing the
mature sapling, so an obstruction cannot consume the sapling or leave a
partial tree. Coconut saplings additionally accept sand as in
`BlockTreeSaplingAB` L71-L76. The rubber resin-hole slot remains a plain log;
tree-hole BlockEntities and tap/resin/maple-sap production are tracked by the
separate deferred `mc-tree-products` ledger row.

**Plants (3).** `gt6modern:surface_plant`: sticks (the sticky x3/x2/x1
biome multiplier ladder; grass/dirt contact; the block drops the
vanilla stick — legacy MTE 32756), glowtus (jungle-gated; water contact
with air above; the flower one above the water with a random 0-15
variant blockstate, exact legacy-colour cross model, and light level 15 —
legacy 16 metas; D109) and bush (plains/woods; the
core+spread+side geometry of WorldgenBushes with grass converting to
dirt; the berry is the clean-install BushesGT default, string —
CS.java L1590, D097(d)). T127G-MC-BUSH-BERRY keeps that existing bush
identity and makes every generated core/side cell immediately mature
(stage 3), matching `WorldgenBushes` L71-L94. Player-placed bushes start
at stage 0. A server-only BlockEntity persists stage 0..3 and the legacy
unsigned-byte-style 0..255 progress, checks growth every 128 ticks, and
uses the exposed-sky plus rain bonus or covered light>9 gates from
`MultiTileEntityBush` L126-L139. Mature right-click with a held item or
empty hand gives 1+rng(2) String and resets only the stage; immature and
repeat clicks are non-mutating and do not consume the reward RNG
(`MultiTileEntityBush` L165-L180). Side-facing/support propagation remains
deferred with the bush multi-tile geometry.

**Biome mapping.** The legacy BIOMES_* name sets map onto 17
`gt6modern:decor_biomes/*` tags through their vanilla 1.21.1
successors (D097(f)); mod-only names (Enchanted Forest, Fire Swamp,
Wasteland Forest, …) have no member. The gates evaluate the
contact-position biome (vegetation) or the column biome (black
sand/turf) — the legacy chunk biome-NAME-set unions collapse to a
single biome in the tag model.

**Audit.** The 34 task-10 blocks (3 water + 2 prismarine + 3 sands + peat +
4 ground logs + 18 tree logs/leaves + 3 plants), plus W-I3a red clay, are tracked in
`GT6_DECOR_BLOCKS` so the deterministic digest covers decoration
generation; both audit drivers count them separately from the ore total
(`decor_blocks` summary field).

**Nether crystals (D107).** `gt6modern:nether_crystals` is the base-Nether
CrystalOres pass: explicit waterline 31, logical ceiling, strict rock support,
one StoneLayerNoise-selected seed and exactly 1,500 five-draw air-only,
six-direction exact-one-neighbor growth attempts. It is ordered after racks and
before lava/small ores. The 12 stable identities use temporary generated visuals;
T127H remains the asset completion boundary.

## Custom worldgen slot configuration surface (D098 follow-up)

The pinned loader allocates three numbered placeholder families only when the
corresponding count is positive: bedrock uses
`AmountOfCustomBedrockOreSlots` in `WORLDGEN`, small ore uses
`AmountOfCustomSmallOreSlots` in `WORLDGEN`, and large veins use
`AmountOfCustomLargeVeinSlots` in `WORLDGEN_GT5`. All three count defaults are
zero; every allocated placeholder is default-disabled and begins with a null
material (or four null large-vein roles), so a clean install produces no custom
worldgen entry.

`CustomWorldgenSlotConfig` replaces numbered invalid placeholders with a
schema-1 explicit-row surface. It decodes into the existing
`BedrockOreDefinition`, `SmallOreDefinition` and `OreVeinDefinition` types.
The parser bounds the file and per-family slot counts, the modern legal Y
interval, per-chunk small-ore amount, large-vein weight/density/footprint and
spawn distance before those values can reach planners. It also requires
namespaced IDs, runtime-known materials, and an explicit capability manifest
proving that each material has a placeable carrier for BEDROCK, SMALL_ORE or
LARGE_VEIN; non-empty input without that manifest fails closed.

Canonical output uses LF, fixed family order and stable ID order, so equivalent
input catalogs produce identical bytes. Stable ID order is an intentional
replacement for the legacy count-loop's numeric slot order and is the order a
future adapter must preserve when a family consumes shared random draws; input
row order is ignored, while renaming an ID can change execution order. The
canonical empty template has no data rows and creates exactly zero definitions.
The ledger therefore marks the pure model `MODEL_READY` but keeps
`mc-custom-slot-templates` `DEFERRED-MACHINE`: no NeoForge config-file loader,
carrier capability adapter, feature application, built-in catalog mutation or
GUI ships in this slice.

# Asset provenance

Every non-code file derived from an external project must be recorded here
before it enters a GT6 Modern resource directory. A directory-level entry is
allowed only when every file in that directory shares the same source,
revision and license.

## Current inventory

### P12-G06 tree and plant textures (2026-09-08)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`,
`legacy-reference/src/main/resources/assets/gregtech/textures/blocks/`.
License: the source `LICENSE.assets` default CC0 1.0. These are plant/wood/tool
surfaces, not logo assets and not covered by `LICENSE.logos`.
The83 unchanged imports comprise54species textures,8ground-log textures and21source overlays/templates.

- Modern `neoforge/src/main/resources/assets/gt6modern/textures/block/tree/`
  contains unchanged PNG bytes from `iconsets/{LOG_SIDE,LOG_TOP,BEAM_SIDE,BEAM_TOP,LEAVES,SAPLING_SMALL}_{RUBBER,MAPLE,WILLOW,BLUEMAHOE,HAZEL,CINNAMON,COCONUT,RAINBOWOOD,BLUESPRUCE}.png`;
  names are lowercased only.
  The four existing ground-log families additionally use unchanged
  `iconsets/LOG_{SIDE,TOP}_{DRY,ROTTEN,MOSSY,FROZEN}.png` under the same lowercase naming.
- Its `source/` folder contains unchanged `iconsets/LOG_HOLE_*`,
  `LOG_RESIN_RUBBER`, `LOG_SAP_{MAPLE,RAINBOWOOD}`;
  `machines/plants/bush/{colored,overlay}/{bush,berries_immature,berries}`;
  `machines/tools/sapbag/{colored,overlay,overlay_full}/{bottom,top,side}`.
  Path segments are joined with underscores and lowercased.
- `TreePlantAssetsProvider` produces derived PNGs by multiplying the bush
  templates by the source species/age RGB and compositing the supplied overlays;
  tree-hole fronts combine the matching trunk, hole and ready-product overlays.
  SapBag templates use the source `MT.Leather` RGB(141,65,37), with distinct
  empty/full overlays; these derivatives are generated, not new imported art.
  Generated models/blockstates are project-authored, retain the source's parent-face
  bush bounds and horizontal tree-hole facing, and reference these CC0 derivatives.
  D140 reuses the16already-recorded D109 Glowtus PNGs without modification,
  replacing only their project-authored geometry/item variants with source lily
  bounds. Surface-stick models reference Minecraft's built-in oak log texture;
  no Minecraft image bytes are bundled.

No externally generated image or copied logo is used.

The Phase 9 art follow-up imports the exact non-logo GT6 item icons and dynamic
surface textures for the five implemented covers. They come from the pinned
legacy revision, remain unmodified, and are covered by its default CC0 1.0
asset terms. No GregTech logo or logo derivative is imported.

T024 generates project-original model, blockstate, loot, tag and language JSON.
T041 adds the same generated resource types for the kinetic Crusher. Other
starter models still temporarily reference Minecraft's built-in textures.
T044's Crusher screen likewise references Minecraft's built-in
furnace container texture at runtime and adds no copied image asset.
T051's Bronze Steam Engine model references Minecraft's built-in copper-block
texture. T053's generated Steam Bucket model references Minecraft's built-in
bucket texture. Neither task copies a texture file or imports a legacy asset.
T060's four additional generated bucket models also reference Minecraft's
built-in bucket texture and import no legacy art.
T103 adds generated blockstates/models for the eight normal/deepslate starter
ore identities and generated models for Gold forms. They reference temporary
Minecraft ore/item textures and copy no image files. Final GT6 material art is
the T110 concern; this worldgen task itself adds no external asset inventory.
T110 supersedes those placeholders with 39 exact non-logo GT6 material-template
PNGs. The imported bytes are unchanged; only directory case and the modern
`small_dust`/`tiny_dust` destination names differ from legacy naming.
T111 supersedes the temporary vanilla Crusher and Steam Engine art with 42
exact non-logo GT6 machine files. All source/destination SHA-256 pairs match.
The generated JSON applies the existing Bronze color and selects synchronized
state layers; no image bytes are edited.
T127 batch 001 adds no image files. Its 100 item models reuse the exact
non-logo `METALLIC`, `COPPER` and `SHINY` GT6 shape templates already recorded
for T110, with reviewed per-material colors and texture-family mappings.
The Phase 7 player-validation follow-up makes machine direction visible by
referencing Minecraft's built-in Copper Bulb, Cut Copper, Blast Furnace,
Polished Deepslate and Deepslate Tiles textures. No texture file is copied.
T085's generated multipart Bronze and Brass pipe models reference Minecraft's
built-in Cut Copper and Yellow Terracotta textures. Their centre/arm geometry
and blockstates are project-original generated JSON; no legacy pipe texture or
model is imported.
T092-T094 originally used built-in Minecraft placeholders. D047 supersedes
only that visual choice: inventory models now reference the exact legacy item
icons, while the BlockEntity renderer layers the legacy cover base and
state-specific surface textures. Redstone values 0-15, filter modes and Shutter
modes therefore remain visually distinct without changing saved or synchronized
gameplay state.

## Required record format

| Destination path | Source project and path | Source revision | License | Modification / attribution | Added by task |
|---|---|---|---|---|---|
| `neoforge/src/main/resources/assets/gt6modern/textures/item/legacy/cover/*.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/items/gt.multiitem.technological/{1021,1023,1024,1025,1026}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Exact unmodified copies renamed to the modern cover IDs; no logo content | D047 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/base.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/machines/covers/base.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Exact unmodified copy; rendered as the common cover backing | D047 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/{filteritem,filterfluid,coverswitch,shutter}/**` | `GregTech6/gregtech6`, matching directories under `assets/gregtech/textures/blocks/machines/covers/` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Exact unmodified copies; normal/inverted and base/circuit layers selected from synchronized state | D047 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/redstoneemitter/**` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/machines/covers/redstoneemitter/{underlay,0..15}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Exact unmodified copies; the synchronized 0-15 signal selects the matching foreground | D047 |
| `neoforge/src/main/resources/assets/gt6modern/textures/item/material/{metallic,copper,shiny}/{crushed,dust,small_dust,tiny_dust,ingot,nugget}{,_overlay}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/items/materialicons/{METALLIC,COPPER,SHINY}/{crushed,dust,dustSmall,dustTiny,ingot,nugget}{,_OVERLAY}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | 36 exact unmodified copies; case/path names normalized for modern resource IDs; source/destination SHA-256 pairs match; no logo content | T110/D058 |
| `neoforge/src/main/resources/assets/gt6modern/textures/item/material/{metallic,copper,shiny}/{crushed_purified,crushed_purified_tiny,crushed_centrifuged,crushed_centrifuged_tiny}{,_overlay}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/items/materialicons/{METALLIC,COPPER,SHINY}/{crushedPurified,crushedPurifiedTiny,crushedCentrifuged,crushedCentrifugedTiny}{,_OVERLAY}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | 24 exact unmodified copies; case/path names normalized for modern resource IDs; source/destination SHA-256 pairs match; no logo content | T127F batch D2 |
| `neoforge/src/main/resources/assets/gt6modern/textures/item/material/{metallic,copper,shiny}/crushed_tiny{,_overlay}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/items/materialicons/{METALLIC,COPPER,SHINY}/crushedTiny{,_OVERLAY}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Six exact unmodified copies for the T127G `crushed_tiny` form (legacy OP.java L136 `crushedTiny` = 9*U72); case/path names normalized for modern resource IDs; source/destination SHA-256 pairs match; no logo content | T127G/D087 |
| `neoforge/src/main/resources/assets/gt6modern/textures/item/material/metallic/gem{,_overlay}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/items/materialicons/METALLIC/gem{,_OVERLAY}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Two exact unmodified copies for P12-F02's reviewed Cinnabar gem byproduct; case/path names normalized for modern resource IDs; source/destination SHA-256 pairs match; no logo content | P12-F02 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/material/{metallic,copper,shiny}/ore.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/materialicons/{METALLIC,COPPER,SHINY}/ore.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Three exact unmodified copies used as colored masks over normal Stone/Deepslate hosts; source/destination SHA-256 pairs match; no logo content | T110/D058 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/crusher/{colored,overlay,overlay_active,overlay_running}/**` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/machines/basicmachines/crusher/{colored,overlay,overlay_active,overlay_running}/**` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | 24 PNGs and two animation metadata files are exact unmodified copies; source/destination SHA-256 pairs match; no logo content | T111/D059 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/bronze_steam_engine/{colored,overlay}/**` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/machines/engines/kinetic_steam/{colored,overlay}/**` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | 16 PNGs are exact unmodified copies; source/destination SHA-256 pairs match; generated models use front/back/side plus static `engine_hull`, while T112 reuses `engine` for the dynamic color core without adding assets; no logo content | T111-T112/D059-D060 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/{brown,yellow,blue,white}_clay.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/CLAY_{BROWN,YELLOW,BLUE,WHITE}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Four exact unmodified, non-logo copies renamed to stable modern block IDs; source/destination bytes and SHA-256 pairs are locked by `ColoredClayPitResourcesTest` | T127G-W-F2b/D105 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/glowtus/{black,red,green,brown,blue,purple,cyan,light_gray,gray,pink,lime,yellow,light_blue,magenta,orange,white}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/GLOWTUS_{BLACK,RED,GREEN,BROWN,BLUE,PURPLE,CYAN,LIGHT_GRAY,GRAY,PINK,LIME,YELLOW,LIGHT_BLUE,MAGENTA,ORANGE,WHITE}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Sixteen exact unmodified, non-logo copies normalized to stable modern lowercase IDs. `GlowtusResourcesTest` locks exact inventory, source/destination bytes, fixed SHA-256 values, state-to-model order, and rejects a shared-model mutation. | T127G-W-G1/D109 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/bedrock_indicator/*.png` | `GregTech6/gregtech6`, the 17 used `assets/gregtech/textures/blocks/iconsets/FLOWER_{...}.png` files referenced by `BlocksGT.FlowersA/B` metadata | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Seventeen exact unmodified, non-logo copies renamed to stable per-flower modern IDs. `BedrockIndicatorFlowerResourcesTest` locks inventory and fixed SHA-256 values; generated cross models reference each exact texture. | T127G-MC-BEDROCK-FLOWERS |

## Import policy

1. Verify the exact source path and revision before copying a file.
2. Verify whether the file is covered by the upstream default asset license
   or by a path/file-specific exception.
3. Record the destination, origin, revision, license and modifications in the
   table above in the same change that adds the asset.
4. Preserve attribution and license notices required by the source license.
5. Do not infer an asset's license from the code license.
6. Treat any GregTech logo or derivative as CC BY-NC 4.0 and do not import it
   without an explicit project-owner decision.
7. Prefer a verified non-logo CC0 legacy asset when it directly represents the
   migrated GT6 content. Use a project-original placeholder only when no exact
   reviewed match is available yet.

## Reviewed external localization input (not bundled)

| Intended output | Source project and path | Source revision / verification | License | Decision |
|---|---|---|---|---|
| User-generated external resource pack `assets/gt6modern/lang/zh_cn.json` | TeamNED `gregtech6-chinese-translation`, `lang/oredict/zh_cn.lang` | tag `v6.14.21`, commit `f2cd5fbe52edb14f8e0bc9abc0d8cf21c95a80f8`, SHA-256 `5c95621d5358fa8e0876ed3ef5138aea3676705da78ab1879fcba47e7833eee8` | CC BY-NC-SA 4.0; TeamNED credits Team Amamiya for the original file | T025/D011: source is accepted only as user-supplied migration input; neither it nor migrated values are bundled in the base mod |

The pinned GT6 license files are available under `legacy-reference/`:

- `LICENSE.assets` and `COPYING.assets`: CC0 1.0 default asset terms.
- `LICENSE.logos` and `COPYING.logos`: CC BY-NC 4.0 logo terms.

## P12-H02 complete material/standalone/fluid import — directory aggregation (2026-09-11 follow-up)

Pinned source revision: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`
(verified read-only: the `Y:/repo/legacy-reference` checkout HEAD equals this
commit). Path bases: in the table, legacy source paths are relative to the legacy
repository's `src/main/resources`, and every modern destination path is relative
to `neoforge/src/main/resources/assets/gt6modern`.

License status: the source `LICENSE.assets` / `COPYING.assets` establishes only a
non-logo CC0 1.0 default, and `LICENSE.logos` / `COPYING.logos` is CC BY-NC 4.0
for logo and logo-derivative files. That default does **not** stand in for
screening. Per-path logo detection and license-exception screening for this
import has **not** been completed, so no row below is asserted as logo-free or as
free of third-party/other-license bytes, and review finding B1 cannot be closed
on this document. Every row's license is therefore **待核实** until that screening
is done.

This is a directory-level aggregation. AGENTS.md does **not** explicitly
authorize directory-level aggregation; this PR's reviewer permitted it for this
import on the condition that every file in a directory share one
source/revision/license. The table records only what is provable from the
repository's own locks/generators plus a read-only legacy `ls-tree` listing. Rows
marked **待核实** are NOT proven at file granularity and must not be treated as
verified. No file in this import was hashed and no PNG was visually inspected
during this follow-up.

| Destination directory (under `neoforge/src/main/resources/assets/gt6modern`) | Legacy source directory (3703e403, under legacy `src/main/resources`) | Dest/source count | Case & rename rule | Evidence | License / logo boundary |
|---|---|---|---|---|---|
| `textures/item/material_family/<set>/` (41 sets) | `assets/gregtech/textures/items/materialicons/<SET>/` | 210/set | `<SET>` uppercased → lowercase `<set>`; leaf file names are unified-lowercased with **no** word splitting (`dustSmall`→`dustsmall`, `dustTiny`→`dusttiny`, `crushedPurified`→`crushedpurified`); `_OVERLAY`→`_overlay` | legacy listing shows exactly the 41 uppercase set dirs; `StarterMaterialTextureCatalog.legacyTextureName`/`itemTexture`; `MaterialFormVisuals`; root `git ls-tree` check `METALLIC/dustSmall.png`→`metallic/dustsmall.png` (overlay only lowercased). The pre-existing three-family (`metallic`/`copper`/`shiny`) SHA-256 locks are **not** proof of this 41-family mapping | **待核实** |
| `textures/block/material_family/<set>/` | `assets/gregtech/textures/blocks/materialicons/<SET>/` | per-file **待核实** | same `<SET>` lowercase rule; ore-mask leaf names unified-lowercased with no splitting | legacy listing shows the same 41 set dirs; `StarterMaterialTextureCatalog.oreTexture`; 3 masks already recorded above (T110/D058) | **待核实** |
| `textures/item/legacy/standalone/gt.multiitem.<class>/` | `assets/gregtech/textures/items/gt.multiitem.<class>/` | technological 322/330, food 271/272, bottles 218/221; books/cans **待核实** | directory name unchanged; leaf names are decimal metadata IDs | `StandaloneMetaItemTextures.base` class→dir map (Loader_Items.java:41-46) | **待核实** |
| `textures/block/legacy/standalone/iconsets/` | `assets/gregtech/textures/blocks/iconsets/` | 324/399 | leaf file names lowercased only | `StandaloneBlockVisuals.icon()` (`.toLowerCase(Locale.ROOT)`); `CompleteStandaloneBlockPresentationTest`, `StandaloneBlockVisualsTest`; CLAY/GLOWTUS rows above | **待核实** |
| `textures/block/legacy/standalone/fluids/` and `textures/block/fluid/source/` | `assets/gregtech/textures/blocks/fluids/` | 497/686 | source id preserved; selection is catalog-driven, not a rename | `LegacyFluidPresentationCatalogGenerator.SOURCE_TEXTURES`; INPUT `migration/generated/fluid-catalog.json`; `FluidPresentationCatalog` | **待核实** |
| `textures/armor/legacy/hazard_<set>/` and `textures/item/legacy/armor/hazard_<set>/` (6 sets) | `assets/gregtech/textures/armor/hazard_<set>/` and `assets/gregtech/textures/items/armor/hazard_<set>/` | 6 sets ×4 slots | insert `legacy/` segment; legacy `insect` → modern `insects`; slot by ordinal 0..3 | legacy listing shows both `textures/armor/hazard_*` and `textures/items/armor/hazard_*`; `StandaloneMetaItemTextures` (insect→insects); `CompletePresentationResourcesTest`; `CatalogHazmatArmorItem` maps item path → `textures/armor/legacy/...` | **待核实** |
| `textures/item/legacy/tool/iconsets/` | `assets/gregtech/textures/items/iconsets/` | 152/188 | leaf names lowercased only (`_OVERLAY`→`_overlay`); the 36 non-imported source files are `COMPASS_00..31` (32 numeric frames), `RENDERING_ERROR`, `SICKLE` (each with its `_OVERLAY` pair) | legacy `ls-tree` lists 188 source files; dest `ls-tree` lists 152; `StandaloneToolVisuals.Layer.texture` maps `icon:<NAME>`→`item/legacy/tool/iconsets/<name>`(+`_overlay`); the 16 named `COMPASS_N/E/NE/…` frames map to `compass_n/…` (lowercase) | **待核实** |
| `textures/block/legacy/stone_hosts/gt.stone.<name>/` (17 dirs) | `assets/gregtech/textures/blocks/stones/gt.stone.<name>/` | 17 dirs / 35 files | directory name preserved (`gt.stone.<name>` unchanged); leaf names lowercased only (`STONE`→`stone`, `SMOOTH`→`smooth`, `BRICKS`→`bricks`); per-dir subset (stone+smooth; basalt adds bricks) | legacy `ls-tree` lists 17 matching `stones/gt.stone.*` dirs; dest `ls-tree` lists 17 dirs / 35 files; `MaterialFormVisuals` (`.../stone`), `CompleteMaterialAppearance` (`.../smooth`) | **待核实** |

Open gaps that must be closed before this row set is fully verified:

- Per-path logo detection and license-exception screening for this import has not
  been performed. Until it is, no directory row may be presented as logo-free or
  as license-verified, and review finding B1 remains open.
- File-level byte identity for `material_family` (210/set), `block/material_family`
  ore masks beyond metallic/copper/shiny, the fluid 497 subset, the iconsets 324
  subset, and the multiitem count deltas is not asserted here.
- `textures/block/legacy/stone_hosts/*` source path is now confirmed via legacy
  `ls-tree` (`assets/gregtech/textures/blocks/stones/gt.stone.<name>/`, 17 dirs);
  its logo/license screening remains open and is covered by the first bullet.
- The per-file SHA-256 locks recorded above (T110/D058, T127F/D2, T127G/D087,
  D105, D109, D047, P12-F02) cover only their own named files; they do not verify
  the directories in this aggregation and were not re-derived.

This appendix adds directory-level provenance for the H02 import; it does not
supersede or restate the "Required record format" table above.

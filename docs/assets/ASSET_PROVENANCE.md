# Asset provenance

Every non-code file derived from an external project must be recorded here
before it enters a GT6 Modern resource directory. A directory-level entry is
allowed only when every file in that directory shares the same source,
revision and license.

## Current inventory

### Mod-list logo (2026-11-01)

The mod-list logo is the GT6 Modern project's own brand emblem (the gear-and-paw
mark also used as the `gt6-modern` GitHub organisation avatar,
`https://github.com/gt6-modern`). The project owner drew it with DeepSeek's MCP
pixel-drawing tool, so it is project-original artwork and not an imported asset:
it is not a GT6-L asset and not derived from any file under `legacy-reference/`.
D003 ("No GregTech logo asset in initial implementation") therefore stays
satisfied — no GregTech logo and no `LICENSE.logos` (CC BY-NC 4.0) derivative
enters the tree.

- `neoforge/src/main/resources/logo.png` — the owner-drawn artwork with one
  deterministic modification: the border-connected pure-white background
  (122,012 of the 122,104 white pixels) is cleared to alpha 0 so the icon has a
  transparent background. No pixel colour changes, no resize, no resampling; the
  92 white pixels enclosed by the artwork are left opaque. 512×512 RGBA,
  6,956 bytes, SHA-256
  `209C3E4F1940659A6CB61336512B644CA7C23ED710A78FD11E9D8A46E65DBF02`.
  The pre-transparency export was 12,766 bytes, SHA-256
  `D701CF2AD78CAD09386403B835DA1CAD70BC0C163EBEFF4F3500AD8EE8CA8E2A`.
- Referenced from the generated mod metadata as `[[mods]] logoFile="logo.png"`
  in `neoforge/src/main/templates/META-INF/neoforge.mods.toml`, so NeoForge
  resolves the image from the packaged jar root.
- License: project branding shipped with this repository; no third-party terms
  attach, and no row is needed in the import table below because nothing is
  derived from an external project.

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
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/machines/tools/mortar/colored/*.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/machines/tools/mortar/colored/{bottom,insides,sides,top,middleside}.png` and `assets/gregapi/textures/blocks/overlays/characters/nei.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Ten deterministic non-logo derivatives: four body textures multiply the source masks by Ceramic, five pestle textures multiply `middleside` by the fixed Steel/Netherite/Sapphire/Diamond/Amethyst style colors, and the recipe-corner texture multiplies `nei.png` by `CA_YELLOW_255`; transparent legacy overlays are not imported. | P12-E04 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/material_family/*/{blocksolid,blocksolid_overlay,molten,molten_overlay}.png` and `molten.png.mcmeta`; Mold-used `legacy/stone_hosts/*/smooth.png` and `legacy/standalone/iconsets/{asphalt,cfoam_hardened,clay_blue,clay_brown,clay_red,clay_white,clay_yellow,concrete,mud,turf}.png` | `GregTech6/gregtech6`, matching files under `assets/gregtech/textures/blocks/materialicons/`, `blocks/stones/`, and `blocks/iconsets/` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | 230 non-logo files extracted from the frozen H02 R4 source archive; B00 #396 normalizes only the 39 `molten.png.mcmeta` files from CRLF to LF, preserving animation JSON semantics and all PNG bytes; all other files remain unchanged. E04 includes only the 41 material families' solid/molten forms, all 17 source stone-host smooth surfaces (including Prismarine Light/Dark), and the copied iconset top surfaces reachable by `ToolMoldMesh`, not the full H02 asset tree | E04 Mold surface closure |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/material/metallic/{blockDust,blockGem,blockIngot,blockPlate,blockPlateGem,blockRaw,blockSolid,crateGtDust,crateGtGem,crateGtIngot,crateGtPlate,crateGtPlateGem,crateGtRaw}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/materialicons/METALLIC/<same name>.png` (13 files) | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Thirteen exact unmodified, non-logo copies (P12-H02 C1-first). SHA-256 per file: blockDust `E501EBE6275515C2D125D7331BC45B595FDAB040F999A44A6B8E42EDA811048A`; blockGem `9F8D749322BD723AF4CB036206EACF5CE9F7B04BFCE9374CA8EA9394AB492203`; blockIngot `9807D789BF9E52CFFF431971278FC068B77EA0B866A5299C1AAABB9472AD2F6D`; blockPlate `19B3C8D1576083BD0CC69083D0CD2C02E4706013940D9C648D11DF86B8ED72D0`; blockPlateGem `19B3C8D1576083BD0CC69083D0CD2C02E4706013940D9C648D11DF86B8ED72D0` (byte-identical to blockPlate in the pinned source); blockRaw `DAE8D13D987310EC8F136ABE86BAB74CD02DA2BD0B6E5B92A0EC3B70DCFBFA68`; blockSolid `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`; crateGtDust `48348804354D5EEAB7046EF60B63D1A7481785A09792F37E92E09015BFF414C2`; crateGtGem `83A68CD7FCF41CFC075ACD0663139AA679E5FF600ADDA47A652545AA9445C6DD`; crateGtIngot `DDAFADC45149B5D0BDE567DAFD2FC73A15AC6E515C00D0FEE68BEF271DF9EBA1`; crateGtPlate `6108F31CE3B12A528E8C284488EAB4CFF6DBD3F8BAEC0CCA84F69B10930A591B`; crateGtPlateGem `6108F31CE3B12A528E8C284488EAB4CFF6DBD3F8BAEC0CCA84F69B10930A591B` (byte-identical to crateGtPlate in the pinned source); crateGtRaw `DDD657D29B411EEE6DD4FE915414B2151E87614734D62EC34971B6103F633EC2`. `FormBlockShapeCatalog` maps 19 catalog form blocks to these shapes. | P12-H02 C1-first |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipeline_fluid/{colored,overlay}/{front,back,side}.png` | `GregTech6/gregtech6`, `src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/fluid/{colored,overlay}/{front,back,side}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Six exact unmodified copies; all six visually inspected as non-logo, source/destination SHA-256 equal. Endpoint10061 uses source236–250 colored material plus uncolored overlay and six directional states. | P12-E07 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/{asphalt,cfoam_hardened,concrete,concrete_reinforced,glass_clear}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/{ASPHALT,CFOAM_HARDENED,CONCRETE,CONCRETE_REINFORCED,GLASS_CLEAR}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets` / `COPYING.assets`) | Five exact unmodified, non-logo copies; only destination case/path names are normalized. Source/destination SHA-256 pairs match. | P12-F04 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/stone_hosts/gt.stone.basalt/bricks.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/stones/gt.stone.basalt/BRICKS.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets` / `COPYING.assets`) | Exact unmodified, non-logo copy; destination case is normalized. Source and destination SHA-256 are `C41E08BBE277145A514A32F0371947FCB3760E1BB1C411C69E90C446E54423DF`. | P12-F04 |
| `neoforge/src/generated/resources/assets/gt6modern/textures/block/legacy/grass/{top,side}_{medium,light,dark,normal,yellow,brown}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/GRASSBLOCK_{TOP,SIDE}_{MEDIUM,LIGHT,DARK,NORMAL,YELLOW,BROWN}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets` / `COPYING.assets`) | Twelve exact unmodified, non-logo copies emitted by the dedicated grass asset provider; only destination case/path names are normalized. | P12-F04 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/transport/iconsets/*.png` and their `neoforge/src/main/pxl/block/transport/iconsets/*.pxl` sources | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/{AXLE,AXLE_CLOCKWISE,AXLE_COUNTERCLOCKWISE,AXLE_DOWN,AXLE_HORIZONTAL,AXLE_LEFT,AXLE_RIGHT,AXLE_UP,AXLE_VERTICAL,FIBER_WIRE,FIBER_WIRE_OVERLAY,LOGISTICS_WIRE,LOGISTICS_WIRE_OVERLAY,INSULATION_FULL,CFOAM_FRESH,CFOAM_HARDENED}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Sixteen non-logo iconsets imported into the PXL pipeline (D193 `pxl_import.py`, lowercase modern IDs) and recompiled by texel: the committed PNGs are pixel-identical to the sources (`verifyPxl`, `PXL-PIXEL-LOCK.tsv`). The six animated axle strips keep their `{"animation":{"frametime":2}}` sidecars as `*.png.mcmeta` (PXL v1 carries pixels only). The transport shell models draw ROTATIONAL_AXLE with `axle`, LASER_WIRE with `fiber_wire`, LOGISTICS_WIRE with `logistics_wire` and REDSTONE_WIRE with `insulation_full` (insulated) or the existing `material_family/wire` mask (bare), tinted per entry (#456). | #456 |

## Import policy

P12-E07 Cell textures: the eight `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cell/{colored,overlay}/{sides,top,bottom,insides}.png` files are unmodified copies of `GregTech6/gregtech6` `src/main/resources/assets/gregtech/textures/blocks/machines/tanks/cell/{colored,overlay}/{sides,top,bottom,insides}.png`, pinned at `3703e40308c8c030763fd6297dea8b210d2a77b1`. All eight were visually inspected: no logo or logo derivative. `LICENSE.assets` grants CC0 1.0; only destination paths were normalized. Source geometry/layer use is `MultiTileEntityCell.java:41–67`; material/fluid-dependent rendering is E07-owned, separate from H02 generic forms.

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
8. **Multi-source to one target (N:1).** When one destination is a pixel-exact
   copy of several legacy sources, one record may cover them all, but it must:
   list every source path with its SHA-256; state that pixel equivalence between
   those sources was measured (name the tool and the date); keep each source's
   CC0 attribution and the no-logo conclusion; and lock the destination by
   **alpha-weighted pixel hash** instead of PNG byte hash, saying in the change
   note that the guarantee is pixel- not byte-equality. The hash compares RGBA
   where alpha is non-zero and alpha alone where it is zero (D192: a PXL
   round-trip normalises the RGB under alpha 0 to `00000000`).
9. **Derived artifacts.** Anything produced from a project mask plus a material
   colour must be recorded as `derived`, never as `exact unmodified copy`. The
   record names the mask source (PXL path and the legacy origin of the PNG it
   came from), the tint rule (which `core` field supplies the colour), and
   whether the result is pixel-identical to any legacy original.
10. **Boundary.** Records for `textures/**/legacy/**` stay exactly as they are:
    that directory is a frozen external reference set and takes part in no
    conversion flow (D191).

## Reviewed external localization input (not bundled)

| Intended output | Source project and path | Source revision / verification | License | Decision |
|---|---|---|---|---|
| User-generated external resource pack `assets/gt6modern/lang/zh_cn.json` | TeamNED `gregtech6-chinese-translation`, `lang/oredict/zh_cn.lang` | tag `v6.14.21`, commit `f2cd5fbe52edb14f8e0bc9abc0d8cf21c95a80f8`, SHA-256 `5c95621d5358fa8e0876ed3ef5138aea3676705da78ab1879fcba47e7833eee8` | CC BY-NC-SA 4.0; TeamNED credits Team Amamiya for the original file | T025/D011: source is accepted only as user-supplied migration input; neither it nor migrated values are bundled in the base mod |

The pinned GT6 license files are available under `legacy-reference/`:

- `LICENSE.assets` and `COPYING.assets`: CC0 1.0 default asset terms.
- `LICENSE.logos` and `COPYING.logos`: CC BY-NC 4.0 logo terms.

| `neoforge/src/main/resources/assets/gt6modern/textures/block/world/<block>.png` (27 files) | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/<LEGACY>.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | P12-H02 C1-second, 27 exact unmodified non-logo copies. Per-file mapping and SHA-256:
| asphalt.png | iconsets/ASPHALT.png | | | SHA-256 2B51EC88D0BE3A57588A04D886E5902DCBC8B9DE0AFA70E2EA181BDCBB6925A0 | P12-H02 C1-second |
| cfoam_fresh.png | iconsets/CFOAM_FRESH.png | | | SHA-256 689DF1ADA7318A8D6FD23B9BF735CE6A3968AC6DC5EECF490A466CBF0DB44DA9 | P12-H02 C1-second |
| concrete.png | iconsets/CONCRETE.png | | | SHA-256 FD31A7E446D7A3023AEB304F09BE7B693E97A313440D64BDE42219BE15A26142 | P12-H02 C1-second |
| concrete_reinforced.png | iconsets/CONCRETE_REINFORCED.png | | | SHA-256 F8B1C0E1E829F261910D536B7B12AA50676E94A3F23F26561D9C06937F1D9041 | P12-H02 C1-second |
| sand_magnetite.png | iconsets/SAND_MAGNETITE.png | | | SHA-256 F682445F0738B43321976D746A94F674D6CF96495B490B9D8AD0BE9FBE9BC0CB | P12-H02 C1-second |
| sand_basaltic_mineral.png | iconsets/SAND_BASALT_MAGNETITE.png | | | SHA-256 14BEDCC3D38D5B9DF981995566F1832A1522B6BE1D6B970ADEA848659EF86965 | P12-H02 C1-second |
| sand_granitic_mineral.png | iconsets/SAND_GRANITE_MAGNETITE.png | | | SHA-256 544D1A1C03DF7663BBED35CC22878EA4150B8C61DCD60097FB680CA5E9F30C0F | P12-H02 C1-second |
| rail_booster_adamantium.png | iconsets/RAIL_BOOSTER_ADAMANTIUM.png | | | SHA-256 8DF8B469394ACABF569AC656DBECBE2014CAD33E2BE3670A26BE1498CF087CB1 | P12-H02 C1-second |
| rail_detector_adamantium.png | iconsets/RAIL_DETECTOR_ADAMANTIUM.png | | | SHA-256 E679F38A3A33D699F8CB6197D632B0DCFA34A1480EB2F464D62AE0CFFB392618 | P12-H02 C1-second |
| rail_booster_aluminium.png | iconsets/RAIL_BOOSTER_ALUMINIUM.png | | | SHA-256 B7C39AC4E8051DA1FFEB77435BFBCE821D07B30DA69E5E8DD9C096EA928F7D9F | P12-H02 C1-second |
| rail_detector_aluminium.png | iconsets/RAIL_DETECTOR_ALUMINIUM.png | | | SHA-256 D82D1033EA1F6063AE6CBCBA52AC3639E4A2B94D2F41CD164495DC7D4C50D0B6 | P12-H02 C1-second |
| rail_booster_bronze.png | iconsets/RAIL_BOOSTER_BRONZE.png | | | SHA-256 D3253309CCE2C08A6800467E88D4234BB8751B9C387313FB5993878F7B070C50 | P12-H02 C1-second |
| rail_detector_bronze.png | iconsets/RAIL_DETECTOR_BRONZE.png | | | SHA-256 1C4BC01169E09CD7494E35C1EA697FF1B7991A3A5B9B46C5B5F668DC1E13E97D | P12-H02 C1-second |
| rail_booster_magnalium.png | iconsets/RAIL_BOOSTER_MAGNALIUM.png | | | SHA-256 344F84B99B4BC720B7A4B9AAB11C34C9D51EC2D756FCEFBAD662900079AFD98F | P12-H02 C1-second |
| rail_detector_magnalium.png | iconsets/RAIL_DETECTOR_MAGNALIUM.png | | | SHA-256 92CF18F71819496261C361E3F185E83F6DBBA3F15CA5AFE74D184FCBA6465902 | P12-H02 C1-second |
| rail_booster_stainlesssteel.png | iconsets/RAIL_BOOSTER_STAINLESSSTEEL.png | | | SHA-256 7EE18171CF12B656F7F80111784ECC23DB16E6BB51230333281377C9EEDA6912 | P12-H02 C1-second |
| rail_detector_stainlesssteel.png | iconsets/RAIL_DETECTOR_STAINLESSSTEEL.png | | | SHA-256 DCC965BF529A9ECADA4A2CC2FF9425A7B11E121D09AA928B717437D38D56FAB4 | P12-H02 C1-second |
| rail_booster_steel.png | iconsets/RAIL_BOOSTER_STEEL.png | | | SHA-256 D1F91EEE8FBE26996D15D6B167280911139239C1B82B28FAABB368486130EF71 | P12-H02 C1-second |
| rail_detector_steel.png | iconsets/RAIL_DETECTOR_STEEL.png | | | SHA-256 CA6C26DCCAB597BE2AB46E7B0B1A9CCF2DAB02E3A4BF2724A1CC0B9037ED8952 | P12-H02 C1-second |
| rail_booster_titanium.png | iconsets/RAIL_BOOSTER_TITANIUM.png | | | SHA-256 868CF701948791AEB083E08DAF8569C80E3364C5A6DFBEAE3EBD2DB012C91E46 | P12-H02 C1-second |
| rail_detector_titanium.png | iconsets/RAIL_DETECTOR_TITANIUM.png | | | SHA-256 1FC297C6662BDB1DBE06BE1F929DDB8C5C387AB41C015BD543BAFD5F5ECE4AC0 | P12-H02 C1-second |
| rail_booster_tungsten.png | iconsets/RAIL_BOOSTER_TUNGSTEN.png | | | SHA-256 A55EAEC5238704D22DD61C0E9A524C593D15F39983981F92DEC63D8F8A57EA97 | P12-H02 C1-second |
| rail_detector_tungsten.png | iconsets/RAIL_DETECTOR_TUNGSTEN.png | | | SHA-256 516F7EA770C46C0E09B4BA0DC3265936ED91AFDA606EAB7E8E62A3C7111561A2 | P12-H02 C1-second |
| rail_booster_tungstencarbide.png | iconsets/RAIL_BOOSTER_TUNGSTENCARBIDE.png | | | SHA-256 8BB7683CD23361E35743991356E27E965F7461E1F368EEB22DD8331DDE8C30A1 | P12-H02 C1-second |
| rail_detector_tungstencarbide.png | iconsets/RAIL_DETECTOR_TUNGSTENCARBIDE.png | | | SHA-256 B0F0B4793C88025C49EB8727C5FEEF91A2D9654A5CC3E5885279F272D5773075 | P12-H02 C1-second |
| rail_booster_tungstensteel.png | iconsets/RAIL_BOOSTER_TUNGSTENSTEEL.png | | | SHA-256 586E4647895B9992B2FD5D20ECFD61B7D6C49DA644832B16EDC5C21DBF5BC8E8 | P12-H02 C1-second |
| rail_detector_tungstensteel.png | iconsets/RAIL_DETECTOR_TUNGSTENSTEEL.png | | | SHA-256 0C74F27F80D3521DB815185528DF237BCA008A6781B421ED7B5534F56ED064BC | P12-H02 C1-second |
| rail_straight_adamantium.png | iconsets/RAIL_STRAIGHT_ADAMANTIUM.png | | | SHA-256 35B8EFCE537C3795D33D58C49FE87F7B472538733C6A96B6B31869E989BB0D67 | P12-H02 import; B10 D210 |
| rail_straight_aluminium.png | iconsets/RAIL_STRAIGHT_ALUMINIUM.png | | | SHA-256 33A97416EAFE590B43FFAFE78AA0AE7123EDBED2206E21D37ED3B2FD5C556748 | P12-H02 import; B10 D210 |
| rail_straight_bronze.png | iconsets/RAIL_STRAIGHT_BRONZE.png | | | SHA-256 3A4279AB11802C3D72F03AC6C47B5B3EE4A57F7D685CD3046334ED3CF3C86DDE | P12-H02 import; B10 D210 |
| rail_straight_magnalium.png | iconsets/RAIL_STRAIGHT_MAGNALIUM.png | | | SHA-256 747F2F3D383EA076429F6BE6728D146B5C0C558B098A59332DB582F6BA73D3CD | P12-H02 import; B10 D210 |
| rail_straight_stainlesssteel.png | iconsets/RAIL_STRAIGHT_STAINLESSSTEEL.png | | | SHA-256 9737929E255F64E847ABF61A008D444F2352C2E9C1EFA7C5881E5DD2BB2A3C9E | P12-H02 import; B10 D210 |
| rail_straight_steel.png | iconsets/RAIL_STRAIGHT_STEEL.png | | | SHA-256 2330A6D58D3ACC14A50B14D0C97BA5C8718C3FAC85D3391E5ED1A80F01ABFFC7 | P12-H02 import; B10 D210 |
| rail_straight_titanium.png | iconsets/RAIL_STRAIGHT_TITANIUM.png | | | SHA-256 5D99C1527B30102A3CFEBD3BA4CD419411C645874E6908E4B75B6071C283ADB5 | P12-H02 import; B10 D210 |
| rail_straight_tungsten.png | iconsets/RAIL_STRAIGHT_TUNGSTEN.png | | | SHA-256 E42F9BFC4CC65D5DE8CB9B14634A371661F85DAF3656614FD9F7C26CA2498B58 | P12-H02 import; B10 D210 |
| rail_straight_tungstencarbide.png | iconsets/RAIL_STRAIGHT_TUNGSTENCARBIDE.png | | | SHA-256 4AE5B3AD167DC844429A02DBEA4F0B827DD2966001D50569ADFA7BE2489397AE | P12-H02 import; B10 D210 |
| rail_straight_tungstensteel.png | iconsets/RAIL_STRAIGHT_TUNGSTENSTEEL.png | | | SHA-256 60FB2BF52F8CC92732D5C2DA339973E805BC617F4A414A3DC3BAACC882984262 | P12-H02 import; B10 D210 |

## P12-H02 complete material/standalone/fluid import — directory aggregation (2026-09-11 follow-up)

Pinned source revision: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`
(verified read-only: the `Y:/repo/legacy-reference` checkout HEAD equals this
commit). Path bases: in the table, legacy source paths are relative to the legacy
repository's `src/main/resources`, and every modern destination path is relative
to `neoforge/src/main/resources/assets/gt6modern`.

License status (B1 full screening CLOSED, 2026-09-11; hash basis corrected
2026-09-27): the full 13,853-file added-asset set of this branch (13,591 png +
262 mcmeta) has been enumerated, SHA-256 hashed and classified path-by-path
against the pinned legacy source `3703e403` (procedure and per-file results in
`docs/archive/reports/data/P12-H02-ASSET-SHA256.tsv`, manifest aggregate SHA-256
`24B60D905BDCFB5F243806B7A6076DE2F15A8B08CEEE98F2606CB88105D8F48D`). The
`sha256` column locks the **committed blob** (`git cat-file blob HEAD:<path>`),
not the local working copy: `.mcmeta` matches `text=auto`, so a CRLF checkout
differs from the bytes git stores, and the earlier manifest had recorded those
working-copy bytes for all 262 mcmeta rows. Result: **IDENTICAL 13,838 /
WHITESPACE_NORMALIZED_MCMETA 15 / project-original 0 / MODIFIED 0**; the 15 are
`.mcmeta` files whose parsed JSON is semantically identical and differ only in
whitespace (carried by the `class` column itself). The per-path
logo/derivative screen found **0** logo-keyword paths and no anomalous PNG
dimension bursts. Every row below is therefore asserted CC0 1.0
(`LICENSE.assets` / `COPYING.assets`), non-logo, at file granularity; no
`LICENSE.logos` (CC BY-NC 4.0) file was imported.

The rows corrected in the S8/S5+S6 sections below record the committed blob bytes
as well; for those files a CRLF working copy hashes to `95F5FF49…` and is not the
recorded value.

This is a directory-level aggregation. AGENTS.md does **not** explicitly
authorize directory-level aggregation; this PR's reviewer permitted it for this
import on the condition that every file in a directory share one
source/revision/license. As of the 2026-09-11 B1 closure this aggregation is
backed by a complete per-file manifest
(`docs/archive/reports/data/P12-H02-ASSET-SHA256.tsv`): every one of the 13,853 added
files was hashed, matched to exactly one legacy path and classified, so the
condition "every file in a directory shares one source/revision/license" is now
verified at file granularity.

| Destination directory (under `neoforge/src/main/resources/assets/gt6modern`) | Legacy source directory (3703e403, under legacy `src/main/resources`) | Dest/source count | Case & rename rule | Evidence | License / logo boundary |
|---|---|---|---|---|---|
| `textures/item/material_family/<set>/` (41 sets) | `assets/gregtech/textures/items/materialicons/<SET>/` | 210/set | `<SET>` uppercased → lowercase `<set>`; leaf file names are unified-lowercased with **no** word splitting (`dustSmall`→`dustsmall`, `dustTiny`→`dusttiny`, `crushedPurified`→`crushedpurified`); `_OVERLAY`→`_overlay` | legacy listing shows exactly the 41 uppercase set dirs; `StarterMaterialTextureCatalog.legacyTextureName`/`itemTexture`; `MaterialFormVisuals`; root `git ls-tree` check `METALLIC/dustSmall.png`→`metallic/dustsmall.png` (overlay only lowercased). The pre-existing three-family (`metallic`/`copper`/`shiny`) SHA-256 locks are **not** proof of this 41-family mapping | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |
| `textures/block/material_family/<set>/` | `assets/gregtech/textures/blocks/materialicons/<SET>/` | per-file verified (B1 closure) | same `<SET>` lowercase rule; ore-mask leaf names unified-lowercased with no splitting | legacy listing shows the same 41 set dirs; `StarterMaterialTextureCatalog.oreTexture`; 3 masks already recorded above (T110/D058) | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |
| `textures/item/legacy/standalone/gt.multiitem.<class>/` | `assets/gregtech/textures/items/gt.multiitem.<class>/` | technological 322/330, food 271/272, bottles 218/221; books/cans verified (B1 closure) | directory name unchanged; leaf names are decimal metadata IDs | `StandaloneMetaItemTextures.base` class→dir map (Loader_Items.java:41-46) | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |
| `textures/block/legacy/standalone/iconsets/` | `assets/gregtech/textures/blocks/iconsets/` | 324/399 | leaf file names lowercased only | `StandaloneBlockVisuals.icon()` (`.toLowerCase(Locale.ROOT)`); `CompleteStandaloneBlockPresentationTest`, `StandaloneBlockVisualsTest`; CLAY/GLOWTUS rows above | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |
| `textures/block/legacy/standalone/fluids/` and `textures/block/fluid/source/` | `assets/gregtech/textures/blocks/fluids/` | 497/686 | source id preserved; selection is catalog-driven, not a rename | `LegacyFluidPresentationCatalogGenerator.SOURCE_TEXTURES`; INPUT `migration/generated/fluid-catalog.json`; `FluidPresentationCatalog` | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |
| `textures/armor/legacy/hazard_<set>/` and `textures/item/legacy/armor/hazard_<set>/` (6 sets) | `assets/gregtech/textures/armor/hazard_<set>/` and `assets/gregtech/textures/items/armor/hazard_<set>/` | 6 sets ×4 slots | insert `legacy/` segment; legacy `hazard_insects` directory maps one-to-one to the modern `hazard_insects` directory (no rename); slot by ordinal 0..3 | legacy listing shows both `textures/armor/hazard_*` and `textures/items/armor/hazard_*`; `StandaloneMetaItemTextures` (`hazard_insects` class mapping); `CompletePresentationResourcesTest`; `CatalogHazmatArmorItem` maps item path → `textures/armor/legacy/...` | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |
| `textures/item/legacy/tool/iconsets/` | `assets/gregtech/textures/items/iconsets/` | 152/188 | leaf names lowercased only (`_OVERLAY`→`_overlay`); the 36 non-imported source files are `COMPASS_00..31` (32 numeric frames), `RENDERING_ERROR`, `SICKLE` (each with its `_OVERLAY` pair) | legacy `ls-tree` lists 188 source files; dest `ls-tree` lists 152; `StandaloneToolVisuals.Layer.texture` maps `icon:<NAME>`→`item/legacy/tool/iconsets/<name>`(+`_overlay`); the 16 named `COMPASS_N/E/NE/…` frames map to `compass_n/…` (lowercase) | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |
| `textures/block/legacy/stone_hosts/gt.stone.<name>/` (17 dirs) | `assets/gregtech/textures/blocks/stones/gt.stone.<name>/` | 17 dirs / 35 files | directory name preserved (`gt.stone.<name>` unchanged); leaf names lowercased only (`STONE`→`stone`, `SMOOTH`→`smooth`, `BRICKS`→`bricks`); per-dir subset (stone+smooth; basalt adds bricks) | legacy `ls-tree` lists 17 matching `stones/gt.stone.*` dirs; dest `ls-tree` lists 17 dirs / 35 files; `MaterialFormVisuals` (`.../stone`), `CompleteMaterialAppearance` (`.../smooth`) | CC0 1.0 (`LICENSE.assets`); B1 screening closed 2026-09-11, see closure note above |

B1 closure results (2026-09-11, full-set programmatic screening):

- File-level byte identity is now asserted for **all** directories in this
  aggregation, including the full `material_family` sets (8,610 item + 2,880
  block png/mcmeta), the full fluid set (508 png+mcmeta), the iconsets set (311),
  the multiitem sets (1,327 incl. the `randomtools` 9002/9003 subdirectories),
  the hazard armor sets (48) and `stone_hosts` (17). Every added file matched
  exactly one legacy path under the mapping rules of the table above
  (case-folded leaf names; space→underscore for fluid source names). The
  manifest's `legacy_path` column records the **exact pinned-tree casing** of that
  source file (`materialicons/BRICK/blockDust.png`), so a path-based verifier can
  resolve every row on a case-sensitive checkout; only the destination path is
  lowercased.
- Per-path logo/derivative screening: 0 added paths match logo keywords, PNG
  header statistics show only standard 16x16 sprites and their animation strips
  (16x512/320/192/128/64) plus armor atlas sizes, with no anomalous bursts. The
  `MODIFIED` class is empty, so no pixel-level diff investigation was required;
  the only non-byte-identical files are 15 `.mcmeta` whose JSON content is
  semantically identical (whitespace-only difference, now the `class` value
  `WHITESPACE_NORMALIZED_MCMETA`).
- Final classes over all 13,853 files: **IDENTICAL 13,838 /
  WHITESPACE_NORMALIZED_MCMETA 15 / project-original 0 / MODIFIED 0**; 0 logo or
  logo-derivative files. Every row's license conclusion is CC0 1.0 per the pinned
  legacy `LICENSE.assets` / `COPYING.assets`.
- The per-file SHA-256 locks recorded above (T110/D058, T127F/D2, T127G/D087,
  D105, D109, D047, P12-F02) are superseded for these directories by the
  complete manifest above (13,853 data rows + header; columns: path, sha256,
  class, legacy_path, working_dir, legacy_commit — exactly six fields on every
  row, with the normalization status folded into `class`). The manifest is a
  static, script-generated artifact from a documented one-shot procedure
  (enumeration of branch-added png/mcmeta vs `origin/main`; destination bytes
  re-derived per row from the committed blob — raw for `-text` files, CRLF→LF for
  index-lf files — and each derivation asserted by recomputing the git blob
  SHA-1; both-side SHA-256; deterministic path sort); it is not datagen output
  and does not participate in the T120 determinism gates.
- Review finding B1 is closed on this document plus the manifest.

This appendix adds directory-level provenance for the H02 import; it does not
supersede or restate the "Required record format" table above.

## P12-H02 B1 provenance and license screen (2026-09-21)

This closes review finding B1 on path/license and logo-scope grounds using blob
evidence, not visual inspection.

- PR205's initial H02 commit `7db43e2f4` modifies **14,089** texture files
  (13,786 PNG, 303 `.mcmeta`).
- Using the pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1` git tree
  and path mapping, **13,785** of the imported PNGs are byte-identical to their
  corresponding legacy source blobs.
- The only imported file with no direct legacy mapping is the modern-generated
  `block/fluid/source/molten_hsla.png`.
- Every imported source path lies under
  `src/main/resources/assets/gregtech/textures/**`.
- The pinned source tree's explicitly CC BY-NC logo files are only
  `src/main/resources/logos/logo_gt.png`, `logo_gt_gold.png`,
  `logo_gt_platinum.png`, `logo_gt_pumpkin.png`, `logo_gt_silver.png` and
  `logo_gt_white.png`. None of them was imported: the intersection of the
  13,786 imported PNGs with these six logo blobs is **0**, and no H02 source
  path contains a logo.

Conclusion: per the pinned source's path/license boundary and this blob
evidence, B1's license and logo scope is verified. `molten_hsla.png` is a
modern-generated output and is not presented as CC0 source art.

This is a provenance and license/logo-scope verification only. It is **not** a
per-pixel visual acceptance and **not** a user aesthetic acceptance.

The pending-license wording in the earlier 2026-09-11 directory-aggregation
appendix is a historical checkpoint. This 2026-09-21 B1 section supersedes that
status for the current PR head; the earlier evidence and its narrower claims are
retained for audit history.
| `neoforge/src/main/resources/assets/gt6modern/textures/block/material/metallic/{stone,bricks,bricks_chiseled,cobble,bricks_cracked,cobble_mossy,bricks_mossy,smooth,square_bricks}.png` (9 files, C1-third) | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/stones/gt.stone.andesite/<LEGACY>.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | P12-H02 C1-third, nine exact unmodified non-logo copies renamed to lowercase resource paths. Per-file SHA-256:
| stone.png | stones/gt.stone.andesite/STONE.png | | | SHA-256 8F297386F7F2992FDA88E2EE2236A3C36CBAAB475BBCF64397EF447A01426A2D | P12-H02 C1-third |
| bricks.png | stones/gt.stone.andesite/BRICKS.png | | | SHA-256 4C0EB7836DB2423DB08A5F3CC7813E4DD0B5BA23C4D5ED90DCD2B318BB382BB4 | P12-H02 C1-third |
| bricks_chiseled.png | stones/gt.stone.andesite/BRICKS_CHISELED.png | | | SHA-256 8619435F93B5C968F7A063304992E190B73E835FB21FA189F42BFA7ED9C42E0D | P12-H02 C1-third |
| cobble.png | stones/gt.stone.andesite/COBBLE.png | | | SHA-256 B305AA1C2E8556EA2AC4AB5FC7D42D4ABF9E179910DD9F76CCA87035575F2321 | P12-H02 C1-third |
| bricks_cracked.png | stones/gt.stone.andesite/BRICKS_CRACKED.png | | | SHA-256 B4D70ED0082EAA371B4FA844875FA468E509767E58E77E90C9C283FBBAF875C9 | P12-H02 C1-third |
| cobble_mossy.png | stones/gt.stone.andesite/COBBLE_MOSSY.png | | | SHA-256 ABECF45C6D9D1C4BAC56E534F83BF77A5E13FFA639398A96268CEBA6E9FC492A | P12-H02 C1-third |
| bricks_mossy.png | stones/gt.stone.andesite/BRICKS_MOSSY.png | | | SHA-256 F06B9D7E4BD453AEDB8CE235952C7C49EEABF2CAF25E1B950719561AB172A2A6 | P12-H02 C1-third |
| smooth.png | stones/gt.stone.andesite/SMOOTH.png | | | SHA-256 8C7B2100EEDFF1208D9BE30C8382B9A2B69824B541BCCC0310D1DC096C5E4E54 | P12-H02 C1-third |
| square_bricks.png | stones/gt.stone.andesite/SQUARE_BRICKS.png | | | SHA-256 81FD2DB0FE99EE098C05B644D44C4C5EA7F3EED21EC757DCD8D2EF95CDCF4F4F | P12-H02 C1-third |

### P12-H03 S8 batch 1: basic_processing machine textures (2026-09-16)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All 99 files (90 PNG + 9 `.png.mcmeta`) are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays plus the full oven colored/overlay/overlay_active set viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **oven**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `3DA4D0F7D578F6E08102A0B7615160035997D58AFFC26C7D13813B678C4BD7FD`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `3DA4D0F7D578F6E08102A0B7615160035997D58AFFC26C7D13813B678C4BD7FD`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/back.png` SHA-256 `C39ED9A7E4479B8ABCC8CBBD38B10061FB7263B22FC06DC722F7F381A70E194C`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `FB7896FCAF05092C8CE62895B940D779AF1D73B5BF9D6D912F0173E9C8B40E36`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
- **shredder**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/right.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/front.png` SHA-256 `92ABA8F65D8955A5EDDB687E3852D68457409BE2D540983903FE8F17EF6708C8`
  - `overlay/left.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/right.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/front.png` SHA-256 `8592FA60FDC687E7585FF8E900F1C6ADA9798219172296C12E03FD5389973D99`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/right.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
- **lathe**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `406B11E8A6E88D68F1D654C67F20311B5B6D74CE93940183309CA0E8CE0CD155`
  - `overlay/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/front.png` SHA-256 `71134A5929E77C46002534AED767578E250381C981454583759A4BA1E57F9132`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/back.png` SHA-256 `DC93B867CC700A89DAFE3F839456D7F17540BDCBDCEF556F859A77D68CAA2876`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/front.png` SHA-256 `4A47271828ABD1910A30FE4863FDD0C2180A8099AA484672BBD0688934A4EC6C`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
- **squeezer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `0A8C088E175982E0312A0BCE7DE9691E484A32C889807625A6B17F14D3B4732F`
  - `overlay/bottom.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/front.png` SHA-256 `0A8C088E175982E0312A0BCE7DE9691E484A32C889807625A6B17F14D3B4732F`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`
  - `overlay_active/back.png` SHA-256 `F6BECB6367D534231EA687013FB33CB8CB33F2E5E35D0330B5560355E21BAF9F`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/front.png` SHA-256 `15538730EF19A6C9C7C3ACC92E7E1E7B2F94B1A79E89322717685C229D4DD55C`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`
- **centrifuge**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `EAD84C48D61458A3212A36E4EDAE90E7C943A602EB08E65B8812A01A59FA6E44`
  - `overlay/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/front.png` SHA-256 `EAD84C48D61458A3212A36E4EDAE90E7C943A602EB08E65B8812A01A59FA6E44`
  - `overlay/left.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/back.png` SHA-256 `9156860D247361323CAEEBE549543D29AB93548A027AB217B42AC07EC7537C64`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/front.png` SHA-256 `9156860D247361323CAEEBE549543D29AB93548A027AB217B42AC07EC7537C64`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

### P12-H03 S8 batch 2: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All 96 files (90 PNG + 6 `.png.mcmeta`) are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **sifter**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`
  - `overlay_active/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/front.png` SHA-256 `AC514223D8C7ED747C95ADB8F7BA6463F0D5F47D3FCC826CD2F3C1B524783F4D`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`
  - `overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/front.png` SHA-256 `F736601956519D68B411807353CB25A200DB9A190A45E9F5C6C920191F9743BC`
  - `overlay/left.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **buzzsaw**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay_active/front.png` SHA-256 `0AABD7524BC4FB4ECDFA8069EF357C8AC376C43D47996642693C0F94DF6A32A0`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay/front.png` SHA-256 `DD70056A6BF46E71A0BD54E8F27CDF7F31B250E9209D53A7B814983794C6DBBF`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **compressor**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `AE22112BA0DAD5E79278D41A5820DB153F7AF747AA05D4F644A191500183C89E`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/front.png` SHA-256 `487547B15D6A3BFFE7B177C36B8D6F3A6EC8DEEB36B87A77277D53CD0003A1B6`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`
  - `overlay_active/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `0FEA01697877DD0666A1E5A6A7F31292A3DEEDC41D9510B8DFDAE8F7F8E243C1`
  - `overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/front.png` SHA-256 `9B0AF1A60316B9B150A2C793BD3A942674CECFD86EE1CE60D58A81C5AF6AE1D6`
  - `overlay/left.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`
  - `overlay/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **rollingmill**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `7064341F569847D4DF9CF58958A7BF32F38143927CDDF4AE91F9F3520DD62099`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `9E0DD48F29A21E2D07AE3ADFD298D7B3C546C4143169C9F66C6379D2970F70E5`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **rollbender**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `56C49D84EC991ED09EDE5E98A449343962649C439FD69D4B8534CD7CA1E4B731`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `632E9399B653E997B3F4AB6DD5F2F994C7304E3CB88BBB3A2CDE148E773BDE85`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

### P12-H03 S8 batch 3: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **electrolyzer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F88609D5161745BC523C8615353CA2A7A987095DF41DED79C45C2A1BBC238FC4`
  - `overlay_active/bottom.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/front.png` SHA-256 `F88609D5161745BC523C8615353CA2A7A987095DF41DED79C45C2A1BBC238FC4`
  - `overlay_active/left.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `8BCBFA1D89F974AF6657B937204245E0DAEFE1E74D6064BA219AA0A1E46819E4`
  - `overlay/bottom.png` SHA-256 `A5996A6E440F409882CEB15EAD8DD24CC2AD4F3C927BF485DD60F6CBFE824EAC`
  - `overlay/front.png` SHA-256 `8BCBFA1D89F974AF6657B937204245E0DAEFE1E74D6064BA219AA0A1E46819E4`
  - `overlay/left.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **canner**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `63A8F5D73608A55993E669F3B7BACA94EB387E832E00CCDF8DCD4DBB8B972662`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `C022D8C0CDFA583C643AA6E74CBD8F226961F73B3E6C0FDE1117E7AE27C769C6`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **roaster**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `ADA0E127AB40EA6143747EDA8DE39AE20C0187F35097B97959CDEAEF4D0F0F17`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `3A5294601F08BEDDF3B4821D4A3E809A02A2EC054D151F2158335F46046A9B14`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`

- **mixer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/front.png` SHA-256 `6768F06321B8A859A75B8FF5D4DEA3AF4554319808AFD6851873F24567DBF72B`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/front.png` SHA-256 `E3B7E997B352A594DDCD5A73A0B0FF50F6735712543904DDB9F474F7A7AAFC65`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **distillery**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `822B52FC5F647891438AD6467C58F05135946E6272B4E3826CCD9FFA7CE07AB6`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `A36ECCA013DBD36DDC02F10D2CE0EC640030147DDB3C180C299FAC67AD57E4D3`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **extruder**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `43261FE08EEC9BA1516D09286AD5D26A50E29B4530075817A500AE9B3165646D`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `504DB9E8A1D5DC82EABF7A6CE6BF2B1244B5E2DBB35C06ED92E3B036A328130E`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `97A428FC12CB31F4F18114567EC6BA06F33DD73813CBD2D2017B7B66B63A859F`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `8E42C51DB2A77FB0B88D3CA083FFE35B50D4EE9D3B5B947A69774A419E1DD927`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

### P12-H03 S8 batch 4: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **loom**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/right.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/front.png` SHA-256 `850CD2FAC9A63FBE5E9AB456DCE0CE8D156297D418BCE80A1E33BBE9D75C57AA`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/right.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/front.png` SHA-256 `B9D1E9A90E616889F453588DADCE7589B3A207700E250BA4CD53CCCE1BA28295`
  - `overlay/left.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/right.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **polarizer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4374B8878BE1A5123B3DCC1913B8F205AC55EAAD0CEC1AD4C4D985860964AB8A`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `7A7912F78A307D4A3289301921DAF5B9945492003ECB96172B39C17F55AEFD0E`
  - `overlay_active/front.png` SHA-256 `290CCB133626F461A0916B514E90699A52AD3EC1A88DB2EEDF22DCADC34E07B7`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `7A7912F78A307D4A3289301921DAF5B9945492003ECB96172B39C17F55AEFD0E`
  - `overlay/back.png` SHA-256 `0176012015630A4CBA30CA8FBE37E00C7B58AD0747744BD534098FE7BE651B41`
  - `overlay/bottom.png` SHA-256 `9D1ED891613DA7DCA3FB145856022E674CF514B75508DD1D2877D5619F60DF00`
  - `overlay/front.png` SHA-256 `4C3B1D779ED1595118753B8577E3E221A818ED6DC6AA78570907423FE9618C82`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `9D1ED891613DA7DCA3FB145856022E674CF514B75508DD1D2877D5619F60DF00`

- **press**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `A432DB20A26F0F106E7E9F1E58B554F7153A31BB666176D41F55085161F000E7`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `F213AD6EC4AD8E5C19526EAC4EF5C3F3AEA7ADF93BAE3C46C49F1C282B65C9FA`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`
  - `overlay/back.png` SHA-256 `0F36ACAA757A9C82B7960F88E7A905DC45364121959B44FFAD534B8848FBCCC5`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `0F36ACAA757A9C82B7960F88E7A905DC45364121959B44FFAD534B8848FBCCC5`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `79587C544B954621E675E9DA925D6F5BF9BCACFD7A2A4C6BBAB7C8933B75DF09`

- **smelter**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `CDB04D85E41D69CB96D7F77177188323A9EBE888E8C8C83A5AAE602BF660A7CB`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `0A788A82FEDB6D6C67D82A5252435722D3A8C52BA5FE0758BAC7A58D3DA0379C`
  - `overlay_active/left.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `87FDE83E027FE8BA50D290EDC9CBB33E5675859003A6441B04105740EC6E4CE4`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `60FEF49FB5C540732ED7153FAB55864AD8756954DDAEEE1051B6209E739785A8`
  - `overlay/left.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **crystallisationcrucible**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `E3C9E1C3B7EF7140F971181D7223F2F2E98A08AA3CEB057B711F0C24B85E8E45`
  - `overlay_active/front.png.mcmeta` SHA-256 `FB25E96AA4BDCFD32A479C24E9EBAE330A16DEDE8975CED206F6AAFD63B0C08A`
  - `overlay_active/left.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `D2B596DBA1502B192D1E95D1262A07B34BE7C69B8424D7583BD8871CF343C6B2`
  - `overlay/left.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

### P12-H03 S8 batch 5: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **injector**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `169ECFF4F6D99EFD2CF7B09C0E9863D14AE6A54D6F617747E5425EFCEAEC083F`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `5C5D47FAF0DB18F601593EDD816473AF93C1EF393D4050AADD862232E0E542A4`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **printer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `ECCD9726393B6CAAF269136D38D254D57ABF9E3D87BF6C9D5B5B8D38286DCA28`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `9EBD539B4D43C116A646EA3DBB23D16CBCC9732E4F1A45E69A5220CA1C31F86B`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **scannervisuals**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `189ADA16C41EF4B0AAC10780781CAAB548525F9C610D4363FE9AD0ACC30A18C8`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `1B216032FD1F9B12701267D3D97EE5E9A67CF96DCF168B4D852E248158C5D6E8`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **sluice**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `A33D6B27547D2A2BE795344D94FC087104F347CE25E870EB832042CAA0B2FBCC`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `60CE5980750A50278BFC3BFE0B806D8D386B7673FC16F55DB58679AA56841AB8`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **magneticseparator**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `9CD75CD8899B06CF84280C540D01EE9A613E67225D7FDF3EBD5B92E76DC17CCE`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/front.png` SHA-256 `C4DF135E6833A2DAAB69D1937AD7234404D4677BE573526D91BCA0331366BE60`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `7A7912F78A307D4A3289301921DAF5B9945492003ECB96172B39C17F55AEFD0E`
  - `overlay/back.png` SHA-256 `30A2EA6089A467C57B658AEDFA63645F51ABD7C8B72B7A81F50F469DA04BDD77`
  - `overlay/bottom.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/front.png` SHA-256 `3DCEE6A037FB482DF1610DDD8DC825FE960FF22979693F4C23940F5857F2B523`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `9D1ED891613DA7DCA3FB145856022E674CF514B75508DD1D2877D5619F60DF00`

### P12-H03 S8 batch 6: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **dryer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `BCBDD663B5FE66EA453245F93A89F7987066B42185D43D602DD738F303D83EE3`
  - `overlay_active/front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `5B17E8425CCCDEC0932990C7A31DB6EF1A7D4AE96B6905ED1CA268D2CFB54A5F`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`

- **laserengraver**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `A26B42F5D50710F875CD21D9E3741CC0E665D9DC209B05A82D19A083074AC319`
  - `overlay_active/back.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `A26B42F5D50710F875CD21D9E3741CC0E665D9DC209B05A82D19A083074AC319`
  - `overlay_active/front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `0FE48976578FE023B4AD2EC97D7839EBF3BB53825AD67C5E6CE376462C371112`
  - `overlay/back.png` SHA-256 `3E4A34A54C821D824BAF6298A040C9F467531F1AFE28B586A45A7D6B57D21FE6`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `3E4A34A54C821D824BAF6298A040C9F467531F1AFE28B586A45A7D6B57D21FE6`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `8782F3171417FE0BD61A410129EE779B9DF26FF796E530BEEA7502AFE01F1E06`

- **laserwelder**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F9D6208BD34C2C6D2EF5B1F5265C4D6D51869D55AE388D3E6E43970473A08E8F`
  - `overlay_active/back.png.mcmeta` SHA-256 `F00B4A27B6337E2FFF045570AF39980C442A91565F67EAA5560436782ACCB6DC`
  - `overlay_active/bottom.png` SHA-256 `0A0DC27B8B2CA156E1657943B1F08C1BC1E3F6D89D8082C9369D37C8B5073F69`
  - `overlay_active/front.png` SHA-256 `701CA41F62ADBC00D613E2ADEB466F71DED55E485A0822A6519125062ADA158A`
  - `overlay_active/front.png.mcmeta` SHA-256 `F00B4A27B6337E2FFF045570AF39980C442A91565F67EAA5560436782ACCB6DC`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `0FE48976578FE023B4AD2EC97D7839EBF3BB53825AD67C5E6CE376462C371112`
  - `overlay/back.png` SHA-256 `BF7BEDCE93A8CA520C5F83C83A8900A773CADB0422996890B6C89F373C7A0067`
  - `overlay/bottom.png` SHA-256 `0A0DC27B8B2CA156E1657943B1F08C1BC1E3F6D89D8082C9369D37C8B5073F69`
  - `overlay/front.png` SHA-256 `450A643226E07EEB6F7A064EAFEF5B3568960BB904BDE4BCFF226CA82ED2BDBB`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `8782F3171417FE0BD61A410129EE779B9DF26FF796E530BEEA7502AFE01F1E06`

- **autocrafter**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `3BDAB456CDCE44BE057CB482DE12AF150DAFCE29ECAD787BD6E151D0883777C2`
  - `overlay_active/back.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/bottom.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/front.png` SHA-256 `6E9318EE3C0255EEBF9052C5F5AC50E16F07DE7CEEC75A7E3CDB7E4851286A11`
  - `overlay_active/front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay/back.png` SHA-256 `93F4541BA807B83C86CB81C7F4D57AAE168972FBE5A214728BAAA7741EF73145`
  - `overlay/bottom.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/front.png` SHA-256 `8AAA2B66091F6D1EB6EC68461B491CBAEDE5DD6C3C336C5E20577B98D910B670`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`

- **electricmixer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/bottom.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/front.png` SHA-256 `6768F06321B8A859A75B8FF5D4DEA3AF4554319808AFD6851873F24567DBF72B`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/bottom.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/front.png` SHA-256 `E3B7E997B352A594DDCD5A73A0B0FF50F6735712543904DDB9F474F7A7AAFC65`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

### P12-H03 S8 batch 7: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **electricloom**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/front.png` SHA-256 `850CD2FAC9A63FBE5E9AB456DCE0CE8D156297D418BCE80A1E33BBE9D75C57AA`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/right.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/front.png` SHA-256 `B9D1E9A90E616889F453588DADCE7589B3A207700E250BA4CD53CCCE1BA28295`
  - `overlay/left.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/right.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **electricsifter**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/front.png` SHA-256 `AC514223D8C7ED747C95ADB8F7BA6463F0D5F47D3FCC826CD2F3C1B524783F4D`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/front.png` SHA-256 `F736601956519D68B411807353CB25A200DB9A190A45E9F5C6C920191F9743BC`
  - `overlay/left.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **slicer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `CF7F28A602F16FB6292E291D6168DFD85FC4B6B9CD1CEE65D18C507EC0B0D233`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `ABA1F2A2EF3C67201705A1FC54EAF1144313C115C2D5AD6EFD1A133C1AF85EEE`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **laminator**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `55313A0E7956EB9CBF091C289191D5BEA6FD88D6D890A20CDB477C83757E9A36`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `D92CEB58D2342320D761769866D13819EC48C937092E28356C34D34E2A7A4E12`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `D19CCA79159163439443EDEC4CB3EA4264583A2FD8D9A075F869A74A5BF38A05`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `03DE835202FE87F351B9B325B3F88FC5D884A74C5F3FB3852725B7A070D4E235`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **massfab**
  - `colored/back.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/bottom.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/front.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/left.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/right.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/top.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `overlay_active/back.png` SHA-256 `8AA1E3925D65FD057270593E8F56B445EBB8287F872FE12F743C695A28AAE8DB`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `2EFD0B5FC366DDCFAF89231730E01571CCF91DFCFC0FCA8B8749B8483B656C50`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `D1152F690913D11BC286FEC25B44A44CF4CE38DED8C72C3DA2B404F353EBDBEB`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `1533E6E9610E98ED2BA9163B39D6370BE0C97EEE9808BE971ABD8103665D78BE`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

### P12-H03 S8 batch 8: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **scannermolecular**
  - `colored/back.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/bottom.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/front.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/left.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/right.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/top.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `overlay_active/back.png` SHA-256 `8AA1E3925D65FD057270593E8F56B445EBB8287F872FE12F743C695A28AAE8DB`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `FDD80A6A847FFD6BA74F1CFA3556B6481D2FD2A754E9EDCA0FFC203A3988F1A7`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `D1152F690913D11BC286FEC25B44A44CF4CE38DED8C72C3DA2B404F353EBDBEB`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `8D007159A7FD52242635FC9BE0086B57477386BB9AC4360C2B40617F0CE851F3`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **replicator**
  - `colored/back.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/bottom.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/front.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/left.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/right.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/top.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `overlay_active/back.png` SHA-256 `8AA1E3925D65FD057270593E8F56B445EBB8287F872FE12F743C695A28AAE8DB`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `E7D764C6722B0230AECFF5D84CFA8361F9D295336565391F721F571D7DA10CF8`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `D1152F690913D11BC286FEC25B44A44CF4CE38DED8C72C3DA2B404F353EBDBEB`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `7E104008BD35B377838D1CF1B6422A110A395EA3DFE07ED3CB8CAFDF21859C88`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **nanofab**
  - `colored/back.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/bottom.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/front.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/left.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/right.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `colored/top.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `B397596E8923A64E758A779C575FB0945D3295DCD03EBCA0A763817606353DB0`
  - `overlay_active/front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `947F554DFDB6438B929726174288A996DCC5485C87BF7B6C9CDCED7D690B0488`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **catalyticcracker**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay_active/front.png` SHA-256 `A3C4F8D61AB73789EFF7387A695F08A91729C0E9DE5003C538AD975CF95FC984`
  - `overlay_active/left.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay_active/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `42A16C5EEFDDF77B087D360C15A34DF6359C5F389980AC9C2E6D0D4465978B11`
  - `overlay/left.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **steamcracker**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay_active/front.png` SHA-256 `9677F01140EA09FC374E7D8DB17D015C49A1B0A629A5B33D9C7F4169CCD71039`
  - `overlay_active/left.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay_active/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `9D00A65A7FA1335F6A531A3C1F29AC5F0BFB6F6C85DB9A224597F6FA7AD6DFAA`
  - `overlay/left.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **lightning**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `0E4B33C8F1BDF0EA2DA6CDFEA2E4DD8006DB9F91C41AF1DDFA75F1244AEC9F1F`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `78BB18080B44C41A1F6DE0ECCBB110CE2A4959DCEDFD728C33AFAA3025BAC069`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

### P12-H03 S8 batch 9: basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active).

- **sander**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `overlay_active/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `240E2B8166558A780AD36AB7FB21078856681F218FA9890D0FF0F0A5A2E5ACB3`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `1FAA7A79574DE4F315FEC8F764CB0DA2946D469AC59407D766A9EE84D0C85792`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`

- **burnmixer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/front.png` SHA-256 `6838A2C7E4AF482C7F6FE5BB716169DBA7E30A727B2B2C5B1F2508EBBE6C7DB2`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/front.png` SHA-256 `E6FAD8D9272518BA9D22AB05985954AE44A18671ECAD5226288D310F860909C8`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **plantalyzer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `162FA3C071183C7F37B3C76E8E9D60144548CA7B090665334A3D0B0598CE42E5`
  - `overlay_active/bottom.png` SHA-256 `B0216B93095885D2F9366ED7B2942A6B266769750576EF912E794DB6CFE9225E`
  - `overlay_active/front.png` SHA-256 `EB7B500D0BEEFD9C143DB3242E485D9939A7C1B4C2DBD9D3BB3BD5CF4610B697`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `465244F8043C67B2B7649EE665BACC196E633B84CD0B8A3E984B47C023B72CAB`
  - `overlay_active/right.png` SHA-256 `4E044A132575F4C8C618BB28FE4B3E14C6F8DEB0B7EBB7574D9FFBD06DCE27E0`
  - `overlay_active/top.png` SHA-256 `C8B55DF2525BFF5559A4E54090F1A886ED18890191C1C4EAC012B5E990BDDCB9`
  - `overlay/back.png` SHA-256 `6F81204CB604B141DC4DC71267E918CCBB424E55AC8877848C971C4416777BAE`
  - `overlay/bottom.png` SHA-256 `2C23A7B5CB98FF7EBC4E83946A39F35A48F0D57DEB531660AF73D3CF5636C18D`
  - `overlay/front.png` SHA-256 `62B2390C4DBA8A1E627EED397836DAD4CB05A8D261094DBA17A4BBE0766A2818`
  - `overlay/left.png` SHA-256 `0E80BBC63CDD37CF55742784232A0F6F9E6FDD2AE1CED3AFC5CC8B56004CD8CE`
  - `overlay/right.png` SHA-256 `57A1F1F9A51D3739C53EE24ABF3E4F23EFE70239CCCF765D2EA656ACD5B2042E`
  - `overlay/top.png` SHA-256 `C6E08C2C22A3EE285F9CF480716BAB3506048CFB2E7502CC6F5D4F230BF6FB27`


- **debarker**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `623C5FAEC832B440BF296675F75F0880A8C2A9D9BA7AF5F549D64AD5801F58BE`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `DC54581EA2F0BDE8F65043AEA97F9BEE93B603C3E8D10E8C3D0CFDC6AF1EB20B`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`

- **freezer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `10A0C3C388E8B0E5AA31518241F93BFAA88F35DD33D56BEC479441C1F72F4EA2`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `7D0D51AB614BBC68C46893CDCA6BB4ECFDCC80313438490D7B57C91E03B5CEEA`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `89DAD9467B8EA901E6C92C5571288688C175A161AC1607DB5FF31F8F642886E6`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `52A78702D26BF46305E385FDE7F09F96764C58D978D53F5105D05CF9C39BD239`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

### P12-H03 S8 batch 10 (final): basic_processing machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/<family>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: `Loader_MultiTileEntities.java` `NBT_TEXTURE` per registration; layer mapping `MultiTileEntityBasicMachine.java:177-197` (`colored` base, `overlay` idle, `overlay_active` running). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/<family>/<set>/<face>.png`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: per-family front overlays viewed - machine surfaces only, no logo or logo derivative. The legacy `overlay_running` third layer and its `.mcmeta` are intentionally not imported (D145 exposes exactly two states, idle/active). Covers catalog ids 243/247 basic_processing rows; the remaining 4 (crusher 20021-20024) keep the T111 dedicated crusher visual family by design.

- **cryomixer**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/bottom.png` SHA-256 `70791CF6419487DB45BAFD43B953C0243F79BDAFC674757AEBC80E94558E4120`
  - `overlay_active/front.png` SHA-256 `AC26AC8597CD8B660F1C1A4C1FB6027F7894DDAD2B6705B6F7AC466D3DD5E51C`
  - `overlay_active/front.png.mcmeta` SHA-256 `8EC147B373AA21E7D3639246EEF81E83D9C64E6377CB8E7D67BE2B38C882046B`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/bottom.png` SHA-256 `3C384CDEDFF07EED12606760667A66BB7967B88585A9A6DAE645F049BD11D63A`
  - `overlay/front.png` SHA-256 `E3B7E997B352A594DDCD5A73A0B0FF50F6735712543904DDB9F474F7A7AAFC65`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **boxinator**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F9D42DABF8F30C2765BDEC1C537C3AF776866571A47C4127D135CE1E26B14B3A`
  - `overlay_active/back.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/bottom.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/front.png` SHA-256 `A1D2FE2F8F6A54170273F528C61D87B382A6E74D210AE84C4656BC6BA35988B2`
  - `overlay_active/front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `BF90121BB6643004C875395CB65A6ECB197D87572E7CB7F346E5CEAFCA484261`
  - `overlay/bottom.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/front.png` SHA-256 `FE463FFA2D5E66EB332947AEFED35E6780BE4DC6A826767999AA5A8969CE2E3C`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **unboxinator**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `10EC8162796407095BCF4E927846AAA500FF28F454B9ACA99E26D7FD968C1F6D`
  - `overlay_active/back.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/bottom.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/front.png` SHA-256 `52CC67D58A3AAED106688DEA8E8EC654B26BD97DD0811716BDD7C62F764E526D`
  - `overlay_active/front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `00199D3A713F6648C20F3C959D29FF2B5F0D301E77C33067D05B05CFC2E39ADF`
  - `overlay/bottom.png` SHA-256 `A326D5E7732ED7297A4DEF6B1AF9A7F5E2A6DA035DAB62D3A7E38B7C1A46A482`
  - `overlay/front.png` SHA-256 `ABC438E7CA9B51B6828663BF1D235FC607D5089894CBCEFEC1EE245B7DDAF502`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **coagulator**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/front.png` SHA-256 `6DA5578550743A70D0EBAFAFE6AE0C724044279AB81561862753F4CF4E719F7B`
  - `overlay_active/left.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/top.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`
  - `overlay/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/front.png` SHA-256 `0F6D361A6B66B4DBAFF6DF4BD7A5A65C3E204D9235538A51BEB2E506E760FA12`
  - `overlay/left.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/right.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/top.png` SHA-256 `DAC044163234CAE423B53E0EE51E070BE6F80F70AE0668298991A0049F305E53`

- **generifier**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `DE47150A44CFF492100BCB2D6AA049B5BA2F77CE596646A751C2221417AA8DE9`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `D64A5931C2E297FF3F2785A3B37AE7810CAF663610F79657D1516703DBF9EB23`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `0A4AA17FF1BEAC7006DCF7288E2BF2A73ABDE78129385BD80F6C3AA894830138`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `2460E3BBDE3BBA371A837A365DB398F4FB45823379A67492DE61C944D1015BFE`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **bath**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `17E00F468C5E38AF3858AEE913AC3A3A3B65F1ECEB88BE8951634DD057EAB9CB`
  - `overlay_active/back.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/front.png` SHA-256 `17E00F468C5E38AF3858AEE913AC3A3A3B65F1ECEB88BE8951634DD057EAB9CB`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/back.png` SHA-256 `D2B596DBA1502B192D1E95D1262A07B34BE7C69B8424D7583BD8871CF343C6B2`
  - `overlay/bottom.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/front.png` SHA-256 `D2B596DBA1502B192D1E95D1262A07B34BE7C69B8424D7583BD8871CF343C6B2`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`

- **fermenter**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `50AE21CC55BB59D42E06916BC436963752E8D4361C3E633C01C746C70D335182`
  - `overlay_active/front.png.mcmeta` SHA-256 `FB25E96AA4BDCFD32A479C24E9EBAE330A16DEDE8975CED206F6AAFD63B0C08A`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/back.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `84A56AD8D11073E8B9BA18ECFBF32F8081F081269D78992FDE7B4947CFE705A7`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`

- **autoclave**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay_active/bottom.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay_active/front.png` SHA-256 `118A04E8AFC9F009B1E983AEB02AE9DA30261CCBFCB076F9976DB96BAD0C8C3C`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `F44EAECF74644CDD03D37FCA05ABE06C76D88769A5BD419D27BC4CE9F4885F1C`
  - `overlay/bottom.png` SHA-256 `BD7C41E71DD8AB1B5FC83460AF850E53AE1E7E29C48AD376F458484D1DE6A00F`
  - `overlay/front.png` SHA-256 `CE1F88C036D82139A6BE18EC23328AB7F6193DC464E808E05E26FED0348ED768`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **melter**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `CDB04D85E41D69CB96D7F77177188323A9EBE888E8C8C83A5AAE602BF660A7CB`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `0A788A82FEDB6D6C67D82A5252435722D3A8C52BA5FE0758BAC7A58D3DA0379C`
  - `overlay_active/left.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/back.png` SHA-256 `87FDE83E027FE8BA50D290EDC9CBB33E5675859003A6441B04105740EC6E4CE4`
  - `overlay/bottom.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `overlay/front.png` SHA-256 `60FEF49FB5C540732ED7153FAB55864AD8756954DDAEEE1051B6209E739785A8`
  - `overlay/left.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/right.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

- **rollformer**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `7064341F569847D4DF9CF58958A7BF32F38143927CDDF4AE91F9F3520DD62099`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `9E0DD48F29A21E2D07AE3ADFD298D7B3C546C4143169C9F66C6379D2970F70E5`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **clustermill**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `6F9D9C2E4BCF04D431340E59ABAB62BEE6675C8D319402B177D670CE1C985480`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `75A3C5DF197DD1DCF35CE294F538B04AEB4290E2EB8AFC4C793C7400331CA626`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

- **wiremill**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `F9305532114258B139E50D87F4A7252C9FDEF5D93093C29BC57D67CC2AD58115`
  - `overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `overlay_active/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `12172025F9F74EF92AC3DE2B46AF0BDFB60024700AD3FE55602CEB1B85E8CA25`
  - `overlay/left.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`
  - `overlay/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`

### P12-H03 S4 batch 1: energy-domain machine textures (2026-09-17)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/<dir>/...`. License: source default CC0 1.0 (`LICENSE.assets`, non-logo machine surfaces). Texture anchor: per-class `Textures.BlockIcons.CustomIcon("machines/<dir>/...")` calls (these classes do not take `NBT_TEXTURE`; loader registrations inspected in `Loader_MultiTileEntities.java:721-1000`): `MultiTileEntityTransformerElectric`, `MultiTileEntityLongDistanceTransformer`, `MultiTileEntityMagnetElectric`. Layer mapping: class `getTexture2` front/back/side index (facing, opposite, other) with `colored` base + `overlay` idle + `overlay_active` running. Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/<dir>/...`. All files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Visual inspection: family front overlays viewed - machine surfaces only (transformer coil panel, magnet S-pole), no logo or logo derivative. Intentionally not imported: `overlay_blinking` (transformers, batteries, ZPM dechargers) and `overlay_unloaded` (long-distance transformer) - D145 exposes exactly two states (idle/active), same precedent as the S8 `overlay_running` omission. Covers 19 catalog rows: transformer_electric 10040-10048, longdistancetransformer_electric 10064-10068, magnet_electric 10031-10035.

- **transformers/transformer_electric**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `D6EDA0DDA3878355B762C6B60356A5B1EB6746079822A282963C1285921E71A3`
  - `overlay/front.png` SHA-256 `5C728EC16E0F33FD41D656F32D8F697D9622E324666E909D37ED0AF386530594`
  - `overlay/side.png` SHA-256 `48B6811EF825B2BE50DCBDA29EF5E2A3F707708A499A2D3796561DDB29770185`
  - `overlay_active/back.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/front.png` SHA-256 `375EBACA9F18D34E3EDD037D0DD484C4602674A404EDBEF3B083921EF2E8E6CD`
  - `overlay_active/side.png` SHA-256 `C3325FA4E7A6D1E479212C6406FC28F4A78C227E8FFBE9D1F051E2EA36ACBD56`
- **transformers/longdistancetransformer_electric**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `730C38E957B9A9C755F654098723A8605665EB1BA51896728CB488E86BCBB227`
  - `overlay/front.png` SHA-256 `5C728EC16E0F33FD41D656F32D8F697D9622E324666E909D37ED0AF386530594`
  - `overlay/side.png` SHA-256 `E050854CF05804A7DD0654039666F71F6016185E4704EFC3375B80155BA91C24`
  - `overlay_active/back.png` SHA-256 `D0E525EF0EB6F59143DABE754433F9A0B0A97423D978AA2B4717A8B4C5BF87A1`
  - `overlay_active/front.png` SHA-256 `375EBACA9F18D34E3EDD037D0DD484C4602674A404EDBEF3B083921EF2E8E6CD`
  - `overlay_active/side.png` SHA-256 `BD4153ADD32CF0C39BEEFDEC2AD098922D6584AA5CB0FF0BCF417555936467D7`
- **magnets/magnet_electric**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `E793156B5BECD4E06AED513ED7B70011CB09E41B8313C9BD3631012D5B6BA248`
  - `overlay/front.png` SHA-256 `C715E24A4B4E1D0907D4298BB49776A11B5D933058D8F67CE155EA0A0D880A61`
  - `overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay_active/back.png` SHA-256 `459E103ACA025ED194BB31B62A54D96067C6706CBC82B7506FBD5E477571EC7C`
  - `overlay_active/front.png` SHA-256 `48D19F3C35CAAA299B0EC3F6C3DA80392A67E13C3F600769067B1B9A3A3072A2`
  - `overlay_active/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`

### P12-H03 S4 batch 2: energy-domain machine textures (2026-09-17)

Same pinned source, license, anchor convention and layer mapping as S4 batch 1. Classes: `MultiTileEntityHeaterElectric` (machines/heaters/heat_electric), `MultiTileEntityCoolerElectric` (machines/cooler/cryo_electric), `MultiTileEntityDynamoElectric` (machines/dynamos/electric_rotation), `MultiTileEntityEngineElectric` (machines/engines/kinetic_electric), `MultiTileEntityMotorElectric` (machines/motors/rotation_electric). Visual inspection: heater glow coil front, motor rotation strip, engine front overlay - machine surfaces only, no logo. Intentional differences: the motor's legacy running overlay is one of `overlay_active_{lf,ls,rf,rs}` picked by runtime rotation direction/speed - D145 has no rotation channel, so the default slow-clockwise `rs` set is imported and used; the electric engine has no `overlay_active` (legacy shows running via a render-pass engine-color tint) - its active model reuses the static overlay and the render-pass-only `colored/{cage,engine,engine_hull}` faces are not imported (no modern custom geometry). Covers 25 catalog rows: heat_electric 10001-10005, kinetic_electric 10011-10015, rotation_electric 10021-10025, electric_rotation 10111-10115, cryo_electric 10161-10165.

- **heaters/heat_electric**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay/front.png` SHA-256 `5CFDF5978D60090E2F470106B0D45A7125CB9611AAEBF239FD749DCBE902A1BA`
  - `overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay_active/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay_active/front.png` SHA-256 `1255B278DAA0CDC7B771188B06C87E0F27EDB2B09CF5B2BDDA1113204B295612`
  - `overlay_active/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **cooler/cryo_electric**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `564059A4F9674A510621236DFCA34A8A3DC19B5A272F4FF9D981102942ED1FB8`
  - `overlay/front.png` SHA-256 `273613ADBB8DEF1D541E3365954AFEF7E12C46E4A8EAA79897FF2293F3AB38AF`
  - `overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay_active/back.png` SHA-256 `D8C19F92B7FF47B24528D7EA033C45AE5E75C084D97DD21BBFCC48AB367B58BF`
  - `overlay_active/front.png` SHA-256 `E0BDC99363EFC7803E304BF692353B27A71E29811247A091977AA81E2416CD61`
  - `overlay_active/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **dynamos/electric_rotation**
  - `colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay/front.png` SHA-256 `48B6811EF825B2BE50DCBDA29EF5E2A3F707708A499A2D3796561DDB29770185`
  - `overlay/side.png` SHA-256 `6569A89537BC53D51E88C51EDC435B8B8CF66D1BC2A040CEC6B36D2C0074B736`
  - `overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/front.png` SHA-256 `C3325FA4E7A6D1E479212C6406FC28F4A78C227E8FFBE9D1F051E2EA36ACBD56`
  - `overlay_active/side.png` SHA-256 `6569A89537BC53D51E88C51EDC435B8B8CF66D1BC2A040CEC6B36D2C0074B736`
- **engines/kinetic_electric**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `67029A0438F4ED724382B31A78F8751D6BC8C7E97393AE056EA79165E86F8863`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `17DA5C91F2D07DDE141F085F1C0E051A5B017F4EEDD815C56BE3CB70993C6452`
  - `overlay/front.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **motors/rotation_electric**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay/front.png` SHA-256 `E183538E5E6F6AF6B4ACF6FB3960D53D07B2B0AC370E73D9E46500A929B54463`
  - `overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay_active_rs/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay_active_rs/front.png` SHA-256 `E80333C7C21264823FA005235DA55F7AABDE38D6C50F922E51F5DF51C446D569`
  - `overlay_active_rs/front.png.mcmeta` SHA-256 `20C309D9FF4175BF0F04B4C57EFBD58FA1915F1C69907ABD3BD91D6D01B70138`
  - `overlay_active_rs/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`

### P12-H03 S4 batch 3: energy-domain machine textures (2026-09-17)

Same pinned source, license, anchor convention and layer mapping as S4 batch 1. Classes: `MultiTileEntityTurbineSteam` (machines/turbines/rotation_steam), `MultiTileEntityMotorLiquid` (machines/generators/motor_liquid). Visual inspection: turbine and diesel rotation strips - machine surfaces only, no logo. Intentional: turbine active overlay uses the default slow-clockwise `overlay_active_rs` set (D145 has no rotation channel), same as the electric motor in batch 2; the diesel `sides` texture files are renamed to `side.png` at import (bytes unchanged). Covers 23 catalog rows: rotation_steam 1512-1548 (15), motor_liquid 9145-9149 and 9197-9199 (8).

- **turbines/rotation_steam**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `8DD1D34CC36CD9DDCCDC23F6F3BE16BE70D90337A290BC4A6DA997F1F9C64236`
  - `overlay/front.png` SHA-256 `3670C7F45FB371B957DB44CB03C5614A9A473E76D67A582B2590B78D35F0ECB9`
  - `overlay/side.png` SHA-256 `464ACAAEDFDB995ECE3C60390B2E6C826101E564ECCCC969CB63D85783250FE8`
  - `overlay_active_rs/back.png` SHA-256 `8DD1D34CC36CD9DDCCDC23F6F3BE16BE70D90337A290BC4A6DA997F1F9C64236`
  - `overlay_active_rs/front.png` SHA-256 `EAA068D3A6EF1952E955C326784671D190C905A71F5F2CB71CF498EFCE524729`
  - `overlay_active_rs/front.png.mcmeta` SHA-256 `20C309D9FF4175BF0F04B4C57EFBD58FA1915F1C69907ABD3BD91D6D01B70138`
  - `overlay_active_rs/side.png` SHA-256 `464ACAAEDFDB995ECE3C60390B2E6C826101E564ECCCC969CB63D85783250FE8`
- **generators/motor_liquid**
  - `colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E` (source `sides.png`, renamed, bytes unchanged)
  - `overlay/back.png` SHA-256 `D7D7B4E63F3AE789BADC895760BACDBC5C5A61332261DBC89E46CB37F1F898A1`
  - `overlay/front.png` SHA-256 `E183538E5E6F6AF6B4ACF6FB3960D53D07B2B0AC370E73D9E46500A929B54463`
  - `overlay/side.png` SHA-256 `763844CD3E9003C46357A10CBB0BD30644EFABFB224D07DE689A147481720A4D` (source `sides.png`, renamed, bytes unchanged)
  - `overlay_active/back.png` SHA-256 `D7D7B4E63F3AE789BADC895760BACDBC5C5A61332261DBC89E46CB37F1F898A1`
  - `overlay_active/front.png` SHA-256 `E80333C7C21264823FA005235DA55F7AABDE38D6C50F922E51F5DF51C446D569`
  - `overlay_active/front.png.mcmeta` SHA-256 `01A4EA56F3505704D42CFA5437D69D4DAB7815A3FFBEC1761CC4C66E270BFDF4`
  - `overlay_active/side.png` SHA-256 `73664EDDC0D2856F2B3CEF642C52C0C80047A1F2F6486B4084FBFEEF4E44420E` (source `sides.png`, renamed, bytes unchanged)
  - `overlay_active/side.png.mcmeta` SHA-256 `FCA3F174255B50D7CEBB0AA633935DA5D623931590499CAE7B1C9D681904E2DD`

### P12-H03 S4 batch 4: energy-domain machine textures (2026-09-17)

Same pinned source, license, anchor convention and layer mapping as S4 batch 1. Classes: `MultiTileEntityEngineRotation` (machines/engines/kinetic_rotation), `MultiTileEntityTransformerRotation` (machines/transformers/transformer_rotation). These two families swap their whole colored base to an animated `colored_active` layer while running (legacy `getTexture2` picks `colored_active` + `overlay_active` together); both layers are carried by the modern active model. Visual inspection: animated colored_active fronts (axle/gear plates) - machine surfaces only, no logo. Covers 26 catalog rows: kinetic_rotation 24777-24897 (13 engines), transformer_rotation 24778-24898 (13 gearboxes).

- **engines/kinetic_rotation**
  - `colored/back.png` SHA-256 `F6402C4DCE401EED519221537874106EB3A302E5E70578BA0AD24974610D8895`
  - `colored/front.png` SHA-256 `F6402C4DCE401EED519221537874106EB3A302E5E70578BA0AD24974610D8895`
  - `colored/side.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `colored_active/back.png` SHA-256 `3C63F91AB164DC6CD34F3528833C9052C7B92D1AC61828179CAD88DD8BCF13B1`
  - `colored_active/back.png.mcmeta` SHA-256 `B4297339C84C86A52C920F0314557DE6D9FCA46BEAC3940817C5185387F7CD73`
  - `colored_active/front.png` SHA-256 `5E732FF43A1B83CB93A46BB1308CD6DEB96A76C27B491A3801A01DACFC1C08BC`
  - `colored_active/front.png.mcmeta` SHA-256 `B4297339C84C86A52C920F0314557DE6D9FCA46BEAC3940817C5185387F7CD73`
  - `colored_active/side.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `overlay/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/front.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay/side.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/back.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/front.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `overlay_active/side.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
- **transformers/transformer_rotation**
  - `colored/back.png` SHA-256 `B419727A8D541049E954D8C013F9B7F5C64C37A4B5E4161EC1F87CD500F37E4D`
  - `colored/front.png` SHA-256 `FD2AC7ADC0F7AA8AB2D0434A17847FE747F6B50EC3B16D8499DA945F3B7DB766`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored_active/back.png` SHA-256 `052D2124C779C4B218DF1BCF91DC633C4C8C7AB853B28C132872E69C39F4E631`
  - `colored_active/back.png.mcmeta` SHA-256 `978C20164FF7E984525F1DBF9235ADB3DD33213028231A5376942E3085B3FD3A`
  - `colored_active/front.png` SHA-256 `0E08313973D5759DF222D2983C385DC7140D6E014645739BB75161B9884799C4`
  - `colored_active/front.png.mcmeta` SHA-256 `978C20164FF7E984525F1DBF9235ADB3DD33213028231A5376942E3085B3FD3A`
  - `colored_active/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/back.png` SHA-256 `D3E79DC81F8BD97609AD0E3DCDA2656D4B0A085811466F46801DB3E19E57F04A`
  - `overlay/front.png` SHA-256 `D3E79DC81F8BD97609AD0E3DCDA2656D4B0A085811466F46801DB3E19E57F04A`
  - `overlay/side.png` SHA-256 `D3E79DC81F8BD97609AD0E3DCDA2656D4B0A085811466F46801DB3E19E57F04A`
  - `overlay_active/back.png` SHA-256 `D3E79DC81F8BD97609AD0E3DCDA2656D4B0A085811466F46801DB3E19E57F04A`
  - `overlay_active/front.png` SHA-256 `D3E79DC81F8BD97609AD0E3DCDA2656D4B0A085811466F46801DB3E19E57F04A`
  - `overlay_active/side.png` SHA-256 `D3E79DC81F8BD97609AD0E3DCDA2656D4B0A085811466F46801DB3E19E57F04A`

### P12-H03 S4 batch 5: EU battery textures (2026-09-17)

Same pinned source and license as S4 batch 1. Classes: `MultiTileEntityBatteryEU8..2048` (machines/batteries/eu/standard/{8,32,128,512,2048}, 15 rows 14000-14024: lead-acid/alkaline/nickel-cadmium) and `MultiTileEntityBatteryAdvEU8..2048` (machines/batteries/eu/advanced/{8,32,128,512,2048}, 10 rows 14030-14044: lithium-cobalt/lithium-manganese). Legacy `getTexture2`: bottom/top on vertical faces, sides on horizontal faces, plus a live tinted `bar` charge overlay - the bar is not ported (D145 has no charge channel; charge display follows a future state channel). Visual inspection: battery cell sides (HV markings, EU label) - machine surfaces only, no logo. Model: non-facing `cube_bottom_top`. Covers 25 catalog rows.

- **batteries/eu/standard**
  - `8/bottom.png` SHA-256 `455D8EEC2D5B699CF9E6030D7761D2A68D44937A5809F23712D1B1A7F9D4FB90`
  - `8/sides.png` SHA-256 `11CAD1231606C1935B12FD1A4C309553E2653EF46B5094C6443588E950DFF01D`
  - `8/top.png` SHA-256 `5F659E6526434B95F678BC5EC0027980EB08AFDA97A33079F7BE59ABEC6CE6A3`
  - `32/bottom.png` SHA-256 `455D8EEC2D5B699CF9E6030D7761D2A68D44937A5809F23712D1B1A7F9D4FB90`
  - `32/sides.png` SHA-256 `8E48A67483C44A5416D9F42A303A7B6BFAD1ADC9B3E6FF195BB894D00E55561F`
  - `32/top.png` SHA-256 `5F659E6526434B95F678BC5EC0027980EB08AFDA97A33079F7BE59ABEC6CE6A3`
  - `128/bottom.png` SHA-256 `E979287EB0BEA46CF03B925962582A11E913DA8407211095355CF3251F7AA7B0`
  - `128/sides.png` SHA-256 `433B279DC8312441B229CA02F45C638663623B7F5FC46B7D8493314D9A941BD9`
  - `128/top.png` SHA-256 `9033FA6CF994DEEF663D1CBD67C7931FA84EE8A2F3F95268E94EF5D5930FB619`
  - `512/bottom.png` SHA-256 `2460C53125D210CE9F632D883B71A8BFC676D337FA93C72A3918E013CAACA78A`
  - `512/sides.png` SHA-256 `72F689F4129E0BED601F949680751BD96AE0E04F77723F0E2E5C51BD97E89AA9`
  - `512/top.png` SHA-256 `702FD2534CAE1970FC981357EFA748FAD83C8C3024B4C371EA4DDFF0F69AC857`
  - `2048/bottom.png` SHA-256 `AC821C4360402FC3ACE6D27D2AD8E2F8971772705CB7FBB37176828957F9EF39`
  - `2048/sides.png` SHA-256 `453F146FB47A6B490A994FFEEB1C55C4E184D2EBBD7F49806171616B6F5CC8CA`
  - `2048/top.png` SHA-256 `84CCCE9BB2C08101B3CE399EE1D3A7B040A7CD8E8FD9F07F0C952EAD2EA3BE9D`
- **batteries/eu/advanced**
  - `8/bottom.png` SHA-256 `455D8EEC2D5B699CF9E6030D7761D2A68D44937A5809F23712D1B1A7F9D4FB90`
  - `8/sides.png` SHA-256 `D9B7E796B6A2CB2FD527A661BE1FE256A2EFCA4FC13BDDB8F046D7B9EFBB6924`
  - `8/top.png` SHA-256 `5F659E6526434B95F678BC5EC0027980EB08AFDA97A33079F7BE59ABEC6CE6A3`
  - `32/bottom.png` SHA-256 `455D8EEC2D5B699CF9E6030D7761D2A68D44937A5809F23712D1B1A7F9D4FB90`
  - `32/sides.png` SHA-256 `ECED91190F80EACBF0EB57C517E4D80A487A35CACCE6C7481E376A3EC23844DF`
  - `32/top.png` SHA-256 `5F659E6526434B95F678BC5EC0027980EB08AFDA97A33079F7BE59ABEC6CE6A3`
  - `128/bottom.png` SHA-256 `E979287EB0BEA46CF03B925962582A11E913DA8407211095355CF3251F7AA7B0`
  - `128/sides.png` SHA-256 `85EFBDEEDDBE1C0FA3766933B0202B1CA8D43EEF7F5055835A8890217D46B1F5`
  - `128/top.png` SHA-256 `9033FA6CF994DEEF663D1CBD67C7931FA84EE8A2F3F95268E94EF5D5930FB619`
  - `512/bottom.png` SHA-256 `12C925E14D116FA5A8F9288A32C8CF842A6A686B3274C43CBB2ECBE5D346AE3F`
  - `512/sides.png` SHA-256 `1B72E72DEFF6650DD04021CC595385B610936EBC1411C91DC9A3CB79D49D12F6`
  - `512/top.png` SHA-256 `702FD2534CAE1970FC981357EFA748FAD83C8C3024B4C371EA4DDFF0F69AC857`
  - `2048/bottom.png` SHA-256 `7828C6D51E5A79DF1B2D2D498A4E2988EEC5795C9BD88EEC73D0A352A879A100`
  - `2048/sides.png` SHA-256 `B84F616064D19E19CC7F4D86B274FCD31A7B6883E861A90A8E7AE8AE8A22F63C`
  - `2048/top.png` SHA-256 `84CCCE9BB2C08101B3CE399EE1D3A7B040A7CD8E8FD9F07F0C952EAD2EA3BE9D`

### P12-H03 S4 batch 6 (final): LU batteries, battery boxes, PowerCell, ZPM (2026-09-17)

Same pinned source and license as S4 batch 1. Classes: `MultiTileEntityBatteryLU8..8192` (machines/batteries/lu/{8,32,128,512,2048,8192}, 12 rows 14500-14515: red/cyan energium crystal), `MultiTileEntityBatteryBox` (machines/energystorages/battery_electric, 10080) and `MultiTileEntityBatteryBoxLarge` (machines/energystorages/battery_electric_large, 10090) - facing boxes with front+side faces and overlay/overlay_active layers (legacy `overlay_blinking` middle state not ported, D145 two-state precedent); `MultiTileEntityPowerCell` (14700/14701) and `MultiTileEntityZPM` (14999) use the `Textures.BlockIcons` enum constants POWERCELL_*/ZPM_* registered from `iconsets/<NAME>.png`. Iconset files renamed to lowercase at import (bytes unchanged); PowerCell has no `POWERCELL_BOTTOM` file in legacy (top is used on both vertical faces), so `bottom.png` is a byte-identical copy of `top.png`. The live tinted charge `bar`/display-frame overlays are not ported (no charge channel; single JSON cube cannot stack a second face texture). Visual inspection: LU cell, powercell bars, ZPM casing, battery box active front - machine surfaces only, no logo. Covers 17 catalog rows. S4 total: 135/135 single-block energy-domain rows covered (multiblock_energy 18 deferred to S5/S10 by the mapping audit).

- **batteries/lu**
  - `8/bottom.png` SHA-256 `84BFBB21C54F3D28B411C7AE6DD4E9FBE6900B320F549EAC205B2F293C5EC662`
  - `8/sides.png` SHA-256 `61C7C7FB5F8D267B18662126E787B853F74266AACF21AF173BA0ED61FE86FD61`
  - `8/top.png` SHA-256 `4C26249F1AB0940F9173D387A9FCA995C79139C5AD403983430FEFC7AD829654`
  - capacities 32/128/512/2048/8192 share the same three file hashes as `8/` (legacy uses one texture set for every LU capacity), each imported per-capacity directory with identical bytes.
- **energystorages/battery_electric**
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/front.png` SHA-256 `D6EDA0DDA3878355B762C6B60356A5B1EB6746079822A282963C1285921E71A3`
  - `overlay/side.png` SHA-256 `2C1F9698EADC27DAED78E90D992A322413595A21015A38F10AE8D7FC5DA6249E`
  - `overlay_active/front.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `overlay_active/side.png` SHA-256 `EF626071C326699B95B2A37A16503EE72AC29537E1EC762A8830BBAE84CD1B39`
- **energystorages/battery_electric_large**
  - `colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `overlay/front.png` SHA-256 `5C728EC16E0F33FD41D656F32D8F697D9622E324666E909D37ED0AF386530594`
  - `overlay/side.png` SHA-256 `A63669C16F2456AB39F379CBD2A87A366C0C7EA754169D1D682C0F13F02DB126`
  - `overlay_active/front.png` SHA-256 `375EBACA9F18D34E3EDD037D0DD484C4602674A404EDBEF3B083921EF2E8E6CD`
  - `overlay_active/side.png` SHA-256 `692598E545B0F57DA5CB89A2CF30EF0B7474313A879702629CFCC4F3860678DD`
- **batteries/powercell** (source `iconsets/POWERCELL_*.png`, renamed lowercase)
  - `sides.png` SHA-256 `5FA8A976F63D1F68711DE2AB2EC6C98F14345D9EA03D1D14CC23B1A234AE9D2A`
  - `top.png` SHA-256 `74FA6DA1E25F9B23EA2E49119749573C872F5259B635DCE47382942E1A082C78`
  - `bottom.png` SHA-256 `74FA6DA1E25F9B23EA2E49119749573C872F5259B635DCE47382942E1A082C78` (copy of `top.png`; legacy uses POWERCELL_TOP on both vertical faces)
- **batteries/zpm** (source `iconsets/ZPM_*.png`, renamed lowercase)
  - `bottom.png` SHA-256 `9BA5FB42734494160A01DF88F596162A3462467499767E3085ED814A5263E71E`
  - `sides.png` SHA-256 `3C93ADC1D072D8446778C621F7DE35E2EB2371420C69A54BF73D8659B5B7E916`
  - `top.png` SHA-256 `76CDDA3BCC6885FA8F6D7FA26B1D89171736D6DFF7D78E87247891F205E5E75A`

### P12-H03 S7: tool_machine textures (2026-09-17)

Same pinned source and license as S4/S8 (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). Catalog audit: every tool_machine row has an empty texture field, so authority is each class's `Textures.BlockIcons.CustomIcon("machines/...")` call. Fixed-texture sets imported (80 PNGs, bytes unchanged): `machines/tools/{mortar,juicer,mixing_bowl,grindstone,sifting_table,mold_coinage}` and `machines/craftingtables/{advanced,charging}`. Rows covered: mortar 32075/32076/32089/32094/32735, juicer 32722, grindstone 32703, sifting_table 32702, mold_coinage 32701, mixing_bowl 32706 + table-top 32705, crafting tables 5000181/5500182 = 12 rows. The remaining 192 material-derived rows (Mold/Basin/Faucet/Smeltery/Anvil per material) render legacy `OreDictMaterial.getTextureSmooth`/`BlockTextureDefault.get(OP.blockSolid)` material shapes with per-material runtime color; no per-row PNG exists in legacy, so they reference the already-recorded untinted D081/D136 `material/metallic/block_solid` placeholder (no new asset bytes). Inner-detail textures (insides, middle*, hole, axle, grindstone legs) are copied with their sets but not referenced by the full-cube D145 shell. Crafting-table overlays have no `overlay_active` set in legacy (single model). Visual inspection: mortar/juicer/mixing_bowl gray machine surfaces, mold_coinage top, crafting-table front - machine surfaces only, no logo. Total S7 coverage: 204/204 tool_machine rows off the iron_block placeholder.

- **tools/mortar** and **tools/juicer** (byte-identical sets; mortar == juicer bytes)
  - `colored/bottom.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `colored/sides.png` SHA-256 `1944346BD9064A4960F5E28A1393A23AEEB88C219DDD14526E72676E8C1EA334`
  - `colored/top.png` SHA-256 `59880AAC68573DE2AF64D3B5C661EC11B00226D1EA783D0619C6A8CA97C95B60`
  - `colored/insides.png` SHA-256 `E6CE4F96C5FBF7F4FE3088E72899827608D9B46F5D0948873E5089C864197251`
  - `colored/middletop.png`/`middleside.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - all `overlay/*.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tools/mixing_bowl**
  - `colored/bottom.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `colored/tablebottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `colored/sides.png` SHA-256 `1944346BD9064A4960F5E28A1393A23AEEB88C219DDD14526E72676E8C1EA334`
  - `colored/tableside.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `colored/top.png` SHA-256 `59880AAC68573DE2AF64D3B5C661EC11B00226D1EA783D0619C6A8CA97C95B60`
  - `colored/insides.png` SHA-256 `E6CE4F96C5FBF7F4FE3088E72899827608D9B46F5D0948873E5089C864197251`
  - `overlay/bottom.png` SHA-256 `320A556C986AD0B461BB25C416C929ECCB132D338F9B0ACB4DC5CF5FA4737B81`
  - `overlay/sides.png` SHA-256 `4E1270A751A6B9781FEB5F35EF11E7D84156931C40515267109BE270F8C17C01`
  - `overlay/top.png` SHA-256 `C5F5158442792F68FBA493ADE64A4CCC15058796535808DC785E8A858B05A4BD`
  - `overlay/insides.png` SHA-256 `CE13D1D0404DE7C69DC437607BD8A06C9C561D983546EC3F62015D6F9AB9803C`
  - `overlay/tablebottom.png` SHA-256 `3A6BCC5F3825C6AB1B8F66DFD36F5393E64F5D68F345E0725EC8EA975B64A3BB`
  - `overlay/tableside.png` SHA-256 `8A9C4CB6B00645A17E791A838DFA6E6E1601BC18397CDBB124A737313C7552FC`
- **tools/grindstone**
  - `colored/axle.png`/`bottom.png`/`legs.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `colored/stone.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `overlay/stone.png` SHA-256 `D706E3A18B45B7688E489FB362789C6AD5DC206378216905AA9919DB6D159FC6`
  - other `overlay/*.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tools/sifting_table**
  - `colored/border.png`/`legs.png`/`plate.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `colored/grid.png` SHA-256 `661CE784771E08A6B3650A756B803FF4EBABD638190AF176592B269CE3F96D8A`
  - `overlay/grid.png` SHA-256 `503262B1E961DF0FDF15950D68FE83D792B44B32D8A394C9005B17801E341F63`
  - other `overlay/*.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tools/mold_coinage**
  - `colored/bottom.png`/`side.png`/`top.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `colored/hole.png` SHA-256 `27033B7F29973A1ACA7CF6C575EEB2F5D1B4ACB65DA59350AD7A9B7910B105EB`
  - all `overlay/*.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **craftingtables/advanced**
  - `colored/front.png`/`back.png` SHA-256 `0DB2F485531D6CD6E12102406BF80167A5E5446BA83999CC39465309BEF583EE`
  - `colored/side.png`/`bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `colored/top.png` SHA-256 `F1A7D7E9B41C40B60EC3F78925C2097C8407D2D773BA9ECF10D358DC1D21F282`
  - `overlay/front.png`/`back.png` SHA-256 `F3747A6148A20CA82D24F1BF913A6680CDBCC3A9A7BB8C29C6AB2AF4C845BFD1`
  - other `overlay/*.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **craftingtables/charging**
  - `colored/*.png` identical to advanced (same hashes)
  - `overlay/front.png` SHA-256 `134DB525ED2000473A68B3488638293E6F911C764908F9EFAA30A6AEE2BFCE94`
  - `overlay/back.png` SHA-256 `72DE95CDD6122ABABA7F0F19BC1836F1BC761D4EEF91E6E2308E5A4167383A90`
  - other `overlay/*.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`

### P12-H03 S5+S6: fluid/steam tank + power/generation machine textures (2026-09-17)

Same pinned source and license as S4/S7/S8 (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). Catalog audit: texture/class fields empty or untrusted for these 250 rows, so authority is each class's `Textures.BlockIcons.CustomIcon("machines/...")` call in the pinned legacy tree. Fixed-texture sets imported (239 PNGs, bytes unchanged): `machines/tanks/{boiler_steam,barrel,drum,plasticcan,logistics,thermos,cup,jug,barometer_gas_cylinder,measuring_pot}`, `machines/engines/kinetic_steam`, `machines/generators/{burning_brick,burning_solid,burning_liquid,burning_gas,burning_fluidbed,hot_fluid}`, `machines/solarpanels/solarpanel_electric_8eu`, `machines/magicenergyabsorber`. Rows covered - S5: boiler_tank 1200-1212/1250-1262 (26), barrel x14, drum x20, plasticcan 32715, logistics 32072, thermos 32737, cup 32739, jug 32740, barometer gas cylinder 32055-32057/32078, measuring pot 32738/32077/32743/32744 = 114 fluid/steam rows; S6: steam engines 1300-1313/1350-1363 (28), burning brick 1199, burning solid 1100-1112/1150-1162, burning liquid 1402-1412/1452-1462, burning gas 1602-1612/1652-1662, burning fluidbed 9000-9012/9050-9062, hot fluid 9103/9107-9109/9153/9157-9159, solar panels 10050/10051 (both registered with the solarpanel_electric_8eu texture id), magic field absorber 10180 = 136 power rows. Cell rows 32600-32639 keep the existing cell model/texture set; pipeline endpoint 10061 unchanged. `overlay_active/front.png` files are 16x64 four-frame animated strips (same convention as the S8 basicmachines sets). Visual inspection: burning_solid/hot_fluid fronts, fluidbed animated front, kinetic_steam engine front, boiler/drum sides, solar panel top, absorber side_facing, cup sides - machine surfaces only, no logo. Intentional texture-scope differences: steam engine running tint (sEngineColors[mState]) and cage/engine_hull along-axis caps not ported (full-cube shell, no tint channel); solar/absorber bottom_facing (downward facing) not referenced (horizontal-only facing channel); tank/cup/jug inner fluid/insides render pass not ported. Total S5+S6 coverage: 250/250 rows off the iron_block placeholder.
- **engines/kinetic_steam/colored**
  - `front.png` SHA-256 `33BCC0C562A18E2C773A9C6259B7751A7A21029BEFCC79B89C383DE7D779495D`
  - `cage.png` SHA-256 `3D4A54BB213BBC6226B531E6A9042FE5B257F62F2D54431807320DA438044FE9`
  - `pipe.png`/`side.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `engine_hull.png` SHA-256 `5F429B39EB1937C4221E9EEB0A9AE26BC809F8E53F6FC83D81B8DD8587281EBD`
  - `engine.png` SHA-256 `60610DD08DDB67D2475639AE956B34035CA1D5ED6B89CB65F6F586B17B4D6325`
  - `back.png` SHA-256 `9927D1C9D187485779681587E2C0D5CEC7198BC29CCFC7E75691730E07A149B5`
  - `pipe_side.png` SHA-256 `EFFCBF04624A5DE9C693912C061A6CB9737802D8D360D66C593800F558AD4E6C`
- **engines/kinetic_steam/overlay**
  - `front.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `back.png` SHA-256 `8DD1D34CC36CD9DDCCDC23F6F3BE16BE70D90337A290BC4A6DA997F1F9C64236`
  - `cage.png`/`engine_hull.png`/`engine.png`/`pipe_side.png`/`pipe.png`/`side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **generators/burning_brick/colored**
  - `back.png`/`bottom.png`/`front.png`/`left.png`/`right.png`/`top.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
- **generators/burning_brick/overlay**
  - `right.png` SHA-256 `12A9BB5D2A7119C685961B8EC8F351D9812DB256BBECFCA87802C6E21B1F7CF7`
  - `front.png` SHA-256 `2C35CCC4D4DA9D713B67D1A4A3B9E930F3F5A7749FC39DDF2EBB77A3C7946AC8`
  - `back.png` SHA-256 `64BB2B9D3EAC7A9D2D99C91138172210A02EC026E05DFC2237901540EC12B2EE`
  - `left.png` SHA-256 `6B6D3CE23D2DD4C8A4D5E5EFE489BC7F4F8BB65CAA9BADA14B2CAE5A5F40EA39`
  - `top.png` SHA-256 `7322A1AD47FDC71E4E62FE3E9D364CAD7BCA02DADB2F70613BC0DB9CE777C44A`
  - `bottom.png` SHA-256 `FB026FE33EE18607C32D3B0217A4AEFF5BC9C33D6DD26389CC9392FC7FA81BC5`
- **generators/burning_brick/overlay_active**
  - `bottom.png` SHA-256 `323286795816E11F7ED246231919463CE7344861930814D26E0BF207D6B80170`
  - `left.png` SHA-256 `7DA52E57DBD35FE662C46F26E57689794594BA2594877163708F367F9C2AE63B`
  - `right.png` SHA-256 `81E0E7B38F528A30C057F836B751FE498B4A0D3BB0D0135994B1C306FBC00A8B`
  - `top.png` SHA-256 `953AAE92BC227B576726B2BD747D1C3A4A67ACBA9D63C6E5AE8EE285ABA54A98`
  - `front.png.mcmeta`/`top.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `front.png` SHA-256 `9B34C0D7E6A2FBB9EE79D56A360103B20AB6F162E0316ECF4A41DD39C002D95E`
  - `back.png` SHA-256 `9CB35C36A9341C3A9F1C147B04093C46DD35910A62E7354AF6FA45E934DCB415`
- **generators/burning_fluidbed/colored**
  - `back.png`/`bottom.png`/`front.png`/`left.png`/`right.png`/`top.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
- **generators/burning_fluidbed/overlay**
  - `front.png` SHA-256 `1A4561D2918C58EE0E9D43EAEDC44E6CAEFF9841404E18A2C6F007164027F5F6`
  - `top.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `5FED48CACC86D24191B440B3C7BFB25A7295B3DB1B28E8CA5008BE3D96B7FD02`
  - `left.png` SHA-256 `92E9FDD5B720064549689C9CD71E266E81C80AC7E9893909D4C7D3CB4EA8AA33`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
- **generators/burning_fluidbed/overlay_active**
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `4EA3A2C4E299C221D3B7187E1C5428DBD1913E3C5DCCC1D4A94219962E12B340`
  - `left.png` SHA-256 `524D08F1F6E0734D75625F03CD3F95DBBC7AD22A2A0F1CBB9DEFFDFA96CCAF59`
  - `front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `top.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
  - `front.png` SHA-256 `E8CCA8C63095D2915D42D87F4BB43EF512A0D289BD6F184A07F30D92FCDB4B4A`
- **generators/burning_gas/colored**
  - `back.png`/`bottom.png`/`front.png`/`left.png`/`right.png`/`top.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
- **generators/burning_gas/overlay**
  - `top.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `5FED48CACC86D24191B440B3C7BFB25A7295B3DB1B28E8CA5008BE3D96B7FD02`
  - `left.png` SHA-256 `92E9FDD5B720064549689C9CD71E266E81C80AC7E9893909D4C7D3CB4EA8AA33`
  - `front.png` SHA-256 `98AE239E76EFE334D56ED66F9A893D3C35DE6F893D51080E6D3EC7D692F10B9D`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
- **generators/burning_gas/overlay_active**
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `4EA3A2C4E299C221D3B7187E1C5428DBD1913E3C5DCCC1D4A94219962E12B340`
  - `left.png` SHA-256 `524D08F1F6E0734D75625F03CD3F95DBBC7AD22A2A0F1CBB9DEFFDFA96CCAF59`
  - `front.png` SHA-256 `733FCF93ADF9D969FE003E571DAD7E770CAD219748487EA865BBF4F952F58703`
  - `front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `top.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
- **generators/burning_liquid/colored**
  - `back.png`/`bottom.png`/`front.png`/`left.png`/`right.png`/`top.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
- **generators/burning_liquid/overlay**
  - `top.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `5FED48CACC86D24191B440B3C7BFB25A7295B3DB1B28E8CA5008BE3D96B7FD02`
  - `left.png` SHA-256 `92E9FDD5B720064549689C9CD71E266E81C80AC7E9893909D4C7D3CB4EA8AA33`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
  - `front.png` SHA-256 `F377BAAE1D12F7BFF22C0CC3142B53412938A16B47E077C3133D59E61E9CF783`
- **generators/burning_liquid/overlay_active**
  - `front.png` SHA-256 `30F813C086F9350C544FE7C3270456925B4D3C0541641E8367564316D73A236D`
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `4EA3A2C4E299C221D3B7187E1C5428DBD1913E3C5DCCC1D4A94219962E12B340`
  - `left.png` SHA-256 `524D08F1F6E0734D75625F03CD3F95DBBC7AD22A2A0F1CBB9DEFFDFA96CCAF59`
  - `front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `top.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
- **generators/burning_solid/colored**
  - `back.png`/`bottom.png`/`front.png`/`left.png`/`right.png`/`top.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
- **generators/burning_solid/overlay**
  - `top.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `5FED48CACC86D24191B440B3C7BFB25A7295B3DB1B28E8CA5008BE3D96B7FD02`
  - `left.png` SHA-256 `92E9FDD5B720064549689C9CD71E266E81C80AC7E9893909D4C7D3CB4EA8AA33`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
  - `front.png` SHA-256 `C503D69F90DBCE00014B947AF89B5F2F868C4B88CC1677E764BE87718C9F4377`
- **generators/burning_solid/overlay_active**
  - `back.png` SHA-256 `434CE0EF50B8063C864B0FC24E5CD9AEA714E19F46088F1B184FA44406E36EED`
  - `right.png` SHA-256 `4EA3A2C4E299C221D3B7187E1C5428DBD1913E3C5DCCC1D4A94219962E12B340`
  - `left.png` SHA-256 `524D08F1F6E0734D75625F03CD3F95DBBC7AD22A2A0F1CBB9DEFFDFA96CCAF59`
  - `front.png` SHA-256 `6AC6386F9046CEC50C546B87ABD0756501C3EE9FAA297ADC60EE1B8390062951`
  - `front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `top.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `bottom.png` SHA-256 `C31B3126EFBD3713871016A191D3C7F1F19613E0BFD215E02627B627DBE871FE`
- **generators/hot_fluid/colored**
  - `back.png`/`bottom.png`/`front.png`/`left.png`/`right.png`/`top.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
- **generators/hot_fluid/overlay**
  - `right.png` SHA-256 `14C6B600CA20399B9D5C4477D95785DFD9D4EAF401DB8C5A3801D652EFB8F794`
  - `top.png` SHA-256 `1D116DEC67F49DC22A130120F186FBBF7E9F963F4212629EA46A963A6F2FEACB`
  - `front.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `back.png` SHA-256 `829D4C4EBB7579055C97EE04D8CFB8A4F3B9A34D402AF40CBC987F987A75B3DB`
  - `bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `left.png` SHA-256 `C71C3CB616A851AD68A3F0821C0853E4C6FFF37AD8873D6161E60B1234CE04F6`
- **generators/hot_fluid/overlay_active**
  - `back.png`/`left.png`/`right.png` SHA-256 `390EE18A9F13166C640B8A0F96A4B987490E5A502A6889336E5B7307B59ED275`
  - `front.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `top.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `back.png.mcmeta`/`left.png.mcmeta`/`right.png.mcmeta` SHA-256 `FC6DEFE932620A47BD7723A67150064651E9651CC7242402EC359625884AAC9E`
- **generators/motor_liquid/colored**
  - `front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `back.png`/`side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **generators/motor_liquid/overlay**
  - `side.png` SHA-256 `763844CD3E9003C46357A10CBB0BD30644EFABFB224D07DE689A147481720A4D`
  - `back.png` SHA-256 `D7D7B4E63F3AE789BADC895760BACDBC5C5A61332261DBC89E46CB37F1F898A1`
  - `front.png` SHA-256 `E183538E5E6F6AF6B4ACF6FB3960D53D07B2B0AC370E73D9E46500A929B54463`
- **generators/motor_liquid/overlay_active**
  - `side.png.mcmeta` SHA-256 `FCA3F174255B50D7CEBB0AA633935DA5D623931590499CAE7B1C9D681904E2DD`
  - `front.png.mcmeta` SHA-256 `01A4EA56F3505704D42CFA5437D69D4DAB7815A3FFBEC1761CC4C66E270BFDF4`
  - `side.png` SHA-256 `73664EDDC0D2856F2B3CEF642C52C0C80047A1F2F6486B4084FBFEEF4E44420E`
  - `back.png` SHA-256 `D7D7B4E63F3AE789BADC895760BACDBC5C5A61332261DBC89E46CB37F1F898A1`
  - `front.png` SHA-256 `E80333C7C21264823FA005235DA55F7AABDE38D6C50F922E51F5DF51C446D569`
- **magicenergyabsorber/colored**
  - `bottom_facing.png`/`bottom.png`/`side_facing.png`/`side.png`/`top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **magicenergyabsorber/overlay**
  - `side_facing.png` SHA-256 `36746B551A62428530C1280F5D6D77A5EFA1A7A6D6E32EA61D23523573EC6867`
  - `side.png` SHA-256 `3FFE53CCE0179B4EE7832C2B73718DF9125F59F5BE6623E68DED6DB167A2713D`
  - `bottom.png` SHA-256 `58AFD29807C3C3EDAF78A09CB9AB151208BABDC738B199DBBE0D10C05FA35E95`
  - `bottom_facing.png` SHA-256 `7C222AC4ADD52D49EFE0A13A90F41B51FDDC532B41B5EE611EAC61D8D99C1144`
  - `top.png` SHA-256 `F17EE10808892C562EE474F3A9D67BFC70F55AB9D35A66C79F16E3C9E5707E08`
- **magicenergyabsorber/overlay_active**
  - `side.png` SHA-256 `20CDB26A5C08054BC95ADDAC4F6D30E4F6E7C5129275EDA456A572D8CA1E4D8A`
  - `top.png` SHA-256 `29F887E6423E5B4745F59C98001EAE74E013350F5CA5D46618F508C5C3F86674`
  - `bottom.png` SHA-256 `58AFD29807C3C3EDAF78A09CB9AB151208BABDC738B199DBBE0D10C05FA35E95`
  - `bottom_facing.png` SHA-256 `6C2C05D717734A953DA861A74AAF3B27D1B7CBF62091076D4933498F80BF7042`
  - `side_facing.png` SHA-256 `AAE4FB117AA5CF6CA8269A186EDD5BBEF86B011510CA296954EB6F738DB81846`
- **solarpanels/solarpanel_electric_8eu/colored**
  - `bottom_facing.png`/`bottom.png`/`side_facing.png`/`side.png`/`top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **solarpanels/solarpanel_electric_8eu/overlay**
  - `side.png` SHA-256 `05C5ECDB6BBD3CC1FF1C748D009F71F75A93EEBECA1CBCA521AB259572E3CA8E`
  - `bottom.png` SHA-256 `58AFD29807C3C3EDAF78A09CB9AB151208BABDC738B199DBBE0D10C05FA35E95`
  - `top.png` SHA-256 `6C2D5FB38BBF909BD9BEBC26F282100CAEC41517E1937569508B99ACD129D1D2`
  - `bottom_facing.png` SHA-256 `D6EDA0DDA3878355B762C6B60356A5B1EB6746079822A282963C1285921E71A3`
  - `side_facing.png` SHA-256 `FC0B24904B4ECF65DC79895EC796FF336400A6D90DA39C4DFDFB7BC6ADD49A4D`
- **solarpanels/solarpanel_electric_8eu/overlay_active**
  - `top.png` SHA-256 `54F6347EF7DCED09A5C670ADBEA951AC9D7693E860CB57615779C15C44D1E706`
  - `bottom.png` SHA-256 `58AFD29807C3C3EDAF78A09CB9AB151208BABDC738B199DBBE0D10C05FA35E95`
  - `side.png` SHA-256 `97649968D50D49707EBB6F316A947906247D6354A3686D76A5999817A8BA7188`
  - `side_facing.png` SHA-256 `E9043E8F0B80515BC47418C6C4FE6A3A82F95E2CDF576601E81C41E8C16E7577`
  - `bottom_facing.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
- **tanks/barometer_gas_cylinder/colored**
  - `sides.png` SHA-256 `6327C95EAF5E6ECA151AAB7F7A29C2F1C3A191C092FFAFAEFEFB167CDB1FD257`
  - `bottom.png`/`top.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `barometer.png` SHA-256 `F8318C872AC19A09284E9755FE23BD9B1AA7F79B002B8AC80E8C5BE8E73AC895`
- **tanks/barometer_gas_cylinder/overlay**
  - `barometer.png` SHA-256 `1D919A02AEA17628436B93FBCB734331974CDC18E1EFD649F03F4F1B39194590`
  - `bottom.png`/`sides.png`/`top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tanks/barrel/colored**
  - `side.png` SHA-256 `24C4D75618258809715E41527B5189351EF4870E0372A07463BFD266A883E6D0`
  - `bottom.png`/`top.png` SHA-256 `6EC21C5CCDC13F6F074C33EC28B681B99BB68FA74B21E5AFD506A09516CFFCA6`
- **tanks/barrel/overlay**
  - `side.png` SHA-256 `1811B125F6615A5D2BEB449D0DA4067F865608DFD131CC276C67DB4A3E50A1F1`
  - `bottom.png`/`top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tanks/boiler_steam/colored**
  - `bottom.png`/`side.png`/`top.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
- **tanks/boiler_steam/overlay**
  - `bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `top.png` SHA-256 `8DD1D34CC36CD9DDCCDC23F6F3BE16BE70D90337A290BC4A6DA997F1F9C64236`
  - `side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tanks/cell/colored**
  - `insides.png` SHA-256 `61C214D7AE3696E5FF65F4C4C76184FDBFC66149652F1A857F936E6DC601F6DF`
  - `top.png` SHA-256 `90E80B2475C1F38E2F72CF34BB2476A051B2EB912EBB263090064DB1A89DA40F`
  - `bottom.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `sides.png` SHA-256 `CC2923D3482F102058F7E0A57BC4F7AD40070FF617775CD360BC44EC0E9BA449`
- **tanks/cell/overlay**
  - `bottom.png`/`insides.png`/`sides.png`/`top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tanks/cup/colored**
  - `sides.png` SHA-256 `A0F89C312F9893C111E322DE2FA4904400D6F52B17C3325C9CC9D897228C64C2`
  - `bottom.png`/`top.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `insides.png` SHA-256 `F473154C5FA57694FDFDCB7FED48B1A612979144DA3A226BA5D6B20E39E4AE2A`
- **tanks/cup/overlay**
  - `bottom.png`/`insides.png`/`sides.png`/`top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tanks/drum/colored**
  - `top.png` SHA-256 `8274E44911CA6B061BF2A1E36A5754E41FE9F3C51EAAC361502E30265BA58E1A`
  - `bottom.png` SHA-256 `97FB9FE4B51CD9816A6CF01BF68141D697067728B876FCAB5BD46E98B48A13B0`
  - `side.png` SHA-256 `DEEC36F927D4D298723212A1A70C6E465465E82ED07D522FBD6B41B186A59B4A`
- **tanks/drum/overlay**
  - `top.png` SHA-256 `353A0735EA6B0EA3CE26BC3063F7439BFE4F8421710FA89008B8A6A57C6295D2`
  - `bottom.png`/`side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tanks/jug/colored**
  - `top.png` SHA-256 `32B84BD8DB01D134F0A6A82F5AF7A63B40708A57720F4E238E0999EA82747569`
  - `sides.png` SHA-256 `A525268C169B38358F0F1DA02DAF9C28ADC7A2E5D9DABFB45DF917F0BA2C02D9`
  - `insides.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `bottom.png` SHA-256 `CCA96EDD07868F74CD934BC7695D6F9C0587363135D5BF6E1E31F76476D794DB`
- **tanks/jug/overlay**
  - `bottom.png`/`insides.png`/`sides.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `top.png` SHA-256 `F10E037C9301FFC100785BF586B88DA43A9FA549E60A18AB8DE9FDE010963940`
- **tanks/logistics/colored**
  - `bottom.png` SHA-256 `07DA6FADFD8C42BBEB8DD0F1B07A7B48EC08D76ECE9FB49EC793AB55D01E7D23`
  - `top.png` SHA-256 `633B57DA65FAD5F0F604C48806221479E0EAB9512FD514789D3520C513782547`
  - `side.png` SHA-256 `F348ACE8E2D98ED701A060A87C4C66EC25B708449CD96611B66AA01CC9C595F1`
- **tanks/logistics/overlay**
  - `side.png` SHA-256 `839D7A44D8233D40ECB821128D21B59D0CB1315D30581F13F2B099F2DCD8001E`
  - `bottom.png`/`top.png` SHA-256 `C9A11FA46A0D9C379C3DBB783FFF383769239E0CBC31284274C4D556BDE8745B`
- **tanks/measuring_pot/colored**
  - `insides.png` SHA-256 `AA356C3C248065AE7ECD95DC990BBD027C3DFFDD12A1AC53D2E43092AE365FCE`
  - `bottom.png`/`top.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `sides.png` SHA-256 `FC743390EF90E9B33721DD2811765F49C2354FE5612D222D0DA36BF9955A0A54`
- **tanks/measuring_pot/overlay**
  - `bottom.png`/`insides.png`/`sides.png`/`top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **tanks/plasticcan/colored**
  - `top.png` SHA-256 `4B5F48D000E54859F8271EEE6EBDEADC63BF7BC9D40E08ACEBE6161298EDC19F`
  - `bottom.png`/`side.png` SHA-256 `C696979C208E967F0FB43E2FC1D15D70209C4854B4B61AA3608EABF03F85C754`
- **tanks/plasticcan/overlay**
  - `bottom.png`/`side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `top.png` SHA-256 `9F726CE665F1B8F9899814225917F201CE16311C7648C45D79E561E81432FAE0`
- **tanks/thermos/colored**
  - `top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `bottom.png` SHA-256 `53AA09D7D49172DA2701152FEC38F932A84835D9758ECD6821C3A9D024857DBF`
  - `side.png` SHA-256 `DF1D3C727E965DEEEE4CE13A6670FDFB3F77AAFF80E735F2A1ED489F38114412`
- **tanks/thermos/overlay**
  - `bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `top.png` SHA-256 `4B00DAEF03D1607D96C336740ED871A06619BE08A69DE7D93C4C931BFADEC07A`
  - `side.png` SHA-256 `56D407A6F3D95BA437B7FC731966F6FD28FEA6B4B105CE84EAC699EF27D6A9E5`


### P12-H03 S9 batch 1: storage_item container textures (2026-09-17)

Same pinned source and license as S4-S8 (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). Catalog audit: authority is each class's `Textures.BlockIcons.CustomIcon` call in the pinned legacy tree (catalog texture field empty or untrusted). Fixed-texture sets imported (133 PNGs, bytes unchanged): `machines/lockers/{normal,charging}`, `machines/drawers/quad`, `machines/endergarbage/{bin,dump}`, `machines/massstorage/{standard,logistics,barrel,box,inserter}`, `machines/safes/{mechanical,keylocked}` (including the unported colored_open/overlay_open sets, imported bytes-only), `machines/automation/{hopper,queuehopper}`, `machines/extenders/{filter_slots,filter_prefix}`, `machines/pipelines/item`, `iconsets/CRATE.png` as `crates/crate.png`. Rows covered (37 storage_item rows off the iron_block placeholder): lockers 7300183/7500184, drawer quad 4000185, safes 2000179/3000180, mass storage standard 6000186 / logistics 6200187, barrels 6983-6992/6997-6999 (13 tiers, shared set), boxes 6993-6996 (4 tiers, shared set), hoppers 8000190/8200191, ender garbage 32709/32710, storage inserter 32751, loot crate 32110, filters 30256-30259, item pipeline endpoint 10060. Book shelves 7100188/7000226/7900227/7800228 and bottle crates 8600189/8700229 (6 rows) render as the D136 material placeholder (material-tinted plank/casing icons). Intentional exclusions: chest rows 0177/500178/32745 keep the placeholder (legacy TESR chest model with 64x64 entity sheets, no block textures; no D145 chest geometry yet); safes colored_open/overlay_open not referenced (lid state player-driven, no D145 channel); hopper/queuehopper facing output side has no texture difference (uniform cube shell). Facing rows (lockers, drawers, safes, mass storage, filters, item pipeline) use the six-direction facing blockstate; hopper/queuehopper/endergarbage/inserter/loot-crate use the default variant. Visual inspection: locker/safe fronts, hopper side, barrel front, crate - machine surfaces only, no logo. Total S9 batch 1: 37/44 storage_item rows off the iron_block placeholder (44/44 addressed, 3 chests intentionally deferred).
- **lockers\normal**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/overlay/front.png` SHA-256 `2660369D62E9C5C7364CAED24D1C83CB5720CEFAE3D1D6AFF1A26849B667E04E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/colored/front.png` SHA-256 `8F2D6B21E56E98018F117D11206FAAC3D77A225C455E5647EB3735BE32A7FBBC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/normal/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/normal/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **lockers\charging**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/colored/front.png` SHA-256 `228D7A251E452124863CF39FA7423C78D7679770A9FF3CE211270CA17187B3DA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/overlay/front.png` SHA-256 `2660369D62E9C5C7364CAED24D1C83CB5720CEFAE3D1D6AFF1A26849B667E04E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lockers/charging/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lockers/charging/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **drawers\quad**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/colored/front.png` SHA-256 `AC56D3E0A07B6FBDD032C04DBE05AA4BCB217A71ED1EDC67A867D70F657BABC8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/drawers/quad/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/drawers/quad/overlay/front.png` SHA-256 `DFBC6B592662D3B15D7797ED42A48F377A3F59329C927FA660C86DE4FF90326E`
- **endergarbage\bin**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/overlay/side.png` SHA-256 `3078282A2680D2BDFE2B57A5A582CE928D3AC2B9B9AF41D8EDE9A8FB1C9056D2`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/overlay/top.png` SHA-256 `3978EA9AFE6BFC3E2DE5C52BA70133B78FD51FF849C3461890B6C630DAAB777C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/overlay/bottom.png` SHA-256 `E8CD54840D80BE4666AD4206FEDEC84054136518171A68E93E1F63ED4D6B6040`
- **endergarbage\dump**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/dump/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/dump/overlay/bottom.png` SHA-256 `0D572608818C7EE19E733DE4CC9F67AEC31CE5302467D30B948D2A2AD2BF66D6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/dump/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/dump/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/dump/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/dump/overlay/side.png` SHA-256 `D79C63123CCD1437109096C637C12A0245139246CB777116A8186BAD33E16123`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/dump/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/dump/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/dump/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/dump/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/dump/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/dump/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **massstorage\standard**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/colored/front.png` SHA-256 `6A86DFA00C65EB3D5884C3C436D2A16EABF01D4DAC2CC0964E0835C21449D763`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/overlay/front.png` SHA-256 `985EC4BA29BF70560E076DB727E3444BF3E37B1E934C9219DC8E8B90FD5C1B67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/standard/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/standard/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **massstorage\logistics**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/colored/bottom.png` SHA-256 `07DA6FADFD8C42BBEB8DD0F1B07A7B48EC08D76ECE9FB49EC793AB55D01E7D23`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/overlay/bottom.png` SHA-256 `4878B4C3302A9C9C2225107BA51C3A16B62918D53225BC3DFB1CA8835E49F5D7`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/colored/top.png` SHA-256 `633B57DA65FAD5F0F604C48806221479E0EAB9512FD514789D3520C513782547`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/overlay/side.png` SHA-256 `8177AA67FC7FEDB5A8FD2DCBECF1725966701A52827FB675C6A3095A4E2F3152`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/overlay/back.png` SHA-256 `8EF20CF21C71DA8D43257CA8A051F9C6822BDED78000ADF3B619F4C3D18943F6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/colored/back.png` SHA-256 `DC86A74EB29BEE4E69170C87FD3682650DC9C9599CE589168C73E7ECEA2513B7`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/overlay/front.png` SHA-256 `F20AD3F536D930DE04377B6DD0BF5413A2088536119A930E99B80D0DC8534370`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/colored/side.png` SHA-256 `F348ACE8E2D98ED701A060A87C4C66EC25B708449CD96611B66AA01CC9C595F1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/colored/front.png` SHA-256 `F378CC9FA9CD07E1CE116A056B730181E7608CF7C660C0282965274B5600D5E6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/logistics/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/logistics/overlay/top.png` SHA-256 `FA135127AE01FD01A687AE52246C0F402DC0AD1FCA6F0C8DEE437FDB2E14D849`
- **massstorage\barrel**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/overlay/back.png` SHA-256 `1811B125F6615A5D2BEB449D0DA4067F865608DFD131CC276C67DB4A3E50A1F1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/overlay/side.png` SHA-256 `1811B125F6615A5D2BEB449D0DA4067F865608DFD131CC276C67DB4A3E50A1F1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/colored/front.png` SHA-256 `406995D1F3EEF24DC6DADD75D39B10ADC93F160754DA6C9F90C1618AD0EA70CA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/colored/bottom.png` SHA-256 `6EC21C5CCDC13F6F074C33EC28B681B99BB68FA74B21E5AFD506A09516CFFCA6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/colored/top.png` SHA-256 `6EC21C5CCDC13F6F074C33EC28B681B99BB68FA74B21E5AFD506A09516CFFCA6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/colored/back.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/colored/side.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/barrel/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/barrel/overlay/front.png` SHA-256 `AC0E8CFC56BA441D96B5F62BDDB82222976768E0B510727829693A2362CB811B`
- **massstorage\box**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/colored/bottom.png` SHA-256 `1F2635E1A253E479026542909EF5E14C962AC305140CD8245CB7F1C3A9C8A039`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/colored/side.png` SHA-256 `2FF7746F36454146143EB06CA6EFFAA7E0F2D04EF384456390CFFA8829CD820B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/colored/front.png` SHA-256 `8861D5195872FD1A5F251A4B896A9CA985D97269E75C44D09D2114E97B463EFB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/overlay/bottom.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/colored/back.png` SHA-256 `CA98B526D6F0BF179555DB0A1E1F5C38C1E74598F32BFCF5D74F7A81FABE58B4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/overlay/front.png` SHA-256 `DF5779C8BD7568AAA1808F340077E9D89DD09003BBB8F13BA265833D2945E8B9`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/box/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/box/colored/top.png` SHA-256 `EC91A9B89FC374C9E5B17764A7AE7D06B3906CD7155C1EF9790CBB2C86CA5691`
- **massstorage\inserter**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/inserter/colored/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/inserter/colored/sides.png` SHA-256 `0A6921473D152B1DA14DCA3CBB34FCF9E9B3100D215835EDA01432D77E15C228`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/massstorage/inserter/overlay/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/massstorage/inserter/overlay/sides.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **safes\mechanical**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/overlay/front.png` SHA-256 `411353D97C020EE3E96F7C393B0C4290B3E9FF888594821C09DAFF886E6E2088`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/colored/back.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/colored/side.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/colored/front.png` SHA-256 `D11C0AC9ACE3CB73C353E6A5B1A81FDE432B3741E6BB5E96F719814D81AFB8A3`
- **safes\keylocked**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/overlay/front.png` SHA-256 `7031C2B01051450CC9BC024930F2527D9862F05ED6ACE2D5922529C001138646`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/overlay_open/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/overlay_open/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/overlay_open/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/overlay_open/front.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/overlay_open/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/overlay_open/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/colored_open/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/colored_open/back.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/colored_open/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/colored_open/side.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/colored/back.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/colored/side.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/colored_open/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/colored_open/front.png` SHA-256 `CEDC82A513A3C8E57EA5788738B75FFA2401DA8ECAFF61D79D5D7C1C1350E080`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/safes/keylocked/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/keylocked/colored/front.png` SHA-256 `D11C0AC9ACE3CB73C353E6A5B1A81FDE432B3741E6BB5E96F719814D81AFB8A3`
- **automation\hopper**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/hopper/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/hopper/overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/hopper/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/hopper/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/hopper/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/hopper/overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/hopper/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/hopper/colored/side.png` SHA-256 `1F673B0BCA5989337468991AA090D1FFD2F72F9A63E3562968259585F60A17E0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/hopper/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/hopper/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/hopper/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/hopper/colored/top.png` SHA-256 `F3250AE022B5247050B6405C390FCF2994D613DCEEDD2E0862B1D161A3F768BA`
- **automation\queuehopper**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/queuehopper/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/queuehopper/overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/queuehopper/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/queuehopper/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/queuehopper/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/queuehopper/overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/queuehopper/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/queuehopper/colored/side.png` SHA-256 `72794AA151553C5658E07B3670C7D48A335BA8C8B8125DA9E714DC8EFCC2C496`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/queuehopper/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/queuehopper/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/automation/queuehopper/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/automation/queuehopper/colored/top.png` SHA-256 `F3250AE022B5247050B6405C390FCF2994D613DCEEDD2E0862B1D161A3F768BA`
- **extenders\filter_slots**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_slots/colored/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_slots/colored/in.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_slots/colored/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_slots/colored/out.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_slots/overlay/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_slots/overlay/in.png` SHA-256 `784F311CCAB7C7ED69C409DF77A8F1A1CFC4DD581BBA87BA55E68AC96B5EB1D6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_slots/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_slots/overlay/side.png` SHA-256 `A681CC7CE3D38D9F79E6DCB72771E5DC85F0CB8AB180DF67ADB8D102D290C1DB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_slots/overlay/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_slots/overlay/out.png` SHA-256 `C42D7A2324F8823FBEA4313920D84E2A44B1C5DF54FD629F26954F1872EFC91C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_slots/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_slots/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **extenders\filter_prefix**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_prefix/colored/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_prefix/colored/in.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_prefix/colored/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_prefix/colored/out.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_prefix/overlay/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_prefix/overlay/in.png` SHA-256 `31F5A78C245EE9125511837DAEB67350FEB93B6960516E1CA9A1333792CA5D3B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_prefix/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_prefix/overlay/side.png` SHA-256 `C32C9D732FEF326D60FCC83CC96A9CBC9E55E45E8421103543A3B7B20DDA7A5C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_prefix/overlay/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_prefix/overlay/out.png` SHA-256 `C42D7A2324F8823FBEA4313920D84E2A44B1C5DF54FD629F26954F1872EFC91C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/filter_prefix/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/filter_prefix/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **pipelines\item**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/item/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipelines/item/overlay/back.png` SHA-256 `387EB6F05361F06D5B46720A9F4DD6AECD57EC055F42C11DC9CB765AA4577C89`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/item/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipelines/item/overlay/front.png` SHA-256 `A040F34AE0286407746914FFFF46DB04D8B29DECBE135B18544653DC3F433A7B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/item/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipelines/item/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/item/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipelines/item/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/item/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipelines/item/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/item/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipelines/item/overlay/side.png` SHA-256 `F00B54128AC00834B2D1BC7B9C94CE3B7945856360E7E33E1E899CF90CD7AF50`
- **crates**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/CRATE.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/crates/crate.png` SHA-256 `FA9914F6C40FDC9917ECEDBE41D9ABC20C908CEB739B8098790D06132B1DB10A`

### P12-H03 S9 batch 2: multiblock_storage + multiblock_processor textures (2026-09-17)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). Catalog audit: NBT_TEXTURE names in Loader_MultiTileEntities are the authority; TileEntityBase10MultiBlockMachine extends MultiTileEntityBasicMachine (machines/basicmachines/&lt;name&gt;/colored+overlay+overlay_active scheme), TileEntityBase10MultiBlockBase resolves machines/multiblockmains/&lt;name&gt;/colored{,_front}/overlay{,_front}/{bottom,top,side}, MultiTileEntityAneutronicFusion uses iconsets/ANEUTRONIC_FUSION_* cubes. Sets imported (413 files, bytes unchanged; overlay_active fronts of this batch are static 16x16, no mcmeta in legacy; legacy overlay_running sets not imported, matching the S8 convention). Rows covered (57 rows off the iron_block placeholder): multiblock_storage tank wood 17001 + tank metal 24 tiers (17002-17007/17022-17027/17042-17047/17062-17067, shared tankmetal set, front-set on the controller face); multiblock_processor basicmachines-scheme controllers 17000/17100-17114/17198/17199 (18, active variant swaps to overlay_active), multiblockmains-scheme rows crucibles 17302-17312 (8), von Neumann-Graagg 17996, logistics core 17997, lightning rod 17998, bedrock drill controller 17999 (12), aneutronic fusion power cells 14600/14601 (cube bottom/top/sides). Multiblock-main facing uses the six-direction facing blockstate with the front set on north. Visual inspection: crucible front, fusion reactor overlay_active - machine surfaces only, no logo. Total S9 batch 2: 25/25 multiblock_storage + 32/32 multiblock_processor rows off the iron_block placeholder.
- **basicmachines\cokeoven**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay/front.png` SHA-256 `429DA649536BD4FDB733FEDFCDFBE62F4772854923B218B63272FCBAA78D41DC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay_active/back.png` SHA-256 `62C306DA0CB0C3D53D6A4A0714ABF5506DCB903B3DB0D3334A692057701079E1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay/back.png` SHA-256 `62C306DA0CB0C3D53D6A4A0714ABF5506DCB903B3DB0D3334A692057701079E1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay_active/front.png` SHA-256 `74DC68C748B5FBB4B9E4384379874AFBA75150D411490ACCC817AFE5DB661665`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay_active/bottom.png` SHA-256 `76186F462C1CFD28F9E7AB0C64BA7A2B9A6B22AA2C1C6F8B1783C3E4D1BAF890`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay_active/right.png` SHA-256 `76186F462C1CFD28F9E7AB0C64BA7A2B9A6B22AA2C1C6F8B1783C3E4D1BAF890`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay/bottom.png` SHA-256 `76186F462C1CFD28F9E7AB0C64BA7A2B9A6B22AA2C1C6F8B1783C3E4D1BAF890`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay/right.png` SHA-256 `76186F462C1CFD28F9E7AB0C64BA7A2B9A6B22AA2C1C6F8B1783C3E4D1BAF890`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/colored/back.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/colored/bottom.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/colored/front.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/colored/left.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/colored/right.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/colored/top.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay_active/left.png` SHA-256 `FAD3E60B6B04B1C79C62C11A80BED045ACFC092800AA47D1F5E8132106099237`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay_active/top.png` SHA-256 `FAD3E60B6B04B1C79C62C11A80BED045ACFC092800AA47D1F5E8132106099237`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay/left.png` SHA-256 `FAD3E60B6B04B1C79C62C11A80BED045ACFC092800AA47D1F5E8132106099237`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cokeoven/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cokeoven/overlay/top.png` SHA-256 `FAD3E60B6B04B1C79C62C11A80BED045ACFC092800AA47D1F5E8132106099237`
- **basicmachines\largecentrifuge**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay_active/right.png` SHA-256 `1D176581C0604AF5B9F5984EB853A88811411CB1C95E5FB9F069B26841ED43E0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay/right.png` SHA-256 `1D176581C0604AF5B9F5984EB853A88811411CB1C95E5FB9F069B26841ED43E0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay_active/back.png` SHA-256 `2C23CEC93C260404295CD677011A06E8DA81A089B2B844A52980CD970EE2FD3E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay/back.png` SHA-256 `2C23CEC93C260404295CD677011A06E8DA81A089B2B844A52980CD970EE2FD3E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay_active/left.png` SHA-256 `65F81FF3BDCF9EADF1946EB0BD756FBE260BF1E5A56C7C84A88D3D2C57766710`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay/left.png` SHA-256 `65F81FF3BDCF9EADF1946EB0BD756FBE260BF1E5A56C7C84A88D3D2C57766710`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay_active/top.png` SHA-256 `74B9B1182BD42A14B99B728B36098292315F16528789CCCBCB5999592B1EDFD2`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay/top.png` SHA-256 `74B9B1182BD42A14B99B728B36098292315F16528789CCCBCB5999592B1EDFD2`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay_active/bottom.png` SHA-256 `9EBF66F9E5FF728C63DB579AF93FECA54F0A646A48B489019D25DEEADD46A021`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay/bottom.png` SHA-256 `9EBF66F9E5FF728C63DB579AF93FECA54F0A646A48B489019D25DEEADD46A021`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay_active/front.png` SHA-256 `AB51C1D5AF060A944C5EE0867D92202AC3A6329C842EAA34F2C1178E5AD591E7`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/overlay/front.png` SHA-256 `C63A21C0561875F408E112FF0D957DF42667F25A8FAD980CF538CDD6FCAB87DE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecentrifuge/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecentrifuge/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\distillationtower**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay/front.png` SHA-256 `28CA413CA5F2D6684ECDBD361A78ED39D9C203FB642833F08061E3C9F0ACAB18`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay_active/front.png` SHA-256 `29B4E009461FB5640035BB12FD97D07143DAD723C8F0731FACDCAE4962096F44`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay_active/back.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay_active/left.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay_active/right.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay/back.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay/left.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay/right.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay_active/top.png` SHA-256 `AB65E83B4133BA41994A0AF9DD1718B1AB677E7F674D4D76FA6F105C60DDD1A1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay/top.png` SHA-256 `AB65E83B4133BA41994A0AF9DD1718B1AB677E7F674D4D76FA6F105C60DDD1A1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay_active/bottom.png` SHA-256 `E8E039F30126ABA855CF9FF7FAB12D940C35F1A210C08E18B7884705DD92450C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/distillationtower/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/distillationtower/overlay/bottom.png` SHA-256 `E8E039F30126ABA855CF9FF7FAB12D940C35F1A210C08E18B7884705DD92450C`
- **basicmachines\largemixer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay/front.png` SHA-256 `0E52399CF5FD1AB68118072B6E3BDA0A25D6864A41905D39BB7447AEAC9307BB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay_active/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay_active/front.png.mcmeta` SHA-256 `978C20164FF7E984525F1DBF9235ADB3DD33213028231A5376942E3085B3FD3A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemixer/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemixer/overlay_active/front.png` SHA-256 `E7340BDFD7D29969ACA693820B0752DB6E89E6ACBD1EAB426D8E568CE90E0AD7`
- **basicmachines\largeelectrolyzer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay_active/front.png` SHA-256 `6E8F480F8B78DA5DDB2D4A208178B41BBE7C5B3F720F340BEAC328C266EA6A04`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay/front.png` SHA-256 `9E6EDCD95775D621B1A94DD84C8216058B1E55C85FA1F03E301529A139C0B705`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeelectrolyzer/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeelectrolyzer/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\largebath**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay_active/front.png` SHA-256 `1471FDA113EA746CACD3D58848CDB2B6041BE7B0AFCAC7C9139036347C2A216E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay_active/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay_active/front.png.mcmeta` SHA-256 `978C20164FF7E984525F1DBF9235ADB3DD33213028231A5376942E3085B3FD3A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay/front.png` SHA-256 `C5FFF58ABF3BD77CE8088C4A77EE40D9308E6A80860CEEE6B5869C12B017408B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largebath/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largebath/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\largecoagulator**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay_active/front.png` SHA-256 `123CA25C9CF9E2FB4C87709CF99E041EE582C66F6DD72E70DA04477066A2A4A8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay/front.png` SHA-256 `C5FFF58ABF3BD77CE8088C4A77EE40D9308E6A80860CEEE6B5869C12B017408B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecoagulator/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecoagulator/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\largeoven**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay_active/front.png` SHA-256 `6276C48E70EC422F61C803C1B77CAA692D8385E002CCE6D66C9A927EBB056AF7`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay/front.png` SHA-256 `9F3FC9C743EA11A1E2E19D3CB7B05607012907B87F4C225F4BB07A2970FBEF7F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeoven/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeoven/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\largesluice**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay_active/front.png` SHA-256 `CB16D7183A4757D0F6F937446743AD60BD3C43747D0F74A330F686132B6E3D35`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesluice/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesluice/overlay/front.png` SHA-256 `EE5C86B3E5053FF589CA046BA4D8D6E330AEFC74BAB76C9579363FA9F94F1504`
- **basicmachines\largecrusher**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay/front.png` SHA-256 `444990575731EAD4034705535BF29E2CBFEE6924AEED8F4932C5147AEF5C9F4F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay_active/front.png` SHA-256 `4FEABFAD7EFE9859C783FA962920989CD791C8AEDD8F7375D80F8202C33223B9`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largecrusher/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largecrusher/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\largeshredder**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay_active/front.png` SHA-256 `46CD0795CF2F08A0787609C03F8639E3A4E1AA0598DE4CFA8405BCE6AED8C9FB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay/front.png` SHA-256 `BD95B743FF65985A6A20128CB4088081507857537C93E8A24C67A67C507AB1FE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeshredder/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeshredder/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\implosioncompressor**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay_active/front.png` SHA-256 `5288C13C9F6064C9AB57B6363E320BEB04D1E928439DDF5DC88F0914A860DD5D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay/front.png` SHA-256 `57993E8CDE031481874E028700EE1EE4D697204E01275EEA81E5C620C13A388B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/implosioncompressor/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/implosioncompressor/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\cryodistillationtower**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay/front.png` SHA-256 `28CA413CA5F2D6684ECDBD361A78ED39D9C203FB642833F08061E3C9F0ACAB18`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay_active/front.png` SHA-256 `29B4E009461FB5640035BB12FD97D07143DAD723C8F0731FACDCAE4962096F44`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay_active/back.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay_active/left.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay_active/right.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay/back.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay/left.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay/right.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay_active/top.png` SHA-256 `AB65E83B4133BA41994A0AF9DD1718B1AB677E7F674D4D76FA6F105C60DDD1A1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay/top.png` SHA-256 `AB65E83B4133BA41994A0AF9DD1718B1AB677E7F674D4D76FA6F105C60DDD1A1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay_active/bottom.png` SHA-256 `E8E039F30126ABA855CF9FF7FAB12D940C35F1A210C08E18B7884705DD92450C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/cryodistillationtower/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/cryodistillationtower/overlay/bottom.png` SHA-256 `E8E039F30126ABA855CF9FF7FAB12D940C35F1A210C08E18B7884705DD92450C`
- **basicmachines\largeautoclave**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay_active/front.png` SHA-256 `118A04E8AFC9F009B1E983AEB02AE9DA30261CCBFCB076F9976DB96BAD0C8C3C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay/front.png` SHA-256 `CE1F88C036D82139A6BE18EC23328AB7F6193DC464E808E05E26FED0348ED768`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largeautoclave/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largeautoclave/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\largefermenter**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay/front.png` SHA-256 `A10C7ED6829D539AEA0D2D7A5FBA163B0D1564DB10AD93569727794BB0714190`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay_active/front.png` SHA-256 `C5AD78C81BA3C132BA48DBB185390CC2B7CA3C7EB70D065250CB7174FFE0460C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay_active/bottom.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay/bottom.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largefermenter/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largefermenter/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **basicmachines\largesqueezer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay_active/front.png` SHA-256 `E3FD010A9A701FBD1CAC7E67A8EF35496175728B65C87F6BD9D2BCB9FC9E4097`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largesqueezer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largesqueezer/overlay/front.png` SHA-256 `FB9305309A88BF514FEE35390694930F7784C865D7ACC6220FFAC404CE5AD5B6`
- **basicmachines\fusionreactor**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay/front.png` SHA-256 `51C05C6F5C7869E2C565EE100156A0AE7E5DCFD464CF08CFFBC617C037A7CA79`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay_active/front.png` SHA-256 `C14008CD5EF19BB1DE5EC61B2423DE71D37930902E8B5DA3DC506DEB37962E23`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/colored/back.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/colored/bottom.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/colored/front.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/colored/left.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/colored/right.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/colored/top.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay_active/bottom.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay/bottom.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/fusionreactor/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/fusionreactor/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
- **basicmachines\largemassfab**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay/front.png` SHA-256 `1533E6E9610E98ED2BA9163B39D6370BE0C97EEE9808BE971ABD8103665D78BE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay_active/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay/bottom.png` SHA-256 `15FB2093E598DE0C7BC89B7CBA52114D8DE4115DA2E2432BB0FC0EAA3C5E8AD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay_active/front.png` SHA-256 `2EFD0B5FC366DDCFAF89231730E01571CCF91DFCFC0FCA8B8749B8483B656C50`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/colored/back.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/colored/bottom.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/colored/front.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/colored/left.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/colored/right.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/colored/top.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay_active/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay_active/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay_active/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay_active/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay/back.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay/left.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay/right.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/largemassfab/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/largemassfab/overlay/top.png` SHA-256 `D84BB6FBB057C3C20A45C2234925AF0970FD674D14EF5BF0F348B5BCDD160010`
- **multiblockmains\tankwood**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay/top.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay_front/side.png` SHA-256 `50D66EB5CB4A4AAD162981044DDAC3B28260CE8B839159F8EC771A43FCA3429F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay_front/bottom.png` SHA-256 `7CB53218FD3A8A9E8DFE1EB08E29990993C58E1C8FF0F0E517B65C1D264161DA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay_front/top.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored_front/bottom.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored_front/side.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored_front/top.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored/bottom.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored/side.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored/top.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay/side.png` SHA-256 `C95714EAEE8B875393A7F5B22CE71D9E5B6A21596D71810ADA3873B96F95609C`
- **multiblockmains\tankmetal**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay_front/bottom.png` SHA-256 `7CB53218FD3A8A9E8DFE1EB08E29990993C58E1C8FF0F0E517B65C1D264161DA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay_front/side.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay_front/top.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
- **multiblockmains\crucible**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored_front/side.png` SHA-256 `39BE6FE649A62A4C6A714B10503B40AB305102BB6F083D6F6665105ABDC6E2D0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored/side.png` SHA-256 `39BE6FE649A62A4C6A714B10503B40AB305102BB6F083D6F6665105ABDC6E2D0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored_front/bottom.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored_front/top.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored/bottom.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored/top.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay_front/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay_front/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay_front/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
- **multiblockmains\vondagraagg**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay_front/top.png` SHA-256 `29A16B495DB80D2ABD4E65D1EC38B4E1220116ECFAD6A46637114396B427967A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay_front/side.png` SHA-256 `94ADBE03462CA420F1D9322BFFE91584FF361F7E1D1F00F5567148A5377B217D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay_front/bottom.png` SHA-256 `B41DF1E22F916ABD110733C5F5886115FFFA13012E49DE1767C38B396ECC57EC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
- **multiblockmains\logisticscore**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay_front/top.png` SHA-256 `BE30702AB014E61AD81454C26A39473146A377D6E9110BB2F722399FB37B2DB4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay_front/side.png` SHA-256 `CCA32B0DFA4B1B5855D029E57C53053F7BC751E6C2F3F9118E8F17F6119B5EC1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay_front/bottom.png` SHA-256 `D14D69DB5DEAB5C2AB323351FE5E9F573D1108CEDCA34849E8395539D9079090`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
- **multiblockmains\lightningrod**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay_front/top.png` SHA-256 `29A16B495DB80D2ABD4E65D1EC38B4E1220116ECFAD6A46637114396B427967A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay_front/side.png` SHA-256 `94ADBE03462CA420F1D9322BFFE91584FF361F7E1D1F00F5567148A5377B217D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay_front/bottom.png` SHA-256 `B41DF1E22F916ABD110733C5F5886115FFFA13012E49DE1767C38B396ECC57EC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
- **multiblockmains\bedrockdrill**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay_front/top.png` SHA-256 `140004ED343088176EC33A6801D29D04A4EE47DB43E468FF8AB32DC8C2810204`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay_front/bottom.png` SHA-256 `25E9A0E3072F72F92791E0611F70E9275CC4ABDF59C92065714C3648B53AA6BC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay_front/side.png` SHA-256 `43DE1896BEF12ED23F903714B6E62374CDFF5D7CDE869F0FC4C69D1CAFF306E8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
- **aneutronicfusion**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/ANEUTRONIC_FUSION_BOTTOM.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/aneutronicfusion/bottom.png` SHA-256 `858AB71997083690A3347C393C3A36609AAD58F785082C8AF7E12A55A477411F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/ANEUTRONIC_FUSION_SIDES.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/aneutronicfusion/sides.png` SHA-256 `9461BE6E6C966AF702A61E8CBFC739C63567BB0ABF4E02CB2D293FA2960E9494`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/ANEUTRONIC_FUSION_TOP.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/aneutronicfusion/top.png` SHA-256 `C91C40D847541E94384B22114B3E18A4827A20509F07996CDF4C5D631BE1BDFE`

### P12-H03 S9 batch 3: multiblock_part + nuclear_reactor textures (2026-09-17)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). Audit: MultiTileEntityMultiBlockPart resolves NBT_TEXTURE to machines/multiblockparts/&lt;name&gt;/&lt;design&gt;/colored+overlay/{bottom,top,side}; every GT6 registration leaves NBT_DESIGN unset so mDesign defaults to 0 - all 45 rows use design 0 of their set (per-material RGB tint not ported, D145 has no tint channel). Reactor cores keyed by legacy class (combined id tails 9300-734/9300-736 are non-numeric): MultiTileEntityReactorCore1x1/2x2 use machines/generators/reactor_core_{1x1,2x2} with face1/face2 on the axis ends, side1/side2 on the remaining sides; every MultiTileEntityReactorRod* subclass shares machines/generators/reactor_rods (sides/top + overlay). Sets imported (148 PNGs, bytes unchanged). Rows covered 94/94: multiblock_part firebricks 18000, wood wall 18001, metal walls 18002-18012, dense metal walls 18022-18032, coils 18040-18045, centrifuge 18100, heat acceptor 18101, distillation tower parts 18102, bedrock drill head 18103, lightning rod parts 18104, electrolyzer parts 18105, sluice parts 18106, crusher wheels 18107, shredder blades 18108, processor units 18200-18204, ventilation unit 18299; nuclear_reactor cores 9200/9300-734/9300-736 and rods 9201-9204/9210-9261/9310-9361/9410-9441. Facing: reactor cores use the six-direction facing blockstate; parts and rods are uniform cubes. Visual inspection: coil side hatch, core 1x1 face1 - machine surfaces only, no logo. Total S9 batch 3: 45/45 multiblock_part + 49/49 nuclear_reactor rows off the iron_block placeholder.
- **multiblockparts\fire_bricks\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/firebricks/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/fire_bricks/0/overlay/side.png` SHA-256 `62C306DA0CB0C3D53D6A4A0714ABF5506DCB903B3DB0D3334A692057701079E1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/firebricks/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/fire_bricks/0/overlay/bottom.png` SHA-256 `76186F462C1CFD28F9E7AB0C64BA7A2B9A6B22AA2C1C6F8B1783C3E4D1BAF890`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/firebricks/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/fire_bricks/0/colored/bottom.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/firebricks/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/fire_bricks/0/colored/side.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/firebricks/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/fire_bricks/0/colored/top.png` SHA-256 `B0A5A36BBC4A8F392F602EFCC7E87E3761EE27097D35FEAE2045F6A1C535947F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/firebricks/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/fire_bricks/0/overlay/top.png` SHA-256 `FAD3E60B6B04B1C79C62C11A80BED045ACFC092800AA47D1F5E8132106099237`
- **multiblockparts\wood_wall\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/woodwall/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/wood_wall/0/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/woodwall/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/wood_wall/0/overlay/top.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/woodwall/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/wood_wall/0/colored/bottom.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/woodwall/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/wood_wall/0/colored/side.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/woodwall/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/wood_wall/0/colored/top.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/woodwall/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/wood_wall/0/overlay/side.png` SHA-256 `C95714EAEE8B875393A7F5B22CE71D9E5B6A21596D71810ADA3873B96F95609C`
- **multiblockparts\metal_wall\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwall/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwall/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall/0/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwall/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwall/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall/0/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwall/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall/0/overlay/side.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwall/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall/0/overlay/top.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
- **multiblockparts\metal_wall_dense\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwalldense/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall_dense/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwalldense/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall_dense/0/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwalldense/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall_dense/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwalldense/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall_dense/0/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwalldense/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall_dense/0/overlay/side.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/metalwalldense/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/metal_wall_dense/0/overlay/top.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
- **multiblockparts\coil\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/coil/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/coil/0/overlay/top.png` SHA-256 `1C728F33321120C22577973EB071B5AB17BFFF183882D98EF2306BC8C4226BDC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/coil/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/coil/0/overlay/side.png` SHA-256 `4EBAFBBC785866D9256F86C10447E92749590FB2ACC181506E434A4A9678A3E4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/coil/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/coil/0/overlay/bottom.png` SHA-256 `59C6A41FADC4A830809BD8E57F8755BFA6E7FC1A88CB45F730333CF8A41331C2`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/coil/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/coil/0/colored/side.png` SHA-256 `6E4AB5F32DC13A15C65C700BBEAFAA683927B587C4C9BFC772D49B79CF7021CB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/coil/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/coil/0/colored/bottom.png` SHA-256 `9C6D5B39388AEE55BAA2BA1B158FE06A3309858B5D58919865E7032D8A4CD622`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/coil/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/coil/0/colored/top.png` SHA-256 `A3B7695537455FCAF89F72964FEDEF6E2AF1E9F724A59014E38B446AF38869E6`
- **multiblockparts\centrifuge_parts\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/centrifugeparts/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/centrifuge_parts/0/overlay/side.png` SHA-256 `A9FDB651EFCB170F70F37762ECA8D9BD0E165CA66C7700B532BC4E9AF3469915`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/centrifugeparts/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/centrifuge_parts/0/overlay/bottom.png` SHA-256 `B381C7481C4B9D289F1A2579AE4971C98ED2E1F8F90ACFFB8E4D0F83CA3EE7C3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/centrifugeparts/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/centrifuge_parts/0/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/centrifugeparts/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/centrifuge_parts/0/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/centrifugeparts/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/centrifuge_parts/0/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/centrifugeparts/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/centrifuge_parts/0/overlay/top.png` SHA-256 `FAC6FF729A7F15C8B6DAB907B2584495E73A4E4F5B164243EF3A066CD6587C31`
- **multiblockparts\electrolyzer_parts\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/electrolyzerparts/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/electrolyzer_parts/0/overlay/side.png` SHA-256 `1D9142E4AA936366488A0F96F4DB04D86A2F061100F388CC020653709B192FEA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/electrolyzerparts/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/electrolyzer_parts/0/overlay/bottom.png` SHA-256 `467F5936D33A6CB0A0B87105A76472B7EBF938F1D838BEFCE1906D4998FC25D0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/electrolyzerparts/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/electrolyzer_parts/0/overlay/top.png` SHA-256 `CE139E6CDAC029755CA150D5E208C9ECA8CBFE8A32A1397CC3EF29242666EBD3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/electrolyzerparts/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/electrolyzer_parts/0/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/electrolyzerparts/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/electrolyzer_parts/0/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/electrolyzerparts/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/electrolyzer_parts/0/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **multiblockparts\heat_acceptor\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/heatacceptor/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/heat_acceptor/0/overlay/side.png` SHA-256 `1DAFCB5D80B68EE46D12AE223B778B235AD6B88F60B5585285720B8625109BDB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/heatacceptor/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/heat_acceptor/0/overlay/bottom.png` SHA-256 `5D7231E3DF9F3FB2C15874FD7C64F17FD3FD1CEAE0591E1006EA9E34CE33B9A5`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/heatacceptor/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/heat_acceptor/0/overlay/top.png` SHA-256 `6CDF1F7416F2C4AA424318362A7B69D02BD47AF6663DCA2F991E72B7B690FB9D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/heatacceptor/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/heat_acceptor/0/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/heatacceptor/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/heat_acceptor/0/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/heatacceptor/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/heat_acceptor/0/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **multiblockparts\distillation_tower_parts\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/distillationtowerparts/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/distillation_tower_parts/0/overlay/side.png` SHA-256 `97FF29785F50FDC3F8E703E67FB1E5B73AC066B7DA9DBA136406C6ACE52F22A4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/distillationtowerparts/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/distillation_tower_parts/0/overlay/top.png` SHA-256 `AB65E83B4133BA41994A0AF9DD1718B1AB677E7F674D4D76FA6F105C60DDD1A1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/distillationtowerparts/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/distillation_tower_parts/0/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/distillationtowerparts/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/distillation_tower_parts/0/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/distillationtowerparts/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/distillation_tower_parts/0/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/distillationtowerparts/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/distillation_tower_parts/0/overlay/bottom.png` SHA-256 `E8E039F30126ABA855CF9FF7FAB12D940C35F1A210C08E18B7884705DD92450C`
- **multiblockparts\bedrock_drill\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/bedrockdrill/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/bedrock_drill/0/overlay/top.png` SHA-256 `54565C6688ED483CF03F6F53FDA25CFDF0D110517F2524B070EBEF3867788EBF`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/bedrockdrill/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/bedrock_drill/0/overlay/bottom.png` SHA-256 `7170D4E17B632B9D0D8E020FEB71C4AD7D3B2FADFBA9D7715822AE516247ECC1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/bedrockdrill/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/bedrock_drill/0/overlay/side.png` SHA-256 `A54235D524EE3D385FF5A429C2C66C1920F99AC1CABE58906895EE8D40BB817E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/bedrockdrill/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/bedrock_drill/0/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/bedrockdrill/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/bedrock_drill/0/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/bedrockdrill/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/bedrock_drill/0/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
- **multiblockparts\lightning_rod\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/lightningrod/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/lightning_rod/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/lightningrod/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/lightning_rod/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/lightningrod/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/lightning_rod/0/overlay/side.png` SHA-256 `3CF5ABFAD9EEEA45BB64D71B4391C58A4A2059C173F03FB8EF75383FE77F72F1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/lightningrod/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/lightning_rod/0/overlay/bottom.png` SHA-256 `40B49E9A3738A361078B185E641F4E2AB2FF3E5EA69FAFE7107CC586DB25598E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/lightningrod/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/lightning_rod/0/overlay/top.png` SHA-256 `545EC2565E991BA9D29E9094489BED7577EB4B5D36D672066F513F872B148EFB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/lightningrod/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/lightning_rod/0/colored/side.png` SHA-256 `A6B988C32E964FCAFEB425C3F4A409F028102D7B75597F62BC97DE166DD3CB54`
- **multiblockparts\sluice_parts\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/sluiceparts/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/sluice_parts/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/sluiceparts/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/sluice_parts/0/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/sluiceparts/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/sluice_parts/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/sluiceparts/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/sluice_parts/0/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/sluiceparts/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/sluice_parts/0/overlay/side.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/sluiceparts/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/sluice_parts/0/overlay/top.png` SHA-256 `8D72688568D064061AA1593371220AF89018AF995C0F959FF7585774A8482751`
- **multiblockparts\crusher_wheels\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/crusherwheels/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/crusher_wheels/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/crusherwheels/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/crusher_wheels/0/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/crusherwheels/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/crusher_wheels/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/crusherwheels/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/crusher_wheels/0/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/crusherwheels/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/crusher_wheels/0/overlay/side.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/crusherwheels/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/crusher_wheels/0/overlay/top.png` SHA-256 `E4D15F60393BC69F0AC9CC8A76151AB13B4260C2B2E798971299425466DF0001`
- **multiblockparts\shredder_blades\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/shredderblades/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/shredder_blades/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/shredderblades/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/shredder_blades/0/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/shredderblades/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/shredder_blades/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/shredderblades/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/shredder_blades/0/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/shredderblades/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/shredder_blades/0/overlay/side.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/shredderblades/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/shredder_blades/0/overlay/top.png` SHA-256 `BA723FE68005A30CD864D8F99B88C3D9FFB5FCBEF74338ABBC561FA4905A6FBF`
- **multiblockparts\processor_versatile\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorversatile/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_versatile/0/overlay/side.png` SHA-256 `33D5C57D0E093C1B37132D0335067F0F8C7D3E6198C5CC9898A01461C049B993`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorversatile/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_versatile/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorversatile/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_versatile/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorversatile/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_versatile/0/overlay/top.png` SHA-256 `51CA0174838B5A57293926D4E1FBBF090F4A227093E5FFD732307FA3B21B16BC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorversatile/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_versatile/0/overlay/bottom.png` SHA-256 `5A07D075CBD912585D6F9643FD96682A52DED5000B8CED707D66123A2F632031`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorversatile/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_versatile/0/colored/side.png` SHA-256 `5E32810C1F3521C065D908919F0C44D8EC9650BB797554FFB2FECDE2B8F0594D`
- **multiblockparts\processor_logic\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorlogic/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_logic/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorlogic/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_logic/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorlogic/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_logic/0/colored/side.png` SHA-256 `5E32810C1F3521C065D908919F0C44D8EC9650BB797554FFB2FECDE2B8F0594D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorlogic/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_logic/0/overlay/side.png` SHA-256 `DBBCA7D5001A7B849895963DB2C3E0BF9BA5FC764C29CE9CBCEA4A3688A1ABD1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorlogic/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_logic/0/overlay/top.png` SHA-256 `ECC376170E8E2FE12BE9D7E82294E01A230DDBBD8ABE0BBF0FAC51B2B6E7CB64`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorlogic/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_logic/0/overlay/bottom.png` SHA-256 `F35793ADA38950C5E5A53E616F5B8A1537D61EBA51C164DB2C3BB3EF1EFFD05C`
- **multiblockparts\processor_control\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorcontrol/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_control/0/overlay/top.png` SHA-256 `2C356F42E6ABB3D49C7598EBFDC6FDDEC81B09584694DF65BE6709CBF038329C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorcontrol/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_control/0/overlay/bottom.png` SHA-256 `311B67234561B5C78E73F83318AF7E6088B530E70E65B9C3EE333595EE994A33`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorcontrol/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_control/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorcontrol/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_control/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorcontrol/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_control/0/colored/side.png` SHA-256 `5E32810C1F3521C065D908919F0C44D8EC9650BB797554FFB2FECDE2B8F0594D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorcontrol/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_control/0/overlay/side.png` SHA-256 `E484C2F27C3050562B4A03F183048A1293753BEA55C38779BA80F86E278310CF`
- **multiblockparts\processor_storage\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorstorage/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_storage/0/overlay/top.png` SHA-256 `17D5746242154951F03235CD186F73B6592DD3D35542DCA1BC1A1C69377B899C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorstorage/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_storage/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorstorage/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_storage/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorstorage/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_storage/0/overlay/side.png` SHA-256 `4B4DB95DA772C9648E56C8A038CAF24C11F1332911838C2A7EA6ECA2C6ED91BE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorstorage/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_storage/0/colored/side.png` SHA-256 `5E32810C1F3521C065D908919F0C44D8EC9650BB797554FFB2FECDE2B8F0594D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorstorage/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_storage/0/overlay/bottom.png` SHA-256 `7BD931C22F99303D3EE471060E890EBDBBB349A981562E4C407DE2D9E693FFE2`
- **multiblockparts\processor_conversion\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorconversion/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_conversion/0/overlay/bottom.png` SHA-256 `0687E19000662D90B5BE561F53A1808DEFFB0EE4580F9FF314D69869E1AE3A77`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorconversion/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_conversion/0/overlay/side.png` SHA-256 `0840BC4C2E3795C95EDA85A6B98F9AB3A1C6E46A4E82BDA2712C7BB19C9B1B1D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorconversion/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_conversion/0/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorconversion/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_conversion/0/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorconversion/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_conversion/0/colored/side.png` SHA-256 `5E32810C1F3521C065D908919F0C44D8EC9650BB797554FFB2FECDE2B8F0594D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/processorconversion/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/processor_conversion/0/overlay/top.png` SHA-256 `8FB3A7A3784A76B2A77E19D5DF5B810EFBC931A3371948E3F19712C60000732E`
- **multiblockparts\ventilation_unit\0**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/ventilationunit/0/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/ventilation_unit/0/overlay/side.png` SHA-256 `1B852A0CA2845F2D56BB1182C9A3C18F7CEEC30FC48E05F6475BA9ED207ED90F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/ventilationunit/0/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/ventilation_unit/0/colored/bottom.png` SHA-256 `2B7C2329D3CE71EC04F07DD17D9A4E1D5EE067A8B5E8B66D925D5FF9C77AF3F1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/ventilationunit/0/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/ventilation_unit/0/colored/side.png` SHA-256 `5EA50141E9D464CAC71290EB62F6B998530E6F24BA3D40F6159DC453A246254D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/ventilationunit/0/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/ventilation_unit/0/overlay/bottom.png` SHA-256 `993AF28D0354E750C6BE01140F905023BC69C32BD3F426C0AF979E27AAF91470`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/ventilationunit/0/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/ventilation_unit/0/colored/top.png` SHA-256 `CE44B7B5F7BCDBD66BD3E62D1D635FEF4AD6AB7ECAC1FFC2E7AED8A2E3D82042`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockparts/ventilationunit/0/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockparts/ventilation_unit/0/overlay/top.png` SHA-256 `ECE23FD6F6BD3FF7265BED8E51CCCF43CBDE72DCFBE74F87BCB2080BAA1D3DBD`
- **generators\reactor_core_1x1**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/overlay/face1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/overlay/face1.png` SHA-256 `2B006D1F6EC1E6D9123E153055C216CBE2A5AD9F672526540BACC2BDD0006E93`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/colored/side1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/colored/side1.png` SHA-256 `33FE99C466EFD19F6E4DCB14349690B60F49C2626F4B435799F1A0B0BFBC9AA1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/overlay/side1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/overlay/side1.png` SHA-256 `392215B8FC9A775240981C7ABFB26B380C05CEB8749BC2C56285CB80F7920F4C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/overlay/top.png` SHA-256 `4C231DE224A32522899AFAC83B43BDCD3987139961EB0C166F6C50E1892AACB6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/colored/bottom.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/colored/face1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/colored/face1.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/colored/face2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/colored/face2.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/colored/side2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/colored/side2.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/colored/top.png` SHA-256 `724B3013BFA72B04E4EEFD71ACC2D4A51F85483DF431F29289158F4F1AA93905`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/overlay/face2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/overlay/face2.png` SHA-256 `9087567907A6F2A1B7A3BE053CFBF16B61D9D4F8A412847A74B5DE51D7FC793A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_1x1/overlay/side2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_1x1/overlay/side2.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **generators\reactor_core_2x2**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/overlay/face1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/overlay/face1.png` SHA-256 `2B006D1F6EC1E6D9123E153055C216CBE2A5AD9F672526540BACC2BDD0006E93`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/colored/side1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/colored/side1.png` SHA-256 `33FE99C466EFD19F6E4DCB14349690B60F49C2626F4B435799F1A0B0BFBC9AA1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/overlay/side1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/overlay/side1.png` SHA-256 `392215B8FC9A775240981C7ABFB26B380C05CEB8749BC2C56285CB80F7920F4C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/colored/bottom.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/colored/face1.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/colored/face1.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/colored/face2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/colored/face2.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/colored/side2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/colored/side2.png` SHA-256 `4F8004F09DC2EF5F20ECA50EFD1E691B2650B7B15E173FB95997619F79719332`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/overlay/face2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/overlay/face2.png` SHA-256 `9087567907A6F2A1B7A3BE053CFBF16B61D9D4F8A412847A74B5DE51D7FC793A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/overlay/side2.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/overlay/side2.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/overlay/top.png` SHA-256 `A2593CE1FC712A29FB08D0255000AE263D429826B38D1E70E4C09617CB4C630E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_core_2x2/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_core_2x2/colored/top.png` SHA-256 `A9582E2DE34A2E51AEB4031AB456DB5791A27C42F32AA60886554EF9B4E6F467`
- **generators\reactor_rods**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_rods/overlay/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_rods/overlay/sides.png` SHA-256 `1E9CC26B6EB53D41BA2B20DB4A588E3101B04A7F3AB0800E47CCA1AD4BCA3270`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_rods/colored/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_rods/colored/sides.png` SHA-256 `45D55BCB7FBF2D1E267891199984988F6DEB5C47A3FD24B22A23B5B033079943`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_rods/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_rods/overlay/top.png` SHA-256 `67F2E095730132076940635572B73F4310659D759D2CD22FC42D53191C674810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/generators/reactor_rods/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/generators/reactor_rods/colored/top.png` SHA-256 `74FA6DA1E25F9B23EA2E49119749573C872F5259B635DCE47382942E1A082C78`

### P12-H03 S9 batch 4: gear_box + flux_compat textures (2026-09-17)

**D188 note (2026-10-24):** the 35 `flux_compat` rows in this batch are
`DROP_PENDING` and are no longer registered in the modern game. Their imported
PNG textures stay in the tree as provenance, but all generated blockstate/model/
item-model/loot-table JSON for `machine/flux_compat/` has been withdrawn. Do not
add presentation work for these rows.

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). Gear boxes (61 rows, all MultiTileEntityGearBox): legacy renders the rotating gear/axle configuration dynamically from the iconsets GEARBOX/GEAR textures (getTexture2 FACE_CONNECTED/AXIS_XYZ matrix with per-material tint); the D145 full-cube shell uses the static untinted GEARBOX texture as `gearbox/gearbox.png` (1 PNG imported) - gear rotation, axle connection faces and per-material tint are not ported (D145 has no rotation/tint channels). Flux compat (35 rows): CustomIcon authority in each class - heaters/heat_flux (11001-11005), engines/kinetic_flux (11011-11015, no overlay_active set - matches the S4 kinetic_electric precedent), motors/rotation_flux (11021-11025, default overlay_active_rs set), magnets/magnet_flux (11031-11035), lasers/laser_flux (11101-11105), dynamos/flux_rotation (11111-11115), cooler/cryo_flux (11161-11165); 79 PNGs imported bytes-unchanged, rendered through the S4 facing-machine scheme (idle/active models, facing x machine_state blockstate). Visual inspection: heat_flux front, gearbox box - machine surfaces only, no logo. Total S9 batch 4: 61/61 gear_box + 35/35 flux_compat rows off the iron_block placeholder.
- **heaters\heat_flux**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/overlay_active/front.png` SHA-256 `7F0D6B4F8FEA044C77A7320AF52F5B986851E7857D71A947AE79C29B43C49E3D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/overlay/front.png` SHA-256 `CD72370027FC1FC99083AA82907876A09E407C3912CCA696CF98CEFD0FCEDF54`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/overlay_active/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/overlay_active/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/overlay/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/heaters/heat_flux/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/heaters/heat_flux/overlay/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
- **cooler\cryo_flux**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/overlay/front.png` SHA-256 `273613ADBB8DEF1D541E3365954AFEF7E12C46E4A8EAA79897FF2293F3AB38AF`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/overlay/back.png` SHA-256 `564059A4F9674A510621236DFCA34A8A3DC19B5A272F4FF9D981102942ED1FB8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/overlay_active/back.png` SHA-256 `D8C19F92B7FF47B24528D7EA033C45AE5E75C084D97DD21BBFCC48AB367B58BF`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/overlay_active/front.png` SHA-256 `E0BDC99363EFC7803E304BF692353B27A71E29811247A091977AA81E2416CD61`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/overlay_active/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/cooler/cryo_flux/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/cooler/cryo_flux/overlay/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
- **dynamos\flux_rotation**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/overlay_active/side.png` SHA-256 `31CCC7D6D08C1A978AF3C6FE288B2E9A0A2282AB7D5D0A687661743E7561D770`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/overlay/side.png` SHA-256 `4A690D5EC4647AAFE3277730B26883197F198A5077E62C82C63772F9912D0B8F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/overlay_active/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/overlay/back.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/overlay_active/front.png` SHA-256 `924F1DB7AC9163F972C97388986EEF35E01672EB41AB5ECC3200D092BB477032`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/colored/back.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/dynamos/flux_rotation/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/dynamos/flux_rotation/overlay/front.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
- **engines\kinetic_flux**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/overlay/front.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/colored/cage.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/colored/cage.png` SHA-256 `3F3EA440EC9AC08DFB4F9043E37C8939D2B0AD130EE416EA36460AEE48DEF709`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/overlay/cage.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/overlay/cage.png` SHA-256 `48AF914F85B97EE92ACEC0A093DE27791AA91A7DA7B593E8560A931A586897AC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/colored/engine.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/colored/engine.png` SHA-256 `60610DD08DDB67D2475639AE956B34035CA1D5ED6B89CB65F6F586B17B4D6325`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/colored/front.png` SHA-256 `67029A0438F4ED724382B31A78F8751D6BC8C7E97393AE056EA79165E86F8863`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/overlay/engine.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/overlay/engine.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/overlay/engine_hull.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/overlay/engine_hull.png` SHA-256 `979905BA9D00356D733C3B849AA946AAAEFFBDB59A1821B9652BA77CACE0E7F4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/colored/engine_hull.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/colored/engine_hull.png` SHA-256 `ADFBE9EAE5E31BACEB6441A8E90EA83FF8F5A447D31E1ABDB83F7A0D1FE59B94`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/engines/kinetic_flux/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/engines/kinetic_flux/overlay/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
- **lasers\laser_flux**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/overlay_active/front.png` SHA-256 `26FAED9ECF4B69D0A29F46060648D0A37F57B17504BF68224EFD39A6ADB188BF`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/overlay/front.png` SHA-256 `6542F8A4E78EC2A82A281A6076167519B2D7AF4CB7F4E58795B10B8CDA8D0DA6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/overlay_active/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/overlay_active/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/overlay/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_flux/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_flux/overlay/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
- **magnets\magnet_flux**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/overlay_active/back.png` SHA-256 `900C16439063249545D6FFE2122F61FC08F9AA39085D08D96C245BB071A99499`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/overlay/back.png` SHA-256 `A060BBF6BAA53576E3DD832772FFAFC747F2837D907B2B9542A2B7D09DE068B3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/overlay/front.png` SHA-256 `A9A2AFFB678DD0CC98C97EBD532CAD92AF4D79FBC9438A57BF76E1E728746E1D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/overlay_active/front.png` SHA-256 `BAF9E260F0A467F5448013FE9380F262CB68DD4FBBB82B483F7ACC18FA591CDE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/overlay_active/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/magnets/magnet_flux/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/magnets/magnet_flux/overlay/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
- **motors\rotation_flux**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_ls/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_ls/front.png` SHA-256 `11A13633F7C8B4E659C8365AA47AE1922E50461ACC5FCA0878383D9A9A0D1DD2`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_lf/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_lf/front.png` SHA-256 `617C09BB7D3A2380B6A39897EC8055F7119692338C17DBF9CAB7CE2AA5E82F64`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rf/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rf/front.png` SHA-256 `65F58E5E0B6D277FE74F8CAD906E574A1FCF9401ABA38D30E14D249D884BAE67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_lf/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_lf/front.png.mcmeta` SHA-256 `01A4EA56F3505704D42CFA5437D69D4DAB7815A3FFBEC1761CC4C66E270BFDF4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rf/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rf/front.png.mcmeta` SHA-256 `01A4EA56F3505704D42CFA5437D69D4DAB7815A3FFBEC1761CC4C66E270BFDF4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay/front.png` SHA-256 `6F34B8C2E4D6A3AFF6240540B4215E854E34AC48AB7F5CE9C76BB56FA8EA6F6A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_ls/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_ls/front.png.mcmeta` SHA-256 `20C309D9FF4175BF0F04B4C57EFBD58FA1915F1C69907ABD3BD91D6D01B70138`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rs/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rs/front.png.mcmeta` SHA-256 `20C309D9FF4175BF0F04B4C57EFBD58FA1915F1C69907ABD3BD91D6D01B70138`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rs/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rs/front.png` SHA-256 `A3ABDED54E77B997B3ED387FAE4980C6DBB5F239148CB913075C447062AD7CD6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_lf/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_lf/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_lf/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_lf/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_ls/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_ls/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_ls/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_ls/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rf/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rf/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rf/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rf/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rs/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rs/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay_active_rs/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay_active_rs/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay/back.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/motors/rotation_flux/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/motors/rotation_flux/overlay/side.png` SHA-256 `EA63A03B226D86607F2FCF091D36D3118B2C88D5F6F43227319639EB3ABC469B`
- **gearbox**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/GEARBOX.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/gearbox.png` SHA-256 `6F36D27836E0EE13FC54515E58FAC44B75347D7B00D0EAD792E24C846F4853F8`

### P12-H03 S9 batch 5: placeable textures (2026-09-17)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). CustomIcon authority per class; 111 PNGs imported bytes-unchanged (animated dynamite overlay_active front keeps its legacy .mcmeta). Covered (74 placeable rows off the iron_block placeholder): fluid taps 32080/32728-32731 (tools/tap), funnels 32081/32723-32727 (tools/funnel), nozzles 32079/32746-32750 (tools/nozzle), cap nozzles 32058-32062/32082 (tools/capnozzle), ropes 32011-32014/32108/32112 (tools/rope colored), crank 32111 (tools/crank; frontspin animation not ported), bathing pots 32707/32708/32720/32721 (tools/bathing_pot(_wood), table variants use tableside/tablebottom; inner insides pass not ported), plant pot 32065 (machines/plantpot), dust funnel 32704 (tools/dust_funnel; hole face not referenced by the cube shell), displays 32084/32085/32086/32103 (machines/placeables/{ingot,plate,plateGem,scrap} top/sides), bush 32759 (plants/bush colored/bush; berry render passes not ported), CFoam 32765 (iconsets CFOAM_HARDENED; fresh/owned variants not ported), coin 32700 (iconsets COIN_TOP/SIDE/BOTTOM cube bottom/top/sides; per-material tint not ported), fluid spring 32763 (iconsets FLUID_SPRING; fluid overlay pass not ported), Greg-O-Lantern 32758 (iconsets GREG_O_LANTERN on all faces; legacy copies vanilla lit_pumpkin onto the non-front faces), certificate 32764 (certificate/BACK; silver/gold front variants not ported), dynamite 32104/32712/32713 (tools/dynamite, lit state swaps to colored_active via the facing x machine_state channel), extenders 30000/30001/30002/30255 (machines/extenders/{inv,tank,inv_tank,universal}), bridges 30500-30502/30755 (machines/extenders/bridge_* side sets). **Correction (issue #377): contrary to the sentence above, those nine extender/bridge directories and machines/endergarbage/bin were NOT imported with this batch - the PNGs were absent from the tree and from the P12-H02 SHA ledger, so the model rows for 30000/30001/30002/30255, 30500-30502/30755 and 32709 resolved to nothing and rendered as missing textures. They are imported and registered per file under "S9 extenders and endergarbage bin (issue #377)" below; the "111 PNGs" total above never included them.** Material-tinted rows on the D136 placeholder (12): scaffold 8400192, panels 32252/32352/32452/32468/32484/32500, sticks 32756/32073, rocks 32757/32074, sandwich 32105. Deferred on purpose (keep placeholder, 40): pipe crossings 1850-1899 (legacy renders the crossing pipes themselves, transport visuals batch) and the advanced button 32711 (dynamic button type/index texture selection). Already covered by dedicated providers (4): tree holes 32760-32762 and sap bag 32736. Visual inspection: tap side, dynamite front - machine surfaces only, no logo. Total S9 batch 5: 74 rows off the iron_block placeholder, 12 to the material placeholder, 4 dedicated, 40 deferred.
- **tools\tap**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/tap/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/tap/overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/tap/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/tap/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/tap/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/tap/overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/tap/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/tap/colored/bottom.png` SHA-256 `13A2831D5A1D3AB9F24CB5EFBBEF373808A7205979F0CE8409CF657C55181E24`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/tap/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/tap/colored/side.png` SHA-256 `DF1D3C727E965DEEEE4CE13A6670FDFB3F77AAFF80E735F2A1ED489F38114412`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/tap/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/tap/colored/top.png` SHA-256 `FB9E4023D6D56137CF249162CB0FFBD574E6F25D157F4A76001F8DA35BBDC2A0`
- **tools\funnel**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/funnel/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/funnel/overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/funnel/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/funnel/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/funnel/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/funnel/overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/funnel/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/funnel/colored/bottom.png` SHA-256 `53AA09D7D49172DA2701152FEC38F932A84835D9758ECD6821C3A9D024857DBF`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/funnel/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/funnel/colored/top.png` SHA-256 `D55283F32BBBA5F1419B019A588A5A949BE77983FF21CD5CF8DF5EAE13B0C8E6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/funnel/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/funnel/colored/side.png` SHA-256 `DF1D3C727E965DEEEE4CE13A6670FDFB3F77AAFF80E735F2A1ED489F38114412`
- **tools\nozzle**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/nozzle/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/nozzle/overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/nozzle/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/nozzle/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/nozzle/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/nozzle/overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/nozzle/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/nozzle/colored/top.png` SHA-256 `34CD88EECFB0B34CE8126ECBD6B85DB8B0B9391364A4BA84EC83EEA966A92590`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/nozzle/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/nozzle/colored/bottom.png` SHA-256 `3593CF13B88A06248E5BF196A204DC5FE8A6D3FF576828A0285F86CC34D6EA13`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/nozzle/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/nozzle/colored/side.png` SHA-256 `66CA0F8A0A04C2EA099A2A48DC8487E898CAF9EB5AC438BC628C27B8640B48D4`
- **tools\capnozzle**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/capnozzle/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/capnozzle/overlay/bottom.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/capnozzle/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/capnozzle/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/capnozzle/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/capnozzle/overlay/top.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/capnozzle/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/capnozzle/colored/top.png` SHA-256 `35EEFCE6BA6F1810B8493883B7CE9889BCC7E8D9BDFE70ACFD7A069A79274105`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/capnozzle/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/capnozzle/colored/bottom.png` SHA-256 `6493E200B0995CE0804AF2033B35F0E3DB1A986B83D168992E421E058BCAE1D3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/capnozzle/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/capnozzle/colored/side.png` SHA-256 `B79BCDDEC1B0F4A289A0B1670CE880665B633D9F3ABE2F16FD012229061C51FF`
- **tools\crank**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/crank/overlay/frontspin.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/crank/overlay/frontspin.png` SHA-256 `232747D573B67F9F6B6BCB0C271C7180C5CC244D28F0453671BA10F7B2B202F3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/crank/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/crank/overlay/front.png` SHA-256 `882762ACBC4A6A292C2A6CCB026E305D3A2EBBB04988C931D594B982F4C5BD06`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/crank/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/crank/colored/front.png` SHA-256 `A29789C46513A00F1D866A8351C777C8C2B7A365E5A387145F6D6B6DD2ABF07A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/crank/colored/frontspin.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/crank/colored/frontspin.png.mcmeta` SHA-256 `0BD43575154509602B758F82F1332E6528CF6D143A62D1A1CC83A80D335BEB12`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/crank/overlay/frontspin.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/crank/overlay/frontspin.png.mcmeta` SHA-256 `0BD43575154509602B758F82F1332E6528CF6D143A62D1A1CC83A80D335BEB12`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/crank/colored/frontspin.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/crank/colored/frontspin.png` SHA-256 `EDE9C71406150CF5FE8E0878B87172E375FBB292014072DC13B2E8B40DAEDAD5`
- **tools\dust_funnel**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/overlay/hole.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/overlay/hole.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/overlay/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/overlay/sides.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/colored/bottom.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/colored/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/colored/sides.png` SHA-256 `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/colored/top.png` SHA-256 `CB5B026892C85CC0FEC8BA3A1374606EA4A1422F909AEE74B85917649F201EF0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dust_funnel/colored/hole.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dust_funnel/colored/hole.png` SHA-256 `DA83A2C2C28E0038D2FC6429FF50D9D6505774171980E317D4668C7DD1B26961`
- **tools\bathing_pot**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/colored/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/colored/sides.png` SHA-256 `1944346BD9064A4960F5E28A1393A23AEEB88C219DDD14526E72676E8C1EA334`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/overlay/tablebottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/overlay/tablebottom.png` SHA-256 `3A6BCC5F3825C6AB1B8F66DFD36F5393E64F5D68F345E0725EC8EA975B64A3BB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/colored/top.png` SHA-256 `59880AAC68573DE2AF64D3B5C661EC11B00226D1EA783D0619C6A8CA97C95B60`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/overlay/tableside.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/overlay/tableside.png` SHA-256 `8A9C4CB6B00645A17E791A838DFA6E6E1601BC18397CDBB124A737313C7552FC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/colored/tablebottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/colored/tablebottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/colored/tableside.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/colored/tableside.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/overlay/insides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/overlay/insides.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/overlay/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/overlay/sides.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/colored/bottom.png` SHA-256 `C256F5702A40DE69120972A020024EF47BE7D6041B3BDC163D0DF4C289E971A1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot/colored/insides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot/colored/insides.png` SHA-256 `E6CE4F96C5FBF7F4FE3088E72899827608D9B46F5D0948873E5089C864197251`
- **tools\bathing_pot_wood**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/colored/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/colored/sides.png` SHA-256 `0FB1440B5A5EBCE82EA7CB15DD9D6A6B7A1C184BF92B1AA0AA0C9FED74201607`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/overlay/tablebottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/overlay/tablebottom.png` SHA-256 `3A6BCC5F3825C6AB1B8F66DFD36F5393E64F5D68F345E0725EC8EA975B64A3BB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/overlay/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/overlay/sides.png` SHA-256 `684C27C752C969193CC148E615D342270058786CBCFE103AAFA44E51F3EEC5FF`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/colored/bottom.png` SHA-256 `8289841B503320B79A818EAD17021E2E3E3BF8C9946AF30EB13104D919B4C929`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/overlay/tableside.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/overlay/tableside.png` SHA-256 `8A9C4CB6B00645A17E791A838DFA6E6E1601BC18397CDBB124A737313C7552FC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/colored/insides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/colored/insides.png` SHA-256 `904C928817E06E344E8F517F463AF9A3F93654CE889D657D926457F10BC2980B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/colored/tablebottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/colored/tablebottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/colored/tableside.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/colored/tableside.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/overlay/bottom.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/overlay/insides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/overlay/insides.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/overlay/top.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/bathing_pot_wood/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/bathing_pot_wood/colored/top.png` SHA-256 `BE4DBB03C7036FDF7EBD0229CA7ED28EE428DAAA410995730047A3EE1B9D8DBA`

- **tools\dynamite**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/overlay/side.png` SHA-256 `58907FFE4A297A960D3C2EA05990F307E7212EAF0065BE088D4B22FD0040693F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/overlay_active/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/overlay_active/front.png.mcmeta` SHA-256 `DF8CD1C1EB95FB115037FED23E4FBABB2B12CA0B6D642424A84392AD0D433E85`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/overlay_active/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/colored_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/colored_active/back.png` SHA-256 `96F4E2814EBE7DC8CE455FB249476F0CE15C18CDC0B2142408E50E80FAAB5044`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/colored_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/colored_active/front.png` SHA-256 `96F4E2814EBE7DC8CE455FB249476F0CE15C18CDC0B2142408E50E80FAAB5044`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/colored_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/colored_active/side.png` SHA-256 `96F4E2814EBE7DC8CE455FB249476F0CE15C18CDC0B2142408E50E80FAAB5044`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/colored/back.png` SHA-256 `96F4E2814EBE7DC8CE455FB249476F0CE15C18CDC0B2142408E50E80FAAB5044`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/colored/front.png` SHA-256 `96F4E2814EBE7DC8CE455FB249476F0CE15C18CDC0B2142408E50E80FAAB5044`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/colored/side.png` SHA-256 `96F4E2814EBE7DC8CE455FB249476F0CE15C18CDC0B2142408E50E80FAAB5044`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/overlay_active/side.png` SHA-256 `A26FB3FAB0527B68BF224903A82EB7CB0C4EB30EFAE9BEE75E602239C46B387F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/overlay/front.png` SHA-256 `BE553E3515B590D662454C1BE44B648894B4ACB22736297347ADAE14A518EF66`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/dynamite/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/dynamite/overlay_active/front.png` SHA-256 `BF38E20FBFFE1046FD3EE417411D21DB50955B75B4C30CEC801CF125EC2207EF`
- **tools\rope**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/rope/overlay.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/rope/overlay.png` SHA-256 `16470C78284685E1B34D0FB573458E2E971CFB1756E10D3BD10DB43A163E4DA9`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/tools/rope/colored.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/tools/rope/colored.png` SHA-256 `4CAA5C550EA646DA26726E7165CF36357232DC8EC3D2EB819A2339EE2FBC4DB4`

- **plantpot**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plantpot/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plantpot/overlay/bottom.png` SHA-256 `0E6548BCD35EF47B9C08B6CEDB8B7DC7D18DFCDC948E790DFBC16D561DD0A10A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plantpot/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plantpot/overlay/side.png` SHA-256 `0E6548BCD35EF47B9C08B6CEDB8B7DC7D18DFCDC948E790DFBC16D561DD0A10A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plantpot/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plantpot/overlay/top.png` SHA-256 `3CF7AD6DB75879069331E9848489D18762851A5A74A5CF2DD6F5707889DFA792`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plantpot/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plantpot/colored/side.png` SHA-256 `495D8BBAE20A6C079FAFD32157FCC8D84321871F0202C92E9243A99041006D49`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plantpot/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plantpot/colored/bottom.png` SHA-256 `B7ABE8D632095001C5643D7F8B905D8C545E0B0B34B026DAD663E9EA08838EC1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plantpot/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plantpot/colored/top.png` SHA-256 `BE457A2037C72C56D3825E9FB053452B267A2ED729BC84A2F2D0EFB14D63A243`
- **placeables\ingot**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/ingot/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/ingot/top.png` SHA-256 `30088271D7B7EEF72F1778139DEA109942CFEC536218DD30E66FEB846589FB9B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/ingot/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/ingot/sides.png` SHA-256 `C15A59EBD63B49C5A4E031FC1F84F3EFD66CA5D4770E4CF3FFAD6FE7DBAF3156`
- **placeables\plate**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/plate/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/plate/sides.png` SHA-256 `4B8045E02D7F7C2AF3136EA1CAB4B8032F6271C4B4D719F8183BF28F403F7DB6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/plate/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/plate/top.png` SHA-256 `EA1DB3D6C20FF3D18B588A9BC9C71A51BB3A361D528EA1A8385E18E33BC9F9D6`
- **placeables\plate_gem** (renamed from the legacy `placeables\plateGem`; the pinned legacy tree capitalises the folder, the modern tree cannot because a resource path becomes a `ResourceLocation` path and uppercase is illegal — see AGENTS.md "Resource paths and form names")
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/plateGem/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/plate_gem/top.png` SHA-256 `EA87DB37AA367B54B98F4BCB33F460EF55B92F628A80364C8907941C61B963B4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/plateGem/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/plate_gem/sides.png` SHA-256 `FBE0854AA49345595159F1CC41B998765EC66D7733990CCF3315B9128BBECEBB`
- **placeables\scrap**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/scrap/sides.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/scrap/sides.png` SHA-256 `F78B93BF6759DDDA850E5A5F713B15BCC8D72ABD03A5FC965E10CB663C4D9836`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/placeables/scrap/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/scrap/top.png` SHA-256 `F78B93BF6759DDDA850E5A5F713B15BCC8D72ABD03A5FC965E10CB663C4D9836`
- **plants\bush**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plants/bush/colored/bush.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plants/bush/colored/bush.png` SHA-256 `2B6AFBBD9C6F12D28908185E9EF5615DA8600E82925A165BB8736FE45C48B683`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plants/bush/colored/berries_immature.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plants/bush/colored/berries_immature.png` SHA-256 `3FB0DFA7A665BF0051FBCF38386C9EF4C7850BB1CAF803112868398C80822703`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plants/bush/overlay/bush.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plants/bush/overlay/bush.png` SHA-256 `57EE6C0DFEBA5A32C738A26E1364C6F20C9097EC2676E31B35E7848581490E6C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plants/bush/overlay/berries_immature.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plants/bush/overlay/berries_immature.png` SHA-256 `595331DBB5390E5FB40BC1FC80EAC6082C8F58DC52A2AC02418AE72E336092E4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plants/bush/overlay/berries.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plants/bush/overlay/berries.png` SHA-256 `595331DBB5390E5FB40BC1FC80EAC6082C8F58DC52A2AC02418AE72E336092E4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/plants/bush/colored/berries.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/plants/bush/colored/berries.png` SHA-256 `F5F544E6E7CC6BBA3BFB59E885496A03021AC31318CFD1C7E820774073D58E1B`
- **placeablesets**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/CFOAM_HARDENED.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeablesets/cfoam_hardened.png` SHA-256 `1D646405F64407271D7FF9DB0237648E4AD57BD6D09E26D85EED06049F7CE2CF`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/COIN_TOP.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeablesets/coin/top.png` SHA-256 `2B3E6EA2EED2EB66CE9D0C825227180A4CF99E8E3D4F1C2BABBED02BF0E29269`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/COIN_BOTTOM.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeablesets/coin/bottom.png` SHA-256 `9EB1F42424827629F96477D4BF611B2901A89FDAB883F75630DE6BA85D3D90B8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/GREG_O_LANTERN.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeablesets/greg_o_lantern.png` SHA-256 `D75A0AAC2658B96A42238244DD9F2C5EF4FC9BF35080EEE6DECC4AA61F3DCCFD`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/COIN_SIDE.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeablesets/coin/sides.png` SHA-256 `F0900EAE18DA874622AF7EE7A598197173457833753C012B4088F3003680E1B3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/COIN.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeablesets/coin/side.png` SHA-256 `FB000AE641BA3347AD15B0475AFA763B3637505CD787443731D49FE15B5A78DC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/FLUID_SPRING.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeablesets/fluid_spring.png` SHA-256 `FEDF3D54241BD047BCD8E81A87D6271A92DF2C7B7799C98C96E20431066458B2`
- **certificate**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/certificate/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/certificate/back.png` SHA-256 `9A374C8A50FE6BDB535F9F5275BD215434F66466523DAB985F8564D0FF1B656A`


### B04 selector cover surfaces (2026-10-09)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`,
`legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/covers/`.
License: source `LICENSE.assets`, CC0 1.0; these numeric/button cover surfaces
are not logo assets and do not use `LICENSE.logos`.

The following 75 PNG imports preserve original bytes under modern
`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/`:
- `redstoneselector/`: `0.png` through `15.png` plus `underlay.png` (17).
- `manualselector/`: `0.png` through `15.png` plus `underlay.png` (17).
- `selectortag/`: `0.png` through `15.png` plus `underlay.png` (17).
- `buttonselector/`: `0.png` through `15.png` plus `underlay.png`,
  `underlay_0_to_15.png`, `underlay_0_to_f.png`, `underlay_1_to_16.png`,
  `underlay_16_1_to_15.png`, `underlay_keypad_1_to_9.png`,
  `underlay_keypad_9_to_1.png`, and `underlay_bits.png` (24).

Source `buttonselector/underlay_0_to_F.png` is renamed to
`buttonselector/underlay_0_to_f.png` to satisfy lowercase resource paths;
its image bytes are unchanged. All other relative names remain unchanged.
The shared layered cover renderer uses the source underlay/overlay pairs,
including the source eight-design ButtonPanel order.


### B04 MassStorage sealed tape overlay (2026-10-09)

- Pinned source: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/iconsets/DUCT_TAPE.png`.
- Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/mass_storage/duct_tape.png`.
- License: CC0 1.0 under pinned `LICENSE.assets`; visual inspection shows crossed gray tape strips, no GregTech logo or derivative.
- Imported bytes unchanged: 298 bytes; SHA-256 `a39b26473310741047c0e69dca27160625787c804688d27e86f3d51a247fd888`.
- Usage: sealed MassStorage shell overlay on all six faces, beneath existing cover surfaces; source `MultiTileEntityMassStorageBox/Barrel/Standard/Logistics.getTexture2` render pass 0.


### B04 Progress scale cover foreground (2026-10-09)

- Pinned source: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/blocks/machines/covers/progressredstone/circuit.png`.
- Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/progressredstone/circuit.png`.
- License: CC0 1.0 under pinned `LICENSE.assets`; inspected circuit/screen pixels contain no GregTech logo.
- Imported byte-for-byte; SHA-256 `c920850ee52e694dbe82cdfc64e6404af00f15f1e82b9dd66d51fcd3eb460259`.
- Used only for the 1018 Progress scale foreground over the existing shared cover base. No base replacement or other cover art changed.

### S9 extenders and endergarbage bin (issue #377)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`). These nine directories were listed as imported by the "P12-H03 S9 batch 5" paragraph above but were in fact absent from the tree. They are also unrecorded in `docs/archive/reports/data/P12-H02-ASSET-SHA256.tsv`; note that ledger only covers the material/legacy/fluid/armor texture groups (13854 rows, zero `block/machine` entries), so its silence is corroboration rather than proof - the absence from the tree is the direct evidence. The missing directories left the models for 30000/30001/30002/30255 (extenders), 30500-30502/30755 (bridges) and 32709 (endergarbage bin) referencing textures that resolved to nothing. The 38 PNGs are imported here bytes-unchanged; CustomIcon authority per class (`MultiTileEntityExtender`, `MultiTileEntityBridge`):

- **extenders\inv**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv/colored/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv/colored/in.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv/colored/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv/colored/out.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv/overlay/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv/overlay/in.png` SHA-256 `F6911D18B3E5A99F452B2A8536454D11D1152BC5C3398EAE50F1941BA577964D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv/overlay/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv/overlay/out.png` SHA-256 `C42D7A2324F8823FBEA4313920D84E2A44B1C5DF54FD629F26954F1872EFC91C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
- **extenders\inv_tank**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv_tank/colored/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv_tank/colored/in.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv_tank/colored/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv_tank/colored/out.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv_tank/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv_tank/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv_tank/overlay/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv_tank/overlay/in.png` SHA-256 `AB7F03C6AB23D2CB0D69F154819951610A3F28590C6D48815DE2826D42597A88`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv_tank/overlay/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv_tank/overlay/out.png` SHA-256 `7E503685962E2A3EEA175E463AE35A98158C87BC312E556C365498A25AF32968`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/inv_tank/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/inv_tank/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
- **extenders\tank**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/tank/colored/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/tank/colored/in.png` SHA-256 `57B21413C7B60CF72A4A11B3DA8E0CD8A3E2A03ADA46F6C71EDEB13D7ECFAB99`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/tank/colored/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/tank/colored/out.png` SHA-256 `3A915A2539B73ED7A769E537107A266919FF4EC50C208630A0441549C2634255`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/tank/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/tank/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/tank/overlay/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/tank/overlay/in.png` SHA-256 `87D8E2632AAC9B27F937040A801B0ADF17A21CDB5C74011615FA472FFE72865D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/tank/overlay/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/tank/overlay/out.png` SHA-256 `AF4F216AAD074B097A8E476A5C7C6E88EFEA217E9634984B579A0A1FDC647BAB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/tank/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/tank/overlay/side.png` SHA-256 `02FC1D92864F19600BD1ABD5BD455BB2EA8932F340050C913A198736E1ECA27D`
- **extenders\universal**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/universal/colored/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/universal/colored/in.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/universal/colored/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/universal/colored/out.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/universal/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/universal/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/universal/overlay/in.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/universal/overlay/in.png` SHA-256 `C31DFFE0469B0244B738D7FEF9C67F1FB278309BE3C5E654FFDB8AC10431325E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/universal/overlay/out.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/universal/overlay/out.png` SHA-256 `FEF300B8F8CC0B5579EF47FE34909DF03C4CC5F7E2E025378E2A1AD6B9C343D6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/universal/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/universal/overlay/side.png` SHA-256 `032030DD99011610B83D691941C21ACEBF773111057A93415B5525108BAFD2E8`
- **extenders\bridge_inv**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_inv/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_inv/colored/side.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_inv/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_inv/overlay/side.png` SHA-256 `F6911D18B3E5A99F452B2A8536454D11D1152BC5C3398EAE50F1941BA577964D`
- **extenders\bridge_inv_tank**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_inv_tank/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_inv_tank/colored/side.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_inv_tank/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_inv_tank/overlay/side.png` SHA-256 `F6911D18B3E5A99F452B2A8536454D11D1152BC5C3398EAE50F1941BA577964D`
- **extenders\bridge_tank**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_tank/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_tank/colored/side.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_tank/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_tank/overlay/side.png` SHA-256 `F6911D18B3E5A99F452B2A8536454D11D1152BC5C3398EAE50F1941BA577964D`
- **extenders\bridge_universal**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_universal/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_universal/colored/side.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/extenders/bridge_universal/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/extenders/bridge_universal/overlay/side.png` SHA-256 `F6911D18B3E5A99F452B2A8536454D11D1152BC5C3398EAE50F1941BA577964D`
- **endergarbage\bin**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/overlay/bottom.png` SHA-256 `E8CD54840D80BE4666AD4206FEDEC84054136518171A68E93E1F63ED4D6B6040`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/overlay/side.png` SHA-256 `3078282A2680D2BDFE2B57A5A582CE928D3AC2B9B9AF41D8EDE9A8FB1C9056D2`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/endergarbage/bin/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/endergarbage/bin/overlay/top.png` SHA-256 `3978EA9AFE6BFC3E2DE5C52BA70133B78FD51FF849C3461890B6C630DAAB777C`

## B04 Filter block GUI and dynamic faces (2026-10-11)

Pinned upstream: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`. Both256×256GUI images were inspected as non-logo art and copied byte-for-byte under upstream `LICENSE.assets`/README default CC0 terms; logo-specific BY-NC assets are not included.

| Modern path under `neoforge/src/main/resources/assets/gt6modern/` | Legacy path under `src/main/resources/assets/gregtech/` | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `textures/gui/machines/filter.png` | `textures/gui/machines/Filter.png` |1448|`9bd3bb6903a2c8b3b86a53eb76ffdbb143ac402dc8c3647e11a58a9a0a1728d9`|
| `textures/gui/machines/filter_prefix.png` | `textures/gui/machines/FilterPrefix.png` |1022|`71abb855f0ce8454131319377afd3c944ccf41f44e8651f506cd77b9f54c5203`|

`FilterModels` reuses the twelve already-imported `textures/block/machine/extenders/{filter_slots,filter_prefix}/{colored,overlay}/{in,out,side}.png` files without modification. The existing source trace above remains authoritative. Source galvanized tint is RGB250/240/240 (`MT.java:1731`); colored layers receive it once, white overlay layers remain untinted. No static model, item model, B10 generator or world texture is replaced. ModelData supplies physical-world faces, so horizontal blockstate rotations are not applied a second time to dynamic quads.


### B04 Ender Garbage Bin menu and source geometry (2026-10-12)

- Pinned source: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/gui/machines/Trash.png`.
- Destination: `neoforge/src/main/resources/assets/gt6modern/textures/gui/machines/trash.png`. Only the resource path is normalized to lowercase; PNG bytes are unchanged.
- License: CC0 1.0 under the pinned `LICENSE.assets`. Actual image pixels were inspected: a gray inventory panel and dark trash opening, without a GregTech logo or derivative.
- Source and destination: 256×256 PNG, 1005 bytes, SHA-256 `02290a67e9d380e02ee3eead184863fb37da88286553a14216a371b846ba4a61`.
- Use: dedicated Bin32709 Screen with the source 3×3 slot coordinates from `gregapi/gui/ContainerCommon.java:125–135`; machine title and player-inventory label use existing translations. The import does not claim completed real-client visual acceptance.
- The six `textures/block/machine/endergarbage/bin/{colored,overlay}/{bottom,top,side}.png` files already imported and recorded under issue #377 are reused unchanged. The exact32709 model now expresses `MultiTileEntityEnderGarbageBin.setBlockBounds2/getTexture2`: full-width top slab y12–16 and x/z1–15 body y0–12, colored/overlay layers, no body-top face, and tintindex0 only on colored faces. No new block texture, alternate item parent, boiler geometry or global model refactor is part of this stage.

## B04 six-wood bookshelf dynamic content (2026-10-12)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`.
Each of the following40 PNGs is an unchanged copy under the default CC0 1.0
dedication in pinned `LICENSE.assets`; `LICENSE.logos` was separately checked.
A contact-sheet inspection of all40 actual images found no GregTech logo.
Only path case/layout changes; runtime tint/UV follows Loader_Others and
MultiTileEntityBookShelf. Minecraft plank/cobblestone textures are referenced,
not copied. No generated replacement artwork is used.

BOOK_GT_BACK.png and BOOK_GT_SIDE.png are deliberately not imported: the latter
contains a gear-like emblem whose logo-derivative licensing is uncertain.
Only source display tier12 uses the unchanged CC0 BOOK_COLORED_BACK/SIDE
textures below with blue tint, preserving its physical source geometry. This
is a documented visual difference, not a claim of pixel parity. See the B04
six-wood bookshelf decision in DECISIONS.md.

| Modern destination | Pinned source path | Source = destination SHA-256 |
|---|---|---|
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_vanilla_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_VANILLA_BACK.png` | `7a689c6da06230625b764edd0ea1c232f799496aa1a10a88602b65726e7f1267` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_vanilla_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_VANILLA_SIDE.png` | `719f76bc82b62259d1efdc0b343ac8fc80a88b0e3e3223a03985a3d564429428` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_enchanted_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_ENCHANTED_BACK.png` | `51a9dad8a498ae3079d06dc092d0ad285446ed8c41180bf85f68159d3432bd95` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_enchanted_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_ENCHANTED_SIDE.png` | `6bd03cb28664dcde273f718562bd77dd7ba449acd09df777121f3d72fa7aa55b` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_colored_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_COLORED_BACK.png` | `b3acc7f088c015bd02c743d6f73f9656fa49ccf92bfd460746e4ed5db2f696cf` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_colored_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_COLORED_SIDE.png` | `539ed37448ebad135bf9828b9fa728f3fc94c538a3390403e11b0fc374dfebea` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_matdict_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_MATDICT_BACK.png` | `23e8624e9471041effacf18b5f5a01ef509d5e3b06f46e39313c452a81e025c9` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_matdict_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_MATDICT_SIDE.png` | `cd4b67a4139595e4f2545f7e67c0e400f1eff4add4346acf12238054bd8b0f50` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_thaumonomicon_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_THAUMONOMICON_BACK.png` | `4eeafe2e2bc56e16c5f9098fd4927c2c31b5f60c27e71acc6b951b14d45e244d` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_thaumonomicon_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_THAUMONOMICON_SIDE.png` | `16b1e571dfd64293cdf1ff99baa24fa34493c66b137150a667ecb7a30f01d157` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/scroll_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/SCROLL_BACK.png` | `9d40b5bcef9238a1f3c2beb6307945f79154b79751cdedfc54445f1618d62954` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/scroll_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/SCROLL_SIDE.png` | `e67f4da99eb08c83868dfa65919e2769898e5058c9f8a02e952eb0977e1caf42` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_BACK.png` | `fb7f8c2a1a4c4b073b84bb790ea697ee98230441fc63aad889bb9c14b7300c99` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_SIDE.png` | `25851373a1d76c2ccdcd694bfa50cf0d3584685e1175d65248a88fa9b991a096` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_red_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_RED_BACK.png` | `62d72abcf54d159eda58db69634cbecf876678bab51ac1ef979041013aaf3da5` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_red_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_RED_SIDE.png` | `9f3a3185fda7c008900f66f39c5755488202ee37971b38fa391aaf557478dc27` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_green_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_GREEN_BACK.png` | `f7db54896f016fb33e8fdc3203957fff7cfd3506d9d77d083051ee5bdc192faf` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_green_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_GREEN_SIDE.png` | `651bc02d0ec747e9d5e4621f4279acf1e4c220645174f0975f61f2b7887a4c1b` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_blue_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_BLUE_BACK.png` | `db85c858296845b9dedcae357ce5116d85c90679596f54e4ceddf575ad3dbba2` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_blue_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FOLDER_BLUE_SIDE.png` | `ab26fcb7b684281563c501e717b85c645b2cbeba4ff8f0ad33b8d84ddeb908f1` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/record_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/RECORD_BACK.png` | `df2f8ed00ef134db992ffb9539335ea0f320f42e1a794d266ce55f10106df232` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/record_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/RECORD_SIDE.png` | `0ea0525c5346e6308de7aa40537e33145f3b52ed2bd7de018a40478cb54f0585` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/frame_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FRAME_BACK.png` | `0c5547e32f230c28480da88edf3d1d155bf3bfd79d74ac548f6a0a84d6c71767` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/frame_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/FRAME_SIDE.png` | `ecd1151dc65f433c9798817edb750f3cf7eacc252dc18a724d498abbc9a78056` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tablet_computer_metallic_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TABLET_COMPUTER_METALLIC_BACK.png` | `6b92386824ec403c5025bd1ab6ddc4f3fd2b59c0ad052fcd8dab6b01c16a805d` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tablet_computer_metallic_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TABLET_COMPUTER_METALLIC_SIDE.png` | `a28a40ad6ad14c94829cb86e64e38aff4b0a8ad3f5c0e8383a07eba610379e66` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_shape_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/EXTRUDER_SHAPE_BACK.png` | `d419bbdac792c25c7bb4169f2628039849ed5fd3dde949ae9af2f3582ce9fd6a` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_shape_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/EXTRUDER_SHAPE_SIDE.png` | `ed0dc3370225bb65e1e8ac9fdf020ab12c00ee33222eace5ed9564671452f3ae` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_dusty_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_DUSTY_BACK.png` | `b086215bd4e830b13f2d2380042454f0b4d27da298e6a9b43c3ec13a0b2ecc13` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_dusty_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/BOOK_DUSTY_SIDE.png` | `efe7123ccf11b8e8879d68c8e062821d73219d4cd9c6fbc61fcd6f1a04b518f9` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/hard_drive_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/HARD_DRIVE_BACK.png` | `f0c53b1e4faea41fa69748df2e252483fc4acd01f1006e03c6361198e179ca8a` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/hard_drive_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/HARD_DRIVE_SIDE.png` | `b3b336b2b8d8c4205f590ae24f6bac3be8d1bf6e7164221096adf61b9404d389` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_simple_shape_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/EXTRUDER_SIMPLE_SHAPE_BACK.png` | `9f532236fbc56841aac85d1f5aba86de0841adf6402237c96fee18493110872d` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_simple_shape_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/EXTRUDER_SIMPLE_SHAPE_SIDE.png` | `af95f2b32776da9c8e89ded131078ccc33194ea74c3750a8f6160114ea558384` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_white_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TAPE_WHITE_BACK.png` | `3fe66ef4261333f76f30d136af6ecea4caef51f2d696cdda1c82d1de1d522a14` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_white_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TAPE_WHITE_SIDE.png` | `cdfc7dac8433d43693958371d6ce24700c558f4f6b7ca6e3828e67277dc3803f` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_gray_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TAPE_GRAY_BACK.png` | `cf6291b418a0fde59f667e74c47b3a4038461fe90efc24cac3594082b7045fbd` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_gray_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TAPE_GRAY_SIDE.png` | `bfd49fe2a992954eb15e04b8a07a6aaf114632cbc4780b6aa624812758485762` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_black_back.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TAPE_BLACK_BACK.png` | `2d886b8f2858cfe447ca34b438ea90342e5289765273b89781b0cad488d8e72a` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_black_side.png` | `src/main/resources/assets/gregtech/textures/blocks/books/TAPE_BLACK_SIDE.png` | `f763e6737e43a4fc6b111e0e6c6622a338f877b806810f5a5810bc33dac4d957` |

## B04 vanilla Bottle Crate art (2026-10-12)

The three non-logo CC0 icons at pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`
`src/main/resources/assets/gregtech/textures/blocks/iconsets/BOTTLECRATE_BOTTLE_CAP.png`,
`BOTTLECRATE_BOTTLE_SIDES.png`, and `BOTTLECRATE_BOTTLE_TOP.png` are imported byte-for-byte
as `assets/gt6modern/textures/block/machine/bottle_crate/bottle_cap.png`,
`bottle_sides.png`, and `bottle_top.png`. The applicable source license is `LICENSE.assets`
(CC0 1.0). Visual inspection found bottle outlines and plain orange caps, no logos.
Six vanilla plank textures supply the corresponding wooden frame; actual fluid appearance
uses the existing fluid atlas and tint. Source geometry is MultiTileEntityBottleCrate:158–209.


## B04 Mechanical Safe family and fifteen-slot menu (2026-10-12)

All seven paths below are byte-identical assets from `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`. The six block textures were already imported; their provenance and individual hashes were rechecked for this60-material use. The GUI15 image is a new import. Each image was visually inspected and contains no GregTech logo or derivative. The pinned repository's ordinary asset declaration is CC0-1.0; no CC-BY-NC logo asset is admitted. Material color is applied only to the colored base; the overlay remains untinted.

| Modern path | Pinned legacy path | SHA-256 |
| --- | --- | --- |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/colored/front.png` | `src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/colored/front.png` | `d11c0ac9ace3cb73c353e6a5b1a81fde432b3741e6bb5e96f719814d81afb8a3` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/overlay/front.png` | `src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/overlay/front.png` | `411353d97c020ee3e96f7c393b0c4290b3e9ff888594821c09daff886e6e2088` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/colored/back.png` | `src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/colored/back.png` | `99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/overlay/back.png` | `src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/overlay/back.png` | `9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/colored/side.png` | `src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/colored/side.png` | `99fa529d58845f2d92c980c558058ed646a3753603e30f23914f7a9bed8f580b` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/safes/mechanical/overlay/side.png` | `src/main/resources/assets/gregtech/textures/blocks/machines/safes/mechanical/overlay/side.png` | `9530007bcf67b1bcd7246c12f3cc93d6c4794547b15038bcb45abb7418ac231f` |
| `neoforge/src/main/resources/assets/gt6modern/textures/gui/mechanical_safe.png` | `src/main/resources/assets/gregtech/textures/gui/chests/15.png` | `e98f0b39414a50ecab0a96bfd7f37ff0e5620e0129f0646427c07a1ca7e812f6` |

## B04 Key Locked Safe closed/open material presentation (2026-10-12 candidate)

No new asset import. The existing twelve `assets/gt6modern/textures/block/machine/safes/keylocked/{colored,overlay,colored_open,overlay_open}/{front,back,side}.png` files are the pinned legacy non-logo CC0 art referenced by `MultiTileEntitySafeKeyLocked.java:114–139` (GT6 commit3703e40308c8c030763fd6297dea8b210d2a77b1). KeyLockedSafeAssetsTest pins all12 file hashes and dimensions. Closed/open models use the corresponding three faces with base-only material tint and six state rotations. The existing Mechanical Safe15-slot GUI is the same source ContainerClientDefault layout; its already-recorded asset is reused without modifying its bytes. This records actual wiring intent, not unperformed client visual evidence.

## B04 material bookshelf / bottle-crate casing frames (2026-10-12)

This stage imports no PNG. It reuses the existing41 source-verified non-logo CC0 material texture sets at `assets/gt6modern/textures/block/material_family/<set>/casingmachine.png` and `casingmachine_overlay.png` (82 existing files), sourced from pinned GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1 `src/main/resources/assets/gregtech/textures/blocks/materialicons/<SET>/casingMachine.png` / `casingMachine_OVERLAY.png`. Existing per-file provenance remains authoritative. CompleteMaterialAppearance selects each material's actual texture family/RGBA; frame base is tinted, overlay is not. The source fallback references are MultiTileEntityBookShelf:65–74 and MultiTileEntityBottleCrate:60–66. Existing bookshelf book and bottle-crate content sprites/renderers are reused unchanged. Only Bookshelf:329–339 applies GLOWING to the frame; BottleCrate:143 does not. Automated resource/model checks do not represent actual client observation.

Material-stage automatic acceptance passed the real model reload installer, item/world frame wrapping, tint/overlay/fullbright checks and deterministic48,806-resource rerun. Official visual-family derivation records10 families/9422 blockstates with0 skipped; actual-client capture status was not changed. No extra art import or visual observation is implied.

## B04 sixty-material metal Chest and normal Locker (2026-10-12)

Pinned upstream: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.
The two 64×64 RGBA sheets below were inspected as actual images: metal panels,
borders and latch, with no GregTech logo or derivative. Both are copied byte-for-byte
under the pinned `LICENSE.assets` default CC0 1.0 dedication. Their alpha channels
contain only 0 and 255. No artwork is repainted or generated.

| Modern path | Pinned legacy path | SHA-256 |
| --- | --- | --- |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/metal_colored.png` | `src/main/resources/assets/gregtech/textures/model/gt.multitileentity/metalchest.colored.png` | `bab03ea9a433e056c2f409ee2420ee158c2f0ef10c202f4122cc8b74f0a38b85` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/metal_plain.png` | `src/main/resources/assets/gregtech/textures/model/gt.multitileentity/metalchest.plain.png` | `a56077a276dabe1d428f9f28748237a458a419c2603c45e804f14988cd28889f` |

`MultiTileEntityChest.MultiTileEntityModelChest` supplies lid14×5×14,
bottom14×10×14 and lock2×4×1 with UV offsets0/0,0/19,0/0 respectively.
`MaterialChestRenderer` reuses the modern vanilla single-chest baked cubes,
restoring source part offsets and source Y/Z inversion so the unchanged sheet
retains its front/back and top/bottom orientation. The closed inventory model
uses the same UVs in 0–16 JSON coordinates. Colored receives solid material RGB;
plain remains white; neither sheet is emissive, including GLOWING materials.

The existing ten `textures/block/machine/lockers/normal/{colored,overlay}/`
`{bottom,top,front,back,side}.png` files are reused unchanged; their recorded CC0
source provenance remains authoritative. Source `MultiTileEntityLocker.getTexture2`
tests bottom/top before front/back: UP/DOWN facing therefore leaves top/bottom
fixed and uses side on all four horizontal faces. Only the material-tinted
colored quads of a GLOWING Locker receive fullbright; the overlay retains
ordinary lighting and neither block gains world light emission. These are
implementation and automated verification contracts, not actual-client observation.

Chest/Locker automated acceptance passed actual animated vertex/closed-item UV, tint, ambient/plain overlay and colored-only Locker fullbright tests. Official resource repetition left all49,400 byte hashes unchanged; derived census is10 families/9540 blockstates with0 skipped. This does not change waived actual-client observation or capture markers.

## B04 native-wood furniture: reuse17 existing exact CC0 sprites (2026-10-12)

No import or byte change is made. The17 native furniture frame textures below already exist in the modern tree and match GregTech6/gregtech6 commit `3703e40308c8c030763fd6297dea8b210d2a77b1` byte-for-byte. Source `LICENSE.assets` / `COPYING.assets` covers these non-logo16×16 PNGs under CC0-1.0; no animated metadata is involved. `BlockTreePlanks`, `BlockTreePlanks2`, `Textures.BlockIcons.PLANKS/PLANKS_2` and `IconContainerCopied` establish the exact variant→sprite route. Texture colors are intrinsic pixels (including Cinnamon/Blue Spruce), not material palette tints. The existing six-/nine-part furniture models reference these paths directly. Source provenance and automated resource/model tests do not claim actual-client visual observation.

| Pinned source path | Existing modern path | SHA-256 |
| --- | --- | --- |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_RUBBER.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_rubber.png` | `d76f4824f593e4af6e11ecfb09c3e970e4e67edd434ad0f923689da7c2e218c1` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_MAPLE.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_maple.png` | `9e20fa4143f60cb3265d088e2011d2b69bbd3bae65e0ec776626c8c7e6afd001` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_WILLOW.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_willow.png` | `0d96dcc6a354eb8bd5dfade38fe63e3215f287efc32900f330483c8ddac1641d` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_BLUEMAHOE.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_bluemahoe.png` | `fb3b2c1830a791f488cf6e053590ca29a274194f2f095f7cede58915827fb23b` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_HAZEL.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_hazel.png` | `d12ad280486b25e3657fdb8cd257ad9c4e3f3161fe66483b76fefb672d755ab4` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_CINNAMON.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_cinnamon.png` | `259aac27015ec71eb1d411a774335aeaf65f9e9245dfb2ffb7e600174587425c` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_COCONUT.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_coconut.png` | `18d5fb258d2179269da0128b4e4898e352e2c76fa679003df86596d0db61ba6c` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_RAINBOWOOD.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_rainbowood.png` | `f4f8d4d2ed48abaddc0f0b0d44d0d40e096f7782cbe09fbdc1626818cd4ec5c1` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_COMPRESSED.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_compressed.png` | `05833a385204067898f9c419292c6fcfed9e7a7c5bdf058afd3d8650132f6af6` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_WOOD.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_wood.png` | `f7acb1dfd1f99ef5181b3a420992099f2113adfc3972e0da5ad7fa012129838f` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_TREATED.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_treated.png` | `9c52676da53fdbfba14b0db71a89e6e06de29da580c581cd825ef2aaf1c57b15` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/CRATE.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/crate.png` | `fa9914f6c40fdc9917ecedbe41d9abc20c908ceb739b8098790d06132b1db10a` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_DRY.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_dry.png` | `26ac89e1909e7f5d968c05b9439b9434b7868cc9fbf3026426157890964617da` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_ROTTEN.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_rotten.png` | `10dca5e5d61f3dea289970f95ffb6ad5c79bc6478cee3d47912dddb9db03e36e` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_MOSSY.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_mossy.png` | `d387a632e1251225840eac4f0dbb2b5edf2be11417937923e500ea7cf64f8768` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_FROZEN.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_frozen.png` | `ca2f1fe29e5771d8f87835c96b8494815695ed2dedfa3b4608511ca8193d7091` |
| `src/main/resources/assets/gregtech/textures/blocks/iconsets/PLANKS_BLUESPRUCE.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/planks_bluespruce.png` | `cdcd1a00aee8a52286297aba277b4f14cb71aaab936b8b3712e5e3808dee6821` |

Native-wood automated model/resource checks passed on this stage: all17 exact source sprite hashes and34 final model/item/blockstate consumers, native geometry/no tint or glow, bilingual names and axe tags. Official repeated generation left49,566 resources byte-identical; the deterministic visual census is10 families/9,573 blockstates/0 skipped. Actual-client observation remains waived and real-client capture fields stay unchanged.

## B04 reinforced wooden Chest source sheets (2026-10-12)

Pinned GregTech6/gregtech6 3703e40308c8c030763fd6297dea8b210d2a77b1 LICENSE.assets/COPYING.assets: CC0-1.0. Both PNGs are64×64, inspected, non-logo and copied byte-for-byte. The colored sheet is tinted reinforcement; plain sheet is the untinted wood. Existing source-correct Y/Z transform, lid hinge,64×64 UV geometry and ambient light are reused. No AI repaint, holiday or double-chest assets. This is source provenance, not actual-client visual observation.

| Legacy path | Modern path | SHA256 |
| --- | --- | --- |
| `src/main/resources/assets/gregtech/textures/model/gt.multitileentity/woodchest.colored.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/wood_colored.png` | `2173d8eee124c6c2256c953af27bca7fe25abe5de5e138d4ba2121aef538c1cc` |
| `src/main/resources/assets/gregtech/textures/model/gt.multitileentity/woodchest.plain.png` | `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/wood_plain.png` | `8bac47ce679cb8b9b8a5184878683986fb27538a8214ccc49d2e6fb4ace4c119` |

The reinforced-wood automated resource/model tests passed at21c5ea15, including exact sheets, four facings, UV/lid geometry, reinforcement tint and untinted wood, ambient/no glow and resource reload. Two independent datagen runs left all49,863 resource hashes equal. Actual-client visual observation remains waived; no capture is invented.

### B04 complete Drawer and Standard Mass Storage material consumers (2026-10-12)

Reuses the20 existing PNGs in `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/{drawers/quad,massstorage/standard}/{colored,overlay}/{bottom,top,front,back,side}.png`. Their exact source is `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/` with the same family/layer/face suffix, pinned at3703e40308c8c030763fd6297dea8b210d2a77b1. All20 byte comparisons passed during this stage; no imported texture bytes or license changed. License remains pinned `LICENSE.assets` CC0 1.0; these machine surfaces contain no GregTech logo.

All120 material consumers apply tint0 only to colored layers; Awakened Draconium, Octine, Infinity and Lumium light only those colored quads in world and item models. Overlay lighting is unchanged, with no emitted world light. Drawer UP/DOWN use a shared vertical model so front/back take source precedence and horizontal faces keep side textures; Standard has four horizontal variants. Automated resource/model and real rendering-packet consumer tests passed; all60 Standard display consumers passed native validation. Two official datagen runs and final hashing agree on50,456 resources. This record does not claim actual-client observation.

All120 material consumers apply tint0 only to colored layers; Awakened Draconium, Octine, Infinity and Lumium light only those colored quads in world and item models. Overlay lighting is unchanged, with no emitted world light. Drawer UP/DOWN use a shared vertical model so front/back take source precedence and horizontal faces keep side textures; Standard has four horizontal variants. Automated resource and rendering-consumer checks remain mandatory; this record does not claim actual-client observation.


### B04 material Hopper/Queue consumers (2026-10-12)

The full120 material products reuse the existing12 CC0 assets under `assets/gt6modern/textures/block/machine/automation/{hopper,queuehopper}/{colored,overlay}/{top,bottom,side}.png`. Planning byte checks matched pinned GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`; this candidate imports or changes no PNG. Material color is consumed on colored faces at tint0; only direct source GLOWING materials (Lumium, Octine, Awakened Draconium, Infinity) receive colored-quad fullbright in world/item models. Overlay faces are neither tinted nor made fullbright; blocks emit no light. Six-facing models retain a world-up bowl and omit the spout for UP. Automatic resource/baked-event tests are prepared, not yet run; no real-client screenshot is asserted.


## B04 Conveyor animated surfaces (2026-10-13)

Exact non-logo CC0 1.0 assets from GregTech6/gregtech6 commit `3703e40308c8c030763fd6297dea8b210d2a77b1`, under `LICENSE.assets`. These are the source Conveyor in/out arrows, with original animation metadata; no logo derivatives. Both fronts and reversed backs use these same two atlased sprites.

- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/in.png` ← `src/main/resources/assets/gregtech/textures/blocks/machines/covers/conveyor/in.png`; SHA-256 `1a98c8952bc685f3a7c4b93bb3b26ad8440b340063d77cd658c072dfe3dfdc8a`.
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/in.png.mcmeta` ← `src/main/resources/assets/gregtech/textures/blocks/machines/covers/conveyor/in.png.mcmeta`; SHA-256 `920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891`.
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/out.png` ← `src/main/resources/assets/gregtech/textures/blocks/machines/covers/conveyor/out.png`; SHA-256 `c7da006b0724127581662e5a853654ef69f92bd909582e74d94d4cb6a0fc11d7`.
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/out.png.mcmeta` ← `src/main/resources/assets/gregtech/textures/blocks/machines/covers/conveyor/out.png.mcmeta`; SHA-256 `920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891`.

### B04 Pump Cover arrows (2026-10-13 source candidate)

Exact CC0 legacy copies from commit `3703e40308c8c030763fd6297dea8b210d2a77b1`, legacy `src/main/resources/assets/gregtech/textures/blocks/machines/covers/pump/`, modern `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pump/`. No generated art or logo asset. Both PNGs are 16×64 RGBA, four animation frames; metadata frametime 2.

| File | SHA-256 |
|---|---|
| in.png | 747247fb9612206a896dad20182634c686f0d6ac71020419cb22911fea174e3f |
| out.png | b5761893e65dbca350f3f768af52af59624448abbe2ed449da26974a92a82066 |
| in.png.mcmeta | 920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891 |
| out.png.mcmeta | 920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891 |

PumpCoverTexture maps exact ten IDs to front/back inverse arrows through the existing block atlas renderer. The original source-only checkpoint had not run runtime/resource fixtures. Automated texture/renderer/resource fixtures now pass within the4,681-test final Java/build on2965b985; source hashes above remain unchanged. Official generation onca6035f5 is stable at51,677 resources with zero writes/removals on repeat. Actual client visual observation is owner-waived, so no screenshot-based visual acceptance is claimed.


### B04 Retriever1031 static surfaces (2026-10-13)

Pinned GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`,
`src/main/resources/assets/gregtech/textures/blocks/machines/covers/retrieveritem/`.
The source `LICENSE.assets` dedicates these non-logo assets to CC0 1.0.
Both are unchanged16×16 static PNGs; the source has no animation metadata.

- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/retrieveritem/normal.png` ← `normal.png`; SHA-256 `c4b860dcc9d973fe0d457204d5e0e106e86e09e4c96d7758004d64a09ceff3bd`.
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/retrieveritem/inverted.png` ← `inverted.png`; SHA-256 `6b6b96a216f6b914c0d21758314902fd5e6a24191f0d5398c694a8404722e1aa`.

### B04 Robot Arm animated arrows — 2026-10-13

Exact non-logo CC0 1.0 copies under pinned GregTech6 `LICENSE.assets`, commit3703e40308c8c030763fd6297dea8b210d2a77b1. Source directory `src/main/resources/assets/gregtech/textures/blocks/machines/covers/robotarm/`; destination `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/`.

- `in.png`: SHA-256 `9e41ccc13c149f3f82ca52d3b41bcfcfcb831fdbb5665601ccab837e4b61566e`.
- `out.png`: SHA-256 `b4f0125e39d28a71e5f9d2b16c2abf9fe257c9a4cbf91b5737c0a91ddf91a648`.
- Both `.png.mcmeta`: SHA-256 `920176fe0c003f6f293aab5fc344418356377d273c414a8f5378755e25674891`.

The two16×64 RGBA surfaces retain four animation frames with frametime2. Exact ten-family front/back inverse arrows use the existing atlas renderer. Final89b40ffa automated resource/renderer/animation assertions and113-row specialized asset lock pass; all111 preceding locks remain exact. Two official generation rounds agree on51,677 resources. No actual-client screenshot or visual observation is claimed. See the [source asset record](../archive/reports/B04-ROBOT-ARM-COVER-ASSET-SOURCES-2026-10-13.md).


### B04 Vent1022 finite-runtime assets — 2026-10-13

The three 16×16 opaque, non-logo sprites were inspected from pinned
GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`. `LICENSE.assets`
dedicates these otherwise-unmarked assets to CC0 1.0. No logo or generated
replacement art is used. Source prefix:
`src/main/resources/assets/gregtech/textures/blocks/machines/covers/vent/`.
Modern prefix:
`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/vent/`.

- `front.png` → `front.png`; SHA-256 `1a900f4d7210e53c4dd9cfd396937112d2030b3e597bca909dda8260cb9eb921`.
- `back.png` → `back.png`; SHA-256 `3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9`.
- `sides.png` → `sides.png`; SHA-256 `0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689`.

The block-atlas renderer consumes the source front/back plus four thin sides,
with an opaque full panel in front of the connector. This does not disable
actual transport connections. `SpecializedCoverAssetLockTest` extends the
current 115-entry inventory to exactly 118; both the list and filesystem count
are 118. JVM resource-contract tests and physical-client observation are not
claimed by the source-only validation pass.


### B04 Pressure Valve 2000 static sprites — 2026-10-13

Exact non-logo CC0 1.0 copies under pinned GregTech6 `LICENSE.assets`, commit
`3703e40308c8c030763fd6297dea8b210d2a77b1`. Source directory:
`src/main/resources/assets/gregtech/textures/blocks/machines/covers/pressurevalve/`.
Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pressurevalve/`.
Both files are unchanged 16×16 RGBA PNGs; neither has animation metadata.

- `front.png` → `front.png`; SHA-256 `c387e4fdee1e12821557f20e469168b38b0d173416bf94054bea6867c61f5f5e`.
- `side.png` → `side.png`; SHA-256 `edb1753aff88e8694a099f7803a285cf43aaf8bb75c2959f3e6f87c62ec51255`.


### B04 Drain1020 finite-runtime assets — 2026-10-13

Three exact unmodified non-logo CC0 1.0 copies from GregTech6
`3703e40308c8c030763fd6297dea8b210d2a77b1`, under its `LICENSE.assets`.
Source prefix: `src/main/resources/assets/gregtech/textures/blocks/machines/covers/drain/`.
Modern prefix: `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/`.
The actual pixels were inspected: a gray drain grille and plain gray back/sides,
all opaque 16×16 RGBA PNGs. No logo, animation metadata or replacement art.

- `front.png` → `front.png`; SHA-256 `ea558072582225073d8199f12fa0e4a0b62c9da87f50108207431689b3667393`.
- `back.png` → `back.png`; SHA-256 `3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9`.
- `sides.png` → `sides.png`; SHA-256 `0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689`.

Exact Drain1020 uses front outward, back inward and sides on the four thin
edges, reusing the existing Vent panel transforms. No additional geometry,
item model or registration is introduced. The existing 120 locked entries
retain their paths, bytes, hashes and relative order; three Drain entries bring
the sorted declaration and required exact filesystem inventory to 123.
Static checks verify the unchanged old declarations and all 120 original Git
blob hashes, plus the three new source copies; the parent Git inventory plus
these three paths equals the declared 123-file set. The source-only checkout omits the prior 120 PNGs, so the complete
filesystem inventory is not validated here; its strict 123-file test remains
required in the complete tree. Java resource-contract, datagen, native and
actual-client validation are NOT_RUN in this source pass.

## B04 Crafting Cover1001 six world designs (2026-10-13)

Pinned source commit `3703e40308c8c030763fd6297dea8b210d2a77b1`, tree
`a164302f62a326208fd2076de6fb7cdb0b4602ee`. Source directory:
`src/main/resources/assets/gregtech/textures/blocks/machines/covers/crafting/`.
Destination: `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/`.
These six 16×16 non-logo crafting-grid images were visually inspected and copied byte-for-byte.
Legacy `LICENSE.assets` / `COPYING.assets` dedicate these assets to CC0 1.0;
they are not GregTech logo derivatives. Identical source/destination SHA-256:

| Basename | SHA-256 |
|---|---|
| `0.png` | `d403c86476790756560098c83ab374be268510434f88669f66b31e7cde22a59a` |
| `1.png` | `de6041061387bca2ce6ed8311b9d85991eb2ac26fa15680741c630896cb93f0e` |
| `2.png` | `68afeb0d8480a3ddb6d87c736aa3b318467ee0d948b05d1c90cb4018cd75ae71` |
| `3.png` | `2d922a270ed96eb7abc49eab430d97f17d6759dc70d9feddb80a8a59682b7930` |
| `4.png` | `60830229d1ef87c741441208aee6ed170c6f83a7b1157ebf0eca02000dc02610` |
| `5.png` | `aefb4d2a826f3014ed730b29c52c8232e9f275edb2d69aa43234cc14f16ef5dd` |

Renderer source selects mode modulo six over the existing cover background. No item sprite is imported or replaced in this entry. Runtime/generated output validation remains pending.

### S9 quantumenergizer quantum_laser (2026-10-13)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is the class's own `CustomIcon` calls: MultiTileEntityQuantumEnergizerLaser (the quantum energizer lasers 10121-10125) declares `machines/quantumenergizer/quantum_laser/{colored,overlay,overlay_active}/{front,back,side}` and selects them by `aSide==mFacing?0 : aSide==OPOS[mFacing]?1 : 2`, the same S4 front/back/side shape with an active overlay layer that the electric laser uses. Unlike the converter-hosted lasers, these rows are hosted by the generic MachineBlock, so their idle/active blockstate variants do make the active model reachable.

- **quantumenergizer/quantum_laser**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/colored/back.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/colored/front.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/colored/side.png` SHA-256 `D3DD56BEE9E777C0800831C570E523300B4C100A75B23A1B6C9ED3948E38B25E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/overlay_active/back.png` SHA-256 `0FE48976578FE023B4AD2EC97D7839EBF3BB53825AD67C5E6CE376462C371112`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/overlay_active/front.png` SHA-256 `8AA1E3925D65FD057270593E8F56B445EBB8287F872FE12F743C695A28AAE8DB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/overlay_active/side.png` SHA-256 `FEF048ADE7A8EB479F27B587FFC4648E536059F1B9AD471F0AE3C15723B79BC4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/overlay/back.png` SHA-256 `8782F3171417FE0BD61A410129EE779B9DF26FF796E530BEEA7502AFE01F1E06`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/overlay/front.png` SHA-256 `D1152F690913D11BC286FEC25B44A44CF4CE38DED8C72C3DA2B404F353EBDBEB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/quantumenergizer/quantum_laser/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/quantumenergizer/quantum_laser/overlay/side.png` SHA-256 `5A1AA7F1375203DF87905992547A6CB21FD81F90AE327E86C16ED77FC7B13514`

### S9 energystorages crystal chargers and ZPM dechargers (2026-10-13)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is each class's own `CustomIcon` calls. MultiTileEntityCrystalCharger / MultiTileEntityCrystalChargerLarge (10130-10149) declare `machines/energystorages/crystal_laser{,_large}/{colored,overlay,overlay_active}/{front,side}` - front and side only, so their families record hasBack=false and their back faces reuse side. MultiTileEntityZPMDechargerQU / ...EU (11170/11171) declare `machines/energystorages/zpm_quantum` and `/zpm_electricity` with all three faces. The legacy `overlay_blinking` layer is not ported: D145 exposes exactly two presentation states (idle/active), the same boundary already applied to the flux/rotation families.

- **energystorages/crystal_laser**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser/overlay_active/front.png` SHA-256 `3662FBD21E17077F9E74D7315EB2ECC144F0EBB2E01840ED1BF16FED86E0FFEE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser/overlay_active/side.png` SHA-256 `D10032144F8C902D91248F950F4186FCBECDA34420169858EEAE74DE18BDCF35`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser/overlay/front.png` SHA-256 `DADFB10EA4E61C577AA277880767AF657F3BBE19144701AC6FCBE6E97332BEEA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser/overlay/side.png` SHA-256 `AEF1E8D84CE0EBB2A358F6F7C7DE012A3FA116B6D7979222A83114A5E7917C73`
- **energystorages/crystal_laser_large**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser_large/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser_large/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser_large/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser_large/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser_large/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser_large/overlay_active/front.png` SHA-256 `3662FBD21E17077F9E74D7315EB2ECC144F0EBB2E01840ED1BF16FED86E0FFEE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser_large/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser_large/overlay_active/side.png` SHA-256 `A305B12B4EA1446A53AC263F1BDEA34F4B3E400FC8C7FA5E848F320EE2BA591B`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser_large/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser_large/overlay/front.png` SHA-256 `DADFB10EA4E61C577AA277880767AF657F3BBE19144701AC6FCBE6E97332BEEA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/crystal_laser_large/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/crystal_laser_large/overlay/side.png` SHA-256 `1D38B53FBE21F9D0763DCFFABC6A73D6992A327E74B3F452E92FF454F4E6D243`
- **energystorages/zpm_electricity**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/overlay_active/back.png` SHA-256 `6589278B27A2A353BAC0D85A9F01F305538C8D8AB5896F322911EEDB956ADD1E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/overlay_active/front.png` SHA-256 `EB0B3A8C6BAE86E319D153AF758C8094695DD63ED2D2991CA72920DAB1D76428`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/overlay_active/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/overlay/back.png` SHA-256 `6589278B27A2A353BAC0D85A9F01F305538C8D8AB5896F322911EEDB956ADD1E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/overlay/front.png` SHA-256 `D6EDA0DDA3878355B762C6B60356A5B1EB6746079822A282963C1285921E71A3`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_electricity/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_electricity/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **energystorages/zpm_quantum**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/overlay_active/back.png` SHA-256 `6589278B27A2A353BAC0D85A9F01F305538C8D8AB5896F322911EEDB956ADD1E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/overlay_active/front.png` SHA-256 `8AA1E3925D65FD057270593E8F56B445EBB8287F872FE12F743C695A28AAE8DB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/overlay_active/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/overlay/back.png` SHA-256 `6589278B27A2A353BAC0D85A9F01F305538C8D8AB5896F322911EEDB956ADD1E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/overlay/front.png` SHA-256 `D1152F690913D11BC286FEC25B44A44CF4CE38DED8C72C3DA2B404F353EBDBEB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/energystorages/zpm_quantum/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/energystorages/zpm_quantum/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`

## B04 advanced button 32711

The 752 PNGs under `textures/block/machine/advanced_button/{family}/{index}/`
are exact byte copies from GregTech6/gregtech6 commit
`3703e40308c8c030763fd6297dea8b210d2a77b1`, source path
`src/main/resources/assets/gregtech/textures/blocks/machines/redstone/buttons/advanced/`.
Each source and destination path, commit, license and SHA-256 is recorded in
[advanced-button-assets.json](advanced-button-assets.json).
The pinned README and LICENSE.assets dedicate non-logo assets to CC0 1.0;
LICENSE.logos applies only to logo/derivative assets. The complete 94-design
contact sheet was inspected: blank, digits, letters, punctuation, arrows, faces
and generic symbols; no GregTech logo or derivative was identified.
No PNG was recolored, resampled, composited or otherwise modified for import.
Design families contain 1,10,26,11,8,16,22 entries. Every design carries exactly
colored/overlay/glowing/glowverlay, each with off/on variants.
Loader_MultiTileEntities:2234 sets TinAlloy; modern material appearance supplies
the colored/glowing tint, and overlays are untinted. Only glowing/glowverlay
receive fullbright. Geometry is the source 8x8x2 six-face mount.

### S9 redstone sensors (2026-10-13)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is each class's own `CustomIcon` calls under `gregtech/tileentity/sensors`: every sensor declares `machines/redstone/sensors/<name>/{colored,overlay}/{front,back,side}` - colored plus one overlay layer and no active layer - which is the S4 front/back/side shape with the static overlay as its runtime layer. All 21 rows share the stainless-steel material, so the per-sensor icons carry the visual difference rather than a tint.

- **redstone/sensors/bucketometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/bucketometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/bucketometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/bucketometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/bucketometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/bucketometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/bucketometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/bucketometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/bucketometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/bucketometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/bucketometer/overlay/front.png` SHA-256 `4FA2CF14F0332A3C5ABBFA5B1DCA6F79B2C8C4FA4AF2D55625B01E05094D4A87`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/bucketometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/bucketometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/chronometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/chronometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/chronometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/chronometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/chronometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/chronometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/chronometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/chronometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/chronometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/chronometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/chronometer/overlay/front.png` SHA-256 `2A667F939ECB463D5EC0B1BA907E877A6E75F1DF4D2F36299841E19E95DA24E0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/chronometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/chronometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/electrometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/electrometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/electrometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/electrometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/electrometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/electrometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/electrometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/electrometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/electrometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/electrometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/electrometer/overlay/front.png` SHA-256 `5C28D9A627936958BCBDCB26C4C460BA106177EBC582071163606F6A1048E238`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/electrometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/electrometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/fluidometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/fluidometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/fluidometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/fluidometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/fluidometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/fluidometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/fluidometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/fluidometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/fluidometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/fluidometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/fluidometer/overlay/front.png` SHA-256 `08A5A6DBFC5A864A9CD6AA35FF33BA1B97B44E65912D0CAA500E726AC327BF7D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/fluidometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/fluidometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/geigercounter**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/geigercounter/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/geigercounter/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/geigercounter/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/geigercounter/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/geigercounter/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/geigercounter/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/geigercounter/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/geigercounter/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/geigercounter/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/geigercounter/overlay/front.png` SHA-256 `B4E405F94A97DC04557F99BB79339F0DC3BE2A800EBBE6FF36C89720EEAFB0D7`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/geigercounter/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/geigercounter/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/gibblometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/gibblometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/gibblometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/gibblometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/gibblometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/gibblometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/gibblometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/gibblometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/gibblometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/gibblometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/gibblometer/overlay/front.png` SHA-256 `226A11410BC89854C503E679EB77CF3F506F42CFF6F9D9913F1B1D9222BBFBA1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/gibblometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/gibblometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/heavyweightometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/heavyweightometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/heavyweightometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/heavyweightometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/heavyweightometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/heavyweightometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/heavyweightometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/heavyweightometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/heavyweightometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/heavyweightometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/heavyweightometer/overlay/front.png` SHA-256 `1D415638CE9DE7F4517BCC93731F0CD98605A08FFA672A8693A9468CCCEC1E46`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/heavyweightometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/heavyweightometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/itemometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/itemometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/itemometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/itemometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/itemometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/itemometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/itemometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/itemometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/itemometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/itemometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/itemometer/overlay/front.png` SHA-256 `6C9E2F2206569DD5E80DF0F04621F3820923F1D24CDEE3F0E69D55F1C21C5B46`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/itemometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/itemometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/kilobucketometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilobucketometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilobucketometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilobucketometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilobucketometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilobucketometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilobucketometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilobucketometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilobucketometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilobucketometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilobucketometer/overlay/front.png` SHA-256 `CC22308F935BF9D252ED868AED407EAF77EF9F2A2955F4E9D512BC50A86517F9`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilobucketometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilobucketometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/kilogibblometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilogibblometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilogibblometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilogibblometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilogibblometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilogibblometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilogibblometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilogibblometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilogibblometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilogibblometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilogibblometer/overlay/front.png` SHA-256 `78DA3CD21C1255FE113801929E624DCF99B2756BBF695B33D56D86E769830C83`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/kilogibblometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/kilogibblometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/laserometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/laserometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/laserometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/laserometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/laserometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/laserometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/laserometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/laserometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/laserometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/laserometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/laserometer/overlay/front.png` SHA-256 `53B39F401F43613BD970AD07132ACFACA314E2F1712F23C409E2C937945D96D4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/laserometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/laserometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/lightweightometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/lightweightometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/lightweightometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/lightweightometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/lightweightometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/lightweightometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/lightweightometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/lightweightometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/lightweightometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/lightweightometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/lightweightometer/overlay/front.png` SHA-256 `387CC3E78F7E23CACBABAA9A127EC503A30B69A390E731DD26CB62BDF940ACD6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/lightweightometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/lightweightometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/luminometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/luminometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/luminometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/luminometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/luminometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/luminometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/luminometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/luminometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/luminometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/luminometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/luminometer/overlay/front.png` SHA-256 `63DA87FFF8AB320775068583F0C7A29EEDCB9BEA10A363E9D5ABDFBF54695390`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/luminometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/luminometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/mediumweightometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/mediumweightometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/mediumweightometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/mediumweightometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/mediumweightometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/mediumweightometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/mediumweightometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/mediumweightometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/mediumweightometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/mediumweightometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/mediumweightometer/overlay/front.png` SHA-256 `56F9F435A796F53D8B3DEB4C022F6ADA01B34414CC96F63E91E055B8BC71E58A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/mediumweightometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/mediumweightometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/playercounter**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/playercounter/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/playercounter/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/playercounter/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/playercounter/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/playercounter/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/playercounter/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/playercounter/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/playercounter/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/playercounter/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/playercounter/overlay/front.png` SHA-256 `EBBEA7B9D4A75E552B67D055BB1FC8C9088B4A503120463455F463A9B686EA79`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/playercounter/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/playercounter/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/progressmeter**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/progressmeter/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/progressmeter/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/progressmeter/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/progressmeter/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/progressmeter/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/progressmeter/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/progressmeter/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/progressmeter/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/progressmeter/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/progressmeter/overlay/front.png` SHA-256 `F44441E5059303B75757AEAFF1C5B756C35AB65A6C92618DAED64E8CD3C7F9DB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/progressmeter/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/progressmeter/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/stackometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/stackometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/stackometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/stackometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/stackometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/stackometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/stackometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/stackometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/stackometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/stackometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/stackometer/overlay/front.png` SHA-256 `C0DC3A46C4C04D425B0946624A2D5CB76AAC38877B43050953775263591AA6E8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/stackometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/stackometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/superheavyweightometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/superheavyweightometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/superheavyweightometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/superheavyweightometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/superheavyweightometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/superheavyweightometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/superheavyweightometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/superheavyweightometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/superheavyweightometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/superheavyweightometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/superheavyweightometer/overlay/front.png` SHA-256 `576DC4B38A9834385C09C6DAFFDEE4596174C5B5BB1F07FB80348ECD9699AB62`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/superheavyweightometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/superheavyweightometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/tachometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tachometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tachometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tachometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tachometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tachometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tachometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tachometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tachometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tachometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tachometer/overlay/front.png` SHA-256 `260DD3B503864EB7076531F5E8F26C2E7FA105DEF47644956A644FDFBBAB84D7`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tachometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tachometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/thermometer**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/thermometer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/thermometer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/thermometer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/thermometer/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/thermometer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/thermometer/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/thermometer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/thermometer/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/thermometer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/thermometer/overlay/front.png` SHA-256 `E1F013A1D442694429065CA406F650B838B363D97CAE0E1160C0EF7B900FD3CB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/thermometer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/thermometer/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
- **redstone/sensors/tpsmeter**
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tpsmeter/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tpsmeter/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tpsmeter/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tpsmeter/colored/front.png` SHA-256 `947C71ACD0246CE6C3173F72ED1C71559653B9E7F043E6E42E28A50D101F2AE4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tpsmeter/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tpsmeter/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tpsmeter/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tpsmeter/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tpsmeter/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tpsmeter/overlay/front.png` SHA-256 `4A909E8E5FB4AD511D81084F3785ED050FE856950C8D96764729B692E8AE31A6`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/redstone/sensors/tpsmeter/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/redstone/sensors/tpsmeter/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`

### S9 autotools hammer and igniter (2026-10-12)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is each class's own `CustomIcon` calls. MultiTileEntityAutoToolHammer (15001-15004) declares `machines/autotools/hammer/{colored,overlay}/{front,back,side}`; MultiTileEntityAutoToolIgniter (15010-15015) declares only `machines/autotools/igniter/{colored,overlay}/{front,side}` and selects them by `aSide==mFacing?0 : 1`, so it has no back art and its back faces resolve to side - the family records hasBack=false for it.
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/hammer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/hammer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/hammer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/hammer/colored/front.png` SHA-256 `4B4FA33610D181EB6CE8D6A5586C1029C402E8EBADD93F8A5C96F22C0B62680D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/hammer/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/hammer/colored/side.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/hammer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/hammer/overlay/back.png` SHA-256 `21E6E11B6BC8131A96AA263CE43BC09DFA46ED138D8881345DEB27E8FE734195`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/hammer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/hammer/overlay/front.png` SHA-256 `EC28A859520FFD5C399300229C79774578C3AB0A96AC46B16121000A67E55B58`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/hammer/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/hammer/overlay/side.png` SHA-256 `32E5589CB92A541057B0CE11D2A69B57CAC2D27D8C52B335C545DBDD4D2AF242`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/igniter/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/igniter/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/igniter/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/igniter/colored/side.png` SHA-256 `03E6CE130F51F9FE6EB3408315523A1678A15B2626FB9E69807F744BB794AF67`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/igniter/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/igniter/overlay/front.png` SHA-256 `88259343B665CE4A60AE2DBD46AE54A6406E11E5C76C6B6FCD2F8FA0F1A76DDC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/autotools/igniter/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/autotools/igniter/overlay/side.png` SHA-256 `B7E03BFE797FEAE5B486FC11B0DFCCC143ECBECD145AF4E1AEC733A0254DFFFD`
### S9 multiblockmains large heat exchanger, turbines, dynamos (2026-10-17)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is each class's `NBT_TEXTURE` in `Loader_MultiTileEntities`: `largeheatexchanger` (17197), `largeturbine` (17211-17214), `largedynamo` (17221-17224) and `gasturbine` (17231-17234), resolved by `TileEntityBase10MultiBlockBase` as `machines/multiblockmains/<name>/{colored,colored_front,overlay,overlay_front}/{bottom,top,side}`. Directory names are snake_case (#403), not the loader's spelling; the legacy name stays traceable through the legacy path on every row below.

  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay_front/bottom.png` SHA-256 `25E9A0E3072F72F92791E0611F70E9275CC4ABDF59C92065714C3648B53AA6BC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay_front/side.png` SHA-256 `43DE1896BEF12ED23F903714B6E62374CDFF5D7CDE869F0FC4C69D1CAFF306E8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay_front/top.png` SHA-256 `140004ED343088176EC33A6801D29D04A4EE47DB43E468FF8AB32DC8C2810204`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/bedrockdrill/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/bedrock_drill/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored_front/bottom.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored_front/side.png` SHA-256 `39BE6FE649A62A4C6A714B10503B40AB305102BB6F083D6F6665105ABDC6E2D0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored_front/top.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored/bottom.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored/side.png` SHA-256 `39BE6FE649A62A4C6A714B10503B40AB305102BB6F083D6F6665105ABDC6E2D0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/colored/top.png` SHA-256 `512528C620CD8ED0659161F7FD2CED159F526316D9E678AC3AA3C752CC9EACBB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay_front/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay_front/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay_front/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/crucible/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/crucible/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/overlay_front/bottom.png` SHA-256 `8BB228B7D170DAFE2FA9A2E8E8BC0E6C92C2156BC42DE82961AF864E1E30BFEA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/overlay_front/side.png` SHA-256 `69FD2BBBC82A77CB1DB099BF09A5B0F02B21253682CF30C2D3B51334316CF0B4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/overlay_front/top.png` SHA-256 `A5C32EE260D44D3708A570FE0FB5905783971A9EF5BF9ED11DEAE959DDEFFCCA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/gasturbine/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/gas_turbine/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/overlay_front/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/overlay_front/side.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/overlay_front/top.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largedynamo/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_dynamo/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/overlay_front/bottom.png` SHA-256 `7CB53218FD3A8A9E8DFE1EB08E29990993C58E1C8FF0F0E517B65C1D264161DA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/overlay_front/side.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/overlay_front/top.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeheatexchanger/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_heat_exchanger/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/overlay_front/bottom.png` SHA-256 `8BB228B7D170DAFE2FA9A2E8E8BC0E6C92C2156BC42DE82961AF864E1E30BFEA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/overlay_front/side.png` SHA-256 `69FD2BBBC82A77CB1DB099BF09A5B0F02B21253682CF30C2D3B51334316CF0B4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/overlay_front/top.png` SHA-256 `A5C32EE260D44D3708A570FE0FB5905783971A9EF5BF9ED11DEAE959DDEFFCCA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeturbine/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_turbine/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay_front/bottom.png` SHA-256 `B41DF1E22F916ABD110733C5F5886115FFFA13012E49DE1767C38B396ECC57EC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay_front/side.png` SHA-256 `94ADBE03462CA420F1D9322BFFE91584FF361F7E1D1F00F5567148A5377B217D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay_front/top.png` SHA-256 `29A16B495DB80D2ABD4E65D1EC38B4E1220116ECFAD6A46637114396B427967A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/lightningrod/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/lightning_rod/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay_front/bottom.png` SHA-256 `D14D69DB5DEAB5C2AB323351FE5E9F573D1108CEDCA34849E8395539D9079090`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay_front/side.png` SHA-256 `CCA32B0DFA4B1B5855D029E57C53053F7BC751E6C2F3F9118E8F17F6119B5EC1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay_front/top.png` SHA-256 `BE30702AB014E61AD81454C26A39473146A377D6E9110BB2F722399FB37B2DB4`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/logisticscore/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/logistics_core/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay_front/bottom.png` SHA-256 `7CB53218FD3A8A9E8DFE1EB08E29990993C58E1C8FF0F0E517B65C1D264161DA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay_front/side.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay_front/top.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankmetal/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_metal/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored_front/bottom.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored_front/side.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored_front/top.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored/bottom.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored/side.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/colored/top.png` SHA-256 `84FBF7592063F4E3A573E5F16380A8A1036762EFA15FD8CEFB5C93B4983B85EE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay_front/bottom.png` SHA-256 `7CB53218FD3A8A9E8DFE1EB08E29990993C58E1C8FF0F0E517B65C1D264161DA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay_front/side.png` SHA-256 `50D66EB5CB4A4AAD162981044DDAC3B28260CE8B839159F8EC771A43FCA3429F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay_front/top.png` SHA-256 `84DC0EC51853D324AF69084ABBB34A4795C8AB265D578D4385BFC7240F3AE67F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay/bottom.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay/side.png` SHA-256 `C95714EAEE8B875393A7F5B22CE71D9E5B6A21596D71810ADA3873B96F95609C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/tankwood/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/tank_wood/overlay/top.png` SHA-256 `42492B4A8A79C6A7C1C340B2A3A6628DB0FECB68237AA2A02A75482517B61E0E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay_front/bottom.png` SHA-256 `B41DF1E22F916ABD110733C5F5886115FFFA13012E49DE1767C38B396ECC57EC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay_front/side.png` SHA-256 `94ADBE03462CA420F1D9322BFFE91584FF361F7E1D1F00F5567148A5377B217D`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay_front/top.png` SHA-256 `29A16B495DB80D2ABD4E65D1EC38B4E1220116ECFAD6A46637114396B427967A`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/vondagraagg/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/vondagraagg/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`

### S9 multiblockmains largeboiler (2026-10-11)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is MultiTileEntityLargeBoiler's `NBT_TEXTURE` value in `Loader_MultiTileEntities` (`largeboiler`), resolved by `TileEntityBase10MultiBlockBase` as `machines/multiblockmains/largeboiler/{colored,colored_front,overlay,overlay_front}/{bottom,top,side}`. Directory name is snake_case (#403), not the loader's spelling; the legacy name stays traceable through the legacy path on every row below.

  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/colored_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/colored_front/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/colored_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/colored_front/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/colored_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/colored_front/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/colored/bottom.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/colored/side.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/colored/top.png` SHA-256 `37DAB1B9C5E4ACBB51DD8DF66CB4FFB391D9EAE3C6EE95C8FC5D15B3969E8810`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/overlay_front/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/overlay_front/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/overlay_front/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/overlay_front/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/overlay_front/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/overlay_front/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/overlay/bottom.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/overlay/side.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/multiblockmains/largeboiler/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/multiblockmains/large_boiler/overlay/top.png` SHA-256 `F1C5FA5625303BA20B7BF175EB94DCC5A25E4A2ED2DAA79082CEE56628247E32`

## B04 standalone Mossy Stone Chest sheets (#458, 2026-10-18)

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`
`LICENSE.assets`/`COPYING.assets` dedicate these non-logo assets under CC0-1.0.
Both 64×64 images were inspected and copied byte-for-byte. Source paths are under
`src/main/resources/assets/gregtech/textures/model/gt.multitileentity/`;
modern paths are under
`neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/`.

| Source | Modern | SHA-256 |
| --- | --- | --- |
| `lootchest.colored.png` | `loot_colored.png` | `2173d8eee124c6c2256c953af27bca7fe25abe5de5e138d4ba2121aef538c1cc` |
| `lootchest.plain.png` | `loot_plain.png` | `680cad00851d1929123b40cd3897483009eb36e15993afc965288ebd5ddec15e` |

Loader L151 binds the standalone 32745 chest to `MT.Stone` and `lootchest`.
`MaterialChestRenderer` consumes the pair with Stone tint on colored and white on
plain, ambient lighting, existing source-coordinate single-chest geometry and
cubic lid hinge. Its closed item model uses the same source UVs and tint rule.
The colored bytes match wood reinforcement; the distinct loot plain atlas is
retained. The material Chest/Locker family remains exactly 180 entries.
### S9 basicmachines bumblelyzer (2026-10-17)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is MultiTileEntityBasicMachine's own `CustomIcon` set, which resolves `machines/basicmachines/<tTextureName>/{colored,overlay,overlay_active,overlay_running}/<face>`; the NBT_TEXTURE for 20541-20545 is `bumblelyzer` (pinned `Loader_MultiTileEntities.java:1608-1612`, five `MultiTileEntityBasicMachineElectric` rows, recipe map `RM.Bumblelyzer`). The legacy Bumbliary tool blocks (32741/32007, `Loader_MultiTileEntities.java:2222-2223`) use the unrelated `machines/tools/bumbliary` set, so none of this art belongs to them.

**Ownership of this art in GT6 Modern.** The consumer is the functional bee-analyzer family `gt6modern:bumblelyzer` / `bumblelyzer_tier_2`..`bumblelyzer_tier_5` (`BumbliaryAssetsProvider`, the port of MTE 20541-20545). The legacy-id catalog shell rows `gt6modern:machine/basic_processing/20541`-`20545` derive from the same NBT_TEXTURE and so carry the same art through `MachineBlockAssetsProvider`; they are a second, non-functional registration of the same legacy ids, recorded as a separate finding outside this repository tree and scheduled to be raised as an issue after owner review. Both render from this one imported set.

**Byte identity of the `.mcmeta`.** The SHA-256 values below hash the committed blobs (legacy side read as `git cat-file blob HEAD:<path>`). `*.mcmeta` is pinned to `text eol=lf` in `.gitattributes`, so the LF blob is what the tree and the hashes describe: `95F5FF49…` is the CRLF-materialisation artifact of an `core.autocrlf=true` checkout, not the imported content. A CRLF checkout of the same file is 49 bytes / `95F5FF49…`; the blob is 45 bytes / `920176FE…`.

  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/colored/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/colored/bottom.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/colored/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/colored/left.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/colored/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/colored/right.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/colored/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/colored/top.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_active/back.png` SHA-256 `8FB4BA1C0A9B298CC2AC33E59C5C6B2A6F4FE2DC800B99C9E3752471ECCB9A4C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_active/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_active/bottom.png` SHA-256 `1F3468692A261C5915A20045B3C9792E51B873F086EE8E614C6CF4E641AC0E17`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_active/front.png` SHA-256 `0CC708F571C6816CA8D42E3EEC4E5331A34D38C1C79AF2AF7AA8A61C675408F8`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_active/front.png.mcmeta` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_active/front.png.mcmeta` SHA-256 `920176FE0C003F6F293AAB5FC344418356377D273C414A8F5378755E25674891`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_active/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_active/left.png` SHA-256 `D2F60AE197C516EDA962575DA180EA13B981BA03684575313838ED89910131E0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_active/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_active/right.png` SHA-256 `F42170545588A7F88935FCD681461619AE8DD723FFDE8D9C6366AC97006964C9`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_active/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_active/top.png` SHA-256 `500B1D869C64684FB471BD34232ABD65029B693C89403311EA8990B30D623C83`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_running/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_running/back.png` SHA-256 `DE7F12CFB6D62D00E8F9E4D25F563ECE855EA10CF605B363B77AF401921AC06C`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_running/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_running/bottom.png` SHA-256 `1F3468692A261C5915A20045B3C9792E51B873F086EE8E614C6CF4E641AC0E17`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_running/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_running/front.png` SHA-256 `B657D24EBAD0938CA82EF8E1507D687AF5EF64E6A3D4A00A18B9F12FF6CC4BC1`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_running/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_running/left.png` SHA-256 `D2F60AE197C516EDA962575DA180EA13B981BA03684575313838ED89910131E0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_running/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_running/right.png` SHA-256 `F42170545588A7F88935FCD681461619AE8DD723FFDE8D9C6366AC97006964C9`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay_running/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay_running/top.png` SHA-256 `C0F942E612BDFE350AC39866E72EBE9353E9531805CFE8575CC2BF3208FE4620`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay/back.png` SHA-256 `C0AD9F862837826F8AAEEC4C40E395F124BB1D71FA1489E16224E7F5922F2291`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay/bottom.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay/bottom.png` SHA-256 `1F3468692A261C5915A20045B3C9792E51B873F086EE8E614C6CF4E641AC0E17`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay/front.png` SHA-256 `1B691CCD997491AF47A8519F8490D9329E70D4F13F54A3424EE014E2003A9B37`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay/left.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay/left.png` SHA-256 `D2F60AE197C516EDA962575DA180EA13B981BA03684575313838ED89910131E0`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay/right.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay/right.png` SHA-256 `F42170545588A7F88935FCD681461619AE8DD723FFDE8D9C6366AC97006964C9`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/bumblelyzer/overlay/top.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/basicmachines/bumblelyzer/overlay/top.png` SHA-256 `5EF746752D00452813EAC23862D89FED65F90BCAA09D8707AECB8D8D864E458A`


### S9 material_family blocksolid for the tool crossings (2026-10-17)

The 39 tool crossing rows (MultiTileEntityCrossing) draw their shell from the material's own solid block texture: legacy calls `BlockTextureDefault.get(mMaterial, OP.blockSolid, mRGBa, glowing)`, which resolves to `materialicons/<SET>/blockSolid.png` plus `blockSolid_OVERLAY.png`, tinted by the material colour rather than by a per-row icon.

No new asset is imported for this batch: `textures/block/material_family/<set>/blocksolid.png` and `blocksolid_overlay.png` are already packaged for all 41 sets (previously imported for the material storage family), and the crossing rows reuse them. The row's texture set is resolved at datagen time through `CompleteMaterialAppearance`, the same authority the material storage family uses, so the material-to-set mapping has one source.

Row 1868 (`ANY.Quartz`) carries no material id in the catalog and falls back to the neutral `none` set.
## B10 Bumbliary / Advanced Bumbliary / Bumble Hive three-row art (2026-10-21)

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.
`LICENSE.assets`/`COPYING.assets` dedicate these non-logo assets under CC0-1.0
("Any assets, unless otherwise stated, are dedicated to the public domain
according to the CC0 1.0 Universal Public Domain Dedication."). No
`LICENSE.logos` (CC BY-NC 4.0) file and no GregTech logo or derivative is
involved: all 18 sprites are machine-shell icon layers. Source paths below are
relative to the legacy repository's `src/main/resources`; modern paths are
relative to `neoforge/src/main/resources/assets/gt6modern`. Every file was
copied byte-for-byte from `git archive` of the pinned commit (not from a
Windows working tree). Each `sha256` below is the **raw SHA-256 of the PNG file
bytes**, reproducible with `sha256sum <path>` or `Get-FileHash -Algorithm
SHA256`. It is deliberately not a Git object id: `git hash-object --no-filters`
produces a 40-character SHA-1 over the blob object, which would not reproduce
this table. No `.mcmeta` file belongs to this family, so the CRLF caveat recorded
for the `.mcmeta` rows elsewhere does not apply here.

The destination tree mirrors the legacy directory names exactly. Note the
deliberate asymmetry: both bumbliaries name their side face `sides`, while the
hive names it `side` (singular). The legacy sources declare it that way
(`MultiTileEntityBumbliary.sColoreds` vs `MultiTileEntityBumbleHive.sColoreds`)
and the art directories agree, so the difference is preserved rather than
unified.

| Legacy source (relative to `src/main/resources`) | Modern destination (relative to `assets/gt6modern/textures/block/machine`) | SHA-256 |
| --- | --- | --- |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary/colored/bottom.png` | `tools/bumbliary/colored/bottom.png` | `FA1293FD95FA56381DE9475F7F026DDA0A3C128813D613B52FF71063ED014589` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary/colored/sides.png` | `tools/bumbliary/colored/sides.png` | `6129509F583B69CBECB62038D50D227DF63EC0626B4AD64D5497400CDEBA20EA` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary/colored/top.png` | `tools/bumbliary/colored/top.png` | `87729FDE370533AB957F84F6077891B06A97499615704811A9041816CE52F7CE` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary/overlay/bottom.png` | `tools/bumbliary/overlay/bottom.png` | `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary/overlay/sides.png` | `tools/bumbliary/overlay/sides.png` | `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary/overlay/top.png` | `tools/bumbliary/overlay/top.png` | `93C800D824F1F05CC0626EE162008F30788383747DEC1A7A9B4F5DD7BC8FDFB9` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary_adv/colored/bottom.png` | `tools/bumbliary_adv/colored/bottom.png` | `FA1293FD95FA56381DE9475F7F026DDA0A3C128813D613B52FF71063ED014589` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary_adv/colored/sides.png` | `tools/bumbliary_adv/colored/sides.png` | `6129509F583B69CBECB62038D50D227DF63EC0626B4AD64D5497400CDEBA20EA` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary_adv/colored/top.png` | `tools/bumbliary_adv/colored/top.png` | `87729FDE370533AB957F84F6077891B06A97499615704811A9041816CE52F7CE` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary_adv/overlay/bottom.png` | `tools/bumbliary_adv/overlay/bottom.png` | `BDFD9020620131D453D905659B4D873C39ED97FCD07D4009E20443C539621243` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary_adv/overlay/sides.png` | `tools/bumbliary_adv/overlay/sides.png` | `E29E4974129042A026C767F73EB2698A7E7D06276B5F80FE26F60FC29C0A20C0` |
| `assets/gregtech/textures/blocks/machines/tools/bumbliary_adv/overlay/top.png` | `tools/bumbliary_adv/overlay/top.png` | `6E5C0E8A64C4F66E18651E6CA88B38E7B2EB7476484C7CA418F99E35DBB408B0` |
| `assets/gregtech/textures/blocks/nature/bumblehive/colored/bottom.png` | `nature/bumblehive/colored/bottom.png` | `02EF2AE01225BE0505FBB8CB60B5055BFEBB8DB7EF82BDCF6F3B6B471E868D2B` |
| `assets/gregtech/textures/blocks/nature/bumblehive/colored/side.png` | `nature/bumblehive/colored/side.png` | `3E8220140321815D9CE59CAB3737E27CF932B85900CFF8E43D49071A484691EF` |
| `assets/gregtech/textures/blocks/nature/bumblehive/colored/top.png` | `nature/bumblehive/colored/top.png` | `D492737D60831D3D25CC16475DFE3E23995B6658F7FEC1D03143CCBE32927BD5` |
| `assets/gregtech/textures/blocks/nature/bumblehive/overlay/bottom.png` | `nature/bumblehive/overlay/bottom.png` | `6543A3C66CDFD9ACFCD106870651CA1E5663995AEC6628C0966EEB26AB953F99` |
| `assets/gregtech/textures/blocks/nature/bumblehive/overlay/side.png` | `nature/bumblehive/overlay/side.png` | `D746EEDF07E1EB5BE21204079EA8B904D7303D79D0B8F7C0BC0C5902B42125F3` |
| `assets/gregtech/textures/blocks/nature/bumblehive/overlay/top.png` | `nature/bumblehive/overlay/top.png` | `CCA1B70D9A36F902F41558DF631FA225680418386A5EB8C1D6C84DC0C63A2A0B` |

Two duplicate pairs are the pinned source's own, not an import mistake: the
three `bumbliary/colored/*` blobs are byte-identical to the three
`bumbliary_adv/colored/*` blobs (the advanced tier only replaces its overlay
layer), and `bumbliary/overlay/bottom.png` equals `bumbliary/overlay/sides.png`
(both are the same 141-byte fully transparent layer). Every file is still
imported at its own path because the legacy `CustomIcon` names are distinct.

`MachineBlockAssetsProvider.S9_PLACEABLE_CUBEOVERLAY` maps the three catalog
ids `32741`/`32007`/`32755` onto these directories with `facing=false`: each legacy
`getTexture2` reads `sColoreds[FACES_TBS[aSide]]` and
`sOverlays[FACES_TBS[aSide]]` and never consults a facing state, so the
colored+overlay cube shell is used unrotated. Neither pass carries a tint: the
shared `s7CubeOverlayJson` generator emits no `tintindex`, and legacy's default
`mRGBa` is `CS.UNCOLORED` (`0xFFFFFF`), so the colored layer composites over
white and the art renders exactly as authored. Legacy's optional per-tile paint
(`TileEntityBase07Paintable.paint`/`mRGBa`) is not ported. Decision record: D184.

The same 18 sprites serve **both** the three catalog shell rows above and the
three player-facing functional blocks (`gt6modern:bumbliary`,
`bumbliary_advanced`, `bumble_hive`), because one legacy id currently has two
registrations on `main` (catalog shell family and functional family). The
functional side is wired through `BumbliaryAssetsProvider`
(`bumbliary`, `bumbliary_advanced`) and `BumbleHiveAssetsProvider`
(`bumble_hive`), both emitting the same colored+overlay shell via
`BeeCubeModel.coloredOverlayCube`. No second copy of the art is imported: the
leaf spelling differs per family (`sides` for the two bumbliaries, `side` for
the hive) and is carried as a parameter, not normalised. The three older
project-original `textures/block/bumble_hive/{top,bottom,side}.png` are no longer
referenced by any model; they are left in the tree for a separate housekeeping
decision. The duplicate registration itself is tracked as a separate issue and is
not resolved by this import.

### S9 laserabsorbers electric_laser (2026-10-12)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is the class's own `CustomIcon` calls: MultiTileEntityLaserAbsorberElectric (the laser absorbers 10151-10155 registered by Loader_MultiTileEntities) declares `machines/laserabsorbers/electric_laser/{colored,overlay,overlay_active}/{front,back,side}` and selects them by `aSide==mFacing?0 : aSide==OPOS[mFacing]?1 : 2`, the same S4 front/back/side shape with an active overlay layer that the electric laser uses.
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/colored/front.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/overlay_active/back.png` SHA-256 `0FE48976578FE023B4AD2EC97D7839EBF3BB53825AD67C5E6CE376462C371112`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/overlay_active/front.png` SHA-256 `6F6AD3863270EF62A18AE3B16F486514497EA2563F16833C651AB07EAB1EFFDC`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/overlay_active/side.png` SHA-256 `E25015ABA9AAFD3C0FEDBDEC933CD4836CE829F7C7146432C38F0018ABAFFAEB`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/overlay/back.png` SHA-256 `8782F3171417FE0BD61A410129EE779B9DF26FF796E530BEEA7502AFE01F1E06`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/overlay/front.png` SHA-256 `48B6811EF825B2BE50DCBDA29EF5E2A3F707708A499A2D3796561DDB29770185`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/laserabsorbers/electric_laser/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/laserabsorbers/electric_laser/overlay/side.png` SHA-256 `F6A0DAF38A714831DD0052D1B6A6D0BA6341CED91FA0CDE69BB61BCEEAF9196F`

### S9 lasers laser_electric (2026-10-12)

Same pinned source and license (`3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0 `LICENSE.assets`; no logo content). Authority is the class's own `CustomIcon` calls: MultiTileEntityLaserElectric (the electric CO2 lasers 10101-10105 registered by Loader_MultiTileEntities as the EU->LU chain) declares `machines/lasers/laser_electric/{colored,overlay,overlay_active}/{front,back,side}` and selects them by `aSide==mFacing?0 : aSide==OPOS[mFacing]?1 : 2`, which is exactly the S4 front/back/side shape with the active overlay layer - the same set laser_flux already uses.
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/colored/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/colored/back.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/colored/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/colored/front.png` SHA-256 `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/colored/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/colored/side.png` SHA-256 `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/overlay_active/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/overlay_active/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/overlay_active/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/overlay_active/front.png` SHA-256 `3662FBD21E17077F9E74D7315EB2ECC144F0EBB2E01840ED1BF16FED86E0FFEE`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/overlay_active/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/overlay_active/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/overlay/back.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/overlay/back.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/overlay/front.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/overlay/front.png` SHA-256 `DADFB10EA4E61C577AA277880767AF657F3BBE19144701AC6FCBE6E97332BEEA`
  - `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/lasers/laser_electric/overlay/side.png` -> `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/lasers/laser_electric/overlay/side.png` SHA-256 `9530007BCF67B1BCD7246C12F3CC93D6C4794547B15038BCB45ABB7418AC231F`

## B03 custom gearbox six-face overlays (2026-10-22)

Source repository `GregTech6/gregtech6`, pinned commit `3703e40308c8c030763fd6297dea8b210d2a77b1`; source directory `src/main/resources/assets/gregtech/textures/blocks/iconsets/`. `LICENSE.assets` declares these non-logo mechanical textures CC0 1.0. Existing `gearbox.png` is reused unchanged and byte-matches pinned `GEARBOX.png`. PNGs inspected: mechanical axle/gear artwork, no logo. All six imported resources byte-match the pinned source; both animation metadata files already use LF.

| Pinned source file | Destination under `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/` | Pinned source SHA-256 |
|---|---|---|
| `GEARBOX_AXLE.png` | `gearbox_axle.png` | `fc371914834fefc47d2e8f9d99cbe8a2fddb8b1e6e65cdd061675bcaf19812f9` |
| `GEAR.png` | `gear.png` | `92d0ef64d1d8ba362452a6edc9dda236c6749d2ce18db7b72c81c45c87706db2` |
| `GEAR_CLOCKWISE.png` | `gear_clockwise.png` | `0f21211109241a93f6e8a69c4a0e3c63f1d4f60351f6ca298998b8c7281b9a2d` |
| `GEAR_CLOCKWISE.png.mcmeta` | `gear_clockwise.png.mcmeta` | `0bd43575154509602b758f82f1332e6528cf6d143a62d1a1cc83a80d335beb12` |
| `GEAR_COUNTERCLOCKWISE.png` | `gear_counterclockwise.png` | `95354cb9ba21dba5dabcef52166a8e90e3fc7dc14b61067ee356ab131b569594` |
| `GEAR_COUNTERCLOCKWISE.png.mcmeta` | `gear_counterclockwise.png.mcmeta` | `0bd43575154509602b758f82f1332e6528cf6d143a62d1a1cc83a80d335beb12` |

## B10 miniature portals: zero new assets (#455, 2026-10-20)

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1` was inspected; this batch
imports **no new file**. The nineteen `MultiTileEntityMiniPortal` subclasses copy their frame and
pane from blocks that this repository already ships or that are vanilla:

- the pane is `Blocks.portal` on every row, mapped to the vanilla
  `minecraft:block/nether_portal` animated texture (the 1.7.10 `portal` name does not exist in
  1.21.1);
- frames resolve to vanilla `obsidian`, `glowstone`, `bedrock`, `mossy_cobblestone`,
  `oak_planks`, `stone`, `stone_bricks`, `cracked_stone_bricks`, `quartz_block_side`,
  `grass_block_top` and `end_portal_frame_top`, all reached through the subclasses'
  `ST.block(mod, name, <replacement>)` fallbacks;
- the Atum row (32005) uses `BlocksGT.Limestone` (`BlockStones` L93, the `STONE` face), which is
  the already-imported CC0 stone host
  `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/stone_hosts/gt.stone.limestone/stone.png`
  recorded in the `legacy/stone_hosts` row above (P12-H02, B1 screen closed 2026-09-11).

No texture byte changed, so no new SHA-256 entry is due. See D181.

## S3a material_family content addressing — 41 sets collapse to 745 artifacts (2026-11-19)

The 41 texture-set directories under `textures/{item,block}/material_family` held
**11,644 files with only 745 distinct images**: every shape is drawn once per
material family even where the pixels are identical. S3a keeps one artifact per
distinct image and resolves the (side, family, shape) triple through a map. The
images did not change **in the sense D192 defines equivalence** — alpha-weighted,
so colour hidden under `alpha == 0` is outside the contract. Measured 2026-11-19:
all 11,644 old files are alpha-equal to the artifact their triple now resolves to
(`alpha_equal=11644 mismatch=0`), and 10,190 of them differ from a PXL round-trip
only in the RGB stored under `alpha == 0`. A literal RGBA comparison would have
reported a false change on those 10,190 (87.5% of the corpus). Only the
addressing changed.

**Sources and licence.** Unchanged from the two existing directory records for
`textures/item/material_family/<set>/` and `textures/block/material_family/<set>/`
(P12-H02 directory aggregation, 41 sets, `<SET>` → lowercase, per-file verified at
B1 closure). This section adds no new source: every one of the 11,644 originals was
an unmodified copy of the pinned legacy `assets/gregtech/textures/{items,blocks}/materialicons/<SET>/`
tree at `3703e40308c8c030763fd6297dea8b210d2a77b1`, CC0 1.0, no logo. The per-file
SHA-256 pairs therefore stay where they already are, and are **not** re-listed here;
the machine-readable enumeration of every old path onto its artifact is
`neoforge/src/main/resources/gt6modern/material_family_map.tsv` (11,644 rows).

That file is the **N:1 resolver, not a lock**: 11,644 rows, five columns, **no
header row** — `side`, `set`, `shape`, the resolved artifact name, and a fifth
column holding how many map rows resolve to that same artifact (the multiplicity
of the 11,644 → 745 collapse: an artifact shared by all 41 sets reads 41 there).
Summed **once per distinct artifact** that column gives back 11,644; summed over
every row it gives 410,500, so read it per artifact, never as a per-row weight.
The per-artifact **pixel lock is a different file**,
`docs/evidence/data/PXL-PIXEL-LOCK.tsv`: one row per `targets.tsv` target with
`out`, width, height and a D192 alpha-weighted pixel SHA-256, generated by
`tools/pxl/PxlPixelLock.java` (D194). Neither substitutes for the other: the map
says which artifact serves a triple, the lock says what that artifact's pixels
must be.

**Measured equivalence.** `MapVerify` decoded every old file and the artifact its
triple now resolves to and compared them per pixel on 2026-11-19:
`alpha_equal=11644 mismatch=0 missing_artifact=0 missing_source=0`. The predicate is
alpha-weighted (D192): RGBA must match wherever alpha is non-zero, and only alpha is
compared where it is zero, because a PXL round-trip normalises the RGB under alpha 0
to `00000000`. 10,190 of these files carry a colour under alpha 0, so a literal RGBA
comparison would have reported a false failure on 87.5% of the corpus.

**Reproducible check (D196).** This is no longer a one-off measurement. `tools/pxl/MapVerify.java`
replays it from committed inputs only — the map rows, the shipped artifacts, and the pinned
`legacy-reference/.../materialicons/{items,blocks}/<SET>/` originals they were copied from
(`set.toUpperCase()` names the legacy directory; the `shape` column is the legacy file base
lowercased). `& "$env:JAVA_HOME\bin\java.exe" tools/pxl/MapVerify.java` prints the same
`alpha_equal=11644 mismatch=0 missing_artifact=0 missing_source=0` line and exits non-zero on any
difference, so a future addressing or pixel change cannot silently break the S3a argument.

**Locking.** These destinations are locked by **alpha-weighted pixel hash**, not by
PNG byte hash (D191/D192). A byte lock here would fail on every texel upgrade even
when the image is unchanged.

**Provenance classification.** The artifacts are `derived` records in the D191 sense
— identical pixels, new addressing — not `exact unmodified copy` claims at their new
paths. `textures/**/legacy/**` is untouched by this stage.

**Variant numbering is per shape, not per family.** `<shape>_v<n>` indexes are
assigned by grouping that shape's own 41 family files, so `blocksolid_v1` and
`blocksolid_overlay_v1` are unrelated numbers: a family can be `v1` for one shape and
the unsuffixed artifact for another. Nothing may derive one layer's name from the
other by string concatenation — every layer goes through
`MaterialFamilyTextures`. `MachineBlockAssetsProviderTest.crossingRowsUseTheElevenBoxTintedTableShape`
asserts the surviving invariant instead: each layer names its own shape and both
artifacts are packaged.

**Animated artifacts keep their `.mcmeta`.** Deleting the 41 family directories also
removed **49 `.mcmeta`** sidecars; 13 of the 745 artifacts are animated strips
(`molten_v1/v2/v4`, `ore_v8/v10`, `orebedrock_*`, `oredense_*`, `oredust_*`,
`oresmall_*`). A pure pixel comparison cannot notice a missing `.mcmeta`, so the
sidecar was migrated by the same old-path → map → artifact rule, each artifact's
metadata being unique among its group (no conflict), and every frame index was
checked against the texture height (13/13 within range). `molten_v2` is 16×512 but
its metadata cycles frames 0–19 only; that is the legacy behaviour of the source
file and is preserved verbatim.

## S3b every remaining texture carries a 1:1 PXL source (2026-11-19)

After S3a collapsed `material_family`, the remaining project-owned textures are
covered by one PXL source each, at the **same** path under `neoforge/src/main/pxl/`
(`item/material`, `block/material`, `gui`, `block/machine`, plus the
`block/fluid`, `block/tree`, `block/world`, `block/bedrock_indicator`, `block/glowtus`
and `block/bumble_hive` directories that a directory-level coverage check found were
still unconverted). 4,109 new sources bring the tree to **4,855** PXL targets
(1 ring + 745 material_family + 99 small directories — 68 `item/material`, 25
`block/material`, 6 `gui` — + 3,584 block/machine + 403 block environment
directories + 19 form_shape + 4 `block/*_clay.pxl` sources; those components sum to 4,855).
The 24 `armor/legacy` sources that an earlier window pulled in by mistake sit in
no component at all: that directory is a frozen legacy import and is excluded. There is no
`armor` directory under `neoforge/src/main/pxl/` at all: this paragraph used to
list one as covered, which was wrong. The only armour art in the tree is the
frozen `textures/armor/legacy/**` and `textures/item/legacy/armor/**` import,
which PXL does not own.

**Importing a new PNG is a development aid, and it is not in the build or CI.**
`tools/pxl/pxl_import.py` (standard library only, same footing as the other `tools/` and `qa/`
scripts) turns a PNG into a canonical PXL source and can re-import for a byte comparison against
what is committed; `python tools/pxl/pxl_import.py --check --dirs item block armor gui` passes
for 4,090 sources. The `armor` argument contributes **0** of those: the importer's
`SKIP_SEGMENTS = ("legacy",)` skips any path segment named `legacy`, and all 24
`textures/armor/legacy/**` PNGs sit behind that segment (measured: 24 PNGs under
`textures/armor`, 0 outside `legacy/`). It is not "the 24 armor/legacy sources" — those are
skipped, and there is no `armor` directory under `neoforge/src/main/pxl/` at all. No Gradle task, `check`, `build` or `qa/run-acceptance.sh` invokes it — the
authoritative gate remains `compilePxl` + `verifyPxl` on the committed sources and artifacts.
See D193's amendment.

**No PNG was rewritten and none was deleted.** S3b only adds sources and `targets.tsv`
rows, so the committed artifacts keep their bytes and their existing provenance
records; the sources are held to them by `:neoforge:verifyPxl`, which compares
alpha-weighted pixels (D192). Measured: `git status` reports **0 modified** PNGs in
those directories, and a 15-file sample spread across all four directories compiled
and compared `ALPHA_EQUAL` with no failures.

**`textures/**/legacy/**` remains frozen** — the converter skips that directory, as
it skips `material_family` (owned by S3a) and `form_shape` (owned by S1). Three PNGs
and one palette PNG that PNG-encode as grey or indexed (`block/machine/plantpot`)
are normalised to RGBA on read; the source PNGs themselves stay as they are.

**Out of PXL scope.** PXL v1 has no animation metadata, so `.mcmeta` stays
hand-maintained next to the artifact. A migration that moves or renames an animated
texture must carry its sidecar explicitly; `verifyPxl` proves pixels only.

## B09 dungeon_safe dedicated chest sheet (#483, 2026-12-20)

First-party art created for this repository (no legacy import): the dungeon safe is one fixed
identity rather than a material-parameterised row, so reusing the material chest sheets would
need a tint mask with no colour source. Owner decision 2026-12-19: dedicated art.

| File | Role | SHA-256 |
|---|---|---|
| `neoforge/src/main/pxl/block/machine/chests/dungeon_safe.pxl` | PXL v1 source (64×64, full colour: steel plates, gold trim, rivets and lock plate on the 64×64 chest layout the closed chest geometry reads) | `59346c8e9728d5af1a2659023012f1b30a381972c1869db0a5c0328afc69bee3` |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/dungeon_safe.png` | texel-compiled artifact (`compilePxl`; pixel-identical per `verifyPxl`, row in `docs/evidence/data/PXL-PIXEL-LOCK.tsv`) | `ce0181b7c83bf479d0a8287c40b570bcb7dd64006ddc40fa429cd86d4c493dd3` |

Licence: AGPL-3.0-or-later as part of this repository; no third-party pixels. Used only by
`gt6modern:dungeon_safe` (`DungeonSafeAssetsProvider`, model `gt6modern:block/dungeon_safe`).

## B10 Crusher catalog shells 20021–20024 reuse the imported `machine/crusher` art (D201, 2026-12-22)

No file is added, copied or modified by this stage. The four `MultiTileEntityBasicMachine` rows
20021–20024 (`Loader_MultiTileEntities.java:1300-1303`, `NBT_TEXTURE "crusher"`) previously emitted
the `minecraft:block/iron_block` placeholder because the art was attributed only to the dedicated
T111 `kinetic_crusher` block. The generated block models and blockstates for these four rows now
reference the already-imported set recorded in the table above:

- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/crusher/{colored,overlay,overlay_active,overlay_running}/{back,bottom,front,left,right,top}.png` and both `.png.mcmeta` sidecars (24 PNGs + 2 sidecars), byte-identical to
  `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/machines/basicmachines/crusher/…` at the pinned commit `3703e40308c8c030763fd6297dea8b210d2a77b1` (re-verified by SHA-256 for this stage), CC0 1.0 (`LICENSE.assets`).
- Consumed by `gt6modern:machine/basic_processing/20021`–`20024`: idle model `colored/*` + `overlay/*`,
  active model `colored/*` + `overlay_active/*` (animated front strip via the existing `.mcmeta`),
  particle `colored/front`. `overlay_running` stays packaged but is not referenced by these rows
  (D145 has two presentation states). Originals are PXL-locked in `neoforge/src/main/pxl/block/machine/crusher/`.
- The dedicated `kinetic_crusher` models (`MachineStateModelProvider`) and their provenance are unchanged.

## B10 B09 item icons: dungeon keys (PXL import) and arrow models (D202, 2026-12-25)

Trigger: real-client run of `qa/run-visual-qa.sh` on main `5225fea55` reported `Unable to load model` for eight registered B09 items. `StarterItemModelProvider` now emits their item models.

### Dungeon keys — five legacy icons imported through PXL

Legacy icons from pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`: `assets/gregtech/textures/items/gt.multiitem.randomtools/<id>.png` (CC0 1.0, `LICENSE.assets`; legacy `MultiItemRandomTools.java:589-598` maps 30005 Brass Key, 30004 Bronze Key, 30000 Iron Key, 30008 Lead Key, 30003 Tin Key). Each PNG is imported to `neoforge/src/main/pxl/item/dungeon/dungeon_key_<material>.pxl` with `tools/pxl/pxl_import.py`, registered in `neoforge/src/main/pxl/targets.tsv` (+5), and texel-compiled to `neoforge/src/main/resources/assets/gt6modern/textures/item/dungeon/dungeon_key_<material>.png`; pixel-identical per `:neoforge:verifyPxl` and locked in `docs/evidence/data/PXL-PIXEL-LOCK.tsv` (4,872 → 4,877 artifacts).

| Modern item | Legacy file | Legacy PNG SHA-256 | Committed texel PNG SHA-256 |
|---|---|---|---|
| `dungeon_key_brass` | `gt.multiitem.randomtools/30005.png` | `5d319262349a172d26a3dcc5b11a29cbc1d92939765083406a58e6ea788be1c8` | `d2f370ceca3c66860c88f13af40959b7a336236ef42504a7a25491ae97406c12` |
| `dungeon_key_bronze` | `gt.multiitem.randomtools/30004.png` | `2e216da074b675582e8fcf06ae44d51b0fe6ed5d18896648b48b6b0a5712811c` | `c729dc7f7b47429fc26aacd0870f0fb4c4e233597ae60e5b5439b770a00b4cca` |
| `dungeon_key_iron` | `gt.multiitem.randomtools/30000.png` | `e621ac823925233ad3327127523a4f0472ea8d6fd829799073af9f6fe03f1a95` | `c438ef2957c9c0e04c1143a9889740212b596450713a0db58d4ad200cb400394` |
| `dungeon_key_lead` | `gt.multiitem.randomtools/30008.png` | `f72ca94e472bf9c0964d52fa7a694a07b037259248f99851e30a957d7601e1b6` | `99ac46aaf44dcc779725ce74b830c04044c73edf4d84085eff0d997785f0db06` |
| `dungeon_key_tin` | `gt.multiitem.randomtools/30003.png` | `df3e3a75ca2b6c03c9a6f25d6aa88b1a78a57c3bcd01f59ba05b3c821ef53f40` | `2019e8e08f8a8cd35a5ba49c13c4494019ec4e3c3bf8b5a3e3a5594e166ba655` |

The texel PNG bytes differ from the legacy PNG bytes; the contract is pixel identity (D192), same as the #456 iconset import.

### Arrows — existing imported textures reused, one declared placeholder

- `wooden_arrow`: `layer0` = `gt6modern:item/material_family/arrowgtwood_v1` (from legacy `materialicons/BRICK/arrowGtWood.png`, already PXL-locked), `layer1` = `gt6modern:item/material_family/arrowgtwood_overlay_v1` (legacy `arrowGtWood_OVERLAY.png`). No new file.
- `plastic_arrow`: `layer0` = `arrowgtplastic_v1`, `layer1` = `arrowgtplastic_overlay_v1` (legacy `arrowGtPlastic[_OVERLAY].png`). No new file.
- `potion_arrow`: `layer0` = `minecraft:item/spectral_arrow` — declared vanilla placeholder; legacy had no standalone potion-arrow item icon. Replacement is a follow-up when dedicated potion-overlay art is approved.

## B10 bale iconsets consume the already-imported standalone crop/grass art (D203, 2026-12-25)

No file is added, copied or modified by this stage. `bale_crop` and `bale_grass` previously drew
`minecraft:block/stone`; their generated models now reference the already-imported set under
`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/`:

- `bale_crop` (`BlockBaleCrop.java:32`, `Textures.BlockIcons.BALES_CROP`): `rye_top|side.png`, `oat_top|side.png`, `barley_top|side.png`, `rice_top|side.png`.
- `bale_grass` (`BlockBaleGrass.java:43`, `Textures.BlockIcons.BALES_GRASS`): `grass_top|side.png` (fresh, variant 0), `grass_top|side_dry.png` (1), `grass_top|side_moldy.png` (2), `grass_top|side_rotten.png` (3).

The variant → `(top, side)` order is the legacy `Textures.java:190-208` array order; `BlockBaseBale.java:53,60`
picks the top icon for the two pillar ends and the side icon for the four sides, which the generated
`cube_column` / `cube_column_horizontal` models reproduce. All files were already imported unmodified from
`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1` `assets/gregtech/textures/blocks/iconsets/`
(CC0 1.0 `LICENSE.assets`) and are PXL-locked; the material `arrowgtwood`/`arrowgtplastic` textures are unrelated.

## B10 Nether crystal ore blocks consume the P12-H02 CrystalOres iconsets (D204, 2026-12-26)

No file is added, copied or modified by this stage. The twelve `nether_crystal_<material>` blocks now
use `textures/block/legacy/standalone/iconsets/crystal_ore_<material>.png` in place of `amethyst_block`:

- materials (pinned legacy `Textures.java:620-633` and `BlockCrystalOres.java:42-46` order): arsenopyrite,
  chalcopyrite, cinnabar, cobaltite, galena, kesterite, molybdenite, pyrite, sphalerite, stannite, stibnite,
  tetrahedrite.
- Sources: pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`
  `assets/gregtech/textures/blocks/iconsets/CRYSTAL_ORE_<MATERIAL>.png` (CC0 1.0 `LICENSE.assets`),
  imported byte-identically during P12-H02 (`docs/archive/reports/data/P12-H02-ASSET-SHA256.tsv`
  rows 582–593, `IDENTICAL`; this stage re-checked the twelve committed PNGs byte-for-byte against
  `legacy-reference/`). They are covered by the existing iconset row above and were not modified.

## B10 machine BlockItem display transforms (D209, 2026-12-26)

No texture, PXL source, PXL target or pixel lock is added, copied or modified by this stage. Only
generated item model JSON gains the standard `minecraft:block/block` display set (`gui`, `ground`,
`fixed`, `thirdperson_righthand`, `firstperson_righthand`, `firstperson_lefthand`); every model still
references the same imported textures as before.

## B10 plain metal rails consume the P12-H02 RAIL_STRAIGHT iconsets (D210, 2026-12-26)

No file is added, copied or modified by this stage. The ten plain metal rails `rail_<metal>` now use the
already-imported, PXL-locked `textures/block/legacy/standalone/iconsets/rail_straight_<metal>.png`
instead of `minecraft:block/stone`:

- metals: adamantium, aluminium, bronze, magnalium, stainlesssteel, steel, titanium, tungsten,
  tungstencarbide, tungstensteel.
- Sources: pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`
  `assets/gregtech/textures/blocks/iconsets/RAIL_STRAIGHT_<METAL>.png` (CC0 1.0 `LICENSE.assets`),
  imported byte-identically during P12-H02 (`docs/archive/reports/data/P12-H02-ASSET-SHA256.tsv`
  `rail_straight_*` rows 798–808, `IDENTICAL`; this stage re-checked the ten committed PNGs byte-for-byte against
  `legacy-reference/`). Per-file SHA-256 rows were added to the P12-H02 C1-second table above.
- `rail_road` is not covered: its `deferred` census row names two legacy variants
  (`RAIL_ROAD_STRIPE.png`, `RAIL_ROAD_REFLECTOR.png`) and stays a placeholder until that mapping is settled.

## B10 BlockDiggable decoration carriers consume the already-imported TURF / CLAY_RED iconsets (D212, 2026-12-27)

No file is added, copied or modified by this stage. The decoration blocks `peat` (English "Turf") and
`red_clay` now use the already-imported `textures/block/legacy/standalone/iconsets/turf.png` and
`clay_red.png` instead of `minecraft:block/stone`:

- `peat` = legacy `BlockDiggable` meta 2, `Textures.BlockIcons.DIGGABLES` entry `TURF`
  (`BlockDiggable.java` L53 meta 2 "Turf", L61 `MT.Peat.mTextureSolid` meta 2; `Textures.java`
  L512-L519 `DIGGABLES` order MUD, CLAY_BROWN, TURF, CLAY_RED, CLAY_YELLOW, CLAY_BLUE, CLAY_WHITE).
- `red_clay` = legacy `BlockDiggable` meta 3, `CLAY_RED` (`BlockDiggable.java` L54 "Red Clay",
  L62 `MT.ClayRed.mTextureSolid` meta 3).
- Sources: pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`
  `assets/gregtech/textures/blocks/iconsets/{TURF,CLAY_RED}.png` (CC0 1.0 `LICENSE.assets`),
  already packaged byte-identically (the E04 tool-mold import used the same files; this stage
  re-checked both committed PNGs byte-for-byte against `legacy-reference/`).
- Exact modern paths (they are NOT under `textures/block/world/`):
  `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/turf.png`
  and `.../legacy/standalone/iconsets/clay_red.png`.

| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/<block>.png` (2 files) | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/<LEGACY>.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` |
| turf.png | iconsets/TURF.png | | | SHA-256 2B4ED678459D45EFC6FBA7A18DD14C0FAAC5A3FF931C272F7A77BA451B42F17B | P12-H02/E04 import; B10 D212 consumer |
| clay_red.png | iconsets/CLAY_RED.png | | | SHA-256 D7E398F3050B93678554AA39B66DC0ADEDF42B3C48CE69F7A63953CA4E027435 | P12-H02/E04 import; B10 D212 consumer |
- `prismarine_dark` / `prismarine_light` and the other decor placeholders are not covered: no imported
  iconset exists for them.

## B06 bee machine GUI backgrounds (2027-01-01)

Pinned upstream: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`. The three 256×256 GUI images were inspected as non-logo art (stone/comb panels, slots, tank and progress graphics without the GregTech logo) and copied byte-for-byte under the pinned `LICENSE.assets` default CC0 1.0 terms; only the resource paths were normalized to lowercase. They back the Bumblelyzer screen and the basic/advanced Bumbliary screens (`BumblelyzerScreen`, `BumbliaryScreen`); actual client visual capture remains owed.

| Modern path under `neoforge/src/main/resources/assets/gt6modern/` | Legacy path under `src/main/resources/assets/gregtech/` | Bytes | SHA-256 |
| --- | --- | ---: | --- |
| `textures/gui/machines/bumblelyzer.png` | `textures/gui/machines/Bumblelyzer.png` | 2535 | `77eb6ee6a044e2bb4f1a958a74b57ffc4c03ac263b616ee9cf8f18f1711e653c` |
| `textures/gui/machines/bumbliary.png` | `textures/gui/machines/Bumbliary.png` | 2073 | `16e7d4156a0e2fd74240120b479136f0c6db8c757f68f3900df08e2ac2f3a4c3` |
| `textures/gui/machines/bumbliary_advanced.png` | `textures/gui/machines/BumbliaryAdvanced.png` | 12214 | `298d5d298dc2b5d46cc2865a81342276c2d66c3a12935f811d8d443451fb7f14` |

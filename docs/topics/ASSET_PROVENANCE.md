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
| `neoforge/src/main/resources/assets/gt6modern/textures/block/material/metallic/{blockDust,blockGem,blockIngot,blockPlate,blockPlateGem,blockRaw,blockSolid,crateGtDust,crateGtGem,crateGtIngot,crateGtPlate,crateGtPlateGem,crateGtRaw}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/materialicons/METALLIC/<same name>.png` (13 files) | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Thirteen exact unmodified, non-logo copies (P12-H02 C1-first). SHA-256 per file: blockDust `E501EBE6275515C2D125D7331BC45B595FDAB040F999A44A6B8E42EDA811048A`; blockGem `9F8D749322BD723AF4CB036206EACF5CE9F7B04BFCE9374CA8EA9394AB492203`; blockIngot `9807D789BF9E52CFFF431971278FC068B77EA0B866A5299C1AAABB9472AD2F6D`; blockPlate `19B3C8D1576083BD0CC69083D0CD2C02E4706013940D9C648D11DF86B8ED72D0`; blockPlateGem `19B3C8D1576083BD0CC69083D0CD2C02E4706013940D9C648D11DF86B8ED72D0` (byte-identical to blockPlate in the pinned source); blockRaw `DAE8D13D987310EC8F136ABE86BAB74CD02DA2BD0B6E5B92A0EC3B70DCFBFA68`; blockSolid `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`; crateGtDust `48348804354D5EEAB7046EF60B63D1A7481785A09792F37E92E09015BFF414C2`; crateGtGem `83A68CD7FCF41CFC075ACD0663139AA679E5FF600ADDA47A652545AA9445C6DD`; crateGtIngot `DDAFADC45149B5D0BDE567DAFD2FC73A15AC6E515C00D0FEE68BEF271DF9EBA1`; crateGtPlate `6108F31CE3B12A528E8C284488EAB4CFF6DBD3F8BAEC0CCA84F69B10930A591B`; crateGtPlateGem `6108F31CE3B12A528E8C284488EAB4CFF6DBD3F8BAEC0CCA84F69B10930A591B` (byte-identical to crateGtPlate in the pinned source); crateGtRaw `DDD657D29B411EEE6DD4FE915414B2151E87614734D62EC34971B6103F633EC2`. `FormBlockShapeCatalog` maps 19 catalog form blocks to these shapes. | P12-H02 C1-first |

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

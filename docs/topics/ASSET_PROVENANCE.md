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
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/machines/tools/mortar/colored/*.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/machines/tools/mortar/colored/{bottom,insides,sides,top,middleside}.png` and `assets/gregapi/textures/blocks/overlays/characters/nei.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Ten deterministic non-logo derivatives: four body textures multiply the source masks by Ceramic, five pestle textures multiply `middleside` by the fixed Steel/Netherite/Sapphire/Diamond/Amethyst style colors, and the recipe-corner texture multiplies `nei.png` by `CA_YELLOW_255`; transparent legacy overlays are not imported. | P12-E04 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/material_family/*/{blocksolid,blocksolid_overlay,molten,molten_overlay}.png` and `molten.png.mcmeta`; Mold-used `legacy/stone_hosts/*/smooth.png` and `legacy/standalone/iconsets/{asphalt,cfoam_hardened,clay_blue,clay_brown,clay_red,clay_white,clay_yellow,concrete,mud,turf}.png` | `GregTech6/gregtech6`, matching files under `assets/gregtech/textures/blocks/materialicons/`, `blocks/stones/`, and `blocks/iconsets/` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | 230 exact non-logo files, extracted unchanged from the frozen H02 R4 source archive; E04 includes only the 41 material families' solid/molten forms, all 17 source stone-host smooth surfaces (including Prismarine Light/Dark), and the copied iconset top surfaces reachable by `ToolMoldMesh`, not the full H02 asset tree | E04 Mold surface closure |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/material/metallic/{blockDust,blockGem,blockIngot,blockPlate,blockPlateGem,blockRaw,blockSolid,crateGtDust,crateGtGem,crateGtIngot,crateGtPlate,crateGtPlateGem,crateGtRaw}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/materialicons/METALLIC/<same name>.png` (13 files) | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Thirteen exact unmodified, non-logo copies (P12-H02 C1-first). SHA-256 per file: blockDust `E501EBE6275515C2D125D7331BC45B595FDAB040F999A44A6B8E42EDA811048A`; blockGem `9F8D749322BD723AF4CB036206EACF5CE9F7B04BFCE9374CA8EA9394AB492203`; blockIngot `9807D789BF9E52CFFF431971278FC068B77EA0B866A5299C1AAABB9472AD2F6D`; blockPlate `19B3C8D1576083BD0CC69083D0CD2C02E4706013940D9C648D11DF86B8ED72D0`; blockPlateGem `19B3C8D1576083BD0CC69083D0CD2C02E4706013940D9C648D11DF86B8ED72D0` (byte-identical to blockPlate in the pinned source); blockRaw `DAE8D13D987310EC8F136ABE86BAB74CD02DA2BD0B6E5B92A0EC3B70DCFBFA68`; blockSolid `99FA529D58845F2D92C980C558058ED646A3753603E30F23914F7A9BED8F580B`; crateGtDust `48348804354D5EEAB7046EF60B63D1A7481785A09792F37E92E09015BFF414C2`; crateGtGem `83A68CD7FCF41CFC075ACD0663139AA679E5FF600ADDA47A652545AA9445C6DD`; crateGtIngot `DDAFADC45149B5D0BDE567DAFD2FC73A15AC6E515C00D0FEE68BEF271DF9EBA1`; crateGtPlate `6108F31CE3B12A528E8C284488EAB4CFF6DBD3F8BAEC0CCA84F69B10930A591B`; crateGtPlateGem `6108F31CE3B12A528E8C284488EAB4CFF6DBD3F8BAEC0CCA84F69B10930A591B` (byte-identical to crateGtPlate in the pinned source); crateGtRaw `DDD657D29B411EEE6DD4FE915414B2151E87614734D62EC34971B6103F633EC2`. `FormBlockShapeCatalog` maps 19 catalog form blocks to these shapes. | P12-H02 C1-first |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipeline_fluid/{colored,overlay}/{front,back,side}.png` | `GregTech6/gregtech6`, `src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/fluid/{colored,overlay}/{front,back,side}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Six exact unmodified copies; all six visually inspected as non-logo, source/destination SHA-256 equal. Endpoint10061 uses source236–250 colored material plus uncolored overlay and six directional states. | P12-E07 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/{asphalt,cfoam_hardened,concrete,concrete_reinforced,glass_clear}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/{ASPHALT,CFOAM_HARDENED,CONCRETE,CONCRETE_REINFORCED,GLASS_CLEAR}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets` / `COPYING.assets`) | Five exact unmodified, non-logo copies; only destination case/path names are normalized. Source/destination SHA-256 pairs match. | P12-F04 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/stone_hosts/gt.stone.basalt/bricks.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/stones/gt.stone.basalt/BRICKS.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets` / `COPYING.assets`) | Exact unmodified, non-logo copy; destination case is normalized. Source and destination SHA-256 are `C41E08BBE277145A514A32F0371947FCB3760E1BB1C411C69E90C446E54423DF`. | P12-F04 |
| `neoforge/src/generated/resources/assets/gt6modern/textures/block/legacy/grass/{top,side}_{medium,light,dark,normal,yellow,brown}.png` | `GregTech6/gregtech6`, `assets/gregtech/textures/blocks/iconsets/GRASSBLOCK_{TOP,SIDE}_{MEDIUM,LIGHT,DARK,NORMAL,YELLOW,BROWN}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets` / `COPYING.assets`) | Twelve exact unmodified, non-logo copies emitted by the dedicated grass asset provider; only destination case/path names are normalized. | P12-F04 |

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
`docs/reports/data/P12-H02-ASSET-SHA256.tsv`, manifest aggregate SHA-256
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

This is a directory-level aggregation. AGENTS.md does **not** explicitly
authorize directory-level aggregation; this PR's reviewer permitted it for this
import on the condition that every file in a directory share one
source/revision/license. As of the 2026-09-11 B1 closure this aggregation is
backed by a complete per-file manifest
(`docs/reports/data/P12-H02-ASSET-SHA256.tsv`): every one of the 13,853 added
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

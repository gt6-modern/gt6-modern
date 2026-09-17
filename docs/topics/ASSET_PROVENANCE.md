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
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/pipeline_fluid/{colored,overlay}/{front,back,side}.png` | `GregTech6/gregtech6`, `src/main/resources/assets/gregtech/textures/blocks/machines/pipelines/fluid/{colored,overlay}/{front,back,side}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Six exact unmodified copies; all six visually inspected as non-logo, source/destination SHA-256 equal. Endpoint10061 uses source236–250 colored material plus uncolored overlay and six directional states. | P12-E07 |
| `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/fluid_pump/{colored,overlay}/{front,back,side}.png` | `GregTech6/gregtech6`, `src/main/resources/assets/gregtech/textures/blocks/machines/pump/rotation/{colored,overlay}/{front,back,side}.png` | `3703e40308c8c030763fd6297dea8b210d2a77b1` | CC0 1.0 (`LICENSE.assets`) | Six exact unmodified copies; visually inspected as non-logo machine surfaces. Source/destination SHA-256 equal: colored front/side `DB9560D38648FEE70A0C8618E793D5C262CB269A408AF0FDBA99518343E4372E`, colored back `B94934858D010E0381FD5056DBC0EC00E964CAD00C152944B2E6E0918991F977`, overlay front `4C84B16D32C12AB52A3173817D219D57499D6A381E7B0B391A776203A104C0DD`, overlay back `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`, overlay side `6B797A3EDB7C0503D7145CCA61F5DEDBD338CAE4F4C0C2A67A6627F29A70F0E8`. The animated `overlay_active` source layer is intentionally not imported in P12-H03 S1; the source `front.png.mcmeta` is not copied. | P12-H03 S1 |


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

### P12-G08 S3 bumble-hive block textures (2026-09-15)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`,
`legacy-reference/src/main/resources/assets/gregtech/textures/blocks/nature/bumblehive/{colored,overlay}/{bottom,top,side}.png`.
License: source default CC0 1.0 (non-logo block surfaces).

- `neoforge/src/main/resources/assets/gt6modern/textures/block/bumble_hive/{bottom,top,side}.png`
  are derived per face by compositing the source `overlay` PNG over the source
  `colored` (white-tint paintable template) PNG with standard src-over alpha
  blending, 16x16 unchanged resolution. This bakes the legacy default white
  `mRGBa` tint; per-dye recoloring of hives is not implemented in S3.
- Blockstate/block/item models are project-authored JSON.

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
  - `overlay_active/back.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
  - `overlay_active/bottom.png` SHA-256 `B7B0E3F66530C15165BA8D44C2B05EF14986624987636A5C2CAEA818C670183A`
  - `overlay_active/front.png` SHA-256 `FB7896FCAF05092C8CE62895B940D779AF1D73B5BF9D6D912F0173E9C8B40E36`
  - `overlay_active/front.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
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
  - `overlay_active/front.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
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
  - `overlay_active/back.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
  - `overlay_active/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/front.png` SHA-256 `4A47271828ABD1910A30FE4863FDD0C2180A8099AA484672BBD0688934A4EC6C`
  - `overlay_active/front.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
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
  - `overlay_active/back.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
  - `overlay_active/bottom.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/front.png` SHA-256 `15538730EF19A6C9C7C3ACC92E7E1E7B2F94B1A79E89322717685C229D4DD55C`
  - `overlay_active/front.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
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
  - `overlay_active/back.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
  - `overlay_active/bottom.png` SHA-256 `4DA8C35319CD5B640D5D2363DF857EDCEF1C58A26545A6F1A689F5D0B8D196CB`
  - `overlay_active/front.png` SHA-256 `9156860D247361323CAEEBE549543D29AB93548A027AB217B42AC07EC7537C64`
  - `overlay_active/front.png.mcmeta` SHA-256 `95F5FF49DE6550CE4619E971492BA11A1304DC5A03E44E4DCD9239D001653EB8`
  - `overlay_active/left.png` SHA-256 `4429701E5C9841C54AAFD14AD87EE1879535A5EC5DBB39670CAAE42C611DA546`
  - `overlay_active/right.png` SHA-256 `C7A4765D842B42D645EBCE6EB0848C4D792D44F87117B02399520F299027CFC3`
  - `overlay_active/top.png` SHA-256 `A8EBFFE7A5F7E4FE6B9CB606D0142372441BAC9CBA5B32B7BE456A6BEF4E241A`

### P12-H03 S11: GUI background textures (2026-09-18)

Pinned source: GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/resources/assets/gregtech/textures/gui/` (105 PNG: 87 `machines/`, 17 `chests/`, 1 `void.png`). License: source default CC0 1.0 (`LICENSE.assets`). Destination: `neoforge/src/main/resources/assets/gt6modern/textures/gui/` (`machines/`, `chests/`, `void.png`). All 105 files are exact unmodified copies; destination SHA-256 equals source SHA-256 for every file (programmatically verified). Filenames are lowercased camel-to-snake conversions of the source names (e.g. `Crusher.png` -> `crusher.png`, `Crafting2By2.png` -> `crafting_2_by_2.png`); chest files keep their numeric names. Visual inspection: all 105 backgrounds reviewed on contact sheets - plain gray slot/arrow GUI surfaces only, no GregTech logo or logo derivative. Layout contract (for future Screen wiring): 256x256 canvas, 176x166 GUI at (0,0), 20x18 rightward progress bar at (176,0) drawn at (78,24) per `gregapi/gui/ContainerClientBasicMachine.java`; 1-in/1-out slots at (53,25)/(107,25) per `gregapi/gui/ContainerCommonBasicMachine.java`.

Files sharing an identical SHA-256 are grouped on one line. `machines/Melter.png` and `machines/Smelter.png` are byte-identical in the pinned source.

- SHA-256 `02290A67E9D380E02EE3EEAD184863FB37DA88286553A14216A371B846BA4A61`: `machines/Trash.png` -> `textures/gui/machines/trash.png`
- SHA-256 `058EF07776893F93AD837F50B774574672B6486605795B1311AA5A39A85C5FCB`: `machines/Electrolyzer.png` -> `textures/gui/machines/electrolyzer.png`
- SHA-256 `078858C1D95145E27AB20CEE9D54191FD7327A3339553381BA0AE968EF0C0C4D`: `machines/Fusion.png` -> `textures/gui/machines/fusion.png`
- SHA-256 `0883E107BD1F9CAA7DDEEBA41D7BC5358E3110019D441351279E11383DC7C0D6`: `machines/AnvilBendingSmall.png` -> `textures/gui/machines/anvil_bending_small.png`
- SHA-256 `09DD3D80316DE3C8A5C85032F6C3DFEFE248DE1D1F8EA40BA20E2C9C66D8B4AC`: `machines/Autoclave.png` -> `textures/gui/machines/autoclave.png`
- SHA-256 `0B123CCFA61225D0C344B245796A284C0EA4AC0C977C19807FC5B13FADD3647D`: `machines/RollFormer.png` -> `textures/gui/machines/roll_former.png`
- SHA-256 `0EC3F6A645325229656394150943EC6FA58354A4D882DEA6A7B80AD50D8116B5`: `machines/Press.png` -> `textures/gui/machines/press.png`
- SHA-256 `104FD98EA2D76F259EAB38998E39D46C2DCE0AE4C685314AA49F3AB30961617C`: `machines/Centrifuge.png` -> `textures/gui/machines/centrifuge.png`
- SHA-256 `11C1DC1C54148494BEC065DA69FF82EF129C024E80CEC5C88BC164CFFD697810`: `machines/Crusher.png` -> `textures/gui/machines/crusher.png`
- SHA-256 `132808AD1B0583B2575141E2C862585FE7D501F6B7A88D93DD4A5AD4F09E0A2A`: `chests/54.png` -> `textures/gui/chests/54.png`
- SHA-256 `1412861BC17AA9E19402B7537F820FEF23B7AE4EDE4F5957BAEEF28018DDB28A`: `machines/Distillery.png` -> `textures/gui/machines/distillery.png`
- SHA-256 `14AFB12F36E5D51A87CEC71D9F394DF97ED3CC681026512E5452E9438565118C`: `machines/Shredder.png` -> `textures/gui/machines/shredder.png`
- SHA-256 `15C500B35C5B76DB089AC158DA0F0C9EFFAA989DEF02905C79569EE45E39FC42`: `machines/ClusterMill.png` -> `textures/gui/machines/cluster_mill.png`
- SHA-256 `165F2CB65E4F1D892D6F403327AC9AE33D61084FB73FAACAF99385AA5A98BD53`: `machines/CryoDistillationTower.png` -> `textures/gui/machines/cryo_distillation_tower.png`
- SHA-256 `16E7D4156A0E2FD74240120B479136F0C6DB8C757F68F3900DF08E2AC2F3A4C3`: `machines/Bumbliary.png` -> `textures/gui/machines/bumbliary.png`
- SHA-256 `18058585A20EB893DE4AE291987EDF289E0756037A1B61C30FBC698817708D6E`: `machines/HDDSwitch.png` -> `textures/gui/machines/hddswitch.png`
- SHA-256 `1B3FB6A8A3500FCCA8880852C766D7946988E7FAD0C63FA4FD56C87B29C33A28`: `machines/Canner.png` -> `textures/gui/machines/canner.png`
- SHA-256 `1D8F9BE630D1A05DCC0841778A365EDF7062B8E2C314AB469A8B8A1EB7C2106D`: `chests/7.png` -> `textures/gui/chests/7.png`
- SHA-256 `1D99AB54896C5712893C06E4C5F9A377D64AED9189F4C5210A7D487E0C583F5A`: `machines/Injector.png` -> `textures/gui/machines/injector.png`
- SHA-256 `1EF427719FF18A7698CA5E02B423E56015D65E40C12724CB86952B6D5C3D7795`: `machines/ImplosionCompressor.png` -> `textures/gui/machines/implosion_compressor.png`
- SHA-256 `22085FC66CB281E008A749C55055C76AB5AB325138A648CF7C90C78605221FEE`: `machines/Generifier.png` -> `textures/gui/machines/generifier.png`
- SHA-256 `25E8C27BABD0F72E5D835C809DCF18704648549AF05CDF377A7AD2F08C1B8457`: `machines/SteamCracking.png` -> `textures/gui/machines/steam_cracking.png`
- SHA-256 `298D5D298DC2B5D46CC2865A81342276C2D66C3A12935F811D8D443451FB7F14`: `machines/BumbliaryAdvanced.png` -> `textures/gui/machines/bumbliary_advanced.png`
- SHA-256 `2CA37B14CCD3C357CEAD81D3F7692C0F4CC214966AEB0CF385237CFD972010CD`: `chests/14.png` -> `textures/gui/chests/14.png`
- SHA-256 `2CA7178B4D1FEDE2AAC66A8B9A0BEA739A62FE64BBC9D75AD77B9D1CA99F5CF1`: `machines/ScannerMolecular.png` -> `textures/gui/machines/scanner_molecular.png`
- SHA-256 `3169462F2621497C856A555BFC3716A166965FC43C8B96CFB85890BD4B5B06A3`: `machines/Extruder.png` -> `textures/gui/machines/extruder.png`
- SHA-256 `32FE046646211A24C9C55D254A627E75AC74214FA749DD688F414CC8E54ACA08`: `chests/1.png` -> `textures/gui/chests/1.png`
- SHA-256 `3C91FB1C405F64651F2502F44AB2FC0E588C018E0616A5D8D094ACF11596C593`: `machines/DistillationTower.png` -> `textures/gui/machines/distillation_tower.png`
- SHA-256 `3D2760A4D86911A953A5CE60E3B164B6F1939BEBD3D301BA2E575E2E80E986B7`: `chests/2.png` -> `textures/gui/chests/2.png`
- SHA-256 `4729C08D3AB707AC7CE6368F2D8B0AD176F80A682F74BE6B811A05DD6C7C77F6`: `machines/USBSwitch.png` -> `textures/gui/machines/usbswitch.png`
- SHA-256 `473F94762C46207891AC202E06F2212162F100297E6EA9CFAD81A7F6F76D24A3`: `machines/Cooker.png` -> `textures/gui/machines/cooker.png`
- SHA-256 `4B001AA3DFB95AA17C609B148624E5EA4B43FAFCD6C68FD53454B95B0CCFF938`: `machines/Lightning.png` -> `textures/gui/machines/lightning.png`
- SHA-256 `50AF4A5789EC4118FDCDFD63160FB3A78DCE74973E80BADFB21BF9BC0EE98BC4`: `machines/Default.png` -> `textures/gui/machines/default.png`
- SHA-256 `58068703F6C62888E155D07A125861A59E291C07491061BE6A2A968ECA42D65F`: `machines/Melter.png` -> `textures/gui/machines/melter.png`; `machines/Smelter.png` -> `textures/gui/machines/smelter.png`
- SHA-256 `5A961B84CBFF37785C8F719EFB0E3768C075E86CD2C1B648A8838CE600FCBED7`: `machines/Massfab.png` -> `textures/gui/machines/massfab.png`
- SHA-256 `5CE15567EEECE0D4C69BA531D96CBD2C2EAAEC2DE0250B404F0E054A2756046E`: `machines/Nanofab.png` -> `textures/gui/machines/nanofab.png`
- SHA-256 `61BB46C97E62B7565D9CC078C6A813A433348C27CFC48BD1C8F8A473D7107839`: `machines/Replicator.png` -> `textures/gui/machines/replicator.png`
- SHA-256 `61D8D548E614F700C4B3C6FEB6893C91D7333D9D30A200B31788B9D36CC348A3`: `machines/RollBender.png` -> `textures/gui/machines/roll_bender.png`
- SHA-256 `63DFC7556C4AD9EEC493FB96F81F20FE47342884E2A2A22F26539E0E389C81B5`: `void.png` -> `textures/gui/void.png`
- SHA-256 `669A775B3FE1887CD45FE5D9451721523314E6FC2D5C5DD7A5DAC583E95F2671`: `machines/OreByproducts.png` -> `textures/gui/machines/ore_byproducts.png`
- SHA-256 `718968EFCE7E06BBE0DBE0A5A9FFCE6DB136D252D3F0BE0D7A6ED8B647CCA2A4`: `machines/Crafting.png` -> `textures/gui/machines/crafting.png`
- SHA-256 `71ABB855F0CE8454131319377AFD3C944CCF41F44E8651F506CD77B9F54C5203`: `machines/FilterPrefix.png` -> `textures/gui/machines/filter_prefix.png`
- SHA-256 `72AF3C0E2EC9E65286AFB3F3A67D0B65DF6FA9C9E06DE2462348380E2CF3410E`: `machines/Crafting2By2.png` -> `textures/gui/machines/crafting_2_by_2.png`
- SHA-256 `742981361D6ECEAD6306DFCF457A3F139961B3DA2EF538CD2D06384C38BAB44A`: `machines/Sifter.png` -> `textures/gui/machines/sifter.png`
- SHA-256 `765C871687348E5020DCE9C658363D72FBFA363EA0C8091D21F72AB17D85FDFD`: `machines/PressureWasher.png` -> `textures/gui/machines/pressure_washer.png`
- SHA-256 `77BE7A8803686930F5DF77CA9430582B5F02D2350090F0E8F430CC28DF821E8D`: `machines/Printer.png` -> `textures/gui/machines/printer.png`
- SHA-256 `77EB6EE6A044E2BB4F1A958A74B57FFC4C03AC263B616EE9CF8F18F1711E653C`: `machines/Bumblelyzer.png` -> `textures/gui/machines/bumblelyzer.png`
- SHA-256 `7BD48014AAD7D2CB6E732E7C7DF107E43CA1C78649C5747E1DEFE591ECB9DDEC`: `chests/6.png` -> `textures/gui/chests/6.png`
- SHA-256 `7DAE692547F327D8C18D5BD942A0D89830037D19CB4C7A3ACD54CBD73502ADF8`: `chests/18.png` -> `textures/gui/chests/18.png`
- SHA-256 `8AD92CDD15051B10062A790A7A3C5DEC5D560F5334E308743D67318D4AA9EEAF`: `machines/Oven.png` -> `textures/gui/machines/oven.png`
- SHA-256 `8B8346CFD53468089E9E027B503A58CDFDE8582206DE23F007B0876A7047062D`: `chests/8.png` -> `textures/gui/chests/8.png`
- SHA-256 `8BB2F8A89129BA44112D02ED2168C47DF9F098D9098303E0505ACC688090AC5E`: `machines/Dryer.png` -> `textures/gui/machines/dryer.png`
- SHA-256 `8E0B18EC7B4647BDC989BF6D37D4E7AFE316FEDAD179726D7316A986106CD69B`: `machines/Plantalyzer.png` -> `textures/gui/machines/plantalyzer.png`
- SHA-256 `8EC9D8EEDDE9E5BB4EA0EDC3F2404B8153616BF6FD107BDF8FB47394008747C6`: `machines/Hammer.png` -> `textures/gui/machines/hammer.png`
- SHA-256 `90A3D1B5F52A53D9864C96CB2C801A0283FADE8F7F35676D32F2ACEA5286DC20`: `chests/16.png` -> `textures/gui/chests/16.png`
- SHA-256 `936663C89D06E6A6937EE06A0AE7D395B78342292C42949B12D532BD95E2FEA6`: `machines/Roaster.png` -> `textures/gui/machines/roaster.png`
- SHA-256 `956B6AD91C911704BDBCF0BE763C57227509CFA642626689D125517B6B5983D1`: `machines/Anvil.png` -> `textures/gui/machines/anvil.png`
- SHA-256 `9623FD7E26DEDB53DC6D57CC65278A01CE640053C91CEA5A7BE3BD7AA905B90F`: `chests/9.png` -> `textures/gui/chests/9.png`
- SHA-256 `9909C16A97F71DF4E446AE7F12F012669BC522B4B07EF984E05188261BB9CB5C`: `machines/Unboxinator.png` -> `textures/gui/machines/unboxinator.png`
- SHA-256 `9959C715B564D26136DA5C26FEACDE3A444CDF644A6F6C1EB8AA4669459EE3C4`: `machines/Fermenter.png` -> `textures/gui/machines/fermenter.png`
- SHA-256 `9B0C0109B4DDEB57B51C0F8CD2D8B980C3C365F967A1747C65B242CF967BDDEC`: `machines/NEI.png` -> `textures/gui/machines/nei.png`
- SHA-256 `9BC2C1C6BBB22BD97274665D004E565D8869AAF83A4E3CBB116C1C520F254552`: `machines/Slicer.png` -> `textures/gui/machines/slicer.png`
- SHA-256 `9BD3BB6903A2C8B3B86A53EB76FFDBB143AC402DC8C3647E11A58A9A0A1728D9`: `machines/Filter.png` -> `textures/gui/machines/filter.png`
- SHA-256 `9C66783DE4DC3C39A0080FF21699D3E67FE8DED46B7411505EF474D29FEE925E`: `chests/4.png` -> `textures/gui/chests/4.png`
- SHA-256 `9E5EA594757524EA1846F758D7CB24C62769B1E2E388E429CAE1F870D3E9D0EC`: `chests/12.png` -> `textures/gui/chests/12.png`
- SHA-256 `A0108DEB57CB5DA42B9FA1F3E9104CD41744DFCEBDE8EA928001F1F7AD249581`: `machines/Wiremill.png` -> `textures/gui/machines/wiremill.png`
- SHA-256 `A582C690865EB98115A639432731999D5CF13D2163AE8F532B2DE10789F77572`: `machines/CokeOven.png` -> `textures/gui/machines/coke_oven.png`
- SHA-256 `AA45D05598D2CE275381CD3DEC4AE003B74C7C724F6CE224A599C07782D77E00`: `chests/27.png` -> `textures/gui/chests/27.png`
- SHA-256 `AD20420508ECAE5E36D28AE384C0251B4DFFEAB570CBB710DE83F40E65F8552C`: `machines/Lathe.png` -> `textures/gui/machines/lathe.png`
- SHA-256 `AF774EA0631D00B61242EA8D18DEABA148C9FC581FD90201C615091381729A5A`: `machines/AdvancedCraftingTable.png` -> `textures/gui/machines/advanced_crafting_table.png`
- SHA-256 `B0CC231C910C57052B9058C8C0DF2AB1B91DCE9C98740664DA9AE7E97DF833E1`: `machines/CatalyticCracking.png` -> `textures/gui/machines/catalytic_cracking.png`
- SHA-256 `BFAFC88F43C769CA96F84BB7883148BC45B436A82AB5354C3EA490875F757599`: `machines/RollingMill.png` -> `textures/gui/machines/rolling_mill.png`
- SHA-256 `C062F2005CF55B778C04C92DB216D014BE19E6CC3BB7898437599A6177C820DC`: `machines/Welder.png` -> `textures/gui/machines/welder.png`
- SHA-256 `C6B622AEF7A5EB17FB0A85C0E87CE71A2D704D733628FBD0F1284EB0FCC1193F`: `machines/Alloying.png` -> `textures/gui/machines/alloying.png`
- SHA-256 `C70DEFFCA6C6E812B815D614D8D3B0483FF6ECD5707BFBF53B7BBD66CBBF172F`: `machines/BurnMixer.png` -> `textures/gui/machines/burn_mixer.png`
- SHA-256 `C8CB4721F994287C47BEDF674CEF2E4C0205DAF70EBD7031F6291242E72DEFC2`: `machines/Sluice.png` -> `textures/gui/machines/sluice.png`
- SHA-256 `C965EB6CAF4CAAF1097FECAD726C6D74EDF8FEAA962E6EF5146949303B5A193F`: `machines/BedrockOreList.png` -> `textures/gui/machines/bedrock_ore_list.png`
- SHA-256 `CB5C612A308385724EA8724419E9EEAE4105744C7B06FAE6B1DEB53FFE86A80A`: `machines/Compressor.png` -> `textures/gui/machines/compressor.png`
- SHA-256 `CD57524D0FCB72EFD3519E4A0E9A62FE8E67B7422AFF61194985DA9A500F198A`: `machines/AdvancedCraftingTableCharging.png` -> `textures/gui/machines/advanced_crafting_table_charging.png`
- SHA-256 `CD640CF28262BF110B749C27F3B000C0EBBF2387C16EA58703075E6098FC42B8`: `machines/MagneticSeparator.png` -> `textures/gui/machines/magnetic_separator.png`
- SHA-256 `D1AD0F55D82B48F959361E65F8AD246C7490B011D24800E72DE3F9C4EB3F9C86`: `machines/Loom.png` -> `textures/gui/machines/loom.png`
- SHA-256 `D5240E0F1205E7D304ED55020380C97B7B458E72FE590C8610AD92CA993B0C15`: `machines/Polarizer.png` -> `textures/gui/machines/polarizer.png`
- SHA-256 `D653D73C631FA3E7113DC6D258A22E276B5330B859896EA1AD61054DDD7D0800`: `machines/ScannerVisuals.png` -> `textures/gui/machines/scanner_visuals.png`
- SHA-256 `D8932A792BA0BE5699675E42F621704A79BE8E34F6EDB6C6D39B28C5597BE279`: `chests/3.png` -> `textures/gui/chests/3.png`
- SHA-256 `D89BF819C7C07B4A04BDB74E23EEC29D63533FD50928BC371EC52DE0283DDD09`: `chests/5.png` -> `textures/gui/chests/5.png`
- SHA-256 `D8A94252645E05E64E136FD738C8D808D7EA93C375345A193CEC45E47E29120D`: `machines/Sharpener.png` -> `textures/gui/machines/sharpener.png`
- SHA-256 `DCEAD2AE9C885DA2D934EC501DD0A0CFF300255A7B9007492EEFD14DFB9399CB`: `machines/Boxinator.png` -> `textures/gui/machines/boxinator.png`
- SHA-256 `DFA9FA67D83A144108D33B0B956B15706D3704CF47CA81DC0AED13EEE1C595DC`: `machines/FamilyTree.png` -> `textures/gui/machines/family_tree.png`
- SHA-256 `E2FBEDB150D76DE023CC343C38A161B2CB8943E34901E9F70DEA60FE814273D1`: `machines/LaserEngraver.png` -> `textures/gui/machines/laser_engraver.png`
- SHA-256 `E464B44900206FCC99F0EF38FDA4EC65DE09904E2610BE581A03C2F6C884376F`: `machines/Laminator.png` -> `textures/gui/machines/laminator.png`
- SHA-256 `E98F0B39414A50ECAB0A96BFD7F37FF0E5620E0129F0646427C07A1CA7E812F6`: `chests/15.png` -> `textures/gui/chests/15.png`
- SHA-256 `ED68CD50281DDB6D7A3044A6A25D3952B51E1EFE2ED5000CAFD5214B379298BC`: `machines/Mortar.png` -> `textures/gui/machines/mortar.png`
- SHA-256 `EF148EC2EAEE334FF6FADE4D33C3118E6A6A38D1011AA29C3E920DDA4DC09641`: `machines/Squeezer.png` -> `textures/gui/machines/squeezer.png`
- SHA-256 `F003E8E9907A6B375F0516CED1D84901C96BBD6482959F84A88E156CB8A48FFB`: `chests/36.png` -> `textures/gui/chests/36.png`
- SHA-256 `F05C85A63449DD9BD57C978FB8F074DD7C2EA7962417AC2C13B9A3B065CEDE16`: `machines/Coagulator.png` -> `textures/gui/machines/coagulator.png`
- SHA-256 `F340ECEF34439A62219F370D66EF2CB5B798DE9AEE0BC2E22C47780FAA8C450A`: `machines/Juicer.png` -> `textures/gui/machines/juicer.png`
- SHA-256 `F51164D395B425EF0C6E066487549B5C6BD79EAB158499C9D5B62A7AF480BB63`: `machines/Freezer.png` -> `textures/gui/machines/freezer.png`
- SHA-256 `F61A5531D2074F6BB9AA2F294A04EF2C62940EDDEEB1B44A629B5B747BEFA0A5`: `machines/AnvilBendingBig.png` -> `textures/gui/machines/anvil_bending_big.png`
- SHA-256 `F6B3116EB1925CFA9DABB319315A797A59C80234745110D5D072FD800261B490`: `machines/CryoMixer.png` -> `textures/gui/machines/cryo_mixer.png`
- SHA-256 `F72DEAC1C6F9BF1106BB656158EAEFB7FCD76B24932A204396AABBBFEDE929C5`: `machines/Mixer.png` -> `textures/gui/machines/mixer.png`
- SHA-256 `F81DABADA3DE9046AD85C2C997051203652319BC28704CDC11FF5436DE1739A6`: `machines/Bath.png` -> `textures/gui/machines/bath.png`
- SHA-256 `F90EBADE96FB60D7F4D6E60168B0981994D5780747FFD4A9D1366D6E1C8FE5A6`: `machines/Cutter.png` -> `textures/gui/machines/cutter.png`
- SHA-256 `F94A1D3E65F464968286AF9C05C24CA8ADF35EC5B1DED0975F17E30E20ADC591`: `machines/CrystallisationCrucible.png` -> `textures/gui/machines/crystallisation_crucible.png`
- SHA-256 `FBA5829951FF00B49039E72EEFB9543CE05F61597B549F29D7CAF2D6D761BDF5`: `machines/Calciner.png` -> `textures/gui/machines/calciner.png`

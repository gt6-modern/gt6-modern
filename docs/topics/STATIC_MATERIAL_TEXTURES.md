# Static material texture system

T110 translates the useful visual semantics of GT6 material texture sets into
Minecraft 1.21.1 resources. It does not port the legacy renderer.

## Starter mapping

| Material | Texture family | Canonical RGB |
|---|---|---|
| Iron | `METALLIC` | `200, 200, 200` |
| Copper | `COPPER` | `255, 130, 90` |
| Tin | `COPPER` | `220, 220, 220` |
| Gold | `SHINY` | `255, 230, 80` |
| Bronze | `COPPER` | `210, 130, 60` |

The family mapping is client/data presentation. Material color remains owned by
the pure-core `Material` catalog, so recipes and gameplay never depend on a
texture filename.

## Resource model

- 29 non-ore starter items use `neoforge:item_layers`: layer 0 is the selected
  GT6 shape with a constant material color; layer 1 is the uncolored overlay.
- Eight ore blocks use the correct built-in Stone or Deepslate host texture and
  a second static cube carrying the selected colored GT6 ore mask.
- Model and block/item references are generated from the registration plan.
- Missing material families and unsupported forms fail datagen/tests instead of
  silently falling back to a vanilla placeholder.

Pinned NeoForge 21.1.230 reads `neoforge_data.color` as radix-16 text and does
not strip a `0x` prefix, so generated colors use exactly eight raw ARGB digits,
for example `FFFF825A`.

## Legacy reference and provenance

- Semantics: `gregapi/render/TextureSet.java`,
  `gregapi/render/IIconContainer.java`, and starter assignments/colors in
  `gregapi/data/MT.java`.
- Item templates: `assets/gregtech/textures/items/materialicons/` under
  `METALLIC`, `COPPER` and `SHINY`.
- Ore masks: `assets/gregtech/textures/blocks/materialicons/` under the same
  three families.
- Revision: `3703e40308c8c030763fd6297dea8b210d2a77b1`.
- License: default GT6 asset terms, CC0 1.0. No logo asset is present.

The 39 destination files are byte-for-byte copies. `dustSmall`/`dustTiny`,
uppercase family/overlay names and directory layout are normalized only in the
destination path; pixels are unchanged. See `docs/topics/ASSET_PROVENANCE.md`.

## Validation boundary

`StarterMaterialTextureCatalogTest` checks complete mappings, exact colors and
stable resource names. `GeneratedStarterResourcesTest` checks all generated
item/ore models and PNG signatures. `qa/run-visual-qa.sh` starts a real isolated
NeoForge client, captures all eight ores, server-verifies nine material item
IDs, then captures advanced `gt6modern:*` tooltips for all five starter
materials in a survival inventory containing only the test items. It also
rejects missing GT6 Modern model/texture messages. Machine state/facing art is
deliberately left to T111.

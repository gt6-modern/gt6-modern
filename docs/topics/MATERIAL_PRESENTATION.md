# Complete material presentation (P12-H02)

Status: implementation and Codex verification complete. Actual client evidence
is recorded separately and does not replace user aesthetic acceptance.

## Runtime inputs

- Generic forms: `Gt6DataComponents.MATERIAL_ID` on the actual stack and
  `CatalogMaterialFormBlockEntity.materialId` on the actual placed block.
- Tool shapes/materials/bars: E04 `ToolItemStateAdapter.read`, including exact
  tool visual `mode` IDs and the reserved `default`. Missing state uses source
  display defaults only; it never creates a usable tool state.
- Seven source-colored blocks: native `minecraft:block_state` property `color`,
  source index 0–15 and source `DYES_INT`, not the modern DyeColor palette.
- Wood: F04 native `variant`/`axis`/`facing`; H02 consumes serialized values.
  BlueSpruce-only planks2 identities omit `variant` because StateDefinition
  forbids singleton properties. Their unique identity selects palette zero;
  this does not invent additional species.
- Bars: native four-direction IronBars connection properties; source material
  color and lattice visuals are separate from transport or damage behavior.
- Fluids: the immutable 681-ID `CompleteFluidCatalog` remains the identity,
  amount and physical-property owner. A separate generated presentation table
  selects each source icon and RGB tint; it does not change fluid semantics or
  include the 152 fixed-container rows.
- Coin integration: E04 `CoinItemStateAdapter.read` and
  `ToolCoinBlockEntity.coinState()/stackSizes()`. The existing
  `machine/placeable/32700` model consumes two sixteen-row engraving masks and
  sixteen pile cells indexed `x * 4 + z`; no second display-owned state is created.
  The `machine/tool_machine/32701` coinage mold is not a coin pile and must not
  receive the coin model. E04 owns persistence and model-data refresh signals.

## Source rendering structure

`CompleteMaterialAppearance` resolves material factory expressions and the
complete 41 texture families. `MaterialFormVisuals` maps source shape aliases,
including the important distinction between raw ore and hosted ore:
`STANDARD_ORE` is a processing tag and does not change `oreRaw` into `ore`.
Hosted ore renders an untinted host below colored ore and its untinted overlay.
Placed material alpha is carried in cloned vertex data because the block-color
pipeline itself only consumes RGB; shared templates are never mutated.
Source-permitted storage/casing and hosted-ore faces additionally consume the
shared `RuleMaterialProfiles` GLOWING property. Their material base and overlay
receive full-bright vertices without directional shading/AO; ore host faces retain
normal lighting. This does not set world light levels. Crates do not glow: their
inventory model includes untinted wooden housing plus material layers, while the
source-default placed model displays only the housing (`UseOverlayIcon=false`).
The four machine casing prefixes use 3D item models, not flat casing pictures.

Standalone source arrays are recorded in `StandaloneBlockVisuals`; source
variants are emitted even when the old registration has no gameplay carrier.
This retains source fidelity without pretending that rail power, spike damage,
fluid simulation, growth or long-distance energy has been restored. Existing
modern owner identities take precedence over a competing legacy runtime.

Fluid presentation follows `FL.createLiquid/createMolten/createGas/createPlasma`
and the full explicit `FL.create` overload independently of solid surfaces.
Material calls select pass zero of the matching molten/gas/plasma family and its
phase RGB. Explicit calls retain their custom source icon; a null RGBA is
uncoloured. `FluidGT` exposes the same pass-zero icon for still and flowing and
projects only RGB, so the modern tint is opaque while transparency remains in
the PNG. No block-surface copied texture, overlay or emission rule is reused.
The thirteen potion effect colors are taken from Mojang's SHA-1-verified
1.7.10 client `Potion` static constructors, with the FML 1.7.10 SRG/field
mapping used only to name the obfuscated fields; they are not inferred from
modern potion colors.

`StandaloneToolVisuals` covers all 67 source ToolStats shapes in their actual
layer order, primary/secondary channels, transparent passes and empty-power
rules. Durability and energy bars use their source nine-stage images. All 24
hazmat inventory images and 24 equipped per-slot images retain their source
sets. The extra vanilla leather overlay is transparent; actual armor tint is
determined by NeoForge's extension path and DYEABLE tag, not inferred merely
from the retained LEATHER material's gameplay properties.

## Reviewed differences

D152 permits modern semantic templates for external forms whose original mod
provided the image. These are not described as imported GT originals. External
planet/stone ore hosts without a GT-owned surface use the explicit neutral
stone-host adaptation. Old T128 six-image compatibility assets/hash checks are
retained while model references move to the complete family directory.

Thin connector item models are volumetric and use the pinned connector diameter
tables, not a flat wire sprite on a full cube. Pipe side and end textures differ;
restrictive pipes add the source restrictor overlay. Cable insulation uses the
source unpainted gray (64,64,64) independently of core material modulation.
The externally declared cableGt16 has no matching source cable registration;
its full-diameter template is a D152 display adaptation, not a new cable behavior.
Ordinary rail source models retain ten directions; powered/detector families
retain six directions at each active bit value. These resource variants do not
register minecart/redstone behaviors or invent runtime rail state.
Path models preserve twelve source soil identities and full/half-height side
overlays. For absent optional Aether/BoP/EB mods, DIRTS defaults to PATH_TOP in
the actual source; that fallback is not an imported image from those mods.

Syntactically valid tool components can name a material absent from the current
catalog. Display lookup uses a visible magenta NONE-family fallback for that
identity without changing the E04 state; strict source-catalog validation still
uses `require` and does not hide missing source definitions.

Generic `form_slab`, `form_stair` and `form_pane_glass` are source-semantic visual
templates, not fully usable construction blocks: their existing common carrier
still has full-cube collision and no runtime facing/type/merge state. H02 does
not add stair placement, slab merging or new collision gameplay. This is distinct
from F04's real wood slab carriers, whose existing six-half state is displayed.

MultiItemRandomTools scanner 9002/9003 has eight source charge frames but no
E04 scanner energy state. Assets and default representation do not imply a
working charge animation. The five compasses use native player/target/time
inputs and are independent of ToolsGT components.

## Acceptance

The test-produced gallery manifest currently contains 40 inventory and 39 placed
material-family properties: PLASMA has no active material/form pair; NONE has inventory only.
These counts are not proof of original artwork coverage: external-prefix forms
may use a vanilla semantic template with the actual material color. The manifest
must retain exact referenced textures and prefer native family templates across
all valid material/form pairs before falling back. The actual client scene remains
a separate verification gate.
The native-first executed diagnostic resolves 40 original-family item samples
(including FLUID/GAS chemtubes), 37 original-family block samples and two
vanilla-template block samples (FLUID/GAS oreberry). Keep that distinction in
the screenshots and acceptance report.
Do not manufacture samples to claim that all 41 are actively registered.
Each actual family, base/overlay/tint, two materials of one form, placement
updates, tool state, armor, animation and one resource reload need genuine
client evidence. No contact sheet or resource-existence test replaces that
gate. Source license and import details are in `ASSET_PROVENANCE.md`.

The client scene also includes the nine existing GT-owned `LiquidBlock`
carriers (the four oil grades, natural gas, geothermal/sea/river/dirty water).
They are representative rendering evidence for the shared presentation path,
not a claim that all 681 catalog fluids have or need a placeable block.

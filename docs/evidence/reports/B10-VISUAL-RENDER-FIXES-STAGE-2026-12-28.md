# B10 visual render fixes — stage evidence (2026-12-28, D213)

## Task

B10 — public material presentation. Stage branch `agent/captain/b10-visual-render-fixes-20261228`,
base `main` `2be06671a`; **merged to main as `cf2aba348` via PR #1049** (squash). Decision **D213**. Not
a B10 completion claim.

## Problem found on main

While preparing real-client evidence for the four withdrawn visual families, two rendering defects
surfaced:

1. **Legacy data alpha leaked into generated model tints.** Material colours carry a 32-bit
   `MT.mRGBa`/`RgbaColor` value whose alpha is metadata (gem colours `0x7F`, stone-layer dusts
   `0x96`, aventurine `0xC8`). `StarterMaterialTextureCatalog.Profile.colorHex()` was used both for
   data checks and as the generated tint (`neoforge_data.color` on block faces and
   `neoforge_data.layers.0.color` on item layers). The legacy renderer forced alpha to 255 for
   ordinary block and item rendering (`ITexture.java` L187-L190
   `aAllowAlpha ? UT.Code.bind8(aRGBa[3]) : 255`; `RenderHelper.java` L68
   `glColor4f(..., 1)`). Modern `minecraft:cutout_mipped` discards fragments with alpha < 0.5 and
   item layers multiply vertex alpha, so 31 distinct legacy tints across 1,502 generated models
   rendered invisible (`0x7F`, e.g. alexandrite/amber/topaz ore overlays and dust/crushed layers)
   or semi-transparent (`0x96`, `0xC8`).
2. **Bedrock-indicator cross models lacked a render type.** `StarterBlockStateProvider` emitted
   `models().cross(...)` without `render_type` for the 17 bedrock-indicator flower blocks, so
   NeoForge fell back to the solid layer and did not alpha-test the sprite. The 9 sapling
   `minecraft:block/cross` models already declared `render_type: minecraft:cutout`; all 26 now do.

## Legacy references (pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`)

- `src/main/java/gregapi/render/ITexture.java` L187-L190 — `prepareRenderZPos` writes alpha
  `aAllowAlpha ? UT.Code.bind8(aRGBa[3]) : 255`.
- `src/main/java/gregapi/render/RenderHelper.java` L68 — item rendering uses
  `glColor4f(r, g, b, 1)`.
- `src/main/java/gregapi/data/MT.java` — gem/stone material colours carry the legacy data alpha.

## Change

- `StarterMaterialTextureCatalog.Profile.renderColorHex()` — new: legacy RGB with alpha forced
  opaque (`argb | 0xFF000000`); `colorHex()` unchanged.
- `StarterMaterialTextureCatalog.tintForMaterialName` — returns `renderColorHex()`.
- `StaticMaterialModelProvider` — ore host colour, item layer zero colour, host-aware/overlay
  elements use `renderColorHex()`.
- `MachineStateModelProvider` — bronze tint uses `renderColorHex()` (same value, bronze is
  already opaque).
- `StarterBlockStateProvider` — bedrock-indicator flower `cross` models call
  `.renderType("cutout")`.

## Generated impact

- `:neoforge:runData` first run: `written: 1502` — 1,485 models with tint-only changes
  (1,316 block + 186 item = 1,502, minus the 17 bedrock-indicator cross models below) plus 17
  bedrock-indicator flower cross models gaining `render_type: minecraft:cutout`. Second run:
  `written: 0`.
- 7,980 tint occurrences changed from legacy data alpha (`0x7F` ×3,624, `0xC8` ×2,880,
  `0x96` ×1,476) to `FFxxxxxx`; 31 distinct legacy RGBA inputs. No texture, PXL, targets/lock,
  registration, blockstate, loot, recipe, tag, translation or runtime change.

## Validation

- Targeted tests:
  - `MaterialRenderTintContractTest` 3 tests / 0 failures / 0 errors (first run failed once on
    the test's own path assumption, fixed and re-run).
  - `AventurineBGeneratedResourcesTest`, `GeneratedStarterResourcesTest`,
    `StarterMaterialTextureCatalogTest`, `VisualFamiliesManifestTest` — passed in the targeted
    runs.
- Second `:neoforge:runData`: `written: 0`.

### Full gate (working tree)

`test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in 11m 27s, 61 actionable
tasks (11 executed, 50 up-to-date).

- `:neoforge:test` 614 suites / 3,172 tests, 0 failures / 0 errors — including the new
  `MaterialRenderTintContractTest` 3/3, `GeneratedStarterResourcesTest` 28/28,
  `StarterMaterialTextureCatalogTest` 3/3, `AventurineBGeneratedResourcesTest` 1/1,
  `BedrockIndicatorFlowerResourcesTest` 4/4 and `VisualFamiliesManifestTest` 6/6;
  `:core:test` 514 / 2,986; `:migration-tools:test` 153 / 467; `:localization-tools:test` 2 / 3 —
  all 0 failures / 0 errors.
- `:neoforge:verifyPackagedData` 9,610 packaged loot tables match the declared sources;
  `:neoforge:verifyPxl` 4,877 committed artifacts pixel-identical to a fresh compile;
  `:migration-tools:verifyGeneratedArtifacts` passed.
- Review round: only this report, `DECISIONS.md`, `windows/B10.md`, the new
  `docs/evidence/data/B10-D213-MODEL-CHANGES.tsv` path manifest and `FormIconAssetsTest`
  changed after that gate (the test now asserts the template `layer0` / `layer1` paths through
  `templateBaseTexture` / `templateOverlayTexture`). Targeted re-run: `FormIconAssetsTest` 3/3.

## Test reachability

`StarterMaterialTextureCatalog` (473 lines) — every public method:

| Public method | Covering test method(s) |
| --- | --- |
| `Profile.colorHex()` | `StarterMaterialTextureCatalogTest.starterMaterialsUseReviewedLegacyTextureFamiliesAndCoreColors`; `MaterialRenderTintContractTest.legacyRgbaIsPreservedWhileTheRenderedTintIsOpaque` |
| `Profile.renderColorHex()` | `MaterialRenderTintContractTest.legacyRgbaIsPreservedWhileTheRenderedTintIsOpaque`, `.alexandriteOreOverlayAndDustUseTheOpaqueTint`, `.everyGeneratedModelTintClearsTheCutoutThreshold`; `GeneratedStarterResourcesTest.assertStarterOreResources`, `.everyNonOreMaterialFormUsesStaticTintedLegacyLayers` |
| `profiles()` | `StarterMaterialTextureCatalogTest.starterMaterialsUseReviewedLegacyTextureFamiliesAndCoreColors`; `MaterialRenderTintContractTest.legacyRgbaIsPreservedWhileTheRenderedTintIsOpaque` |
| `profile(Material)` | `StarterMaterialTextureCatalogTest.starterMaterialsUseReviewedLegacyTextureFamiliesAndCoreColors`, `.unsupportedMaterialAndOreItemFormFailClosed`; `GeneratedStarterResourcesTest.assertStarterOreResources`, `.everyNonOreMaterialFormUsesStaticTintedLegacyLayers`; `MaterialRenderTintContractTest.legacyRgbaIsPreservedWhileTheRenderedTintIsOpaque` |
| `itemTexture(Material, MaterialForm)` | `StarterMaterialTextureCatalogTest.itemAndOrePathsAreStableLowercaseResourceLocations`; `GeneratedStarterResourcesTest.everyNonOreMaterialFormUsesStaticTintedLegacyLayers`; `T128AssetMaterialCrushedTinyTest.crushedTinyFormAndGeneratedModelsSelectOnlyTheSixLockedTargets` |
| `itemOverlayTexture(Material, MaterialForm)` | `StarterMaterialTextureCatalogTest.itemAndOrePathsAreStableLowercaseResourceLocations`; `GeneratedStarterResourcesTest.everyNonOreMaterialFormUsesStaticTintedLegacyLayers` |
| `oreTexture(Material)` | `StarterMaterialTextureCatalogTest.itemAndOrePathsAreStableLowercaseResourceLocations`; `GeneratedStarterResourcesTest.assertStarterOreResources` |
| `formTextureName(MaterialForm)` | `StarterMaterialTextureCatalogTest.unsupportedMaterialAndOreItemFormFailClosed`, and through `itemTexture` in `.itemAndOrePathsAreStableLowercaseResourceLocations` |
| `isStaticFormTextureName(String)` | `FormIconAssetsTest.everyItemFormIsOwnedByTheRuleSet` |
| `templateBaseTexture(String)` | `FormIconAssetsTest.generatedFormModelsUseNoVanillaPlaceholder` (asserts the generated template-form model's `layer0`) |
| `templateOverlayTexture(String)` | `FormIconAssetsTest.generatedFormModelsUseNoVanillaPlaceholder` (asserts the generated template-form model's `layer1`) |
| `tintForMaterialName(String)` | `MaterialRenderTintContractTest.legacyRgbaIsPreservedWhileTheRenderedTintIsOpaque` |

Other changed production classes:

- `StaticMaterialModelProvider` tint sites — `MaterialRenderTintContractTest.everyGeneratedModelTintClearsTheCutoutThreshold` (scans all 69,550 tint occurrences in the 24,229 generated block/item models; 7,980 of those occurrences changed in this stage), `.alexandriteOreOverlayAndDustUseTheOpaqueTint`; `AventurineBGeneratedResourcesTest.resolution041OwnsExactlyTheSixReviewedD087AssetKeys`.
- `StarterBlockStateProvider` flower branch — `BedrockIndicatorFlowerResourcesTest.resourcesLockAllModelsTranslationsAndExactLegacyTextures` asserts the generated flower model carries `render_type: minecraft:cutout`; the other providers' test reachability is unchanged.
- `MachineStateModelProvider` — pure datagen provider, double-run zero-diff exemption (`written: 1502` then `written: 0`); `BRONZE_COLOR` keeps the same value before and after (`FFD2823C`).

## Duplication

None. No production class exceeds 800 lines.

## Risks / TODO

- Real-client re-capture of the 12 visual families (dedicated scenes for cross-plant,
  custom-element-cutout, multipart-connection, plain-cube) is the next step.
- Remaining placeholder rows (#416-class), #393 phase 2 and final closeout remain open.

## Files

- `docs/reference/DECISIONS.md` (D213), `docs/coordination/CLAIMS.md` (B10 row),
  `docs/coordination/windows/B10.md` (stage section), this report.

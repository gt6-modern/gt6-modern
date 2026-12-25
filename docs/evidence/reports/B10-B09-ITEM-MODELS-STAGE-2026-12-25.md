# B10 B09 item models + real-client visual family re-capture — stage evidence (2026-12-25)

## Task

B10 — public material presentation (follow-up of #416 / #506). Stage branch
`agent/captain/b10-b09-item-models-20261225`, base `main` `5225fea553ddef488c8890496a0ce69c6d8e16a0`.
Decision **D202**. Not a B10 completion claim.

## Trigger — the real-client lane on main failed its own missing-model gate

First real run of `qa/run-visual-qa.sh` on `main` `5225fea55` inside the Linux `gt6-builder:21-jdk-node`
wslc container (Xvfb + Mesa llvmpipe + `:neoforge:runAcceptanceServer` on 25576 with RCON 25596 +
`:neoforge:runVisualQaClient`). The client produced all 34 screenshots (22 fixed + 12 family frames)
but the lane refused to publish them:

- 8 × `Unable to load model: 'gt6modern:item/<id>' … FileNotFoundException: gt6modern:models/item/<id>.json`
  for `wooden_arrow`, `plastic_arrow`, `potion_arrow`, `dungeon_key_brass`, `dungeon_key_bronze`,
  `dungeon_key_iron`, `dungeon_key_lead`, `dungeon_key_tin` — registered by B09 S6/S7 with no item
  model or texture.
- 1 × `gt6modern_test:blockstates/hand_crank_ru_receiver.json` missing model — the GameTest-only
  fixture registered from `HandCrankRuReceiver` when the dev client enables GameTest hooks; the
  old gate regex matched the bare substring `gt6modern` and counted the test namespace as shipped.

## Change (D202)

- `StarterItemModelProvider` (appenditive): item models for the eight registered B09 items.
  - Five dungeon keys: `parent minecraft:item/generated`, `layer0 gt6modern:item/dungeon/dungeon_key_<material>`.
    The five icons are the pinned legacy textures `assets/gregtech/textures/items/gt.multiitem.randomtools/30005.png` (Brass), `30004.png` (Bronze), `30000.png` (Iron), `30008.png` (Lead), `30003.png` (Tin) — `MultiItemRandomTools.java:589-598`, `IL.java:518` `KEYS_CHEAP` — imported with `tools/pxl/pxl_import.py` into `neoforge/src/main/pxl/item/dungeon/`, added to `targets.tsv` (+5), texel-compiled with `:neoforge:compilePxl`, and locked by `tools/pxl/PxlPixelLock.java all` (4872 → 4877 artifacts).
  - `wooden_arrow`: `layer0` `item/material_family/arrowgtwood_v1` + `layer1` `arrowgtwood_overlay_v1`; `plastic_arrow`: `arrowgtplastic_v1` + `arrowgtplastic_overlay_v1` — existing PXL-locked material_family textures from legacy `materialicons/BRICK/arrowGtWood[_OVERLAY].png` / `arrowGtPlastic[_OVERLAY].png`.
  - `potion_arrow`: `layer0 minecraft:item/spectral_arrow` — declared vanilla placeholder (no standalone legacy potion-arrow item icon; legacy tipped arrows were per-material metadata).
- `qa/run-visual-qa.sh`: missing model/texture gate narrowed from the substring `gt6modern` to the namespace boundary `gt6modern[:/]`, so `gt6modern_test:*` GameTest fixtures cannot trip the production gate. The `minecraft:item/tipped_arrow` texture was tried first and rejected by datagen (`Texture minecraft:item/tipped_arrow does not exist in any known resource pack` in 1.21.1); `minecraft:item/spectral_arrow` is the placeholder used.
- New `B09ItemModelAssetsTest` pins the eight models/layers/packaged PNGs and the potion-arrow placeholder.
- No registration, entity, recipe, loot, runtime or block model change.

## Assets

- Added 5 PXL sources `neoforge/src/main/pxl/item/dungeon/dungeon_key_{brass,bronze,iron,lead,tin}.pxl` + 5 committed texel PNGs under `textures/item/dungeon/`; `docs/evidence/data/PXL-PIXEL-LOCK.tsv` +5 rows. Legacy provenance/licence (CC0, pinned `3703e403`) and SHA-256 pairs recorded in `docs/assets/ASSET_PROVENANCE.md`.
- Reused existing `material_family` arrow masks/overlays for wooden/plastic arrows; no new file for arrows.

## Validation

- `:neoforge:compilePxl`: `5 compiled, 4872 skipped … 0 stale target(s) removed`, BUILD SUCCESSFUL in 14s.
- `tools/pxl/PxlPixelLock.java all`: `lock: 4877 artifact(s)` (from 4872); only `docs/evidence/data/PXL-PIXEL-LOCK.tsv` changed.
- `:neoforge:runData`: first passing run BUILD SUCCESSFUL in 47s (`HashCache … written: 146`, tracked content diff exactly the 8 new `models/item/*.json`); second run BUILD SUCCESSFUL in 48s, `HashCache … old count: 50778, new count: 50779, written: 0`.
- Targeted `:neoforge:test --tests "*B09ItemModelAssetsTest" --tests "*PxlPixelLockTableTest" --tests "*GeneratedTextureReferenceIntegrityTest" --tests "*VisualFamiliesManifestTest"`: BUILD SUCCESSFUL in 6m49s, 0 failures.
- Real-client lane rerun on `1dd30b9f7` in the same Linux container (Xvfb :99 + llvmpipe software GL, dedicated server 25576/RCON 25596, `:neoforge:runVisualQaClient`): **PASS** (`[GT6 visual QA] PASS`, exit 0), 34 screenshots produced (22 fixed + 12 family frames); zero `gt6modern:`/`gt6modern/` missing model/texture matches in the client log. The lane published 12 family PNGs, `t127h-capture-attestation.json` (`commit: 1dd30b9f7102780f96b4945dc270679e1aaff6fe`, 8 recorded/passed families, 4 withdrawn) and `visual-families-manifest.json` (`captureAttestation.recordedFamilies=8, capturedFamilies=8`; 8 captured / 4 pending-real-client). `node qa/derive-visual-families.js --check`: fresh. Captured: liquid-fallback, low-tinted-table, machine-oriented, multi-variant, rotatable-pillar, single-variant, top-bottom-side, translucent-elements. Still pending-real-client (deliberately not attested): cross-plant, custom-element-cutout, multipart-connection, plain-cube.
- Full `test build :migration-tools:verifyGeneratedArtifacts` on the final tree: BUILD SUCCESSFUL in **12m 20s**, 61 actionable tasks (37 executed, 24 up-to-date); `:neoforge:test` 596 suites / 3,101 tests, `:core:test` 512 / 2,980, migration-tools 136 / 450, localization-tools 2 / 3 — all 0 failures / 0 errors; `B09ItemModelAssetsTest` 2 tests, `VisualFamiliesManifestTest` 6 tests, `PxlPixelLockTableTest` 1 test; `verifyPxl: 4877 committed artifact(s) are pixel-identical to a fresh compile of their .pxl sources.`; `verifyPackagedData: 9610 packaged loot tables match the declared sources.`; `validateLocales` and `verifyGeneratedArtifacts` passed.

## Test reachability

- `StarterItemModelProvider.registerModels` new block (arrows/keys): `B09ItemModelAssetsTest.theEightRegisteredB09ItemsHaveItemModelsWithPackagedLayers` and `.woodenAndPlasticArrowsLayerTheImportedShaftOverlayOverTheirMaterialMask`; the provider's pre-existing tests remain.
- `qa/run-visual-qa.sh` gate change: exercised by the real lane rerun (no doc-only test added).
- PXL sources: `PxlPixelLockTableTest`, `GeneratedTextureReferenceIntegrityTest` and `:neoforge:verifyPxl`.

## Risks / TODO

- `potion_arrow` keeps a declared vanilla placeholder (`spectral_arrow`).
- The 4 withdrawn visual families (`cross-plant`, `custom-element-cutout`, `multipart-connection`, `plain-cube`) still need dedicated evidence scenes; 528 pre-existing `minecraft:item/iron_pickaxe` placeholder item models are out of this stage's scope.
- Session shell policy was danger-full-access; container work used `mcp__wslc__*` with the extracted-source ext4 copy (200 GB free) and `/tmp/gradle-home` seeded from the workspace `.gradle-cache` plus a read-only host dependency cache for `DevLaunch:1.0.2` (maven.neoforged.net timed out from the container).

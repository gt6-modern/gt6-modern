# B10 crop and grass bales — iconset wiring stage evidence (2026-12-25)

## Task

B10 — public material presentation (placeholder sweep, follow-up of #416 / D202). Stage branch
`agent/captain/b10-bale-shells-20261225`, base `main` `ce684d077` (merged with `main` before merge).
Decision **D203**. Not a B10 completion claim.

## Problem found on main

`StarterBlockStateProvider.catalogStandaloneBlocks()` emitted `bale_crop` and `bale_grass` as a single
anonymous `cube_all` variant with `minecraft:block/stone`. Both blocks are registered as
`CatalogBaleBlock`s with `variant` (0..3) and `axis` (x/y/z), so the single-variant blockstate could not
even match their real block states. Their legacy art was already imported byte-for-byte and PXL-locked
under `textures/block/legacy/standalone/iconsets/` (`rye|oat|barley|rice_{top,side}.png`,
`grass_{top,side}{,_dry,_moldy,_rotten}.png`), but no generated model referenced it. After D202's
real-client lane, the derived manifest made `bale_crop` the `plain-cube` representative, exposing the
stone placeholder.

## Legacy references (pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`)

- `src/main/java/gregtech/blocks/BlockBaleCrop.java:32` — `Textures.BlockIcons.BALES_CROP`.
- `src/main/java/gregtech/blocks/BlockBaleGrass.java:43` — `Textures.BlockIcons.BALES_GRASS`.
- `src/main/java/gregapi/old/Textures.java:190-208` — the eight `(TOP, SIDE)` entries per family:
  `GRASS_{TOP,SIDE}` (fresh), `GRASS_{TOP,SIDE}_DRY`, `_MOLDY`, `_ROTTEN`; `RYE`, `OAT`, `BARLEY`, `RICE`.
- `src/main/java/gregapi/block/misc/BlockBaseBale.java:53,60` — `PILLAR_RENDER`;
  `mIcons[2*(aMeta & PILLAR_DATA) + (PILLAR_TO_AXIS[aMeta][aSide] ? 0 : 1)]` picks the top icon on the
  pillar axis ends and the side icon on the four sides.
- `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/` — source of the
  already-imported files (all CC0 1.0, `LICENSE.assets`).

## Change (D203)

- `StarterBlockStateProvider`: two bale paths are dispatched before the plain-cube fallback to a new
  `baleBlock(path, block)` helper (about 50 lines). Per block it emits twelve blockstates:
  `variant=0..3 × axis=x|y|z`. Each variety has a vertical `cube_column` model (end = `<name>_top`,
  side = `<name>_side`) and a `cube_column_horizontal` twin; `axis=x` rotates `x=90,y=90`, `axis=z` rotates
  `x=90`, `axis=y` is unrotated (vanilla pillar convention; an earlier draft had X and Z swapped, corrected after CodeRabbit's review comment and regenerated). Variant names:
  `bale_crop` 0 rye, 1 oat, 2 barley, 3 rice; `bale_grass` 0 fresh (plain `grass_top`/`grass_side`),
  1 dry, 2 moldy, 3 rotten. Base model stems stay `bale_<kind>.json` (variant 0 vertical) and
  `bale_<kind>_horizontal.json`; other varieties append `_1`, `_2`, `_3`.
- Item models (`models/item/bale_crop.json`, `bale_grass.json`) still parent the variant-0 vertical model.
- No texture, PXL source, lock table, registration, block-state definition, recipe, loot or runtime change.
- New `BaleBlockAssetsTest` (2 test methods).

## Generated impact (first `runData`: `written: 18`; second: `written: 0`)

Expected, all from the two bale blocks:

| File | Change |
| --- | --- |
| `blockstates/bale_crop.json`, `blockstates/bale_grass.json` | single `""` stone cube_all → twelve `axis × variant` variants |
| `models/block/bale_crop.json`, `bale_grass.json` | cube_all stone → `cube_column` with real end/side iconsets |
| `models/block/bale_{crop,grass}[_1|_2|_3][_horizontal].json` (14 new) | variety and horizontal variants |
| `docs/evidence/screenshots/visual-families-manifest.json` | derived: `bale_crop` moves from `plain-cube` to `rotatable-pillar` (members 22→24, plain-cube 399→397); `plain-cube` representative becomes `bars_adamantium` |
| `docs/evidence/screenshots/t127h-capture-attestation.json`, `t127h-family-rotatable-pillar.png` | real-client lane re-capture for the new representative |

To confirm: none. Item models unchanged.

## Validation

### Host (Gradle 9.2.1 wrapper main via Java 21, `GRADLE_USER_HOME=.gradle-cache`, offline)

| Check | Result |
| --- | --- |
| `:neoforge:compileJava` | BUILD SUCCESSFUL in 17s |
| `:neoforge:runData` (first) | BUILD SUCCESSFUL in 43s; `HashCache … old count: 50778, new count: 50793, removed stale: 0, written: 18`; `git status` shows exactly the 18 expected files (2 blockstates, 2 base models, 14 new models) |
| `:neoforge:runData` (second) | BUILD SUCCESSFUL in 45s; `old count: 50792, new count: 50793, removed stale: 0, written: 0` |
| `node qa/derive-visual-families.js --check` | `fresh: manifest matches the deterministic derivation` (12 families, 9767 blocks, 0 skipped) |
| `:neoforge:test --tests "*BaleBlockAssetsTest" --tests "*VisualFamiliesManifestTest" --tests "*GeneratedTextureReferenceIntegrityTest"` | BUILD SUCCESSFUL in 57s; 9 tests, 0 failures (first attempt failed on a misspelled grass icon name in the test expectation; corrected before this run) |

### Real-client visual lane (Linux `gt6-builder:21-jdk-node` wslc container `b10-visual2`)

Setup: image JDK 21 + Node 20, Xvfb :99 1280×720×24, Mesa llvmpipe (`LIBGL_ALWAYS_SOFTWARE=1`, `GALLIUM_DRIVER=llvmpipe`), openbox, xdotool, scrot, ImageMagick, python3. Source copied to container ext4 from `git archive` of `b069aa1e0`; `/tmp/gradle-home` seeded from workspace `.gradle-cache` with the Windows-generated `9.2.1/{groovy-dsl,transforms,scripts,kotlin-dsl,dependencies-accessors,executionHistory,fileHashes}` removed; `GRADLE_RO_DEP_CACHE=.tmp/b10-visual/ro-cache` supplied `net.neoforged:DevLaunch:1.0.2`, which the container could not fetch from `maven.neoforged.net` (connect timeout). Dedicated server `:neoforge:runAcceptanceServer -Pgt6AcceptanceRoot=/root/vqa-server` (port 25576, RCON 25596, `Done (11.198s)`) stayed up; client `:neoforge:runVisualQaClient` was launched by `bash qa/run-visual-qa.sh` with `GT6_VISUAL_SERVER_LOG=/root/server.log`.

- Result: `[GT6 visual QA] PASS: /root/gt6/neoforge/build/visual-qa/screenshots`, `LANE_EXIT=0`, `status=passed`.
- 34 screenshots produced (22 fixed + 12 family frames); `captured_families=12`; client log missing-model/texture matches for `gt6modern[:/]`: **0**; 13 WARN lines (non-GT6).
- Family placed for `rotatable-pillar`: `bale_crop` (new representative). Attestation `commit: b069aa1e05773563a76eaf9a77cdc38e846ecbe6`; `recordedFamilies: 8`, `capturedFamilies: 8`; passed families: `liquid-fallback`, `low-tinted-table`, `machine-oriented`, `multi-variant`, `rotatable-pillar` (`bale_crop`), `single-variant`, `top-bottom-side`, `translucent-elements`; withdrawn list unchanged (`cross-plant`, `custom-element-cutout`, `multipart-connection`, `plain-cube`). The updated manifest has `rotatable-pillar` `captured` with `t127h-family-rotatable-pillar.png`; `plain-cube` remains `pending-real-client` with representative `bars_adamantium` (still a stone placeholder).
- The new `bale_crop` / `bale_grass` models rendered in the client with no missing model/texture report; the lane also re-rendered the other 11 family frames and the 22 fixed machine/UI frames under the same run, so all tracked PNG hashes were refreshed by the lane. Only the 8 attested families count toward `captured`; the four withdrawn PNGs remain non-attested.
- Limitation: the lane captures the manifest representative of `rotatable-pillar` only. The new `bale_crop`/`bale_grass` variety and axis variants are pinned by generated-resource tests (`BaleBlockAssetsTest`), not individually photographed in the client.

### Full gate

`./gradlew test build :migration-tools:verifyGeneratedArtifacts --no-daemon --offline` (Gradle 9.2.1 wrapper
main on JDK 21, `GRADLE_USER_HOME=.gradle-cache`):

- pre-review commit `1d93a350d`: **BUILD SUCCESSFUL in 14m 21s**, 61 actionable tasks (11 executed, 50 up-to-date).
- post-review-fix final tree `af534a5bf`: **BUILD SUCCESSFUL in 12m 42s**, 61 actionable tasks (11 executed, 50 up-to-date). After the rotation fix, `:neoforge:runData` wrote only the two corrected blockstates (`written: 2`, BUILD SUCCESSFUL 48s) and the targeted test command re-ran green (`BUILD SUCCESSFUL in 7m 17s`, `BaleBlockAssetsTest` 2/2) before this full run.

- `:neoforge:test` 597 suites / 3,103 tests, 0 failures / 0 errors; `BaleBlockAssetsTest` 2/2,
  `VisualFamiliesManifestTest` 6/6, `GeneratedTextureReferenceIntegrityTest` 1/1.
- `:core:test` 512 suites / 2,980 tests; `:migration-tools:test` 136 / 450; `:localization-tools:test` 2 / 3 — all 0 failures / 0 errors.
- `:neoforge:validateLocales` passed; `verifyPackagedData: 9610 packaged loot tables match the declared sources.`;
  `verifyPxl: 4877 committed artifact(s) are pixel-identical to a fresh compile of their .pxl sources.`;
  `:migration-tools:verifyGeneratedArtifacts` UP-TO-DATE (no generated-artifact drift).
- `python tools/docs/check_markdown_links.py`: `live markdown files checked: 104`, `live broken references: 0`, 4 pre-existing accepted-baseline stale plain references (B02/B04 windows); exit 0.
- `python -m unittest discover -s tools/github -p "test_*.py"`: `Ran 23 tests ... OK`.
- Working tree clean after commit; `git diff origin/main...HEAD` touches 39 files (18 generated under `neoforge/src/generated` + manifest + attestation + 12 refreshed PNGs + provider + new test + 5 docs).

## CodeRabbit review finding on PR #963 (addressed)

The bot's one Minor inline finding was valid: `axis=x` and `axis=z` had their Y rotations swapped, so the
horizontal bale ends would have pointed along the wrong horizontal axis. Fixed in `StarterBlockStateProvider`
(`axis=x` → `x=90,y=90`; `axis=z` → `x=90`, matching the existing `bluemahoe_beam.json` vanilla pillar
convention); the `BaleBlockAssetsTest` assertion now expects `y=90` on `axis=x`, and the two blockstates were
regenerated. The captured `rotatable-pillar` frame is the default state (`variant=0`, `axis=y`), whose model
and rendering are unchanged by this fix, so the real-client evidence remains valid for the representative.

## Test reachability

- `StarterBlockStateProvider.baleBlock(String, Block)` (new private helper) and the two bale dispatch branches
  in `catalogStandaloneBlocks()`: covered by
  `BaleBlockAssetsTest.cropBaleHasFourVarietiesWithExactImportedRyeOatBarleyRiceIconsets` and
  `BaleBlockAssetsTest.grassBaleHasFourVarietiesWithExactImportedFreshDryMoldyRottenIconsets`, both driving the
  shared `assertBale` helper over the generated blockstate, all eight models per block, the packaged PNGs and
  the item model. Existing standalone blocks are covered by the provider's pre-existing tests passing unchanged.
- Manifest freshness/derivation: `VisualFamiliesManifestTest` (6 tests). Texture references:
  `GeneratedTextureReferenceIntegrityTest`. Real lane: `qa/run-visual-qa.sh` PASS on `b069aa1e0`.

## Duplication

No structural clone; no new production class (the provider already had 200+ lines; only a ~50-line stateless helper is added). New test file `BaleBlockAssetsTest` is 110 lines.

## Risks / TODO

- The real lane places only the manifest representative per family; `bale_crop` was photographed as
  `rotatable-pillar` representative (fresh vertical default). The fresh/dry/moldy/rotten and axis variants are
  pinned by generated-resource tests plus the four icon-texture families, not each captured in the client.
- `plain-cube` now has `bars_adamantium` as representative; it and the other standalone stone/iron placeholder
  blocks are still pending real art wiring. 4 visual families (`cross-plant`, `custom-element-cutout`,
  `multipart-connection`, `plain-cube`) remain withdrawn pending dedicated evidence scenes.
- `potion_arrow` still uses the declared `minecraft:item/spectral_arrow` placeholder (D202); transport shells
  (1,036), 13 `form_*`, and 528 `iron_pickaxe` placeholder item models are untouched. B10 is not complete.

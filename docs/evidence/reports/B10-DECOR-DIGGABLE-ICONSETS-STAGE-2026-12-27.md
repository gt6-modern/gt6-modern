# B10 BlockDiggable decoration iconsets — stage evidence (2026-12-27, D212)

## Task

B10 — public material presentation (placeholder sweep). Stage branch
`agent/captain/b10-decor-diggable-iconsets-20261227`, base `main` `024378a86`;
**merged to main as `db041a972` via PR #1048** (squash). Decision **D212**. Not a B10 completion claim.

## Problem found on main

After D210, a scan of generated `cube_all` models still using vanilla placeholders found the two
decoration blocks `peat` and `red_clay` (registered by `Gt6Blocks.registerDecorBlocks`, the modern
carriers of legacy `BlockDiggable`, `gt.block.diggable`) rendering `minecraft:block/stone`. Legacy
`BlockDiggable` draws `Textures.BlockIcons.DIGGABLES` by metadata: meta 2 is `TURF` ("Turf",
`MT.Peat.mTextureSolid` meta 2) and meta 3 is `CLAY_RED` ("Red Clay", `MT.ClayRed.mTextureSolid`
meta 3). Both iconsets were already packaged during P12-H02/E04 (for the tool-mold art) as
`textures/block/legacy/standalone/iconsets/turf.png` and `clay_red.png`, byte-identical to the
pinned legacy files, but no generated model referenced them; both sprites are fully opaque (0
pixels below alpha 255), so no cutout/occlusion change is needed.

## Legacy references (pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`)

- `src/main/java/gregtech/blocks/BlockDiggable.java:50` — `super(..., 7, Textures.BlockIcons.DIGGABLES)`.
- `BlockDiggable.java:53-54` — metadata names: 2 "Turf", 3 "Red Clay".
- `BlockDiggable.java:61-62` — `MT.Peat.mTextureSolid = BlockTextureCopied.get(this, SIDE_TOP, 2)`,
  `MT.ClayRed.mTextureSolid = ... get(this, SIDE_TOP, 3)`.
- `src/main/java/gregapi/old/Textures.java:512-519` — `DIGGABLES = { MUD, CLAY_BROWN, TURF, CLAY_RED,
  CLAY_YELLOW, CLAY_BLUE, CLAY_WHITE, ... }`.
- `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/{TURF,CLAY_RED}.png` —
  source of the two already-imported files (CC0 1.0, `LICENSE.assets`).

## Change (D212)

- New package-private `DecorDiggableAssets`: `Map.of("peat", ".../iconsets/turf", "red_clay",
  ".../iconsets/clay_red")` and `texture(blockPath)` returning the iconset reference, or `null` for
  every other block.
- `StarterBlockStateProvider`'s `decorBlocks()` fallback branch asks `DecorDiggableAssets.texture(path)`
  first; for `peat` and `red_clay` it emits `cubeAll(path, iconset)` and returns. Both sprites are
  opaque, so no `render_type`/`noOcclusion()` change; registration is untouched.
- Two generated models change their `all` texture:

| File | Change |
| --- | --- |
| `models/block/peat.json` | `all` -> `gt6modern:block/legacy/standalone/iconsets/turf` |
| `models/block/red_clay.json` | `all` -> `gt6modern:block/legacy/standalone/iconsets/clay_red` |

  Blockstates (one anonymous variant), item models (parent = block model), loot, tags, recipes and
  lang are unchanged.
- No texture, PXL source, target table or pixel lock change. `docs/archive/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv`:
  the `peat` and `red_clay` rows move `B-review` -> `A-legacy-imported` with candidates
  `iconsets/TURF.png` / `iconsets/CLAY_RED.png`. `docs/assets/ASSET_PROVENANCE.md`: per-file SHA-256
  rows for `turf.png` (`2B4ED678...B42F17B`) and `clay_red.png` (`D7E398F3...4E027435`) in a D212
  table whose header names the real directory `textures/block/legacy/standalone/iconsets/<block>.png`
  (review fix: they are not under `textures/block/world/`), plus a D212 section.
- New `DecorDiggableAssetsTest` (3 test methods / 18 assertion calls).

## Generated impact (first `runData`: `written: 2`; second: `written: 0`)

Only `models/block/peat.json` and `models/block/red_clay.json` changed. `git status` outside
`src/main/java` and docs shows exactly those two generated files; two `runData` rounds
(`written: 2`, then `written: 0`); `docs/evidence/screenshots/visual-families-manifest.json`
unchanged and `node qa/derive-visual-families.js --check` fresh.

## Validation

Host Gradle 9.2.1 wrapper main via JDK 21 (`GRADLE_USER_HOME=.gradle-cache`, offline):

| Check | Result |
| --- | --- |
| `:neoforge:runData` (first) | BUILD SUCCESSFUL in 58s; `written: 2` (`peat`, `red_clay` models) |
| `:neoforge:runData` (second) | BUILD SUCCESSFUL in 8m 36s; `written: 0` |
| `node qa/derive-visual-families.js --check` | fresh (exit 0) |
| Targeted `:neoforge:test` | `DecorDiggableAssetsTest` 3/3; `VanillaCensusLedgerGuardTest` 3/3; `VanillaCensusTextureResolutionTest` 7/7; `VisualFamiliesManifestTest` 6/6; `GeneratedTextureReferenceIntegrityTest` 1/1 — 0 failures / 0 errors |

### Full gate (working tree)

`test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in 13m 4s, 61 actionable
tasks (11 executed, 50 up-to-date).

- `:neoforge:test` 613 suites / 3,169 tests, 0 failures / 0 errors (`DecorDiggableAssetsTest` 3/3);
  `:core:test` 514 / 2,986; `:migration-tools:test` 153 / 467; `:localization-tools:test` 2 / 3 —
  all 0 failures / 0 errors.
- `:neoforge:validateLocales`, `:neoforge:verifyPackagedData` (9,610 packaged loot tables match),
  `:neoforge:verifyPxl` (4,877 committed artifacts pixel-identical),
  `:migration-tools:verifyGeneratedArtifacts` and `:neoforge:build` passed.

## Test reachability

`DecorDiggableAssetsTest` has 3 test methods / 18 assertion calls.

- `DecorDiggableAssets.texture(String)` and the two-entry map: called directly by
  `DecorDiggableAssetsTest.theMappingIsLimitedToTheTwoDiggableDecorCarriers` (both mapped;
  `prismarine_dark`, `prismarine_light`, `diggable`, `rail_road`, null unmapped).
- `turfAndRedClayUseTheirImportedDiggableIconsets` verifies the **committed generated artifacts**
  (blockstate single variant, model reference, `cube_all` parent, iconset `all` texture, no stone
  placeholder, item parent, packaged PNG) read from the classpath; it does not call
  `StarterBlockStateProvider` and is not provider-execution coverage.
- `StarterBlockStateProvider` decor `BlockDiggable` branch: a pure datagen provider branch — the
  accepted exemption for datagen providers is the double-run zero-diff check recorded in Validation
  (`:neoforge:runData` wrote exactly `models/block/peat.json` and `models/block/red_clay.json` on the
  first run and `written: 0` on the second). `DecorDiggableAssets.texture` is the only production
  method this branch calls, and it is also called directly by the test method above.
- `diggableIconsetsRemainByteIdenticalToPinnedLegacy`: asserts the `legacy-reference` checkout HEAD
  equals `3703e40308c8c030763fd6297dea8b210d2a77b1` before comparing the two PNGs; skipped by
  assumption only when the read-only checkout is absent.
- Existing `VanillaCensusLedgerGuardTest` and `VanillaCensusTextureResolutionTest` passed with the two
  rows now `A-legacy-imported`; `VisualFamiliesManifestTest` and
  `GeneratedTextureReferenceIntegrityTest` passed unchanged.

## Duplication

No structural clone; one small package-private stateless mapping class (20 lines of logic) and one
test file.

## Risks / TODO

- Presentation-only. `prismarine_dark`/`prismarine_light` and the other decor/standalone placeholders
  (`paths`, `sands`, `flower_a/b`, `crystalores`, `rockores`, `vanillaores_a`, ...) have no imported
  iconset and keep their placeholders.
- Remaining B10: real-client evidence for the 4 withdrawn visual families, remaining placeholder rows
  (bars/spikes/planks/logs/beam/leaves/sapling, transport shells, 13 `form_*`, 528 `iron_pickaxe`),
  `StarterTranslations` phase 2 (#393), final closeout.

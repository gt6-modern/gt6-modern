# B10 plain metal rails — already-imported RAIL_STRAIGHT iconset stage evidence (2026-12-26)

## Task

B10 — public material presentation (placeholder sweep). Stage branch
`agent/captain/b10-plain-rail-iconsets-20261226`, base `main` `22225557b`;
**merged to main as `957087362` via PR #1046** (squash). Decision **D210**.
Not a B10 completion claim.

## Problem found on main

A scan of generated `cube_all` models still using vanilla placeholders found ten plain metal rails
`rail_<metal>` rendering `minecraft:block/stone` (plus the deferred `rail_road`). Legacy registers
them as `BlocksGT.Rail<Metal>` (`Loader_Rails.java:41-50`, the GA12 "straight" tracks of
`BlockBaseRail`) with `RAIL_STRAIGHT_<METAL>` as the primary sprite. `P12-H02-C3-TAIL-REVIEW.md`
and the ten `P12-H02-B3-VANILLA-CENSUS.tsv` rows deferred exactly these rows as
`deferred-A-candidate`, naming `iconsets/RAIL_STRAIGHT_<METAL>.png` as the next-batch import
candidate. The ten iconsets were already imported byte-identically during P12-H02 and PXL-locked
under `textures/block/legacy/standalone/iconsets/rail_straight_<metal>.png`; no generated model
referenced them. `rail_road` remains `deferred` (stripe/reflector variant ambiguity).

## Legacy references (pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`)

- `src/main/java/gregtech/loaders/a/Loader_Rails.java:41-50` — the ten plain rails
  (`RailAluminium` … `RailAdamantium`), each `new BlockBaseRail(..., RAIL_STRAIGHT_<METAL>,
  RAIL_TURNED_<METAL>)`.
- `src/main/java/gregapi/block/misc/BlockBaseRail.java:63,119` — `getIcon` selects the primary
  (`RAIL_STRAIGHT_*`) sprite for `meta < 6` and the secondary (`RAIL_TURNED_*`) for `meta >= 6`;
  the legacy block is a single block with meta-dependent direction appearance.
- `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/RAIL_STRAIGHT_*.png` —
  source of the ten already-imported files (CC0 1.0, `LICENSE.assets`).

## Change (D210)

- New package-private `PlainRailAssets`: the ten metal suffixes and `texture(blockPath)`, returning
  `gt6modern:block/legacy/standalone/iconsets/rail_straight_<metal>` for `rail_<metal>` and `null`
  for everything else (including `rail_road`).
- `StarterBlockStateProvider.catalogStandaloneBlocks()` asks `PlainRailAssets.texture(id.getPath())`
  before the `WorldBlockTextureCatalog` lookup; for the ten rails it emits `cubeAll(...).renderType("cutout")`
  and returns. `cutout` because the straight rail sprite carries transparent gaps (112 of 256 pixels
  at alpha 0). `cutout` only changes the render layer, so `Gt6Blocks.registerCatalogStandaloneBlocks()`
  gives exactly these ten blocks `noOcclusion()` (the only registration change; `rail_road` and every
  other standalone block keep the default) — otherwise a full-cube occlusion shape would cull the
  facing surfaces of adjacent opaque blocks behind the gaps. The carrier stays the same plain cube
  Block: no direction state, no minecart or redstone behaviour, no new runtime rail state.
- Ten generated `models/block/rail_<metal>.json` change their `all` texture from `minecraft:block/stone`
  to the iconset and gain `render_type: minecraft:cutout`. Blockstates (one anonymous variant),
  item models (parent = block model), loot, tags, recipes and lang are unchanged.
- `Gt6Blocks.registerCatalogStandaloneBlocks()`: the ten `PlainRailAssets.isPlainRail(...)` blocks are
  registered with `.noOcclusion()` on the same `2.0F, 6.0F, SoundType.STONE` properties; all other
  standalone blocks are unchanged.
- No texture, PXL source, target table or pixel lock change. `docs/archive/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv`:
  the ten rows move `deferred-A-candidate` -> `A-legacy-imported` with their existing
  `iconsets/RAIL_STRAIGHT_<METAL>.png` candidate (note updated to D210).
  `docs/assets/ASSET_PROVENANCE.md`: ten per-file SHA-256 rows for `rail_straight_<metal>.png`
  (added to the P12-H02 C1-second table) and a D210 section.
- New `PlainRailAssetsTest` (4 test methods).

## Generated impact (first `runData`: `written: 25`; second: `written: 0`)

Only the ten generated block models changed:

| File | Change |
| --- | --- |
| `models/block/rail_{adamantium,aluminium,bronze,magnalium,stainlesssteel,steel,titanium,tungsten,tungstencarbide,tungstensteel}.json` | `all` texture -> `gt6modern:block/legacy/standalone/iconsets/rail_straight_<metal>`; added `render_type: minecraft:cutout` |

`git status` outside `src/main/java` and docs shows exactly those ten generated files;
`docs/evidence/screenshots/visual-families-manifest.json` unchanged and
`node qa/derive-visual-families.js --check` fresh (exit 0).

## Validation

Host Gradle 9.2.1 wrapper main via JDK 21 (`GRADLE_USER_HOME=.gradle-cache`, offline):

| Check | Result |
| --- | --- |
| `:neoforge:runData` (first) | BUILD SUCCESSFUL in 10m 21s; wrote the ten rail models |
| `:neoforge:runData` (second) | BUILD SUCCESSFUL in 1m 2s; `written: 0` |
| `node qa/derive-visual-families.js --check` | fresh (exit 0) |
| Targeted `:neoforge:test` | `PlainRailAssetsTest` 4/4, `Gt6BlocksTest` 9/9, `LegacyColoredMaterialBlockTest`, `VanillaCensusLedgerGuardTest` 3/3, `VanillaCensusTextureResolutionTest` 7/7 — 0 failures / 0 errors |

### Full gate (working tree, after the review fix)

`test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in 16m 16s, 61 actionable
tasks (11 executed, 50 up-to-date).

- `:neoforge:test` 611 suites / 3,161 tests, 0 failures / 0 errors (`PlainRailAssetsTest` 4/4);
  `:core:test` 514 / 2,986; `:migration-tools:test` 153 / 467; `:localization-tools:test` 2 / 3 —
  all 0 failures / 0 errors.
- `:neoforge:validateLocales`, `:neoforge:verifyPackagedData` (9,610 packaged loot tables match),
  `:neoforge:verifyPxl` (4,877 committed artifacts pixel-identical),
  `:migration-tools:verifyGeneratedArtifacts` and `:neoforge:build` passed.

The first full gate before the review fix was BUILD SUCCESSFUL in 17m 16s (611 / 3,160 tests).

## CodeRabbit review finding on PR #1046 (addressed)

CodeRabbit's one Minor finding was valid: `render_type: cutout` changes only the render layer, while
a full-cube occlusion shape still culls the facing surface of an adjacent opaque block, visible
through the transparent gaps of the straight rail sprite. Fixed by registering exactly the ten plain
rails with `noOcclusion()` (`Gt6Blocks.registerCatalogStandaloneBlocks()` via
`PlainRailAssets.isPlainRail`), leaving `rail_road` and every other standalone block unchanged, and
adding `PlainRailAssetsTest.onlyTheTenPlainRailsAreRegisteredNonOccluding`. The report, DECISIONS
D210, window file and CLAIMS row now state this registration change.

## Test reachability

`PlainRailAssetsTest` has 4 test methods / 26 assertion calls.

- `PlainRailAssets.texture(String)` and `PlainRailAssets.METALS`: called directly by
  `PlainRailAssetsTest.railRoadAndTheDeferredPlaceholderSetStayOutOfThisStage` (every rail mapped,
  `rail_road`/`rail_booster_*`/`rail_detector_*`/`bars_adamantium`/null unmapped) and through the
  provider by `tenPlainMetalRailsUseTheirImportedStraightIconsets` (generated model artifact).
- `StarterBlockStateProvider` rail branch in `catalogStandaloneBlocks()`: covered through the
  generated artifact by `tenPlainMetalRailsUseTheirImportedStraightIconsets` for all ten rails
  (blockstate model reference, `cube_all` parent, `cutout` render type, iconset `all` texture,
  no stone placeholder, item parent, packaged PNG).
- `PlainRailAssets.isPlainRail(String)` and the `Gt6Blocks.registerCatalogStandaloneBlocks()` `noOcclusion()`
  branch: covered by `PlainRailAssetsTest.onlyTheTenPlainRailsAreRegisteredNonOccluding` (all ten
  `canOcclude() == false`; `rail_road`, `bars_adamantium`, `asphalt` still `canOcclude() == true`).
- `railIconsetsRemainByteIdenticalToPinnedLegacy`: asserts the `legacy-reference` checkout HEAD
  equals `3703e40308c8c030763fd6297dea8b210d2a77b1` before comparing the ten PNGs; skipped by
  assumption only when the read-only checkout is absent.
- Existing `VanillaCensusLedgerGuardTest` and `VanillaCensusTextureResolutionTest` passed with the
  ten rows now `A-legacy-imported`.

## Duplication

No structural clone; one new small public mapping class (`PlainRailAssets`, a stateless constant
table + lookup, exposed so the registration can ask it) and one test file.

## Risks / TODO

- Presentation-only. The modern carrier has one anonymous cube variant and draws only the straight
  sprite; it is registered non-occluding like other cutout visuals; legacy's `meta >= 6` `RAIL_TURNED_*` direction appearance is not modelled (same class of
  simplification `MATERIAL_PRESENTATION.md` records for H02 standalone visuals). No minecart or
  redstone behaviour is added or implied.
- `rail_road` stays a placeholder (`deferred`: stripe/reflector variant ambiguity).
- Remaining B10 placeholders untouched: other `cube_all` standalone placeholders (`bars_*`, `beam_*`,
  `log_*`, `planks*`, `leaves*`, `spikes_*`, `crystalores`, `rockores`, `vanillaores_a`, …),
  transport shells (1,036 blockstates), 13 `form_*` under `models/block`, 528 `iron_pickaxe` item
  placeholders. Visual families remain 8/12 captured (4 withdrawn). `StarterTranslations` (#393)
  untouched.

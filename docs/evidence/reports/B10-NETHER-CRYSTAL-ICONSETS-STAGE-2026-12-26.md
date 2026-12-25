# B10 Nether crystal ore blocks — legacy CrystalOres iconset stage evidence (2026-12-26)

## Task

B10 — public material presentation (placeholder sweep). Stage branch
`agent/captain/b10-nether-crystal-iconsets-20261226`, base `main` `a8bf5dcdb`.
Decision **D204**. Not a B10 completion claim.

## Problem found on main

After D203's bale wiring, a scan of generated `cube_all` models still using vanilla placeholders found
D107's twelve `nether_crystal_<material>` blocks rendering `minecraft:block/amethyst_block`:
`StarterBlockStateProvider` labelled it "D107 temporary project-owned presentation: T127H owns final
crystal art". The final art had in fact already been imported during P12-H02 — twelve byte-identical
copies under `textures/block/legacy/standalone/iconsets/crystal_ore_<material>.png` — but no generated
model referenced them.

## Legacy references (pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`)

- `src/main/java/gregtech/blocks/stone/BlockCrystalOres.java:42-46` — legacy `BlocksGT.CrystalOres`,
  `ORE_MATERIALS.length` metas, `Textures.BlockIcons.CRYSTAL_ORES`.
- `src/main/java/gregapi/old/Textures.java:167,620-633` — the twelve `CRYSTAL_ORE_*` icons in order:
  arsenopyrite, chalcopyrite, cinnabar, cobaltite, galena, kesterite, molybdenite, pyrite, sphalerite,
  stannite, stibnite, tetrahedrite.
- `src/main/java/gregtech/worldgen/nether/WorldgenNetherCrystals.java:51-67` — places `BlocksGT.CrystalOres`
  with the metal metadata (worldgen untouched by this stage).
- `legacy-reference/src/main/resources/assets/gregtech/textures/blocks/iconsets/CRYSTAL_ORE_*.png` —
  source of the twelve already-imported files (CC0 1.0, `LICENSE.assets`).

## Change (D204)

- `StarterBlockStateProvider`: the `Gt6Blocks.netherCrystalBlocks()` loop now builds `cubeAll` with
  `modLoc("block/legacy/standalone/iconsets/crystal_ore_" + id.getPath().substring("nether_crystal_".length()))`
  instead of `minecraft:block/amethyst_block`. Comment updated to D204.
- Twelve generated `models/block/nether_crystal_<material>.json` files change their `all` texture from
  `minecraft:block/amethyst_block` to `gt6modern:block/legacy/standalone/iconsets/crystal_ore_<material>`.
  Blockstates (one anonymous variant) and item models (parent = block model) are unchanged.
- No texture, PXL source, target table, pixel lock, registration, block-state definition, worldgen,
  loot/drop, recipe or runtime code change.
- New `NetherCrystalOreAssetsTest` (2 test methods).

## Generated impact (first `runData`: `written: 12`; second: `written: 0`)

Expected, all from the twelve crystal blocks:

| File | Change |
| --- | --- |
| `models/block/nether_crystal_{arsenopyrite,chalcopyrite,cinnabar,cobaltite,galena,kesterite,molybdenite,pyrite,sphalerite,stannite,stibnite,tetrahedrite}.json` | `all`: `minecraft:block/amethyst_block` → matching `crystal_ore_<material>` iconset |

To confirm: none. `docs/evidence/screenshots/visual-families-manifest.json` unchanged (`plain-cube`
representative stays `bars_adamantium`; all twelve remain plain cubes; `--check` fresh).

## Validation

Host Gradle 9.2.1 wrapper main via JDK 21 (`GRADLE_USER_HOME=.gradle-cache`, offline):

| Check | Result |
| --- | --- |
| `:neoforge:compileJava` | BUILD SUCCESSFUL in 11s |
| `:neoforge:runData` (first) | BUILD SUCCESSFUL in 39s; `HashCache … old count: 50792, new count: 50793, written: 12`; `git status` shows exactly the twelve crystal models modified |
| `:neoforge:runData` (second) | BUILD SUCCESSFUL in 5m 54s; `HashCache … old count: 50792, new count: 50793, written: 0` |
| `node qa/derive-visual-families.js --check` | `fresh: manifest matches the deterministic derivation` |
| `:neoforge:test --tests "*NetherCrystalOreAssetsTest" --tests "*VisualFamiliesManifestTest" --tests "*GeneratedTextureReferenceIntegrityTest"` | BUILD SUCCESSFUL in 1m 8s; 2 + 6 + 1 = 9 tests, 0 failures / 0 errors |

### Full gate (commit `c8d3df775`)

`./gradlew test build :migration-tools:verifyGeneratedArtifacts --no-daemon --offline` (Gradle 9.2.1 wrapper
main on JDK 21, `GRADLE_USER_HOME=.gradle-cache`): **BUILD SUCCESSFUL in 12m 24s**, 61 actionable tasks
(11 executed, 50 up-to-date).

- `:neoforge:test` 598 suites / 3,105 tests, 0 failures / 0 errors (`NetherCrystalOreAssetsTest` 2/2);
  `:core:test` 512 / 2,980; `:migration-tools:test` 136 / 450; `:localization-tools:test` 2 / 3 — all 0 failures / 0 errors.
- `:neoforge:validateLocales` passed; `verifyPackagedData: 9610 packaged loot tables match the declared sources.`;
  `verifyPxl: 4877 committed artifact(s) are pixel-identical to a fresh compile of their .pxl sources.`;
  `:migration-tools:verifyGeneratedArtifacts` UP-TO-DATE.
- `python tools/docs/check_markdown_links.py`: 105 live markdown files, 0 broken, 4 pre-existing accepted-baseline stale plain references; `python -m unittest discover -s tools/github -p "test_*.py"`: 23 tests OK.

## Test reachability

- `StarterBlockStateProvider`'s crystal loop in `catalogStandaloneBlocks()`/`registerBlockStates` (changed
  texture expression): covered by `NetherCrystalOreAssetsTest.allTwelveCrystalBlocksUseTheirImportedLegacyIconsets`
  for every material (blockstate model reference, `cube_all` `all` texture, no amethyst/stone placeholder,
  item parent, packaged PNG) and `NetherCrystalOreAssetsTest.crystalIconsetsRemainByteIdenticalToPinnedLegacy`
  (asserts the `legacy-reference` checkout HEAD equals pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`, then compares the twelve PNGs; skipped by assumption only when the read-only checkout is absent). `GeneratedTextureReferenceIntegrityTest` and `VisualFamiliesManifestTest` also pass.

## CodeRabbit review finding on PR #966 (addressed)

CodeRabbit's one Minor finding was valid: the byte-identity test checked only that `legacy-reference/src`
existed and did not verify the checkout was at the pinned commit. The test now resolves the submodule's
`HEAD` (git directory or `gitdir:` pointer, ref or packed-ref form) and asserts it equals
`3703e40308c8c030763fd6297dea8b210d2a77b1` before comparing any PNG bytes. No asset or production change.

## Duplication

No structural clone; no new production class (one line expression changed in an existing provider loop).
New test file `NetherCrystalOreAssetsTest`.

## Risks / TODO

- Presentation-only; D107's worldgen, drops, XP, IDs and serialization are unchanged.
- Twelve iconsets were already covered by the P12-H02 iconset provenance row; no new import or PXL target.
- Remaining B10 placeholders untouched: other `cube_all` standalone placeholders (e.g. `bars_*`, `beam_*`,
  `log_*`, `planks*`, `leaves*`, `spikes_*`, `crystalores`, `rockores`, `vanillaores_a`), transport shells
  (1,036 blockstates), 13 `form_*` under `models/block`, 528 `iron_pickaxe` item placeholders, and
  `potion_arrow`'s declared vanilla placeholder. Visual families remain 8/12 captured (4 withdrawn).
  `StarterTranslations` (#393) untouched.

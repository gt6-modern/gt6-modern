# B10 remaining-placeholder disposition (2026-12-29, D217)

## Task

B10 — public material presentation (placeholder sweep ruling). Stage branch
`agent/captain/b10-placeholder-disposition-20261229`, base `main` `41be0c869`. Decision
**D217**. Not a B10 completion claim.

## Problem

B10 acceptance requires that existing content no longer has *undeclared* placeholders.
D201–D215 fixed the importable/wireable groups found so far, but a complete re-inventory of the
generated surface still found vanilla-textured artifacts without a declaration. Issue #416's
latest comment only covered the machine catalogue rows; it explicitly did not enumerate the rest
of the generated resources.

## Method

Scanned `neoforge/src/generated/resources/assets/gt6modern/models/` on the D216/D217 main tree:

1. **block**: `models/block/**/*.json` with `parent == "minecraft:block/cube_all"` and
   `textures.all` starting `minecraft:block/` — a whole-model placeholder. Vanilla host layers
   inside multi-element ore models (for example the stone/deepslate host under an overlay) and
   intentional vanilla portal textures (`machine/portal/*`: `nether_portal`,
   `end_portal_frame_top`) are **not** whole-model placeholders and are excluded.
2. **transport_shell**: `models/block/transport/_shell/*.json` element models referencing a
   vanilla block texture (`minecraft:block/iron_block`) — the shared neutral shells.
3. **item**: `models/item/**/*.json` whose every `textures` value starts `minecraft:item/` —
   a whole vanilla item icon. Mixed-mod-layer items (keys, arrows, prospector, covers) are not
   placeholders and are excluded.

Every matching artifact is listed in `docs/evidence/data/B10-PLACEHOLDER-DISPOSITION.tsv`
(columns `kind`, `path`, `texture`, `group`, `disposition`, `reason`).

## Census

| Kind | Count | Dispositions |
| --- | --- | --- |
| block | 83 | 4 by-design, 52 metadata-carrier, 13 material-custom-geometry, 1 deferred-variants, 13 generic-form-carrier |
| transport_shell | 98 models | transport-neutral-shell — referenced by 1,036 of 1,096 transport blockstates; the other 60 use iconset shells |
| item | 1,323 | 1,243 item-deferred-standalone (1,122 DEFERRED_RECIPE + 121 HIDDEN), 54 generic-form-carrier, 26 declared-placeholder |
| **total** | **1,504** | |

### Block groups

- `by-design` (4): `bedrock_ore`, `bedrock_small_ore`, `fluid_spring_uninitialized`,
  `gt_liquid_body` — the vanilla bedrock/water texture is the carrier's intentional host look.
- `metadata-carrier` (52): one modern registration carries a legacy multi-metadata family, so
  no single texture applies — timber `beam_*`/`log_*`/`planks*` (28), `leaves`/`leaves_cd`/
  `sapling`/`sapling_cd` (4), aggregate ore blocks `crystalores`/`rockores`/`vanillaores_a` (3),
  `flower_a`/`flower_b` (2), `diggable`/`sands`/`paths`/`lilypad_glowtus`/`longdistwire_01` (5),
  legacy fluid blocks `fluid_*` (6), `ocean`/`river`/`river_adv`/`swamp` (4).
- `material-custom-geometry` (13, #416 class): `bars_adamantium/brass/steel/titanium/
  tungstensteel/wood` (6), `spikes_fancy/metal/sharp/steel/super` (5),
  `prismarine_dark`/`prismarine_light` (2). Legacy renders these from `material.getTextureSmooth()`
  with custom geometry; there is no static iconset to import.
- `deferred-variants` (1): `rail_road` — two legacy variants (`RAIL_ROAD_STRIPE` /
  `RAIL_ROAD_REFLECTOR`) share one modern registration; the census already says `deferred`.
- `generic-form-carrier` (13): `form_beam`/`form_log`/`form_ore`/`form_oreberry`/`form_orebush`/
  `form_pane_glass`/`form_plank`/`form_rock`/`form_slab`/`form_stained_clay`/`form_stair`/
  `form_tree_leaves`/`form_tree_sapling` — material-less generic form blocks; material form
  blocks are generated per material, these carriers have no unique texture.

### Item groups

- `item-deferred-standalone` (1,243, 94%): catalog `standaloneItems` rows whose obtainability is
  `DEFERRED_RECIPE` (1,122) or `HIDDEN` (121) — they are not survival delivery targets under
  #497 until recipes/catalog migration land. Their provisional icons come from
  `StarterItemModelProvider.standaloneTexture` (`iron_pickaxe`, `bread`, `book`, `glass_bottle`,
  `bucket`, `iron_nugget`, `leather_*` armor). Breakdown by catalog family: RANDOM_TOOL 412,
  TECH_COMPONENT 320, FOOD 266, TOOL 67, BOTTLE 66, CAN 57, BOOK 31, ARMOR 24.
- `generic-form-carrier` (54): material-less generic `form_tool*`/`form_arrow*`/`form_bullet*`
  (49, `iron_pickaxe` placeholder) and `form_armor` (5, `iron_chestplate`); material tool/armor
  form items are generated per material.
- `declared-placeholder` (26): the 24 `bumble_*`/`comb_*` honeycomb placeholders explicitly
  declared in `StarterItemModelProvider` (P12-G08 S2; legacy per-variant art follow-up),
  `selector_tag` (comparator placeholder), and `potion_arrow` (spectral-arrow placeholder per
  D202; legacy tipped arrows were per-material metadata).

### Transport neutral shells

`TransportShellAssetsProvider` header declares the design: entries without an imported iconset
share a neutral `minecraft:block/iron_block` shell per diameter (98 models) to keep 1,096
transport blocks to a few dozen models; the iconset families (axle/wire) use the imported tinted
shells. 1,036 blockstates reference the neutral shells, 60 use iconset shells.

## Guard

`neoforge/src/test/java/org/gt6modern/neoforge/data/B10PlaceholderDispositionTest.java`
(2 tests / 18 assertion calls):

- `everyRemainingVanillaPlaceholderIsDeclaredWithADisposition` scans the three placeholder
  classes in the generated resources, requires exact ledger coverage (no missing, no stale
  rows), validates the kind per row and pins 1,504 scanned artifacts.
- `dispositionsReasonsAndCountsAreComplete` validates the 6-column schema, `minecraft:` texture
  form, non-blank groups, disposition vocabulary, substantive reason length (>= 20) and pins
  the per-kind counts (block 83, item 1,323, transport_shell 98) and per-disposition counts.

Targeted `:neoforge:test --tests "*B10PlaceholderDispositionTest"`: 2/2 pass.
(The test initially had a field-index mismatch and a missing JUnit import; both were fixed
before the passing run.)

## Impact

- No production code, resource, generated artifact, manifest or registry change.
- New evidence data `docs/evidence/data/B10-PLACEHOLDER-DISPOSITION.tsv` (1,504 rows + 3
  header lines); new test; docs.

## Test reachability

- `B10PlaceholderDispositionTest.everyRemainingVanillaPlaceholderIsDeclaredWithADisposition`
  and `.dispositionsReasonsAndCountsAreComplete` cover the ledger policy and the generated
  placeholder surface. No production class is added or changed.

## Duplication / size

None; the test is 203 lines. No production class exceeds 800 lines.

## Risks / TODO

- The 1,504 placeholders remain declared technical debt: metadata carriers need per-variant
  registrations, material-smooth/custom-geometry groups need material-tinted models, generic
  form carriers need a form-shape presentation ruling, and deferred standalone items wait for
  catalog/recipe migration. Fixing any of them must update the ledger (the guard fails on stale
  rows).
- Full gate `test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in
  13m 33s, 61 actionable tasks; `:neoforge:test` 615 suites / 3,175 tests, 0 failures / 0 errors
  (including `B10PlaceholderDispositionTest` 2/2); `:core:test` 514 / 2,986;
  `:migration-tools:test` 153 / 467; `:localization-tools:test` 2 / 3; `:neoforge:verifyPxl`
  4,877 committed artifacts pixel-identical; `:migration-tools:verifyGeneratedArtifacts` passed.
- Remaining B10: D216 merge + locale/reload evidence, #393 phase 2 / closeout.

# B10 remaining-placeholder disposition (2026-12-29, D217)

## Task

B10 — public material presentation (placeholder sweep ruling). Stage branch
`agent/captain/b10-placeholder-disposition-20261229`, base `main` `cc95b2a1a`; **merged to main
as `6e5b0ec50` via PR #1053** (squash). Decision **D217**. Not a B10 completion claim.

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

### Intentional exclusions from the ledger (111 block models)

The three scanned classes deliberately exclude 111 other generated block models whose every
texture is `minecraft:block/*` but which are not placeholders — their vanilla texture is the
intended presentation:

- **60 material-tinted stone-host models** (`StaticMaterialModelProvider.stoneModel`): a full-cube
  `minecraft:block/block` element using the vanilla stone/deepslate host under the material colour
  (`neoforge_data.color`), e.g. `andesite`, `cobble_*`, `deepslate_*`, `mossy_*`. The vanilla
  host is the tint base by design (D185).
- **16 named-pipe models** (`TransportConnectionModelProvider`): `brass_item_pipe*` using
  `yellow_terracotta` and `bronze_fluid_pipe*` using plain `cut_copper` (no tint) — census
  `P12-H02-B3-VANILLA-CENSUS.tsv` L33–L48 `by-design` (T085).
- **10 `nether_rock_indicator_*` and 4 `surface_rock_*`** — census L1594–L1603 `by-design`: the
  vanilla texture is the semantic (no legacy CC0 counterpart exists in the pinned iconsets).
- **3 `fluid_spring_indicator_grass_*`** — census L71–L73 `by-design`: shared fluid fallback
  infrastructure (dirt/grass/sandstone indicator, not a missing iconset).
- **18 `machine/portal/*` models** — intentional `nether_portal` (and
  `end_portal_frame_top`/`nether_portal`) textures for the animated portals.

None of these are whole-model `cube_all` placeholders or transport neutral shells; they are
excluded from the 1,504-row ledger by rule and recorded here so the boundary of the
"no undeclared placeholder" claim is auditable.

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

- `item-deferred-standalone` (1,243, 94%): of the 1,397 standalone catalog items (`DEFERRED_RECIPE`
  1,263 + `HIDDEN` 134), these are the 1,243 whose generated model is all-vanilla:
  `DEFERRED_RECIPE` 1,122 + `HIDDEN` 121 among the placeholder-model subset. They are not survival
  delivery targets under #497 until recipes/catalog migration land. Their provisional icons come
  from `StarterItemModelProvider.standaloneTexture` (`iron_pickaxe`, `bread`, `book`,
  `glass_bottle`, `bucket`, `iron_nugget`, `leather_*` armor). The other 154 standalone items use
  non-placeholder models (152 fixed-container `BOTTLE` items with mod shape textures from
  `FluidContainerIconProvider` + 2 real-icon `TECH_COMPONENT` items 1001/1020) and are not
  placeholders. Placeholder-model breakdown by catalog family: RANDOM_TOOL 412, TECH_COMPONENT
  320, FOOD 266, TOOL 67, BOTTLE 66, CAN 57, BOOK 31, ARMOR 24.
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
(2 tests / 22 assertion calls):

- `everyRemainingVanillaPlaceholderIsDeclaredWithADisposition` scans the three placeholder
  classes in the generated resources, requires exact ledger coverage (no missing, no stale
  rows), rejects shell/item models that mix distinct vanilla texture values, validates the kind
  **and the actual vanilla texture reference** for every row and pins 1,504 scanned artifacts.
- `dispositionsReasonsAndCountsAreComplete` validates the 6-column schema, `minecraft:` texture
  form, non-blank groups, disposition vocabulary, a **kind → allowed-disposition** map (so a
  disposition cannot be moved to an unrelated kind while preserving marginal counts), substantive
  reason length (>= 20) and pins the per-kind counts (block 83, item 1,323, transport_shell 98)
  and per-disposition counts.

`neoforge/build.gradle` (test task) declares `docs/evidence/data/B10-PLACEHOLDER-DISPOSITION.tsv`
and `neoforge/src/generated/resources/assets/gt6modern/models` as inputs, so editing only the
ledger or a model invalidates the test task instead of leaving it UP-TO-DATE. The test resolves
the repository from the existing `gt6modern.repoRoot` system property (falling back to walking up
from `user.dir`).

Targeted `:neoforge:test --tests "*B10PlaceholderDispositionTest"`: 2/2 pass (22 assertion
calls). The test initially had a field-index mismatch and a missing JUnit import; both were fixed
before the passing run.

## Impact

- No production code, resource, generated artifact, manifest or registry change.
- New evidence data `docs/evidence/data/B10-PLACEHOLDER-DISPOSITION.tsv` (1,504 rows + 3
  header lines); new test; `neoforge/build.gradle` test-task inputs; docs.

## Test reachability

- `B10PlaceholderDispositionTest.everyRemainingVanillaPlaceholderIsDeclaredWithADisposition`
  and `.dispositionsReasonsAndCountsAreComplete` cover the ledger policy and the generated
  placeholder surface. No production class is added or changed.

## Duplication / size

None; the test is 230 lines. No production class exceeds 800 lines.

## Risks / TODO

- The 1,504 placeholders remain declared technical debt: metadata carriers need per-variant
  registrations, material-smooth/custom-geometry groups need material-tinted models, generic
  form carriers need a form-shape presentation ruling, and deferred standalone items wait for
  catalog/recipe migration. Fixing any of them must update the ledger (the guard fails on stale
  rows).
- Full gate `test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in
  13m 33s at the first review state, and BUILD SUCCESSFUL in 13m 27s on the final review-fixed
  tree. Final counts: `:neoforge:test` 615 suites / 3,175 tests, 0 failures / 0 errors
  (including `B10PlaceholderDispositionTest` 2/2); `:core:test` 514 / 2,986;
  `:migration-tools:test` 153 / 467; `:localization-tools:test` 2 / 3; `:neoforge:verifyPxl`
  4,877 committed artifacts pixel-identical; `:migration-tools:verifyGeneratedArtifacts` passed.
- Remaining B10: #393 phase 2 (TSV data-source externalisation, deferred to an independent evaluation by the maintainer comment on the issue) / final closeout. D216 is merged (`bf45b0e38`) and its official locale/reload evidence is committed on main (`cc95b2a1a`).

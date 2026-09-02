# T128-RCP-SRC-TEMPORARY implementer report

## Scope and baseline

- Branch: `agent/codex-sol/t128-recipes-temporary`
- Base: `e5626cbcff5089bc4ca455cde178b4c2a0c1f8c1`
- Legacy pin: `3703e40308c8c030763fd6297dea8b210d2a77b1`
- Exclusive source path: `src/main/java/gregtech/loaders/c/Loader_Recipes_Temporary.java`
- Exact pinned inventory: 90 recipe source-entry keys

No CLAIMS row, foreign source path, external resolution batch 012-016, reviewed-content
batch, global decision, or runtime recipe implementation is changed by this task.

## Classification and ledger ruling

| Classification | Count | Coverage state | Reason |
|---|---:|---|---|
| Pure optional-mod compatibility | 76 | `PHASE_13_COMPAT` | Each row is reachable only under an exact `MD.<mod>.mLoaded` gate and depends on that foreign mod's item identity; no independent GT6-owned clean-install recipe is hidden. |
| GT6-owned provisional, Graphite Extruder | 2 | `UNREVIEWED` | Current main lacks an exact standalone, zero-count/non-consumed shape-template recipe input. |
| GT6-owned provisional, Coolant Injector | 12 | `UNREVIEWED` | Current main cannot encode item+fluid inputs to a fluid-only output with zero item outputs, and Injector is not an approved generalized map. |

The 76 terminal compatibility rows are the only objects admitted to resolution 021's
`entries` array. The remaining 14 rows are recorded only in the batch-local
`unresolvedAudit`, so blocker analysis does not falsely advance them to
`PARTIALLY_MIGRATED`. This batch introduces no `MIGRATED`, no
`PARTIALLY_MIGRATED`, and no `INTENTIONAL_DROP` ruling.

Optional-gate breakdown: HEX 2, HOWL 2, HEE 8, TE_DRILLS 3, MO 3, NeLi 32,
NePl 10, PFAA 9, RH 7 (total 76).

## Exact current-main blockers

### Graphite Extruder: pinned lines 54-55

The Graphite dust, stick, and long-stick forms exist, as do the standalone item
identities `Extruder Shape (Rod)` and `Extruder Shape (Long Rod)`. That catalog
presence is not runtime recipe coverage: `RecipeItemInput` accepts only a
`MaterialFormVariant`, so the exact standalone shape item cannot be identified as
the legacy zero-count present-but-not-consumed template input. Resolution requires
an exact standalone-item input model plus reviewed/datagen codec support and tests
of template matching and non-consumption.

### Coolant Injector: pinned lines 64-75

The Lapis/Lazurite/Sodalite dust identities and the relevant coolant/distilled
water/spectral-dew/mineral-water fluid identities exist; legacy water also has a
modern alias to `minecraft:water`. Those identities do not implement the recipes.
`ProcessingRecipe` rejects an empty item-output list, while the legacy Injector
rows have item+fluid inputs and only a fluid output. The reviewed generalized-map
allowlist contains only Autoclave and Coke Oven, not Injector. Resolution requires
an exact fluid-only output shape in the runtime model/codec, explicit Injector
admission, and matching/conservation tests.

## Candidate validation

- Static JSON/source-key check: 90 expected; 76 resolved; 14 unresolved audit;
  union 90; missing 0; extra 0; overlap 0; foreign source path 0; drops 0.
- Resolution-state check: all 76 `entries` are `PHASE_13_COMPAT`; all 14 audit
  records are `UNREVIEWED`.
- Generated-ledger delta: exactly 76 rows changed, all from this batch's `entries`;
  all became `PHASE_13_COMPAT` with review source `t128-recipes-temporary`; the 14
  audited GT6-owned keys remained `UNREVIEWED`.
- Generated summary: terminal 4,180 -> 4,256; unreviewed 21,940 -> 21,864;
  recipe terminal 0 -> 76; recipe unreviewed 1,460 -> 1,384; partial unchanged at
  2,999 globally / 1,709 recipes; no migrated or drop increase.
- `:migration-tools:test --tests org.gt6modern.tools.migration.TemporaryRecipeResolutionLedgerTest`
  plus `:migration-tools:verifySemanticCoverage`: passed (`BUILD SUCCESSFUL`, four
  focused tests, semantic digest
  `31978ea31f2819605046659b266563e5956264dc8becaabdd2a4da9238a05c8e`).
- A second standalone `:migration-tools:generateSemanticCoverage` passed with the
  same semantic digest; tracked ledger SHA-256 stayed
  `1b646a1df020777e2371a7c4a4aba943e36a3d40623244cd76e111a1ddee99a0`
  and summary SHA-256 stayed
  `760a108e1be8d24e12147eb37c95678851c33cf06ad81155ef78ebf7bf55123d`.
- `git diff --check`: passed.

The focused test `TemporaryRecipeResolutionLedgerTest` locks the exact 90-key
partition, the optional gates and their counts, the no-drop boundary, and the two
current-main representation blockers above.

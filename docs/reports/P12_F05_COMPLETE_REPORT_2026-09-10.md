# P12-F05 Food, Crops and Potions Migration Report

Date: 2026-09-10

Status: branch implementation and final b49 compatibility validation complete; PR #206 is OPEN and awaiting external review

## Task

P12-F05 migrates the complete owned processing behavior from the fixed GT6
legacy snapshot for:

- `Loader_Recipes_Food.java`
- `Loader_Recipes_Crops.java`
- `Loader_Recipes_Potions.java`

The source snapshot is commit `3703e40308c8c030763fd6297dea8b210d2a77b1`.
This report distinguishes direct recipe registrations, helper expansions and
native recipe edits; those sets must not be added together as if they shared
one denominator.

## Source accounting

The direct-registration census is closed with no unclassified gap.

| Loader | Direct registrations | Migrated | Explicit conditional deferral | Gap |
| --- | ---: | ---: | ---: | ---: |
| Potions | 352 | 348 | 4 | 0 |
| Food | 304 | 284 | 20 | 0 |
| Crops | 133 | 110 | 23 | 0 |
| **Total** | **789** | **742** | **47** | **0** |

The counts were produced from the three complete loader call inventories, not
from the number of modern catalog rules. One modern rule can preserve several
ordered legacy registrations, while a legacy helper can expand into several
runtime recipes.

### Explicit conditional deferrals

Deferred rows remain part of the denominator. They are not counted as migrated
and no synthetic carrier is created for them.

| Loader | Fixed legacy lines | Condition absent from the clean target |
| --- | --- | --- |
| Potions | 159, 274, 311, 402 | optional `FL.Poison` fluid |
| Food | 307, 309, 311, 394–397, 575, 647, 649, 655, 674–676, 679, 681, 684, 686, 689, 691 | optional hot-water, sludge, wine, Blood, slime or external-mod products; L575 has no registered `sap` fluid and the legacy Distillery rejects the insufficient-input remainder |
| Crops | 83, 86, 94, 97, 105, 108, 116, 119, 145, 148, 294, 295, 323, 324, 742, 881, 884, 895, 898, 907, 910, 918, 921 | absent IC2/HBM/HarvestCraft outputs or Canola fluid |

These are source-condition deferrals, not general “compatibility” escape
hatches. When the corresponding clean-install identity exists, the rule is
migrated and tested. Crops L310, for example, resolves to the existing machine
item `gt6modern:machine/placeable/32011`; F05 migrates its Loom output without
claiming Rope world behavior.

Food L536/L537 are migrated through their clean-install behavior: the 100 mB
honey fluid route is retained. The optional Forestry `FR_Propolis` solid output
is an external/Phase-13 integration that is absent from the clean target. That
absence is an output-level boundary inside those two registered source calls,
not two wholly deferred source calls, so both lines count as migrated while the
external propolis product itself remains deferred.

The added Crops L338 route registers the unconditional cropIvy Distillery
conversion (`potion_awkward` 750 mB → `potion_poison` 750 mB) alongside the
existing Squeezer/Juicer extraction, which is why Crops L338 moved from the
deferral list into the migrated count.

## Changed

- Added source-backed Food, Crops and Potions rule catalogs with stable IDs,
  provenance and source order.
- Added reviewed material, fluid and universal recipe batches and their real
  datagen path.
- Added the single Food processing domain to the existing shared reload and
  publication lifecycle.
- Added source tag bindings for vanilla Apple, Beef and Cod, the Wheat form
  snapshot and the owned canning/edible registrations.
- Added the Food native recipe domain through the existing native editor and
  sole publisher.
- Added actual Finish-event lookup for both crop-loader and item-loader food
  registrations while retaining first-source precedence and the existing
  player tracker.
- Reused the existing bale and complete machine-item registries. No duplicate
  recipe editor, reload hook, tag snapshot, food tracker or Rope item was added.

## Behavior preserved

The implementation retains source ordering, alias replay, predicate/exclusion
boundaries, reusable zero-count tools, selectors, energy families, duration,
chance and exact item/material/fluid quantities. The following edge cases are
explicitly locked:

- `MT.Chocolate.liquid(U4)` resolves to 250 mB of canonical molten chocolate;
- molten Gold 8U resolves to 8000 mB;
- the Hemp/Flax Loom recipes use selector 10;
- `ANY.FlourGrains` uses all eight members, including Rice;
- vanilla Beef/Pork/Chicken mortar quantities remain 2U;
- vanilla Cod/Salmon/Tropical Fish/Pufferfish mortar quantities are 2/2/2/1U;
- fish-oil extraction keeps its separate half-solid evaluation;
- ingredable qualification is branch-local preparation metadata and never an
  exact-match component;
- all 21 fixed automatic crop-data names suppress only the source fallbacks
  that require valid legacy item data;
- batch-018 currently contains 374 universal handler rows whose raw reviewed
  JSON `outputs` arrays are empty. The report does not claim generic universal
  output support beyond that source shape.

## Intentional differences

D137 preserves raw legacy registration quantities and durations rather than
the old constructor's batch optimization. This follows the existing modern
recipe identity model and avoids registering both optimized and unoptimized
representations. Nonpositive fluid normalization is still preserved: a source
crop call whose computed juice is negative can retain its valid solid wax
output after the invalid fluid side is removed.

Optional legacy integrations listed in the deferral table are not replaced by
invented vanilla or GT-owned identities.

Crops L772 (generic juice fallback) is not an intentional gameplay deviation.
The pinned source `gregapi/data/RM.java` L772-773 uses
`(aFluid.exists() ? aFluid : FL.Juice)`, and `FL.Juice_Date` is unregistered in
the clean legacy install exactly as its modern counterpart is absent, so the
generic `FL.Juice` fallback is the preserved source behavior. No `datejuice`
fluid is fabricated.

## Validation

Targeted validation completed before final integration:

- final direct-call batch: 15/15 GREEN;
- Food source tracker: 4/4 GREEN;
- native recipe/publication group: 14/14 GREEN;
- FormContent and ReviewedContent: generate twice with stable hashes, then both
  verification tasks GREEN;
- runData: stable second pass with zero writes;
- Loom selector 10 to machine item 32011: exact domain unit 1/1 GREEN;
- actual vanilla Apple and Beef Finish consumption: 2/2 GREEN.

The first complete-suite run intentionally remained a RED gate. Its independent
failure classification produced focused corrections for full generated
aggregates, cryomixer naming, universal selector progression inputs, exact
native water decoding, complete registry unions, generated assets/translations
and state ownership. After those corrections, focused core was 25/25 GREEN and
focused migration was 19/19 GREEN. The final NeoForge source facts are locked
to:

- exactly 130 generated translation additions: 126 canned-food keys and four
  wood-slab keys;
- eight exact random generator-module IDs owned as stateless standalone items;
- four exact wood-slab item IDs owned as stateless blocks.

Earlier acceptance on the then-current main
`a928707a95759ccc920cb4a4188ea5c9de94cc7b` is GREEN:

- exact 11-layer assembly passed hash and environment preflight;
- both formal generators ran twice with no output-hash difference, and both
  formal verification tasks passed;
- runData ran twice (`written: 43890` then `written: 0`) with no generated-tree
  hash difference;
- canonical visual derivation/check passed with 9 families, 9,125 blocks and
  zero skipped entries;
- the fresh full test pass produced 521 suites / 1,805 tests / 0 failures /
  0 errors / 0 skipped;
- after the full pass exposed a byte-level schema disagreement between the
  offline reviewed emitter and runtime datagen, the two producers were unified:
  five states (formal round 1, formal round 2, runData round 1, runData round 2
  and formal-after-runData) produced the same complete universal-resource hash
  `a9cb37a79185c2dfc91ce8ca0feb7d9228c87a0279d546f4c1385bbaed1174d1`;
- affected generator/serialization tests passed, final reviewed verification
  digest was `04c42a61916940304054f7e796cccc3edbf345f9c31210c79154fcc50be8fb3e`,
  and final `build -x test` passed with 39/39 actionable tasks executed.

The cache-free tested delta relative to a928 contains 772 added paths, 63
modified paths and zero deleted paths. Evidence archive SHA256 is
`cd99a1921b22f49f73309dbc521997440e671758aa9d14f724088f731e85f3f5`;
the tested delta archive SHA256 is
`fd263cf26e2ed504929bda53c19b7db0f4b9d1ff2d850c250e5130ba396f40ac`.

PR #206 was then reconciled with current main
`b49cb677673793330f4e91162577c057d175e1e9`, preserving both the F05 branch
and H02 visual consolidation. The reconciled candidate passed canonical visual
derive/check, both formal generators twice with stable outputs, both formal
verification tasks, runData twice with a zero-write second pass, and the
official material-rule-source generator twice with a zero-write second pass.
Fresh validation produced 526 suites / 1,824 tests / 0 failures / 0 errors /
0 skipped, followed by a successful full build with 55/55 actionable tasks
executed. The two actual vanilla Apple/Beef GameTests passed 2/2; the separate
Loom selector 10 domain unit passed 1/1. Before the Sluice restoration, the delta relative to b49 had
772 added paths, 62 modified paths and zero deleted paths; its generated-path
inventory contains 679 paths.

The final generated-tree review found that earlier upstream merges had retained
the single-water Sluice implementation while deleting its generated recipes.
This follow-up restores the already reviewed four-water behavior from PR #202,
limited to three source/test files and 64 generated recipes. The fixed legacy
reference is `Loader_Recipes_Ores.java` L417-420 and `FL.java` L689.
The unchanged affected core suite first reproduced three failures in 21 tests,
then passed after the restoration. The affected NeoForge serialization and
generated-resource tests passed, followed by `build -x test` with 40/40 tasks
executed. Both final runData rounds produced identical 44,005-path hash
inventories; the second wrote and removed zero files. All 16 obsolete IDs are
absent and all 64 water-qualified IDs are present. Canonical visual verification
remained successful. The earlier 1,824-test full pass is retained as baseline
evidence; it was not rerun after this bounded restoration.

The final publication delta relative to b49 is 836 added paths, 65 modified
paths and zero deleted paths; 743 paths are generated resources. The Sluice
validation archive SHA256 is
`749a0bcb71b6db4152a0cab5ac52a786f2643fdd2fc353303a7ed9f66d1ee193`.

### Review follow-up (2026-09-11)

Scoped corrections were made against the external review. The new Food unit
suite first ran RED at 8 tests / 4 failures (three tag-binding assertions plus
the missing Crops L338 cropIvy Distillery route); after the two production
fixes, focused `:core:test --tests *Food*` is GREEN and `runData` is GREEN. The
`runData` generated tree was diffed against the original `b4079dc5` output and
differs only in four raw-food tag JSON files.

The new `FoodMachineTickGameTests` machine-tick test reproduced RED on the live
seam (the mixer rejected the rice input) and the same test is GREEN after the
one-call seam fix, completing with an exact output of `gt6modern:ricewater`
250 mB.

The full test build passed after supplying the server's existing Node toolchain
on the process PATH (nothing installed): BUILD SUCCESSFUL, 55 tasks (26
executed, 29 up-to-date), with all `verify` gates passing. This is a full test
build result only; it does not assert that the entire GameTest suite or manual
in-game acceptance has passed. Root will update PR #206 with these changes and
will not merge.

## Review

Root GPT-6 independently reviewed the original Native11 implementation, the
remaining native/publication increment, the complete Food source tracker, the
closed seed/bale and Food rule groups, the final direct-call corrections and
the full-fix source delta. Closed reviews reported no Critical or Important
finding. The last review corrections required the raw batch-018 output-shape
assertion and exact four wood-slab state owners; both were included in the final
test-only follow-up and passed as part of the a928 full suite.

## Legacy references

The fixed source is `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.
The three loader paths are `src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java`,
`Loader_Recipes_Crops.java` and `Loader_Recipes_Potions.java` in that same directory.
The source-accounting tables above retain the exact conditional line ranges.

## Documentation updated

- This completion report records the full package, source accounting and final b49 validation.
- `docs/DECISIONS.md` retains both upstream decisions and F05 decision D137.
- Existing upstream parity documentation is preserved; this PR does not claim completion on main.

## Risks / TODO

The publication base first advanced to
`53ec4335e5eefd5a348f3579dbf4b8c7e6f39d9a` without Java changes. Publication
prep preserved the exact 53ec decision bytes, prepended only D137, retained its
`docs/PARITY_MATRIX.md` update and all 16 old sluice-recipe deletions. Main then
advanced to b49 through H02 visual consolidation. The final three-way candidate
preserves both sides and restores the lost four-water Sluice source described
above; generated assets come from the formal generators and
canonical visual derivation rather than manual conflict selection. Root owns
publication and PR #206 remains unmerged.
Submit the frozen A/M/D delta and this report for root's final review. Do not
self-merge.

No local Gradle run, new validation container, stage, commit, push or PR was
performed while preparing this report.

## Next task

External review of PR #206. Do not self-merge or start another capability package.

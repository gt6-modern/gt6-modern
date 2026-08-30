# T128-RCP-SRC-OREDICT implementer report

## Status

LOCAL_VALIDATION_PASSED; ready for controller publication review.

## Task

- Batch: `T128-RCP-SRC-OREDICT`
- Branch: `agent/codex-sol/t128-recipes-oredict`
- Base: `e5626cbcff5089bc4ca455cde178b4c2a0c1f8c1`
- Exclusive source domain:
  `src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java`

## Changed

- Added a deterministic generator for the 74 pinned T120 recipe keys in the
  OreDict loader.
- Added the generated source-domain audit, which partitions every key into 16
  listener rules and records the dynamic expansion boundary, guards and blockers.
- Added mutation-sensitive structural tests for the exact 74-key partition,
  recipe-catalog classifications, listener event inputs and fail-closed ledger state.
- Wired audit generation and verification into `tools:migration`; the verification
  task is part of `tools:migration:check`.

## Legacy references

- Pinned source:
  `legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_OreDict.java`
- Pinned commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`
- Pinned source SHA-256:
  `b56a2e24bff741edb1b029cccb00bf8ce9b5a7c194110723d20831b7ebef76c5`
- The source was verified against the shared batch-3 pinned checkout at
  `C:/Users/45928/.codex/gt6-modern-parallel-20260831-b3/01-vanilla/legacy-reference`.

## Behavior preserved

- The audit retains `aEvent.mStack` as the concrete input for each OreDict
  registration event; it does not rewrite listener calls as 74 static recipes.
- The 16 rules retain listener triggers, guard families, water-family loops,
  optional item/fluid branches, metadata/configuration lookups and multi-input
  `addRecipeX` boundaries.
- Listener order and duplicate registrations remain part of the declared parity
  boundary instead of being silently collapsed.

## Intentional differences

- No runtime recipe or rule DSL was added because current-main
  `ProcessingRecipe` item inputs and outputs only represent `MaterialFormVariant`,
  while this source domain requires arbitrary registered stack/tag identities and
  raw vanilla or optional-mod outputs.
- No resolution batch 023 was created. Blocker-only audit evidence is not a
  migrated slice, so all 74 keys remain `UNREVIEWED` with no `reviewSource`.
- The reserved reviewed-content batch `batch-012-oredict-rules` was not created;
  it is only valid after a future runtime/proven subset exists.

## Validation

- PASS: JDK 21 direct compilation of
  `OreDictRecipeRuleAuditGenerator.java` against cached Gson 2.11.0.
- PASS: direct generator execution and deterministic tracked-output verification.
- PASS: `:migration-tools:test --tests
  org.gt6modern.tools.migration.OreDictRecipeRuleAuditGeneratorTest
  :migration-tools:verifyOreDictRecipeRuleAudit
  :migration-tools:verifySemanticCoverage --no-daemon --max-workers=8`
  (5 tasks; focused tests and both generated-artifact gates passed).
- PASS: the focused write-path test proves semantic coverage ledger and summary
  bytes are identical before and after audit generation.
- PASS: `:migration-tools:check --no-daemon --max-workers=8`
  (15 tasks; all migration-tool tests and catalog/ledger verifiers passed).
- PASS: static JSON assertions: 74 unique source keys, 16 listener rules, 70
  catalog calls, 63 `dynamic-argument`, 7 `loop-context`, 4 non-extracted
  `addRecipeX`, 0 runtime/ready keys and 74 `UNREVIEWED`/`BLOCKED_NO_PARITY`.
- PASS: `git diff --check`.

## Documentation updated

- Added this batch-local report and the generated audit.
- `CLAIMS.md`, `PORTING_PLAN.md`, decision records, provenance mappings and the
  semantic coverage ledger were intentionally unchanged because this batch proves
  no runtime or terminal migration claim.

## Risks/TODO

- A future implementation needs a canonical item/tag identity representation for
  recipe inputs and outputs, an OreDict listener/rule DSL, and expansion-parity
  fixtures covering listener order, duplicate registrations and all guarded branches.
- Water-family expansion, optional-mod outputs, `ST.array` multi-input extraction,
  WoodDictionary exclusions, configuration branches and metadata/crafting-result
  lookups remain explicit blockers.
- Validation is local to the assigned worktree; no runtime recipe behavior exists
  in this audit-only batch to exercise in NeoForge.

## Workflow compliance

- Scope: only the assigned source-domain audit, its batch-local test/report and
  `tools:migration` task wiring changed.
- Legacy boundary: the pinned source was read and hashed; no legacy checkout was edited.
- Ledger gate: no blocker-only `PARTIALLY_MIGRATED` or terminal status was emitted.
- External batch boundary: reviewed batches 012-016 and unrelated source paths were
  not modified.
- Publication boundary: branch publication follows controller direction; no PR is
  created by this writer before that handoff.

## Deviations and improvements

- Deviation: there is no ready runtime subset to implement; the audit records why
  instead of inventing a static expansion or an empty resolution batch.
- Improvement: extend the recipe model and D086 parity harness first, then consume
  this exact rule partition as the input to a future `batch-012-oredict-rules` slice.

## Next task

Review the published branch, then follow the controller-owned Draft-PR/close and
cross-author overlap procedure without merging.

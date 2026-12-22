# B00 review GameTest residual triage — 2026-10-03

## Evidence and source binding

The new [18-ID TSV](data/B00-REVIEW-GAMETEST-TRIAGE-2026-10-03.tsv) preserves the complete historical failure union, classifications, confidence and package owners, and records exact messages and console line numbers from both review captures. The [original three-run triage](data/B00-GAMETEST-CANDIDATE-2026-10-03.tsv) remains unchanged. Classification on a currently passing row is retained historical context, not a repair claim.

- Review run 1: 489 unique cases, 476 passed, 13 failed; complete, exit 1, no capture errors or timeout.
- Review run 2: 489 unique cases, 475 passed, 14 failed; complete, exit 1, no capture errors or timeout.
- All 10 added review cases passed in both runs. Every failing ID in both runs belongs to the historical 18-ID union.
- Run 1 residual classification: 1 product, 8 test/fixture, 4 environment/precondition. Run 2 adds one provisionally environment-classified, unresolved igniter lifecycle failure. These labels do not waive any failure gate.

Raw evidence is archived in [run 1](data/B00-REVIEW-2026-10-03/run1/summary.json) and [run 2](data/B00-REVIEW-2026-10-03/run2/summary.json), including each summary's full console, discovery and native XML. Both raw summaries record reconstruction parent `24f4a0f5166c17ec64bfda1e109931d2345b8ff8`; neither raw metadata record has been rewritten. Raw blob and Git-tree checks verified that the frozen 185-file review manifest corresponds to source commit `89847a6b3ed81f5ab49f4b456ad06fbe5347afb6`, tree `27023e83b7a889fba77af36a993d43e7be5f5023`. Publication completed after the captures; [the completion report](B00-CODEX-REVIEW-FIXES-2026-10-03.md) binds the archive to the published source.

## Material observations

1. **Drill sampling remains red in both runs (B01).** The fresh fixture installs no covers. Although review changed the wrapper route, `MachineBlockEntity.java:365-418` returns the raw drill handlers for this no-cover fixture, because `SideAttachmentSet.java:145-147` returns `ALLOW_ALL`. Formation, fill, ten-run resource accounting and some ore/stone output assertions passed before `oreItems > 0` failed at `BedrockDrillGameTests.java:214-215`. Nine large floor cells produce 18 weighted entries (`BedrockDrillDeposit.java:144-146`); the live world RNG (`BedrockDrillRuntime.java:209-213`) selects within 128 (`BedrockDrillRunState.java:278-303`). Under independent uniform draws, all ten selectors can miss with probability `(110/128)^10`, about 22%, before byproduct substitution. This proves a reachable finite-sampling assertion flaw, not either recorded RNG sequence or the absence of another defect. The changed route has been traced; unchanged neighboring source alone is not an inherited-failure finding. B07 retains shared multiblock ownership.
2. **Ore diagnostic changed from count 2 to count 1 (B01).** Both review runs still fail the combined count/self-item assertion at `OverworldOreMiningGameTests.java:68-69`. At count 1, its wrong-item-identity branch necessarily remains true. `SmallOreDropModifier.java:61-86` emits material drops, and coordinate-seeded optional secondary dust (`SmallOreDrops.java:84-95`) supplies a reachable count-variation explanation. Actual drop stacks were not logged. No conservation repair is established.
3. **Igniter reappeared in run 2 (B02).** `ToolAutomaticLifecycleGameTests.saved():94`, called from the cooldown callback at line 55, found no block entity. Review run 1 passed; the same failure class occurred in historical run 1. Disappearance cause is unresolved. Its provisional environment label does not exclude product or fixture lifecycle defects.
4. **Passing history is preserved.** Brass compound, cold iron, powered cooler and solid-cover cases passed in both review runs. Brass/cold passes do not identify their earlier failing conjuncts or prove a production repair. The cooler uses the already corrected powered, correctly facing fixture. Igniter has a mixed pass/fail outcome.
5. **Other classifications remain source-limited.** The cfoam slab exception is a confirmed product fault at `LegacyColoredMaterialSlabBlock.java:94` (B10). Five fluid cases retain concrete fixture/host-policy mismatches (B04). Wood/freezer remains provisional (B02): the console confirms an empty item-output list, but not the selected recipe ID. Four natural-world/restart cases stop at explicit unmet preconditions (B01/B06).

## Comparators and scope

`review-compare-run1-vs-pr-head.json` remains RED: drill newly failed relative to historical run 3, and the ore message changed. Its `fixed_failures` field for brass/cold describes observed pass transitions only. `review-compare-run2-vs-run1.json` remains RED for the igniter reappearance, with no changed diagnostics after coordinate normalization, no missing IDs, and no other new failure. Historical union membership is not permission to replace either baseline.

Only this note and the new TSV were added for residual triage. No product/test code, raw capture, baseline gate or suppression was changed. No additional run was used to seek a green outcome. No next package is implemented here.

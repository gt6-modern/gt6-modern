# B01 dependency: acquired iron hand tools — 2026-10-27

Status: runtime-layout correction under validation; **native/restart/full gates and final review pending**. Scope #514
merged as `f040db376325bb58d12591cda2bf3c499cc0eb1c`, preserving #513. Dependency #511
advanced manufacturing merged as `4886a17fc2bb7d6ac3cc9e592651c49b83b28f5b`; this stage now targets main.
B00 remains complete; B01 and this bounded B02 dependency remain active.

## Source and implementation

Pinned legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.
`Loader_Tools.java` L306/307/324/349/350 defines iron screwdriver head and tool,
saw head and tool, and wirecutter. `Loader_OreProcessing.java` L164/165 supplies
one stick -> two bolts with a paid saw, then two bolts -> one screw with a paid
file. The provider preserves the nine existing recipes and adds these seven.
Screwdriver and saw use wooden handles; direct wirecutter uses iron as secondary
material. Source-shaped paths remain non-mirrored and consume real tools' wear.
No unsupported iron gem-plate alternative or new registry is added. The necessary
shared transaction correction is separately registered by #517 and described below.

## Acceptance boundaries and finite budget

The new native fixture explicitly supplies 130 cobblestone, 25 raw iron,
16 coal, eight oak logs and one flint, plus the existing tool-crafting table.
It crafts and places four actual furnaces, pays 32 cobblestone for them, and
processes 98 stone and 25 iron through ordinary server ticks (longest lane
6400 ticks). No direct furnace/runtime ticking or accelerated time is allowed.
Existing helpers additionally place ten log and six surface-rock fixtures;
these are **not naturally generated resources or complete survival acquisition**.
The paid chain spends fourteen anvils / 98 stone, creates seven plates and five
rods, and consumes all 25 iron ingots. Actual scrap drops remain in three paid
chests; no overflow deletion or seeded finished tools, heads, plates, rods,
bolts or screws is permitted.

The manufactured screwdriver and wirecutter then pay for the actual empty gas
laser recipe. Its circuit, cables, silver plates, stainless screw and glass
remain explicitly supplied advanced inputs. The fixture checks paid tool wear,
wrong material/components, missing/broken tools, mirror rejection, stale and
replayed TAKE requests, blocked cursor, and repeated empty-grid requests.

Lifecycle acceptance uses a separate declared raw persistence batch of 32 raw
iron and four coal in an already paid furnace. It waits for real partial output,
saves, removes the force ticket, verifies actual chunk absence and removed old
block entity, then exits without reacquiring it. A different JVM must restore
the saved raw/output total of 32 and the physically acquired partially worn
tools, finish through normal ticks, and craft exactly one emitter. Serialization
helpers alone do not count as independent restart.

## Method-level reachability

The modified production provider exceeds 200 lines; its full public-method
inventory is below. The two provider and three source-parity methods passed;
all native methods below remain pending, not PASS.

| Production method | Concrete test / exemption |
| --- | --- |
| `B02ToolManufacturingRecipeProvider(PackOutput)` | `B02ToolManufacturingRecipeProviderTest.generatesExactSourceBackedChainAndStableSecondRun` and `.sevenHandToolRecipesKeepSourcePatternsComponentsAndPaidBindings` instantiate it. |
| `B02ToolManufacturingRecipeProvider.run(CachedOutput)` | The same two methods generate and inspect the sixteen outputs, exact seven new patterns/components/bindings and unchanged nine prior outputs. Official generation twice must independently verify exactly seven new tracked recipes and zero second-run delta. |
| `B02ToolManufacturingRecipeProvider.getName()` | Explicit exemption: constant diagnostic label without gameplay behavior. Pure-provider registration/generation acceptance uses official datagen; no new registration hook is changed. |

Source-parity checks are separate from runtime consumption:
`B02HandToolSupplySourceParityTest.headsAndDirectCutterRetainLiteralPatternsAndSourceEligibility`,
`.boltAndScrewKeepSourceYieldAndPaidSawFileBindings`, and
`.assembledToolsRetainActualWoodHandleAndSourceCraftingWear` inspect pinned source
and generated JSON; they do not establish native execution.

Runtime consumers:
- `B02HandToolSupplyGameTests.rawInputsSmeltOnWorldTicksAndManufactureEmitterTools`
- `B02HandToolSupplyLifecycleGameTests.prepareAcquiredToolsAndRealFurnaceChunkEviction`
- `B02HandToolSupplyLifecycleGameTests.independentRestartFinishesRealFurnaceAndUsesAcquiredToolsOnce`

## Initial checkpoint verification (historical)

Only static source inspection and `git diff --check` have passed. Official
seven-recipe generation, focused tests, full test/build, all native methods,
independent code review and current-head CI are pending. The shared local JVM
lane currently belongs to #511 natural-bedrock acceptance; no second JVM was
started. Do not infer product readiness from the merged documentation scope.


## Focused validation and official generation — 2026-10-27 15:36 UTC

Initial compile exposed two ambiguous static `TEMPLATE` imports in the new
lifecycle fixture; both references were qualified to the intended class, with no
behavioral shortcut. Recompile and official `:neoforge:runData` passed in 1m11s.
The first generated delta was **exactly seven registered recipe JSON files**;
all 51,692 pre-existing generated files retained their hashes. A second official
run plus focused tests passed in 1m13s: **five tests, zero failures/errors/skips**
(two provider tests, three pinned-source tests); all **51,699 generated output
hashes were identical** and HashCache reported zero writes. Raw logs and receipts
are retained as `hand-tool-datagen-first-retry.log`,
`hand-tool-focused-second-datagen-retry.log`, and
`hand-tool-focused-generation-receipt.json` in the task workspace.

The first attempted combined command used the wrong Gradle project selector
`:tools:migration:test`; Gradle rejected it before tests, and the actual existing
`:migration-tools:test` selector was used for the successful run. No result from
the rejected command is counted. Full test/build, native ordinary-tick acceptance,
independent restart and code review remain pending. The local JVM lane returned
to #511 restart acceptance immediately after the focused run.

## Audit contract correction and real native blocker — 2026-10-27 16:28 UTC

Hosted run40533208269 on `35b3356502e9b51bd02e24727c22c265f5db341c`
completed 5157 tests with exactly one failure and zero errors/skips: the existing
ToolsCraftBAuditTest rejected the new screwdriver recipe. Core2220 and
NeoForge2570 passed; tools367 contained that failure. Review identified the same
P1. A seven-output/provider/count/generated-recipe audit found no other stale pin.

Scope #516 merged as `819e91f2f6daa9be990bc21689a54a142476332f` and its exact CLAIMS
blob was synchronized before editing the audit test. The renamed method
`ToolsCraftBAuditTest.modernIdentitiesRetainHistoricalAuditExceptThreeExactB02IronWoodTools`
retains the original exact Iron/Wood file JSON and independently specifies the
screwdriver L349 / saw L350 contracts. All other seven tools still require no
runtime recipes; all ten historical UNREVIEWED keys, catalog/source assertions
and audit counts remain unchanged. No generated JSON serves as its expected
oracle. Focused audit4 + hand-tool source-parity3 tests **PASS**, zero failures,
errors or skips, in11s (`hand-tool-audit-focused.log`). This is not a new full pass.

The first actual ordinary-tick native supply run **FAILED** at16:21:42 UTC with
`legal D177 TAKE rejected`; normal shutdown/exit0 does not turn it into PASS.
Saved table NBT shows the failure is the existing source iron-file-head recipe:
two actually acquired Iron plates in slots22/25 and unworn Flint knife in26.
Raw furnace processing, paid storage, stone/iron hammers, seven paid plates and
knife acquisition had succeeded. Evidence is retained in
`hand-tool-native/cases/supply-attempt1/supply/`, including result/console/RCON,
failure lectern and `post-failure-table.jsonl`.

Source diagnosis: `ToolCraftingTransaction` reconstructs effective trimmed inputs
at candidate matching, remainder evaluation and final validation. This loses
`SourceCraftingLayout`'s physical3x3/left1 metadata for the non-mirrored source
pattern `" P ", " Pk"`; the cropped2x2 candidate is correctly rejected by the
existing source-layout contract. Two independent source/NBT inspections agree.
Changing the pattern, adding filler, seeding a file or weakening TAKE is not a
fix. A narrow transaction/layout-regression scope must land before runtime edits.
Current product is therefore still **blocked**, with native/restart/full rerun
and final review outstanding. The audit-only correction does not fix that
runtime defect and does not close B01.

## Physical-layout correction — 2026-10-27 17:05 UTC

Scope #517 merged as `f4c353d0dbcd84962b0f24dd70a43242d6d5f770`; its exact CLAIMS
blob was synchronized before implementation. The three effective-input creation
sites in `ToolCraftingTransaction` now reconstruct the original physical 3x3
coordinates from the trimmed input's position before ordinary `CraftingInput`
creation. Supplier priority, trimmed remainder indices, earlier-remainder reuse,
preflight and atomic commit remain unchanged. No recipe/source pattern, matcher,
mixin, menu, resource port or storage algorithm changes are made.

A regression run with the old reconstruction reproduced three failures out of
eight tests: source-padded file head, legal vertical offset, and bottom-right
layout preservation. The source-forbidden horizontal/reflected negative and the
four existing `SourceCraftingRecipeTest` methods passed. Raw before-log:
`hand-tool-layout-before.log`. This is fail-before evidence, not a passing gate.

The native fixture acquires the existing padded `iron_file_head` with two actual
plates and the acquired Flint knife through the same revision-bearing real menu
transaction as the new recipes, checks exactly 100 knife wear, then assembles
its acquired head and wooden handle. Horizontal-left translation and mirror are
rejected without consumption; legal source pattern remains `" P ", " Pk"`.
The stale-request fixture removes and restores an actually occupied slot rather
than assuming the source pattern occupies its first slot. No finished file is
supplied and no furnace or crafting runtime is manually ticked.

### Strengthened transaction reachability (all public methods)

`ToolCraftingTransaction` exceeds 400 lines. Its complete public-method inventory:

| Method | Concrete coverage and boundary |
| --- | --- |
| `preview(ToolCraftingTableBlockEntity)` | `B02HandToolSupplyGameTests.rawInputsSmeltOnWorldTicksAndManufactureEmitterTools` and `B02HandToolSupplyLifecycleGameTests.prepareAcquiredToolsAndRealFurnaceChunkEviction` directly assert real file-head preview equals the actual registered recipe output through their `manufacture` → `tools` → `acquireFile` → `transaction` path. Native reruns pending; client/null-level early returns are not exercised by these server fixtures. |
| `craft(ToolCraftingTableBlockEntity, Player, ToolCraftingTableMenu)` | The same two native methods plus `B02HandToolSupplyLifecycleGameTests.independentRestartFinishesRealFurnaceAndUsesAcquiredToolsOnce` reach the actual method via revision-bearing `ToolCraftingTableMenu.clickMenuButton` → TAKE. They check paid tool wear, output/input conservation, stale/replayed requests and blocked cursor. Native reruns pending. Existing unrelated fluid/adjacent-handler branches are unchanged and are not newly covered by this stage. |

The extracted package-private `effectiveInput` is directly covered by
`ToolCraftingTransactionLayoutTest.effectiveSupplierRetainsPaddedFileHeadMould`,
`.reconstructionDoesNotTranslateOrReflectSourcePattern`,
`.sourcePermittedVerticalOffsetRemainsValid`, and
`.fullGridAndBottomRightInputsKeepTrimmedSlotOrder`. Their simple item stand-ins
isolate geometry; only the native methods exercise actual Iron/Flint identities,
paid wear and the registered recipe. They are not substitutes for native results.
No new production class, structural clone, or class exceeding 800 lines is added.

Pass-after focused validation: **10 tests, zero failures/errors/skips**, in36s
(`hand-tool-layout-after.log`): four new layout regressions, four existing
`SourceCraftingRecipeTest` methods, and two provider methods. The corrected native
fixture compiled in that same run. Before/after XML copies are retained outside
the repository. This does not replace the earlier audit4/source3 PASS, or the
still-pending latest-head hosted full build and actual native lifecycle gates.

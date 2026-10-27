# B01 dependency: acquired iron hand tools — 2026-10-27

Status: compiled and focused/generated checks passed; **native/full gates and review pending**. Scope #514
merged as `f040db376325bb58d12591cda2bf3c499cc0eb1c`, preserving #513. This stage
is stacked on #511 advanced manufacturing and must not merge ahead of it.
B00 remains complete; B01 and this bounded B02 dependency remain active.

## Source and implementation

Pinned legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.
`Loader_Tools.java` L306/307/324/349/350 defines iron screwdriver head and tool,
saw head and tool, and wirecutter. `Loader_OreProcessing.java` L164/165 supplies
one stick -> two bolts with a paid saw, then two bolts -> one screw with a paid
file. The provider preserves the nine existing recipes and adds these seven.
Screwdriver and saw use wooden handles; direct wirecutter uses iron as secondary
material. Source-shaped paths remain non-mirrored and consume real tools' wear.
No unsupported iron gem-plate alternative, new registry or runtime is added.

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

## Current verification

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

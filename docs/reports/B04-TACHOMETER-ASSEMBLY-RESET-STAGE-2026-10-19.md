# B04 Tachometer source assembly and reset

## Task

B04 — storage, transport and automatic control; source assembly/reset functional stage registered by #476. Base: `0b0357b08957ee387835a5bde7915fb445787777`. This is not B04 completion or the sensor's complete survival acquisition chain.

## Changed

- `TachometerCraftingRecipeProvider`: two native recipes, one server-data registration, and two generated JSONs.
- `TachometerCraftingRecipeProviderTest`: exact source rows/provenance/material bindings and deterministic two-file generation.
- `B04TachometerAcquisitionGameTests`: actual Survival tool-table TAKE, rejection/stale-input conservation, canonical reset and placement, and natural crank→axle→Tachometer→redstone lamp control.
- Stage-only mapping/parity EOF evidence; no core or runtime changes.

## Legacy references

Pinned GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1998`: sensor31019 shaped assembly and shapeless reset.
- `src/main/java/gregapi/block/multitileentity/MultiTileEntityRegistry.java:208,221–235`: non-mirrored DEF_REV_NCC assembly and canonical default output identity.
- `src/main/java/gregapi/util/CR.java:161–168,456` and `src/main/java/gregapi/recipes/AdvancedCraftingShapeless.java:81–96`: DEF_NCC does not copy customized input NBT.
- `src/main/java/gregtech/items/MultiItemRandomTools.java:532,537`: handheld10004 identity and its separate deferred B02 manufacturing recipe.

## Behavior preserved

`WGW / YXY / WPW`, no mirroring: four RedAlloy fine wires, one colorless glass block, two full Brass gears, one TinAlloy double plate and one handheld Tachometer10004 yield one31019. All nine are ingredients;10004 is consumed rather than returned/damaged. No cheaper small gear, single plate, ordinary wire, wrong metal, stained/tinted glass or panes substitute.

One customized31019 resets to one fixed canonical default same-identity stack. The existing `source_shapeless` output-copy contract discards custom name and block-entity sensor panel/history components, without erasing legitimate identity-default components. The integration test serializes/restores the customized input through the existing ItemStack codec before actual reset, then places the paid output.

The D177 revision-bearing TAKE path owns consumption. Raw result clicks and shift-clicks remain rejected; stale and empty TAKE cannot duplicate results. Tests use a real Survival ServerPlayer and actual RecipeManager recipes. The assembled output is placed and measures a real crank-driven axle at natural Post, powering a lamp and switching it off when rotation stops.

## Intentional differences

None in the two recipes. Modern material components, the existing native source serializers and NeoForge `c:glass_blocks/colorless` replace old OreDictionary/NBT carriers. Legacy raw NBT layouts are not a save-compatibility promise.

## Validation

Local candidate validation (2026-10-21):

- `:neoforge:compileJava` — PASS; final native assertion correction also compiled in official launch preparation.
- `:neoforge:test --tests '*TachometerCraftingRecipeProviderTest' --tests '*SourceCraftingRecipeTest' --tests '*SourceShapelessRecipeTest'` — **10/10 PASS**, zero failures/errors/skips (3 new provider,4 shaped,3 shapeless).
- Official `:neoforge:runData`, twice — PASS.51,770 existing generated content files remain byte-identical; exactly the two named recipes are added. Second run:51,772 content files byte-identical, official written count0. The initial comparison incorrectly included62 ignored `.cache` bookkeeping files; the retained content comparison excludes those transient cache receipts, not any generated content.
- `native1` — **5/7 PASS**, with two new placement cases failing a test assertion that incorrectly assumed sensor31019 exposes generic `BlockStateProperties.FACING`. Replaced that assertion with existing `MachineBlockEntity.facing()` fallback; no production change. The two other new cases and all three existing regressions passed; server exit0.
- `native2` — resource-guard stop before a terminal case result: available RAM2,147,041,280 bytes, just below the unchanged2GiB floor; clean server exit0. This is not a test PASS.
- `native3` — **all four new cases PASS**, clean server exit0. Same corrected source and exact prepared classpath as native2; only external heap reduced2560→2304MiB, using fresh test coordinates. The2GiB resource floor was retained. Existing three regression PASS receipts are from native1; no claim that all seven were rerun together after the assertion-only correction.

Evidence is captured under `b04-assembly-validation`: focused XML, both generated-tree manifests, source-bound official launch exports and native1/2/3 summaries/logs. The native3 manifest binds each candidate source file and compiled launch input. Later report/ledger attribution updates do not change tested Java or generated JSON bytes. Latest-head hosted full `test`/`build` and independent Codex code/security review remain **pending merge gates**, not claimed PASS.

Native scope is four new cases plus existing `B04TachometerGameTests.realCrankAxlePumpPublishesRuAndDrivesLamp` and two D177 `B02CraftingResultSelectionGameTests` transaction regressions. The existing prepared dev-server launcher and2GiB resource floor are reused; no restart framework or production harness change is introduced.

## Documentation updated

`docs/LEGACY_MAPPING.md` and `docs/PARITY_MATRIX.md`, stage-only EOF additions. No new gameplay decision.

## Test reachability

- `TachometerCraftingRecipeProvider` constructor/`recipes`/private recipe and ingredient builders → `exactSourceRowsCostsAndFreshStackReset`, `componentIngredientsRejectCheapFormsAndWrongMaterials`, `writesExactlyTwoRecipesAndStableSecondRun`.
- Provider `run`/`getName` → `writesExactlyTwoRecipesAndStableSecondRun`; official double datagen also covers `Gt6DataGenerators` registration.
- Native four public test methods are `assembledSensorPaysNineInputsAndControlsRealAxleLamp`, `wrongMaterialsFormsGlassAndMissingInputsCannotAssemble`, `customizedAssembledSensorResetsToCanonicalStackAndPlacement`, `resetExtraItemsAndStaleTransactionsCannotPayOrDuplicate`; all are bounded GameTest entry points, not new runtime APIs.

## Duplication

No second crafting, matching, payment, sensor or persistence implementation. Reuse existing source serializers, D177 transactions, SensorPanelCodec, and #473's package-local axle/Post helpers. Small JSON ingredient factories and local test setup are necessary fixture glue, not a parallel state/network/registration runtime.

## Risks / TODO

- Exact upstream materials and handheld10004 are supplied fixtures. B02's handheld manufacturing and alloy/full-gear/double-plate supply remain open dependencies; this stage does not change10004's DEFERRED_RECIPE classification or claim fresh-world acquisition.
- Crank, axle and pump are explicit upstream consumer fixtures, not manufactured here. #473 measurement/lifecycle acceptance remains the provider evidence; gearbox measurement remains B03-owned.
- Geiger31020 remains B08-owned. MP01 owns later real multiplayer acceptance.
- Manual client visuals: **NOT_OBSERVED**, existing Owner waiver applies; automated/runtime/review gates are not waived.

## Next task

B02 upstream parts/handheld manufacturing and remaining B04 package closure under their separately registered scopes; not implemented by this stage.

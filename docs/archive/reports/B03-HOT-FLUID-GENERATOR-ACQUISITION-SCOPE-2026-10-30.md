# B03 HOT heat-exchanger acquisition — scope draft

Status: scope registration pending ordinary review and merge; no product implementation. Baseline main is #563 merge `427b2e22e32ed5e7945a63f7d5cb6513390ed278`. Parent serialized the CLAIMS handoff after B04 #564 froze at `422ccc0593cc882e0ea107fa520da58b05994142`. This scope branch stacks on that exact head and initially targets `agent/dot/b04-plasma-leak-scope-20261030`, so review sees only the B03 documentation increment. Parent will retarget main after #564 merges. Preserve the B04 row, scope report and history.

## Source contract

Pinned legacy: `3703e40308c8c030763fd6297dea8b210d2a77b1`.
`src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:709–717` defines the eight recipes below. Each has pattern `PCP / OwO / PMP`, output count 1 and source `CR.DEF_REV_NCC` without MIR (MultiTileEntityRegistry.java:208; CR.java). Preserve `mirrored=false` despite horizontal symmetry.

| ID | Source line | M | P (4 slots) | O (2 slots) | C |
|---|---|---|---|---|---|
|9103|709|Invar casingMachine|Pb plate|ANY.Cu pipeSmall|ANY.Cu plateDouble|
|9107|710|ANY.W casingMachine|Pb plate|ANY.Cu pipeSmall|AnnealedCopper plateDouble|
|9108|711|TungstenSteel casingMachine|Pb plate|ANY.Cu pipeSmall|AnnealedCopper plateDouble|
|9109|712|Ta4HfC5 casingMachine|Pb plate|ANY.Cu pipeSmall|AnnealedCopper plateDouble|
|9153|714|Invar casingMachineQuadruple|Pb plateQuadruple|ANY.Cu pipeLarge|ANY.Cu plateDense|
|9157|715|ANY.W casingMachineQuadruple|Pb plateQuadruple|ANY.Cu pipeLarge|AnnealedCopper plateDense|
|9158|716|TungstenSteel casingMachineQuadruple|Pb plateQuadruple|ANY.Cu pipeLarge|AnnealedCopper plateDense|
|9159|717|Ta4HfC5 casingMachineQuadruple|Pb plateQuadruple|ANY.Cu pipeLarge|AnnealedCopper plateDense|

`w` is `craftingToolWrench` (CR.java:358), with 800 crafting wear (GT_Tool_Wrench.java:59). Reuse the existing role/wear adapter and existing iron-wrench recipe; no tool framework edits. Outputs retain `gt6modern:machine/burning_box_generator/<id>` and existing modern stack64. Legacy registration stack16 versus modern64 remains existing compatibility, not a new parity claim.

## Actual registered inputs

Use existing RuleMaterialProfiles/CatalogRecipeFormResolver results, and validate the concrete item keys/components:
- ANY.Cu = copper, annealed_copper. Both have plate_double and plate_dense.
- ANY.W = tungsten, tungsten_sintered. Both have casing_machine and casing_machine_quadruple.
- Exact other casing materials: invar, tungstensteel, tantalum_hafnium_carbide.
- Exact Pb forms: lead/plate and lead/plate_quadruple.
- Actual small/large copper pipes: `gt6modern:transport/fluid_pipe/26101` and `gt6modern:transport/fluid_pipe/26103`. Use item ingredients, never fabricated form_pipe identities. Current annealed_copper pipe resolution is empty. Include only currently registered resolvable pipe members, explicitly retaining this limit instead of claiming all theoretical ANY.Cu pipe coverage.
- The HOT recipe has no lubricant or liquid-container ingredient/remainder.

Supplied-input boundary: registered casing, plates, pipes, working wrench and valid HOT fuel plus existing consumer/water inputs. Do not add upstream chemistry, new material forms, generic containers, transport identities or self-sufficiency requirements.

## Exact 15 proposed product paths

1. `neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java` — one named HOT method/call; reuse helpers and existing provider registration. Explicit real pipe item bindings and finite legal material alternatives.
2. `neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java` — exact provider total 39→47; B02 subtotal stays31; preserve all original recipe assertions.
3. `neoforge/src/test/java/org/gt6modern/neoforge/data/B03LiquidMotorManufacturingRecipeProviderTest.java` — exact generated b03 count8→16 and eight HOT names, retain all eight motor recipe/content/stability assertions.
4. `neoforge/src/test/java/org/gt6modern/neoforge/data/B03HotFluidGeneratorManufacturingRecipeProviderTest.java` — new exact recipes, source flags, legal alternatives/real pipe keys and repeat-generation tests.
5. `tools/migration/src/test/java/org/gt6modern/tools/migration/B03HotFluidGeneratorManufacturingSourceParityTest.java` — new pinned source/line/identity/ingredient/tool/flag assertions.
6. `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03HotFluidGeneratorAcquisitionGameTests.java` — new real workbench TAKE and same-output energy consumer closure.
7. `docs/reports/B03-HOT-FLUID-GENERATOR-ACQUISITION-STAGE.md` — source/method mapping, actual validation and limitations.
8. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9103.json`
9. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9107.json`
10. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9108.json`
11. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9109.json`
12. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9153.json`
13. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9157.json`
14. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9158.json`
15. `neoforge/src/generated/resources/data/gt6modern/recipe/b03/hot_fluid_generator_9159.json`

These 15 product paths are proposed in the accompanying CLAIMS registration. No current edits to these product paths. This SCOPE report is registration documentation, not a sixteenth product path.

## Acceptance and evidence

- Red tests first; focused source/provider tests; full Java21 developer-cloud build/test after implementation.
- Native real crafting for all eight IDs: consume exactly 4P+2O+M+C, preserve the paid wrench remainder with 800 wear per craft, output exactly one real item, take through actual vanilla menu result slot. Repeated valid crafts debit again; stale/repeated TAKE without inputs yields nothing; no preview debit.
- Exercise both legal ANY.W casing members and both legal ANY.Cu plate members. Reject wrong casing/plate material, wrong form/pipe size, wrong tool or missing required ingredient. Keep native fixtures bounded; no new manufacturing framework.
- Place the same acquired output item, consume it from inventory, supply real HOT fuel and feed the existing bronze boiler1202→steam turbine1512 chain. Assert paid fuel/water changes and actual downstream steam consumption. No injected HOT final item and no manual energy injection.
- Do not repeat the full HOT runtime unload/restart/cover/hazard suite solely for this acquisition change; cite #563 source-bound evidence as reused and distinguish it from fresh acquisition tests. Do not claim process restart from an NBT roundtrip.
- Double generation: first pass only eight new HOT JSON; all existing36 B02 and49 B03 payloads byte-identical. Final repository totals: B02=36, B03=57. Independent B02ToolManufacturingRecipeProvider output is39→47 (31 B02 +16 B03), a different count from whole-repository payloads. Second pass zero diff. No generated localization/audit changes expected; investigate unexpected changes rather than adding them silently.
- Preserve raw red/final logs, XML counts, exact head/tree, generation hashes and native method results. New stage report maps changed production method to tests and states supply/registered-member limits.

## Ownership and exclusions

B02 manufacturing provider is the sole shared production window; reserve only the HOT method/call under the parent-authorized serialized handoff. The frozen B04 nine-path proposal has no product-path intersection with these 15 paths; its DECISIONS window is also excluded here. Latest read-only #520 check: open, head711a25321d65175a26dffaa4261af58e308a339f. Exclude Gt6DataGenerators, MachineBlockAssetsProvider, Gt6Items, Gt6Blocks, render/color/localization/catalog files, all B04 pipe runtime/plasma paths and deferred Lead/tint. No DECISIONS edit is required by this proposal; if a real new decision arises, coordinate its precise hunk separately. No new structural clone or lifecycle implementation.

This delivers the eight HOT acquisition routes within B03, not full B03 completion. Product work starts only after scope review and merge.

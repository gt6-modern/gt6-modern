# B04 medium fluid-pipe supply stage — 2026-10-09

Status: the four tested Welder-to-long-distance-pipeline supply chains passed in the actual game. This is a functional stage, not complete B04 or all 280 catalog fluid pipes.

## Narrow source bridge

`CatalogRecipeFormResolver.resolve` now resolves the already-declared `pipe_medium` prefix to the actual `FLUID_PIPE` / `medium` / material catalog intersection. The six-line addition follows the existing native electric-wire provider. It does not hardcode four materials, create component-backed fake pipes, modify `CatalogMaterialBindings`, add Welder rules, or change predicates, energy, selectors or duration. Other pipe prefixes remain outside this change.

Pinned legacy source: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

The four verified native targets are Stainless Steel 26162, Tungsten 26202, Adamantium 26302 and Draconium 26382. Their source profiles follow `Loader_Recipes_Handlers.java:326`: three curved plates produce one medium pipe, selector 3, LU16. `OP.java:200/297` gives input plate U and output pipe 3U; `RecipeMapHandlerPrefix.java:225–226` gives duration 3×64×(quality+1). Source qualities 2/3/5/4 produce exact durations 576/768/1152/960 ticks. The separate easy-FURNACE branch is unchanged.

## Validation

- Without the bridge, five new core tests produced four genuine failures for missing native resolution/source expansion/production supply; the existing provider checks passed.
- After the six-line bridge: 22 core/source-parity tests passed, including retained resolver, Welder, prefix arithmetic and complete Welder/Shredding source-parity coverage.
- Platform output adapters and retained crafting tests: 12/12 passed. Actual native ItemStacks retain the four target IDs and have no fake material-form component.
- Four real-world cases passed in the complete 634-test unified run captured at 2026-10-09T03:08:37Z. They use a registered Laser Welder, correct LU packets, a powered selector-0 non-consumption check, then selector 3. Twelve curved plates produce four real pipes; an additional wait checks no repeated output. Those actual pipes are consumed by a real survival CraftingMenu into one matching long-distance segment, preserving the named wrench with 800 raw wear.
- Source work was not shortened: the longest chain performs four 1,152-tick operations, with the native timeout at 5,000 ticks.
- The whole run had 626 passes and eight failures: four retained environmental prerequisites, two redstone boundary cases and two Extender failures with source-backed fixture corrections prepared and rerun pending. All four new medium-supply cases passed. The run preserved all earlier 614 tests, and its 19,309 source / 47,370 generated file hashes were unchanged.

## Repository review entry points

- `core/src/main/java/org/gt6modern/core/recipe/rule/CatalogRecipeFormResolver.java`
- `core/src/test/java/org/gt6modern/core/recipe/rule/B04MediumFluidPipeSupplyTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/recipe/B04MediumFluidPipeOutputAdapterTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04MediumFluidPipeSupplyGameTests.java`

## Remaining full-catalog work

The complete registered fluid-pipe denominator is 40 materials × seven variants = 280 items. Four successful long-distance supply chains do not establish reachability for every entry. Remaining work audits the tiny/small/large/huge and quadruple/nonuple routes, preserves the already implemented Carbon Nanofab outputs, and covers source-specific wood/bath/extrusion paths.

A separate source stack-limit correction is also pending. The pinned fluid-pipe factory at lines 92–98 specifies tiny/small 64, medium 32, and large/huge/quadruple/nonuple 16. The original four-variant change therefore targets 160 entries; the 40 medium entries need their own 64-to-32 compatibility treatment and are not silently added to that 160-entry allowlist. Current modern registration still defaults to 64. No pipe reduction will ship until existing legitimate 64-count stacks can be loaded and extracted safely, without broadening malformed-NBT acceptance or losing stored items.

The earlier `6bc457d`/`e8817c6` candidate had already reduced three Chest items from 64 to 16, exposing a vanilla EnderChest truncation risk for old legitimate stacks. The subsequent safety transition `db887a9609c6dee47524f9a8874b98dea5057cbb` restores their previous default64; focused66/66 passed, while a new unified native gate is pending. That rollback does not recover previously lost items or complete save compatibility, and the source16 target remains OPEN. Use only disposable copies of backed-up worlds. The historical636 follow-up retained the four medium-chain passes and resolved redstone/Extender cases; it predates the Chest rollback and does not prove client compact-packet synchronization.

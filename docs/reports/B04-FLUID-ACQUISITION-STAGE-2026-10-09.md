# B04 fluid acquisition stage — 2026-10-09

Status: focused/datagen/report gates and both real crafting GameTests passed. This stage does not complete B04 or the complete survival supply chain.

## Source-backed delivery

Pinned legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- Four actual long-distance segment IDs now appear in the creative tab, self-drop registration, formal loot, and English/Chinese names with source Kelvin ratings. The old generic `longdistpipe_01` is unchanged.
- `Loader_Blocks.java:182–185`: each segment uses `SPS / PwP / SPS`, four matching native medium pipes, four ANY.Plastic plates and one wrench. Wrench remains with source 800 raw wear; its components survive. Tungsten uses the actual ANY.W/native-medium intersection.
- Native medium inputs are Stainless Steel 26162, Tungsten 26202, Adamantium 26302 and Draconium 26382. Component-backed `form_pipe_medium` aliases were not invented.
- `Loader_MultiTileEntities.java:907`: endpoint 10061 uses `ZPZ / PMP / ZPZ`, four ANY.Plastic plates, four ANY.W medium pipes and one ANY.W machine casing; output one endpoint, no tool.
- ANY.Plastic and casing choices match material components through the existing ingredient codec. Plain shared plate items lacking material identity do not match.
- The five formal `source_crafting` recipes preserve source paths, line references and commit identity. Native JSON/network serialization and exact output identities are tested.

## Validation evidence

- Contract RED: 4/4 failed on genuine missing self-drop, creative listing, language key and generated loot. Production was unchanged for this run.
- First post-implementation focused run: 19/20 passed; the only failure was an invalid empty locale passed by the test to the existing two-locale API. The fixture was bound to `en_us`/`zh_cn`; production was unchanged.
- Final focused: 20/20 passed, zero failures/errors/skips. Includes 10 new acquisition/provider tests and 10 retained source-crafting, segment physical and endpoint asset tests.
- Official datagen twice: four loot and five recipes added; four English and four Chinese keys added, no existing key changes. No deleted files or unrelated/B01 resource changes. The second run had zero writes/removals and identical hashes for all 47,371 scoped generated files.
- Official reviewed-content preview: 1,089 outputs, 1,086 byte-identical. Only three approved reports changed for canonical language count 15,179→15,183 and payload digest.
- `verifyReviewedContent` and `validateLocales` passed after the exact report update.
- Both new native cases passed in the complete 614-test unified run: real CraftingMenu consumption/remainder → BlockItem placement → exactly one loot; and endpoint crafting without a tool. That whole run had 608 passes and six failures: four retained environmental prerequisites and two separately investigated redstone boundary tests. Source/generated hashes were unchanged during the run.

## Remaining survival supply work

The five recipes start with real registered medium pipes. Their upstream supply still requires the separately reviewed, narrow `CatalogRecipeFormResolver` bridge for the already-declared `pipe_medium` source prefix. Existing Welder rules retain three curved plates → one pipe, selector 3, LU16 and original predicates/timing. No B02 bending-cylinder role or other pipe prefix is included in this stage. See the companion medium-pipe supply audit; creative access alone is not considered completion.

## Repository review entry points

- `neoforge/src/main/java/org/gt6modern/neoforge/data/FluidPipelineCraftingRecipeProvider.java`: five pinned recipes and exact native input identities
- `neoforge/src/test/java/org/gt6modern/neoforge/data/FluidPipelineAcquisitionContractTest.java`: four acquisition contracts
- `neoforge/src/test/java/org/gt6modern/neoforge/data/FluidPipelineCraftingRecipeProviderTest.java`: six recipe/component/tool/codec contracts
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04FluidPipelineAcquisitionGameTests.java`: two passing native cases
- `neoforge/src/generated/resources/data/gt6modern/recipe/fluid_pipeline/`: five generated recipe JSON files
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/long_distance_fluid_pipeline/`: four generated self-drop tables
- `migration/generated/localization-qa.json`, `migration/generated/community-translation-reconciliation.json`, `migration/generated/reviewed-content-manifest.json`: official +4-key report update

Focused validation additionally ran `LongDistanceFluidSegmentPhysicalTest`, `SourceCraftingRecipeTest`, `FluidPipelineEndpointAssetsTest` and `FluidPipelineEndpointColorTest`: 20 total tests, no failures/errors/skips. Official tasks `:neoforge:runData` (twice), `:migration-tools:verifyReviewedContent` and `:neoforge:validateLocales` passed. Both new native cases also passed through the actual game runtime.

The acquisition native result comes from the 614-case run captured at 2026-10-09T02:42:39Z, rather than inheriting success from the earlier 593- or 604-case runs.

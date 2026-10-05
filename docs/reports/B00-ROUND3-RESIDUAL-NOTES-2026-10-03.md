# B00 third-review native residual observations

Source: `ba6b7f40d66713cd46657f607158f3e566ffe2b4`. The [preceding 19-ID triage](data/B00-ROUND2-GAMETEST-TRIAGE-2026-10-03.tsv) remains historical evidence, not an allowlist.

## Timeout and diagnostic limit

The first attempt discovered 497 cases, then stopped progressing around default batch 7. The existing runner timed out after 600.11 seconds, killed the child group and produced an **invalid** summary with exit -9, no native XML and no COMPLETE marker. Its logged failures are partial observations, not a complete failure count. A JVM attach diagnostic did not respond within its 10.5-second attach deadline; the failed diagnostic is retained. A second default-heap attempt also timed out and is invalid. No passed capture or comparator baseline is claimed for either.

The second attempt’s SIGQUIT dump gives a concrete resource diagnosis: the Server thread is RUNNABLE in `UniversalProcessingRecipeJson.encode:195` via `UniversalProcessingRecipeManager.normalizeShared/build` and `NativeReloadLifecycleGameTests.tagsReloadsTheSameManagerButServerStartedStillDeduplicates:58`. Its G1 heap is 2,551,808 KiB total, 2,503,714 KiB used (98.1%), with roughly 87 seconds of CPU on each of eight GC workers in a 287-second process lifetime. This is active recipe-rebuild allocation/GC pressure, not evidence of a server-thread monitor deadlock. The default MaxHeapSize probe is 2,613,051,392 bytes; the host reports approximately 9.7 GiB RAM.

With the explicit `JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:-} -Xmx4g"` setting, unchanged `ba6b7f4` completed a full 497-case capture in 270.671 seconds. All four newly added world regressions passed; 12 required residual failures remain. The resource setting is preserved in the command recipe and raw startup console. No runtime source, gate condition, selected tests or failure suppression changed for that recovery.

## Newly logged raw-iron assertion

`actualrawironinputbecomesthreeunitsofcrushedhematite` logged a failure during that incomplete attempt. Classification: **provisional test-fixture/shared-weather contamination**; B02 owns crucible/test isolation, B00 owns retaining the new observation.

The raw-iron conversion itself succeeded. The logged state has `entityAlive=false`, no pending input, 1,945,944,000 units of hematite (exactly 3U), plus 25,945,920 units of water (0.04U). `ToolCrucibleOreGameTests.java:36–38` additionally requires exactly one contents entry; that is the failed conjunct. Temperature 286/cooldown 61 are diagnostics, not failing assertions.

The test's uncovered empty template and `ToolCrucibleOreGameTests.java:22–32` do not isolate weather. `ToolSmelteryBlockEntity.java:329–335` calls rain collection before conversion/thermal evaluation. Its lines 352–367 add water at gameTime %600 ==10 when weather, sky and biome conditions allow; the logged quantity exactly matches U×40/1000. `FluidContainerWorldGameTests.java:33–34` sets shared rain without restoration. Pinned legacy `gregtech/tileentity/tools/MultiTileEntitySmeltery.java:147–150` intentionally collects rain, while 167–168 handles raw-ore crushing conversion.

Water contamination is observed; its exact origin remains inferred. Weather, gameTime, sky visibility and event telemetry were not logged, so the rain branch is a strong reachable explanation, not a recorded causal trace.

The newly changed alias paths do not process this raw-block input: `ToolSmelteryBlockEntity.java:307–324` handles `MaterialFormBlockItem` directly, validates iron/ore_raw and calls `ToolMaterialInput.fromForm`; `core/machine/tool/ToolMaterialInput.java:32–44` supplies the ore crushing material without ordinary-form byproducts. `ItemStackRecipeAdapter.java:159–179` and `RecipeItemSelector.java:60–81` are bypassed, and iron is not one of the three bindings in `CatalogMaterialBindings.java:37–46`. Added tests may still alter shared-world timing; source-path exclusion is not a claim that the whole run is independent or complete.

No B02 product or fixture repair, failure suppression or baseline replacement was made. This observation remains in the current failure history even if a later capture passes.

## Final repeated capture

The second 4 GiB capture completed on unchanged source in 270.012 seconds:497 cases, 12 required failures, all 4 added native regressions pass again. A versus the prior reviewed complete capture passes with 4 added passing IDs. B versus A remains red only for the ore count diagnostic changing1→2; no new/missing IDs or required-flag changes. The logged raw-iron case passed in both complete captures and remains in the [20-ID history](data/B00-ROUND3-GAMETEST-TRIAGE-2026-10-03.tsv). Neither these passes nor the heap recovery proves a gameplay repair.

# B03 electric solar panel synchronous sky eligibility — 2026-12-24

Scope [#881](https://github.com/gt6-modern/gt6-modern/pull/881);
product [#882](https://github.com/gt6-modern/gt6-modern/pull/882).
The original source [electric solar generation](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/energy/generators/MultiTileEntitySolarPanelElectric.java#L125-L142)
resamples the top sky query on the first tick, block updates or the 600-tick
offset. The fixed [legacy top query](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/tileentity/base/TileEntityBase01Root.java#L258-L263)
rejects no-sky dimensions and calls the height-based world sky query.

## Actual causal failure and repair

Earlier Actions had a roof-removal failure on the electric solar panel test.
A later dedicated-server named regression at exact candidate
`548d9af69059c6e8fd6de7e6ff793f66de5f3596` (Solar source unchanged)
reproduced the complementary opaque-roof placement failure with the existing
timing and assertions. The [native timeline](https://github.com/gt6-modern/gt6-modern/pull/871#issuecomment-8021966458)
directly showed the neighbor invalidation was not missing: after placing
stone, the state had skyKnown=false and asynchronous liveSky=true. At the
next natural machine tick it sampled and latched known=true, cachedSky=true;
the tick after that liveSky had finally become false but the cache still
offered another 8 EU. The front receiver accepted 16 EU through an opaque roof.

The actual NeoForge 21.1.230 Minecraft source shows
`BlockAndTintGetter.canSeeSky` reading the asynchronously propagated SKY light
layer, whereas `LevelChunk.setBlockState` synchronously updates the column's
`ChunkSkyLightSources` before queueing `LightEngine.checkBlock`.
At the existing cache-refresh point, the repaired host checks whether the
position above it is at or above the synchronous lowest sky source of its
own loaded chunk column. Dimensions without skylight reject before the
column is queried. The same original refresh cadence, invalidation,
storage/persistence and weather/output/receiver rules remain unchanged.
There is no forced light propagation and no relaxation of a test wait or
assertion.

## Actual pre/post dedicated server evidence

On exact product `cf08a035e085695c5b346792ae731081dfdec156`, tree
`83260faaf2ff9f05f31b001f4c65c2b902f8965c`, six named native cases
saved independent terminal lime markers. Driver, dedicated server, and
launcher exited zero. The original roof placement/removal regression
passed with the unchanged two-tick assertions; the non-front receiver,
no receive-capability and validated empty-hand toggle controls also passed.

The new real transparent/opaque roof case produced:

| Phase | Direct column (above y=23) | Actual observed tick | Front sink / current emit |
| --- | --- | --- | --- |
| Uncovered | open | 2 | 16 EU / 8 EU |
| Place glass | lowest source 23, visible | 4 | 32 EU / 8 EU |
| Place stone | lowest source 24, NOT visible while delayed liveSky still true | 6 | 32 EU / 0 EU |
| Replace stone with glass | lowest source 23, visible | 8 | 48 EU / 8 EU |
| Remove glass | lowest source 23, visible | 10 | 64 EU / 8 EU |

Each physical block change invalidated the existing cache. Stone never
advanced the receiver's stored amount despite the delayed light-layer
answer still being true on placement. Actual manual-only control dispatched
in `minecraft:the_nether` observed a no-skylight dimension with zero sink
and zero emission and saved its marker in the Nether region. The direct
evidence and timings are preserved in the
[product's native receipt](https://github.com/gt6-modern/gt6-modern/pull/882#issuecomment-8023638541).

## Java and full integration gate

Focused compilation and Gradle command exit zero: five SolarPanelState,
47 MachineBlockEntity (including the new column and no-sky boundary
assertions), two ToggleSolarPanelPayload tests, all 54 passing and no skips,
failure or error; [receipt](https://github.com/gt6-modern/gt6-modern/pull/882#issuecomment-8022497807).

The clean combined validation checkout `864296daeddf5cc73f83bf7b16a5af3047323c76`
(tree `1128b115a2dd6debe319f2b8bb3b0eca5461c43b`) completed
the actual full Java integration gate, 6,405 tests with no failures,
errors, skips or duplicate NeoForge test classes:

| Module / group | Tests | JUnit XML classes |
| --- | ---: | ---: |
| Core (validated Gradle cache on identical inputs) | 2,938 | 509 |
| Migration tools | 433 | 121 |
| Localization tools (up-to-date inputs) | 3 | 2 |
| NeoForge machine | 1,488 | 185 |
| NeoForge data | 498 | 115 |
| NeoForge client | 128 | 46 |
| NeoForge transport/registration/etc. | 571 | 134 |
| NeoForge recipe | 138 | 55 |
| NeoForge worldgen | 208 | 51 |

Recipe/worldgen were executed in isolated JVM groups, both exited zero
after resource contention recovery. Build with tests already completed
(`build -x test`, previously verified NeoForge artifacts reused) exited
zero at 09:06:10 UTC, 45 tasks (10 executed, 35 up-to-date). Packaged data,
PXL, and translation gates validated 9,610 loot tables, 4,872 artifacts,
and 32,115 translations. Both generated JARs passed ZIP CRC checks:

- Runtime: SHA256 `b3cbe1f64194be9bc3be533c0cd24f47512d54d69d331c9b63831772a45cfb55`
- Sources: SHA256 `6b30fc01788dd9b2ff39b4d782b1401297dba446b552be5c51549a912697aa12`

The synchronized code head `ea9f5a78821840554fc8217c178a24432729bde9`
adds only the separate #886 scope documents to this combined tested tree.
The exact [full integration receipt](https://github.com/gt6-modern/gt6-modern/pull/882#issuecomment-8027587080)
preserves the run totals, build result and artifact digests.

## Limits

The previous roof-cache symptom has a direct causal witness and real repaired
regressions, including actual opaque, transparent, removal and no-sky
behavior. This is a named, individually dispatched native verification, not
a claim that the entire prior run's weather batch or all B03/MP01 packages
are green. No current manual client visual or complete power-system closure
is claimed.

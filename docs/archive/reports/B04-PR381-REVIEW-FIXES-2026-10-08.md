# B04 PR #381 — route batching and item-pipe boundary review fixes

## Task

B04 — Storage, transport and automatic control. Address the first independent review of [PR #381](https://github.com/gt6-modern/gt6-modern/pull/381): one P1 route-planning finding and two P2 item-filter/lane-boundary findings. Historical scope: T080–T085, T093 and the retained D159 transport-lane decision.

Validated source commit: `e0012e5494def63ef5aea5c81dc1ce70ee4e74d6`. The nine implementation/test files below were unchanged across native A, full test/build and native B, and were read back exactly from this remote commit. This report adds documentation only.

The B04 package remains ACTIVE/WIP. This review-fix stage does not complete the package or request a merge.

## Changed

### P1 — bounded route work per transfer batch

[Original finding](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4224781761)

- `CatalogItemPipeRuntime.java` now builds one tick-local candidate/cover snapshot and route set, reusing them while the selected route remains usable. Saturated or unloaded nodes invalidate the affected choices before routes are rebuilt.
- `SourceCursor` snapshots occupied source slots in a batch-local BitSet, advances through ascending slots, retains partial residuals and leaves rejected items available to other endpoints.
- Four `B04RouteBatchTest` cases exercise the real cursor and transactional runtime. Two `B04RouteBatchGameTests` exercise a real 2,048-slot source in a 32-pipe network and an alternate route to the same outlet after a capacity-one bottleneck saturates.
- No cross-tick route/handler cache, persistence change or new core budget counter was introduced.

### P2 — item-filter placement and honest lane connectivity

[Filter finding](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4224781767) · [Lane-boundary finding](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4224781775)

- `SideAttachmentInteractions.java` checks ITEM_PIPE support on both actual attachment hosts. A pipe-to-pipe filter attempt returns the existing translated feedback before cover installation or item consumption.
- `CatalogTransportBlockEntity.java` accepts catalog transport hosts for the catalog item lane; `BrassItemPipeBlockEntity.java` accepts Brass hosts. Existing family and cover checks still apply.
- `BrassItemPipeBlock.java` derives connection arms from mutual host acceptance. A rejected transport host cannot become a connection through ordinary-container capability fallback.
- Seven `B04ItemPipeBoundaryTest` and seven `B04ItemPipeBoundaryGameTests` cover six faces, both placement orders, remove/replace, filters installed before/after adjacent pipes, real graph edges and blockstate arms, and positive catalog/Brass/Bronze/container controls.
- The Brass side-interaction helper's existing `StarterTransportTypes` import was restored after the first combined compile exposed its omission.

## Legacy references

Pinned legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `legacy-reference/src/main/java/gregapi/tileentity/connectors/MultiTileEntityPipeItem.java`: `onServerTickPre`, `insertItemStackIntoTileEntity`, `getPipeCapacity`, `pipeCapacityCheck`.
- `legacy-reference/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java`: VibraniumSilver pipe registration, line 1843. The current catalog has 126 ITEM_PIPE entries; IDs 25904 and 25907 have the maximum capacity of 2,048.
- `legacy-reference/src/main/java/gregapi/cover/covers/CoverFilterItem.java`, lines 129–136: `interceptConnect` and `interceptCoverPlacement`; both own tile and neighbor must implement `ITileEntityItemPipe`.
- [D159](../../reference/DECISIONS.md#d159--the-transport-catalog-lane-and-the-two-named-pipe-lanes-stay-separate-unification-requires-proving-five-behaviours-first): catalog, Brass and Bronze lanes deliberately coexist.

## Behavior preserved

- Full catalog throughput, including 2,048 successful stack movements per 20-tick budget window and existing stable-origin gating at 10-tick boundaries.
- Only successful actual transfers charge every node on the selected path once. Different sources share live path budgets.
- Output filters, side masks, complete ItemStack components, transactional shortfall rollback, loaded-node checks and endpoint handler reacquisition remain active.
- Pipe-to-pipe filters are rejected before consumption; existing filters block later pipe connections; ordinary-container-facing filters remain installable/configurable and enforce the real whitelist ItemHandler policy.
- Same-lane catalog and Brass connections and ordinary item-container capability fallback remain available. No inter-lane bridge, shared graph/interface change, Bronze implementation change, registration/asset change or gameplay-budget change was added.

## Intentional differences

None to gameplay balance. Batch-local routing reuse follows the legacy drain-until-saturation structure while retaining modern exact-path accounting. The P2 adapters make visible/topological connections match D159's existing supported lane boundaries.

## Validation

### Compile, focused tests and full build

- Isolated Java 21 compilation of the three P1 files passed.
- Combined focused Gradle compile/test: **63/63 passed**, zero failures/errors/skips. This comprises 4 new P1 unit tests, 7 new P2 unit tests, 43 existing transport tests and 9 Bronze fluid tests.
- Full `./gradlew test build --no-daemon --console=plain`: **BUILD SUCCESSFUL**, 5m44s.
- Aggregate Java XML: **3,196 tests**, zero failures/errors/skips: core 1,616; NeoForge 1,252; localization 3; migration 325. **NeoForge's 1,252 tests executed in this full run; the other 1,944 results were reused from UP-TO-DATE tasks.**
- Python QA: **53/53 passed**.

### Two complete native runs

Native A and B each ran `:neoforge:runGameTest` with complete reports: **564 discovered/result IDs, 560 passed, 4 required failures; overall exit 1**. All **9 new native cases** (2 P1, 7 P2) passed in both runs. Per-ID comparisons A/G, B/G and B/A found no missing IDs, changed failures or unexpected failures.

The same four existing normal-terrain/cross-process prerequisites remain failures; they were not skipped or waived:

1. `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`
2. `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`
3. `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`
4. `verifytreeproductsafteractualserverrestart`

### Bounded-work observations

| Scenario | Successful stack movements | Route builds | Cover refreshes | SourceCursor reads | Native A / B elapsed |
| --- | ---: | ---: | ---: | ---: | --- |
| 2,048-slot source, 32 high-capacity pipes | 2,048 | 1 | 32 | 4,096 | 30.325 ms / 27.410 ms |
| Same outlet reached through an alternate path after saturation | 2 | 2 | 6 | 6 | 1.213 ms / 4.901 ms |

Exact selected-path budget assertions passed in both runs. SourceCursor reads count only its initial inventory snapshot and per-success residual checks; they do not count all transaction, endpoint, graph-edge or live-path accesses. Elapsed values are observations, not pass/fail thresholds.

The original per-stack route rebuild and repeated source scan are confirmed by source inspection. The original algorithm was not benchmarked, so no measured old/new speedup factor is claimed.

### Source identity

These nine source SHA-256 values stayed unchanged through both native runs and full test/build and match the remote validated commit:

| Repository path | SHA-256 |
| --- | --- |
| `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04RouteBatchGameTests.java` | `dc6c9cdb1532e0a7b64545dd66260588447a8f1390afb2ea5d366f088309e020` |
| `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java` | `c7849b8eaa604c00e747bf9f4d26006dbe14324b48193d47b8ff3016cc36cd24` |
| `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04RouteBatchTest.java` | `e7483a79d766e04777cc3d2fde306fc4a6f47f34f4a981b8dd8869f6912a34fb` |
| `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java` | `6ee598c31808bd1ea61978aa106031cf2773e7db1fb890eaf80e22f919661ea1` |
| `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04ItemPipeBoundaryGameTests.java` | `047f47875bb9da28a69dffcc846e86af50e34ccf7e7d655798f87d879026f015` |
| `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlock.java` | `c48dce57e8d749543be389c84e63422c9ced901955298e2b85119a4a549e7ceb` |
| `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntity.java` | `7764312aff2ce2a915f440486c35bdd2714b1e9069f2812f75916d4375a4d387` |
| `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java` | `5d1e726b34a93f160083772cc7eb476714c8a9e05fdd491301ef0beb4cb0cb01` |
| `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04ItemPipeBoundaryTest.java` | `469852f8d9a89806eba93048b12c5e59e584224c566dd613ae17ae4ee06d38fc` |

## Documentation updated

- This report records the three review fixes and combined validation.
- The required narrow CLAIMS windows were registered on main in `41a5e3409ba39022b5ce89d733fbca2702f7cb0b` and synchronized to the task branch in `5dc4da5eaae361dd0e48d1555ffae503f89e0ed3`.
- `LEGACY_MAPPING.md`, `DECISIONS.md` and `PARITY_MATRIX.md` were unchanged; this stage does not introduce a new gameplay decision or package-completion claim.

## Risks / TODO

The original four environment-prerequisite native failures remain visible. These runs do not establish actual multiplayer or visual acceptance. Independent Codex re-review of the updated PR remains pending. Complete B04 storage, fluid/electrical transport, remaining control/sensor functionality and end-to-end package acceptance remain outside this review-fix stage.

## Next task

Complete independent re-review of PR #381 and address any new in-scope findings. Do not merge or begin another delivery package as part of this stage.

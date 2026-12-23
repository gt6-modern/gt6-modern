# B04 Storage Inserter32751 stage — 2026-10-11

### Task

B04 — Storage Inserter 32751 interaction, source-shaped acquisition and lifecycle stage; retained T042 inventory/storage and T127E/T127F machine/recipe obligations. This is one functional stage of the existing B04 package. B04 remains ACTIVE; no other delivery package is claimed or closed.

**Snapshot: official full native capture complete and valid, with eight required failures.** The 950-case run reports **942 PASS / 8 required FAIL**, zero optional failures/skips, 1,156.825 seconds and child/capture exit 1; COMPLETE/XML are present, `status=complete`, `errors=[]`. All 21 Inserter cases and the six previously isolated light/unload/clock cases PASS in this full run. Six failures are explicit terrain/seed/restart prerequisites; two existing unload/rebuild cases have unresolved causes. The original 929-ID baseline is INVALID, so official comparison is **BLOCKED and not executed**. The unchanged-source two-case isolation now **PASS, 2/2**, with exact metadata/lime markers and successful cleanup/stop/server exit 0. It uses a temporary 180,000 ms watchdog and `full_gate=false`; the full-suite/isolated difference remains unexplained and the official 942/8 result is unchanged. Full Java test/build PASS (4,152 tests, four fresh modules, 56/56 tasks, 30m44s, exit 0), as do focused32, double datagen and Python53. The report retains the original r3 targeted 19/2 and r4 targeted 21/21 results separately. The full native run will not be repeated. Publication, final external result binding and independent review remain open; this is not a ready-for-merge or no-regression claim.

#### Baseline and scope

- Production base: main `1ed6503b7919b81725c91d385fb2f9f4db562ac5`, tree `7e8646d53c241963a5b425738c5442941b40e0da`.
- Preserved merged history: [#380](https://github.com/gt6-modern/gt6-modern/pull/380) at `20f6552971a280aca7744846358e11cfb4e72c4f`, [#382](https://github.com/gt6-modern/gt6-modern/pull/382) at `017cd50325bf6a6d730fd8b100fce1d6dd7b5824`, and [#384](https://github.com/gt6-modern/gt6-modern/pull/384) at `1ed6503b7919b81725c91d385fb2f9f4db562ac5`. Their old runs remain historical evidence, not a combined-main rerun.
- Same-B04 16-path scope: CLAIMS-only CAS commit `8d576c549a5d5a810a10be913c35461156d70898`, with exact official readback. No new claim row or broad shared-file ownership is created.
- Recovery receipt `recovery/merged-main-byte-exact-proof.json` verifies 67,623 modern entries against the exact main tree and 21,743 legacy working blobs/modes, with no errors. Legacy HEAD is `3703e40308c8c030763fd6297dea8b210d2a77b1`, tree `a164302f62a326208fd2076de6fb7cdb0b4602ee`; legacy fsck exited 0. The pre-merge `a64b03b4` / `ab22499a` recovery remains historical only.
- Current frozen candidate: `candidates/frozen-overlay-r4`, bound by `candidates/frozen-candidate-r4-manifest.json`. The original eleven r3 Java paths were applied with preimages/hashes retained in `validation/implementation-r3-applied.json`; the CLAIMS readback was applied separately. r4 changes only `B04StorageInserterGameTests.java` and `B04StorageInserterLifecycleGameTests.java`, as recorded in `candidates/native-fixture-r4.diff`; production, focused unit tests, provider and generated recipe are unchanged from their passing r3 checks. Official generation added the one recipe resource. `validation/compile-r4/binding.json` and the r4 native source binding contain the current path hashes. Actual compile, targeted-native and full-build receipts establish the completed checks. The applied 67,633-entry source, including all four documentation files, is byte/mode verified at tree `94c807fc3c3d1c7748a001e5a4e79980bd317606` in `validation/integrated-r4-source-proof.json`, with no errors; legacy verification covers all 21,743 blobs/modes and fsck 0. After the earlier documentation refresh, `validation/validated-r4-source-proof.json` verifies the 67,633-entry executed native source at `13c200071e3155139691a39828eac7fc8e98e704`, also with 21,743 legacy blobs/modes, zero errors and fsck 0. Final publication bindings will be recorded in separate evidence receipts.

Artifact paths in this report are relative to the stage evidence root unless they explicitly name repository files. They identify retained evidence, not additional repository write scope.

### Changed

The approved window is exactly 16 repository paths:

| Path | Candidate responsibility |
| --- | --- |
| `core/src/main/java/org/gt6modern/core/machine/storage/StorageInserterScan.java` | Pure bounded traversal, exact ray order and held-stack exhaustion; no Minecraft imports or persistent state |
| `core/src/test/java/org/gt6modern/core/machine/storage/StorageInserterScanTest.java` | Seven independent ordering/bounds/exhaustion tests |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/StorageInserterInteractions.java` | Exact identity, loaded-world geometry, current player inventory, ordered deferred targets, automatic-item classification, current target gates and inventory/menu sync |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java` | Narrow exact-32751 dispatch in both click methods; saved-cover priority retained |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` | Reject new 32751 covers and add one package-private remote target authority check; no new fields or runtime |
| `neoforge/src/test/java/org/gt6modern/neoforge/machine/StorageInserterInteractionsTest.java` | Fifteen focused identity/classification/inventory/component/conservation tests |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04StorageInserterGameTests.java` | Eighteen grouped native interaction/geometry/authority/conservation/acquisition cases |
| `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04StorageInserterLifecycleGameTests.java` | Three grouped native non-FULL, physical reload and stale/removal-owner cases |
| `neoforge/src/main/java/org/gt6modern/neoforge/data/StorageInserterCraftingRecipeProvider.java` | Exact source-shaped recipe and provenance using existing group/canonical-provider contracts |
| `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java` | One provider registration immediately after `FluidPipeBundleCraftingRecipeProvider`; existing merged B01 providers retained |
| `neoforge/src/test/java/org/gt6modern/neoforge/data/StorageInserterCraftingRecipeProviderTest.java` | Ten recipe identity/group/rejection/tool/codec cases |
| `neoforge/src/generated/resources/data/gt6modern/recipe/b04/storage_inserter.json` | Sole new generated resource; official double datagen PASS, with no unrelated output drift |
| `docs/LEGACY_MAPPING.md` | Own named EOF appendix |
| `docs/PARITY_MATRIX.md` | Own named EOF appendix |
| `docs/DECISIONS.md` | Own named EOF decision; no D171 reassignment |
| `docs/reports/B04-STORAGE-INSERTER-STAGE-2026-10-11.md` | This stage report |

Existing registration, MassStorage algorithms/schemas, attachment policy, portal/sensor behavior, B01 canonical providers, asset/localization resources, build/gate configuration and generated aggregate/catalog manifests are unchanged by the candidate. The three documentation ledgers receive only their own named EOF appendices; prior sections and aggregate totals are preserved. The existing 32751 identity, model and English/Chinese names are reused. No new persistent schema, inserter inventory, transfer scheduler, stop state or network payload is introduced.

### Legacy references

All legacy references use `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`; paths below are relative to `legacy-reference/src/main/java/`.

| Source | Behavior used |
| --- | --- |
| `gregtech/tileentity/inventories/MultiTileEntityStorageInserter.java:47–104,112` | Player click, scan/deferred order, automatic inventory rules, no covers |
| `gregapi/util/UT.java:3169–3172` | Real server-player test explicitly excluding FakePlayer |
| `gregapi/util/WD.java:636–638,693–694`; `gregapi/data/CS.java:682`; `gregapi/code/ArrayListNoNulls.java:32,64–67` | Floor/collision, horizontal neighbor order, duplicate-preserving list |
| `gregapi/util/ST.java:807–824`; `gregapi/load/LoaderItemList.java:63–74`; `gregapi/data/OP.java:278–283` | Torch/redstone exception, actual non-auto union and six `AMMO_ALIKE` prefixes |
| `gregapi/tileentity/base/TileEntityBase05Inventories.java:97`; `gregapi/tileentity/inventories/MultiTileEntityMassStorage.java:382–425,550` | Identity-bearing filter, sealed/capacity/identity/partial insertion, retained zero-count filter |
| `gregapi/tileentity/base/TileEntityBase06Covers.java:189–213,284–285` | Rejection of new covers and legacy first-tick invalid-cover ejection |
| `gregtech/loaders/b/Loader_MultiTileEntities.java:153`; `gregapi/block/multitileentity/MultiTileEntityRegistry.java:206–208`; `gregapi/util/CR.java:161–168,346,358` | Exact 32751 recipe, unmirrored registration and hardhammer/wrench roles |
| `gregapi/data/ANY.java:97–99,120`; `gregapi/data/MT.java:208–210,1358–1386`; `gregapi/load/LoaderUnificationTargets.java:1291–1292` | Steel/gem source groups, sapphire includes ruby, canonical vanilla diamond/emerald |
| `gregtech/loaders/c/Loader_Recipes_Handlers.java:326`; `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:94,97,100` | Steel medium-pipe production and native quadruple packing/unpacking |
| `gregtech/loaders/a/Loader_Tools.java:277,285,310,333` | Upstream tool manufacture reference; not implemented by this stage |

### Behavior preserved

#### Click, scan and inventory

1. Only exact ID 32751 and its matching legacy class dispatch. The source actor is an ordinary server player; FakePlayer is rejected. Client prediction consumes a legitimate click without transferring, and offhand cannot launch a second bulk pass.
2. Seed one block beyond the clicked face, including UP/DOWN. Predecrement Y for at most seven column probes. A floor alone is insufficient: descent succeeds only where the column finds an Inserter or correctly facing MassStorage. A successful seventh probe still starts the rays; seven failures abort.
3. Rays visit distance 0..49 in +X, -X, +Z, -Z order. Keep four center visits as well as the descent visit. Each direction stops independently and never jumps a gap. At each column inspect heights 1..7 ascending, then NORTH, SOUTH, WEST, EAST. A non-carpet collision stops before inspecting neighbors at that height. Slabs/stairs remain floor candidates.
4. A neighboring Inserter keeps a ray alive without branching. Only MassStorage facing back toward the column receives. Existing filter identity receives immediately; identity-empty targets are deferred in encounter order with duplicates preserved. A retained zero-count filter is still filtered.
5. Capture hand-only mode at click start. A nonempty selected main hand excludes every other slot; hand exhaustion stops further offers. Empty-main-hand bulk scans slots 9..35 only. Rejected candidates do not suppress later slots. Automatic max-stack-size-1 admission checks the current filter before each slot; manual held insertion does not apply that restriction.
6. Reuse existing MassStorage front insertion and returned remainder rather than reimplementing storage arithmetic. Preserve full components, exact quantities, capacity, sealed mode, compatible material-form partial units and overflow behavior. Mutate player slots only for accepted counts and use existing inventory/menu synchronization. Deferred references are per-click and identity-checked before use.

#### Recipe and acquisition boundary

The recipe is one unmirrored `gt6modern:source_crafting` recipe at `gt6modern:b04/storage_inserter`, with loader-line-153 provenance and pattern `PhP / SDE / PwP`:

- P: four consumed ANY.Steel quadruple fluid pipes. The current supported native intersection is Steel `gt6modern:transport/fluid_pipe/26145`; stainless steel is not an alternative.
- S/D/E: one ordinary gem from the source Sapphire/Diamond/Emerald groups in those exact positions. `RuleMaterialProfiles` and actual supported form/canonical providers determine alternatives. Current merged B01 providers include `minecraft:diamond` and `minecraft:emerald`; the pre-merge audit's missing-canonical-provider finding is superseded for this base. No provider table is redefined here.
- h/w: existing stateful `craftingToolHardHammer` / `craftingToolWrench` roles. Actual remainders preserve tools/components and apply exactly 400/800 raw wear. Uninitialized, broken, electric, wrong-role and wrong-mode tools are negative cases.

The native manufacturing case, which passed in the actual r3 targeted run, starts with **supplied 48 curved Steel plates, LU energy, three gems and stateful tools**. Four actual Welder 20333 machines each run four unchanged selector-3, LU16, 576-tick cycles. In parallel that is 2,304 processing ticks per Welder, producing 16 native Steel medium 26142 pipes in total. The existing survival crafting consumer packs four mediums into each of four quadruples, then crafts one 32751, places the acquired item and uses it for a real deposit. The 3,000-tick test timeout covers the natural production chain without shortening any recipe.

This is a manufacturing/consumer chain from supplied inputs, not full survival reachability. B02 hardhammer/wrench manufacturing remains `DEFERRED_RECIPE`. Natural-resource-to-gem history and production of the supplied plates/energy are not proved by registering materials, observing recipe data or constructing test inputs.

### Intentional differences

The recorded [B04 Storage Inserter32751 decision](../../reference/DECISIONS.md#b04-storage-inserter32751--interaction-boundaries-2026-10-11) records these precise differences:

- Modern front target filter/shutter policy and per-position player permission are respected. Legacy Inserter calls target insertion directly and bypasses target covers. Source proximity is checked, but remote targets do not acquire an eight-block distance cap.
- New inserter covers are denied. Existing generic-shell save covers remain stored and manually configurable/removable; legacy automatic first-tick cover ejection is not reproduced.
- The inserter's own scanner resolves only current loaded chunks/BEs and treats unavailability as unavailable, rather than known air. This is not a claim that all legacy lookups or unchanged modern downstream callbacks have a no-force-load guarantee.
- Automatic exclusion uses modern `ArrowItem` and non-redstone `TorchBlock` families, including newer arrow/soul-torch variants, alongside source-backed fire charge and actual `AMMO_ALIKE` metadata. It does not reject every projectile, tool or weapon.

ServerPlayer-only/FakePlayer denial, scan bounds/order and automatic inventory rules are preserved behavior, not intentional differences. No new stopped state is invented for either source family.

### Validation

#### Evidence boundary and candidate coverage

Applied r3 passed all 32 focused unit cases: 7 core scan, 15 platform interaction and 10 recipe cases, with zero failures/errors/skips and fresh core/platform test tasks. The actual r3 targeted native run completed 21 grouped cases (18 main, 3 lifecycle): **19 PASS / 2 FAIL**, each with exact initial test metadata and an official lime/orange marker. Cleanup succeeded and the server exited 0; normal shutdown does not erase the two test failures. The same 21-case r4 targeted rerun completed **21 PASS / 0 FAIL**, all exact metadata/official lime markers verified, cleanup true, stop sent and server exit 0. The original r3 19/2 remains a separate retained result. The official full capture now records 950 unique cases, including all 21 new cases, all of which PASS formally. This registration/result evidence does not establish a baseline-relative no-regression comparison.

Native positive actions use a plain `ServerPlayer` with an in-process `EmbeddedChannel` and `gameMode.useItemOn`. They do not use FakePlayer as the successful actor, the creative GameTestHelper player subclass, `PlayerList` membership, a TCP client or a real network session. Two-player tests serialize two server actors; they do not establish simultaneous network concurrency or disconnect behavior.

The target-non-FULL candidate uses actual clicks for at least 45 natural ticks without a target ticket. The source-non-FULL phase directly checks the host authority gate because vanilla's initial clicked-block lookup can itself load the source; positive pre/post actions remain actual game-mode clicks. Physical save/unload/reload requires old BEs removed and different loaded chunk/BE identities, retaining components, filter, count, mode and partial units. Both of these first two lifecycle cases passed in r3, including physical old-BE removal/new-chunk/new-BE reconstruction in the target case. The third consumed-target/replacement case failed in r3 as detailed below; after the fixture correction, all three lifecycle cases passed in r4. These are same-JVM tests; independent-process restart is not claimed.

Independent static review reported no definite production bug but required a real target-only permission regression. r2 added the loaded-target WorldBorder case; r3 additionally snapshots and checks exact partial units before/after denial. The later `focused-r1` receipts establish actual compilation and focused execution; static review and those edits do not establish native passage.

#### Commands and results to finalize

| Check | Exact command / evidence | Current result and required final fields |
| --- | --- | --- |
| Exact base recovery | `recovery/merged-main-byte-exact-proof.json`; `recovery/legacy-fsck.txt` | VERIFIED base only: 67,623 modern + 21,743 legacy blobs/modes, exact trees, fsck 0, zero errors |
| Scope CAS/readback | `coordination/claims-update.raw.json`, `coordination/claims-readback.raw.json`, `coordination/claims-only-compare.raw.json` | VERIFIED scope commit `8d576c54`; does not validate code |
| Actual merged-main native r1 | `python3 qa/gametest_gate.py run --timeout 1800 --repo-root <source> --report-dir <evidence>/validation/merged-main-native-r1`; exact launch in `validation/merged-main-native-r1-launch/source-binding.json` | **INVALID**, captured 2026-10-11 11:30:06 UTC. Timed out after 1,800.168 seconds; child exit -9, capture exit 2; 929 actual discovered IDs, missing COMPLETE/results.xml, zero official test results. Twelve observed log failures below do not form a complete result |
| Six-case baseline diagnostic r1, 60-second watchdog | `validation/targeted-merged-baseline-six-r1/`: source binding, `targeted-result.json`, server/command logs and `driver.exit` | **INVALID_OR_TIMEOUT**: NativeRecipeEdits startup watchdog; zero tests. Recorded server process exit 1; wrapper driver exit 0 is not success. Source/heaps/case timeouts unchanged |
| Six-case baseline diagnostic r2, same configuration | `validation/targeted-merged-baseline-six-r2/`: source binding, `targeted-result.json`, server/command logs and `driver.exit` | **INVALID_OR_TIMEOUT** again before tests: zero tests, server process exit 1, wrapper driver exit 0. Retained separately from r1 |
| Six-case baseline diagnostic, temporary 180-second watchdog | `validation/targeted-merged-baseline-six-watchdog180-r1/`: `source-binding.json`, `helper-config-only.diff`, `targeted-result.json` and complete logs; helper SHA256 `45332e93b1d57bf4bbdb4f49b6a3a0a7060233803135b9b1a5c7e0d0cc8fccc8` | **PASS**, six exact targeted IDs confirmed by metadata/official lime markers; force-load cleanup and normal server exit 0. Only temporary server watchdog changed; source, heaps and case timeouts unchanged. `full_gate=false`; does not replace the official complete baseline |
| Complete actual combined-main baseline | Original immutable `validation/merged-main-native-r1/summary.json` and preserved evidence | **UNAVAILABLE / BLOCKED**: the sole full baseline is INVALID. No 929-ID baseline rerun is planned; isolated diagnostics cannot supply a complete baseline |
| Candidate integration / compilation | `validation/implementation-r3-applied.json`, r4 compile binding, `validation/integrated-r4-source-proof.json` | **PASS**: code, generated recipe, three own EOF appendices and report applied. Verified 67,633 modern entries at tree `94c807fc3c3d1c7748a001e5a4e79980bd317606`, 21,743 legacy blobs/modes, fsck 0, zero errors. Only final result-document refresh/tree binding remains **PENDING** |
| Focused core | `./gradlew :core:test --tests org.gt6modern.core.machine.storage.StorageInserterScanTest` | **PASS**: 7 tests, 0 failures/errors/skips; fresh `:core:test`, retained XML and command in `validation/focused-r1/`. |
| Focused platform/recipe | `./gradlew :neoforge:test --tests org.gt6modern.neoforge.machine.StorageInserterInteractionsTest --tests org.gt6modern.neoforge.data.StorageInserterCraftingRecipeProviderTest` | **PASS**: 15 interaction + 10 recipe tests, 0 failures/errors/skips; fresh `:neoforge:test`; both native holders also compiled in `:neoforge:compileJava`. Combined focused invocation exited 0 in 2m36s. |
| New native r3 targeted run | `validation/targeted-inserter-r3-watchdog180-r1/`: source binding, `targeted-result.json`, `terminal-analysis.json`, complete server/command logs | **FAIL: 19 PASS / 2 FAIL**, 21 exact metadata/official-marker results. Cleanup true, server exit 0; explicit temporary 180-second server watchdog, unchanged case timeouts, `full_gate=false`. Both failures retained below |
| r4 fixture compile | `./gradlew :neoforge:compileJava`; exact options/path hashes in `validation/compile-r4/binding.json`, `gradle.log`, `exit.txt` | **PASS**, 29 seconds, exit 0; one task executed, two up-to-date. Only the two native holders changed; this is compilation, not native passage |
| New native r4 targeted rerun | `validation/targeted-inserter-r4-watchdog180-r1/`: `source-binding.json`, `targeted-result.json` and complete command/server logs; same 21 exact target IDs | **PASS, 21/21**, every exact metadata record and official lime marker confirmed. Force-load cleanup true, stop command sent, server exit 0. Temporary 180-second watchdog with unchanged heaps/case timeouts; `full_gate=false`. Does not replace full native capture |
| Official datagen first run | Official `:neoforge:runData`; binding/log/exit in `validation/datagen-r1/` | **PASS**: actual `datagen-r1` exited 0. Exactly one new 6,085-byte `b04/storage_inserter.json`, SHA256 `3acea7bcca14fd28ae128c4b07640f15add3728811a26dc3219959ff4b266efb`; all 47,489 old generated files unchanged in content/mode and no deletion. |
| Official datagen second run | Same official invocation; binding/log/exit in `validation/datagen-r2/` | **PASS**: actual second generation exited 0; all 47,490 output files exactly match round one by SHA256/size/mode, no additions/deletions, official `written: 0`. |
| Full Java tests | `./gradlew test build --rerun-tasks`; exact options/source binding and complete XML/hash inventory in `validation/full-java-build-r4-r1/` | **PASS**: 4,152 tests, zero failures/errors/skips; core 1,995, NeoForge 1,826, migration 328, localization 3. All four test tasks freshly executed, no reused test results |
| Full build | Same combined invocation; `validation/full-java-build-r4-r1/summary.json`, `gradle.log`, `exit.txt` and `jar-binding.json` | **PASS**: 56 actionable tasks, all 56 executed; BUILD SUCCESSFUL in 30m44s, exit 0. Binary/source JAR sizes and SHA256 are recorded below |
| Python gate regression | From stage root: `PYTHONDONTWRITEBYTECODE=1 python3 -m unittest discover -s source/qa/tests -p test_gametest_gate.py -v`; `validation/python-r1/unittest.log` | **PASS**: 53 tests in 1.554 seconds, `OK`, exit 0 |
| Candidate full native | `python3 qa/gametest_gate.py run --timeout 1800`; exact source/launch binding in `validation/candidate-native-r4-r1-launch/`, report in `validation/candidate-native-r4-r1/`, terminal analysis in `validation/candidate-native-r4-r1-terminal-analysis.json` | **COMPLETE / VALID, with required failures**: 950 tests = 942 PASS + 8 required FAIL; 0 optional/skip; COMPLETE/XML present, `errors=[]`, no timeout, 1,156.825 seconds, child/capture exit 1. All 21 new cases and prior six diagnostic cases PASS. Default 60-second watchdog; no full rerun planned |
| Two full-run failures, isolated diagnosis | `validation/targeted-two-full-failures-r4-watchdog180-r1/source-binding.json` and `targeted-result.json`; unchanged executed tree `13c200071e3155139691a39828eac7fc8e98e704` | **PASS, 2/2**, each exact metadata/official lime marker; cleanup true, stop sent and server exit 0. Temporary watchdog 180,000 ms, original case timeouts/heaps, `full_gate=false`. The full-suite/isolated difference remains unexplained; formal 942/8 and comparison BLOCKED remain unchanged |
| Official per-ID comparison | Requires complete valid actual and baseline summaries | **BLOCKED / NOT EXECUTED**: candidate is now complete, but baseline r1 remains INVALID. No compare exit 0, no-regression conclusion or count-based waiver is available |
| Integrated protected-source/resource check and final binding | `validation/integrated-r4-source-proof.json`, `validation/validated-r4-source-proof.json`, expected manifests and full-build/native bindings | **VERIFIED**: build tree `94c807fc3c3d1c7748a001e5a4e79980bd317606`; executed native tree `13c200071e3155139691a39828eac7fc8e98e704`; 67,633 modern entries and 21,743 legacy blobs/modes, zero errors/fsck 0. Final publication/result binding remains **PENDING**, recorded externally after the owned document refresh |
| Exact-source backup/readback | Final archive/manifest and official consumer-readable readback: **PENDING** | **PENDING**; earlier partial checkpoints do not establish final-source recoverability |
| Publication and independent exact-head review | Commit, remote branch/head, draft PR, requested review and response links: **PENDING** | **PENDING**; no merge or whole-B04 completion claim |

The original baseline and completed official candidate full run both used the 1,800-second capture limit and default 60-second native watchdog, Java 21.0.12.1 / NeoForge 21.1.230, 5 GiB native heap with the recorded trust-store setting, 1 GiB Gradle heap, one worker and no parallel execution. The full candidate run is complete and will not be repeated. The temporary 180-second watchdog applies only to the separately identified isolated diagnostics/targeted runs, with original heaps and case timeouts. Capture and comparison are separate: the candidate capture is valid with eight required failures, while comparison remains BLOCKED by the invalid baseline.

#### Full-build source and JAR binding

`validation/full-java-build-r4-r1/summary.json` records 4,152 passing Java tests, zero failures/errors/skips, four fresh module test tasks and all 56 build tasks executed in 30m44s with exit 0. `full-source-binding.json` identifies the 67,633-entry integrated tree `94c807fc3c3d1c7748a001e5a4e79980bd317606`; the completed `validation/integrated-r4-source-proof.json` verifies every modern blob/mode and all 21,743 pinned legacy blobs/modes, with no errors and fsck 0. The earlier source-binding file's pending audit note is superseded by that completed proof.

| Built artifact | Bytes | SHA256 |
| --- | ---: | --- |
| `neoforge/build/libs/gt6modern-neoforge-0.0.1-dev.jar` | 38,766,019 | `946e09fea2aa65bed7d000e32b19be7b17919b7a11ca8fc4937e8488a8aa0048` |
| `neoforge/build/libs/gt6modern-neoforge-0.0.1-dev-sources.jar` | 33,864,713 | `4da99f84f179aac0f3b423f419d205cff4c9182960abab1ca52547c8f3cad095` |

These are actual built artifacts recorded in `jar-binding.json`, with generated recipe SHA256 `3acea7bcca14fd28ae128c4b07640f15add3728811a26dc3219959ff4b266efb`. The latest executed-source receipt `validation/validated-r4-source-proof.json` records tree `13c200071e3155139691a39828eac7fc8e98e704` after the earlier documentation refresh, without changing the built production/recipe content. This update changes only the same documentation results and preserves the original ledger prefixes. Final publication/result bindings are recorded externally; completed source/JAR verification remains valid for its recorded artifact.

#### Completed official full capture and unresolved failures

`validation/candidate-native-r4-r1/summary.json` was captured at 2026-10-11 13:25:40 UTC and reports `status=complete`, `errors=[]`, `timed_out=false`, duration 1,156.825 seconds and process exit 1. `COMPLETE`, native `results.xml` and `discovered.tsv` are all present. The exact result is **950 unique tests: 942 PASS, 8 required FAIL, 0 optional failures, 0 skips**. `validation/candidate-native-r4-r1-terminal-analysis.json` verifies every new-stage result: all 21 Inserter cases PASS in the full run, including acquisition, both corrected fixtures and all three lifecycle cases.

| Required failed runtime ID | Actual assertion, excluding randomized leading structure coordinates | Current classification |
| --- | --- | --- |
| `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` | `natural gate requires normal terrain` | Actual environment prerequisite FAIL |
| `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` | `Natural ore lifecycle requires normal terrain, not flat fixtures` | Actual environment prerequisite FAIL |
| `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` | `Natural layer lifecycle requires normal terrain, not flat fixtures` | Actual environment prerequisite FAIL |
| `verifytreeproductsafteractualserverrestart` | `restart verification refuses same-JVM prepare/verify; stop and restart required` | Actual restart prerequisite FAIL |
| `naturaloverworlddepositlifecycle` | `not the natural world seed: expected 602214076000 got 0` | Actual B01 fixed-seed prerequisite FAIL |
| `naturalnetherdepositlifecycle` | `not the natural world seed: expected 602214076000 got 0` | Actual B01 fixed-seed prerequisite FAIL |
| `crosschunkdoublechestpartnerunloadrejectsextenderfacade` | `host MachineBlockEntity not rebuilt yet` | Existing case; cause UNRESOLVED. Not established as a prerequisite, flake or regression |
| `realchunkunloadrebuildscatalogcomponentandpreservesstacks` | `Test timed out before sequence completed` | Existing case; cause UNRESOLVED. Not established as a prerequisite, flake or regression |

The following six cases now actually PASS in this official full candidate capture: `forwardedbridgelightcoordinates`, `physicallyunloadeddrawerreloadswithsavedcontentsandstaleviewsreject`, `tpsmeterrealchunkunloadstopsoldpostcommits`, `catalogclockphysicallifecycle`, `spawnerclockphysicallifecycle` and `drumclockphysicallifecycle`. Their earlier failures in the INVALID baseline and isolated diagnostic results remain preserved. This observation is not an official baseline-relative comparison: the original baseline has no complete per-ID results, and the official compare command has not been run. **Comparison is BLOCKED; no exit 0, no-regression statement or failure allowlist is supplied.**

The isolated run of both unresolved full-run failures completed **2/2 PASS**, recorded in `validation/targeted-two-full-failures-r4-watchdog180-r1/targeted-result.json`. Both `crosschunkdoublechestpartnerunloadrejectsextenderfacade` and `realchunkunloadrebuildscatalogcomponentandpreservesstacks` have exact initial metadata and official lime markers. The run is bound to unchanged source tree `13c200071e3155139691a39828eac7fc8e98e704`, with temporary watchdog 180,000 ms, original heaps/case timeouts and `full_gate=false`; force-load cleanup succeeded, stop was sent and server exit was 0. This is separate isolated evidence. It does not establish why the full suite failed, classify the failures as flaky/prerequisites, change the formal 942/8 outcome or supply the blocked baseline comparison. The formal full suite will not be repeated.

#### Baseline INVALID and observed failures

The 2026-10-11 11:23 UTC read-only diagnostic snapshot recorded the first nine failures. The final preserved log adds three clock-lifecycle failures, for 12 observed failures. Official `validation/merged-main-native-r1/summary.json` reports `status=invalid`, `timed_out=true`, duration 1,800.168 seconds and child exit -9; the capture exited 2. `validation/merged-main-native-r1-preserved/terminal-analysis.json` binds 929 registered IDs and zero official test results because results.xml and COMPLETE are absent. Do not report 917 PASS / 12 FAIL, 920 PASS / 9 FAIL, or any completed per-ID baseline. The earlier nine-failure diagnosis remains history rather than the terminal result.

| Actual runtime ID | Observed failure | Classification supported now |
| --- | --- | --- |
| `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks` | Natural gate requires normal terrain | Actual environment prerequisite FAIL |
| `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` | Natural ore lifecycle rejects flat fixtures | Actual environment prerequisite FAIL |
| `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce` | Natural layer lifecycle rejects flat fixtures | Actual environment prerequisite FAIL |
| `verifytreeproductsafteractualserverrestart` | Same-JVM prepare/verify refused; actual stop/restart required | Actual environment prerequisite FAIL |
| `naturaloverworlddepositlifecycle` | Expected seed `602214076000`, got `0` | Actual B01 fixed-seed prerequisite FAIL, before deposit checks |
| `naturalnetherdepositlifecycle` | Expected seed `602214076000`, got `0` | Actual B01 fixed-seed prerequisite FAIL, before deposit checks |
| `forwardedbridgelightcoordinates` | Initial natural reading should be `0/15` | Unclassified; actual raw brightness was not logged |
| `physicallyunloadeddrawerreloadswithsavedcontentsandstaleviewsreject` | Old drawer BE was not unloaded | Unclassified; null FULL lookup alone did not establish physical BE removal |
| `tpsmeterrealchunkunloadstopsoldpostcommits` | No machine BE after reload | Unclassified; final message may follow the fixture's cleanup, so it does not establish production data loss |
| `catalogclockphysicallifecycle` | `oldSensor not removed` | Unclassified lifecycle failure observed after the nine-failure snapshot |
| `spawnerclockphysicallifecycle` | `oldSensor not removed` | Unclassified lifecycle failure observed after the nine-failure snapshot |
| `drumclockphysicallifecycle` | Test timed out before sequence completed | Unclassified sequence timeout observed after the nine-failure snapshot |

`validation/light-baseline-analysis.md` records the earlier read-only source/log comparison for bridge light, drawer and TPS. Those three test files are byte-identical to prior passing trees, but combined batch order, placement and asynchronous chunk/light work changed. That evidence does not establish flakiness or prove a production regression. The old B01 12-ID gate does not cover these cases or the two fixed-seed cases. Case assertions/timeouts, seed, heaps, source and acceptance rules were not altered; the isolated diagnostic server-watchdog change is explicitly recorded below. After the terminal INVALID result, an original-configuration diagnostic covered bridge light, drawer, TPS, catalog clock, spawner clock and drum clock. The original 60-second startup watchdog stopped both first and same-configuration retry runs in `NativeRecipeEdits` before any test: both are INVALID with zero test results. A temporary 180-second server-watchdog helper then passed all six, each bound to its exact initial metadata and official lime marker; cleanup and server exit were successful. Case timeouts, heaps and source were unchanged. This isolated result remains separate from the failed full capture and does not establish a shared cause.

#### First new-native run and r4 fixture corrections

`validation/targeted-inserter-r3-watchdog180-r1/terminal-analysis.json` records 21 actual cases, 19 PASS and these two FAIL results. The source-binding SHA256 is `9ed948badc9531c99358deaf3eed8dd8800e0b80a3a05e0147d6549e2859b8df`. The complete per-ID metadata and official markers remain in `targeted-result.json`; cleanup true and server exit 0 establish orderly teardown, not overall test success.

| r3 failed runtime ID | Actual assertion | Isolated cause and exact r4 correction |
| --- | --- | --- |
| `realfloorcarpetcollisionfacingandsevenheightrules` | `vertical scan bound at 7` | The official GameTest BARRIER roof lies at marker-relative Y8. Template origin is marker +1, so the roof occupied the intended scan height 7. Set `skyAccess=true` only on this case; retain all original floor/carpet/facing/height assertions and production scan bounds |
| `replacedsourceandconsumedtargetcannotacceptstaletransfers` | `consumed-target remainder: count or complete components changed` | The common fixture also exposed an eligible empty upper store at scan height 3, which legitimately accepted the four items after the lower owner was consumed. Seal only this case's upper store with existing `MODE_SEALED`, assert zero count/partial/filter, snapshot its complete saved state and require it unchanged after denial/replacement. Keep the original remainder, consumed-owner, stale-handler and conservation assertions |

Only the two native holders change, with the exact diff retained in `candidates/native-fixture-r4.diff`. No production fix, recipe change, new stop state or relaxed assertion is introduced. `validation/compile-r4/` establishes compilation PASS. The subsequent `validation/targeted-inserter-r4-watchdog180-r1/targeted-result.json` establishes **21/21 targeted PASS**, including both corrected cases. All exact metadata/official lime markers, force-load cleanup, stop command and server exit 0 are retained. The original r3 19/2 result stays unchanged; the r4 rerun still has `full_gate=false`, temporary 180-second watchdog and original heaps/case timeouts.

The r3 passes include real main-hand/bulk interaction, filtered/deferred order, automatic exclusions/max1, components/capacity/partial units/overflow, six clicked faces, neighbor order/corridor, target front gates, actual WorldBorder permission denial/recovery, cover-item deposit/saved-cover removal, server authority and serial two-player conservation. They also include `fournaturalwelderssupplypackingandsurvivalinsertercraftplacementanduse`: four actual Welders each perform four unchanged 576-tick cycles (16 real production cycles total, 2,304 processing ticks per parallel Welder), followed by native packing, survival crafting, placement and deposit. Both `targetnonfullandphysicalreloadpreservestatewithoutloading` and `sourcenonfullrejectsauthorityandcurrentclickrecovers` passed. These are actual first-run results, and all were observed passing again in r4. The two original failed cases remain FAIL in the r3 record even though their corrected r4 executions passed. Neither targeted run closes upstream survival acquisition or substitutes for the official full gate.

#### Attempts that must remain visible

- Preserve the original combined-main r1 INVALID capture, full console and unchanged-source binding in `validation/merged-main-native-r1-preserved/`, including `terminal-analysis.json` and copied launch evidence. It is not replaceable by a later successful run or an isolated sample.
- Preserve every subsequent failed or INVALID compile, focused, datagen or native attempt with exact source binding, command, raw exit and reason. Append actual records here when they occur; do not overwrite a failed attempt directory. Retained attempts now include the two zero-test default-watchdog diagnostic failures, the temporary-watchdog six-case PASS, focused-r1 PASS, both datagen runs PASS and Python-r1 PASS. Retain the r3 new-native 19 PASS / 2 FAIL terminal record and r4 compile PASS as separate attempts. Retain the r4 21/21 targeted PASS result separately, with exact metadata/markers and successful teardown. The completed full Java test/build and JAR binding are retained separately. Preserve the completed formal 950-case 942/8 capture, required-failure exit 1 and all evidence files. Keep the later two-case 2/2 isolated PASS and its successful teardown as separate evidence; the full-suite difference is still unexplained. No full-suite repeat is planned.
- A real prerequisite failure is still FAIL. Use exact-ID/message comparison against a complete actual merged-main baseline, never the former four-failure count or any new nine-failure allowlist. A timeout, missing marker/XML, incomplete discovery or process-status mismatch remains INVALID.

### Documentation updated

The owner has applied the named EOF appendices to `LEGACY_MAPPING.md`, `PARITY_MATRIX.md` and `DECISIONS.md`, together with this new report, before the verified integrated build. The decision is titled **B04 Storage Inserter32751**, leaving D171 and all B01/thermal/portal history intact. This result update replaces only those same owned appendices/report; the owner preserves each baseline prefix. No older sections, aggregate totals, owner claims or unrelated documentation are replaced. Initial repository application and the executed-source proof are complete. Final publication/result binding will be recorded in a separate receipt after this result update.

### Risks / TODO

- Official comparison remains BLOCKED and unexecuted because the combined-main baseline is INVALID. The completed candidate has eight required failures; no count is an allowlist and no no-regression claim is made.
- Both existing cases passed in the separate unchanged-source isolation, but the full-suite/isolated difference remains unexplained. Their full-run causes are unproved; neither is labelled flaky or a prerequisite. The full capture remains 942 PASS/8 required FAIL, with all 21 stage cases PASS; it will not be rerun.
- B02 tool manufacturing and complete natural-resource-to-gem acquisition remain upstream gaps. The supplied-input Welder/crafting consumer test cannot close them.
- Same-JVM physical lifecycle and serial in-process server actors do not prove independent restart, TCP multiplayer or disconnect behavior. Own loaded scanner evidence does not certify arbitrary downstream callbacks.
- Final external result binding, backup/readback, draft PR and independent exact-head review remain PENDING. A draft review may present these exact gaps to Codex; it must not claim ready-for-merge, no regression or whole-B04 completion.

### Next task

Present this same stage for draft independent review with the completed 2/2 isolation, the unchanged formal eight failures, unresolved full-suite difference and blocked official comparison. Publication/review have not yet been executed. No full-suite repeat or subsequent B04 implementation is begun.

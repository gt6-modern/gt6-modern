# B04 Mechanical Safe family stage — candidate 2026-10-12

## Task
B04 — Complete60-material Mechanical Safe family, mapped storage/inventory scope. KeyLocked Safe remains separate. This functional stage does not close B04.

## Changed
- Exactly60 registered source-material identities, including compatibility Lead representative2000179 and59 new IDs2001–2059.
- Shared fifteen-slot gameplay core/runtime, world-only owner UUID, source first interaction and sneak placement semantics, no automation handler.
- Dedicated six-facing shell for only this family; real server menu and native nonowner removal gate, source cover/front rules, wrench quality/wear and inventory-first shell harvest.
- Source PGP/GOS/PGP crafting for all60 existing materials/forms, including both ANY.W members; source15-slot GUI, material-tinted six-texture model and canonical translations.
- Unit and native tests for acquisition, owner/menu authority, component persistence, old64-stack compatibility, explosion scattering, genuine chunk reload and opt-in three-process restart.

## Legacy references
Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java`: L102 aMachine wrench; L134 Mechanical Safe template; L186–245 all60 metalset calls.
- `gregtech/tileentity/inventories/MultiTileEntitySafeMechanical.java`: world owner UUID, first allowInteraction and sneak placement.
- `gregapi/tileentity/inventories/MultiTileEntitySafe.java`:15 slots, GUI/front, no sided access, explosion override.
- `gregapi/tileentity/base/TileEntityBase05Inventories`, `TileEntityBase09FacingSingle`, covered interaction superclass; `gregapi/block/multitileentity/MultiTileEntityBlock`: complete explosion/removal call chain.
- `gregapi/gui/ContainerCommon.java`: fifteen-slot source geometry.
- `gregtech/items/tools/machine/GT_Tool_Wrench`, MonkeyWrench and electric variants; `gregapi/item/multiitem/MultiItemTool`; `gregapi/GT_API_Proxy`: quality, wear, collection semantics.
- `gregapi/data/ANY.java`: W includes ordinary and sintered tungsten.

## Behavior preserved
15 ordinary inventory slots; all source material identities and component inputs; normal unowned/sneak-owned placement; persistent exact UUID owner without offline expiry; first real side/tool/mining interaction claims; front-only GUI in all six directions; no item/fluid automation; wrench/monkey harvest roles and source wear; loose contents once on break/explosion; empty independent shell.

The explosion override is not a content-destruction contract. It calls setToAir and therefore breakBlock scatter, bypassing the generic inventory's randomized trash step. Test expectations follow the full call chain.

## Intentional differences
- Keep the already-shipped representative's maximum item stack64 to preserve valid modern saved stacks. New materials use source16; every placed safe still has15×min(64,itemLimit).
- New world NBT is versioned modern state, not promised legacy1.7 raw-NBT compatibility. Invalid owner-bearing payloads remain unavailable and preserve original data on resave.
- Exact material-dependent continuous mining speed remains at the existing modern integration: B02 has no mToolSpeed profile interface. Source tool identity/quality/payment/drop rules are implemented; timing parity is not claimed.
- Native server owner removal gate also applies in creative; no admin bypass is added.

## Validation
The initial standalone candidate passed official catalog generation and production/test compilation (BUILD SUCCESSFUL,1m31,15executed), producing1454 definitions with60 distinct Safe materials. An earlier invalid Gradle project path failed before task execution and was corrected. The integrated results below supersede that standalone count.

Integrated with exact Bookshelf/BottleCrate production commit0c0cd6b0 in a separate worktree; later documentation-only acceptance commits through255187d7 are preserved. Independent integration review confirmed all1400 baseline IDs survive, only the Lead representative changes its intended material/hardness/resistance, and47 prior family-specific source/resource files remain byte-identical.

- Official catalog generate+verify passed:1459definitions,60safe materials, digest648ce5d8de875b4ab86af6556ceca769dc1141b25c7f253d498604f892fa1103. The initial static merge was not used as generation evidence.
- Official runData passed after adding the two missing strict Chinese literal pieces. A second complete run wrote0 files; all47,858 resource payload hashes were identical. Exactly60 component-backed safe recipes and60 concrete bilingual material names are generated.
- Official ReviewedContent generate+verify passed, digest707b7858176733bf8fd470b1bedf1dd1f7aa5ac622fbbdd920dd2d7c220028c2. Official visual manifest/check:9245blocks,10families,0skipped.
- Focused core10 passed. Platform61 passed in r2; after restoring dormant LootCrate32110 as the exact generic negative and adding a separate Safe assertion, all17 cases of the affected class passed. Migration8 unchanged cases passed and the2 identity cases passed after updating the precise expansion exclusion set.1387 unrelated baseline rows remain byte-identical. These are combined focused results, not a fresh full-suite pass.
- Unchanged locale/UI gates passed:3locale catalogs/30,641translations and7reviewed screens. Earlier failure logs remain recorded:missing Chinese pieces, obsolete generic-Safe assertion, and stale two-wood-only byte-preservation lock.

Read-only independent static review checked production source/API contracts against pinned source and cached NeoForge21.1.230 source. It identified missing wrench shell auto-collection; the candidate now implements the narrow inventory-first playerDestroy path. Source tooling verifies harvest eligibility is determined before removal/payment.

`git -c core.whitespace=cr-at-eol diff --check`: passed before initial freeze. All edited/new implementation paths are checked against the approved354-path list. Asset hashes/dimensions and source/nonlogo provenance verified; legacy private checkout HEAD/tree verified clean.

Native actors are ordinary in-process ServerPlayer packet listeners. They are not independent TCP clients, login/logout sessions, or proof of concurrent-client networking.

### Targeted native and restart acceptance
- Ten exact official native-command targets passed on commit `121f923bac914f7cc89e645a4eba23a6bfbb03f6`, tree `e4502d6a303c310e85291aeecdfd7a7f72ee89af`. The server stopped normally with exit0; source remained unchanged. This is targeted development evidence, not a default full-native gate.
- Real survival CraftingMenu acquisition/place/open covered all60 materials. The other cases prove all15 component slots, all6 faces and unsided automation refusal, first-side claim and front-only menu, cover prohibition/rotation, wrench quality and physical fees, native nonowner destruction denial, one-shell collection, old64-stack saves, actual explosion scatter and physical chunk eviction/reload.
- Three distinct server processes passed prepare, restored offline-owner harvest, and second-restart duplicate prevention on the same exact source. Each process completed normal save/stop/exit0. Six material hosts retained their six directions and exact owner UUID; the restored stranger could not remove them. Owner harvest recovered each of6 empty shell identities,21 diamonds and6 individually authored book identities exactly once. The third process verified no remaining hosts, late entities, duplicate drops or owner-bearing items.
- Receipt/log evidence is retained as `safe-native-r1/targeted-result.json`, `restart-r1/receipt.json` and the associated native/phase logs. A normal exit alone is not a test pass.

The dependency's separately captured default suite used Bookshelf/BottleCrate source72903920/treeaa642414, before Safe:1046 actual results,1040 PASS and6 required environment/restart prerequisite failures (VALID FAIL), including all24 new wood-family cases PASS. Its external report is `b04-combined-formal-native-20261012/REPORT.md`; it is not all-green evidence for this later candidate. The Safe default full-native suite was not rerun.

Complete unfiltered `test build` passed on `095d52f30c32feae50f102d9c44db7bf9da0722e`, tree `76d60968e53db9c36c87eb15de5c547564ed3905`, with source unchanged and normal exit0. The effective4410 tests contain4407 fresh cases (core2046, NeoForge2029, migration332) plus3 localization cases FROM-CACHE; failures/errors/skips are all0. The invocation also passed aggregate catalog, ownership, locale, UI and resource verification. This source differs from the native/restart-tested121f only in three documentation files, including inherited final BottleCrate evidence.

### Inherited BottleCrate review fixes
The candidate also carries PR407's published follow-up `93af951e51a79be7867da6d9ef2022cb796639b6`, tree `73c498de11365c5376ee62706daca6ac7d66fe28`: unchanged empty-cell main-hand interaction now permits offhand evaluation, and empty crate harvests retain fresh-item component identity for stacking. All7 changed production/test files are BottleCrate-specific and are copied byte-for-byte from its validated dependency candidate; the9-path dependency change also includes its two evidence documents. Its29 focused unit cases and12 targeted native cases passed on that dependency candidate and are inherited evidence, not a rerun on this assembled Safe tree. Mechanical Safe production, its shared dispatch/menu/automation paths, catalog/resources and test files are unchanged. The4410-case aggregate and10-native/3-process Safe results above retain their stated source bindings; no new aggregate pass is inferred after this dependency-only integration.

Pending: independent PR review and package-level multiplayer/client acceptance. Official generation, focused unit coverage, locale/UI gates, integrated compilation, targeted native gameplay and three-process persistence have passed as described above.


## Documentation updated
LEGACY_MAPPING.md, DECISIONS.md, PARITY_MATRIX.md and topics/ASSET_PROVENANCE.md.

## Risks / TODO
Independent PR review and package-level client/multiplayer acceptance remain pending. B02 material/tool mining-speed and upstream component-manufacturing chains are separate interfaces; acceptance supplies the source-required registered component forms. The60 materials are not deferred merely for being multiple data rows.

## Next task
Continue this same B04 stage through validation and independent draft-PR review; no new package begins.

## PR408 review repair: migrated front covers (2026-10-13)

[Codex P2](https://github.com/gt6-modern/gt6-modern/pull/408#discussion_r4254430211) on published head `2e498441a02025f0447fd6ba0012f107eadc99c7` correctly identified that old generic Lead-safe world saves could contain a paid cover on their facing side. Unfiltered restoration made that cover intercept the new front menu. The old `93af951e` generic registration and `MachineBlockEntity.canInstallAttachment` permit this save; this is a supported modern upgrade, not a claim of raw 1.7 world migration.

Production repair uses the existing SideAttachmentComponent versioned codec and cover-drop API. Only the current front is displaced into inactive recovery; valid side covers keep their identity, configuration and state. The first server tick returns it once, removal drains it when destruction happens first, and pre-tick saves retain the pending payload. Normal post-refund saves omit the pending payload. Existing ownership and new-cover restrictions are unchanged. Pinned source `TileEntityBase06Covers.onTickFirst` calls `checkCoverValidity`, which ejects faces rejected by `MultiTileEntitySafe.allowCovers`.

Prepared source `b7b3bed9acbd68d8abd094a44c1c7c4e784e272a` adds two unit cases and native targets `migratedleadfrontcoverdoesnotblockmenuandrefundsonce` and `migratedleadfrontcoverreturnsbeforefirsttickbreak`. The existing three-process acceptance keeps its six-shell/21-diamond/six-authored-book checks and adds one Lead host in a FULL-only chunk: process A saves the still-pending recovery without allowing a refund tick; process B activates the chunk and collects one paid cover; process C verifies no repeated refund and preserved legal covers/owner. This fixture uses the shipped generic-host envelope with no safe runtime payload.

The coordinated combined source `532bc2d4b10c22f1cb33a13a33ef39da18633f41`, tree `93e666cfe74feed56cd727a12e7fbd75430dd985`, contains this repair plus the independently developed B04 stages. Its complete unfiltered Java `test build` passed: 4,625 effective cases, with 2,188 NeoForge cases executed and 2,437 cases UP-TO-DATE. The preceding three-class focused run passed 35 cases including MachineBlockEntityTest. The first repair execution exposed two test-fixture failures from constructing an unregistered Block after registry freeze; follow-up `b649719cc7dec8984e2a7ad4f7bc04a362839de8` selects the real registered Safe block and host, preserving every assertion. Earlier failure logs/XML remain retained. These are exact combined-source results, not a fresh full test run on the standalone Safe branch. On that same frozen combined source, all 12 Safe targeted native cases passed, including both migration cases; the server stopped normally with exit0 and unchanged source. The larger 51-case invocation retains its three Conveyor-specific failures and overall FAIL status rather than being relabeled all-green. Enhanced Safe restart A/B/C then passed in three independent processes with distinct process tokens and normal save/stop/exit0. In addition to the unchanged six-shell/21-diamond/six-book accounting, the saved FULL-only migration chunk retained one pending paid cover until process B, returned it once, kept five legal covers and the owner, and produced no repeat refund after process C. Startup watchdogs are diagnostic; this remains targeted/restart evidence, not a default full-native run. Receipts, failed-round XML, complete logs and the final saved restart world are retained. Earlier validation above retains its original source bindings.


## PR408 second review repair: unreadable recovery payloads (2026-10-13)

[Codex P2](https://github.com/gt6-modern/gt6-modern/pull/408#discussion_r4254870248) on `1c73267d48f31ad5ab39bd433b1407a70784d42a` correctly identified an uncaught strict-codec exception in `loadAdditional`. Truncated pending covers, unavailable attachment registrations or future schemas could prevent the host from restoring. A present non-compound payload was also previously ignored.

Prepared production/test source `d041b91c432f41653b7bd4ee079f3564bf71c12a` contains four paths. Both persistent slots load through off-host staging and catch; partial components are discarded while original unreadable Tags are copied unchanged on resave. The independent quarantine slot preserves an opaque original when a valid old front must also be returned. Fully decoded records drain once, separately; unreadable records never fabricate items. A later successful decode after registration/payload restoration clears the removal guard and returns that paid record once. Owner UUID and all fifteen inventory slots are unaffected.

Native player destruction is denied while unreadable data remains. Explosion rejection happens in `onExplosionHit`, before the official 21.1.230 implementation emits shell loot and invokes `onBlockExploded`. Owner menu access stays available, and nonowners remain denied. This does not protect against administrative or third-party forced replacement. Logs explain the required restoration and reload; the implementation does not claim to repair unknown schemas automatically. If both slots are occupied and an externally supplied third live front is present, all records remain saved and removal is denied; that live front may still intercept the menu. Supported migration saves do not create this saturated state.

Three new unit cases cover six malformed-payload forms in each slot, opaque/new-front coexistence, and saturated input without overwrite. Two native targets are `unreadablepaidcoverpreservesownerinventoryandrejectsharvestandexplosion` and `readablequarantinereloadrefundsoncebesidenewdisplacedfront`. They exercise six-facing owner inventory use, native harvest and both explosion modes without deletion/free shells, unchanged raw resave/reload, known-cover refund beside opaque data, restored readable quarantine, repeated reload and successful subsequent harvest. Independent source/API review and `git diff --check` passed. No JVM ran in the Safe worktree for this repair. Coordinated combined source `aa2ba6cf66cea69d75156797a4058fa3d21645d7`, tree `64ff6275960edadfdd28093eb6d7ce0478d528f7`, passed main/test compilation and all 30 MachineBlockEntityTest cases, including the three new cases. All 14 actual Safe native targets then passed with unchanged source and normal stop/exit0, including both new native targets. A fresh A/B/C invocation on that same source passed all three independent processes, with distinct tokens and normal save/stop/exit0. It re-proved the existing six-shell/21-diamond/six-book accounting and pending-cover refund across real restarts using the new guarded-loading algorithm; unreadable-slot and restored-quarantine permutations are covered separately by the new unit/native cases, not claimed as extra A/B/C world scenarios. No complete unfiltered Java rerun is claimed on `aa2ba6cf`; the earlier 4,625-case full result remains bound to `532bc2d4` above.

Evidence is retained under `pr408-unreadable-cover-fix`: the focused log/XML/summary, complete `targeted-safe-quarantine-r1` receipt/logs, `safe-restart-r2/receipt.json` and its three logs, and the latest final normal-save world. A separate validation-only Git bundle preserves exact `aa2ba6cf` and is not included in the product PR delta. The product repair contains only the four source/test paths plus this report and the three existing contract documents; it carries no Conveyor, Keyed Safe or coordination-document changes.


## Main integration preparation (2026-10-14, incomplete)

Prepared a normal unresolved merge of main `867a6ae477f63c43e0242821f2b87df1a056f2e6` into existing Safe head `0c1e1b0f85dcf61d4565d58b02709c9d1a7287a9`, with true merge-base `93af951e51a79be7867da6d9ef2022cb796639b6`. No integration commit or publication exists yet. Main includes merged PR407 and its fixed 27-integer Bottle Crate display projection, large-component packet regressions, Bookshelf wrench/compact visuals, and Filter follow-up fixes. The shared MachineBlockEntity and tests textually merge with Safe ownership/facing, staged unreadable paid-cover quarantine and exact-once recovery. Parity prose retains both sides' source-bound evidence.

Four generated JSON conflicts remain unresolved pending official generation and its deterministic second pass: community-translation-reconciliation.json, localization-qa.json, reviewed-content-manifest.json, and generated lang/coverage/zh_cn.json. The auto-merged en_us/zh_cn locale catalogs also require official verification. They are not hand-reconciled or accepted as final output.

This preparation ran only Git/Python source and byte-preservation checks. JVM, Gradle, datagen, compilation, full Java tests/build, native tests and restart acceptance were NOT RUN because the earlier combined validation process lifecycle is unknown. Prior evidence above retains its exact original source bindings; neither this merge preparation nor the earlier clean review of Safe 0c1e1b0f supplies acceptance for a future integrated head. Fresh final-source validation and independent Codex re-review remain required.


## Official integration generation and verification (2026-10-14)

This update supersedes the incomplete generation status immediately above. On the exact pending Safe 0c1e1b0f + main 867a6ae4 merge, official runData and generateReviewedContent each executed twice in sequence. All four invocations passed with observed target Java processes, exit zero, no resource invalidation, and verified process termination. The second runData reported 47,858 files, zero writes and zero removals. All 47,897 generated payload files were byte-identical across the complete rounds; hash-cache metadata was excluded. The independent pinned legacy checkout, non-generated source bytes and Git index remained unchanged throughout.

Only the four previously conflicted generated JSON reports changed during generation. Both automatically merged locale catalogs were confirmed by official generation: canonical and translated keys are 15,320, including main's any_material translation. Relative to Safe HEAD the six authorized generated paths contain 11 insertions and 9 deletions. Counts and manifest digest were produced by the official generators, not manually reconciled.

The subsequent verifyMachineCatalog, verifyReviewedContent, validateLocales and verifyMachineUiExtractionGate tasks all executed and passed, with zero source or payload drift. Earlier failed executor attempts remain preserved as failures; one partial official run failed because its private data directory was outside the repository ancestry required by the legacy texture resolver. Moving only the external run directory under this checkout's ignored build directory fixed that input resolution, without a product change or symlink. Its partial output was retained and included in the cumulative comparison.

Compilation occurred as a generation prerequisite. Fresh integrated-source Java test/build, native tests and restart acceptance are NOT RUN; the generation and verification results do not substitute for those gates or final Codex re-review. Historical combined-source results above retain their original bindings.


## Retained combined-parent conflict evidence (2026-10-14)

The following excerpts are retained verbatim from parent `1c2e8096165a6ec75ff4949ba3fe760ead24a1a6` during integration with `1c50876cfe268c3a164d4b6fa7d0a149868f2c9b`. They describe their original candidate checkpoints, including pending gates later superseded by the source-bound evidence above; they are not current integration acceptance claims. No final combined Java/native/restart result is claimed here.

### Historical combined-parent excerpt 1

- Unit and native test candidates for acquisition, owner/menu authority, component persistence, old64-stack compatibility, explosion scattering, genuine chunk reload and opt-in three-process restart.


### Historical combined-parent excerpt 2

Initial standalone candidate: official `:migration-tools:generateMachineCatalog` and `:neoforge:compileTestJava` (including production compileJava) passed, BUILD SUCCESSFUL1m31,15executed; process exit0 formally read back. Generated catalog contains1454 definitions including60 distinct Mechanical Safe materials. No focused test, native test or full build has run for Safe. The first invocation used an invalid project path and failed before executing tasks; the corrected migration project-prefix invocation succeeded. Resource/data generation and integrated-tree validation remain pending; the parent retains the unique JVM lane.

Integrated with exact Bookshelf/BottleCrate production commit0c0cd6b0 in a separate worktree. Independent integration review confirmed all1400 baseline IDs survive, only the Lead representative changes its intended material/hardness/resistance, and47 prior family-specific source/resource files remain byte-identical.


### Historical combined-parent excerpt 3

Pending: native gameplay tests, three-process restart, full test/build, independent PR review and package-level multiplayer/client acceptance. Official generation, integrated compilation, focused unit coverage, locale/UI gates and static BottleCrate integration have passed as described above. A normal process exit alone is never reported as a test pass.


### Historical combined-parent excerpt 4

Validation pending as above. B02 material/tool mining-speed and upstream component-manufacturing chains are separate interfaces; acceptance supplies the source-required registered component forms. The60 materials are not deferred merely for being multiple data rows.

## Next task
Continue this same B04 stage through validation and independent draft-PR review; no new package begins.

## Live-cover preservation and accidental heat production review repair (2026-10-15)

Baseline source `37e4d695098738e05a1c16ffd7d59a31cd556c83`, tree `af7c2e6f590376fc5c28b139efd79e0949d3e3d1`, has both reviewed defects: failed live `covers` decoding drops the original record at save, and ordinary Safe ticks fall into the generic energy generator with default heat production 16/tick. This candidate preserves opaque live cover Tags with native-removal/installation guards and clears cached live attachments so they cannot be spent twice. Off-host decode and a Safe-only structural preflight protect live and both pending records. Supported owner/inventory access and independently decoded pending refunds remain usable. Outer-envelope quarantine continues to take precedence over every inner save and cached refund. Missing whole roots remain no-ops; supported authoritative absent-cover snapshots clear stale live state.

Safe ticks now return after attachment host-state refresh, before generic energy dispatch. Pinned legacy `MultiTileEntitySafeMechanical`, `MultiTileEntitySafe` and `TileEntityBase06Covers.onTickFirst/onTick/checkCoverValidity` define the boundary: owner inventory plus live covers, with no machine energy producer. No core change is needed; the repair belongs to NeoForge persistence/host dispatch. No intentional gameplay difference is introduced. Broader storage-family behavior is outside this repair. Later combined-source propagation must retain any additional conveyor/robot/pump/vent cover tick hooks before its Safe return; this source does not contain those later hooks.

Prepared tests extend malformed pending-record permutations with wrong-type side lists, host state, schema and legacy list. A fresh/cached live-record unit regression checks original Tag preservation across repeated saves and reload, input/output defensive copies, deactivated stale attachments, installation refusal, owner/slot retention, supported recovery and authoritative absent covers. New native targets are `safeticksneverproduceheatordirtyidlechunksbutstillrefreshcovers` and `unreadablelivecoverspreservepaidrecordsandrecoverwithoutcachedrefunds`: all 60 registered Safe tickers are driven for 300 idle ticks, a real adjacent crucible proves zero heat emission, cover-controller redstone refresh remains active, and cached malformed live records retain independent exact-once pending refunds through native harvest/explosion rejection and supported recovery. The existing opaque-outer lifecycle additionally checks no energy mutation.

At candidate preparation, `git diff --check` passes. No JVM, Gradle, cache restore, resource generation, native test or restart process has been run for this change. All prior validation remains bound to the prior source; fresh focused/full/native/restart acceptance and independent review are pending. Existing evidence and the pre-existing line-ending/submodule working-tree differences are preserved. No publication or coordination-document update is included.

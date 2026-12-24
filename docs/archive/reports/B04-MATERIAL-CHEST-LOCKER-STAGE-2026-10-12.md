# B04 — 60 material metal Chests and 60 ordinary Lockers

## Task

The complete pinned Loader L132/L138 120-product ordinary production stage within B04 (retained T042/T127E/F/H). Parent `007ebef583fe735ea9a169a4364b2dddb7a2c197`; pinned legacy gitlink `3703e40308c8c030763fd6297dea8b210d2a77b1`. Branch `b04/chest-locker-20261012`. Main coordination: initial `42e082ce9bc66b34f0ed7287a73abc16ce3e9b10`, existing test additions `63785d3cfbf173e8359c0e1701d249aaacb0a40d` and `bc3cba467862fa68cee48a4caf9c11716b7098fe`. The final stage changes 665 of 682 claimed product paths. This is an independently reviewable candidate, not a merge or whole-B04 completion.

## Changed

- 60 metal Chests and 60 ordinary Lockers; 118 new IDs. Official catalog: 1754 entries, storage_item 408; the other 1634 rows remain unchanged.
- Existing shared 54-slot ChestMenu and four-equipment-slot Locker runtime, versioned saves and native components.
- Chest horizontal wrench, five-pass pincers, 14/16-height geometry, transient real-menu openers/lid/sound, no new covers and private paid-cover recovery.
- Six-direction Locker, front swap/click, all-face covers, four nonempty running contracts, exact detector consumers 1015/1016/1017/1019, and source wrench harvesting.
- The four detectors notify neighbouring conductors and their consumers on configuration, condition and removal edges. This is confined to the target Locker detector faces; no generic catalog-cover activation or Extender comparator change.
- 120 nonmirrored source recipes, same-material Chest input, independently mixed ANY.W forms, clean-base leather, real tool work/remainders.
- Unchanged colored/plain Chest sheets with source UV/hinge; 60 material Locker colors with colored-only GLOWING and fixed vertical top/bottom textures.
- Source explosion loss rolls once per slot, destroys 2/3 whole stacks, then scatters survivors once.

## Legacy references

`Loader_MultiTileEntities.java` L132/L138/L186–245; `MultiTileEntityChest.java` L134–317/L338–415; `MultiTileEntityLocker.java` L49–126; `TileEntityBase01Root.doBlockUpdate` L450–463; `TileEntityBase05Inventories.java` L147–166; `TileEntityBase06Covers.java` L139–166/L195–202; `TileEntityBase09FacingSingle.java` L65–99; four `CoverDetectorRunning*` classes; `AbstractCoverAttachmentDetector`; `LoaderItemData` L551–559; `LoaderOreDictReRegistrations` L616–619; `ANY.W` L133; `CR` source-tool mapping; `MultiTileEntityRegistry` L208.

## Behavior preserved

All 120 source products, material properties/input relationships, shared storage backing, components, source tool costs, fixed transfer ordering, direction/cover contracts, no accidental duplication, designed explosion loss and source visual layers. Existing unrelated Safe/material/wood furniture and B10 provider branches remain intact.

## Intentional differences

- Historical 0177/7300183 retain default 64; the new 118 use source 16.
- Historical 7300183 retains its published direct fullness comparator; the new 59 ordinary Lockers have no direct fullness output.
- Modern component patches represent source NBT grouping, including changed damage/name state.
- Vanilla five-tick opener rechecks replace the source 1200-tick recount; opener/lid state is transient.

## Validation

Source boundaries and original failures are retained; results from earlier commits are not silently relabelled as final-source reruns.

1. Official `:migration-tools:generateMachineCatalog`, production/native compilation, standalone `:neoforge:runData`, `:migration-tools:generateReviewedContent`, and `node qa/derive-visual-families.js` passed. The second standalone datagen wrote zero files and all 49,400 resource byte hashes were unchanged. Visual census: 10 families, 9540 blockstates, zero skipped; no capture status was changed.
2. Focused Java: 191/191 passed. The initial new renderer test distinguished +0.0 from -0.0; its zero-tolerance numeric assertion was corrected without changing rendered geometry. Both 64×64 Chest sheets and all ten reused Locker PNGs match pinned source bytes; animated vertices, closed-item UVs, tint, overlay and lighting tests passed.
3. Root Gradle `test build` at `080cb0fdeed8735cc8ef6c778445e86c2b82ffde` / tree `53a00351a2e913148b8fc266b2e01a7098f358a2`: 4479 tests, zero failures/errors/skips, build success. Core 2055, migration 336 and NeoForge 2085 executed in this invocation; localization 3 came from Gradle cache. Original XML and logs are preserved.
4. Initial targeted native run: raw 20 PASS / 1 FAIL. The strong detector case exposed missing source conductor-neighbour notification; its fixture also placed the consumer after the signal transition. Commit `2a00407b5c611c0be991e27f0b2ea2eddaa85bd4` fixes the bounded production notification and places consumers before transitions. Compilation, 33 related Java tests and the strengthened native case passed. Real stone→lamp consumers verify strong activation, inversion shutoff, empty-inventory inverted activation and crowbar-removal shutoff for all four detectors.
5. The original acquisition test accidentally shared a prefix-free ID with Material Storage. That historical PASS is attribution-ambiguous and is **not** accepted as Chest/Locker acquisition proof. It is retained unchanged. Commit `f548b9c3a2d75c35e60e54ad201927b6507e1664` uniquely names the Chest/Locker case and logs its actual declaring class, method, 120 products and 124 CraftingMenu/BlockItem flows. Its isolated rerun passed with matching class/count log, exact metadata and official lime marker. Static source discovery checked all 1118 annotated methods with the actual NeoForge prefix/namespace rules: no duplicate IDs, unparsed methods or generators.
6. Three distinct server processes at `2a00407b`: all phases passed with normal save/stop exit 0 and linked process/run tokens. Twelve material representatives, three paid covers, exact components, one-time recovery and actual player.dat/EnderChest old-64 stacks survived both restarts. The third process found no replayed items.
7. One unchanged formal default gate ran at `f548b9c3a2d75c35e60e54ad201927b6507e1664` / tree `5d13799baa47a88aaf929a8799409649fccbafe7`, 2026-10-12 22:05:22–22:23:59 UTC. Native watchdog remained 60,000 ms; capture timeout 1800 s; all optional restart suites were disabled. It completed normally with unchanged source, complete discovery/XML/COMPLETE and no validator errors or timeout: **1093/1099 PASS, six FAIL**. Every one of this stage's 14 new default cases and all 21 selected family/regression IDs passed in this final run.
8. Official `qa/gametest_gate.py compare` against the complete Material 1085-case baseline reports 14 added passes, no missing IDs, no new failures and no changed failures. The six retained failures are the same natural-world seed/terrain prerequisites and the existing tree test's distinct-process requirement. They remain actual failures, not skips or a fabricated full PASS.

Retained failing IDs: `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`, `naturalnetherdepositlifecycle`, `naturaloverworlddepositlifecycle`, `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `verifytreeproductsafteractualserverrestart`.

The unaffected 1634-row frozen-parent oracle is SHA-256 `1297b4ecaedc7973b76f2017de79cd085fd0837d972a2c956cbdfe2c64d7e0a4`. Independent static review of the initial production diff found no confirmed defect; the later conductor fix is source/native-verified and remains subject to independent PR review. Actual client observation was waived; no screenshot, human-client or independent TCP observation is claimed.

Evidence is retained in the stage recovery archive: original failed/passing runs, all full-Java XML, source bindings, actual discovery, official comparison, three-process receipts and one stopped final world for each of restart/formal acceptance. The Git bundle and complete stage overlay retain all execution commits above. A final documentation-only commit does not replace these execution identities.

## Documentation updated

`LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md`, `topics/ASSET_PROVENANCE.md`, this report. No global completed status or actual-client capture marker was changed.

## Risks / TODO

The full default native result remains VALID_FAIL because of six unchanged inherited prerequisites. Generic spray/depaint tooling, upstream B02 manufacture and independent TCP multiplayer remain actual dependencies. Publication awaits a verified real remote parent and independent draft review. Reinforced wood Chest, Charging Locker and GT wood are outside this stage.

## Next task

Independent draft review of this completed functional-stage candidate. Further B04 families remain separately coordinated; this stage does not close B04.


### Stacked-publication correction: explosion garbage-pool recovery (2026-10-13)

The historical execution above remains bound to its original hashes. Its original
interpretation of selected explosion slots as destroyed was incomplete: pinned
Base05:147-150 calls CS.GarbageGT.trash:1374-1404, copying valid full-component
stacks into the global garbage pool before clearing. The stacked publication
therefore incorporates only the MachineBlockEntity explosion hunk from
62faccb800efc52caef76165b351384e287ec969 and the ChestInteractionsTest /
B04ChestLockerLifecycleGameTests hunks from e599cd824e93cab8e363c979c1045fff50f8243a.
It reuses the existing EnderGarbageItemPool without changing that class. The
nextInt(3) != 0 whole-slot selection, one-time guard, full components, survivor
drops and clear-after-deposit behavior (including rejected deposits) remain
source-aligned. No Drawer or reinforced-Chest product changes are imported.

Historical corrected-source proof is Drawer 73f6c6952378b29041150b14b725f684afcfaa97,
tree59bf88a7144e0677d92225876039a5265bf15f46: its targeted-r3 result records the
actual B04ChestLockerLifecycleGameTests method
sourceExplosionCallbackDestroysWholeSlotsAndSettlesSurvivorsOnlyOnce PASS, exact
class/method invocation, official lime marker, unchanged source and process exit0.
Both imported test files are byte-identical between e599cd82 and that tested
source. This is predecessor-combination evidence, not fresh execution on this
new stacked Chest head and not a new independent full-suite pass. The original
Chest formal1099 result must not be described as covering this correction. B04
remains open; manual-client and independent TCP evidence are not claimed.


### Exact publication parent and preserved review fixes

This finite 665-path reconstruction targets Material PR #410, head
df8e0bbedcf156e15ebf37caac964a5a8ecfcb2a, treeff35cf97f3397de8944b01cb712c370ad4ffb53f.
Material's final Codex response is https://github.com/gt6-modern/gt6-modern/pull/410#issuecomment-6143702835 .
The complete Material parent is retained outside the original Chest delta.
DECISIONS, LEGACY_MAPPING and PARITY_MATRIX preserve the complete newer parent
and append original Chest sections. Shared host/test merges preserve Mechanical/Key
opaque-main, outer-envelope, live-cover, staging, quarantine, complete-codec and
pre-loot fixes, as well as the later Oak/Lead incoming-snapshot isolation and
opaque fire/mob protection. The writeCovers overlap keeps both Safe sections
before adding Chest private-cover writing; onBlockExploded keeps the Bottle
opaque early return before the material-Chest pool callback. Normal Oak/Lead fire
semantics are retained. No AGENTS/CLAIMS or unrelated-family changes are added.
Only static reconstruction and exact Git verification were run for this
publication. The historical executions above are not fresh executions on the
new stacked head, and B04 remains open.


## PR411 paid-cover and restored-detector review corrections (2026-10-13)

Candidate is a narrow forward change from published `fbdf526207a93554e12a5bd0cfb60dead1410a35`
(tree `900df418287e75c24d5fdf1e3c7d0eb4f5b04497`, Material parent `df8e0bbe`).
The two review findings are [paid covers](https://github.com/gt6-modern/gt6-modern/pull/411#discussion_r4261755466)
and [restored detector removal](https://github.com/gt6-modern/gt6-modern/pull/411#discussion_r4261755477).

- Material Chest stages both the complete inventory and paid cover layout before committing
  either. Rejected outer/inner/cover tags are copied as a whole incoming owner and resaved
  unchanged. A missing root is a no-op. Opaque owners deny cached inventory access, existing
  menus, tool payment/recovery, mining, pre-loot and direct explosions, fire and entity
  destruction. Valid complete recovery replaces both components; a coverless snapshot
  clears old refunds, and the supported old generic empty shell clears old contents.
- Locker stages both components before replacement. Cover-face bookkeeping is populated
  during restoration without a level; only actual server-side changes notify neighbours.
  The previous face remains available for the first loaded crowbar removal and coverless
  replacement, including the conductor's other neighbours.
- Earlier Safe/Key/Bottle isolation code is retained. Chest explosion pool deposit still
  occurs before slot removal; opaque Chest owners do not consume that inventory or guard.
  No resources, new schemas, shared codec or generic framework are added.

Regression additions use the existing two host unit-test classes and existing native
Chest/Locker classes. Unit cases cover twelve malformed envelope/cover/inventory forms,
caller-copy isolation, partial updates, save/reload/recovery and empty reset, plus all four
running detectors on six faces and rejected atomic replacements. Native cases exercise
cached capabilities and menus, unpaid tools, player/explosion destruction, physical
BlockEntity decode/replacement, exact paid refunds and inventory once, empty reset, and
four detector types in normal/inverted states with immediate crowbar or complete
coverless removal behind a real stone conductor and redstone lamp.

Validation at source preparation: `git diff --check` passed. No JVM, Gradle, datagen or
server was launched for this candidate; fresh compile/unit/native validation and
independent review remain pending. Every earlier execution in this report remains
historical evidence for its exact stated source and is not a PASS for this correction.


Review follow-up: the restored-detector native matrix explicitly includes both zero host
ticks before removal and one stable host tick before removal. Each mode covers all four
detector types, normal/inverted state and crowbar/complete-coverless replacement (32
physical host cases). The eight sequential phases retain the 200-tick timeout for 72
scheduled idle ticks. Both actual timing paths remain unexecuted pending the exclusive
JVM slot; static review is not native runtime evidence.


### First exact-head execution and fixture diagnosis (2026-10-13)

At `aba3f026`/tree `dd4d39e5`, fresh focused tests passed 77/77 and root
`test build --no-build-cache` passed 4,503 Java tests in 936 fresh XML reports
(44 executed tasks, 12 up-to-date). The 28-case native run completed **25 PASS,
3 FAIL**, with exact declaring paths, normal server exit 0 and unchanged source.
Its failure logs, result and world remain retained; no all-native PASS is claimed.

Three bounded test corrections follow the observed failures:

1. The existing representative-removal test expected a rejected foreign Chest
   envelope to resave the previous owner. Whole-incoming preservation now requires
   retaining the foreign record while keeping prior live contents inaccessible.
   The test checks both invariants, then explicitly restores the complete supported
   owner before retaining every original once-only removal/drop assertion.
2. Actual NeoForge 21.1.230 `ServerPlayerGameMode.destroyBlock` invokes `removeBlock`,
   whose `onDestroyedByPlayer` result controls removal, but returns true from its
   survival branch even when removal was denied. The new test's `!destroyBlock`
   condition was therefore incorrect. It keeps the real player call and strictly
   checks non-harvestability, identical block/entity, exact saved opaque owner and
   zero drops instead of interpreting that wrapper boolean as removal.
3. Actual `RedstoneLampBlock` defaults to `LIT=false`; `getStateForPlacement` and
   `neighborChanged` calculate input. Direct placement of its default state after
   a strong detector was already configured left no transition to light it. The
   fixture now places stone and lamp before cutter/inversion changes, so real cover
   notifications must light the consumer. The strict powered prerequisite, both
   zero-/one-tick load paths and falling-edge checks remain unchanged.

These changes are confined to the two existing native classes and this report;
production code is unchanged. New-head static review and fresh affected execution
remain pending. The prior 25/28 result is not rewritten or promoted to a pass.


At `21b105a9`/tree `aff74831`, fresh affected tests passed 77/77. The second native
run completed **27/28 PASS** with normal exit 0 and unchanged source. All three
new regression methods, including 32 restored detector cases, and all four
Material isolation/fire regressions passed. Representative removal alone stopped
at its newly added complete-recovery equality assertion. Inspection established
one expected normalization: the original fresh coverless Chest omits `covers`,
whereas successful complete recovery stores the codec's explicit empty component.
The correction first proves the original field is absent, adds only the standard
empty component to an expected copy, retains whole-NBT equality, and additionally
requires every public/private cover face to be empty. Production is unchanged;
the 27/28 failure and world remain preserved. The corrected single native case,
whole 28-case group and three-process restart remain pending on the next head.


### Final corrected-source acceptance (2026-10-13)

Final executed source is `679ca6a1259d317103787cdedbb02dc95bf73fd0`, tree
`5581298dd37b3dbadb61d29172d318a277085630`. Production code is unchanged from
`7eb45770`; subsequent source changes only corrected and strengthened native fixtures.
All executions below finished before this documentation-only evidence update.

- The corrected representative-removal case passed alone with exact official test
  metadata and lime marker, normal exit 0 and unchanged source.
- The complete selected **28/28 native methods passed** on that same head. This
  includes all 21 original Chest/Locker targets, all three new regression methods,
  and four inherited Material opaque/empty-reset/fire regressions. Acquisition
  recorded its exact declaring class/method, 120 products and 124 actual crafts.
  The detector method covers 32 host cases: four kinds, normal/inverted output,
  crowbar/complete-coverless replacement and zero/one stable tick after reload.
  Test assertions/timeouts remain enforced. Server exited normally with code 0;
  source/head remained unchanged. This selected suite is not a full formal run.
- Existing three-process Chest/Locker restart passed prepare, first restart with
  once-only removal, and second restart with player stacks and no replay. The
  saved run and previous-process chain matched across three distinct process IDs;
  each server exited normally with code 0. This is dedicated-server evidence,
  not independent TCP multiplayer or manual-client validation.
- Final incremental `test build --no-build-cache` passed with 4,503 total Java
  results: **2,109 NeoForge tests ran fresh** and **2,394 results remained from
  up-to-date unaffected module tasks**. There were zero failures, errors or skips.
  Do not call all 4,503 fresh on this head. The earlier all-fresh 4,503 run belongs
  to `aba3f026`, and focused fresh 77/77 belongs to `aba3f026` and `21b105a9`.
- `git diff --check` passed and the executed source remained clean. No datagen,
  unrelated full-world formal suite or claim of complete B04 delivery was added.

Retained evidence directories are `focused-r1`, `focused-r2`, `fullbuild-r1`,
`fullbuild-r2`, `native-r1`, `native-r2`, `native-single-r3`, `native-r3` and
`restart-r1` in the correction checkpoint. Both failed native attempts retain their
original logs, reports and worlds (25/28 at `aba3f026`, 27/28 at `21b105a9`).
The successful final run does not erase those failures or convert earlier results.


### Comparator isolation review follow-up (2026-10-13)

Latest review on published `81574da1` found one remaining observable channel:
[opaque Chest comparator output](https://github.com/gt6-modern/gt6-modern/pull/411#discussion_r4262819950).
The material Chest analog-output branch now returns zero while its owner is opaque.
Snapshot rejection calls the existing `setChanged` after activating isolation;
complete recovery calls it again after inventory/covers commit and the opaque flag
clears. NeoForge `BlockEntity.setChanged` already invokes
`updateNeighbourForOutputSignal`, so no extra notification framework is introduced.
Earlier recovery callbacks occur while the flag is still active and cannot replace
that final notification. Other Chest/Locker and storage-family branches are unchanged.

The existing host unit suite gains an observer test for flag-before-notification
ordering and partial-update no-op behavior. A native test places a real comparator
and downstream lamp before normal inventory updates, then verifies 15→0→15 twice
for rejected covers and rejected inventory. It checks stored comparator output,
actual lamp state, untouched inventory and exact opaque-owner data; no manual
neighbour trigger is used to make the regression pass. This follow-up is a fresh
change from `81574da1`; compilation and runtime validation are pending its exclusive
JVM slot. Prior `679ca6` results do not test this comparator correction.


Comparator follow-up acceptance is now established on exact source
`f09f98c29680eeb5ef5265c5050301bec486b8cc`, tree
`57d7c26839effd40fd614edf4aa1e1f707884a21`:
- Related host/interaction units passed **78 fresh tests**, including flag-before-
  notification ordering; stale unrelated XML is not counted as fresh.
- The real comparator/lamp regression passed alone, then the entire affected
  `B04ChestLockerLifecycleGameTests` class passed **8/8 methods**. Both runs have
  exact official test metadata, lime markers, unchanged source and normal exit 0.
- Final incremental `test build --no-build-cache` passed **4,504 total Java
  results: 2,110 fresh NeoForge tests and 2,394 up-to-date unaffected-module results**,
  with zero failures, errors or skips (7 tasks executed, 49 up-to-date).
- Source was confirmed clean at terminal completion before this documentation-only
  update. No extra datagen or unrelated native suite was run. The prior 28-method
  native suite and three-process restart remain evidence for `679ca6`, not fresh
  executions of this comparator correction. All earlier failed runs remain retained.

## PR411 integration with validated PR410: official generation (2026-10-14)

This checkpoint integrates final PR410
`d43554e0312332780d1b0190be57d9a1a772c960` with reviewed PR411
`0996afee22eb687e9fb95a7e1c5e57d226652891` through a genuine two-parent merge,
using common ancestor `df8e0bbedcf156e15ebf37caac964a5a8ecfcb2a`.
The independent checkout retained both parents without a product-source conflict.
The merged MachineBlockEntity differs from reviewed PR411 only in the inherited
Bottle Crate compact saveVisual/loadVisual calls. Chest opaque-owner preservation,
restored Locker detector-face initialization and opaque comparator suppression/
notification remain intact. Both parents' shared test methods, decision/parity
appendices and translation key/value sets are preserved. The four generated
metadata/coverage conflicts were left for the official providers.

Two separate official generation rounds each executed
`:neoforge:runData --rerun` and
`:migration-tools:generateReviewedContent --rerun`; all four invocations have
valid PASS exit0 receipts. Their49,439 generated payloads, including49,400
resources, are hash-identical between rounds. Second runData reports written0
and removed stale0. Only four working files changed from the prepared merge:
community translation reconciliation, localization QA, reviewed-content manifest
and Chinese coverage. The two authorized locale JSONs already held the complete
15,626-key union and needed no generation change. No generated value was manually
chosen from either parent, and no product source or catalog was regenerated to
resolve these accounting conflicts.

Separate verifyMachineCatalog, verifyReviewedContent, validateLocales and
verifyMachineUiExtractionGate invocations each passed with valid exit0 receipts.
Locale validation checks3 catalogs and31,255 translations. The reviewed manifest
payloadDigest is
`8dbd431d5fc0476e1669f88ddfeac77ec52551d6db71e0064bbb726e6ddde9dc`.
Final UI receipt SHA256 is
`01b9f3e554d6f925b50adbf1c3c8685c4eb2c866301e92d20103df24ca4b9a34`.
These execution records bind the uncommitted merge's exact raw files and logical
index. This report appendix follows those runs; earlier source-bound results and
failed attempts remain unchanged above.

Full Java test/build, the integrated Chest/Locker and inherited-regression native
set, a new three-process Chest/Locker restart and full native acceptance are
NOT_RUN on this integration at this checkpoint. Historical28-case results and
later comparator-class8/8 evidence are not converted into a fresh combined-suite
pass. No new external review, resolved-review-thread state, publication or
merge-to-main acceptance is claimed. Whole-B04 completion remains open.

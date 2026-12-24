# B04 — Complete material Bookshelves and Bottle Crates

## Task
B04 storage/transport/control, retained T042/T127E/T127F/T127H. Complete Loader L143/L144 through all60 fixed material calls,120 products; no Chest/Locker/GT17 wood expansion. Current candidate does not close B04.

## Changed
The exact120 identities, source crafting providers, finite core identity/material contracts, shared bookshelf/crate runtime dispatch, material enchantment/sound/fire/strength/tool behavior, old Lead default64/cover compatibility, casingMachine model layers/tint and reload-owned glowing shelf frames. Added unit/resource/model/native acquisition/runtime/lifecycle/restart coverage. Generator preserves existing Safe and six-wood families and expands only143/144; target count1636.

## Legacy references
Pinned GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1: Loader_MultiTileEntities:98–108,131–145,186–245; gregapi/tileentity/inventories/MultiTileEntityBookShelf:65–74,144–150,173–175,329–359; TileEntityBase09FacingSingle:65–68; gregtech/tileentity/inventories/MultiTileEntityBottleCrate:60–66,143–239; TileEntityBase07Paintable:50,107–108; MultiTileEntityRegistry add default recipe flags; CR:344–356; ANY:133.

## Behavior preserved
Source identities, same-material plate/screw/casing_small inputs, per-slot normal/sintered ANY.W alternatives, real tools/remaining wear, nonmirrored source recipe declarations;28×1 shelf and9 full-stack crate cells; material MAGICAL+1 and normal/enchanted book weights; source raw H/R and crateH0.5; metal sound/fire0; wrench quality/wear for shelves and pickaxe0 for crates; inherited horizontal wrench rotation for all66 bookshelves,10000 source work including same-facing selection, no vertical rotation, existing covers remain on their world sides; base-tinted/untinted-overlay material casing; only shelf frame GLOWING. Existing controls/content renderers and versioned persistence are shared. One bottle carrier preserves exact native components and rejects other-material envelopes; shelf removal scatters contents once.

## Intentional differences
Historical modern7100188/8600189 representatives retain default64, new118 identities use source16; nonempty crate carriers stay1. Old paid Lead crate covers remain recovery-only, never effective cover state. Modern versioned persistence replaces raw1.7 NBT. Already-registered forms/tools are supplied inputs; B02 upstream manufacture and mToolSpeed timing parity are not claimed. Actual-client visual observation was waived by the user; automatic model/resource/server checks remain mandatory. In-process ServerPlayers do not represent independent TCP clients.

## Validation
The final executable/generated candidate is `b5a82c8df6fd21a0b63a5985b986778351c0b03a`, tree `1779353f960edbac76694b213c777bdae8ac525f`. The following documentation update changes no executable or generated payload.

- Official catalog generation and compileTestJava passed at efd4c4dc (1m11s):1518→1636,118 additions, only2 old Lead entries changed; all1516 other prior entries including both Safe families and six-wood products unchanged. The B00 test independently pins those1516 previous rows to the frozen pre-stage SHA-256, rather than deriving expectations from the new output.
- After inherited Bottle review fixes and the bookshelf-wrench correction, standalone `:neoforge:runData` passed39s;600 generated paths changed, all within the registered window. A separate focused run passed142/142 (core32, generator9, NeoForge101) at355e8146. Its first attempt exposed only a stale CustomData ownership total8→68, corrected without weakening per-product assertions.
- Second standalone runData passed28s, written0/removed0; all48,806 generated resource files remained SHA-256 equal. The focused set covers120 recipe/assets, actual model reload/installer/fullbright/tint, and old wood/Safe regressions.
- All16 material native cases passed in one targeted development run at0af858e5. They include124 actual survival crafting/placement paths, all120 product properties,66 bookshelves/858 actual wrench clicks, enchantment-menu calculations,120-tick redstone lamps/latches, existing pipes/hoppers, component-aware carrier/drop conservation, old64 stacks, paid-cover recovery and actual physical chunk unload of ten representatives. The targeted driver is diagnostic and is not the full gate.
- Three separate dedicated-server processes on one fresh persistent world passed prepare→reload/remove→reload/no-replay at19d69680. Run UUID `c9cc8ab7-1045-4239-928c-41236c60c25a` chains process UUIDs `5f4e6f9b-5d96-4fbd-a39c-6a112302904d`, `7b68a6ac-6e04-493b-bc19-21c22ceba11d`, `54963bc6-5b6a-4a7e-94da-11776799f862`; every process stopped normally with exit0. Five shelves/five crates, four paid covers, exact107 countdown/latch state, book/potion components, old64 inventories and five nonempty carriers persisted without replay. An earlier attempt correctly found the saved Lead UP shutter closed; only the fixture was corrected to assert UP remains null and obtain the uncovered DOWN handler. That failed attempt remains archived; production behavior was not changed or weakened.
- Root `test build` passed at b5a82c8d:4448 tests (core2052, localization3, migration334, NeoForge2059),0 failures/errors/skips. Provenance is explicit: core freshly ran in r1; localization was FROM-CACHE in r1; migration freshly passed r2; NeoForge freshly passed r3; final r4 reused all four UP-TO-DATE. Final build ran56 tasks (20 executed/36 UP-TO-DATE), including all official verification gates. Prior attempts and corrections remain recorded: old catalog/translation totals, official visual-family derivation, and official generateReviewedContent aggregates. No verification standard was changed.
- Official visual derivation/check passed:10 families,9422 blockstates,0 skipped. Actual-client capture markers remain pending. Official strict locale/UI/resource checks and31003 translations passed; automated checks are not client observation.
- Independent read-only review identified the missing inherited bookshelf wrench route. The narrow correction runs before slot selection, preserves the same source horizontal target rule and world-side cover state, and pays10000 work even on a same-facing valid selection. A second review found that issue resolved and no new blocker; it ran no JVM.

### One unchanged default full native gate
At21:08:19 UTC the unchanged repository `qa/gametest_gate.py run --timeout 1800` completed on b5a82c8d with the original60000ms native watchdog, default discovery and restart opt-ins disabled. Official COMPLETE,1085-row discovery,1085-case XML and all repository validators agree: **1079 PASS,6 required FAIL; VALID_FAIL**, no timeout. The server saved every dimension and stopped normally. This is not a green full-suite result.

The six failures require separate natural-world or independent-restart conditions: `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`, `naturalnetherdepositlifecycle`, `naturaloverworlddepositlifecycle`, `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, and `verifytreeproductsafteractualserverrestart`. The first five reject flat terrain/seed0 (the deposit gate expects602214076000); the last rejects same-JVM preparation/verification. Raw original messages remain in XML/summary. No case was removed, timeout extended, or formal run repeated.

The official compare against the previous complete1046-case `7290392027f328a05e03374ad0ac586818d3e592` result reports39 added passing cases,0 missing baseline IDs,0 new failures,0 changed failures and0 required-flag changes. All16 material cases, both407 Bottle regressions and the added Mechanical/Key Safe cases passed. The previous729 VALID_FAIL artifacts remain unchanged.

The outer driver initially recorded INVALID because importing the validator after server shutdown created one untracked `qa/__pycache__/gametest_gate.cpython-312.pyc`. That original receipt is retained. Independent reconciliation verified all69,151 tracked files against their Git blob hashes with0 differences (only gradlew.bat uses its declared CRLF checkout normalization), and the legacy gitlink/HEAD/tree match the frozen source. The cache timestamp is21:08:19.102 UTC, after shutdown. Repository validators were rerun read-only with bytecode disabled; the actual full-run classification is VALID_FAIL. This correction does not rewrite the original receipt or any result.

Recovery evidence includes `validation/formal-native-r1/{COMPLETE,discovered.tsv,results.xml,console.log,summary.json}`, `formal-compare-729.json`, `formal-source-reconciliation.json`, the full tracked byte-hash manifest, Java XML/cache provenance, failed-attempt logs and the final stopped worlds for the three-process restart and formal full run. Server properties/RCON credentials, caches and repeated per-phase world snapshots are excluded. No real-client observation or independent TCP-player result is claimed.

## Documentation updated
LEGACY_MAPPING.md, DECISIONS.md, PARITY_MATRIX.md and ASSET_PROVENANCE.md append only this family stage. Main CLAIMS precise652-product-path window was registered separately at85f04a24582e8af983e0a3af5ea88939f07fc341, with BookshelfInteractions added as the653rd path at6225c5ef9d06be70e50ed846f4e811d9747e191c; old local coordination documents must not overwrite current main.

## Risks / TODO
The default full suite retains the six explicitly recorded prerequisite failures; dedicated natural-world/tree-restart acceptance belongs to its existing gate owners. Inherited Bottle Crate fix02e254deab70f0104eb1aa7f05adf9aed75497e4 is preserved as its own cherry-picked parent-fix commit; its7 paths are not independently reimplemented material-stage scope. Preserve old representatives, original six woods and both60-Safe families throughout generated comparison. Wait for the real remote Key Locked Safe product parent before publishing this stage's exact delta; never substitute a full snapshot branch.

## Next task
Publish only this verified material-stage delta onto the actual remote Key Locked Safe parent, create the draft PR and request Codex review without merging. Remaining B04 Chest/Locker/GT-native wood are separate work, not implemented here.


## Stacked publication provenance (2026-10-13)

The publication parent is reviewed Key Locked Safe PR #409 head `b9dda07545c0841d2cd0760232f4eef515ec9f16`, tree `431da5f6bb36a09022a033c9b6852a69695bd74c`. Its final [Codex response](https://github.com/gt6-modern/gt6-modern/pull/409#issuecomment-6141183224) reported no major issues. All Mechanical/Key paid-cover, opaque-main/root/live-cover isolation, complete decode, pre-loot explosion, current-snapshot replacement and legacy-empty reset fixes remain inherited. Key and Mechanical source/test files are unchanged from this parent except the shared MachineBlockEntity's three original material hunks (magical shelf construction and Oak/Lead cover compatibility).

Original material candidate `007ebef583fe735ea9a169a4364b2dddb7a2c197` has tested product head `b5a82c8d`. Its 651-path delta from old Key `a886d600874a962fdf344e6d3970e8f2571cdca5` becomes 648 paths because three reviewed Bottle files are already identical upstream. Shared production/test paths merge cleanly. DECISIONS, LEGACY_MAPPING and PARITY_MATRIX retain the complete final parent and append only the original material sections; this report adds publication provenance. No AGENTS or CLAIMS changes or deletions are included.

The 142 focused, 16 native, three restart-process checks, 48,806-file deterministic generation and cache-aware 4,448 Java results above are historical evidence of that original material source, not fresh executions of the publication tree. Its 1,085-case formal run is VALID_FAIL: 1,079 passed and six known environmental prerequisite failures. It is never an all-green aggregate claim.

Final inherited Key repair evidence belongs to combined `77eaccb1585ea06fc8bae75453ead4a73df50122`: compilation, 52 units, all 21 ordinary keyed native targets in one invocation and three independent restart processes passed. Earlier Key correction evidence and failed fixtures retain their exact original bindings in the unchanged Key report (including 16PASS/2fixtureFAIL followed by two corrected passes, then 18+2 later targets). These dependency checks do not relabel the old material acceptance run. Publication preparation uses bounded three-way preservation and exact Git tree verification; no extra JVM or generation was run. Upstream material manufacture remains a boundary, and B04 is not complete.


## B04 historical Oak/Lead crate snapshot preservation correction (2026-10-13)

PR410 review of published `256fc7621c34431769d4c9d6e014d8d446fb825e` identified [paid-cover loss on a bad crate payload](https://github.com/gt6-modern/gt6-modern/pull/410#discussion_r4256966807). The same load branch serves old Oak `8700229` and Lead `8600189`: malformed/future main state returned before independent valid paid covers were read. Merely moving that reader earlier would still discard undecodable paid records and let a reused instance keep stale covers when a later snapshot omitted them.

The correction is limited to these two historical covered identities. It stages both crate inventory and paid-cover layout off-host. A complete supported matching envelope commits both; missing main means the legitimate empty old shell and missing covers means an empty layout. A truly absent outer field remains a no-op partial update. Any present unreadable root/envelope/main/cover payload retains the complete incoming Tag, including unknown fields and original tag types, rather than mixing it with the previous runtime. Resave writes that exact record. Player clicks/wrench use, cached automation, ordinary mining, pre-loot destructive explosions, direct explosion removal and pending cover refunds are denied while isolated. A supported replacement releases isolation and restores the exact incoming contents/private paid covers; normal removal refunds decoded covers once. Forced command/world-edit removal is outside the ordinary-removal preservation contract. No Key/Safe/shared codec or other-family reader is changed.

Prepared tests:440 supported-envelope combinations (two identities x two schema versions x fresh/reused x five main variants x eleven cover variants),24 malformed-outer/reset combinations,80 native bad-data paths through actual clicking/mining/both explosion modes/reload/recovery, four native supported-empty reset paths, and two opaque historical crate fixtures added to all three real-process restart phases. The restart fixtures preserve complete records across process A/B, then recover two exact carriers and four paid covers and verify no replay in process C. These tests were initially recorded as pending. Their executed source-bound results follow; original candidate tests are not reused as a verdict for this correction.


### Executed correction validation

Source/test `c43a6aa5b144cf8bc7c9bdc2ffe7aab12dd8c146` passed independent review of the connected load/save/click/automation/mining/explosion/refund paths. Its three production-file corrections were integrated without changing their behavior into combined `6df3adef1edf545b36d8308adce96157c41a9415`, tree `96a54fc149f759dd658c0155bdc2e2b3aa04200d`, preserving the other in-flight stages and inherited Key/Safe repairs. An additional integration review found no confirmed blocker.

That exact combination compiled and passed all40 MachineBlockEntity unit cases, including the new440 supported-snapshot and24 malformed-outer/reset combinations. Both new ordinary material native methods passed with official test metadata and lime markers:80 invalid-data entrypoint paths and four supported-empty replacement paths, with normal server exit0 and unchanged source. These two methods are the selected correction targets, not a claim of a fresh all-material or full-repository native run.

The enhanced material restart diagnostic also passed on6df3adef in three distinct JVM processes using the same world and run `51145a17-3ff6-410e-854d-0edd8fc98645`. Process A `79cef8e5-d8c4-4918-a59f-56870e81dd40` saved the original five shelves/five crates plus two opaque historical crates; B `7b659320-6968-4daa-b414-6a361e05ddf7` verified exact opaque snapshots across restart, then recovered two additional exact carriers and four paid covers; C `675f9392-399c-47b3-bf46-a4495b15cb24` verified persisted recovery and no replay. Every phase had independently bound official metadata/lime, save-all flush and normal exit0. The original ten-host contents, old64 stacks and29-item recovery assertions remain active.

The original material full Java/generation/formal results retain their original007ebef5/b5a82c8d bindings and six formal environmental failures. This correction has targeted6df evidence, not a new fully green aggregate gate or a keyed-only/full Material publication-tree rerun. The current recovery archive includes the exact combined validation bundle, the new logs/XML and final diagnostic worlds separately from the unchanged historical evidence.


## PR410 opaque Oak fire follow-up (2026-10-13)

Review of published `10db21bced16afa5bf6918f88d13b2e7256d355d` found [vanilla fire could remove an isolated old Oak crate](https://github.com/gt6-modern/gt6-modern/pull/410#discussion_r4257332045). NeoForge21.1.230 FireBlock.checkBurnOut reads the per-face getFlammability value before directly replacing/removing the target; it does not call the mining or explosion guards. The correction returns0 from both existing fire interfaces only when the block entity has an unreadable historical crate snapshot. Readable Oak retains150 and Lead retains0.

The bounded automatic-removal review also found two actual vanilla callers of canEntityDestroy: WitherBoss uses it before level.destroyBlock and EnderDragon reaches it via CommonHooks before removeBlock. One predicate override rejects only isolated historical crates and otherwise delegates unchanged. Enderman is limited to its holdable block tag, pistons reject these normal-push-reaction block entities, and flowing fluid rejects their blocksMotion state; no new hooks were added for those paths. Lava random ticks place fire into adjacent air, whose later consumption uses the same guarded fire engine. Forced world edits remain outside the preservation contract.

Prepared native tests distinguish proof levels: eight fresh/reused Oak/Lead × malformed-main/malformed-cover cases invoke the real FireBlock engine directly with deterministic random inputs, verify exact saved records and later supported recovery, and require actual readable Oak burning while Lead remains intact. Boss tests use real unspawned Wither/Dragon instances only to test the consumed permission hook, not a full boss destruction scene. A separate scheduled-fire case makes no direct tick calls: it observes the initial scheduled fire deadline and requires the engine to consume it and enqueue a later deadline after120 game ticks, while preserving the exact opaque Oak snapshot. Piston, fluid-blocking and Enderman-tag preconditions are checked on actual registered host states. These tests were initially pending; their executed source-bound results follow. Previous6df validation does not certify this fire correction.


### Executed fire/automatic-removal validation

Source/test `5e30ed9f9699bcf68c81235d2a4467e24eecd6b2` passed independent read-only review against the actual NeoForge21.1.230 fire scheduling and Wither/Dragon consumer code. Combined `ca6035f5ce558450e1dda70ee88b81e3a07b4f8c`, tree `1104369b1e4d8f63005adc1c2562a8eabe704ab6`, retained the exact12 production lines while preserving the already-integrated Barrel/Chest/Drawer fire branches. Independent conflict review found no confirmed blocker.

That combination compiled and passed40 fresh MachineBlockEntity units. All four selected material native methods passed with official metadata/lime markers, normal server exit0 and unchanged source: both new fire/permission methods and both earlier opaque-snapshot methods. The direct-fire method proves engine-entrypoint behavior and supported Oak burning/Lead preservation; its real unspawned boss objects test only the permission hook. The separate scheduled-fire method made no direct fire tick calls and passed the observed initial-deadline consumption/later-requeue gate after120 game ticks, preserving the original opaque Oak record.

No persistence format or restart code changed in this follow-up. The enhanced Material three-process restart remains explicitly bound to6df3adef; it was not rerun onca6035f5. Original material full Java/generation/formal results and their six environmental failures retain their original bindings. The current recovery archive includes a separate ca603 validation bundle, logs/XML and its distinct stopped native world; no new aggregate all-green claim is made.

## PR410 integration with validated PR409: official generation (2026-10-14)

This checkpoint integrates final PR409
`9db6d9dfb1dc57095fe862f86debabae546f00ef` with reviewed PR410
`df8e0bbedcf156e15ebf37caac964a5a8ecfcb2a` through a genuine two-parent merge,
using common ancestor `b9dda07545c0841d2cd0760232f4eef515ec9f16`.
The independent checkout preserves both parents. Manual source conflict resolution
keeps the existing Bookshelf wrench comments and both complete Bottle runtime test
additions. The shared Bookshelf/Bottle/MBE classes retain all test methods from
both parents. Independent source review preserves compact Book/Bottle visuals,
client occupancy, material/magical behavior, historical Oak/Lead opaque snapshots
and fire/removal guards, plus independent Mechanical/Keyed quarantine paths.

Two separate official generation rounds each executed
`:neoforge:runData --rerun` and
`:migration-tools:generateReviewedContent --rerun` with valid PASS exit0 receipts.
Both rounds have identical hashes for all48,845 generated payloads, including
48,806 generated resources. Second runData reports written0 and removed stale0.
The only changes from the prepared merge are the four originally conflicted
accounting/coverage files: community translation reconciliation, localization QA,
reviewed-content manifest and Chinese coverage. English/Chinese language files
already held the merged15,501-key catalogs and needed no further generation
change. All changes stay within the reserved six-file output window. The existing
410 bookshelf-tools tooltip includes wrench facing; no parent translation keys
are lost. Catalog source and generated product resources are unchanged by this
integration generation, and no generator output was hand-corrected.

Separate official verifyMachineCatalog, verifyReviewedContent, validateLocales
and verifyMachineUiExtractionGate invocations all passed with normal exit0.
Locale validation checks3 catalogs and31,005 translations. The final UI receipt
SHA256 is `a5eca2050231cf38ca0cdc064a4c4c006ff1024e13abb997d9d612a056431594`.
The reviewed manifest payloadDigest is
`6c55a2142a9ba9181b021569e9a0acb860be4c308fb66191ab609d8e3609dec2`.
Generation execution remains bound to the uncommitted two-parent merge's captured
source, logical index and raw file hashes. This report is appended afterward;
all historical validation above retains its original source binding.

Full Java test/build, targeted Material/shared-host native acceptance, a new
three-process Material restart and full native acceptance on this integration
are NOT_RUN at this checkpoint. Earlier PR409 or historical material results are
not relabeled as executions of this new integration. No new external review,
publication, merge-to-main acceptance or whole-B04 completion is claimed.


## Retained combined-parent conflict evidence (2026-10-14)

The following excerpts are retained verbatim from parent `1c2e8096165a6ec75ff4949ba3fe760ead24a1a6` during integration with `1c50876cfe268c3a164d4b6fa7d0a149868f2c9b`. They describe their original candidate checkpoints, including pending gates later superseded by the source-bound evidence above; they are not current integration acceptance claims. No final combined Java/native/restart result is claimed here.

### Historical combined-parent excerpt 1

Prepared tests:440 supported-envelope combinations (two identities x two schema versions x fresh/reused x five main variants x eleven cover variants),24 malformed-outer/reset combinations,80 native bad-data paths through actual clicking/mining/both explosion modes/reload/recovery, four native supported-empty reset paths, and two opaque historical crate fixtures added to all three real-process restart phases. The restart fixtures preserve complete records across process A/B, then recover two exact carriers and four paid covers and verify no replay in process C. These new tests are prepared but NOT YET EXECUTED; original candidate tests are not a passing verdict for this correction.


### Historical combined-parent excerpt 2

Prepared native tests distinguish proof levels: eight fresh/reused Oak/Lead × malformed-main/malformed-cover cases invoke the real FireBlock engine directly with deterministic random inputs, verify exact saved records and later supported recovery, and require actual readable Oak burning while Lead remains intact. Boss tests use real unspawned Wither/Dragon instances only to test the consumed permission hook, not a full boss destruction scene. A separate scheduled-fire case makes no direct tick calls: it observes the initial scheduled fire deadline and requires the engine to consume it and enqueue a later deadline after120 game ticks, while preserving the exact opaque Oak snapshot. Piston, fluid-blocking and Enderman-tag preconditions are checked on actual registered host states. These new tests have not yet been executed; previous6df validation does not certify this fire correction.

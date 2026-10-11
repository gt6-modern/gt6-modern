# B04 Hopper review repairs — 2026-10-09

## Task
B04: address review comments 4227466862 (loot) and 4227466871 (top cover) on PR #381. Integrated into the recovered 6af3804 working tree after exact base-hash checks; publication is tracked separately.

## Changed
CatalogHopperBlock calls normal loot evaluation once and attaches hopper settings only to surviving self-item entries, preserving list order, counts and unrelated components. HopperWorldRuntime applies the current owner’s UP access policy and item filter before loose-stack inventory/entity mutation.

## Legacy references and behavior preserved
Pinned legacy 3703e40308c8c030763fd6297dea8b210d2a77b1: MultiTileEntityHopper.java:190–208 and MultiTileEntityQueueHopper.java:177–193 directly pick up world items into an empty slot. Queue uses only its last slot; ordinary Hopper searches empty slots in reverse. The existing modern 64/item-max admission independent of lowered mode remains unchanged. No geometry, comparator or other-family behavior is changed.

## Intentional differences
The new loose-item cover gate enforces this project’s existing covered capability access contract. Legacy loose pickup directly used WD.suck and did not apply that gate; this is a modern consistency repair, not exact source parity.

## Validation
The same 50 tests ran against separate RED/GREEN class directories using the real NeoForge forgejunitdev registration harness and a private dependency snapshot. Mechanical extraction of old logic produced 47 passes and three expected assertion failures: empty loot manufactured a self-drop; rejected filter/shutter stacks were accepted. Fixed code passed 50/50 (19 core, 31 platform), with no skipped tests. The previous 47 tests and three new regression methods were all discovered.

Tests cover both templates, retained settings without inventory, multiple self loot entries/counts/components, real Item Filter and Shutter policies, queue tail/ordinary reverse-empty slots, lowered-mode 64-stack pickup and full inventories. Static review confirms actual getDrops and exchange/pickup call sites use the tested helpers and current owner UP predicate. Helper tests do not constitute real explosion/RNG or ItemEntity tick execution; native remains NOT_RUN. The historical isolated run did not modify shared source files.

## Risks / TODO
World-level explosion and loose-item execution remain unverified. Comparator inventory fullness is not added: legacy MultiTileEntityBlock.java:210–211 falls back to sided weak power; TileEntityBase06Covers.java:405–418 returns cover output/default zero. Current Minecraft ComparatorBlock#getInputSignal first reads DiodeBlock’s Level#getSignal and replaces it only for analog-output blocks. No B04 decision requiring all-storage fullness was found.

## Documentation updated
This report only; no change to LEGACY_MAPPING.md, DECISIONS.md or PARITY_MATRIX.md in this isolated candidate.

## Next task
Run the combined final validation gate before publication.

## Recovered-tree integration validation (2026-10-09 12:16 UTC)

The exact reviewed two production files and regression test were integrated into the recovered `6af3804` working tree with the sensor persistence repair present. Official Gradle focused tests freshly passed 50/50 (19 core, 31 NeoForge), zero failures/errors/skips. All three sensor repair paths remained byte-identical throughout. No native or full-suite result is claimed by this focused run.

## Combined sensor, Hopper and contract repair validation (2026-10-09 12:31 UTC)

This final checkpoint supersedes the pending combined-gate instruction above. It combines the three sensor persistence files, four Hopper repair files (including this report), and four contract/census corrections on source6af3804 with coordination-only headb7126731. No Quad80, USB or MassStorage candidate is included.

Sensor persistence repair addresses review4227466866: the runtime reports actual persistent sampling and MachineBlockEntity marks dirty only for such a sample; TPS transient-window ticks and unsupported sources do not force persistence. TPS post-phase commits and compact packet handling remain. The five regression tests first had three assertion failures and two passes; the official focused combination then passed88/88. These are detached-host tests, not native world tests.

The independent Extruder helper now resolves the seven real native pipe prefixes while retaining all25 source calls and quantity, energy, duration and predicate assertions. The cover lock preserves all31 earlier entries and adds75 pinned selector textures; the visual census changes only the two Hopper templates from single to multi-variant (total9176 unchanged, family count9 to10), with the prior fields and families retained. All four contract corrections passed16 focused tests.

Full test/build completed successfully in9m44s, exit0: **3611 Java tests freshly executed**, zero failures/errors/skips (core1808, localization3, migration328, NeoForge1472). All four test tasks ran; Gradle39 executed/17up-to-date is task metadata, not a cached-test count. Python53/53 freshly passed. The frozen19901 source,47366 generated and21743 legacy files retained every hash through the gate; the seven sensor/Hopper repair paths remained unchanged. The built NeoForge artifact SHA256 is1142ff7cfa28dafc2ad31318f634e32d464798a1a4056f6e70f7490006ec9a3b.

The three concrete review findings have source repairs and the above regression evidence. The comparator suggestion was answered with pinned source-contract evidence in discussion reply4229923657; that is not a reviewer acceptance or formal resolved state. Native was **NOT_RUN** for this final tree. Earlier637 invalid attempts and normal-terrain/restart limitations are not replaced by fresh native proof. Complete B04 remainsWIP; this checkpoint requests independent code review, not merge or package completion.

## Combined review repairs, pipe bundles and MassStorage foundation (2026-10-09 13:34 UTC)

This checkpoint adds the 106 validated source/resource paths to runtime b799fa4: Quadruple pipe crafting (4 Java and 80 official recipes), MassStorage foundation (16 Java), Hopper scan repair (2 Java), and transport cover repairs (4 Java). USB and the untested MassStorage interaction/lifecycle candidates are excluded. Earlier results above remain historical checkpoints.

Review 4230229890: the modern top-cover gate now skips denied loose entities and processes at most the first allowed one per pickup attempt. Two real unattached-ItemEntity regressions cover first-denied/second-allowed and all-denied preservation, retaining remainder/components and conservation assertions. The targeted RED run had one assertion failure and one pass; official focused GREEN passed 52/52. This is not a ServerLevel tick result.

Reviews 4230229895 and 4230229904: catalog transport removal now drops installed covers after flushing transported contents and before superclass removal, inside the existing block-replacement guard. CATALOG_TRANSPORT is registered with the existing SideAttachmentRenderer. The real client registration event regression failed before the repair; the focused combination passed 10/10. Client visual acceptance remains outside this task.

Native RED and GREEN both completed reliably with 648 cases. RED passed 640 and failed 8; GREEN passed 644 and failed 4. All four new required item/fluid/wire/cable cover-removal regressions changed from missing world drops to PASS. The only source difference between these native runs was the cover-drop call; other protected paths were unchanged. The remaining four failures require three normal-terrain conditions and one real cross-JVM restart proof. They remain failures, not waived passes. The full native gate is not green.

Quadruple crafting provides 40 packing plus 40 unpacking recipes using the existing source crafting carriers, with 17 focused tests and official generation/verification passing. This covers 80 recipes within the 340 manual pipe recipe denominator; it does not establish availability of every upstream medium pipe. MassStorage foundation passed 39 focused tests (core 14, platform 25), covering the staged runtime, host wiring and portable helpers. Front-click interactions, tools, tape, dynamic display and dedicated MassStorage world lifecycle acceptance remain open.

The final combined test/build succeeded in 10m12s, exit 0: **3657 Java tests passed**, zero failures/errors/skips, with **3654 freshly executed** (core 1822, migration 328, NeoForge 1504) and localization 3 UP-TO-DATE. Python 53/53 passed. Gradle reported 30 executed and 26 up-to-date tasks; these are task counts. All 19921 source, 47481 generated and 21743 pinned legacy hashes were unchanged throughout the gate, and all 106 publication paths match its final source/resource snapshot. NeoForge artifact SHA256: 40d98e34a4ded276de9e55623b79f38c94c217478b28ba053558dabefe46159b. Native was not rerun by this final build; the completed 648-case run above supplies its specifically stated evidence.

These three new review findings now have repairs and regression evidence, pending independent re-review. No review thread is declared formally resolved. B04 remains WIP, with normal-terrain/restart acceptance and remaining package features still open. No merge is requested.


The completed 648-case GREEN report also contains required native case `quadruplebundlecraftingchains`, status PASS, with no failure/error in its XML testcase. This is actual execution of the Quadruple bundle crafting-chain fixture, not compilation-only evidence. It does not remove the four remaining prerequisite failures.

## Independent normal-terrain and real-restart proof (2026-10-09 13:40 UTC)

After the combined build, the unchanged source/resource tree completed the four environment-dependent scenarios through the official acceptance server in an ordinary world with seed 602214076000. Positive markers confirm natural layered ore survival after real unload/reload and exactly-once survival drops; natural material markers surviving unload/reload with exactly-once pickup/break; and naturally generated tree leaves and hand-collectible sticks. The restart fixture was prepared, saved with flush, and stopped cleanly; a second independent JVM opened the same world and verified retained resin, maple contents and blueberries without duplicate production.

Both server runs saved and stopped with exit 0, forced=false, and no late fixture failure. The orchestration exited 0; all 89147 protected source/generated paths retained their hashes. These are separate positive normal-world and cross-process proofs for the four prerequisite cases. The earlier flat 648-case report and XML remain unchanged at 644 PASS / 4 prerequisite FAIL; they are not relabeled 648/648. Together these records document the tested scenarios in their required environments, without claiming the remaining B04 feature scope is finished.

## MassStorage basic interaction, lifecycle and scheduling checkpoint (2026-10-09 14:16 UTC)

Seven source/test files add the basic front interaction and lifecycle fixtures and repair review 4230850808. The host now asks the runtime whether output evaluation is due before resolving the lower target; absent targets still advance scheduling. Five counting regressions pass. The relevant focused result is 44 passes (30 fresh platform, 14 cached core). No behavioral RED was obtained: the old API lacks the new tick overload; old eager lookup is established by source inspection. No native run was performed after this scheduling repair.

The preceding basic/lifecycle version completed all 18 required MassStorage cases: 12 lifecycle and six basic interaction tests. Its complete native report was 666 total, 662 PASS and four ordinary-terrain/restart prerequisites FAIL; separate normal-world/restart proofs are recorded above. The earlier 660-case run had 655 PASS and five failures, including a smeltery rain-cadence failure. Rain passed in the later 666 run, but that earlier failure remains recorded and no weather repair is claimed. Do not transfer these native outcomes to the later scheduling code as if it had been rerun.

Current combined test/build exits 0 with 3662 Java tests passing, zero failures/errors/skips: NeoForge 1509 freshly executed, core 1822 FROM-CACHE, migration/localization 331 UP-TO-DATE. Python 53/53 passes. All 89151 protected paths retain their hashes. The seven published source/test paths match the final validated snapshot; the report and coordination sync are documentation-only additions.

**P1 4230850791 remains OPEN:** normal removal can still expand a large inventory synchronously. The bounded, source-aligned item-only recovery solution is under development and is not included here. No P1 resolution or complete B04 acceptance is claimed. USB, MassStorage tool/tape/display candidates and the proposed EnderGarbage implementation are excluded.


## Bounded removal and item-only EnderGarbage recovery (2026-10-09 15:30 UTC)

This ten-file checkpoint repairs P1 4230850791 on top of the already published scheduling and basic-interaction changes. Normal unsealed whole-item removal follows the pinned source limit of 512 native-sized stacks; surplus is handed off once as a compact component-bearing template and quantity to the save's shared overworld SavedData pool. For one million native-64 items this is 32768 onsite and 967232 in the pool. Partial material drops remain separate; sealed portable loot, explosion ownership/probability and preview behavior are preserved.

The pool uses the source INT_MAX (2147483647) saturation rule, not an unlimited lossless counter. Persistence stores a count-one component-bearing template separately from quantity. This stage implements four directly mapped blacklist/debug identities, not every optional legacy blacklist entry. Dump 32710 extracts through existing capability and cover checks into loaded destinations, debiting actual accepted amounts; inventory rejection does not fall through to air. Loaded non-colliding air receives at most one entity of 64 per tick, including the source's special native-max-one air stack behavior. Capability extraction remains native-stack-limited. A shared transient transfer gate prevents synchronous reentrant extraction and is released in finally.

Bin 32709 is only identified to prevent return output. Rail/fire/lava/bottom-void output is blocked. Fire/lava/void use the approved no-net-change simplification of source pool self-return, without reproducing its saturation-loss edge case. No fluid pool, Bin insertion loop, global stack change, delayed queue, GUI or fallback machine loot is added.

Seven new required native cases all PASS, including actual million-item bounded removal, compact pool persistence through fresh DimensionDataStorage, and recovery through Dump. The complete 673-case run is 669 PASS / four old environment prerequisites FAIL, driver exit 1, with no new rain failure. The independent normal-terrain and real-restart proofs above remain separate evidence for those old four scenarios. The new pool itself was not tested across a real server/JVM restart; fresh data-storage deserialization is not described as one. No cross-file disk transaction or new million-plus-partial combination is claimed.

Final test/build exits 0: **3676 Java tests PASS**, zero failures/errors/skips, with NeoForge 1523 fresh, core 1822 cached and migration/localization 331 UP-TO-DATE. Python 53/53 PASS. All 89156 protected paths retain their hashes, and all ten publication files match the exact final tested snapshot. The focused checkpoint was 58 PASS (44 platform fresh, 14 core retained). This repair is submitted for independent review; no formal resolved state is asserted. B04 remains WIP; T1 tools, USB and remaining scope are excluded.

Pinned legacy 3703e40308c8c030763fd6297dea8b210d2a77b1 anchors: TileEntityBase05Inventories 153–170 (512-stack/surplus); MultiTileEntityMassStorage 560–565 (partial drops); CS 1374–1404/1460–1484 and UT 1564 (identity/persistence/saturation); MultiTileEntityEnderGarbageDump 69–76/100/105–134; ST 455–475/702–774 (inventory and air branches).


## MassStorage T1 tools and decision-ledger checkpoint (2026-10-09 15:56 UTC)

This stage adds the five Java T1 tool paths and three official locale outputs. The tool dispatcher runs after cover handling and before basic front interactions; any installed cover blocks MassStorage tool use. The routing event is limited to this host, the explicit T1 tools and sneaking with DEFAULT block use, changing routing only rather than performing an interaction or charging twice. T2 partial extraction, tape, GUI and dynamic display are not included.

Official datagen changed only en_us, zh_cn and zh_cn coverage: nine keys were added to each locale, canonical/translated coverage 15190 to15199, missing/extra unchanged. Cache and runtime logs are excluded. Locale validation freshly passed with30401 translations; no other reviewed outputs changed. The full combined test/build exits0 with3676 Java PASS (NeoForge1523 fresh, other2153 cached/up-to-date), zero failures/errors/skips, and Python53 PASS. All89161 protected paths retained their hashes; all eight publication files match the exact final snapshot.

All five new required native tool-interaction cases PASS. The complete678-case run is674 PASS/four old environment prerequisites FAIL; those prerequisite scenarios have the independent normal-terrain/real-restart proofs documented above. This does not relabel the flat XML or turn previous failed observations into passes.

Review4231869366 is addressed by an append-only named entry in DECISIONS.md documenting the implemented Dump differences, source links, finite blacklist and persistence evidence boundaries. Existing decisions and other-package text are preserved. Review4231869377 (exhausted pool-slot scan cost) remains OPEN and its index candidate is not included. No formal reviewer resolution or complete B04 acceptance is claimed; USB and further MassStorage work remain outside this checkpoint.


## Active-pool index and reviewed-locale input repair (2026-10-09 16:20 UTC)

This seven-file checkpoint combines three exhausted-slot scan repairs and four reviewed-locale build corrections. The pool derives a transient BitSet of positive-quantity slots, updating it for deposit/revival, extraction/transfer and load. Dump still visits active slots in ascending stable-slot order, retains the original sourceSlots upper bound and cover simulation, and does not rotate, compact or change public slots/NBT. Empty tombstones no longer require linear per-slot iteration. This is not an O(1) guarantee when many active identities are rejected; no true behavioral RED or benchmark result is claimed. Focused61 passed (47 fresh platform,14 cached core), and the repaired index tree completed678 native cases:674 PASS/four old environment prerequisites FAIL, including all seven Dump regressions. The old four scenarios retain their separate normal-world/restart proofs.

Review4232132192 was confirmed by a real forced verifyReviewedContent failure against the stale nine-key outputs. Official generateReviewedContent changed exactly three files: localization-qa five counts15190→15199, community-translation-reconciliation canonicalZhValuesAvailable→15199, and reviewed-content-manifest payloadDigest. Other B01 fields and outputs remained unchanged. The Gradle fix declares the four actual catalog/mapping inputs for generateReviewedContent and verifyReviewedContent only: generated en_us/zh_cn, test en_ud, and legacy_gt6_keys.json. A new forced comparison passes. Assertions against actual configured inputs.files pass for both tasks and all four paths; no file-perturbation invalidation experiment was performed. Earlier UP-TO-DATE results did not prove this comparison executed and must not be used as that evidence.

The final combined test/build exits0 with3679 Java PASS, all UP-TO-DATE in this run (fresh0); the preceding same-index source gate had1526 fresh platform tests and2153 cached/up-to-date. Python53 freshly passes. All89161 protected paths are unchanged, and all seven frozen publication paths match the final tested files. No runtime source change was introduced by the locale/build correction after the stated native index run.

The scan and locale findings are submitted for independent re-review, not formally resolved by this report. Soft-hammer empty retained-filter reset/wear (4232132202) remains open in the separate T2a candidate and is not included. Magnifier capacity suggestion4232132208 was answered with pinned callback/parent-chain evidence in reply4232194683; current parameterized source magnifier chat is retained, while separate tooltip/progress work is not claimed complete. No T2a/USB or other untested source is included; B04 remains WIP.


## T2a extraction tools and retained-filter reset (2026-10-09 16:49 UTC)

This seven-file stage addresses soft-hammer review4232132202 and introduces the scoped pincers/partial extraction APIs and regressions. The existing router required no change. A real tool interaction beginning with whole0/partial0 and a retained filter now clears it with the source work2000 translated to wear20. Tools debit only actual accepted/spawned units; unrepresentable partial residues including U/36 remain. The new named DECISIONS entry records this intentional conservation difference, precise source clear timing and pincers slot0 boundary. Soft hammer clears filter only when both quantities are zero; pincers keep reset-filter mode semantics. The source hammer128-stack then partial then final≤one-stack order remains.

Final test/build exits0:3688 Java PASS, zero failures/errors/skips,3685 fresh and localization3 cached. Python53 freshly PASS; verifyReviewedContent actually executes and PASSes this run. All89164 protected paths retain hashes and all seven publication files match the final frozen tested files.

The complete native run contains681 cases,677 PASS/four old environment prerequisites FAIL. All three new required extraction-tool cases PASS, including the initial-empty-filter soft-hammer wear20 path. The old four scenarios have separate ordinary-world/actual-restart evidence, not relabeled flat XML. No separate RED result is claimed here. The review repair is submitted for independent review; no formal thread resolution or complete B04 declaration is made. T2b tape and USB candidates are excluded.


## T2b six tape rolls and three direct-cover delegates (2026-10-09 17:39 UTC)

This18-file checkpoint adds the six existing duct-tape IDs12000/12001/12002/12003/12008/12009, their explicit remaining-length component ownership and audit, count-one-use behavior, four bilingual keys and official locale/reviewed outputs. Default stacking remains64; existing explicit components are preserved. No new item IDs or assets are introduced. Locale coverage rises15199→15203; official reviewed changes remain exactly five localization counts, canonicalZhValuesAvailable and manifest digest, preserving other B01 data. Same-output forced reviewed verification previously passed; this final build reused its task result rather than rerunning that comparison.

A source matrix exposed that the earlier universal covered-host tool refusal was too broad. This checkpoint repairs direct clicks for1029/1030 (source attachment-base host delegation) and1021 (its cutter work1000/magnifier work1 take priority; other tools delegate). Tool and tape entrypoints share the classification; a consumed cover action is not repeated or charged twice. Other cover refusal paths remain. These three direct-click repairs do not close1025 edge-region indirect delegation, nor the12 additional modern RUNNING_STATE installation cases identified by the41-definition matrix (29 old-legal,12 modern-broadened). Those are explicit remaining gaps, not certified source parity.

Final test/build exits0 with3692 Java PASS, zero failures/errors/skips:1535 fresh and2157 cached/up-to-date. Python53 freshly passes. All89171 protected source/output paths retain their hashes; all18 publication files match the final tested snapshot. The completed687-case native run is **684 PASS / three normal-terrain prerequisite FAIL**. Four tape cases and two new direct-cover cases all required PASS. The earlier685-case run was680 PASS/five failures, including a manganese/weather-cadence observation; that failure record is preserved even though it passes in687.

The official gameDirectory/world was reused:685 prepared restart state, and687 verified that persisted state before preparing again. The report directory is fresh; the world is not. This explains the restart case passing in687 and is not represented as another isolated normal-terrain workflow. The earlier dedicated two-JVM ordinary-world evidence remains separately recorded. No native result is rewritten to a fixed four failures or fully green total.

Review4232544386 received source-chain explanation4232584597: an entirely unfiltered soft-hammer click's zero-work fallback to ordinary held-item insertion matches pinned legacy first-use/block/item-use order, including sneak bypass. No new SUCCESS/no-op UX change is introduced; the empty-but-retained-filter reset is a distinct implemented branch. This evidence reply does not imply reviewer acceptance or formal thread resolution.

B04 remains WIP:1025 indirect forwarding, installation eligibility differences, D1/D2 display work and USB are not completed by this checkpoint. No untested display or USB candidate is included. The main coordination sync also removes only the redundant proposed D1 explicit load-refresh hunk after confirming the existing runtime.load callback already notifies; no extra runtime notification was implemented.


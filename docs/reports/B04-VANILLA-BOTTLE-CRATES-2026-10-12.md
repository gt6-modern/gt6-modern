# B04 six vanilla Bottle Crates — candidate

## Task and status

Implement the six vanilla woods in legacy8700–8705 on the pinned3703e403 source contract. Oak retains modern8700229. This is a functional B04 stage; metal/other woods and the entire B04 package are not declared complete.

Candidate branch: `agent/dot/b04-bottle-crates-stacked`, based on Bookshelf PR406 head `10ad860f17fbe011df0d1bfa03199a4bb169a202`. The isolated Bottle Crate recovery point is `977141d152bbfb8f489046eb5662d69b07177efb` on baseline `eaf9af81e5bf0c9530cdcd6e378c2f3ffd63a964`. Bookshelf-only results remain independently owned; the integrated tests below are new executions on the stack.

## Changed

Pure coordinate/identity constants, nine-slot ItemStack runtime, schema1 component-preserving portable carrier, native click/wrench/loot/place/capability host integration, six source crafting recipes, bounded catalog expansion, static frame plus occupied-bottle renderer, three pinned CC0 sprites, bilingual names/tooltip and finite identity-derived gates. No new GUI, generic inventory framework or B02 manufacturing implementation.

## Source and behavior

See the precise [source mapping](../LEGACY_MAPPING.md#b04-six-vanilla-bottle-crates--candidate-2026-10-12) and [decision](../DECISIONS.md#b04-six-vanilla-bottle-crates-full-stack-cells-and-portable-inventory-2026-10-12).

The product supply boundary uses registered tools, wooden bolts, species-specific planks and source-valid glue/slime fluid containers. Acquisition tests exercise actual native crafting, tool damage/remainders, empty-container return and placement; the glue-bottle path uses actual registered fluid filling from supplied glue fluid. Existing static upstream rules do not establish verified complete manufacturing.

## Intentional differences

- Existing Oak defaultstack64 retained for modern-save compatibility; five new identities use source stack16. Nonempty carriers are count1/MAX_STACK_SIZE1.
- Existing modern fixed filled-fluid bottles remain naturally stack1; no9×64filled-bottle capacity claim.
- Namespaced, versioned native component encoding replaces raw1.7NBT. Invalid portable envelopes are refused before world/item mutation.
- Old Oak generic-shell covers retain paid state privately for resave and break recovery; they never expose active policy, visuals, redstone or pipe gating.
- Modern offhand and potion-family representations follow current platform conventions. Two in-process ServerPlayers are not real TCP-client evidence.

## Integrated candidate

The stack preserves both six-entry families, all 123 Bookshelf paths, and the 80-file Bottle Crate delta. Official catalog generation produces 1400 identities and 1375 variant translation keys. Two complete official generation passes compare 67 changed generated files byte-for-byte with zero differences; the second runData writes zero files. Independent integration review found no lost family semantics or duplicate shared overrides.

The stack closes Loader102 aWooden sound/axe-efficiency and exercises ordinary ServerPlayer.gameMode.destroyBlock. The unchanged-identity lock excludes exactly the two six-ID families; the other 1388 rows equal the original 1390-row baseline minus its two old Oak representatives, preserving bytes and order (SHA256 a082b1f1fb47eaa3154a54c07b918793caf3e6fa4bf94ff7b2eac14e41ba7639). This necessary two-family integration change is part of the Bottle Crate delta.

Integrated focused/native source: `25c6e5a0dcd1c8dff601cb4e0d00628e86ff0949`, tree `fb328f4633e507ecce6d45c612735cd1055a6d0f`. Restart fix and successful replay: `0c0cd6b0c9bca0e3852f8e5d4a30dc2e6572c92d`, tree `0321e177073428d814fb7b757f2a09ae79324dc2`. Only the opt-in restart helper differs; production, resources and the 16 default native cases are identical.

## Validation log

- Independent static review: complete, no unresolved P1/P2 found after corrections. Duplicate MBE methods, fire150, empty support shape and recovery-only old covers fixed. APIs checked against cached NeoForge21.1.230 source.
- `git diff --check`: PASS before first build.
- Driver Python syntax: PASS. The 10 Bottle Crate and 6 Bookshelf regression bare-method IDs independently match source discovery; each actual invocation acknowledged Running 1 tests and an exact-bound official lime marker. The three PNG imports are byte-identical to pinned originals.
- First official catalog/datagen/reviewed localization/visual derivation: PASS. Catalog1395, six exact identities with no inherited Plastic; the later integrated double-generation result supersedes this first-pass-only scope. Initial command used a nonexistent module name and failed before work; corrected migration-tools task succeeded.
- Main and test compilation: PASS after fixing three test-only accesses to package-private hasCovers; public per-face attachment observations now used. Focused Java:80PASS,0failures/errors/skips (core6, migration7, NeoForge67), including asset coverage, variant translations, visual-family freshness and actual item-state ownership. This isolated result is distinct from the later integrated focused/full executions below.
- Focused execution binding: Reviewed generator finished17:00:03.077UTC; focused Gradle configuration had started16:59:57.858UTC before that exit, a scheduling mistake. First actual JUnit suite started17:00:18.190UTC after all generator writes; focused ended17:01:10.639UTC. All47,548checked source/build resource files are byte-identical afterward. No start-instant source hash exists; current-tree hash is recorded after execution. This is not represented as a pre-frozen full acceptance capture.
- Integrated focused invocation (separate from finished generation): 122 PASS, 0 failures/errors/skips; core20 reused from the successful first integrated focused attempt, migration9 and NeoForge93 fresh. All47,575 source/build resource payloads match. The first attempt failed only the Bookshelf-only untouched-row lock after adding Bottle Crates; the exact 12-ID correction above fixed it without relaxing unrelated identity assertions.
- Targeted native16cases: PASS, all10 Bottle Crate cases and6 shared-seam Bookshelf regressions, exact metadata/official lime markers, forceload cleanup, normal stop and process exit0. It covers source crafting/remainders, all6woods/9cells/4facings, all-side simulation/components, whole-stack refusal, real hopper→pipe→crate→hopper, physical unload/reload, survival harvest/portable placement, old paid covers, two ServerPlayers and wrench work. Targeted startup watchdog180000ms, unchanged test tick limits, full_gate=false.
- Two-process normal save/stop/restart: PASS on the fixed helper, both server/driver exits0 and distinct process UUIDs linked by one saved run UUID. Six placed crates and one portable carrier retain all63 slot/component records; native placement and extraction recover each once. Property-only registration uses `gt6modern.bottleCrateRestartTests=true`, explicit namespace and no GameTestHolder. Startup watchdog300000ms is diagnostic, not formal full-gate configuration.
- Restart r1 is retained as FAIL: phase1 immediately queried a newly forced far chunk and reported portable native drop missing. Read-only decoding of its saved entity region found exactly one count1/MAX_STACK_SIZE1 carrier at Age0, with all9 slot components intact. Cached platform source confirms entity queries exclude hidden sections. The helper now waits for areEntitiesLoaded and isPositionEntityTicking before its unchanged real-drop assertions. The driver stops promptly on an explicit failed test. No production code or conservation assertion was changed; r2 passed both distinct-process phases.
- Full unfiltered `test build`: PASS, exit0 in10m29s,4383 effective tests/0 failures/errors/skips. Core2040, migration331 and NeoForge2009 are fresh executions; localization3 is FROM-CACHE. Build source7290392027f328a05e03374ad0ac586818d3e592/treeaa642414b45a5c46a19540caddee36f96169ce20 remained clean and67,860 tracked payload hashes match before/after. The source/classpath resource audit matches64,874 payloads (excluding datagen cache metadata);38 changed resource/class entries match the built jar.
- Client visual execution: PENDING; static geometry/texture/API checks are not screenshots.
- Full default native suite: COMPLETE/VALID_FAIL,1046 results=1040PASS/6requiredFAIL, with all24 new cases PASS. See the exact failures, validator correction and archive below; no all-green or same-ID-main no-regression claim.
- Draft PR407 published. First Codex review identified two P2 issues; both are fixed and precisely validated below. Published independent re-review: PENDING.

## Default formal full GameTest result

One unchanged default capture on72903920/treeaa642414 is **VALID_FAIL**, not an all-green acceptance:1046 registered/results,1040 PASS,6 required FAIL,0 optional failures,1233.371 seconds, no timeout. Official COMPLETE/XML and whole-run counts agree; validate_summary, require_complete_actual and validate_run all PASS. The original60,000ms watchdog and1800-second capture limit were unchanged. All67,860 tracked source payloads match before/after.

All24 new stage cases passed (Bookshelf14, Bottle Crate10), together with all32 registered shared extender/bridge regression IDs. The1022 original default cases remain present. This source excludes the unmerged signal/filter-review candidates; nine signal-candidate cases from a different1031-case capture are outside this tree. Five Bookshelf/Bottle opt-in restart helpers are absent from default discovery as intended.

The six exact required failures are:
- `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`: (4330810, -60, -6936399) Natural layer lifecycle requires normal terrain, not flat fixtures
- `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`: (4330810, -60, -6937283) Natural ore lifecycle requires normal terrain, not flat fixtures
- `naturalnetherdepositlifecycle`: (4330750, -60, -6937426) not the natural world seed: expected 602214076000 got 0
- `naturaloverworlddepositlifecycle`: (4330738, -60, -6937426) not the natural world seed: expected 602214076000 got 0
- `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`: (4330810, -60, -6937296) natural gate requires normal terrain
- `verifytreeproductsafteractualserverrestart`: (4330786, -60, -6936451) restart verification refuses same-JVM prepare/verify; stop and restart required

Three old clock/physical-lifecycle cases passed here; that does not explain earlier failures or establish same-ID no-regression. No valid same-ID full-main baseline exists, so comparison remains BLOCKED.

The external driver's original INVALID terminal is retained: importing the official validator after capture created only an untracked qa/__pycache__ file. A bytecode-disabled read-only correction verified exact HEAD/tree and all67,860 tracked hashes, and all three official validators. No production/test/registration/tool change or native rerun occurred. Official raw artifacts were not modified.

The independent validation worker preserved raw COMPLETE/XML/discovery/log/world and the exact729 source delta in owner-held `B04-bookshelf-bottle-formal-native-72903920-v0.tar.gz` (35,522,317 bytes; SHA2561dafc462f8a5462bafdc783653b5f7437acadd32edeac0fc9b1abe06d34c3826), then materialized and checked the same digest. This archive is distinct from the stage's source bundle and publication objects.

## PR407 review fixes (2026-10-12)

The first published Codex review on `ac66192278dd0db8ace30d9cae5b4e9216cbd4a3` identified two P2 issues: an unchanged empty-cell main-hand click consumed the action before the offhand could run, and an empty crate harvest gained a redundant portable envelope that prevented merging with fresh stacks. Both were confirmed and narrowly corrected in seven existing Bottle Crate files, source `02e254deab70f0104eb1aa7f05adf9aed75497e4` / tree `bd8735b56fd4c625715219cfaf583144fc6fa682`.

- Empty cells with an empty, non-bottle or overstacked hand now return PASS on both client prediction and server execution. Both sides share the tested whole-stack preflight. Successful operations and deliberately refused occupied-cell withdrawals still consume the click once.
- Empty harvests retain the original loot components and therefore match fresh/crafted crates. Nonempty carriers still preserve their entire versioned payload with count1/MAX_STACK_SIZE1. Existing unrelated loot components are preserved.
- Compilation and 29 focused tests passed (runtime7, portable4, MachineBlockEntity18; zero failures/errors/skips). The preflight rejects empty/non-bottle/overstacked hands and accepts valid complete stacks. Empty-drop tests check component equality and preservation of unrelated custom data.
- Targeted native regression: 12/12 Bottle Crate cases PASS (the original10 plus2 new cases), each bound to actual discovery, exact structure metadata and its official lime marker. The new empty-harvest case uses survival gameMode.destroyBlock and native Inventory.add for all six woods. Nonempty carrier placement, old paid-cover recovery, no-partial withdrawal, unload/reload and automation regressions all remain PASS. Normal save/stop and Gradle/driver exit0; source unchanged, full_gate=false.
- Client-return control flow was checked against the cached official Minecraft hand loop; it is not a client/TCP execution. The new hand native case sends the real server game-mode MAIN and OFF requests explicitly and verifies whole-stack insertion, occupied-cell withdrawal and full-inventory refusal.

The historical 4383-test build and 1046-case formal native capture above bind the pre-fix `72903920` production source. They are retained as historical evidence, not re-labelled as executions of this later fix. The precise review regression is the latest validation; no full-suite rerun or new all-green formal claim is made. Published independent re-review is pending.

## Documentation updated

Source mapping, decisions, parity matrix, asset provenance and this report. Identity/state ownership counts and visual-family manifest are derived from the actual candidate tree, not copied from Bookshelf.

## Risks / TODO

Complete the published independent review. The complete default full GameTest capture retains six explicit terrain/seed/true-restart prerequisite failures and no same-ID-main comparison. Client rendering execution and real TCP-client acceptance are not claimed. Do not merge or close B04 from this stage alone.

## Next task

B04 Mechanical Safe is the next separately owned storage stage. Finish this candidate's published review; the six full-native prerequisite failures and broader B04 acceptance remain open.

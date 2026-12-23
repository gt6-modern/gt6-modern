# B04 six vanilla Bottle Crates — candidate

## Task and status

Implement the six vanilla woods in legacy8700–8705 on the pinned3703e403 source contract. Oak retains modern8700229. This is a functional B04 stage; metal/other woods and the entire B04 package are not declared complete.

Candidate branch: `agent/dot/b04-bottle-crates-stacked`, based on Bookshelf PR406 head `10ad860f17fbe011df0d1bfa03199a4bb169a202`. The isolated Bottle Crate recovery point is `977141d152bbfb8f489046eb5662d69b07177efb` on baseline `eaf9af81e5bf0c9530cdcd6e378c2f3ffd63a964`. Bookshelf-only results remain independently owned; the integrated tests below are new executions on the stack.

## Changed

Pure coordinate/identity constants, nine-slot ItemStack runtime, schema1 component-preserving portable carrier, native click/wrench/loot/place/capability host integration, six source crafting recipes, bounded catalog expansion, static frame plus occupied-bottle renderer, three pinned CC0 sprites, bilingual names/tooltip and finite identity-derived gates. No new GUI, generic inventory framework or B02 manufacturing implementation.

## Source and behavior

See the precise [source mapping](../../reference/LEGACY_MAPPING.md#b04-six-vanilla-bottle-crates--candidate-2026-10-12) and [decision](../../reference/DECISIONS.md#b04-six-vanilla-bottle-crates-full-stack-cells-and-portable-inventory-2026-10-12).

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

## Main integration and fresh recovery validation (2026-10-14)

The normal local merge is `fcff60f8451b8f20cb4ede375edaddaf7a67fca4`, tree `0ac49f372328c3d16c78a22af6630704e364cd96`, with real parents `93af951e51a79be7867da6d9ef2022cb796639b6` (PR407) and `95d1b0b6152eee46556d0efc9c8e746d4d82c1f1` (main). The actual base is `10ad860f17fbe011df0d1bfa03199a4bb169a202`. These new results bind this committed merge, not an unresolved index or the historical source IDs above. Main's late Bookshelf wrench-priority and compact large-written-book update fixes are retained byte-for-byte.

### Restoration and merge resolution

The original PR406 checkpoint was downloaded through Library and verified against its recorded 57,005,621-byte size and SHA256 `486942e3462cf1e7c76a543266eaf9a9d5bef0c7df3ffbc01f039e3528a4c455`. Its complete 71,158-entry manifest and source tree were checked. Genuine missing GitHub commit/tree/blob objects were recovered with exact object hashes; no ancestry was synthesized. Inherited shallow boundaries and incomplete historical trees remain explicitly recorded.

The normal merge produced five conflicts: PARITY and four generated JSON files. PARITY resolution removed only the three conflict-marker lines and retained both appended histories. No Java file conflicted. The four derived entries were resolved only through official generators. The two historical CRLF Java blobs remain raw-identical to Git even though current LF attributes make them appear modified; they were neither normalized nor hidden. `gradlew.bat` retains its documented checkout conversion.

### Independent official generation

Two actual `:neoforge:runData --rerun --no-build-cache` executions and two separate actual `:migration-tools:generateReviewedContent --rerun --no-build-cache` executions completed. All 47,643 outputs were byte-identical across complete passes: 47,562 resource payloads, 42 HashCache records and 39 migration outputs. The second runData reported zero writes/removals; reviewed-content generation rewrites files unconditionally, so its criterion is zero added, removed or byte-changed outputs. Both `en_us` and `zh_cn` contain 15,260 keys. Only the four reserved generated conflict files changed; locale payloads were already correctly auto-merged.

Dependency hydration is preparation evidence, not a test result. The first offline runData attempt downloaded official Mojang assets directly, then failed before provider execution on an uncached NeoForge configuration artifact. An approved online `prepareDataRun` filled that artifact; the new offline retry succeeded. The failed attempt and all preparation logs are retained. Gradle's `--offline` option is not represented as proof of network isolation.

### Fresh Java and native results

- Focused Java: 88 fresh tests, zero failures/errors/skips: core20, NeoForge61, migration7. All 17 XML suites were newly generated.
- Full Java and build: 4,391 fresh tests, zero failures/errors/skips: core2040, localization3, migration331, NeoForge2017. All 914 XML suites were newly generated. Each of the four module test tasks was explicitly invoked with `--rerun`, followed by `build --no-build-cache`; root lifecycle `test --rerun` alone was not used as a freshness claim. Build exit0 in10m31s, with36 executed tasks and20 up-to-date dependencies. Reused compilation/preparation tasks are not represented as fresh test execution.
- Targeted native20 r2: all20 exact metadata-bound official lime-marker results passed. The selection comprises12 Bottle Crate cases, six explicitly newly selected shared Bookshelf seams (source acquisition, all-six-host persistence, destruction, physical unload, real hopper and real item-pipe), and the late wrench/large-packet regressions. This is a current annotation-derived selection, not a recovered historical driver.
- Native lifecycle: the exact nine-chunk removal was acknowledged, the force-load query was empty, normal stop was acknowledged, players/worlds were saved, and launcher/driver exits were0 without forced termination. Actual server PID166/start_ticks2317133 was captured at readiness. Complete before/ready/after process sweeps ran inside the same driver invocation with stable observer and PID1 identities; no Java process survived normal stop. The full Java build separately recorded an equivalent same-invocation empty post-run sweep before releasing the serial JVM lane.
- Native20 r1 is preserved separately: all20 behavior cases and cleanup/normal stop passed, but its original driver did not capture actual server identity. Later cross-exec empty process sweeps cannot prove visibility into that original namespace. Its OS lifecycle qualification remains UNVERIFIED; the complete r2 is a new execution, not a relabeling of r1.

All 67,861 modern tracked payloads were bound before and after these new runs, with unchanged commit/index tree and the documented checkout exception. Real legacy source was pinned at `3703e40308c8c030763fd6297dea8b210d2a77b1` / tree `a164302f62a326208fd2076de6fb7cdb0b4602ee`. No source, build or world symlinks were used.

### Evidence and remaining boundaries

The exact committed source, genuine legacy source/Git, generation/preparation logs and proofs are in `PR407-normal-merge-fcff60f8-generation-checkpoint.tar.gz` (123,583,049 bytes; SHA256 `12d827a1a68bc0e3f7a4508eab793d3a6147c15a27dcb28bd32f834bdf7c57d3`), verified through an official Library roundtrip. Fresh focused/full XML, both stopped native worlds/logs/transcripts, the original and corrected driver versions, process receipts and full source bindings are retained separately in `PR407-fcff60f8-fresh-validation-evidence-20261014.tar.gz` (88,772,369 bytes; SHA256 `39efca0a9aab63148db1e93f3b98e6c4ac0c431e8a7d740f7f7fd35e6d2e7a96`). Its official Library roundtrip verified all 1,119 manifest files. Ephemeral RCON password-bearing `server.properties` files are deliberately excluded from uploaded evidence.

This section does not supersede the historical full-default native VALID_FAIL or manufacture a same-ID-main baseline. The fresh native run remains targeted development evidence (`full_gate=false`, startup watchdog180000ms); no new default full-native acceptance, real TCP-client execution or client screenshot is claimed. Publication and independent review of the latest integration remain separate gates before any PR merge or broader B04 completion claim.

## Follow-up tracking-packet review (2026-10-14, validation pending)

Codex reviewed published integration head `32feb06daf52d6dbeca644a849bffd29a6253400` and raised two further P2 findings. The full-component Bottle Crate tracking payload is confirmed: ordinary accepted bottle stacks can carry large custom components, so persistent inventory serialization is not a bounded visual protocol. The follow-up separates the nine-cell client projection from full server inventory. Its payload is exactly 27 integers plus fixed schema/size metadata: empty/glass/filled state, synchronized fluid-registry ID and optional opaque potion/experience-bottle tint. Client decoding validates the complete projection before replacing display state, without loading inventory or emitting change callbacks. Client click prediction uses visual occupancy; server interaction decisions always use authoritative stacks. Full inventory save/load, portable envelopes, counts and components remain unchanged.

This follow-up supersedes the original Bottle Crate presentation decision’s full-item-snapshot synchronization description; that description records the pre-review implementation. The renderer consumes registered-fluid base appearance and the bounded color override. GT6-owned fluid texture/tint definitions are component-independent and retain their existing appearance. Arbitrary third-party component-dependent fluid cosmetics are not synchronized through an unbounded component payload; they use registered-fluid base appearance. This visual boundary does not alter the original stored or extracted components.

The UV finding is not applicable to the exact Minecraft 1.21.1 / NeoForge 21.1.230 API. `TextureAtlasSprite.getU/getV` directly interpolate normalized inputs; vanilla `FaceBakery` divides model UVs by16 before those calls. Bottle Crate geometry/UVs are already normalized. The existing UV calls remain unchanged; multiplying by16 would overshoot the sprite. The exact cached source/version evidence and review-thread reply are retained.

Regression additions cover fixed-size visuals with large nine-slot custom payloads, malformed/partial projection refusal, no callback or inventory mutation on visual loading, client-versus-server occupancy, potion/experience tint, actual host update packets and complete server persistence/extraction. These follow-up changes have not yet been compiled or executed. The earlier 88 focused, 4,391 full Java and native20 r2 results remain explicitly bound to the pre-follow-up tested tree; they are not results of this new change. Fresh validation, independent review and latest-head Codex review are required before merge.

## Bounded tracking correction: fresh validation (2026-10-14)

The follow-up above is now independently reviewed and freshly validated at local correction commit `c453922f105ceed0f26b9fc2a8d2d83cd642db16`, tree `cc2108be347a7c1fa50af0e8f1b26ea97b56e7b9`, with actual published parent `32feb06daf52d6dbeca644a849bffd29a6253400`. The dated DECISIONS amendment records the bounded presentation contract while preserving the historical full-snapshot decision. Only the nine reserved product/test/document paths changed; no sprite UV, generated input/output, historical CRLF blob, or legacy gitlink was changed.

- Fresh focused NeoForge execution: 66 tests in 11 suites; zero failures, errors, or skips.
- Fresh full Java/build execution: explicit `:core:test --rerun :localization-tools:test --rerun :migration-tools:test --rerun :neoforge:test --rerun build --no-build-cache`; 4,396 tests in 914 fresh suites: core 2,040, NeoForge 2,022, migration 331, localization 3. All four actual test tasks executed; zero failures, errors, or skips. Build passed.
- Fresh targeted native21: all 13 Bottle Crate cases, including the new actual update-packet regression, plus the same 8 shared Bookshelf cases passed. Every exact source-derived effective name was acknowledged individually, matched structure metadata, and reached its official lime marker. The new regression checks an actual tracking packet under 1 KiB while the nine full-component saved stacks exceed 2 MiB.
- Native lifecycle proof includes acknowledged nine-chunk force-load removal, empty force-load query, normal stop acknowledgement, saved-world shutdown messages, exit 0, and no surviving actual server or run JVM. Actual server identity was PID 167/start_ticks 3005222, observed and verified absent within the same invocation. Focused/full invocations independently verified no surviving run JVMs.
- All 67,861 tracked modern payloads and the committed/index tree remained unchanged across validation. The genuine legacy checkout was clean at pinned commit `3703e40308c8c030763fd6297dea8b210d2a77b1`, tree `a164302f62a326208fd2076de6fb7cdb0b4602ee`; it was moved atomically without copying or symlinks. No generation rerun was needed because no generator inputs or outputs changed.

The pre-validation correction checkpoint is `PR407-c453922f-bounded-visual-checkpoint.tar.gz` (250,522 bytes; SHA256 `4330b174501b14513d1e8684fd6650631a2e48524ea3f5ea26a82417d8d4f49d`). Fresh XML, native world/logs/transcripts, source bindings, exact drivers/manifests and lifecycle receipts are in `PR407-c453922f-bounded-visual-fresh-evidence.tar.gz` (15,693,553 bytes; SHA256 `221174c866f81dcfa3bc024e04bd7a4228ad754e8404cf95abde778f8bfa12c5`). Both archives passed official Library upload/materialize byte verification; the fresh evidence roundtrip verified all 1,022 manifest files. Ephemeral RCON credential files are excluded.

This report-only addendum does not change the tested product/test bytes. Native21 remains targeted development evidence (`full_gate=false`, startup watchdog 180000 ms), not a new full-default native acceptance, TCP-client run, rendered-client screenshot, or broader B04 closure. Latest-head Codex re-review and repository merge requirements remain mandatory before merging.


## Retained combined-parent conflict evidence (2026-10-14)

The following excerpts are retained verbatim from parent `1c2e8096165a6ec75ff4949ba3fe760ead24a1a6` during integration with `1c50876cfe268c3a164d4b6fa7d0a149868f2c9b`. They describe their original candidate checkpoints, including pending gates later superseded by the source-bound evidence above; they are not current integration acceptance claims. No final combined Java/native/restart result is claimed here.

### Historical combined-parent excerpt 1

Candidate branch: `agent/dot/b04-vanilla-bottle-crates`; isolated product baseline `eaf9af81e5bf0c9530cdcd6e378c2f3ffd63a964`. Bookshelf work is parallel, independently owned and not included in this candidate's evidence.


### Historical combined-parent excerpt 2

The independent Bottle Crate recovery point is977141d152bbfb8f489046eb5662d69b07177efb. Subsequent acceptance uses the dedicated stack with Bookshelf production tree733a99b9d014af68c5c7a1eebc216c04c0027a34 (base0c10d41e, imported tree verified before applying the Bottle Crate diff). The union preserves170actual paths and both six-entry families; final official generation/compilation remains pending. Source count1400 and variant-key count1375 retain strict tests. Independent integration review found no lost branch semantics or duplicate shared overrides.

The integrated candidate also closes Loader102 aWooden sound/axe-efficiency and strengthens the portable lifecycle case to ordinary ServerPlayer.gameMode.destroyBlock, without scatter or duplicate carriers. These final changes are not covered by the earlier isolated80-test result.


### Historical combined-parent excerpt 3

- Driver Python syntax: PASS. Targeted list currently10bare-method IDs independently matched against source discovery; runtime acknowledgement and official markers still pending. The three PNG imports are byte-identical to pinned originals.
- First official catalog/datagen/reviewed localization/visual derivation: PASS. Catalog1395, six exact identities with no inherited Plastic; official double-generation stability still pending. Initial command used a nonexistent module name and failed before work; corrected migration-tools task succeeded.
- Main and test compilation: PASS after fixing three test-only accesses to package-private hasCovers; public per-face attachment observations now used. Focused Java:80PASS,0failures/errors/skips (core6, migration7, NeoForge67), including asset coverage, variant translations, visual-family freshness and actual item-state ownership. Full test/build remain PENDING.
- Focused execution binding: Reviewed generator finished17:00:03.077UTC; focused Gradle configuration had started16:59:57.858UTC before that exit, a scheduling mistake. First actual JUnit suite started17:00:18.190UTC after all generator writes; focused ended17:01:10.639UTC. All47,548checked source/build resource files are byte-identical afterward. No start-instant source hash exists; current-tree hash is recorded after execution. This is not represented as a pre-frozen full acceptance capture.
- Targeted native10cases: PENDING.
- Two-process normal save/stop/restart: PENDING. Helpers register only with `gt6modern.bottleCrateRestartTests=true`, explicit namespace, no GameTestHolder. Default full discovery must not include them.
- Client visual execution: PENDING; static geometry/texture/API checks are not screenshots.
- Full default native suite: reserved for exact combined Bookshelf/Bottle Crate integration tree; no full-suite pass claimed for this isolated candidate.
- Draft PR, independent published review: PENDING.


### Historical combined-parent excerpt 4

Run the listed gates in the coordinated single-JVM window. Preserve Bookshelf's independent shared-file changes when integrating, regenerate the exact combined tree, then review the actual published head. Do not merge or close B04 from this stage's partial evidence.

## Next task

Finish this stage's generation, compile/runtime validation and draft review before reporting delivery.

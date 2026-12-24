# Task
B04 — Universal Extender30255 / Bridge30755 redstone, sided comparator consumers and original acquisition recipes. This is a reviewable B04 stage; the complete package and other universal control/USB channels remain open.

# Changed
- Pure-core immutable three-sample extender state; platform runtime sampling, real-time bridge lookup, cover overrides and loaded/current-host access.
- A dedicated vanilla comparator mixin redirects exactly two existing analog calls, supplying the physical consumer face only for the two universal profiles. Existing source-crafting mixins are untouched.
- Source-shaped acquisition from canonical ingredients, including registered Circuit T3 (Advanced)30303, StainlessSteel fluid medium26162 and Platinum item medium25202. The existing pipe providers are reused.
- Focused unit/native tests cover actual placed machines, real vanilla comparators, survival crafting/placement, signal cycles, chunk/double-chest-partner unload and fresh reconstruction.

# Legacy references
Pinned [GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1](https://github.com/GregTech6/gregtech6/tree/3703e40308c8c030763fd6297dea8b210d2a77b1):
- `gregtech/tileentity/extenders/MultiTileEntityExtender.java:108–117,160–166`: cached front redstone, front comparator, other-five maximum, weak physical-front routing.
- `gregtech/tileentity/extenders/MultiTileEntityBridge.java:103–104,143–144`: query-time redstone and comparator methods use opposite side, with distinct caller conventions.
- `gregapi/tileentity/base/TileEntityBase01Root.java:577–594`: incoming offset and comparator override/fallback. Comparator passes neighbor's physical face.
- `gregapi/tileentity/base/TileEntityBase06Covers.java:387–415`: cover input/output wrappers, including zero replacements; query-to-cover-side conversion exactly once.
- `gregapi/block/multitileentity/MultiTileEntityBlock.java:203,211`: weak and comparator caller conventions.
- `gregapi/cover/covers/AbstractCoverDefault.java:78–80`, `CoverRedstoneEmitter`, `AbstractCoverAttachmentScale`: ordinary pass-through versus active output replacement.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:1960,1975`: patterns XRY/CMG/YSX and SYR/XMX/CYG, SS casingMachineQuadruple, two SS and two Pt pipeMedium, SS spring/gearGt/rotor and OD_CIRCUITS[3].
- `gregapi/block/multitileentity/MultiTileEntityRegistry.java:208`, `gregapi/util/CR.java:163–168`: DEF_REV_NCC does not include MIR.
- `gregtech/items/MultiItemTechnological.java:702`, `gregapi/data/CS.java:166`: Circuit_Advanced30303 and gt:circuit3 identity.

Modern source: Minecraft1.21.1 `ComparatorBlock.getInputSignal`, NeoForge21.1.230 source lines92–112. Direct line98 and through-solid/item-frame branch line105 are the only two target calls; actual bytecode offsets50/132 both invoke `BlockState.getAnalogOutputSignal(Level,BlockPos)`. No double-chest branch is rewritten.

# Behavior preserved
- Extender30255 samples only on loaded server ticks: front input goes to the other physical faces, max of other-five goes to physical front, front analog goes to every face.
- Bridge30755 weak queryQ reads incoming opposite(Q), meaning the same physical output side; comparator physicalP reads incoming opposite(P). The two entry points deliberately do not share one ambiguous side argument.
- Comparator uses neighbor analog override when available, otherwise redstone. Disabled signal profiles retain zero analog in relay input paths. Ordinary strong output is0. Installed emitter/progress-scale overrides can emit0 instead of falling through to native power.
- Eight existing inventory/fluid profiles, their stable facades, sensor forwarding, facings and schema1 persistence remain unchanged. Signal samples are transient as in the source.
- Original9-slot recipe quantities/layouts and identities; nonmirrored. SS26162 is a fluid pipe and Pt25202 is an item pipe, both exact pinned medium targets. No new medium-form alias or copied upstream recipe.

# Intentional differences
- The directionless external analog API on30755 returns0; it cannot represent multiple directional values. Actual vanilla comparator and GT relay consumers use the sided path. No six-face maximum is substituted.30255 has a single exact cached unsided value.
- Actual reentrant real-time cycles fail closed at0 rather than overflowing. Valid chains are not blanket-rejected.
- Loaded/current-host and double-chest-partner checks prevent reads that would load missing chunks. Bridge output-change polling schedules modern neighbor/comparator refresh while the returned signal remains query-time.

# Validation

Historical evidence below belongs to the original PR401 candidates only. The 2026-10-15 integration onto frozen4b025a956bdac0d8264a80bb8fa158b5f4f43762 has not run Java, datagen or native acceptance. In particular, the original1031-case1023 PASS /8 required FAIL result remains historical and is not a new integrated result.
Current status: integrated on four-PR main24d7f0; final focused/native regression and full test/build passed. The one original-configuration full native capture is valid COMPLETE with1023 PASS /8 required FAIL; the post-evidence documentation head requires exact-head re-review.

Executed prerequisite: baseline `65cacbc2cc7d6da4fb4a3721f59a2ba2ca6dc59b` `:neoforge:compileJava` PASS (4m1s,3 tasks). This bootstrapped the replacement executor's empty dependency cache and does not validate the candidate or the eventual four-PR merged main.

Baseline focused core attachment/redstone155/155 and old extender/side-attachment/portal-channel23/23 passed (0failure/error/skip,18 XML files,2m18s), bound to65cacbc with tracked source clean after the run. No old stage result is reused as proof of new code. Candidate `:core:compileTestJava :neoforge:compileTestJava` passed (40s). Focused candidate tests passed157core+28NeoForge=185 (0failure/error/skip). Official `:neoforge:runData` passed twice: first run preserved all47508 existing resources and added exactly the two approved recipes; second run preserved all47510 artifact files byte-for-byte, written0/removed0 (datagen cache files excluded). The actual #398 delta was subsequently merged and validated separately below.

Targeted dedicated-server development acceptance ran41 exact official GameTests:9 new universal signal/recipe/lifecycle cases plus32 old extender, boundary, cover and forwarded-sensor regressions. All41 passed with each exact TestFunction metadata and official lime completion marker. The server accepted normal stop and exited0; no forced shutdown occurred. All23 candidate source hashes were unchanged across the run. This is targeted acceptance, not the complete official native gate. The new cases include six-axis API semantics and all four horizontal vanilla comparator orientations, direct/through-solid, zero-valued emitter/progress-scale override, strong0, valid chains and actual reentry, naturally ticked updates, double-chest-partner unloading and separate full unload/reconstruction for30255/30755, and supplied canonical ingredients→real crafting-menu consumption→placement→signal.

Full `test build` on the frozen65cacbc candidate passed in10m58s (exit0;56 actionable tasks:42 executed,14 up-to-date). All four test tasks executed, with901 fresh XML suites: core2021, NeoForge1949, localization3 and migration328, total4301 tests with0 failure/error/skip. All23 source hashes remained unchanged. This is the current candidate full build; final-main delta validation remains separate.

Independent read-only candidate review found no substantiated P1/P2; final exact-head PR review remains required.

Final four-PR main24d7f0aa0492564df32eb11ab60c79bbd010fc7c was merged into the candidate. Relative to that main, exactly23 approved paths differ; all other main blobs/modes are retained. Append-only docs preserve both stages; MachineBlock retains Bin weak/strong early-zero before universal handling, and MBE retains Bin tick/cover isolation. Independent integration review found no substantiated P1/P2.

Final combined code tree900250e6eb37271b822daf89f2e3e349b8a36c99 passed249 focused tests (core161 + NeoForge88), then64/64 official-command targeted native cases (the original41 plus23 Ender Bin/fluid/menu/recovery cases). Every case bound exact metadata and an official lime marker; cleanup and normal stop succeeded, process exited0, source unchanged. The later full `test build` passed in11m41s, exit0,56 tasks (31 executed /25 up-to-date):906 XML suites with4337 tests, zero failures/errors/skips.4334 tests executed fresh (core2026, NeoForge1980, migration328); the unchanged localization task reused3 earlier passing tests. This evidence does not include the separate unmerged Filter follow-up or imply an original-configuration full-native pass. Only documentation is updated after this validated code tree.

The single original-configuration full native capture on published58601678e5b665c694cf2e3040d1d8ebefb4cb33 is **COMPLETE and valid:1031 tests,1023 PASS /8 required FAIL**, no optional failures/skips,1345.611 seconds, child/capture exit1, no timeout. COMPLETE, results.xml, discovery and raw console are present; official `validate_summary`, `require_complete_actual` and `validate_run` agree, with errors empty. All9 new cases and all64 affected targets passed within this full run, with no missing IDs. This remains an overall FAIL, not an all-green native gate.

Six failures explicitly report normal-terrain, required-seed or actual-server-restart prerequisites: `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`, `naturalnetherdepositlifecycle`, `naturaloverworlddepositlifecycle`, `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `verifytreeproductsafteractualserverrestart`. The other two, `catalogclockphysicallifecycle` and `drumclockphysicallifecycle`, fail at `oldSensor not removed`; their cause is unproved. They are not in the64 affected-target list and are not classified as old failures, environmental exemptions or flakes. No valid same-ID full-main baseline exists, so formal comparison is BLOCKED and was not run.

A once-only, unchanged58601678-source two-case isolation subsequently passed2/2 with exact metadata, official lime markers, forced-region cleanup, normal stop and process exit0. Original900-tick case timeouts remained unchanged; the dedicated development server used the previously established180000ms startup watchdog rather than the full runner's default60000ms. The first external preflight stopped before JVM launch because validator import had created an untracked Python cache; that generated cache was retained with formal evidence and the source remained unchanged. Isolation proves those cases can pass separately; it neither explains the full-suite failures nor changes the1023/8 full result. The complete original full world/raw7040-file snapshot and source/JAR restoration chain are retained. No second full run was performed.

Codex independently reviewed published58601678e5 and reported no major issues ([review](https://github.com/gt6-modern/gt6-modern/pull/401#issuecomment-6127315903)). PR401 remains draft; these final changes only record evidence in the report and parity section and require exact-head re-review.

# Documentation updated
Append-only stage sections in LEGACY_MAPPING, DECISIONS and PARITY_MATRIX; this report. No aggregate completion status is changed.

# Risks / TODO
- T3's existing standalone registration and ingredient identity are verified. Its catalog obtainability is still DEFERRED_RECIPE: supplied-ingredients→craft→place→signal is the acquisition acceptance boundary, not ore-to-circuit manufacturing.
- All four merged stages are retained on24d7f0; the separate Filter follow-up is not included. A valid same-ID full-main native comparison is unavailable, so no zero-regression comparison is claimed.
- The8 required full-native failures remain acceptance gaps; the two clock lifecycle causes remain unexplained. Final documentation-head exact review remains open. PR401 is published as draft; independent current-code reviews found no substantiated P1/P2. This report is not a pass certificate.

# Next task
Complete this stage's validation and independent review, then reassess B04's still-open package acceptance boundary. Do not mark the package complete from this stage alone.

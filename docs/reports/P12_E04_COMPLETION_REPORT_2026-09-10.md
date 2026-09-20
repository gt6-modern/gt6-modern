# E04 completion report

### Task

`P12-E04 — Complete manual and automatic tool machines`

Status: **PARTIAL — under review, changes requested (2026-09-11)**. The original 2026-09-10 status below claimed the complete 206-GameTest gate and final joint build; that claim is preserved in this report as a historical snapshot of the b49 candidate and is **not** current-head acceptance. Not all review findings are resolved.

## 2026-09-11 review followup

- Published `75783dc9a` scope: capacity/dimensions/faucet corrections — full gate GREEN.
- This followup includes EmptySlot, manual worn-break, per-item output chances, fixed Vanilla F04 domain, and native Lava corrections.
- First 4 GameTests GREEN; per-item output-chance RED 2/2, then final combined 6/6 GameTests GREEN in 3m6s.
- The original full 763-test gate had 3 legitimate fixture collisions (test gravel input matched the real `source_0681` gravel→flint mortar recipes); the barrier fixture preserves rollback/cache checks, and the final test build is GREEN in 7m56s (56 tasks: 9 executed, 47 up-to-date).
- Closed: anvil directional bending / manual hammer admission (actual auto impact side fixed), manual anvil fatigue/haste work+exhaustion, and sifting fatigue baseline2/amp+3 (baseline8 advances). Juicer and easy billet rolling suggestions were false premises against pinned legacy (rolling 32/3 = 10); unchanged.
- Final PR207 combined evidence on 192.168.88.9 Docker: 33/33 required focused GameTests GREEN 4m33s; full test build GREEN 18m27s (56 tasks: 46 executed, 3 from cache, 7 up-to-date); 2,145 tests (core 1,081 + NeoForge 763 + migration 298 + localization 3), 0 fail/error/skip. Logs `pr207-final-games.log` and `pr207-final-full.log` under `/home/danyi/gt6-ten-tasks-20260908/pr-review-20260911/`. This focused 33 is distinct from the historical 206 gate and is not user/client/full-source acceptance.
- PR208's separate integration gate (2,236 tests + 3 GameTests) is not E04/F04 coverage.
- The Validation section below is the 2026-09-10 historical snapshot, not current head acceptance.

E04 owns 214 approved identities across 16 legacy classes: 204 `tool_machine` identities and 10 `autotool` identities. The 16 classes are Anvil, Basin, Faucet, Mold, Smeltery, Mortar, GrindStone, Juicer, MixingBowl, MixingBowlTable, MoldCoinage, SiftingTable, AdvancedCraftingTable, ChargingCraftingTable, AutoToolHammer and AutoToolIgniter. The automatic denominator is exactly four Hammer plus six Igniter variants; no seventeenth source class was invented.

### Changed

- Added pure core state/rules for tool work, material input, anvil operations, mold shape/content, smeltery thermal/alloy state, Juicer, Sifting and AutoTool timing.
- Added NeoForge blocks, block entities, menus/screens, capabilities, versioned persistence, player/tool transactions and server-authoritative world interactions for all 16 families.
- Added the real `gt6modern:selector_tag` carrier with versioned integer `selector_configuration` 0..24; Advanced Crafting admits only 2..9 and consolidates a mixed physical grid transactionally.
- Added bounded adjacent item/fluid preflight, including remainder and multi-container conservation, without a new general transaction framework.
- Added client registration, ModelData publication, Mold/Juicer mesh logic, source-derived assets, locale/model generation and the strict T113 two-screen extraction gate.
- Final immutable b49 candidate: `sol-e04-b49-final-candidate-r3.tar`, SHA-256 `69EA03BCAFC36E6896E7E52AE5EE12C5408F3F97D326F02F6B9EB32637253775`, relative to `b49cb677673793330f4e91162577c057d175e1e9`; its 532-path inventory includes the 13 accepted formal runData/canonical outputs.
- The reviewed E04 r4 contribution component on F05 `b4079dc5...` contains 446 paths (`A=416`, `M=30`, `D=0`), SHA-256 `9116748801AB2BBBB5122639B9D6AB4B8B9E70B8495FB9AD4A339E688B6557ED`. It is an input to the E04+F04 joint publication tree, not an independently runnable PR claim. The inherited Sluice67 is excluded from this component inventory.
- `ToolAnvilVanillaIronGameTests.java` and `ToolCrucibleOreGameTests.java` remain unchanged in the joint acceptance surface. They cross the E04 machine/F04 recipe-publication boundary and are not removed or weakened to manufacture a standalone result.

The joint publication test inventory contains 90 exact GameTest classes with 206 declared methods and 24 E04 focused JVM-test source paths. The 214 identities are registration/family coverage; GameTests are shared behavioral scenarios, so the denominators are intentionally not one-to-one.

### Legacy references

Pinned legacy revision: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `legacy-reference/src/main/java/gregtech/tileentity/tools/MultiTileEntityAnvil.java`
- The same directory's `MultiTileEntityBasin`, `Faucet`, `Mold`, `Smeltery`, `Mortar`, `GrindStone`, `Juicer`, `MixingBowl`, `MixingBowlTable`, `MoldCoinage` and `SiftingTable` classes.
- `legacy-reference/src/main/java/gregapi/tileentity/tools/MultiTileEntityAdvancedCraftingTable.java`
- `legacy-reference/src/main/java/gregapi/tileentity/tools/MultiTileEntityChargingCraftingTable.java`
- `legacy-reference/src/main/java/gregtech/tileentity/autotools/MultiTileEntityAutoToolHammer.java`
- `legacy-reference/src/main/java/gregtech/tileentity/autotools/MultiTileEntityAutoToolIgniter.java`
- Supporting contracts: `gregapi/util/UT.java` last-click helpers; `gregapi/util/WD.java` L404–409 positional environment temperature; `gregapi/data/FL.java` fluid temperature/density/units; `gregapi/item/multiitem/behaviors/Behavior_Tool.java` work-to-wear conversion; and the pinned F04 handler definitions consumed by these machines.

### Behavior preserved

- Anvil top admission/return, hammer work and dual wear, side splitting and AutoHammer callback are transactional.
- Basin/Mold/Faucet/Smeltery preserve material-unit conservation, temperature/acid gates, solidification, container transfer, automatic flow, coalesced redstone updates, rain/environment interaction and source world effects.
- Mortar, GrindStone, Juicer, Mixing Bowl/Table and Sifting preserve source hit regions, hand/tool restrictions, fatigue/work cadence, probabilistic outputs, persistence, partial-inventory remainders and exactly-once drops.
- Coinage preserves portable/fixed patterns, configuration persistence, single-slot automation and loaded-block drop conservation.
- Advanced/Charging Crafting preserve slot priorities, blueprint/selector layout, output/remainder rules, adjacent item/fluid supply, simulate-before-commit semantics and five tool-slot charging.
- Auto Hammer/Igniter preserve four/six parameter families, signed packet input, action/cooldown phases, stop state, overcharge effect, permissions and versioned restore.
- Dynamic thermal environment uses positional biome temperature (`Biome#getTemperature(pos)`), retaining altitude cooling.
- Mold follows NeoForge 21.1.230 ModelData flow: the manager caches `BlockEntity#getModelData`, section compilation passes that snapshot into the baked model, and update tags request refresh.

### Intentional differences

- Legacy numeric metadata/raw NBT are namespaced IDs, Data Components and versioned semantic snapshots; raw 1.7.10 save compatibility is not claimed.
- NeoForge capabilities, menus, model data and resource generation replace old Forge platform APIs.
- T113 retains two separate concrete screens: Crusher progress/energy and Tool Crafting source/storage layouts do not prove a shared GT6 widget contract.
- Dedicated content rendering beyond E04 persistence, synchronization, geometry, ModelData and approved asset closure remains H03-owned; H03 visual acceptance is not claimed.
- F04 remains sole owner of recipe publication, including Selector Tag's 26 reachability recipes. E04 tests the carrier/component, eight layouts and transaction conservation, not those 26 recipes.

### Validation

Final joint acceptance:

- The final aligned E04+F04 source retains all 90 GameTest classes / 206 methods and uses the approved strict `MaterialFormItem` bridge. No test was excluded.
- Warm game3 actual: 206/206 required GameTests GREEN, 0 skipped, completed in 8.302 seconds; Gradle BUILD SUCCESSFUL in 1 minute 52 seconds (11 tasks: 4 executed, 7 up-to-date). Raw log `e04-f04-joint-final2-evidence/gametest-206.log`, SHA-256 `F627C2A80EB3DD1D7C6F7BB6627854978FF3F55D4715FB8A62DD76FF65A62B6B`; aligned source-content inventory SHA-256 `3628008AC7BA4483DDD80C607B74076B74813099A4898D869891FDF67928E171`.
- Final joint `test build`: 620 suites / 2,134 tests GREEN, 0 failures/errors/skips (core 1,074, NeoForge 759, migration 298, localization 3). The final warm verification completed in 4 minutes 58 seconds with 56 tasks (21 executed, 35 up-to-date). Raw SHA-256 `8023EAA43ECE15457B58EA32689C1DB8564BB57981334B8E599AD8A3F1F795A4`; evidence SHA-256 `BE17FA578A33456A8C57FF143B75149BA843A2F75BC07C2EFD1099B8DCE9E728`.
- F08's final 15-test gate remains separate and is not presented as E04+F04 acceptance.

Historical evidence:

- Formal Form/Reviewed generation: two stable rounds; both verify tasks GREEN; no skipped formal task.
- `runData`: two stable rounds; second `written: 0`, `removed: 0`.
- Post-runData canonical visual derive/check GREEN; `VisualFamiliesManifestTest` 4/4 GREEN.
- Mold focused final: TextureMesh 4/4 plus WorldModel 2/2 GREEN.
- T113 extraction gate GREEN.
- Full project tests: 1,804 tests, 0 failures/errors/skips (NeoForge 720, core 839, migration 242, localization 3). The later UI-gate build ran 55 tasks: 4 executed, 51 up-to-date; BUILD SUCCESSFUL.
- Positional Thermal focused after correction: 2/2 required GREEN, BUILD SUCCESSFUL in 38 seconds; `e04-b49-final-r1-evidence/thermal-positional-focused.log`, SHA-256 `229601208D6F0F100C3643C36A3CD94C20AB7163CA1CA4C3A34E2BE89CB799CB`.
- Sluice closure has E04-scoped core21 + NeoForge28 = 49/49 focused GREEN, two-pass runData stability, canonical visual GREEN, Reviewed generation/verify stability and `build -x test` GREEN. F05's additional universal-snapshot test is not copied or counted as E04. Exact shared layer SHA-256: `C5E9007111A7180618ACEEBDC5A54F497999B2979E4552545F7017FF29C3CB74`; bounded evidence SHA-256: `65E375A1C6780465963C1B10F006EB216A13C1AA3E9014F8E3B653C0997E71B5`.
- Successive full-stack RED boundaries reached 204/206 and then 202/206 after earlier fluid/catalog fixes. The latest joint r3 failures are four existing Anvil input reachability paths; raw log SHA-256 `5ABDF35416F3778B104AA08730EA017B64C8D87134019CB183C152DAE7518AB0`, source inventory SHA-256 `3ACE56DA195D6B8D736BEED25F333200916692F714278C6946C250291F62E5C9`.
- A parent-only dependency diagnostic temporarily excluded the two already-known cross-domain cases and completed 177/204. Its 27 failures map to absent F04 Mortar, Sifting, Anvil, Grindstone, Mixing and native-wood recipes. This evidence established the E04+F04 joint-PR boundary; it is not an acceptance result. Raw log SHA-256 `BE751AC41B40713474F5F08BDF7DC2BED21607A2BA656BFFD9D08A6C8ADBA775`.

Zero-test compile/setup failures and superseded fixture runs are diagnostic artifacts only, not behavioral evidence.

### Documentation updated

- `docs/PORTING_PLAN.md`, `docs/topics/ARCHITECTURE.md`, `docs/topics/UI_COMPONENT_AUDIT.md` and `docs/PARITY_MATRIX.md`: reviewed two-screen T113 gate.
- `docs/topics/ASSET_PROVENANCE.md`: Mortar derivation and 230-file Mold closure, including all 17 reachable stone-host smooth surfaces.
- Shared README/CLAIMS publication remains root-owned.

### Risks / TODO

- The approved bridge closed all four prior Anvil input reachability failures in the complete 206/206 run. Historical RED runs remain diagnostic evidence only; no tests were removed or weakened to manufacture the GREEN count.
- E04 owner has not staged, committed, pushed or published changes.

### Next task

Root final review and publication of the runnable E04+F04 joint PR; F08 remains a separate PR. No next implementation task has started.

# B03 five-tier electric heater contact runtime — 2026-12-25

Scope #922; [#921 red diagnostic](https://github.com/gt6-modern/gt6-modern/pull/921#issuecomment-8049595443) established correct real EU/HU conversion for five source heaters but active contact damage was zero despite measured paid energy and a working HOT positive control. The product retains source paid conversion entirely; no fix to an unproven energy-rate defect, no acquisition/provider/visual/UI/geometry/RF or B04 change.

## Source and semantics

Pinned Loader_MultiTileEntities lines817–821, MultiTileEntityHeaterElectric, TileEntityBase10EnergyConverter, TE_Behavior_Energy_Converter, TE_Behavior_Active_Trinary. Only exact five MultiTileEntityHeaterElectric ids10001–10005 bind activity history. doConversion returns mCanEmitEnergy even if no receiver accepts the offer in waste mode and source overload returns true; actual converter ConversionResult.canEmit() therefore shifts the 64-bit history once per natural pass before the existing overload branch. Source stop immediately projects off, but history shifts and existing buffered waste drain/emission does not change. Source damage min(10f,outRec/10f) and existing modern thermal protection321 are applied only to living entities in actual server-side contact. Under-threshold waste does not activate an idle heater. No new client property or rendering is implied.

[D200](../../reference/DECISIONS.md#d200--identity-bound-paid-electric-heater-history-survives-modern-savereload) documents one intentional modern correction: pinned trinary save reads fields instead of writing them, while modern exact identity-bound heater history is written/read so a reload cannot clear paid hazard. Old v0 ignores unbound history and preserves valid legacy stored energy/mode/stopped/counters, migrating cold; older v1 with absent history and legacy generic transition also start cold. Modern v1 type/identity mismatch retains prior valid state through existing parser protection. Non-heaters do not write or project history. Cooldown counts natural checks in a loaded world, not elapsed wall-clock time.

## Actual server measurements

[Eight native markers and hashes](https://github.com/gt6-modern/gt6-modern/pull/923#issuecomment-8050843220) on local provisional combined 1db5ebee7ddfabaf54398f45ce54806ae07dfa9b/tree fea8cda974426fee5e5a148f7b622fa2187a287d. All 32 pending #917 executable/test/generated paths were verified byte-identical to actual public main a85658de; subsequent local actual-base 140f8c700afb7f47219820d95d06a2da1ae5ce4e/tree 86e7cf6597410f2e12bce5d7f76b6aa2ec9e1d47 differs from native tree only by actual #917 report/mapping/parity docs; draft initial remote024d4efa4798f6ca3c5cd37e79132520eaff1d82 has same actual-base tree. Fresh native server/driver/launcher exit0 at00:26:56 UTC; 8/8 saved lime, no injected activity.

| ID | Paid EU | Real front HU | 12 actual packet EU | Actual front HU | Source contact damage |
|---|---:|---:|---:|---:|---:|
|10001|32|16|384|192|1.6000004|
|10002|128|64|1536|768|6.4|
|10003|512|256|6144|3072|10|
|10004|2048|1024|24576|12288|10|
|10005|8192|4096|98304|49152|10|

Cold contact0, cold HU0 and all wrong-side receivers0; paid EU drain leaves0; simulation no debit, invalid side/family rejection. IV10005 rotated east, actual west paid2×8192 EU to new east receiver8192 HU, old north unchanged4096, total12288. Positive HOT9103 actual paid lava3mB, retained48HU active, damage1.6000004, cold0. Original #921 exact contact red (0 damage across all five paid running hosts) becomes actual green.

New native real LV without receiver: actual 1EU subminimum wasted without heat-contact activation; actual 32EU charged through legal port, emitted0/stored0 and contact1.6. Stop contact0 and rejects input; real same-world BlockEntity reconstruction preserves history2 and stopped, resume retained contact1.6. Fire-resistance and full heat-hazmat both0; exactly63 remaining inactive observed natural shifts after history2, total64 since the pulse, cold0. Not a cold-process restart.

Previous iteration local186338c7/tree00a03eab3e0175d00dd2cf0bcceabcdb1b497869 produced 7 lime and one red existing stopped waste heater v0 case. The unchanged fixture strips schema_version/machine_id from a current save but retained new history, and the first implementation rejected the whole old payload rather than allow the valid resumed state. Actual red marker/region retained and recorded in the product native receipt. Fixed only v0 ignoring unbound heater history while preserving existing validated fields; current v1 remains identity/type strict. Fresh green rerun includes both original #921 cases, new no-sink/history case, existing LV waste, stopped V1 and V0, transformer, and HOT contact controls. No old test modified.

## Coverage

- ElectricHeaterActivity: pure tests onlyFiveExactSourceHeaterIdentities (supports), sourceTrinaryShiftAndExactlySixtyFourInactiveChecks (nextHistory/projected), sourceContactCapAndImmediateStopWithRetainedHistory (contactDamage), canEmitIncludesPaidWasteWithoutReceiverAndSourceOverload (existing actual converter logic result integration). B03ElectricHeaterSourceParityTest.pinnedHeaterRowsAndActivityContactSourceContract anchors source rate, heater class, conversion result, trinary and source save defect.
- EnergyConverterBlockEntity changed paths: B03ElectricHeaterRuntimeTest.heaterIdentityBoundPaidHistoryPersistsAndStopsImmediately, oldModernAbsentHistoryMigratesColdAndMalformedOwnPayloadDoesNotCommit, nonHeaterConvertersKeepExistingPersistenceAndNeverGainHeatContact exercise typed save/load and cold transitions, identity, stop, nonheater unchanged. Native unchanged diagnostic electricHeaterFiveTiersPaySourceHeatToRealFrontReceivers and electricHeaterActualPaidActiveContactComparedWithHotControl, new electricHeaterNoReceiverPaidContactStopResumeHistoryAndProtection exercise actual serverTick projection/contact paid and waste, cold, stop/resume, protection, actual reconstruction and natural cooldown. Existing EnergyConverterGameTests.heaterPassDrainsStorageThroughWasteEnergy/transformerConvertsVoltageLosslesslyIntoNeighbour, EnergyConverterStoppedGameTests.stoppedWasteHeaterRejectsIntakeButStillDrainsV0/V1, B03HotFluidGeneratorGameTests.activeContactAndSourceFireChanceUseActualBurnedHeat preserve actual existing behavior. No other public conversion methods changed.
- EnergyConverterBlock.entityInside: original contact and new neighborless native case exercise actual living damage and no damage cold/stopped/protected; exact source-heater guard and no other family changes. Geometry/client overlay excluded.

No structural clone (small pure source-specific stateless helper and narrow existing host branches; existing thermal-protection helper directly reused). No new production class over 800 lines. Verification cost 8 new JUnit @Test, 66 JUnit assertion call sites, three native GameTests (two diagnostics reused intact with 25 require and 13 accumulated discrepancy call sites).

## Complete Java and build verification

[Exact full receipt](https://github.com/gt6-modern/gt6-modern/pull/923#issuecomment-8052326591): local 140f8c700afb7f47219820d95d06a2da1ae5ce4e/tree 86e7cf6597410f2e12bce5d7f76b6aa2ec9e1d47, 6,515 Java tests with zero fail/error/skip, light 3,427 (core 2,980 actual fresh/512 XML; migration444 actual fresh/131; locale3 unchanged inputs UP-TO-DATE/2). NeoForge 3,088 actual executed across 592 unique classes (machine1536/189, data507/117, client128/46, other571/134, recipe138/55, worldgen208/51; zero duplicate and exact client/recipe/worldgen class-set coverage). Offline split runner used pinned cached platform artifacts; no additional manual Actions. Full runner wall time about 69 minutes including heavy lock coordination. Full build exit0 01:35:34 UTC, runner0 01:35:45 UTC, build 6m52s 45 tasks (31 executed/14 up-to-date), 3 locale catalogs/32115 translations, 9,610 packaged loot tables, 4,872 PXL artifacts pixel-identical.

Both package CRC pass:

- Sources JAR 32,873,970 bytes, SHA256 `9f0dbe1a9fa9ff85aa6ab28eb800c9180643e4baab14a9812d81cbf0d1b1321f`.
- Runtime JAR 39,852,534 bytes, SHA256 `cf48a0b2291e603cca6cd285ce8e4b76eda3f53142c7b1f89da53f7ccbbce090`.

Actual main b13d3e9a (#925 future B02 scope) synchronized after full; diff from verified source tree is only coordination window and this stage evidence, classification and D200. Executable/test/generated paths unchanged. Latest Codex/required CI before integration.

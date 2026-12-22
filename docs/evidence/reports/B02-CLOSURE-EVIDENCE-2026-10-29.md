# B02 closure evidence — 2026-10-29

## Decision and scope

**B02 remains ACTIVE, not COMPLETE_ON_MAIN.** This report reconciles six merged
functional stages; it does not certify the whole package or reopen product work.
Lead worktable name/tint/catalog presentation in [#537](https://github.com/gt6-modern/gt6-modern/pull/537)
is **DEFERRED / NOT COMPLETE** by Owner instruction. B03 liquid-motor and B04
pipe-contact work proceed independently; their completion is not asserted here.

The [formal B02 DoD](../../plans/PROJECT-DELIVERY-2026-10-03.md) is manufacturing parts/tools
from obtainable resources and actual processing, with own-family menus, state,
saving and side rules. B05 chemistry, B07 structures and B11 integrated supply
remain interfaces with explicit supplied inputs; this is not a promise that every
content item is self-supplied by B02. MP01 remains separate real-multiplayer work.
The #519 72000-tick long native run remains **WAIVED**, not PASS and not rerun.

Scope authority is merged [#547](https://github.com/gt6-modern/gt6-modern/pull/547),
`7f648ddf239f446616f3e538d0f75f73ee3a8e5c`. This report changes no product,
CLAIMS, parity/migration ledger or historical report. The six stages below are a
bounded recent-stage evidence matrix, not an exhaustive inventory of older B02
work; existing committed B02 reports retain their original candidate attribution.

## Evidence provenance and candidate binding

Source inspection uses main `7f648ddf239f446616f3e538d0f75f73ee3a8e5c` and legacy
checkout `3703e40308c8c030763fd6297dea8b210d2a77b1` (both verified locally).
GitHub PR metadata, bodies, issue comments and the final #535 inline review
reply were fetched directly. Tests were
**not rerun** for this report. Historical counts below are attributed to their
receipts, not newly reproduced local results. Parent's native audit informed the
questions; source bodies and receipts, rather than its conclusions alone, support
the mappings below.

Before report creation, every tracked non-`docs/` entry (73,170 paths, Git object
IDs and modes) matched #535 final tested head
`efd960dcf0a847753479660220f6c2e4b89efba5`. Thus later main documentation changes
have not invalidated that product tree. This is an equality check, not a claim
that the report/main commit ran 5,194 tests. Earlier stage runs belong to earlier
heads; changes to the shared recipe provider are not presented as identical to
all six historical candidates.

Raw native logs, XML, screenshots and historical archives from those developer
cloud runs were not present in this report environment. Receipt archive hashes
are recorded for future retrieval; no archive was downloaded or rehashed here.
The durable GitHub receipts remain accessible evidence of reported execution;
source inspection establishes what assertions exist, not that they ran again.

## Final stage identities and results

All final full-suite counts below report zero failures, errors and skips. Native
counts are separate and are not added to the JUnit totals.

| Stage | Exact final head | Merge | Final full suite / native | Durable evidence |
| --- | --- | --- | --- | --- |
| #523 | `da1629c4bc11c3b0d5f619a14d15914c9a5716de` | `ca20a2c9451e7f1afd42ccfd07d1b64dec268335` | 5167 tests / 1064 XML; 5 native | [final receipt](https://github.com/gt6-modern/gt6-modern/pull/523#issuecomment-6487484511) |
| #525 | `b6ed8ff6954eff002f6f8a4f9aca6c98e5dd1c22` | `cb32d87ec6ff05dfdf11bc1e5d8c226634868efb` | 5173 tests / 1066 XML; 2 native | [final receipt](https://github.com/gt6-modern/gt6-modern/pull/525#issuecomment-6487937197) |
| #527 | `d17fd1b68bb836d0d880d2944e9643c618c9f925` | `cec46a3537da782e2c4721cfa504e6125d62ca90` | 5177 tests / 1067 XML; 2 native | [final receipt](https://github.com/gt6-modern/gt6-modern/pull/527) |
| #529 | `e8649a34c44faf1b7af4de9f3ca4e3cbfbc31e61` | `645c70ba2a9b184d6acf720ce3f844163137bfe5` | 5180 tests / 1068 XML; 3 native | [final receipt](https://github.com/gt6-modern/gt6-modern/pull/529) |
| #531 | `9ebd964e8b4ee69ea291140ad5518ebc9993c1cf` | `2a2e360417c6a2a6058289625dcdbc7b3843a414` | 5184 tests / 1069 XML; 2 native | [final receipt](https://github.com/gt6-modern/gt6-modern/pull/531#issuecomment-6490936919) |
| #535 | `efd960dcf0a847753479660220f6c2e4b89efba5` | `6664d6f659dc0086c2bd7e4caad4b835af859178` | 5194 tests / 1072 XML; 5 native | [final receipt](https://github.com/gt6-modern/gt6-modern/pull/535#issuecomment-6493796487) |


### Failed and intermediate outcomes retained

- #523: first invocation used a wrong test name and did not execute; the next
  acquisition case produced a success marker but the observer timed out. Four
  remaining cases passed with the repaired collector. The final receipt records
  five scenario markers, not five successful collector invocations.
- #525: initial assertion and observer-timeout failures remain history. Final
  two markers bind to head `b6ed8ff6954eff002f6f8a4f9aca6c98e5dd1c22`, tree
  `fa319215c9f078ec98710ba5c2421c3603f5a1e6`. Furnace/tool restoration is NBT or
  ItemStack reconstruction, not physical unload or process restart.
- #527: two native fixture failures preceded the final corrected pass; final
  head tree is `1d1d580e65cb6798ee13e2e42c733ef3b9f64b85`.
- #529: retained red tests and a source-test line-index error are not final
  failures; its three native scenarios reported no failures. Final head tree is
  `b53d3ab34bfa7613c609f5f9f46bdae64f704fcb`.
- #531: the original body still records two final-suite failures in an unchanged
  NetherRack output test. Independently merged #533 repaired the collector race.
  [Final binding](https://github.com/gt6-modern/gt6-modern/pull/531#issuecomment-6490803471)
  supersedes the blocker: 5,184 tests/1,069 XML and 13 focused checks passed at
  `9ebd964e8b4ee69ea291140ad5518ebc9993c1cf`, tree
  `5c60333e157c55c3cfac3905b52e60999f976f46`. Eight stage files matched native-tested
  `71b61d0b97201e542fa8bb2c66c5025422a10a52`; two native cases and double datagen
  were reused by file-hash binding, not rerun on the final head.
- #535: initial `a3c7cabced1a88ed54a3807d17fbd160c421149c` had 5,193 tests and
  three native passes but full build was blocked by the eight-screen gate.
  Reviewed #536 added the ninth-screen audit/window; the gate was not disabled.
  `56ee1a3fa03fc15a68b8e070afdf644835b46d74` passed build/test and observed a
  Chinese canner, then review found P1 partial-slot dirty marking. Final
  `efd960dcf0a847753479660220f6c2e4b89efba5`, tree
  `36d27870cde9f03f0c010636b87b9775f2e67c3a`, fixed it and passed the
  [5,194-test/five-native rereview](https://github.com/gt6-modern/gt6-modern/pull/535#issuecomment-6493710497).
  Two new cases physically unload/reload transfer fixtures. They do not convert
  the earlier processing NBT case into a process-restart test.

### Archive and generation ledger

These SHA256 values are receipt claims, not rehashed local archives. Whole-output
second-pass counts follow each stage's generator boundary; they are not all the
same candidate. No new datagen was needed for this document.

| Stage | Reported SHA256 | Double-generation evidence |
| --- | --- | --- |
| #523 | `e13359150060e2a4d18de321c43447fed4e7ecd40d8dc83c6351b0752b31fc9d` | 51,700 files; one new recipe; prior 16 unchanged |
| #525 | `b816f919c94992b237aedb0d542764efad9a0601c7fad1cd97da0e43d2635418` | 51,707; seven new recipes; prior 17 unchanged |
| #527 | `828796fe2b896a4c493eb79844013d39499aa0ad280bd6c01502a0a7b3ee781e` | 51,708; one new recipe; prior 24 unchanged |
| #529 | `4c0489971a45bedcb073d3824d4264c4c91bdc49170e4ad67df3e67f529c5b8a` | 51,710; two new recipes; prior 25 unchanged |
| #531 | `c0a9e6f812db3aa208a581bbab64e4189a2b41a9d66368b6ad528a17bec3c1c0` | 51,714; prior 27 unchanged; final eight-file reuse binding |
| #535 final P1 fix | `eb233bcccd56b081d2322b7c18309a8e93ec7cab386b6aa2e41b43dc1c857784` | [Final inline receipt](https://github.com/gt6-modern/gt6-modern/pull/535#discussion_r4410986042): 5 native and 5,194 tests; graphical/generated bytes unchanged, earlier evidence reused |
| #535 earlier graphical run | `27b48db4dc56605fc094827019bf5f3a297b02fc13e5c28a283efdb032602f28` | 51,753 payloads match two-pass snapshot at 56ee1a3; this hash predates final P1 fix |


#531 initial archive `a6feed6e64471e906f556b5cbd6c4f110573cdf0b095c24fecaeb9269e4d8bc7`
and #535 initial blocked archive
`581c16228c3debb02cd8cecc384885d7313890f79b6309bf8770aaa9551e5d2f`
remain historical. The final #535 [inline review reply](https://github.com/gt6-modern/gt6-modern/pull/535#discussion_r4410986042)
provides the final archive hash above and binds it to `efd960dcf0`, the two
pre-fix dirty-marker failures, five passing native cases and final 5,194-test
build. It explicitly reuses unchanged graphical/generated bytes. The earlier
graphical archive retains its earlier head; neither archive was available for
local rehashing in this report environment.

## Source semantics and native boundaries

All modern source links below pin the inspected main; legacy links pin the fixed
source revision. Acquisition preserves recipe payment and tool wear through
existing adapters. No new core algorithm or platform behavior is implemented by
this report. NeoForge owns the menus, registration, item components and world
fixtures; existing core recipe/state logic remains authoritative.


### #523

[pinned gregtech/items/MultiItemRandomTools.java:537](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/items/MultiItemRandomTools.java#L537).

[B04TachometerAcquisitionGameTests.assembledSensorPaysNineInputsAndControlsRealAxleLamp](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/B04TachometerAcquisitionGameTests.java#L53): Brass parts, eight representable redstone members and 400 screwdriver wear; the actually paid handheld goes into B04 assembly and controls a real axle/lamp. Refined materials, screwdriver, worktable and downstream equipment are supplied fixtures.

### #525

[pinned gregtech/loaders/a/Loader_Tools.java:250](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/a/Loader_Tools.java#L250); [pinned gregtech/loaders/b/Loader_MultiTileEntities.java:2177](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L2177).

[B02MortarAcquisitionGameTests.rawPartsPayVanillaMenusReloadFurnaceAndUseAcquiredMortar](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02MortarAcquisitionGameTests.java#L49): Paid gold rod/rolling pin/clay bowl/furnace/mortar chain ends in real gravel-to-flint consumption. Gold pin costs 50 and breaks into 1–9 scraps; clay reclaim is five balls; ordinary furnace/blasting, no smoking. Raw material budget and vanilla bench/furnaces are supplied. Furnace NBT and tool-stack reconstruction only.

### #527

[pinned gregtech/items/MultiItemRandomTools.java:534](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/items/MultiItemRandomTools.java#L534); [pinned gregtech/items/MultiItemBottles.java:399](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/items/MultiItemBottles.java#L399).

[B02ThermometerAcquisitionGameTests.paidThermometerReadsMoldThenPaysForPlacedB04Sensor](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ThermometerAcquisitionGameTests.java#L50): Four currently representable mercury inputs and two copper plates; exact bottle32765 returns one glass bottle at stack64. Paid thermometer reads actual mold temperature, is consumed in B04 assembly and its placed sensor reads fire on ordinary ticks. No mercury chemistry self-supply or process restart is demonstrated.

### #529

[pinned gregtech/items/MultiItemRandomTools.java:536](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/items/MultiItemRandomTools.java#L536); [pinned gregtech/items/MultiItemTechnological.java:448](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/items/MultiItemTechnological.java#L448).

[B02ElectricalInstrumentAcquisitionGameTests.paidElectrometerAndT6FeedRealB04ElectricSensor](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ElectricalInstrumentAcquisitionGameTests.java#L54): Copper-family fine wire and galvanized steel electrometer differ from compact LV tin wireGt01. Paid components feed actual B04 EU/LU wire/battery/lamp consumers; 400 screwdriver wear and packet loss are asserted. Legal supplied T6 is not low-tier manufacturing closure.

### #531

[pinned gregtech/loaders/b/Loader_MultiTileEntities.java:136](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L136); [pinned gregtech/loaders/b/Loader_MultiTileEntities.java:186](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L186).

[B02AdvancedCraftingTableAcquisitionGameTests.tenLeadIngotsMakePaidTableAndItsPersistentWorkingInventory](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02AdvancedCraftingTableAcquisitionGameTests.java#L45): Ten supplied lead ingots become plates/rods/bolts/screws and a paid table, then actual table crafting and face rules are exercised. Eight stone anvils, tools, vanilla workbench/chest and later oak log are fixtures. Source Lead call is line186 (not old scope185). Modern5000181/stack64 deliberately retains save/inventory compatibility versus source stack16; names/tint remain deferred. NBT roundtrip is not restart.

### #535

[pinned gregapi/tileentity/machines/MultiTileEntityBasicMachine.java:483](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/tileentity/machines/MultiTileEntityBasicMachine.java#L483); [pinned gregapi/gui/ContainerCommonBasicMachine.java:265](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/gui/ContainerCommonBasicMachine.java#L265).

[B02BasicProcessingMenuGameTests.playerMenuPaysCannerRecipeAndConservesPartialAndFullTransfers](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L37): One modern menu uses existing 24 item slots and 15 read-only fluid displays; outputs reject insertion and selector is display-only. Actual paid recipes use supplied registered ingredients/energy/fluid interfaces. No separate inventory, processing engine, persistence schema or custom packet protocol. Modern layout is not legacy pixel parity.


The #535 disk cases seed transfer-only inventory fixtures (including output-slot
rotten flesh), explicitly separate from the three paid-recipe cases. They save
an idle chunk, clear its dirty flag, shift-click, assert dirty marking and count
conservation, wait for eviction/old-host removal, load a different host and assert
post-transfer counts. This proves transfer persistence across real chunk disk
reload, not fresh-world acquisition or server-process restart.

[Graphical receipt](https://github.com/gt6-modern/gt6-modern/pull/535#issuecomment-6493187297):
one Chinese canner at 1280×720, GUI scale2, including title, fluid tooltip,
output rejection, input transfer, progress and single output extraction.
Constructor/layout tests do not extend that observation to all 247 machines,
all locales or MP01. The title issue found by that client run was fixed and the
247-entry title regression is present.

## Test reachability: inspected calls and assertions

The default gate's source sets are `core/src/test`, `neoforge/src/test`,
`tools/migration/src/test` and `tools/localization/src/test` per
[CONVENTIONS §9.1](../../workflow/CONVENTIONS.md#91-测试可达两档).
Native GameTests are supplementary execution evidence and are explicitly marked;
they are not silently counted as default-source-set unit coverage. The following
mappings come from reading invocation and assertion bodies, not import/type hits.

### Test-method key

Short keys below expand to exact source-linked class/method names.


- **P0**: [B02ToolManufacturingRecipeProviderTest.generatesExactSourceBackedChainAndStableSecondRun](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L16).

- **P1**: [B02ToolManufacturingRecipeProviderTest.handheldTachometerKeepsSourcePatternBrassAndAllNativeRedstoneMembers](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L168).

- **P2**: [B02ToolManufacturingRecipeProviderTest.mortarChainKeepsGoldClayFurnaceFlagsAndIronFamily](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L198).

- **P3**: [B02ToolManufacturingRecipeProviderTest.thermometerKeepsLiteralPatternAndExactAvailableIngredients](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L236).

- **P4**: [B02ToolManufacturingRecipeProviderTest.electricalInstrumentsKeepDistinctWiresAlloysAndCircuitTier](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L257).

- **P5**: [B02ToolManufacturingRecipeProviderTest.leadTableChainKeepsExactIdentityPatternsAndMaterial](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L282).

- **R1**: [B02RollingPinCraftingTest.nativeRollingPinRetainsStateAndPaysFiftyWithoutMachineAction](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/tool/B02RollingPinCraftingTest.java#L16).

- **R2**: [B02RollingPinCraftingTest.twoUnitsBreakIntoExactSeededOneToNineGoldScraps](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/tool/B02RollingPinCraftingTest.java#L27).

- **R3**: [B02RollingPinCraftingTest.unusableElectricOrForgedModesDoNotMatch](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/tool/B02RollingPinCraftingTest.java#L37).

- **I1**: [Gt6ItemsTest.mercuryBottleReturnsOneGlassBottleAndKeepsSourceStackLimit](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java#L15).

- **M1**: [BasicProcessingMenuTest.catalogMachineExposesItsExistingRuntimeThroughMenuProvider](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L12).

- **M2**: [BasicProcessingMenuTest.everyCatalogRuntimeSharesItsOwnStorageAndRejectsOutputInsertion](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L20).

- **M3**: [BasicProcessingMenuTest.signedWireWordsReconstructWideProgressEnergyAndSelectorWithoutTruncation](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L38).

- **M4**: [BasicProcessingMenuTest.componentBearingFluidDisplayIsReadOnlyAndNeverPartOfPersistentInventory](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L53).

- **M5**: [BasicProcessingMenuTest.nativeMenuSynchronizerCarriesFluidComponentsAndUpdatesToClientView](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L75).

- **M6**: [BasicProcessingMenuTest.menuTitleUsesExistingCatalogItemTranslation](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L98).

- **S1**: [BasicProcessingScreenTest.genericScreenContainsEverySlotWithoutOverlappingStorageRoles](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/client/BasicProcessingScreenTest.java#L9).

- **S2**: [BasicProcessingScreenTest.clientRegistrationCreatesTheGenericScreenForTheRegisteredMenu](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/test/java/org/gt6modern/neoforge/client/BasicProcessingScreenTest.java#L25).

- **N1**: [B02BasicProcessingMenuGameTests.playerMenuPaysCannerRecipeAndConservesPartialAndFullTransfers](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L37) (native supplementary).

- **N2**: [B02BasicProcessingMenuGameTests.fluidMenuRoundtripResumesPaidRecipeAndUnblocksExactlyOnce](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L41) (native supplementary).

- **N3**: [B02BasicProcessingMenuGameTests.menuPreservesNonconsumingLensAndPublishedSelector](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L45) (native supplementary).

- **N4**: [B02BasicProcessingMenuGameTests.partialOutputTransferSurvivesPhysicalChunkReload](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L49) (native supplementary).

- **N5**: [B02BasicProcessingMenuGameTests.existingInputMergeSurvivesPhysicalChunkReload](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L53) (native supplementary).


### Production class → behavior assertions

| Production class / changed behavior | Tests and concrete assertions | Limit |
| --- | --- | --- |
| [B02ToolManufacturingRecipeProvider](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java#L1) | P0–P5 instantiate the provider, execute `run().join()`, parse outputs and assert literal patterns, identities, components/material alternatives, wear-tool bindings and repeat-run byte stability. | Pure datagen coverage exemption declared for `getName`; P0–P5 and recorded official double generation cover payload behavior. |
| [ToolCraftingStateAdapter](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/tool/ToolCraftingStateAdapter.java#L1) | R1 calls `matchesCraftingTool` and `prepareCraftingRemainder`, compares exact 50-wear state and unchanged input. R2 checks seeded 1–9 gold scrap counts. R3 rejects broken/electric/forged states. | Two public methods directly covered; broader tool forms retain their earlier tests. |
| [Gt6Items](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L1) | I1 obtains registered32765, asserts stack64, one glass-bottle remainder and unchanged input count. | Exercises registration/static construction behavior, not every public accessor. |
| [BasicProcessingMenu](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/BasicProcessingMenu.java#L1) | M1–M6 exercise shared storage, output denial, wide values, fluid copies/click rejection, synchronizer data and catalog title; N1–N5 add real player/persistence behavior. | Public-method matrix below distinguishes native-only cases. |
| [BasicProcessingScreen](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/client/BasicProcessingScreen.java#L1) | S1 constructs and checks slot bounds/nonoverlap; S2 invokes registered factory and checks menu identity. | No unit render assertion; bounded graphical observation is separate. |
| [Gt6Client](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java#L1) | S2 reflectively invokes `registerScreens`, locates BASIC_PROCESSING factory and creates the correct screen. | Changed hook is private; public APIs remain individually unverified below. |
| [Gt6Menus](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Menus.java#L1) | S2 calls registered `BASIC_PROCESSING.get().create` and its screen factory, checking the same menu instance. | Static registration holder, no declared public methods; no entire-registry coverage claim. |
| [StarterTranslations](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java#L1) | M6 calls `hasMachineVariantKey`/`machineVariantTranslationKey` for all247 and checks provider title. | Menu label/locale payloads additionally have recorded official generation evidence; not all catalog branches audited. |
| [MachineBlockEntity](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1) | M1 constructs a basic-processing host and invokes provider; M2 constructs all247 and checks runtime storage/energy symbol; M6 checks title. N4/N5 exercise host dirty/save lifecycle. | Full inherited public-method coverage not established. |
| [MachineBlock](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L1) | N1 calls real player `gameMode.useItemOn` → BASIC_PROCESSING `useWithoutItem` → provider, then asserts opened menu and paid processing. | Native-only changed-hook coverage; default-source-set behavioral mapping not established here. |


### BasicProcessingMenu public-method matrix (strengthened gate)

Although only 115 lines, this new class has at least ten public methods and
requires method-level reporting. Constructor and anonymous adapter methods are
included explicitly. Native-only rows remain default-source-set evidence gaps;
these are not claims that no other test exists.

| Method | Specific evidence / disposition |
| --- | --- |
| public constructor `(int, Inventory)` | M3/M5 instantiate client view; S1 checks layout; S2 creates through registered MenuType. |
| `progressTicks` | M3 asserts exact wide reconstructed value; N1–N3 compare runtime. |
| `durationTicks` | M3 asserts wide value; N1–N3 compare runtime. |
| `storedEnergy` | M3 asserts Long.MAX_VALUE reconstruction; N1–N3 compare runtime. |
| `recipeSelector` | M3 signed-word reconstruction; M5 synchronizes9 and asserts client. |
| `phase` | M3 OUTPUT_BLOCKED and invalid→IDLE assertions. |
| `energySymbol` | M2 all247 families; M5 client EU assertion. |
| `scaledProgress` | M3 positive, zero-duration and clamped-width assertions. |
| `displayedFluid` | M4 copy isolation/components; M5 server→client components/amount. |
| `displaySlot` | M4 all display slots and out-of-range boundaries. |
| `broadcastChanges` | M4 refresh and M5 synchronizer assertions after actual calls. |
| `clicked` | M4 loops every ClickType on all ghost slots and asserts conserved fluid; N1 adds real item/output/stale interactions. |
| `quickMoveStack` | M4 ghost rejection; N1 partial/full inventory and actual output; N4/N5 persistence. Unit coverage of real item-transfer path not established. |
| `stillValid` | M5 asserts client-view validity; N1 asserts server distance/spectator/removed-host rejection. Unit coverage of server branch not established. |
| anonymous `ContainerData.get` | M5 synchronizer and N1–N3 runtime comparisons cover transmitted values. |
| anonymous `ContainerData.set` | M2 sends data13 and asserts runtime selector unchanged. |
| anonymous `ContainerData.getCount` | M5 synchronizer initialization traverses data; no dedicated count assertion identified. |
| item Slot `mayPlace` | M2 rejects all outputs, M4 rejects all displays; N1 confirms actual input use. |
| item Slot `setChanged` | N4/N5 assert dirty flag and physical persisted counts; default-source-set mapping not established. |
| fluid Slot `mayPlace`, `mayPickup` | M4 invokes both for every display slot and asserts false. |

Package-private host constructor is exercised by M2/M4/M5. Package-private
`word` is directly exercised by M3. No additional runtime or save schema is added.

### Large shared classes: explicit remaining method ledger

The six stages modify narrow hooks in existing large classes. The identifiers
below are declared public methods/constructors, not inherited JDK/Minecraft APIs.
**U** means this report did not establish a specific default-source-set behavioral
assertion for that method; it is an evidence gap, not a waiver or proof that the
method lacks tests. Existing unrelated APIs are retained, not scheduled for fixes
by this documentation lane. Constructor overloads are distinguished by source
line. This records individual gaps instead of falsely declaring whole-class
coverage from one touched hook. The package's full strengthened gate is therefore
not claimed satisfied.


#### B02ToolManufacturingRecipeProvider — 406 lines

| Public declaration | Evidence / gap |
| --- | --- |
| [`B02ToolManufacturingRecipeProvider` (L22)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java#L22) | P0–P5 construct provider and inspect generated behavior. |
| [`run` (L24)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java#L24) | P0–P5, actual asynchronous generation joined before assertions. |
| [`getName` (L405)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java#L405) | Declared pure-datagen exemption; diagnostic name, official double-run zero diff covers provider output. |

#### Gt6Items — 932 lines

| Public declaration | Evidence / gap |
| --- | --- |
| [`netherCrystalBlockItems` (L110)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L110) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`materialFormItems` (L228)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L228) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`oreBlockItems` (L232)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L232) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`stoneLayerBlockItems` (L236)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L236) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`decorBlockItems` (L241)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L241) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`coloredClayPitBlockItems` (L245)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L245) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`catalogFormItems` (L249)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L249) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`catalogStandaloneItems` (L253)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L253) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`catalogBlockItems` (L257)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L257) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`catalogTransportItems` (L261)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L261) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`catalogMachineBlockItems` (L265)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L265) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`fluidBuckets` (L269)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java#L269) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |

#### Gt6Client — 354 lines

| Public declaration | Evidence / gap |
| --- | --- |
| [`bootstrap` (L47)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java#L47) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`itemPipelineTint` (L272)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java#L272) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |

#### StarterTranslations — 5158 lines

| Public declaration | Evidence / gap |
| --- | --- |
| [`catalog` (L33)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java#L33) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`machineVariantTranslationKey` (L1377)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java#L1377) | M6: all247 provider titles equal canonical translated key. |
| [`hasMachineVariantKey` (L1389)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java#L1389) | M6: all247 keys asserted present. |
| [`translationKey` (L4193)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java#L4193) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |

#### MachineBlock — 957 lines

| Public declaration | Evidence / gap |
| --- | --- |
| [`appendHoverText` (L50)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L50) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getLightBlock` (L91)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L91) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`MachineBlock` (L112)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L112) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`MachineBlock` (L123)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L123) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`machineId` (L155)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L155) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`entry` (L159)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L159) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getStateForPlacement` (L174)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L174) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setPlacedBy` (L182)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L182) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`newBlockEntity` (L237)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L237) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getSignal` (L382)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L382) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getEnchantPowerBonus` (L660)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L660) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getFlammability` (L669)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L669) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getFireSpreadSpeed` (L684)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L684) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`canEntityDestroy` (L699)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L699) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`onDestroyedByPlayer` (L717)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L717) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`canHarvestBlock` (L743)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L743) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`playerDestroy` (L751)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L751) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`onBlockExploded` (L784)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L784) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getTicker` (L934)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java#L934) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |

#### MachineBlockEntity — 3768 lines

| Public declaration | Evidence / gap |
| --- | --- |
| [`advancedButton` (L75)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L75) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`usbSwitch` (L78)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L78) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`attachments` (L165)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L165) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`supportsAttachment` (L184)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L184) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`MachineBlockEntity` (L314)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L314) | M1/M2 construct hosts and assert provider/runtime shared storage (overload-specific delegation retained). |
| [`MachineBlockEntity` (L323)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L323) | M1/M2 construct hosts and assert provider/runtime shared storage (overload-specific delegation retained). |
| [`portal` (L533)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L533) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`filter` (L538)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L538) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`bookshelf` (L539)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L539) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`mechanicalSafe` (L540)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L540) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`keyLockedSafe` (L541)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L541) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`keyLockedSafeMenuProvider` (L548)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L548) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`mechanicalSafeMenuProvider` (L563)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L563) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`attachmentMode` (L596)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L596) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setAttachmentMode` (L605)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L605) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`extender` (L615)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L615) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`activatePortalByPlayer` (L623)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L623) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`entry` (L627)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L627) | U — native N1–N3 derive/observe entry through actual runtime setup; no default-source-set method assertion established. |
| [`energyState` (L630)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L630) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`observedServerTicks` (L634)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L634) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`lastEmittedUnits` (L638)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L638) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`basicProcessingMenuProvider` (L642)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L642) | M1 reflection invocation, M6 title assertions; native N1–N5 open provider. |
| [`basicProcessing` (L650)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L650) | M1 non-null plus M2/M4/M5 observed storage/fluid/runtime behavior. |
| [`supportsMachineControl` (L702)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L702) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setMachineOn` (L710)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L710) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`refreshMachineControl` (L725)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L725) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`bedrockDrill` (L745)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L745) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`chest` (L750)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L750) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`drawer` (L755)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L755) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`locker` (L760)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L760) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`isMaterialChest` (L764)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L764) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`isMaterialLocker` (L765)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L765) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`lockerRunning` (L766)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L766) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`lockerRunningPossible` (L767)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L767) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`lockerRunningActively` (L768)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L768) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`lockerRunningPassively` (L769)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L769) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`lockerRunningSuccessfully` (L770)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L770) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`materialChestLid` (L771)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L771) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`clientTick` (L774)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L774) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`bottleCrate` (L844)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L844) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`hopper` (L968)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L968) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`massStorage` (L991)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L991) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`massStorageDisplay` (L996)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L996) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`massStorageDisplayChanged` (L1002)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1002) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`enderGarbageBin` (L1013)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1013) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`openFluidFunnelTarget` (L1018)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1018) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`openFluidTapSource` (L1023)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1023) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`openFluidNozzleSource` (L1028)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1028) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`enderGarbageBinMenuProvider` (L1032)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1032) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`enderGarbageDump` (L1040)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1040) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`canInstallAttachment` (L1050)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1050) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`canUseStorage` (L1061)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1061) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`chestStillValid` (L1095)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1095) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`canOpenChest` (L1109)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1109) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`chestMenuProvider` (L1115)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1115) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getSlots` (L1130)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1130) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getStackInSlot` (L1131)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1131) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`insertItem` (L1135)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1135) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`extractItem` (L1139)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1139) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getSlotLimit` (L1143)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1143) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`isItemValid` (L1144)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1144) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`itemHandler` (L1158)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1158) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`conveyorSource` (L1178)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1178) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`fluidHandler` (L1234)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1234) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`pumpSource` (L1252)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1252) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`nativeEnergyHandler` (L1288)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1288) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setSolarStopped` (L1336)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1336) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`installCover` (L1344)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1344) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`removeCover` (L1352)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1352) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`invalidateSolarSkyCache` (L1357)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1357) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`toggleSolarStoppedByPlayer` (L1364)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1364) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`solarState` (L1370)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1370) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setVisualStateSource` (L1379)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1379) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`visualState` (L1384)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1384) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorFrontFacing` (L1424)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1424) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorInputFacing` (L1432)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1432) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setSensorFacings` (L1440)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1440) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorPanelVisual` (L1451)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1451) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorPanelChanged` (L1460)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1460) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorRedstoneOn` (L1476)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1476) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorMeasurementSupported` (L1487)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1487) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorReading` (L1496)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1496) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`sensorState` (L1501)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1501) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`cycleSensorModeByPlayer` (L1850)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1850) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`multiblockFormedState` (L1862)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1862) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`isMultiblockController` (L1867)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1867) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`invalidateMultiblockFormation` (L1967)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1967) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`multiblockPartRuntime` (L1974)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L1974) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setChanged` (L2018)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2018) | U — native N4/N5 verify dirty chunk and persisted transfer, not a default-source-set assertion. |
| [`onChunkUnloaded` (L2031)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2031) | U — N4/N5 prove physical unload; no specific default-source-set callback assertion established. |
| [`clearRemoved` (L2043)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2043) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`setRemoved` (L2049)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2049) | U — native N1/N2/N4/N5 observe removal/lifecycle; no default-source-set method mapping established. |
| [`serverTick` (L2066)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2066) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`facing` (L2405)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2405) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getUpdateTag` (L2551)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2551) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`handleUpdateTag` (L2578)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2578) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getModelData` (L2643)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2643) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`getUpdatePacket` (L2648)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2648) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`onDataPacket` (L2653)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L2653) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`onLoad` (L3115)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L3115) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |
| [`writeHopperSettingsToItem` (L3756)](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java#L3756) | U — retained existing API; specific test-method assertion not established in this bounded audit, no exemption claimed. |


BasicProcessingScreen (42 lines) has constructor and public `render`: S1/S2
cover construction; `render` has no identified unit behavior assertion, with
only the earlier single-canner graphical receipt as bounded observational
support. Protected `renderBg`/`renderLabels` share that limitation. ToolCraftingStateAdapter
(91 lines) has its two public methods mapped above. Gt6Menus (70 lines) has
static registration fields and a private constructor; S2 exercises the changed
field's registered behavior, so no fictional public method is listed.

### Pinned-source tests (semantic evidence, not runtime substitution)


- [B02TachometerSupplySourceParityTest.handheldDeclarationFlagsToolWearAndDownstreamIdentityMatchPinnedSource](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02TachometerSupplySourceParityTest.java#L17); [B02TachometerSupplySourceParityTest.itemRedstoneIncludesOnlyRepresentableSourceMembers](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02TachometerSupplySourceParityTest.java#L39).

- [B02MortarAcquisitionSourceParityTest.goldRodAndPinFollowLiteralMaterialsFlagsWearAndScraps](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02MortarAcquisitionSourceParityTest.java#L15); [B02MortarAcquisitionSourceParityTest.bowlReclaimFurnaceAndMortarPreserveExactRegisteredIdentities](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02MortarAcquisitionSourceParityTest.java#L29).

- [B02ThermometerAcquisitionSourceParityTest.literalThermometerPatternAndMercuryRegistrationsMatchPinnedSource](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02ThermometerAcquisitionSourceParityTest.java#L14); [B02ThermometerAcquisitionSourceParityTest.mercuryBottleIsQuicksilverAndReturnsVanillaBottleAtStack64](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02ThermometerAcquisitionSourceParityTest.java#L33).

- [B02ElectricalInstrumentAcquisitionSourceParityTest.distinctSourceShapesMetalsAndTinWireRemainLiteral](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02ElectricalInstrumentAcquisitionSourceParityTest.java#L14); [B02ElectricalInstrumentAcquisitionSourceParityTest.higherTierCircuitsRemainLegalWithoutInventingLowerTierManufacture](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02ElectricalInstrumentAcquisitionSourceParityTest.java#L26).

- [B02AdvancedCraftingTableAcquisitionSourceParityTest.leadIdentityRecipeAndRetainedStackCompatibilityAreExplicit](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02AdvancedCraftingTableAcquisitionSourceParityTest.java#L14); [B02AdvancedCraftingTableAcquisitionSourceParityTest.leadPartsUseExistingSourceProcessingAndToolCosts](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02AdvancedCraftingTableAcquisitionSourceParityTest.java#L26).

- [B02BasicProcessingMenuSourceParityTest.pinnedMachineOpensTheSharedServerAndClientContainers](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02BasicProcessingMenuSourceParityTest.java#L10); [B02BasicProcessingMenuSourceParityTest.sourceDeniesOutputInsertionRestrictsShiftClickAndDisplaysFluidsReadOnly](https://github.com/gt6-modern/gt6-modern/blob/7f648ddf239f446616f3e538d0f75f73ee3a8e5c/tools/migration/src/test/java/org/gt6modern/tools/migration/B02BasicProcessingMenuSourceParityTest.java#L16).


These tests read pinned source and generated JSON and assert contracts. Their
source-string checks do not independently prove world behavior. They require
legacy availability; the final reported suites have zero skips, but this report
has not rerun them or inferred execution solely from their names.

## Duplication and class-size ledger

The six PR changed-file lists contain two new non-GameTest production classes:
BasicProcessingMenu (115 lines) and BasicProcessingScreen (42 lines), both below
800. Existing modified classes: B02ToolManufacturingRecipeProvider406,
ToolCraftingStateAdapter91, Gt6Items932, Gt6Client354, StarterTranslations5158,
MachineBlock957, MachineBlockEntity3768 and Gt6Menus70. Sizes are inspected-main
line counts, not growth attributed entirely to these stages. Existing oversized
classes are not new violations; [§9.4](../../workflow/CONVENTIONS.md#94-类规模)
retains governance, including #393 for StarterTranslations and #394 for
MachineBlockEntity. This report does not claim those issues resolved.

- Recipes extend the existing B02 provider and shared tool-remainder adapter;
  no second runtime/payment/persistence implementation was added by those stages.
- BasicProcessingMenu references existing runtime inventory/fluid state; its
  temporary client view and read-only display stacks are native menu views, not
  another persistent machine store. Synchronization reuses vanilla slots/data.
- Compare the existing [UI audit](../../assets/UI_COMPONENT_AUDIT.md#b02-basic-processing-menu-review-2026-10-29):
  Crusher has a two-slot KU-specific textured layout; BasicProcessing presents
  24 item/15 display slots, catalog energy family and phase/selector telemetry.
  The inspected implementation and T113/D061 reconciliation support no new
  structural clone in this menu/screen stage, not a repository-wide clone audit.
- Small item/material/recipe helpers in test fixtures and provider JSON building
  remain mechanical duplication, recorded here without manufacturing a framework
  refactor. GameTest classes under `src/main` are test fixtures, not new gameplay
  implementations; their repeated setup does not establish a second product
  state machine. No duplication exception or new decision is invented here.

## Genuine gaps and disposition

1. **Deferred presentation:** #537 Lead name/tint/catalog work remains incomplete
   by Owner direction. Actual ten-ingot acquisition does not close presentation.
2. **Coverage accounting:** the explicit U entries and native-only/default-source
   distinctions above remain gaps in strengthened closure accounting. They do
   not establish a newly discovered gameplay defect. Earlier B02 stages outside
   this six-stage matrix still need their existing evidence carried into any
   eventual whole-package closure decision.
3. **Durable stage reports:** the inspected tracked `docs/reports` (no longer a directory) contains older
   B02 tool manufacturing, crafting result selection, hand forming, hand-tool
   supply, advanced manufacturing and redstone-crystal supply reports. The six
   recent stages do not each have a dedicated committed report. A CLAIMS scope
   listing or an archive path is not a committed report. This document consolidates
   their available receipts but does not recreate missing raw run artifacts.
4. **Evidence availability:** final #535 archive SHA256 is publicly recorded in
   the linked inline review reply; the raw archive/logs are not available in this
   executor and were not rehashed. Its pre-P1 graphical archive remains separately
   attributed, not assigned to the final fixed run.
   Physical reload proof is limited to two transfer fixtures; paid fluid-process
   recovery remains NBT reconstruction. No six-stage process-restart/MP01 claim.
5. **Unbound material members:** source parity explicitly limits representable
   redstone/mercury/iron-family alternatives. Supplied T6 and chemistry inputs
   are not lower-tier or complete chemical production evidence. Future package
   work must preserve these boundaries rather than expanding this report scope.
6. **Later bookkeeping:** PARITY_MATRIX and LEGACY_MAPPING acquisition summaries
   may still describe pre-#527/#529 dependencies for10000/10003/12141. They are
   not edited under this one-file scope; any reconciliation must preserve old
   timestamps and use final receipts. This is documentation follow-up, not a
   reason to stop independent B03/B04 implementation.

## Validation of this documentation change

Only this report is written. Source/test links are pinned and checked against
local paths/declarations; legacy pin and all six final head/merge identities are
verified. `git diff --check` and one-file scope checks apply to the report.
No Gradle, datagen, native, Actions or security run is performed, and no existing
waiver is broadened. Parent owns PR review and integration. Next action is review
of this evidence report; no product stage is implemented by this lane.


## Bounded evidence reconciliation — 2026-11-05

Scope [#588](https://github.com/gt6-modern/gt6-modern/pull/588) is merged and
synchronized at main `58d69e6640049c964ef83f22123d44ab757729d2`. This appendix reuses the
bounded source inspection at `e46513741c0c3d55f64a14234d775a585b4d2b75`;
only CLAIMS changed between those main snapshots. Links below pin the synchronized
main. No JVM, Gradle, datagen or native tests were run for this appendix.
**B02 remains ACTIVE; #537 remains DEFERRED / NOT COMPLETE; #519's remaining
72000-tick native gate remains WAIVED, not PASS and not rerun.**

### Confirmed method evidence and remaining boundaries

- Provider construction/`run` retain
  [B02ToolManufacturingRecipeProviderTest.generatesExactSourceBackedChainAndStableSecondRun](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L16).
  The same class's [handheldTachometerKeepsSourcePatternBrassAndAllNativeRedstoneMembers](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L169),
  [mortarChainKeepsGoldClayFurnaceFlagsAndIronFamily](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L199),
  [thermometerKeepsLiteralPatternAndExactAvailableIngredients](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L237),
  [electricalInstrumentsKeepDistinctWiresAlloysAndCircuitTier](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L258) and
  [leadTableChainKeepsExactIdentityPatternsAndMaterial](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java#L283)
  each actually join provider generation and assert the six stages' shapes,
  identities, material alternatives and paid-tool bindings. Later B03 provider
  additions do not turn the historical B02 output counts into current totals.
- [B02RollingPinCraftingTest.nativeRollingPinRetainsStateAndPaysFiftyWithoutMachineAction](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/machine/tool/B02RollingPinCraftingTest.java#L16)
  calls `matchesCraftingTool`/`prepareCraftingRemainder`, asserts exact50 wear and
  unchanged input; `twoUnitsBreakIntoExactSeededOneToNineGoldScraps` (L27) checks
  seeded scrap identity/count and `unusableElectricOrForgedModesDoNotMatch` (L37)
  rejects invalid tools. [Gt6ItemsTest.mercuryBottleReturnsOneGlassBottleAndKeepsSourceStackLimit](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java#L15)
  checks the actual32765 registration, stack64, one-bottle remainder and unchanged
  input. These cover the changed adapters/registration branch, not unrelated APIs.
- [BasicProcessingMenuTest.nativeMenuSynchronizerCarriesFluidComponentsAndUpdatesToClientView](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L75)
  installs a real menu synchronizer, broadcasts and asserts client fluid amount,
  components, selector9 and EU. The anonymous `ContainerData.getCount` participates
  indirectly through data-slot registration/synchronization; this is not a dedicated
  exact-count assertion. `everyCatalogRuntimeSharesItsOwnStorageAndRejectsOutputInsertion`
  (L20) also calls `setData(13,123)` and asserts the runtime selector stays0.
  [catalogMachineExposesItsExistingRuntimeThroughMenuProvider](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L12)
  invokes the provider; [menuTitleUsesExistingCatalogItemTranslation](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L98)
  checks247 actual provider titles and translation keys. These are concrete calls,
  not import/type-only matches.
- `quickMoveStack` has default-source ghost-rejection assertions in
  [BasicProcessingMenuTest.componentBearingFluidDisplayIsReadOnlyAndNeverPartOfPersistentInventory](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingMenuTest.java#L53);
  `stillValid` has the client-view assertion in the synchronizer test above.
  Real item transfers and server distance/spectator/removal rejection are native
  evidence in [B02BasicProcessingMenuGameTests.playerMenuPaysCannerRecipeAndConservesPartialAndFullTransfers](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L37)
  through `Job.transferChecks` (L171–188) and output extraction (L218–225).
  Its `Job.open` (L144–148) uses actual `gameMode.useItemOn` and asserts the opened
  menu, covering the changed `MachineBlock.useWithoutItem` B02 branch.
  Default-source behavioral assertions for those server/transfer branches were
  not established here; this does not mean the methods have no tests.
- The new item Slot `setChanged` path has native evidence in
  [B02BasicProcessingMenuGameTests.partialOutputTransferSurvivesPhysicalChunkReload](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingMenuGameTests.java#L49)
  and `existingInputMergeSurvivesPhysicalChunkReload` (L53): their shared
  `persistedTransfer` (L92–107) clears the saved chunk's dirty flag, performs the
  transfer, asserts dirty/count conservation, then verifies actual eviction and
  a different reloaded host's persisted counts. No default-source assertion for
  this path was identified. Native evidence stays separate; no process restart
  or new required test gate is inferred.
- [BasicProcessingScreenTest.genericScreenContainsEverySlotWithoutOverlappingStorageRoles](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/client/BasicProcessingScreenTest.java#L9)
  asserts constructed layout; `clientRegistrationCreatesTheGenericScreenForTheRegisteredMenu`
  (L25) invokes `Gt6Client.registerScreens`, the registered menu factory and
  checks the same menu instance. Render assertions remain unidentified; this
  42-line/two-public-method class does not trigger the strengthened threshold.
  The earlier single Chinese canner observation remains bounded to that scene.
  [GeneratedStarterResourcesTest.semanticNoDeepLayersReuseGranitePresentationKeys](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/test/java/org/gt6modern/neoforge/data/GeneratedStarterResourcesTest.java#L45)
  actually calls/asserts `StarterTranslations.catalog` in both locales, resolving
  that method's invocation uncertainty, but does not assert the eleven new menu
  labels individually. Their earlier generation/observation evidence is unchanged.

Uninspected methods remain U. The six stages did not change the other-package
transport/sensor/multiblock/lifecycle APIs listed in the shared-class ledger;
those U rows are not a new B02 implementation queue. Method reachability,
branch limitations and independently observed execution are distinct claims.

### Earlier delivered receipts to retain in package evidence

- [#511 final receipt](https://github.com/gt6-modern/gt6-modern/pull/511#issuecomment-6447213852)
  supersedes the advanced-manufacturing report's timestamped restart pending:
  head `2c5e36bd4e9836f6da1d229a47e4543d7b81a321`, CI40532539453,
  5153 tests with zero failures/errors/skips. Actual manufacturing, natural-bedrock
  and independent-restart assertions have attributed evidence; the raw verify
  observer remains **FAILED observation timeout**, with separately recovered
  saved-world proof, not an overwritten observer PASS.
- [#515 final receipt](https://github.com/gt6-modern/gt6-modern/pull/515#issuecomment-6449045507)
  supersedes the hand-tool report's pending status: head
  `d80011d51f84a061285e315440b92e457d0517d6`, CI40547916501,
  5161 tests with zero failures/errors/skips. Actual furnace/tool supply and
  distinct-JVM recovery are documented; the raw verify observer remains
  **INTERRUPTED**, separate from saved metadata/lime/checkpoint/output proof.

Both receipts were read directly. At the inspected main, #511's three native
manufacturing/drill/lifecycle fixture files and #515's ToolCraftingTransaction
plus two hand-tool supply/lifecycle fixtures match their respective final heads.
This is selected-file applicability evidence, not a new current-main full run.
Earlier tool/result-selection/hand-forming evidence remains in the existing
[tool](../../archive/reports/B02-TOOL-MANUFACTURING-2026-10-18.md),
[selection](../../archive/reports/B02-CRAFTING-RESULT-SELECTION-2026-10-18.md) and
[hand-forming](B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md) reports with their
original candidate attribution. No wider coverage census or package completion
is claimed; supplied B05/B07/B11 interfaces and independent MP01 remain bounded.

## B02 composition evidence update — 2026-12-16

**B02 remains ACTIVE.** This addendum separates observed game behavior, older
stage evidence, and open boundaries. It does not reopen unrelated work or mark
the package complete. Scope authority is [#759](https://github.com/gt6-modern/gt6-modern/pull/759)
at `c5bc4a74f0e94108c6803738da16e7b0d3eeac76`; that merge changed only
`docs/COORDINATION/CLAIMS.md`.

### Exact tested snapshots

- **Integrated snapshot `6711c185a6386588b7efcb1ee39638bf05a1a31b`.**
  Its complete tree `0f16e6895579acaa567a0de13271f8092ab802ef` matches the
  exact tested #758 head `00828f8898087ce1b7ac114ee045064f810c31f4`. Its
  [Gradle receipt](https://github.com/gt6-modern/gt6-modern/pull/758#issuecomment-7765406694)
  records 5,950 tests / 1,194 XML suites, zero failures, errors, or skips.
  The [casting](https://github.com/gt6-modern/gt6-modern/pull/758#issuecomment-7765117152),
  [wood/face/chunk](https://github.com/gt6-modern/gt6-modern/pull/758#issuecomment-7765492636),
  [ore to tools](https://github.com/gt6-modern/gt6-modern/pull/758#issuecomment-7765576132),
  and [paid canner restart](https://github.com/gt6-modern/gt6-modern/pull/758#issuecomment-7765696562)
  receipts describe native runs separately from JUnit.
- **Refreshed product snapshot `5c34a70e94971c67a3687d3d66960bdc471ba12e`.**
  Product tree `a9dc214136911536a961d206ee6b29382bfabec3`. After 62 changed
  files were synchronized and each blob checked, a new dedicated server verified
  `naturalMaterialsReachPaidIronWrenchCurvedPlateAndRing`,
  `copperAndTinProducePaidCastBronze` and
  `restoredAutomaticFaucetPullsActualAdjacentCrucibleWithoutAPlayerClick`.
  Independently named saved lime markers and driver/server exit 0/0 were
  observed. Java 21 / Gradle 9.2.1 `test build --continue` exited 0 in 9m43s:
  5,957 tests / 1,198 XML suites, zero failures/errors/skips, 4,855 PXL and
  9,601 packaged loot checks. See [refreshed receipt](https://github.com/gt6-modern/gt6-modern/pull/759#issuecomment-7766208639).
  The subsequent scope-only merge did not change these build or runtime inputs;
  no new run is inferred for unrelated later updates.

### DoD cross-check

| Boundary | Runtime evidence and limit |
| --- | --- |
| World-resource input to tools, forming and repair | The ore-to-tools native case harvests placed oak/stone/coal/iron ore/gravel and B01 surface-rock fixtures, then consumes actual furnace output and paid hand-forming tools for the wrench, curved plate and ring. No claim of new-world resource generation. #474 and the [#515 final receipt](https://github.com/gt6-modern/gt6-modern/pull/515#issuecomment-6449045507) retain wider historical paid-tool and independent-furnace evidence. The saw case charges the actual stored saw on recovered wood. Paid tool wear/remainder and breakage are not evidence of deliberate vanilla tool repair; legacy `MultiItem` uses zero vanilla max damage, `MultiItemTool` stores wear in GT NBT and rejects the material-repair hook. The exact supported repair scope still needs mapping, not a new assumed mechanic. |
| Alloy formation and casting | The real player supplied separate nine copper and three tin ingots; a cold attempt debited nothing, actual heat produced 12 U of bronze, the faucet moved 9 U with 3 U remaining, natural cooling preceded a single paid pickup. This is not the premixed Compounds or prefilled bronze fixture. Ingots, machines and heat are supplied interfaces. The first #758 run was red below the melt threshold, not a warm recipe failure; the revised fixture and exact passing run are documented in its receipts. |
| Assembly, early powered processing and electrical parts | See bounded stage receipts below. Full survival supply for every intermediate, every processing map, or all material variants was not demonstrated. |
| Own-family menus, side and saved state | The 6711c185 dedicated cases observed the partial paid output still present after physical chunk unload/reload and catalog energy faces tracking facing. The canner resumed the same paid state across two independent server processes: 16 units already paid, same saved world and run, distinct process IDs, exactly one output and no duplication. It did not exercise cutter restart, every machine family/face, or a multiplayer network session. |
| Explicit boundaries | #537 lead name/tint/catalog presentation remains deferred by Owner; existing paid table acquisition is separate. The #519 72,000-tick run remains waived, not PASS. B03 energy and B04 fluid transfer interfaces are not B02 features; B05/B07 supplied inputs, B11 new-world integration, and MP01 real multiplayer remain distinct. |

### Recent bounded stage receipts

| Stage and merge | Observed stage only |
| --- | --- |
| [#735](https://github.com/gt6-modern/gt6-modern/pull/735#issuecomment-7752249569) `83e2b6afb0` | Paid, source-shaped LV canner acquisition, placement and actual operation. |
| [#737](https://github.com/gt6-modern/gt6-modern/pull/737#issuecomment-7753894274) `997dc5886f`; [#739](https://github.com/gt6-modern/gt6-modern/pull/739#issuecomment-7755000004) `2e5143eea5` | Paid Bronze Wiremill/Press assembly and actual processing, with declared parts, input and energy. |
| [#741](https://github.com/gt6-modern/gt6-modern/pull/741#issuecomment-7756307508) `229b4db8d0`; [#743](https://github.com/gt6-modern/gt6-modern/pull/743#issuecomment-7757225995) `22058a2890` | Native basic circuit pressing/soldering and upstream copper wiring/part stages; neither asserts all raw supply. |
| [#745](https://github.com/gt6-modern/gt6-modern/pull/745#issuecomment-7758450768) `4bab7ee112`; [#747](https://github.com/gt6-modern/gt6-modern/pull/747#issuecomment-7759367147) `f8c03d06bb1` | Paid stainless Bath acquisition and actual melted tin feeding the Bath, with fixtures named in each receipt. |
| [#749](https://github.com/gt6-modern/gt6-modern/pull/749#issuecomment-7760477772) `c83b5c78f5` | Physical redstone-alloy plate cutting, paid water and output/residue, with the actual cut chip consumed in the Press. Not a dual-process test. |
| [#752](https://github.com/gt6-modern/gt6-modern/pull/752#issuecomment-7762189577) `37c4393026`; [#755](https://github.com/gt6-modern/gt6-modern/pull/755#issuecomment-7764502588) `9eef2f6db1` | Paid manual machine casing and separate small-casing routes; the dynamic small-casing workbench paid nine tiny stainless plates for two casings both at startup and after a real reload. The separate regression checks holder identity by publication generation. |

### Still open

The historical report, refreshed subset and stage receipts do not yet establish
coverage of all own-family menu/state/save/side and dedicated runtime gates
specified by B02. Keep source-only entries distinct from observed cases and
separate older trees wherever later shared changes are relevant. #731 is now
merged into the refreshed snapshot; it improved diagnostics in the native test
but is not evidence that the external #725 cutter fixture or the cutter's
separate-JVM recovery passed. Document any remaining in-scope native failures
or restrictions rather than adopting intervening third-party candidates or
counting their combined results as current main.


## B02 post-#725 native acceptance receipts — 2026-12-17

**B02 remains ACTIVE.** This addendum records observed runs. It does not upgrade historical runs to current-head results, extend any waiver, or claim a complete B02 package. Scope: [#764](https://github.com/gt6-modern/gt6-modern/pull/764).

| Snapshot | Observed acceptance | Limits |
| --- | --- | --- |
| `d64d31266f90acd5608c7dbcd5671dcb0d1bc2a9` | Dedicated server saved named PASS markers for the stored-file workbench case and the fresh-anvil recovery case (driver/server exit 0/0 for each). The enacted menu crafts consumed two ingots, produced two sticks, charged accumulated file wear 5,000 → 5,400 → 5,800, and did not consume or change the template. The native anvil case recovered the original anvil and both iron inputs, survived real player inventory serialization, rejected bottom-face and spectator operations without charging wear, then performed one paid operation. | Actual manufacture, wear and recovery, not deliberate vanilla durability repair. The pinned legacy GT tool material-repair hook returns false; the observed behavior is not evidence for a separate repair mechanic. |
| `7d346ce3fc203c3b7ba6d263ecc53df45b889353` (tree `6191755ec975251b4acbed294ab0ed8ce2c69328`) | Dedicated server A used the real crystallizer, paid 1,600 HU and saved at tick 100 of 72,000 after physical chunk eviction. Original B restored the checkpoint but was interrupted by loss of the cloud workspace. The recovered original saved world was reopened by a distinct process, which read the same run identity and payment. The native lifecycle completed crystallization and both cutter operations with 1,152,000 HU, 38,912 RU and 1,216 mB water. The saved chest actually held exactly 32 tiny crystal plates and four tiny dust; the case checked empty machine outputs and no repeat production. Both phases produced their named saved green markers and clean server exits; the successful B driver exited 0. | Supplied material and energy fixtures, not natural world supply. The successful continuation processed real server game ticks via vanilla tick sprint, not a continuous 20 TPS wall-clock soak or a third-process recovery from a partly advanced B. [#725](https://github.com/gt6-modern/gt6-modern/pull/725) repaired the test water fixture; its unit tests alone were not the lifecycle receipt. |
| Same `7d346ce` tree | Java 21 / Gradle 9.2.1 `test build --continue` exited 0 after 11m53s. XML: 5,991 tests in 1,205 suites, zero failures/errors/skips (core 2,776; NeoForge 2,783; migration 429; localization 3). Packaging verified 9,609 loot tables. | This is the exact earlier product snapshot, not a full native suite or a rerun on the newer documentation branch. |
| `1f4b407ff5001d437f9736a3d9ce4972beb08efb` (tree `a55dcdfa298dbf543e7a6fb2a7136144bea3271e`) | Dedicated `existingInputMergeSurvivesPhysicalChunkReload`: conserved input when merging into a resident stack, then reloaded the physical chunk and verified the remaining count. The live-watch driver timed out (9), but the server exited 0 and an independent region read after clean shutdown found the uniquely named saved PASS marker. Separate `menuPreservesNonconsumingLensAndPublishedSelector`: driver/server 0/0 and named saved PASS; real player menu consumed the intended input, retained the ruby lens, matched output, synchronized selector/progress/energy, denied invalid output insertion and replay, and invalidated the menu when the host was removed. | For the first case the evidence is the saved result, not a green watchdog. The selector was set on the machine runtime by the fixture; this does not prove player-driven selector changes, real client visuals, or every machine family. |

[#761](https://github.com/gt6-modern/gt6-modern/pull/761) lists the paid-canner continuation's missing checkpoint as an environmental known-red in the single-JVM lane. It does not invalidate the separate two-JVM canner receipt and is not a substitute for it.

### Remaining boundary

- The still-open cutter statement above refers to the historical snapshot. The specific two-process crystallizer/cutter path has now passed on the stated tree. This does not resolve unrelated native gates or widen the #519 waiver.
- Finish the package-level review of distinct owned behavior and menu, model/text, saved state, side and permission coverage. Shared implementation reachability alone is not a test result. The source check on vanilla GT tool repair is not permission to invent another repair feature or declare any otherwise-unspecified repair route verified.
- #537 remains deferred, the earlier #519 long run remains waived rather than passed, real multiplayer remains MP01, and complete new-world integration remains B11. B03 power, B04 transport and separately owned inputs remain interface boundaries.

The [linked run receipts for all rows above](https://github.com/gt6-modern/gt6-modern/pull/765#issuecomment-7780177460) record the actual execution evidence, including the saved-region read after the live watchdog exited 9. The commit hashes identify the source snapshots, not the runs.


## 2026-12-19 — Current-main audit after paid extruder acquisition

**Disposition: B02 remains ACTIVE.** This is a dated evidence update under #808, not a closure claim or change to the package checklist. Product snapshot: `45df527bada75d2071dbcc8b16e0111fe42fba11`, exact Git tree `ac5e8b337e50a0d6e6cac5b4cbb730065c2db75d`, identical to reviewed #807 head `39ca006c5a52c94fef6f14c543d24c0a050981d1`. The scope/report proposals add documentation only. That product tree's [full test/build evidence](https://github.com/gt6-modern/gt6-modern/pull/807#issuecomment-7848890509) is 6,002 tests in 1,207 XML reports, zero failures/errors/skips, and matching shipped pixel artifacts. [Hosted required L1](https://github.com/gt6-modern/gt6-modern/actions/runs/50352022642/job/155331501001) actually ran all 11 steps. Neither result is a run of all native cases.

### Fresh native reproduction for the original #769 objections

Each row dispatched only the named case in its own fresh dedicated world at default tick rate, on the same product tree above. The observer flushed to disk and read a named lime marker at `[111,-61,2]` (structure `[112,-60,3]`). Driver, launcher and server exited 0 for each. Region SHA-256 is from the successful save, before shutdown.

| Case | Observed scope | Stop (UTC, Dec 18) | Region SHA-256 |
| --- | --- | --- | --- |
| `physicalselectorninepaysrealweldertitaniumblock` | With an actual tag, the player selects 9 via the Welder menu, rejects the wrong tag and gets the paid titanium block. | 17:59:54 | `5ed570fb8cbf4e4a598a00bcc74000a771c6e7acdbca85ecf8b44e90d2707df7` |
| `physicalselectortenpaysrealwelderdensetitaniumwall` | With an actual tag, the player selects 10 via the menu and gets the paid dense titanium wall; the tag is not spent. | 18:02:07 | `d8250f919abfc506acf6657e18c511664e7c9e9f39268a26be10fabc1ff7e5ac` |
| `b02craftplaceandweldwithlvlaserwelder` | Real galvanizing and survival workbench acquisition, paid placement, and real output using 20331. | 18:04:07 | `092d55f4963c38d12e91b1d03a4d804234656df2a07dff5f96a657ea24f2260b` |
| `b02craftplaceandcutwithbronzebuzzsaw` | Survival pays for and places 20061; the cutter takes real input and gives the cut parts plus residue once. | 18:06:07 | `bc44343bd0f779ed7ddb9ebcf998b37d6291e5f8cdb142755df713773238c9e9` |

The prior combined run on `2b61bc8d8fe066c74f77b4c64ebaf60ff539af02` did record a first cut test's lime but the second structure started at Y −64 (marker would be Y −65, outside the world). Its observer timed out with exit 10, launcher/server exited 0. It is not a four-case PASS or a selector failure. The isolated runs above supersede that ambiguous observer result without erasing it.

These cases directly answer the two examples cited in [#769 selector objection](https://github.com/gt6-modern/gt6-modern/pull/769#discussion_r4952569474) and [machine-acquisition objection](https://github.com/gt6-modern/gt6-modern/pull/769#discussion_r4952569492). They do not make the old draft current or retroactively turn its advanced fixture's direct setter into player gameplay. That fixture remains a separate supplied-input combination, and the acquisition coverage question applies beyond those two machines.

### Other bounded evidence already on main

| Needed path | Evidence and boundary |
| --- | --- |
| Durability/repair and recipe choice | [#768](https://github.com/gt6-modern/gt6-modern/pull/768) prevents the ordinary repair path discarding GT state, while the vanilla control works; [#771](https://github.com/gt6-modern/gt6-modern/pull/771) added the physical selector path. Earlier paid menu/state/chunk and manual restart results remain in this report with their original trees. |
| Canner, press, bath and circuits | Earlier results above cover paid base machines, 30301 and actual molten tin. [#781](https://github.com/gt6-modern/gt6-modern/pull/781) adds 30302 from actually paid copper press and soldering operations; initial supplies are fixtures. [#777](https://github.com/gt6-modern/gt6-modern/pull/777) is the acquired 20111 rolling mill. |
| Engravers | [#779](https://github.com/gt6-modern/gt6-modern/pull/779) pays for and uses 20321; [#802](https://github.com/gt6-modern/gt6-modern/pull/802#issuecomment-7845561490) makes the actual aluminium casing, consumes it for 20322 and engraves with a retained lens. These are named tests, not complete aluminium or power sourcing. |
| Alloy, casting and stock | [#775](https://github.com/gt6-modern/gt6-modern/pull/775) obtains 1024; [#803](https://github.com/gt6-modern/gt6-modern/pull/803#issuecomment-7846678544) pays for and places 1074 and casts an ingot from real W+C. [#793](https://github.com/gt6-modern/gt6-modern/pull/793#issuecomment-7839235402) processes the exact carbide plates. [#795](https://github.com/gt6-modern/gt6-modern/pull/795), [#799](https://github.com/gt6-modern/gt6-modern/pull/799#issuecomment-7843761013) and [#801](https://github.com/gt6-modern/gt6-modern/pull/801#issuecomment-7845207105) cover Invar casing, initial big gear from raw charge, double plate and long rod as separate staged receipts, not one simultaneous supplied batch. |
| Extruder | [#805](https://github.com/gt6-modern/gt6-modern/pull/805#issuecomment-7847167065) spends the exact newly cut carbide blade in a paid 20202, then runs it. [#807](https://github.com/gt6-modern/gt6-modern/pull/807#issuecomment-7848699549) additionally pays for three physical die steps (10000 → 10004 → 10023) and uses that die in the same paid machine, while a separate 20201 safe-rate control does not run or debit the high-rate job. Low-tier machine, supplies, heat and some parts remain fixtures. |

### Remaining acceptance work

- A narrow scan of 2,652 tracked recipe JSONs in main/generated data found the relevant 20061, 20111, 20202, 20321, 20322, 20331, 1024, 1074 and die outputs above. It did **not** find a fixed output for 20201 or 1019. This scan cannot rule out a dynamic, non-workbench, or other legitimate acquisition route. Native-test the pinned 20201 workbench pattern (legacy Loader L1406) first: it currently figures as a preplaced negative control only. Then verify 1019 (L263 uses graphene plates, not carbon plates) and its domain ownership against actual player paths. A working 1024 does not itself prove 1019 acquisition. Register a narrow correction only when real behavior demonstrates a gap.
- Current-code inventory is 37 B02-named holder files with 73 annotated methods (65 default, eight manual-only). This is a count, not execution. The four current-tree cases above and the #807 chain do not replace the broader applicable menu, authority, reload, saved-state and assembly set. Reconcile applicable unchanged native cases and true process-restart receipts against the current tree; identify what must be rerun before proposing status closure.
- Keep #537 Owner's Lead presentation deferral and the specific #519 soak waiver as such, not PASS. MP01 actual multiplayer and B11 full-world integration stay separate; B03 energy, B04 fluid interfaces are declared boundary inputs, not evidence for missing B02-owned crafting or behavior. No B03/B04 status or work is claimed here.

## 2026-12-19 — current-main B02 evidence reconciliation

**Disposition: ACTIVE, not COMPLETE_ON_MAIN.** This dated addendum does not revive the stale #769 closure draft or alter any exemption. The inspected and newly re-run product base is `f90b628687dc20b78e9680c9e67bea00be8b75b4`, exact tree `8403c5ddeef1d2ce8e0d1a4d92fc7d2d5546c791`, identical to [#842’s reviewed and fully tested tree](https://github.com/gt6-modern/gt6-modern/pull/842#issuecomment-7865074094). Product files are unchanged by this addendum. Compare earlier cases using their own head receipts, not as if they all ran on this snapshot.

| PR | Exact receipt head/merge prefixes | What the player or test actually obtained | Evidence |
| --- | --- | --- | --- |
| [#824](https://github.com/gt6-modern/gt6-modern/pull/824) | `195591eebf` → `be1dc4fcc7` | A paid 20021 Crusher produced two crushed copper from one copper ore. | [native](https://github.com/gt6-modern/gt6-modern/pull/824#issuecomment-7862367644); [6,009 tests/build](https://github.com/gt6-modern/gt6-modern/pull/824#issuecomment-7862450703) |
| [#826](https://github.com/gt6-modern/gt6-modern/pull/826) | `a2ddf48082` → `5cdcdfecea` | Paid LV Oven 20001 smelted raw iron and copper; a separate check removed/restored the staged native iron recipe and saw only its projection change. | [native](https://github.com/gt6-modern/gt6-modern/pull/826#issuecomment-7862618707); [6,010 tests/build](https://github.com/gt6-modern/gt6-modern/pull/826#issuecomment-7862707954) |
| [#828](https://github.com/gt6-modern/gt6-modern/pull/828) | `03254be70f` → `88334b8dab` | Paid 20041 Lathe produced two oak stick parts; paid 20051 Sifter produced three copper dust from one copper pebble. Separate dedicated worlds. | [native](https://github.com/gt6-modern/gt6-modern/pull/828#issuecomment-7862897727); [6,011 tests/build](https://github.com/gt6-modern/gt6-modern/pull/828#issuecomment-7862978422) |
| [#832](https://github.com/gt6-modern/gt6-modern/pull/832) | `8a87dcb10a` → `4489542fbb` | Numeric drain had reproducibly returned 0 while losing 900 mB. Both focused cases red-before, all 14 focused cases green after snapshotting the selected fluid identity. Native proof on #830 composition. | [native](https://github.com/gt6-modern/gt6-modern/pull/832#issuecomment-7863658260); [6,013 tests/build](https://github.com/gt6-modern/gt6-modern/pull/832#issuecomment-7863627941) |
| [#830](https://github.com/gt6-modern/gt6-modern/pull/830) | `442bf3c069` → `a491a90b20` | Real paid Crusher → Sluice → Centrifuge in one world, actual intermediate items carried. One crushed copper retained; Sluice spent 900 mB of 901, output 900 mB exactly once; dedicated centrifuge paid nine tiny refined copper. | [native](https://github.com/gt6-modern/gt6-modern/pull/830#issuecomment-7863657302); [6,014 tests/build](https://github.com/gt6-modern/gt6-modern/pull/830#issuecomment-7863761600) |
| [#834](https://github.com/gt6-modern/gt6-modern/pull/834) | `5d161c2264` → `cbe3d48e05` | Paid 20011 processed one separately supplied matching tiny refined copper into one tiny dust plus three 1/72 dust. Not a continuous fourth machine from the #830 world. | [native](https://github.com/gt6-modern/gt6-modern/pull/834#issuecomment-7863907152); [6,015 tests/build](https://github.com/gt6-modern/gt6-modern/pull/834#issuecomment-7864002393) |
| [#836](https://github.com/gt6-modern/gt6-modern/pull/836) | `8360c78ed1` → `ec66aaccb9` | Paid 20101 accepted its left power and spent nine bronze plates to produce one dense plate. Quintuple plates were supplied in this isolated case. | [native](https://github.com/gt6-modern/gt6-modern/pull/836#issuecomment-7864137655); [6,016 tests/build](https://github.com/gt6-modern/gt6-modern/pull/836#issuecomment-7864226040) |
| [#840](https://github.com/gt6-modern/gt6-modern/pull/840) | `fb9240a01b` → `42e0fb2a15` | Two actual catalog aliases fixed. Red-before and green config/lookup tests cover 8 catalog identities, not 8 native gameplay runs. Native proof on #838 composition. | [native](https://github.com/gt6-modern/gt6-modern/pull/840#issuecomment-7864645332); [6,018 tests/build](https://github.com/gt6-modern/gt6-modern/pull/840#issuecomment-7864577764) |
| [#838](https://github.com/gt6-modern/gt6-modern/pull/838) | `3b69cbd825` → `e343996f97` | After #840, paid 20121 produced one curved bronze plate, 20131 four rail parts, 20141 four foils. Three fresh worlds, one supplied plate each, real rear power and no repeat take. | [native](https://github.com/gt6-modern/gt6-modern/pull/838#issuecomment-7864644862); [6,019 tests/build](https://github.com/gt6-modern/gt6-modern/pull/838#issuecomment-7864761546) |
| [#842](https://github.com/gt6-modern/gt6-modern/pull/842) | `215a159c4b` → `f90b628687` | No production change. Two dedicated lineage cases make real quintuple plates and quadruple casing from ordinary bronze stock, then pay those same items into and operate 20101 and 20141. | [native](https://github.com/gt6-modern/gt6-modern/pull/842#issuecomment-7864973701); [6,019 tests/build](https://github.com/gt6-modern/gt6-modern/pull/842#issuecomment-7865074094) |

The far-right totals are separate Java/Gradle suites, not native GameTest counts. Required hosted L1 actually ran as linked from the full receipts; an optional skipped full workflow was not a hosted pass. On this latest product tree there are 6,019 tested Java cases, zero failures/errors/skips; the two extra native lineage worlds are separate. Full packaging also checked 9,609 loot tables, 4,855 pixel-identical assets, three locale catalogs and the nine-screen audit; artifact validation is not observation of every client screen.

### Fresh current-main cases

| Case | Actual execution and outcome | Evidence boundaries |
| --- | --- | --- |
| Canner paid operation across real server restart | On earlier already-merged `e343996f97ff2ba91fb91426f35690fdf38fca55` (tree `72f082b4a1bb3497f3c123a10a0d87b3ad9558f0`), two distinct dedicated JVMs at default tick rate reused the same run and actual world. First saved one paid 16-unit tick of `b02/advanced/source_0401/helium_neon_laser`, then fully shut down. The second restored that exact paid checkpoint, paid the remainder, drained the output blockers, and made one output available once. Both server exits and driver zero, both named lime markers saved. Final region `a3ad7f02cf6ab29b0e782fdeb7af5ebf984eec0213066ed478d73a6f560bac6a`; prepare and restore console SHA-256 `33e1e47b64544ceb3ce8e115741c4716e9c11f786b3fb6409ffdcde02ba10a08` and `f4f6ef7f0f34fae4d56944a321c17102c19961eb68a7586d418280b542474320`. | Exact earlier product before the evidence-only #842; not a claim that this started on the later tree. This is not an NBT fixture or a single-process reconstruction. |
| Advanced manufacturing fixture | Fresh `f90b6286…` dedicated world. `suppliedinputsmanufacturealladvanceddependencies` advanced through stages 0–8 (game time 32,746 at stage 8), producing two ruby processors, two remaining 30306 circuits, one conveyor, nineteen drill tips and thirty-five welded walls. Observer/launcher/driver exits 0/0/0; unique lime saved, server shut down at 10:05:55 UTC. Region `9750a66d7d68a23fafa843dc62cbde65517489470b8d982969ce2960ec45bebc`; console `582b59648f689e368c05bf065c0616ba3bccd53f725219cfb4dd942bd5f46e3a`. | Vanilla `tick sprint 40000`, real ticks, not a 20 TPS wall-clock soak. This existing fixture supplies refined materials, places the machines, and uses the internal selector setter. Do not count it as proving the physical player selector or the entire upstream path. Separate real menu cases demonstrated tags 9/10 on `a491a90b…` and tags 4/5 paid the heavy inputs in [#842](https://github.com/gt6-modern/gt6-modern/pull/842#issuecomment-7864973701). |

| Broken stocked tool and supplier selection | Fresh same `f90b6286…` default-rate dedicated `brokenstoragefilecannotmasknextlegalsupplierorberesurrected`, a real tool-crafting transaction. Named lime saved at `[111,-35,2]` and the observer, launcher and driver all exited 0. Region SHA-256 `cef9c9ecea799498ad04c02f9587149e3546a13601294fc9b82d161d05aa6f5c`; console `2e6d3a61b87151fb521d279009ae34f85ca5af9f59a45447038b8da1e6416962`. | One retained authority/remainder case, not all workbench storage routes or an MP01 session. |
| Welder shutter and stored light | Fresh same `f90b6286…` dedicated case `welderenergyfacespreservecovergateandstoredlight`: cover blocks the valid light port without clearing stored energy, removal restores admission. Named lime saved, all exits 0; region `f50c1c8ef2595ed623946699d771b4dcfacb11b3132d9e1c2d954e3f858483ed`, console `51d554776509a085d37db3278e15f81c4d7ac5fa20b0b23838b3924d4b04cb9c`. | Existing B04 cover used as an interface, not B04 package certification. |

### What is not signed off

- The broad single-JVM native run discovered 1,711 repository-wide cases, was last observed waiting on an unrelated long filter batch, and the cloud workspace later rolled back. There is no complete native XML, terminal marker or exit receipt for that run. It is unverified, not a passing latest B02 regression and not proof of a B02 code failure. The manual restart cases are meaningful only with their actual process boundaries. Focused current runs retain each case's own SHA rather than rolling old and new saves into a fictitious full suite.
- On the inspected tree the source inventory has 50 B02-named holder files, 84 ordinary annotations and 8 manual-only. The scanned main/generated recipe files have 23 distinct fixed outputs among 247 basic-processing catalog IDs across 58 map IDs. These are inventory counts, not a completion ratio, precise ownership, or proof the remaining types lack dynamic/alternate acquisition. Verify owned, product-bearing gaps in actual player paths before opening new scope.
- Historical #769's example P1s (real recipe choice, paid cutter/welder acquisition) have targeted later witnesses; this does not resolve every owned machine acquisition or every menu/permission/state/locale obligation in the [formal package DoD](../../plans/PROJECT-DELIVERY-2026-10-03.md). The under-input, chunk-save and distinct-process cases are not a shared B02 end-to-end acceptance across all routes.
- Owner's #537 Lead name/tint deferral, #519 specific long-soak waiver, and existing scope boundaries remain unchanged; neither is converted to PASS. Supplied B03 energy, B04 loading/transport, B05 chemistry, B11 natural-world integration and MP01 independent real-multiplayer evidence are explicitly separate.

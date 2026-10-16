# B04 — Complete Compartment Drawer and Standard Mass Storage stage

## Task

B04 storage/transport/control, mapped T042, T090–T095/T127D and T127E/F/H. Scope is exactly 60 L140 Compartment Drawers plus 60 L141 Standard Mass Storage products. There are 118 new identities: published `4000185` and `6000186` remain. Target catalog: 1846 + 118 = 1964; STORAGE_ITEM 618; MIGRATED 1924; PHASE_13_COMPAT 40.

Implementation source started at `915b8d38`, then merged the committed reinforced wooden Chest parent `21c5ea15351ae31754e4264334742696bc775664` in `813b7bfa`. That parent contains the real 1846-row generated catalog. No in-progress predecessor working tree was used as the final baseline. The one merge conflict was the generator's old total guard; final source requires 1964. Source/test changes are in the dedicated `codex/b04-drawer-mass-storage-20261012` branch. No PR merge or external code publication has occurred.

## Changed

- Exact finite `MaterialDrawerMassVariant` identities, raw source material/H/R and old64/new16 stack limits. L140/L141 expansion consumes all 60 pinned metalset calls and keeps every other template unchanged.
- 120 source crafting recipes consume actual same-aID registered metal Chests, screw/casing forms and source tools. ANY.W component slots permit regular/sintered tungsten, independently; the Chest remains exact aID26.
- A narrow six-facing `CatalogDrawerBlock` reuses the 144-slot runtime and four 36-slot menus. UP/DOWN use exact source click coordinates and identity side rotations. World cover rules reject only the current front; wrench rotation returns an invalid paid new-front cover once. Old saved front covers remain recoverable.
- Drawer explosion applies one source RNG draw per each of 144 slots, including empty slots; nonzero deposits the whole stack into the existing world garbage pool and clears the slot. Normal removal scatters surviving slots once. The guard is transient and does not change inventory persistence.
- Standard remains horizontal and retains its existing million-capacity, filter, partial, sealed portable, overflow, world-DOWN scheduling, display synchronization and bounded removal algorithms. Only exact Standard identities receive source material-quality wrench harvest/payment/collection.
- Both families use existing colored/overlay resources, material tint0 and colored-only fullbright for source GLOWING materials. Drawer vertical front/back take precedence over world top/bottom. Standard's real renderer passes full catalog identity to display formatting rather than assuming the original representative's numeric tail.
- Full-family identity/source/recipe/physical/resource tests and 13 default native cases plus three opt-in restart phases are prepared. Existing Drawer tests remain registered; old all-Mass fixtures become 78 variants.

## Legacy references

Pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregtech/loaders/b/Loader_MultiTileEntities.java` L101–108, L140/L141, L186–245
- `gregtech/tileentity/inventories/MultiTileEntityDrawerQuad`: 144 default slots, SLOTS, click, monkeywrench, allowCovers, getTexture2
- `gregtech/tileentity/inventories/MultiTileEntityMassStorageStandard`: layers and six-character numeric display
- `gregapi/tileentity/inventories/MultiTileEntityMassStorage` L538–565 and L593–624: horizontal validity, source lanes, explosion, portable and partial behavior
- `gregapi/tileentity/base/TileEntityBase05Inventories`: inventory item NBT, explosion and removal; Base06 cover validity; Base07 fire/H/R; Base09 facing
- `gregapi/block/multitileentity/MultiTileEntityBlock`: separate loot and exploded callbacks, clamped harvest level
- `gregapi/data/CS.FACING_ROTATIONS`, `gregapi/util/UT.Code.getFacingCoordsClicked`, `gregapi/data/MT` material GLOWING declarations

## Behavior preserved

144 physical slots, slot limit min(64, item max), four isolated 36-slot menus, exact source sided ranges and six-facing click boundaries. Standard uses the existing two access-lane view, 1,000,000 capacity and overflow window 256. Existing full ItemStack components, precise machine envelope, material identity, modes, filters, partial remainder, sealed state, cover value and old64 player/EnderChest stacks remain covered.

An explosion destroys Standard world whole/filter/partial. An actual surviving sealed shell previewed by loot before destruction may retain whole; it never retains explosion partial. A refused loot roll or direct callback cannot synthesize a shell. No Mass storage state/removal/portable class is rewritten. Normal removal retains its 512-stack cap, one-time surplus pool handling and existing expressible/unexpressible partial preservation.

## Intentional differences

Existing modern stable IDs and versioned full-component persistence are retained; no 1.7.10 raw-save compatibility is claimed. Published Lead Drawer and Standard empty stacks remain 64, whereas new products use source 16. The published Lead Drawer retains its earlier direct fullness comparator; the new 59 Drawers do not add it. Existing modern partial-remainder conservation and established source-tool acceptance boundaries remain unchanged. Upstream B02 input manufacture is outside this stage.

## Validation

Current status: bounded candidate with two additional formal failures under review at `73f6c6952378b29041150b14b725f684afcfaa97` / tree `59bf88a7144e0677d92225876039a5265bf15f46`. Official generation, full Java tests/build,15 targeted native cases and three independent restart processes passed. The one formal full native run is COMPLETE with 1135 passed and 8 failed; exact inherited/new-case accounting is recorded below. This is not an all-green full-suite claim.

Completed static evidence:

- `git diff --check`: passed at implementation checkpoints.
- Every one of 60 material aID/material/H/R rows matches pinned metalset source.
- All 20 reused texture PNGs are byte-identical to pinned legacy; license is CC0 1.0.
- Complete lowercase effective GameTest-name scan: 1172 annotated methods (including fully qualified annotations), zero duplicates, zero unparsed declarations, zero generators. This is static source evidence, not runtime discovery.
- Independent source-parent oracle from committed `21c5ea15`: excluding only the two old Drawer/Standard representatives leaves 1844 rows, SHA-256 `2a74ae1b8591a920f2ba506a3b523340d1e1f54134ee7ca6a4d52e36e6344711`. Every earlier projection hash was first reproduced from this parent, then narrowed only by those same two rows. No expected digest was calculated from the new generator output.
- Independent production review found and fixed one lambda/local shadowing compile error. Independent production review completed with no remaining confirmed findings. A separate static test/driver review then closed three evidence/cleanup gaps: real output pipe, real six-material forms-through-pipe partial formation, and whole-process-group cleanup on restart failures. No unresolved static findings remain; none of this substitutes for compilation or execution.

Executed gate order, strictly serial:

1. Official machine catalog generation; verify 1964/618/1924 and exact 120 identities plus 1844 preserved parent rows.
2. First standalone `:neoforge:runData`, then a second standalone run and zero resource difference.
3. Official reviewed-content generation/verification, visual-family derivation/check and exact final locale/manifest counts.
4. Focused tests, separate full `test`, separate full `build`.
5. All 13 new native cases with actual declaring-class/method log plus official metadata and PASS marker; include existing affected Drawer/Mass cases.
6. Three distinct JVM processes A/B/C on the same physical world and player.dat; verify process chain, clean saves, old64 inventories, 12 material hosts, paid-cover recovery, partial/sealed state, actual removal/replacement and no replay.
7. One parent-approved formal full native run on the final frozen candidate, default 60-second watchdog and 1800-second capture, complete manifest/XML/COMPLETE and source-unchanged binding. Compare actual IDs to the prior Chest 1099 formal evidence. Do not rerun the full suite just to reproduce known environment prerequisites, and do not call targeted evidence a full-suite pass.

## Documentation updated

`LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md`, `topics/ASSET_PROVENANCE.md` and this report. Main CLAIMS registrations: `c9ffb472`, later necessary fixture additions `8def9a98`. Initial path extraction incorrectly omitted 49 uppercase Java/document paths; `096a02f8` corrected this with explicit disclosure. Current deduplicated scope is 669 paths including CLAIMS, after the item-state audit fixture, two official locale-derived outputs and three exact source-trash regression files were added (main CLAIMS423afcff, then the all-storage maxStack fixture at466749bd, full readback verified). Independent raw-bullet and actual-diff checks found zero missing or out-of-scope paths. Reinforced Chest's own count-fixture handoff was independently recorded in `2744ef57`; its unrelated work remains intact.

## Risks / TODO

Required stage generation, Java, targeted native and three-process gates passed. Formal native outcome and unchanged-source binding are recorded below. The final recovery bundle retains the complete predecessor chain and its terminal evidence. External code publication remains blocked by the parent's earlier explicit cancellation boundary until released. Actual-client visual observation was waived; automated assets/rendering consumers remain required. No independent TCP multiplayer result is claimed. B04 remains ACTIVE, not complete.

## Next task

Register and repair the one WeightSensor Drawer-facing fixture, run its affected native case and required Java/build gates, then update this same recovery artifact. B04 remains ACTIVE; no PR merge is authorized by this stage.

### Shared B10 presentation integration

The parent released the exact presentation window after independently checking B10 heads #383 `18502108`, #399 `796333d6` and #400 `5d4841d9`. Existing author coordination requires hunk-wise coexistence and B00/B04 priority with B10 rebasing: [hunk coordination](https://github.com/gt6-modern/gt6-modern/pull/378#discussion_r4235648593), [author acknowledgment](https://github.com/gt6-modern/gt6-modern/pull/378#discussion_r4235663087), [combined verification](https://github.com/gt6-modern/gt6-modern/pull/378#discussion_r4235897567).

The real #383 intersection is its generic s9 horizontal blockstate branch and removal of UP/DOWN from old4000185/6000186. This candidate has an earlier exact120-identity family dispatch: Drawer remains six-facing, Standard remains four-facing. Subsequent integration must retain both that precise branch and #383's other generic horizontal behavior; never revert an entire shared provider. The unrelated #399 laser S4 and #400 multiblock S9 mappings and their independent provenance appendices remain separate. This stage does not modify those author branches or merge their PRs.

This fixed candidate does not include the unmerged B10 #383/#399/#400 changes, and does not claim tests on their future combined tree. Its exact-family dispatch is prepared for hunk-wise coexistence.

### Corrected source-trash contract and final parent

The final reinforced parent46f977ec (treeb22e2ac7) was merged as96bb7321; it differs from its tested21c5ea15 only in five terminal documents. The report preserves its historical bounded PASS and newly disclosed garbage-pool gap. The current candidate’s earlier source-only Library v0 likewise predates this correction and is not final evidence.

A later independent source trace found the original “destroy selected slots” interpretation wrong: Base05:147–150 calls CS.GarbageGT.trash:1374–1404, copying valid full-component stacks into the global pool before clearing. This candidate routes Drawer and the already-shared exact metal Chest, reinforced wooden Chest and ordinary Locker callbacks to the existing overworld-backed EnderGarbageItemPool. Full override-chain review excludes MassStorage slotKill(1) and Safe. Pool blacklist, INT_MAX saturation and component identity are reused unchanged; rejected deposits still clear selected slots as source requires. A transient guard prevents duplicate RNG, pool credit or surviving loose drops. Existing method IDs are preserved even where their historical names say “Destroys”.

Corrected-source validation must include the two affected predecessor explosion cases, actual32710 Dump capability recovery and real A/B/C save-process recovery, in addition to the13 new native cases. Independent production re-review found no confirmed defect; corrected-source targeted native and actual Dump/restart execution now passed as recorded below. Prior PASS records are not rewritten as though they covered this correction.

### Official generated candidate

Source e599cd82 produced1964 machine rows with120 exact family products and118 new IDs; all1844 other parent rows remained byte-identical to the independently fixed parent oracle. Two separate official runData invocations succeeded:50,456 resource files, second run written0, independent per-file SHA manifests identical (cache metadata excluded). Official en_us and zh_cn each contain15,838 keys; these are observed outputs, not hand-adjusted expectations. Reviewed-content generation, reviewed/machine verification and visual-family derivation/check passed.

The original1171 static-ID count omitted one existing fully qualified @net.minecraft.gametest.framework.GameTest annotation. The checker now includes it:1172 declarations, no duplicate lowercase effective IDs, no unparsed annotation or generator. This is a corrected audit count, not an added test. Runtime manifest remains authoritative.

### Execution findings retained before the final candidate

- Focused r1: core21 and migration23 passed, but a new renderer unit fixture used the wrong packet-factory callback API.768e6139 changed that unhosted fixture to the real packet STREAM_CODEC, retaining actual onDataPacket consumption. Focused r2 passed207 (163 fresh NeoForge;44 unchanged prior passes).
- Full test r1:4522 cases with one failure, an existing all-storage maxStack expectation missing the exact new family. Main CLAIMS466749bd approved CatalogChestWorldHostTest as the669th path. d5e2b920 added only MaterialDrawerMassVariant.maxItemStack to the intact all-storage expectation chain. Full test r2 passed4522, then a separate full build passed all catalog/recipe/semantic/localization/UI gates. These results precede the following production correction.
- Native r1 on d5e2b920 is INVALID, not PASS:9 cases passed,2 paid-cover cases failed because Drawer lacked typed crowbar routing, and the next Standard partial fixture crashed the server by constructing unsupported generated gold/nugget. The actual item is minecraft:gold_nugget. Crash/log and all per-case outcomes are retained; the Gradle process exiting0 is not interpreted as test success. Four targets remained uncompleted.
- Base06Covers:140–162 handles typed crowbar before cover-specific behavior and returns10000 work only on removal. The existing shared modern typed route covered Locker alone. CatalogDrawerBlock now locally performs that route, permits removal of historical front covers without permitting new front installation, preserves component-rich returnedCover, and drops a full-inventory remainder beside the clicked face. The native case now covers the last1 durability action, exact payment, one returned cover, and rejection after tool exhaustion. No shared attachment behavior or inventory algorithm changes.
- The gold fixture uses the actual vanilla provider. An independent static scan found all308 remaining material/form fixture pairs supported. All16 native method IDs remain unchanged. At that checkpoint, corrected-source focused/native/restart/full gates remained pending; the later results below do not silently rebind earlier PASS evidence to the new production source.

### Current corrected-source evidence (2026-10-13)

- Native r2 on7bfd1a3a completed14 PASS/1 FAIL. The remaining failure was a test fixture: after installing an UP shutter, it called the invalidated old raw handler and actually removed one nugget. A later sequence assertion masked that initial failure as a DOWN problem.544d43ab/73f6c695 retain the inventory expectations, check each tool step and actual shutter policy, and use a real BlockCapabilityCache invalidation callback plus fresh native lookup. Mass production was not changed. Independent re-review found no confirmed issue. All prior failure logs and receipts remain.
- Native r3 on73f6c695 passed all15 exact actual-method cases:13 new family cases plus the two affected Chest/Locker and reinforced-wood explosion regressions. Official metadata/lime markers, actual class/method logs, normal stop0 and unchanged source bind the result. Paid crowbar last-use/exhaustion, actual pool/Dump recovery, real pipe consumers, all120 acquisition/physical products, six-facing Drawer and all60 Standard display consumers passed. This targeted development result does not substitute for the formal suite.
- A/B/C used three distinct JVM processes (PID198/492/784 with distinct process UUIDs), one persisted world and real player.dat. All three passed and exited0 after save-all flush/normal stop. The actual world explosion deposited37 component-rich amethyst items; B recovered them through the real32710 Dump capability into a separate chest, and C verified pool empty/exact37/no replay. Old64 player inventory/EnderChest,12 material hosts, covers, sealed/partial state and post-consumption persistence were also checked. Final saved-world manifest contains38 files excluding transient session.lock.
- Final root test on73f6c695 passed4522 tests with zero failures/errors/skips:2110 NeoForge fresh;2064 core and345 migration FROM-CACHE;3 localization UP-TO-DATE. A separate full build passed all catalog/recipe/semantic/localization/UI gates, reusing those4522 tests. Focused r3 on the production-identical7bfd1a3a passed207, including163 NeoForge fresh. No cache reuse is described as fresh execution.
- Final50,456 generated resource hashes exactly match both official runData manifests; SHA-25610d290836806de57670eced0a6e53598686e99fd14c7973b538cc52b2c42ee71. All1844 non-family parent catalog rows remain unchanged. Actual scoped diff is663 paths within669 claimed paths, zero unclaimed changes; six claimed paths had no final byte change.

Formal source: `73f6c6952378b29041150b14b725f684afcfaa97`, tree `59bf88a7144e0677d92225876039a5265bf15f46`. Official native gate used default60-second watchdog and1800-second capture, with restart opt-ins false and no source changes. COMPLETE: 1143 tests, 1135 passed, 8 failed. The official Chest1099 comparison is retained under validation/formal-native-r1/; no historical failures were removed from the manifest.

Failed actual IDs: `actualgt6drawerusessidedcapability`, `lusensorsaveandcompactroundtrip`, `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`, `naturalnetherdepositlifecycle`, `naturaloverworlddepositlifecycle`, `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `verifytreeproductsafteractualserverrestart`.

OPEN fixture defect: existing B04WeightSensorGameTests.actualGt6DrawerUsesSidedCapability still sets the old horizontal FACING property on the new six-facing Drawer. It fails before the sided/weight assertions. The exact one-line fixture correction is approved in principle but awaits main CLAIMS registration; it has not been applied or validated. This is an introduced failed test, not one of the six environment prerequisites. This archive is an interim complete candidate backup, not a completed stage gate. The sole JVM lane can be handed off after this terminal run; the same worker will repair/revalidate this case when its write window opens.

Official comparison to Chest1099 retains all1099 baseline IDs and has44 added passing cases (NativeWood19, reinforced wood12, Drawer/Standard13), zero missing or changed-required IDs. Six baseline environment failures remain identical. Two additional failures are WeightSensor and lusensorsaveandcompactroundtrip. The latter was independently rerun once on the unchanged73f6c695 source with the default60-second watchdog: PASS via exact single official command, structure metadata and lime marker, normal stop0/source unchanged. That historical case has no custom invocation marker; its class/method identity was statically checked. This does not erase the formal failure, prove its cause, or establish full-suite parity. Its test, CatalogTransportBlockEntity and PassiveBatteryBlockEntity are byte-identical to46f977ec; no LU production changes or test relaxation were made.

Recovery requires the final reinforced parent46f977ec and its Library v2 (libfile_1f6b8ab8834c8191a6948d9b8093aafa; SHA-25625dc8b847bbb0f0fb18fb06ffb847530188563508caea1611496e265bacae33c), which requires the GT current v3 chain. The complete current overlay and bounded bundle replace this stage’s known-incomplete source-only Library v0 in the same Library identity. Final documentation commits change only the five listed stage documents after the tested source. Public upload/PR publication remains blocked pending the parent’s release; no merge, real-client rendering capture or independent TCP multiplayer success is claimed.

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

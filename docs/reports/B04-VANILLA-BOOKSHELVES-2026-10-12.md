# B04 — Six vanilla wood bookshelves

## Task
Complete the playable Oak/Spruce/Birch/Jungle/Acacia/DarkOak source7000–7005 family, including acquisition,28slot gameplay, source consumers, assets and lifecycle. Candidate based on main5e2f2541b863671f9b78e89377558fc287f565e3, whose code baseline is24d7f0aa0492564df32eb11ab60c79bbd010fc7c; intervening commits only coordinate CLAIMS. No unmerged signals/filter code is imported.

## Changed
Core source identities, hit-layout/timer/latch model; narrowly pinned machine-catalog expansion; platform stack/classification/use/capability/save hooks; six native source recipes; six wood models, dynamic two-face content rendering,40 source CC0 textures and bilingual names/tooltips. Exact source mapping and intentional differences are in LEGACY_MAPPING/DECISIONS/ASSET_PROVENANCE.

## Legacy references
Pinned3703e40308c8c030763fd6297dea8b210d2a77b1: Loader_MultiTileEntities L181; LoaderWoodDictionary L51–56; MultiTileEntityBookShelf; inherited covers/paintable and UT facing-coordinate rules; CR tool markers and MultiTileEntityRegistry recipe registration; LoaderBookList, MultiItemBooks/RandomTools/Technological direct book registries; Loader_Others display textures.

## Behavior preserved
28×1 slots; front/back2×7 source point selection and rim semantics; server-authoritative insertion/retrieval; stored special items admitted but not automatically extracted;120tick button and lever/torch latch; six-face weak power; normal1/enchanted2 book points divided12; source cover surface restrictions and geometric frame/content bounds.

## Intentional differences
Published modern Oak stack64 remains to protect existing inventories; five new variants16. Tier12 uses source CC0 colored-book pixels tinted blue instead of uncertain-logo BOOK_GT textures. No1.7 raw-NBT migration or unrelated templates/dungeon integration.

## Validation
- Re-read exact pinned source and active repository instructions.
- Python static core click-layout:336 assertions passed (not Java execution).
- Forty imported textures match recorded pinned source SHA-256 exactly; actual images inspected; two logo-risk files excluded.
- Unchanged24d7 affected baseline:48 JUnit cases PASS.
- Official machine-catalog generation and complete main/test compilation PASS;1395 identities. Official runData twice produced47,536 byte-identical payloads, second run written0. Official reviewed-content accounting regenerated.
- Focused84 JUnit PASS:core18, migration8, NeoForge58; includes real renderer vertex-buffer/dispatcher assertions and restart helper default-exclusion.
- Native14/14 targeted cases PASS with exact metadata/official lime-marker binding and clean server exit0. Covers actual survival crafting/placement, all slots/facings, automation, enchantment table, redstone lamps, covers/tools, authoritative snapshots, Oak64, teardown, real chunk unload/reload and stale capabilities.
- Three distinct server processes PASS with the same persisted run/process chain and each exit0: six shelves/eighteen complete-component items; countdown107/latches; eighteen content/six shelf drops; a second restart proves no duplicate drops.
- First unfiltered test/build exited1 after10m28s:4366 tests (core2038, localization3, migration330, NeoForge1995), six failures only. Three variant-count locks expected1365 rather than1370; one stateless-machine lock1399 rather than1404; visual-family manifest stale; redundant identical `%s` magnifier translation violated the unchanged language whitelist. All six were corrected and the affected37 JUnit cases passed. Official generation and testing used separate invocations so processResources copied the newly generated language payloads. The official node manifest now derives9181 blocks/10 families/zero skipped, with --check PASS.
- Final unfiltered `test build` exited0 in7m21s with4366 effective tests/zero failures/errors/skips. NeoForge1995 executed fresh in this final invocation; core2038 and migration330 were UP-TO-DATE after fresh successful r1 execution, and localization3 was UP-TO-DATE after r1 FROM-CACHE. No claim that all4366 reran fresh. All official migration/content, locale and machine-UI gates passed.
- The changed magnifier/covers/tools native case was re-executed against the final production tree and passed with exact metadata/lime binding and clean exit0; written/enchanted SHOW_ITEM assertions were preserved.
- Independent static review completed; all definite findings fixed before initial compilation. No native gameplay implementation failed the14-case/three-process runs.
- Initial native driver attempt executed0 cases due to a mistaken class prefix, then exited0: explicitly INVALID, excluded from the14-pass result. Correct driver names match NeoForge21.1.230 GameTestRegistry effective source discovery (@PrefixGameTestTemplate(false) also removes the test-name prefix).
- Targeted/restart runs used diagnostic startup watchdogs; neither is a default formal full GameTest gate.

## Documentation updated
LEGACY_MAPPING.md, DECISIONS.md, PARITY_MATRIX.md, topics/ASSET_PROVENANCE.md and this report.

## Risks / TODO
Publish this validated functional stage as a draft and request independent review. The default full GameTest gate is scheduled for the exact bookshelf/BottleCrate integration tree, retaining comparison with the existing eight-failure baseline; it has not run for this isolated candidate. True two-client TCP evidence must not be replaced by two in-process players or asserted from test source alone.

## Next task
Continue acceptance of this same six-wood B04 stage. B04 remains open.

## Main integration and late-review repair (2026-10-13)

### Task
B04 — integrate the merged Filter follow-up into PR406 and close the two late Codex findings. The earlier sections retain the original `10ad860f` acceptance record; their counts and native/restart results are historical, not execution on this integrated repair.

### Changed
A normal local two-parent merge `40f12a4a2fd01678c20186ff9f1ae51d22910e79` combines Bookshelf `10ad860f17fbe011df0d1bfa03199a4bb169a202` and main `f7f1433e8ed5b30a4947ef215bd086649619eecf` (the Filter product merge is `3563ee61`). The merge base is `5e2f2541`; main AGENTS/CLAIMS and all Filter changes were preserved. The only textual conflict appended both complete PARITY stages; four generated accounting conflicts were resolved by official generation. Both locale catalogs now contain15,254 keys, including all seven Bookshelf additions and Filter's `any_material` key.

Late review [wrench priority](https://github.com/gt6-modern/gt6-modern/pull/406#discussion_r4261966984) is fixed by handling inherited horizontal wrench facing before front/back slot activation. The action pays10,000 source work, converted by the existing wrench ratio to100 durability damage; an occupied slot is not extracted. No unmerged Conveyor/Pump/RobotArm handling was imported.

Late review [client packet size](https://github.com/gt6-modern/gt6-modern/pull/406#discussion_r4261966999) is fixed by a compact visual tag containing schema, slot count and exactly28 display tiers. Visual decoding validates the complete projection before replacing it and never loads inventory or redstone state. Persistent saves still carry all original ItemStack components. Existing lifecycle and record-registry tests now explicitly distinguish persistent state from the client display projection.

The final validated local code head is `5eaded55630ad4946b918d5959e0d1e279c06b6c`, tree `faf2c34b8ffdd827ad323f98a5df890bf4cadda9`. Only this report and PARITY are appended after validation; publication may assign different commit IDs while preserving the exact tree and parent relationships.

### Legacy references
Pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`: `gregapi/tileentity/inventories/MultiTileEntityBookShelf.java:onToolClick2` delegates to its superclass before book-slot tools; `gregapi/tileentity/base/TileEntityBase09FacingSingle.java:onToolClick2` returns10,000 facing work; `gregtech/items/tools/machine/GT_Tool_Wrench.java:onStatsAddedToTool` installs the100-damage-per10,000-work behavior. Rendering consumes the bounded server-authoritative display-tier projection.

### Behavior preserved
Complete persistent written/enchanted-book components, real inventory ownership and retrieval, source redstone countdown/latch, all source slot/facing behavior, renderer tiers including reload-owned records, and installed world-side covers. Visual updates cannot overwrite an already restored inventory or107-tick countdown; independent full save/load still restores the server's-1 latch and lever.

### Intentional differences
None introduced beyond the previously documented Oak stack and logo-free texture choices. Compact display synchronization removes unnecessary client copies of authoritative inventory.

### Validation
- Before the late review repair, the normal merged tree `f6e3f806b02079a0553bfa8ee1dd450e0bdee77b` passed two independent official `:neoforge:runData` and `:migration-tools:generateReviewedContent` invocations. The second runData wrote0/removed0. All47,616 files under generated resources and migration reports, including HashCache records, were byte-identical; the payload count was47,536. The official reviewed digest is `1c9784ff3d6e4c47c2b399a8f92591f7787801e93906379bc4c6744c76a6ce18`. These same generated files were hash-checked unchanged after the final repair; they are not claimed to have been regenerated again after the source-only tool/packet changes.
- That pre-review-fix merge passed144 fresh focused tests and a separate unfiltered test/build with4,371 fresh tests. These are baseline evidence, not substitutes for repair validation.
- Repair focused r1 and r2 stopped at compilation with0 fresh tests: the large-book test needed an explicit `Filterable<Component>` type and the record test needed its `assertFalse` import. Both logs are retained. Corrected focused r3 passed120 fresh NeoForge tests in26 XML, zero failures/errors/skips, with build-cache disabled. It includes renderer/record behavior and a valid28-large-written-book fixture whose persistent NBT exceeds1 MB while the shelf visual tag stays below256 bytes.
- The first integrated targeted native process on `e0ae60676d1638346476576d2b9b69def20b0e3c` ran all43 selected Bookshelf/Filter cases:42 passed and the new wrench case failed only at the test's mistaken10,000-damage expectation. Facing had already succeeded. Pinned source and `ToolWork` show the correct conversion is100 damage. The fixture alone was corrected; production code was unchanged.
- On final code head `5eaded55`, the failed wrench case passed in its own process, then all11 cases in `B04BookshelfGameTests` passed in another process. This covers all six variants' occupied front/back wrench clicks and wear, rejected vertical targets, compact actual BE tracking updates below1 KB, preserved server components, rendering, redstone and real item consumers. Each pass has exact test metadata and official lime-marker binding. All three native processes removed their forceloads and stopped normally with exit0; tracked source stayed unchanged in each process. Failed-run logs and worlds are retained.
- The other32 unchanged native cases (Filter27 plus Bookshelf acquisition/lifecycle5) retain their passing evidence from `e0ae6067`. A tracked-blob comparison verifies that every production input and these test classes are byte-identical to `5eaded55`; only the wrench expectation/comment in the rerun11-case class changed. This is11 final-head passes plus32 valid unchanged-input passes, not43 fresh final-head executions.
- Final incremental `test build` on `5eaded55` exited0 in6m53s:4,373 effective tests,2,002 fresh NeoForge tests and2,371 UP-TO-DATE results (core2,038, migration330, localization3) from the earlier successful fresh full run. There were0 failures/errors/skips across910 XML. Gradle reported7 executed and49 up-to-date tasks; locale, migration/content and six-screen UI gates passed. It is not an all-fresh4,373-test run.
- Independent static review cleared the production fix and subsequent test-only corrections. Fresh Codex review is required on the published updated head before merge.

### Documentation updated
This report and `PARITY_MATRIX.md` append integration and late-review evidence. Original stage records and Filter evidence remain intact.

### Risks / TODO
The targeted native runs use the existing180-second diagnostic startup watchdog and unchanged per-case tests/limits; they are not the default formal full GameTest gate or two independent TCP clients. Original three-process ABC restart evidence remains historical and was not rerun: persistent format/load/drop code did not change, and the fresh native lifecycle plus full-component unit/native checks cover the affected visual boundary. B04 remains open. Merge requires the latest Codex review, resolved review findings and repository requirements.

### Next task
Finish independent review of this same PR406 repair; do not claim whole-B04 completion.

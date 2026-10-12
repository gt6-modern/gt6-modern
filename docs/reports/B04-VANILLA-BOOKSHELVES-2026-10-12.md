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

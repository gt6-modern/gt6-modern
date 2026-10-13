# B04 Key Locked Safe family candidate — 2026-10-12

## Task

B04 storage and automation: complete the 60 source Key Locked Safe material registrations. This is a functional product within the existing B04 ACTIVE package, not another package claim. B01 remains PARTIAL and its released capacity is not reclaimed.

Base: verified Mechanical/Bookshelf/Bottle Crate candidate `121f923bac914f7cc89e645a4eba23a6bfbb03f6`, tree `e4502d6a303c310e85291aeecdfd7a7f72ee89af`. Initial implementation was prepared on `9ebc5ec97f94badcb67b325272fc7e9d14b4f9d1` and then integrated onto that verified successor. Main CLAIMS exact-path reservation: `f4f354e53fcda2b0795ad1b3140b9bdf97558845`. Source remains pinned GT6 `3703e40308c8c030763fd6297dea8b210d2a77b1`.

## Changed

- Core `KeyLockedSafeState`: key ID, opened state, first binding, matched-key toggling and clone eligibility. There is no player owner.
- NeoForge `CatalogKeyLockedSafeRuntime`: 15 ordinary menu-only slots, validated current server host/player access, version-1 world persistence for lock and component-rich inventory, once-only loose inventory removal. No automation handler or Container on the host.
- `KeyLockedSafeBlock` and its narrow sneak-key routing: any-face key processing occurs before the opened gate; wrong keys leave the lock unchanged and may fall through to an already-open front menu; ordinary GUI/cover/wrench/mining is gated by opened. Existing MechanicalSafeMenu/Screen/Harvest are reused without changing Mechanical ownership.
- Expand exactly Loader L135 through all 60 source material calls. Old representative `gt6modern:machine/storage_item/3000180` is Lead; 59 new identities are 3001–3059. The direct recipe provider generates PGP/OGS/PGP, nonmirrored, one safe, 4 quintuple plates + 3 small gears + 1 gear + 1 stick. Every ANY.W ingredient independently accepts ordinary or sintered tungsten.
- Six directions × closed/open blockstates consume the existing 12 pinned CC0 textures and material tint, using idle/active as the existing display channel; the open model uses colored_open/overlay_open. Actual runtime key IDs/inventory are not exposed in global block sync.
- Source names and key-controlled tooltip are generated for en_us and zh_cn. The existing 15-slot GUI and registered menu type are shared; no new GUI framework or key item is introduced.

## Legacy references

- `gregtech/loaders/b/Loader_MultiTileEntities.java:135,186–245`: exact material calls, 15 slots, hardness/resistance ×2, source item max16, aMachine/wrench/tool quality, PGP/OGS/PGP.
- `gregtech/tileentity/inventories/MultiTileEntitySafeKeyLocked.java:49–123`: no owner, key/open persistence, first binding, matching toggle, open-only cloning, open/closed texture layers.
- `gregtech/items/behaviors/Behavior_Key.java:44–63`: first-use key routing, blank mint, clone without toggle, nonzero keys use the lock directly.
- `gregapi/tileentity/inventories/MultiTileEntitySafe.java:75–118`: front-only 15-slot GUI, nonfront covers, no side insert/extract, explosion removal scatters inventory.
- `gregapi/tileentity/base/TileEntityBase01Root.java:941–943`, `TileEntityBase06Covers.java:107,140–162`, `TileEntityBase05Inventories.java:104,140,153–170`: ordinary interaction/mining gates, menu revalidation and once-only inventory scattering.
- `gregtech/items/MultiItemRandomTools.java:589–598`, `gregapi/data/IL.java:516–518`: the ten source keys and deferred blank-key manufacturing interface. B04 does not remap these placeholders or alter B09 production.

## Behavior preserved

Key-controlled, not owner-controlled. First nonzero key binds a fresh safe and opens it; matching key toggles; wrong key changes neither field. A blank key clones only an opened bound safe and does not toggle it. A blank key can mint a nonzero ID into an unbound safe. Any supported key material works with every safe material, one key can control multiple safes, and any player can access an open safe. Relocking makes both players' existing menus invalid immediately, including pickup, shift-click and interrupted drag paths. The shared menu's forged-viewer and host/distance checks remain intact.

Lock/inventory belong to world state. Ordinary harvest and explosion removal scatter every stack exactly once; dropped empty shells have neither lock nor inventory and re-placement starts unbound/closed. All six sided and unsided item/fluid capability probes are null.

## Intentional differences and explicit boundaries

- Preserve the published Lead representative's max64 to prevent old stack truncation. The 59 new identities use the source max16. This is the same narrow existing identity-compatibility policy as Mechanical Safe.
- Blank mint uses a server-generated nonzero long with 0 reserved, replacing the source's clock/RNG implementation while retaining the equality-based key contract.
- Existing B09 production supplies four nonzero key materials (brass, bronze, lead, tin). Its production barracks branch stocks real chest slots. The B04 consumer test removes those keys through ChestMenu, crafts/places a new safe through normal menus, and reuses each acquired key across players and materials. This is a production-placement consumer fixture, not proof of a complete natural-world expedition or TCP multiplayer.
- Natural blank-key acquisition remains DEFERRED. Zero-ID cloning tests explicitly use blank fixtures. Additional naturally generated keys are already bound and cannot substitute for blanks. No blank recipe, extra key item, ten-placeholder remap or B09 lock/worldgen rewrite is included.
- Registered material component inputs are confirmed for all60 materials; upstream industrial survival manufacture, B02 material mining-speed interfaces, current-client visuals and independent TCP multiplayer are not closed by this candidate.

## Validation

**2026-10-13 cover-migration and unreadable-record follow-ups:** the old published generic3000180 host accepted paid covers on all six faces. Source/test `d18ef162eec54754ca6d7c15ef4e9f57ca61f551` and native-fixture correction `f477a03415f46225f40b2333aa4663e190b9f44b` move only the now-invalid current front to inactive `key_locked_safe_displaced_covers`, preserving five legal cover states and exact key/opened state. The combination `edfd8d1aed91ed36b432306e9081e4cbeaeb1f06`, tree `718982c0762cfcd9c2a07671158f7aa824529886`, compiled and passed41 shared-host/Conveyor focused Java cases and all13 keyed native cases, including both new migration cases. The native server exited normally with0 and frozen source remained unchanged. This is combination evidence, not a fresh full keyed-only Java run.

A subsequent PR408 review found that strict pending-cover decoding could throw on malformed data, an unavailable attachment registration or an unsupported schema. Keyed source/test `7b1a82715fafd2c00b298f94543aa5a31b8c5014` follows Mechanical parent `d041b91c432f41653b7bd4ee079f3564bf71c12a` with separate keyed pending/quarantine slots. Decode occurs off-host; unreadable records retain their original NBT Tag on save. A newly displaced readable front can be refunded independently without overwriting an unreadable prior record. If both slots are occupied and external data adds another live front, all three remain preserved and removal is blocked rather than inventing a repair. No generalized queue or cross-family state is introduced.

While any keyed paid-cover record is unreadable, ordinary mining and explosion removal are blocked; explosion dispatch is rejected before shell loot emission. The normal key/opened menu rules remain unchanged: matching keys still toggle, any player can use an opened safe, and a closed safe stays closed across load/refund. Once the original schema/registration is restored and the record is readable on reload, each decoded record is refunded exactly once and the removal restriction clears. Forced command/world-edit removal is outside this normal-harvest/explosion preservation contract.

This later repair adds3 unit cases (six malformed-record forms × two persistent slots × three lock states, independent coexistence and occupied-slot overflow) and2 native cases, bringing ordinary keyed native coverage to15. The new tests exercise shared open menus, forged-viewer rejection, relocking, retained inventory, both destructive explosion modes, no tool payment or shell loot on denied removal, raw resave and recovered once-only refund. Independent static review found no blocking defect. The final combination `6a30b92ae8339b2e6ee28f173f920b2d7970e2ad`, tree `dda298466cb8a580255cae7df5331a3a6d4c8ef3`, compiled and passed all33 `MachineBlockEntityTest` cases and all15 keyed native cases, including both opaque/quarantine cases. The native server exited normally with0 and unchanged source. The enhanced keyed restart diagnostic then passed in three distinct JVM processes on the same combination/run chain, each with official lime metadata, save-all flush and normal exit0. It verifies the negative-key/closed migrated host, valid pending-cover refund across actual restarts, preserved component-rich inventory and no replay. Opaque-record preservation itself is covered by the new unit/native reload cases, not claimed as an additional opaque fixture in the three-process world.

The publication parent is reviewed Mechanical PR408 head `0c1e1b0f85dcf61d4565d58b02709c9d1a7287a9`, tree `8ec355d539d33e764d83c9bf57bcdeb20605eaa8`; local `0280e25d` has that identical product tree. Its final recovery code/evidence and the earlier Bottle PR407 fixes are preserved. The new33/15/three-process evidence belongs to combination6a30b92a, while the original108/11/ABC/4432 results retain their older a886 binding. No fresh full-suite Java/native run on the prospective remote keyed-only head is claimed.

Official first window: `:migration-tools:generateMachineCatalog :neoforge:compileTestJava` passed, BUILD SUCCESSFUL1m24s, process exit0. This includes production compileJava and all test/GameTest source compilation. The first invocation correctly stopped because the generator's old total guard still expected1459; only that guard was corrected to1518 before the passing invocation. The previous Mechanical candidate's validation is not keyed validation.

Official catalog readback contains1518 definitions, exactly60 Key Locked Safes and60 distinct materials. All1458 non-keyed baseline JSON rows remain exactly equal. The1386-row byte guard also matches its independent original baseline digest. Three catalog outputs changed; resolutions and all prerequisite official generator outputs stayed unchanged.

Prepared tests cover core transitions; atomic versioned NBT and 15 component slots; source recipes/materials; 12 textures and 12 directional states; 11 ordinary native cases including the actual production-key consumer, 60 survival crafts, locking both player menus, wrong-key fallback, blank fixtures, locked cover/mining, once-only harvest/explosion, max64 compatibility, physical chunk unload/reload; and opt-in three-process restart tests with six materials/directions and alternating open/closed locks. Restart registration defaults off and is selected with `JAVA_TOOL_OPTIONS=-Dgt6modern.keyLockedSafeRestartTests=true`.

The unrelated catalog-byte guard retains exactly1386 original rows after excluding exactly12 wood identities,60 Mechanical identities and the60 keyed identities (the baseline contains one keyed representative). Independently computed baseline SHA-256: `5fed0068bc15c3917e697e667d29aac247f44233088096417ed387fee854bcf2`.

Official runData and reviewed-content generation passed. The generated output contains60 component-backed recipes and60 concrete material names in both locales. Only the three reserved reviewed-content accounting files changed. The official visual manifest derive/check passes with9304 blocks,10 families and0 skipped inputs.

Focused r1 passed core14/14 and migration11/11, platform78/83. Its five platform failures pinpointed two omissions: the old representative3000180 remained in the no-material-name exception set, and the ChestWorldHost stack fixture had not adopted the precise keyed max64/16 rule. The production name exception was removed for that one now-materialized identity; the fixture now uses the dedicated keyed contract while preserving dormant32110 as its independent generic block negative. R2 passed21/23 affected cases: its two remaining failures came from Gradle scheduling processResources before runData in the same invocation, leaving1494 packaged variant keys while the generated source had the correct1495. No assertion was weakened; a fresh invocation refreshes packaged resources. Failed logs/XML are retained.

R3 passed all23 affected tests after refreshing resources. Combined focused result is108 distinct tests passed (core14, migration11, platform83), not a fresh full-suite result. Locale validation passed3 catalogs/30,763 translations; the unchanged UI gate passed7 reviewed screens. Repeat runData wrote0 files, and all48,214 generated resource payload hashes remained identical. All11 ordinary native cases passed on frozen implementation/resource commit `a886d600874a962fdf344e6d3970e8f2571cdca5`, tree `7b8850e94e994b0a579ba2d93a951992ce97eb62`. Every case was bound to its exact native test metadata and official lime marker; the server stopped normally with exit0 and the source remained unchanged. This includes the actual four-production-key consumer,60 component-backed survival crafts, lock access/revocation, physical chunk reload, actual explosions and once-only harvesting.

All3 opt-in restart phases passed in three distinct JVM processes against the same saved world and exact run chain. Six materials/directions retain their precise keys, mixed opened/closed state and component-rich inventory. The second process demonstrates shared access and locked denial, then unlocks/harvests6 empty shells,21 diamonds and6 books. The third process proves no duplicate removal or lock-bearing shell. Each process performed save-all flush and normal stop with exit0. These are targeted diagnostic tests, not a formal full-suite GameTest pass.

Final `test build` passed in10m25s, exit0 at2026-10-12 19:47:54UTC on the same frozen commit. All4432 JUnit cases passed with0 failures/errors/skips: core2050, migration333 and NeoForge2046 executed fresh (4429 total), localization3 reused FROM-CACHE. All official migration catalog/semantic/triage/reviewed-content verification and core-architecture, locale and UI gates passed. No default full GameTest rerun was performed; the separately owned earlier Bookshelf/Bottle combined run remains1040/1046 with its six known prerequisite failures, not a Key Locked Safe pass or failure attribution. Subsequent changes to this report/mapping/parity/decision status are documentation only.

Code is prepared for a draft stacked on the actual reviewed Mechanical parent. Keyed publication/review status will be recorded with its real remote receipt; this report does not claim a merge.

## Documentation updated

`LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md` and asset provenance record this exact candidate and the deferred blank-key/upstream/client/network boundaries.

## Risks / TODO

Independent review/publication, the deferred natural blank-key interface and package-level upstream/client/network/formal full-GameTest gates described above remain. Do not mark B04 COMPLETE or B11 unlocked from this stage.

## Next task

Publish the validated keyed product against the actual repaired Mechanical parent and obtain independent review. Do not claim or implement B09 or another product from this report.

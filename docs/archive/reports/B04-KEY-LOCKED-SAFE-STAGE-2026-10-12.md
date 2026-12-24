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

## PR409 main-state review correction (2026-10-13)

Published draft PR409 head `79bd315b99b4caa5b8bb2f328a39c30706b520c7` received two findings: unreadable main lock/inventory data was absent from the pre-loot explosion guard ([P1](https://github.com/gt6-modern/gt6-modern/pull/409#discussion_r4255183404)); the parser accepted an impossible unbound/open combination ([P2](https://github.com/gt6-modern/gt6-modern/pull/409#discussion_r4255183411)). A connected read-only audit confirmed three related loss paths: unsupported/missing/wrong-type outer schema could turn an existing keyed payload into a fresh host on resave, Minecraft's item-count default could silently replace malformed counts with1, and partial component decoding could discard unknown/invalid item components.

Source/test `cc826ef4523e4ad6a66b4b16be5147a195ddf60f` closes these five paths in the same bounded correction. The block rejects explosions before shell loot for both opaque main state and opaque covers. The keyed world parser rejects key0/opened=true before committing any slots, prechecks invalid-present item counts and accepts only complete component decode results. Missing count retains Minecraft's legitimate default1; missing components remains valid empty components. Negative/nonzero keys, valid opened/closed locks and ordinary explosion removal of readable closed safes are unchanged.

A matching-ID keyed payload inside an unreadable outer envelope is retained as the complete original machine CompoundTag, including original schema and unknown fields. It cannot open, rebind, mine or explode; cached pending-cover ticks pause until a supported envelope is restored. Resave copies the full raw envelope rather than inventing a supported schema. Valid schema1/2 legacy generic saves with no keyed main payload retain their existing migration behavior. Other machine families and the Mechanical owner contract are unchanged.

The correction adds3 runtime unit cases and3 native cases, for13 runtime units and18 ordinary keyed native targets. The native matrix covers opaque main schema/inventory/count/components, zero/open fail-closed behavior, cached and fresh-host invalid outer envelopes, exact raw resave/reload, denied tool payment/loot and recovery using original supported data. Combined `2659af9cc7a12f2c59f5e20588dc794ad9051254`, tree `73fab4d907a2e7e0c26f7baa2f35f07d849e75ed`, compiled and passed Runtime13 plus MachineBlockEntity33 (46 unit cases). Its first native invocation completed16PASS/2FAIL with normal exit0 and unchanged source. Both failures occurred before recovery: the fixtures called the existing success-asserting `unlock` helper for key operations that must be denied while state is opaque. Test-only `0d8b72bdf7d5edbdcb22c7ce35c7e906f20846de` replaces those three calls with actual key clicks and explicit rejection assertions, preserving all original raw-data/recovery/inventory/explosion checks. Production is unchanged. Independent static review of the complete connected parser/permission/destruction path and the final cc826ef4+0d8b72bd correction found no remaining confirmed blocker.

The exact combination `dbe1c502d1492125be94f176ca1c79d4082e0bbf`, tree `9591c254f8fcfeaa792dedf2d9164117130be3e8`, then reran both failed native cases successfully, with normal exit0 and unchanged source. All18 distinct keyed native targets now have passing evidence across the original16 and corrected2, not a claimed fresh18-case invocation. Failure logs remain retained. The enhanced three-process restart also passed on that corrected combination, run673a79c6-1492-42d5-bd6c-ca2d010f8a75, with three independent process identities, save/flush and exit0 in every phase. It retains the valid negative-key/closed and paid pending-cover fixture across real restarts, with6 shells/21 diamonds/6 books conserved and no replay. Opaque main/outer fixtures remain the dedicated native save/reload cases; they are not mislabeled as contents of the three-process world. Earlier33/15/ABC and4633/4432 aggregate results retain their own source bindings and are not evidence for this newer correction.

## Documentation updated

`LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md` and asset provenance record this exact candidate and the deferred blank-key/upstream/client/network boundaries.

## Risks / TODO

Independent review/publication, the deferred natural blank-key interface and package-level upstream/client/network/formal full-GameTest gates described above remain. Do not mark B04 COMPLETE or B11 unlocked from this stage.

## Next task

Publish the validated keyed product against the actual repaired Mechanical parent and obtain independent review. Do not claim or implement B09 or another product from this report.

## PR409 loader-envelope review follow-up (2026-10-13)

Review of remote `35d50e4c0318bebd06a04b41e7355b632c129963` found two remaining load boundaries: [unknown outer schemas with absent/renamed inner state](https://github.com/gt6-modern/gt6-modern/pull/409#discussion_r4255442129), and [reused instances retaining old state when loading a supported generic shell](https://github.com/gt6-modern/gt6-modern/pull/409#discussion_r4255442133). Source/test `919b5d1032d649600b6726a33436953bc113792a`, tree `f464b7503cd0b0a405c791740046f24c309b2f92`, closes the complete finite keyed-envelope matrix, including the connected confirmed invalid-root/identity and absent-cover cases. Other machine families' load rules are unchanged.

| Root/envelope | Inner state | Keyed restoration rule, both fresh and reused instances |
|---|---|---|
| `gt6modern_machine` truly absent | N/A | Retain the historical no-op contract for partial updates. Fresh hosts remain fresh; existing live or opaque state is untouched. |
| Root present but not a CompoundTag | Any | Preserve the exact original Tag and isolate it; never reinterpret it as empty state. |
| Compound root; `machine_id` absent, non-String or foreign | Any schema/payload | Preserve the complete envelope without applying its lock, items or covers to this host. |
| Matching String identity; outer schema absent, non-INT or not1/2 | Inner absent, renamed, malformed or valid | Preserve the entire envelope, unknown fields and schema without requiring a known inner key name. |
| Matching identity; exact INT schema1/2 | Inner `key_locked_safe` absent | Restore the legitimate legacy generic shell as empty15 slots, key0 and closed; clear stale main/outer opaque state. |
| Matching identity; exact INT schema1/2 | Inner present but non-Compound or missing/invalid required fields | Retain the original main Tag and deny access/removal. Failed parse never partially commits slots or lock; this is not an empty generic shell. |
| Matching identity; exact INT schema1/2 | Complete valid inner CompoundTag | Atomically load the saved inventory and lock, including valid negative keys, and clear the corresponding isolation. |

Unreadable outer data uses the existing access/rebinding/mining/pre-loot explosion protection and pauses cached pending-cover ticks. Saving copies the original root Tag without normalizing its type, identity, schema or unknown fields. A later supported matching snapshot may restore normal operation. The current snapshot replaces each pending/quarantine record, including absence; absent live `covers` clears the previous layout because that is the writer's representation of an empty complete layout. Present malformed covers are not treated as absence. This prevents old inventories or paid-cover refunds from reappearing on a reused instance, without creating a queue or generic loader framework.

Independent static review of919b5d10 found no remaining confirmed blocker in this finite loader boundary. The combination `a85d1aaf00894335057fd250c5e7940efd848342`, tree `ba390a8d4019ddfc63d2e04be2b4acde024c37b1`, compiled main/test Java and passed50 focused cases: Runtime14 and MBE36. New unit coverage includes200 combinations (schema5 × identity4 × inner-payload5 × fresh/reused2), raw-root/partial-update transitions and generic reload from valid, main-opaque, outer-opaque and saturated cover-recovery states.

Targeted native evidence on the same a85d1aaf is18/18PASS followed by2/2PASS, both normal exit0 with unchanged source. The initial diagnostic manifest omitted the two new declarations; it was corrected and independently compared against the actual20 ordinary `@GameTest` methods across four registered keyed holders, excluding the three default-off restart methods. Only the omitted two were run in the second invocation. Thus all20 distinct current targets passed across18+2, not one fresh20 invocation. Tests exercise real key/menu/mining/explosion entry points, absent/renamed future state, foreign/malformed envelopes, supported empty-state reset, no stale refund, resave and exact recovery.

The enhanced three-process keyed restart diagnostic also passed on the same a85d1aaf combination. Run `d8816ec1-0a62-4511-87c1-aee86a2d8498` used three distinct process UUIDs, official lime markers, save-all flush and normal exit0 each: six safes restored, then six shells/21 diamonds/six books were collected, with no repeated drops in the third process. This revalidates valid shared negative-key/closed state and pending-cover recovery across real restarts; the new opaque/generic replacement matrix has separate unit/native save-load fixtures, not a newly added opaque restart world.

Separately, the earlier production combination `dbe1c502d1492125be94f176ca1c79d4082e0bbf`, tree `9591c254f8fcfeaa792dedf2d9164117130be3e8`, completed the official full native gate with1218 tests:1210 passed and8 failed (two Conveyor tests plus six existing terrain/seed/restart prerequisites). All18 keyed targets passed in that formal invocation, independently extracted from its XML. This is prior-source formal evidence, not a passing aggregate gate and not a formal run of919b5d10/a85d1aaf. The initial2659 native16/18 fixture failures and corrected dbe1 two-case rerun remain retained. Earlier full Java evidence keeps its original source bindings; no new keyed-only full-suite run is claimed.

## PR409 live-cover decode follow-up (2026-10-13)

Review of remote `c9461aa71eac434c9c1236d65a79bc142589b74f` found that a supported matching envelope with [present but undecodable live covers](https://github.com/gt6-modern/gt6-modern/pull/409#discussion_r4255842289) still reached the generic log-and-return reader. A fresh host could then save away paid cover data, while a reused host could retain its previous layout. Source/test `a5621b1ca3d3843d37cec6f4a8dae3d45c266f51`, tree `2ddf4c33b23379129fe607aafd987cb670c190d9`, fixes this in the Key-only branch before committing any main, pending or live state.

The Key loader now stages the complete live-cover layout off-host. Absence stages an empty layout. Historical identity-only lists accept empty or fully valid unique side/registered-ID entries and retain their existing default-configuration semantics. Current compounds must pass the existing versioned cover codec, registration/behavior validation and optional host-state decoder. A non-Compound `sides` element list and a present non-Compound `host_state` are explicitly rejected before shared codec fallback could silently normalize them. No common cover codec or other-family reader is changed.

Any wrong present tag type, malformed identity/side/shape, unsupported cover schema, missing attachment registration, configuration/state parse error or late host-state error preserves the entire incoming envelope as its original opaque Tag. The old live key/inventory/covers are not mixed with partially accepted new state. Existing key/menu/mining/pre-loot explosion isolation and pending-tick suspension apply until a supported snapshot is restored. Successful staging retains the ordinary front-cover migration, current-snapshot replacement and once-only pending refund contracts.

Independent static review of a5621b1c found no confirmed blocker across the changed paths and connected save/tick/permission/destruction/refund paths. New unit coverage includes20 malformed forms × two supported outer schemas × fresh/reused instances (80 combinations), plus four legal list/compound/empty forms across the same outer/instance combinations (16). The new native method covers10 malformed forms × two schemas × fresh/reused instances (40 paths), exercising actual key attempts, menus, mining, both destructive explosion modes, complete raw resave/fresh reload, exact supported recovery and no replayed refund.

Combination `77eaccb1585ea06fc8bae75453ead4a73df50122`, tree `2f69d7acc666d09963fc44c022277e802d5acafd`, compiled main/test Java and passed52 focused cases (Runtime14 + MBE38). All21 ordinary keyed native targets passed in one invocation, with normal exit0 and unchanged source. The target manifest was compared against the actual declarations in all four ordinary keyed holders and matched exactly; the three default-off restart methods remain separate.

The fresh enhanced keyed restart diagnostic passed on the same77eaccb1 source in three distinct JVM processes, run `52986d6c-00d0-4875-ad76-39927abee489`. Each phase had its official lime marker, save-all flush and normal exit0; six safes restored, six shells/21diamonds/six books were collected, and the third process showed no duplicate drops. This confirms the existing valid lock/inventory and pending-cover restart contract on the new loader. Opaque live-cover matrices are exercised through their separate unit/native save-load fixtures, not claimed as additional opaque records in the restart world.

This is a source-bound targeted repair validation. Earlier formal aggregate failures and prior source/test bindings remain recorded above; no newly passing full repository gate or keyed-only full Java run is claimed. PR409 remains a draft and natural blank-key acquisition remains DEFERRED.

## PR409 integration with validated PR408: official generation (2026-10-14)

This is the genuine two-parent integration of validated PR408
`8df17c69f35941d9c197348fdd4195934b9cd7c5` and reviewed keyed PR409
`b9dda07545c0841d2cd0760232f4eef515ec9f16`, with common ancestor
`0c1e1b0f85dcf61d4565d58b02709c9d1a7287a9`. It was prepared in an independent
checkout and object store without modifying the frozen PR408 source. Independent
static review found no confirmed interaction blocker: the keyed MachineBlockEntity
retains PR408's two compact Bottle Crate visual calls; Mechanical and Keyed
quarantine/paid-cover paths remain separate and intact. Shared tests, both parents'
translation values and both parity appendices are preserved.

Official generation ran on that uncommitted merge with the four generated
conflicts still represented in its index. Two separate rounds each ran
`:neoforge:runData --rerun` and
`:migration-tools:generateReviewedContent --rerun`. All four invocations have
PASS exit0 receipts. Both rounds retained48,214 generated resource payloads with
identical payload hashes; second runData reported written0 and removed stale0.
The complete generated-payload comparison also has zero delta between rounds.
Only four working files changed from the prepared merge: community translation
reconciliation, localization QA, reviewed-content manifest, and Chinese coverage.
The authorized English/Chinese catalogs already contained the complete15,381-key
union and needed no further change. All generation changes stay inside the six
reserved locale/accounting paths. Catalog source and product resources were not
hand-generated or rewritten to choose one parent's results.

The generated counts are15,381 canonical/Chinese values. Official manifest
payloadDigest is
`349a1cfd1cc5c8e92cc47625b60b22e9aa95154f4447661a729f9431518f1d02`.
Separate official verifyMachineCatalog, verifyReviewedContent, validateLocales
and verifyMachineUiExtractionGate invocations each have a valid PASS exit0 receipt.
The initial locale invocation exited0 but lost required process observation at
`/proc/1239/environ`; its receipt remains INVALID_OR_FAILED and is not counted as
successful evidence. Its separately observed rerun passed normally. Final UI
receipt SHA256 is
`2042743103a1eee7059f2edcf19cceb43c304fdad6a6ab243c06ee8974e7c5fb`.
Pinned legacy remains3703e403; the runner restored13 .bat files to exact original
blob bytes after checkout line-ending conversion, without changing legacy index
or refs. Git normalization display is not a raw-source mismatch.

These results establish generation determinism and the four named verification
gates for this prepared combined source. Full Java test/build, targeted keyed
native cases, a new three-process keyed restart and full native acceptance on
this integration remain NOT_RUN at this checkpoint. Earlier Java/native/restart
results above retain their exact historical source bindings; PR408's results are
not relabeled as keyed integration results. No publication, renewed external
review or merged-main acceptance is claimed. Natural blank-key acquisition and
whole-package B04 completion remain open as described above.


## Retained combined-parent conflict evidence (2026-10-14)

The following excerpts are retained verbatim from parent `1c2e8096165a6ec75ff4949ba3fe760ead24a1a6` during integration with `1c50876cfe268c3a164d4b6fa7d0a149868f2c9b`. They describe their original candidate checkpoints, including pending gates later superseded by the source-bound evidence above; they are not current integration acceptance claims. No final combined Java/native/restart result is claimed here.

### Historical combined-parent excerpt 1

R3 passed all23 affected tests after refreshing resources. Combined focused result is108 distinct tests passed (core14, migration11, platform83), not a fresh full-suite result. Locale validation passed3 catalogs/30,763 translations; the unchanged UI gate passed7 reviewed screens. Repeat runData wrote0 files, and all48,214 generated resource payload hashes remained identical. Native/three-process gates and full test/build remain queued in the parent-owned unique JVM lane. Code is not published, reviewed or merged at this stage.


### Historical combined-parent excerpt 2

Only the keyed validation queue, independent review/publication, natural blank-key interface and package-level upstream/client/network gates described above remain. Do not mark B04 COMPLETE or B11 unlocked from this stage.

## Next task

Complete this B04 candidate's queued verification and review. Do not claim or implement B09 or another product from this report.

## Key-only ticker and pending-cover shape repair (2026-10-15; execution pending)

Static follow-up to frozen integration `19d2cf42f93f1d6fc027a7926614a84c01d89432`
(tree `d18c48e3a5e35154917c644cbd87fe2733bdfe56`), published predecessor
`d4748df6d98d12c398cd3f0bf510de8a0835b922`.

- All sixty source Key Locked Safes (legacy3000–3059; Lead alias3000180) declare
  no energy input/output/capacity. Their real shared-host ticker now returns
  after legal attachment host-state/control work, before generic fallback
  heat production and neighbor receiver queries. Outer quarantine, pending
  refunds and visual synchronization retain their existing boundaries.
- Pending displaced/quarantined cover components reuse the existing Key live
  compound preflight. Nonempty non-compound `sides` lists and present wrong-type
  `host_state` cannot be normalized into empty/default data by shared NBT getters.
  Each unreadable pending record stays independently opaque; valid live covers,
  lock/inventory and a separately readable pending refund remain usable.
- Added one Java matrix test for both pending slots, both outer schemas,
  fresh/reused hosts, exact raw round-trip, defensive input/output copies and
  supported recovery. Added three ordinary native cases: all60 registered
  tickers for300 idle ticks (including buffer/overflow and idle chunk dirtiness),
  a real heat-accepting crucible neighbor, legal cover-controller signal/visual
  work, and malformed pending recovery with independent once-only refunds,
  shared-key/blank-clone behavior and exact harvest payment.
- Audited existing Key load/save, destruction, ownership and key/payment gates:
  whole live-envelope quarantine still precedes commits; opaque pending data
  blocks harvest/explosion before loot; decoded refunds clear before drops;
  open-only cloning does not toggle or consume a key; no ownership gate is added.
  No additional confirmed in-scope production defect was found in these paths.

Legacy reference remains `3703e40308c8c030763fd6297dea8b210d2a77b1`:
`gregtech/loaders/b/Loader_MultiTileEntities.java` `metalset` L135/L186–245;
`gregtech/tileentity/inventories/MultiTileEntitySafeKeyLocked.java`;
`gregapi/tileentity/inventories/MultiTileEntitySafe.java`;
`gregtech/items/behaviors/Behavior_Key.java`. Existing pure-core lock semantics
are unchanged; this repair belongs entirely to NeoForge dispatch/persistence.
No intentional gameplay difference is introduced.

Validation: source/static inspection and `git diff --check` only. Compilation,
focused Java, native tests, restart, full `test` and `build` are **NOT RUN** for
this repair because the parent owns the serial JVM validation lane. Prior
results above are historical and do not validate these additions. Private build
outputs were not restored or executed. Mechanical/Book/Drawer/Locker and generic
placeholder dispatch are outside this Key-only repair.

# GT6 Modern Parity Matrix

Statuses:

- `NOT_STARTED`
- `CORE_MODEL`
- `PLATFORM_PORT`
- `TESTED`
- `VERIFIED_AGAINST_GT6`
- `INTENTIONAL_DIFFERENCE`

| Subsystem | Status | Target milestone | Notes |
|---|---|---|---|
| Build / loader bootstrap | `TESTED` | M0 | T000/D035: Java 21 + Minecraft 1.21.1 + tested NeoForge minimum 21.1.230; remote `test` and `build` passed |
| Continuous integration | `PLATFORM_PORT` | M0 | T003: GitHub Actions workflow committed; equivalent Java 21 commands pass, first hosted run pending repository publication |
| Optimized modpack compatibility | `TESTED` | M0+ | D035: pinned Optimized FPS 3.1.23/NeoForge 21.1.230, verified downloads, real 24-mod graphical client load, server join and machine interactions |
| Legacy reference pinning | `TESTED` | M0 | T001/D075: pinned at `3703e40308c8c030763fd6297dea8b210d2a77b1`, materialized on demand into the Gradle cache (no submodule) |
| License/provenance tracking | `TESTED` | M0 | T002/D074: AGPL-3.0-or-later project license, third-party notice and audited asset inventory established; upstream texts stay in the pinned reference |
| Core architecture guard | `TESTED` | M0 | T004: `verifyCoreArchitecture` is wired into `check`; normal and intentional-violation tests passed |
| Localization architecture | `TESTED` | M0 | T005: the same translatable Component resolves through `en_us`/`zh_cn`; resource-only third locale and dedicated-server startup validated |
| English catalog (`en_us`) | `TESTED` | M0→ | T005 bootstrap canonical fallback/catalog is packaged and validated |
| Simplified Chinese (`zh_cn`) | `TESTED` | M1→ | T025 keeps the complete project-original base catalog and supports pinned TeamNED terminology as a separately generated external resource pack |
| Legacy `GregTech.lang` importer | `TESTED` | M1 | T025: Java 21 parser, `.name` normalization, 25 reviewed starter mappings, pinned-input SHA verification and exhaustive deterministic report |
| Translation CI/coverage | `TESTED` | M1 | T024–T025: generated coverage plus UTF-8/parity/placeholder validation; importer tests cover duplicates, ambiguity, obsolete/unmapped/missing keys and exhaustive input classification |
| Material IDs/registries | `TESTED` | M1 | T010: namespaced IDs, strict duplicate validation and deterministic registry ordering are pure-core tested |
| Material properties / catalog | `TESTED` | M1→M6 | T011–T012/T103/T121/T127A-T127B/D070-D071: the complete catalog resolves all 1,497 live MT declarations, 160 aliases and 382 factory profiles with zero unmapped identities; 1,373 base-owned material identities participate in capability-derived forms |
| Ore/material forms | `TESTED` | M1→M6 | T013/T127B/D071: seven starter forms remain tested; the complete catalog evaluates 452 legacy definitions into 78,655 valid variants over 326 active forms using exact capability rules, never a Cartesian product |
| Material/form quantities | `TESTED` | M1 | T014: exact U-based immutable amounts/stacks, checked arithmetic and starter conversions tested without floating point |
| Platform registry adapter | `TESTED` | M1 | T020: one DeferredRegister boundary plus deterministic, collision-checked `gt6modern:<material>_<form>` naming plan |
| Material-form items | `TESTED` | M1→M6 | T021/T103/T122/T127B/D071: 133 starter/batch direct IDs remain compatible; 326 component-backed containers expose all 78,655 valid variants, reject unsupported pairs and avoid registry expansion |
| Starter ore blocks | `TESTED` | M1→M6 | T022/T103/T110/D008/D055/D057/D058: all eight normal/deepslate Copper/Iron/Gold/Tin Blocks + BlockItems load, self-drop safely, are the active first GT6 vein identities and use host-aware colored GT6 ore masks; final loot/Fortune semantics remain deferred |
| Tags | `TESTED` | M1→M6 | T023/T103/T122/T127B-T127C/D009/D063/D071-D072: earlier common material tags remain; every complete form, standalone item and standalone block has generated semantic tags, while all 681 owned fluids belong to the complete catalog plus phase-specific liquid/gas/plasma tags |
| Datagen | `TESTED` | M1→M6 | T024/T034/T103/T110/T122-T127D: deterministic generation produces 8,244 tracked resources and 5,078-key `en_us`/`zh_cn` parity, including every complete fluid resource plus all 1,096 transport blockstates, block/item models and loot tables; reviewed-output verification is in `check` |
| Recipe model | `TESTED` | M2→M5 | T030/T034/T103/D012/D016/D057: immutable item-only Crusher values plus the exact four-recipe starter set are pure-core tested |
| Recipe matching | `TESTED` | M2 | T031/T034/D013: indexed material/form lookup, amounts, KU/t, tag-equivalent identity and deterministic ambiguity are tested through every starter input |
| Minecraft recipe adapter | `TESTED` | M2 | T032/D014: live common-tag ItemStack inputs and canonical registered outputs bridge to core with invalid/oversize count rejection |
| Recipe serialization/reload | `TESTED` | M2 | T033/T034/D015: Codec round-trip, transactional reload and generated recipe equivalence tested; dedicated server reload count audited |
| Fluid recipe model/reload | `TESTED` | M5 | T062/D029: exact 3:1:4 molten Bronze Mixer definition, selector, 4 ticks, 16 RU/t, deterministic matching, JSON/datagen and transactional reload tested; powered Mixer waits for RU |
| Basic machine state machine | `TESTED` | M3 | T040/D017: pure-core start, pause, progress, buffered output blocking, one-shot completion and snapshot recovery are deterministic |
| First processing BlockEntity | `PLATFORM_PORT` | M3 | T041/D018: registered kinetic Crusher Block/BlockItem/BlockEntity with a server-only ticker and generated static resources |
| Machine inventory/storage adapter | `TESTED` | M3 | T042/D019: top input, bottom output, live semantic snapshot and non-interleaved start/completion transactions prevent loss and duplication |
| First real Crusher processor | `TESTED` | M3→M5 | T043/T053/T103/D020/D025/D057: all four ore recipes run server-authoritatively; production requires rear-sided real KU and consumes exact 16 KU per progress tick; legacy parallel four and strict completion alternation remain deferred |
| Save/reload mid-process | `TESTED` | M3 | T044/D021: schema-v1 inventory plus semantic active snapshot resumes at the saved tick without second input consumption or duplicate output; unsupported schemas fail closed |
| Persistent schema migration | `TESTED` | M4 | T070/D030: shared adjacent-version hooks migrate Crusher 1 -> 2 and Engine 1 -> 2 -> 3; missing, skipped, invalid and future schemas fail closed; no 1.7.10 world conversion |
| ItemStack Data Components | `TESTED` | M4→M6 | T071/T103/T127B-T127D/D031/D071-D073: all 3,747 current items have explicit ownership declarations. The 326 form containers use the one justified namespaced material component; 119 placed forms preserve it through schema-1 BlockEntity save/pick/drop, while fluid containers and 1,098 transport BlockItems use vanilla/stateless ownership rather than new components |
| Custom payload networking | `TESTED` | M4 | T072/D032: one 8-byte Engine-control request is server-validated for player, bounds, loaded chunk, range, permission and target; no client-authoritative or per-tick custom state traffic |
| Multiplayer abuse / duplication | `TESTED` | M4 | T073/D033: rapid control, close mid-process, blocked-output reload, disconnect rejection and two-viewer rapid transfer preserve exact item/fluid/energy totals; long soak remains T142 |
| Basic GUI/menu | `TESTED` | M3 | T044/D021: two live machine slots and progress/duration use the vanilla server-authoritative menu protocol; two viewers share server state and client data writes cannot alter processing |
| UI component extraction gate | `TESTED` | M6 | T113/D061: exactly one real modern machine screen exists, so no speculative component library is extracted; `check` must fail and require review when that inventory changes |
| Water/steam | `TESTED` | M3 | T050/D022: stable water/steam identities, exact 1 mB = 1 L units, bounded one-fluid tank, NeoForge adapter and schema-v1 save/load |
| Bronze Steam Engine | `TESTED` | M4→M5 | T051/T053/T061/D023/D025/D028: exact 200 L to 50 KU conversion/loss, rear steam, front signed KU, four-side buffered distilled-water output, rollback and schema migrations tested |
| GT6 energy vocabulary | `VERIFIED_AGAINST_GT6` | M4+ | T052/D024: Steam/KU/RU/HU/EU meanings, signs, packet fields, side rules, losses and users are pinned in ENERGY_MODEL.md without FE collapse |
| KU energy family | `TESTED` | M4 | T052/T053/D024/D025: signed push/pull packets, whole-packet capacity, 16/32/64 Crusher window, persistence and custom sided platform capability tested |
| Other GT6 energy families | `TESTED` | M4→M6 | T127D/D073: EU, RU and HU now have distinct native catalog identities, signed/size-irrelevant packet rules, whole-packet receivers, schema-1 snapshots and a custom NeoForge packet capability; concrete machine producers/consumers and world damage belong to T127E |
| Fluids | `TESTED` | M4→M6 | T050/T060/T127C/D022/D026/D072: 681 GT6-owned runtime fluids cover 637 liquids, 42 gases and 2 plasmas with preserved state/thermal/flow properties, 453 resolved aliases, phase tags, buckets and 152 conservation-tested fixed bottles; machine recipes/effects that consume them remain T127E-F rather than a fluid-catalog gap |
| Transport graph | `TESTED` | M4 | T080-T085/D036-D041: deterministic topology, local world/chunk lifecycle, conservation-checked fluid flow, weighted item routes and server-owned connection rendering; no whole-world or per-tick whole-network scan |
| Fluid pipes | `TESTED` | M4 | T082-T085/D038-D041: medium Bronze type, six-side family connectivity, 900 mB persisted tank, 450 mB/t per-edge flow, endpoint capabilities, anti-backflow, no-duplication tests and matching 8/16 multipart/collision geometry |
| Item pipes | `TESTED` | M5 | T084-T085/D040-D041: medium Brass family, one saved slot, weighted cached-component routing, one stack movement/s capacity, transactional endpoint insertion and matching 8/16 multipart/collision geometry; side configuration/restrictive variants remain pending |
| Other transport types | `TESTED` | M5→M6 | T127D/D073: complete generated catalog and world registration for 52 RU axles, 480 electric wires, 150 cables, 126 item pipes, 280 fluid pipes, six redstone wires, one laser wire and one logistics wire; native limits, transactional transfer reservations, proof flags, persistence and all 1,096 resource sets are tested. The existing Bronze/Brass lanes still provide the physical item/fluid routing reference; complete machine endpoint use belongs to T127E |
| Covers / side attachments | `TESTED` | M5→M6 | T090-T094/T127D/D042-D047/D073: complete 83-definition catalog covers all 51 concrete legacy Cover classes and 77 item-backed variants. Specialized first-five behavior remains, while every other sensor/controller/selector/mover/logistics/redstone/decorative definition has deterministic runtime action and fail-closed host compatibility; final art/complex GUI presentation remains T127H |
| Worldgen/ore veins | `PLATFORM_PORT` | M5→M6 | T100-T103/T127G/D048-D057: the first four Overworld surrogate veins and eight Copper/Iron/Gold/Tin host blocks are tested, proving the modern generator and negative-Y path. This is only 4 of 41 large-vein registrations; 77 small-ore, 48 bedrock-ore, 35 vanilla-style ore and the remaining GT6-owned world content still require migration and validation |
| Connection-aware transport rendering | `TESTED` | M5 | T085/T092-T094/D041/D044-D047: generated centre/arm multipart models plus BlockEntity-driven attachment surfaces without a 4096-state explosion; implemented covers use exact state-specific GT6 textures, while final pipe material art remains later work |
| Static material texture system | `TESTED` | M6 | T110/T127/D058/D065: five starter materials plus 20 reviewed batch metals use 129 layered item and eight host-aware ore models through the existing GT6 `METALLIC`/`COPPER`/`SHINY` templates; 39 exact non-logo CC0 PNGs, deterministic datagen and real-client screenshots are verified; no `IIcon` port |
| Machine facing/state visuals | `TESTED` | M6 | T111/D059: Crusher and Bronze Steam Engine each expose four horizontal facings plus three server-derived visual states through 12 normal blockstates; six layered models use 42 exact non-logo CC0 GT6 resources. Optimized FPS screenshots and RCON prove real idle/processing/output-blocked and stopped/ready/KU-offered states |
| Necessary dynamic machine visuals | `TESTED` | M6 | T112/D060: only the Steam Engine's exact 32-band stored-KU color scale uses a custom front-core renderer and change-only standard BlockEntity tag. Five identical stopped/south blockstates at 0/6,000/12,000/18,000/23,999 KU render blue through red in the Optimized FPS client; Crusher animation stays resource driven, and no piston motion is invented because the pinned active legacy renderer does not consume its phase |
| Legacy content inventory tooling | `TESTED` | M6 | T120/T127B/D062/D068/D070-D071: comment-aware schema-2 scanner records 29,119 candidates across 13 categories, including 1,497 materials, 1,123 item candidates (with live tools/armour) and 20,139 assets; exact regeneration is part of `check` |
| Bulk material/content migration | `PLATFORM_PORT` | M6 | T121-T127C/D063-D072: all material/form/fluid identities and aliases are cataloged; NeoForge registers 326 form containers, 1,397 standalone items, 119 material-form blocks, 101 standalone blocks, 681 fluids and 681 buckets with exhaustive resource/state audits. T127D-H behavior and final art/localization remain open |
| Bulk recipe generation | `CORE_MODEL` | M6 | T123/T127F/D063: reviewed generator owns the four established Crusher definitions without behavior drift; the complete processing/progression graph is not migrated |
| Bulk localization workflow | `TESTED` | M6 | T124-T126/D064: deterministic catalog/diff/reconciliation/QA outputs preserve 100 human Chinese values, report no batch gaps/collisions, and document resource-pack contributions |
| Large/advanced machines | `NOT_STARTED` | M6 | subsystem batches |
| Phase 12 semantic inventory closure | `CORE_MODEL` | M6 | T128/D069-D072: deterministic ledger and fail-closed T129 task are implemented; after T127C it has 2,402 terminal, 1,290 partial and 25,427 unreviewed entries, so no Phase 12 completion claim is made |
| Phase 12 full-content exit gate | `NOT_STARTED` | M6 | T129: all GT6-owned content and progression plus server, persistence, multiplayer and graphical validation must pass before compatibility work |
| EMI/JEI | `NOT_STARTED` | M6 | isolated compat |
| Jade | `NOT_STARTED` | M6 | isolated compat |
| AE2/other integrations | `NOT_STARTED` | M7 | optional integrations |
| Broad GT6 feature parity | `NOT_STARTED` | M6→M7 | T127A-T129 must close base content before Phase 13 compatibility and Phase 14 release hardening |

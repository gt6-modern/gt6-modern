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
| Build / loader bootstrap | `TESTED` | M0 | T000: Java 21 + Minecraft 1.21.1 + NeoForge 21.1.248; remote `test` and `build` passed |
| Continuous integration | `PLATFORM_PORT` | M0 | T003: GitHub Actions workflow committed; equivalent Java 21 commands pass, first hosted run pending repository publication |
| Legacy reference pinning | `TESTED` | M0 | T001: read-only submodule pinned and verified at `3703e40308c8c030763fd6297dea8b210d2a77b1` |
| License/provenance tracking | `TESTED` | M0 | T002: LGPL code texts, third-party notice and empty audited asset inventory established |
| Core architecture guard | `TESTED` | M0 | T004: `verifyCoreArchitecture` is wired into `check`; normal and intentional-violation tests passed |
| Localization architecture | `TESTED` | M0 | T005: the same translatable Component resolves through `en_us`/`zh_cn`; resource-only third locale and dedicated-server startup validated |
| English catalog (`en_us`) | `TESTED` | M0→ | T005 bootstrap canonical fallback/catalog is packaged and validated |
| Simplified Chinese (`zh_cn`) | `TESTED` | M1→ | T025 keeps the complete project-original base catalog and supports pinned TeamNED terminology as a separately generated external resource pack |
| Legacy `GregTech.lang` importer | `TESTED` | M1 | T025: Java 21 parser, `.name` normalization, 25 reviewed starter mappings, pinned-input SHA verification and exhaustive deterministic report |
| Translation CI/coverage | `TESTED` | M1 | T024–T025: generated coverage plus UTF-8/parity/placeholder validation; importer tests cover duplicates, ambiguity, obsolete/unmapped/missing keys and exhaustive input classification |
| Material IDs/registries | `TESTED` | M1 | T010: namespaced IDs, strict duplicate validation and deterministic registry ordering are pure-core tested |
| Material properties / starter catalog | `TESTED` | M1 | T011–T012: immutable model plus verified Iron, Copper, Tin and 3:1 Bronze catalog; exact starter properties unit-tested |
| Ore/material forms | `TESTED` | M1 | T013: seven pure-core starter forms with explicit material capability filtering and deterministic registration |
| Material/form quantities | `TESTED` | M1 | T014: exact U-based immutable amounts/stacks, checked arithmetic and starter conversions tested without floating point |
| Platform registry adapter | `TESTED` | M1 | T020: one DeferredRegister boundary plus deterministic, collision-checked `gt6modern:<material>_<form>` naming plan |
| Material-form items | `TESTED` | M1 | T021: 26 core-approved starter Items registered from one generated table; client/common setup and dedicated-server registry audits reject invalid Bronze ore forms |
| Starter ore blocks | `INTENTIONAL_DIFFERENCE` | M1→M5 | T022/D008: Iron/Copper/Tin Blocks + BlockItems load and self-drop safely; legacy host-rock/raw-ore/fortune semantics wait for their domain model |
| Tags | `TESTED` | M1 | T023/D009: 26 generated common Item tags, exact core identity adapter, ambiguity rejection and runtime data-reload audit |
| Datagen | `TESTED` | M1→M2 | T024/T034: deterministic generated language/coverage, models, blockstates, loot, tags and three provenance-audited processing recipes |
| Recipe model | `TESTED` | M2 | T030/T034/D012/D016: immutable item-only Crusher values plus the exact three-recipe starter set are pure-core tested |
| Recipe matching | `TESTED` | M2 | T031/T034/D013: indexed material/form lookup, amounts, KU/t, tag-equivalent identity and deterministic ambiguity are tested through every starter input |
| Minecraft recipe adapter | `TESTED` | M2 | T032/D014: live common-tag ItemStack inputs and canonical registered outputs bridge to core with invalid/oversize count rejection |
| Recipe serialization/reload | `TESTED` | M2 | T033/T034/D015: Codec round-trip, transactional reload and generated recipe equivalence tested; dedicated server reload count audited |
| Fluid recipe model/reload | `TESTED` | M5 | T062/D029: exact 3:1:4 molten Bronze Mixer definition, selector, 4 ticks, 16 RU/t, deterministic matching, JSON/datagen and transactional reload tested; powered Mixer waits for RU |
| Basic machine state machine | `TESTED` | M3 | T040/D017: pure-core start, pause, progress, buffered output blocking, one-shot completion and snapshot recovery are deterministic |
| First processing BlockEntity | `PLATFORM_PORT` | M3 | T041/D018: registered kinetic Crusher Block/BlockItem/BlockEntity with a server-only ticker and generated static resources |
| Machine inventory/storage adapter | `TESTED` | M3 | T042/D019: top input, bottom output, live semantic snapshot and non-interleaved start/completion transactions prevent loss and duplication |
| First real Crusher processor | `TESTED` | M3→M4 | T043/T053/D020/D025: all three recipes run server-authoritatively; production now requires rear-sided real KU and consumes exact 16 KU per progress tick; legacy parallel four and strict completion alternation remain deferred |
| Save/reload mid-process | `TESTED` | M3 | T044/D021: schema-v1 inventory plus semantic active snapshot resumes at the saved tick without second input consumption or duplicate output; unsupported schemas fail closed |
| Persistent schema migration | `TESTED` | M4 | T070/D030: shared adjacent-version hooks migrate Crusher 1 -> 2 and Engine 1 -> 2 -> 3; missing, skipped, invalid and future schemas fail closed; no 1.7.10 world conversion |
| ItemStack Data Components | `TESTED` | M4 | T071/D031: all 33 current items have explicit ownership declarations; none owns custom durable state, so no placeholder component is registered and machine state remains BlockEntity-owned |
| Custom payload networking | `TESTED` | M4 | T072/D032: one 8-byte Engine-control request is server-validated for player, bounds, loaded chunk, range, permission and target; no client-authoritative or per-tick custom state traffic |
| Multiplayer abuse / duplication | `TESTED` | M4 | T073/D033: rapid control, close mid-process, blocked-output reload, disconnect rejection and two-viewer rapid transfer preserve exact item/fluid/energy totals; long soak remains T142 |
| Basic GUI/menu | `TESTED` | M3 | T044/D021: two live machine slots and progress/duration use the vanilla server-authoritative menu protocol; two viewers share server state and client data writes cannot alter processing |
| Water/steam | `TESTED` | M3 | T050/D022: stable water/steam identities, exact 1 mB = 1 L units, bounded one-fluid tank, NeoForge adapter and schema-v1 save/load |
| Bronze Steam Engine | `TESTED` | M4→M5 | T051/T053/T061/D023/D025/D028: exact 200 L to 50 KU conversion/loss, rear steam, front signed KU, four-side buffered distilled-water output, rollback and schema migrations tested |
| GT6 energy vocabulary | `VERIFIED_AGAINST_GT6` | M4+ | T052/D024: Steam/KU/RU/HU/EU meanings, signs, packet fields, side rules, losses and users are pinned in ENERGY_MODEL.md without FE collapse |
| KU energy family | `TESTED` | M4 | T052/T053/D024/D025: signed push/pull packets, whole-packet capacity, 16/32/64 Crusher window, persistence and custom sided platform capability tested |
| Other GT6 energy families | `NOT_STARTED` | M4+ | RU/HU/EU remain distinct documented boundaries and will be implemented one at a time |
| Fluids | `TESTED` | M4→M5 | T050/T060/D022/D026: stable water/steam plus the exact distilled-water and molten Cu/Sn/Bronze batch required by inspected behavior; broad fluid generation remains out of scope |
| Transport graph | `NOT_STARTED` | M4 | logic before rendering |
| Fluid pipes | `NOT_STARTED` | M4 | first network transport |
| Other transport types | `NOT_STARTED` | M5 | incremental |
| Covers | `NOT_STARTED` | M5 | generic attachment model |
| Worldgen/ore veins | `NOT_STARTED` | M5 | modern deterministic generation |
| Advanced rendering | `NOT_STARTED` | M5 | only after logic |
| Bulk material/content migration | `NOT_STARTED` | M6 | generated in batches |
| Bulk recipes | `NOT_STARTED` | M6 | generated/validated |
| Large/advanced machines | `NOT_STARTED` | M6 | subsystem batches |
| EMI/JEI | `NOT_STARTED` | M6 | isolated compat |
| Jade | `NOT_STARTED` | M6 | isolated compat |
| AE2/other integrations | `NOT_STARTED` | M7 | optional integrations |
| Broad GT6 feature parity | `NOT_STARTED` | M7 | release gate |

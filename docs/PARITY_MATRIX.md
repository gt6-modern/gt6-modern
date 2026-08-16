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
| Datagen | `TESTED` | M1 | T024: deterministic generated language/coverage, item and block models, blockstates, self-drop loot and common tags for the starter catalog; recipes intentionally wait for T030 |
| Recipe model | `CORE_MODEL` | M2 | T030/D012: immutable item-only Crusher recipe values with stable IDs, tick duration and KU/t constraint; malformed values are pure-core tested |
| Recipe matching | `CORE_MODEL` | M2 | T031/D013: map/material/form index, amount and KU/t checks, tag-equivalent semantic identity and deterministic ambiguous selection are pure-core tested |
| Minecraft recipe adapter | `PLATFORM_PORT` | M2 | T032/D014: live common-tag ItemStack inputs and canonical registered outputs bridge to core with invalid/oversize count rejection |
| Recipe serialization/reload | `PLATFORM_PORT` | M2 | T033/D015: Codec-validated server data resources reload into an atomically published sorted list/index; round-trip and failed-reload preservation tested |
| Basic machine state machine | `NOT_STARTED` | M3 | pure core |
| First processing BlockEntity | `NOT_STARTED` | M3 | dedicated-server safe |
| Save/reload mid-process | `NOT_STARTED` | M3 | no loss/dupe |
| Basic GUI/menu | `NOT_STARTED` | M3 | server authoritative |
| Water/steam | `NOT_STARTED` | M3 | first powered progression |
| GT6 energy families | `NOT_STARTED` | M4+ | one at a time |
| Fluids | `NOT_STARTED` | M4 | subset first |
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

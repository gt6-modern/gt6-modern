# GT6 Modern Parity Matrix

> Numbering note (D219, 2026-12-30): current package IDs on this page are
> integration = **B13**, mandatory compatibility = **B14**, material-colour /
> resource closeout = **B15**, audio = **B16**, release hardening = **B19**;
> B17–B18 are reserved. Historical entries below that mention old B11/B12/B13
> keep their original meaning at the time of writing (old B11→B13, old B12→B14,
> old B13→B19).

## Current multiplayer acceptance ownership — 2026-10-18

The Owner moved all real multiplayer acceptance to the single independent later
[MP01 task](../plans/PROJECT-DELIVERY-2026-10-03.md#mp01). This supersedes only the
ownership/gate interpretation of historical multiplayer-pending statements below,
not their measured results. B04 and all other implementation packages, including
B13 integration delivery (formerly B11), can close their own applicable scope independently of
MP01. Server authority, permissions, conservation, unit/integration/GameTests,
dedicated-server runtime and save/chunk correctness remain package requirements.
Real clients, concurrent sessions, disconnect/reconnect and multiplayer soak
remain unproven until MP01 supplies candidate-bound evidence; existing simulated
player tests are not promoted to real multiplayer PASS. MP01 is currently GATED
and unowned; no test was run by this documentation change. Final overall/release
acceptance consumes its applicable results. See CLAIMS for current ownership.

## B00 normal-world repair follow-up (open, 2026-10-05)

[PR #370](https://github.com/gt6-modern/gt6-modern/pull/370) was externally merged at head `7ca8613`, without the then-uncommitted repair candidate. The follow-up on `agent/dot/b00-native-acceptance-repairs`, based on main `a10db9a1a6631e8dd5db6f2b25f128f4961536fd` after B10/#371, carries the bounded DungeonGT anchor/own-chunk/shelf repairs, restored colored full-block dispatch and barrel nozzle adapter. The follow-up PR is tracked in [CLAIMS](../coordination/CLAIMS.md). Source mappings and remaining B09 terrain/shelf/Corridor3 and B04 item-1005 boundaries are recorded in [LEGACY_MAPPING](LEGACY_MAPPING.md#b00-runtime-repair-mapping-bounded-2026-10-05) and [DECISIONS](DECISIONS.md#b00-normal-world-repair-and-retained-ownership-boundaries-2026-10-05). Item 1025 remains cover-only.

Test isolation changes give the G02 full-chunk writer its own batch, shelter affected crucibles from shared rain while leaving their mouths open, assert the spring dirty flag in the same activation tick, and check one exactly seeded drill extraction through the production ticker. Phase/acid fixtures use a compatible host without relaxing storage rules.

Original repair-candidate evidence, before integration with main `a10db9a1a6631e8dd5db6f2b25f128f4961536fd`: seed `602214076000` passed the G02 natural-marker lifecycle, G04 natural-layer lifecycle, G06 normal-terrain tree/stick gate and G06 actual-process-restart verification. The last gate followed `save-all flush`, a clean server stop and a separate server process on the same world. Final raw flat runs A and B each completed all 511 cases: 507 passed and only these four hard normal-terrain/restart precondition failures remained (exit 1). They were not removed, skipped or relabelled as flat-world passes. The native `b00dungeonfullchunkassertions` regression passed, covering the public feature path, own-chunk bounds, placement-order determinism and deferred-loot persistence. A-to-B and fresh-baseline-to-final comparisons passed with no missing IDs or unexpected failures. That candidate's combined `test build` passed 3,024 Java tests (1,569 core, 1,127 NeoForge, 325 migration and 3 localization), with zero failures/errors/skips; 53 Python gate tests passed, and all 47,288 generated outputs were byte-identical after datagen, with zero rewrites/removals.

Pre-review combined-tree validation for source `1e55d3b0051971acf46bf083285be86961ac392d`: `:neoforge:runData test build` passed in 10m57s with an aggregate 3,025 Java tests (1,569 core, 1,128 NeoForge including `ResourcePathLowercaseTest`, 325 migration and 3 localization), zero failures/errors/skips. Core, NeoForge and migration suites reran; unchanged localization remained `UP-TO-DATE`. The first datagen pass reported one write, while before/after SHA-256 comparison found all 47,288 generated outputs unchanged with no additions or removals. The second datagen pass passed in 41s with zero writes and zero stale-file removals; all 47,288 generated files remained byte-identical across both passes, with no additions or deletions. Fresh Python gate validation passed 53/53 in 1.205s. For that integration, native gameplay repair code was unchanged by the intervening main changes, but the original native captures above were not a fresh whole-tree run on that base. Raw local artifacts from review rounds 5–7 were lost; available fresh logs/XML remain local and are not published here. Codex subsequently identified the two first-review defects below. These aggregate/datagen results remain evidence for `1e55d3b`, before those fixes. Earlier counts below remain historical evidence for their own heads; this follow-up is not `COMPLETE_ON_MAIN` and does not unlock dependent packages.

### PR #374 first-review repairs (2026-10-05)

The fixes address Codex's [colored explosion-loot finding](https://github.com/gt6-modern/gt6-modern/pull/374#discussion_r4184993830) and [dedicated drum nozzle-host finding](https://github.com/gt6-modern/gt6-modern/pull/374#discussion_r4184993840) on `1e55d3b`.

- Colored drops now respect the registered loot result before self-item color/scrap conversion. Two new native regressions separately cover deterministic acceptance/rejection through actual registered loot tables with private fixed RNG followed by the same production postprocessor, and real `getDrops` ordinary/radius-1 guaranteed-survival calls including actual Silk tools. Rejection RNG is not injected into real `getDrops`, and the deterministic check is not a sampled explosion run.
- The registered Bronze/Invar/Stainless drums now provide nozzle access through their existing exclusive tap transaction. Two new native regressions cover all three dedicated IDs through nozzle placement and nitrogen bucket transfer, full-inventory no-op, sealed denial and resumed access after unsealing. Seven new unit regressions cover their side/mode/admission/component/rollback/exclusivity contracts; four new colored-loot unit regressions cover postprocessing.

Observed focused validation: the two affected unit classes pass 16/16 after both fixes. The tests-only baseline ran 16 cases with 10 failures: six missing-nozzle-host assertions and four missing-production-helper failures; the latter establish the absent test seam, not observed explosion simulation failures.

Current review-fix validation: native captures A and B each completed all 515 cases, with 511 passes and only the same four hard environment-prerequisite failures (raw exit 1); all four new native regressions passed in both runs. The previous-candidate-to-A and A-to-B comparisons passed with no missing IDs or unexpected failures. Combined `:neoforge:runData test build` passed in 6m6s with an aggregate 3,036 Java tests and zero failures/errors/skips: 1,569 core, 1,139 NeoForge, 325 migration and 3 localization. NeoForge reran; unchanged core, migration and localization remained `UP-TO-DATE`. Fresh Python validation passed 53/53 in 1.148s. Datagen reported zero writes and zero stale-file removals; all 47,288 generated files remained byte-identical with no additions, deletions or changes. The six Java source/test files remained unchanged from the frozen validation candidate. The original normal-terrain/separate-process restart lanes remain source-attributed evidence for unchanged relevant gameplay; no new normal-world or restart run is claimed. Independent review of the repaired head remains pending. Raw logs/XML/archives remain local.

## B00 candidate boundary — item-bearing before itemless (open, 2026-10-05)

The shared recipe index selects actual item-bearing candidates ahead of itemless/`EmptySlot`-only candidates, preserving `RecipeId` order within each class. That mirrors the pinned source `Recipe.RecipeMap.findRecipeInternal` (nested method in `Recipe.java`, around lines 497–522) item-map-before-fluid-map order while leaving eligibility, amount, selector and energy gates unchanged. The two lookups' disabled/over-rate outcomes are not equivalent: the pinned method returns `null` when its first matched candidate is disabled or over-rate, whereas the modern index has no disabled field or gate — it skips candidates that are actually ineligible under the profile/map/selector/rate/family gates and continues to the next candidate. The original repair candidate completed both final flat runs with 511 cases each, 507 passes and only the four environment-prerequisite failures described above; its dedicated normal/restart lanes passed. All 54 added recipe-priority tests passed in that candidate's 3,024-test combined test/build. Current combined-tree validation is tracked above; new-head independent review remains pending. Previously recorded B00 third-review evidence remains historical evidence for its own reviewed head.

## B00 third-review candidate — 2026-10-03

Source `ba6b7f40d66713cd46657f607158f3e566ffe2b4` returns installed covers on true removal, filters the actually selected drain resource, and recognizes existing saved material aliases in both recipe paths. Full test/build:2,892 Java and53 Python tests pass. Two explicit4 GiB native captures complete497 cases with12 required failures each, and all4 new world regressions pass twice. The A comparison passes; B comparison stays red for the ore diagnostic change. Two default-heap timeouts and their memory evidence remain invalid/disclosed;20-ID history preserves the newly logged raw-iron water-contamination assertion. Standalone cover returns reset configuration, a documented difference from legacy host-item NBT. [Current report](../archive/reports/B00-CODEX-REVIEW-ROUND3-2026-10-03.md). Draft/unmerged, not whole-product acceptance.

## B00 second-review candidate — 2026-10-03

Source `7b05fc732a84dd489af2a785fb908f6a1c99cdcf` binds portable cells to actual item energy contracts, restores portal cover eligibility and bounds box emission by available buffer. Test/build passes2,883 Java tests;53 Python tests pass. Two complete493-case native captures pass all4 new world regressions but retain14/12 required failures and red exact comparisons. One interrupted attempt is preserved as incomplete. The19-ID triage includes a newly observed, provisionally fixture-classified thermal failure. [Current report](../archive/reports/B00-CODEX-REVIEW-ROUND2-2026-10-03.md). This remains a draft restoration candidate, not whole-product acceptance or COMPLETE_ON_MAIN.

## B00 review-fix candidate — 2026-10-03

Source `89847a6b3ed81f5ab49f4b456ad06fbe5347afb6` addresses the reviewed endpoint charge/inventory/save, cover, model and provenance gaps. 2,873 Java and 53 Python tests pass; both 489-case native captures pass all 10 new world regressions but retain 13/14 required residual failures and red exact comparisons. [Current report](../archive/reports/B00-CODEX-REVIEW-FIXES-2026-10-03.md). Draft PR #370 remains unmerged; this does not unlock dependent packages or establish whole-product acceptance.

## B00 candidate restoration — 2026-10-03

**Draft PR #370 awaiting human review; not COMPLETE_ON_MAIN.** Compared with
claim commit `8ee71ec23a19d7d2668d702bf823a1ae2e50884f`, the working candidate restores
the foundation described below. The following historical baseline correction remains
an audit of `241aecc6…`, not a description of this candidate.

| Area | Candidate evidence / boundary |
| --- | --- |
| Catalog / registration | 1,390 definitions; 36 battery-box/crystal-charger tiers and their resources/en/zh names restored. 52 axles (48 metal + four wood) and 13 custom gearboxes have pinned source-class metadata and unchanged modern IDs. |
| Energy endpoints | Eight #341 platform classes and block/BE/component/capability dispatch restored, with the stacked BatteryBox simulation-remainder correction. Remaining complete-energy work is B03. |
| Covers | #331 host, resource-policy wrappers, interactions and persisted/synchronized cover state restored. #340/#344 new cover semantics remain B04. |
| Forms / providers / recipes | Shared dust vocabulary, exact calcite/pyrolusite/osmium_elemental aliases, eight vanilla-provider pairs, actual ItemStack adapter round trips and production bootstrap guards. Native universal zero chance is preserved; legacy defaults are resolved only at adaptation. |
| Retained maintenance / G08 | Applicable #343/#345/#346/#347/#349/#352/#361 restored; #356/#358 package moves adjudicated without treating existing implementation/tests as deleted. #360 bee/exploration/entity/loot/dungeon additions and existing #336 client installer wiring retained. |
| Verification tooling | #339 historical 14-row TSV restored as provenance only. Current runner requires complete unique-ID discovery/results and compares actual failures/messages, with manual execution documented in `qa/README.md`. |
| Observed validation |2,843 Java tests, zero failures/errors/skips (1,501 core /1,020 NeoForge /319 migration /3 localization) ; 50 Python gate tests pass; full test/build and datagen/generator contracts pass. Full GameTests:479 IDs,17 → 15 → 14 required reds. Powered cooler passes; final comparison is red for newly observed cold-iron assertion. Exact evidence and18-ID union triage are in the report; full gameplay is not all green. |

Detailed candidate evidence and remaining review boundary:
[B00 restoration report](../archive/reports/B00-FOUNDATION-RESTORATION-2026-10-03.md).
This candidate does not unlock dependent packages or establish B11/B13 acceptance.

## Current baseline correction — 2026-10-03

Current task scope and acceptance come from the [delivery plan](../plans/PROJECT-DELIVERY-2026-10-03.md)
and [claim board](../coordination/CLAIMS.md#current-delivery-board). Historical rows below retain their
stated test evidence; TESTED is not a blanket assertion that the current combined main or a complete Bxx package has passed.
The following source-tree findings at `241aecc6d05ded784e83f284af6685cfa7e27ed8` override incompatible older completion claims.
This documentation update did not run Gradle or runtime acceptance.

| Area | Current evidence / remaining work | Package |
| --- | --- | --- |
| Machine catalog and energy endpoints | 1,354 definitions remain after the prior 1,390; 36 tier definitions and eight dedicated E06 platform classes are missing. Restore generators, outputs and dispatch with evidence. | B00 recovery, then B03 full behavior |
| Machine covers and form conversion | PolicyGated handler classes and CatalogFormVocabulary are missing; actual stack conversion/matching/roundtrip still needs closure. | B00 recovery/contracts, B04 behavior |
| Materials/forms | Current tracked catalog has 452 forms and 78,682 variants; normalized starter forms are present. Missing-form premises in #365/#366 are not established. | B00 contract, consuming packages |
| Nuclear and multiblocks | 49 nuclear catalog identities do not supply reactor physics; the current explicit multiblock structures do not cover the full industrial family. | B08 / B07 |
| New G08 content | Preserve the newly merged bee/exploration content; close or explicitly adjudicate documented DungeonGT omissions and representative substitutions. | B06 / B09 |
| Public presentation | Imported H02 assets do not prove runtime model consumption; Juicer installer wiring is already present and should not be reimplemented. | B10 public assets, B02 own display |
| Whole-product acceptance | No fresh combined-version acceptance was performed by this audit. Re-establish the failure baseline, then meet the same-candidate integration/release gates. | B00 / B13 / B19 |

See the [full evidence and historical mapping](../archive/reports/PROJECT-REBASELINE-2026-10-03.md).

## Historical subsystem evidence

Statuses:

- `NOT_STARTED`
- `CORE_MODEL`
- `PLATFORM_PORT`
- `TESTED`
- `VERIFIED_AGAINST_GT6`
- `INTENTIONAL_DIFFERENCE`

| Subsystem | Status | Target milestone | Notes |
|---|---|---|---|
| P12-G02 Overworld exploration/mining continuation | `TESTED` | Phase 12 | DELIVERABLE candidate, not COMPLETE_ON_MAIN. All 31 large/99 small definitions and four-host carriers, material/plain markers and executable custom reload are covered. Remote full test/build: 1446 tests, 0 failure/error/skip (cache attribution in the report); real catalog-wide mining, normal-world marker save/unload/reload/one-shot collection, dual datagen and two independent 169-chunk exact-seed audits passed. Legacy surface-rock count 85 excludes generic material-marker payloads, which have separate natural lifecycle evidence. Final late-delta/report review and publication remain controller-owned; see P12-G02_COMPLETE_REPORT_2026-09-08.md. |
| Build / loader bootstrap | `TESTED` | M0 | T000/D035: Java 21 + Minecraft 1.21.1 + tested NeoForge minimum 21.1.230; remote `test` and `build` passed |
| Continuous integration | `PLATFORM_PORT` | M0 | T003: GitHub Actions workflow committed; equivalent Java 21 commands pass, first hosted run pending repository publication |
| Optimized modpack compatibility | `TESTED` | M0+ | D035: pinned Optimized FPS 3.1.23/NeoForge 21.1.230, verified downloads, real 24-mod graphical client load, server join and machine interactions |
| Legacy reference pinning | `TESTED` | M0 | T001: read-only submodule pinned and verified at `3703e40308c8c030763fd6297dea8b210d2a77b1` |
| License/provenance tracking | `TESTED` | M0 | T002/D074: AGPL-3.0-or-later project license, third-party notice and audited asset inventory established; upstream texts stay in the pinned reference |
| Core architecture guard | `TESTED` | M0 | T004: `verifyCoreArchitecture` is wired into `check`; normal and intentional-violation tests passed |
| Localization architecture | `TESTED` | M0 | T005: the same translatable Component resolves through `en_us`/`zh_cn`; resource-only third locale and dedicated-server startup validated |
| English catalog (`en_us`) | `TESTED` | M0→ | T005 bootstrap canonical fallback/catalog is packaged and validated |
| Simplified Chinese (`zh_cn`) | `TESTED` | M1→ | T025 keeps the complete project-original base catalog and supports pinned TeamNED terminology as a separately generated external resource pack |
| Legacy `GregTech.lang` importer | `TESTED` | M1 | T025: Java 21 parser, `.name` normalization, 25 reviewed starter mappings, pinned-input SHA verification and exhaustive deterministic report |
| Translation CI/coverage | `TESTED` | M1 | T024–T025: generated coverage plus UTF-8/parity/placeholder validation; importer tests cover duplicates, ambiguity, obsolete/unmapped/missing keys and exhaustive input classification |
| Material IDs/registries | `TESTED` | M1 | T010: namespaced IDs, strict duplicate validation and deterministic registry ordering are pure-core tested |
| Material properties / catalog | `TESTED` | M1→M6 | T011–T012/T103/T121/T127A-T127B/D070-D071: the complete catalog resolves all 1,497 live MT declarations, 160 aliases and 382 factory profiles with zero unmapped identities; 1,373 base-owned material identities participate in capability-derived forms |
| Ore/material forms | `TESTED` | M1→M6 | T013/T127B/T127G-W-F1/T127G-W-I3b/D071/D094/D102: seven starter forms remain tested; the complete catalog evaluates 452 legacy definitions into 78,655 capability-derived variants plus two reviewed worldgen call-site additions (78,657 total) over 326 active forms, never a Cartesian product |
| Material/form quantities | `TESTED` | M1 | T014: exact U-based immutable amounts/stacks, checked arithmetic and starter conversions tested without floating point |
| Platform registry adapter | `TESTED` | M1 | T020: one DeferredRegister boundary plus deterministic, collision-checked `gt6modern:<material>_<form>` naming plan |
| Material-form items | `TESTED` | M1→M6 | T021/T103/T122/T127B/T127G-W-F1/T127G-W-I3b/D071/D094/D102: 133 starter/batch direct IDs remain compatible; 326 component-backed containers expose all 78,657 reviewed variants (78,655 capability-derived plus two worldgen call-site additions), reject unsupported pairs and avoid registry expansion |
| Starter ore blocks | `TESTED` | M1→M6 | T022/T103/T110/D008/D055/D057/D058: all eight normal/deepslate Copper/Iron/Gold/Tin Blocks + BlockItems load, self-drop safely, are the active first GT6 vein identities and use host-aware colored GT6 ore masks; final loot/Fortune semantics remain deferred |
| Tags | `TESTED` | M1→M6 | T023/T103/T122/T127B-T127C/D009/D063/D071-D072: earlier common material tags remain; every complete form, standalone item and standalone block has generated semantic tags, while all 681 owned fluids belong to the complete catalog plus phase-specific liquid/gas/plasma tags |
| Datagen | `TESTED` | M1→M6 | T024/T034/T103/T110/T122-T127D: deterministic generation produces 8,244 tracked resources and 5,078-key `en_us`/`zh_cn` parity, including every complete fluid resource plus all 1,096 transport blockstates, block/item models and loot tables; reviewed-output verification is in `check` |
| Recipe model | `TESTED` | M2→M5 | T030/T034/T103/T127F-A/D012/D016/D057/D077: generalized ProcessingRecipe (multi-input/templates, fluids, chance outputs, map-typed special value, map-bound energy) with the exact four-recipe starter set pure-core tested |
| Ore-processing recipe migration | `CORE_MODEL` | M5 | P12-F02 branch candidate + T2-review repair (D133/D134): eight reviewed ore profiles deterministically expand to 364 serializable recipes (Crusher 8, Shredder 48, Sluice 64, Centrifuge 16, reviewed Bath 228), with exact amounts, ordered byproducts, chances, water/reagent fluids and stable IDs covered by core/NeoForge tests and idempotent datagen. Sluice follows the legacy `FL.waters()` water family (plain Water, Mineral Water, Distilled Water, Spectral Dew) via the same runtime family expansion as Bath, with recipe ids `sluice/<material>_<form>_<fluid>` and products identical across the family; fluid splits use legacy floor division (Hg tiny bath 111 mB, per-U72 centrifuge dose floor). Gold Crusher includes the legacy 5% Cinnabar-gem output; the legacy stone-dust prefix byproduct and its +256-tick term stay deferred to Stone-material registration (D133), and the Cinnabar-chance/wash-capability scope is recorded (D134). Shredder uses the reviewed pulver target and recipe inputs are fail-closed unique. Resolution 007 now terminally owns all 296 entries by fixed source ranges: P12-F02 MIGRATED 15, P12-F03 PARTIALLY_MIGRATED 145, P12-F08 PARTIALLY_MIGRATED 50, PHASE_13_COMPAT 85, ByProductList INTENTIONAL_DROP 1. |
| Chemistry/fluid recipe migration | `CORE_MODEL` | M5 | T127F-D/D080 (+review-fix): first fluid-domain reviewed batch (`batch-003-chem-fluids`, new `fluid-processing-recipes` kind) migrates 30 fluid-only recipes (Smelter annealing, Mixer chemistry incl. NO oxidation and the UF4 calciothermic family, SteamCracking, Centrifuge isotopes + UF6 enrichment, Drying, plus the seven Electrolyzer water-electrolysis rows expanded from the legacy L312 FL.waters family incl. L313/L318/L319) with FL.make/material-unit amount arbitration and full-catalog fluid validation in decode; T127F-D2/D081-D082 add the chemistry material/form catalog extension and `batch-004-autoclave-bauxite` (new `generalized-recipes` kind): twelve chance-bearing item+fluid Autoclave recipes migrate through `ProcessingRecipe.generalized` with verbatim mChances {10000,5000,5000}, steam/distilled-water mB amounts and EUt 0 (steam-carried energy); all 415 chem-domain T120 entries arbitrated in resolutions 008 (migrated 27+12, dynamic-handler 193, material 117, circuit-selector 35, form 5, fluid-not-in-catalog 15, item-input 10, item-symbol 1, migratable 0) pending R1/material/form/circuit batches |
| Deformation + vanilla interaction migration | `CORE_MODEL` | M5 | T127F-E/D083-D084 (+task-6 review fixes, +T127G/D087): of the 998 deformation/vanilla-domain T120 entries (resolutions 009), 15 rows now migrate — the rescued CokeOven coal/lignite/oilshale family (L775-815) moves its core-form rows into `batch-005-coke-oven` through `ProcessingRecipe.generalized` once the T127G coal-family material extension (D087: Coal/CoalCoke/Lignite/LigniteCoke/Oilshale/Asphalt + the crushed_tiny form) lands; Creosote 500/750 mB and Oil 250 mB are evaluated from MT.X.liquid U-fractions (default liquid unit U = 1000 mB), Oil resolved by legacy fluid name (EXPLICIT_CREATE, no material binding); remaining buckets: dynamic-handler 440 incl. the entire metal deformation matrix (legacy `Loader_Recipes_Handlers.java` prefix handlers, R1/D086), no-catalog-extraction 192, form-pending 155 (incl. the 24 CokeOven gem/chunkGt/billet/oreRaw/block* rows), item-symbol-pending 138 (the vanilla L682 Mortar coal row joins once Coal registers), material 37, circuit-selector 20, fluid 1, migratable 0; the vanilla furnace mirror (Listener_Furnace_Smelting dust→ingot re-adds, candidate set {copper,tin,bronze} locked by `FurnaceMirrorCandidateTest`) stays deferred because vanilla smelting INGREDIENTS cannot filter component-backed form item ids by MATERIAL_ID (input-side blocker; the result side supports components since 1.20.5 — D083 correction); the CR.* vanilla crafting rewrites are inventoried machine-readably in `migration/generated/vanilla-recipe-changes.json` (delete 82 / modify 38 / add 91) instead of a runtime rewrite, pending the datapack-era implementation batch |
| Recipe matching | `TESTED` | M2 | T031/T034/D013: indexed material/form lookup, amounts, KU/t, tag-equivalent identity and deterministic ambiguity are tested through every starter input |
| Minecraft recipe adapter | `TESTED` | M2 | T032/D014: live common-tag ItemStack inputs and canonical registered outputs bridge to core with invalid/oversize count rejection |
| Recipe serialization/reload | `TESTED` | M2 | T033/T034/D015: Codec round-trip, transactional reload and generated recipe equivalence tested; dedicated server reload count audited |
| Fluid recipe model/reload | `TESTED` | M5→M6 | T062/T127F-D/D029/D080: exact 3:1:4 molten Bronze Mixer definition plus the 30 reviewed chemistry/fluid recipes (31 total) with selector, deterministic matching, JSON/datagen and transactional reload tested against the complete T127C fluid catalog; powered fluid machines wait for EU wiring |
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
| UI component extraction gate | `TESTED` | M6 | T113/D061: two reviewed real machine screens have distinct process/energy versus source/storage needs, so no speculative component library is extracted; `check` fails and requires review when that exact inventory changes |
| Water/steam | `TESTED` | M3 | T050/D022: stable water/steam identities, exact 1 mB = 1 L units, bounded one-fluid tank, NeoForge adapter and schema-v1 save/load |
| Bronze Steam Engine | `TESTED` | M4→M5 | T051/T053/T061/D023/D025/D028: exact 200 L to 50 KU conversion/loss, rear steam, front signed KU, four-side buffered distilled-water output, rollback and schema migrations tested |
| GT6 energy vocabulary | `VERIFIED_AGAINST_GT6` | M4+ | T052/D024: Steam/KU/RU/HU/EU meanings, signs, packet fields, side rules, losses and users are pinned in ENERGY_MODEL.md without FE collapse |
| KU energy family | `TESTED` | M4 | T052/T053/D024/D025: signed push/pull packets, whole-packet capacity, 16/32/64 Crusher window, persistence and custom sided platform capability tested |
| Other GT6 energy families | `TESTED` | M4→M6 | T127D/D073: EU, RU and HU now have distinct native catalog identities, signed/size-irrelevant packet rules, whole-packet receivers, schema-1 snapshots and a custom NeoForge packet capability; concrete machine producers/consumers and world damage belong to T127E |
| Complete machine catalog | `PLATFORM_PORT` | M6 | **2026-10-03 correction:** current 1,354 is a regression from 1,390, not complete; B00 must recover the missing 36 definitions and energy dispatch. Earlier evidence follows: T127E/D075: 1,354 live machine variants across 26 behavior families are generated, registered as catalog world blocks sharing per-family BlockEntityTypes, and resolved to terminal T128 states; energy-family shells tick with conservation and overflow accounting; machine blockstates/models/loot are catalog-driven (13,661 generated resources) |
| Basic-processing shared runtime | `TESTED` | M6 | P12-E03/D129: all 247 `basic_processing` rows use one real consumer for both recipe indexes with all item/fluid inputs, fluid selector state, template presence, chance buffering, normal or parallel-duration batches, exact family-aware native energy, output blocking, 12+12 item slots, 6+9 tanks and schema-2 outer/nested persistence. All 124 loaded fluid-only rows join 26 compatible catalog machines after correcting 11 provisional D080 family bindings; recipe expansion, per-row sides/complete GUI and the P12-E10 multiplayer/chunk exit gate remain open |
| Measuring Pot fluid containers | `PLATFORM_PORT` | M6 | T127E-MEASURING-POT: the four 1000 L catalog identities (32738/32743/32744/32077) have dedicated top-port-only placed BlockEntities with a persisted adjustable 1..1000 L limit, no-loss lowering, standard held-container interaction and half-height collision; item-form state, rain/source/crop behavior, temperature/proof filters, GUI and recipes remain deferred |
| Complete fluid storage and transport | `TESTED` | M6 | P12-E07/D080/D119/D133: all 88 `fluid_tank` identities are live as dedicated modern families (40 Cell, 14 wood barrels, 1 plastic barrel, 20 metal barrels, 1 logistics barrel, endpoint 10061, 4 Measuring Pots, 4 Barometer Gas Cylinders, Porcelain Cup, Ceramic Jug and Thermos), alongside the existing pumps 16001–16004 and four real long-distance fluid-pipeline segments. Exact capacities/material proofs, complete FluidStack components, versioned placed/item persistence, attachments, tools, barrel modes/fermentation, drink effects, rain/source interaction and loaded-region route discovery are conservation-tested. Formal generation is stable, the E07 GameTest set is 50/50 GREEN, and real-client evidence covers Cell contents plus endpoint facing on all six sides. Item pipelines, full GUIs, optional-mod hooks and direct 1.7.10 save conversion remain outside this task. |
| Fluids | `TESTED` | M4→M6 | T050/T060/T127C/D022/D026/D072: 681 GT6-owned runtime fluids cover 637 liquids, 42 gases and 2 plasmas with preserved state/thermal/flow properties, 453 resolved aliases, phase tags, buckets and 152 conservation-tested fixed bottles; machine recipes/effects that consume them remain T127E-F rather than a fluid-catalog gap |
| Transport graph | `TESTED` | M4 | T080-T085/D036-D041: deterministic topology, local world/chunk lifecycle, conservation-checked fluid flow, weighted item routes and server-owned connection rendering; no whole-world or per-tick whole-network scan |
| Fluid pipes | `TESTED` | M4 | T082-T085/D038-D041: medium Bronze type, six-side family connectivity, 900 mB persisted tank, 450 mB/t per-edge flow, endpoint capabilities, anti-backflow, no-duplication tests and matching 8/16 multipart/collision geometry |
| Item pipes | `TESTED` | M5 | T084-T085/D040-D041: medium Brass family, one saved slot, weighted cached-component routing, one stack movement/s capacity, transactional endpoint insertion and matching 8/16 multipart/collision geometry; side configuration/restrictive variants remain pending |
| Other transport types | `TESTED` | M5→M6 | T127D/D073: complete generated catalog and world registration for 52 RU axles, 480 electric wires, 150 cables, 126 item pipes, 280 fluid pipes, six redstone wires, one laser wire and one logistics wire; native limits, transactional transfer reservations, proof flags, persistence and all 1,096 resource sets are tested. The existing Bronze/Brass lanes still provide the physical item/fluid routing reference; complete machine endpoint use belongs to T127E |
| Covers / side attachments | `TESTED` | M5→M6 | T090-T094/T127D/D042-D047/D073: complete 83-definition catalog covers all 51 concrete legacy Cover classes and 77 item-backed variants. Specialized first-five behavior remains, while every other sensor/controller/selector/mover/logistics/redstone/decorative definition has deterministic runtime action and fail-closed host compatibility; final art/complex GUI presentation remains T127H |
| Worldgen/ore veins | `PLATFORM_PORT` | M5→M6 | T100-T103/T127G/D048-D057/D088-D099: all 31 Overworld-class veins are active — the four T103 metal surrogates, the W-A1 coal-family/bauxite slice and the 24-entry W-A2/W-A3 balance with real legacy role materials, vanilla coal/diamond/lapis/redstone feature removal and two-run fixed-seed evidence. This is 31 active fixed entries of the 41 legacy registration points: 9 fixed entries remain for other-dimension batches and the custom-slot point remains runtime-deferred with a zero-default pure model. The complete current host-aware ore registry has 902 blocks after the reviewed gem, fluorite, stone-site, potassium-nitrate, Tiger-Eye-A and Amazonite/Opal material/carrier slices; custom slots add zero runtime blocks. |
| Worldgen/bedrock ores | `PLATFORM_PORT` | M6 | T127G/D091+D092+D100 plus T127G-MC-BEDROCK-FLOOR and T127G-MC-BEDROCK-FLOWERS: the 33-entry Overworld and 39-entry Nether catalogs preserve independent 1/N rolls, registration order, exact dimension hosts, the muffin/floor/trail plan and Nether water level 31. Planned FLOOR_LARGE/FLOOR_SMALL cells place generated-only, material-persistent, unminable/no-drop blocks while retaining later-winner semantics, and SMALL_ORE cells use the host-aware family. The 17 used FlowersA/B metadata identities preserve the 4/8/16 surface rings, clean-install host gates, `WD.easyRep` leaves and legacy 3/4 flower arbitration; the six pure-Nether NONE sentinels stay absent. Optional-mod Wastelands suppression remains Phase 13 compatibility. The separate bedrock indicator-rock lane is active (D155): the winning deposit's vein material is placed as the legacy 1-in-4 payload rock on legacy grass/ground/sand/rock contacts through the shared material-payload marker, and an uncarried material reproduces legacy `tRocks == false`. Extraction is active as of P12-G03 S4 gap 5 (D156): the Bedrock Mining Drill (legacy 17999) forms on the dense-titanium tower with the four y-1 design-3 edge midpoints, samples the nine deposit cells 2/1/0 by floor kind, refuses a non-bedrock cell, and converts 32,768 RU + 100 mB lubricant all-or-nothing into the sampled material's ore form with upward auto-output. HEX, runtime custom-slot loading/application and inactive foreign-dimension entries remain deferred; the custom-slot model is validated and empty by default. |
| Worldgen/small ores | `PLATFORM_PORT` | M6 | T127G/D092+D098+D099+D122 + T127G-MC-SMALL-ORE-ALT-HOSTS + the reviewed fluorite, stone-site, Aventurine-B, Tiger-Eye-A and Amazonite/Opal slices: the catalog surface is Overworld 96 (37 fixed, L875 nikolite and 58 registered GEN_GEMS expansions in global legacy-id order), pure Nether 3 and End 9. Dioptase and the ten fluorites use the proven common `[-59,186)` remapped band and amount 1. Exact vanilla Gravel and Sand resolve falling/shovel carriers for the 127 distinct primaries in the active vanilla-dimension `SMALL_ORE` producer union; exact Netherrack remains the reviewed 39-material set and exact End Stone the nine-material set. All 254 gravel/sand carriers have deterministic resources, ordered common tags and D092 explosion-safe self-drops. The five non-flag stone-site materials receive only selector-required stone/deepslate small carriers, not alternate hosts. Three unregistered GEN_GEMS materials remain deferred/adjudicated. Vanilla Nether Gold/Quartz/Ancient Debris and vanilla Emerald coexistence remain unchanged. |
| Worldgen/deferred-item adjudication | `PLATFORM_PORT` | M6 | The generator-derived ledger has 221 items and measures MIGRATED_NOW 77, DEFERRED-MATERIAL 6, DEFERRED-MACHINE 2, INTENTIONAL_DROP 5, DEFERRED-STRUCTURE 1 and PHASE_13_COMPAT 130. The ten fluorite flag-material rows, L239 white-fluorite site, six non-fluorite stone-site material dependencies, Dioptase's separate RANDOM_SMALL_GEM_ORE row, the Balas Ruby/Spinel, Aventurine-B, Tiger-Eye-A and Amazonite/Opal flag rows and the potassium-nitrate noDeep row are migrated; the grouped inline remainder is 79. `mc-custom-slot-templates` remains DEFERRED-MACHINE with `modelStatus=MODEL_READY`: bounded parsing and zero-default generation exist, but runtime loading, carrier adaptation and feature application do not. The optional Wastelands flower suppression remains a separate Phase 13 compatibility row; D123 retains the `center.*`/DungeonGT rulings and ancient debris remains parity-by-absence. |

| Worldgen/stone layers | `TESTED` | M6 | P12-G04/D139 implements all 123 ordered clean-install shares, 123 active inline sites and 83 site occurrences over 40 directed interfaces, with exact semantic/physical host and window identity. The 33 positively optional-mod-gated inline calls remain inactive; 14 interface directions have endpoints absent from the natural layer list and are not claimed naturally reachable. Existing 36 deep sites, noDeep, 19 biome groups and 60 random-small-gem materials remain; obsolete mushroom shore maps to Mushroom Fields. The real feature consumes directional configuration, layer-owned carriers, cobble/mossy replacement, explicit vanilla targets and the existing indicator state. 5160 carrier identities have exact normal/small tags and single self-drops. Core 635, platform 6 and actual GameTests 11 are GREEN, including all 5160 survival mining operations; independent source review passed. Full test/build is GREEN with 1464 tests and zero failures/errors/skips; two normal 169-chunk audits have equal digests with zero forbidden targets, and one untouched natural carrier passed real save/unload/reload plus single-drop survival mining. Natural observation covers 1751 of 5160 carrier IDs, separately from all-5160 constructed-carrier checks; the self-contained assembled code head also passed all 1464 tests. D139 retains modern temporary physics rather than claiming legacy PrefixBlock tier/drop parity. External PR review remains separate. See the [complete-package report](../archive/reports/P12_G04_COMPLETE_REPORT_2026-09-08.md). |
| Worldgen/fluid springs | `PLATFORM_PORT` | M6 | T127G task 9/D096 plus W-E1/D106 and W-E2: the seven Overworld registrations and the Nether lava registration retain their existing bodies, probabilities and modifier ordering. A generated-only indestructible `gt6modern:fluid_spring` BlockEntity now persists each of the eight current definitions, consumes the legacy `i -> x -> z`, `i>2`, roll-before-bedrock stream while building bodies, activates only when uncovered on the 20-tick legacy cadence, then regenerates source blocks at `1/payload` per tick in NORTH/SOUTH/WEST/EAST order. It has no FluidHandler, item or loot. W-E2 activates the seven Overworld springs' post-body indicator path with the exact 216×bound16 then 12 literal bound8 draws, six surface samples, 138..62 downward scan, 1/9 placement coin and type 1/2/3 → yellow/brown/green state mapping; the dedicated block has no BlockItem or loot. Eight foreign-dimension registrations, finite-fluid metadata branch, exact legacy art/screenshots and configuration toggles remain pending. |
| Worldgen/surface rocks | `PLATFORM_PORT` | M6 | T127G-W-F1/D094 keeps `overworld.rocks` active as `gt6modern:overworld_surface_rocks`; T127G-W-I3b/D102 adds base-Nether `nether.rocks` as `gt6modern:nether_rocks`; T127G-MC-STONE-INDICATOR-ROCKS activates only the distinct `WorldgenStoneLayers` 1/128 material-backed lane. The Nether pass locks the 50% gate, 16 attempts, logical-ceiling y127 probe, 47..246/47..126 bands, at-most-40 scan, reviewed terrain contacts and exact 24-branch table. Its one ten-state, no-BlockItem rack returns vanilla quartz/flint or existing gem/`rock_gt` plus the single reviewed Ancient Debris `ore_raw` variant; it runs before lava/small ores and is audit-tracked as decoration. The fixed-seed final/disabled-rack differential is exactly +508 rack blocks and zero for every other tracked block. Eight other-dimensional surface-rock registrations and optional-mod biomes remain deferred; the separate large-vein indicator-rock lane is active through `Gt6LargeOreVeinFeature` and the separate bedrock-ore indicator-rock lane is active as of D155 (1-in-4 payload rock per winning deposit). |
| Worldgen/decoration (trees/logs/plants/water) | `PLATFORM_PORT` | M6 | T127G task10/D097 retains the22W-G/H Overworld registrations; CW-1/D127 water-family preservation and the established Nether/pylon slices remain. P12-G06/D140 implements nine existing sapling/natural tree identities with source growth gates, species leaf lotteries/decay, existing regenerating resin/maple/rainbow holes and automatic SapBag, explicit modern Tap/portable-container transactions, nine species beams/bark/fruit and ground-log stripping. String plus eight owned berries preserve identity,128tick growth, stage/sub-progress, source core/side geometry and1–2harvest. Existing sticks regain source acquisition/geometry/material rules; Glowtus retains16CC0colors/light15 with source-water lily geometry and item roundtrip. These are implementation claims with incremental behavioral gates; ordinary-world/restart/full-package acceptance is tracked separately in G06 evidence. TC flowers, external compatibility and MajorWorldgen yields remain outside this owned slice. |
| Worldgen/ore veins and clay pits | `PLATFORM_PORT` | M5→M6 | T100-T103/T127G/D048-D057/D088-D090/D105: all 31 Overworld-class veins are active — the four T103 metal surrogates, the W-A1 coal-family/bauxite slice (D088) and the 24-entry W-A2/W-A3 balance (D089) with real legacy role materials — and the five clean-install clay pits `pit.clay.{vanilla,brown,yellow,blue,white}` are active as independent stable 1/320 current-chunk-clipped streams with the exact shared 48×48 mask and a data-driven vanilla Plains/Sunflower Plains/Meadow/Savanna candidate gate. The four colored targets use exact legacy CC0 textures, shovel blocks and their existing catalog clay-ball drops; five same-step modifier IDs lock legacy order vanilla→brown→yellow→blue→white. Clay candidate biomes are sampled from the generator without reading unloaded neighbours; Overworld activation is data-driven. Major-worldgen suppression, PFAA's optional 1/512 divider and automatic name-by-name compatibility with legacy optional-mod biome lists are intentional differences. The custom-slot registration point has a zero-default validated pure model but remains runtime-deferred; the default-F red pit and four optional-PFAA pits remain absent, while 35 small-ore (23 condition-gated + 12 other-dimension), 7 non-vanilla-dimension bedrock entries plus the HEX conditional, 35 vanilla-style ore and remaining GT6-owned world content still require migration and validation. |
| Connection-aware transport rendering | `TESTED` | M5 | T085/T092-T094/D041/D044-D047: generated centre/arm multipart models plus BlockEntity-driven attachment surfaces without a 4096-state explosion; implemented covers use exact state-specific GT6 textures, while final pipe material art remains later work |
| Complete material/form presentation | `PLATFORM_PORT` | M6 | 资产口径（owner 裁决：PR #205 为纯 H02 资产载体，呈现代码层取 main 实现）：`docs/archive/reports/data/P12-H02-ASSET-SHA256.tsv` 是**历史导入账本**，不再是当前锁——13,853 行逐文件 SHA-256、`legacy_path` 列记录 pinned 树精确大小写、全量 CC0 1.0（聚合 SHA `24B60D905BDCFB5F243806B7A6076DE2F15A8B08CEEE98F2606CB88105D8F48D`），但其中 11,490 行指向 `textures/{item,block}/material_family/<set>/<shape>`，实测 0 条存活（S3a 内容寻址已删除这些路径），因此它的哈希不再表示仓库现状。当前锁由两份生成物承担：逐产物像素锁 `docs/evidence/data/PXL-PIXEL-LOCK.tsv`（4,855 行，每条 `out` 的宽高 + D192 alpha 加权像素 SHA-256，由 `tools/pxl/PxlPixelLock.java` 生成），以及 N:1 枚举 `neoforge/src/main/resources/gt6modern/material_family_map.tsv`（11,644 行 × 5 列、无表头，把 (side, set, shape) 解析到 745 个 content-addressed artifact（`(side, artifact)` 计数；仅按文件名去重为 742），第 5 列为解析到该产物的族行数），即 11,644 → 745 的收敛（D194）。运行时消费者（item/material_family、item/legacy/standalone、tool/armor 贴图的模型接线，含 681 流体 per-fluid source sprite）属 H02 呈现批次，由 H02 载体后续批次接线；当前 PARITY 不声称 presentation 完成（此前 D152 的 "resolves ... TESTED" 完成声称已撤回，Codex 线程1）。 |
| Machine facing/state visuals | `TESTED` | M6 | T111/D059: Crusher and Bronze Steam Engine each expose four horizontal facings plus three server-derived visual states through 12 normal blockstates; six layered models use 42 exact non-logo CC0 GT6 resources. Optimized FPS screenshots and RCON prove real idle/processing/output-blocked and stopped/ready/KU-offered states |
| Necessary dynamic machine visuals | `TESTED` | M6 | T112/D060: only the Steam Engine's exact 32-band stored-KU color scale uses a custom front-core renderer and change-only standard BlockEntity tag. Five identical stopped/south blockstates at 0/6,000/12,000/18,000/23,999 KU render blue through red in the Optimized FPS client; Crusher animation stays resource driven, and no piston motion is invented because the pinned active legacy renderer does not consume its phase |
| Legacy content inventory tooling | `TESTED` | M6 | T120/T127B/D062/D068/D070-D071: comment-aware schema-2 scanner records 29,119 candidates across 13 categories, including 1,497 materials, 1,123 item candidates (with live tools/armour) and 20,139 assets; exact regeneration is part of `check` |
| Bulk material/content migration | `TESTED` | M6 | T121-T127C/P12-H02/D063-D072/D152: all material/form/fluid identities and aliases are cataloged; NeoForge registers 326 form containers, 1,397 standalone items, 119 material-form blocks, 105 standalone blocks, 681 fluids and 681 dynamically rendered buckets with exhaustive resource/state audits. H02 imports the complete catalog texture assets (presentation/runtime-model wiring deferred to later H02 batches on the pure-asset carrier); gameplay behavior outside existing carriers remains owned by its capability packages. provenance 口径：全量 B1 闭环（2026-09-11；哈希口径 2026-09-27 修正）——13,853 个新增资产逐文件 SHA-256 比对 legacy `3703e403`：IDENTICAL 13,838 / WHITESPACE_NORMALIZED_MCMETA 15 / ORIGINAL 0 / MODIFIED 0；logo/衍生品 0 命中；逐文件清单 `docs/archive/reports/data/P12-H02-ASSET-SHA256.tsv`. |
| Bulk recipe generation | `CORE_MODEL` | M6 | T123/T127F/T127H/T128/D063/D079-D085/D128: reviewed generation owns 4 Crusher, 23 chemistry/fluid, 12 generalized Autoclave, 15 CokeOven, the 99-entry Potions fluid-only sub-batch and Food L742's item-free Mixer recipe (154 generated recipes; 155 with the Bronze starter) without behavior drift. The Potion and Food work are dedicated T127H sub-batches executed under T128 source-audit coordination, not generic T128 runtime authorization from D085. D128 maps the 69 Fermenters' sole non-consuming `ST.tag(0)` discriminator to selector 0 and catalog-backed 16 HU/t; the 30 Mixers retain catalog-accepted 16 EU/t. P12-F07 expands the reviewed Handler runtime carrier from 38 to 45 rules by adding exactly seven source-unambiguous direct 1-to-Y material unpacking families while leaving selector-dependent and multi-output prefixes audit-only; this is a handler capability checkpoint, not survival or F07/F09 completion. The remaining 253 Potion entries and 303 of 304 Food entries stay deferred; 1,709 earlier call sites remain arbitrated in ledgers 007/008/009 and the rest of the dynamic-handler surface remains deferred to the rule-DSL batches (D086). |
| Progression reachability | `TESTED` | M6 | T127F-F/T127H/T128/D085-D086/D128: offline `ProgressionReachabilityChecker` computes the fixpoint closure of 155 migrated static reviewed recipes from an explicit worldgen-ore initial set: 4 reachable Crusher rows, 151 unreachable rows with per-input no-producer/unreachable-producer reasons, 5 dead ends and 0 cycles. The deterministic tracked report is part of `check`, but it does not execute P12-F02's `OreProcessingRuleCatalog` and treats all 45 reviewed Handler runtime rules (38 X-to-Y plus seven P12-F07 1-to-Y rules) as unmodeled dynamic material-set carriers. Until P12-F09 extends the analyzer, these counts describe only the static reviewed subgraph, not the current full recipe graph. Under T128 source-audit coordination, the dedicated Potions sub-batch migrates 99 of 352 sites and Food migrates L742 only; 253 Potion sites and 303 of 304 Food sites remain deferred. D085 remains an ownership ruling, not T128 runtime authorization. |
| Bulk localization workflow | `TESTED` | M6 | T124-T126/D064: deterministic catalog/diff/reconciliation/QA outputs preserve 100 human Chinese values, report no batch gaps/collisions, and document resource-pack contributions |
| Large/advanced machines | `NOT_STARTED` | M6 | subsystem batches |
| Phase 12 semantic inventory closure | `CORE_MODEL` | M6 | T128/D069-D072: deterministic ledger and fail-closed T129 task are implemented; after T127C it has 2,402 terminal, 1,290 partial and 25,427 unreviewed entries, so no Phase 12 completion claim is made |
| Phase 12 full-content exit gate | `NOT_STARTED` | M6 | T129: all GT6-owned content and progression plus applicable server, persistence and graphical validation must pass for B13 integration delivery before B14 mod compatibility work (B11 vanilla cross-version compatibility remains before B13); real multiplayer acceptance is independently tracked in MP01 for final overall/release evidence |
| EMI/JEI | `NOT_STARTED` | M6 | isolated compat |
| Jade | `NOT_STARTED` | M6 | isolated compat |
| AE2/other integrations | `NOT_STARTED` | M7 | optional integrations |
| Broad GT6 feature parity | `NOT_STARTED` | M6→M7 | T127A-T129 must close base content before Phase 13 compatibility and Phase 14 release hardening |
| P12-E05 Survival M1 Bronze 1102/1202 | `PARTIAL` | M6 | D141: coal/charcoal burning box, actual HU/water boiler, pressure/cooling/calcification/world hazards, player fuel/ignition/buckets and versioned save runtime. Focused unit and accelerated real-level chain tests supplied; final remote gates, process restart and player acceptance remain separate. Other fuels/tools/variants and reviewed visual art remain open. |
| P12-G03 extraction interaction (small-ore drops + Prospector), B01 reconstruction | `PARTIAL` | M6 | D147/D148 current updates restore supported legacy RNG/Silk/Fortune/targetCrushing selectors and five canonical vanilla gem providers. Prospector uses approved iron hammer-head + stick, 256 durability/quality 0/wear 10 and layered CC0 assets. Reconstructed candidate requires its own native/full validation, real-client visual acceptance, independent review and current-main verification; historical passes are not inherited as reconstructed-tree results. [B01 evidence and provenance](../archive/reports/B01-WORLD-RESOURCES-ACCEPTANCE-2026-10-08.md). |



### B00 fourth-review candidate (2026-10-03)

Source1527255 closes generic-form saved-alias consumers, transactional generic cover restoration and39 passive-cell blockstate rotations. Focused22 tests reproduce8 failures then pass22/22; actual datagen and full test/build pass with2,907 Java and53 Python tests after required visual-census regeneration. Two complete501-case captures have14/13 required failures; all4 new alias world cases pass twice. Exact comparisons stay red; the20-ID history retains reappearing igniter/solid-cover observations without asserting inherited immunity or repaired gameplay. [Current evidence](../archive/reports/B00-CODEX-REVIEW-ROUND4-2026-10-03.md). Candidate only, not COMPLETE_ON_MAIN.


### B04 storage/transport/control review candidate (2026-10-09)

**State: ACTIVE / WIP; candidate stage, not COMPLETE_ON_MAIN.** Runtime/native source identity is `6bc457dbc97ce0b874142aaa10c31cb39f446e8b` on draft [PR #381](https://github.com/gt6-modern/gt6-modern/pull/381). Existing package rows and public completion states are unchanged.

- The completed native gate is **636 total / 632 passed / 4 required failed, exit 1**. Only the retained normal-terrain and real cross-JVM restart prerequisites remain. Compared with 634, the two previous redstone boundary failures and two Extender failures pass, two new boundary cases pass, and there are no missing cases, required-flag changes or unexpected failures.
- Native identity is tied to actual content: the 614 candidate's 159 runtime-difference paths were checked against its remote source; the transition to 634 contains exactly the 13 published medium/Extender source changes, and the transition to 636 exactly the five published redstone/Extender-fixture changes. No generated-file transition occurred between these captures. The current capture's 19,309 source and 47,370 generated hashes are unchanged before/after the run. Documentation and generated cache files are not used to claim runtime equivalence.
- The four redstone boundary shapes validate an unloaded interval, real dependency loading, recovery and source-off clearing. The four real medium-material Welder-to-segment chains, 16 Extender cases, EU/LU physical-unload cases, actual acquisition crafting, and prior storage/panel cases pass in this candidate. Four successful material chains do not establish all 280 catalog fluid-pipe entries' survival reachability.
- **Aggregate gates:** `test build` completed successfully after the isolated, source-backed medium-pipe expected-provider correction in `ExtrusionPrefixSourceParityTest` (published at `e8817c6b054b4f26c5ec996c937b26df9a385992`). Final Java XML: 3,468 tests, no failures/errors/skips (core 1,729; migration-tools 328; NeoForge 1,408; localization-tools 3). The initial attempt executed core and stopped at one migration expectation failure. The successful resume executed migration and NeoForge, while core/localization were UP-TO-DATE: 1,736 tests ran in that successful invocation, 1,732 did not rerun there. Across initial/resume attempts, 3,465 successful tests were freshly executed and localization 3 remains cached. Python 53/53 passed. Production and generated content remain identical to native636; the sole later source difference is this four-line independent test helper, not runtime implementation.
- **Known current blockers:** The three Chest items already changed from max64 to max16 still need safe existing-modern-save compatibility; vanilla EnderChest loading can truncate old legitimate stacks. Only disposable copies of backed-up worlds should be used. MachineBlockEntity realtime compact update packets are statically known to miss their handling path, although initial chunk tags are handled. The native server tests do not establish safety or client correctness for either issue. Repairs and regression remain pending.
- **Independent review:** The historical no-major-issues review at `7d45bad490` applies only to that earlier source. This newer candidate still awaits its own independent review; no merge is authorized by these results.
- **Remaining package boundaries:** Four environment/restart prerequisites are not waived; full catalog acquisition, safe migration for the three already-reduced Chest items, 160 future pipe stack16 targets and 40 medium source-max32 targets, remaining storage families, selector/USB/Hopper and unlanded read-view integration, real network multiplayer and client visual acceptance remain open. Mass-fraction work and the additional six pipe-prefix mappings are independent candidates, not delivered decisions here. Existing mock-player tests are not substituted for real multiplayer.

Supporting stage reports: [Chest world host](../archive/reports/B04-CHEST-WORLD-STAGE-2026-10-09.md), [catalog fluids](../archive/reports/B04-CATALOG-FLUID-STAGE-2026-10-09.md), [actual acquisition](../archive/reports/B04-FLUID-ACQUISITION-STAGE-2026-10-09.md), and [medium-pipe supply](../archive/reports/B04-MEDIUM-FLUID-PIPE-SUPPLY-2026-10-09.md). These stage records retain their own source and validation boundaries.

### B04 Hopper template geometry (2026-10-09)

`PARTIAL`: the two existing Hopper/Queue templates now have source-shaped fixed bodies and six-facing outlets (UP omits the outlet), with layered existing textures. The focused 47-test gate passes, including three resource contracts and the preceding 44 Hopper tests; official datagen changes exactly the expected fourteen model/blockstate JSON files. Item parents, twelve PNGs, locale catalogs and unrelated generated resources remain byte-identical. Material color/glow parity remains open because both templates lack material metadata and an existing tint path. Native execution and client visual acceptance are not claimed.

### B04 weight sensor stage (2026-10-10)

**State: ACTIVE / WIP; validated candidate awaiting exact-head independent review, not COMPLETE_ON_MAIN.** Four existing weight-sensor identities 31010–31013 have source-based arithmetic and real inventory/small-smeltery consumers. This entry supplements the historical records above without replacing their source identities or results.

At the 2026-10-10 03:38 UTC cutoff:

- Fresh focused checks pass **31 core** and **95 NeoForge** tests, including 17 new core, 12 adapter, 10 source-helper and nine existing renderer tests. Eleven targeted development cases also pass across incremental runs; those captures remain separate from the combined gate.
- Full `test build` exits 0 with **3,821 Java tests: 3,818 fresh and three cached localization tests**, no failures/errors/skips. Totals are core 1,891, NeoForge 1,599, migration 328 and localization 3. All **53 Python tests** freshly pass.
- The complete official native report is **743 cases: 739 PASS, four required prerequisite failures, driver exit 1**. All 11 new weight cases pass, including absent-chunk and real-lamp behavior. No previous ID is removed. The sole previous-ID status change is `verifytreeproductsafteractualserverrestart`, from PASS to the same-JVM prepare/verify guard's expected refusal. The other three failures require normal terrain rather than the flat fixture; no complete-green claim is made.
- A **separate actual-restart supplement passes** after a new official `:neoforge:runWorldgenAuditServer` launch reopens the same world without running prepare: `verifytreeproductsafteractualserverrestart` produces matching method metadata, a lime marker and `G06_RESTART_VERIFIED bagResin=1 mapleCup=250 blueberry=1 repeatNoDuplicate=true`. Normal stop exits 0 and original properties are restored byte-for-byte. This does not revise the 743-case report into 740 passes; the three normal-terrain prerequisites were not freshly rerun here.
- **89,280 protected paths remain unchanged** across the full gates and restart supplement. Backup, publication and exact-head independent review remain pending; the earlier PR381 review does not certify this new stage.


Supported composition comprises legal component-backed catalog forms and existing canonical/tag/vanilla/starter identities, real coin U/9 and fixed cup/jug/thermos shell materials. General recycling/composite/tool/machine-item composition and large-crucible providers remain incomplete; catalog pipe forms do not prove every separately registered transport item's composition. Provider zero is authoritative, smeltery vessel/pending input are excluded, and unknown-composition zero is not full parity. No new UI, renderer, registry or schema is introduced. Manual client visual acceptance is waived; automated rendering, synchronization and resource regressions remain required. No real-multiplayer or whole-B04 completion is claimed.

See the [weight-sensor stage report](../archive/reports/B04-WEIGHT-SENSORS-STAGE-2026-10-10.md) for exact scope, fixed legacy references and complete evidence boundaries. `DECISIONS.md` is unchanged: this bounded stage adds no newly approved gameplay divergence.


#### B04 weight review corrections (2026-10-10)

**State: ACTIVE / WIP; validated correction candidate awaiting backup, publication and exact-head independent review.** The original weight-stage head `9d37a57809e8ffb29a10d237f820f78d00c887cb` was published on [PR #381](https://github.com/gt6-modern/gt6-modern/pull/381), and its exact-source backup completed. This updates the earlier pending-publication chronology without replacing the 03:38 evidence: 3,821 Java, 53 Python, 743 native (739 PASS / four required prerequisite failures) and the separate actual-restart PASS belong to that original head.

The candidate correction addresses [pending loot being unpacked by sampling](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4236284833) and [Dump historical-slot scans](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4236284835). Pending-loot containers return `(0, 65535)` until normal player opening. The Dump keeps existing capability/active-host gates and full stored quantities, traverses only active slots via the existing BitSet in ascending order, and stops at saturation without mutating the pool. BitSet word traversal is not a constant-time aggregate; no new cache or save schema is added.

Four Dump unit cases, two loot unit cases and three native cases (chest, barrel and real Dump source gating/full quantities) define the correction's added regression scope. Fresh focused checks pass 101 NeoForge tests; 31 core focused checks are FROM-CACHE. Full `test build` exits 0 with 3,827 Java tests (1,605 fresh NeoForge, 2,222 reused: core 1,891, migration 328 and localization three), no failures/errors/skips; Python 53 freshly passes. Complete native results are 746 / 742 PASS / the same four required prerequisite failures, driver exit 1; all three new cases pass, all 743 old IDs remain and no old status changes. The targeted three-case PASS is a separate development capture. All 89,280 protected paths, including generated content, show zero drift. The separate restart PASS is historical `9d37` evidence, not a new corrected-candidate restart run. Exact-source backup and publication of the corrected head remain pending. No full-green native, real-multiplayer, new gameplay-decision or whole-B04 completion claim is made. See the [review-correction section](../archive/reports/B04-WEIGHT-SENSORS-STAGE-2026-10-10.md#pr-381-weight-review-corrections-2026-10-10).

### B04 pipe pressure sensor stage (2026-10-10)

**State: ACTIVE / WIP; validated candidate awaiting exact-source backup, publication and independent review, not COMPLETE_ON_MAIN.** Existing sensor identities 31001 and 31023 now consume actual catalog fluid-pipe pressure providers. The 280 definitions' 1/4/9-channel long-valued stored contents and total capacity are aggregated before signed /1,000 or /1,000,000 conversion and existing sensor clamping. This is the pinned source's stored-fluid pressure contract, not physical Pa, transferred flow or a generic fluid capability.

At the **2026-10-10 05:48 UTC** evidence cutoff, focused core is **54 PASS FROM-CACHE** (earlier fresh 54 on the same candidate), NeoForge is **125 fresh PASS**, and **six official-command targeted native cases PASS** with normal process exit 0. Both families, 1/4/9 channels, mixed-fluid sum-before-divide, raw values above int range, two vertical orientations, real post dispatch, lamps and six-face input exclusion are covered. Six further cases pass: scheduled flow/read-only conservation, sensor physical unload/save/restore, removal/replacement, two source-lifecycle cases and deferred dust retry, bringing targeted coverage to **12 PASS**. These captures are not the complete native gate. The first complete combined-native capture is **758 / 753 PASS / five FAIL**, including all 12 pressure cases passing and no previous ID removed. Four failures are retained terrain/restart prerequisites; the sole old-ID regression is `smelteryopenwarmrainaddssourcescaledwateronitssixhundredtickphase`. The original smeltery test passes alone; a two-marker same-batch smeltery/solar control reproduces failures in both without pressure cases. This supports shared-weather interference, without establishing a one-way cause. A dedicated smeltery test batch with weather snapshot/restore is validated under the expanded 13-code/test-file / three-document window on main `27c4eb61dbc310d04e79cf23fb7c6a0c6510bd69`. Original test body, 650-tick timeout and water assertion stay intact; production smeltery is unchanged. The repaired two-marker control passes 2/2 in separate batches through one invocation; an earlier INVALID marker observation is retained separately, not counted as a test failure. The completed second full native run is **758 / 755 PASS / three normal-terrain prerequisite failures**. All 12 pressure cases, smeltery and solar pass; no old ID regresses against weight746. The only old-ID change is restart FAIL→PASS on the same existing world, not a fresh-world or independent-restart experiment. Initial full-run and control failures remain separate records. Full `test build` exits 0 with **3,874 Java tests PASS: 3,871 fresh** (core 1,914, NeoForge 1,629, migration 328) and three reused localization tests, no failures/errors/skips. **53 Python tests freshly pass**. **89,285 protected paths show zero drift**, including generated resources. Native driver exit 1 retains the three required terrain prerequisites; no full-green native claim is made. Keeping an adjacent sensor FULL at ticket level 33 can leave its source loaded at level 34 even with `getChunkNow` null; non-FULL accessibility is not physical block-entity teardown. The passing source tests establish continuous-sensor/non-FULL-source observation first, then physical removal of both old hosts and fresh persisted recovery after releasing both regions’ tickets. The passing dust case establishes dependency FULL-inaccessibility/recovery and EAST pending-bit consumption, not dependency chunk-object destruction.

Source lookup and explicit notifier queries use loaded chunks. Actual vanilla-dust callback dependencies have deferred six-bit retry, including unchanged-output posts. Normal host `setChanged()` retains vanilla comparator effects; neither all-layout post no-force-loading nor all comparator activity being signal-change-only is claimed. Existing ring/current-max persistence and compact synchronization are reused, with the targeted sensor physical unload/save/restore case passing.

Basic-machine/boiler/smeltery/multiblock pressure providers and the three remaining sensor kinds (Progressmeter, Geiger Counter, Tachometer) are not implemented by this stage. Runtime-family coverage is not all-280 acquisition parity. Weight head `3d3ec1bd5d641a1da663ccd7ec09a4b21d936976` has its own [clean review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6093861781) and backup; neither applies to pressure. Pressure backup, publication and exact-head independent review remain pending. No B04 completion, full-green native or real-multiplayer claim is made. See the [pressure-stage report](../archive/reports/B04-PIPE-PRESSURE-SENSORS-STAGE-2026-10-10.md). No new gameplay-divergence decision is introduced.

#### B04 pipe pressure review corrections (2026-10-10)

**State: ACTIVE / WIP correction candidate; validated with four required native prerequisites; backup, publication and exact-head review pending.** Original pressure head `1cbbbb4414ad184cef372d5d3d60a9639271534f` is published on [PR #381](https://github.com/gt6-modern/gt6-modern/pull/381). Its 758/755/3 native, 3,874 Java, 53 Python and original diagnostic/v4 history remain historical evidence. They do not certify this correction.

Two P1 review findings, [repeated graph scans](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4236646651) and [untracked unavailable direct neighbors](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4236646652), lead to a two-Java-file plus three-document correction. Direct unavailable faces become pending; lazy six-face missing-dependency/countdown state avoids repeat full scans while blocked. Dependency arrival or 100 blocked posts triggers a full topology refresh, signal changes invalidate state, and success/non-dust resolution clears it. First/full scans remain O(reachable dust), without a hard per-scan bound or benchmark claim.

Four new native tests cover direct dust, non-dust, cached frontier and shortened topology. Natural 45-tick identity/countdown observations and recovery are distinct from manual-commit white-box loops; controlled `isMoving=true` removal is not a normal player break. Fresh NeoForge125 and targeted native5/5 pass. The first direct-dust failure is retained as a fixture correction: prefill before non-FULL plus a later public-threshold change avoids pipe `setChanged()` comparator second-hop loading; production code and assertions are unchanged. Correction backup/publication and exact-head independent review remain pending. Original no-load/setChanged limitations, three terrain prerequisites and incomplete provider/B04 scope remain. See the [review-correction addendum](../archive/reports/B04-PIPE-PRESSURE-SENSORS-STAGE-2026-10-10.md#pr-381-pressure-review-corrections-2026-10-10).

The first correction full-native run is **762/757 PASS/five FAIL**, including new direct-dust waiting for east to leave FULL and four retained terrain/restart prerequisites; prior targeted5/5 does not erase that failure. A second fixture correction delays the sole production registration until east is non-FULL, retaining natural-post observations and all assertions. Comparator/chunk-cache ticket refreshing is a source-backed possibility, not a dynamically established complete cause. Supplemental class/marker observer attempts are retained as INVALID (no tests found, incomplete observation/interruption, or normal stop before terminal results), not counted as acceptance. The authoritative second full-native report is **762/758 PASS/four required FAIL**, with all **16 pressure cases passing together** and normal shutdown. The four failures are three normal-terrain prerequisites plus the same-JVM restart guard; native driver exit 1. All 758 prior IDs remain and four new IDs are added. Against the published pressure report, the old restart ID changes PASS→FAIL; the prior existing-world pass was not an independent restart experiment, and this correction does not verify a real restart. Production remains unchanged by the fixture adjustment. Full `./gradlew test build` exits 0 with **3,874 Java tests PASS**, no failures/errors/skips: **1,629 fresh NeoForge tests** and **2,245 UP-TO-DATE reused tests** (core 1,914, migration 328, localization three). **53 Python tests freshly PASS**, exit 0. All **89,286 protected paths show zero drift** across final validation, including generated resources.

### B04 Progressmeter two-provider stage (2026-10-10)

**State: ACTIVE / WIP candidate; validated stage candidate with four required native prerequisites; exact-source backup, publication and independent review pending. Not COMPLETE_ON_MAIN.** Exact Progressmeter 31018 adds one sensor identity, bringing dispatch to 19 of 21. Identity dispatch is not universal provider parity, full acquisition coverage or whole-B04 completion.

The two implemented provider families are real mass storage and all six catalog `REDSTONE_WIRE` definitions. Mass storage reads whole count/capacity, excluding fractional partial units and insertion-slot double counting, without suppressing telemetry through transfer covers. Wire reads `progressValue()` /16000, retaining fractional attenuation. Bare 27000/27050/27500 inherit the pinned insulated-base progress methods; insulated 27006/27056/27506 use them directly. The source family therefore includes both bare and insulated wire.

Progress samples every server post, separately from ordinary tick and TPS's 20-tick gate. Existing modes, ring/latest-max persistence, update tags/compact synchronization, generic panel and `~` symbol are reused. No registry, schema, locale, texture or generated-resource changes are part of this stage. Missing/removed/non-FULL-accessible and unsupported sources read `(0,0)` through loaded-chunk/existing-block-entity lookup; no generic capability or synthetic provider substitutes for missing progress support.

Pressure-correction baseline `24e6eeef076d03044bb7e78de62f261785c11b55` has its own [clean review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6095143308) and verified backup. Those facts close the earlier pressure publication/review chronology; none certifies this progress candidate. Sharing its notifier changes six private identifiers and ten pressure reflection/error-string literals, preserving the 16 pressure cases' semantics. The 100-post blocked-dependency cache is retained. First/full topology scans are still O(reachable dust), and vanilla `setChanged()` retains comparator second-hop behavior; neither a hard per-scan bound nor arbitrary-layout no-load guarantee is claimed.

**Validation cutoff: 2026-10-10 08:08 UTC.** The first focused attempt compiled successfully: core 34/34 PASS; NeoForge 154/155 PASS, with one insertion-slot fixture failure. That test incorrectly assumed a host with no level performed active automatic insertion. The isolated fixture correction now inserts through an active standalone runtime (empty slot 0, whole 3), then uses normal save/load into the real host to measure 3/capacity; real world activation remains native evidence. The failed capture is retained. The corrected helper suite passes 17/17 freshly; the other 138 first-run NeoForge passes remain applicable, not a second fresh 155-case run. The five-case native candidate adds mass-storage physical unload/save/restore/host replacement and a source non-FULL 45-tick observation/recovery to the first three cases; all five pass in the official-command targeted run, with matching method metadata and lime markers, normal stop and process exit 0. This is a targeted development capture, not the combined native gate. The full official native gate completes at 767 cases: 763 PASS and four required prerequisite failures, driver exit 1. All five new progress cases and all 16 pressure cases PASS together. Against the pressure-correction 762-case report, all old IDs remain, no old status changes, and exactly five new IDs are added. The four failures remain three normal-terrain prerequisites and the same-JVM restart guard; no full-green native or actual-restart claim is made. Full Gradle `test build` exits 0 with **3,907 Java tests PASS: 3,904 fresh** (core 1,917; NeoForge 1,659; migration 328) and three UP-TO-DATE localization tests, no failures/errors/skips. **53 Python tests freshly PASS**, exit 0. All **89,290 protected paths show zero drift**, including generated resources. The passing source case establishes continuous-sensor/non-FULL-source observation and recovery; the separate lifecycle case establishes physical removal of the old sensor/source hosts, persisted restoration and replacement. These are distinct proofs, not a claim that non-FULL alone destroys a block entity.

Spawner, remaining progress providers and forwarding remain pending; Geiger Counter 31020 and Tachometer 31019 remain undispatched. B03/B07/B08 boundaries and B00's aggregate-ledger ownership are unchanged. No real-multiplayer or all-B04 completion claim is made. See the [progress-stage report](../archive/reports/B04-PROGRESS-SENSORS-STAGE-2026-10-10.md).

### B04 electric-wire/cable Progressmeter provider stage (2026-10-10)

**State: ACTIVE / WIP candidate; validated stage candidate with three required native prerequisites; exact-source backup/publication and independent review pending. Not COMPLETE_ON_MAIN.** Existing Progressmeter 31018 gains raw packet-count/rated-bandwidth telemetry for 480 electric-wire and 150 electric-cable definitions. Identity dispatch stays 19/21. All-definition adapter coverage is not all-definition acquisition or native-world acceptance.

The single production edit reads `energyRuntime().state().packetsThisTick()` / `packetBandwidth()` after the unchanged redstone branch. It preserves current provider routing accounting, including upstream overload billing, and values above rating. This measures accounted amperes, not EU, wattage, storage or unused bandwidth. Pure source reads do not advance the clock or normalize stale epochs: a FULL-accessible but non-ticking source may retain earlier counters until its ticker or executed routing advances them. Ordinary live idle ticking clears the next epoch naturally. Missing/removed/non-FULL-accessible sources yield `(0,0)`; live accessible idle sources yield zero/rating.

Existing every-post sampling, clamps, averaging/latest maximum, modes, six-face/input exclusion and sensor persistence remain. Physical provider reconstruction clears transient traffic counters; sensor settings/ring samples persist. Native ticker-order scenarios explicitly invoke the real ticker in the same epoch; their subsequent idle reset uses ordinary natural ticking. Synchronous manual-commit mode/average scenarios are not elapsed-tick proofs. Source non-FULL observation and physical teardown/reconstruction must be reported separately. Production providers, host, post dispatcher and deferred notifier are unchanged, including the existing vanilla `setChanged()` comparator second-hop boundary.

**Evidence cutoff: 2026-10-10 08:58 UTC.** The first focused NeoForge invocation passes **166/166 fresh tests**, zero failures/errors/skips, exit 0, with no initial focused failure. After the fifth lifecycle holder is applied, separate `:neoforge:compileJava` exits 0 without rerunning the 166 tests. All seven official-command targeted native cases PASS with matching method metadata/lime markers, normal stop and exit 0. This is a development capture, not the combined native gate, and has no initial failure. The complete official native gate finishes with **774 cases: 771 PASS and three required normal-terrain prerequisite failures**, driver exit 1. All seven electric cases, five predecessor progress cases and 16 pressure cases PASS together. The 767 predecessor IDs all remain; exactly seven new IDs are added. The only old-ID status change is `verifytreeproductsafteractualserverrestart`, FAIL→PASS on the current existing world. This is not an independent-restart experiment, a restart fix, or a new restart guarantee. Failures remain `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce` and `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`; no full-green native claim is made. Full `test build` exits 0 with **3,918 Java tests PASS**, zero failures/errors/skips: **1,670 fresh NeoForge** and **2,248 UP-TO-DATE/reused** tests (core 1,917, migration 328, localization three). **53 Python tests freshly PASS**, exit 0. **89,293 protected paths show zero drift**, including generated resources. Rejected generated drafts were not applied or run and are not test failures. Generated method counts and prior results are not new acceptance evidence. Predecessor `4c66f428de3b3819b0b6817cc3c9f5414c7514d9` has its own [clean review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6095634332) and verified v6 backup; they close the prior publication chronology without certifying the electric candidate.

The current five-Java-file/three-document window is recorded by CLAIMS-only main `e8cc43237bb6f6bba7f788e4f852998d4b5aa10a`. Spawner, item/fluid/process progress and forwarding remain pending; B03/B07/B08 boundaries and B00 aggregate ownership are unchanged. No new decision, resource, registry or schema is introduced. See the [electric Progressmeter stage report](../archive/reports/B04-ELECTRIC-PROGRESS-SENSORS-STAGE-2026-10-10.md).


### B04 catalog item/fluid pipe Progressmeter provider stage (2026-10-10)

**State: ACTIVE / WIP candidate; validated stage candidate with four required native prerequisites; exact-source backup/publication and independent review pending. Not COMPLETE_ON_MAIN.** Existing Progressmeter31018 adds catalog `ITEM_PIPE` and `FLUID_PIPE` provider telemetry; identity dispatch stays19/21. Definition coverage is not all-definition acquisition/native-world acceptance.

Item reads successful current-window stack movements ×64 against capacity ×64, using the actual source ServerLevel gameTime and existing pure `remainingCapacity` query. It never resets/dirty-marks/saves a new window on a read. Existing lazy floorDiv20 budget and all routing remain; a FULL-accessible but non-ticking item source can project zero after window expiry without mutation. This intentional modern timing differs from the legacy global PRE reset, as recorded in D167.

Fluid reads committed outgoing volume against capacity × channels, excluding inbound fill, capability extraction, cauldron direct drains and final discard. Successful ordinary output/removal-flush slices count; failed/simulated/rolled-back quantities do not. Real provider tick resets only after same-time guard; duplicate-time calls retain telemetry. Fluid schema2 saves a nonnegative long counter, grounded in legacy persisted `gt.mtransfer`; schema1 migrates zero atomically. Same-time reconstruction preserves the epoch, the next distinct-time provider tick resets it, and FULL-accessible non-ticking fluid sources retain raw telemetry. Existing unsupported-media rejection stays bounded by the actual catalog-fluid report/source; no hazard/leakage parity or synthetic counter is claimed.

Existing post-only sensor sampling, modes/averaging/latest maximum, output-face/input exclusion, loaded-chunk lookup and identity checks remain. Missing/removed/non-FULL and unsupported sources yield `(0,0)`. The existing vanilla `setChanged()` comparator second-hop limitation is unchanged. No core production, registry, locale, generated-resource, sensor schema, post-dispatch or transport-algorithm change is included.

Predecessor PR381 head `bd58aedea8a7ad90232e005bc14b168a728da1ad`, tree `7be1ca216c521a8bae276c04e9874e04a0142428`, has its own [clean review](https://github.com/gt6-modern/gt6-modern/pull/381#issuecomment-6095989741) and verified Libraryv7 backup. Those close predecessor chronology and do not certify this candidate. CLAIMS-only main `7440e960de84232684bea8bc3d4143e046f65039` registers this10-Java/four-document window. B00 aggregate-ledger ownership and all earlier evidence remain unchanged.

**Evidence cutoff:2026-10-10 09:56UTC.** Initial compile/focused run exits0 with **241/241 fresh NeoForge tests PASS**, no initial focused RED. Separate official targeted captures pass8 operating, five lifecycle and one additional nine-channel case; all14 have exact metadata/lime markers and normal stop/exit0, without a targeted fixture failure. These are development captures. The complete official native gate is **788 cases:784 PASS/four required prerequisite FAIL**, driver exit1. All14 new pipe cases, seven electric, five predecessor progress and16 pressure cases PASS together. All774 predecessor IDs remain; exactly14 new IDs are added. The sole old-ID status change is `verifytreeproductsafteractualserverrestart`, PASS→FAIL at the same-JVM prerequisite guard. Its prior electric-stage existing-world PASS was not independent-restart evidence; this run establishes neither a real restart nor a new restart regression. The other three failures remain the normal-terrain tree/leaves/sticks, material-marker and natural-layer-ore prerequisites. No full-green native claim is made.

Full Gradle `test build` exits0 with **3,938 Java tests PASS**, no failures/errors/skips: **1,690 fresh NeoForge** and **2,248 UP-TO-DATE/reused** (core1,917, migration328, localization3). **53 Python tests freshly PASS**, exit0; **89,298 protected paths show zero drift**, including generated resources. Rejected generated drafts never applied or run are not test failures. Four brittle source-text-shape tests were excluded before any run, leaving eight real fluid-focused tests; their storage/persistence fixtures are not executed-flow proof. Initial memory-gate waits held launch and are not test failures.

The native item order cases explicitly invoke real tickers in controlled orders; their ordinary Post/lamp commit and naturally elapsed idle-window projection are distinct observations. Fluid long/partial/cauldron and1/4/9-channel cases use actual handlers and explicit synchronous real tickers. Post/non20 and natural idle reset have a separate real-consumer case. Two source non-FULL cases retain identities, hold45 natural zero/zero posts without UNKNOWN/FULL reload, then restore and reroute; item projects an expired window while fluid retains the raw epoch. Two physical cases separately establish actual removed old hosts,30-tick hold, fresh chunk/BE recovery of last-saved panel/ring and provider state, ordinary idle reset/reroute, replacement and inert stale handlers. Positive detached save/load shells are not the same proof as eventual physical saved state. The removal-flush case uses actual synchronous setBlock(AIR), not a normal player break. Existing sensor mode/face regressions remain; no exhaustive new-provider matrix or arbitrary-layout no-load claim is added.

Spawner/process/forwarding, named Brass/Bronze progress and B03/B07/B08 remain outside this stage. See the [pipe Progressmeter stage report](../archive/reports/B04-PIPE-PROGRESS-SENSORS-STAGE-2026-10-10.md).


### B04 pipe Progressmeter core-projection review correction (2026-10-10)

The [P1 review](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4237279810) of published pipe-stage head `70f729` requires its pure item projection in core. The three-code/test correction adds `CatalogItemPipeState.progressReading(long)`, turns the NeoForge method into a single delegation and adds `B04ItemPipeProgressProjectionTest`. Formula, long arithmetic, floorDiv20/lazy budget, pure reads, routing, saving and D167 are unchanged. This corrects the earlier stage's implementation-layer choice; its no-core-production statement applies only to that historical stage. CLAIMS-only main `0d3cbd39e6597e234979518dc6b64cba6e75e5a9` registers the correction's three-code/test plus three-document window.

**Correction evidence cutoff: 2026-10-10 10:44 UTC.** Fresh focused core **31/31** (nine new projection tests plus 22 existing state tests) and NeoForge **241/241** PASS; compilation succeeds. The new core tests cover empty/partial/full and rejected-overflow readings, old/current/future and negative/extreme-time windows, full snapshot purity and Integer.MAX_VALUE capacity scaling. All seven existing NeoForge item tests remain unchanged. The full official native rerun completes at **788 cases: 784 PASS/four required prerequisite FAIL**, driver exit 1. All 14 pipe, seven electric, five predecessor progress and 16 pressure cases PASS. Against the original pipe-stage 788-case run, IDs added/removed and status changes are all zero. The four failures remain the three normal-terrain prerequisites and same-JVM restart guard; no independent restart or full-green native claim is made. No extra targeted native rerun is claimed for this correction; the unchanged fixtures have fresh combined-gate evidence.

Full Gradle `test build` exits 0 with **3,947 Java tests PASS**, zero failures/errors/skips: **3,944 fresh** (core 1,926, NeoForge 1,690, migration 328) and three UP-TO-DATE localization tests. **53 Python tests freshly PASS**, exit 0. **89,300 protected paths show zero drift**, including generated resources. These results belong to the corrected source candidate; the original stage's results remain historical evidence. Existing seven NeoForge item tests and all native fixtures remain unchanged. Exact corrected-head backup/publication and independent re-review remain pending; previous-stage passes are not new-candidate passes. See the [report addendum](../archive/reports/B04-PIPE-PROGRESS-SENSORS-STAGE-2026-10-10.md#pr381-core-projection-review-correction-2026-10-10).


### B04 direct live-clock Progressmeter provider stage (2026-10-10)

**State: ACTIVE / WIP candidate; validated stage candidate with four required native prerequisites. Exact-source publication/backup and independent review pending. Not COMPLETE_ON_MAIN.**

Existing Progressmeter 31018 adds 36 fluid-fermentation-barrel definitions and vanilla `SpawnerBlockEntity` countdown. Sensor identity dispatch stays 19/21. The 36 comprise 14 wood, one plastic, 20 metal and one logistics barrel, with three dedicated drum identities and 33 catalog hosts. They are separate from 13 MassStorageBarrel item-storage identities; all 40 Cells remain excluded. Unit definition coverage and representative native behavior are separate evidence.

Core adds only `BarrelOperatingState.sealedTicks()` / `maximumTicks()`; the two NeoForge barrel hosts provide pure value/max projections. The live maximum is unchanged work-ceiling state, not a new formula. Genuine discovery exposes 0/max without increment; full/full precedes completion 0/0. Reads leave recipes, fluid identity/components/amount, modes, source clocks and active tap sessions unchanged. Existing world/item mode/sealed_ticks persistence stays; maximum is not persisted, so restoredN/0 is valid until genuine discovery recalculates N/max without advancing N.

The exact access-transformer entry for `BaseSpawner.spawnDelay` preserves its live int and raw `Long.MAX_VALUE` maximum, including -1 and 40000/Integer.MAX_VALUE. NBT's own short-valued `Delay` remains vanilla persistence, never the live measurement source. The existing sensor saturates raw maxima to `Integer.MAX_VALUE`. There is no configured-delay/elapsed-time conversion, positive-max normalization, scheduler or save-schema change.

Operating native fixtures exercise real loaded recipes on catalog 32070 and Bronze 32102: natural discovery 0/41, every increment through 41/41, the full tick, completion 0/0 and exact output. HIGHEST Post observes the source; the next HIGHEST Pre checks production LOWEST Post's committed reading and panel/mode/physical signal projections. No explicit provider tick or sensor commit substitutes for those observations. The spawner fixture establishes no-player pause, three natural countdown ticks with a registered FakePlayer, and pause after its removal. This is simulated-player native evidence, not human multiplayer acceptance. Separate synchronous representative/busy/live-int purity assertions do not themselves prove elapsed scheduling.

Lifecycle fixtures distinguish fresh world/item shells, actual physical chunk teardown/reconstruction, and retained identities that are only non-FULL-accessible. In the non-FULL cases, the owner chunk is FULL-only and does not normally block-tick; after the source is confirmed `getChunkNow == null`, the fixture explicitly calls `SensorPostTickEvents.register(sensor)` once before observing 45 natural Post samples. This is explicit fixture registration, not proof of natural host registration. Their runtime outcome is recorded below; fixture definitions alone are not a pass. Existing missing/removed/no-force-load lookup, ring/dirty/panel persistence, replacement guards and ordinary server-post sampling remain. Manual client visual observation is waived; automated renderer/panel/codec/resource and server synchronization checks are not waived.

**Evidence cutoff: 2026-10-10 11:44 UTC.** Initial focused core 23/23 and NeoForge 279/279 freshly PASS, no failures/errors/skips or initial focused RED. The AT change rebuilds 5,364 Minecraft source files; compilation succeeds, and each subsequently added native holder compiles. Separate operating 5/5 and lifecycle 6/6 official-command captures have matching method metadata/lime markers, normal stop and exit 0, with no targeted fixture repair. The full official native gate completes at 799 cases: 795 PASS/four required prerequisite FAIL, driver exit 1. All 11 clock cases PASS. Against the 788-case predecessor, exactly 11 IDs are added, none removed, and no old-ID status changes; the 14 pipe, seven electric, five predecessor Progressmeter and 16 pressure cases remain PASS. The four failures remain the three normal-terrain prerequisites and same-JVM restart guard; no independent restart or full-green native claim is made.

Full Gradle `test build` exits 0 with **3,968 Java tests PASS**, zero failures/errors/skips: **3,965 fresh** (core 1,940, NeoForge 1,697, migration 328) and three UP-TO-DATE/reused localization tests. **53 Python tests freshly PASS**, exit 0. **89,304 protected paths show zero drift**, including generated resources. Memory-admission waits held launch and are not test failures. Rejected generated drafts that were never applied/run are not failures. All validation JVMs exited; predecessor passes are not substituted for this candidate's evidence.

CLAIMS-only main `d87116787c45983f6277301998902c22ee836a19` registers ten code/test/config paths plus three documents. The clean predecessor is `3ec2ebffc18ae62e91fc49e9069debb1e561ce03` / tree `589ab4ee6c818802810289a841bd268f240472ce`; its 788-case gate is predecessor evidence, not a new-candidate pass. Historical document lines and B00 aggregate-ledger totals remain unchanged. No new registry, recipe, generated resource, sensor schema, runtime dispatcher, core/platform coupling or processing algorithm is introduced. D167 remains unchanged. Basic-processing's output-blocked work-unit contract, bridge/extender forwarding and B03/B07/B08 provider dependencies are outside this stage. See the [direct-clock stage report](../archive/reports/B04-CLOCK-PROGRESS-SENSORS-STAGE-2026-10-10.md).


### B04 one-hop extender/bridge Progressmeter stage (2026-10-10)

**State: ACTIVE / WIP validated stage candidate with three required normal-terrain native prerequisites; exact-source publication/backup and independent review pending. Not COMPLETE_ON_MAIN.**

Existing Progressmeter 31018 now resolves one existing extender/bridge before consuming an already-supported direct provider. Universal 30255/30755 accepts supported terminals including vanilla spawner. INV/BOTH 30000/30002/30500/30502 accepts catalog/Brass item-pipe routing only; Brass still has no progress source and reads 0/0. TANK 30001/30501 does not forward progress. The whole B04 package and all sensor forwarding are not complete; identity dispatch remains 19/21.

The platform change is limited to `ExtenderTargetResolver` and `SensorProgressMeasurements`. Sensor input is inverted to the relay access face; extender front/second and bridge opposite-side selection preserve terminal face. Existing loaded-only, live-BE-identity, removed/missing and relay/filter/paired-portal guards are reused. Original resolver item/fluid paths, private `resolve` and leaf `measureSource` stay byte-identical. No provider formulas, D167 epochs, clocks, schema, core, dispatcher, capabilities, registrations or resources change.

Eight-profile native matrices use nine real terminal representatives across seven provider families: mass storage, redstone, electric wire/cable, item pipe, fluid pipe, two barrel hosts and vanilla spawner. The matrices naturally await gameTime%20==10, then use synchronous real transfers, including two same-epoch item ticker calls for received-side settling and routing, and saved-state barrel fixtures to validate routing and read purity; they are not natural transport-scheduling evidence. Six-input/live-rotation checks distinguish targets with nonzero unequal values. Separate natural cases pass a catalog barrel through Universal Extender and a Bronze barrel through Universal Bridge, observing discovery 0/41, increments through 41/41 and completion 0/0. A third natural case rotates among mass/spawner/mass and commits length-two averaged values 3,12,16 with the latest maximum. These natural cases include ordinary-tick-before-Post separation, non20 samples, panel state, physical lamp and six-face weak/direct-signal queries.

Lifecycle fixtures distinguish actual source/relay replacement and stale host identity from retained-BE non-FULL visibility, and from independent physical chunk unload/reload with removed old source/relay/sensor and fresh instances. Source-only and relay-only absence cases explicitly register the sensor once after the missing chunk is confirmed, then require 45 natural Post samples at raw 0/0 while FULL stays 15. They do not prove ordinary ticking registration. Physical recovery retains front/second and the last-saved panel/ring, with one normal sample/dirty event after recovery. The paired-portal chain blocker uses one real portal BE plus explicit same-level A/B endpoints and real runtime pairing; it is not cross-dimension discovery or a two-portal lifecycle test.

The original straight source-only fixture was rejected by static review before execution: vanilla comparator notification could inspect a second neighbor through the solid relay. The narrowly revised corner fixture isolates the sensor resolver contract. This is not a runtime failure or a universal promise about no-force-loading from unrelated callbacks in every layout. Manual client visual review is waived; automated panel/renderer/resources/codec/synchronization regressions remain required.

**Evidence cutoff: 2026-10-10 12:50 UTC.** Focused NeoForge 306/306 freshly PASS, including 13 new unit tests. Final targeted operating 6/6 and lifecycle 6/6 PASS with official metadata/lime markers, normal stop and exit 0. Full official native capture completes **811 cases: 808 PASS / three required normal-terrain prerequisite FAIL**, driver exit 1; all 12 new IDs PASS. Against the 799-case direct-clock predecessor, exactly 12 IDs are added and none removed. The only old-ID status change is `verifytreeproductsafteractualserverrestart`, FAIL→existing-world PASS; this is not independent-process restart evidence. Existing clock 11, pipe 14, electric seven, predecessor Progressmeter five and pressure 16 cases all PASS. No full-green native claim is made.

Full Gradle `test build` exits 0 with **3,981 Java tests PASS**, zero failures/errors/skips: **1,710 fresh NeoForge** and **2,271 UP-TO-DATE/reused** (core 1,940, migration 328, localization three). **53 Python tests freshly PASS**, exit 0; **89,308 protected paths show zero drift**, including generated resources. The initial operating compile attempt failed with ten package-access errors; its same-file repair then reached one native item-fixture failure, after which the remaining five targeted cases were unrun. The corrected real attempt-epoch/two-ticker fixture subsequently passed all six operating cases. The original source-only lifecycle layout was corrected statically before execution, not after a runtime failure. These histories and precise evidence limits are retained in the stage report. Exact-source publication/backup and independent review remain pending.

CLAIMS-only main `d62df58da932ce08ca963205804a1a286a3bdd76` records the exact five-code/test plus three-document scope against clean `bb9608332b7752c363aca5a6221bcc177e788971` / tree `1d026902d334e1dba297ac2ca5dbc177f75fca52`. Historical lines and B00 aggregate totals are preserved. No new decision is added and D167 is unchanged. B02 phase/work, B03 battery/charger narrow source handoff and rotation telemetry, B07 valid controller targeting, B08 neutron data, other sensor forwarding and portal lifecycle remain open. See the [stage report](../archive/reports/B04-FORWARDED-PROGRESS-SENSORS-STAGE-2026-10-10.md).

### B04 existing sensor sources one-hop delegation stage (2026-10-10)

**State: ACTIVE / validated stage candidate with four required native prerequisites; exact-source backup/publication and independent review pending. Not COMPLETE_ON_MAIN.** Scope is the existing-source one-hop context for EU/LU flow, two pressure units, four weight units, temperature/light and five container consumers. It does not add sensor identities, complete every direct provider, or close B04. Identity dispatch remains 19/21 and B00 aggregate totals remain untouched.

Universal 30255/30755 selects a loaded terminal; INV/BOTH 30000/30002/30500/30502 transparently selects real item pipes and otherwise preserves self/context with the appropriate inventory/tank facade; TANK 30001/30501 keeps self environmental context. The five-field `Target` distinguishes a legal empty block from a rejected source. A second relay/filter/paired portal can provide its loaded environmental coordinates with its BE masked, without another lookup or provider traversal. Progressmeter's existing non-null-BE/no-chain contract remains.

Weight acceptance includes dedicated smeltery weight only through a genuinely transparent source, full-quantity sparse Dump weight, terminal pending-loot protection, correct sided/raw inventory and the adjacent half of a double chest. The six inventory-capable profiles still obey the relevant relay/source capability and cover gates. General transport/container facades are not rewritten. Existing container units/capacity formulas remain; direct/self item capability behavior is preserved, and transparent items use the existing loaded endpoint rules.

[D168](DECISIONS.md#d168--b04-environmental-sensor-loaded-measurement-boundary-2026-10-10) explicitly changes unavailable Luminometer sampling: first position or selected target unavailable means no sample, retained raw/ring/output and one normal sample after recovery without backfill. This affects the old modern direct path as well as forwarding. Loaded air/light blocks and valid masked no-chain coordinates remain measurable. Thermometer keeps existing direct skip behavior and applies it to delegated unavailability. No full legacy all-sensor Post timing claim: weight/container/environment remain normal-tick consumers, flow/pressure/progress remain Post consumers.

**Fixture boundary:** The normal-stage non-FULL fixture obtains the real MBE's private `SensorRuntime sensor` via reflection and calls its package `tick(Level, BlockPos, Direction)`, using `sampledThisTick()` to identify a committed measurement. Its 45 naturally elapsed observations exercise a controlled production measurement layer. They do not call the whole normal MBE tick: unchanged `attachments.refreshHostState` makes six neighboring `level.getSignal` queries that can load a neighbor. Independent physical unload/rebuild/recovery is separately exercised with natural block ticks. The normal loot-opening fixture uses `makeMockServerPlayerInLevel`, an `EmbeddedChannel` connection, `useWithoutItem` and `ChestMenu`; it is a simulated creative player, not survival/human multiplayer. EnderGarbage is an overworld-global pool and is never replaced or cleared for this stage; cleanup is restricted to fixture-owned UUID-tagged items.

**Evidence cutoff: 2026-10-10 14:28 UTC.** After applying the one-method MBE correction, focused-r2 is **314/314 freshly PASS** and operating-r3 **14/14 PASS**. Inventory remains **13/13 PASS** from the unchanged targeted source before the MBE fix; the subsequent complete native gate covers it again on the final combined source. Lifecycle-r3 passes its first seven cases: masking, source/relay non-FULL, both physical recoveries, direct environment recovery and replaced/self-loop identity. Its eighth portal case, executed for the first time, fails `explicit same-level paired endpoint`. The original dx=4010,dz=4972 gives squared distance **40,800,884**, beyond the existing 512² bound. Production pairing correctly rejects it. Only that fixture's remote declaration/comment changes to `f.sourcePos.east(256)`; all seven earlier methods/helpers remain byte-identical. Final lifecycle source is `7989ee1846f21f88b4656406d6dcddb918364f60e23c2b98f2464d5af73c5b40`. Portal-r4 tests only the last method and **PASSes**, normal stop/exit 0. The **35 successful selected methods are composite 14+13+7+1 evidence**, not a single 35-case capture or a freshly rerun all-eight lifecycle group.

The source-non-FULL issue was a real production route. Idle EU FULL raw 0/32→0/0 changes output 0→15, and transport's explicit vanilla six-neighbor notifier requested the north-neighbor source chunk. The one-method correction now uses existing guarded notification on change and pending retry when unchanged. Sampling/dirty/display and the helper/P1-frontier-cache bodies remain byte-identical. R3 passes the original first natural transition and complete 45-observation windows without runtime pre-seeding; that bypass proposal was rejected and never implemented. The known `setChanged` straight comparator second-hop and arbitrary callback limits remain.

Retained history: initial operating capture has ten PASS, then invalid light-fixture metadata and three NOT RUN; isolated RCON stop refused (111), collector Ctrl-C exit 130, normal stop unconfirmed, world lock subsequently released. It is not a normal-stop-zero capture. Lifecycle r1/r2 each pass the first case and fail the second, leaving six NOT RUN, despite normal stop/exit 0. R1 `sensor max 32 != 0` led to a condition-based registration/commit readiness repair; r2 `missing still non-FULL` exposed the host notifier defect. Lifecycle-r3 seven-PASS/one-FAIL history and the final single-case portal pass are both retained. Exact targeted source/receipt bindings and authorization-review retries are in the stage report.

The official complete native gate now has **846 discovered/reported unique IDs, 842 PASS / four required prerequisite FAIL**, COMPLETE present, driver and summary exit 1, no reporter errors or timeout. Discovered.tsv, XML and summary have equal 846-ID sets. **All 35 new cases PASS together in this complete capture**, independently of the earlier composite targeted history. All 811 old IDs remain and only `verifytreeproductsafteractualserverrestart` changes, prior existing-world PASS→FAIL because the current preparation/verification is in the same JVM. The three unchanged failures require normal terrain. All are retained as actual required failures; no full-green, new sensor-product failure or independent-restart completion claim follows. Earlier forwarding12/clock11/pipe14/electric7/progress5/pressure16 cases all PASS.

Full Gradle `test build` exits 0 with **3,989 Java tests PASS**, zero failures/errors/skips: **1,718 fresh NeoForge** and **2,271 UP-TO-DATE/reused** (core 1,940, migration 328, localization three). **53 Python tests freshly PASS**, exit 0. The final **89,313-path protected-source comparison has zero drift**, with generated resources stable. This is not an all-fresh Java run; no datagen rewrite is claimed. D168 remains the light decision and is not expanded by the host notification correction.

**Comparison baseline only:** the preceding stage's 811 native cases were 808 PASS / three required terrain-prerequisite FAIL, with existing-world `verifytreeproductsafteractualserverrestart` PASS. That status is not independent-process restart proof. Its 3,981 Java passes were 1,710 fresh NeoForge plus 2,271 reused (core 1,940, migration 328, localization three); Python 53 was fresh. The new gate must compare actual discovered IDs and every old-ID status, with no fixed failure-count whitelist.

CLAIMS-only main `a9825aab8ab0cca9e021c5c062f3e7b5b5724d4e` registers the original 14-path window; CLAIMS-only main `08508a6d7db11a53007f0f440d530d01a678dc74` extends it to 15 by adding only `MachineBlockEntity.commitSensorTransportPost`. The predecessor is PR381 `2a0e7ba860347b3f5c6032a9d1b5a821732be575` / tree `937889b69135339e3ef3053235fecdbb01dcfa49`. Only three ledger EOF additions and the new [stage report](../archive/reports/B04-FORWARDED-SENSOR-SOURCES-STAGE-2026-10-10.md) are included; all prior/B01 content remains. The MBE exception is solely the transport Post notification tail; no other MBE method/helper/cache/dispatcher, core, provider algorithm, schema, registration, resource or B00 ledger work is part of this window. Fluid-block container sources, Dump item count, container loot-read side effects, fluid-pipe thermal telemetry, B02 phase/work, B03/B08 source telemetry, B07 valid controller routing and portal lifecycle remain outside this stage.

Inventory interpretation is source-specific: the legal 16 U smeltery fixture legitimately truncates to zero in the super-heavy unit, while a separate real chest gives nonzero readings in all four tiers. An item-source shutter can null the capability, but a fluid-pipe transfer shutter preserves readable tank info while blocking transfer; the relay cover still gates nontransparent fallback. The stage does not generalize one source-cover policy to all families.

### B04 complete container source-consumer stage (2026-10-10)

**State: ACTIVE / validated stage candidate with four actual required native prerequisites; exact-source backup/publication and independent exact-head review pending. Not COMPLETE_ON_MAIN.**

The exact eleven-block fallback set is vanilla WATER/LAVA; registered GT river/ocean/swamp; and spring bodies `liquid_extra_heavy_oil`, `liquid_heavy_oil`, `liquid_medium_oil`, `liquid_light_oil`, `gas_natural_gas`, `watergeothermal`. A non-null fluid handler, even one with zero tanks, takes precedence. Null-handler fallback uses the already selected legal loaded block/state and maximum 0. Vanilla source Fluidometer/Bucketometer reads 1,000/1; Kilo has no vanilla fallback. River is source-only 1,000 mB; ocean/swamp give 1,000 mB even while flowing. [D169](DECISIONS.md#d169--b04-owned-spring-body-sensor-quantity-mapping-2026-10-10) chooses source-only 1,000/1/0 for the six spring bodies, explicitly differing from legacy generated metadata15 = 2,000 mB. Unknown LiquidBlocks, waterlogged blocks and fluid tags do not expand this list.

Dump measurement retains the original route facade's visibility, slot, cover and active gates while reading full pool quantities through its existing active-slot cursor. All exposed native slot limits still contribute to Itemometer maximum, including tombstones; capacity metadata remains O(savedSlots). Public display/extract behavior, pool schema and provider algorithms stay unchanged. Pure core uses raw long sums, then fluid unit division; existing SensorState performs the eventual signed-int clamp. The large 6,442,450,941 raw oracle is isolated-unit evidence only. Native fixtures must use a modest 1,043-item UUID-owned total, including one 1,000-item entry, and scoped cleanup on the real global pool.

[D170](DECISIONS.md#d170--b04-complete-container-read-only-availability-sampling-2026-10-10) specifies whole-container 0/0 before any content read when pending loot exists on either participating half or the required complete-pair partner is unavailable. This is a normal sample: ring/current maximum advance, FULL stays 15 at 0 >= 0, and average history follows the existing implementation. D168 environmental skip is unchanged. Item/Stack retain full 54-slot double-chest reads; Weight retains its adjacent 27-slot half. An opaque INV/BOTH terminal is used for identification only, with reads through the original facade; legitimate no-BE COMPOSTER is preserved.

| Acceptance area | Final evidence and proof boundary |
| --- | --- |
| Pure formulas, sum-before-divide, raw long, sparse quantity/native limits, kind rejection | Core focused 121/121 fresh PASS: 20 new + 101 existing; full build reruns core 1,960 freshly |
| Platform sources, eleven exact block identities, zero-tank precedence, Dump gates/purity, pending-loot ordering and legal no-BE facade | Repaired focused-r3 338/338 fresh PASS: 24 new + 314 existing; all platform tests rerun in full NeoForge 1,742 fresh PASS |
| Five sensors, direct/eight-profile routes, six faces/live direction, block states, Dump, single loot and COMPOSTER | Operating targeted composite 6 + 2 PASS; all eight also PASS together in final complete-native capture |
| Complete54 Item/Stack versus near27 Weight, both pending-half orders, non-FULL and removed/new-instance recovery | Lifecycle targeted 13/13 PASS and all 13 PASS again in complete native; controlled 45-tick measurement windows remain distinct from physical/natural-block-tick evidence |
| Ring/current-max/mode and real redstone consumer | Natural pending-loot average/latest-max/lamp and lifecycle sampling cases PASS; FULL 0/0 remains 15 |
| Full Java/build, Python and source/resource protection | Gradle test/build exit 0; 4,033 Java PASS = 4,030 fresh + three reused; Python 53 fresh PASS; 89,319 protected paths with zero drift and generated resources stable |
| Complete native inventory and prior-ID regression | 867 unique, 863 PASS/four actual required prerequisite FAIL, COMPLETE, driver/summary exit 1; all 21 new PASS, all 846 old IDs/statuses unchanged |
| Publication and independent review | Exact-source backup/publication and independent exact-head review pending; no stage implementation commit is presumed |

**Evidence cutoff: 2026-10-10 15:49 UTC.** The official complete native gate reports **867 unique cases: 863 PASS / four actual required prerequisite FAIL**, COMPLETE present, driver/summary exit 1. **All 21 new container cases PASS together on the final combined source in this capture**. All 846 predecessor IDs remain and every old status is unchanged; exactly 21 IDs are added. The three normal-terrain failures and same-JVM restart failure remain required failures, not a whitelist, full-green result or independent-process restart proof.

Full Gradle `test build` exits 0 with **4,033 Java tests PASS**, zero failures/errors/skips: **4,030 fresh** (core 1,960 + migration 328 + NeoForge 1,742) and **three reused UP-TO-DATE localization tests**. **53 Python tests freshly PASS**, exit 0. The final **89,319-path protected-source comparison has zero drift**, with generated resources stable. This is not an all-fresh Java run and no datagen rewrite is claimed.

Retained execution history: first NeoForge attempt passes main compilation but test compilation fails when `CountingPool` extends final `EnderGarbageItemPool`; no unit/native cases run in that attempt. Composition repair compiles, then focused-r2 executes 338 tests with 337 PASS/one frozen-registry `LiquidBlock` fixture FAIL before its unknown-source assertions. A normal test-registration-event fixture preserves those exclusions and focused-r3 passes all 338. First native operating attempt passes six cases, fails the seventh COMPOSTER assertion because `GameTestHelper.getBlockEntity` rejects a legal absent BE, and leaves the eighth NOT RUN. The one-line nullable-BE correction yields the final two PASS; first-six method/helper bodies are unchanged. Successful targeted evidence is therefore **composite 6 + 2 operating + 13 lifecycle = 21**, with normal stop/process exit 0 for each capture, not one 21-case targeted capture. The later complete native gate reruns all 21 together.

Final validation receipt `final-validation.json` SHA-256: `83a4d182c5e69148b60351fe9398cc129f583aea8e42db4d3e9e8a73d0d49839`. Publication and independent review still need to bind the exact candidate commit; predecessor clean review is not inherited.

**Comparison baseline only:** PR381 head `12660947df51e7e83a61be4a7093c48b88aa0108` has the preceding stage's complete 846-case capture (842 PASS/four actual required failures), 3,989 Java passes (1,718 fresh + 2,271 reused) and 53 fresh Python passes. The new result above comes from its own receipts and actual per-ID comparison.

CLAIMS-only main `74b6dd88f89b559042249abe6d8c03b2ca3e5558` records the exact three-production/four-test/four-document window. Three ledger changes are EOF-only under the existing B01/B04 serial shared-file protocol; all old text is retained. Resolver, Weight, MBE, transport/public facades, pool/provider algorithms, registrations/worldgen/resources and B00 ledgers are outside this change. B02 BasicProcessing phase/work, B03 energy/rotation sources, B07 valid part-to-controller targets, B08 neutron data, fluid-pipe residual heat and portal cross-world/lifecycle remain open. See the [stage report](../archive/reports/B04-CONTAINER-SENSOR-SOURCES-STAGE-2026-10-10.md) for source contracts, actual validation and remaining boundaries.

### B04 container complete-pair P2 follow-up (2026-10-10)

**State: ACTIVE / P2 repair validated within the same functional stage; exact-source backup/publication and independent exact-head re-review pending.** Published PR381 head `887fe4fde481b2d93d367160fc56965b606c6389` received [P2 review 4238282348](https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4238282348): a LEFT/RIGHT chest with a loaded incompatible partner could be measured through a near-half wrapper as 27 slots, contrary to D170 whole-container 0/0.

The sensor's non-compound branch now accepts only genuine SINGLE. Existing complete-pair, loot, original facade and loaded/identity checks remain; malformed declared pairs produce normal 0/0, including current ring/max and FULL 15 behavior. The native regression passes genuine SINGLE 27, restored complete 54 and unchanged Weight near-half controls. It uses deliberately fixed loaded malformed states via public `setBlock` flags 2/depth 0, not naturally occurring pair-break transitions. D169/D170 meanings, transport behavior, sensor 19/21 dispatch and B00 totals are unchanged.

| P2 acceptance | Actual result |
| --- | --- |
| NeoForge focused/regression | 338/338 fresh PASS, compile/test exit 0 |
| New malformed-pair native case | Official targeted PASS, metadata/lime, normal stop/process exit 0; 24 fixtures and 96 strict malformed 0/0 assertions with SINGLE/recovery/Weight controls |
| Complete native and old-ID comparison | 868 unique:864 PASS / four actual required prerequisite FAIL; COMPLETE, driver/summary exit 1; one new PASS, all 867 old IDs/statuses unchanged |
| Full Gradle test/build | Exit0; 4,033 Java PASS = 1,742 fresh NeoForge + 2,291 reused (core 1,960, migration 328, localization 3); zero failures/errors/skips |
| Python/source protection | 53 fresh PASS, exit 0; 89,320 paths, zero drift; generated resources stable |
| Publication/re-review | Exact-source backup/publication and independent exact-head re-review pending |

The old 13 lifecycle methods/helpers remain byte-identical and were not separately re-targeted for this correction; they and all original 21 container cases PASS again in the complete capture. The four unchanged required failures remain three normal-terrain prerequisites and same-JVM restart verification, not a whitelist or all-green result.

The preserved paragraphs above describe the published-stage baseline (867 native/4,033 Java with 4,030 fresh +three reused/Python 53/protected 89,319), not these new receipts. P2 `final-validation.json` SHA-256 `24dd0f09402386d0ce0c5b696ce3d3bc2ac4731a73f6576aa455336208816235` binds the two repaired source hashes and actual results. See the [same report](../archive/reports/B04-CONTAINER-SENSOR-SOURCES-STAGE-2026-10-10.md#p2-review-repair--declared-pairs-must-not-use-half-only-wrappers). No new report path, decision ID, package or battery/provider task is introduced.

### B04 battery-buffer Progressmeter source-consumer stage (2026-10-10)

**State: ACTIVE / validated stage candidate with four actual required native prerequisites; source-bound backup/publication and exact-head review pending at the evidence cutoff. Not COMPLETE_ON_MAIN.** The production change is one dedicated source leaf for all 40 existing battery-box/crystal-charger hosts. Its raw pair is machine buffer / nominal buffer maximum, not installed-cell totals or emitted lifetime energy. B00 provider/persistence behavior, resolver, core sensor math, registries and resources are unchanged. Sensor kinds remain 19/21 and B03 remains GATED.

| Acceptance area | Actual evidence and proof boundary |
| --- | --- |
| Four exact registered classes / all 40 hosts | 11 new unit cases PASS in focused and full Java; all 40 identities and independent literal-voltage maxima, empty/nonzero buffers |
| Read-only scalar contract | Operating purity case PASS: outer NBT/components, stopped/mode/covers, chunk dirty flag and simulated receiving budget unchanged; six-face source queries; capability absence additionally established by scalar-leaf inspection |
| Native source to sensor to consumer | Both EU/LU natural cases PASS: at least 42 source-oracle samples/ticks, actual receive/scan/emit, conservation, Post-only ring/dirty advancement and real lamp |
| Numerical/pipeline boundaries | Three controlled numerical cases PASS: real packet max+7, inherited reload clamp, all four top-tier raw-long families/int saturation, latest max, averaging and modes/setpoints |
| Direct and existing one-hop routes | Both controlled route cases PASS: actual eight-profile matrix, Universal EU/LU, six-face queries, live front/second rotation, no-chain and replaced/stale identity |
| Lifecycle | Six lifecycle cases PASS: three at-least-45-tick natural non-FULL windows/recovery and three separate physical save/unload/fresh-instance reconstructions; persisted source/sensor state retained |
| Regression and complete gates | 289 focused PASS; 4,044 full Java fresh PASS/build exit 0; Python 53 PASS; complete native 882/878/four, all 14 new PASS and all 868 prior statuses/messages unchanged; final protected-source/resource receipt retained |

**Evidence cutoff: 2026-10-10 19:53 UTC.** Full native is COMPLETE with driver/summary exit 1, no timeout or reporter errors; official compare exits 0 with no unexpected/changed/missing failures. Java has zero failures/errors/skips, with all four test tasks executed. Source-bound backup/publication and independent review are pending at this cutoff. The published comparison baseline is PR381 `c3fc3773f6a2c5b473172e7fb512710df126b3b1`: 868 discovered / 864 PASS / four actual required prerequisite FAIL, Java 4,033 PASS and Python 53 PASS. Baseline evidence is not current-candidate execution, and unchanged prerequisite failures cannot make the native gate all-green.

See the [stage report](../archive/reports/B04-BATTERY-PROGRESS-SENSORS-STAGE-2026-10-10.md). BasicProcessing phase/work, rotation/neutron telemetry, valid multiblock delegation, other thermal providers, portal cross-world lifecycle and whole-package multiplayer/acquisition acceptance remain outside this stage. No new decision or package is opened.

### B04 catalog fluid-pipe retained-temperature parity (2026-10-11)

**State: ACTIVE stage; not COMPLETE_ON_MAIN.** Same B04 claim,280 existing catalog fluid-pipe identities and existing Thermometer consumer. This adds no package, catalog identity, global scheduler or medium/hazard rule. D171 records the narrow timing difference and ephemeral lifetime; D167/D168 and historical B01/B04 rows remain intact.

| Bounded behavior | Current evidence |
| --- | --- |
| Retained thermal arithmetic and real metadata |16 new core +18 new NeoForge unit cases freshly PASS; all280 detached definitions and actual registered fresh-BE placements PASS with independent frozen maxima and200/40/40 channel counts |
| Positive-channel / empty observation | Native steam→cold, tin/drum hot→cold, cauldron final drain, mixed1001mB/ordinary1mB accounting,4hot-first/9hot-last PASS under real BE ticking; empty moves1K toward ambient, not a historical maximum |
| Pure reads / existing transport |100-loop native read/SIMULATE case PASS with full NBT/components/masks/dirty count; executed fill/drain and duplicate-time guard retain temperature; transfer/admission unchanged |
| Thermometer consumer | Native controlled whole-MBE tests PASS for six input faces, provider-before-lava, all eight existing relay profiles, Universal live routing, ring averaging/latest max/modes/display/output; normal cadence retained under D171 |
| Actual control chain | Native natural source→Thermometer→world redstone→player-installed1025/shutter→drum stop/resume twice PASS; real survival FakePlayer item use, consumption and installed identities, not mocked output |
| Unavailable / removed / replaced | Four native lifecycle cases PASS, each with45 distinct gameTime observations and actual sampling-layer calls; non-FULL, removed-in-map, missing required BE, recovery and stale identity; D168 state retention. This is not whole-MBE neighbour-redstone no-load proof |
| Physical lifetime | Same-JVM real save/unload/newLevelChunk/newBE PASS with contents/components/masks/nonzero450mBprogress/epoch/covers/panel/relay persistence; immediate293 then next legal505/actual250mBtransfer. Isolated reconstructed sameepoch guard is separately tested, not a process restart |
| Complete gates / history |21/21 targeted PASS in one run, normalstop/exit0; 903 discovered /899 PASS /four unchanged actual required prerequisite FAIL; all21 new cases PASS, official compare exit0 with all882 prior IDs/statuses retained and no changed, unexpected or missing failures. Earlier unchanged7-file implementation: all-fresh4078 Java PASS/buildexit0 and53 Python PASS. Current34 focused fresh PASS and both nativeholders compile; exact execution/tree bindings retained |

See the [stage report](../archive/reports/B04-FLUID-PIPE-THERMAL-STAGE-2026-10-11.md). Other thermal providers, thermal hazards, BasicProcessing progress, rotation/neutron telemetry, valid multiblock delegation and whole-package multiplayer/acquisition acceptance remain outside this stage. Manual client visual was waived by the user; automated native acceptance was retained.


---

## B04 Portal Cross-World Stage (2026-10-11)

**B04 remains ACTIVE; this is a functional stage, not package closure.** Legacy references are pinned to `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`; abbreviated paths are relative to `src/main/java/`.

| Area | Legacy reference | Modern implementation | Classification | Status |
| --- | --- | --- | --- | --- |
| Pending redstone / comparator override | `MultiTileEntityMiniPortal` `disableThisPortal` (213-225) / sampling (170-181) | core `PortalRedstoneRelay.stageFreshZero()` overwrites pending only; unregister calls it via partner relay; receiver current stays until next commit | KEEP_LOGIC | Targeted PASS retained |
| Max latch and debounce | `onTickStart` (111-165), sampling (170-181), D151 | normal max latch and 20-hold / 21st-clear debounce preserved | KEEP_LOGIC | Targeted PASS retained |
| Six-face media relay | inventory (355-463), delegate/extender (328-335) for energy, drain/fill/tank (469-514) | dynamic per-side item / fluid / native-energy facade validates own live FULL chunk/BE plus registered identity and current directed remote endpoint per operation | REWRITE_PLATFORM | Targeted PASS retained |
| Delegated native energy | delegate/extender (328-335) | modern delegated native-energy capability contract | TRANSLATE_MODEL | Targeted PASS retained |
| Directed remote endpoint | Nether side lists (inspected only; 128m/x8 not used) | opposite neighbor resolved via `getChunkNow` and known state / BE capability query; no forced load, buffering, retained remote handler/world or reciprocity requirement | REWRITE_PLATFORM | Targeted PASS retained |
| Late cover installation | existing cover fixtures / filters | one source-side `PolicyGated` wrapper per item/fluid side preserves late real cover installation; target public handler keeps target policy; existing MBE public wrappers unchanged | KEEP_LOGIC | Targeted PASS retained |
| Null-cache recovery | lifecycle transitions | null mask records only slots whose entrance returned null; pair change or official weak-listener dirty events recheck; first null-to-available clears mask before one invalidation | TRANSLATE_MODEL | Targeted PASS retained |
| Watcher lifecycle | `onChunkUnload` / `validate` / `invalidate` | per-pair watcher detached / invalidated on rebind, unpair or remove; no portal-center broadcast, no every-tick 18-way scan | REWRITE_PLATFORM | Targeted PASS retained |
| Source / partner chunk lifecycle | adjacency / unloaded boundary (210-225, 288-292) | physical save/unload asserts old BE removed, non-FULL 45 natural ticks, no forced/query loads, different `LevelChunk` / new BE / new node on load or pair; same-JVM only | TRANSLATE_MODEL | Targeted PASS retained (same-JVM) |
| Adjacent non-FULL query boundary | adjacency observation (210-225) | independent adjacent Chest case uses FULL-but-not-block-ticking remote portal, 45 natural source/gameTime ticks, no UNKNOWN ticket, no transfers, no full 27-slot snapshot change; explicit reload restores same held view | TRANSLATE_MODEL | Targeted PASS retained (bounded case) |
| Held receiver item view | inventory view (355-463) | held view tracks late source and target filters; receiver 2→4→6 across two natural stop/resume cycles | KEEP_LOGIC | Targeted PASS retained |
| Catalog identities | modern channel model (D149) | nineteen registered catalog identities/channels checked exactly as metadata | KEEP_LOGIC | Targeted PASS retained (metadata only) |
| Directed channel live case | modern channel model (D149) | real third portal A1→B while B→A0; remove A0 then B→A1 naturally; different channel C stays isolated | KEEP_LOGIC | Targeted PASS retained |
| Twilight search | `findTargetPortal` / `addThisPortalToLists` (66-112) | 512m distance / tie-break oracles retained in existing core suite | KEEP_LOGIC | Existing oracles retained |

### Boundaries
- Nineteen registered catalog identities/channels are metadata only; representative real survival FakePlayer / diamond activation does not prove 19 survival acquisition paths.
- The independent adjacent endpoint non-FULL case isolates the capability query using a FULL-but-not-block-ticking remote portal, not a whole normally-ticking BE no-force guarantee.
- Physical source and partner save/unload tests are same-JVM; independent-process restart is not claimed.
- The old two-portal cover fixtures remain controlled same-level tests, distinct from the new actual Overworld / Nether tests.
- Relative [stage report](../archive/reports/B04-PORTAL-CROSS-WORLD-STAGE-2026-10-11.md).

Validation: fresh full `test build` passed 4,047 Java tests (no failures/errors/skips); Python gate tests passed 53. The final original-configuration fresh-world native capture completed 896 cases: 892 PASS and the same four REQUIRED prerequisite failures as the real 882/878/4 main baseline; official compare exited 0 with 14 added passing portal cases and no new/missing/changed failures. Native capture exit 1 is retained because those four failures are real. The first complete 896/888/8 capture and its compare exit 1, followed by the four unchanged old unload cases passing in isolation, remain retained evidence; see the stage report for the full sequence.

## B04 Filter block stage30256–30259 (2026-10-11)

| Surface | Candidate behavior | Evidence boundary |
| --- | --- | --- |
| Four real profiles | item-only, fluid-only, both, prefix-item plus unrestricted own fluid predicate | Exact four registrations; excludes every other STORAGE_ITEM |
| Matching | copied ghosts, exact/metadata/wildcard carriers, whitelist/blacklist, real contained-fluid/ambient phase and prefix selection | D172 finite reviewed providers; unsupported aliases are pending |
| Transport |36direction pairs, null-side semantics, primary bypass, current ordinary chest/drum/pipe endpoints, covers and no-chain rejection | Dedicated facade/current-loaded checks; no target cache or forced ticket |
| Menu/tools | actual all-face opening, authoritative phantom handling for every click type, source tool work and two actor snapshots | In-process actors/ordinary packet handler, not external network clients |
| Persistence | staged schema1 world save, drop/place configuration, fresh/reset recipes, stale facade rejection and chunk reconstruction | Same-JVM reconstruction, independent restart not claimed |
| Acquisition |15source recipes, blank/item/fluid covers, actual electrum medium item/galvanized medium fluid pipes, actual Welder/Bath products | Materials, energy and usable tools are supplied fixture inputs; no B02 cylinder manufacturing claim |
| Presentation | pinned GUI art; world-only dynamic primary/secondary face model with source tint/overlays/reload cache | Automatic resources/face tests required; manual visual user-waived |

Status: fresh4,208Java tests passed across the initial/continued same-source runs; final build,53Python QA tests, second datagen (47,504resources plus37cache entries unchanged), and93JAR entry checks passed. Main relevant baseline21/21 and candidate21/21 passed. New native coverage is25PASS as23+1+1split evidence, with all earlier failures/INVALIDs retained. The single original1,800second/default60second full attempt discovered954IDs but lost its execution session without official XML/COMPLETE/summary or verified termination, so it isINVALID; no automatic second full run. The earlier actual main929baseline is alsoINVALID: official comparison isBLOCKED, with no no-regression claim. Full B04 acceptance and independent review remain open. See the [stage report](../archive/reports/B04-FILTER-BLOCKS-STAGE-2026-10-11.md) for exact boundaries and recovery evidence.


## B04 Long Distance Item Pipeline 10060 — 2026-10-11 stage candidate

| Scope | Implementation / evidence boundary |
| --- | --- |
| Remote insertion | Dedicated six-way10060, unique existing item/meta0 segment, one-segment validity, all source access sides, proper downstream sided inventory, full components/copy ownership/exact remainder and permanently empty extraction. |
| Covers and control | Source-side filter/shutter and controller1005, live held facade policy, source stop retaining claim; receiver stop/own cover deliberately do not add a second incoming gate. |
| Graph and lifecycle | Item/fluid share only the long-distance graph and loaded lifecycle. Distinct segment/media identity, deterministic BFS, cached receiver outbound reuse, current host/output validation and unloaded frontier recovery. |
| Persistence and player tools | Versioned stop/hint/covers, cover-only portable state, source tool costs/placement/noGUI, existing generic10060 save identity migration. Hints never authorize persisted sender claims. |
| Acquisition and presentation | Exact three new recipes, inherited38625102/tool bridge, natural-duration real processing/crafting/placement/consumer, existing seven source textures, Platinum-only10060 tint and preserved fluid tungsten namespace. |
| Validation | In progress. Pristine933d baseline194Java and21fluid native PASS. Current candidate243affected Java PASS across r1/r2 (144core fresh r1,99platform fresh r2),53Python PASS; two actual datagens, second47,545files unchanged. First candidate r1 retained2 fixture failures corrected to canonical tungstensteel; no assertion weakened. All51unique new/affected native cases PASS across48initial unaffected cases and3repaired cases; first failures remain retained. Added real RollBender map regression7/7PASS. The first complete4261fresh Java run has only2outdated Chest fixture failures; its precise16-test adaptation passes. Normal test/build continuation PASS:4262currentJava,1919NeoForgefresh plus2343same-stage first-run tests with490byte-identical XML;0failures/errors/skips. Both fresh JARs pass137entry checks. Original-configuration full984native is INVALID after1800s:child-9/driver2,unchangedsource,noCOMPLETE/XML/per-IDresults. No aggregate or no-regression claim; no second full attempt. |
| Open aggregate gates | Independent-process restart PASS with two normal saved/exit0 launches, exact stopped/cover/hint/inventory restoration and real hopper transfer after resume. ExternalTCP-client evidence remains absent. Formal full-suite comparison cannot reuse earlier954/929 INVALID attempts as a valid denominator. B04 is ACTIVE, not COMPLETE_ON_MAIN. |

This appendix does not overwrite the earlier E07 fluid-delivery entry or other package histories. D173 records the intentional loaded-only and modern representation boundary.

## B04 Storage Inserter32751 stage (2026-10-11)

Scope: the existing exact `MultiTileEntityStorageInserter` / legacy ID 32751, its source recipe, actual server-click consumer and lifecycle. B04 stays ACTIVE. This appendix distinguishes this stage's formally passing cases from the full suite's eight retained failures and unresolved comparison. **A valid capture is not an all-green suite.** Legacy is pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`.

| Contract | Candidate implementation / evidence | Execution status |
| --- | --- | --- |
| Source actor authority | Exact catalog identity, ordinary `ServerPlayer`, explicit FakePlayer denial, source same-world/live/FULL/proximity/build/permission gates; consume client prediction and offhand without transfer | r3 targeted server/hand authority PASS; r4 targeted rerun PASS; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Traversal and geometry | Clicked face seeds all six directions; predecremented Y has at most seven probes; rays visit offsets 0..49 in +X,-X,+Z,-Z order, including four repeated center visits; heights 1..7 and N,S,W,E; independent ray stop; explicit slab/stair floors and carpet passage | Focused checks PASS; r3 six-face/neighbor-order/corridor cases PASS, height-7 case FAIL on fixture roof. r4 skyAccess fixture fix compiled and height-7 rerun PASS; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Priority and inventory | Existing filter identity, including retained-zero identity, receives before encounter-ordered deferred empty stores. Duplicate visits retained. Selected nonempty main hand is hand-only; empty main hand scans slots 9..35, never other hotbar/armor/offhand slots | Focused checks and r3 targeted filtered/deferred order, retained-zero identity and inventory cases PASS; r4 targeted rerun PASS; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Automatic exclusions and max1 | Exact form `AMMO_ALIKE`, fire charge and approved modern arrow/torch families. Redstone torch remains eligible. Max-stack-size-1 cannot automatically initialize an empty filter, can fill an existing compatible filter, and remains manually insertable; each slot reevaluates current filter state | Focused checks and r3 targeted exclusion/manual/max1 cases PASS; r4 targeted rerun PASS; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Storage semantics and conservation | Reuse existing front handler, complete components, exact accepted remainder, capacity, sealed mode, conversion/partial units and overflow destination. Repeated clicks and two plain server players serially conserve total quantity | Focused checks and r3 native components/capacity/material-partial/overflow/two-player serial cases PASS; r4 targeted rerun PASS; no network concurrency claim; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Modern target authority | Front filter/shutter policy and target-position permission are retained; remote target is not limited by source-player proximity. Real WorldBorder target-only denial candidate preserves player/target components, count and partial units before restored permission admits transfer | Focused checks and r3 target-front gates/real WorldBorder permission cases PASS; r4 targeted rerun PASS; [named decision](DECISIONS.md#b04-storage-inserter32751--interaction-boundaries-2026-10-11); corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Inserter covers | Deny new covers on all faces; held cover items can be manually deposited on uncovered faces; preserve old saved covers and their manual configuration/removal priority | Focused six-face denial and r3 held-cover deposit/saved-cover removal PASS; r4 targeted rerun PASS; no legacy auto-ejection claim; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Unavailable/stale lifecycle | Own scanner uses loaded chunks, no retained cross-click target queue. Native candidates observe non-FULL source/target for at least 45 natural ticks; physical save/unload checks removed old BEs and new chunk/new BE identities, exact saved components/count/filter/mode/partial state, stale-handler denial and fresh-click recovery | r3 target non-FULL/physical reload and source non-FULL/recovery PASS. Consumed-target case FAIL because another legal upper store accepted items; r4 isolates that store and preserves saved-state checks. All three r4 lifecycle cases PASS; same-JVM only; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Source-shaped crafting | Unmirrored `PhP / SDE / PwP`; four native ANY.Steel quadruple pipes (currently Steel 26145), ANY.Sapphire/Diamond/Emerald ordinary gems, hardhammer/wrench with 400/800 raw wear; real serializer, source provenance and survival `CraftingMenu` transaction | 10 focused cases, double datagen and r3 actual survival CraftingMenu transaction PASS; r4 targeted rerun PASS; corresponding Inserter case(s) also PASS in the formal 950-case capture |
| Steel manufacturing through use | Four real Welder 20333 machines, each with four unchanged 576-tick selector-3/LU16 cycles: supplied 48 curved plates → 16 Steel medium 26142 → four quadruple 26145 → one 32751 → actual placement/deposit | r3 targeted natural four-Welder production, packing/crafting, placement and deposit PASS; r4 targeted rerun PASS. Supplied energy/gems/stateful tools, not full survival acquisition; corresponding Inserter case(s) also PASS in the formal 950-case capture |

Applied r3 compilation and all 32 focused unit cases PASS (7 core, 15 interaction, 10 recipe), with zero failures/errors/skips. The r3 targeted native run actually completed 21 grouped cases (18 main, 3 lifecycle): **19 PASS / 2 FAIL**, with exact metadata/official markers and successful cleanup/server exit 0. Both failures are retained. r4 changes only the two native fixtures: `skyAccess=true` removes the harness roof from the height-7 case; a sealed, empty, save-checked upper store isolates the consumed-target case. Production/recipe code is unchanged. r4 compile PASS in 29 seconds, exit 0; its same-21-case targeted rerun **PASS, 21/21**, with all exact metadata/official lime markers, cleanup true, stop sent and server exit 0. The disclosed temporary 180-second watchdog, original heaps/case timeouts and `full_gate=false` remain explicit; this is targeted evidence, not the official full gate. Official double datagen PASS: exactly one new 6,085-byte recipe, all 47,489 old resources unchanged, then all 47,490 files identical with zero written. Python gate regression PASS, 53 tests. Official discovery now records exactly 950 unique cases, including all 21 new cases; all 21 pass formally. Static review found no definite production defect; r2 added the target-permission coverage and r3 added exact partial-unit preservation. The static review and edits themselves are not native execution evidence.

Official full native capture is **COMPLETE and valid: 950 tests, 942 PASS / 8 required FAIL**, zero optional failures/skips, 1,156.825 seconds, child/capture exit 1; COMPLETE/XML are present and summary errors are empty. All 21 Inserter cases and the six previously isolated light/unload/clock cases PASS in this full run. The eight failures are six terrain/seed/restart prerequisites plus two existing cases: `crosschunkdoublechestpartnerunloadrejectsextenderfacade` (host MachineBlockEntity not rebuilt yet) and `realchunkunloadrebuildscatalogcomponentandpreservesstacks` (sequence timeout). The two causes remain unproved; they are not classified as prerequisites or flakes, and no no-regression claim is made. The unchanged-r4-source two-case isolation **PASS, 2/2**, with exact metadata/official lime markers, cleanup true, stop sent and server exit 0; evidence is `validation/targeted-two-full-failures-r4-watchdog180-r1/targeted-result.json`. Its temporary watchdog is 180,000 ms, case timeouts/heaps are unchanged and `full_gate=false`. The full-suite/isolated difference remains unexplained; this result does not alter the official 942/8 outcome. The original 929-ID baseline remains INVALID, so official comparison is **BLOCKED and not executed**. No comparison exit 0 or failure allowlist is inferred, and the full run will not be repeated.

Full `test build --rerun-tasks` **PASS**: 4,152 Java tests (core 1,995; NeoForge 1,826; migration 328; localization 3), zero failures/errors/skips; four fresh test tasks and all 56 tasks executed in 30m44s, exit 0. Validated source verification covers 67,633 modern entries at `13c200071e3155139691a39828eac7fc8e98e704`, plus 21,743 legacy blobs/modes, zero errors and fsck 0. Preserve the original baseline INVALID (929 discovered, zero official results, 12 log-observed failures), both zero-test startup INVALID attempts and all targeted histories in the [stage report](../archive/reports/B04-STORAGE-INSERTER-STAGE-2026-10-11.md). B02 tool manufacture, natural gem prehistory, independent-process restart and connected network multiplayer remain outside this proof. Final result binding, backup/publication and independent review remain open; no ready/no-regression or whole-B04 completion claim is made.


### B04 Ender Garbage Bin and dual-media recovery candidate (2026-10-12)

**Status:** Draft implementation with source-bound validation described below and in the stage report. The earlier item-only recovery and unrelated package results remain historical records. B04 completion, full-suite comparison and real TCP gameplay are not claimed.

Candidate scope under test:
- Bin32709 source timing/redstone, nine recoverable GUI slots, insert-only automation, exact acceptance/component identity, blacklist/saturation clearing, ordinary destruction versus source explosion recovery, unload/removal/old-facade boundaries and preserved inactive legacy covers.
- Save-owned schema-1 fluid pool with complete components, long saturation/void-excess, pure simulation, ordered typed/amount drain, exact funnel/tap/nozzle rollback and reentrancy exclusion; independent Dump32710 item/fluid output and Bin-loop rejection.
- Real `source_crafting` OOO/OXO/PPP acquisition, canonical vanilla Eye only, real supported Iron-family plates, source shape/layer resources, stack16/harvest0, bilingual tooltips and native 3×3 menu/Screen. Ordinary clicks, shift moves, stale/repeated requests, distance, disconnect/cursor recovery and two-player competition require their own evidence.

**Untouched-main baseline only:** Base `fe9eccced89a2f9b3c6e9aa94e74335c7d676ab7`, tree `797773442234df73c48c58150fcb2355da8327de`, completed 85 focused Java tests (5 core + 80 NeoForge; zero failures/errors/skips). A separate official-command targeted development run passed 21 existing item-recovery and tap/funnel/nozzle/metal-drum native cases, cleaned its forced region, and stopped with process exit0. Its receipt explicitly marks `full_gate=false`; the 180000ms startup watchdog was specific to that targeted baseline, not the unchanged formal full-gate configuration. The first native preflight failure is retained. Neither baseline contains this candidate's source changes.

**Executed:** 4156 Java tests across fresh executions, successful aggregate test/build (including a final fixture-version1832-test NeoForge rerun),53 Python tests, two official datagen passes with47529 stable payloads, and92 packaged-entry/7 pinned-PNG checks. Targeted native first37/38 preserved a real fixture-readiness failure; after waiting for an actual natural host tick before redstone release, the single case and full38/38 passed with the original timing/conservation assertions. This covers source survival crafting/place/automation, menu requests/disconnect and physical item/fluid host unloading; it is not TCP-client acceptance.

**Separate processes and final registration binding:** default60000ms and development180000ms restart startup attempts were INVALID before tests. Three normally saved/stopped JVMs passed in the explicitly diagnostic300000ms lane, conserving52 items and5000mB with110 extra no-duplication ticks, plus independent fresh-save simulation. The full runner had exposed three wrongly unconditional restart helpers; their registration alone is now opt-in via `gt6modern.enderGarbageRestartTests=true`, with original bodies/timeouts unchanged. Final-source three-process replay passed. Missing/false property registers0 and true registers3; real default discovery changes949→946 by exactly these three IDs. Earlier4156 Java and38 native evidence precedes this registration-only change; final compile/package, default-discovery contract and three-process replay are the new-source evidence.

**Still required:** independent review, real two-client TCP gameplay, and a complete original-configuration full gate with a valid same-ID main comparison. Both original main and pre-registration-repair candidate full captures are INVALID after1800seconds, without COMPLETE/XML; comparison remains BLOCKED. The candidate's wrongly included restart helpers produced new failures and are not counted as old environmental failures. The repaired-source discovery-only run is not a full pass, and no repaired-source full Java/full native rerun is claimed. See the [stage report](../archive/reports/B04-ENDER-GARBAGE-BIN-STAGE-2026-10-12.md) for exact boundaries.

The three new tooltip keys have canonical/Chinese language and coverage output plus the approved reviewed-localization generator's dependent counters/digest, generated twice through the official entry points. This is not permission to edit unrelated completion/accounting ledgers. See [source mapping](LEGACY_MAPPING.md#b04-ender-garbage-bin32709-and-dual-media-dump32710-candidate-2026-10-12) and [decisions](DECISIONS.md#b04-ender-garbage-bin-and-dual-media-pool-boundaries-2026-10-12).

## B04 six vanilla wood bookshelves candidate (2026-10-12)

Exactly legacy7000–7005: source same-wood six-plank crafting, real tool remainders,28×1 double-faced no-GUI interaction, sided automation, source-normal/enchanted weights, six-face weak redstone, cover geometry, dynamic source displays and versioned persistence. Existing Oak registry/save/max-stack64 is preserved; five new identities use source max-stack16. Tier12 has a separately documented logo-free texture substitution.

Current candidate evidence: official catalog/datagen generation (47,536 payloads, repeat byte-identical), focused84 PASS plus37 full-gate-fix focused PASS,14 exact-bound native cases PASS, three distinct-process restart phases PASS and a final magnifier native regression PASS. Aggregate test/build exited0 with4366 effective tests:1995 fresh NeoForge in the final run,2371 reused successful core/migration/localization results (localization3 originally FROM-CACHE). The initial six full-suite failures and the0-case invalid driver attempt are retained in the stage report. Independent static review is complete. The later combined formal full result is recorded below:1046 complete results with all14 Bookshelf cases PASS and6 required prerequisite failures. True two-client TCP acceptance remains outstanding. See [stage report](../archive/reports/B04-VANILLA-BOOKSHELVES-2026-10-12.md).

B09 dungeon markers/chest27 adaptation and other wood/metal templates remain independent. This candidate does not close the B04 delivery package.

## B04 six vanilla Bottle Crates — candidate (2026-10-12)

Only8700–8705 (Oak keeps8700229), fixed source3703e403. B04 remains ACTIVE. Current status is **integrated official double generation, compilation,122focused Java tests,16targeted native cases,2distinct-process restart phases and complete Java test/build PASS**. The stack includes Bookshelf PR406 and its own six shared-seam native regressions; isolated Bookshelf evidence is not attributed to this candidate.

| Contract | Candidate evidence | Execution status |
| --- | --- | --- |
| Six identities, species and source acquisition | Pinned generator, six recipes, actual CraftingMenu/tool-wear/container-remainder native case; registered B02 inputs supplied | Official double generation, focused Java and native acquisition PASS |
| Nine world cells and full-stack ownership | Core geometry tests, copied ItemStack runtime, four-facing native clicks, full-inventory/two-player cases | Focused Java and targeted native PASS |
| Item automation and lifecycle | All sides, real hopper→pipe→crate→hopper, stale capability, physical chunk eviction/reload | Targeted native PASS |
| Portable contents | Schema/components tests, one ordinary carrier drop, malformed/stacked refusal, native BlockItem restore | Focused Java and targeted native PASS |
| Old Oak cover compatibility | Recovery-only saved state, publicly empty policy/visuals, native resave/tick/break-once case | Targeted native PASS |
| Shapes/fire/tools | Distinct collision/selection, no sturdy face, fire150, source wrench work/horizontal target assertions | Targeted native PASS |
| Separate process restart | Explicit property-only prepare/verify helpers and two-process normal save/stop driver; not in default discovery | Two distinct processes PASS;63 restored slots, normal save/stop/exit0 |
| Presentation/localization | Nine frame parts, three CC0 sprites, existing renderer dispatch, six bilingual names and tooltip, asset/ownership/visual manifest gates | Official double generation and asset/translation/state/manifest focused gates PASS; client execution pending |

Independent read-only review found and verified fixes for duplicate methods, missing fire behavior, support-face leakage and old-cover loss/active-policy leakage. It ran no JVM and does not replace runtime gates. Full default GameTests are coordinated for the combined Bookshelf/Bottle Crate tree, separately from this stage's targeted native/restart/Java build evidence. See [report](../archive/reports/B04-VANILLA-BOTTLE-CRATES-2026-10-12.md).

Integrated source25c6e5a/treefb328f46 binds the122focused/16native results. Restart-only fix0c0cd6b0/tree0321e177 waits for actual far-chunk entity readiness; its2-process replay PASS. The retained r1 failure was an immediate hidden-section entity query: its persisted world contains the intact single portable crate and all9 slot components. Production code and conservation assertions were unchanged. The 1388 unrelated baseline catalog rows remain byte-identical under the explicit12-ID exclusion.

Full unfiltered test/build binds72903920/treeaa642414:4383 effective tests,0 failures/errors/skips,4380 fresh plus3 localization FROM-CACHE; all67,860 tracked payload hashes unchanged. Default formal full-native validation on that exact frozen tree is COMPLETE/VALID_FAIL:1046 results,1040PASS/6requiredFAIL, no timeout, original60-second watchdog/1800-second capture. All24 new two-family cases and32 shared extender/bridge cases PASS; three official validators PASS and tracked hashes are unchanged. The six failures require normal terrain, seed602214076000 or a real process restart; exact IDs/messages and the retained postprocessing-pycache correction are in the Bottle Crate stage report. No all-green, same-ID-main no-regression or B04-closure claim is made.

PR407 review correction (2026-10-12), source02e254de/treebd8735b5: unchanged empty-cell clicks now PASS on client/server through the same tested whole-stack preflight, allowing ordinary offhand evaluation; occupied-cell operations and full-inventory refusal still consume once. Empty native drops omit redundant portable metadata and merge with fresh crates, preserving unrelated loot components. Compilation plus29focused unit tests and12Bottle native cases PASS, including two new server-hand/fresh-stack regressions and all original10Bottle cases. Independent static review found no P1/P2. Client prediction was checked against official source, not executed through a client/TCP connection. The4383Java/1046formal results above retain their earlier72903920 binding; they are not later-fix reruns. Published re-review is pending.

## B04 Mechanical Safe family candidate (2026-10-12)

Exactly60 material identities with existing component-backed acquisition,15-slot menu, first-interaction/sneak owner rules, offline UUID persistence, six-facing placement, source wrench quality/wear/auto-collection, nonowner native removal denial, no automation, separate one-shot loose contents and explosion scatter are implemented in the candidate. Source GUI and all six block textures have individually recorded CC0 provenance. Old Lead representative stacks64 survive; new identities use16.

Evidence status: independent static source/API review and standalone official catalog generation + production/test compilation passed (1454definitions/60safe materials); integrated official catalog/resource generation, deterministic47,858payload rerun, focused unit coverage, strict locale and UI gates passed. Ten targeted native cases and three distinct-process restart phases now pass on commit121f923b/treee4502d6a. This covers all60 survival acquisitions, actual explosion removal, physical chunk reload, offline owner permissions, six-direction restored worlds and exactly-once recovery through two restarts. Complete unfiltered Java test/build passed on095d52f3/tree76d60968:4410 effective cases,4407 fresh plus3 localization FROM-CACHE,0 failures/errors/skips; source unchanged. Native actors use in-process packet listeners; independent TCP multiplayer is a separate unproven acceptance boundary. Continuous material-specific mining speed depends on the absent B02 mToolSpeed interface. Full status: `reports/B04-MECHANICAL-SAFE-STAGE-2026-10-12.md`.

PR408 cover-migration follow-up (2026-10-13): the shipped generic Lead shell's paid front cover is excluded from active cover policy/menu dispatch while remaining persisted until first-tick or removal recovery. Five legal covers retain their state. The repair adds six-direction/legacy-list unit cases, two targeted native cases, and a real saved non-ticking pending-cover chunk across the existing three-process proof. Combined source532bc2d4/tree93e666cf passed35focused cases,4625effective Java test/build (2188executed/2437UP-TO-DATE), all12Safe native cases and enhanced three-process restart. The larger51-case native invocation retains3Conveyor failures. Exact source bindings, earlier fixture failures and evidence limits belong to the Mechanical Safe stage report.


PR408 unreadable pending-cover boundary (2026-10-13): strict codec failures are contained off-host, original Tags persist through save/load, and paid records are never guessed or silently discarded. Native harvest and explosion-hit removal are denied while unreadable records remain, before shell loot; existing owner inventory access remains available. Independent quarantine and normal pending slots permit known-cover exact-once recovery beside opaque data. Restoring a supported payload and reloading re-enables normal recovery/removal. An externally saturated two-slot-plus-live-front save preserves all records and may retain front-menu obstruction. Source `d041b91c432f41653b7bd4ee079f3564bf71c12a` adds three unit and two native cases; combined `aa2ba6cf` compilation, 30 targeted unit cases, all 14 Safe native cases and a fresh three-process ABC passed. No complete unfiltered Java rerun is claimed for that source. Previous validated rows retain their original source bindings.

## B04 Filter late-review follow-up (2026-10-12, draft review pending)

- Scope: independently address the late review of merged PR #386; do not fold changes into Bin #398 or Universal relay signals.
- Confirmed gaps: detached item/fluid cover aliases could not enter the four Filter recipes or two reset recipes; prefix status rendered persisted paths instead of localized form labels.
- Source adjudication: `MultiTileEntityFilter.java:106–112,265` requires fluid-ID-only matching. Component-exact fluid matching suggested in review would change gameplay and is not adopted. Exact item-rule matching and complete transferred-fluid component conservation remain separate contracts; see D172.
- Current candidate is based on merged main `24d7f0aa0492564df32eb11ab60c79bbd010fc7c`. Focused core11 + NeoForge95 tests pass with zero failures/errors/skips (22 fresh XML, exit0), separately from the earlier same106 tests on65cac. Two official datagen/reviewed-accounting runs pass; the second writes0 and all47,588 inspected files (47,509resources,40HashCache,39migration reports) remain byte-identical. Exactly12 tracked generated paths change, and both locale catalogs preserve all15,246main entries while adding one key (15,247total). The targeted27-case run completed26PASS/1FAIL: all25old cases and new fluid identity case passed; the sole alias failure occurred before behavior at an invalid fixture host ID. The one-line correction selects actual dual-medium placeable/30002 and preserves all assertions. The corrected alias case passed separately with official lime marker, cleanup and normal exit 0, yielding split 26 + 1 passing evidence. Root test/build passed in 11m 12s: 4,332 executed tests plus 3 localization tests FROM-CACHE, 4,335 total in 903 XML, no failures/errors/skips, source hashes unchanged. A prior zero-test driver naming failure is retained INVALID. Both servers stopped normally, cleaned forceloads, and preserved source hashes. This entry makes no full-suite native or whole-B04 completion claim.

## B04 Bookshelf main integration and late-review repair (2026-10-13)

PR406 now retains merged Filter fixes through a normal two-parent merge and addresses late review wrench priority plus oversized visual inventory packets. Inherited wrench actions precede book-slot activation and pay source10,000 work/100 damage; compact schema/size/28-tier updates never overwrite persistent inventory or redstone state. Full authored/enchanted components remain in server saves. See the [integration and repair record](../archive/reports/B04-VANILLA-BOOKSHELVES-2026-10-12.md#main-integration-and-late-review-repair-2026-10-13).

Final validated local code is `5eaded55630ad4946b918d5959e0d1e279c06b6c`, tree `faf2c34b8ffdd827ad323f98a5df890bf4cadda9`. Repair validation:120 fresh focused tests; final incremental test/build4,373 effective/2,002 fresh/2,371 prior fresh results UP-TO-DATE; zero failures/errors/skips. Native evidence is11 passing final-head Bookshelf world cases plus32 unchanged-input passes from the earlier integrated round; the original42/43 result and test-only wrench work-to-damage fixture correction remain recorded. Exact metadata/lime markers, cleanup, normal server exit0 and unchanged-source bindings are retained. Two official generation passes yielded47,616 identical files, second runData wrote0; final repair resource hashes remain identical. Prior14 native/ABC3 evidence is historical. Fresh published-head Codex review, default full-suite native and true two-client acceptance are not implied; this does not close B04.

## B04 Key Locked Safe family candidate (2026-10-12)

Prepared full60-material candidate: shared-key/no-owner lock runtime,15 slots, source PGP/OGS/PGP crafting, per-slot ANY.W alternatives, first-use/sneak any-face keys, open-only cloning without toggle, other-player access while open, immediate relock menu denial, no automation, source covers/wrench/harvest, once-only inventory drops, versioned world state, old3000180 stack64 preservation and six-facing open/closed CC0 models/tint.

Status: official1518-entry catalog/resource generation,48,214-payload repeat zero-delta,108 focused cases,11 exact-bound native cases including physical reload,3 distinct-process restart phases and final4432-case Java test/build passed (4429 fresh, localization3 FROM-CACHE;0 failures/errors/skips). This candidate's actual B09 production-key consumer passed through barracks→bindSafes and actual chest/crafting/menu paths for all four nonzero materials. Natural blank acquisition remains DEFERRED. Targeted diagnostics do not replace the formal full-GameTest gate, and B04 is not closed. Full upstream survival manufacture, real client observations and independent TCP multiplayer remain explicit package gates. [Detailed candidate report](../archive/reports/B04-KEY-LOCKED-SAFE-STAGE-2026-10-12.md).

Keyed follow-up on2026-10-13: historical3000180 front-cover migration is repaired by d18ef162/f477a034, preserving five legal covers and exact key/closed state through inactive refund. The combination edfd8d1a/tree718982c0 compiled and passed41 focused shared-host/Conveyor Java cases and all13 keyed native cases, with normal server exit0 and unchanged source. Later source/test7b1a8271 adds off-host decode/raw NBT preservation, independent keyed pending/quarantine fields and early harvest/explosion protection for unreadable paid records; it adds3 unit and2 native cases. The final combination6a30b92a/treedda29846 compiled and passed33 shared-host units, all15 keyed native cases, and the enhanced three-process restart diagnostic with three distinct process identities and normal exit0. No automatic unlock or owner restriction is introduced, and only successful decode can refund a paid record. The actual reviewed publication parent is Mechanical PR408 head0c1e1b0f/tree8ec355d5. New evidence remains bound to6a30b92a, not presented as a fresh full-suite run on the prospective remote keyed-only head. Keyed draft publication and independent remote review remain pending.

PR409 initial remote review of79bd315b found a main-opaque explosion loss and impossible key0/opened=true acceptance. Source/testcc826ef4 fixes both plus connected outer-envelope, count-fallback and partial-component loss paths. Complete unreadable input is preserved and isolated, not silently repaired. Runtime13+MBE33 compiled/passed on combination2659af9c; native r1 completed16/18PASS with2 fixture failures at expected-denied key operations. Test-only0d8b72bd fixes the success-helper misuse without production changes; combinationdbe1c502 reran both failures2/2PASS and passed enhanced three-process ABC, all normalexit0. Thus18 distinct native cases have passing evidence across two invocations, not one fresh all-green18 invocation. Original failure evidence is retained. Prior33/15/ABC remains bound to6a30b92a and older full4432 to a886. Independent final static review found no remaining confirmed blocker. See the linked stage report for exact boundaries.

PR409 second loader review of35d50e4c found unknown-outer/absent-inner loss and reused generic-shell stale state. Source919b5d10 closes the full Key-only root/identity/schema/inner-payload matrix and absent-cover replacement, preserving original unreadable Tags without applying foreign data. Independent static review found no remaining confirmed blocker. Exact combinationa85d1aaf/treeba390a8d compiled and passed Runtime14+MBE36, then native18/18 and an additional2/2 after correcting the diagnostic manifest to match all20 actual ordinary declarations; same-head three-process ABC also passed. This is20 distinct passing targets across two invocations, not a fresh single20 run. Prior combinationdbe1c502 completed formal1218/1210/8 with all18 old keyed targets PASS; the8 failures remain2Conveyor+6 prerequisite failures. Do not relabel that prior aggregate as a new passing full gate. Full finite rules and evidence: [keyed stage report](../archive/reports/B04-KEY-LOCKED-SAFE-STAGE-2026-10-12.md).

PR409 live-cover P1 on c9461aa7 is corrected by a5621b1c: stage all present live covers before any Key snapshot commit; preserve the entire original envelope on type, registration, configuration/state or host-state decode failure. Valid absent layouts still clear cached covers, and front/pending recovery remains exact-once. Independent static review found no confirmed blocker. Combination77eaccb1/tree2f69d7ac compiled and passed Runtime14+MBE38, all21 ordinary keyed native cases in one unchanged-source invocation, and fresh three-process ABC. The prior formal/full Java results keep their old source bindings; this does not claim a new passing full repository gate. Details: [keyed stage report](../archive/reports/B04-KEY-LOCKED-SAFE-STAGE-2026-10-12.md).

## B04 material Bookshelves and Bottle Crates candidate (2026-10-12)

Source-complete120-product candidate for fixed Loader L143/L144:60 exact material identities each, source forms/tool crafting, old Lead registry/default64 compatibility, source unmultiplied strength/metal sound/fire0, MAGICAL enchantment, casingMachine tint/overlay and shelf-frame-only GLOWING. Existing28-slot bookshelf and9-cell bottle runtimes retain their shared interactions, controls, automation and versioned lifecycle. Lead bottle-cover recovery is private and exact-ID portable payloads reject material swapping.

Verified on this stage: official1636-entry catalog/data generation, deterministic48,806-resource rerun,142 focused tests,16 targeted native cases including physical reload and66-shelf wrench regression, three independent restart processes,4448 root Java tests/build (recorded fresh/cache provenance), and independent source review. One unchanged default full native run at b5a82c8d is complete VALID_FAIL:1079/1085 pass; official comparison to729 adds39 passing cases with no new/changed failures or missing IDs, retaining six natural-world/tree-restart prerequisite failures. Original outer Python-cache INVALID receipt and69,151-file tracked-source reconciliation are both retained. The user waived actual client visual observation; actual capture markers remain pending while automated models/resources passed. B02 manufacturing/mining timing and independent TCP multiplayer are not proven. [Stage report](../archive/reports/B04-MATERIAL-BOOKSHELVES-BOTTLE-CRATES-2026-10-12.md).


B04 historical crate preservation follow-up (2026-10-13): old Oak8700229 and Lead8600189 stage crate main plus independent paid-cover snapshot before committing either. Bad present root/envelope/main/covers retain the complete original incoming Tag and block interaction, cached automation, ordinary harvest/explosion and refunds until a supported snapshot replaces both fields. Supported missing main/covers mean the legitimate empty historical shell/layout; absent outer field stays a partial-update no-op. This closes PR410 [review r4256966807](https://github.com/gt6-modern/gt6-modern/pull/410#discussion_r4256966807), including fresh/reused recovery without stale refunds; forced world edits remain outside this contract. Other machine families, Key/Safe repair paths and the shared cover codec are unchanged. Source/testc43a6aa5 passed independent review. Combined6df3adef compiled and passed40 shared-host units (including440+24 new matrix combinations), both new material native methods (80+4 paths), and the enhanced three-independent-process material restart with two opaque old crates, exact recovery and no duplicate refunds. These are source-bound targeted correction results; old full-suite failures and bindings remain unchanged. See the [material report](../archive/reports/B04-MATERIAL-BOOKSHELVES-BOTTLE-CRATES-2026-10-12.md).


B04 isolated historical crate fire follow-up (2026-10-13): PR410 review r4257332045 showed FireBlock.checkBurnOut can remove old Oak without mining/explosion guards. Only hasUnreadableBottleCrateSnapshot now yields0 in both existing fire hooks; readable Oak150/Lead0 remain unchanged. The same isolated state denies canEntityDestroy for proven Wither/Dragon vanilla callers; other results delegate unchanged. No new piston/fluid/Enderman behavior or generic framework is added. Source5e30ed9f and its finite integration conflicts passed independent review. Combinedca6035f5 compiled and passed40 fresh shared-host units plus all4 selected material native methods: direct fire-engine/limited boss permission hooks, actually observed scheduled-fire execution, and both previous opaque-snapshot targets. Older enhancedABC remains bound to6df and was not rerun; no persistence format changed. See the material-stage report for the exact source boundary.

## B04 material Chest and ordinary Locker candidate (2026-10-12)

Candidate scope: exactly60 metal Chests and60 ordinary Lockers from Loader L132/L138. Adds118 identities while retaining historical0177/7300183,54-slot/4-slot runtimes, default64 compatibility, source crafting/material appearance, Chest pincers/wrench/lid/openers/no-cover recovery, six-direction Locker/front swap/four running-detector consumers, and source per-slot explosion loss. Only old7300183 keeps its published direct fullness comparator. No Extender comparator change or generic-cover activation.

Official generation, production/native compilation, 191 focused Java tests and two standalone datagen runs with 49,400 unchanged resource hashes passed. Root4479 Java/build passed at080cb; the bounded conductor fix passed33 related Java tests and a strengthened real-consumer native case at2a00407b. Three distinct restart processes passed there. The acquisition ID collision was corrected and its unique class/120-product/124-craft proof passed atf548b9c3; its original ambiguous PASS is excluded. One formal default run atf548b9c3 completed VALID_FAIL:1093/1099 pass, all14 new cases pass, no duplicate/missing IDs and no new/changed failures versusMaterial1085. All21 selected family/regression cases passed on that final execution source; the same six natural-world/tree-restart prerequisites remain failed. No sibling candidate's execution is inherited as this candidate's pass. The actual-client visual observation is waived; automated assets/models remain required. Generic paint tools, B02 manufacture and independent TCP multiplayer remain separate unproven dependencies. See [stage report](../archive/reports/B04-MATERIAL-CHEST-LOCKER-STAGE-2026-10-12.md).

## B04 GT native17-wood furniture candidate (2026-10-12)

Verified34-product bounded stage: exact seventeen Bookshelf/Crate identities;33 new registrations and retained Dead7900227/default64; foreign7800228 unchanged; Blue Spruce7839/8939. Existing storage, tool/wrench/offhand, controls, automation, save/portable and content rendering contracts are reused. Native wood has no material tint/magical/glowing behavior; source17 colored CC0 sprites already exist. Source-component plank recipes,34 bilingual product names and axe tags accompany the identity expansion.

Status: official catalog1787/datagen49,566/reviewed/visual accounting,120 focused tests,19 declaring-class/metadata-bound native cases, physical chunk reload, three independent restart processes, and root4492 Java tests/build passed. Core2057/migration338/NeoForge2094 were fresh; localization3 came FROM-CACHE. A final independent datagen run left all49,566 SHA hashes unchanged. Native/restart/root/determinism execution is bound to e4026bd4; final changes are documentation-only. No sibling's test result is inherited as a current native-wood PASS. Final parent57c672ab includes the Chest/Locker source corrections and separately attributed1099-case VALID_FAIL result; coding originally began at080cb0fd. Actual-client visual observation is waived, while automatic assets/models remain required. Upstream plank manufacture/place/harvest fidelity and independent TCP multiplayer remain separate package obligations. See [stage report](../archive/reports/B04-NATIVE-WOOD-STORAGE-2026-10-12.md).

### B04 reinforced wooden Chest finite stage (2026-10-12; validated bounded expansion, explosion gap open)

60 L133 reinforced wooden Chests reuse the existing54-slot host/menu/lid/tools/explosion/recovery-only cover path; +59 IDs retain old500178 stack64. Source fire hooks150 for all60 are distinct from12 declared0/48 declared100. Wood sound/axe0/no required-tool drops, half metal H/R, exact two vanilla chest inputs and independently mixed ANY.W forms are covered by newly written source/native tests. Official1846 catalog,49,863 deterministic resources,99 focused tests,12 fresh exact-bound native cases, three fresh independent restart processes and4496 root Java tests/build passed at21c5ea15 (4493 fresh,3 localization cached). Later source audit found the shared Chest explosion path omits GarbageGT global recoverable-pool transfer; these passing tests cover only current clearing/drop behavior, so explosion parity remains incomplete and is assigned to the next candidate. No actual-client observation or TCP multiplayer claim. See [stage report](../archive/reports/B04-REINFORCED-WOOD-CHEST-STAGE-2026-10-12.md); B04 remains ACTIVE.

60 L133 reinforced wooden Chests reuse the existing54-slot host/menu/lid/tools/explosion/recovery-only cover path; +59 IDs retain old500178 stack64. Source fire hooks150 for all60 are distinct from12 declared0/48 declared100. Wood sound/axe0/no required-tool drops, half metal H/R, exact two vanilla chest inputs and independently mixed ANY.W forms are covered by newly written source/native tests. Official generation, automatic models/resources, native acquisition/lifecycle, three-process/two-restart and full test/build evidence are pending the parent JVM lane. No actual-client observation or TCP multiplayer claim. See [stage report](../archive/reports/B04-REINFORCED-WOOD-CHEST-STAGE-2026-10-12.md); B04 remains ACTIVE.

### B04 Drawer＋Standard Mass Storage finite stage (2026-10-13; bounded evidence; WeightSensor fixture open)

All60 L140 Drawers and60 L141 Standard Mass Storage products are implemented as a single120-product family stage,118 new identities, final target1964. Drawer reuses144-slot storage with a source six-facing shell, exact click/sided mapping and once-only144-slot explosion loss. Standard reuses the existing million-capacity/partial/portable/removal logic, remains horizontal and gets precise material-quality source-wrench harvest. Source crafting consumes real same-material Chests; colored-only tint/GLOWING and all60 numeric display consumers are wired.

Official1964 catalog and50,456 deterministic resources preserve all1844 other parent rows. On73f6c695,15 targeted native cases, three independent world/player.dat processes and4522 Java tests/full build passed. The corrected source-trash route includes Drawer and existing Chest/Locker/reinforced families, actual Dump recovery and durable no-replay. One formal default-watchdog run completed1143 cases: 1135 passed/8 failed, with official Chest1099 comparison and historical failures retained; this is not an all-green suite. B04 remains ACTIVE. See [stage report](../archive/reports/B04-DRAWER-STANDARD-MASS-STAGE-2026-10-12.md).

One introduced native fixture failure remains open: WeightSensor uses the old horizontal property on the six-facing Drawer. Its one-line correction is pending scope registration and validation; this is not a fully completed stage gate.

Static checks and independent fixed-parent1844-row oracle are recorded; Java/Gradle/datagen/native are deliberately not yet run while the earlier stage owns the JVM lane. Three independent world/player.dat processes, full acquisition/lifecycle, automated model gates, test/build and the parent-scheduled full native run remain pending. No test is marked passed without its terminal evidence. B04 remains ACTIVE. See [stage report](../archive/reports/B04-DRAWER-STANDARD-MASS-STAGE-2026-10-12.md).


### B04 material Hopper/Queue candidate (2026-10-12)

| Contract | Candidate scope | Current evidence |
| --- | --- | --- |
| Identity/acquisition | 60 Hopper＋60 Queue;118 new IDs;2082 catalog target;actual source crafting and tools | Source/static only; official generation pending |
| Runtime/physical | Exact1–36 source slots, Queue minimum2, level0 wrench, existing six-facing/cover/menu/transfer semantics | Source/native declarations prepared; not run |
| Appearance/text | 120 material names/tints,8 glowing products colored-only,12 existing CC0 PNGs | Source resource/baked-event tests prepared; not run |
| Removal/persistence | Source pool trash＋survivor scatter, settings-only shell, real unload and3 independent JVM phases | Source/native declarations prepared; not run |

No stage completion or full-package closure is claimed here. Earlier-family tests do not establish this candidate's acceptance.


### B04 Item Barrel / Plastic Box finite stage — 2026-10-13 source checkpoint

17 existing products (13 Barrel/4 Box),15 native-component acquisition bindings plus4 destructive source reset conversions,2 missing plank-provider acquisitions explicitly blocked. No registration increase; the composed Hopper target remains2082. The inherited source-only parent still contains1964 generated catalog rows until the Hopper official generation is inherited.

Finite sound/axe/fire/opacity consumers and a bilingual destructive-reset warning are implemented. Shared MassStorage algorithms, models, tint registration and removal remain unchanged. Planned gates cover actual craft/result take/place, all17 physical consumers, six capacities, exact components/overflow/filter/seal, real pipe and downward transfer, paid covers, display packets/resources, actual explosion/removal/portable paths, physical chunk unload and three independent saved-world/player.dat processes. Their presence is not execution evidence.

**NOT_RUN:** Java compilation/tests/build; official generation/datagen and stable second pass;13 new native IDs (10 normal plus3 opt-in process phases); combined formal native; independent review. Parent owns the single JVM lane and the one final combined full-native run. Only fixed-source, scope, no-new-registration and inherited-resource static inspections have run. No client-visual or independent TCP observation is asserted. [Stage report](../archive/reports/B04-ITEM-BARREL-PLASTIC-BOX-STAGE-2026-10-13.md). B04 remains ACTIVE and incomplete.


### Source-only integration update — 2026-10-13 01:12 UTC

Inherited the exact committed Hopper parent `a989e95a81ff0df2c9240012d03afc98f4b35e00` (tree `9dd654a63223b930747019b9b36b51c3c73007aa`) by merge, including final Drawer documentation `59b50b6c`. The actual generated catalog is now2082 and retains all17 old Barrel/Box IDs; this stage still adds0. Hopper's official generated-resource r3/r4 evidence is51,638 files with zero difference and its independent non-family oracle1962. Those are predecessor evidence, not a Barrel datagen run. No generated sparse-checkout expansion or legacy checkout was performed. All Barrel product/test source remains byte-identical to independently reviewed `3fa412a0744b57f3dbdebeeb93e21c6b1fac0a16`; that fixed-head source review found no P1/P2 and13 new globally unique native IDs, with zero JVM execution.

Inherited Drawer formal native is1143 total,1135 PASS/8 required FAIL; all44 newly added cases passed. The old Weight case's wrong property is a confirmed fixture issue, but its unclaimed path is unchanged. The LU case passed unchanged-source isolation; the formal failure's cause remains unresolved. Independent read-only analysis expects16 under normal continuous ticks and does not establish load or a missed transient sample as the cause. Hopper focused/runtime acceptance is still in progress at this integration checkpoint. None of these parent results is hidden, converted to a clean formal pass, or attributed to this stage.

Barrel compilation/test/build, official generation with the new19 recipes and1 translation key, focused native, three-process restart and the root-scheduled final combined repository native all remain NOT_RUN. Wait for the parent to hand off the unique JVM lane. Publication remains blocked. The original1964 statements above describe only the earlier source checkpoint and are superseded for the current composed catalog by2082.


### Item Barrel / Plastic Box acceptance update — 2026-10-13

Final tested source0114dea3 retains2082 catalog entries and adds0 registrations;15 acquisition recipes plus4 explicitly destructive fresh-output resets are generated. Skyroot/Weedwood remain blocked on real plank providers. Final4558 Java tests have zero failures/errors/skips (NeoForge2134 fresh, other modules UP-TO-DATE), official build/gates pass,51,657 generated resources are stable with zero writes/deletes. Barrel10 focused native and three independent restart processes pass. Default full native on precedingf4dd34de is1166/1159PASS/7 requiredFAIL, including all13 Hopper+10 Barrel PASS; subsequent one-line Weight fixture correction passes its exact native case, without a new full-suite-green claim. LU passes this full run but its historical failure cause remains unknown. See [final acceptance and historical boundaries](../archive/reports/B04-ITEM-BARREL-PLASTIC-BOX-STAGE-2026-10-13.md#final-acceptance--2026-10-13-0310-utc). B04 remains ACTIVE.

### B04 Conveyor covers — 2026-10-13 finite-stage candidate

10/10 existing identities now have source profiles, real crafting provider bindings, owned local inventory/server pre-tick consumers, authoritative paid tool operations and outward save/visual consumers. No registry increase. Declared host scope includes local storage, Catalog/Brass item pipes and BatteryBox; Safe legally installs but moves zero. B04 relay and processing/formed-part ownership tails remain incomplete. Source air and shared recoverable garbage pool branches are implemented with conservative spawn/saturation handling, without changing Hopper/Dump behavior.

Final production head `fdddd90a`: Java/build4,642 PASS, stable official51,667-resource generation, Conveyor41/Key21/Mechanical Safe14 ordinary native identities all PASS, and fresh three-process Conveyor restart PASS. The complete default native gate is1,221/1,215/6 and remains **FAIL** on the six explicitly retained environment cases; initial failures and exact correction heads remain recorded. Independent TCP is **NOT_RUN**. Input manufacturing beyond the registered material/motor/conductor inputs remains outside this stage; B02 motor manufacturing is not completed. Actual client visual observation is waived by the user, automated model/resource checks are not. B04 remains ACTIVE and incomplete. [Current stage report](../archive/reports/B04-CONVEYOR-COVER-ACCEPTANCE-2026-10-13.md).

### B04 Pump initial source checkpoint (2026-10-13; historical NOT_RUN status)

| Boundary | Candidate implementation | Acceptance evidence |
|---|---|---|
| Ten Pump identities and source recipes | 12020–12029, literal fixtures, exact TXO/dPw/OMT tools/materials | Source only; NOT_RUN |
| Real transfer consumers | Pipe IN lock, ordinary direction, loaded sided known owners, original-source rollback | Unit/native fixtures written; NOT_RUN |
| Lifecycle/payment/UI | Existing paid tools and permissions, controller stop, persistent config, two-sided animated arrows and bilingual names/tooltips | Source only; NOT_RUN |
| Acquisition and restart | Real crafting menu/result slot, natural server ticks, manual three-process restart fixtures | NOT_RUN; external world save/stop needed |
| Upstream natural inputs | Same-tier Motor and B02 acquisition gaps explicitly retained | Not claimed complete |

B04 historical crate preservation follow-up (2026-10-13): old Oak8700229 and Lead8600189 stage crate main plus independent paid-cover snapshot before committing either. Bad present root/envelope/main/covers retain the complete original incoming Tag and block interaction, cached automation, ordinary harvest/explosion and refunds until a supported snapshot replaces both fields. Supported missing main/covers mean the legitimate empty historical shell/layout; absent outer field stays a partial-update no-op. This closes PR410 [review r4256966807](https://github.com/gt6-modern/gt6-modern/pull/410#discussion_r4256966807), including fresh/reused recovery without stale refunds; forced world edits remain outside this contract. Other machine families, Key/Safe repair paths and the shared cover codec are unchanged. New source-bound validation is pending; see the [material report](../archive/reports/B04-MATERIAL-BOOKSHELVES-BOTTLE-CRATES-2026-10-12.md).


B04 isolated historical crate fire follow-up (2026-10-13): PR410 review r4257332045 showed FireBlock.checkBurnOut can remove old Oak without mining/explosion guards. Only hasUnreadableBottleCrateSnapshot now yields0 in both existing fire hooks; readable Oak150/Lead0 remain unchanged. The same isolated state denies canEntityDestroy for proven Wither/Dragon vanilla callers; other results delegate unchanged. No new piston/fluid/Enderman behavior or generic framework is added. Prepared real fire-engine, independently observed scheduled-fire and limited boss permission-hook checks are pending execution; prior6df results retain their original scope. See the material-stage report for the exact source boundary.


### B04 Pump current finite-stage evidence — 2026-10-13 11:34 UTC

| Boundary | Actual result and source binding |
|---|---|
| Complete Java/build | `2965b985`4,681 PASS: NeoForge2,239 fresh; core2,090 + migration349 + localization3 UP-TO-DATE; zero failure/error/skip. Official build, localization31,967 translations and UI gates pass. |
| Official generated output | `ca6035f5`: independent final form/runData/reviewed run and repeat PASS;51,677 resources; written0/removed0; full-resource manifest SHA256 `e7d8f678714e79749c5a7152672f75428e52d90c4b5fa4fe75a5cadb89bd7a66`. Exactly18 generated changes relative to Conveyor:10 recipes,3 locales,1 form TSV and4 reviewed/form JSON outputs. No further generator/recipe/asset changes followed. |
| Complete ordinary native | `2965b985`:1,265 actual cases,1,257 PASS,8 required FAIL; complete reporter, no timeout, unchanged source. All40 Pump cases PASS, including all10 real crafting tiers and the corrected physical-reload phase case. |
| Pump restart | `ca6035f5`: three fresh normal dedicated JVMs, actual Java PIDs193/491/787 with distinct UUIDs, same world, saved P1/P2 chain, real player.dat, official metadata/lime, three save-all flush and normal exit0. Later changes affect only a separate lifecycle test's readiness; this result is not relabeled as a rerun on2965. |
| Components/owned rollback | Registry-backed schema2 full FluidStacks with schema1 compatibility; atomic input/output preflight; true per-tank and pipe-channel restitution tested. Native sealed-source refusal demonstrates zero debit; executed shortfall/exception restitution is a separate platform-test result. |
| Integrated historical crates | `6df3adef`:40 shared-host units,2 native and enhanced3-process Material restart PASS. `ca6035f5`:40 fresh units and4 dedicated native (2 fire +2 opaque) PASS. Default formal fire2 remain explicit doFireTick=false precondition failures, not production fire failures. |

Retained failures: initial focused missing-doc sparse materialization corrected without changing product; first40 Pump targeted cases were38PASS/2FAIL (wrong Hopper restoration factory and illegal steam receiver); real Hopper follow-up and corrected Bronze steam sink subsequently pass. First formal attempt had0 tests because the tracked wrapper was not materialized, retained as INVALID. Complete formal r2 onca603 was1,265/1,256/9, including the reload preparation failure; corrected r3 above retains only8 environment preconditions. All original logs, complete formal reports and original worlds are retained in the private checkpoint.

The eight final formal failure IDs are `naturallayeroresurvivesrealunloadandcanbesurvivalminedexactlyonce`, `naturalmaterialmarkerssurviverealchunkunloadandyieldexactlyonce`, `naturalnetherdepositlifecycle`, `naturaloverworlddepositlifecycle`, `normalterrainsuppliesrealtreeleavesandhandcollectiblesticks`, `verifytreeproductsafteractualserverrestart`, `opaquehistoricalcratesrejectvanillafireengineandbosspermissionhooksuntilrecovery`, and `opaqueoakretainspaidsnapshotacrossactualscheduledfireticks`.

Motor manufacturing and natural ingredient routes remain upstream gaps. The implemented host set excludes unknown/relay ownership and world-fluid harvesting. Independent TCP is NOT_RUN; real-client visual observation is waived. No whole-B04 completion or merged-main result is asserted.


### B04 Robot Arm finite runtime checkpoint — 2026-10-13

Ten exact Robot Arm covers now consume the finite verified local storage/Battery/two-item-pipe host set, with exact vanilla inventory neighbors and both physical double-chest owners. Raw selected slots, any-face predicates, independent signed selection/direction, stopped/global phase, real paid tools, persistence/packets and retained Bookshelf rotation have source-bound coverage. Unknown owners, relays, Safe and unverified host families are not activated. Adapter rollback/pipe fallback unit evidence is distinct from native server cases; paired client-mirror packet tests do not establish independent client networking.

On89b40ffa: Java/build4,733 PASS (2,274 fresh;2,459 UP-TO-DATE), automatic Robot35/35 PASS and three independent JVM ABC phases PASS. Default full native1,300/1,292/8 remains FAIL on the same eight Pump environment requirements. Official generation is stable51,677 with five new bilingual keys; acquisition remains OPEN, the prepared crafting provider is unregistered, and B01 circuits/tags remain unchanged. B04 stays ACTIVE. [Detailed boundaries and retained failures](../archive/reports/B04-ROBOT-ARM-COVER-RUNTIME-2026-10-13.md).


### B04 Retriever1031 finite runtime checkpoint — 2026-10-13

Two real item-pipe networks now drive exact1031 inbound retrieval using current loaded physical connections, capacity/pending/global phase and visited-prefix fees. Ordinary physical-sided owned endpoints, double-chest aliases, finite Conveyor world fallback, paid tools, real secondary-use routing, component-preserving movement, strict visual packets and lossless malformed owner recovery have source-bound coverage. This is not reverse Conveyor or a natural manufacturing claim.

Final9c38b10d: Java/build4,761 PASS (2,295 fresh;2,466 UP-TO-DATE), automatic14/14 PASS and independent same-world ABC r2 PASS. Default formal completes1,314/1,306/8 environment FAIL with all14 Retriever cases passed. Official two-run generation is hash-stable51,677 resources with eight new messages (15,995 keys), no recipe/tag/model/catalog deltas. Registered AttachmentType deletion NOT_COVERED; independent TCP NOT_RUN; actual-client visual observation waived. Provider unregistered, circuit3/piston acquisition and whole B04 OPEN. [Detailed failure history and boundaries](../archive/reports/B04-RETRIEVER-COVER-RUNTIME-2026-10-13.md).


### Vent1022 finite runtime execution stage — 2026-10-13

| Surface | Evidence | Status/boundary |
|---|---|---|
| Finite loaded ambient collection | e8d8c9d targeted8/8 and formal Vent8/8 | PASS for Bronze/catalog fluid pipe/ordinary processing only |
| Phase, native gas, nonair environment, stopped, partial/full, ANY | Real natural Pre/BE/Post observations in three native dimensions | PASS; custom dimension/biome/GC OPEN |
| Paid tools and persistence | Native paid10000 crowbar/host pass-through; ABC3/3 at2196c36e with original world/player.dat/gas | PASS within fixture; TCP/natural acquisition NOT_RUN |
| Unit/build/resources | Final4,778 PASS:2,306 fresh+2,472 UP-TO-DATE; Python53 separate;118 exact sprites | PASS; client visual observation NOT_RUN |
| Official generation | Two full51,677-resource SHA manifests equal;15,995→15,999 keys; six outputs | PASS; recipes/tags/models/catalog/count zero diff, provider unregistered |
| Full default native | e8d8c9d complete1,322 total/1,314 PASS/8 environment FAIL | FAIL retained; no whole-B04/all-host completion |

Historical targeted r1(1 FAIL/1 INVALID/6 NOT_RUN), r2(6 PASS/2 FAIL), and formal
r1(1,313 PASS/9 FAIL including six-face preparation) remain in the evidence.
Final documentation commits are separate from the exact execution heads above.

## B04 Filter late-review follow-up (2026-10-12, draft review pending)

- Scope: independently address the late review of merged PR #386; do not fold changes into Bin #398 or Universal relay signals.
- Confirmed gaps: detached item/fluid cover aliases could not enter the four Filter recipes or two reset recipes; prefix status rendered persisted paths instead of localized form labels.
- Source adjudication: `MultiTileEntityFilter.java:106–112,265` requires fluid-ID-only matching. Component-exact fluid matching suggested in review would change gameplay and is not adopted. Exact item-rule matching and complete transferred-fluid component conservation remain separate contracts; see D172.
- Current candidate is based on merged main `24d7f0aa0492564df32eb11ab60c79bbd010fc7c`. Focused core11 + NeoForge95 tests pass with zero failures/errors/skips (22 fresh XML, exit0), separately from the earlier same106 tests on65cac. Two official datagen/reviewed-accounting runs pass; the second writes0 and all47,588 inspected files (47,509resources,40HashCache,39migration reports) remain byte-identical. Exactly12 tracked generated paths change, and both locale catalogs preserve all15,246main entries while adding one key (15,247total). The targeted27-case run completed26PASS/1FAIL: all25old cases and new fluid identity case passed; the sole alias failure occurred before behavior at an invalid fixture host ID. The one-line correction selects actual dual-medium placeable/30002 and preserves all assertions. The corrected alias case passed separately with official lime marker, cleanup and normal exit 0, yielding split 26 + 1 passing evidence. Root test/build passed in 11m 12s: 4,332 executed tests plus 3 localization tests FROM-CACHE, 4,335 total in 903 XML, no failures/errors/skips, source hashes unchanged. A prior zero-test driver naming failure is retained INVALID. Both servers stopped normally, cleaned forceloads, and preserved source hashes. This entry makes no full-suite native or whole-B04 completion claim.


## Retained combined-parent conflict evidence (2026-10-14)

The following excerpts are retained verbatim from parent `1c2e8096165a6ec75ff4949ba3fe760ead24a1a6` during integration with `1c50876cfe268c3a164d4b6fa7d0a149868f2c9b`. They describe their original candidate checkpoints, including pending gates later superseded by the source-bound evidence above; they are not current integration acceptance claims. No final combined Java/native/restart result is claimed here.

### Historical combined-parent excerpt 1

Only8700–8705 (Oak keeps8700229), fixed source3703e403. B04 remains ACTIVE. Current status is **independent static review, compilation, first official generation and80focused Java tests PASS; native/restart/full build pending**. No sibling-branch results are attributed to this candidate.

| Contract | Candidate evidence | Execution status |
| --- | --- | --- |
| Six identities, species and source acquisition | Pinned generator, six recipes, actual CraftingMenu/tool-wear/container-remainder native case; registered B02 inputs supplied | First official generation and focused Java PASS; native pending |
| Nine world cells and full-stack ownership | Core geometry tests, copied ItemStack runtime, four-facing native clicks, full-inventory/two-player cases | Focused Java PASS; native pending |
| Item automation and lifecycle | All sides, real hopper→pipe→crate→hopper, stale capability, physical chunk eviction/reload | Pending native |
| Portable contents | Schema/components tests, one ordinary carrier drop, malformed/stacked refusal, native BlockItem restore | Focused Java PASS; native pending |
| Old Oak cover compatibility | Recovery-only saved state, publicly empty policy/visuals, native resave/tick/break-once case | Pending native |
| Shapes/fire/tools | Distinct collision/selection, no sturdy face, fire150, source wrench work/horizontal target assertions | Pending native |
| Separate process restart | Explicit property-only prepare/verify helpers and two-process normal save/stop driver; not in default discovery | Pending two-process execution |
| Presentation/localization | Nine frame parts, three CC0 sprites, existing renderer dispatch, six bilingual names and tooltip, asset/ownership/visual manifest gates | First official generation, asset/translation/state/manifest focused gates PASS; client execution pending |

Independent read-only review found and verified fixes for duplicate methods, missing fire behavior, support-face leakage and old-cover loss/active-policy leakage. It ran no JVM and does not replace runtime gates. Full default GameTests are coordinated for the combined Bookshelf/Bottle Crate tree, separately from this stage's targeted native/restart/Java build evidence. See [report](../archive/reports/B04-VANILLA-BOTTLE-CRATES-2026-10-12.md).



### Historical combined-parent excerpt 2

Evidence status: independent static source/API review and standalone official catalog generation + production/test compilation passed (1454definitions/60safe materials); integrated official catalog/resource generation, deterministic47,858payload rerun, focused unit coverage, strict locale and UI gates passed. Native survival acquisition, actual explosion removal, physical chunk reload, three-process restart and full test/build are pending. Native actors use in-process packet listeners; independent TCP multiplayer is a separate unproven acceptance boundary. Continuous material-specific mining speed depends on the absent B02 mToolSpeed interface. Full status: `reports/B04-MECHANICAL-SAFE-STAGE-2026-10-12.md`.


### Historical combined-parent excerpt 3

Status: official1518-entry catalog generation and production/test/GameTest compilation passed (exit0). Actual resource/data generation, repeat zero-delta, focused/native/physical reload/three-process restart and test/build have not yet run. Do not inherit Mechanical runtime results or close B04 from this row. Existing B09 production-key consumer is tested through its actual barracks→bindSafes branch and actual chest/crafting/menu paths once run; natural blank acquisition remains DEFERRED. Full upstream survival manufacture, real client observations and independent TCP multiplayer remain explicit package gates. [Detailed candidate report](../archive/reports/B04-KEY-LOCKED-SAFE-STAGE-2026-10-12.md).


### Historical combined-parent pre-conflict checkpoint

Current candidate evidence: official catalog/datagen generation (47,536 payloads, repeat byte-identical), focused84 PASS plus37 full-gate-fix focused PASS,14 exact-bound native cases PASS, three distinct-process restart phases PASS and a final magnifier native regression PASS. Aggregate test/build exited0 with4366 effective tests:1995 fresh NeoForge in the final run,2371 reused successful core/migration/localization results (localization3 originally FROM-CACHE). The initial six full-suite failures and the0-case invalid driver attempt are retained in the stage report. Independent static review is complete. Default formal full GameTest and true two-client TCP acceptance remain outstanding and are not implied by targeted evidence. See [stage report](../archive/reports/B04-VANILLA-BOOKSHELVES-2026-10-12.md).


PR408 live-cover/tick correction candidate (2026-10-15): Safe-only live-cover quarantine preserves unsupported/malformed/unavailable paid records and deactivates cached attachments; supported reload restores the existing front recovery. Safe ticking exits before generic energy emission while retaining cover refresh and paid refunds. Added unit and native regressions cover malformed fresh/cached loads, raw-copy round trips, independent refunds, native removal/recovery, all 60 idle Safe tickers and a real neighboring heat receiver. These new regressions are prepared but not yet executed; previous validation remains bound to its original source. See the Mechanical Safe stage report.

### B04 storage sibling static follow-up candidate — 2026-10-15

Safe integration54ed557e6 preserves combined cover hooks. New sibling patch covers
377 finite live-cover owners with raw retention, staged recovery, no cached payout,
and actual block pre-loot/mining guards. Locker retains whole-envelope atomicity.
Tick regression candidates cover all204 affected sibling registrations
(60Locker+60Drawer+83supportedBookshelf+1genericMossyChest), each with300 receiver-free
and300 real-crucible ticks, full energy/idle/chunk checks and representative healthy
cover controls. Safe and Key have separate60-host suites; Key pending repair is not
yet integrated here. Reinforced120 total metal/wood Chests already have early returns.

New unit/native tests are authored and statically inspected only. No compilation,
JVM, GameTest, datagen, test/build, restart, publication or acceptance is claimed.
See [follow-up scope](../archive/reports/B04-STORAGE-COVER-TICK-FOLLOWUP-2026-10-15.md).

### B04 existing-main 26-owner preservation follow-up — 2026-10-15

After frozen sibling b4f8ed7c2, a separate candidate adds the six supported wooden
shelves, one logistics Mass, all 17 barrel/box variants, generic Mossy Chest and
historical Bin. The finite classification test now expects 403 owners in this
shared preservation path (377 + 26); independent Chest/Bottle/Safe/Key paths are
not counted. All 26 are added to the fresh/cached unit and actual native pre-loot
removal/recovery matrix. A Bin-specific native regression checks that restored
historical controller state never ticks and no face accepts a new cover.

Static-only candidate: no JVM, compilation, native run or acceptance evidence.
The 204 sibling ticker matrix is unchanged; these additional Mass/Bin hosts already
had their dedicated no-energy returns. Package completion remains open.

### B04 combined-invalid snapshot correction — 2026-10-15

Separate source correction closes the reviewed load-order gap: rejected outer or
main state is retained whole before a family early return, with cached access and
ticks gated until explicit supported-main recovery. Added fresh/cached cross-field
unit matrices and real-host retained-handler/menu, mining/explosion, missing-root,
missing-main and valid-empty/full recovery candidates. Healthy cached missing-main
controls remain unchanged. Static inspection and diff checks only; JVM/native
acceptance remains pending, with no package completion claim.


Key Safe follow-up (2026-10-15, static candidate only): all60 actual tickers stop
after legal cover/control work instead of producing fallback heat. Both pending
paid-cover slots now reject lossy `sides` element types and wrong-type
`host_state`, retaining raw data independently of valid live covers. One Java
matrix and three ordinary native regression cases added; all JVM/native/build
validation **NOT RUN** for this exact repair. See the Key stage report above.

### B04 universal relay signals candidate (2026-10-12)

Historical PR401 stage evidence follows. Integration onto frozen4b025a956bdac0d8264a80bb8fa158b5f4f43762 (2026-10-15) has static checks only; no integrated Java/datagen/native result is claimed. The1031 total /1023 PASS /8 required FAIL capture remains historical.

30255/30755 signal runtime, exact source-shaped acquisition from supplied canonical inputs, and actual sided vanilla comparator integration are implemented in the candidate. The comparator contract distinguishes physical and query sides; no six-side maximum is substituted. Ordinary strong0, cover override0, loaded/current-host checks, valid chains and actual-cycle cutoff are explicit. Existing inventory/fluid/sensor semantics are retained.

The65cacbc baseline passed178focused tests; candidate compilation and185focused tests passed, and two official datagens preserved47508 old resources plus the two exact new recipes (second run zero byte drift). The initial65cac candidate then passed4301 fresh Java tests/full build and41 targeted native cases. After integrating four-PR main24d7f0, the combined candidate passed249 focused tests,64 targeted native cases (normal exit0/source unchanged), and full test/build with4334 fresh tests plus3 unchanged localization tests reused, zero failures/errors/skips. The single default full-native capture is valid COMPLETE:1031 total,1023 PASS /8 required FAIL,1345.611s,exit1,no timeout,official validators errors empty. All9 new and64 affected cases pass in that full run. Six failures state terrain/seed/restart prerequisites; catalogclockphysicallifecycle and drumclockphysicallifecycle fail oldSensor-not-removed with unproved causes. Those two are outside the64 list; unchanged-source once-only isolation passed2/2 with original case timeouts and normal exit0, which does not explain or erase their full-suite failures. No second full run or valid full-main comparison is claimed; comparison is BLOCKED. Published code58601678e5 received Codex clean; final evidence-only documentation requires new-head review. Added tests cover six-side source mapping, extender tick latency/other-five max, bridge realtime analog and fallback, four-direction vanilla direct/solid consumers and unrelated producer preservation, natural neighbor notification, true chunk/double-chest-partner unload/reconstruction, held stale runtime, recipe identities/pattern/material/tier negatives, and survival CraftingMenu→placement→signal. T3's upstream manufacture remains DEFERRED_RECIPE. This stage and its future PR do not close B04.


### B04 BasicProcessing progress — 2026-10-17

Status: **IMPLEMENTED IN PR #447; focused/native/physical/restart evidence below; published product-head full test/build PASS; final documentation review/merge gates OPEN.** Earlier paused-proposal and failed-run evidence is retained. B04 remains ACTIVE; neither B04 nor B07 is complete.

Ordinary basic processors and existing real B07 processing controllers/authorized parts use D130: processing/pause p/d; blocked positive-rate modern work/work; zero-rate advancement d/d; genuine completion 1/1 only in the matching source-world gameTime; later idle 0/1. Long overflow remains an explicit no-sample through Post, with no fabricated ZERO, ring insertion or stale redstone. Last valid display/ring are retained and valid samples recover normally. Modern work is intentionally not numerical legacy work. The Coke Oven `cokeoven` → `coke_oven` alias is a production routing correction, not an intentional recipe/energy difference.

#### Source-bound evidence

Published code head `3a9e0eab9f7c351f9a935c5ee57646400711b508` has tree `3897c9970022576fe1eda94b580847111b8c19a1`, identical to frozen local `fa5512dbebea8261b5a92e84f888ca73a914ab65`. The earlier source is `06bb58603ce6b9a29c8a5a0bd628828867951878`. Evidence run names below identify the retained `basic-validation-preparation` receipts, source-before/after records, console/server logs and original XML where applicable.

| Evidence run | Source | Result and boundary |
| --- | --- | --- |
| `focused-r2` | earlier `06bb58603ce6` | 104 Java tests PASS: 19 core + 85 NeoForge; zero failures/errors/skips. |
| `full-build-r2` | earlier `06bb58603ce6` | 4,964 fresh Java tests PASS: core 2,170 + NeoForge 2,439 + migration 352 + localization 3; zero failures/errors/skips and BUILD SUCCESSFUL. Historical full evidence, not final-head full-build acceptance. |
| `native-normal-canner-r1`, `native-normal-load-r1` | earlier `06bb58603ce6` | Ordinary Canner pause/blocked/overflow/completion with natural Post, plus completion versus rejected/successful loads: two PASS, separate JVMs. |
| `focused-alias-r1` | local `fa5512dbebea`, tree-identical to published `3a9e0eab9f7c` | 32 Java tests PASS: 22 core + 10 NeoForge; zero failures/errors/skips, including real catalog/source_0775 canonical-coal admission/matching. |
| `native-normal-coke-alias-r1` | local `fa5512dbebea` | PASS: real registered Coke Oven recipe over 3,600 ticks, actual shape/controller/authorized parts, normal rebinding and completion expiry. |
| `native-physical-canner-alias-r1`, `native-physical-coke-alias-r1` | local `fa5512dbebea` | Two PASS: physical unload, new machine/controller/part instances, retained blocked work and natural Post; no forced-load substitute. |
| `native-restart-a-alias-r1`, `native-restart-b-alias-r1`, `native-restart-c-alias-r1` | local `fa5512dbebea` | All three PASS across distinct dedicated-server JVMs on the same saved world: A_PREPARED, B_COMPLETED, C_VERIFIED_NO_REPLAY. Each saved/stopped normally with exit 0 and unchanged source/index. |
| [Hosted CI 39016196286](https://github.com/gt6-modern/gt6-modern/actions/runs/39016196286) | published `3a9e0eab9f7c` | Attempt 1: FAIL after runner shutdown, retained. Attempt 2: SUCCESS; product-head full test/build PASS. Raw JUnit: 1,020 suites / 4,965 tests (core 2,171; NeoForge 2,439; migration 352; localization 3), zero failures/errors/skips. Artifact 12095234811, generated 2026-10-17 08:41:45 UTC; ZIP SHA-256 `08abe2f0fb63578d5ab5a722bbc0f2bcb8b31fca084ea1b05bcc0f59930122ae`. |

The source diff from `06bb58603ce6` to `fa5512dbebea` contains only BasicProcessingConfig, its regression test and CLAIMS. The sole production change adds the Coke Oven alias; ordinary Canner production paths and the two original Canner tests are unchanged. Those two PASS results are explicitly retained from the earlier source, not represented as rerun on the new head. Thus the eight native stages above have mixed, stated provenance: two earlier Canner stages and six alias-corrected stages.

Restart index `restart-chain-summary.json` records run UUID `4066e1e4-a63a-4093-aa4a-03ca74bd70f9`, three distinct process UUID/PID-start identities, and exact saved-world hash continuity A.after=B.before and B.after=C.before. Each phase retains its own server logs and saved-world archive. Receipt SHA-256 values are A `b4fba8aac74a2099ae8f93f829fca135c142d75cc28e00cf5d2d171ce3297674`, B `313918d2249d1873a34c5829f27cb7a68e0b37b2edc03f39fc1e12878a730dd1`, C `c80d6027c369b0b536b2de14890baf7ee76bfd2b6bb1ff21a201215d298503fb`.

The earlier `focused-r1` null-level notification failure and `native-normal-coke-r1` map-alias failure remain retained; later PASS results do not erase them. [Codex reviewed published code 3a9e0eab without findings](https://github.com/gt6-modern/gt6-modern/pull/447#issuecomment-6231564825); that review does not cover a later documentation head.

#### Remaining gates and package boundary

Brass #439 and coordination #440/#449 are merged. Published product head `3a9e0eab9f7c`, tree-identical to local `fa5512dbebea`, has successful official full test/build evidence from attempt 2 above. PR #447 still needs review of the final documentation changes and the normal merge gates. No recipe/resource/registration, processing arithmetic, general planner/save change, generic framework or new B07 structure is included. Missing real B07 providers, real multiplayer/disconnect acceptance and the remaining B04 package are still open; this stage closes no aggregate ledger. Pinned Bedrock Drill 17999 has no ITileEntityProgress provider; direct and valid-part Progressmeter reads remain present 0/0. This preserves unsupported behavior, not an outstanding provider.

### B04 standalone loot chest visual candidate (#458, 2026-10-18)

32745 has a dedicated source-sheet selection in the existing chest renderer,
Stone-colored inventory/world layers, empty world shell and closed item model.
Existing opener construction, client animation tick and scheduled server recheck
include this standalone entry while the 180-member material-family contract and
32745 paid-cover/save behavior remain unchanged. New automated coverage targets
four facings, ambient colored/plain layers, source UVs, exact PNG bytes, compact
transient sync and actual server menu interruptions. This entry currently records
verified candidate evidence on base `e09112988e7cc8a321130df5a5fc85b36f5d8c85`,
implementation tree `181cffe8d0aafd6fb4fa68c4efbc586e9f102163` (2026-10-18):
48 focused tests pass (3 core family + 45 NeoForge; no failures/errors/skips),
including unchanged chest-family/assets, world-host and cover/packet regressions.
Two official `:neoforge:runData` runs pass: all 51,767 product files match prepared
bytes, repeat delta is zero, and the only main-relative generated changes are
32745 blockstate/block/item JSON and `loot_chest_closed.json`. All existing
material-family and unrelated resource bytes remain unchanged.
The single dedicated-server native case
`standalonelootmenussyncandscheduledrecheckclosesinterruptedviewers` passes with
exact structure metadata and official lime result marker, followed by save-all
flush and normal stop (exit 0). This proves real menu/opener-count transitions,
distant/interrupted cleanup and compact sync without inventory mutation. The
renderer dispatch test covers the closed loot chest; the save-roundtrip test
starts with zero openers. Neither is claimed as actively-open save/render proof.
Hosted CI run [39128842237](https://github.com/gt6-modern/gt6-modern/actions/runs/39128842237)
on initial head `18172a35a6752f725445b4d776d4242c53d52663` failed the deterministic
visual-family manifest freshness test (4,970 tests, one failure). The derived
manifest is now regenerated with the unchanged official script: only 32745 moves
from plain-cube to machine-oriented counts. `node qa/derive-visual-families.js
--check` passes. Review follow-up also gives standalone loot the existing chest
non-occlusion/light behavior without changing collision or support. Eleven
focused tests pass after these fixes (LootChestAssets 3, VisualFamiliesManifest 4,
ChestLockerAssets 4; zero failures/errors/skips), including metal/wood/loot light
and occlusion checks and unchanged loot collision/support. The earlier native
and datagen evidence above predates this follow-up; new-head hosted CI remains
pending. Manual client visuals were waived by the user and have not been observed.

## B02 crafting-result selection stage evidence — 2026-10-18

[PR #467](https://github.com/gt6-modern/gt6-modern/pull/467) implements D177 while retaining both original Iron-head + vanilla-stick costs and D148 stats. Seven selector/lifecycle native cases plus thirteen existing transaction/manufacturing and three B01 consumer cases pass (23/23), including actual stale packet handling after reload+broadcast, isolated real-player menus, revision boundaries, paid tool/remainder conservation and duplicate rejection. Focused provider/source tests pass3/3; official datagen twice changes only the registered recipe/translations/derivations, with zero second-run bytes. Initial native22/23 failure and its mock-player fixture correction are retained in the stage report. Hosted CI137 on `1d2de272` ran 4,974 tests with three failures (two B01 dependency fixtures and one selector translation lock). The selector translation correction at `accfa494` passes the unchanged asset-lock/provider tests 8/8 and official generation checks; final mandatory CI/review and corrected dependency #462 remain required. B02 is ACTIVE, not complete. These native cases are not MP01 independent TCP acceptance. Client rendering is NOT_OBSERVED; only the assistant's manual client visual acceptance is waived by the [merged Owner clarification](https://github.com/gt6-modern/gt6-modern/blob/6e95d091e94aa6e101389eacb65ea7edd229e4c4/docs/coordination/CLAIMS.md#b02-d177-manual-client-visual-acceptance-waiver--owner-clarification-2026-10-18). Automated UI/resource checks and server/CI/review gates remain required. Exact candidate binding and evidence limits are in `docs/archive/reports/B02-CRAFTING-RESULT-SELECTION-2026-10-18.md`.

## B02 low-tier hand-forming survival — 2026-10-19

Six new hand-acquisition recipes retain exact patterns/mirroring, material/handle/durability, one-stick yield and real400/100 tool costs. Candidate r3 compilation and25 focused tests pass; official two-pass datagen on unchanged provider bytes adds exactly six recipes, preserves every previous generated byte and changes zero bytes on repeat. Four new plus four existing native anvil cases pass8/8, with source-bound marker receipts and normal server exit0. The full paid chain consumes21 mined/smelted Iron ingots,112 smelted Stone and16 one-shot anvils, yielding a usable Iron wrench, curved plate and ring; actual tool wear and every48–63 Stone-scrap drop remain accounted. Eighteen harvested logs supply the wood tools/handles and three paid27-slot chests, preserving18-item scrap stacks and total conservation through native transfers. Fresh-anvil manual break/reacquisition, real inventory save/restore, permission/material/slot/broken-tool rejection and exact final-use hammer break are covered.

The initial guard-blocked0/8 run and7/8 inventory-capacity failure remain retained; neither is represented as passing. The correction adds lawful paid storage, not a stack-size/recipe shortcut. Exact hashes, fixture-origin limits and per-run attribution are in the [stage report](../evidence/reports/B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md). Final-head official full test/build and Codex review remain required. B02 is ACTIVE; Bronze/Brass, Titanium/TungstenSteel, powered forming and other packages are not completed by this handoff. Client visuals remain NOT_OBSERVED under the Owner waiver; MP01 remains separate.

## B03 rotational axle candidate — 2026-10-18

Real52-profile RU axle routing, spin-up, committed telemetry, configured straight
connections, overload and versioned owner persistence have exact-source evidence:
compilation PASS; platform5/5 newly executed and unchanged core5/5 retained by
Gradle UP-TO-DATE; ordinary native8/8 PASS including actual crank and finite-cell /
motor water removal, protected reciprocal operations, physical unload/reload and
paid-cover quarantine; independent A/B/C restart PASS with exact drop1/no replay.
Executed tree `bcae5857` is distinguished from subsequent documentation-only trees
by per-file Java hashes. Independent static review is clear; latest-head repository
review, official required CI and merge requirements remain separate gates. The
full local suite, real connected multiplayer and client animation were not run.
No B03/B04/B11 completion or all52 acquisition claim follows.
See the [stage evidence report](../archive/reports/B03-ROTATIONAL-AXLE-STAGE-2026-10-18.md).


### B02 selector dependency integration evidence — 2026-10-19

Complete corrected #462 head `7afc0242` and main `2786350f` are integrated, preserving the full B03 axle stage and both ledger appends. Combined exact selector commit `3f581df4` / tree `f5da0cc2` passes 24 focused tests and 23 targeted native cases, with zero skips and clean server exit0. The two former B01 unit failures are corrected; CI137 remains historical failed evidence. No gameplay/generated change follows these checks. Latest combined-head hosted CI/review and #462-first merge order remain required. Manual visuals remain NOT_OBSERVED under the recorded Owner waiver. See the B02 selection stage report for exact dependency/source binding and preserved prelaunch harness failure.

## B04 Tachometer axle-source integration — 2026-10-19

31019 dispatch now reads real previous-tick axle RU and rating through the B03 provider;20/21 sensor catalog kinds are supported. Ordinary tick does not sample; real Post commits flow samples, including unchanged dirty history. Real crank and finite battery/motor→axle→pump and redstone consumer acceptance, signed/short/refused/simulated offers, six-face output, forwarding, saved/compact state, physical teardown and independent JVM restart have individually source-bound results in the [stage report](../archive/reports/B04-TACHOMETER-AXLE-STAGE-2026-10-19.md). Recorded results:322 focused tests PASS on r1;31 native cases PASS on r4; corrected restart-only r5 A/B both PASS in distinct saved-world server processes, each exit0. Production/unit bytes are unchanged across those snapshots; normal-case logic is unchanged between r4 and r5; prior fixture failures and their corrections remain in the report. Mandatory final-head official test/build and latest-head Codex review remain publication/merge gates, not inferred local results. Gearbox measurement and31019 survival acquisition remain incomplete; no all-B04/main-complete claim. Manual client visuals remain NOT_OBSERVED under Owner exemption; MP01 remains independent.

## B03 steam-turbine stage candidate (2026-10-19)

Fifteen single-block turbine rows have a dedicated runtime and source assembly
provider. Verified semantics include real rear steam, two-half conversion and
save/reload, local200 condensate, signed front RU, ordered/discarded water,
source modes/waste, paid tools and localized direction feedback, current-owner
revocation, all six idle axle-configuration directions and old outer-ID/cover
persistence. Focused67 tests pass; official repeated datagen/reviewed-content
generation is byte-stable. Frozen r12 passes native9/9, including a paid turbine
BlockItem and natural registered ticker with exactly192mB finite steam. Existing
finite coal→boiler→turbine→actual axle→physical pump and physical eviction cases
also pass. The earlier independent same-world A/B/C restart PASS remains bound
to r9, whose production/lifecycle bytes are unchanged; it is not mislabeled as
an r12 process run. The [stage report](../archive/reports/B03-STEAM-TURBINE-STAGE-2026-10-19.md)
binds source hashes, retains failed fixtures and lists actual per-method coverage.
The host-coexistence decision scope/entry and final exact-head review/CI remain
open, so the stage is not ready for merge. B02 resource-to-parts/tool supply
remains open. Manual client visuals are NOT_OBSERVED under the Owner waiver;
MP01 real multiplayer is independent.

## B04 Tachometer source assembly/reset stage — 2026-10-19

Sensor31019 receives the exact nine-ingredient, non-mirrored source assembly and one-input canonical-default reset. Existing D177 TAKE and source serializers own payment/matching; no handheld tool-wear substitution or state-copy reset. Bounded native acceptance covers paid assembly→actual placement→real crank/axle/Post→lamp and customized-stack reset→default placement, with wrong-material/glass and stale/extra-input rejection. Focused10/10 and final new-native4/4 pass; three unchanged regressions passed in the initial run. Double official datagen adds only two recipes with zero second-run byte changes. Initial two fixture-assertion failures and the resource-guard stop remain recorded; full CI/latest-head review are still pending merge gates. See [the stage report](../archive/reports/B04-TACHOMETER-ASSEMBLY-RESET-STAGE-2026-10-19.md). Supplied10004/material fixtures leave B02 manufacturing dependencies open. Gearbox/Geiger/MP01 remain outside this stage; B04 stays ACTIVE and manual client observation stays NOT_OBSERVED under the existing waiver.


## B02 actual-supplier crafting wear repair — verification blocked (2026-10-21)

Pinned AdvancedCraftingTable407–413/435–476 actual-slot container semantics are translated in ToolCraftingTransaction: per-slot actual supplier validation/remainder, original sequential routing and priority, recipe-owned ordinary ingredient behavior. Nine new native methods plus14 existing regressions are registered, but the red reproduction and fixed23-case run remain BLOCKED by the unchanged2GiB memory guard. Compilation/static review are not runtime PASS; old CI163 does not validate this changed product. See the hand-forming stage report for exact red source, retained attempts and remaining latest-head CI/review/native gates. B02 is not complete.

## B02 actual-supplier crafting wear repair — native verified (2026-10-24)

The earlier resource-blocked state is superseded by observed red→green evidence: the reconstructed original transaction paid stored5000 as400; the repaired transaction passed all23 frozen native methods (9 new +14 existing), including5400→5800 accumulation, breakage/fallback, same-craft remainder reuse, ordinary-ingredient consumption and source priority. The two-tool test explicitly selects its temporary recipe through the existing D177 menu, avoiding vanilla repair. Same-tree focused tests14/14 pass. Source/runtime details and retained failed attempts are in the hand-forming stage report. Main38557 and its D188 policy/mapping remain intact; latest published-head full CI and independent reviews are still merge gates. B02 is not complete; MP01 remains separate.

## B04 nineteen sensor assembly/reset stage — 2026-10-23

Candidate nineteen source assemblies and nineteen canonical resets preserve
literal shape/cost, four RedAlloy fine wires, TinAlloy double plates/bolts,
real ANY alternatives, native copper electric wire, small Brass gear, consumed
handhelds and default output state. Existing D177 and sensor consumers are reused.
Compilation, 391 focused unit tests, official 38-JSON generation with a zero-diff
repeat, and final 24 new native cases plus four unchanged Tachometer regressions
pass. The initial native marker timeout and incorrect chest-capacity fixture
failure remain recorded; both bounded fixtures were corrected and all 28 cases
passed in a fresh world. Merged PR474 actual-supplier integration subsequently
passes all 51 native cases (28 B04 + 23 B02), double-run 51,831-content-file
zero-diff datagen and full test/build (5,027 tests, zero failures/errors/skips).
Hosted CI/final-head dual review remain gates; no whole-B04 closure is asserted.
Upstream10000/10003/12141 and material manufacture stay B02 dependencies; the
PR474 repair is now consumed unmodified from merged main. Tachometer31019 is unchanged, Geiger is B08,
and MP01/manual-visual boundaries remain separate. See the
[stage report](../archive/testing/B04-SENSOR-ASSEMBLY-RESET-2026-10-21.md).

## B03 Custom Gearbox implementation candidate — 2026-10-22

Thirteen exact source box identities now have dedicated signed-RU routing, paid gear/axis tools, cover control, assembly item/world persistence, actual Tachometer output/rating, source assemblies and reload-owned six-face models. This supersedes the historical gearbox DROP_PENDING runtime branch only as candidate code, not as a delivered or survival-closed claim. D189 explicitly documents numeric/self-return safety, paid magnifier diagnostics and short-acceptance scheduling differences; D186 converges only the shared block cover bridges.52 double axle identities and156 old shell JSONs stay unchanged; newly supplied medium machine recipe outputs are assembly intermediates, not operational transport axles. Historical verification failures, actual recovered native/datagen receipts and still-pending final-head test/build/review gates are recorded individually in the [stage report](../archive/reports/B03-CUSTOM-GEARBOX-STAGE-2026-10-21.md). Issue350/B03 remain open; MP01 and manual client NOT_OBSERVED retain their boundaries.

## D188 compatibility rows — DROP_PENDING and registration omission (2026-10-24)

Owner-confirmed option 1 on #495: the two external-mod compatibility families are
not ported and are omitted from modern registration, not merely left unimplemented.

| Family | Catalogue rows | Legacy contract | Resolution | Modern registration |
| --- | --- | --- | --- | --- |
| `buildcraft_compat` | 10071–10075 (5) | BuildCraft `buildcraft.api.power.ILaserTarget` | `DROP_PENDING` (D188) | none |
| `flux_compat` | 11001–11005, 11011–11015, 11021–11025, 11031–11035, 11101–11105, 11111–11115, 11161–11165 (35) | CoFH Redstone Flux via `ITileEntityEnergyFluxHandler extends cofh.api.energy.IEnergyHandler` | `DROP_PENDING` (D188) | none |

The rows remain in `machine-catalog.json` / `machine-catalog.tsv` and in
`006-t127e-machines.json` as migration evidence. Their historical PNG textures
stay packaged; generated blockstate/model/item-model/loot-table JSON is not
emitted, and no block, BlockItem, family BlockEntity or creative-tab entry exists.
`MachineFamily#isModernRegistrationEligible()` is the single predicate used by the
registration and datagen paths, and `CompatibilityMachineOmissionTest` asserts the
40 IDs, the two absent family types and the retained native Tap/Nozzle rows.

Not covered: the 172 `MultiTileEntityBasicMachine` rows keep their ordinary
machines and the `EnergyCompat`-gated optional branch is untouched; the 15 rows
found by the #495 audit (IC2/OpenBlocks/AppleCore hard-dependency classes) are a
separate follow-up. Viewing these rows as a presentation target is not progress.

### B01 advanced manufacturing dependency — 2026-10-27 (candidate)

| Contract | Implementation / evidence | Status |
| --- | --- | --- |
| Seven advanced native output families, exact counts/energy/fluids | `B02AdvancedManufacturingRecipes`, core tests and `B02AdvancedManufacturingSourceParityTest` | Candidate; prerequisite source forms in #512 |
| Paid empty emitter/motor/socket/drill-tip crafting; material/cable identity | `B02AdvancedManufacturingRecipeProvider`, provider/source tests; official datagen twice, zero second output delta | Provider2/2PASS; source crafting/head2/2PASS |
| Real native green/red lenses require one, consume zero | bounded `OtherEarlyMachineRuleDefinitions` additions; `B02AdvancedManufacturingLensTest` |3/3PASS; native pending |
| Manufacturing→controller+9heads+35walls→natural deposit | `B02AdvancedManufacturingGameTests`, `B01ManufacturedBedrockDrillGameTests` | Compiles; native pending |
| Physical eviction and independent-process continuation, no duplicate output | `B01ManufacturedBedrockDrillLifecycleGameTests` | Compiles; native pending |
| Fresh-world survival acquisition of upstream materials/tools/machines/energy | Not established by supplied-input fixture | OPEN; no package completion |

Full candidate test/build and native evidence are tracked in
[the stage report](../archive/reports/B02-ADVANCED-MANUFACTURING-2026-10-27.md), not inferred
from the separately attributed baseline5128/5137 test receipts.

## B01 iron hand-tool dependency checkpoint — 2026-10-27

Scope #514 permits the seven source hand-tool recipes needed by advanced emitter
crafting, without broad B02 resumption. Candidate implementation and exact
method-level acceptance are recorded in
[the hand-tool report](../archive/reports/B02-HAND-TOOL-SUPPLY-2026-10-27.md). This checkpoint has not
passed generation/tests/native/review/CI; supplied raw inputs and placed fixtures
are not natural acquisition or full B01 survival closure. The dependent #511
advanced-manufacturing stage retains its own evidence and merge gates.


### B01 hand-tool prerequisite update — 2026-10-27 17:06 UTC

The seven source recipes passed official double-generation with zero second-run
delta and focused source/provider checks; #511 has since merged. #516 registers
the exact three Iron/Wood audit contracts, and #517 registers the source-padded
file-head transaction correction. Loader_Tools304's leading blank column and
non-mirror contract are preserved rather than changed to evade the real native
failure. The initial hosted audit failure and native TAKE failure remain in the
[stage report](../archive/reports/B02-HAND-TOOL-SUPPLY-2026-10-27.md), together with concrete
method reachability and current pending native/restart/final CI/review gates.
No complete natural-resource or full B01 survival closure is claimed.


### B01 Redstone Alloy consumer prerequisite — 2026-10-27

Scope #518 merged3605c2e66a8cc355897f56b5e9d0ae58f7455c0a registers only the
existing crystallisation-crucible map alias and focused source/runtime tests.
Classification: TRANSLATE_MODEL for catalog-to-canonical map identity;
KEEP_LOGIC for unchanged Loader_Recipes_Other685/689 and
Loader_Recipes_Handlers644/637 recipes. Existing forms and publication are reused.
Candidate acceptance is one paid72000-tick boule process across independent JVMs,
then actual cutters yielding32tiny gem plates and4tiny dust residues. Gas,
molten alloy/seed, machines and energy are supplied boundaries, not acquisition.
[The stage report](../archive/reports/B02-REDSTONE-CRYSTAL-SUPPLY-2026-10-27.md) tracks concrete methods and pending gates.
This checkpoint is not a native/full-CI pass or complete B01 survival closure;
B00 remains complete and broad B05/B07 cryo-tower work is outside this scope.

### B04 fluid-pipe contact stage (2026-10-29, candidate)

The registered three-production-file stage adds the missing fluid dispatch to
actual block collision, gates on the existing CONTACT_DAMAGE flag, uses retained
thermal state with multiplier 1 and cap 5, and reuses actual heat/frost protection.
All 280 identities and existing transport/save semantics remain unchanged.
Candidate validation and exact limitations are recorded in
`reports/B04-PIPE-CONTACT-SCOPE-2026-10-29.md`; this is not COMPLETE_ON_MAIN.
Dried foam, leakage/meltdown and whole-package closure remain open; MP01 and the
B12 cold-GAS prerequisite retain their existing independent ownership.

### B04 gas-leak functional stage candidate (2026-10-29)

Catalog fluid pipes admit non-gas-proof gas and leak up to 8 mB per occupied
channel per tick before ordinary distribution. Leakage preserves complete fluid
components in the existing world garbage pool, rolls back rejected ownership
transactions, contributes to transfer readings, and applies the source thermal
range using existing modern protection. Actual 329 K registered gas exercises
this path. Evidence: `reports/B04-FLUID-PIPE-GAS-LEAK-STAGE-2026-10-29.md`.

This is a review candidate, not COMPLETE_ON_MAIN or whole-B04 completion.
Ordinary removal recovery, foam, melting/fire and acid/plasma/magic hazards remain
open. Existing admission guards for those unimplemented hazards remain; B12 cold
GAS and independent MP01 stay outside this stage.

### B04 ordinary fluid-pipe removal recovery candidate (2026-10-29)

Ordinary catalog-pipe removal preserves neighbor transfer, then deposits remaining
fluid into the existing garbage pool with exact component/quantity accounting.
No-neighbor, partial-neighbor, garbage-bin and one/four/nine-channel player-removal
cases belong to this stage's acceptance. Existing pool save/load is exercised;
a serialization round trip is not a process restart. Pool rejection restores only
the helper's debit; it does not cancel destruction or promise arbitrary external
reentrant recovery. See
`reports/B04-FLUID-PIPE-REMOVAL-RECOVERY-STAGE-2026-10-29.md`.

Candidate status only, not COMPLETE_ON_MAIN or whole-B04 closure. Foam, melting/
fire, remaining hazard admission/effects, B12 cold gas and MP01 remain separate.

### B04 fluid-pipe overtemperature implementation candidate (2026-10-30)

Catalog pipes now admit overtemperature fluid and perform source-ordered ignition
/1-in-100 per-channel melting, including retained-hot empty channels. All remaining
components go to the existing garbage pool before fire replacement; no neighbor
flush, duplicate disposal or throughput inflation. Rejection prevents destruction.
Native fixtures cover 1/4/9 channels, concrete fire identities, natural ticker and
physical unload/D171 reset. Other hazard guards remain. This supersedes the
overtemperature admission/melting gap in prior stage notes, not whole-B04 status.
Foam, other hazardous-fluid effects, B12 and MP01 remain separate. Evidence:
`reports/B04-FLUID-PIPE-OVERTEMPERATURE-STAGE-2026-10-29.md`.

### B04 catalog-pipe plasma leakage candidate — 2026-11-03

`MultiTileEntityPipeFluid.onServerTickPre` plasma admission and gas/plasma ordered
leakage are implemented in the bounded #564 product candidate. Both real catalog
plasmas use original-sample classification, independent proofs, 8 then 64 mB
component-preserving disposal and existing range effects before overtemperature.
Modern ownership rejection remains exact rollback; zero remainder still runs
its plasma effect. Full/native validation and independent review status are
tracked in the [stage report](../archive/reports/B04-FLUID-PIPE-PLASMA-LEAK-STAGE-2026-10-30.md).
Not COMPLETE_ON_MAIN; no all-native/B04 completion or survival plasma acquisition
claim, and no change to pending acid, magic, foam, B12 or MP01 boundaries.

### B04 catalog-pipe acid leakage candidate — 2026-11-03

Acid admitted to catalog pipes follows prior gas/plasma branches with a 16 mB
committed debit, chemical range effect and independent corrosion roll; all
remaining channels recover before air replacement. Chemical immunity and poison
follow pinned source with locally registered biochem/universal equipment. This
candidate retains magic admission guards and leaves magic effects, foam, actual
acid acquisition and whole-B04 completion open. See the stage report for actual
validation and independent review status.


## B02 instrument manufacturing handoff — 2026-11-05

Current source snapshot: main `58d69e6640049c964ef83f22123d44ab757729d2`; documentation
scope [#588](https://github.com/gt6-modern/gt6-modern/pull/588). This supplements,
without rewriting, the dated 2026-10-23 B04 nineteen-sensor dependency record.
[#527 merged receipt](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/docs/coordination/CLAIMS.md#L8534) and
[#529 merged receipt](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/docs/coordination/CLAIMS.md#L8660) establish the
subsequently delivered manufacture of handheld10000/10003 and compact12141.
[B02ThermometerAcquisitionGameTests.paidThermometerReadsMoldThenPaysForPlacedB04Sensor](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ThermometerAcquisitionGameTests.java#L50)
uses paid10000 to read1360K, consumes it in B04 assembly and observes the placed
sensor reading fire. [B02ElectricalInstrumentAcquisitionGameTests.paidElectrometerAndT6FeedRealB04ElectricSensor](https://github.com/gt6-modern/gt6-modern/blob/58d69e6640049c964ef83f22123d44ab757729d2/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ElectricalInstrumentAcquisitionGameTests.java#L54)
and `paidCompactLvWithTinAndT6FeedsRealB04LaserSensor` (L65) feed paid10003/12141
into actual B04 sensors, asserting wire/battery/lamp behavior and7 EU/16 LU.
Refined inputs, T6 and chemistry remain supplied interfaces, not complete
natural-resource, low-tier-circuit or chemical self-supply. No tests rerun;
B02 remains ACTIVE, #537 DEFERRED, #519 native WAIVED and MP01 separate.

## B03 boiler family integration — 2026-12-24

| Scope | Source / target | Evidence and boundary |
| --- | --- | --- |
| Ordinary and strong single-block boiler 1200–1212, 1250–1262 | Loader_MultiTileEntities 551–579; MultiTileEntityBoilerTank to existing SteamBoiler and SurvivalSteamRuntime | 26 legal paid source patterns absent in actual baseline with paid positive control; candidate source/recipe test, 26 generated recipes, all 181 variant host cases and existing 66 survival-steam cases pass. Full Java regression 6402 passed; corrected complete build and all five dedicated cases passed: 26 real paid TAKEs, restored-pressure removal in ordinary/strong, and actual placed ordinary/strong natural coal/water/steam consumer chains with same-server NBT continuity. |
| Legacy-modern save transition | Existing Bronze compatible snapshot and NBT; new variant identity-bounded persistence | Invalid/paid raw generic saves remain quarantined, validated empty old state only may migrate; unit tests cover stale handlers/cover retention, and actual ordinary/strong same-server NBT continuity passed; no two-process native restart or external RU output claim. See [stage report](../evidence/reports/B03-BOILER-FAMILY-STAGE.md). |

This is bounded stage evidence; B03 stays ACTIVE, not all power/steam/maintenance
parity. Existing unrelated rows and declared interfaces remain unchanged.

## B02 steel ore and wood machine acquisition — 2026-12-24

| Scope | Source / target | Actual evidence and scope boundary |
| --- | --- | --- |
| Steel tier-two five early processors 20012/20022/20042/20052/20062 | Loader_MultiTileEntities 1295,1301,1307,1313,1319; existing paid source crafting and BasicProcessingMenu | Pre-change real Bronze controls paid, five legal Steel grids absent without debit. Post-change real ten legal grids paid; six incorrect materials rejected without debit and all five obtained machines physically placed. |
| Actual processing | Existing Shredder/Crusher/Lathe/Sifting/Cutter routes; lawful side and 128 input packets | Refined copper fraction outputs, crushed copper, oak sticks, copper dust and redstone-alloy plate residues and water debit were actually observed. [Stage evidence](../evidence/reports/B02-STEEL-ORE-WOOD-ACQUISITION-2026-12-24.md) records exact source recipes/timing/energy and latest gates. |

Supplied legal components, tools, stock and external power remain fixtures;
B02 stays ACTIVE. No change to #537 deferral, #519 waiver, B03 or MP01.

## B03 electric solar sky-source parity — 2026-12-24

| Scope | Pinned behavior / target | Measured evidence |
| --- | --- | --- |
| Solar panel top sky, existing first/neighbor/600-tick cache | Legacy MultiTileEntitySolarPanelElectric generateEnergy and TileEntityBase01Root getSky; modern synchronous loaded sky-source column | Pre-change actual stale light was latched after opaque roof invalidation and emitted 16 extra EU. New actual unchanged roof placement/removal test passed; glass direct sky stayed open, stone direct column closed while delayed liveSky was still true, actual sink stopped at 32 EU and emitted 0, immediate restoration resumed. Actual manual Nether test emitted zero. |
| Existing receiver and control boundaries | Existing front/other face, no receive capability, validated empty-hand toggle | Three original real native controls passed, focused 54 passed. Full final combined gate and exact timestamps are in the [stage evidence](../evidence/reports/B03-SOLAR-SYNCHRONOUS-SKY-SOURCE-2026-12-24.md). |

This is named native acceptance, not a retest of the entire historical
weather-batch run or total B03/MP01 closure.

## B02 steel finishing and wash acquisition — 2026-12-24

| Legacy ID | Source acquisition and runtime contract | Actual measured evidence |
| --- | --- | --- |
| 20292 → 20082 | Paid Steel workbench → Sluice → Centrifuge, legal side and real loaded recipes | 900 mB water, 2,304 RU each, actual purified copper fed into centrifuge for nine tiny centrifuged copper; permitted random secondary products checked, single collection. |
| 20512 | Paid Steel sanding machine; sandstone and required parts, legal RU | Copper ingot → copper stick and two small copper dust (one allowed random outcome), 4,096 RU. |
| 20552 | Paid Steel pressure washer; medium pipe and StainlessSteel rotor, legal RU | Cherry log → beam_2 variant 3 and bark dust, exactly 200 mB water and 1,024 RU. |

Eight legal Bronze/Steel controls and six invalid no-preview/no-debit
controls passed. Full source, generated, named native and integration proof
in [stage evidence](../evidence/reports/B02-STEEL-FINISHING-WASH-ACQUISITION-2026-12-24.md).
Independent input fixtures; no complete progression/MP01/B02 signoff.

## B03 metal solid burning-box paid runtime — 2026-12-24

| Source | Scope/contract | Evidence |
| --- | --- | --- |
| 1100–1112, 1150–1162 | All 26 source rate/efficiency rows, no unpaid catalog-shell production, valid fuel/ash sides, top HU | Actual native and per-ID focused evidence in the [runtime report](../evidence/reports/B03-SOLID-METAL-BURNING-BOX-RUNTIME-2026-12-24.md). |
| 1102 and 1199, new variant saves | Retain old formats and paid state; only exact empty legacy generic shell migrates; identity/foreign/unreadable retained | Focused persisted-state and native controls in the same report. |

Registered fixtures do not establish normal survival workbench acquisition.

## B03 metal solid burning-box acquisition — 2026-12-24

| Source | Contract | Evidence |
| --- | --- | --- |
| 1100–1112 and 1150–1162 | PCP/PwP/BBB, exact registered own plate/quintuple, ANY.Cu double/dense, actual tool and brick-block payment | 26 canonical recipe outputs, official double generation, source/provider, actual paid workbench and obtained runtime receipts in the [stage report](../evidence/reports/B03-SOLID-METAL-BURNING-BOX-ACQUISITION-2026-12-24.md). |

Separate phase, supplied upstream parts; no B03/MP01 closure.

## B02 tier-two paid acquisition and processing stage — 2026-12-24

| Source identity | Verified paid obtained-host route |
| --- | --- |
| 20232 Steel Press | Actual workbench TAKE, placement spent the item, top KU size128, 64×16=1024 paid/used, plastic/quartzite → one 30000 substrate. |
| 20162 MV Canner | Actual workbench TAKE, placement spent the item, rear south EU size128, 128×16=2048 paid/used, component11000 + 1000mB helium-neon → one 11006 laser, 1mB retained from 1001mB. |
| 20332 T2 Laser Welder | Actual workbench TAKE, placement spent the item, top LU size128, 128×16=2048 paid/used, six bronze plates and two long rods → one bronze casing. |

The 3 lower-tier paid controls retained, 7 invalid mixed grids no preview/no debit, all 4 dedicated cases passed with saved markers. Both official datagen passes stable (three new files, then zero). See [exact stage evidence](../evidence/reports/B02-PRESS-MV-CANNER-WELDER-ACQUISITION-2026-12-24.md). Supplied legal parts and energy are fixtures, not entire upstream survival availability, B04 or MP01 completion.

## B03 source-paid liquid burning box runtime — representative actual server acceptance

| Identity | Empty HU | Actual diesel mB | HU delivered above | HU retained | Paid total |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1402 | 0 | 2 | 360 | 120 | 480 |
| 1404 | 0 | 3 | 480 | 192 | 672 |
| 1452 | 0 | 7 | 1440 | 240 | 1680 |
| 1459 | 0 | 55 | 15360 | 2240 | 17600 |

Sixteen natural ticks, all wrong receivers zero; actual fuel capacity and exact simulation/drain, gas/water rejection, front paid ignition, paid CO2 extinguisher, NBT state restoration and no output after extinguishing, source mouth obstruction and carpet/chest fire, and exact reversible tap/funnel payment witnessed. Three native cases saved green on exact combined source, earlier red baseline preserved. See [stage evidence](../evidence/reports/B03-LIQUID-BURNING-BOX-RUNTIME-2026-12-24.md). Runtime stage only; 22 source-bound definitions, not 22 independent native observations or survival acquisition. B03 remains ACTIVE.

## B02 Titanium core paid acquisition stage — 2026-12-24

Actual native products: shredder refined copper dust, crusher two crushed copper, lathe two oak sticks, sifter three copper dust, buzzsaw eight tiny redstone-alloy gem plates plus tiny dust with source water, compressor dense bronze plate, rolling mill steel plate, roll bender curved bronze plate, roll former four bronze rails, cluster mill four bronze foil, wiremill two copper wires. Every host actually paid through survival workbench and spent in placement; exact nominal 512 tier/side/input/energy conservation and one output pickup. 13 native green markers, 11 lower controls and 12 wrong controls, only 11 new recipes then second run zero writes. See [actual stage evidence](../evidence/reports/B02-TITANIUM-CORE-ACQUISITION-2026-12-24.md). Scope stage only; supplied materials and B03 energy are fixtures, no B04 or MP01 claim.

## B03 gas burning boxes paid fuel — representative actual server acceptance

Actual native registered 1602/1604/1652/1659 no longer emit unpaid HU when cold; all six world gas ports, phase rejection and paid front ignition validated, fuel consumption and HU conserved 1152=360+792 / 1075=480+595 / 2304=1440+864 / 18432=15360+3072; wrong receiver 0, immediate off and reconstructed on without ignition. Liquid control and three #898 native tests passed. Definitions source-bound for 22 gas identities, only four distinct native representatives. [Stage evidence](../evidence/reports/B03-GAS-BURNING-BOX-RUNTIME-2026-12-25.md). Runtime stage only; B03 remains ACTIVE.

## B02 titanium finishing and washing — source-paid runtime witness

Four Titanium identities 20083/20293/20513/20553 are source-shaped paid acquisition routes, with actual acquired machines used for sluice→centrifuge, copper sanding, cherry debarking. [Native paid evidence](https://github.com/gt6-modern/gt6-modern/pull/909#issuecomment-8045298386), [report](../evidence/reports/B02-TITANIUM-FINISHING-WASH-ACQUISITION-2026-12-25.md). Existing B02 source/behavior classification retains the narrower stage; B02 remains ACTIVE.

## B03 source-paid fluidized-bed runtime — representative actual server acceptance

Exact 26 source definitions consume the reviewed 37 paired FM.FluidBed rows; actual four hosts 9002/9004/9052/9059 have zero cold/incorrect-side HU, six fluid/five non-front item ports, source rate/efficiency, and paid 1 dust+72mB calcite from real stock with 1+72 retained; HU conserved 90000=1440+88560 /84000=1920+82080 /90000=5760+84240 /120000=61440+58560. Actual tiny charcoal pair 1+8mB and once-only front ash retrieval, plus real Petroleum Coke source pair 1+18mB conserved and pending dark ash, verified. Front tools, missing/partial/blocked inputs, actual transaction rollback and paid/ash NBT reconstruction passed; existing Liquid/Gas native controls preserved. [Native and full evidence](../evidence/reports/B03-FLUID-BED-BURNING-BOX-RUNTIME-2026-12-25.md). Four unique source hosts, not 26 individual native proofs or upstream/survival acquisition; B03 remains ACTIVE.

## B03 liquid burning box source-paid assembly and obtained-host operation

22 exact ordinary/dense source identities have survival paid workbench routes, original exact live liquid runtime preserved. [Actual native eight-case PASS](https://github.com/gt6-modern/gt6-modern/pull/917#issuecomment-8049259589) exercises 22 paid, 24 paid controls, 100 wrong grids plus four obtained-host diesel/heat conservation paths, old five tests re-run. [Stage report](../evidence/reports/B03-LIQUID-BURNING-BOX-ACQUISITION-2026-12-25.md) preserves earlier red fixture diagnosis and corrected exact source; not entire B03 or upstream fuel/MP01.

## B02 TungstenSteel tier-four core source-paid stage

All eleven source tier-four machines 20014/20024/20044/20054/20064/20104/20114/20124/20134/20144/20154 restore exact acquisition and real processing from actually obtained paid hosts. [Actual native 26-case result](https://github.com/gt6-modern/gt6-modern/pull/924#issuecomment-8051479256), [stage report](../evidence/reports/B02-TUNGSTENSTEEL-CORE-ACQUISITION-2026-12-25.md). No production runtime changes. Existing 13 Ti cases re-verified, no structural clone; fixture inputs do not prove upstream material, complete B02 or MP01.

## B03 source electric-heater contact — actual native red→green

Five actual paid electric heaters 10001/10002/10003/10004/10005 retain EU→front HU32→16/128→64/512→256/2048→1024/8192→4096, wrong receiver zero and real rotated IV payment. Former active contact all-zero red becomes real damage1.6000004/6.4/10/10/10 after 12 paid EU packets each, cold0 with independently real paid HOT control. Actual LV no receiver paid32 EU, emitted0 but contact1.6, source immediate stopped protection, real same-world history reconstruction/resume and exactly63 remaining natural inactive checks after history2 to cold0. Existing fire resistance/full heat hazmat protections and LV waste/stoppedV0/V1/transformer/HOT native cases pass. Modern typed identity-bound activity persistence differs from pinned non-writing trinary save by [D200](DECISIONS.md#d200--identity-bound-paid-electric-heater-history-survives-modern-savereload); old versionless data loads valid converter fields but not unbound heat history, real V0 regression corrected without changing old tests. [Actual native+full evidence](../evidence/reports/B03-ELECTRIC-HEATER-CONTACT-RUNTIME-2026-12-25.md). Contact runtime stage only, not B03 completion, acquisition or client/geometry parity.

#926 actual dedicated-server movement proof: five paid front depths .125 and source damage1.6/6.4/10/10/10, cold/protected/stopped0, closed back/west/top depth0/damage0, rotated IV new front. [Standalone native8/8](https://github.com/gt6-modern/gt6-modern/pull/923#issuecomment-8052949215); [exact integrated native8/8](https://github.com/gt6-modern/gt6-modern/pull/923#issuecomment-8054025104). [Fresh exact integrated Java 6518 and build/CRC PASS](https://github.com/gt6-modern/gt6-modern/pull/923#issuecomment-8054807574).

## B03 gas burning box — obtained source-paid installation

22 exact ordinary/dense gas source workbench identities, source-specific shape distinct from liquid, source legal two arsenic registered item pipes. [Real native eight-case PASS](https://github.com/gt6-modern/gt6-modern/pull/927#issuecomment-8055232597), [stage report](../evidence/reports/B03-GAS-BURNING-BOX-ACQUISITION-2026-12-25.md) documents 22 paid plus 24 paid controls, 122 wrong controls and four actually acquired gas hosts real fuel/heat conservation. Existing five runtime witnesses revalidated; supplied parts/fuels not complete B03/MP01.

## B03 fluidized-bed burning box — obtained source-paid installation

26 exact ordinary/dense FluidBed workbench identities, source-specific shape distinct from solid/liquid/gas. [Real native thirteen-case PASS](https://github.com/gt6-modern/gt6-modern/pull/931#issuecomment-8057955071), [stage report](../evidence/reports/B03-FLUID-BED-BURNING-BOX-ACQUISITION-2026-12-25.md) documents 26 target and 28 control real payments, 182 wrong controls and four actually obtained and spent representative hosts real item/calcite, upper/retained heat and pending source ash, extra separately obtained tiny ash once. All four old FluidBed runtime and five prior controls revalidated. Supplied assembly/fuel fixtures, not full B03/MP01.

## B02 TungstenSteel finishing and washing — obtained source-paid installation

Four fixed source tier4 identities, exact workbench material/shape/tool/pipe, four Ti paid controls and 12 wrong cases zero debit. [Fourteen actual native combined PASS](https://github.com/gt6-modern/gt6-modern/pull/935#issuecomment-8060912298), [stage evidence](../evidence/reports/B02-TUNGSTENSTEEL-FINISHING-WASH-ACQUISITION-2026-12-25.md) records actual machine placement, source 2048 RU packet/energy conservation, copper chain nine tiny centrifuged, copper stick/residue, cherry beam/bark and exact water; eight older Steel/Ti and two Mixer cases revalidated. Explicit supplied parts/raw material/energy fixtures, not whole B02/MP01.

## B03 electric heater — obtained source-paid installation

Five exact source workbench identities; six legal grids (both LV copper variants) actual paid, 35 invalid no debit, both real positive controls. [Actual ten native cases](https://github.com/gt6-modern/gt6-modern/pull/946#issuecomment-8062853964), [stage report](../evidence/reports/B03-ELECTRIC-HEATER-ACQUISITION-2026-12-25.md): real acquired items consumed in placement, rated EU32/128/512/2048/8192→front HU16/64/256/1024/4096, wrong HU0/retained EU0, rotated IV and natural acquired LV active contact. Original eight #923 native cases unchanged and passed; full6529/build/CRC verified. Supplied registered components, tools and external legal EU, not whole upstream production/B03/MP01.

## B02 Squeezer — four actual obtained source installations

Four source tiers 20071–20074, exact real workbench payment including three Steel alternative/mixed source grids and 20 rejection controls. [Actual thirteen-case native](https://github.com/gt6-modern/gt6-modern/pull/953#issuecomment-8064482061) and [stage report](../evidence/reports/B02-SQUEEZER-ACQUISITION-2026-12-25.md) document four actually obtained hosts paid 1024/1024/1024/2048 KU, used1024 each and retained0/0/0/1024, one real slimeball→250mB once at bottom only. Four earlier supplied-host cases unchanged, four prior actual paid Compressor processing controls revalidated. Supplied assembly/input/energy fixtures, not complete B02/MP01.

## B03 electromagnet — actual source-paid bipolar runtime

Five registered supplied-item placements formerly failed. [Actual changed native witness](https://github.com/gt6-modern/gt6-modern/pull/954#issuecomment-8071164754) verifies all five real items consumed and rated EU32/128/512/2048/8192 → real positive/negative MU16/64/256/1024/4096 opposite receiver pair, wrong0/retained0, source small-packet waste and single deduction across receiver count, existing mode8 via legitimate paid inputs. Eight heater and thirteen B02 controls revalidated in this actual receipt. [Stage report](../evidence/reports/B03-ELECTROMAGNET-RUNTIME-2026-12-25.md) records actual latest asset-only input parity, approved explicit native/recipe evidence reuse versus fresh affected current checks; 6541 zero failures/errors/skips, official datagen, build and CRC. Supplied item fixture, not real acquisition, active visual parity or whole B03/MP01.


## B02 Dryer — exact supplied-host fluid direction repair

Four source Dryer20311–14, actual L190 natural128 ticks ×16 HU, paid2048/retained0, one rubber log→one dry log and actual TOP64mB distilled once, wrong faces0. Rotated east actual two legal mineral-water inlets5+5, illegal four fills0, paid256HU and actual TOP8 only, inverted shutter retains internal8 until removal and then no duplicate. [Real native twenty-case receipt](https://github.com/gt6-modern/gt6-modern/pull/956#issuecomment-8069447908) and [stage report](../evidence/reports/B02-DRYER-FLUID-DIRECTION-2026-12-25.md) distinguish exact final input parity/native and recipe evidence reuse from fresh current asset-affected groups; actual 6542 checks/build/CRC. Five previous generic fluid and ten MU/heater controls passed. No acquisition or automatic transfer claim, no whole B02/MP01.

## B03 electromagnet — obtained source-paid installation

Five exact source workbench identities. [Actual combined native22](https://github.com/gt6-modern/gt6-modern/pull/967#issuecomment-8072802977) and [stage report](../evidence/reports/B03-ELECTROMAGNET-ACQUISITION-2026-12-25.md) record nine legitimate survival grid TAKEs, 62 no-debit negatives, two paid controls, five additional obtained items spent in actual placement then rated EU32/128/512/2048/8192 → real signed ±16/64/256/1024/4096 MU, retained/wrong0. Existing #954 two plus #923 eight native controls and ten actual B02 integration controls unchanged PASS, 6545 full tests/build/CRC. Supplied components/tools external EU, not whole upstream B03/B04/MP01.

## B02 Dryer and mechanical Mixer — obtained source installations

[Actual native22](https://github.com/gt6-modern/gt6-modern/pull/973#issuecomment-8074177584) and [stage report](../evidence/reports/B02-DRYER-MECHANICAL-MIXER-ACQUISITION-2026-12-26.md): 24 lawful real survival workbench payments,64 wrong grids no debit and four real paid controls. Four actual acquired and spent Dryer hosts natural128×16 HU, paid2048/retained0, actual one dry log and top distilled64mB once. Four actual acquired and spent mechanical Mixer hosts natural16×16 RU, paid/retained256/0,256/0,512/256,2048/1792, one pearl dust + blaze→one ender-eye dust once. Existing supplied/negative/direction/cover/other controls passed; current asset-only integration explicit exact-domain machine/recipe/native reuse plus fresh affected regression6551 and build/CRC. Supplied component/input/energy fixtures, not legacy implicit high-tier overclock, whole B02 or MP01.

## B03 Electric Engine — source rear admission, paid natural signed output

Five supplied actual registered placed Engine10011–15 items, true finite Squeezer receivers: rated EU32/128/512/2048/8192→actual front KU16/64/256/1024/4096, wrong sides0. LV partial16 retained then one16 KU; double64 two natural ticks, no receiver same one-rate debit; 80 actual paid pulses2560 EU→1280 KU sign46+/34−. Actual source subminimum dissipates, stop/resume and same-identity reconstructed negative phase/state/control tested. [Actual standalone native16](https://github.com/gt6-modern/gt6-modern/pull/976#issuecomment-8074676794), [actual latest-current native15](https://github.com/gt6-modern/gt6-modern/pull/976#issuecomment-8076119785) and [stage report](../evidence/reports/B03-ELECTRIC-ENGINE-PAID-RUNTIME-2026-12-26.md): 6560 checks/build/CRC. D205 notes old generic mode migration/overload and nominal capacity limits. Supplied host/energy fixtures, not acquisition, UI, cold restart or whole B03/MP01.

## B02 higher Oven, Press and Extruder — obtained source installations

[Actual native16](https://github.com/gt6-modern/gt6-modern/pull/978#issuecomment-8076683762) and [actual Engine-integrated native12](https://github.com/gt6-modern/gt6-modern/pull/978#issuecomment-8078077640): 32 lawful real survival grid payments,51 wrong no debit and three old paid controls. Seven actual acquired and spent: three Ovens each raw iron/copper natural16×16 HU=256 each and one respective ingot once; two Press top KU source substrate natural64×16, paid/retained1024/0 and2048/1024, output1; two Extruders natural plan2158×96=207168 HU, measured elapsed2160 incl settling, four WSteel ingots→gear1/real die10023 retained, no duplicate. Eight old adjacent actual standalone cases source-identical retained; four current Engine primary controls freshly passed. [Stage report](../evidence/reports/B02-OVEN-PRESS-EXTRUDER-ACQUISITION-2026-12-26.md) records actual current datagen,6564 checks/build/CRC. No claim that source implicit higher-tier overclock/upstream production or whole B02/MP01 is complete.

## B03 Thermoelectric Cooler — actual paid separate counted CU/HU

Five actual supplied placed source Coolers10161–65 with real Freezer and Boiler: EU32/128/512/2048/8192 → both CU and HU8/32/128/512/2048, retained0, opposite axial inputs reject0. True direct receiver count/size discriminators; LV mode8 64 paid → two actual natural single waste deductions32 then0, twin8+8 then cumulative16+16, blocked front still real rear HU, rotated true Dryer HU count8 then16. Independent actual covers, live stale handle revalidation, paid stopped same-ID reconstruction and reopen real output without duplication. Old LV cold crucible and adjacent converter controls remain green. [Actual standalone20](https://github.com/gt6-modern/gt6-modern/pull/982#issuecomment-8078456452), [current actual integrated12](https://github.com/gt6-modern/gt6-modern/pull/982#issuecomment-8079806794) and [stage report](../evidence/reports/B03-THERMOELECTRIC-COOLER-PAID-RUNTIME-2026-12-26.md) document 6569 checks/build/CRC. Supplied host/energy/cover fixtures, no acquisition, upstream, all thermal families, exact source overload or B03/B04/MP01 claim.

## B02 mechanical Loom and Laminator — obtained source installations

[Actual native11](https://github.com/gt6-modern/gt6-modern/pull/988#issuecomment-8080877689) and [actual integrated native13](https://github.com/gt6-modern/gt6-modern/pull/988#issuecomment-8081133071): 63 representative real source workbench payments,68 wrong no debit and two real old controls. Eight actual acquired/spent: Loom20211–14 lateral RU live source0744 natural16×16, paid/retained256/0,256/0,512/256,2048/1792, four strings→white wool1; Lam20391–94 bottom counted HU live source0190 catalogue KU numeric host HU, natural16×16, paid256/retained0 each, resin+piston→sticky piston1. Exact real once-only payouts and wrong input/face/family/simulation controls. Two prior supplied native cases retained unchanged; four primary Cooler cases freshly pass. [Stage report](../evidence/reports/B02-LOOM-LAMINATOR-ACQUISITION-2026-12-26.md) records separate actual6570 codec checks, official generation8→0/current0 and recovered6572 fresh checks/build/CRC. No upstream, all source recipes, implicit tier overclock, whole B02 or MP01 claim.

## B03 Electric Dynamo — actual source paid rear signed output

Actual supplied Dynamo10111–15 with real sign-sensitive Mixer20351–55: rated ±RU32/128/512/2048/8192 → actual signed EU±22/88/352/1408/5632; accepted cumulative absolute44/176/704/2816/11264, wrong front/lateral RU0, actual receptive lateral EU0, retained0. LV mode8 actual −64 → two real −22 pulses retained32→0, positive simulation no mutation then actual+32 resets +22. Real rejected-full positive preserves paid negative, live held rear after rotation and closed shutter rejects, real stopped same-ID reconstruction drains prior paid32 as +22 (transient sign default), resumed actual negative then positive cumulative110 no duplicate. [Actual standalone native23](https://github.com/gt6-modern/gt6-modern/pull/991#issuecomment-8082605739), [actual current joint12](https://github.com/gt6-modern/gt6-modern/pull/991#issuecomment-8083029371), [stage report](../evidence/reports/B03-ELECTRIC-DYNAMO-PAID-RUNTIME-2026-12-26.md) record current full6577/build/CRC and durable raw checkpoints. Source rejected-edge deviation explicitly D207; supplied host/energy fixtures, not acquisition, source tool/UI or independent cold-process restart/whole B03/MP01.

## B02 Magnetic Separator — actual tiny SluiceSand paid source runtime

[Actual #995 mixed red](https://github.com/gt6-modern/gt6-modern/pull/995#issuecomment-8083682335) both map keys no source match/real menu rejected material, top MU32 retained/no plan. [Actual #998 native4](https://github.com/gt6-modern/gt6-modern/pull/998#issuecomment-8084156771): supplied/spent LV Separator20301 now exact canonical source0051 selector0, signed actual top nominal32 MU, natural16×16, paid256/retained0, actual tiny SluiceSand1 consumed, actual naturally rolled persisted output matches real typed bounded menu payout exactly once. Wrong input/form/face/family/undersized and simulation no debit. One real tiny dust observed, no forced RNG/distribution claim. Prior LV Polarizer source714 actual 144×16 paid2304 and magnetic iron plate1, two prior Magnet supplied/acquired bipolar receipts fresh green. [Stage report](../evidence/reports/B02-MAGNETIC-SEPARATOR-SOURCE-RECIPE-2026-12-26.md) records independent pure seven-draw source checks and current6580 fresh regression/build/CRC. No acquisition, other map rows, all tiers or whole B02/MP01 claim.


## B03 Electric Motor — actual source default signed paid nonfront output

Actual supplied Motor10021–25 with real independent signed Mixer20181–84/84 and receptive lateral Loom20211–14/14: rated ±EU32/128/512/2048/8192 from rear positive and side negative → actual front signed RU±16/64/256/1024/4096, cumulative absolute32/128/512/2048/8192, retained0/lateral RU0, all30 correct face simulations/no debit and real front/wrong-family reject0. LV mode8 actual −32×2 → −16 then −16 retained32→0, positive simulation nonmutation, actual +32 resets +16; no receiver same one debit/no output. Real rejected-full positive retains paid negative, held lateral now front/closed lateral shutter reject; valid same-ID stopped reconstruction drains prior paid32 as +16 transient default, resumed actual negative then positive cumulative80/no duplicate. [Actual standalone native26](https://github.com/gt6-modern/gt6-modern/pull/1001#issuecomment-8084966449), [actual current integrated native7](https://github.com/gt6-modern/gt6-modern/pull/1001#issuecomment-8085574425), [stage report](../evidence/reports/B03-ELECTRIC-MOTOR-PAID-RUNTIME-2026-12-26.md) record all old adjacent converter/axle and actual B02 integration controls, fresh full6586/build/CRC and durable raw proof. D208 explicitly deliberate accepted-only edge; no source reversal/tool/visual/acquisition, cold-process restart, whole B03/B04/MP01 claim.

## B02 Polarizer and Magnetic Separator — actual acquired source runtime

[Actual standalone native15](https://github.com/gt6-modern/gt6-modern/pull/1003#issuecomment-8086023291) and [current actual integrated native18](https://github.com/gt6-modern/gt6-modern/pull/1003#issuecomment-8086770571): all ten fixed legal real survival workbench payments, 80 wrong no debit and two prior paid controls. Five earned Polarizers20221–25 spent and placed, source714 natural 144×16 MU: actual paid/retained2304/0,2304/0,2560/256,4096/1792,8192/5888; one iron plate→magnetic plate1. Five earned Separators20301–05 spent and placed, source0051 canonical natural16×16 MU: paid/retained256/0,256/0,512/256,2048/1792,8192/7936; one tiny SluiceSand consumed each; typed persisted naturally rolled output and actual menu once match, no forced result or distribution claim. Standalone acquired Aluminium actual all-empty, independent integrated five tiny stone dust1. Actual wrong input/form/side/family/undersized and simulation no debit, repeat0; original supplied2/Magnet2 and primary Motor3 fresh PASS. [Stage report](../evidence/reports/B02-POLARIZER-MAGNETIC-SEPARATOR-ACQUISITION-2026-12-26.md) records current fresh6589/build/CRC. No upstream acquisition, all source processing routes, whole B02/B03/B04 or MP01 claim.

## B03 Electric Motor — actual source acquisition and default paid runtime

[Actual native6](https://github.com/gt6-modern/gt6-modern/pull/1011#issuecomment-8088086641): 11 valid survival workbench source grids consumed real parts and physical screwdriver400, 87 invalid grids unchanged and two prior controls paid once. Five actual earned Motors10021–25 spent on placement, true nonfront ±EU32/128/512/2048/8192 paid and real front signed RU±16/64/256/1024/4096 received, retained0, no wrong-side output/simulation debit/repeat. Direct signed Mixer and lateral Loom controls plus prior three default native cases and finite axle/pump witness preserved. [Stage report](../evidence/reports/B03-ELECTRIC-MOTOR-ACQUISITION-2026-12-26.md) documents actual focused75, current fresh6592, official datagen5→0 and build/dual JAR CRC. Supplied lawful component and energy fixtures not upstream closure; reversal remains separately diagnosed, no global or package parity claim.

## B02 six high-tier Laser Engraver/Welder — earned and spent source installations

[Actual native15](https://github.com/gt6-modern/gt6-modern/pull/1016#issuecomment-8089409619): 149 representative source workbench payments, 72 invalid no debit and two genuine prior MV controls. Six actual earned/spent hosts: Engraver20323–25 top LU64×256=16384 paid/used, retained0 each, exact source154 typed ruby plate_gem consumed1 and emerald lens catalyst unchanged, actual30402 payout1; Welder20333–35 top LU128×16=2048 used, paid/retained2048/0,2048/0,8192/6144; exact source361 six bronze plates+two long rods consumed, actual bronze casing_machine1. Five wrong energy faces absent, wrong EU/undersized and simulation no debit; actual wrong paired inputs retained without plan/output, once-only exact native payout. Six previous supplied and two MV acquired native controls freshly pass. [Stage report](../evidence/reports/B02-HIGH-TIER-LASER-ACQUISITION-2026-12-26.md) separates actual native149 from codec754 and current full/build/CRC; no upstream component/automatic sided transfer/all source processing/whole B02 or MP01 claim.

## B03 Electric Motor — actual paid reversal tool and signed runtime

[Standalone native8](https://github.com/gt6-modern/gt6-modern/pull/1018#issuecomment-8089983721), [current native10](https://github.com/gt6-modern/gt6-modern/pull/1018#issuecomment-8090683232): actual ordinary noncreative actor paid magnifier1, wrong saw/broken wrench no payment, two wrench actions actual damage100 each cleared real stored32 with no subsequent free payout. Reversed actual ±32 EU→∓16 RU, same-ID saved reversal reconstructed and actual +32→−16, second toggle restored +32→+16. Old turbine tools, five earned Motor runtime and six earned high-tier Laser witnesses actual pass. Current applicable 6601 tests (6133 prior actual unchanged-input checks, corrected migration/localization468 fresh), corrected complete build and dual JAR CRC passed after actual generated metadata obstruction, exact reviewed changes preserved. [Detailed evidence](../evidence/reports/B03-ELECTRIC-MOTOR-REVERSAL-2026-12-26.md). Not cold restart, UI, all B03/B04/MP01 or upstream fabrication.

## B02 compact Motor/Piston — actual paid acquisition and earned component chain

[Standalone native6](https://github.com/gt6-modern/gt6-modern/pull/1022#issuecomment-8091222902), [current native8](https://github.com/gt6-modern/gt6-modern/pull/1022#issuecomment-8092428031): 13 representative paid target grids, 54 wrong no debit, two true paid controls, five actual earned Motor12001–05 cursor-transferred into matching Piston12061–65, paid screwdriver400, one output each and no repeat. Two current B03 reversal/turbine controls also pass. Advanced provider5→15 recipes, ordinary provider unchanged; [report](../evidence/reports/B02-COMPACT-MOTOR-PISTON-ACQUISITION-2026-12-26.md) records exact source, codec tests, official 10→0 generation, fresh6604 regression and complete build/dual JAR CRC. No upstream component materials, downstream machine acquisition or package/MP01 completion.

## B03 Electric Dynamo — actual source acquisition and earned signed runtime

[Actual standalone native6](https://github.com/gt6-modern/gt6-modern/pull/1030#issuecomment-8093660297), [current native8](https://github.com/gt6-modern/gt6-modern/pull/1030#issuecomment-8093844116): all11 lawful physical survival workbench grids paid eight components and screwdriver400, wrong87 unchanged, two old real controls. Exact five earned Dynamos10111–15 actually spent on registered placement, rear ±RU32/128/512/2048/8192→real front ±EU22/88/352/1408/5632, cumulative44/176/704/2816/11264 retained0; no wrong-side/family/simulation debit, lateral output or repeat. Old supplied paid runtime modes/reload and finite axle water controls preserved; concurrent six B02 compact acquisition and paid tiers verified on current. Fresh current6607, complete build/dual CRC pass. [Detailed evidence](../evidence/reports/B03-ELECTRIC-DYNAMO-ACQUISITION-2026-12-26.md). No upstream component/energy manufacture, complete B03/B04/MP01 or cold-process claim.

## B02 Electric Loom — actual paid acquisition and earned compact Motor-to-processing

[Actual original native14](https://github.com/gt6-modern/gt6-modern/pull/1041#issuecomment-8095319160) and [fresh current native14](https://github.com/gt6-modern/gt6-modern/pull/1041#issuecomment-8192111647): all five lawful source workbench targets paid exact seven physical components plus hammer400/wrench800, 50 wrong no debit, two prior paid controls. Each actual earned pair of compact Motors was transferred by cursor and both consumed, the correct tier Loom20361–65 acquired/placed once, processed four string into one white wool with natural32 ×16 EU =512 used and retained only real paid surplus. Five supplied counterparts and Bronze earned Loom plus two actual prior Dynamo witnesses also pass. [Evidence](../evidence/reports/B02-ELECTRIC-LOOM-ACQUISITION-2026-12-26.md): historical exact five official generated recipes and fresh current 61 focused plus 6634 total checks, complete build/dual JAR CRC. No all-component manufacturing, destructive overvoltage, whole B02/B03/B04, MP01 or cold process claim.

## B03 Electric Engine — actual source acquisition and earned kinetic output

[Actual #1062 native19](https://github.com/gt6-modern/gt6-modern/pull/1062#issuecomment-8193990624): legal11 actual paid target1, exact seven physical inputs + hammer400/wrench800, 87 wrong unchanged, two genuine prior paid controls. All five earned Engines10011–15 spent1→0 and real rear EU32/128/512/2048/8192 produced actual front KU16/64/256/1024/4096, wrong KU0, retained0, no repeat. Original supplied five-tier, partial, natural signed piston, stop/reload and finite Motor→axle→water controls preserved. [Details](../evidence/reports/B03-ELECTRIC-ENGINE-ACQUISITION-2026-12-26.md) document actual generated/focused/fresh full/build evidence and scope limitations. Not all upstream material fabrication, cold process or whole package.

## B03 Thermoelectric Cooler — actual source acquisition and earned twin thermal output

[Actual #1062 native19](https://github.com/gt6-modern/gt6-modern/pull/1062#issuecomment-8193990624): 32 legal target1, seven physical inputs and wrench800/wirecutter400, 58 wrong unchanged, two actual prior controls. Five earned Cooler10161–65 actual placed/spent1→0; actual lateral EU32/128/512/2048/8192 yielded front CU and rear HU each8/32/128/512/2048, counted output twice per-family, retained0 and no repeat. Prior supplied twin, blocked/absent receiver, independent cover/reload and actual Cooler→Crucible control pass; six Loom adjacent regressions also pass. [Details](../evidence/reports/B03-THERMOELECTRIC-COOLER-ACQUISITION-2026-12-26.md) document actual generated/focused/fresh full/build evidence and limits. No upstream manufacture, entire B03/B04/MP01/independent cold restart claim.

## B02 Electric Sifter — actual paid acquisition and earned compact Motor/Piston-to-processing

[Actual native16](https://github.com/gt6-modern/gt6-modern/pull/1065#issuecomment-8196923155): five lawful source targets paid, 60 wrong grids no debit, two genuine prior controls. Each actual earned two compact Motors was used to obtain two physical compact Pistons, then both transferred into and consumed by the lawful Sifter workbench grid. The earned Sifter20371–75 placed/spent once and same actual host processed one copper pebbles into three copper dust with natural3072×16 EU=49152 paid/used, retained0, signed rated rear packets only, wrong faces/family/undersized/simulation/wrong ingot no debit/output, no repeat; five supplied counterparts, Bronze acquired Sifter and four B03 Engine/Cooler controls pass. [Evidence](../evidence/reports/B02-ELECTRIC-SIFTER-ACQUISITION-2026-12-30.md) records two official data generations, fresh focused67/full6643, complete build and dual CRC. No upstream materials/energy manufacture, entire B02/B03/B04, MP01 or cold process claim.

## B02 Electric Mixer — actual paid acquisition and earned compact Motor-to-processing

[Actual native18](https://github.com/gt6-modern/gt6-modern/pull/1076#issuecomment-8201460408): five lawful source targets paid,60 wrong grids no debit,two genuine prior controls. Each actual earned compact Motor transferred by cursor into and consumed by lawful Mixer source grid; each actual earned Mixer20351–55 placed/spent once and same real host processed pearl dust1+blaze powder1→eye dust1 with natural32×16 EU=512 used, actual paid/retained512/0,512/0,512/0,2048/1536,8192/7680, signed rated bottom only, wrong other faces/family/undersized/simulation/wrong input no debit, actual payout once/no repeat. Four original supplied upper cases, existing LV supplied baseline, five current B03 Transformer and two prior Sifter controls pass. [Evidence](../evidence/reports/B02-ELECTRIC-MIXER-ACQUISITION-2026-12-30.md) records actual source/generation/validation. No upstream material fabrication, entire B02/B03/B04, independent MP01 or cold process claim.

## B02 Electric Slicer — actual paid acquisition and earned compact Piston/Conveyor-to-processing

[Actual native15](https://github.com/gt6-modern/gt6-modern/pull/1086#issuecomment-8204263753): twenty legal source targets paid,55 wrong grids no debit,two genuine prior paid controls. Each of five actual earned chains uses three independent paid Motors to obtain exact Piston and existing B04 Conveyor, those physical components transfer through cursor and are consumed in the earned Slicer payout/placement. Five earned and five supplied machines actual L420 paper1 + exact unchanged Grid Blade10902, natural16×16=256 EU used, actual paid/retained256/0,256/0,512/256,2048/1792,8192/7936 and exact nine tiny paper plates once; rear signed EU only, wrong sides/types/undersize/simulation/missing or wrong blade/paper no debit. Four adjacent current controls green; [actual full](https://github.com/gt6-modern/gt6-modern/pull/1086#issuecomment-8205133535) 6657 fresh tests plus build/dual CRC. [Report](../evidence/reports/B02-ELECTRIC-SLICER-ACQUISITION-2026-12-30.md) bounds proof to source and earned actual processing, not upstream raw/circuit/blade production, B04 cover installation, whole B02/B03/B04, MP01 or cold restart.

## B03 Long Distance Transformer Endpoint — source acquisition and actual earned placement only

[Actual native10](https://github.com/gt6-modern/gt6-modern/pull/1090#issuecomment-8205582084): five exact endpoint10064–68 real paid TAKE with four independently earned same-tier Transformer10044–48 and four insulated cable28419, physical wirecutter400, all45 wrong actual no debit,25 real upstream controls. Five separate earned endpoints using20 additional paid upstream items then consumed1→0 in real survival placement with exact registered identity and FRONT UP. [Actual full6660/build/dualCRC](https://github.com/gt6-modern/gt6-modern/pull/1090#issuecomment-8206385710), zero failures/errors/skips. **PASS scoped source acquisition/placement**; linked source runtime/metadata graph/payment/distance, upstream raw component fabrication, B04/MP01/cold-process/whole B03 remain unclaimed. [Detailed report](../evidence/reports/B03-LONG-DISTANCE-TRANSFORMER-ACQUISITION-2026-12-30.md).

## B02 upper Electric Canner — actual paid acquisition and lawful earned processing

[Actual native7](https://github.com/gt6-modern/gt6-modern/pull/1095#issuecomment-8206801217): nine actual lawful workbench paid, thirty wrong no debit, two existing lower paid controls. Each upper host earned two independently paid Motors→two actual Pumps→actual acquired/placed Canner, natural L401 128×16 EU=2048, actual 1000mB helium-neon consumption/typed residual1mB, input11000 consumed and one output11006, no repeat. Three adjacent current controls pass. [Actual full](https://github.com/gt6-modern/gt6-modern/pull/1095#issuecomment-8207590376) 6663 fresh tests plus build/dual CRC. [Report](../evidence/reports/B02-UPPER-ELECTRIC-CANNER-ACQUISITION-2026-12-30.md) bounds proof to acquisition and lawful processing, not independent #1091 RED fluid-side/input-capacity, upstream gas/circuit/raw fabrication, B04 installation/transport, whole packages, MP01 or cold restart.

## B02 Electric Canner — actual source fluid-side/input-capacity correction

[Actual native10](https://github.com/gt6-modern/gt6-modern/pull/1099#issuecomment-8209003168): 120 distinct five-tier/four-facing/six-face actual source probes all matched; forty legitimate input1mB exact, eighty non-input no debit, forty output-only int-max, forty front/rear absent; correct input bases and actual published source gas maximum1000. Five actual independent lawful L401 hosts natural2048 EU, exact gas1000 consumed/typed1 retained and one output; five adjacent earned/MV/persistence/Dryer/B03 controls pass. [Focused42](https://github.com/gt6-modern/gt6-modern/pull/1099#issuecomment-8208872282) includes dynamic per-fluid/current map and old valid oversized component saves, output transaction fixture; [full6672/build/dual CRC](https://github.com/gt6-modern/gt6-modern/pull/1099#issuecomment-8209589975) passed. [Report](../evidence/reports/B02-ELECTRIC-CANNER-FLUID-BOUNDARY-2026-12-30.md) bounds correction to observed #1091 input-side/capacity, not legacy aggregate tank cardinality, broader source fluid-map admission, automatic transfer, real fluid-output recipe, whole packages, B04 or MP01/cold restart.

## B02 upper compact Emitter and Sensor — actual source workbench payments

[Actual native7](https://github.com/gt6-modern/gt6-modern/pull/1113#issuecomment-8211698901): eight exact canonical paid and eight actual alternative paid, original 80 wrong grids unchanged/no debit, two LV source controls paid, no duplicate output or tool debit; five adjacent actual controls pass. [Actual full6680/build/dual CRC](https://github.com/gt6-modern/gt6-modern/pull/1113#issuecomment-8212355514) confirms source-scoped regression. **PASS scoped eight component acquisitions**; [evidence](../evidence/reports/B02-UPPER-EMITTER-SENSOR-ACQUISITION-2026-12-30.md) preserves actual Emeradic correction and bounds to supplied raw physical inputs, not earned upper Nanofab, B04/B05, whole package, MP01 or cold restart.

## B02 upper Electric Nanofab — earned component source acquisition and lawful L825

[Actual native12](https://github.com/gt6-modern/gt6-modern/pull/1116#issuecomment-8212971877): four canonical actual paid, 40 wrong no debit and existing LV control; four separate supplied-host lawful runtime controls and four separately earned compact Emitter/Sensor→Nanofab true placement and natural256×16EU=4096 paid processing, exact physical selector unchanged, carbon1 consumed, graphene1/repeat0. Three adjacent actual controls pass. [Fresh full6684/build/dual CRC](https://github.com/gt6-modern/gt6-modern/pull/1116#issuecomment-8213823506), no failed/error/skip. **PASS scoped upper four source acquisition and earned lawful processing**, [evidence](../evidence/reports/B02-UPPER-ELECTRIC-NANOFAB-ACQUISITION-2026-12-30.md); other registered raw inputs supplied, no full raw supply chain or B04/B05/whole package/MP01/cold restart claim.

## B02 intermediate finished circuit production — 2026-12-30

| Contract | Observed exact evidence | Status |
| --- | --- | --- |
| L613/L689/L730/L731/L736 five current source rows, existing L616/L691/L737 retained | [Original corrected native diagnosis](https://github.com/gt6-modern/gt6-modern/pull/1119#issuecomment-8214579440) distinguished four source-absent partial or refused admissions and one admitted idle, then [product native11](https://github.com/gt6-modern/gt6-modern/pull/1124#issuecomment-8216101025) actual five paid recoveries + three old controls + eight no-wrong-debit controls | PASS scoped source |
| Three separate actually earned T3/T4/T5 production chains | Four actual returned paid parts→actual returned paid board→actual Bath for each, 2048KU, typed73→1mB, output once | PASS supplied raw/hosts and runtime views only |
| Dynamic domain data and exact source parity | Two official datagen exits0, both written0/unchanged manifests, focus17/17; [full](https://github.com/gt6-modern/gt6-modern/pull/1124#issuecomment-8216758545) 6691/6691/build/dualCRC | PASS tested tree |
| Unsupported material forms, other families, raw supply and package closure | No invented Si/Ge tiny gem form, no B04/B05 or general runtime/change to other alternatives | NOT CLAIMED |

[Detailed evidence](../evidence/reports/B02-MIDDLE-FINISHED-CIRCUIT-PRODUCTION-2026-12-30.md). Final latest review/CI and actual merge pending on scope receipt; B02 remains ACTIVE.

## B02 four Crystallisation Crucible source acquisition — 2026-12-30

| Contract | Observed evidence | Status |
| --- | --- | --- |
| Exact source20251–54, physically supported variants | [#1128 actual diagnostic](https://github.com/gt6-modern/gt6-modern/pull/1128#issuecomment-8217258906):12 absent/no debit,44 wrong and one true paid control. [#1133 native5](https://github.com/gt6-modern/gt6-modern/pull/1133#issuecomment-8218847736):12 actual paid,44 wrong no debit,adjacent1 paid, four actual returned machine placements exact ID/material/map | PASS bounded source and placement |
| Current official generated/source/codec and grouped regression | 4 exact added, second written0; focus63; [full6697/build/dualCRC](https://github.com/gt6-modern/gt6-modern/pull/1133#issuecomment-8219519198) all groups/build exit0, packaging-only wrapper97 retained and separate independent recovered archive0 | PASS actual tested inputs; wrapper distinction retained |
| Own supplied Quartz/Iridium, processing and broader package | Supplied actual inner tool machines/parts only, prior 20251 L685 distinct two-process receipt, no upper runtime rerun or proof | NOT CLAIMED |

[Detail](../evidence/reports/B02-CRYSTALLISATION-CRUCIBLE-ACQUISITION-2026-12-30.md). Final latest exact review/CI and actual merge pending; B02 remains ACTIVE.

## B02 Quartz and Iridium inner crucible source acquisition — 2026-12-30

| Contract | Observed evidence | Status |
| --- | --- | --- |
| Exact source1018/1039 immediate acquisition | [#1136 actual diagnosis](https://github.com/gt6-modern/gt6-modern/pull/1136#issuecomment-8220055075)18 absent/no debit,16 wrong,2 actual controls. [#1139 native3](https://github.com/gt6-modern/gt6-modern/pull/1139#issuecomment-8220765457)18 actual paid,16 wrong no debit,2 actual paid controls, two actual earned placements exact smeltery/thermal profile, all three separate saved green markers | PASS bounded source/placement |
| Official source generation, codec/focused and complete fresh regression | Two exact added recipes/second written0; focus63; [full6700/build/dualCRC](https://github.com/gt6-modern/gt6-modern/pull/1139#issuecomment-8221618380) every fresh group and build0, initial disk wrapper98 separately retained, exact continuation0 | PASS actual tested inputs |
| Full raw supply/heat/downstream | Actual supplied physical inputs, no newly tested heat process or downstream acquired-machine lifecycle | NOT CLAIMED |

[Detail](../evidence/reports/B02-INNER-CRUCIBLE-ACQUISITION-2026-12-30.md). Latest final review/CI pending; B02 remains ACTIVE.

## B02 four Smelter source acquisition and earned placement — 2026-12-30

| Contract | Observed actual evidence | Status |
| --- | --- | --- |
| Exact20241–44 source | [#1142 diagnosis](https://github.com/gt6-modern/gt6-modern/pull/1142#issuecomment-8223297234)12 absent, 52 no-debit controls, 2 existing paid controls; [#1144 native5](https://github.com/gt6-modern/gt6-modern/pull/1144#issuecomment-8223783102)12 paid,52 no debit,2 true controls and four exact separately earned placements1→0 | PASS finite source/placement |
| Source generation/codec/full | Four exact resources, second written0, focus63, [6705 fresh/build/dualCRC](https://github.com/gt6-modern/gt6-modern/pull/1144#issuecomment-8224706731), all exits0 | PASS actual tested input |
| Inner1043 source/heat and downstream | Registered supplied1043, no own acquisition or heat/processing run | NOT CLAIMED |

[Detail](../evidence/reports/B02-SMELTER-ACQUISITION-2026-12-30.md). Latest exact review/CI and actual merge pending; B02 remains ACTIVE.

## B02 TaHfC inner crucible and highest Smelter earned dependency — 2026-12-30

| Contract | Observed actual evidence | Status |
| --- | --- | --- |
| Exact own1043 acquisition and highest existing20244 earned dependency | [#1147 diagnosis](https://github.com/gt6-modern/gt6-modern/pull/1147#issuecomment-8225242803)1 absent/8 wrong no debit/2 genuine controls, [#1150 native3](https://github.com/gt6-modern/gt6-modern/pull/1150#issuecomment-8225807870)1 paid/8 wrong/2 true controls plus two independent earned cases: specialized1043 placement and actual separate earned1043→20244 paid placement | PASS bounded source and earned transfer/placement |
| Datagen/codec/full | One exact new generated recipe, second written0; focus63, [full6708/build/dualCRC](https://github.com/gt6-modern/gt6-modern/pull/1150#issuecomment-8226802770), every group0, first disk guard98 preserved separately and remaining exact continuation0 | PASS actual tested input |
| Plate raw synthesis and heat/processing | Physical supplied TaHfC plates and other parts, no raw alloy/plate production or HU/processing asserted | NOT CLAIMED |

[Detail](../evidence/reports/B02-TAHFC-INNER-CRUCIBLE-ACQUISITION-2026-12-30.md). Latest exact review/CI and actual merge pending; B02 remains ACTIVE.

## B02 four Smelter source fluid and qualifying heat boundary — 2026-12-30

| Contract | Verified evidence | Status |
|---|---|---|
| TOP valid intake, dynamic aggregate cap and source-relative RIGHT output | [#1153 pre-change actual RED](https://github.com/gt6-modern/gt6-modern/pull/1153#issuecomment-8227537390); [#1156 actual native14](https://github.com/gt6-modern/gt6-modern/pull/1156#issuecomment-8229613084) eight actual paid Cu/Fe8mB each, HU2048 each, RIGHT8/wrong0/repeat0; actual input cap2000, wrong water rejected, own same-world control | PASS bounded four exact identities |
| Minimum heat new-plan and saved compatibility | Actual four min−1 inputs unchanged then +1 consumes once; explicit old-schema fixture retains exact water57 while actual paid legal Copper1→Annealed1 recovered RIGHT; focused live index/aggregate/mixed/overcap/old active controls all green | PASS bounded, not historical cold world |
| Current regression and packaging | [Full actual6722/1330, all0/build/dual CRC](https://github.com/gt6-modern/gt6-modern/pull/1156#issuecomment-8230713891), earlier unaffected light3485 and corrected fresh machine/rest; original machine1 failure separately preserved | PASS actual tested inputs |
| Upstream raw metallurgy, exact legacy timing/output tank topology, full package or MP01 | No new acquisition/raw synthesis or cold/multiplayer claim | NOT CLAIMED |

[Detailed actual evidence](../evidence/reports/B02-SMELTER-FLUID-BOUNDARY-2026-12-30.md). Latest exact review/CI and actual merge pending; B02 remains ACTIVE.

### B02 Autocrafter20341–45 source-workbench acquisition

**PASS bounded** source crafting and actual earned survival placement for all five exact source IDs; [report](../evidence/reports/B02-AUTOCRAFTER-ACQUISITION-2026-12-31.md) physical 43 lawful paid/60 wrong no debit, actual canonical 20 earned Robot Arm controls and five independent 3-Arm target placements (35 actual earned Arms total, 48 paid targets), native11 all0, official generation+5/zero old bytes, full6733/build/dual CRC. Supplied alternate components explicitly distinguished. **DEFER/SEPARATE_SCOPE** automatic crafting engine, power and side runtime, installed Robot Arm/transport behavior, upstream raw synthesis, MP01 and whole B02.

### B02 Roasting Oven20171–74 physical source acquisition

**PASS bounded** exact source crafting and four independent actual paid survival placements; [report](../evidence/reports/B02-ROASTING-OVEN-ACQUISITION-2026-12-31.md) records 12 lawful actual paid and 48 wrong no debit, 10 genuine Dryer/Smelter paid controls, 16 paid targets/four actual returned item placements, native10 all0, official datagen+4/zero previous generated bytes changed, fresh full6736 and actual build/dual CRC. **DEFER/SEPARATE_SCOPE** B05 Roasting chemistry, processing/heat/fluid/runtime, B04 pipe manufacture, upstream material synthesis, MP01 and whole B02.

### B03 twenty-eight catalog Steam Engine source acquisition

**PASS bounded** all 28 exact normal/strong catalog source identities: [report](../evidence/reports/B03-CATALOG-STEAM-ENGINE-ACQUISITION-2026-12-31.md), 70 actual lawful payments/280 wrong no debit,58 paid controls including two per target,98 total paid targets and28 independent actual returned-item survival placements, native34 all0, official generated+28/zero old bytes and full6739/build/dual CRC. Accepted #1166 paid runtime unchanged/not rerun, no new high output proof, external HBM, B04/B05/B06/upstream manufacture, MP01 or whole B03.

### B02 Burner Mixer20521–24 physical source acquisition

**PASS bounded** exact source manufacturing and four independently paid actual survival placements: [report](../evidence/reports/B02-BURNER-MIXER-ACQUISITION-2026-12-31.md),12 actual lawful paid/48 wrong no debit,10 genuine adjacent controls,16 total target paid outputs and four exact placements, native10 all0, official gen+4 unchanged prior bytes, full6742/build/dual CRC. **DEFER/SEPARATE_SCOPE** D132 ignition, B05 chemistry/processing, HU/RU/fuel/runtime, B04/B06/upstream synthesis, MP01 or whole B02.

### B02 Boxinator20581–85 / Unboxinator20591–95 physical source acquisition

**PASS bounded** exact source manufacturing and ten independent earned survival placements: [report](../evidence/reports/B02-BOXINATOR-UNBOXINATOR-ACQUISITION-2026-12-31.md),70 actual lawful paid/100 wrong no debit, two genuine prior paid controls,80 total actual target payments including20 earned-component targets and60 explicitly supplied alternate pairs, native22 all0. Official gen+10 unchanged prior bytes; prior exact fresh full6749/build/dual CRC; latest independent domain combined90+3 focused and zero gen with unchanged B02 inputs. Runtime/packaging processing, transport, upstream materials, MP01 and whole B02 separate.

### B03 Electric CO2 Laser10101–05 physical source acquisition

**PASS bounded** exact source crafting and five separate real paid survival placements; [report](../evidence/reports/B03-ELECTRIC-CO2-LASER-ACQUISITION-2026-12-31.md),37 actual lawful paid/30 wrong no debit,12 genuine paid prior controls,42 total target payments, native12 all0, exact five generated additions/no changed old recipe bytes, focused89; prior exact fresh full6767/build/dual CRC and subsequent independent B06 integration focused38 plus official generation consistency. Registered CO2 Emitter11008 supplied; emitter production, laser operating behavior/Flux/Absorber, B04/transport, upstream owners, MP01 and whole B03 not established by this scope.

### B02 LV Electric Autocrafter20341 physical used-paper admission

**PASS bounded** genuine used7011 special slot39/player40, actual cursor and shift/reopen retrieval, blank/wrong without debit, exact detached captured persistence and once-only physical removal. [Report](../evidence/reports/B02-LV-AUTOCRAFTER-BLUEPRINT-ADMISSION-2026-12-31.md); source table paid one owned log→two planks once, adjacent Mixer paid512/used512 one Eye dust once; focus65/native2 saved PASS and actual integrated full6794/1355 XML all zero, forced reviewed-content verification, 4877 PXL and dual JAR CRC. Ordinary oak ingredient REJECTED returned exact; autonomous crafting/processing/extraction NOT_TESTED, detached save not installed-world restart. Higher tiers/USB, B04/transport, other domains, MP01 and whole B02 remain separate.

### B03 Electric CO2 Laser10101–05 paid subminimum EU source runtime

**PASS bounded** on exact product a252693b/tree aa0e3146: [report](../evidence/reports/B03-ELECTRIC-CO2-LASER-PAID-RUNTIME-2026-12-31.md), five historical RED now actual native PASS markers; ten genuine paid calibration controls; cold/existing-buffer subminimum consumed1/no credit; actual nominal FRONT LU16/64/256/1024/4096, lateral/retained/no-sink/repeat0. Focus30 and exact full6790/1353 XML all0, forced verifier/build/dual CRC. Independent current-main integration remains separate. Supplied host/cell, not earned-host operating proof; upstream emitter, B04, Absorber acquisition, MP01 and whole B03 not claimed.

### B02 LV20341 ordinary ingredient GUI versus live paper external admission

**PASS bounded** on exact `39e95fb61` tree `77edd8ea0`: [report](../evidence/reports/B02-LV-AUTOCRAFTER-ORDINARY-INGREDIENT-ADMISSION-2026-12-31.md), genuine physical source paper, 9/9 GUI accepts and returns exact owned ingredient, absent/mismatch external rejected, live valid match external accepted/recovered, removal immediately rejects; paper and outputs unchanged, target energy0. Actual native2 and focus42, full6794/1355 XML and build/dual CRC all0. Dynamic recipe execution/extraction, other tiers/USB/B04 and MP01/whole B02 separate; current-main integration verified separately before merge.

## B06 树木农业食物与蜂类 — 产品阶段证据（2026-12-31）

Stage evidence: [B06-P1-P2-PRODUCT-2026-12-31.md](../evidence/reports/B06-P1-P2-PRODUCT-2026-12-31.md). Bounded claims for
merged product-stage PRs through main `6a7415ca9` (#1243, #1245, #1261, #1263, #1265, #1268, #1273, #1275, #1276, #1279, #1281, #1283, #1284, #1287, #1291, #1294, #1305, #1308); wslc container compile + focused tests, the
`:neoforge:runData` output alignment, the full container `test build`, a dedicated-server `:neoforge:runServer` smoke and real-client Xvfb GUI screenshots with background pixel checks and a real-client save/reload round-trip were added,
while B06 remains ACTIVE and the full GameTest run is still owed (a container full run was attempted on 2027-01-01: 139 explicit batches ran with no failures, then `defaultBatch:0` slowed to 8-13 s per server tick inside B02/B04 `UniversalRecipeIndex.findMachineDriven` scans; stopped at 727 passed / 2 running / 1659 not started / 0 failed, so the full run is not complete).

| Contract | Verified evidence | Status |
|---|---|---|
| Bee core logic (workforce rng 10000 both tiers, advanced product rng 20000, Bumblelyzer completed→idle, family-3 fire ticks base*200) | #1194 (`d86e430a0`) core tests | PASS unit (CI L1) |
| Comb centrifuge rule catalog (20 rows) and replicateOrganic crop subset (60 rows × 4 variants) | #1195 (`4ab7bfa24`), #1200 (`4e559ce11`) core tests | PASS unit (CI L1) |
| G2 glowstone double-channel dedupe D221 (780 rule rows + 312 reviewed rows) | #1198 (`5094ca279`), `FoodPotionGlowstoneRuleTest` | PASS unit (CI L1) |
| Crop/seed legacy_oredict reachability: 9 vanilla crops/seeds + Candleberry cropCandle alias + 42 live/87 deferred guard | #1202 (`91064e591`), #1210 (`d04de80fb`), #1237 (`ab4622cdb`) | PASS bounded (unit; generated tree matches datagen output via #1263) |
| Bumbliary adapter robustness, automation extraction view, legacy menu slot permissions, break/sting rules | #1204 (`262ec7f5f`), #1211 (`8f31c1703`), #1212 (`76d659961`), #1208 (`8f0207a68`) | PASS bounded (unit) |
| Thermometer/scoop interactions, block & bee item tooltips (37 new lang keys), edible combs, hive dragon_immune & worldgen fidelity | #1213 (`f8c5132dc`), #1214 (`ea305abf1`), #1215 (`4574ebc59`), #1217 (`b6ddc8a3b`) | PASS bounded (unit; client visuals not run) |
| Bumblelyzer sided item/tank/energy access (facing-relative), input slot identity gate, rotation refresh; hive day/night sky-darken semantics | #1243 (`6571c19cf`), #1245 (`4a42127d9`), container `:neoforge:compileJava` + `BumblelyzerBlockEntityTest` / `BumbleHiveFeatureTest` | PASS bounded (unit + container compile; client visuals not run) |
| Bumblelyzer parallel 64 batch (legacy NBT_PARALLEL=64, voltage/resource/output-room caps, 16×copies per tick with unchanged duration, batch persistence, corrupt-pending fail-closed) | #1261 (`67eb6b1bc`), container `:core:test :neoforge:test --tests "*Bumblelyzer*"` (Logic 5 / Runtime 9 / BlockEntity 21 / Adapter 6) | PASS bounded (unit + container compile; client visuals not run) |
| Bumblelyzer GUI bee slot keeps full 64 stack for legacy parallel batching (plate/output gates unchanged) | #1265 (`ca1aa870a`), container `:neoforge:test --tests "*Bumblelyzer*"` (BlockEntity 21 / Menu 2 / Adapter 6) | PASS bounded (unit + container compile; client visuals not run) |
| Bumbliary / Bumblelyzer menu ContainerData sync and screen state readouts (DATA_COUNT=8, server-authoritative BE data with no-op set, client SimpleContainerData mirror, 14 new en_us/zh_cn GUI keys, coverage 16111) | #1268 (`01ffff97f`), container `:neoforge:runData` (written 3) + focused `:neoforge:test` (9 suites / 87 tests incl. BlockEntity, Menu, TranslationSplitGovernanceTest, GeneratedStarterResourcesTest) | PASS bounded (unit + container compile + datagen; GUI textures/client visuals not run) |
| Bumblelyzer visual state channel (idle/running/active → legacy overlay/overlay_running/overlay_active; machine_state blockstate; half-packet start gate; D222 below-half-packet fixed-rate continuation) | #1273 (`3f9d6c6c8`), container `:neoforge:runData` (5 blockstates + 10 new models) + focused unit/data tests (BumblelyzerBlockEntityTest 28, BeeFacingTest 6, BeeBlockAssetsTest 5); #1275 (`266282691`) `:neoforge:runGameTest` (2/2 real-ServerLevel tests passed) | PASS bounded (unit + datagen + real-ServerLevel GameTest; client visuals not run) |
| Bumble Hive storage contract: player harvest drops every stored stack once, non-player removal destroys contents without drops, no automated item capability on any side | #1276 (`26f730ff2`), container `:neoforge:runGameTest` with `b06` namespace (5/5 B06 tests passed; 3 new Hive GameTests) | PASS bounded (real-ServerLevel GameTest; client visuals not run) |
| Bee-machine GUI backgrounds: byte-identical CC0 legacy `Bumblelyzer.png` / `Bumbliary.png` imported as lowercase paths with provenance and canonical PXL sources/targets; Bumblelyzer slots at legacy 35/53/107,25 and 20×18 progress overlay; 36-slot Bumbliary uses the 9×4 basic background | #1284 (`a85bfeab0`), container `:neoforge:test --tests 'org.gt6modern.neoforge.block.Bumbliary*' --tests 'org.gt6modern.neoforge.block.Bumblelyzer*' --tests 'org.gt6modern.neoforge.data.PxlPixelLockTableTest' :neoforge:verifyPxl` (54 block tests + lock test pass; compilePxl/verifyPxl 4879 pixel-identical; 1m8s) | PASS bounded (unit + container compile + PXL verify; real Xvfb client GUI screenshots opened both menus and matched the backgrounds except hover highlight, extension fill/border and label-text pixels verified) |
| Bee-machine interaction and ticker: Bumbliary top-click-only menu opening with basic/advanced anger cooldown (6000/1200), Bumblelyzer side-click menu + survival break drops, registered server ticker advancing a placed Bumblelyzer | #1279 (`95fc97c83`), container `:neoforge:runGameTest` with `b06` namespace (9/9 B06 tests passed; final rerun 2m22s / 1.758 s; 4 new machine GameTests) | PASS bounded (real-ServerLevel GameTest; client visuals not run) |
| Queen sting and protection: unprotected survival player hit for 1 base bumble damage on top click (menu still opens, anger cooldown set); full insect hazmat prevents damage while menu/anger still run | #1281 (`8091715f7`), container `:neoforge:runGameTest` with `b06` namespace (11/11 B06 tests passed, 2.380 s; 2 new sting GameTests) | PASS bounded (real-ServerLevel GameTest; client visuals not run) |
| Hive worldgen pocket placement: enclosed stone pockets stock cave-species hives (princess/drone/comb), open or water-touching pockets are rejected without changing the host block, Overworld `placeCavePass` stocks the y=8 cave pocket, End stone pockets at y=16 stock End-species hives | #1283 (`0fcf4643b`), container `:neoforge:runGameTest` with `b06` namespace (final rerun 15/15 B06 tests passed, 2m39s / 2.659 s; 4 new worldgen GameTests) | PASS bounded (real-ServerLevel GameTest; client visuals not run) |
| Hive sky-exposure genes follow legacy `!hasNoSky && getPrecipitationHeight(x,z) <= y+5`: `DimensionType.hasSkyLight()` plus `Heightmap.MOTION_BLOCKING`, up to four blocks of cover still open sky; no-sky dimensions never open | #1291 (`564fc778d`), container `:neoforge:test --tests BumbleHiveFeatureTest` (10 tests, 0 failures) + `:neoforge:runGameTest` with `b06` namespace (16/16 B06 tests passed, 2.052 s; BUILD SUCCESSFUL 2m53s) | PASS bounded (unit + real-ServerLevel GameTest; full GameTest run still owed/blocked, client visuals not run for this delta) |
| Thermometer/scoop interactions on Bumbliary and hive: thermometer reads any side and sends the legacy chat payload without menu/anger/consumption or BE replacement, scoop is top-only and opens the scoop menu with survival anger vs creative no-anger, hive thermometer sends the biome reading and leaves the hive and BE intact | #1294 (`0322b60db`), container `:neoforge:runGameTest` with `b06` namespace (20/20 B06 tests passed; first run 1.703 s, post-review rerun 1.998 s / BUILD SUCCESSFUL 1m50s; 4 new tool-interaction GameTests assert chat payloads and InteractionResult) | PASS bounded (real-ServerLevel GameTest) |
| Bumbliary and Bumblelyzer item-capability registration (`Capabilities.ItemHandler.BLOCK`): Bumbliary exposes only its dead slots (insert refused, extract allowed, comb hidden); Bumblelyzer exposes input/output views by facing-relative sides plus the raw unsided inventory | #1308 (`6a7415ca9`), container `:neoforge:runGameTest` with `b06` namespace (22/22 B06 tests passed, 3.728 s; 2 new capability GameTests) | PASS bounded (real-ServerLevel GameTest) |
| Dedicated-server smoke (normal `:neoforge:runServer`, no GameTest harness) | #1284 tree (main `a85bfeab0`), container: BUILD SUCCESSFUL in 4m37s; `Done (17.240s)! For help, type "help"`; RCON 25596 `list`/`stop` accepted, overworld/nether/the_end saved, EXIT:0; 0 server-thread ERROR/FATAL or Exception lines | PASS bounded (dedicated-server boot/stop; full GameTest run not yet run) |
| Full container build and test suite | container `./gradlew --no-daemon --no-watch-fs --console=plain --continue test build` after installing git: BUILD SUCCESSFUL in 3m36s; 1360 suites / 6837 tests, 0 failures/errors/skipped (core 3011, neoforge 3320, migration-tools 503, localization-tools 3); verifyPxl 4877 pixel-identical; verifyPackagedData 9610 loot tables | PASS bounded (full container test/build; dedicated-server smoke, real Xvfb client GUI screenshots and real-client save/reload later passed; full GameTest run not yet run) |
| Generated tree matches datagen output (`:neoforge:runData` diff resolved; language catalog trailing-newline fix) | #1263 (`2759f6a58`), container `:neoforge:runData` (written 51,018; only two lang files differed and were fixed) + `TranslationSplitGovernanceTest`(5) / `GeneratedStarterResourcesTest`(28) | PASS bounded (generated tree verified; dedicated-server smoke, real-client GUI screenshots and save/reload later passed; full GameTest run still owed) |
| Real-client save/reload round-trip (server save/stop, restart same world, RCON block-data/blockstate check, reconnecting client GUI) | container `a85bfeab0` tree: Bumblelyzer diamond x7 (slot 2) and Bumbliary emerald x5 (slot 0) persisted; `facing=east,machine_state=idle` preserved and schema 1 returned; reconnected client screenshots `b06-bumblelyzer-reloaded-gui.png` / `b06-bumbliary-reloaded-gui.png` show 132 cyan diamond pixels at output slot (center (694,230)) and 66 green emerald pixels at slot 0 (center (488,140)); 0 server-thread ERROR/FATAL, no missing B06 resources | PASS bounded (real Xvfb client; full GameTest run still owed) |
| Cropnalyzer and crop watering-can behaviors | Legacy `Behavior_Cropnalyzer` / `Behavior_Watering_Crops` operate only on `ic2.api.crops.ICropTile`; B06 uses vanilla crops only (C1) and has no IC2 dependency -> D223 records both as PHASE_13_COMPAT/DROP_PENDING; no runtime behavior added | NOT CLAIMED for v0.x (PHASE_13_COMPAT/DROP_PENDING per D223; revisit only in an approved IC2 compatibility package) |
| G1 reviewed potion universal duplicate cleanup (D224 canonical batch-018, `form`/`formPath` normalized: 370 groups / 742 rows / 372 redundant removed; potion 760->388, global universal 1074->702, batchCount 22) | #1315 (PR), container `:migration-tools:generateReviewedContent` (digest f40c4597…) + `verifyReviewedContent` + `verifyProgressionReport` + focused/full tests | PASS bounded (reviewed data + generated snapshot + six batchId reports; B00 ledger/resolutions untouched) |
| ledger/resolutions terminal states, Food 20 / FL.Poison 4 / Crops 23 deferred, advanced Bumbliary 20-slot layout/background, #485, Bumblelyzer tiers 2-5, full GameTest run (attempted 2027-01-01; blocked by non-B06 B02/B04 machine tick scan cost; not complete) | See report §1/§5-§6 | NOT CLAIMED (Owner/B00/B02/B10 decisions or blocked) |

### B02 LV20341 actual single-ingredient paper powered dynamic output

**PASS bounded** exact source 750ec87e/treeb5e5341c: [report](../evidence/reports/B02-LV-AUTOCRAFTER-POWERED-PAPER-2026-12-31.md). 512 paid native32 EU packets,16384 used/retained0, 1024 natural ticks, one owned oak→two exact planks recovered once, genuine paper unchanged. Actual powered absent/mismatch retained1024/no debit or output. Focus44/native4/full6796/1356 XML/build/dual CRC. Current-main integration separately required; no broad dynamic crafting, USB, B04, MP01 or entire B02 claim.

### B03 normal four-slot Battery Box10081–85 acquisition

**PASS bounded** exact product 491b0551/treeb23eeeed: [report](../evidence/reports/B03-SMALL-BATTERY-BOX-ACQUISITION-2026-12-31.md), 41 actual legal source payments and 35 wrong no debit, five actual earned placed hosts, exact shared CO2 control 37 paid/30 wrong, 90 focused/19 actual native/6796 full and dual JAR CRC. Source components supplied. Current-main integration separately required. No battery/energy operating parity, other boxes or entire B03.

### B02 LV20341 actual bounded multi-ingredient dynamic paper

Bounded PASS: 1–3 genuine typed paper slots (single, repeated and distinct native standard crafting), exact input/energy debit, output once, missing-input zero debit/output, genuine paper retained. [Physical native and regression evidence](../evidence/reports/B02-LV-AUTOCRAFTER-MULTI-PAPER-2027-01-01.md). Remaining: 4–9 slots, containers/tools, other recipe families, tiers, USB/MP01. B02 remains ACTIVE.

### B03 large Battery Box acquisition and bounded operating witness

Acquisition PASS five exact large 10091–10095, real 41 lawful payments and 40 wrong controls, genuine transformer-to-placement. Representative operating PASS ordinary LV last slot3 and large LV/MV slot15 real low/high-band transfers and front-only conservation; higher tiers/cells and broader endpoints remain unverified. See [actual receipts](../evidence/reports/B03-LARGE-BATTERY-BOX-FAMILY-2027-01-01.md). B03 remains ACTIVE.

### B02 LV20341 actual nine-cell standard native paper

**PASS bounded** 1–9 occupied genuine typed paper on LV20341, nine actual green native cases, missing input zero debit/output, exact 16,384 EU and source materials consumed once. [Physical and latest integrated receipts](../evidence/reports/B02-LV-AUTOCRAFTER-NINE-CELL-2027-01-01.md). Prior 1–3-cell entry is historical; no remainder/tool, arbitrary custom recipe, other tier, USB or whole B02 claim.

### B02 LV20341 ordinary deterministic native container remainder

**PASS bounded** genuine nine-cell cake with actual three returned empty buckets, paid input and 16,384 EU consumed once, genuine paper retained, no duplicate; ten actual saved native PASS, focus89, full6,839/1,360 XML all zero, build/dual CRC. [Actual receipts](../evidence/reports/B02-LV-AUTOCRAFTER-CONTAINER-REMAINDER-2027-01-01.md). No catalyst/infinite, GT tool, custom native recipe, USB, higher tier or full B02 claim.

### B03 ordinary/large higher Battery Box and IV portable-cell runtime

**PASS bounded** actual four HV/EV paid runtime cases, two IV supplied-cell natural drain and exact recovery, two IV incompatible controls. Eight unique saved native green, focus25, corrected full6,838/1,360 XML all zero, latest 113/20 XML all zero plus compile/verifier/build/dual CRC. [Actual receipts](../evidence/reports/B03-IV-CELL-BATTERY-RUNTIME-2027-01-01.md). IV charging/front emission and source manufacture or full-package parity remain outside.

### B02 electric Autocrafter 20341–20345 genuine-paper admission

**PASS bounded** five actual specialized menus, source paper paid, shifted, retained on reopen and recovered once, zero energy. Two actual LV paid controls retained unchanged; seven native PASS and latest 6,490 relevant regression tests, build/dual CRC verified. [Actual receipts](../evidence/reports/B02-HIGHER-AUTOCRAFTER-PAPER-2027-01-01.md). Higher-tier paid processing, energy/overclock, output and whole B02 remain unverified.

### B03 ordinary lead-acid source assembly 14000–14004

**PASS bounded** 16 lawful actual payments, 32 wrong no-debit, 12 paid controls, six earned placements, 13 saved native green, focus121, original full6,842, latest integrated176 and build/CRC. [Actual receipts](../evidence/reports/B03-LEAD-ACID-SOURCE-2027-01-01.md). No filled-cell manufacture, charging or whole B03 claim.

### B03 ordinary alkaline source assembly 14010–14014

**PASS bounded** 16 lawful actual payments, 32 wrong no-debit, 12 paid controls, separate lead-acid positive, six earned placements, 14 saved native green, focus119, full6,843, double generation/build/dual CRC. [Actual receipts](../evidence/reports/B03-ALKALINE-BATTERY-SOURCE-2027-01-02.md). No filled-cell manufacture, charging or whole B03 claim.

### B02 electric Autocrafter 20342–20345 ordinary input and bounded powered paper

**PASS bounded** four genuine physically held paper and ordinary input/payment cases, exact natural energy/work 32,768/65,536/131,072/262,144 EU and output two each, four no/wrong-paper negative cases and LV positive; nine native green, focus159, full6,844, current integration193, double generation and both JAR verified. [Actual receipts](../evidence/reports/B02-HIGHER-AUTOCRAFTER-POWERED-PAPER-2027-01-02.md). Higher external input, multi-item, remainders and variable packet timing not established.

### B03 ordinary nickel-cadmium source assembly 14020–14024

**PASS bounded** 16 lawful actual payments, 32 wrong no-debit, 12 paid controls, separate alkaline positive, six earned placements, exact empty capacity V×4,000, 14 distinct saved native green, focus120, full6,846 and current integration269, double generation/build/dual CRC. [Actual receipts](../evidence/reports/B03-NICKEL-CADMIUM-BATTERY-SOURCE-2027-01-02.md). No filling chemistry, active charging/discharge or whole B03 claim.

### B02 electric Autocrafter 20342–20345 genuine held-paper external ordinary UP admission

**PASS bounded** four higher actual matching admissions; absent/wrong/removed negatives, exact single item and paper recovery, zero energy; LV positive. Separate LV/four higher powered positives and four negatives preserved, 14 saved lime, focus159, latest integrated full6,847 with double generation/build/dual CRC. [Actual receipts](../evidence/reports/B02-HIGHER-AUTOCRAFTER-EXTERNAL-ADMISSION-2027-01-02.md). No other ports, higher multi-slot, remainder, full variable timing, or whole B02 claim.

### B03 advanced lithium-cobalt source assembly 14030–14034

**PASS bounded** 17 lawful actual payments, 34 wrong no-debit, 12 paid controls, seven LiCoO2 earned placements including annealed MV and right-shift ULV; exact zero-energy capacity V×64,000, 53 distinct saved native green, focus121. Full 6,848/1,364 XML zero F/E/S, forced verifier, generated 51,058 with stable second generation, build46/PXL4,879 and both exact JAR CRC. [Actual receipts](../evidence/reports/B03-LITHIUM-COBALT-BATTERY-SOURCE-2027-01-02.md). No filling chemistry, active charging/discharge or whole B03 claim.

### B02 electric Autocrafter 20342–20345 ordinary two/three-cell genuine paper processing

**PASS bounded** eight actual complete and missing-item contrast cases on four higher tiers, exact stick4/shovel1 outputs, natural512/256/128/64 ticks, paid/used32,768/65,536/131,072/262,144 EU respectively, paper unchanged, repeat0. Nine LV controls (including cake's three buckets) and 14 existing external/powered cases preserved; 31 saved lime, focus161/28 XML. Current main78ba47b3 integrated full6,849/1,364 XML all zero F/E/S, generated51,058 stable, forced verifier, build46/PXL4,879 and both exact JAR bytes/CRC. [Actual receipts](../evidence/reports/B02-HIGHER-AUTOCRAFTER-MULTI-PAPER-2027-01-02.md). No higher four–nine slots, container remainder, multi-slot external admission or whole B02 claim.

### B03 advanced lithium-manganese source assembly 14040–14044

**PASS bounded** 17 lawful actual payments, 34 wrong no-debit, 12 paid controls, seven actual LiMn earned placements incl both annealed MV and right-shift ULV, exact empty capacity V×128,000; 67 distinct saved native green, focus122. Integrated current-main full 6,850 tests / 1,364 distinct XML with zero F/E/S, 51,063 generated files unchanged on both passes, forced reviewed-content, build46/PXL4,879 and both JAR SHA/CRC verified. [Actual receipts](../evidence/reports/B03-LITHIUM-MANGANESE-BATTERY-SOURCE-2027-01-02.md). No cell manufacture/filling, active charge/discharge or whole B03 claim.

### B02 higher electric Autocrafter ordinary four-to-nine occupied-cell genuine paper 20342–20345

**PASS bounded** actual twelve target recipe witnesses across MV–IV, each missing-one no-debit then lawful exact output, physical input exhausted, paper retained and duplicate zero. Four/nine cells on each tier, intermediate five–eight across four tiers; 43 real native and 161 focused pass. Exact integrated main d171cf7d full 6,850 tests / 1,364 distinct XML zero F/E/S, both official data manifests unchanged (51,063), forced verifier, build46/PXL4,879 and both JAR SHA/CRC independently verified. [Actual evidence](../evidence/reports/B02-HIGHER-AUTOCRAFTER-FOUR-NINE-2027-01-02.md). No remainder or higher multiple-input external UP claim.

### B03 earned standard EU batteries runtime, five chemistries ULV–EV

**PASS bounded** all 25 actual earned charge/transfer/loot/re-placement witnesses and seven paid placement controls, 32 native and focus131. Eight paid, three front, five retained packets, exact charge conservation; lateral/wrong family/oversize/simulation zero, no duplicated recovery. Exact integrated main f92d1584 6,850 fresh tests / 1,364 XML zero F/E/S, 51,063 generated files byte-identical across two passes, forced verifier, build46/PXL4,879 and both JAR SHA/CRC independently verified. [Actual evidence](../evidence/reports/B03-EARNED-EU-BATTERY-RUNTIME-2027-01-02.md). LU, larger networks, upstream fill/manufacture and whole B03 not established.

### B02 higher electric Autocrafter ordinary container remainders 20342–20345

**PASS bounded** four real higher cake targets (one cake + three exact empty buckets each) and 43 prior controls; all 47 native saved lime, focus161, exact energy/physical payments, paper unchanged, no free duplicate. Current main254b7fe1 full6,850/1,364 zero F/E/S, official double generation unchanged51,063, forced verifier, build and both JAR SHA/CRC verified. [Actual evidence](../evidence/reports/B02-HIGHER-AUTOCRAFTER-CONTAINER-REMAINDERS-2027-01-02.md). No multi-input external UP, USB or whole B02 claim.

### B03 lower-tier ordinary and large crystal charger acquisition T0–T5

**PASS bounded** 12 actual source identities, 92 legal paid, 60 wrong empty and six expected ordinary previews with zero debit, all 12 paid placements including each large consuming a newly earned same-tier ordinary. Actual 26 native all green, focus124; exact main63e3ec4d full6,852/1,365 zero F/E/S; both official generation51,075 unchanged, forced verify/build/dual JAR. [Actual evidence](../evidence/reports/B03-LOWER-CRYSTAL-CHARGER-ACQUISITION-2027-01-02.md). Upstream components, T6–T9 and LU actual running remain separate.

### B02 higher electric Autocrafter ordinary multi-paper external UP 20342–20345

**PASS bounded** four higher actual genuine paper targets 2/3/6/9 cells all twenty matches admitted by actual UP with zero simulation debit; absent/removed/wrong rejected, owner items and paper exactly recovered. 52 actual saved native lime and focus161/28 zero; exact main8831c8c3 full6,852/1,365 zero F/E/S, twice official data generation unchanged51,075, forced verify/build46/PXL4,879/dual JAR verified. [Actual evidence](../evidence/reports/B02-HIGHER-AUTOCRAFTER-MULTI-PAPER-UP-2027-01-02.md). Simultaneous powered external completion/USB/whole B02 not shown by this receipt.

### B03 earned ordinary and large crystal charger actual LU runtime T0–T5

**PASS bounded** 24 actual native markers including 12 paid placements and 12 named runtime cases with real designated supplied red/ cyan crystal cells. Exact paid LU = recovered cell + retained box + natural front, wrong family/side and simulation zero debit, lateral0/repeat0. Focus124/29, integrated full6,852/1,365 zero F/E/S, double generation51,075 and build/dual JAR verified. [Actual evidence](../evidence/reports/B03-EARNED-CRYSTAL-CHARGER-LU-RUNTIME-2027-01-02.md). Other combinations, T6–T9 and manufacture remain separate.

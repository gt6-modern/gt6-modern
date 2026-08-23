# Decisions

Use this file for architectural or gameplay decisions that should survive across Codex sessions.

Do not record routine implementation details.

## Template

### DXXX — Short title

- **Status:** Proposed / Accepted / Superseded
- **Date:** YYYY-MM-DD
- **Task:** Txxx
- **Context:** What forced the decision?
- **Decision:** What will the project do?
- **Legacy behavior:** Relevant GT6 behavior.
- **Consequences:** Tradeoffs / migration impact.
- **Tests or evidence:** How we verify it.

---

### D001 — Behavioral port, not mechanical source port

- **Status:** Accepted
- **Task:** Project-wide
- **Context:** GT6 targets Minecraft 1.7.10/old Forge APIs while GT6 Modern targets Minecraft 1.21.1/NeoForge.
- **Decision:** Legacy source is a read-only behavioral specification. Platform-facing code is reimplemented with modern APIs. Pure domain semantics are extracted/reimplemented in `core`.
- **Legacy behavior:** Preserve gameplay semantics where practical.
- **Consequences:** Java package/class parity is not a goal. Old implementation bugs are not automatically preserved.

### D002 — No legacy save compatibility in v0.x

- **Status:** Accepted
- **Task:** Project-wide
- **Context:** Direct conversion of 1.7.10 block IDs, metadata, NBT, chunks and mod ecosystem state would multiply project risk.
- **Decision:** v0.x does not promise loading GT6 1.7.10 worlds.
- **Consequences:** Focus first on gameplay parity. A separate migration tool may be considered later.

### D003 — No GregTech logo asset in initial implementation

- **Status:** Accepted
- **Task:** Project-wide
- **Context:** Logo-bearing legacy assets use a different, non-commercial asset license than the code.
- **Decision:** Use original/placeholder branding assets during development; track all imported legacy assets explicitly.
- **Consequences:** Simplifies licensing and avoids accidental mixing of asset terms.

### D004 — Localization is an M0 architecture requirement

- **Status:** Accepted
- **Task:** T005
- **Context:** GT6 has substantial existing community localization, including long-maintained Simplified Chinese translations, and modern Minecraft already has a locale/resource-pack system.
- **Decision:** All gameplay/domain identity is language-neutral. Player-facing text uses stable translation keys resolved on clients. `en_us` is the canonical fallback/catalog; `zh_cn` is a first-class validation locale; arbitrary additional locales may be supplied by resource packs without Java changes.
- **Legacy behavior:** Existing `GregTech.lang` files are migration inputs, not the modern runtime language architecture.
- **Consequences:** Translation-key stability becomes a compatibility surface. Bundled third-party translations require separate provenance/license review.

### D005 — Namespaced domain identity replaces legacy numeric indexes

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T010
- **Context:** Legacy `OreDictMaterial` used short metadata IDs and `TagData` used creation-order integer IDs because of 1.7.10 platform constraints.
- **Decision:** Modern materials and forms use validated namespaced string IDs. Duplicate registration is an error, and observable registry traversal is sorted by ID.
- **Legacy behavior:** Material/prefix names remain the semantic migration anchor; transient numeric IDs and registration positions do not.
- **Consequences:** v0.x persistence and generated resources remain stable across Java declaration/order changes, but legacy raw numeric IDs are not load-compatible.
- **Tests or evidence:** `StableIdentityTest` covers syntax, equality/hash behavior, duplicate rejection and deterministic ordering.

### D006 — Exact non-negative material-unit arithmetic

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T014
- **Context:** GT6 uses `CS.U = 648648000` for exact form ratios, while legacy `OreDictMaterialStack` also used negative amounts as wildcard matching and unchecked mutable `long` arithmetic.
- **Decision:** Concrete modern material amounts reuse the exact `U` scale but are immutable and non-negative. Operations reject underflow, overflow, nonrepresentable fractions and nonintegral form conversions.
- **Legacy behavior:** Exact ratios such as dust `U`, small dust `U/4`, tiny dust/nugget `U/9`, and crushed `9*U/8` are preserved.
- **Consequences:** Recipe wildcard semantics, if needed later, must use a separate explicit matcher type instead of overloading negative concrete quantities.
- **Tests or evidence:** `MaterialQuantityTest` covers arithmetic, invalid inputs, overflow, identity mismatch and exact starter form conversions.

### D007 — Stable material-first platform registry names

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T020
- **Context:** GT6 1.7.10 assembled global OreDictionary names by concatenating mutable prefix and material names; modern Minecraft requires unique namespaced registry IDs.
- **Decision:** A local material/form pair maps to `gt6modern:<material_path>_<form_path>`. The adapter accepts only flat IDs in the GT6 Modern namespace, emits a sorted immutable plan and fails on collisions. All NeoForge registries attach through one `DeferredRegister` entry point.
- **Legacy behavior:** Material and form identity still jointly determine an entry; mutable OreDictionary aliases and registration order no longer determine its registry name.
- **Consequences:** Registry IDs and standard item translation keys remain stable across Java declaration-order changes. Foreign-domain content needs an explicit future interoperability design instead of being silently claimed by the GT6 Modern namespace.
- **Tests or evidence:** `StarterRegistrationPlanTest` proves expected IDs, deterministic ordering, invalid-combination omission, canonical-name enforcement and duplicate-free output.

### D008 — Starter ore blocks self-drop until raw-ore semantics exist

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T022
- **Context:** The first vertical slice needs placeable/minable ore entries, but the Phase 1 domain model does not yet describe GT6 host-rock variants, raw-ore chunks, mining levels or fortune-scaled yields.
- **Decision:** Register only Iron, Copper and Tin ore Blocks. They use their stable material/form IDs, expose same-ID BlockItems and have explosion-safe self-drop loot. Do not invent Bronze ore, machine casing blocks or premature world generation.
- **Legacy behavior:** GT6 prefix ore blocks preserve their material on pick-block and normally translate harvesting into raw-ore output; the starter keeps the identity/pick invariant but temporarily self-drops.
- **Consequences:** The starter slice is collectible and loss-free. Restoring raw-ore and fortune behavior later requires explicit core forms and tests rather than an opaque platform-only drop rule.
- **Tests or evidence:** `Gt6BlocksTest` verifies the exact three-block set and every self-drop table; client and dedicated-server common-setup audits verify Block/BlockItem registry pairing.

### D009 — Common tags adapt items to exact core recipe identities

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T023
- **Context:** Legacy OreDictionary names provided cross-mod item equivalence but mixed string parsing, mutable registration lists and preferred-stack selection with recipe identity.
- **Decision:** Each approved starter pair owns a generated `c:<plural_form_family>/<material>` Item tag. Matching reads current `ItemStack` tag membership and returns the exact immutable core `MaterialFormVariant`; zero matches mean unrelated, while multiple matches are rejected as ambiguous.
- **Legacy behavior:** Equivalent items may satisfy the same material/form recipe requirement, and material plus form remain the semantic identity.
- **Consequences:** Other loaders/mods can interoperate through common tags. Data reload changes membership without mutating or renaming core identity, and recipe outcomes do not depend on registration order.
- **Tests or evidence:** `MaterialFormTagResolverTest` covers all 26 unique tags, expected names, unrelated membership, reload reevaluation and ambiguity rejection; runtime `TagsUpdatedEvent` audits every registered starter Item after initial load and reload.

### D010 — Committed deterministic resources from one starter catalog

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T024
- **Context:** Hand-authored language, model, blockstate, loot and tag files repeat the same 26 material/form identities and can drift apart.
- **Decision:** NeoForge datagen derives all repetitive starter JSON from sorted core catalogs. Generated output is committed and included as a normal resource source directory. T034 adds processing recipe JSON only after the Phase 3 model and legacy semantics are verified.
- **Legacy behavior:** GT6 generated broad content through mutable prefix/material machinery and custom rendering; the modern baseline keeps only the approved starter identities and uses standard resource files.
- **Consequences:** Catalog changes produce reviewable resource diffs. Temporary models reference built-in Minecraft textures until original or provenance-reviewed art is approved; no GT6 art is bundled.
- **Tests or evidence:** Two consecutive `runData` executions must produce identical hashes; `GeneratedStarterResourcesTest` checks model/blockstate/loot/coverage completeness and a headless client resource load checks the packaged assets.

### D011 — Community translations remain an external licensing boundary

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T025
- **Context:** TeamNED's established GT6 Simplified Chinese catalog is useful migration input, but the selected v6.14.21 source is CC BY-NC-SA 4.0, upstream GT6 is LGPL-3.0-or-later, and GT6 Modern's project-original code is AGPL-3.0-or-later.
- **Decision:** Pin and verify the exact TeamNED input, maintain reviewed key mappings, and generate a partial standard `zh_cn.json` plus audit report only when a user supplies that source. Do not bundle the source or migrated values in the base mod.
- **Legacy behavior:** GT6 loaded one client-side Forge Configuration file and aliased every registered key with `.name`; the importer accepts that syntax and alias while the running modern mod uses normal resource catalogs.
- **Consequences:** Established terminology can be reused in a separately licensed resource pack without imposing NonCommercial/ShareAlike terms on the base distribution. The project-original bundled `zh_cn` stays complete.
- **Tests or evidence:** Parser/importer tests exhaustively classify representative input. The pinned 81,743-entry source imports the 25 reviewed starter keys, reports the other 81,718 as unmapped, identifies four modern keys without a community source, and produces byte-identical output/report on repeated runs.

### D012 — Crusher-first recipe model stays intentionally narrow

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T030
- **Context:** The first processing model must be based on an inspected GT6 machine rather than a speculative universal recipe schema.
- **Decision:** Select `RM.Crusher` and model only its starter slice: one material/form item input, deterministic item outputs, duration, and positive kinetic power in KU/t. Keep Minecraft stacks/tags outside core and defer fluids, heat, pressure and chance outputs until a selected recipe needs them.
- **Legacy behavior:** The Crusher is an item-only recipe map with one minimum input, no fluids, and KU-powered basic machines. Standard ore crushing uses 16 process power and material-dependent duration.
- **Consequences:** The core value is small, immutable and directly usable by T031/T040. Later processors may extend or introduce sibling recipe types after legacy inspection instead of turning this type into a premature mega-schema.
- **Tests or evidence:** `ProcessingRecipeTest` covers the inspected value shape, defensive copying and malformed recipe rejection.

### D013 — Recipe lookup is identity-indexed and ID-deterministic

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T031
- **Context:** GT6 indexed concrete input stacks but stored candidates in hash-based collections, while the modern common-tag boundary can map multiple platform Items to one material/form identity.
- **Decision:** Index recipes by recipe-map, material and form IDs; check required item count and KU/t only within that bucket. Sort overlapping candidates by stable recipe ID and select the first valid one. Reject duplicate recipe IDs.
- **Legacy behavior:** Matching remains map-scoped, verifies input amounts and rejects recipes above the machine's available process power. OreDictionary-equivalent inputs continue to share recipe semantics through the modern tag adapter.
- **Consequences:** Lookup does not scan the full recipe set each tick, reload/registration order cannot change an ambiguous result, and platform registry object identity never enters core matching.
- **Tests or evidence:** `RecipeIndexTest` covers correct, insufficient, wrong material/form, equivalent semantic identity, power constraint, duplicate-ID and ambiguous-order cases.

### D014 — ItemStack recipe adaptation stays at the live tag boundary

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T032
- **Context:** Core recipe matching needs counted material/form identities, while Minecraft storage uses registry Items, mutable counts and reloadable common-tag membership.
- **Decision:** Resolve each nonempty `ItemStack` through current tag membership at conversion time and create a counted core stack. Convert core outputs only through canonical starter registry IDs, rejecting absent Items, nonpositive input state and output counts above the Item's stack limit.
- **Legacy behavior:** OreDictionary-equivalent items remain interchangeable for recipe input while recipe outputs use the project's canonical registered form Item.
- **Consequences:** Resource reload can change input equivalence without stale caches; core remains free of Minecraft types; malformed or unsupported outputs cannot silently become empty or truncated stacks.
- **Tests or evidence:** `ItemStackRecipeAdapterTest` covers starter input/output, unrelated and empty inputs, unsupported output identity and stack-limit rejection.

### D015 — Processing recipes use a transactional custom data reload

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T033
- **Context:** The selected machine recipes are not crafting recipes, but pack authors need a standard server-data override/reload path with modern validation.
- **Decision:** Load `data/<namespace>/gt6modern/processing_recipes/*.json` through a 1.21.1 Mojang `Codec` registered with `AddReloadListenerEvent`. Decode resource IDs plus plain DTOs into core values, build the complete sorted index off to the side, and atomically publish it only after every definition succeeds.
- **Legacy behavior:** Recipe maps remain data collections rebuilt as a coherent set, and malformed definitions cannot become partially active machine behavior.
- **Consequences:** `/reload` and data packs can replace starter definitions without restarting; failures name the resource and codec problem; serialization types remain in `neoforge`, outside core.
- **Tests or evidence:** `ProcessingRecipeSerializationTest` covers valid load, useful invalid failure, codec round-trip, deterministic repeated reload and preservation of the previous state after a failed reload.

### D016 — Starter Crusher recipes preserve Iron's dust fallback

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T034
- **Context:** GT6's standard crushing handler normally prefers crushed ore, but `GT6_Main` explicitly disables crushed forms for Iron and the handler falls back to dust. The starter material set already contains Iron, Copper and Tin ore inputs.
- **Decision:** Encode exactly three Crusher recipes: Copper Ore and Tin Ore each produce two matching crushed ores in 128 ticks; Iron Ore produces two Iron Dust in 384 ticks; all require 16 KU/t. Consolidate the handler's two identical guaranteed output slots into one count-2 stack.
- **Legacy behavior:** Output fallback order, 2x guaranteed yield, Iron tool-quality duration multiplier, default Copper/Tin duration and kinetic process power are preserved.
- **Consequences:** The first machine has a small real recipe set with no invented Bronze ore or chance/byproduct fields. The previously registered `iron_crushed` scaffold remains unproduced and must be reclassified or removed before bulk content parity.
- **Tests or evidence:** `StarterProcessingRecipesTest` verifies every ratio, output form, duration, power requirement and indexed lookup; generated-resource tests decode every emitted JSON back to the same core values.

### D017 — Active processing snapshots own buffered outputs

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T040
- **Context:** GT6 consumes a recipe input at process start, stores the selected output stacks separately, persists progress/max-progress and holds buffered outputs at full progress when destination slots are blocked.
- **Decision:** Represent one non-parallel process as a pure-core snapshot containing phase, stable recipe ID, deterministic buffered outputs, progress and duration. Starting requires a sufficient semantic input snapshot and is rejected while active. A work tick advances at most once; completion emits outputs exactly once or remains explicitly output-blocked.
- **Legacy behavior:** Input is not consumed a second time after interruption; output blockage preserves full progress and pending results; a successful output commit clears active state.
- **Consequences:** Minecraft storage can apply start/completion as narrow server-thread transactions in T042, and T044 can serialize the semantic snapshot without copying legacy NBT. KU production/storage remains outside this task and supplies the `workAvailable` boundary later.
- **Tests or evidence:** `ProcessingStateMachineTest` covers start, progress, insufficient/wrong input, pause, completion, blocked output, one-shot emission, malformed state and snapshot recovery.

### D018 — The first world machine is a server-ticked kinetic Crusher shell

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T041
- **Context:** The selected legacy basic Crusher is a KU-powered `MultiTileEntityBasicMachine` with a world tile entity, top item input, bottom item output and rear kinetic input. The current milestone needs the world lifecycle before inventory and power are attached.
- **Decision:** Register `gt6modern:kinetic_crusher` as one normal block, BlockItem and BlockEntity type. Its block exposes a ticker only on the logical server, and the BlockEntity owns an idle T040 state machine. Use generated static models/loot/localization and no custom renderer or client gameplay tick.
- **Legacy behavior:** The processor has a persistent world identity and server-owned machine lifecycle; the starter shell uses the legacy tier-one hardness/resistance values of 7.
- **Consequences:** T042 can attach explicit item storage without changing world identity. T043 can activate the same shell through a temporary unpowered harness, while exact KU input remains T05x.
- **Tests or evidence:** Registration/resource tests cover the stable ID, self-drop and generated block/item models; `CrusherBlockEntityTest` verifies ownership of the idle core state and server-shell ticks; dedicated-server startup validates physical-side safety.

### D019 — Crusher storage uses two slots and side-limited capability views

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T042
- **Context:** The legacy basic Crusher exposes item input on top and item output on bottom. Its recipe start verifies output capacity before consuming inputs, while results already buffered by an active process must survive later output blockage.
- **Decision:** Give the modern Crusher exactly one input and one output slot. Expose an insert-only top capability, an extract-only bottom capability and no horizontal/unsided capability. Convert the input through the live tag adapter, preflight storage, then apply core start/input deduction and core completion/output insertion as non-interleaved server-thread transactions.
- **Legacy behavior:** Invalid inputs are rejected, automation cannot pull the input or push the output, output capacity is checked before input consumption, and a destination filled during processing blocks completion without loss or duplication.
- **Consequences:** T043 only needs to select the indexed recipe and invoke the storage transition each server tick. T044 will serialize the same two slots; general multi-output storage waits for a selected machine that requires it.
- **Tests or evidence:** `CrusherInventoryTest` covers slot rules, valid/invalid insertion, semantic snapshots, capacity and extraction. `CrusherStorageAdapterTest` proves single input consumption and no output loss/duplication across a blocked completion.

### D020 — First Crusher processing uses a fixed-power vertical-slice harness

- **Status:** Superseded by D025 in T053
- **Date:** 2026-08-17
- **Task:** T043
- **Context:** The inspected legacy Crusher requires rear-side tier-one KU, but generation, storage and transfer of kinetic power are deliberately scheduled for T05x. The first processor still needs a complete server-side input-to-output proof before that subsystem exists.
- **Decision:** On the logical server, resolve the live semantic input against the current `gt6modern:crusher` recipe index and supply exactly 16 KU/t from a clearly named temporary harness. Start and advance on the same tick, matching the inspected legacy active-tick ordering. Keep the machine single-process; legacy parallel factor four is deferred with the real power model.
- **Legacy behavior:** `Loader_MultiTileEntities` configures Crusher ID 20021 with `RM.Crusher`, rear KU input and parallel four. `MultiTileEntityBasicMachine.doActive` selects/consumes a recipe and progresses it during the same active tick.
- **Consequences:** Copper, Iron and Tin starter recipes now execute end to end without inventing an incomplete energy network. This intentional difference must be removed, not generalized, when T05x installs actual KU availability.
- **Tests or evidence:** `CrusherProcessorTest` executes all three exact recipes through their full durations, proves the 16 KU/t threshold, and proves unmatched input remains untouched. Full NeoForge tests/build and dedicated-server startup remain required.

### D021 — Crusher persistence stores semantic state and menus mirror server state

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T044
- **Context:** Legacy `MultiTileEntityBasicMachine` persisted progress, maximum progress and buffered outputs in a broad raw NBT layout, while its common container sent a scaled progress bar to each viewer. The modern machine must resume without selecting or consuming its input again and must not allow either viewer's client to author machine state.
- **Decision:** Store schema version 1 under `gt6modern_machine`, including the NeoForge item-handler compound and a strict semantic snapshot of phase, stable recipe ID, material/form output identities, counts, progress and duration. Reject unknown/incomplete schemas. Register a vanilla menu with the two live server slots and read-only `ContainerData` for progress, duration and phase; register the screen only on the physical client and send no extra per-tick payload.
- **Legacy behavior:** Active progress and already-selected outputs survive unload/reload; machine output slots reject insertion; every open viewer receives progress derived from server state.
- **Consequences:** Mid-recipe restart resumes from the saved tick with no second input deduction. Menu slot synchronization and clicks use Minecraft's server-authoritative container protocol. The raw 1.7.10 keys, GUI texture path, generic special/fluid slots and short-scaled progress packet are intentionally not save- or network-compatible.
- **Tests or evidence:** `CrusherPersistenceTest` saves at 64/128 ticks, reconstructs a BlockEntity, finishes once and proves no duplicate output; it also rejects schema 2. `CrusherMenuTest` opens two menus over one server inventory, verifies slot restrictions/progress visibility and proves a menu data write cannot alter core progress. In an isolated dedicated-server world, Iron was saved and stopped at progress 40/384 with no input, observed after process restart at 364/384 with the same buffered output, then completed as exactly two Iron Dust. Datagen, full build and headless-client startup validate physical-side separation.

### D022 — The first fluid boundary is semantic, bounded and deliberately narrow

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T050
- **Context:** The first powered progression needs water and steam, while legacy `FluidTankGT` stores a mutable Forge `FluidStack` and a long amount. GT6 uses litres and NeoForge fluid handlers use millibuckets.
- **Decision:** Define stable pure-core fluid IDs, positive long millibucket volumes, a one-fluid bounded tank and schema-v1 semantic snapshots. For this porting boundary, 1 mB equals 1 GT6 litre. Map vanilla `minecraft:water` and a registered non-placeable `gt6modern:steam` through a NeoForge `IFluidHandler`; persist the namespaced ID and amount, never a registry index. Capacity stays machine configuration and unknown schemas fail closed.
- **Legacy behavior:** `FluidTankGT.fill`, `drain`, `remove`, `readFromNBT` and `writeToNBT` keep one fluid, bound transfers by capacity, retain long semantic amounts and save fluid identity plus quantity. `CS.STEAM_PER_WATER` and steam converters express quantities as litres.
- **Consequences:** T051 can own a real steam tank without importing Minecraft into core. World placement and buckets are not implied by fluid registration; automated transfer and machine capabilities are the initial access path. Further fluids, multiple tanks and production hardening remain T060/T061.
- **Tests or evidence:** Pure-core tests cover bounded simulated/executed insert/extract, mixed-fluid rejection, exact emptying and snapshot validation. NeoForge tests cover `FluidStack` transfer, NBT round-trip, change notifications and malformed/unknown save rejection.

### D023 — Bronze Steam Engine is the first real steam behavior

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T051
- **Context:** Legacy `MultiTileEntityEngineSteam` is the direct early-game bridge from steam to the KU required by the selected Crusher. The Bronze registration supplies 50% efficiency, 24000 KU capacity, output basis 12 and rear steam/front KU sides.
- **Decision:** Implement the Bronze engine as a pure-core converter plus a directional server BlockEntity. Every complete 200 mB steam batch represents 100 units before efficiency and produces exactly 50 stored KU plus 50 conversion loss; one mB of unaccepted distilled-water condensate is explicitly accounted and discarded. Only the rear steam capability accepts input. Stop, partial-batch and full-buffer states pause without consuming steam. State uses a strict schema-v1 semantic snapshot.
- **Legacy behavior:** `MultiTileEntityEngineSteam.onTick2` converts complete 200 L batches with `UT.Code.units(..., 10000, mEfficiency)`, stores KU, emits distilled water to side faces or trashes it, and refuses rear steam input while stopped. ID 1302 configures Bronze at 5000 efficiency and 24000 capacity.
- **Intentional differences:** T051 stores but does not emit signed KU until T053. A full modern buffer pauses safely rather than entering the legacy overfill/clamp/vent sequence. Distilled water is not registered in the two-fluid starter subset, so unaccepted condensate remains accounted loss. Static placeholder rendering replaces legacy piston/color animation.
- **Tests or evidence:** Core tests prove exact batch, efficiency/loss conservation, partial/stopped behavior and snapshot recovery. Platform tests prove rear-only steam capability, water rejection, server conversion and strict persistence without repeated consumption.

### D024 — GT6 energy families retain packet semantics instead of collapsing to FE

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T052
- **Context:** Legacy GT6 distinguishes steam, KU push/pull, RU rotation, HU heat and EU electricity. Its energy API separately carries family, world side, signed packet size and packet count. NeoForge FE cannot represent KU phase or the tier-one Crusher packet window.
- **Decision:** Keep stable family IDs and family-specific invariants in core. Steam remains fluid quantity. KU uses a non-zero signed packet size and positive packet count, while receivers store only absolute accepted units and preserve phase separately. World side stays in NeoForge. T053 will use a custom sided KU capability; RU, HU and EU remain separate deferred families.
- **Legacy behavior:** `TD.Energy` defines each family and the `ALL_*` semantic sets. `ITileEntityEnergy` defines size/amount transfer and accepted-packet returns. `MultiTileEntityBasicMachine.doInject` normalizes KU magnitude while retaining sign, and Crusher ID 20021 derives a 16/32/64 KU input window. KU is alternating; RU has receiver-relative rotation sign; HU size is irrelevant.
- **Intentional differences:** T053 rejects oversized KU packets instead of implementing legacy overcharge damage. The current processing snapshot does not yet gate final completion on the exact KU push-to-pull transition. These remain explicit parity items rather than being generalized away.
- **Tests or evidence:** `docs/topics/ENERGY_MODEL.md` points each implemented or deferred invariant to the pinned symbols and defines the conservation, capacity, direction, loss and deterministic-interaction cases required by T053 tests.

### D025 — Signed KU packets replace the Crusher's fixed-power harness

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T053
- **Context:** The first playable powered chain must connect the selected Bronze Steam Engine to the tier-one Crusher without erasing KU sign, packet limits, faces or explicit loss behind Forge Energy.
- **Decision:** Implement `gt6modern:kinetic_push` as family-qualified signed whole packets. The pure-core Crusher receiver accepts 16..64 KU packets, recommends 32, stores at most 64 and records push/pull phase. A custom non-proxyable sided NeoForge BlockCapability is exposed only on the Crusher rear; the engine queries it only from its front. The production Crusher tick has no fixed harness and consumes the selected recipe's exact 16 KU per progressed tick. The Bronze engine derives output magnitude from its 0..31 fill state, offers signs in deterministic push/push/pull/pull order and spends the offered KU even when no receiver accepts it. A Steam Bucket enables manual container filling of the rear steam capability.
- **Legacy behavior:** `TD.Energy.KU` is signed push/pull and alternating. Crusher ID 20021 sets rear KU, input 32 and the inherited 16/32/64 window. `MultiTileEntityBasicMachine.doInject` stores absolute accepted energy while retaining sign. Bronze Steam Engine ID 1302 emits KU from the front, derives output from stored-energy state and subtracts active output regardless of network acceptance.
- **Intentional differences:** Oversized packets are rejected instead of causing legacy overcharge damage. Crusher processing consumes the exact 16 KU recipe rate rather than clearing up to the full 64 KU receiver window each tick. Final recipe completion is not yet gated on a positive-to-negative transition. Piston sign advances per offered packet instead of legacy render-timer cadence. Steam Bucket art is a static vanilla-derived placeholder and steam remains non-placeable.
- **Persistence:** Crusher schema 2 adds namespaced KU state and accepts schema 1 as an empty-energy migration. Steam Engine schema 2 adds piston phase and accepts schema 1 with phase zero. Neither format promises 1.7.10 NBT compatibility.
- **Tests or evidence:** Core tests cover family/amount validation, both signs, whole-packet capacity, simulation, exact consumption, snapshot validation, Bronze conversion/loss and emitted packet loss. Platform tests cover capability notifications, rear-only input, no-power pause, exact 128-tick powered completion, persistence migration, menu visibility and deterministic engine-to-Crusher conservation.

### D026 — Repeated acceptance uses an isolated real server and headless client

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** Cross-phase QA infrastructure
- **Context:** Unit tests cover most deterministic behavior, but manually repeating machine placement, powered processing, save/restart and client startup after every task does not scale and is prone to inconsistent timing or observation.
- **Decision:** Keep fast logic and adapter checks in JUnit, then run an isolated NeoForge acceptance environment through `qa/run-acceptance.sh`. RCON controls a real dedicated-server world and reads authoritative BlockEntity NBT; the harness stops and restarts the actual server process for persistence checks. A separate Xvfb client run verifies physical-client loading and resources. Each future subsystem adds a small scenario instead of a new one-off manual checklist.
- **Intentional boundary:** The harness does not pretend to judge visual aesthetics, animation quality, subjective mouse feel or GPU-specific presentation. Those remain milestone-only human checks. The environment is local to the Docker builder and does not require GitHub Actions.
- **Tests or evidence:** The first full run passed 46 core tests, 52 NeoForge tests, datagen consistency, dedicated-server startup, no-power pause, direct Bronze-engine-to-Crusher KU transfer, exact Copper output, mid-Iron save/stop/restart with non-regressing progress, exact Iron Dust output and a 55-second headless-client resource/atlas load. It produced `summary.json`, a Chinese `summary.md` and separate logs for every layer.

### D027 — Phase 6 fluid expansion follows demonstrated demand

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T060
- **Context:** T060 requires the next GT6 fluid batch without triggering bulk content generation. The existing Bronze Steam Engine already produces distilled-water condensate, and the existing material set supports one exact legacy molten Bronze recipe.
- **Decision:** Add only `gt6modern:distilled_water`, `gt6modern:molten_copper`, `gt6modern:molten_tin` and `gt6modern:molten_bronze`. Core retains stable IDs, inspected aliases, phase, temperature, color and semantic tags. NeoForge registers non-placeable transfer fluids, one bucket each, localized names and narrow generated tags. Do not classify distilled water as ordinary common water.
- **Legacy behavior:** `FL.DistW`, `MT.DistWater` and `Loader_Fluids` define the distilled-water identity and properties. `MT.Cu`, `MT.Sn`, `MT.Bronze` and `Loader_Recipes_Alloys` establish the molten identities and immediate 3:1 Bronze demand.
- **Intentional differences:** Registry IDs use modern snake case. NeoForge density/viscosity adapter values for non-placeable fluids are explicit platform tuning, not claimed legacy material constants. Bucket models use a built-in placeholder texture.
- **Tests or evidence:** Core catalog tests pin exact IDs, size, order, aliases, phase, temperatures and tags. NeoForge build/datagen tests cover registrations, adapters, bucket resources and generated fluid tags; the dedicated-server registry path remains part of automated acceptance.

### D028 — Condensate uses a persisted rollback-capable output tank

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T061
- **Context:** The legacy Steam Engine accepts steam only at its rear, creates one litre of distilled water per 200 litres of steam, tries the four faces around its front/rear axis and trashes any remainder. Modern capability transfer can simulate one result and execute another, while chunk unload requires explicit semantic ownership.
- **Decision:** Give the core engine separate 4,800 mB steam and 1,000 mB condensate tanks. Commit steam drain and recoverable condensate fill atomically; account only output-capacity overflow as loss. Expose a fill-only rear input, drain-only four-side output and no front fluid port. Automatically transfer at most 24 mB/tick in deterministic side order; if execution accepts less than simulation, restore the remainder to the source. Persist both tanks in schema 3 and migrate schemas 1/2 with empty condensate.
- **Legacy behavior:** The 200:1 conversion ratio, rear input, four side-output faces, no drainable steam tank and explicit unaccepted-condensate loss are retained.
- **Intentional differences:** Legacy has no condensate inventory and immediately trashes the unaccepted temporary stack. The modern 1,000 mB buffer survives unload/reload to support safe capability transactions; only overflow is trashed.
- **Tests or evidence:** Core tests prove exact multi-tank commit and full rollback, condensate production/storage/overflow accounting, restricted saved fluids and schema migration. Platform tests prove one-way sided ports, persistence, simulation/execution shortfall rollback and exception rollback. Full build plus real server save/restart acceptance remain required.

### D029 — The first fluid recipe states RU without inventing an RU machine

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T062
- **Context:** The exact legacy molten Bronze Mixer recipe uses multiple fluid inputs, a circuit/tag selector and rotational power. The current modern machine slice implements KU only; treating Mixer RU as KU would violate D024.
- **Decision:** Add a separate immutable fluid-only recipe model and deterministic index with map, selector, multiple input/output volumes, duration and a family-qualified energy requirement. Encode only the exact selector-2 recipe: 3 mB molten Copper + 1 mB molten Tin → 4 mB molten Bronze, 4 ticks, 16 RU/t. Load it from a separate strict JSON directory and publish the complete decoded index atomically. Add the RU stable identity but no RU transfer implementation or Mixer BlockEntity.
- **Legacy behavior:** `Loader_Recipes_Alloys.mix` supplies exact 3:1:4 amounts, selector 2, energy 16 and duration 4; Mixer ID 20181 consumes `TD.Energy.RU`.
- **Intentional differences:** The recipe is data-loadable and matchable but not yet executable in-world. This is an explicit safe boundary, not a KU-powered compatibility shortcut. Legacy fluid registry names become T060 stable IDs.
- **Tests or evidence:** Pure-core tests pin every value, volume conservation, order-independent matching, exact selector/family/power gating and invalid duplicate rejection. NeoForge tests cover codec round-trip, unknown-fluid failure context, transactional reload and generated equivalence; automated dedicated-server logs assert one loaded fluid recipe.

### D030 — Persistent schemas migrate through adjacent, explicit hooks

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T070
- **Context:** Crusher and Bronze Steam Engine schemas were already versioned, but defaults and migration branches were distributed between NBT readers and core restore methods. That pattern becomes difficult to audit as more machines and item-owned state are introduced.
- **Decision:** Use a pure-Java `SchemaMigrationPlan` that reads stable integer versions and applies registered one-version hooks in order. Every hook must produce exactly the next version; absent, skipped, invalid and future versions fail closed. The Engine declares 1 -> 2 -> 3 semantic migrations and the Crusher declares 1 -> 2 at its mutable NBT envelope, without mutating the caller's tag.
- **Legacy behavior:** Legacy machine classes read and wrote evolving raw NBT fields directly, including progress, stopped state, tanks and energy. The modern port preserves semantic recovery, not the raw 1.7.10 layout.
- **Intentional differences:** No GregTech 6 / Minecraft 1.7.10 world conversion is attempted. Modern migrations are schema-local, adjacent and explicit rather than accepting fields opportunistically.
- **Tests or evidence:** `SchemaMigrationPlanTest` covers ordered chains, current-state identity, missing hooks, invalid/future versions, skipped versions and duplicate hooks. Engine and Crusher persistence tests cover their complete historical chains and caller-state isolation.

### D031 — The current item catalog owns no custom durable state

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T071
- **Context:** Minecraft 1.21.1 Data Components are the modern ItemStack state mechanism, but the current catalog contains only material/forms, machine BlockItems and fixed full-fluid buckets. Registering a component without an ItemStack-owned use case would move world state to the wrong owner or create meaningless data.
- **Decision:** Classify every registered item through `Gt6ItemStateAudit`. Material/form identity is registry-owned, full bucket contents are represented by vanilla item identity, and Crusher/Engine inventory, process, fluid and energy state remains BlockEntity-owned. Register zero custom `gt6modern` Data Component types for this slice and fail the runtime audit if item declarations or component registrations drift.
- **Legacy behavior:** GT6 could write selected tile state into dropped multi-tile items through raw item NBT for machines that explicitly supported it; ordinary machine world state and inventory were not automatically equivalent to item identity.
- **Intentional differences:** No placed Crusher or Bronze Steam Engine state is retained when converted to its ordinary BlockItem. No placeholder component is registered merely to exercise the 1.21.1 API.
- **Tests or evidence:** `Gt6ItemStateAuditTest` verifies complete 26 material/form + 2 machine + 5 bucket coverage, zero item-owned declarations, zero custom component registrations and empty component patches for fresh machine BlockItems. The common setup audit runs on client and dedicated server.

### D032 — Custom payloads carry requests, never machine authority

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T072
- **Context:** The current Crusher UI already uses vanilla server-authoritative menu synchronization, but the persisted Bronze Steam Engine stopped state has no modern player control. T072 needs a real custom-payload boundary without duplicating unchanged UI state every tick.
- **Decision:** Register protocol version `1` and one play-to-server `gt6modern:toggle_steam_engine` payload containing only an 8-byte packed BlockPos. On the main server thread, derive the sender's level and validate alive/non-spectator state, world bounds, loaded chunk, 8-block range, interaction permission and exact BlockEntity type before toggling the server-owned stopped flag. Use built-in localized action-bar feedback and no custom response payload.
- **Legacy behavior:** `MultiTileEntityEngineSteam.onToolClick2` toggles `mStopped` only on the server when a soft hammer is used; stopped state prevents steam input/conversion. Legacy tile sync packets distribute required presentation state to nearby clients.
- **Intentional differences:** Until a modern GT6 tool system exists, empty-hand use triggers the request instead of consuming soft-hammer durability. The payload does not reproduce legacy packet classes or send engine state continuously.
- **Tests or evidence:** The payload codec test pins an exact 8-byte round-trip. Validation tests cover every rejection path and the 8-block boundary. BlockEntity tests prove toggling cannot alter steam or KU. Full unit/build, dedicated-server and headless-client acceptance remain required.

### D033 — Machine transactions outlive viewers and serialize on the server

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T073
- **Context:** Rapid input, menu teardown, chunk lifecycle and multiple viewers can expose duplication when a client or menu is treated as the state owner, or when completion can be replayed after persistence.
- **Decision:** Keep Crusher inventory, processing and buffered output exclusively in the server BlockEntity/core snapshot. Menus share those live slots but own no machine state; removing a viewer cannot roll back consumed input or advance progress. Persist `OUTPUT_BLOCKED` with its pending result and commit it once after capacity becomes available. Handle custom controls on the server main thread and reject an already-disconnected sender before any target lookup or mutation.
- **Legacy behavior:** Legacy basic machines retained progress and buffered outputs in tile NBT and used server containers around the tile inventory. The modern port preserves the machine-owned lifecycle and server authority without reproducing legacy container packets.
- **Intentional differences:** The deterministic test suite models interleaved main-thread actions, chunk save/reload and viewer teardown; long-running real-network latency/soak remains T142 rather than being claimed complete here.
- **Tests or evidence:** `MultiplayerAbuseAndDuplicationTest` covers 100 rapid controls, close-mid-process, blocked-output unload/reload, removed-viewer writes and two-player rapid shift-click conservation. `DisconnectedPayloadTest` proves a disconnected sender is rejected even with an otherwise valid target. Full automated acceptance repeats build, datagen, real dedicated-server save/restart and headless-client load.

### D034 — Graphical QA is real-client evidence, not simulated artwork

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** Cross-phase QA infrastructure
- **Context:** Headless resource loading and server NBT checks could not reveal indistinguishable machine faces, missed crosshair interactions or inventory slots drawn away from the vanilla GUI texture.
- **Decision:** Run the actual NeoForge client at 1280x720 under Xvfb, Openbox and Mesa software OpenGL. Drive a local-only superflat server through RCON, use xdotool for player input, capture the actual game window and pair visual evidence with authoritative server state. Keep the environment isolated from the user-facing 25575 server.
- **Intentional boundary:** Screenshots establish layout, direction, visible feedback and successful interaction. They do not approve final art direction or reproduce every physical GPU/driver.
- **Tests or evidence:** The four-image suite distinguished Engine/Crusher fronts, showed Chinese rear-input feedback, proved rear Steam Bucket input with 250 stored KU and `stopped=false`, and showed Copper Ore in the visible Crusher input slot.

### D035 — Compile and test against the oldest pinned compatibility baseline

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** Cross-phase compatibility foundation
- **Context:** Optimized FPS 3.1.23 for Minecraft 1.21.1 pins NeoForge 21.1.230, while GT6 Modern initially packaged `[21.1.248,)`. A launcher using the pack's declared runtime could reject GT6 Modern before any mod code ran, even though a 21.1.248 development client passed.
- **Decision:** Use NeoForge 21.1.230 as the compile, unit-test, graphical-client and packaged minimum baseline. Pin the Modrinth project/version/mrpack hash, verify every downloaded file and run the real 24-mod client as a repeatable compatibility gate. Newer NeoForge versions are secondary forward-compatibility coverage and must not silently raise the minimum.
- **Consequences:** Code that needs an API newer than 21.1.230 must either use a safe compatibility adapter or explicitly revise this decision with new evidence. Third-party pack warnings are classified by stack ownership and terminal outcome rather than raw log count.
- **Tests or evidence:** `./gradlew test build` passed on 21.1.230; packaged metadata is `[21.1.230,)`; the pinned Optimized FPS client loaded GT6 Modern plus ModernFix/Lithium/Sodium/Iris/FerriteCore/ImmediatelyFast, joined the isolated server and completed the full graphical interaction suite.

### D036 — Transport topology caches deterministic connected components

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T080
- **Context:** Legacy connectors persist six reciprocal side bits, while item and fluid pipe operations discover reachable pipes through temporary recursive or frontier traversals. Repeating that discovery for every transfer would couple modern flow to tile implementation and make large networks expensive and difficult to test.
- **Decision:** Keep a pure-Java structural graph keyed by namespaced dimension plus block coordinates. Physical edges are canonical undirected pairs. Every connected component has a deterministic identity equal to its smallest node and is exposed only through immutable sorted snapshots. Node/edge additions update the touched components directly; edge and node removals traverse only the former component because only that component can split.
- **Legacy behavior:** Preserve explicit connector membership, reciprocal physical connectivity, cycle/bridge distinction and visited-node traversal. The model still rejects cross-dimension connections and never infers a remote endpoint.
- **Intentional differences:** Cached component membership replaces per-transfer recursive scans and the tile-local six-bit mask. Connector family compatibility, covers, sided input/output, capacity, flow, chunk events and rendering are deliberately absent from T080 and remain T081-T085 work.
- **Tests or evidence:** `TransportGraphTest` covers canonical identity, insertion-order-independent snapshots, idempotent revisions, cycle and bridge disconnection, articulation-node removal, unrelated-network locality, invalid edges and immutable views. The enforced core import boundary keeps Minecraft and NeoForge types out.

### D037 — Loaded BlockEntities are the source of transient transport topology

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T081
- **Context:** A transport graph must follow placement, removal, neighbour changes, chunk unload and world reload without scanning every block or retaining edges to unloaded objects. NeoForge 21.1.230 also warns that level interaction directly inside `ChunkEvent.Load` can deadlock before the chunk reaches full status.
- **Decision:** Treat server-side BlockEntities implementing `TransportNodeHost` as the source of active nodes. Reconcile placement and neighbour changes within the changed position plus six neighbours. Queue chunk loads and read only the loaded chunk's BlockEntity map on the following level tick. Maintain a per-chunk node index for unload, and discard the per-level graph on `LevelEvent.Unload`.
- **Legacy behavior:** Preserve immediate local connection reconciliation, reciprocal endpoint approval, invalidation on removal and dead/unloaded tiles being absent from the active network.

### D075 — Complete data-driven machine catalog and energy-family shells

- **Status:** Accepted
- **Date:** 2026-08-21
- **Task:** T127E
- **Context:** The legacy loader registers 1,354 live machine variants across 26 concrete MultiTileEntity behavior families. Hand-writing one BlockEntity per variant would duplicate hundreds of near-identical parameter bindings; the T127A-D generators already proved that deterministic catalogs plus family runtimes are the correct expansion strategy.
- **Decision:** Generate a complete machine catalog from the pinned `Loader_MultiTileEntities.java` covering all 1,354 live registration rows, grouped into 26 behavior families. Register every variant as a stable `machine/<family>/<legacyId>` world block sharing one BlockEntityType per family. Implement pure-core runtimes (energy machine state, processing machine, multiblock formation) in `core` with versioned snapshots; `neoforge` provides MachineBlock/MachineBlockEntity shells, family BlockEntityTypes, native packet capability wiring and catalog-driven blockstate/model/loot assets. Resolve every `machines`, `multitile_registrations` and machine-bearing `energy_transport` T120 entry to a terminal state in batch 006. Flux-only and BuildCraft-only classes stay PHASE_13_COMPAT (D073); abstract/GUI helper classes are MODERN_REPLACEMENT by the family runtimes.
- **Legacy behavior:** Preserve material parameterization (efficiency, capacity, input/output, energy families, side maps, recipe maps, texture), single-block vs multiblock distinction, whole-packet energy semantics, loss-on-overflow accounting and per-family inventory/fluid/tank conventions. 12 commented-out registration rows are excluded exactly as the T120 scanner excludes comments.
- **Intentional differences:** Numeric MultiTile IDs become namespaced catalog paths; mutable registration tables become generated immutable TSV/JSON catalogs; versioned semantic NBT replaces raw legacy NBT; full recipe data and GUI polish remain T127F/H. The generic iron-block placeholder assets are T127H presentation, not gameplay identity.
- **Evidence:** `LegacyMachineCatalogGenerator` produces 1,354 entries (26 families, 325 recipe-mapped, 521 energy-accepted, 312 energy-emitting) with deterministic SHA-256 and zero unknown families; `verifyMachineCatalog` and `verifySemanticCoverage` pass. The ledger advances `machines` 255/255, `multitile_registrations` 1,354/1,354 and `energy_transport` 82/82 to terminal states (zero UNREVIEWED/PARTIALLY_MIGRATED in those categories; global 4,171 terminal, 1,290 partial, 23,658 unreviewed). Core tests cover the energy state machine and full catalog loading; NeoForge tests cover family BlockEntity persistence and self-drop loot; `./gradlew build` and two deterministic `runData` passes (13,661 files, second pass zero writes) succeed.

### D076 — Energy-family machine shells emit via probe/commit with return-undelivered

- **Status:** Accepted
- **Date:** 2026-08-21
- **Task:** T127E follow-up
- **Context:** The initial T127E shell ticked with a fixed zero demand, so production could only be discarded or stored. Before T127F wires real consumers, catalog shells need deterministic, conservation-safe emission: whole-packet receivers can accept less than a probed offer, and naive "deduct then emit" would create deficits or duplication.
- **Decision:** Each server tick the shell (1) gathers adjacent `NATIVE_PACKET_ENERGY` receivers, (2) probes their demand with simulated reception (type-mismatched receivers skipped), (3) runs the core `EnergyMachineState.tick` against that summed demand, (4) commits whole packets in receiver order, and (5) credits any undelivered units back via `returnUndelivered` — capped at buffer capacity, with the excess recorded as explicit `overflowDiscarded`. Committed emission consumes the packet units plus conversion loss from the buffer; when the buffer cannot cover both, emission and loss are scaled down so `emit + loss == stored` (full consumption, no deficit). Conversion loss is never refunded. Production overflow accumulates in `overflowDiscarded` across ticks. `receivePacket` rejects size×count arithmetic overflow instead of wrapping. Machine save data whose schema version is unsupported is skipped with a server warning and the shell starts from its default empty buffer rather than failing the chunk load. `MachineCatalog.loadDefault()` caches the immutable catalog for the process lifetime.
- **Legacy behavior:** Legacy GT6 emitters deducted their output when emitted and could lose output no receiver accepted; machine conversions consumed declared efficiency losses. The T053 Bronze Steam Engine slice deliberately preserves the spend-even-if-unaccepted parity rule.
- **Intentional differences:** Catalog shells never spend energy no receiver accepts: undelivered units return to the buffer. Unsupported machine save schemas degrade to an empty machine instead of crashing the chunk, keeping the schema version as the forward-compatibility surface (the Crusher's fail-closed restore under D033 remains unchanged). Sided routing and real fuel/inventory input remain placeholders until T127F.
- **Tests or evidence:** `EnergyMachineStateTest` covers loss-from-buffer emission, full-drain and scaled-back emission, accumulated overflow, return-undelivered crediting/capping/no-ops, accounting reset and overflow-safe packet math; `MachineBlockEntityTest` covers probe demand summation, type-mismatch skipping, ordered distribution, probe-then-commit consistency and unsupported-schema load tolerance; `MachineBlockAssetsProviderTest` pins the object-map blockstate format; `MachineCatalogTest` pins singleton caching.

### D077 — Generalized recipe value model binds energy family to the recipe map

- **Status:** Accepted
- **Date:** 2026-08-22
- **Task:** T127F (batch A)
- **Context:** `ProcessingRecipe` was a single-input, fluid-less, chance-less Crusher slice. The T127F recipe migration needs the legacy `Recipe.java` value surface: `mInputs`/`mFluidInputs`/`mChances`(万分比)/`mSpecialValue`/flags, and a single `mEUt` rate whose meaning is determined by the map's machines, not by the recipe.
- **Decision:** Extend `ProcessingRecipe` as an immutable record with appended defaulted components: `itemInputs` (`RecipeItemInput`, where count 0 = template that must be present but is never consumed, matching legacy `IL.X.get(0)`), `outputChances` (basis points, 10000 = 100%, stored 0 = legacy unset and behaves as guaranteed per L756–767), `fluidInputs`/`fluidOutputs` reusing `FluidVolume`/`FluidId` from the T127C fluid model, `energy` (generalized `EnergyRequirement`), `specialValue` (unit declared by the map, mirroring `mNEISpecialValuePre/Post`) and `flags` (`needsEmptyOutput/noNBTChecks/canBeBuffered` defaulting to legacy `F/F/T`). The legacy six-argument constructor stays source-compatible and defaults `energy` to `KINETIC_PUSH` (the D025 Crusher slice) with a rate that must equal `requiredPower`. The recipe's energy family is validated against its map by `RecipeEnergyBinding`, which joins the T127E machine catalog's `energyAccepted` legacy unit codes (RU/KU/EU/HU/…) per `recipeMapId`; maps without catalog rows pass unvalidated. `RecipeIndex` gains a generalized deterministic lookup over multi item inputs (consumed counts summed across stacks) and fluid inputs, while the legacy single-input `find` never matches recipes requiring extra inputs or fluids.
- **Legacy behavior:** Field semantics and defaults from `gregapi/recipes/Recipe.java` L662–714; chance basis 10000; per-item Bernoulli output rolls stay a machine-side concern (the model stores the rate only). Special-value units (Crucible K, Fusion LU, BlastFurnace heat) are declared per map as in legacy NEI metadata.
- **Intentional differences:** Recipes are validated immutable value objects that reject malformed shapes (negative counts, chance out of `[0,10000]`, duplicate item/fluid input identities, mismatched chance arrays, energy/kinetic rate disagreement) at construction instead of relying on runtime guards; the energy family is an explicit identity rather than implicit global unit arithmetic; chance rolls are not implemented in this batch (model only).
- **Tests or evidence:** `ProcessingRecipeTest` (legacy defaults, generalized semantics, malformed rejection), `RecipeIndexTest` (template presence, multi-input, fluid gating, determinism), `RecipeEnergyBindingTest` (unit codes, catalog join, per-map acceptance incl. Mixer rejecting KU).

### D078 — Legacy recipe call catalog extracted statically with unresolved-as-scope-map

- **Status:** Accepted
- **Date:** 2026-08-22
- **Task:** T127F (batch B)
- **Context:** The pinned legacy loaders register thousands of recipes through `RM.<Map>.addRecipeN(...)` helper families (verified against `gregapi/recipes/Recipe.java` L173–279: a simple family `addRecipeN(aOptimize, aEUt, aDuration, [aChance|long[] aChances], inputs, fluids, outputs...)`, an extended five-boolean family adding `aCheckForCollisions/aFakeRecipe/aHidden/aLogErrors`, and the raw 11-argument `addRecipe(...)` overload). Migrating recipes requires a deterministic, provenance-tracked inventory of every call site before any semantic conversion.
- **Decision:** `LegacyRecipeCatalogGenerator` (module `migration-tools`) statically extracts every `*.addRecipeN` call from `gregtech/loaders/` using comment-stripping (`JavaSourceSanitizer`, offset preserving) plus balanced-parenthesis multi-line call recovery. Each entry records source file/line, receiver, `RM.<Map>` symbol (`recipeMapId = gt6modern:recipe_map/<lowercase>` per the T127E convention), signature family, literal `euPerTick`/`duration`/`outputChance(s)` (basis points, aligned with D077's `ProcessingRecipe` model)/`specialValue` where statically knowable, extended-family flags, and the verbatim symbol expressions of every argument with arbitration-table resolution only (`MT.*` via the T127A material catalog, `OP.*` via the T127B form catalog, `FL.*`/`FL.make("…")` via the T127C fluid catalog). Calls that static analysis cannot evaluate (loop bodies, non-`RM` parameter receivers, runtime-variable arguments) are kept as entries with status `unresolved` plus a machine reason — they are the scope map for later batches, not failures. Unknown symbols (OM/IL/ST and any leaf missing from a table) stay `unresolved` rather than guessed. `gregtech/compat/`, `addFakeRecipe` calls, extended-family calls with a literal fake flag, and `gregapi/data/RM.java` helper-internal calls are excluded from entries and only counted in the summary.
- **Legacy behavior:** Signature families and flag positions verified line-by-line against `Recipe.java` L163–279; fake/hidden semantics follow `addFakeRecipe` and the extended `aFakeRecipe` parameter.
- **Intentional differences:** The catalog is a lossless call-site record, not a semantic recipe set — chance-vs-input overload ambiguity at argument index 3/7 is resolved only for literal `long`/`new long[]{...}` values (never guessed), per-argument `dynamic` marking uses a conservative bare-lowercase-identifier heuristic, and chained setters (`.setSpecialNumber(...)` etc.) are not extracted in this batch. The raw 11-argument signature template applies only to literal `RM.<Map>` receivers: `addRecipe` calls on other receivers (`GameRegistry`, `ArcFurnaceRecipe`, `CrusherRecipe`, parameter passthroughs) are classified `signatureFamily:"unknown"` with no signature fields extracted, since their argument positions are unrelated to the RM RecipeMap contract. Brace-less single-statement loop bodies (`for (...) stmt;`) are tracked as loop regions the same way braced bodies are.
- **Tests or evidence:** `LegacyRecipeCatalogGeneratorTest` (multi-line joining, comment immunity, chance arrays, fluid `FL.make` resolution, unresolved reasons incl. loop/parameter-receiver/dynamic, brace-less loop-body classification, non-RM raw-receiver suppression with RM raw still parsed, full-tree determinism with the tracked zero-diff verify task `verifyRecipeCatalog`).

### D079 — First reviewed ore-processing recipe batch carries only the locked Crusher slice; the static remainder of the ore files is arbitrated as deferral gaps

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch C)
- **Context:** The ore-processing domain (`Loader_Recipes_Ores.java` + `Loader_OreProcessing.java`) is the first reviewed recipe batch target. The batch B catalog shows 57 statically resolved entries in the two files (50 Sifting dirt/grass rows, 3 Smelter Monazite, 3 Drying Biotite/SluiceSand, 1 Centrifuge DarkAsh); inspection of all 294 catalog entries found none expressible with the current core catalogs: every row depends on materials outside the 25-material reviewed set (Ash, Sand, Stone, SluiceSand, Basalt, RareEarth, Monazite, Biotite, …), forms outside the 7-form set (crushedPurified, crushedCentrifuged(±Tiny), gem family, blockDust, rockGt, chunkGt, dustDiv72), vanilla/cross-mod concrete items (`IL.*`/`ST.*`), or per-material runtime data. The genuine ore→crushed→dust chain is generated at runtime by `RecipeMapHandlerCrushing`/`RecipeMapHandlerPrefixShredding` Prefix×Material handlers and `IOreDictListenerEvent` callbacks (R1); `OreProcessing_Maceration`→`RM.pulverizing` in the pinned commit registers only IC2/TE/Railcraft mirror recipes, not GT machine recipes.
- **Decision:** (1) `ReviewedContentGenerator` gains a second reviewed-batch kind `processing-recipes` (recipes-only, per-recipe `legacyProvenance` with reviewBasis/legacyFile/legacyLines/registrationSite, provenance mandatory and never guessed); the four T120-reviewed Crusher recipes move from `batch-001-metals.json` to `migration/reviewed/batch-002-ore-processing.json` with values locked (ratios 1 ore→2 crushed/dust, durations 128/384/384/128 ticks, 16 KU/t via the existing Crusher KU/RU machine-catalog join; guaranteed outputs keep legacy chance semantics 10000‱ = guaranteed). Generated `GeneratedReviewedProcessingRecipes.java` and the four datagen crusher JSONs are byte-identical to before. (2) All 295 T120 call sites of the two files plus the `gt.recipe.crusher` list entry are arbitrated in `migration/resolutions/007-t127f-ore-processing-recipes.json` (T128 ledger schema, PARTIALLY_MIGRATED) with machine-readable deferral decisions: `dynamic-handler` 71, `form-fluid-item-pending` 29, `form-pending` 95, `material-pending` 69, `item-symbol-pending` 30, `fake-recipe-not-migrated` 1, `carried-crusher-slice` 1. The table is drafted by the checked-in `tools/migration/scripts/generate-ore-processing-resolutions.ps1` (deterministic; classification priority dynamic > form+fluid+item > form > material > item).
- **Legacy behavior:** `RecipeMapHandlerCrushing` L78–137 (crushed→dust→gem output fallback, `128 * stackSize * max(1, toolQuality+1)` duration, 16 EUt, prefix byproducts at 10000‱), `Loader_Recipes_Handlers.java` L77 registration, `RM.java` L135 Crusher map; verified per file during this batch.
- **Intentional differences:** No dynamic handler expansion is migrated or invented in this batch (R1 gap by policy); the per-material Crusher expansion beyond Cu/Au/Fe/Sn stays deferred because `mOreMultiplier`/`mToolQuality` are not yet in the modern material catalog; cross-mod mirror registration via `RM.pulverizing` is not GT6 machine behavior and is not ported.
- **Correction (task-3 review Important-1, fixed in the review-fix commit):** the initial ledger draft classified the 29 straight-line static Bath Pyrotheum rows (`Loader_Recipes_Ores.java` L193–221, concrete `MT.*` materials + in-catalog `crushed` form) as `dynamic-handler` because their only dynamic tokens are the local aliases `tStack`/`tPyrotheum` assigned once at L191–192 from concrete `OP.chunkGt`/`MT.Pyrotheum.liquid` expressions; that evidence text ("expands per material at runtime") contradicted the legacy source. Those rows are now `form-fluid-item-pending` with evidence naming the real blockers (missing `chunkGt` form, unbound Pyrotheum fluid, `IL.TE_Slag_Rich`/`IL.IE_Slag` item symbol): dynamic-handler 100 → 71, form-fluid-item-pending 0 → 29. This also supersedes the original task-3 report self-review item 1, which had described L193–211 as "unresolved-but-concrete" while the ledger said dynamic — the ledger is now consistent with the source. The classification script is checked in (`tools/migration/scripts/generate-ore-processing-resolutions.ps1`) so the taxonomy is reproducible.
- **Tests or evidence:** `OreProcessingRecipeChainTest` (per-material ratio/duration/power, guaranteed-chance semantics, energy binding, exact four-recipe set), `ReviewedContentGeneratorTest` (determinism across both batch kinds, `recipeBatchIds` manifest, provenance-mandatory rejection); `generateReviewedContent` and `generateSemanticCoverage` regenerate deterministically with the tracked verify tasks green.

### D080 — Chemistry/fluid recipe batch resolves legacy fluid arguments by catalog arbitration; batch kind `fluid-processing-recipes`

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch D)
- **Context:** The chemistry/fluid domain (`Loader_Recipes_Chem.java` + `Loader_Recipes_Alloys.java` + `Loader_Recipes_Decomp.java`, 415 T120 call sites) exercises the D077 fluid surface against real legacy data. Legacy fluid arguments come in two forms: `FL.make("name", mB)`/`FL.<Constant>.make(mB)` (plain mB amounts) and `MT.<X>.liquid/gas/fluid(materialAmount, roundUp)` (material-unit amounts converted by `UT.Code.units` at `CS.java` U=648648000 with the material's registered per-unit mB amount, `OreDictMaterial.java` L1306–1320). The existing `FluidProcessingRecipe` model (D029 selector/duration/family) covers fluid-only rows exactly; `Recipe.getOutputs` L741–771 applies `mChances` to item outputs only, so fluid-only rows never carry chance semantics.
- **Decision:** (1) New reviewed-batch kind `fluid-processing-recipes` in `ReviewedContentGenerator`: recipes-only, per-recipe `legacyProvenance` (reviewBasis/legacyFile/legacyLines/registrationSite, mandatory), `selector`, `fluidInputs/fluidOutputs` (`gt6modern:` fluid ids + mB), `durationTicks`, `energyType`/`energyUnitsPerTick` (electricity-only in this batch, matching the EU machines of the domain); generation emits `GeneratedReviewedFluidProcessingRecipes.java` (core, plain `FluidProcessingRecipe` constructors) and manifest `fluidRecipeBatchIds`/`fluidRecipeCount`. (2) Fluid resolution arbitration: `FL.make`/`FL.<const>.make` names resolve against the T127C catalog by legacy name (amounts verbatim in mB); `MT.<X>.state(amount, roundUp)` resolves by material identity — the catalog's `materialId` plus phase binding — with mB = material-unit fraction × `amountPerMaterialUnitMb` (1000 for every fluid in this batch; steam 160000 at U per-unit confirmed against `STEAM_PER_WATER` semantics) under the legacy `UT.Code.units` rounding flag; ambient-state `.fluid(...)` calls (aqua regia inputs, HCl) resolve to the catalog phase of that fluid (HCl is the gas in T127C, mirroring `FL.java` "hydrochloricacid" GAS). (3) `batch-003-chem-fluids.json` locks 18 fluid-only recipes: 2 Smelter annealing passes (Alloys L34–35), 9 Mixer chemistry rows (Chem L151/155/156/157/158/266/267/268), 2 SteamCracking rows (L368/369), 3 Centrifuge isotope rows (L471/476/477), 3 Drying rows (L526/527/528). (4) All 415 domain call sites are arbitrated in `migration/resolutions/008-t127f-chem-fluids-recipes.json` (drafted by the checked-in `tools/migration/scripts/generate-chem-fluids-resolutions.ps1`, deterministic and idempotent; classification priority migrated > dynamic-handler > form > material > item-symbol > circuit-selector > item-input > fluid-not-in-catalog): migrated-fluid-slice 18, dynamic-handler 194, form-pending 17, material-pending 153, item-symbol-pending 1, circuit-selector-pending 21, item-input-pending 4, fluid-not-in-catalog-pending 7. (5) `CompleteFluidCatalog.loadDefault()` is now a cached singleton with a `registry()` view; the neoforge `FluidProcessingRecipeJson.decode` validates fluid ids against the complete T127C catalog instead of the 6-entry starter registry. (6) Chance-bearing chemistry rows all consume item inputs of catalog-external materials and stay arbitrated (see 008); no fabricated chance data enters this batch.
- **Legacy behavior:** `Recipe.java` L163–279 signature families (verified per call site), L741–771 item-only chance application, L279–1291 material state binding and `UT.Code.units` rounding (`UT.java` L1677–1683); `Loader_Recipes_Chem.java`/`Loader_Recipes_Alloys.java` source lines locked in each recipe's provenance; `RM.java` map declarations via `recipeMapId` joins.
- **Intentional differences:** The generator pins energy family `electricity` per map family for this batch rather than joining `RecipeEnergyBinding` per machine (fluid maps' machines are EU-only in the T127E catalog; the binding check stays available for item recipes); vanilla water and its temperature/cross-mod variants (`FL.Water`, hot/cold/boiling water, `Reikygen`/`Reikanol`/`Heavy_Reiker`, swampwater, stagnantwater, `ic2hotwater`) have no T127C catalog entries and the rows referencing them stay arbitrated rather than mapped to placeholder fluids; circuit-selector (`ST.tag`) recipes stay arbitrated until programmable-circuit items exist.
- **Tests or evidence:** `ChemFluidRecipeBatchTest` (exact 18/19 counts, catalog-known fluids, electricity family and rates, verbatim smelter/cracking/drying amounts, material-unit ratios incl. U2/U200/U1000 fractions and the legacy nitro-fuel mass imbalance, isotope cascade, deterministic indexing with the starter Bronze recipe); `ReviewedContentGeneratorTest` extended for the third batch kind; neoforge `GeneratedStarterResourcesTest`/`FluidProcessingRecipeSerializationTest` cover the 19 generated JSONs via the full-catalog decoder; dedicated-server acceptance log assertion updated to 19 loaded fluid recipes.
- **Correction (task-4 review Important-1 + Minor-1, fixed in the review-fix commit):** the original D080 text and the task-4 report claimed the chemistry domain had "only three groups" of non-100%-chance rows (Autoclave L274–285, DistillationTower L350–351, CryoDistillationTower L363–365). An independent review scan found **five groups / 38 rows**: the missed groups are DistillationTower L352–360 (9 rows, chances 5000/4000/3000/2000/1000; blocked by the dynamic `FL.lube(...)` method-family argument plus dustTiny WaxParaffin/Asphalt/PetCoke item outputs outside the material catalog) and Roasting L446–459 (14 rows, `tChances = {8000,8000,8000}`; blocked by the loop variable `tAir`/`tChances` runtime expansion plus OREMATS input materials outside the catalog). Both groups were already arbitrated `dynamic-handler` in resolutions/008 — no row was silently dropped — but "every chance-bearing chemistry call site needs materials/forms outside the current catalogs" was inaccurate for them (they first block on dynamic arguments). Separately (Minor-1), L350/L351 evidence wrongly listed Glycerol as a material blocker although `gt6modern:glycerol` is a bound T127C fluid; the root cause was twofold in the ledger script: (a) material blockers were collected before fluid-binding checks without distinguishing fluid-state-only usage, and (b) PowerShell hashtables and `-eq` are case-insensitive, so the `MT.NO` (nitrogen monoxide) symbol lookup misresolved to `MT.No` (nobelium) and produced a phantom "no T127C binding" blocker. The script now uses ordinal case-sensitive dictionaries, matches against whitespace-compacted argument text (the legacy source separates symbol and state with spaces, e.g. `MT.NO2   .gas`), and excludes state-bound materials with resolving bindings from material blockers. Consequence: five previously misclassified pure-fluid rows — L154 (2 U NO + 1000 mB O2 -> 3 U NO2, Mixer 48t/16), L179–L181 (calcothermic UF4/U238F4/U235F4 reduction family, Mixer 112t/16) and L182 (UF6 -> U-238F6 + U-235F6 enrichment split 5:2, Centrifuge 120t/512) — turned out fully expressible and are migrated into batch-003 in the same review-fix commit (23 reviewed fluid recipes total, 24 with the starter Bronze). The 008 ledger was regenerated from the fixed script: migrated 23, dynamic-handler 194, material-pending 128, circuit-selector-pending 32, form-pending 17, fluid-not-in-catalog-pending 15, item-input-pending 5, item-symbol-pending 1, migratable-not-yet-selected 0. The task-4 review's own spot-check premise ("L154 blocks because NO.gas has no T127C binding") stemmed from the same case-insensitivity and is superseded by this correction.

### D081 — Chemistry/ore catalog extension (batch D2): processed-ore forms, seven chemistry materials, zero-rate energy semantics

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch D2)
- **Context:** The batch C/D arbitration tables (007/008) block dozens of real recipes on the small starter catalogs. The highest-value coherent unlock for the mandated chance-bearing item+fluid rows is the Autoclave bauxite family (`Loader_Recipes_Chem.java` L274–285, `addRecipe2(T, 0, 1500|3000, {10000,5000,5000}, ...)`), which simultaneously needs the `crushedCentrifugedTiny` form, seven materials outside the reviewed set, and a legal way to express the legacy `mEUt = 0` (the recipe draws its process energy from the consumed 48000/96000 mB steam, not the machine's energy network).
- **Decision:** (1) Form extension in `StarterMaterialForms`: `crushed_purified`/`crushed_purified_tiny`/`crushed_centrifuged`/`crushed_centrifuged_tiny` with the exact legacy `OreDictPrefix` material stats (`OP.java` L137–140: 10*U8, 10*U72, 11*U8, 11*U72). (2) New tag `MaterialTags.ORE_PROCESSING` gates the processed-ore prefixes: the four starter ores gain it alongside `ORE_FORMS`, while the three new ore materials (bauxite/ilmenite/rutile) deliberately carry only `ORE_PROCESSING` — the host derives world ore blocks from the plain ore form (`StarterOreBlockFamilies`), and their ore-block/worldgen content batch is still pending. (3) New core `ChemistryMaterials` (7 composed materials: bauxite, ilmenite, rutile, potassium_hydroxide, sodium_hydroxide, potassium_aluminate, sodium_aluminate) locked to the T120 material catalog (legacySymbol identities, `setMcfg`/`uumMcfg` unit-ratio components, RGBA factory colors) with legacy `heat()` semantics (single-argument `heat(x)` → boiling `2x` per `OreDictMaterial.java` L906–913; no `heat()` call → the L248 defaults 1000/3000; rutile follows its titanium-anchored expression 2041/3560). Compounds use the composed-material kind (`Material#alloy`) — the kind covers any fixed composition, not only metal alloys. (4) `EnergyRequirement`/`KineticPowerRequirement` now accept a zero rate (legacy `mEUt = 0`), and `RecipeEnergyBinding.isEnergyTypeAccepted` passes any zero-rate recipe regardless of family: a recipe that draws no machine energy has nothing to bind (Autoclave machines accept only TU in the T127E catalog, so a positive electricity rate would be rejected). (5) Host presentation follows the starter pipeline: all 7 extension materials map to the `METALLIC` shape family as a placeholder (their legacy `SET_DULL`/`SET_CUBE` families are not ported yet), the four processed-ore prefixes gain exact non-logo CC0 legacy texture pairs (see `docs/topics/ASSET_PROVENANCE.md`), `c:`-namespace tag families (`purified_ores`, `tiny_purified_ores`, `refined_ores`, `tiny_refined_ores`), and en/zh display names from the T120 `oreDictionaryName`s; material-form items grow 133 → 182.
- **Legacy behavior:** `OP.java` L137–140 prefix material stats; `OreDictMaterial.java` L248 default thermal points and L906–913 `heat()` overloads; `MT.java` definitions of the seven materials (T120 catalog identities with definition SHAs); `Recipe.java` accepting `aEUt = 0`.
- **Intentional differences:** The processed-ore capability is a separate tag from world-ore presence, so no ore blocks/items/worldgen are created for the extension materials in this batch; bauxite's composition keeps its T120 `Al2O3` component by id even though `alumina` itself is not yet a registered core material (components are not registry-validated; registering the referenced materials belongs to their own batch); placeholder METALLIC shape family for all seven materials until a shape-set batch ports `SET_DULL`/`SET_CUBE`.
- **Tests or evidence:** `ChemistryMaterialsTest` (T120-locked compositions, thermal points incl. single-argument and default heat semantics, tag/form capability split), `MaterialFormModelTest` (11-form registry, exact per-item material amounts, bronze still rejecting ore-processing forms), `StarterMaterialsTest` (32-material registry), `RecipeEnergyBindingTest` (zero-rate bypass against the TU-only Autoclave catalog join, positive electricity still rejected), `ProcessingRecipeTest`/`FluidProcessingRecipeTest` (zero rates legal, negative rejected), neoforge count/tag/texture/translation tests updated to the 182-item catalog; `runData` twice with zero writes on the second pass.

### D082 — First generalized (item+fluid, chance-bearing) recipe batch: the Autoclave bauxite family

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch D2)
- **Context:** The batch D review hard requirements for batch D2 were (1) at least one real non-100%-chance entry migrated under the legacy `mChances` basis-point semantics, and (2) at least one item+fluid mixed recipe carried by the batch A `ProcessingRecipe.generalized` value model rather than the D029 fluid-only model. The D081 catalog extension unlocks exactly one coherent family satisfying both at once: the twelve static Autoclave rows `Loader_Recipes_Chem.java` L274–285 (`addRecipe2(T, 0, 1500|3000, new long[]{10000,5000,5000}, ...)`), which consume bauxite dust/small/tiny + KOH or NaOH dust items plus 48000/96000 mB steam, and output KAlO2/NaAlO2 dust plus chance-gated crushedCentrifugedTiny Ilmenite/TiO2 items and 1050/2100 mB distilled water.
- **Decision:** (1) New reviewed-batch kind `generalized-recipes` in `ReviewedContentGenerator`: recipes-only with mandatory per-recipe `legacyProvenance` (reviewBasis/legacyFile/legacyLines/registrationSite), `itemInputs` (material/form/count; count 0 stays reserved for template inputs, first entry must be consumed), `outputs` with a mandatory same-length `outputChances` basis-point array (verbatim legacy values including 10000), `fluidInputs`/`fluidOutputs` (`gt6modern:` ids + mB), `durationTicks`, and `energyType`/`energyUnitsPerTick` (electricity family, non-negative rate). Materials must be in the starter/batch/D081-extension set; forms must be in the 11-form core catalog; the map whitelist for this batch is `autoclave`. Generation emits `GeneratedReviewedGeneralizedRecipes.java` (core, `ProcessingRecipe.generalized` constructors) and manifest `generalizedRecipeBatchIds`/`generalizedRecipeCount`. (2) `migration/reviewed/batch-004-autoclave-bauxite.json` locks all twelve rows verbatim (input form/count mixes incl. dustTiny×18, steam 48000/96000, distilled water 1050 = 300+750 and 2100 = 600+1500 evaluated, durations 1500/3000, chances {10000,5000,5000}, EUt 0 = steam-carried process energy per D081). (3) The neoforge `ProcessingRecipeData` codec grows optional `item_inputs`/`output_chances`/`fluid_inputs`/`fluid_outputs`/`energy_type`/`energy_units_per_tick` fields: the four starter crusher JSONs keep the legacy single-input shape byte-identically, generalized recipes decode through the full T127C fluid catalog, and `kinetic_power_per_tick` becomes non-negative with a rate-equality check. The datagen provider emits the twelve new `data/gt6modern/gt6modern/processing_recipes/autoclave/*.json` files; the dedicated-server acceptance asserts 16 loaded processing recipes. (4) Both arbitration scripts rerun against the extended catalogs: 007 reclassifies form-pending 95 → 43 into material-pending 69 → 121 (no ore-domain row became migratable — remaining blockers are gem/rockGt/chunkGt/blockDust forms, stone-family materials, IL./ST. item symbols and dynamic handlers); 008 gains `migrated-generalized-slice` 12 with the D081 extension reclassifying material 128 → 121, form 17 → 5, circuit-selector 32 → 38, item-input 5 → 6 (dynamic 194 and fluid-not-in-catalog 15 unchanged). (5) The `ST.tag`-bearing Electrolyzer rows and the no-item-output rows (e.g. CatalyticCracking L373–376 with template Pt dust, DistillationTower L352–360 with `FL.lube` dynamics, CryoDistillationTower L363–365 needing Ice/Ash materials) remain arbitrated; migrating those needs either the circuit item, a fluid+item-output model extension, or further material batches.
- **Legacy behavior:** `Recipe.java` L179–181 chance-array overload family (verified per row: `{10000,5000,5000}` applies to the three item outputs only, `Recipe.getOutputs` L741–771), `addRecipe2(T, 0, dur, ...)` zero-EUt semantics, `FL.Steam.make`/`FL.DistW.make` literal mB amounts (DistW arguments are evaluated legacy expressions `300+750`/`600+1500`), `OP.dust/dustSmall/dustTiny` material-unit counts (1/¼/⅙ of U per stack per D081's form amounts), `RM.java` L91 Autoclave map declaration.
- **Intentional differences:** Twelve recipes migrated versus the 20–60 target of the batch brief: every other candidate row that the catalog extension unblocks is blocked by an output-shape limit (item-free outputs cannot be represented by `ProcessingRecipe`, which requires at least one item output) or by circuit/dynamic/item-symbol gaps — per the "宁少勿凑数" boundary they stay arbitrated with updated evidence rather than force-fit; the energy family stays pinned to `electricity` at rate 0 (the family is vacuous at zero rate per D081, matching the D080 family-pinning precedent).
- **Tests or evidence:** `AutoclaveGeneralizedRecipeBatchTest` (12-recipe set, per-recipe chance/energy/binding assertions, single-row verbatim lock incl. fluid mB amounts, double-batch doubling, RecipeIndex item+fluid matching with insufficient-steam/missing-second-input rejections, sodium-variant chemistry), `ReviewedContentGeneratorTest` (batch-004 manifest counts, generalized determinism, basis-point and provenance rejections), `ChemFluidsResolutionLedgerTest` (new 008 decision summary incl. the 12 migrated-generalized rows and their batch-004 targets), `ProcessingRecipeSerializationTest` (generalized JSON round-trip with chances/fluids/zero-rate energy, out-of-range chance rejection), `runData` twice with zero writes on the second pass, `gradlew test build` green.

### D083 — Deformation + vanilla interaction batch (batch E) migrates zero recipes: the static surface is fully blocked and the vanilla furnace mirror needs component-capable item identity

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch E)
- **Context:** The batch E brief targeted 20–60 migrated rows from the metal deformation domain (`Loader_Recipes_Other.java` "Bender/Mixer/Lathe" rows), the Extruder `IL.Shape_*` template semantics, and the vanilla furnace mirror (`Loader_Recipes_Furnace.java` GT direct additions). Inspection of the pinned tree shows the actual layout differs from the brief's shorthand: the metal deformation matrix (ingot→plate/stick/bolt/foil/gearGt via Bender/Lathe/Wiremill/RollingMill/Anvil/Wiremill) is registered exclusively by dynamic `RecipeMapHandlerPrefix` handlers in `Loader_Recipes_Handlers.java` (R1 territory, explicitly out of batch scope), while the static rows of `Loader_Recipes_Other.java`/`Loader_Recipes_Extruder.java` are all blocked — the Mixer alloy rows (L53–L100) output standalone `IL.Compound_*` MultiItemRandomTools items (36 Compound = 4 material units, furnace-smelted 1:1 into nuggets; a general `compound` form would fabricate items for all DUST_FORMS materials), the Extruder rows consume `IL.Module_*`/`IL.Shape_*`/`ST.make(Blocks.stone)` item inputs and produce stone-family materials (Blackstone/Basalt/Stone) in unregistered forms, and the remaining resolved rows reference unregistered materials/fluids.
- **Decision:** (1) No reviewed batch-005 is created: an exhaustive scan (all 998 T120 call sites of `Loader_Recipes_Other.java` + `Loader_Recipes_Extruder.java` + `Loader_Recipes_Furnace.java` + `Loader_Recipes_Vanilla.java`) found zero rows expressible with the current core model (material/form item I/O only, 11 forms, 32 materials, water/steam/distilled-water fluids); per 宁少勿凑数 nothing is force-fit. (2) New arbitration ledger `migration/resolutions/009-t127f-deformation-vanilla-recipes.json` (generator `tools/migration/scripts/generate-deformation-vanilla-resolutions.ps1`, deterministic, idempotent) classifies all 998 sites: 479 dynamic-handler (R1), 192 no-catalog-extraction (multi-item `addRecipeX` ST.array rows the batch B extractor does not emit), 131 form-pending (plate/stick/bolt/foil/gearGt/wireFine/toolHead*… deformation output forms), 137 item-symbol-pending (IL.Shape_*/IL.Module_*/IL.Compound_*/ST.make), 38 material-pending, 20 circuit-selector-pending, 1 fluid-not-in-catalog-pending, 0 migratable. (3) The vanilla furnace mirror stays deferred as data: legacy `RecipeMapFurnace` mirrors the vanilla smelting tables and re-adds proper smelting via `Listener_Furnace_Smelting` (L143–L170, TD.Processing.FURNACE-tagged materials, dust→ingot with 0 XP for dust listeners); the modern carrier would be `data/gt6modern/recipe/smelting/*.json`, but 1.21.1 vanilla smelting results cannot carry data components, so component-backed `gt6modern:form_*` items (one `form_dust`/`form_ingot` item distinguished by `MATERIAL_ID`) cannot be targeted — inputs cannot be filtered per material and outputs would lose material identity. The mirror batch waits for either per-material item ids or component-carrying custom recipe handling; `FurnaceMirrorCandidateTest` locks the current candidate set (copper/tin/bronze; iron excluded by NEVER_FURNACE, gold currently untagged) so catalog drift cannot silently change it.
- **Legacy behavior:** `Loader_Recipes_Furnace.java` L53–L59 (removal of OreDict-able furnace rows), L71–L99 (reverse Mortar/Shredder/Sifting additions in the vanilla-table walk), L124–L140 (ANY.Clay direct smelting additions), L143–L170 (`Listener_Furnace_Smelting`: `TD.Processing.FURNACE` gate, `mTargetSmelting→mTargetSolidifying` chain, `UT.Code.units` amount folding, mExp=F for dust-family listeners, mExp=T with tool-quality XP for ore-family listeners); `gregtech/loaders/c/Loader_Recipes_Handlers.java` L175–L295 (the actual Anvil/RollingMill/Wiremill/RollBender/Compressor deformation handler registrations); `gregtech/loaders/c/Loader_Recipes_Extruder.java` (Module generator + Shape template rows); `gregtech/items/MultiItemRandomTools.java` L64–L70 (Compound items = U9 material each, 1:1 nugget smelting).
- **Intentional differences:** Zero recipes migrate versus the brief's 20–60 target — an independent per-row scan of every statically resolved domain entry confirmed none is expressible (the single fully-form-resolved row, `Loader_Recipes_Other.java` L122 `dust Obsidian + dust tMat → dust RefinedObsidian`, is a loop row with unregistered materials). Form extension (plate/stick/…) was evaluated and rejected for this batch: it unlocks no static row of the domain (the deformation matrix is dynamic handlers) while triggering the full 目录即内容 ripple; it belongs to the R1-adjacent batch that ports the handlers themselves. The zero-count outcome is locked by `DeformationVanillaResolutionLedgerTest`.
- **Tests or evidence:** `DeformationVanillaResolutionLedgerTest` (summary==entries, 998 total, per-bucket counts, zero-migratable guard, addRecipeX correlation, spot checks for Extruder L44/Mixer L53/Injector L127/Furnace L71, generator + uncreated-batch-005 recording), `FurnaceMirrorCandidateTest` (candidate set {bronze, copper, tin}, iron/gold exclusions), 009 script run twice with identical SHA-256, `verifySemanticCoverage` green after ledger regeneration, `gradlew test build` green.

### D084 — CR vanilla crafting rewrites are inventoried as a machine-readable manifest, not a runtime rewrite

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch E)
- **Context:** Legacy GT6 rewrites the 1.7.10 crafting table at load time through `gregapi/util/CR.java`: `CR.remove(...)` deletes recipes by exact input grid, `RECIPES_TO_DELATE` + the `DEL_OTHER_RECIPES*` flags delete colliding recipes by output, and `CR.shaped/shapeless(...)` register GT replacements (bucket from plates, anvil, compass, iron door/bars, …) plus new vanilla-item recipes. In 1.21.1 the equivalent mechanism is datapack recipe management (override/delete `minecraft` recipe ids under `data/<ns>/recipe/`), and the mod does not own the vanilla recipe manager at runtime.
- **Decision:** (1) New deterministic `VanillaRecipeChangesGenerator` (`tools/migration`) parses the pinned legacy loaders (`Loader_Recipes_Vanilla/Other/Woods/Food/OreDict/Temporary.java`) and emits `migration/generated/vanilla-recipe-changes.json` (+summary): three categories — delete (82 `CR.remove` grid deletions), modify (38 `DEL_OTHER*`-flagged replacements), add (91 vanilla-output `CR.shaped/shapeless` additions) — each entry carrying change id, legacy file/line, grid/output text, dynamic-slot markers, 1.7.10→1.21.1 vanilla item mappings (`Blocks./Items.` token → `minecraft:` id) and `inferredVanillaRecipeIds` anchors for the outputs with stable vanilla recipe ids; unmapped tokens keep their legacy spelling. GT material-form-output crafting recipes without DEL flags (336) are explicitly out of scope (future crafting batch) and counted in the manifest. (2) No runtime rewrite and no datapack changes are implemented in this batch: the manifest is a migration input; the landing strategy (override/delete vanilla ids in the `gt6modern` datapack generated by datagen, decision per id at implementation time) is deferred to the vanilla-interaction implementation batch. (3) The manifest is tracked and verified (`generateVanillaRecipeChanges`/`verifyVanillaRecipeChanges`, wired into `check`).
- **Legacy behavior:** `gregapi/util/CR.java` L55–L100 (`RECIPES_TO_DELATE`, `CLASSES_NATIVE/SPECIAL`, `stopBuffering` grid-scan deletion), L129–L148 (CR.MIR/BUF/REV/…/DEL_OTHER_RECIPES/DEL_OTHER_RECIPES_IF_SAME_NBT/DEL_OTHER_SHAPED_RECIPES/DEL_OTHER_NATIVE_RECIPES flag semantics); `Loader_Recipes_Vanilla.java` L43–L161 (reeds/bone/quartz/glowstone grid deletions, bucket/anvil/compass/clock/iron door/iron bars replacements, paper/book/furnace re-adds); `Loader_Recipes_Other.java` L354–L394 (alloy two-dust grid deletions incl. Cu+Sn/Cu+Zn/Fe+dust families); `Loader_Recipes_Furnace.java` smelting-table rewrite walk (mirrored policy recorded in the manifest `furnaceMirrorPolicy`, blocked per D083).
- **Intentional differences:** The legacy runtime mutation of the shared `CraftingManager` list has no modern equivalent and is deliberately not approximated; per-recipe datapack decisions (including which replacement variants stay configurable as legacy `ConfigsGT.RECIPES` toggles) are deferred rather than silently defaulted. Vanilla recipe ids are inferred for outputs with unambiguous 1.21.1 anchors only; grid-anchored deletions keep their legacy grid text as the authoritative reference.
- **Tests or evidence:** `VanillaRecipeChangesGeneratorTest` (determinism + tracked-file verification, schema invariants: unique change ids, modify⇒DEL flag, add⇒no flag, well-formed `minecraft:` ids, locked totals 82/38/91 + 336 out-of-scope, spot checks reeds/bucket/pressure-plate rows, D083/D084 policy notes), generator run twice with identical SHA-256.
- **Correction (task-6 review Important-1 + Important-2, fixed in the review-fix commit):** (1) The original D083 text (and the task-6 report plus the manifest `furnaceMirrorPolicy`) claimed the vanilla furnace mirror is blocked because "1.21.1 smelting JSON results cannot carry data components". That platform claim is wrong: since 1.20.5 (including 1.21.1) recipe results use the ItemStack codec and support a `components` field. The true and sufficient blocker is the INPUT side, exactly as the task-6 report identified: vanilla smelting ingredients match only by item id/tag and cannot filter by data component value, so the component-backed single-item `gt6modern:form_dust`/`form_ingot` ids cannot be routed per material (copper dust would smelt into any material's ingot). The deferral verdict is unchanged; the `furnaceMirrorPolicy`/`scopeNote` manifest texts and the `FurnaceMirrorCandidateTest` javadoc now state the input-side reason so a future per-material-item-id or component-aware-recipe solution is not evaluated against a false premise. (2) The 009 ledger initially classified the fully constant CokeOven coal/lignite/oilshale family (`Loader_Recipes_Other.java` L775–L815, 39 rows: `addRecipe1(T, 0, dur, <known-prefix>.mat(MT.Coal|Lignite|Oilshale, n), NF, MT.Creosote|Oil.liquid(...), <known-prefix>.mat(MT.CoalCoke|LigniteCoke|Asphalt, n))`) as `dynamic-handler`/R1, because the batch B extractor flags every bare-prefix `.mat(MT.X, n)` literal as a dynamic argument. Following the batch C Pyrotheum precedent (007 correctionNote), the ledger script now rescues CokeOven rows whose every dynamic argument is a known-prefix `.mat` literal into the static blocker pipeline: the family lands as 24 form-pending (gem/chunkGt/billet/oreRaw/blockRaw/blockIngot/blockGem rows) + 15 material-pending (nugget/ingot/crushed/crushedTiny/dust rows; blockers Coal/CoalCoke/Lignite/LigniteCoke/Oilshale/Asphalt), while the Creosote and Oil fluid bindings already resolve in the T127C catalog. Recount: dynamic-handler 479 → 440, form-pending 131 → 155, material-pending 38 → 53 (total stays 998, migratable stays 0). Migration conclusion unchanged, but the family is now correctly routed: once the coal-family materials join the catalog it is the cleanest first migration candidate of this domain. An estimated ~165 further fully-constant rows (Nanofab/Massfab/Mixer-alloy etc.) match the same rescue pattern and stay for a follow-up batch rather than being reclassified wholesale in a fix commit.

### D085 — Food and Potions recipe domains (304 + 352 legacy call sites) are deferred out of T127F

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch F closure)
- **Context:** The pinned legacy tree carries `gregtech/loaders/c/Loader_Recipes_Food.java` (832 lines, 304 `addRecipe*` call sites: cutting boards, baking, frying, squeezing, fermenting, canning, sandwiches) and `gregtech/loaders/c/Loader_Recipes_Potions.java` (428 lines, 352 call sites: brewing-stand style potion brewing). Both domains are dominated by item symbols the modern catalogs do not model — `IL.Food_*`/`IL.Drink_*` standalone MultiItemFood/MultiItemBottles entries, vanilla `Items.*` food/potionstack tokens, NBT-bearing potion metadata — plus machine maps (Cutting/Brewing) whose Batch A value model was never exercised by T127F batches B–E.
- **Decision:** T127F migrates zero rows from either domain (recce §批次建议 6 already allowed "Food/Potions 可延后或裁剪"). Ownership moves to T127H (GUI/UX + food/potion player-visible surface) or a dedicated food-and-potion recipe batch inside T127H, whichever the T127H plan fixates; the prerequisite inventory (T120 already records every call site with provenance) needs no new tooling. Neither loader file is touched by any T127F ledger; their rows are NOT double-counted in the 007/008/009 arbitration totals, which cover only Ores/Chem/Alloys/Decomp/Other/Extruder/Furnace/Vanilla.
- **Legacy behavior:** `Loader_Recipes_Food.java`/`Loader_Recipes_Potions.java` call-site counts re-verified at the pinned commit (304/352); food/potion semantics are preserved in the T127B standalone item catalog identities (MultiItemFood 266 / MultiItemBottles 218 rows already registered) even though no recipes exist for them yet.
- **Intentional differences:** None within T127F; the domains simply remain unmigrated with explicit ownership instead of silent omission.
- **Tests or evidence:** `docs/reports/T127F_RECCE_2026-08-22.zh_CN.md` loader table; call-site recount via pinned-source scan; this decision record.

### D086 — The R1 dynamic/registered-handler recipe surface (705 arbitrated rows) is deferred to an explicit rule-DSL batch with legacy-expansion parity proof

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127F (batch F closure)
- **Context:** The three T127F arbitration ledgers record the dynamic-handler (R1) bucket as their largest single classification: 007 ore domain 71 rows, 008 chemistry/fluid domain 194 rows, 009 deformation/vanilla domain 440 rows — 705 of the 1,709 arbitrated call sites. These are rows registered at runtime by `RecipeMapHandlerPrefix`/`RecipeMapHandlerCrushing`/`RecipeMapSpecialSingleInput` handlers and `IOreDictListenerEvent` callbacks (`Loader_Recipes_Handlers.java` L64–295 is the metal deformation matrix proper: ingot→plate/stick/bolt/foil/gear, chunkGt→plateTiny+scrap with chances, etc.), which no static extractor can enumerate. Recce risk R2 (NEI-only `addFakeRecipe`/`mSpecialItems`, 1 row in 007) rides along: core never migrates fake entries, the display layer is a JEI/EMI-era concern.
- **Decision:** (1) The dynamic surface is NOT approximated by static hand-expansion in T127F. It is explicitly deferred to a dedicated "rule DSL" batch (post-T127G candidate) whose deliverables are: a core rule model (prefix × material-set × input/output form mapping × chances/EUt scaling), a legacy-expansion parity prover that runs the pinned legacy handler logic offline (or a hand-verified expansion sample) and diffs it against the DSL expansion, and a migration ledger reconciliation that drains the three dynamic-handler buckets to zero. (2) Work-surface estimate from the ledger counts as evidence: ≥705 dynamic rows across three domains plus ~192 `no-catalog-extraction` addRecipeX multi-input rows (009) whose extraction is a prerequisite shared with the static pipeline, plus the ~165 fully-constant rows (Nanofab/Massfab/Mixer-alloy, D083 correction) that the same rule pipeline would rescue; the metal deformation matrix alone spans the Bender/Lathe/Wiremill/RollingMill/Anvil/RollBender maps over ~800 materials in legacy terms (bounded by the modern material catalog at implementation time). (3) Ordering guidance: the CokeOven coal family (009 correction, 39 rows) and coal-system materials stay the first-choice static migration once their materials land, independent of the DSL batch.
- **Legacy behavior:** `Loader_Recipes_Handlers.java` L64–295 handler registrations; `gregapi/recipes/handlers/RecipeMapHandler*.java`; `gregapi/recipes/RecipeMap.java` `addRecipe`/`addFakeRecipe`; the ledger evidence rows citing `unresolvedReason=dynamic-argument` per call site.
- **Intentional differences:** The modern port will model the handlers as declarative rules with a parity proof against the pinned expansion, not as runtime OreDict listener registration; fake NEI-only recipes are not migrated into core under any circumstance (R2), their display equivalent is decided in the JEI/EMI phase.
- **Tests or evidence:** ledger decision summaries (007/008/009: 71/194/440 dynamic-handler rows); `docs/reports/T127F_RECCE_2026-08-22.zh_CN.md` R1/R2; this decision plus the PARITY_MATRIX "dynamic handler surface" row.

### D087 — Coal-family material catalog extension (T127G) unlocks the CokeOven batch-005 slice; MT.Oil resolves by legacy fluid name

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127G (batch 1)
- **Context:** The 009 ledger rescue (D083 correction) left the fully constant CokeOven coal/lignite/oilshale family (`Loader_Recipes_Other.java` L775–L815, 39 rows) split as 24 form-pending + 15 material-pending, with the material blockers Coal/CoalCoke/Lignite/LigniteCoke/Oilshale/Asphalt and the Creosote/Oil fluid bindings already resolving in the T127C catalog. D086 named this family the first-choice static migration once the materials land.
- **Decision:** (1) Core `CoalFamilyMaterials` registers the six identities locked to the T120 material catalog (`migration/generated/material-catalog.json` by `legacySymbol`): compositions are the legacy `setMcfg`/`uumMcfg` unit ratios stored as relative parts exactly like the D081 `ChemistryMaterials` convention (the leading common-divider argument normalizes — the divider-7 lignite family stores 2:4:1 and 2:1), colors are the RGBA factory arguments, thermal points follow legacy `heat()` semantics with `C.mBoilingPoint` resolved to 4300 K from the pinned `carbon()` definition (MT.java L392) and the 1000/3000 defaults where no `heat()` call exists. `MaterialKind.SIMPLE` (new) models the mcfg-less Asphalt; components reference not-yet-registered materials (carbon/water/dark_ash/calcium_carbonate/milky_quartz/clay) per the D081 precedent that composition components are owned by their own batches. (2) `StarterMaterialForms.CRUSHED_TINY` (legacy `crushedTiny` = 9*U72, OP.java L136, ORE_FORMS-gated) joins the form catalog — nine tiny items carry exactly one crushed item's material amount, which the migrated `crushedTiny ×9` rows require. (3) `migration/reviewed/batch-005-coke-oven.json` (kind `generalized-recipes`, map whitelist extended with `coke_oven`) locks the 15 core-form rows verbatim: input prefix/count, output ingot CoalCoke/LigniteCoke or dustTiny Asphalt (1/9 material unit — the legacy values, deliberately not rebalanced), Creosote 500 mB (U2) / 750 mB (3*U4) and Oil 250 mB (U4) evaluated with the legacy default liquid unit U = 1000 mB (OreDictMaterial.java L313), duration 3600, chances {10000}, EUt 0 (heat-driven process; D081 zero-rate semantics with the ELECTRICITY family pinned per the D080/D082 precedent). (4) Fluid identity resolution: `MT.Creosote.liquid` resolves through the material-bound T127C fluid, but `gt6modern:oil` is EXPLICIT_CREATE with no material binding, so the 009 arbitration script resolves `MT.Oil.liquid` through the legacy fluid name "oil" (exact case-sensitive legacy-name match with phase check) — the batch itself carries the explicit `gt6modern:oil` id. (5) The 24 gem/chunkGt/billet/oreRaw/block*/blockDust rows stay form-pending (those forms are outside this batch by brief); the ~165 further rescuable fully-constant rows stay for follow-up batches per D086. (6) Generator/neoforge adjustments: `ReviewedContentGenerator` admits `coke_oven` maps, the coal materials and the `crushed_tiny` form, and serializes an empty fluid side as `List.of()`; the neoforge `ProcessingRecipeData` codec encodes an empty fluid side by omitting the field (the non-empty-list validation), round-tripping losslessly.
- **Legacy behavior:** `Loader_Recipes_Other.java` L775–L815 (39 rows verbatim); `MT.java` L1311/L1522/L1523/L1527/L1528/L1646 (six identities), L392 (`carbon()` 3800/4300 for the `C.mBoilingPoint` argument); `OP.java` L136 (`crushedTiny` 9*U72 conditioned on `crushed`); `OreDictMaterial.java` L313 (mLiquidUnit default U), L248 (1000/3000 defaults), L906–919 (`heat()` overloads); `FL.java` L399/L403 (`creosote`/`oil` legacy fluid names).
- **Intentional differences:** (a) The coal-family materials use the METALLIC placeholder shape family — the legacy SET_LIGNITE/SET_STONE/SET_ROUGH icon sets are not ported yet (same D081 placeholder policy); only the `crushed_tiny` textures (crushedTiny{,_OVERLAY}.png, six CC0 files) are imported. (b) Coal/Lignite/Oilshale carry ORE_FORMS, so the host registers stone+deepslate ore blocks (8→14), but no world-generation placement is added — ore veins stay owned by `StarterOverworldOreVeins` (Task 2+ worldgen batches). (c) The Oilshale rows output 1/9 unit of Asphalt per ~1.1–1.4 input units — the deliberate legacy balance is carried verbatim, not rebalanced. (d) Lignite's legacy `setLocal("Lignite Coal")` display alias is not ported (the T120 oreDictionaryName "Lignite" is the identity).
- **Tests or evidence:** core `CoalFamilyMaterialsTest` (six identities locked), `CokeOvenGeneralizedRecipeBatchTest` (15 rows: per-row values, index matching, map isolation), `MaterialFormModelTest` (12 forms), `StarterMaterialsTest` (38), updated `AutoclaveGeneralizedRecipeBatchTest` (27 aggregate / 12 autoclave); migration-tools `ReviewedContentGeneratorTest` (batch-005 manifest 27, coke-oven locks), `DeformationVanillaResolutionLedgerTest` (009 new counts + migrated slice), `ChemFluidsResolutionLedgerTest` (008 reclassification 4 rows), `ProgressionReachabilityCheckerTest` (55 recipes); neoforge count tests (225 items / 14 ore blocks / 5196 state declarations / 5197 lang keys), `ProcessingRecipeSerializationTest` (empty-fluid-side round trip); 007/008/009 scripts rerun idempotent (two runs, identical SHA-256); runData twice with zero second-run writes; `qa/run-acceptance.sh` asserts 31 processing recipes.

### D088 — W-A1 large-vein slice: coal-family and bauxite veins with real legacy roles, per-vein shallow-band Y remaps, and atomic vanilla coal feature removal

- **Status:** Accepted
- **Date:** 2026-08-23
- **Task:** T127G (batch 3)
- **Context:** The recce-verified fixed balance of legacy large veins is 36 registrations (27 Overworld-class + 9 other-dimension) after T103's four. The W-A1 brief asked for the first auditable slice, prioritizing entries whose four role materials already exist in the modern catalog; of the 27, exactly three qualify — `ore.large.lignite` (L886), `ore.large.coal` (L887) and `ore.large.bauxite` (L890; Bauxite/Ilmenite landed in the D081 chemistry batch). The other 24 reference gem or `MT.OREMATS.*` identities owned by the planned W-A2/W-A3 material batches and are arbitrated there, not migrated now.
- **Decision:** (1) The three veins join the existing `gt6modern:starter_overworld` catalog (same three-chunk grid, 16-block spawn distance, Overworld-only biome-agnostic scope), carrying the real legacy role materials — Lignite x3 + Coal spread, Coal x3 + Lignite spread, OREMATS.Bauxite x3 + OREMATS.Ilmenite spread — unlike T103's metal surrogates. Weights 160/80/80, density 8/6/4 and size 32/32/24 are the legacy constructor values verbatim (`Loader_Worldgen.java` L886/L887/L890; construction signature `WorldgenOresLarge.java` L59: MinY, MaxY, Weight, Density, Size). (2) Y remaps (D055's per-vein convention, no mechanical shift): all three legacy bands start at MinY 50, the shallowest large-vein family (cassiterite at 40 mapped to [-8,64) by T103). The modern bands keep that relative shallowness entirely at or above the deepslate boundary: lignite [0,96) (legacy ceiling 130 reaches into mountains, so the modern band tops above the 1.21.1 sea level 63 into hills), coal [0,48), bauxite [0,64) (legacy ceilings 80/90 order-preserved as 48/64). Bottom/spread passes still reach base Y - 1, so a small deepslate-hosted tail is generated and resolves to the registered deepslate variants. (3) `ChemistryMaterials.BAUXITE`/`ILMENITE` gain `ORE_FORMS` — the legacy materials have ore blocks — which derives four host-aware ore blocks plus ore/crushed/crushed_tiny form items through the existing D087 registration/datagen pipeline (ore blocks 14→18, material-form items 225→231). (4) Atomic vanilla coal removal (D055/D057 pattern): `remove_vanilla_overworld_coal.json` removes `minecraft:ore_coal_upper` and `minecraft:ore_coal_lower` from the Overworld underground-ores step in the same data change that enables the coal-family veins; vanilla coal blocks/items stay registered for old worlds and other mods. Bauxite/lignite have no vanilla counterpart and are purely additive. (5) `WorldgenAuditPolicy` tracks the vanilla coal blocks (hard zero gate in replacement mode) and the eight GT6 coal-family/bauxite/ilmenite ore blocks; indicator rocks stay disabled with the T103 deferral.
- **Legacy behavior:** `Loader_Worldgen.java` L886/L887/L890 (three registrations verbatim); `WorldgenOresLarge.java` L59–L62 (constructor order, MinHeight clamp/MaxHeight padding not reproduced — modern ranges fail fast); `CS.java` ORE_OVERWORLD membership (only the Overworld-class scope is migrated; the mod-dimension list membership of these veins is PHASE_13 content).
- **Intentional differences:** (a) Heights are per-vein shallow-band remaps, not legacy values or a global shift. (b) Indicator rocks (`aIndicatorRocks = T` for all three) remain deferred with T103. (c) Vanilla coal ore generation is removed; legacy GT6-1.7.10 could not remove vanilla features and instead let vanilla and GT6 ores coexist, while D055 already established GT6-owned replacement as the modern policy for doubled ore sources. (d) The coal-family/bauxite ore blocks currently self-drop (D087/D083 loot policy); final crushed-ore drop and Fortune semantics stay deferred. (e) ORE_FORMS activation adds bauxite/ilmenite crushed and crushed_tiny items ahead of their reviewed processing recipes (they carry the same D081 placeholder METALLIC shape set).
- **Tests or evidence:** core `StarterOverworldOreVeinsTest` (seven locked ids, per-vein parameters, four-role material assignment, Overworld-only matching, fixed-seed 32x32-region selection of all seven definitions), `ChemistryMaterialsTest` (updated ORE_FORMS expectations), `WorldgenAuditPolicyTest` (new vanilla-coal rejection gate plus tracked GT6 coal-family blocks); neoforge `Gt6BlocksTest` (18 ore blocks, 2,573 self-dropping ids), `Gt6ItemsTest`/`StarterRegistrationPlanTest`/`MaterialFormTagResolverTest` (231 form items/tags), `Gt6ItemStateAuditTest` (5,204 declarations), `GeneratedStarterResourcesTest` (5,203 lang keys), `StarterWorldgenResourcesTest` (coal removal modifier); runData twice with zero second-run writes; full `gradle test build` green; two independent fixed-seed `gt6_replacement` audit runs (seed 602,214,076,000, chunks 64–76, one-thread lane) with identical deterministic digest `2119f4acb45ea36d83639a006f23775b9800d5c5f4cd65a81978d5660b92bd14`, status passed, 25 vein identities (bauxite x3, coal x1, iron x6, lignite x10, tin x5), 74,208 GT6 ore blocks, zero vanilla coal/metal/noise-vein blocks in bounds.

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
- **Tests or evidence:** `docs/ENERGY_MODEL.md` points each implemented or deferred invariant to the pinned symbols and defines the conservation, capacity, direction, loss and deterministic-interaction cases required by T053 tests.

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
- **Intentional differences:** Do not persist the transient graph or legacy six-bit edge mask as a second authority. World reload rebuilds topology from loaded BlockEntities. Chunk discovery is BlockEntity-indexed, so every concrete T082-T084 transport node must be a `TransportNodeHost` BlockEntity.
- **Tests or evidence:** `TransportLevelGraphTest` covers place, remove, mutable neighbour permission, chunk reconciliation, indexed chunk unload, fresh world reconstruction and bounded local visits. Compilation against NeoForge 21.1.230 verifies the event API, and the graphical compatibility gate remains the runtime regression check.

### D038 — The first network type is the medium Bronze fluid pipe

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T082
- **Context:** The first playable progression already has a Steam Engine with rear steam input and sided distilled-water output. A fluid network therefore enables existing machines before an item network or another energy family, while the legacy Bronze family provides a simple one-tank baseline.
- **Decision:** Register `gt6modern:bronze_fluid_pipe` as a Block, stateless BlockItem and BlockEntity-backed transport node. Give it a pure-core material-specific `TransportType` in the stable `gt6modern:fluid_pipe` family. Adjacent typed nodes connect only when both endpoints reciprocally approve the same family on the physical side.
- **Legacy behavior:** The selected legacy medium Bronze pipe is the base registration plus two, has 8/16 diameter, one tank and exposes `TD.Connectors.PIPE_FLUID` on every side. Fluid pipes share that connector family independent of their material.
- **Intentional differences:** Numeric multi-tile IDs and the seven-size batch are replaced by one namespaced progression type. T082 uses a full-cube vanilla-texture placeholder and does not yet claim the legacy 900 L capacity, 450 L/t bandwidth, endpoint capability, distribution, temperature hazards or connected geometry; T083 and T085 own those behaviors.
- **Tests or evidence:** Core tests pin type/family/material identity. Platform tests prove same-family six-sided connection and reject other/untyped families. Registry, item-state, datagen and generated-resource tests cover the complete placeable shell.

### D039 — Fluid pressure is planned in core and committed transactionally per edge

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T083
- **Context:** Legacy fluid pipes combine tank mutation, randomized neighbor discovery, pressure equalization and platform fluid calls in one tile tick. The modern port needs the same bounded gameplay constraints while making conservation and failure handling independently testable.
- **Decision:** Model the medium Bronze pipe as one 900 mB tank with a 450 mB/t limit on each physical connection. A pure planner includes the source in the pressure average, adds the contents of eligible lower-pressure pipe targets, allocates pipes before external endpoints and applies the legacy half-capacity residual-pressure pass. The server BlockEntity inspects only six neighbors and executes each allocation with destination simulation, exact drain, fill and source rollback on shortfall. An executed sided fill marks that incoming side until the pipe's next tick, suppressing direct reversal.
- **Legacy behavior:** Preserve medium `aStat * 6 = 900` capacity, displayed `mCapacity / 2 = 450 L/t` bandwidth, one-fluid tank compatibility, pipe-first equalization, external `IFluidHandler` endpoints and `mLastReceivedFrom` anti-backflow intent.
- **Intentional differences:** Direction enum order replaces randomized target ordering so identical state has reproducible results. The incoming-side marker is transient rather than persisted because it is tick-local routing state; reload preserves fluid exactly and may only postpone or reorder the next pressure step. Temperature, gas/acid/plasma/magic hazards, cauldron special handling and break-time dumping are not capacity/flow acceptance criteria and remain explicit parity gaps.
- **Tests or evidence:** Flow-planner tests cover one/multiple targets, residual pressure, malformed snapshots and a broad conservation range. Platform tests prove the 450 mB edge bound, two-target 900 = 300 + 300 + 300 conservation, incompatible-fluid rejection, 900 mB capacity, simulation immutability and exact schema-v1 save/reload.

### D040 — The second family is a weighted medium Brass item pipe

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T084
- **Context:** A fabricated KU shaft would conflict with legacy physics because GT6 rotational axles transmit RU, while the current Steam Engine and Crusher exchange KU directly. The next useful independent network is therefore item transport for future automated machine input, and the first legacy material family is Brass.
- **Decision:** Add only `gt6modern:brass_item_pipe` in the stable `gt6modern:item_pipe` family. Reserve semantic material identity `gt6modern:brass` without broadening the Phase 1 material/form catalog or adding an unavailable recipe. Preserve the medium pipe's 32768 path step, one-slot entry buffer and one successful stack movement per second. Route over the cached component with pure weighted Dijkstra, excluding nodes whose current one-second capacity is spent. Send directly from the entry buffer to an item capability adjacent to the selected reachable pipe, and charge every node on the exact selected path.
- **Legacy behavior:** Preserve `TD.Connectors.PNEUMATIC_ITEM`, medium 8/16 geometry identity, weighted route preference, one inventory slot, buffer source-side memory, full-stack movement and the per-pipe bandwidth counter reset by one-second windows.
- **Intentional differences:** Exact predecessor paths replace the legacy sorted-scan prefix counter, and stable node/direction order replaces randomized endpoint rotation. The input/output monkey-wrench mask, covers, restrictive variants and pull/suction behavior wait for their own tasks. Brass exists here only as a stable transport material ID; it does not silently add Brass forms, recipes or bulk material registration.
- **Tests or evidence:** Pure routing tests prove stable weighted order, exact paths and saturated-node exclusion. Transaction tests prove partial insertion and incompatible-destination conservation. Platform tests prove family isolation, empty-slot-only input, simulation immutability, item save/reload and fail-closed schema handling.

### D041 — Pipe connections are ordinary generated block state

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T085
- **Context:** Legacy connectors render a diameter-dependent centre plus a pass for each connected side, using a synchronized six-bit connection mask and a custom tile renderer. The modern transport graph and endpoint capabilities already define connectivity; rendering must expose that result without creating a second simulation or client-only guess.
- **Decision:** Give both starter pipe blocks six Boolean connection properties owned by the logical server. Placement and neighbour changes recompute same-family or real sided-capability connections locally. Generate a multipart blockstate with an 8/16 centre and six conditional 8/16 arms, plus matching cached collision/selection shapes for all 64 masks and a straight inventory model. Treat Bronze Steam Engine sides as physical ports even while its stopped state temporarily disables input, so control state does not alter pipe geometry.
- **Legacy behavior:** Preserve the selected medium 8/16 diameter, six independent connector directions, centre-plus-arm silhouette, material-distinct appearance and connection-dependent selection/collision volume.
- **Intentional differences:** Standard baked multipart JSON and Boolean block state replace the 1.7.10 custom multi-pass renderer and byte sync packet. Adjacent capabilities may connect visually without joining the pipe graph because they are terminal endpoints. Vanilla Cut Copper and Yellow Terracotta remain temporary texture references; covers, foam, restrictor overlays, emissive state and final art are outside T085.
- **Tests or evidence:** `TransportConnectionGeometryTest` checks the centre, every directional arm and all 64 masks. Generated-resource tests require seven multipart entries per pipe, all six conditions, centre/arm/item models and texture references. Full datagen/build passed; the isolated dedicated-server scenario proved fluid and item transport plus graph reconstruction across restart. The pinned Optimized FPS graphical client joined, passed all server-state assertions and captured both connected pipe families, including a stopped Engine endpoint.

### D042 — Side attachments are six validated semantic slots

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T090
- **Context:** Legacy `CoverData` stores six parallel arrays of numeric item IDs, metadata, values, visuals and arbitrary NBT, while the broad `ICover` interface directly references Minecraft world, entity, inventory, fluid and rendering types. Copying that representation would make cover state order-dependent and impossible to test independently of the platform.
- **Decision:** Model the six physical faces with stable serialized names and keep at most one immutable `SideAttachment` per face. Every attachment has a namespaced behavior identity plus separate canonical configuration and semantic-state fields. A deterministic behavior registry validates defaults and every interaction result. Install, removal and handled mutation advance a revision; ignored interactions cannot mutate. Connector, item-in, item-out, fluid-fill and fluid-drain permissions remain explicit access-policy hooks, and each behavior declares the subset of state eligible for later visual synchronization.
- **Legacy behavior:** Preserve six independent attachment positions, behavior-specific saved configuration/state, local face interaction coordinates and separate interception points for topology and resource movement.
- **Intentional differences:** Namespaced identities replace numeric item ID/meta pairs; immutable keyed fields replace mutable parallel arrays and raw behavior NBT. The 16×16 normalized hit grid replaces raw platform floats at the core boundary. T090 registers no real cover, persistence packet or renderer.
- **Tests or evidence:** `SideAttachmentSetTest` pins all six names/opposites, immutable canonical fields, one-per-side ownership, behavior validation, interaction dispatch, access-policy isolation, revision idempotence, unknown/duplicate rejection and invalid hit/tool input. `verifyCoreArchitecture` proves no Minecraft or NeoForge import entered production core code.

### D043 — Saved attachment state and client visuals are separate schemas

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T091
- **Context:** Legacy `CoverData.writeToNBT` optionally mixes behavior values, arbitrary NBT and visuals in compact single-character keys, while cover packet families synchronize several tile payload variants plus either full cover data or visual shorts. A modern client does not need private configuration or server-only behavior state merely to render an attachment.
- **Decision:** Persist occupied stable sides in a strict schema-1 list containing behavior identity, complete configuration and semantic state. Use a separate schema-1 visual update containing only behavior identity, the behavior-declared visual fields and a monotonic source revision. Unknown IDs are rejected by the behavior registry during restore; duplicate sides, missing/wrong groups and future schemas fail before live replacement. Stale visual revisions are ignored and conflicting content for the same revision is rejected.
- **Legacy behavior:** Preserve per-side full state across save/reload, crucial visual state across client synchronization and six independent attachment positions.
- **Intentional differences:** Descriptive keys and namespaced IDs replace single-character keys, numeric item ID/meta and parallel arrays. Full persistent data is never reused as a client packet. Revisions are transient ordering guards rather than saved gameplay state. T091 supplies a host-agnostic NeoForge component; T092 owns real BlockEntity packet wiring.
- **Tests or evidence:** Core snapshot tests prove exact/idempotent restore and separate visual projection. `SideAttachmentComponentTest` proves full NBT round-trip, absence of private configuration/server state from the visual tag, stale/conflicting update handling, mutation-only dirty callbacks, and rejection of future, duplicate and unknown state.

### D044 — The first real cover is the constant Redstone Emitter

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T092
- **Context:** Phase 9 needs one real cover that exercises behavior state, face interaction, persistence, minimal visual synchronization and a world-facing effect without prematurely implementing filters, GUIs or machine-specific sensing. Legacy item 1021 is a constant 0–15 Redstone Emitter with a compact, fully inspectable control surface.
- **Decision:** Register `gt6modern:redstone_emitter_cover` as a stateless item and pure-core behavior. Preserve its exact face-grid increment, decrement, wrap and bit-toggle controls, saved 0–15 signal, weak output and configurable strong output. Embed the T091 component in both starter pipes and use normal BlockEntity update packets. Render synchronized visual sides as 2/16 full-face panels, derive matching selection/collision geometry from the BlockEntity, and notify adjacent blocks after every actual mutation. Do not encode cover presence in BlockState: its 64 combinations multiplied by six connection bits would create 4096 states per pipe and caused a measured client configuration timeout during QA.
- **Legacy behavior:** Preserve item 1021 identity as migration provenance, six-side installation, `mVisuals` signal semantics, `mValues` strong-output toggle, the exact `PX_P`/`PX_N` click regions, and server-owned visual/state updates.
- **Intentional differences:** Namespaced item/behavior identity and schema-1 descriptive fields replace metadata and parallel arrays. Vanilla Shears temporarily stand in for the unavailable GT6 Cutter, and sneak-empty-hand removal replaces the missing cover-removal tool flow. The client renderer references the built-in Redstone Block and shows one static red panel instead of copying the 16 legacy textures; signal remains synchronized so later art needs no save or packet redesign.
- **Tests or evidence:** `RedstoneEmitterCoverBehaviorTest` covers all controls, wraparound, bit toggles, strong mode and malformed state. Platform tests cover all face-coordinate orientations, full save versus minimal update data, pipe-host persistence and 2/16 geometry. Datagen/resource tests require the stateless item model while pipe blockstates remain at seven connection-only parts. The isolated dedicated-server scenario verifies side-specific redstone output, NBT and restart recovery; graphical QA verifies client placement and the dynamic cover panel.

### D045 — The first cover batch is resource-aware Item and Fluid Filters

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T093
- **Context:** Legacy items 1023/1024 share a small inspectable whitelist/blacklist truth table, but their interception decision depends on the actual `ItemStack` or `FluidStack`. T090's static access flags can block a whole operation category but cannot safely express per-resource filtering. Applying a filter only to capability insertion while ignoring active pipe output would leak disallowed resources and create direction-dependent behavior.
- **Decision:** Add pure resource-aware item-in, item-out, fluid-fill and fluid-drain behavior queries keyed by namespaced registry identity. Implement one shared validated filter state with an optional private `filter` configuration and saved/synchronized `mode`; concrete Item/Fluid behaviors affect only their matching resource family. Both sided capabilities and active pipe-output paths ask the behavior before a transaction. Item Filter faces also deny through-pipe topology and cannot be placed between two current item pipes. Register both cover items as stateless because their configuration begins only after placement.
- **Legacy behavior:** Preserve empty whitelist blocking, empty blacklist passing, configured whitelist/blacklist inversion, NBT-insensitive matching, symmetric insertion/extraction or fill/drain interception, item-pipe connector interception, saved target/mode, and rejection without consuming the source resource.
- **Intentional differences:** Minecraft 1.21 registry identity replaces item ID plus metadata and fluid name. Modern Item Data Components are ignored, which preserves NBT-insensitive intent but does not reproduce the removed exact-metadata/wildcard toggle. Empty hand and vanilla Shears temporarily replace Screwdriver and Soft Hammer. Configuration accepts current item identity or any NeoForge fluid container; legacy ore-dictionary material-container inference and non-starter hosts remain later work. Built-in Hopper/Bucket and block models replace uncopied legacy filter textures.
- **Tests or evidence:** `ResourceFilterCoverBehaviorTest` proves both empty-mode truth tables, configured matching, inversion, reset, unrelated-family access, visual privacy and malformed-state rejection. Pipe BlockEntity tests prove resource-aware sided capability enforcement and topology denial. The isolated dedicated-server scenario sends rejected and accepted items/fluids through real pipe ticks, asserts exact source/destination quantities and restarts the save. Optimized FPS graphical QA installs and configures both filters through real client clicks and verifies their synchronized panels.

### D046 — Cover control is one saved host context consumed by Shutters and Filters

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T094
- **Context:** Legacy `CoverData.mStopped` is one host-wide value rather than six unrelated cover flags. `CoverControllerCovers` rewrites it from the directional redstone input during the stable six-side pre-tick loop; `CoverShutter` consumes it for topology and four resource interception hooks, while both resource filters explicitly reject movement when it is set. Encoding this only in a Shutter would lose controller/filter composition and restart semantics.
- **Decision:** Add immutable `AttachmentHostState` context to pure attachment policy queries. A behavior may optionally derive the host stopped value from its face signal; evaluation keeps stable `down` through `east` order and the last installed controller wins. Persist stopped state in a versioned host-state sub-envelope and synchronize it with an independent monotonic revision. Sample only six adjacent redstone inputs on each starter-pipe tick. A state transition dirties the host, refreshes six local connection faces and sends the normal visual packet. Normal/inverted Shutters use the same context for connection, item and fluid gates; Item/Fluid Filters retain their stopped rejection.
- **Legacy behavior:** Preserve default “covers work when input is ON”, inverted “covers work when input is OFF”, binary treatment of signal 1–15, saved host stopped state, stable multiple-controller order, normal Shutter blocking while stopped, inverted Shutter blocking while running, symmetric item insert/extract and fluid fill/drain rejection, dynamic connector disconnect/reconnect, and filter `mStopped` checks.
- **Intentional differences:** Namespaced stateless items and descriptive state replace item 1025/1026 metadata plus parallel values/visual arrays. Empty hand temporarily replaces Screwdriver and current installation remains limited to the two starter pipes. Direct face interactions remain available, but the controller's legacy cross-face click/tool proxy is deferred until the GT6 tool interaction model exists. Built-in Repeater/Iron Trapdoor items and Redstone Lamp/Iron/Glass panels replace uncopied legacy art.
- **Tests or evidence:** Core truth-table tests cover both controller modes, signals 0/1/15, stable last-controller order, both Shutter modes, all five access flags and malformed state. Component tests cover stopped persistence, independent visual revision ordering and fail-closed host envelopes. Pipe tests cover capabilities, topology, existing filters and no-loss rejection. Full acceptance passed 94 core and 115 NeoForge tests, deterministic datagen, a real dedicated-server restart, exact item 5 -> 5 and fluid 900 -> 450 + 450 conservation, and headless client load. Pinned Optimized FPS graphical QA installed both items through real clicks, asserted closed/open server state and captured the synchronized unlit/iron versus lit/glass panels.

### D047 — Verified non-logo GT6 art replaces cover placeholders

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** Phase 9 art follow-up requested by the project owner
- **Context:** Minecraft built-in placeholders made the five implemented covers difficult to identify and discarded state-specific legacy visuals even though the pinned GT6 repository releases ordinary non-logo assets under CC0 1.0.
- **Decision:** Use the exact legacy item icons for technological items 1021, 1023, 1024, 1025 and 1026. Render the exact common cover base plus the behavior-selected legacy surface layers: Redstone Emitter underlay and 0-15 foregrounds, Item/Fluid Filter normal/inverted faces, Cover Controller base/circuit and Shutter normal/inverted faces. Keep the modern BlockEntity renderer and synchronized semantic fields; do not restore the obsolete 1.7.10 `IIcon` stack. Apply the same policy to future implemented content whenever a direct verified non-logo CC0 asset exists.
- **Legacy behavior:** Restore the distinct inventory identities and the visual meaning of the synchronized Redstone, filter-mode and Shutter-mode fields.
- **Intentional differences:** The modern renderer draws layered atlas quads on the existing attachment geometry instead of using legacy render passes. GregTech logo assets and derivatives remain excluded. Unrelated machines, pipes, material forms and buckets retain their current placeholders until each exact mapping is reviewed and imported.
- **Tests or evidence:** Generated-resource tests require all five modern item models to reference GT6 Modern-owned legacy paths and require every copied item/surface PNG, including all 16 Redstone values, to be present and have a valid PNG signature. `docs/ASSET_PROVENANCE.md` records exact source directories, pinned revision, CC0 terms and the unmodified-copy status.

### D048 — Ore-vein semantics use signed height and stable modern placement scopes

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T100
- **Context:** Legacy `WorldgenOresLarge` stores useful gameplay parameters but clamps minimum Y to zero, uses numeric/provider-derived dimension classification and participates in a 1.7.10 chunk generator. Minecraft 1.21.1 has negative Overworld depth, registry-keyed dimensions/biomes, deepslate host rock and built-in copper generation. Copying the generator or blindly adding the old copper/iron/gold distributions would create compatibility and balance failures.
- **Decision:** Model ore veins only in pure `core`: stable ID, default-enabled state, signed minimum base Y plus exclusive maximum layer Y, positive weight/density/size, non-negative spawn distance, indicator-rock intent, optional top/bottom/between/spread material roles, and stable dimension/biome ID/tag inclusion and exclusion. Derive the actual generated minimum as base Y - 1 and require at least six levels between the configured bounds for offsets through base Y + 5. Keep deterministic random seeding, chunk scheduling, configured/placed features, biome modifiers and block replacement in the future NeoForge adapter. Catalog order is stable by ID and uses standard half-open weighted intervals.
- **Legacy behavior:** Preserve relative selection weight, the four distinct material roles, density and size inputs, spawn-distance rule, indicator intent, enabled-by-default flag and dimension/environment eligibility.
- **Intentional differences:** Signed negative Y replaces the legacy Y >= 0 clamp; invalid definitions fail fast rather than being silently clamped. Namespaced IDs/tags replace numeric dimension IDs, provider names and raw biome-name probes. Stable-ID order and unbiased half-open intervals replace registration-order dependence and the legacy subtract-then-`<= 0` boundary bias. No concrete vein is enabled in T100.
- **Owner decision gates:** D055 supersedes D049-D052: GT6 owns the naturally generated copper/iron/gold identities, and T103 atomically removes their vanilla Overworld features while enabling the reviewed GT6 replacement. T102 must establish the vanilla baseline before that switch. Do not retro-generate existing worlds without a separate approved design.
- **Tests or evidence:** Pure-core tests cover negative base/generated Y, the one-block-lower bottom/spread bound, six-layer bounds, optional material roles, immutable selectors, dimension/biome IDs and tags, void-biome exclusion, duplicate IDs, stable ordering, exact weighted boundaries and numeric validation. `verifyCoreArchitecture` proves no Minecraft/NeoForge import enters the model.

### D049 — GT6 copper, iron and gold vein roles use vanilla ore blocks (superseded)

- **Status:** Superseded by D055
- **Date:** 2026-08-17
- **Task:** Phase 10 owner decision before T101/T103
- **Context:** Minecraft 1.21.1 already provides copper, iron and gold ore-block families, including stone/deepslate variants. Registering and placing a second visually and semantically duplicate block family is unnecessary for these material roles and would make cross-mod processing harder to reason about.
- **Decision:** When a GT6 vein material role resolves to copper, iron or gold, the NeoForge worldgen adapter will place the matching vanilla ore block. In the Overworld it must select the normal or deepslate variant from the replaced host rock. GT6 recipes accept the resulting vanilla ore identity through reviewed common-tag/material adapters. Tin and materials without a suitable vanilla ore continue to require GT6 Modern-owned blocks.
- **Legacy behavior:** Preserve the vein's material role, layer position, weight, density and processing meaning; only the platform block identity changes.
- **Intentional differences:** Vanilla block IDs, drops and host variants replace dedicated GT6 block identities for naturally generated copper/iron/gold. Existing `gt6modern` starter ore registrations are retained for save/test compatibility until a separate removal or alias decision. D050 separately preserves vanilla ore features, so the GT6 distribution must be measured and rebalanced rather than stacked at legacy abundance without review.
- **Tests or evidence:** T101 must test host-rock-to-vanilla-variant mapping. T103 must measure generated abundance and prove vanilla ores enter the GT6 processing path before the first real vein batch is enabled.

### D050 — Preserve vanilla copper, iron and gold small-cluster generation (superseded)

- **Status:** Superseded by D055
- **Date:** 2026-08-17
- **Task:** Phase 10 owner decision before T101/T103
- **Context:** Vanilla Minecraft 1.21.1 already distributes copper, iron and gold as biome/world-height-aware small ore clusters. Removing those features would make GT6 large veins mandatory for basic resources and would increase conflicts with vanilla-oriented data packs and optimization modpacks.
- **Decision:** Keep vanilla's copper, iron and gold placed features enabled. GT6 large veins coexist as a separately measured large-deposit layer and use the vanilla ore-block identities selected by D049. T101/T103 must not remove the corresponding vanilla placed features or biome entries.
- **Legacy behavior:** Preserve GT6's discoverable large-vein structure and internal material roles without making it the only source of vanilla metals.
- **Intentional differences:** The legacy GT6-only abundance model is not copied directly. Minecraft 1.21.1 small clusters remain part of total supply, so GT6 vein spacing, occurrence and processing yield require modern balance decisions and T102 evidence.
- **Tests or evidence:** T102 must use fixed seeds to measure vanilla-only, GT6-only and combined copper/iron/gold counts by Y band. T103 must prove both vanilla small clusters and GT6 large deposits exist without disabling other mods' biome/worldgen data.

### D051 — Rebalance GT6 deposits around an unchanged vanilla distribution (superseded)

- **Status:** Superseded by D055
- **Date:** 2026-08-17
- **Task:** Phase 10 owner decisions before T101-T103
- **Context:** Preserving vanilla copper, iron and gold means legacy GT6 frequency and non-negative height bands cannot be copied as a second full distribution. Modern Overworld depth, stone/deepslate hosts, vanilla rich-biome features and optional modded geology all affect the combined result.
- **Decision:** Do not change any vanilla copper, iron or gold generation, including the existing dripstone-cave copper and badlands gold behavior. T102 first measures vanilla-only, GT6-only and combined block counts for fixed seeds, by Y band and relevant biome; GT6 spacing remains a tunable value until those results and later real playtesting are reviewed. Remap each GT6 vein individually as shallow, deep or cross-layer instead of applying one global Y shift. The first real batch is Overworld-only and may replace only `minecraft:stone_ore_replaceables` and `minecraft:deepslate_ore_replaceables`; untagged mod rocks are untouched. Preserve registered `gt6modern` copper/iron ore IDs as hidden/deprecated compatibility entries, never new natural generation, while tin remains an active GT6-owned ore. Derive vein identity from world seed and region coordinates for future prospecting rather than storing provenance on each ore block.
- **Legacy behavior:** Preserve discoverable large deposits, per-vein vertical character, four material roles and seed-stable regional identity.
- **Intentional differences:** Vanilla generation remains the baseline; legacy abundance is not assumed. Modern signed height and two explicit vanilla host families replace the old non-negative-height/provider probing. Copper/iron compatibility blocks stop generating naturally, and future prospecting queries the deterministic vein map rather than per-block metadata.
- **Tunable after playtesting:** GT6 vein spacing/frequency, each vein's exact Y bounds, host-rock compatibility expansions and prospecting presentation may change after distribution evidence and real play. Vanilla rich-biome features remain unchanged unless the owner makes a new decision.
- **Tests or evidence:** T102 must compare repeated fixed-seed reports, counts by block/Y/biome and chunk-time behavior. T103 must prove strict host replacement, Overworld-only placement, no natural deprecated copper/iron blocks and stable region-derived vein identity.

### D052 — Vanilla raw metals and smelting remain first-class inputs (superseded)

- **Status:** Superseded by D055
- **Date:** 2026-08-17
- **Task:** Phase 10 owner decisions before T103
- **Context:** Normal mining yields raw copper, raw iron and raw gold, while Silk Touch yields ore blocks. A single ore-form recipe would exclude normal mining or multiply Fortune output a second time. The broad common gold-ore tag also includes Nether Gold Ore, whose vanilla yield is measured in nuggets rather than raw-gold units.
- **Decision:** Do not change vanilla block loot or furnace smelting. Add separate semantic/raw-material machine inputs for raw copper, raw iron and raw gold; one raw item represents one metal unit and must not receive an additional ore-block multiplication. Keep ore-block and raw-material recipes distinct, with copper ore-block output explicitly deferred to measurement. Normal and Deepslate Gold Ore share the Overworld gold recipe. Nether Gold Ore is explicitly separated from that recipe and receives only a future nugget-scale treatment. GT6 machines compete through efficiency, secondary products, batch handling and lower operating cost rather than mandatory vanilla-recipe removal.
- **Legacy behavior:** Preserve useful ore processing and machine advantages without duplicating resources.
- **Intentional differences:** Minecraft raw materials and vanilla furnace routes are accepted modern progression paths. Fortune output is not crushed as if every raw item were a second full ore block, and Nether Gold Ore is not unified with Overworld gold solely through `c:ores/gold`.
- **Tunable after playtesting:** Copper ore-block yield, machine advantages and operating costs may change after measured and real-play evidence; vanilla drops and smelting remain unchanged unless separately approved.
- **Tests or evidence:** T103 must cover normal/Deepslate ore blocks, all three raw materials, Fortune-safe material accounting, vanilla furnace recipe survival and explicit Nether Gold Ore rejection from the Overworld recipe.

### D053 — Amulet is a read-only visual worldgen aid, not the oracle

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** Phase 10 world-generation QA preparation
- **Context:** Manual mining is too slow for repeated distribution review. Amulet can present Java worlds in a 3D editor and load additional Java resource packs, but current editor releases require a purchased licence and the vendor documents incomplete block translations. Older downloadable builds also predate a later fix for mod-block BlockEntity corruption.
- **Decision:** Add an Amulet compatibility lane to T102/T103 for opening disposable copies, loading a GT6 Modern resource-pack view and capturing horizontal/vertical ore-distribution evidence. Never open the authoritative server save for editing and never use an Amulet save operation in acceptance. Automated fixed-seed counts and invariants remain independent of the GUI and authoritative. A currently licensed Amulet release may be used when a licence is available; otherwise the legacy 0.10.44 build is only a candidate for read-only 1.21.1 validation, not assumed compatible. Unknown/custom block identities must survive inspection, with every enabled GT6-owned normal/deepslate copper, iron, gold and tin identity explicitly tested.
- **Intentional boundary:** A successful Amulet view proves that a human can inspect the generated terrain and distinguish supported blocks. It does not prove deterministic generation, correct total abundance, save safety or cross-mod worldgen compatibility by itself.
- **Tests or evidence:** Hash the copied world before and after the visual session, reject red/unloadable chunks, record the exact Amulet version, verify every enabled GT6-owned normal/deepslate copper/iron/gold/tin identity, and compare the visual slice with the independent machine-readable count report.

### D054 — Large-vein identity is region-stable and grid spacing remains measurable

- **Status:** Accepted
- **Date:** 2026-08-17
- **Task:** T101
- **Context:** Legacy GT6 scans candidate origins on a fixed three-chunk grid, seeds selection through numeric dimension IDs and `WD.random`, then consumes mutable random streams while each current chunk writes its clipped part. Directly reproducing that sequence in modern parallel chunk generation risks order-dependent block patterns, and hard-coding the legacy spacing would contradict the owner's requirement that T102 measure total vanilla/GT6 abundance before choosing an interval.
- **Decision:** Keep a stable grid-cell identity and the legacy three-chunk spacing only as the codec default baseline. Allow 1-64 chunks so T102 can compare spacing without rewriting the feature. Derive each vein from world seed, modern dimension key, catalog ID, grid spacing and signed region coordinates. Use position-stable density/layer rolls and clip every attempt to the current chunk. Apply minimum-spawn-distance once to the whole candidate using the modern shared spawn point. Snapshot dimension-type and biome registry tags for pure-core scope matching. Register only the feature type in T101; no configured feature, placed feature or biome modifier may activate it before T103.
- **Legacy behavior:** Preserve one weighted large-vein choice per candidate, the three-chunk baseline, signed base-height choice, randomized horizontal extent, density/size meaning, four ordered material passes and spawn-distance intent.
- **Intentional differences:** Stable mixed identities and per-position rolls replace sequential `java.util.Random` consumption and numeric-dimension salting. Whole-region spawn rejection replaces the legacy possibility of partially clipping a vein near spawn on a chunk-by-chunk basis. Current-chunk writes replace direct neighbouring-chunk mutation. Indicator-rock placement remains inactive until T103 supplies reviewed content.
- **Tests or evidence:** Core tests cover negative-coordinate candidate enumeration, repeated plan equality, dimension/catalog/spacing seed separation, signed four-role layers, current-chunk clipping and whole-region spawn rejection. NeoForge tests cover the feature configuration codec, modern key/tag adaptation, registered feature identity, strict host rejection and host-aware GT6-owned ore lookup. Missing owned variants fail closed instead of falling back to vanilla blocks.

### D055 — GT6 owns natural copper, iron and gold generation

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T101 direction correction before T102/T103
- **Context:** Reusing vanilla copper/iron/gold blocks and retaining their placed features loses GT6 ore identity and processing semantics. The owner has replaced that direction: vanilla blocks must remain registered for compatibility, but new Overworld terrain must obtain these metals from GT6-owned blocks and GT6-style veins.
- **Decision:** Natural Overworld copper, iron and gold use host-aware GT6 Modern block identities. Stone hosts resolve to `gt6modern:<material>_ore`; deepslate hosts resolve to `gt6modern:deepslate_<material>_ore`. T103 must register every required normal/deepslate copper, iron, gold and tin variant, then atomically enable the first GT6 vein set and remove the vanilla `minecraft:ore_iron_upper`, `minecraft:ore_iron_middle`, `minecraft:ore_iron_small`, `minecraft:ore_gold_extra`, `minecraft:ore_gold`, `minecraft:ore_gold_lower`, `minecraft:ore_copper` and `minecraft:ore_copper_large` placed features from the Overworld underground-ores step. Vanilla blocks, loot tables and recipes remain registered and usable for commands, old worlds and compatibility, but those eight features no longer place them in newly generated terrain while the replacement is active. Nether Gold Ore and its Nether features remain separate and unchanged. Missing GT6 block variants fail closed; the adapter must never fall back to vanilla ore blocks.
- **Legacy behavior:** Restore GT6-owned ore identity, host-aware ore selection and large-deposit-led progression. The deterministic regional vein map, per-vein height character, four material roles and strict approved-host replacement remain unchanged.
- **Intentional differences:** Modern namespaced normal/deepslate block families replace legacy metadata-driven host variants. Vanilla registrations cannot and need not be removed. NeoForge biome modifiers replace legacy generator suppression, and activation is atomic to prevent a world-generation gap. Vanilla raw metals are no longer the primary GT6 progression input; any future compatibility recipe for externally supplied vanilla ore/raw items requires a separate reviewed decision.
- **T102/T103 boundary:** T102 records an unmodified vanilla fixed-seed baseline, then validates the GT6 replacement configuration separately; “vanilla plus GT6 combined natural generation” is no longer the target balance mode. T103 owns the content registrations, eight-feature removal modifier, GT6 placed feature and activation proof. T101 intentionally activates neither side of that switch.
- **Tests or evidence:** T101 tests GT6-owned stone lookup, host-specific identity, missing-variant failure and rejection of unapproved hosts. T102 must report deterministic counts and prove zero newly placed vanilla Overworld copper/iron/gold blocks in replacement-mode test areas. T103 must prove all required GT6 variants exist before activation, the eight Overworld features are absent, GT6 veins are present, strict Stone/Deepslate host replacement holds and Nether Gold remains unaffected.

### D056 — T102 separates the real vanilla baseline from T103 activation evidence

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T102
- **Context:** D055 moved the real GT6 normal/deepslate Gold/content family, starter catalog, placed feature and atomic vanilla-feature removal into T103. T102 cannot honestly generate a complete replacement world without implementing T103 early. Repeated fresh vanilla 1.21.1 worlds also showed small block-level differences at ore-feature overlap edges even with the same seed, fixed bounds and sequential audit requests; treating that upstream behavior as a GT6 determinism failure would hide which layer owns the variation.
- **Decision:** T102 owns an opt-in dedicated-server scanner, stable JSON/CSV schema, strict bounds, signed 32-block Y bands, biome/block counts, per-chunk timings, exact position digest and a real repeated vanilla baseline. Baseline runs require identical seed/configuration, zero GT6 ore, zero Overworld Nether Gold, bounded per-block and block/Y/biome count drift, and recorded exact digests; they do not falsely claim vanilla block-for-block equality. GT6 planner calibration remains exactly order-independent under reversed chunk traversal. The replacement audit mode already fails if any of the six vanilla Overworld Copper/Iron/Gold blocks remain, if no GT6 ore exists or if no deterministic vein identity is reported. T103 must execute that real replacement mode after registering and atomically enabling its content; a projection or empty replacement world cannot satisfy the gate.
- **Evidence:** Seed `602214076000`, chunks X/Z 64-76, Y -64 through 319, 169 chunks per run. The two real baseline scans counted 47,499 and 47,489 tracked blocks, a difference of 10 (about 0.0211%); the largest block/Y/biome bucket difference was 5. Generation plus scan took about 17.54 s and 17.60 s, with maximum individual chunk samples below 0.76 s. Both reports passed all baseline invariants. Pure-core calibration tests require identical digest/count/vein sets under forward and reverse chunk traversal and bound the sampled operation count/time.
- **Intentional boundary:** T102 proves the scanner, report contract, vanilla baseline and GT6 planning determinism. It does not claim that a real GT6 replacement world exists. T103 cannot be marked complete until the same scanner passes `gt6_replacement` twice with exact GT6 digests, zero vanilla target ore and non-empty GT6 ore/vein evidence.

### D057 — T103 activates a complete starter replacement and handles modern noise veins explicitly

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T103
- **Context:** The first real batch needs Copper, Iron, Gold and Tin before bulk compound minerals exist. Runtime replacement testing also proved that Minecraft 1.21.1 creates additional Copper Ore, Deepslate Iron Ore, Raw Copper Blocks and Raw Iron Blocks through `OreVeinifier`; those noise-router veins are not any of the eight removable placed features. The original one-pass scanner could also observe chunks before later neighbouring feature writes completed.
- **Decision:** Register GT6-owned normal/deepslate variants for all four metals and add Gold's seven starter forms plus `crusher/gold_ore`. Activate four Overworld-only, biome-agnostic surrogate definitions on the legacy three-chunk grid: Copper `[-48,-16)`, weight 80, density 4, size 24; Gold `[-40,-8)`, weight 5, density 3, size 16; Iron `[-32,16)`, weight 120, density 4, size 24; Tin `[-8,64)`, weight 170, density 5, size 24. Each current four-role definition uses its direct metal, keeps the legacy weight/density/size and 16-block spawn distance, and leaves indicators disabled. Remove the eight vanilla placed features from `underground_ores`. Add a narrowly bounded `raw_generation` cleanup that restores only OreVeinifier's native Copper/Raw Copper states at Y 0..50 to Granite and its Deepslate Iron/Raw Iron states at Y -60..-8 to Tuff; later structures and modded placed features are untouched. Run GT6 placement at `top_layer_modification` so later vanilla decoration cannot overwrite deterministic output. Reject biome-scoped catalogs until candidate-biome sampling can be implemented without reading unavailable neighbouring chunks.
- **Legacy behavior:** Preserve one weighted deposit per candidate region, the four ordered material passes, legacy selection weights/density/size, direct regional prospecting identity and a large-deposit-led metal supply. Gold retains tool quality 2, crushed output, 384 ticks and 16 KU/t from the crushing handler.
- **Intentional differences:** Signed per-vein height ranges replace legacy non-negative heights. Direct metals temporarily stand in for legacy compound roles such as Pyrite, Chalcopyrite, Limonite, Stannite and Cassiterite until those materials are migrated. A raw-generation cleanup is required because modern Minecraft noise veins have no 1.7.10 analogue and no placed-feature ID. Indicator rocks and final GT6 ore art remain deferred.
- **Evidence:** The audit now generates all 169 chunks before scanning final state and fixes Minecraft background worldgen to one thread only in this reproducibility lane. Two fresh runs at seed `602214076000`, chunks X/Z 64-76 and Y -64..319 produced the identical digest `8e6f8f140aa950a3e18064d6678299b2a832c1bfeef31217e45cfef4853a9850`, identical buckets, 70,691 GT6 ore blocks, 25 vein identities, zero six vanilla Overworld ore IDs and zero vanilla noise-vein raw-metal blocks. Core selection tests prove all four resources, including rare Gold, occur in the deterministic map. Generated blockstates/models/tags/loot/translations and processing data cover all eight blocks; Amulet UI inspection was explicitly deferred and no editor-save claim is made.

### D058 — Static resources preserve useful GT6 material texture semantics

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T110
- **Context:** The starter materials still used Minecraft placeholder art, while legacy `TextureSet` selected reusable material-form shapes and rendered a material-colored base pass plus an uncolored overlay pass through obsolete `IIcon` APIs. The owner approved reuse of verified non-logo GT6 art.
- **Decision:** Map Iron to `METALLIC`, Copper/Tin/Bronze to `COPPER`, and Gold to `SHINY`, matching inspected `MT.java` assignments. Keep canonical solid RGBA in the pure-core material catalog and keep the texture-set mapping presentation-only. Import the exact CC0 `crushed`, `dust`, `dustSmall`, `dustTiny`, `ingot`, `nugget`, overlays and ore masks from pinned revision `3703e403`; normalize only modern path names. Generate 29 item models with a colored base and uncolored overlay, and eight ore models with a vanilla Stone/Deepslate host plus a colored GT6 mask. Unknown mappings fail closed.
- **Legacy behavior:** Preserve recognizable form silhouettes, starter material family assignments, material coloration and the uncolored highlight/detail pass.
- **Intentional differences:** NeoForge/Minecraft resource JSON and datagen replace icon registration, icon containers and runtime render-pass code. No `IIcon` implementation, custom item renderer, BlockEntity renderer or client color handler is added. The pinned NeoForge 21.1.230 parser requires eight hexadecimal ARGB digits without a `0x` prefix in `neoforge_data.color`.
- **Evidence:** All 39 imported PNG source/destination SHA-256 pairs match. Catalog/resource tests cover every starter material and form, both ore hosts, exact colors, loader/layer contracts and packaged texture signatures. Two consecutive datagen runs must have an identical aggregate digest. Isolated real-client screenshots cover all eight ores and representative forms; the client log must contain no missing GT6 model/texture error.

### D059 — Machine visuals are server-derived blockstates before dynamic rendering

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T111
- **Context:** The first Crusher and Bronze Steam Engine still used vanilla placeholder cubes. Legacy machines kept facing separate from synchronized visual state, layered a material-colored base with state overlays, and gave the Steam Engine four piston phases plus 32 stored-energy colors through old multi-pass rendering. Porting that renderer would duplicate modern resource and network machinery before proving it is necessary.
- **Decision:** Give each starter machine horizontal `facing` plus a three-value `machine_state`, producing 12 valid normal blockstates. The server projects Crusher `ProcessingPhase` to idle/processing/output-blocked and projects Engine stopped plus current KU offer to stopped/ready/running, with stopped dominant. Update the property only on transitions through the standard client block-update path. Persist no duplicate visual field and send no custom visual payload. Generate three layered models per machine from the exact GT6 resources. Use the canonical Bronze color for machine bases. Map Crusher idle/active/running overlay directories to the three explicit modern phases. Show the Engine with exact front/back/side layers and a front insert colored dark gray, legacy low-energy blue or legacy green for the three semantic states.
- **Legacy behavior:** Preserve visible front/back/side meaning, separate facing/state synchronization, Bronze-colored base layers, uncolored overlays, processing distinction and the Engine's blue/green visual vocabulary. Front remains KU output and back remains steam input.
- **Intentional differences:** `OUTPUT_BLOCKED` gives the third Crusher surface a precise modern meaning instead of reproducing the legacy generic running flag. Engine status colors describe stopped/ready/KU-offered rather than all 32 buffer bands. Horizontal facing remains the current placeable boundary. At the T111 gate, piston-phase rendering, 32-band stored-energy indication and moving geometry were deferred to T112; D060 records the resulting necessity audit. Resource `.mcmeta` animation is retained without a custom renderer.
- **Evidence:** All 42 imported source/destination files have matching SHA-256. Tests cover phase projection, stopped precedence, both 12-state definitions, generated variants/models, state colors, item parents, texture signatures and animation metadata. Two consecutive datagen runs produced digest `b41b3b74b698d8d8169c22d9fb11b340df01035a1b64f7a3ffe70959591d3c9f`; full `test build` passed. The pinned Optimized FPS real client joined the isolated server with no GT6 model/texture error. RCON proved all four facings and real idle/processing/output-blocked plus stopped/ready/KU-offered BlockEntity states before screenshots 16–18 were captured and manually inspected.

### D060 — Only the stored-energy color scale requires dynamic machine rendering

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T112
- **Context:** T111 left a deliberate audit gate before adding custom rendering. The Crusher already has exact resource-pack animation. The Engine combines four horizontal facings and three semantic states, while legacy `sEngineColors` exposes 32 stored-energy bands. Encoding all three axes as ordinary state would create 384 variants and would rebuild chunk/block render state as energy crosses bands. Inspection also corrected the earlier piston assumption: pinned `MultiTileEntityEngineSteam` updates and synchronizes `mPiston`, but its active `setBlockBounds2`/`getTexture2` renderer never reads the phase; it is consumed by KU sign logic instead.
- **Decision:** Keep the Crusher fully resource driven. Map authoritative Engine storage 0..24,000 KU to the exact 32-entry legacy ARGB palette. Synchronize only the bounded 0..31 band in the standard BlockEntity update tag, and call the update path only on band transitions. Apply one validator from both initial chunk `handleUpdateTag` and NeoForge's live packet `loadAdditional` path. Render only a 6×6 front `colored/engine` plus `overlay/engine` core over the generated static `engine_hull`; retain normal facing and stopped/ready/running models. Add no custom payload, client tick, client authority, duplicate persistent field, per-tick traffic, moving geometry or custom model loader.
- **Legacy behavior:** Preserve the exact blue-through-green-to-red 32-band stored-energy vocabulary and the existing front orientation. Preserve piston phase as machine state used by KU behavior, but do not claim a legacy visual motion that the pinned active renderer does not produce.
- **Intentional differences:** The modern renderer reduces the legacy multi-pass machine surface to one dynamic front core; all housing, hull, facing and semantic-state geometry remains resource driven. The stopped/ready/running outer frame remains a modern readability layer from T111. Vertical facing and future genuinely dynamic geometry remain outside this task.
- **Evidence:** Boundary tests pin 0/749/750/11,999/12,000/23,250/24,000 KU mapping, exact blue/green/red palette points, invalid values, a one-key update tag, initial chunk handling and the live packet entry point that an early screenshot exposed as distinct. Full `test build` passed. Two consecutive datagen runs produced the identical aggregate digest `1c3046f83ddb38c1ec4bdf14b2cff5709801b6ce9b9fe3e4e3593b99fc986453`. In Optimized FPS 3.1.23, RCON proved five Engines all had `facing=south,machine_state=stopped` and stored 0/6,000/12,000/18,000/23,999 KU; screenshot 19 visibly rendered blue/teal/green/ochre/red and has SHA-256 `1bc590c31b16990aa7fb9c190a2e4e3da8c47d16525a3830239fecd2f6527f96`. Fixed crops also required 689 blue-, 624 green- and 696 red-dominant pixels, so an all-blue regression fails automatically. The final client log contained no GT6 missing model/texture pattern, no GT6 transformer stack and no temporary diagnostic marker.

### D061 — Defer shared UI components until a second real machine screen exists

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T113
- **Context:** The pinned GT6 reference has broad `ContainerClient` and `ContainerCommonBasicMachine` hierarchies, but the modern port currently has exactly one real container screen: `CrusherScreen`. The Bronze Steam Engine deliberately exposes world interaction and visuals without a menu. Extracting a base screen or widget library from a single example would freeze guessed coordinates and concepts before tank, multi-input, selector or energy UIs establish common behavior.
- **Decision:** Add no runtime UI abstraction in T113. Preserve the vanilla `AbstractContainerScreen` implementation and server-authoritative menu boundary. Wire `verifyMachineUiExtractionGate` into `check`; it records the one expected real screen and fails as soon as the inventory changes, requiring a deliberate D061/T113 review before adding or extracting shared components.
- **Legacy behavior:** Preserve only the demonstrated principle that presentation is separated from server containers. Do not copy the legacy GUI hierarchy, its fixed slot matrix or defensive rendering workarounds into modern code without a real consumer.
- **Intentional differences:** T113 is completed by a tested extraction gate rather than by producing a component library. A library remains deferred until at least two real screens reveal a stable shared contract.
- **Evidence:** Repository source inventory finds only `CrusherScreen` extending `AbstractContainerScreen`. The verification task is part of `check`, reports that exact screen, and fails on any unreviewed addition. Existing Crusher menu synchronization/abuse tests plus the full build cover the unchanged runtime path; graphical output is unchanged, so no new screenshot is claimed.

### D062 — Legacy discovery produces review queues, never executable content

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T120
- **Context:** GT6 definitions are spread across large Java tables, chained constructors, loader registration calls and hundreds of machine/worldgen classes. A regex or source parser can inventory syntax, but aliases, loops, runtime conditions and 1.7.10 platform assumptions prevent automatic semantic approval.
- **Decision:** Add an independent Java 21 `migration-tools` module with no runtime dependency edge. Scan the pinned source into seven required categories. Give every candidate a stable key, legacy ID, extraction kind/confidence, source-relative path, one-based line, whole-file SHA-256 and bounded evidence. Mark every generated entry `UNREVIEWED`; reviewed mappings live separately in later tasks. Track deterministic inventory, provenance and summary JSON, and make exact regeneration part of `check`.
- **Legacy behavior:** Preserve discoverability of material/form tables, recipe maps and calls, machine classes, fluid aliases, Cover implementations/registrations and worldgen implementations/registrations at the fixed reference revision.
- **Intentional differences:** The inventory describes syntax candidates rather than instantiated runtime registries. It deliberately does not evaluate legacy Java, resolve aliases, expand loops or infer modern IDs. Candidate counts are not parity percentages.
- **Evidence:** Unit fixtures cover every category, deterministic byte output, all-unreviewed state, commit validation and stale-output rejection. The full pinned scan produced 5,886 candidates: 1,115 materials, 452 prefixes/forms, 3,187 recipes, 255 machines, 453 fluids, 78 covers and 346 worldgen entries. Copper/dust/Crusher/Steam Engine/steam/Shutter/Copper-vein sentinels, unique keys and source evidence validate the result; a second generation has the same aggregate digest `3af7b1c5f62821b71e29582af77366c797ddfde7d53aeae4ef2af90bd974b24c`.

### D063 — Only reviewed source mappings may generate runtime content

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T121-T123
- **Context:** T120 intentionally inventories syntax without approving semantics. Directly generating thousands of registrations from that queue would turn parser confidence into gameplay policy and would silently recreate legacy combinations that no longer make sense on Minecraft 1.21.1.
- **Decision:** Require separate `APPROVED_FOR_GENERATION` batches of 20–50 materials. Read all batch files in stable order, validate each review boundary and then check global IDs/symbols/recipes/translation keys before emitting one accumulated catalog, so a new batch cannot replace an earlier one. Every material and recipe cites a stable T120 source key at the pinned commit. Validate IDs, elements, thermals, colors, capability tags, texture families and stack definitions. Forms are capability-derived; batch 001 permits only dust, small dust, tiny dust, ingot and nugget. Move the four already accepted starter Crusher recipes behind the same reviewed generator without changing their values; infer no new recipe.
- **Legacy behavior:** Preserve explicitly reviewed material identities/properties, the five selected prefix shapes and the existing four Crusher definitions.
- **Intentional differences:** Mutable legacy material/prefix tables, automatic all-prefix expansion, runtime recipe registration and unreviewed processing tags are replaced by deterministic generated sources. DULL and ROUGH presentation choices use the closest currently imported static `METALLIC` template until a later reviewed art batch; this does not alter material identity.
- **Evidence:** Generator tests prove deterministic output and stale-file rejection. Batch 001 produces 20 materials, 100 unique form variants and four unchanged recipes. Exact accumulated generation is wired into `check`; manifest payload digest is `35e5c0bc80d07d5e0d6b5cb635c09b2b54dc7cf4ca5e24077b9c2768452d46cd`.

### D064 — Bulk localization preserves human text and license boundaries

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T124-T126
- **Context:** Bulk items need stable keys and repeatable coverage, but regenerating catalogs must not erase edited Chinese terminology or copy separately licensed community strings into the base mod.
- **Decision:** Generate a deterministic content catalog, translation diff, reviewed legacy-key map, community reconciliation and localization QA report from the approved batch. Existing `en_us`/`zh_cn` values take precedence; key collisions fail. Keep community values absent unless their source is deliberately provided for an external artifact. Check UTF-8, canonical parity, indexed placeholders, missing/stale batch keys and the deliberately partial structurally different `en_ud` lane. Document the normal translation-only resource-pack contribution path.
- **Legacy behavior:** Preserve reviewed legacy key relationships and human-facing material/form terminology while keeping gameplay identity language-neutral.
- **Intentional differences:** Static Minecraft language JSON and reports replace runtime `LanguageHandler` injection. The LGPL base repository records 100 approved community-key remaps but bundles none of the CC-BY-NC-SA values.
- **Evidence:** After datagen, `en_us` and `zh_cn` each contain 190 keys; all 100 batch Chinese values are preserved. Missing, stale, collision and placeholder issue arrays are empty. `en_ud` is UTF-8 and intentionally partial. Two datagen runs produced identical aggregate digest `3f0095b323869cf1dd18680b728e8c6ed3c80867c7455305fc5f0663a882cb4a`.

### D065 — The first bulk batch proves the pipeline without claiming broad parity

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T127+
- **Context:** Completing the generators alone would not prove that generated definitions survive the actual material registry, NeoForge item registration, common tags, datagen, localization, client models and item-state audit.
- **Decision:** Register batch 001's 20 reviewed elemental metals through the existing adapters, producing exactly 100 stateless item variants and reusing the already audited GT6 non-logo material templates. Keep ore/crushed forms, new processing recipes, machines, covers, transport families and RU/HU/EU out until a real reviewed batch requires them. Treat T127+ as repeatable small batches, not one unlimited migration task.
- **Legacy behavior:** Preserve reviewed material colors and static texture-family vocabulary so the new items remain visually distinct and resource-pack compatible.
- **Intentional differences:** Batch 001 provides catalog identity and valid forms only; it does not invent obtainability or processing chains. The historical `Starter*` adapter class names remain internal implementation names for now and do not limit the registered catalog.
- **Evidence:** The deterministic registry contains 25 materials and 133 material/form items; the item-state audit covers all 151 current items. Datagen emits 100 new layered models and 100 common tags, with exact model/tag/language tests covering every variant. The exact final jar (`4430a73b883661f27360fb083d3d41948340f353072741776dec1407f2088a2d`) loaded on the isolated NeoForge 21.1.248 server. Optimized FPS 3.1.23 then proved all 20 server-owned ingot IDs and captured the complete inventory plus Chinese Aluminium/Zinc tooltips; screenshot hashes and manual inspection are recorded in the Phase 12 completion report.

### D066 — Phase 12 ends at complete base-content closure, not the first batch

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T127A-T129
- **Context:** The initial plan used one open-ended `T127+` heading for all later content batches. Counting its first 20-material batch as a completed plan node made the reported project percentage look close to compatibility/release even though most legacy materials, items, machines and recipes were still unreviewed.
- **Decision:** Treat batch 001 only as a pipeline trial. Split the remainder into complete material, form/item/block, fluid, energy/transport/cover, machine, recipe/progression, world-content and asset/localization workstreams. Phase 12 ends only after a deterministic T128 ledger resolves every T120 candidate and the T129 full-content gate proves all GT6-owned base content and progression. RU/HU/EU, remaining transports and T095+ covers stay demand-ordered by real machine batches, but all base-machine dependencies must be complete before T129. Phase 13 remains blocked until then.
- **Legacy behavior:** The full pinned GT6 base catalog remains the behavioral scope; batching changes review size, not the final scope.
- **Intentional differences:** Legacy aliases do not require duplicate modern registrations. Obsolete platform representations may use cited modern replacements, and integrations that exist solely for optional foreign mods belong to Phase 13. Neither classification may hide missing GT6-owned content.
- **Evidence:** The initial T120 scan had 5,886 unreviewed syntax candidates and the schema-2 full-surface scan now has 28,680, while the runtime has only 25 materials, 133 material/form items, two machines and four Crusher recipes. The former `65/76` number therefore measured heading position rather than content completeness and is withdrawn.

### D067 — Earlier TESTED labels prove a lane, not full subsystem parity

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** Phase 0-11 completeness audit / T127A-T129
- **Context:** T000-T112 deliberately established narrow vertical slices. Their acceptance tests are valid, but rows such as worldgen, fluids, covers and machines could be misread as complete because the parity matrix used `TESTED` for the implemented slice.
- **Decision:** Preserve the evidence from those tests but reopen every documented `starter`, `first`, `surrogate`, `deferred`, `remaining` or `broad ... out of scope` boundary under Phase 12. A subsystem row remains `CORE_MODEL` or `PLATFORM_PORT` until its complete GT6-owned base catalog is covered. T129, not an earlier slice test, is the only full-content completion gate.
- **Legacy behavior:** All GT6-owned base gameplay content at the pinned revision remains in scope. Tests of one representative machine, pipe or vein family are architectural evidence, not permission to omit the rest.
- **Intentional differences:** Optional foreign-mod dimensions and adapters remain Phase 13 after explicit classification; obsolete 1.7.10 platform mechanisms may use modern replacements. Base Overworld/Nether/End progression and GT6-owned content cannot be classified away as compatibility.
- **Evidence:** The current worldgen lane implements four of 41 legacy large-vein registrations and none of the 77 small-ore, 48 bedrock-ore or 35 vanilla-style registrations. The runtime also has only two machines, six semantic fluids, one fluid-pipe family, one item-pipe family, five cover items and four item-processing recipes plus one fluid recipe. The detailed audit is `docs/PRE_PHASE_12_COMPLETENESS_AUDIT_2026-08-18.zh_CN.md`.

### D068 — Full-surface discovery must include registered content and resources

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T120/T128
- **Context:** The original T120 scanner covered seven domain-heavy categories but omitted independent items, blocks, registered MultiTile variants, entities, energy/transport types and resources. Closing only that queue could therefore report zero pending entries while leaving player-visible content undiscovered.
- **Decision:** Upgrade the deterministic inventory to schema 2 and 13 categories. In addition to the original material/form/recipe/machine/fluid/cover/worldgen lanes, scan `addItem` registrations and item classes, block registrations/classes, every `aRegistry.add` MultiTile call, entity types, energy/connector types and every file under the GT6 asset namespace. Keep all new entries `UNREVIEWED`, retain file hashes/evidence and make exact regeneration part of `check`.
- **Legacy behavior:** Preserve discoverability of the complete shipped GT6 content surface, including metadata-era registrations and resource variants that do not have one Java class per runtime identity.
- **Intentional differences:** Registration expressions and loop-generated variants remain syntax candidates until semantic review expands them. Asset files are tracked individually for coverage/provenance but do not imply one runtime object each.
- **Evidence:** T127B extended the scanner to the 67 live `MultiItemTool.addTool` calls and 24 `ItemArmorBase` registrations that item-class/`addItem` scanning could not represent. The current inventory has 29,119 candidates, including 1,123 item, 167 block, 1,354 MultiTile, 4 entity, 82 energy/transport and 20,139 asset entries. Unit tests cover both new registration forms; the inventory digest is `fa221400106b964e14cd3ebf1371bff63c93fe80070a4289231af3b734232d63`.

### D069 — Coverage is terminal only when complete source semantics have evidence

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T128/T129
- **Context:** A reviewed batch can prove one useful slice without covering every behavior represented by its legacy source line. Counting such a source entry as fully migrated would recreate the same false-completion problem at a smaller granularity.
- **Decision:** Generate a deterministic semantic coverage ledger over every schema-2 T120 key. Terminal states are `MIGRATED`, `CANONICAL_ALIAS`, `MODERN_REPLACEMENT`, `PHASE_13_COMPAT` and `INTENTIONAL_DROP`, each with state-specific target, decision and test evidence requirements. Add nonterminal `PARTIALLY_MIGRATED` for tested slices. Normal `check` verifies the current ledger exactly; the separate T129 task fails unless both partial and unreviewed counts are zero.
- **Legacy behavior:** Each legacy identity or mechanism remains visible until its complete relevant semantics have a modern disposition.
- **Intentional differences:** Coverage is measured per discovery entry rather than by source lines compiled, task headings or registered item count. Asset and alias candidates may resolve to canonical targets instead of duplicate runtime registrations.
- **Evidence:** Generator tests prove deterministic output, unknown/duplicate/evidence-free rejection, stale-output rejection and the complete/incomplete gate. The first real ledger has 28,680 entries: zero terminal, 20 partial reviewed material identities and 28,660 unreviewed. Its aggregate digest is `044c07959e5e4b4999640a1966f4606993a66760c3be529594761ff16d0e3bc5`; `verifyPhase12Coverage` must fail at this state.

### D070 — Complete material semantics before expanding forms

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T127A
- **Context:** The earlier material regex counted 27 commented-out gem drafts, missed 266 computed-name synthetic elements and all symbolic `invalid`/`unused` declarations, while the playable `Material` record only expressed elements and alloys. Treating the old 1,115 count or registering every discovered name with one metal form set would both create false parity.
- **Decision:** Parse only live `public static final OreDictMaterial` declarations from pinned `MT.java`, preserve source offsets, resolve chained declarations and aliases, reproduce GT6's computed element naming, and fail on unresolved internal aliases. Store canonical identity, exact factory arguments, every chained property call and all applicable factory/helper source profiles in a separate pure-core read-only catalog. Do not register forms from this catalog. Classify `MT.UNUSED`/`unused`/`deprecated` identities as Phase 13 compatibility; keep technical sentinels explicit. T127B must derive valid forms from the cataloged capabilities and factory profiles instead of using a Cartesian product.
- **Legacy behavior:** Preserve all live material identities, factory semantics, aliases and hidden/technical/compatibility boundaries from the pinned reference. Generated synthetic elements remain catalog identities with their legacy helper semantics; cataloging does not make them obtainable.
- **Intentional differences:** Modern stable namespaced IDs replace numeric-array identity. Internal aliases resolve to one canonical entry rather than duplicate registration. Fifteen `ANY.*` aggregate aliases and 124 `MT.UNUSED` foreign compatibility identities are retained as documented Phase 13 mappings, not base-game content.
- **Evidence:** T127B's later tool/armour registration correction raises T120 from the T127A-time snapshot of 29,028 to 29,119 candidates without changing the 1,497-material result. T127A still resolves 1,373 GT6-owned/technical identities as `MIGRATED`, 124 compatibility identities as `PHASE_13_COMPAT`, 145 internal aliases, 15 external compatibility aliases and 382 factory profiles with zero unmapped/ambiguous identities. Its catalog digest remains `11b1c799714bd6d3a41e4ac5dcee12657138082409094c86bdabedc6c2852b4b`.

### D071 — Complete forms use capability-derived component containers

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T127B
- **Context:** Evaluating live `OP` conditions against complete material factory/property semantics produces 78,655 valid variants. Registering one Minecraft object per pair would create a registry/resource explosion and would be less faithful to GT6, whose `PrefixItem`/`PrefixBlock` containers selected material through metadata.
- **Decision:** Keep every combination in a deterministic pure-core availability catalog, but register one stable container for each of the 326 active forms. Persist material as the namespaced `gt6modern:material_id` Data Component; never persist legacy numeric indexes or generated ordinals. The 119 placeable form containers copy that identity into a schema-1 BlockEntity and restore it on pick/drop. Keep the 133 proven starter/batch direct IDs as v0.x compatibility identities until T127F moves recipe adapters to the component-aware boundary. Register all 1,397 reviewed standalone item identities and 101 standalone block identities separately.
- **Legacy behavior:** Preserve exact `OP` conditions, force/disable lists, material amounts, stack sizes, 927 expanded `addItem` entries, 67 live meta-tool registrations, 24 hazard-armour registrations and 101 block registrations. Material availability remains non-Cartesian.
- **Intentional differences:** Namespaced Data Components replace damage metadata. Generic presentation is a T127H-quality placeholder; fluid, transport, world-content and recipe obtainability behavior stays owned by T127C/D/F/G. The registry never allocates 78,655 objects.
- **Evidence:** Generator/core tests load 452 definitions (326 active, 126 unused), prove exactly 78,655 valid variants and reject Water/Ingot while accepting Copper/Ingot. NeoForge registers 326 form items, 119 material-form blocks, 1,397 standalone items, 101 standalone blocks and one persistent/networked material component. Datagen emits 3,181 resources with 3,714-key `en_us`/`zh_cn` parity; exhaustive tests require model, tag, localization and obtainability evidence for every registration. The current ledger has 1,949 terminal, 1,290 partial and 25,880 unreviewed entries; Phase 12 remains open.

### D072 — Complete fluids use generated semantic identities and exact fixed containers

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T127C
- **Context:** GT6 fluid identity is distributed across 453 `FL` aliases, explicit `Loader_Fluids` calls, material-driven factory loops and metadata-based bottle entries. Alias names can collide with real registrations: `bioethanol` lists `ethanol` as an old name while the loader also creates an independent `ethanol` fluid. Blind alias merging or a few hand-written starter fluids would therefore lose base-progression identities and state properties.
- **Decision:** Generate a deterministic catalog from the pinned source and require exact created registrations to own their names before old aliases are attached. Preserve 681 GT6-owned fluid IDs, legacy state, per-material-unit amount, temperature, density, viscosity, luminosity, semantic tags and provenance. Keep water/lava alias candidates as modern vanilla replacements and classify 116 unresolved foreign/compatibility aliases for Phase 13 instead of manufacturing base identities. Register the owned catalog as NeoForge FluidTypes/source/flowing fluids and singleton buckets. Model all 152 fixed `MultiItemBottles` identities as exact 250 mB conversions; full items and empty glass bottles expose reversible item capabilities, and pure core returns explicit remainders for all-or-nothing fill/drain operations.
- **Legacy behavior:** Preserve liquid/gas/plasma distinctions, factory thermal rules, explicit property overrides, material-unit quantities, exact registration-vs-alias identity, and fixed bottle fluid quantities/empty remainders.
- **Intentional differences:** Namespaced lowercase IDs replace case-sensitive FluidRegistry names and metadata bottle damage values. Every owned fluid receives a singleton modern bucket as a uniform machine-transfer/debug container; fixed bottles are also singleton so item capability mutation is atomic. Legacy full/empty container expressions that target vanilla or foreign-mod items remain provenance, not duplicate owned registrations. Generic hashed catalog colors and placeholder Chinese technical names remain presentation work for T127H; recipes, potion effects, hazards and machine consumers remain T127E-F.
- **Evidence:** The catalog contains 681 fluids (637 liquid, 42 gas, 2 plasma), 453 alias resolutions and 152 fixed bottles with temperature range 1..10,000 K and SHA-256 `0aa2cf024521e33431483a131e4b89fa1645cdc9e8d84b48a74283fa42de42e5`. Generator tests cover loop/factory/alias collision parsing, material-to-material thermal references and deterministic verification. Core tests exhaustively round-trip all fixed containers; NeoForge tests cover all fluid adapters and physical properties, phase tags/resources, runtime item ownership and full/empty capability simulation/execute/rollback. Datagen emits 3,860 resources with 5,066-key bilingual parity. Final automated acceptance passed 126 core and 152 NeoForge tests, datagen consistency, real dedicated-server save/restart scenarios and the headless client; the tested JAR SHA-256 is `b271052736da217ef8b79c7f2bef13fbd0f18cf8a82c2bab7daacde47fdc008e`. The ledger advances all 453 fluid candidates to terminal states and now reports 2,402 terminal, 1,290 partial and 25,427 unreviewed entries.

### D073 — Native packet families and generated transport/attachment catalogs

- **Status:** Accepted
- **Date:** 2026-08-18
- **Task:** T127D
- **Context:** GT6 uses family-qualified packets whose signed size and amount have different meanings for EU, RU, KU and HU. Its loader also expands a small number of axle, wire/cable and pipe helpers into many material/size variants, while 51 concrete Cover classes and their parameterized item registrations produce more runtime definitions than the discovery layer's class count. Treating all power as Forge Energy or migrating only one representative pipe/cover would erase required base-machine contracts.
- **Decision:** Keep EU, RU, KU and HU as four native packet families and expose a custom NeoForge packet capability; Forge Energy is not the semantic core. Generate exact transport and attachment catalogs from the pinned loader and cover registrations. Register every expanded transport definition as a stable world block/item/BlockEntity with versioned state, family-specific native runtime limits and six-side attachment support. Keep specialized behavior for the five already proven covers and evaluate every other catalog attachment through explicit, deterministic sensor/controller/selector/mover/logistics/redstone actions. Optional Flux/foreign-energy endpoints remain Phase 13 only. Machine-specific producers, consumers, damage and multiblock effects remain T127E, and therefore their source entries remain partially migrated rather than falsely terminal.
- **Legacy behavior:** Preserve family identity, signed packet size, whole-packet amount, EU voltage loss/amperage bandwidth, RU rotation direction, HU size irrelevance, overcharge reporting, axle/wire/cable limits, item/fluid capacity and proof flags, cover cadence/direction, exact 0–15 scale formulas, controller predicates and host requirements.
- **Intentional differences:** Namespaced IDs and generated immutable catalogs replace numeric MultiTile IDs and mutable registration tables. Versioned semantic state replaces raw legacy NBT. Generic resource-driven iron models are temporary T127H presentation, not a gameplay identity. The platform exposes GT6's native packet capability instead of declaring Forge Energy equivalence; optional adapters may translate only at isolated Phase 13 boundaries.
- **Evidence:** Deterministic generation produces four energy families, 1,096 transport definitions and 83 attachment definitions (77 item-backed, 51 concrete classes). Core tests cover whole-packet storage/persistence, signed loss, bandwidth/overload, bounded transactional item/fluid reservations, resolved pipe temperature limits, proof flags, every catalog tuple and every concrete attachment runtime role. NeoForge tests cover native capability/NBT, all registrations, item-state ownership, host compatibility and all 1,096 blockstate/block-model/item-model/loot resource sets. The existing Bronze/Brass transport scenarios remain the physical routing proof until T127E supplies every concrete machine endpoint. The final build, dedicated-server restart, headless-client smoke and semantic-ledger counts are recorded in `docs/T127D_ENERGY_TRANSPORT_COVERS_REPORT_2026-08-18.zh_CN.md`.

### D074 — Project-original code is AGPL-3.0-or-later

- **Status:** Accepted
- **Date:** 2026-08-20
- **Task:** Project licensing
- **Context:** GT6 Modern's modern implementation is project-original code. The pinned GregTech 6 tree remains a read-only behavioral reference under LGPL-3.0-or-later, while imported assets and translations retain their separately recorded terms.
- **Decision:** License all project-original GT6 Modern source code and generated source under `AGPL-3.0-or-later`. Publish the AGPLv3 text as root `LICENSE` and do not bundle copies of third-party license texts: upstream GT6's GPL/LGPL and asset texts remain only in the pinned read-only `legacy-reference/` submodule. Do not relabel any separately licensed third-party material.
- **Legacy behavior:** No gameplay or data behavior changes.
- **Intentional differences:** This supersedes the earlier LGPL project-metadata baseline without changing the license of the pinned upstream reference or imported assets.
- **Evidence:** Gradle mod metadata, repository documentation and every project-original Java SPDX header identify `AGPL-3.0-or-later`; `legacy-reference/` remains untouched.

### D075 — Legacy reference is materialized on demand, not vendored

- **Status:** Accepted
- **Date:** 2026-08-20
- **Task:** Build/CI infrastructure (follow-up to T001/T002)
- **Context:** The pinned GT6 source was previously vendored as the
  `legacy-reference` Git submodule. That caused CI to fail in
  `gradle/actions/setup-gradle` wrapper-JAR validation (the legacy tree
  carries its own `gradle-wrapper.jar` with an unknown hash), forced every
  clone to carry the full third-party source tree, and blurred the boundary
  between the AGPL modern repository and the LGPL upstream.
- **Decision:** Remove the `legacy-reference` submodule and the
  `.gitmodules` file. Keep the pin as data (`legacy_reference_commit`,
  `legacy_reference_url` in `gradle.properties`) and add
  `:migration-tools:materializeLegacyReference`, which fetches the exact
  commit once into `<gradle-user-home>/caches/gt6-legacy/<commit>`
  (`core.autocrlf=false` so evidence hashes are platform-stable) and is a
  dependency of every migration generate/verify task and of
  `:migration-tools:test`. The CI workflow no longer checks out submodules,
  which also fixes the wrapper-JAR validation failure.
- **Legacy behavior:** No gameplay or data behavior changes; generated
  catalogs keep the same legacy commit and evidence hashes.
- **Intentional differences:** This supersedes the T001 submodule mechanism
  and the D074 wording that placed upstream license texts "only in the
  `legacy-reference/` submodule"; upstream texts now live in the upstream
  repository and the on-demand cache. D074's licensing conclusion is
  unchanged. `LegacyEnergyTransportCoverCatalogGenerator.json` now uses
  `"\n"` instead of `System.lineSeparator()` so generated files are
  byte-identical on Windows and Linux.
- **Evidence:** `:migration-tools:check` passes locally (all seven verify
  gates plus tests) with the materialized cache and without any submodule;
  generated file diffs are empty except the deterministic
  `reviewed-content-manifest.json` payload digest refresh (pre-existing
  staleness from the AGPL header sweep, not caused by this change).

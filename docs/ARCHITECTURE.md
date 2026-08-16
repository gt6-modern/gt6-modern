# Architecture — GT6 Modern

## 1. Goal

Build a maintainable modern implementation of GregTech 6 gameplay for Minecraft 1.21.1 without coupling the gameplay model to NeoForge.

The guiding rule:

> Preserve GT6 semantics; replace 1.7.10 platform implementation.

## 2. High-level architecture

```text
┌──────────────────────────────────────────────┐
│ legacy-reference                             │
│ GregTech6/gregtech6 @ pinned commit          │
│ READ ONLY — behavioral specification         │
└──────────────────────┬───────────────────────┘
                       │ inspect / compare
                       ▼
┌──────────────────────────────────────────────┐
│ core — pure Java 21                          │
│                                              │
│ materials / forms / recipes                  │
│ processing state machines                    │
│ energy / heat / rotation semantics           │
│ transport graph and transfer math            │
│ deterministic validation/tests               │
└──────────────────────┬───────────────────────┘
                       │ adapters
                       ▼
┌──────────────────────────────────────────────┐
│ neoforge — Minecraft 1.21.1 platform layer  │
│                                              │
│ registries, items, blocks, BlockEntities     │
│ tags, fluids, storage adapters               │
│ data components, payload networking          │
│ menus/screens, datagen, worldgen, rendering  │
└──────────────────────┬───────────────────────┘
                       │ optional integration
                       ▼
┌──────────────────────────────────────────────┐
│ compat                                       │
│ EMI/JEI, Jade, AE2, other mods               │
└──────────────────────────────────────────────┘
```

## 3. Why not compile the legacy source?

Minecraft 1.7.10 and Minecraft 1.21.1 differ across essentially every platform-facing area: registration, blocks/items, block entities, rendering, world generation, networking, item state, resources, data packs, fluids and mod APIs.

Putting all legacy Java into a 1.21.1 source set produces a compiler-error queue rather than a migration strategy. It also encourages preserving obsolete architecture.

The legacy source therefore stays outside all modern source sets.

### Enforced core boundary

The `:core:verifyCoreArchitecture` Gradle task scans production Java imports
and fails on `net.minecraft.*` or `net.neoforged.*`. It is a dependency of
`:core:check`, so the normal root `build` and CI build enforce the boundary.
The task reports every violating file and line before failing.

This guard supplements, but does not replace, review of other platform or
client libraries that must also remain outside `core`.

## 4. Core design

`core` should expose stable domain types, not Minecraft objects.

Suggested initial packages:

```text
core/src/main/java/.../
  material/
    MaterialId
    Material
    MaterialTag
    MaterialRegistry
    MaterialStack

  form/
    MaterialFormId
    MaterialForm
    MaterialFormRegistry
    FormStack

  recipe/
    GtRecipe
    RecipeMap
    RecipeInput
    RecipeOutput
    RecipeMatcher

  machine/
    ProcessingState
    ProcessingMachine
    ProcessingSnapshot

  energy/
    EnergyType
    EnergyAmount
    TransferLimit

  network/
    NodeId
    Edge
    TransportGraph
```

Exact names may change during implementation, but the Minecraft-free boundary may not.

## 5. Platform adapter design

The `neoforge` layer translates between domain values and Minecraft values.

Examples:

```text
ItemStack + tags
      │
      ▼
Material/Form identity
      │
      ▼
core recipe matcher
      │
      ▼
core result
      │
      ▼
ItemStack output
```

```text
BlockEntity server tick
      │
      ▼
read inventories/fluids/energy
      │
      ▼
core processing state transition
      │
      ▼
apply validated state changes
      │
      ▼
mark dirty / synchronize necessary UI state
```

Avoid letting an `ItemStack`, `BlockPos`, `Level`, `BlockEntity`, renderer or packet type leak into `core`.

## 6. Identity and registry policy

Domain identifiers must be stable strings/IDs and not depend on Java enum ordinals.

Never persist:
- enum ordinals;
- collection iteration positions;
- transient registry indexes.

Persist stable namespaced identifiers.

T010 implements this boundary with pure Java `MaterialId`, `MaterialFormId`
and `DomainRegistry` types. Identifier syntax is lowercase and namespaced;
duplicate registration fails immediately, and registry iteration is sorted by
the stable identifier rather than registration order. Legacy numeric material
IDs and tag creation indexes are migration evidence only and are never modern
persistent identity.

T020 adds the NeoForge registry boundary. All platform registries attach from
one `Gt6Registries` entry point and use `DeferredRegister`. A starter
material/form pair maps to `gt6modern:<material_path>_<form_path>`; for example,
the domain pair `gt6modern:iron` + `gt6modern:dust` becomes the Minecraft item
ID `gt6modern:iron_dust`. Only local, flat material/form paths may use this
adapter, and the deterministic registration plan rejects any ID collision.
Changing declaration order therefore cannot rename content or change the plan.

T021 materializes that plan as 26 ordinary, stackable Minecraft `Item`
registrations. The adapter remains table-driven: every Item has exactly one
approved `MaterialFormVariant`, while unsupported Bronze ore and crushed-ore
combinations never enter the deferred registry. A common-setup audit verifies
the final built-in Item registry on both client and dedicated-server paths.

T022 gives the three elemental starter ore variants a world representation.
`iron_ore`, `copper_ore` and `tin_ore` are ordinary stone-like Blocks whose
same-ID inventory entries are BlockItems. Their starter loot tables drop that
BlockItem and honor explosion survival; default pick-block behavior therefore
returns the same registered entry. Bronze remains unable to acquire an ore
Block because the core catalog rejects that variant.

T023 replaces the starter OreDictionary matching boundary with common tags.
Every approved variant has one `c:<form_family>/<material>` Item tag, such as
`c:dusts/iron` or `c:ingots/bronze`. Minecraft tag membership is resolved on
demand to the immutable core `MaterialFormVariant`; membership is never cached
across data reloads, no match remains unrelated, and ambiguous membership is an
explicit error rather than an order-dependent recipe match.

T032 completes the first recipe-storage boundary. `ItemStackRecipeAdapter`
resolves each live input stack through the current common-tag membership, then
passes only a counted `MaterialFormStack` into core. Core outputs map back
through the canonical starter registry ID; absent entries and counts above the
target Item's stack limit fail closed. No Minecraft type crosses into core.

T033 stores processing definitions under
`data/<namespace>/gt6modern/processing_recipes/*.json`. A NeoForge-side Mojang
`Codec` parses plain DTOs and resolves them against the starter domain
registries before constructing core recipes. A server data reload builds the
entire sorted list and index before atomically publishing either; one invalid
definition rejects that reload without replacing the last valid state.

T011 adds an immutable starter `Material` model with element/alloy category,
integer composition parts, exact Kelvin phase boundaries, canonical solid RGBA
metadata and stable semantic tags. It intentionally omits legacy integration,
rendering and recipe fields until a later task demonstrates a domain need.

A future material definition should be able to move from hard-coded bootstrap data to data-driven definitions without changing its identity.

## 7. Recipe policy

Core recipe matching should be deterministic and separately testable.

A recipe may eventually contain:
- item/form inputs;
- fluid inputs;
- item/fluid outputs;
- amount;
- chance outputs;
- duration;
- required energy/heat/pressure/other constraints;
- special machine constraints.

Do not model all GT6 recipe features in T030. Add fields only when an inspected legacy feature requires them.

## 8. Machine policy

Machines are server-authoritative state machines.

T040 establishes the first immutable semantic snapshot and mutable pure-core
driver for one non-parallel processor. Starting records the selected recipe,
duration and already-determined buffered outputs after a semantic input
preflight. Each work tick advances by at most one tick. At full progress the
machine either emits those outputs once and becomes idle, or remains explicitly
`OUTPUT_BLOCKED` with the same buffered outputs. Restoring an active snapshot
never selects the recipe or consumes its input again. Minecraft inventory
transactions and snapshot serialization remain platform concerns.

T041 gives that state machine a single modern world owner:
`gt6modern:kinetic_crusher`. `CrusherBlock` supplies a server-only ticker for a
registered `CrusherBlockEntity`; the client receives no authoritative ticker.
The shell owns an initially idle core machine but performs no inventory or
recipe work until T042/T043. Static block rendering, item model, loot and names
remain generated resources, and no block-entity renderer is required.

T042 attaches a two-slot `CrusherInventory`. The top capability exposes one
insert-only input view, the bottom exposes one extract-only output view, and
other directions expose no item handler. `CrusherStorageAdapter` converts the
live input to a counted core identity, preflights both input and output, then
starts the core state and deducts the exact input within one server-thread
operation. Completion likewise preflights and commits the buffered output
without an intervening external inventory operation. Output changes after a
process starts therefore lead to explicit core blockage, not loss or a second
input consumption.

T043 closes the first processing vertical slice. On each logical-server tick the
Crusher resolves its semantic input through the current immutable recipe index,
starts at most one `gt6modern:crusher` recipe, consumes its input exactly once,
and advances the new state during that same tick. Completion commits the buffered
output only after a capacity preflight. T043 originally supplied a fixed 16 KU/t
test harness; T053 removes it from the production tick and installs real KU input.

T044 makes that slice survive normal gameplay lifecycle. `CrusherBlockEntity`
writes one namespaced, schema-versioned compound containing its two-slot
inventory and the complete semantic processing snapshot. An active snapshot is
restored directly, so input is never selected or consumed again after load.
Unknown schemas and incomplete state fail closed. The registered `CrusherMenu`
shares the live server inventory with every viewer and synchronizes only three
small values—progress, duration and phase—through vanilla container data slots.
The client-only `CrusherScreen` renders those slots and values with a built-in
Minecraft texture; it has no gameplay transition or inventory mutation path.

Separate:
- processing rules;
- stored state;
- Minecraft BlockEntity lifecycle;
- GUI presentation.

The same core processing transition should be testable without starting Minecraft.

## 9. Energy policy

T050 introduces only the fluid boundary needed by the first powered slice.
Pure-core `FluidId`, `FluidVolume`, `SingleFluidTank` and
`FluidTankSnapshot` provide stable identity, exact long quantities, bounded
simulation/execution and schema-v1 semantic state. In this slice one
millibucket is explicitly one GT6 litre. The NeoForge layer owns the registered
`gt6modern:steam` fluid, maps vanilla water plus steam to core, implements
`IFluidHandler`, and serializes the semantic snapshot without persisting a
platform registry index. Tank capacity remains machine configuration rather
than save data.

The subset is intentionally only `minecraft:water` and `gt6modern:steam`.
Additional fluids wait for T060 after a real recipe or machine requires them.

T060 adds only distilled water and the molten Copper/Tin/Bronze set required
by the inspected steam-engine condensate path and first real fluid alloy
recipe. Pure core owns stable IDs, phase, temperature, color, semantic tags and
legacy-name provenance. NeoForge owns registrations, buckets, transfer stacks,
localized names and generated data-pack tags. See `docs/FLUID_CATALOG.md`.

T061 hardens the first multi-tank owner. The Bronze Steam Engine now has a
4,800 mB steam input tank and a separate 1,000 mB distilled-water output tank.
Core conversion uses an exact multi-tank transaction that restores all tanks
if any required mutation fails. The NeoForge shell exposes fill-only steam on
the rear, drain-only condensate on the four axis-side faces, no fluid port on
the KU front, and bounded automatic side transfer with source rollback when a
destination accepts less during execution. Engine schema 3 persists both tanks
and migrates schemas 1/2 with an empty condensate tank.

T062 adds a parallel fluid-only recipe boundary only after an exact legacy case
requires it. `FluidProcessingRecipe` carries multiple fluid inputs/outputs,
selector, duration and a family-qualified energy requirement; `FluidRecipeIndex`
matches volumes independent of caller order. NeoForge uses a separate strict
JSON directory and atomically published reload state. The first definition is
the 3:1:4 molten Bronze Mixer recipe. No Mixer BlockEntity is attached while RU
transfer remains unimplemented. See `docs/FLUID_RECIPES.md`.

T051 adds the first real consumer as a server-ticked
`gt6modern:bronze_steam_engine`. Its pure-core `BronzeSteamEngine` owns the
steam tank, exact conversion accounting, stored KU and versioned semantic
snapshot. The BlockEntity exposes a steam-only `IFluidHandler` on its rear
face, invokes conversion only on the logical server and persists the core
snapshot. KU packet transfer remains outside this task and is attached in
T053. See `docs/STEAM_SLICE.md` for the inspected constants and staging
differences.

Do not prematurely collapse all GT6 power concepts into generic Forge Energy.

T052 fixes the near-term vocabulary and invariants in `docs/ENERGY_MODEL.md`.
Steam remains a fluid; KU is signed push/pull packet energy; RU is signed
rotation; HU is heat. Family identity, packet size, packet count, physical sign
and world side are separate facts. T053 therefore uses a custom sided KU
capability rather than NeoForge FE storage.

T053 implements that first family. Pure-core `EnergyPacket` keeps stable family,
signed size and whole-packet count separate. `KineticEnergyBuffer` enforces the
tier-one Crusher's 16/32/64 KU packet window, 64 KU capacity, simulation,
checked transfer, phase and schema-v1 snapshot. A custom non-proxyable sided
BlockCapability exposes only the Crusher rear face. The Bronze Steam Engine
emits from its front, spends offered KU even when delivery fails, and the
Crusher consumes exactly the recipe's 16 KU for each progressed tick. Crusher
schema 2 and Steam Engine schema 2 migrate the earlier schema-1 state by adding
empty KU and piston phase respectively. A project-original Steam Bucket item
provides a manual/creative fluid-container path without making steam a generic
FE store.

GT6 has gameplay semantics around multiple physical/energy concepts. Port them incrementally after inspecting the exact legacy subsystem.

For each energy family, document:
- unit;
- sign/direction rules;
- packet/transfer constraints if relevant;
- conversion rules;
- conservation/loss behavior;
- machine interaction.

Implement one family at a time.

## 10. Transport policy

Pipes/cables/transport networks are a late, separate architecture.

Start with a pure logical graph:
- nodes;
- edges;
- capacity;
- connection state;
- transfer decision.

Then add world/chunk lifecycle.

Do not begin with rendering.

No full network rebuild every tick.

## 11. Persistence policy

Modern saves store semantic state with a schema version.

T070 makes version changes explicit through a shared pure-Java
`SchemaMigrationPlan`. A state owner declares one hook for each adjacent
version, and every hook must return exactly the next version. Missing hooks,
version jumps, zero/negative versions and future versions fail closed. The
Bronze Steam Engine uses the shared plan for its schema 1 -> 2 -> 3 chain; the
NeoForge Crusher envelope uses the same mechanism for schema 1 -> 2. Platform
NBT is decoded only after the envelope reaches the current schema, while core
snapshots remain Minecraft-free. Migration always works on caller-independent
state where the representation is mutable.

These are migrations between GT6 Modern schemas only. There is deliberately no
raw GregTech 6 / Minecraft 1.7.10 world conversion in v0.x. A future item-owned
component can use the same adjacent-version discipline without treating a
placed machine's world state as item state.

T071 applies that ownership test to every current item. Material/form entries
are registry identity plus vanilla count, full buckets use vanilla item
identity, and placed-machine state stays in its BlockEntity. Therefore the
current slice correctly registers no custom Data Component. A runtime audit
keeps all 33 registered items classified and will fail if a future custom
component registration has no matching item-owned declaration. See
`docs/ITEM_STATE.md`.

Example conceptual shape:

```text
schema_version
machine_type
processing_state
progress
selected_recipe_id
inventories/tanks
energy state
attachments/covers
```

The exact serialization mechanism belongs to the platform layer.

## 12. Networking policy

T072 registers payloads through NeoForge's `RegisterPayloadHandlersEvent` and
keeps payload types in the platform layer. The first server-bound request is an
8-byte target position for toggling a Bronze Steam Engine. The sending client
does not provide the resulting state. The server derives the dimension and all
authority facts, rejects dead/spectator, out-of-world, unloaded, distant,
protected or wrong-type targets, and mutates only the loaded BlockEntity on the
main thread. It resolves no target before checking chunk presence.

The server replies through a normal localized Minecraft action-bar message,
not a second custom protocol. Crusher UI numbers remain vanilla menu data
slots, and no custom payload is sent per tick or for unchanged state. See
`docs/NETWORKING.md`.

T073 verifies that this authority boundary also survives adversarial lifecycle
ordering. Rapid Engine controls cannot change resources, menus never own the
Crusher's machine slots or progress, blocked completion survives chunk-style
save/reload and commits once, disconnected payload senders fail validation,
and two live menus serialize their moves against one server inventory. See
`docs/MULTIPLAYER_HARDENING.md`.

## 13. Data-driven content

Prefer datagen/data-driven content for:
- tags;
- recipes where appropriate;
- blockstates/models;
- loot;
- language;
- worldgen configurations.

Use generators to expand repetitive material-form content once the underlying semantics are proven.

## 14. Rendering policy

Legacy classes such as `IIconContainer` and `TextureSet` are behavioral/art references, not implementation templates.

Default approach:
- normal block/item models for static forms;
- resource-driven layers where possible;
- specialized renderer only when state is truly dynamic.

## 15. API stability

Before v1.0:
- internal APIs may evolve;
- avoid exposing a huge public API modeled after legacy implementation classes;
- define extension points only after two real use cases exist.

## 16. Localization boundary

Localization belongs to the presentation/platform layer.

`core` returns semantic values and stable IDs; it does not know `en_us`, `zh_cn`, translated material names, or Minecraft `Component`.

`neoforge` maps semantic values to stable translation keys and uses Minecraft's standard language resources.

```text
core: ProcessingStatus.OUTPUT_BLOCKED
              ↓
neoforge: message.gt6modern.machine.output_blocked
              ↓
client A: Output blocked
client B: 输出口被阻塞
```

Arbitrary locales added by resource packs must work without gameplay-code changes.

See `docs/LOCALIZATION.md`.

## 17. Compatibility policy

External integrations begin only after the relevant GT6 subsystem is stable.

Compatibility failures must not prevent the base mod from loading when the external mod is absent.

## 18. Automated acceptance boundary

The reusable acceptance entrypoint is `qa/run-acceptance.sh`. It owns isolated
NeoForge client and server game directories under `neoforge/build/acceptance`;
it never reuses the normal development world.

Acceptance is layered:

1. pure-core and NeoForge JUnit tests prove deterministic logic and adapters;
2. datagen must leave committed generated resources unchanged;
3. RCON drives a real dedicated-server world and asserts BlockEntity state;
4. the same world is saved, the server process stops, and a fresh process must
   restore and complete the in-flight operation without loss or duplication;
5. Xvfb launches the real client long enough to load the mod resource pack and
   build texture atlases, while known container audio/narrator limitations are
   kept separate from mod-loading failures.

New world-dependent behavior should add a scenario under `qa/scenarios`.
Human testing is reserved for visual quality, subjective input feel and a small
number of milestone multiplayer checks, not repeated after every task.

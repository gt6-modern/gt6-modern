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

Phase 12 adds `migration-tools` beside the runtime modules. It may read the
pinned `legacy-reference` and emit review reports, but neither `core` nor
`neoforge` depends on it. T120 output is syntax inventory with provenance and
an explicit `UNREVIEWED` state. Later generators may consume only separate
reviewed mappings, never the raw inventory as executable content.

T121–T126 implement that second gate. A reviewed batch cites stable T120 source
keys and generates checked-in pure-core definitions plus platform presentation
sources and QA reports. Runtime modules compile those generated sources, but
retain no dependency on `migration-tools`; a clean checkout can build without
executing legacy code. T127's first batch registers 20 reviewed metals through
the existing material/form adapter, proving the path without widening forms,
recipes, energy families or machine scope.

T127A adds a second pure-core, read-only material catalog boundary. It contains
all 1,497 live `MT.java` material declarations, exact factory arguments,
chained property expressions, 382 factory profiles and internal aliases. It
does not register a Cartesian product of items. T127B consumes those reviewed
capabilities when deciding which material/form objects really exist.

T127B keeps that decision in `CompleteContentCatalog`: 452 reviewed form
definitions and 78,655 capability-derived material/form variants are pure Java
data; T127G-W-F1 and T127G-W-I3b add two reviewed worldgen call-site exceptions
for 78,657 total. The
NeoForge registry does not mirror the variant table. It owns one container per
active form and stores the selected namespaced material in a Data Component.
Placeable form containers move the same identity into a versioned BlockEntity
and copy it back to pick/drop stacks. This is the modern equivalent of GT6's
prefix container plus material metadata, without persisting numeric ordinals.
Standalone legacy metadata entries receive stable individual modern IDs so
models, tags, language and later behavioral replacements remain auditable.

T127C follows the same generated-but-runtime-independent boundary. The
`migration-tools` parser expands pinned fluid factories, explicit loader calls,
dye loops, aliases and fixed bottle identities into a checked-in TSV resource.
Pure `core` loads that resource as stable semantic values and owns exact
all-or-nothing fixed-container conversion results. `neoforge` alone creates
FluidTypes, fluid registry objects, buckets, tags, localization and item
capabilities. Exact legacy registration names take precedence over colliding old
aliases, so the separately registered `ethanol` identity is not silently folded
into `bioethanol`.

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

The implemented package layout (issue #300: the earlier suggested listing still
said `network` and omitted the later domains):

```text
core/src/main/java/org/gt6modern/core/
  material/            MaterialId, Material, registries, generated T127A catalog
  form/                MaterialFormId, MaterialFormVariant, form registries
  content/             CompleteContentCatalog and reviewed item/block identities
  recipe/              recipes, matching, energy binding
    crafting/ rule/ ore/ generated/
  machine/             processing state machines and tool states
    tool/ portal/
  energy/              energy families, packets, conductors
  fluid/               fluid identity, tanks, catalogs
  transport/           graph, catalogs, NativeTransportRuntime (was "network")
  attachment/          side attachments
    covers/
  registry/            NamespacedId and domain registries
  persistence/         schema migrations
  multiblock/
  bee/ food/ tool/     legacy subsystem domains ported as pure core
  worldgen/            ore veins, placement, audit
    audit/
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

The P12-F02 branch candidate adds a bounded rule-generation layer without
changing that boundary. Reviewed, immutable ore profiles enter a pure-core,
fail-closed expander that resolves materials, forms and fluids before producing
a stable sorted `ProcessingRecipe` list. Eight current profiles yield 316 rows
across Crusher, Shredder, Sluice, Centrifuge and profile-gated Bath routes;
NeoForge only serializes and reloads those already-validated rows. Missing
catalog references, ambiguous full input signatures and inexact quantities stop
generation. This remains branch-local evidence until its Ready PR is reviewed
and merged; `main` architecture status is unchanged.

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

T127E adds catalog-driven energy-family shells for the 1,354 registered machine
variants. Each shell owns a pure-core `EnergyMachineState` and a native packet
buffer; every server tick it probes adjacent `NATIVE_PACKET_ENERGY` receivers
with simulated reception, runs the core tick against the summed demand, commits
whole packets in receiver order and credits undelivered units back to the
buffer (capped, excess recorded as explicit discard). Conversion loss is
consumed from the buffer and never refunded; production overflow accumulates
across ticks (D076). The packaged `MachineCatalog` is loaded once and cached
immutably. Machine save data with an unsupported schema version is skipped with
a server warning rather than failing the chunk, keeping the schema version as
the forward-compatibility surface. T127F wires real fuel, inventory, fluid and
sided routing into these shells.

P12-E03 replaces the placeholder producer path for the complete 247-row
`basic_processing` family with one real consumer. `BasicProcessingConfig`
normalizes the catalog recipe-map and input window; `BasicProcessingPlanner`
selects a bounded batch from all item/template/fluid inputs and fixes chance
outputs before input commit; `BasicProcessingRuntime` owns only the persistent
pause/progress/block/complete lifecycle. The platform coordinator joins those
types to the live immutable `RecipeIndex`, packet buffer and atomic storage in
one server-thread operation. Both the generalized item-capable index and the
fluid-only selector index are queried; legacy `steamcracking` catalog rows are
normalized to the loaded `steam_cracking` identity. A reload restores the
already-selected batch and buffered item/fluid outputs, so it never selects or
consumes the recipe again.

The shared platform envelope is deliberately the maximum size of the current
legacy recipe-map surface: 12 item inputs plus 12 outputs, and 6 fluid inputs
plus 9 outputs. External item/fluid views are one-way; internal start and
completion paths simulate the complete transaction before committing it.
Ordinary parallelism raises the exact per-tick energy rate, while
parallel-duration raises total time at one rate and stays inside 600 ticks of
the machine's maximum input. Modern does not infer the legacy cheap-overclock
effect from oversized packets. Per-catalog-row side masks, a generalized GUI,
and the final multiplayer/chunk-unload gate remain P12-E02/E10 rather than
being hidden inside this family adapter.

The fluid selector is explicit persisted runtime state (default 0), so the
selector-2 Bronze Mixer path can be exercised without inventing a consumed
circuit item; its complete player GUI remains deferred. The runtime join also
corrects 11 provisional D080 family bindings where no EU catalog consumer
exists: HU for Smelter/Drying/SteamCracking and RU for Centrifuge. Outer
schema-1 basic shells used a generic emitted-heat placeholder even for non-HU
machines; that mismatched energy is dropped on migration instead of being
silently converted into KU/EU/RU.

T113 audits UI reuse at the end of the first vertical slice. `CrusherScreen` and
`ToolCraftingTableScreen` are the two reviewed modern container screens; the
former presents process progress and energy, while the latter presents a
variable source/storage slot grid. That comparison proves no shared GT6 widget
contract beyond Minecraft's container-screen lifecycle, so there is currently
no shared machine-screen superclass or widget library. The Bronze Steam Engine
still has no invented menu. `verifyMachineUiExtractionGate` fails `check` when
the reviewed screen inventory changes, forcing another comparison of layout,
progress, tank and energy needs before any reusable contract is extracted.
B00 reconciles that original audit with the already-merged G08 `BumbliaryScreen` and `BumblelyzerScreen`: four real screens and their existing menu bindings are checked. This inventory repair preserves G08 and does not introduce a shared widget contract.
B04 Ender Garbage Bin (2026-10-12) adds the fifth reviewed screen and its exact menu binding. The source nine-slot trash inventory has no progress, tank or energy widget; this additional real screen still proves no shared GT6 widget contract. The strict inventory and registration checks retain all four earlier screens.

B04 composed reconciliation (2026-10-16) reviews eight screen classes, including Filter, Mechanical Safe and USB/HDD Switch alongside the prior inventory. Fixed safe slots and USB/HDD media layouts add no shared progress/tank/energy widget contract. The exact inventory gate and both USB/HDD menu registrations remain enforced; see UI_COMPONENT_AUDIT.md for the per-screen comparison. Historical stage counts above are not the current combined count.

B02 basic-processing reconciliation (2026-10-29) adds the ninth real screen,
BasicProcessingScreen, and its exact menu registration to the strict gate.
One generic view wraps the existing 24-item/15-fluid runtime with native menu
synchronization; no new processing, persistence, packet or shared-widget layer
is introduced. Progress/energy overlap with CrusherScreen is limited to small
stateless drawing operations, while slot groups, fluid tooltips and catalog
energy/phase/selector telemetry differ. The per-screen comparison is recorded
in UI_COMPONENT_AUDIT.md; graphical-client acceptance is reported separately.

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
localized names and generated data-pack tags. See `docs/architecture/FLUID_CATALOG.md`.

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
transfer remains unimplemented. See `docs/archive/slices/FLUID_RECIPES.md`.

T051 adds the first real consumer as a server-ticked
`gt6modern:bronze_steam_engine`. Its pure-core `BronzeSteamEngine` owns the
steam tank, exact conversion accounting, stored KU and versioned semantic
snapshot. The BlockEntity exposes a steam-only `IFluidHandler` on its rear
face, invokes conversion only on the logical server and persists the core
snapshot. KU packet transfer remains outside this task and is attached in
T053. See `docs/archive/slices/STEAM_SLICE.md` for the inspected constants and staging
differences.

Do not prematurely collapse all GT6 power concepts into generic Forge Energy.

T052 fixes the near-term vocabulary and invariants in `docs/architecture/ENERGY_MODEL.md`.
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

T127D completes the native base-family boundary. `CompleteEnergyCatalog`
loads generated definitions for EU, RU, KU and HU without converting between
them. `PacketEnergyBuffer` accepts only whole family-qualified packets,
preserves the last physical sign and persists schema-1 semantic state;
overvoltage/overspeed is reported explicitly for the owning world machine to
handle. `EnergyConductor` applies a medium's exact packet-size ceiling,
per-tick packet bandwidth and per-segment signed loss. NeoForge exposes this
contract through `Gt6EnergyHandler`; the earlier KU capability remains a
compatibility facade over the same native packet semantics. Optional FE/Flux
translation is intentionally outside the base API and belongs to Phase 13.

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

T080 establishes the structural layer in `core.transport`. A
`TransportNodeId` combines a namespaced dimension identity with integer block
coordinates. `TransportEdge` is a canonical undirected physical connection,
and every connected component is exposed as an immutable, sorted snapshot
whose stable identity is its smallest node. Adding an edge merges only its two
components. Removing an edge or node traverses only its former component to
decide whether it split; unrelated networks are never scanned.

Capacity, transfer family, sided direction and flow do not belong to this
structural layer. T081 will bind topology mutations to world/chunk lifecycle,
and T082-T084 will add concrete transport policy. See
`docs/architecture/TRANSPORT_GRAPH.md` and D036.

T081 supplies that lifecycle boundary in `neoforge.transport`. Only server-side
BlockEntities implementing `TransportNodeHost` are eligible. Place and local
neighbour events reconcile at most the changed position plus its six adjacent
positions. Chunk load consumes the chunk's existing BlockEntity map on the
following level tick, as required by NeoForge's chunk-load deadlock warning;
chunk unload removes nodes through a per-chunk index. Level unload discards the
entire per-dimension runtime graph, so subsequent world/chunk loads rebuild it
without persisted transient topology or a full-world scan. See D037.

T082 introduces the first concrete family without coupling topology to fluid
storage. `TransportType` gives the medium Bronze pipe a stable material-specific
identity, while `TransportFamilyId` represents the legacy common
`PIPE_FLUID` connector contract. The platform BlockEntity implements
`TypedTransportNodeHost`, so reciprocal family equality connects adjacent fluid
pipes on all six sides. It deliberately has no tank, tick transfer, endpoint
capability or connected model yet; those are T083 and T085 responsibilities.
See `docs/archive/slices/BRONZE_FLUID_PIPE.md` and D038.

T083 adds the bounded flow layer. A pure `FluidPipeFlow` planner snapshots the
source and eligible destinations, computes legacy-style pressure equalization,
and emits a conservation-checked immutable plan. The medium Bronze pipe owns a
schema-versioned 900 mB single-fluid tank and caps every physical connection at
450 mB per server tick. NeoForge discovers only six adjacent capabilities,
executes every planned move through simulate/execute/rollback transactions and
marks the incoming side to prevent immediate reversal. Pipe targets are handled
before external tanks, using deterministic direction order. See D039.

T084 adds one additional family only: the medium Brass pneumatic item pipe.
`ItemPipeRouting` performs deterministic weighted shortest-path selection over
the already cached component snapshot, using the legacy 32768 normal-pipe step
cost and excluding capacity-saturated nodes. The NeoForge pipe owns one saved
item slot and routes at most one stack movement per second directly from the
entry buffer to an inventory adjacent to a reachable pipe. Exact path nodes are
charged once, and simulate/execute/rollback prevents item loss or duplication.
Every lookup stays within the known component plus six sides of candidate output
pipes. See `docs/archive/slices/BRASS_ITEM_PIPE.md` and D040.

T085 keeps transport rendering resource-driven. Both starter pipes expose six
server-owned Boolean connection properties. Generated multipart blockstates
always render an 8/16 centre and conditionally add one 8/16 arm per connected
face; the cached voxel shape uses the same 64 masks. Same-family BlockEntities
and real sided endpoint capabilities drive the visible state, while the graph
and BlockEntities remain the transport authority. The Bronze Steam Engine's
physical ports remain visible while stopped. No block-entity renderer, client
gameplay tick, copied legacy art or whole-network render scan is introduced.
See D041.

Phase 9 starts with a Minecraft-free side-attachment boundary. T090 models six
stable named faces, one validated attachment per face, separate behavior
configuration and semantic state, revisioned install/remove/interaction, and
explicit connector/item/fluid interception hooks. Behaviors live behind a
deterministic namespaced registry and expose only the visual-state projection
that a later platform adapter is allowed to synchronize. No legacy numeric
cover ID, enum ordinal, NBT tag, packet or renderer enters `core`. See
`docs/archive/slices/SIDE_ATTACHMENTS.md` and D042.

T091 gives the boundary two different versioned representations. Complete
schema-1 persistence contains identity, configuration and semantic state for
occupied stable sides. The client update representation contains only identity
plus the behavior-declared visual projection and a monotonic source revision;
it rejects stale or same-revision-conflicting updates. The NeoForge
`SideAttachmentComponent` converts these values to strict NBT and owns the
dirty callback, but remains host-agnostic until T092 embeds it in a real
BlockEntity. See D043.

T092 embeds that component in both starter pipe BlockEntities and selects the
legacy constant Redstone Emitter as the first real behavior. Its exact 0–15
face-grid controls and weak/strong output configuration remain pure core;
Minecraft directions, clicks, stateless cover item, redstone notification,
BlockEntity save/update tags and generated face-panel models remain in
NeoForge. The server owns all mutations. BlockEntity visual data drives a
client-only 2/16 panel renderer and matching dynamic selection/collision shape,
while update tags contain only identity and the declared signal visual. Cover
presence deliberately does not enter BlockState: combining six cover bits with
six connection bits would inflate each pipe from 64 to 4096 registered states.
See D044.

T093 extends the attachment boundary with resource-aware item/fluid permission
queries while keeping registry identities in pure Java. The Item Filter and
Fluid Filter share validated whitelist/blacklist semantics and keep their
private configured target out of the client visual projection. NeoForge maps
`ItemStack` and `FluidStack` to stable registry IDs at the last possible
boundary; sided capabilities and active pipe output both consult the same
behavior before moving anything. Rejected resources remain in their source.
The Item Filter also prevents a through-pipe topology connection on its face,
matching the legacy connector interception rule. See D045.

T094 adds one pure host-context value instead of coupling cover behavior to a
pipe implementation. Each pipe resolves directional redstone through its six
installed behaviors; the Cover Controller may set the shared stopped flag,
and the normal/inverted Shutter consumes that flag through the existing
connection/item/fluid policy boundary. Existing filters also preserve their
legacy stopped check. The flag has a versioned persistent sub-envelope and an
independently revisioned minimal client projection, while every state change
recomputes only local connection faces. See D046.

T127D scales both boundaries from representative slices to the complete
loader-expanded catalog. Pure core owns 1,096 immutable transport definitions
and a `NativeTransportRuntime` with per-tick reservations, transactional
item/fluid reservation limits, resolved pipe temperature/proof checks, EU/RU
conductors and redstone state.
NeoForge registers one stable Block/BlockItem/BlockEntity for every definition;
the BlockEntity owns versioned state, local six-face connection properties,
the native capability and the existing side-attachment component. No catalog
load performs a world scan or rebuilds whole networks per tick.

The same task expands the cover registry to 83 definitions representing all 51
concrete legacy Cover classes and 77 item-backed variants. Exact scale,
detector, controller, selector, pump/conveyor/retriever, pressure, logistics,
redstone and passive/decorative roles are selected by immutable catalog data.
Host requirements fail closed, and the five already specialized covers retain
their richer implementations. Minecraft interaction, NBT, capabilities and
generated placeholder models remain in `neoforge`; all formulas, cadence and
action selection remain in `core`. See D073.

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
keeps all 40 registered items classified and will fail if a future custom
component registration has no matching item-owned declaration. See
`docs/architecture/ITEM_STATE.md`.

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
`docs/architecture/NETWORKING.md`.

T073 verifies that this authority boundary also survives adversarial lifecycle
ordering. Rapid Engine controls cannot change resources, menus never own the
Crusher's machine slots or progress, blocked completion survives chunk-style
save/reload and commits once, disconnected payload senders fail validation,
and two live menus serialize their moves against one server inventory. See
`docs/architecture/MULTIPLAYER_HARDENING.md`.

## 13. Data-driven content

Phase 10 begins from a pure-core world-generation semantic boundary. An
`OreVeinDefinition` owns signed height, relative weight, density, horizontal
size, spawn distance, indicator-rock intent, four material roles and stable
dimension/biome selectors. It never owns Minecraft blocks, registries, random
sources, chunks or placed features. `OreVeinCatalog` validates duplicate IDs
and weighted intervals. T101 adds pure `OreVeinRegion`,
`OreVeinPlacementPlanner` and `OreVeinPlacement` types so region identity,
signed layer attempts and current-chunk clipping remain testable without the
game.

The `neoforge` layer registers `gt6modern:large_ore_vein`, decodes a stable
catalog ID plus tunable grid spacing, snapshots modern dimension keys,
dimension-type tags, biome keys and biome tags, and maps approved host rocks to
blocks. All materials resolve only to host-aware GT6 Modern-owned normal or
deepslate ore identities after the host matches the corresponding ore-
replaceable tag; missing variants fail closed and never fall back to vanilla
ores. T101 registers no configured/placed instance. T103/D057 now supplies the
first active catalog and the complete normal/deepslate Copper, Iron, Gold and
Tin families. Its atomic data layer removes the eight vanilla Overworld
Copper/Iron/Gold placed features, cleans only Minecraft's separate
OreVeinifier Copper/Iron states during `raw_generation`, and schedules GT6
placement after vanilla decoration. Vanilla registrations and Nether Gold
generation remain intact. The cleanup runs before structures and later modded
features, so it does not globally erase compatible block IDs.

T102 adds a measurement boundary without making world generation active.
`core.worldgen.audit` owns bounded coordinates, order-independent observations,
signed Y buckets, stable vein identities, SHA-256 and baseline/replacement
invariants. The NeoForge `worldgen.audit` package is an opt-in dedicated-server
adapter that first synchronously generates the complete bounded chunk set and
only then scans final block state. It writes JSON/CSV plus per-chunk timing
evidence and tracks the two raw-metal blocks produced by vanilla noise veins
as well as ore IDs. No listener is registered unless the dedicated audit
environment explicitly supplies a mode. Vanilla baselines retain their
recorded bounded drift policy. Historical T103 runs fixed Minecraft's background generation thread count and
passed their recorded D057 gate. B01 replacement audits now declare
`features-halo1-xz-v1`: ascending X then Z FEATURES preparation over a one-chunk
expanded halo, followed by FULL requests and final sampling. The schedule is
hashed with configuration, and preparation contributes to total/max generation
timing. Exact positions, buckets and identities must match under that fixed
seed/configuration/schedule; this is not arbitrary exploration-order invariance
and changes no production generation rule. The approved seed is `602214076000`,
Overworld/Nether chunks 64..76, End -6..6 (an explicitly new accepted window).

B01 keeps the drop selector and canonical crushing/provider resolution in pure
core; NeoForge materializes loot, endpoint recipes and lifecycle adapters. The
drill passes Y relative to the dimension minimum into its legacy five-block gate,
rejects uninitialized floors and synchronizes cached floor BE block state before
initializing the winning material. Controller acquisition uses modern
`gt6modern:circuit6/7/8` tags: tier 6 directly includes technological item 30306
and nests higher-tier tags. Pinned `MultiItemTechnological.java:700–705`
registers native circuits T1–T6 (30301–30306), not native T7–T9 identities.
The existing tier 7/8 tags have no native providers; their acquisition requires
a real, source-justified provider or a separately approved design decision,
not an assumed B02 obligation to manufacture nonexistent native IDs.
The same boundary leaves Robot Arm T7–T9 acquisition open while preserving all
ten runtime profiles and the current native-circuit recipe tiers 0–6. The restored general ingredient codec does
not automatically translate a literal legacy `gt:circuit`; the food
`legacy_oredict` converter is separate. No runtime namespace change follows from
the lost candidate's earlier naming choice. Spring visuals are a derived blockstate cache
of existing persisted fluid identity (seven variants plus uninitialized), not a
second authoritative identity. Their tinted modern backing plus existing CC0
overlay is an intentional rendering adaptation. The approved standalone
Prospector uses fixed iron-head/wood-handle layers. See the [B01 report](../archive/reports/B01-WORLD-RESOURCES-ACCEPTANCE-2026-10-08.md)
for reconstructed-tree evidence and the still-open real-client gate.

The D098 custom-slot follow-up keeps user-authored worldgen configuration in
the same pure-core boundary. `CustomWorldgenSlotConfig` generates and parses a
strict schema-1 TSV surface into the existing bedrock, small-ore and large-vein
definition types. A clean-install template has no data rows and therefore no
custom definitions. Explicit rows are bounded, validated against runtime-known
material IDs and an explicit per-family placeable-carrier capability manifest,
sorted by stable definition ID and rejected on duplicate identity. Without a
carrier manifest, non-empty input fails closed. This is a model-ready surface,
not a runtime adapter: NeoForge file loading, carrier-manifest construction,
feature registration/application and built-in worldgen mutation remain absent.

Signed Y is intentional: modern Overworld depth extends below zero, so the
legacy `WorldgenOresLarge` clamp to Y >= 0 is not part of the semantic model.
Numeric legacy dimension IDs are likewise excluded. See
`docs/architecture/WORLDGEN_MODEL.md` and D048/D054/D056/D057.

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

T110 applies that policy to the starter material catalog. A presentation-only
mapping assigns Iron to `METALLIC`, Copper/Tin/Bronze to `COPPER`, and Gold to
`SHINY`; the authoritative RGBA value stays in the pure-core `Material`. The
datagen provider combines exact reviewed GT6 masks with constant model colors:
29 non-ore items use NeoForge item layers, and eight normal/deepslate ore models
combine a vanilla host cube with a colored GT6 ore-mask cube. The overlay item
layer is intentionally uncolored, matching the useful two-pass legacy result.

There is no runtime icon registry, `IIcon` port, custom item renderer,
BlockEntity renderer or client color-handler registration for material forms.
Unknown material/form mappings fail during generation rather than silently
selecting a placeholder. See `docs/assets/STATIC_MATERIAL_TEXTURES.md` and D058.

T111 applies the same resource-first rule to machines. `facing` remains the
physical side contract and `machine_state` is a small client-visible projection
of server truth; combining them in the normal blockstate definition gives each
starter machine 12 valid states without a render packet or a second persisted
machine state. The Crusher projects `ProcessingPhase` directly. The Engine
projects its stopped flag and whether the current server tick offered a KU
packet, with stopped taking precedence. The BlockEntity changes the property
only on a transition and uses the normal block update path to synchronize it.

`MachineStateModelProvider` generates three layered models per machine. The
Crusher uses the legacy Bronze-colored six-face base plus idle, active or
running overlay directories; the modern explicit `OUTPUT_BLOCKED` meaning is an
intentional reinterpretation of the third legacy surface. The Engine uses its
legacy front/back/side layers and a small static front status insert: dark gray
for stopped, the legacy low-energy blue for ready and legacy green for
KU-offered. The item models choose idle/ready. There is still no BlockEntity
renderer, custom model loader, per-tick custom network traffic or client-owned
state. See `docs/assets/MACHINE_VISUALS.md` and D059.

The resource-pack animation metadata already shipped with the Crusher's two
state overlays remains data driven. T112's necessity audit therefore leaves the
Crusher without a BlockEntity renderer.

The Steam Engine's 32 stored-energy colors are the one necessary dynamic case.
Representing them as ordinary states would multiply the existing four facings
and three semantic states into 384 model variants and would rebuild the block's
render state whenever stored KU crossed a band. `SteamEngineVisualBands` instead
maps the authoritative 0..24,000 KU range to the exact pinned 32-color palette.
The server sends only the bounded 0..31 band through the standard BlockEntity
update tag, only when the band changes. Both initial chunk tags and NeoForge's
live `loadAdditional` packet path apply the same validation; no gameplay state
is accepted from the client.

`BronzeSteamEngineDynamicRenderer` draws only a 6×6 front energy core from the
exact `colored/engine` and `overlay/engine` resources. The generated model keeps
the static `engine_hull`, facing, and stopped/ready/running frame, so resource
packs still own all non-dynamic geometry. There is no custom payload, client
tick, per-frame state mutation, custom model loader, or moving geometry.

The pinned Engine updates and synchronizes `mPiston`, but its active
`setBlockBounds2`/`getTexture2` render path never reads that phase. It is used by
the machine logic to determine KU sign. T112 therefore does not animate the
piston: doing so would invent visible legacy behavior rather than preserve it.
See `docs/assets/MACHINE_VISUALS.md` and D060.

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

See `docs/architecture/LOCALIZATION.md`.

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

### B03 actual axle transport candidate (2026-10-18)

`CatalogAxleRuntime` supplies only ROTATIONAL_AXLE entries with a physical
straight RU route through current loaded owners. Core state owns the source's
spin-up/accepted-power/overload and previous-host-tick accounting. Configured
connections persist independently of automatic transport discovery; existing
six-face geometry projects them. Real consumers are the existing dedicated
converters, rotational pumps and actual BasicProcessing runtimes. Generic
energy shells and relay forwarding stay outside this finite stage. The optional
raw axle reading does not itself wire a sensor or advance accounting. Source
preparation is not verified runtime delivery; see the B03 axle candidate report.

### B03 steam-turbine host boundary

`core.machine.SteamTurbine` owns the source tank threshold, deferred two-pass
conversion, capacitor/waste rules, signed rotation, mode and modulo200
condensate counter. NeoForge's dedicated `SteamTurbineBlockEntity` owns real
sided fluid admission, the current-owner lifetime gate, cover policies,
front-neighbour RU emission, ordered water discharge, paid tool callbacks and
versioned save adaptation. Its block exposes six-valued facing and the
existing D145 idle/active property; existing models/textures are reused.
Registration selects exactly the fifteen turbine rows, including old generic
outer-ID factory migration. The axle's only new dispatch is a turbine-specific
front-producer predicate for configuration; its routing and consumer list are
unchanged. Supplied part fixtures do not establish B02 survival acquisition.

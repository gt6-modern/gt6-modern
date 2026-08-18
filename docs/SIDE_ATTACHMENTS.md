# Side attachments

Phase 9 treats a cover as one semantic attachment installed on one of six
physical faces. The model is deliberately independent of Minecraft and
NeoForge so connection, transfer and interaction rules can be tested without a
loaded world.

## T090 semantic boundary

- `AttachmentSide` owns the stable serialized names `down`, `up`, `north`,
  `south`, `west` and `east`; enum ordinals are never persistent identity.
- `AttachmentId` wraps a namespaced identifier for one behavior.
- `SideAttachment` separates immutable behavior configuration from mutable
  semantic state. Both use canonical, immutable named fields until repeated
  real covers justify stronger shared value types.
- `SideAttachmentSet` owns at most one attachment on each face and advances a
  revision only for actual installation, removal or handled state changes.
- `AttachmentRegistry` validates every installed identity and rejects unknown
  or duplicate behaviors.
- `AttachmentBehavior` provides interaction, access-policy and visual-state
  projection hooks. The access policy distinguishes connector, item input,
  item output, fluid input and fluid output interception instead of reducing
  every cover to one generic enabled flag.

Interactions use a normalized 16×16 face grid and stable optional tool IDs.
They return a new validated attachment value; ignored interactions cannot
silently mutate state. Player identity, `ItemStack`, `Direction`, NBT, packets
and render objects remain outside `core`.

T090 does not yet persist or synchronize attachments and does not register a
player-obtainable cover. T091 owns those adapters, and T092 selects the first
real legacy behavior only after the boundary is tested.

## T091 persistence and synchronization

Complete saved state uses schema 1 and stores only occupied stable side names.
Every entry contains the namespaced behavior ID plus its full configuration and
semantic state. Unknown behavior IDs, duplicate sides, missing groups, wrong
field types and future schemas fail closed before replacing live state. The
attachment-set revision is deliberately transient and restarts from loaded
semantic truth.

Client updates use a separate schema-1 visual projection. An update contains
only side, behavior ID and the fields explicitly returned by
`AttachmentBehavior.visualState`; private configuration and server-only state
never enter that tag. Source revisions reject stale updates and conflicting
payloads for the same revision. `SideAttachmentComponent` owns this NeoForge
NBT boundary and invokes its BlockEntity dirty callback only after an actual
server-side mutation. T092 will embed the component in the first real host and
wire normal BlockEntity update packets to this already tested projection.

## T092 first real cover: Redstone Emitter

`gt6modern:redstone_emitter_cover` preserves the legacy constant emitter's
0–15 output. Clicking the installed face uses the legacy-oriented 16×16 grid:
the upper-left and upper-right regions decrement/increment with wraparound,
and the four lower regions toggle bits 8, 4, 2 and 1. Weak output is always the
selected value. The output-mode configuration decides whether direct/strong
output is also emitted.

Both starter pipe BlockEntities own a `SideAttachmentComponent`. Their full
schema-1 save includes cover identity, `strong` configuration and `signal`
state. Their normal update tag contains only identity and the declared visual
`signal`, protected by the T091 revision rules. Placement, removal and edits
are server-authoritative; the host updates neighbours for redstone. The client
renderer and dynamic collision/selection shape read the six-side visual
projection directly from the BlockEntity. Cover presence is intentionally not
encoded in BlockState, avoiding a 64×64 connection/cover state explosion.

Until the GT6 tool system exists, vanilla Shears deliberately adapt the legacy
Cutter action. Sneak-right-click with an empty hand removes the cover and
returns its stateless item. D047 replaces the former built-in placeholders with
the pinned GT6 repository's exact CC0 item icon, common base, underlay and all
16 signal-dependent surface textures. The synchronized semantic projection
continues to select the visible signal without adding BlockState variants.

## T093 resource filter cover batch

`gt6modern:item_filter_cover` and `gt6modern:fluid_filter_cover` preserve the
legacy empty-filter, whitelist and blacklist truth table. An empty whitelist
rejects every resource; an empty blacklist accepts every resource. A configured
whitelist accepts only the matching registry identity, while a configured
blacklist rejects only that identity. Item insert/extract and fluid fill/drain
use distinct resource-aware behavior hooks, so unrelated capability families
remain available. Rejection is checked before the transactional move and never
consumes the source.

The configured item or fluid ID is complete server state and is persisted in
the existing schema-1 attachment configuration. Only `mode` is projected to
the client because the renderer needs whitelist/blacklist styling,
not the private matching target. The two stateless cover items therefore need
no Data Component. Current placement is limited to the real Brass Item Pipe or
Bronze Fluid Pipe host respectively. An Item Filter cannot be installed between
two item pipes, and its occupied face prevents a later through-pipe connection.

Right-clicking an installed filter with an item or filled fluid container sets
the matching registry identity. Until GT6 tools exist, empty hand toggles the
mode and vanilla Shears clear the target; sneak-empty-hand still removes the
cover. Item matching deliberately ignores modern Data Components, retaining
the legacy promise that the filter is not NBT-sensitive. Because 1.21 no longer
uses item metadata for subtypes, the legacy exact-meta/wildcard toggle is not
represented in this batch. Generated item models and dynamic panels reference
the pinned GT6 repository's exact CC0 Item Filter and Fluid Filter item icons
plus their normal/inverted surface textures.

## T094 Cover Controller and Shutter batch

`gt6modern:cover_controller` derives one host-wide `stopped` flag from the
redstone signal entering its own face. Its default `input_on` mode stops covers
while the input is off and lets them work while the input is on; `input_off`
preserves the exact inverse legacy truth table. Controllers are evaluated in
stable `down`, `up`, `north`, `south`, `west`, `east` order, so the last
controller remains authoritative just as the legacy pre-tick loop was.

The host flag is saved in its own versioned sub-envelope and synchronized with
an independent monotonic revision. It is context for attachment behavior, not
a second pipe or transport state: a controller alone does not stop the pipe.
Existing Item/Fluid Filters reject matching resource movement while stopped,
matching their legacy `mStopped` checks.

`gt6modern:shutter_cover` is the actual gate. A normal Shutter blocks topology,
item insertion/extraction and fluid fill/drain while stopped; an inverted
Shutter blocks the same operations while running. Both active pipe output and
sided capabilities consult the same host-aware behavior before moving a
resource. A stopped-state transition refreshes only the six local connection
faces and sends the normal BlockEntity visual update.

Until the GT6 Screwdriver exists, empty hand toggles each mode and
sneak-empty-hand removes the cover. The legacy controller's cross-face click
and tool proxy is intentionally deferred; every current cover remains directly
accessible on its own face. D047 uses the exact CC0 Cover Controller and Shutter
item icons plus the controller base/circuit and Shutter normal/inverted surface
textures from the pinned GT6 repository.

## T127D complete catalog and runtime roles

The complete pinned cover surface is no longer represented by only the first
five items. Deterministic generation expands 51 concrete legacy Cover classes
and their parameterized registrations into 83 attachment definitions, 77 of
which are backed by already cataloged standalone items. The families are:

- boolean and proportional sensors;
- controllers, selectors and displays;
- item/fluid filters, shutters and pressure gates;
- pumps, drains, vents, conveyors, robot arms and retrievers;
- redstone, crafting, logistics and passive/decorative attachments.

`CatalogAttachmentRuntime` gives every definition an explicit action, signal,
mode and cadence instead of falling through to a generic no-op. It preserves
the legacy 0–15 proportional endpoints, controller predicates, once-per-second
phases, configured in/out direction and parameterized mover limits.
`CatalogAttachmentBehavior` keeps interaction state and access policy in pure
core. Host requirements distinguish fluid, item, item-pipe, redstone-wire,
logistics, running-state, switchable-mode and energy-capacitor contracts and
fail closed on incompatible hosts.

NeoForge loads the full registry, maps item-backed definitions through the
complete standalone item catalog and installs them server-authoritatively on
catalog transport BlockEntities. The original Redstone Emitter, two Filters,
Cover Controller and Shutter retain their specialized behaviors and exact
audited art. Generic catalog attachments use parameterized bilingual feedback
and temporary resource-driven presentation until T127H. Machine-specific
metrics and effects are supplied by the actual machine hosts in T127E; their
absence is not hidden as completed machine behavior.

## Legacy reference

The pinned reference uses `CoverData` as six parallel ID/meta/value/visual/NBT
arrays and dispatches `ICover` hooks for connection, item, fluid, redstone,
ticks and interactions. The modern model preserves the six-side ownership and
behavior hooks, but replaces numeric item IDs, array positions and mutable
parallel arrays with stable namespaced identities and immutable values. See
D042-D046, D073 and `docs/LEGACY_MAPPING.md`.

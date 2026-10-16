# B04 — Drain 1020 finite runtime source candidate

## Task

Same ACTIVE B04 storage/transport/control package, finite `CoverDrain` 1020
consumer. This is a source-only stage, not complete B04 or current-main evidence.

Base: reviewed PressureValve `9b43d5072bb52c6a84d3f1f89986a666a71cc4e3`,
tree `5377eaa9f5714d29fa9ef54f66a327ebf509e83f`. The independent candidate imports
only the seven Drain prep paths from mixed `2c174619`; no mixed Valve import.
The final Vent/Valve parents and their real evidence must be merged normally
before serial execution. The base precedes Vent's later independent fixture
correction: keep generic item 1029 when merging those final parents, plus all
three exact Vent/Valve/Drain policy expectations.

## Changed

- Exactly the two real pipe families: BronzeFluidPipe and all existing catalog
  FLUID_PIPE channels. No machine/basic-processing/1202/relay/general handler.
- Natural pre-work after controller refresh uses signed global server phases:
  rain `%100==10`, world and entity `%20==5`. Neighbor callbacks only mark pending
  work; a stopped owner retains pending work until resumed. No callback reenters
  source deletion. Loaded owner, exact cover and opaque state are checked again
  by each owned credit operation.
- Rain follows actual weather, biome downfall and base temperature >=0.2,
  unobstructed opposing/top faces, precipitation exposure and horizontal support.
  Slab/stair front cells use exposure above themselves. Quantity is legacy
  `max(1,downfall*10000)` truncated to long, doubled in thunder.
- Only bare vanilla water/lava source blocks offer 1000 mB, with horizontal/up
  ordinary-liquid gravity. Flowing and waterlogged blocks are not consumed.
  River/frozen-river source water in mapped `[seaLevel-15, seaLevel]` offers
  16000 water without removing the source. Real existing `riverwater` produces
  vanilla water, `sea_water` produces itself and `water_dirty` produces itself,
  each 16000 with first-positive partial acceptance and no block depletion.
- Actual top `stepOn` dispatch accepts exact Squid, Slime and MagmaCube classes,
  producing real `squidink` 1, `slime` max(1,size), and `blaze` max(1,size).
  Entity callbacks neither kill nor mutate the mob. Subclasses/GlowSquid do not
  acquire fictional supported-fluid mappings.
- Exact 1020 suppresses generic pseudo-drain actions and free configuration.
  Existing shape/current-owner/permission and paid crowbar work10000 handling is
  retained. The catalog kind remains WORLD_FLUID and six-side ALLOW_ALL defaults
  remain intact. ProgressScale's unrelated generic inversion fixture uses actual
  still-generic CoverRedstoneConductorIN item1029.
- Original three opaque 16x16 RGBA CC0 assets are copied byte-for-byte, renderer
  uses the existing thin-panel orientation, dual-language source has six
  truthful finite tooltips and one host-denial message. Original120 asset lock
  entries remain and the three sorted additions make exact123. No datagen.

## Owned credit and source commit

Independent static review rejected the original `2340ff9f` source checkpoint:
its eager credit could leak into a first malformed-Valve opaque snapshot, its
setChanged callback could read a second unloaded chunk, and source removal
omitted shape propagation. That checkpoint is historical and has no execution
PASS. The subsequent `1fdca8f0` static review cleared those original paths but
found a further lily BLOCK_DESTROY listener/occlusion propagation gap. This
revision additionally restricts that event branch as described below; neither
checkpoint has runtime execution evidence.

Debit rollback is not reused as credit rollback. The component tank's separate,
mutually exclusive credit session holds a pending FluidStack, while the live
tank's full identity/components and long quantity remain unchanged. Ordinary
reads, saves and first opaque snapshot capture therefore see committed contents
only. `fill` and uncommitted `close` invoke no callback and alter no live quantity.
Commit rechecks owner/cover/channel, original quantity/identity, policy and room,
then writes once without `changed.run`. The owning pipe sets only its current
loaded chunk's unsaved bit. Catalog `receivedFrom` changes only after successful
commit. Ordinary fill/debit behavior is unchanged. No public drain or search for
some other fluid is used to undo pending input.

Side then the same owner's null/ANY remain independent attempts. Environmental
input stops at first positive acceptance; consumable source input requires all
1000 mB in one path. Bronze retains capacity900 and its existing weaker fluid
policy, so it cannot remove an ordinary1000 source but accepts partial renewable
inputs. Rejected/full/short credits never accumulate across paths.

### Finite native notification contract

Source deletion is intentionally restricted to the complete known mod set
`minecraft`, `neoforge`, `gt6modern`. This is an explicit reviewed-environment
boundary, not a reflective proof of FluidInteractionRegistry contents. The fixed
NeoForge21.1.230 source has only its two official lava interactions; the reviewed
GT6 source adds no interaction. Extra mods can add hidden registry callbacks and
global NeighborNotify listeners even for a plain stone neighbor, so source
deletion is refused with the original source intact in any extra-mod environment.
Rain, infinite mapped river, GT surface water and supported entity collection do
not delete blocks and remain available under their finite host/admission rules.

Before reservation/deletion, the finite synchronous notification closure is read
without loading any chunk. Exact permitted stable neighbor blocks are AIR,
CAVE_AIR, VOID_AIR, STONE, COBBLESTONE, DIRT, BEDROCK, OBSIDIAN, GLASS,
REDSTONE_BLOCK, SOUL_SOIL and BLUE_ICE. Namespace, solidity or an arbitrary mod's
claim of stability is never used as proof. The current pipe is the only allowed
pipe; its own six connection/shape-read neighbors must also be in the closure.

A single LILY_PAD directly above the consumed water source is supported only
under an additional event precondition. The source's complete neighbor/shape
notifications invalidate its support, the real vanilla destruction/drop path
runs, and that lily's entire six-neighbor callback/shape closure is checked.
Lily destruction also posts the real BLOCK_DESTROY GameEvent. Its exact current
notificationRadius determines the same X/Y/Z section envelope used by
GameEventDispatcher.post (not a guessed larger neighbor radius). Every X/Z chunk
in that envelope must already be present via getChunkNow. Every actual listener
registry in its dispatched Y sections must be empty. Any registration, including
a calibrated sensor, ordinary sensor, Warden, unrelated listener or stale entry,
conservatively refuses collection before credit/source mutation. This avoids
both listener occlusion rays through a missing intermediate chunk and calibrated
sensor redstone reads beyond the event envelope without suppressing the event.

The public getListenerRegistry accessor can allocate an empty registry inside
an already loaded chunk; it does not instantiate block entities or load chunks.
The emptiness check invokes neither listener position sources nor handlers and
does not infer registration from the current block-entity map. Production Drain
collection is natural pre-work, never a nested GameEvent callback; neighbor
updates only flag subsequent pre-work. The event condition is rechecked by the
same NotificationPlan.current guard before and after quiet source replacement.
Normal empty-registry lily removal retains its real drop, shape changes and
GameEvent. Nonempty/stale listener environments remain explicitly unsupported. No other unsupported shape-dependent
block or second propagation pipe is silently skipped. Known vanilla WATER/LAVA
neighbors are permitted only when their official synchronous callbacks cannot
change blocks: all lava interaction read positions must be loaded, no remaining
water may trigger obsidian/cobblestone, and no soul-soil/blue-ice combination may
trigger basalt. The source lava itself is checked as well because an aborted
quiet removal would invoke its onPlace during restoration. Scheduled vanilla
fluid ticks retain normal semantics; this does not promise compatibility with
unknown callbacks or unrestricted synchronous propagation.

The loaded-state snapshot is revalidated before reservation, before quiet AIR
replacement, and immediately afterward. Only then is pending credit committed
silently. Since this commit has no external callback, the verified world closure
cannot change between this revalidation and `markAndNotifyBlock` with normal
UPDATE_ALL flags, which dispatches the original native neighbor and direct/
indirect shape semantics, including lily drops. This replaces the old incomplete
manual neighborChanged loop. On a precommit refusal/change, pending credit is
discarded and still-AIR is restored to the original source; failure to restore
is surfaced, not swallowed or reported as a successful rollback. Postcommit
notification exceptions are not disguised as failed uncommitted transactions:
the consumed source and committed fluid stay consistent.

Unsupported blocks, additional pipes, possible block-changing liquid
interactions, missing loaded reads or extra mods conservatively refuse source
collection before deletion. This is a disclosed finite implementation boundary,
not general world-drain parity. Existing Valve/Retriever opaque guards remain.

## Legacy references

Pinned read-only `GregTech6/gregtech6` commit
`3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `src/main/java/gregapi/cover/covers/CoverDrain.java`: placement, `onTickPre`,
  `onWalkOver`, rain100/10, world/entity20/5, quantities/gravity and surface water.
- `src/main/java/gregapi/util/WD.java:infiniteWater`: river/lake biome membership
  and waterLevel-15 through waterLevel; mapped modern vanilla river/frozen_river.
- `src/main/java/gregapi/data/FL.java`: first-positive fill and single-path fillAll.
- `src/main/java/gregtech/items/MultiItemTechnological.java`: exact1020 identity.
- Original `textures/blocks/machines/covers/drain/{front,back,sides}.png` and
  `LICENSE.assets`: provenance and SHA256 retained in the asset table.

Core keeps timing/quantity/gravity semantics; NeoForge owns actual block,
weather/biome, mob, host channels, transactions, rendering and persistence.

## Behavior preserved

Global signed modulo phases; source-side then ANY; first positive partial versus
full-single-path source acceptance; ordinary liquid gravity; renewable special
water; exact supported entity classes; stopped-controller gating; paid removal;
original identity/components/channel rollback and no forced chunk loads by the
Drain lookup path. Ordinary pipe transfer remains after Drain pre-work.

## Intentional differences

Finite mapping only: vanilla river/frozen_river and modern sea-level anchoring
replace the larger legacy river/lake biome-name set. Rain uses the host biome's base climate and the loaded exposure column's
MOTION_BLOCKING height plus dimension skylight. The front biome's modern snow
or altitude-adjusted temperature is not an extra gate. Optional BlockMetaType
mappings are not invented. Source deletion additionally uses the finite known
mod-environment and notification closure above; unsupported environments retain
the source rather than suppressing required native callbacks. Source edits use a known-source owned transaction instead of
trusting an arbitrary IFluidBlock fill/drain pairing. New generic host or
cross-mod transactional guarantees are not claimed. No legacy raw-NBT migration
or material restriction change; existing versioned host persistence is retained.

## Validation

Authored unit/core/native/lifecycle/original-world three-process restart tests
are **NOT_RUN**. Compile, JVM, Gradle, full test/build, datagen, native processes
and independent TCP are **NOT_RUN**. Vent owns the sole execution JVM. No old
PASS result is inherited under this candidate's source hashes. No remote push,
PR publication or merge was performed in this source window.

Static work only: legacy/source comparison, bounded path/diff inspection,
`git diff --check`, source asset byte/hash/provenance checks. The three native
files now contain 12 natural world, 10 lifecycle and 3 manual original-world
process A/B/C methods: 25 authored, all NOT_RUN. Six lifecycle methods are
explicit adapter/preventive contracts: owned-session behavior, first opaque
snapshot with pending credit, actual FULL-only conductor boundary, FULL-only lava
helper boundary, and two FULL-only lily GameEvent boundaries. These four
FULL-only cases first evict physical chunks and selectively reload only the
needed endpoint/event-envelope chunks; they explicitly assert no natural
ticking and are not relabelled as natural-tick evidence. The new event cases
use real registered sensor block entities after physical reload: an ordinary
sensor whose potential ray crosses a missing intermediate chunk, and a
calibrated sensor at the event-envelope edge whose back-signal position lies
in an absent outer chunk. They assert preventive guard/helper refusal, source,
lily, owner/listener NBT and balance unchanged, and continued chunk absence.
They never invoke the dangerous listener/ray/back-signal methods. The normal
natural lily test now explicitly tickets the actual event-derived envelope and
checks every dispatched registry empty before observing genuine destruction. Other lifecycle methods cover real paid interactions,
codec packet/initial-tag projections and real physical eviction/reload. The
packet test exercises actual producer/getUpdatePacket and codec/onDataPacket,
plus initial getUpdateTag/handleUpdateTag and visual stale/replayed state; it
does not claim every arbitrary malicious server packet is an authenticated
visual-only message. Additional world cases cover native lily shape/drop,
unknown-neighbor/second-pipe refusal and real high-altitude TAIGA front SNOW
with source-qualified host base climate.
Manual client visual acceptance was not observed.

## Documentation updated

This report, the seven-path source-prep report continuation, and Drain-only
ASSET_PROVENANCE appendix. No writes to LEGACY_MAPPING, DECISIONS or PARITY_MATRIX
are authorized in this source-only window; final evidence appendices are later.

## Risks / TODO

- XP/Mob/Sewage, blue/pink/compatibility slime fluids lack real supported providers.
- GT quanta depletion, arbitrary IFluidBlock/gas world branches, optional biome
  and BlockMetaType mappings, and hosts outside these two pipe families stay OPEN.
- Full acquisition and natural recipe parts stay OPEN; provider unregistered.
- Lily removal near any registered GameEvent listener is conservatively OPEN,
  even if that listener would ignore BLOCK_DESTROY; the finite guard requires
  the entire event-derived loaded envelope and empty actual registries.
- Native authored coverage does not yet force a synchronous known-source deletion
  failure, every entity refusal combination, or the full dry/cold/stair/slab rain
  matrix. The altitude/front-SNOW regression is authored; a distinct horizontal
  cross-biome regression is not claimed.
  Credit failure/owner-loss/component rollback is authored in unit/adapter tests;
  it is not evidence of those missing natural-world scenarios. Signed negative
  phase edges are in pure profile tests, not an artificially wrapped native clock.
- All authored execution gates await actual final-parent merge and sole-JVM handoff.

## Next task

Continue this same B04 package through independent static review and authorized
serial validation of the integrated parent tree. Do not start another package.

# B04 — PressureValve2000 finite runtime candidate

## Task
B04 storage, transport and control; finite PressureValve2000 runtime, not whole-package completion.

Scope authorization: coordination main `9d4fa56a4d18bd1c450b5d8cf03063691183a9d3`,
CLAIMS blob `a12ecd539bfd69ec0ecda78dcd46d2d86e7c1d68`, 38 exact paths.
Private candidate starts with normal merge `d3fb8a7069b472a9dd791cee2a16ef1b25457ccf`
of Vent `b308f1f8d6ea73f99b5d8e80bb608c8b8f1513d5` and Retriever
`9c38b10dd7d468c416f98057cfffc8f3c546c895`. Only the seven Valve prep files
from `2c1746194ff9f3406c4166bae61a8a8ed19bfd67` are imported; no Drain prep files.
Later final-parent fixes must be integrated normally, never overwritten by this candidate.

## Changed
- Pure exact2000 identity/placement/timing/thermal profile and deliberately unregistered recipe provider.
- Only BronzeFluidPipe and one-channel Catalog FLUID_PIPE own Valve runtime. Four/nine channels,
  nonpipes, and adjacent fluid-pipe placement/connection are rejected.
- Natural server post-work after controller refresh and ordinary pipe work, loaded-instance age>2,
  not stopped. Each installed Valve disconnects its face before checking exact long amount==capacity.
- Valve-only original-channel exclusive TransferSession, typed component-preserving debit and exact
  outstanding rollback. Long storage and capacity are independent of the int-clamped public snapshots.
  Exhaust drains all pieces or restores already debited pieces; sound/thermal effects follow success.
- Presence-aware destination lookup on already-loaded chunks: supported actual tank first; unavailable,
  any unknown block entity, and block-only/unsupported fluid capability cannot become no-tank exhaust.
  Existing tank refusal never falls through. No-tank noncollision exhaust recognizes only catalog GAS.
- Versioned `pressure_valve_disconnect` inside the complete existing pipe payload, exact int
  `schema_version=1` and `mask=0..63`, no extra keys. It records only Valve-created disconnections,
  survives paid cover removal, and permits paid wrench10000 on exact Valve or historical-mask faces.
  Other faces are not converted into a general manual-connection system.
- Missing new field defaults to0 only during a complete old pipe-payload load. Partial root/visual
  updates do not clear it. Future/wrong-type/extra-key fields are copied and saved verbatim; unreadable
  state denies relevant ticks, cached and new fluid IO, owned sources, interactions, normal harvest,
  drops, explosion removal and entity destruction. A valid complete load recovers the state.
- Exact Valve core interaction has no generic direction/inversion mode and no RELEASE_PRESSURE
  synthetic action. Generic connection policy allows the actual host's precise finite face gates.
  Paid crowbar10000 returns one cover; other tools retain host handling, including the finite wrench.
- Source geometry separates full covered-host selection from collision: original host plus the
  six-oriented4x4x8 Valve cuboid. Client geometry reads synchronized visual identity. The two source
  textures, renderer and translation source are part of the same scoped candidate.

No recipe registration, generated resources, global fluid registry/capability framework, flow accounting,
thermal-wall tracking, received-from semantics, removal flush, or shared three-ledger edits are included.
The owned adapter uses the original exclusive session for rollback, including a stale-owner transition;
it never fills a replacement owner or chooses a new channel as compensation.

## Legacy references
All references use GregTech6/gregtech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`.
- `gregapi/cover/covers/CoverPressureValve.java:44–63`: placement, neighbor prohibition, post-tick,
  local age/stopped gates, disconnect-before-full, tank priority, no-tank gas exhaust, sound, AABB and temperature.
- Same class bounds/textures/nonopaque methods: six oriented4x4x8 bounds and front/holder side art.
- `gregapi/cover/covers/AbstractCoverAttachment.java:34–42`: ordinary interactions/tools forward to host.
- `gregapi/cover/covers/AbstractCoverDefault.java:88`: inherited collision uses cover bounds.
- `gregapi/tileentity/base/TileEntityBase06Covers.java:139–157,284–306,450–474`: crowbar10000,
  removal does not reconnect, holder axis-face filtering, cover collision delegation.
- `gregapi/tileentity/connectors/TileEntityBase09Connector.java:50–61,70–78,111–174`: independent
  persistent connections, paid host-wrench toggling, cover interception and reciprocal disconnect.
- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:480–511,530`: actual sided IO requires
  connection; the host facing tool is wrench.
- `gregapi/tileentity/connectors/TileEntityBase10ConnectorRendered.java:218–238` and
  `gregapi/tileentity/base/TileEntityBase01Root.java:834–835`: covered host selects full cube, while
  actual collisions use host/covers separately.
- `gregapi/util/UT.java:2868–2879,2983–3010`: exact heat/frost protections and multiplier2/cap10.
- `gregapi/GT_API.java:536`: native no-TFC damage multiplier becomes1; initial CS80 is not the runtime value.
- `gregapi/damage/DamageSourceHeat.java` / `DamageSourceFrost.java`: plain named heat/frost sources.
- Source recipe/paid-tool references remain in the source-preparation report.

## Behavior preserved
Full-only exact long checks; real server/local-age/post order and stop control; saved independent
disconnection and explicit paid reconnect; no adjacent-pipe shortcut; rejecting tank is still a tank;
component identity and original-session rollback; no chunk-loading lookup; actual fluid-derived heat/frost,
range[-2,+3], mult2/cap10, alive living entities and existing ToolThermalProtection source exemptions;
source cuboid collision versus selection, source asset origin, and exact2000 paid recovery.

## Intentional differences and finite boundaries
- The modern platform uses vanilla hotFloor/freeze damage sources rather than legacy plain heat/frost.
  Their damage tags, death messages and vanilla damage handling may differ. This is not exact damage-type
  parity; source numeric magnitude and explicit source immunity predicates are preserved independently.
- Unknown external fluid gas/temperature and unknown/relayed handler ownership are unsupported.
  Unknown block entities conservatively remain present/unsupported, even if a particular external object
  would have no legacy tank. It is never silently classified as permission to delete fluid.
- Explicit exhausted gas is removed from the owned tank; no global GarbageGT accounting subsystem is added.
- Forced world-edit replacement is outside unreadable-state recovery guarantees. Existing broader pipe
  persistence behavior is not rewritten as a general quarantine framework.
- The finite manual-connection tail belongs only to exact Valve or retained Valve-disconnected faces.
  All-host/full pipe connection modernization remains outside this stage.
- Crafting inputs are actual Brass forms and real paid tools, but the provider remains unregistered and
  natural upstream Brass/tool manufacture remains OPEN. No source recipe test proves survival acquisition.

## Validation
At authoring checkpoint: source-only. `git diff --check` has no whitespace diagnostics.
All compile, JUnit, Gradle test/build, native/world/lifecycle/ABC, official generation and client execution
are **NOT_RUN**. Vent holds the sole JVM; no cached result is relabeled as this candidate's execution.
Authored tests cover long/int-clamp distinction, typed debit/rollback, short/refusing/before-commit-failing
receivers, versioned mask retention/recovery, finite catalog host enumeration, exact generic-action suppression,
geometry, genuine natural native ticks, thermal equipment/entities, paid player operations, physical unload,
and a manual three-process persisted-world restart route. Exact test inventory is frozen only after all
scoped authoring completes. Real client observation and independent TCP are not claimed.

## Documentation updated
This runtime report, imported source-prep report, and only the two asset provenance entries.
`LEGACY_MAPPING.md`, `DECISIONS.md`, and `PARITY_MATRIX.md` await a separately registered final appendix.

## Risks / TODO
Source must pass independent static review before serial runtime validation. Integrate final Retriever and
Vent fixes as true parents. Official language generation/registration and natural acquisition are not in this
window. Native tests do not yet claim direct sound-packet observation or >int real-world pipe capacity; the
long-owned transaction is covered by focused authored tests, not an executed native assertion.

## Next task
Validate and review this existing B04 Valve stage when the root transfers JVM ownership; do not begin Drain.

## Independent source review correction (still NOT_RUN)

The first frozen source candidate `2b014942` received two independent read-only reviews.
Three concrete findings are corrected inside the existing38-path window:
1. The original fixed0/1 hit-coordinate guard wrongly rejected real inset-pipe selection hits before
   cover installation and after final removal. The guard now clips a short normal segment across the
   reported point against the current actual outline and matches the hit face/position. Native actions
   use real shape rays across all six inset faces, the covered full cube, and historical-face wrenching.
2. A block state declaring a BE but lacking a currently loaded BE is UNAVAILABLE before any capability
   lookup. A missing sign BE can no longer turn a full pipe into permission to exhaust gas.
3. Recovery of an opaque Valve mask now stages the complete owner (pipe, paid covers and engine data)
   on a detached unregistered owner before any live application. Initial future/bad mask packages retain
   whole incoming raw snapshots, even when other fields cannot be decoded. Rejected complete or partial
   recovery keeps that prior entire snapshot and IO closure. Partial initial incoming packages overlay
   the owner and pipe envelopes, retaining absent pipe fields; each supplied field is copied whole,
   including the raw mask and unknown fields. Missing new-mask default0
   remains distinct from a present empty malformed mask. Only a faithful complete supported recovery
   clears the opaque record; unknown/nonfaithful owner, pipe, cover or engine fields remain preserved.

The additional whole-owner protection is local to these two finite Valve hosts and is activated only by
an opaque Valve-mask package. Existing unrelated normal load paths and Retriever's independent opaque
branch retain their behavior. The established read-only engine validation/clear-projection helpers are
reused without modifying that framework. Valid legacy nonopaque loads remain on their existing path;
opaque recovery conservatively requires a faithful supported complete serialization.

Tests also strengthen exact destination quantity and source conservation and real neighbor reverse flow
across persisted disconnect, cover removal and paid reconnect. Native inventory is now20 authored methods:
10 World +7 Lifecycle +3 manual A/B/C. All execution remains NOT_RUN pending root's serial handoff.


## Second state-review correction (still NOT_RUN)

Review of `ec70f718` found two additional opaque-recovery defects. Initial partial bad-mask input
previously replaced the entire pipe envelope, losing unsupplied tank data in the saved raw snapshot.
The Valve-only retention helper now overlays owner and pipe envelopes separately: absent pipe fields
retain their prior complete values, while every supplied field (including an unknown compound or mask)
is copied as a complete uninterpreted Tag. Complete malformed packages still retain their exact input.

A detached stage also cannot detect an original live tank's held exclusive transfer session. Recovery
now acquires and immediately releases a zero-debit session probe on the live original tank before any
engine projection is cleared. Existing `openTransfer` rejects a held session before consulting the
false drain predicate. An empty probe changes no fluid quantity, components or change callback; it
never closes somebody else's session. Both finite hosts refuse recovery while a session is held,
retain the prior raw package and engine projection, and preserve that original session's typed rollback.
After the caller closes its session, a complete validated recovery can proceed. Unrelated normal load
semantics and the shared tank implementation are unchanged.

Two additional focused tests author exact partial-retention and zero-debit session-precondition coverage.
Lifecycle native coverage also checks both hosts' initial partial quarantine and held-session recovery.
Execution remains NOT_RUN; no JVM, Gradle, generation or remote publication was performed here.

The engine's final `loadWithComponents` still projects its input components after `loadAdditional`
returns; opaque save uses the existing empty-live-component strategy to keep the whole raw component
Tag authoritative. Tests distinguish that existing projection boundary from live persistent-data and
attachment application. This correction does not alter the engine's final component-loading semantics.

Current authored inventory: 28 focused methods (including the geometry method), plus22 native methods
(10 World, 9 Lifecycle, 3 manual A/B/C); all remain NOT_RUN.

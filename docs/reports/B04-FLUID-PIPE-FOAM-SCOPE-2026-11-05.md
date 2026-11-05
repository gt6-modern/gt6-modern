# B04 catalog fluid-pipe construction foam — proposed functional stage

Status: scope proposal only; no product implementation or acceptance pass.
Owner: GPTdot, delegated B04 contributor. Base: `c66ee4c06` (main, #592).
Scope branch: `agent/dot/b04-fluid-pipe-foam-scope-20261105`.
Proposed product branch: `agent/dot/b04-fluid-pipe-foam-20261105`.

## Result and boundaries

Make construction-foam sprays usable on the existing catalog FLUID_PIPE lane:
actual acquisition and consumption, 16 colors, ordinary/owned variants,
wet-to-dry lifecycle, removal, visible state, permissions, versioned world and
item persistence, and fluid conservation. This is a functional stage of B04,
not a new package and not B04 completion. Other transport lanes and arbitrary
world-block foam placement are outside this stage.

Dry foam suppresses direct pipe contact damage only. Existing gas/acid/plasma
leakage and overtemperature destruction remain active. Full-diameter pipes
must reject spraying without consumption; do not infer support from catalog
membership. Of the 280 catalog definitions, 160 have 4/6/8/12-pixel diameter;
the 120 huge/quadruple/nonuple definitions have full diameter and reject foam.
Wet foam does not suppress contact damage.

## Verified fixed legacy contract

Reference commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `gregapi/tileentity/connectors/TileEntityBase10ConnectorRendered.java`:
  `applyFoam` (159–165) requires diameter < 1, unfoamed and server side;
  records paint/color and optional owner. `dryFoam` (169–173) accepts wet foam.
  `removeFoam` (177–182) requires dry foam and interaction permission, then
  clears foam, ownership and paint. `allowInteraction` (154–156) enforces
  ownership only after drying. `onTick2` (96–103) requires 100 loaded ticks
  and random 1/5900 hardening. `writeToNBT2`, `writeItemNBT2`, `onPlaced`
  preserve foam/color/owned state, but item placement assigns the new owner.
  Rendering/collision/surface methods distinguish wet and hardened foam:
  dry collision is a full block, wet collision retains the pipe. Foam blocks
  fire spread/flammability, and explosion resistance uses the greater of
  the underlying connector and the appropriate wet/dry foam block. These
  surface rules do not suppress fluid leakage or internal overtemperature.
- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:460`:
  contact damage is guarded by `!mFoamDried`; this is not a leak-proof flag.
- `gregtech/items/behaviors/Behavior_Spray_Foam.java`,
  `Behavior_Spray_Foam_Hardener.java`, `Behavior_Spray_Foam_Remover.java`:
  server/edit authority, single-stack use, full/used/empty transitions,
  ten internal units per connector operation and 2560 internal-unit capacity;
  creative use does not consume. Failed applications must not create fluid,
  foam or useful spray capacity. Do not copy legacy partial-charge underflow.
- `gregtech/items/MultiItemRandomTools.java:235–292`: empty can 999;
  colored full/used pairs 1100–1131 and owned pairs 1132–1163;
  removal 1196/1197 and hardener 1198/1199. Empty can crafting uses curved
  tin plate/redstone and tools. Canner recipes fill colored/owned foam,
  acid remover and sand/silica hardener. Resolve material-unit fluid amounts
  against the pinned fluid definitions before implementing; no guessed recipe.

## Dependencies and concurrent work

Main has catalog fluid storage/flow, contact, removal recovery, gas/acid/plasma
leaks and thermal destruction; #558/#562 and later leak stages are inherited.
Existing standalone spray IDs are registered as generic items; no active spray
behavior was found. Existing mixer/early-machine foam-fluid recipes are reused.
No local uncommitted files or additional worktrees were present at inspection.
Remote B04 branches and open PRs were inspected; no foam implementation PR was
found. Remote branches are retained, not deleted or treated as writable.

B03 boiler work is owned by the coordinator's other branch. Shared-file handoff
is still pending: this proposal does not claim that B03 unpublished changes
have been inspected. Before product writes, coordinator must confirm the
specific Gt6Items/Gt6DataComponents/Gt6Client/data/recipe entry hunks below.
PR #568 at `1c5e589f398367307fb68c113c9b74d1086739b8` changes 3394 files, including generated
transport geometry, its visual manifest, Gt6DataGenerators,
StarterBlockStateProvider, StarterItemModelProvider, TransportShellAssetsProvider
and their tests. GitHub file-list APIs truncate before the Java paths; local
three-dot git diff was used to inspect the full set. The exact shared source
intersection in this proposal is Gt6DataGenerators; adding a foam crafting
provider must preserve its TransportShellAssetsProvider wiring. Foam presentation will wrap the
existing models, without rewriting #568's generated bare-pipe geometry or
manifest. Other open work (#520/#561 and deferred #537) remains untouched.

## Proposed exact source paths

Existing shared files are limited to the named foam hooks; no whole-file
ownership or unrelated refactor is granted. Source root abbreviations below
are literal: C=`core/src/main/java/org/gt6modern/core`,
N=`neoforge/src/main/java/org/gt6modern/neoforge`.

- C/transport/ConstructionFoamState.java (new pure lifecycle/permission state)
- C/recipe/rule/ConstructionFoamSprayRecipes.java (new exact acquisition definitions)
- N/item/ConstructionFoamSprayItem.java (new real server interaction)
- N/item/ConstructionFoamSprayState.java (new exact profiles/versioned charge adapter)
- N/transport/CatalogFluidPipeFoam.java (new lifecycle/persistence adapter)
- N/transport/CatalogTransportBlockEntity.java (foam ownership, save/load, item components, sync and tick hooks)
- N/transport/CatalogTransportBlock.java (foam geometry, permissions, placement and harvesting hooks)
- N/transport/CatalogTransportBlockItem.java (foam item presentation/placement)
- N/transport/CatalogFluidPipeRuntime.java (direct-contact guard only)
- N/attachment/SideAttachmentInteractions.java (owned dry foam permission before cover mutation)
- N/registration/Gt6Items.java (existing exact spray-ID item factory)
- N/registration/Gt6DataComponents.java (versioned foam and charge components)
- N/recipe/FormingRecipeBootstrap.java (foam recipe domain registration only)
- N/recipe/ConstructionFoamSprayRecipeAdapter.java (new native ingredient/output adapter)
- N/data/ConstructionFoamSprayRecipeProvider.java (new empty-can crafting provider)
- N/data/Gt6DataGenerators.java (that provider registration only)
- N/data/StarterLanguageProvider.java (foam state/charge text only)
- N/client/ConstructionFoamModels.java (new existing-model wrapper and tints)
- N/client/Gt6Client.java (foam model/tint hooks only)

Tests: corresponding classes in core/src/test/java and neoforge/src/test/java
at the same package with Test suffix; new native classes
N/transport/B04FluidPipeFoamGameTests.java and
N/transport/B04FluidPipeFoamLifecycleGameTests.java.
Documentation: this report, CLAIMS, LEGACY_MAPPING, PARITY_MATRIX, DECISIONS
(only actual intentional differences), topics/ASSET_PROVENANCE (only if a
verified existing foam texture is reused), and
reports/B04-FLUID-PIPE-FOAM-STAGE-2026-11-05.md.

Generated output is not an open write wildcard: once the provider and locale
outputs are known, enumerate exact generated paths in a reviewed amendment
before retaining those changes. Any necessary additional path or asset likewise
requires a coordinated scope amendment, not silent expansion.

## Acceptance required before product merge

- Core transition/ownership/color tests; reject diameter 16 and unsupported lane.
- Actual single-count spray use, partial/full/empty save/reload, final use,
  creative nonconsumption, denied/edit/client/stacked paths and repeat failure.
- Acquisition from actual curved-tin/redstone/tool and canner inputs; correct
  acid/foam/sand amounts and empty-can consumption, no generic alias guesses.
- Wet contact damages; dry contact does not; dry leakage and overtemperature
  still execute. All applicable single/quad/nonuple stored fluid remains
  unchanged by spraying/drying/removal and conserved by existing removal flow.
- Owned wet interaction remains open; dry unauthorized cover/remove/break denied;
  owner succeeds; dropped coated item retains color/state and placement binds
  new owner. Preserve legitimate transport automation and server authority.
- Versioned block/item serialization, reload and physical chunk restore;
  unsupported/corrupt data must not mint charges or delete stored pipe fluids.
- Distinct visible wet/dry/color/owned states and item rendering; correct
  wet/dry collision, surface fire and explosion-resistance behavior; dedicated
  server has no client class linkage. Verify source shape semantics.
- Required ./gradlew test and ./gradlew build, focused native GameTests,
  double datagen zero diff where generated files change, test-method reachability.
- Latest-head independent Codex review, resolved findings, necessary CI,
  no conflicts, and scope merged/synchronized before implementation.

No product write is authorized by this draft before independent scope review,
merge, synchronization and shared-file coordination. No tests were run for
this documentation-only proposal; no behavioral completion is claimed.

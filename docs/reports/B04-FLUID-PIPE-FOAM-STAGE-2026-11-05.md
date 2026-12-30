# B04 fluid-pipe construction foam: local source checkpoint

Checkpoint: 2026-11-06 UTC. Owner: GPTdot. Base main
`2aed791b9a93ac03e7b5c51c050425cd7d3e887d`, after approved scope #593/#595.
Working branch: `agent/dot/b04-fluid-pipe-foam-local-20261106`.

**ACTIVE / NOT VALIDATED.** This is a source candidate, not a merged stage or
B04 completion. No Gradle, NeoForge compilation, JUnit, native GameTest,
datagen or client run is claimed. Those checks await the coordinator's
explicit local-toolchain permission. Existing cloud work was not recovered
into this checkout; this candidate was implemented against verified main.

## Changed

The catalog FLUID_PIPE lane now has a separate versioned coating state.
The 160 definitions below full diameter can accept wet construction foam;
120 full-diameter definitions reject it. Other transport lanes remain bare.
All 16 source colors, ordinary/owned variants, hardener and dry-only remover
use existing exact item identities. There are 68 full/used spray identities.

A successful operation costs ten of 2,560 internal units. Insufficient,
stacked, denied and failed operations do not consume or synthesize capacity.
Creative operations retain the original item. The final paid operation
returns existing empty can 999. Used-can charge is a versioned CustomData
sub-envelope, preserving unrelated components and rejecting malformed charge.

Ownership is open while wet and enforced when dry. Dry owned foam protects
player break/harvest and cover mutations; automation retains its existing
fluid policy. Coated drops/pick items preserve color/wet/dry/owned flags, omit
the previous UUID, and bind to the next player on actual item placement.
Dry item placement validates final full-cube entity obstruction before payment.

Wet collision remains the pipe, with the source full-cube visual shell.
Dry foam has full collision, face support and opacity, and uses hardened art.
Coating changes refresh model/light state; support changes notify neighboring
shapes so unsupported vanilla blocks update immediately. Both forms suppress
surface fire spread and use the greater of the pipe and matching foam block's
explosion resistance. Dry coating suppresses direct fluid contact damage only;
gas, acid, plasma leakage and internal overtemperature remain in their existing
runtime path. No stored fluid is part of the foam envelope.

Natural hardening retains the source loaded-host age threshold of 100 ticks
and one-in-5,900 roll. The platform owns randomness; core owns transitions.
The timer resets on a fresh loaded host and is not a coating-age save field.

Acquisition uses an exact nonmirrored `Rf/Cs` empty-can recipe with curved tin,
redstone and file/saw wear. The canner domain contains 78 recipes: 32 colored
and owned variants at 25,600 mB; two acids at 16,000 mB; hardener from sand7
or supported silica dust63/block_dust7. Each uses one empty can, 256 ticks and
16 EU/t. Native registration reuses the existing generic recipe adapter.

Models wrap existing eligible pipe models without editing bare-pipe generated
geometry. Four texture states use the source palette. The two newly imported
owned textures match the exact approved hashes. No global component,
registration identity, generic recipe bridge or transport lane was added.

## Legacy references

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregapi/tileentity/connectors/TileEntityBase10ConnectorRendered.java`:
  `applyFoam`, `dryFoam`, `removeFoam`, `onTick2`, `allowInteraction`,
  `writeToNBT2`, `writeItemNBT2`, `onPlaced`, render/collision/surface methods.
- `gregapi/tileentity/base/TileEntityBase03TicksAndSync.java`:
  `allowInteraction` permits an unset owner or an exact actor UUID.
- `gregapi/tileentity/base/TileEntityBase01Root.java`:
  ownership-gated relative block hardness.
- `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java`:
  direct-contact dried guard and independently retained hazard branches.
- `gregtech/items/behaviors/Behavior_Spray_Foam.java`,
  `Behavior_Spray_Foam_Hardener.java`, `Behavior_Spray_Foam_Remover.java`:
  single-stack/server/edit restrictions, ten-unit connector costs and full,
  used, empty transitions.
- `gregtech/items/MultiItemRandomTools.java:240,255,263,280–291`;
  `gregtech/loaders/a/Loader_Fluids.java:124–125`;
  `gregapi/oredict/OreDictMaterial.java:1294–1310`:
  exact source crafting, 100 mB dyed-foam stack times256 and acid16U.
- `gregtech/blocks/BlockCFoam.java`, `BlockCFoamFresh.java` and
  `gregapi/data/CS.java` source colors.

## Intentional differences

Do not reproduce the legacy connector partial-charge underflow or conversion
on an unsuccessful spray. A payable whole ten-unit operation is required,
then the item is replaced only after the target accepts it. This is required
by the approved stage's no-free-capacity and failed-application constraints.
CustomData schema1 replaces legacy raw item tags; unknown coating payloads
are retained separately and block coating edits rather than erasing fluids.
These items intentionally target only the approved catalog fluid-pipe lane,
not arbitrary world placement or other transport families.

## Validation

Completed on the assistant's current computer, without downloads or Gradle:

- Installed JDK compiler module compiled all **594 core production sources**.
- Temporary Java harness executed **641 actual foam-state assertions** across
  all colors, four diameters, ordinary/owned, timer, permission, removal and
  placement rebinding. This is not JUnit evidence.
- A separate temporary actual-recipe-matcher harness exercised all **78**
  canner definitions, including paid consumption, absent empty can, short
  fluid and wrong-fluid rejection. This is not native machine execution.
- Installed JDK AST parser accepted all **25 changed/new Java sources**.
  This parses syntax only, not NeoForge method signatures or types.
  The first attempt with `--release 21` was invalid because the current
  runtime lacks release metadata; `--source 21` parsing succeeded.
- `git diff --check` passed.
- Owned PNG SHA-256 matches approved #595; each is16×16, fresh has transparency
  and hardened is opaque.
- Independent read-only source review found dry-item placement obstruction
  and missing neighbor support updates. Both were repaired with focused
  native tests. Independent correction re-review found both resolved at static level;
  runtime validation remains pending.

**NOT_RUN:** `./gradlew test`, `./gradlew build`, NeoForge compilation/JUnit,
all newly authored native tests, actual datagen and second-run zero diff,
client/model observation, latest-published-head Codex review and required CI.
A successful syntax parse or pure core compile does not replace any of these.

## Test reachability

Authored tests below are **not executed** unless explicitly identified above.

- `ConstructionFoamState`: constructor/accessors, `apply`, `dry`, `remove`,
  `allows` in `ConstructionFoamStateTest.allColorsAndSupportedDiametersPreserveWetDryAndRemovalContract`;
  `tick`, `placedBy`, null ownership in
  `naturalDryingUsesLoadedHostAgeAndPlacementRebindsOwnership`;
  constructor rejection in `invalidSnapshotsAreRejected`.
- `ConstructionFoamSprayRecipes.all`:
  `ConstructionFoamSprayRecipesTest.allColorsUseExactFluidVolumesAndFullCanIdentities`,
  `acidsAndEveryAvailableSilicaFormPreserveSourceAmounts`,
  `realMatcherConsumesInputsAndRejectsMissingCanShortFluidAndWrongFluid`.
- `ConstructionFoamSprayState.profile`/`id`:
  `ConstructionFoamSprayStateTest.exactSixtyEightIdentitiesAndSourcePalette`;
  `remaining`/`afterUse`:
  `everyFullCanHas256PaidTransitionsAndNoUsefulEmptyCharge`,
  `malformedAndShortChargesNeverMintCapacityOrUnderflow`.
- `ConstructionFoamSprayItem.onItemUseFirst`, registration factory in
  `Gt6Items`: `B04FluidPipeFoamGameTests.allCatalogDiametersUseRealSpraysWithoutChangingAnyFluidChannel`,
  `stackedDeniedPartialFinalAndCreativeUsesKeepExactCharge` and
  `ownedWetDryCoverAndHarvestPermissionsAndItemRebinding`.
  `appendHoverText`: `ConstructionFoamSprayItemTest.remainingUsesAndSingleStackRestrictionStayClientTranslatable`.
- `CatalogFluidPipeFoam`: `state`, `readable`, `allows`, `load`, `save`,
  `writeItem`, `itemState`, `validItem`, `encode`, `decode` in
  `CatalogFluidPipeFoamTest.worldAndItemEnvelopesRoundTripWithoutChangingFluidComponents`,
  `unsupportedFoamIsRetainedWhileAllStoredFluidRemainsReadable`,
  `invalidTypesVersionsAndFlagsFailWithoutSynthesizingCoating`.
  `apply`/`dry`/`remove`/`place` in the native payment/permission tests above.
  Platform `tick`: prepared native
  `B04FluidPipeFoamLifecycleGameTests.controlledHardeningTicksRespectAgeRandomBoundAndDuplicateTime`
  and `naturalHostTicksAgeBarePipeBeforeControlledHardening`; detached guard in
  `CatalogFluidPipeFoamTest.detachedHostTicksCannotDrawRandomnessOrHardenCoating`.
  These remain NOT_RUN and distinguish controlled pulses from actual world ticks.
- Changed `CatalogTransportBlock` shape/collision, permissions, drops/pick,
  placement, support, and `CatalogTransportBlockItem.place`/`canPlace`:
  native `ownedWetDryCoverAndHarvestPermissionsAndItemRebinding`,
  `driedItemRejectsFullCubeEntityOverlapBeforeConsumingThenPlaces`,
  `removingDryFoamImmediatelyUpdatesVanillaFaceSupport`.
  Fire/explosion/light hooks are directly asserted in the owner/permission test.
  Item tooltip: `CatalogFluidPipeFoamTest.coatedItemTooltipUsesLazyStateAndOwnerKeys`.
  Existing unrelated block APIs were not changed or retested at this checkpoint.
- Changed `CatalogTransportBlockEntity.foam`/save/load:
  `CatalogFluidPipeFoamTest.worldAndItemEnvelopesRoundTripWithoutChangingFluidComponents`;
  native `B04FluidPipeFoamLifecycleGameTests.physicalChunkReloadPreservesDryOwnerColorFluidAndPartialCan`,
  `malformedFoamKeepsOpaqueEnvelopeAndAllFluidAcrossFreshOwnerReload`.
  Update packets and client-side refresh hooks have no executed network test.
  Existing unrelated public transport APIs were not changed or audited here.
- `CatalogFluidPipeRuntime.entityInside`: native
  `wetContactStillDamagesAndDryBlocksOnlyContact`.
  Existing hazard path regression:
  `driedFoamStillLeaksGasAndOvertemperatureDestroysPipe`,
  `dryFoamDoesNotSuppressAcidOrPlasmaLeakEffects`.
  Unchanged runtime APIs retain their earlier tests, not a new current pass.
- `SideAttachmentInteractions.useItemOn`/`useWithoutItem`: item path in
  `ownedWetDryCoverAndHarvestPermissionsAndItemRebinding`; empty-hand path
  still needs a direct assertion. Existing unrelated attachment APIs unchanged.
- `ConstructionFoamModels.install`, color registration and model wrapper,
  `Gt6Client.bootstrap`:
  `ConstructionFoamModelsTest.sourcePaletteAndFourTextures`,
  `cubeFacesHaveOutwardWindingAndFullBounds`,
  `wetPreservesBareMeshDryReplacesItAndInventoryDoesNotDoubleDrawFaces`,
  `actualClientBakingEventWrapsOnlySupportedFluidPipes`,
  `realColorEventsAndSerializedItemPassesMatchWorldSnapshot`.
- `ConstructionFoamSprayRecipeProvider`:
  `ConstructionFoamSprayRecipeProviderTest.actualCraftingConsumesTinAndRedstoneAndDamagesTools`,
  `exactSourceShapeAndOnlyReviewedOutputAreGenerated`.
  `FormingRecipeBootstrap` domain and `Gt6DataGenerators` provider wiring:
  native `paidEmptyCanAndNaturalCannerTicksProduceUsableFoam` depends on their
  real output/bootstrap. Full datagen double-run evidence is still required.

## Documentation and output coordination

At source checkpoint `617373c3`, B03 owned the shared-document/translation
window and those files were untouched. The subsequent explicit coordinator
and B03 handoff allowed the bounded source additions recorded below. Generated
output must still come from the official provider, not a hand-authored merge.

Approved new textures, unmodified non-logo CC0 copies from pinned
`src/main/resources/assets/gregtech/textures/blocks/iconsets/`:

- `CFOAM_FRESH_OWNED.png` →
  `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/cfoam_fresh_owned.png`;
  SHA-256 `b2602133c08f6bfb8525f2aa637016bd990d3cafd530b639b2d2c13d304444ea`.
- `CFOAM_HARDENED_OWNED.png` →
  `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/cfoam_hardened_owned.png`;
  SHA-256 `f03a8e92f3ccb7e42af1a391dc2ded009fb3ac6003bb4dc1f7af6bb9329d84db`.

## Duplication

No structural clone is introduced. Existing generic recipe, transport and
model wrappers are reused. No new production class exceeds800lines. The
already-large shared transport/attachment classes receive only scoped hooks.
No new persistence/network framework or global component is added.

## Risks / TODO

Integrate both translation branches in order, obtain the permitted local
toolchain, and run all required checks
against the final source. Client-side denial/update-packet execution still
needs validation. Do not mark
this candidate Ready or merge based on core/syntax evidence. No whole-B04,
MP01, full-suite native or independent multiplayer completion is implied.

## Next task

Finish this approved B04 stage's acceptance. Do not begin another B04 stage.


## Translation handoff and deterministic hardening preparation — 2026-11-06

This follows immutable source checkpoint `617373c3`. The coordinator and B03
explicitly handed off the shared files. B04 adds exactly five bilingual keys
at the start of `StarterTranslations.catalog`, with one matching `%s` argument
for remaining uses and none for the four state/restriction lines:

- `tooltip.gt6modern.foam_spray.uses`
- `tooltip.gt6modern.foam_spray.single`
- `tooltip.gt6modern.foam.wet`
- `tooltip.gt6modern.foam.dry`
- `tooltip.gt6modern.foam.owned`

`StarterTranslationsTest.foamTooltipsHaveExactlyFiveBilingualKeysAndMatchingArguments`
checks the exact key set, both languages and formatted remaining-use value.
This authored JUnit test has not run. A local static check confirmed all five
source definitions and matching placeholders.

Integration order is **B03 boiler translation hunk first, B04 foam hunk second,
then one coordinated official generation on the combined source**. A temporary
copy of the original translation file accepted B03's two
`message.gt6modern.boiler_family.status` lines followed by B04's five lines
with `git apply --check` and `git apply`; both exact boiler strings and all
five foam keys were retained. This is a real patch-compatibility check, not
catalog execution, official datagen or a merge into main. Do not replace the
whole translation file with either branch's copy.

B04 appended D191, its legacy/parity candidate mapping and the exact two-texture
provenance, then returned the shared append window to B03. Preserve both sets
of append-only sections when integrating. B04 does not alter CLAIMS or mark
any package complete.

For deterministic hardening coverage, `CatalogFluidPipeFoam.tick()` still uses
the actual host's game time and random source. A package-private clock and
`IntUnaryOperator` overload permits bounded tests without mutating world time
or global RNG, following the existing fluid-pipe runtime convention:

- `controlledHardeningTicksRespectAgeRandomBoundAndDuplicateTime` drives a
  single host synchronously with explicitly synthetic times. It checks no
  draw before100 distinct ticks, exact5900 bound, a missed draw, same-time
  suppression, successful zero draw, dry no-redraw, unchanged fluid/owner/color,
  full support and newly active ownership. These are controlled platform
  ticks, not elapsed natural ticks.
- `naturalHostTicksAgeBarePipeBeforeControlledHardening` first waits105 real
  world ticks without calling either host or foam tick directly. It then
  applies a paid coating and a single explicitly controlled pulse to prove
  the host's age, rather than coating age, supplies eligibility. It does not
  claim a naturally sampled random hardening event.
- `ConstructionFoamStateTest.onlyZeroOfThe5900DrawsHardensEligibleWetFoam`
  exhausts all5,899 nonzero draws and checks age99/100, large loaded ages and
  the already-dry case.
- `CatalogFluidPipeFoamTest.detachedHostTicksCannotDrawRandomnessOrHardenCoating`
  checks that no attached level means no randomness or transition.

The installed compiler compiled the core class, and temporary actual-state
harnesses passed641 lifecycle assertions plus5,903 hardening assertions.
These are not JUnit passes. Syntax parsing and diff checks passed for the
changed files. Native tests, NeoForge type checking, Gradle, generation and
client execution remain **NOT_RUN**. No Gradle or new software was downloaded
or executed during this follow-up.


Independent static re-review of this bounded follow-up found no actionable
issue in the RNG/time seam, controlled-versus-natural test boundaries, five
translation keys or candidate documentation. This is source review only,
not a replacement for any NOT_RUN gate above. All27 candidate Java sources
(including the new translation test) parsed successfully with the installed
JDK parser; no generated output has changed.

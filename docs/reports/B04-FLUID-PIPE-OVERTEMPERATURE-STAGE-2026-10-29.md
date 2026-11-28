# B04 catalog fluid-pipe overtemperature — implementation candidate

Historical scope registration (approved and merged as #560); implementation
base is c82457f0634676ec55daf80a7950ab3c1ac53deb. Product branch is
`agent/dot/b04-overtemperature-20261030`. The following scope history is retained. Base main: `085378e41fca7baef3298bc8d30dcc591c89a363` (#558 removal
recovery merged). Main also includes B03 acquisition #557 at
`684cb364342297530bc593fff844d1666c76bc79`.
Scope branch: `agent/dot/b04-overtemperature-scope-20261029`.
Future product branch: `agent/dot/b04-overtemperature-20261029`.

## Verified gap and source order

NativeTransportRuntime.accepts still rejects a catalog pipe's overtemperature
medium; CatalogFluidPipeRuntime has retained-temperature reporting, gas leakage,
contact damage and removal recovery, but no overtemperature ignition/melting.
CatalogEnergyWireRuntime's existing fire replacement is a different subsystem.
This is a verified behavior gap, not an inference from an old pending title.

Pinned MultiTileEntityPipeFluid.onServerTickPre:279–337 observes an occupied
channel, runs its gas leak, then checks `mTemperature > mMaxTemperature` before
that channel distributes fluid. The check is OUTSIDE the occupied-channel guard:
empty channels also check retained heat. Every overheated channel calls
setOnFire and independently evaluates `rng(100)==0`. On success, all tank
contents are trashed, the center becomes fire, and the method returns. A one-roll
per pipe/tick approximation is wrong, especially for four/nine-channel pipes.
Earlier empty channels can use last tick's retained heat before a later occupied
channel replaces the temperature sample. Empty-round ambient cooling occurs only
after the loop. Retain D171's ephemeral 293 K reconstruction/reset behavior.

Remove only the maximum-temperature admission rejection for catalog FLUID_PIPE;
retain kind, acid, plasma and magic guards and all other-machine policies. Keep
max temperature as the hazard threshold/readout. Put the pure strict-overheat
predicate in existing CatalogFluidPipeThermalState; world/RNG effects remain in
CatalogFluidPipeRuntime. Use actual registered steam (373 K) in wood (340 K limit)
for reachable hot-gas integration; no new fluid or upstream chemistry is needed.

## Exact fire eligibility mapping

TileEntityBase01Root:852–853 maps setOnFire to WD.burn(world,coords,false,false)
and setToFire to Blocks.fire. WD:702–723 visits six adjacent positions, not the
center; its ordered rules are:

1. Skip existing lava-material/fire-material blocks.
2. Require carpet material OR a null collision bounding box.
3. If the candidate itself is flammable, set fire even when it is IItemGT.
4. Otherwise protect IItemGT; with checkFlammability=false, ignite the remaining
   candidate without requiring a flammable neighbor.

The optional Thaumcraft INode exclusion at WD:710 has no registered target in
this base; it remains outside this no-B12 stage, without an invented substitute.

Modern mapping, local to this runtime (no shared fire framework):

- Existing `Blocks.FIRE`, `Blocks.SOUL_FIRE` and lava fluid state are exclusions.
- `CarpetBlock` is the material-carpet successor; otherwise use the actual state's
  collision shape with the empty/non-entity collision context. Do not use
  `canBeReplaced`, full-cube/occlusion checks or a blanket fluid exclusion.
- Query candidate flammability before source-owned-block protection. Current
  eligible counterparts use face-independent flammability (notably SurfaceStick
  is 300); Direction.UP supplies the modern API face. Test the actual registered
  counterpart behavior; do not introduce unrelated flammability changes.
- Nonflammable source-IItemGT counterparts reachable through the collision gate
  are the following concrete classes/identities. No namespace-wide protection.

| Modern counterpart | Pinned source lineage proving IItemGT |
| --- | --- |
| SurfaceRockBlock, StoneLayerIndicatorRockBlock, NetherRackBlock | MultiTileEntityRock (including MTE32757 representations), hosted by MultiTileEntityBlock, which implements IItemGT |
| SurfaceStickBlock | MultiTileEntityStick / MTE32756, same MultiTileEntityBlock host; getFlammability returns 300, so flammable branch wins BEFORE protection |
| SapBagBlock | MultiTileEntitySapBag / MTE32736, MultiTileEntityBlock host |
| AdvancedButtonBlock | MultiTileEntityButtonAdvanced, MultiTileEntityBlock host; modern class explicitly has no collision |
| Gt6SaplingBlock | BlockTreeSaplingAB/CD -> BlockBaseSapling -> BlockBaseMeta -> BlockBaseSealable -> BlockBase -> IBlockBase -> IItemGT |
| BedrockIndicatorFlowerBlock (17 registered identities) | BlockFlowersA/B -> BlockBaseFlower implements IBlockBase -> IItemGT |
| Exactly the blocks from Gt6Blocks.surfaceWaterBlocks(): sea_water, riverwater, water_dirty | BlockWaterlike directly implements IItemGT; these three exact registrations use modern LiquidBlock |

The three water keys are exact registered identities, not all LiquidBlock or all
GT fluid blocks. Gt6Fluids' general RegisteredFluid supplies fluid/type/bucket but
no generic world-block registration. Vanilla water is not IItemGT and therefore
is not excluded merely because it is fluid. Tests must distinguish it from the
three protected GT water identities.

Other current source-owned candidates do not pass the neutral collision gate:
FluidSpringIndicatorGrassBlock is full collision; BushBlock's core/side shapes
are nonempty; GlowtusBlock only empties collision for an actual boat context and
has a nonempty neutral shape. Existing machine/storage/tool/transport collision
shapes are nonempty except AdvancedButton and SapBag above. Preserve these shapes;
do not infer emptiness from visuals. BlockBase/IBlockBase, BlockBaseFlower,
MultiTileEntityBlock and BlockWaterlike source declarations were inspected.

Set ordinary Blocks.FIRE, matching source and the existing energy-wire adaptation;
do not substitute soul-fire selection. Modern vanilla support/neighbor/fire-tick
behavior remains the engine's behavior; native ignition assertions use supported
positions. Use loaded positions/current-host checks and do not load neighbor
chunks just to ignite them. Existing AutoTool/ToolSmeltery/SurvivalSteam fire
helpers have different rules or omit this IItemGT distinction and are private;
do not reuse them as if they implemented the same contract or edit their files.

## Melting and recovery boundary

On a successful 1/100 roll, recover all remaining channels through #558's existing
recoverRemovalRemainder helper BEFORE replacing the center. Do not call ordinary
flushOnRemoval for this step, because source melting does not send leftovers to
neighbors. Only replace once all channels are empty; onRemove then sees empty
channels and cannot deposit or distribute twice. Return immediately after center
replacement so the stale host cannot continue distribution.

Pool rejection must retain the helper's exact rollback and prevent destructive
replacement while any contents remain. Do not bypass the pool session guard,
add a queue, or invent an atomic multi-channel ownership framework. Ordinary
synchronous callers release owned sessions as documented in the removal stage;
unsupported held-session negative tests establish only bounded non-destruction,
not a new global recovery guarantee. Preserve source transfer-accounting distinction:
gas leakage counts; final all-tank trash disposal does not become throughput.

## Exact eleven-path product window

1. `core/src/main/java/org/gt6modern/core/transport/NativeTransportRuntime.java`
2. `core/src/test/java/org/gt6modern/core/transport/NativeTransportRuntimeTest.java`
3. `core/src/main/java/org/gt6modern/core/transport/CatalogFluidPipeThermalState.java`
4. `core/src/test/java/org/gt6modern/core/transport/CatalogFluidPipeThermalStateTest.java`
5. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
6. `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipeOvertemperatureRuntimeTest.java` (new)
7. `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeOvertemperatureGameTests.java` (new)
8. `docs/LEGACY_MAPPING.md`
9. `docs/PARITY_MATRIX.md`
10. `docs/DECISIONS.md`
11. `docs/reports/B04-FLUID-PIPE-OVERTEMPERATURE-STAGE-2026-10-29.md`

CLAIMS is parent-serialized registration only. All block classes, registries,
ComponentFluidPipeTank, EnderGarbageFluidPool and CatalogTransportBlock are read-only.
No B03 acquisition/tint paths, #520 providers, Lead, foam lifecycle, acid/plasma/
magic effects, B12 cold gas, MP01 or shared fire-framework expansion. Keep all
other owner rows unchanged. This stage does not complete B04.

## Acceptance and evidence

- Red tests expose rejected actual hot fluid and absent world hazard. Update the
  two existing overtemperature rejection assertions without weakening other guards.
- Core strict threshold/equality and retained-hot/empty/ordered-channel cases.
- Narrow package-level RNG seam for exact 1/4/9 channel roll counts and forced
  melting/non-melting; production uses the real bounded server RNG. Also run the
  actual natural ticker with registered steam and valid world hosts.
- Fire matrix: supported air, wool carpet, vanilla collision-free plant/water;
  solid stone, existing fire/lava; the listed protected GT classes/three waters;
  flammable SurfaceStick must ignite before IItemGT protection. Include nonempty
  Glowtus/Bush/indicator grass controls, so appearance is not the oracle.
- Verify gas leak then overheat, prefix/retained-hot empty-channel ordering,
  all-channel full-component pool conservation, no neighbor flush/double deposit
  on melting, rejected recovery leaves the block intact, and stale-host inertness.
- Verify existing ephemeral-temperature reset on actual unload/rebuild where
  applicable. Reuse native fixture machinery; no scheduler/testing framework.
- Full Java21 cloud test/build, relevant gas/removal regressions, generated/resource
  stability, raw native id/marker/log receipts, XML counts and tested head/tree/JAR
  binding; explicit per-method reachability and remaining limitations. No Actions,
  security review, waived #519 long native or unsupported all-native/MP01 claim.

## Scope-only validation

Only CLAIMS and this report change. Validate eleven unique paths, unchanged B03
and other owner rows, preserved existing claim history, relative links and diff
whitespace. No new product test/build result is claimed for this docs proposal.


## Implemented behavior and method reachability

Only the eleven registered paths change. Core admission removes only the catalog
pipe maximum-temperature refusal; the thermal state provides a strict comparison.
World tick observes/leaks before each overheat check, ignites six loaded neighbors,
rolls once per overheated channel (including empty), recovers all remaining full
component stacks before center replacement and returns. Recovery rejection keeps
the pipe intact. The existing removal callback sees empty tanks after melting.
There is no new schema, registry, framework or new production class. The existing
runtime exceeds 800 lines; this stage adds only its bounded hazard step and two
local eligibility helpers. No structural clone is introduced.

| Production class/method | Covering test class.method / explicit limitation |
| --- | --- |
| NativeTransportRuntime constructor, definition, energyFamily | NativeTransportRuntimeTest.everyDefinitionConstructsAnExactRuntimeWithoutFamilyCollapse |
| NativeTransportRuntime.reserve, usedUnitsThisTick, beginTick | NativeTransportRuntimeTest.itemAndFluidBudgetsAreTransactionalAndResetPerTick |
| NativeTransportRuntime.accepts | NativeTransportRuntimeTest.fluidProofsAndEnergyLossUseCatalogLimits; gasAdmissionChangesOnlyCatalogPipesAndKeepsOtherHazardGuards |
| NativeTransportRuntime.transferEnergy | NativeTransportRuntimeTest.laserAdapterPreservesPacketWithoutLoss; fluidProofsAndEnergyLossUseCatalogLimits |
| NativeTransportRuntime.setRedstoneSignal | Unchanged, not individually attributed to this stage |
| NativeTransportRuntime.redstoneSignal | Unchanged, not individually attributed to this stage |
| CatalogFluidPipeThermalState constructor, temperatureKelvin | CatalogFluidPipeThermalStateTest.newStateIs293AndInstancesAreIndependent |
| CatalogFluidPipeThermalState.beginObservation, observeChannel | CatalogFluidPipeThermalStateTest.beginPreservesTemperatureAndResetFlagLetsColderFirstFluidReplace |
| CatalogFluidPipeThermalState.endObservation | CatalogFluidPipeThermalStateTest.emptyApproachesHotterColderAndEqualAmbientOnePerRound |
| CatalogFluidPipeThermalState.contactDamage | CatalogFluidPipeThermalStateTest.contactDamageUsesRetainedTemperatureThresholdsAndCapsWithoutMutation |
| CatalogFluidPipeThermalState.gasLeakDamage | CatalogFluidPipeThermalStateTest.gasLeakUsesDoubleMagnitudeWithoutChangingObservation |
| CatalogFluidPipeThermalState.overheated | CatalogFluidPipeThermalStateTest.overheatIsStrictAndRetainedEmptyChannelsPrecedeLaterObservation |
| CatalogFluidPipeRuntime.tickServer production overload | B04FluidPipeOvertemperatureGameTests.overheatNaturalTickerIgnitesAndConserves |
| CatalogFluidPipeRuntime.tickServer bounded-RNG overload | B04FluidPipeOvertemperatureGameTests.overheatPerChannelAndRetainedEmptyOrdering; overheatMeltsAfterAllChannelRecoveryWithoutNeighborFlush; overheatPoolRejectionPreventsDestruction; overheatPhysicalUnloadResetsAndResamples |
| CatalogFluidPipeRuntime.igniteNeighbor, ignitionProtected | B04FluidPipeOvertemperatureGameTests.overheatConcreteFireEligibilityMatrix; B04FluidPipeOvertemperatureRuntimeTest.ignitionProtectionUsesConcreteRegisteredClassesAndThreeWaterIdentities |
| PipeFluidHandler.getTanks, fill, getFluidInTank, drain(int), drain(FluidStack) | CatalogFluidPipeRuntimeTest.nineChannelFillAndOverflowAndCopiesImmutable; quadrupleFillAndDrainNamedChannel; B04FluidPipeOvertemperatureRuntimeTest.actualSteamAdmissionIsPureAcrossEveryCatalogPipe covers actual hot fill |
| PipeFluidHandler.getTankCapacity | Unchanged; existing B04FluidPipeThermalGameTests.readAndSimulateArePure, not a new native run here |
| PipeFluidHandler.isFluidValid | Unchanged; existing B04FluidPipeThermalGameTests.readAndSimulateArePure, not a new native run here |
| pumpSource.getTanks | Unchanged, not individually attributed to this stage |
| pumpSource.getFluidInTank | Unchanged, not individually attributed to this stage |
| pumpSource.getTankCapacity | Unchanged, not individually attributed to this stage |
| pumpSource.isFluidValid | Unchanged, not individually attributed to this stage |
| pumpSource.fill | Unchanged, not individually attributed to this stage |
| pumpSource.drain(int) | Unchanged, not individually attributed to this stage |
| pumpSource.drain(FluidStack), restoreExactly | CatalogFluidPipeRuntimeTest.pumpRollbackReturnsOnlyTheMatchingOriginalChannel |
| pumpSource.close | CatalogFluidPipeRuntimeTest.pumpSessionRejectsClosedOrReplacedOwnership |
| drainTarget.fill, commit, close | DrainCoverOwnedTargetTest.catalogRollbackStaysOnOriginalChannelAndRestoresExactReceivedMask; anyIsOneOwnedPathAndDoesNotInventAReceivedDirection |
| cauldron adapter current | Unchanged, not individually attributed to this stage |
| cauldron adapter set | Unchanged, not individually attributed to this stage |

The outer runtime is package-private; its unchanged public adapter methods are
explicitly accounted above. New native holder methods are test entrypoints, not
production APIs; each is executed by its exact native ID. No blanket coverage
claim is made for unrelated old methods. Actual unload is chunk reconstruction,
not JVM restart or MP01. Vanilla fire support/lifetime remain engine behavior.


## Final validation receipt

Validated implementation head `5136c51407a081169b271b80755df0daa4d4449c`,
tree `073dfc59013197d0f02be8dd0e1937a9663d15f4`, base
`c82457f0634676ec55daf80a7950ab3c1ac53deb`. Latest main was rechecked unchanged.
Final receipt commit changes only this report, with identical non-document tree.

- Actual prior-implementation core red: two admission assertions failed. Focused
  core/NeoForge tests passed after implementation. Additional missing-world-hazard
  discrimination temporarily disabled only the overheat branch: native
  overheatPerChannelAndRetainedEmptyOrdering failed precisely at its per-channel
  RNG assertion. This is a deliberate branch-disabled control, not a claim that
  the final source failed. Restored byte-identical green runtime before full build.
- All six new native methods passed: overheatPerChannelAndRetainedEmptyOrdering,
  overheatMeltsAfterAllChannelRecoveryWithoutNeighborFlush,
  overheatPoolRejectionPreventsDestruction, overheatConcreteFireEligibilityMatrix,
  overheatNaturalTickerIgnitesAndConserves, overheatPhysicalUnloadResetsAndResamples.
  Eight existing native regressions passed: three gas-leak range/rejection/channel
  methods and all five ordinary-removal methods. Driver binds exact IDs to
  structure metadata and official pass/fail markers; both servers exited cleanly.
- Java 21.0.11 full `./gradlew test build --no-daemon --console=plain` passed in
  4m46s: 56 tasks, 30 executed, 1 from cache, 25 UP-TO-DATE. 5,374 tests across
  1,085 XML suites; zero failures/errors/skips. Core 2,378, NeoForge 2,610 and
  migration 383 tests actually executed; localization's unchanged 3 tests reused.
  No Actions, security review, waived #519 long test or all-native claim.
- Exactly eleven allowed paths change; no CLAIMS, other owner, resource/generated
  or registration change. No datagen run was necessary for this runtime-only
  change; tracked generated/resource bytes remain unchanged.
- JAR: 43,317,328 bytes; SHA256
  `aabfd8a652c26b1954ff651a25fd85e204bd003c880f80b2ff1e5714e7ba1254`.
- Non-doc tree listing SHA256:
  `fab7c9923ff76f525f16d394d3c3d2c2c26a33a304d2d581b6adc4d5314f26a2`.
- Full-build log SHA256:
  `61b41eaeec5319c8e48b4cc164212d80f3589e402a75c8488d3d48515ca971fd`.

Raw evidence in `/workspace/b04-overheat-evidence`: red/focused/full/native logs,
exact-ID result JSONL, source-binding.json, final-receipt.json and four module XML
archives. Source bytes are bound to the tested commit. No implementation blocker;
independent review and parent-managed merge remain pending. This stage does not
complete B04; foam and remaining hazard effects retain their separate boundary.

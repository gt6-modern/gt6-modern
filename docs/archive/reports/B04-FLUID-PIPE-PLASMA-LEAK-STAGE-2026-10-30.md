# B04 catalog fluid-pipe plasma leakage — validated stage candidate

Scope: merged #564, main `99aed478303b240311b6fe8363a330ebc7ccb6df`.
Branch: `agent/dot/b04-plasma-leak-20261030`. Exact nine-path window remains
in force. Parent coordinated the CLAIMS/DECISIONS append at commit `5ee693e16`; shared window is released.

Implemented candidate: catalog plasma admission retains kind/acid/magic checks;
GAS and PLASMA both trigger the existing gas branch. The initial sample survives
8 mB gas debit and drives a subsequent at-most-64 mB plasma debit before existing
overtemperature and distribution. The private debit helper reuses the original
TransferSession and component-preserving pool transaction. Rejection is -1;
a successful empty remainder is zero and still emits the source effect.

Source inspected at pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`:
`MultiTileEntityPipeFluid.onServerTickPre` 279–337, `FL.gas`/`FL.plasma`
758–771, `FL.create` 1092–1114, `Loader_Fluids` 40–41, and
`UT.Entities.applyTemperatureDamage` 2980–2986. Core owns admission; NeoForge
owns real fluid identity, pool transaction and loaded-world effect ordering.

## Validation status — candidate stage

- Actual pre-implementation core test run: 6 tests, 2 expected failures on
  plasma admission. Raw log and XML retained in `/workspace/b04-plasma-evidence`.
- NeoForge real registered-fluid capability red test: 1 test, 1 expected
  failure at real pipe isFluidValid. Raw log/XML preserved.
- A deliberately plasma-branch-disabled control ran native `plasmagasemptiedsamplestillattemptsbotheffectsandnormalcooldown` and failed at `two capped source branch attempts even after gas empties`. This is a deliberate control, not a failure of the delivered source; the original runtime was restored byte-identically afterward. Raw red marker and server log are retained in `/workspace/b04-plasma-evidence/disabled-results.jsonl` and `native-disabled-server.log`.
- Focused core 6 and NeoForge 27 tests passed (zero failures/errors/skips).
  Full `test build` passed in 12m32s: 5397 tests / 1093 XML suites, zero failures/errors/skips; core 2384, NeoForge 2624 and migration 386 executed, localization 3 reused. 23 targeted native GameTests passed (8 new and 15 gas, unload, overheat and removal regressions). JAR SHA256 `2e0ce4793bd2d615fb5fcf6431420b22beb1f031807ade41b397554fdfcc3ef2`.
- Prior 5,391 tests do not validate this candidate. Issue #569's reported full
  GameTest cast crash remains independent and unresolved; no all-native claim.
- No generated/resource change, datagen run, Lead/tint, B03 product change,
  security review or Viito invocation. No delivery or B04-completion claim.

## Parent-coordinated decision append

Recorded at commit `5ee693e16` under: `B04 plasma leakage transaction adaptation (2026-11-03)`.
The decision records the modern pool-ownership rejection case: exact rollback and no effect
for rejected nonempty debit; a gas-emptied original plasma sample still emits its
plasma effect with zero additional volume. Retain existing fizz presentation,
D171 thermal lifetime, and independent proof versus maximum-temperature checks.
No new framework, production class, schema or structural clone was introduced.

## Method reachability

| Production method | Test method / explicit limitation |
| --- | --- |
| NativeTransportRuntime constructor, definition, energyFamily | NativeTransportRuntimeTest.everyDefinitionConstructsAnExactRuntimeWithoutFamilyCollapse |
| NativeTransportRuntime.reserve, usedUnitsThisTick, beginTick | NativeTransportRuntimeTest.itemAndFluidBudgetsAreTransactionalAndResetPerTick |
| NativeTransportRuntime.accepts | NativeTransportRuntimeTest.plasmaAdmissionAcrossCatalogRetainsKindAcidAndMagicGuards; gasAdmissionChangesOnlyCatalogPipesAndKeepsOtherHazardGuards |
| NativeTransportRuntime.transferEnergy | NativeTransportRuntimeTest.laserAdapterPreservesPacketWithoutLoss; fluidProofsAndEnergyLossUseCatalogLimits |
| NativeTransportRuntime.setRedstoneSignal | Unchanged; no individual coverage attributed by this stage |
| NativeTransportRuntime.redstoneSignal | Unchanged; no individual coverage attributed by this stage |
| CatalogFluidPipeRuntime.accepts / PipeFluidHandler.fill, isFluidValid, getFluidInTank | B04FluidPipePlasmaLeakRuntimeTest.bothRegisteredPlasmasEnterEveryCatalogPipeWithoutSimulationMutation |
| CatalogFluidPipeRuntime.leaksGas, leaksPlasma, leakGasChannel, leakPlasmaChannel, leakChannel | B04FluidPipePlasmaLeakRuntimeTest.orderedCapsComponentsAndProofsAcrossAllChannelCounts; rejectedPlasmaDebitIsDistinctFromGasEmptiedZeroRemainder; invalidationDuringPlasmaDebitRollsBackWithoutThroughput; ordinaryLiquidAndGasNeverEnterPlasmaBranch |
| CatalogFluidPipeRuntime.tickServer, gasLeakEffects | B04FluidPipePlasmaLeakGameTests.plasmaGasEmptiedSampleStillAttemptsBothEffectsAndNormalCooldown; plasmaSourceRangeEquipmentCreativeAndImmuneEntities; plasmaOrderedCapsEveryChannelProofAndRetainedHeat; plasmaRejectionSuppressesEffectsAndMeltdownRestoresExactContents; plasmaLeakPrecedesMeltingAllChannelsWithoutNeighborFlush; plasmaNaturalTickerRunsBothBranches; plasmaPhysicalUnloadPreservesComponentsAndResamples; plasmaDistributionFollowsLeaksAndInitiallyEmptyDoesNotLeak (executed and passed) |
| PipeFluidHandler.getTanks, drain(int), drain(FluidStack) | CatalogFluidPipeRuntimeTest.nineChannelFillAndOverflowAndCopiesImmutable; quadrupleFillAndDrainNamedChannel |
| PipeFluidHandler.getTankCapacity | Unchanged; B04FluidPipeThermalGameTests.readAndSimulateArePure exists, not a native run claimed here |
| pumpSource.getTanks | Unchanged; no individual coverage attributed by this stage |
| pumpSource.getFluidInTank | Unchanged; no individual coverage attributed by this stage |
| pumpSource.getTankCapacity | Unchanged; no individual coverage attributed by this stage |
| pumpSource.isFluidValid | Unchanged; no individual coverage attributed by this stage |
| pumpSource.fill | Unchanged; no individual coverage attributed by this stage |
| pumpSource.drain(int) | Unchanged; no individual coverage attributed by this stage |
| pumpSource.drain(FluidStack), restoreExactly | CatalogFluidPipeRuntimeTest.pumpRollbackReturnsOnlyTheMatchingOriginalChannel |
| pumpSource.close | CatalogFluidPipeRuntimeTest.pumpSessionRejectsClosedOrReplacedOwnership |
| drainTarget.fill, commit, close | DrainCoverOwnedTargetTest.catalogRollbackStaysOnOriginalChannelAndRestoresExactReceivedMask; anyIsOneOwnedPathAndDoesNotInventAReceivedDirection |
| cauldron adapter current | Unchanged; no individual coverage attributed by this stage |
| cauldron adapter set | Unchanged; no individual coverage attributed by this stage |

No new production class or structural clone; a private amount-parameterized
transaction helper replaces the existing gas-only debit. The existing runtime
already exceeds 800 lines; no new production class crosses that threshold.
Native holder/ObservedCow are test-only instrumentation, with normal hurt rules.

## Targeted native evidence

Each command ran one exact method ID; its structure metadata and green terminal marker were checked. Normal damage cooldown remained enabled. Both actual fluid identities, physical chunk eviction and reconstruction, stale handler inertness, committed pool accounting, overtemperature recovery and the existing gas/removal regressions were exercised. Raw JSONL and server logs are in `/workspace/b04-plasma-evidence`. First server startup failed TLS trust and the first driver used wrong IDs and did not report test results; those logs are retained. Corrected server and driver produced the results below. This is not a full GameTest run, JVM restart, or MP01.

- `plasmagasemptiedsamplestillattemptsbotheffectsandnormalcooldown`: passed.
- `plasmasourcerangeequipmentcreativeandimmuneentities`: passed.
- `plasmaorderedcapseverychannelproofandretainedheat`: passed.
- `plasmarejectionsuppresseseffectsandmeltdownrestoresexactcontents`: passed.
- `plasmaleakprecedesmeltingallchannelswithoutneighborflush`: passed.
- `plasmanaturaltickerrunsbothbranches`: passed.
- `plasmaphysicalunloadpreservescomponentsandresamples`: passed.
- `plasmadistributionfollowsleaksandinitiallyemptydoesnotleak`: passed.
- `gasleaknaturaltickerhassourcerangeandarmor`: passed.
- `gasleakchannelscommitonceandrejectedpoolrestores`: passed.
- `gasleakninechannelsanddownstreamconserve`: passed.
- `gasleakphysicalunloadconservespoolandremainingcomponents`: passed.
- `overheatperchannelandretainedemptyordering`: passed.
- `overheatmeltsafterallchannelrecoverywithoutneighborflush`: passed.
- `overheatpoolrejectionpreventsdestruction`: passed.
- `overheatconcretefireeligibilitymatrix`: passed.
- `overheatnaturaltickerignitesandconserves`: passed.
- `overheatphysicalunloadresetsandresamples`: passed.
- `removalsinglechannelnoneighbor`: passed.
- `removalfourchannelsnoneighbor`: passed.
- `removalninechannelsnoneighbor`: passed.
- `removalpartialneighborbeforerecovery`: passed.
- `removalneighborgarbagebinconserves`: passed.

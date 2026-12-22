# B04 catalog fluid-pipe gas leakage — scope and implementation evidence

Historical scope proposal (approved #552; implementation authorized after merge
`f43640b00b19715b7f6819f84380c548a9cd5270`). Original base main:
`be69732c81e213b8da2bb1590573573bb745fd43` (merged contact stage #551).
Scope branch: `agent/dot/b04-gas-leak-scope-20261029`.

## Concrete gap and retained boundaries

Pinned `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:463–486`
admits connected fluids into matching/empty channels without a gas-proof gate.
Lines 296–300 remove up to 8 mB from each occupied gas channel of a non-gas-proof
pipe, count it in mTransferredAmount, fizz and apply thermal effects in the
relative box (-2,-2,-2) to (+3,+3,+3), multiplier 2 and cap 10. This happens after
the channel's retained-temperature observation and before normal distribution;
use the running observed maximum at that point, not a new global sample.

The current `NativeTransportRuntime.accepts` rejects gas in non-gas-proof pipes,
so that behavior is unreachable. Only 14 of the 280 catalog fluid definitions
lack GAS_PROOF: Wood and WoodTreated, each with seven size/channel variants.
`CS.GarbageGT:1419–1445` deposits trashed fluid in the world garbage pool: leakage
must not simply delete fluid. Reuse existing EnderGarbageFluidPool and
ComponentFluidPipeTank transfer/restore transactions; do not introduce a new pool,
queue, transaction framework, global scheduler or schema.

Only the gas-tightness rejection is removed. Keep FLUID_PIPE kind checking and
all existing maximum-temperature, acid, plasma and magic guards. These remaining
hazards are open parity work; no waiver or completion is inferred from D119.
D119 itself concerns the Bronze Drum stage, not permanent pipe hazard exemption.

Production search finds NativeTransportRuntime construction only in
CatalogTransportBlockEntity and CatalogFluidPipeRuntime. The former's accepts
method delegates unchanged; the latter uses it for the actual fluid capability.
No machine/drum policy is routed through this predicate. BronzeDrumFluidTank uses
BronzeDrumState and BronzeDrumDefinition.allows independently. Preserve those
classes and policies; no energy transfer/reservation, wire or other-kind changes.

Ordinary removal `drainDiscard` recovery, melting/fire, acid/plasma/magic effects,
foam lifecycle/ownership/presentation and real multiplayer remain separate.
In particular do not change flushOnRemoval or drainDiscard in this stage, and do
not add a foam boolean shortcut. B12 retains the actual cold-GAS compatibility
case. Registered 329 K uranium hexafluoride / uranium-235 hexafluoride /
uranium-238 hexafluoride provide real hot-gas fixtures below the wood 340 K limit;
MT.java:1181/1183/1185 and the generated fluid catalog identify them. Fixtures use
supplied registered gas and do not claim nuclear/chemical acquisition.

## Exact twelve-path window

- `core/src/main/java/org/gt6modern/core/transport/NativeTransportRuntime.java`
- `core/src/main/java/org/gt6modern/core/transport/CatalogFluidPipeThermalState.java`
- `core/src/test/java/org/gt6modern/core/transport/NativeTransportRuntimeTest.java`
- `core/src/test/java/org/gt6modern/core/transport/CatalogFluidPipeThermalStateTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipeGasLeakRuntimeTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeGasLeakGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeGasLeakLifecycleGameTests.java`
- `docs/reports/B04-FLUID-PIPE-GAS-LEAK-STAGE-2026-10-29.md`
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`
- `docs/DECISIONS.md`

NativeTransportRuntime changes only catalog gas admission. Thermal state adds
only the distinct source gas-leak magnitude query; existing contact multiplier
1/cap5 and D171 sampling remain intact. Runtime adds only the gas leakage phase,
existing-pool deposit/rollback, committed transfer accounting, sound and nearby
thermal damage using ToolThermalProtection. All shared ledgers receive bounded
parent-serialized additions; no concurrent decision-number allocation.

EnderGarbageFluidPool, ComponentFluidPipeTank, ToolThermalProtection and existing
classification helpers are read-only dependencies. No changes to
CatalogTransportBlock/Entity, MachineBlock/Entity, B03 world adapter's 24 paths,
MachineBlockAssetsProvider, Gt6DataGenerators, Lead/#520, recipes, registrations,
assets, locales, native reporter or generated payloads.

## Required acceptance after scope approval

1. Red tests prove real non-gas-proof catalog admission/leakage is missing. Keep
   the remaining unsafe-medium rejection assertions and independent drum policy
   regressions. Validate all 14 non-gas-proof identities and gas-proof controls.
2. For 1/4/9 channels: debit min(8, actual contents) once per admitted tick, preserve
   full fluid components, permit ordinary remaining flow, and add only committed
   leakage to transfer telemetry. Simulations, reads and duplicate-time ticks do
   not leak or create pool state. Liquid and gas-proof cases do not leak.
3. Debit/deposit is one existing transaction: if the pool's existing active
   funnel/source session refuses deposit, restore the exact original channel,
   contents/components and counters; do not emit successful-leak effects.
   Saturation follows the pool's existing accepted/void-excess contract. No
   pool interface change is authorized to make a test pass.
4. Native cases consume actual registered 329 K gas, verify 1.16 source damage,
   the actual source box, full heat/universal protection and exposed actors,
   real garbage-pool quantity increase and ordinary downstream conservation.
   Retain existing contact, gas-proof transport and independent drum regressions.
   No synthetic cold gas or demand for full upstream chemistry.
5. Physical unload/reload and stale-host checks preserve pipe and pool quantities
   without duplicate leakage; preserve D171 ephemeral temperature reset. Record
   exact actual lifecycle evidence without claiming a JVM restart from NBT copies.
6. Run full Java 21 cloud test/build, relevant native tests and generated stability;
   datagen, if needed, uses separate invocations and double-run zero payload diff.
   Provide exact tested head/tree/JAR and raw receipts, method-level reachability,
   duplication/size reporting and independent product review. Do not activate
   security review, require Actions, or rerun waived #519 long native.

## Scope validation and product binding

This proposal introduces no product or generated change. Merged #551 main's
73,177 non-doc entries match the previously validated 5,352-test product and
19-native-case candidate exactly; listing SHA256:
`f0e4126eecff2537b21e451940a8f1ea86536435f8ec8832e136e11c959ef1e0`.
Those are prior receipts, not new runs or evidence for the unimplemented leakage
stage. Documentation validation must confirm the exact 12 unique paths, B04-only
board-row change, preservation of B03's 24-path world scope and all other owners,
valid relative links and git diff whitespace checks. No B04 completion claim.

## Implemented candidate

Only the registered twelve paths change. NativeTransportRuntime removes its
single gas-proof admission rejection; catalog kind and all other hazard guards
remain. CatalogFluidPipeThermalState adds the pure multiplier-2/cap-10 query.
CatalogFluidPipeRuntime observes each positive channel, commits at most 8 mB into
the existing pool through the existing owned tank debit, counts it, emits fizz
and applies thermal effects, then performs ordinary flow. Prefix temperature is
not replaced by an early all-channel scan. Actual effects require a committed
leak and a current loaded host. No client requests or new packets are involved.

Tests use actual registered uranium hexafluoride (329 K), named full-component
identities, actual wood one/four/nine channels, existing gas-proof pipes and
actual heat/universal suits. No synthetic cold gas is registered. The natural
block ticker drives range damage, while controlled same-tick and remote FULL
chunk fixtures make exact per-tick and physical-unload assertions deterministic.
A removed cached runtime cannot deposit or reload the chunk; reconstructed pipe
contents preserve components and resume exact accounting. Pool SavedData is
saved during this test but remains the same in-memory save-wide instance; this
is not a process-restart test.

### Test reachability

| Changed production method | Executing test class.method |
| --- | --- |
| NativeTransportRuntime constructor, definition, energyFamily | NativeTransportRuntimeTest.everyDefinitionConstructsAnExactRuntimeWithoutFamilyCollapse |
| NativeTransportRuntime.reserve, usedUnitsThisTick, beginTick | NativeTransportRuntimeTest.itemAndFluidBudgetsAreTransactionalAndResetPerTick |
| NativeTransportRuntime.accepts | NativeTransportRuntimeTest.gasAdmissionChangesOnlyCatalogPipesAndKeepsOtherHazardGuards; fluidProofsAndEnergyLossUseCatalogLimits |
| NativeTransportRuntime.transferEnergy | NativeTransportRuntimeTest.laserAdapterPreservesPacketWithoutLoss; fluidProofsAndEnergyLossUseCatalogLimits |
| NativeTransportRuntime.setRedstoneSignal | Unchanged; not individually attributed by this gas stage. |
| NativeTransportRuntime.redstoneSignal | Unchanged; not individually attributed by this gas stage. |
| CatalogFluidPipeThermalState constructor, beginObservation, observeChannel, temperatureKelvin, gasLeakDamage | CatalogFluidPipeThermalStateTest.gasLeakUsesDoubleMagnitudeWithoutChangingObservation |
| CatalogFluidPipeThermalState.endObservation | CatalogFluidPipeThermalStateTest.hotColdOccupiedThenEmptySequence |
| CatalogFluidPipeThermalState.contactDamage | CatalogFluidPipeThermalStateTest.contactDamageUsesRetainedTemperatureThresholdsAndCapsWithoutMutation |
| CatalogFluidPipeRuntime constructor, accepts, leaksGas, leakGasChannel, progressReading | B04FluidPipeGasLeakRuntimeTest.boundedLeakPreservesComponentsAndShortRemainder; poolRejectionRollsBackExactSourceAndAllowsRetry; invalidationDuringDebitRestoresAndProofPipeDoesNotLeak |
| CatalogFluidPipeRuntime.tickServer, gasLeakEffects, fluidTemperatureKelvin | B04FluidPipeGasLeakGameTests.gasLeakNaturalTickerHasSourceRangeAndArmor; gasLeakChannelsCommitOnceAndRejectedPoolRestores; gasLeakNineChannelsAndDownstreamConserve |
| CatalogFluidPipeRuntime.save, load, fluidHandler | B04FluidPipeGasLeakLifecycleGameTests.gasLeakPhysicalUnloadConservesPoolAndRemainingComponents |

CatalogFluidPipeRuntime has no public methods on its package-private outer class.
Its unchanged public interface adapters are mapped explicitly below. Test-holder
classes add no production feature or runtime registration beyond native tests;
each public GameTest method is executed by the native runner under its exact id.

| Existing public interface method | Reachability or limitation |
| --- | --- |
| PipeFluidHandler.getTanks, fill, getFluidInTank, drain(int), drain(FluidStack) | CatalogFluidPipeRuntimeTest.nineChannelFillAndOverflowAndCopiesImmutable; quadrupleFillAndDrainNamedChannel |
| PipeFluidHandler.getTankCapacity, isFluidValid | Existing B04FluidPipeThermalGameTests.readAndSimulateArePure; not rerun as native in this stage. |
| pumpSource.getTanks | Unchanged; not individually exercised by this gas stage. |
| pumpSource.getFluidInTank | Unchanged; not individually exercised by this gas stage. |
| pumpSource.getTankCapacity | Unchanged; not individually exercised by this gas stage. |
| pumpSource.isFluidValid | Unchanged; not individually exercised by this gas stage. |
| pumpSource.fill | Unchanged; not individually exercised by this gas stage. |
| pumpSource.drain(int) | Unchanged; not individually exercised by this gas stage. |
| pumpSource.drain(FluidStack), restoreExactly | CatalogFluidPipeRuntimeTest.pumpRollbackReturnsOnlyTheMatchingOriginalChannel |
| pumpSource.close | CatalogFluidPipeRuntimeTest.pumpSessionRejectsClosedOrReplacedOwnership |
| drainTarget.fill, commit, close | DrainCoverOwnedTargetTest.catalogRollbackStaysOnOriginalChannelAndRestoresExactReceivedMask; anyIsOneOwnedPathAndDoesNotInventAReceivedDirection |
| cauldron adapter current | Unchanged; not individually attributed by this stage. |
| cauldron adapter set | Unchanged; not individually attributed by this stage. |

No structural clone, new framework, schema, registration family or production
class over 800 lines is introduced. The pre-existing large runtime receives only
the bounded leakage phase. The small catalog lookup is stateless and under 30
lines; existing contact fixture helpers are reused by native tests.

### Validation receipts

- Red admission test: the old gas-proof rejection failed the changed assertion
  at NativeTransportRuntimeTest line 62 (4 tests, 1 failure), before production
  changes. Raw `red-admission.log`.
- Focused core and transactional runtime suites passed (`focused.log`).
- First Java 21 full `./gradlew test build --no-daemon --console=plain` passed in
  5m11s: 56 tasks, 32 executed/24 UP-TO-DATE. XML: 5,357 tests in 1,076 suites,
  zero failures/errors/skips (core 2,377; NeoForge 2,596; migration 381;
  localization 3). Localization reused unchanged prior results. The final
  native-holder additions require the final candidate build receipt below.
- Four distinct new native methods passed: gasLeakNaturalTickerHasSourceRangeAndArmor,
  gasLeakChannelsCommitOnceAndRejectedPoolRestores,
  gasLeakNineChannelsAndDownstreamConserve and
  gasLeakPhysicalUnloadConservesPoolAndRemainingComponents. Range test ran again
  after adding universal armor. Five existing contact regressions passed:
  hotMovementContact, coldMovementContact, heatSuitContact,
  drainedPipeRetainsContactHeatThenCools and
  physicalUnloadRebuildResetsHeatAndDisablesOldContact.
- Native RCON driver binds each exact test id to structure metadata and checks
  the official pass/fail beacon after resetting the structure. Both server runs
  exited successfully. Initial RCON connection before readiness was refused;
  retry after the recorded RCON-ready line succeeded. Offline-server public-key
  fetch warnings are retained in raw logs; they did not prevent startup/tests.
- No generated/resource path changed and no datagen producer changed. No datagen
  rerun, Actions, security review, broad all-native pass or MP01 claim is made.
- Raw evidence directory: `/workspace/b04-gas-leak-evidence` (red/focused/full and
  final logs, native stdout/JSONL/metadata, source binding and XML receipts).

### Final candidate binding

Tested implementation commit: `1ffae03f318558844b6d15342dd1465864d02777`,
tree `ce29c64110577550a3b3c560558885d9d1a9b1e7`, based on scope merge
`f43640b00b19715b7f6819f84380c548a9cd5270` (origin/main rechecked unchanged).
Final full Java 21 `./gradlew test build` succeeded in 4m16s, 56 tasks:
7 executed/49 UP-TO-DATE. NeoForge tests reran for the updated native holders;
core/migration/localization reused their successful unchanged results from the
full run above. Aggregate remains 5,357 tests, zero failures/errors/skips.

Final JAR: 43,250,031 bytes, SHA256
`d6e511518ec21a4a07d8c363d3e5cf9e3563f14e8c25f8f20a6ca9bb047d8b8c`.
Non-doc `git ls-tree -r -z` listing SHA256:
`90764ae81fe7d29d2dbd70532249486e697a99bf51fe0e9a064614b1ffb3bc34`.
The subsequent receipt commit changes this report only. `source-binding.json`
records all twelve exact paths and unchanged resources; `final-receipt.json`
records per-module totals, JAR and tested tree. Per-module XML archives retain
raw test results. No pending implementation blocker; independent product review
and parent-managed merge remain required.

### B03 integration verification

Parent reported merged B03 world adapter #553 at
`ee44794f82435cea5cd57ecb136e2866babb2259` after the standalone candidate was
validated. Integrated it without conflicts in
`665b28f9170efb8a8805394508207a4bb979a32a`, tree
`cc806b4e6544e3331c3369324ab96d101230385c`. Its 24 paths are disjoint; relative
to this new main, B04 still changes exactly the registered twelve paths.

The first combined build failed because two Gradle invocations concurrently
compiled into the same build/classes directory: javac reported missing existing
class files while the other compile regenerated them. Raw failure is preserved
in `combined-test-build.log`; this is not reported as successful validation.
Stopped concurrent build work and completed native compilation before the
serial combined build below. No source workaround or unrelated edit was made.

Sound presentation is an explicit adaptation: modern lava-extinguish, volume
0.5/pitch 2, instead of the legacy UT.Sounds volume-1 client pitch sequence and
PacketSound two-tick client deduplication. No client audio audition or identical
legacy sound scheduling is claimed; see the gas-leak decision clarification.

Serial combined Java 21 `./gradlew test build` passed in 4m12s:
56 tasks, 7 executed/49 UP-TO-DATE. Total 5,364 tests in 1,080 XML suites,
zero failures/errors/skips: core 2,377; NeoForge 2,603; migration 381;
localization 3. NeoForge reran; unchanged other-module successful results reused.
All four new native methods passed again on combined commit `665b28f917` and
that dedicated server exited successfully. Five prior contact regression receipts
remain attributed to the preceding B04 product; no unrelated native rerun.

Combined JAR: 43,284,141 bytes, SHA256
`e94d080ef15312188a8bb1e2af8b39115c627a0c454e610cc1a22c7b4c72965a`.
Combined non-doc tree listing SHA256:
`18e761eda4aaf53039f055ccff47fe0346a7785cb22095a7a4bbdad6b19ceb8f`.
`combined-source-binding.json` confirms the twelve-path scope and zero B03 overlap
or generated/resource delta against `ee44794f8`. `final-receipt.json`, archived
XML, `combined-serial-test-build.log`, `native-combined.log` and
`native-combined-results.jsonl` retain exact results. Final receipt edits affect
only this report and the decision clarification, preserving tested product bytes.
The temporary compile-output conflict is resolved; no pending blocker.

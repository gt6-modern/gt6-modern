# B03 liquid-motor pure-core stage

### Task

B03 — eight liquid-motor definitions and source-faithful fuel consumption state.
Scope #545 merged as `988112e176cd30e314fb5ff6f4f65f88f258b2a0`.
This is **CORE_MODEL**, not delivery of a usable world machine or completion of B03.

### Changed

Six registered new files only: LiquidMotorDefinition, LiquidMotorState, their two
core test classes, B03LiquidMotorSourceParityTest and this report. No existing
owner/shared file, fuel registry, catalog, generator, resource or NeoForge code
changed. Definition lookup recognizes the eight existing identities, catalog
material/rate/efficiency/ENGINE/RU contract and rejects unrelated entries.
One state owns two semantic fluid quantities, stored energy, stopped/active flags
and the 64-bit activity history. It consumes existing FuelEntry values directly;
there is no parallel fuel registry, scheduler or generic generator framework.

### Legacy references

Pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregtech/loaders/b/Loader_MultiTileEntities.java:722–729`: 9147/Bronze16,
  9146/ArsenicCopper16, 9145/ArsenicBronze24, 9148/ANY.Steel32, 9149/Invar64,
  9197/Ti128, 9198/TungstenSteel256, 9199/Ir512; efficiency10000, FM.Engine,
  output RU. Each tank capacity is ten times its output rate.
- `gregtech/tileentity/energy/generators/MultiTileEntityMotorLiquid.java`:
  readFromNBT2, onTick2, onToolClick2, fluid fill/drain/funnel/tap methods and
  on/off/activity contracts. Classification: TRANSLATE_MODEL for state,
  KEEP_LOGIC for fuel arithmetic/order; platform methods remain REWRITE_PLATFORM.
- `gregapi/tileentity/behavior/TE_Behavior_Active_Trinary.java:check`:
  history shifting and inactive/continuous/intermittent visual state.
- `gregapi/recipes/Recipe.java:getAbsoluteTotalPower`: absolute rate*duration.

Current ENERGY_MODEL and LEGACY_MODERN_API_DIVERGENCE separate native packet
semantics from platform APIs. No Minecraft/NeoForge type enters the new core.

### Behavior preserved

Tick emits/debits one positive rate-sized RU packet from prior stored energy
before burning. The debit does not wait for a receiver acknowledgment: rejected
or unconnected offers are intentional source loss. Below twice the rate, while
not stopped, fitting fuel/output transactions repeat until threshold, input
shortage or output capacity. Yield is floor(absoluteFuelValue*efficiency/10000).
Only the first source fluid output is used. Zero-yield fuel still terminates by
consuming its finite positive input quantity. Output identity/capacity is checked
before spending input.

Stopped machines still admit legal fuel and discharge already-paid energy;
stopping only prevents combustion. Normal drain is output-only. Tap and plunger
prefer output, otherwise input; simulations leave state unchanged. Unknown fuel
is cleared when the source checks for fuel; insufficient known fuel is cleared
only when the prior activity history is zero. Activity resets only at the source
combustion-check points, including its retained active flag when the buffer is
high or the machine is stopped.

`tick()` returns a family-qualified EnergyPacket offer and accounting quantities.
The future host must deliver that offer, then perform rear-neighbor exhaust
transfer and, only after checking gas phase plus collision, call `ventOutput`.
This boolean is an explicit platform decision, not a core world query. Bounded
output drains can represent accepted neighbor transfer. This stage does not
implement capability transactions, recipient rollback or actual gas venting.

### Intentional differences

Version1 Snapshot is an immutable modern semantic value, not old NBT. Empty
fluid slots are null; restore checks schema/identity/capacity/nonnegative energy
before changing state. It retains unknown fuel identities so the source cleanup
rule can handle a removed fuel. The legacy activity helper's save method reads
from its argument instead of writing; this bug is not reproduced. The snapshot
preserves history coherently under the repository's versioned-state policy.
This is no new gameplay rule or claim of world-save compatibility.

### Validation

Initial red compile demonstrated the missing classes. Focused tests then passed;
a self-check found reference comparison of the FuelMapId value object. Added
`equalFuelMapIdentifiersDoNotRequireSingletonIdentity`, captured its failing XML,
then corrected to value equality. The in-flight preliminary full run was stopped
(exit143) before correcting production; it is not final acceptance evidence.

Final focused156 tests/3 XML PASS. Full Java21 `./gradlew build test --no-daemon
--stacktrace` PASS:5350 tests/1075 XML, zero failures/errors/skips. Core,
migration and NeoForge test tasks executed; unchanged localization was reused.
No world/native result is claimed by these JVM checks.
Raw logs/XML and source binding are retained under
`/workspace/scratch/b03-liquid-motor-core`; parent receives the archive checksum
and exact tested commit/tree. Full checks exercise existing NeoForge regressions
but do not imply this core has been wired into any native machine. No datagen,
new native/world tests, graphical client, process restart, Actions or separate
security review was run for this core-only stage.

### Documentation updated

This stage-specific report only. No aggregate LEGACY_MAPPING, DECISIONS,
PARITY_MATRIX or CLAIMS update is included in the product change.

### Test reachability

All methods below refer to actual invocations, not imports. Record accessors are
immutable data accessors with no additional behavior; snapshot/tick accessor
values are asserted by the state tests.

| Production member | Test class and method |
|---|---|
| LiquidMotorDefinition constructor | LiquidMotorDefinitionTest.invalidDefinitionParametersAreRejected; LiquidMotorStateTest.efficiencyUsesFloorAndOnlyTheFirstExhaustEntry |
| all / byLegacyId / forEntry | LiquidMotorDefinitionTest.eightPinnedDefinitionsMatchTheExistingCatalog; unrelatedCatalogEntriesAreNotLiquidMotors |
| tankCapacity / fuelMap / identity-material-rate-efficiency accessors | LiquidMotorDefinitionTest.eightPinnedDefinitionsMatchTheExistingCatalog |
| LiquidMotorState constructor(definition) | LiquidMotorStateTest.everyReviewedFuelActuallyBurnsInEveryTier (136 combinations) |
| constructor(definition, fuels) | LiquidMotorStateTest.wrongFuelMapIsNotAccepted; equalFuelMapIdentifiersDoNotRequireSingletonIdentity; zeroYieldAndNoExhaustRecipesRemainBoundedByPaidFuel |
| definition | LiquidMotorStateTest.invalidSnapshotRestorationIsAtomic via saved fixture identity |
| snapshot / restore | LiquidMotorStateTest.snapshotsContinueExactlyLikeUninterruptedExecution; invalidSnapshotRestorationIsAtomic |
| fill | LiquidMotorStateTest.simulationCapacityAndFluidIdentityAreRespected; twoValidFuelTypesCannotMixAndHighBufferKeepsSourceActiveFlag; stoppedMotorStillAcceptsFuelButDoesNotBurnIt |
| drainOutput | LiquidMotorStateTest.fullOrDifferentExhaustPreventsAnyFuelDebit; simulationCapacityAndFluidIdentityAreRespected; snapshotsContinueExactlyLikeUninterruptedExecution |
| tapDrain / plunge / ventOutput | LiquidMotorStateTest.tapAndPlungerPreferOutputAndVentUsesExplicitPermission; simulationCapacityAndFluidIdentityAreRespected |
| setStopped | LiquidMotorStateTest.stoppedMotorStillAcceptsFuelButDoesNotBurnIt; emitsBeforeRefillingAndDebitsEvenWithoutReceiver |
| activity | LiquidMotorStateTest.activityHistoryMatchesContinuousIntermittentAndStoppedSourceStates |
| tick | LiquidMotorStateTest.everyReviewedFuelActuallyBurnsInEveryTier; emitsBeforeRefillingAndDebitsEvenWithoutReceiver; fullOrDifferentExhaustPreventsAnyFuelDebit; unknownFuelClearsButInsufficientKnownFuelWaitsForInactiveHistory; efficiencyUsesFloorAndOnlyTheFirstExhaustEntry; zeroYieldAndNoExhaustRecipesRemainBoundedByPaidFuel |

B03LiquidMotorSourceParityTest's three methods independently pin loader values,
source ordering/tank/exhaust rules and activity history; source-text checks are
not substituted for behavior tests. Test fixtures use local FuelMap values for
branches absent from the current one-mB reviewed fuels and never mutate globals.

### Duplication

No structural clone. The fuel motor differs from SteamTurbine in fuel transactions,
energy ordering, stopping and exhaust, so it does not copy turbine conversion or
persistence logic. It reuses existing value types/FuelMap; the local tank subtraction
helper is a small stateless operation. No new production class exceeds800 lines.

### Risks / TODO

No actual block/BE registration, old-outer-ID recovery, cover/packet/fluid
capability, funnel/tap world transaction, physical unloading/process restart,
recipe/player acquisition, material tint, model-state feedback or real downstream
consumer was implemented. These are explicit next integration work requiring a
separate shared-file scope; successful core tests do not satisfy them. Existing
52 axles,15 turbines and13 gearboxes remain untouched. B03 remains incomplete.

### Next task

Parent ordinary Codex review of the exact tested product head, then merge/verify.
The later eight-machine integration needs its own approved ownership window;
blocked Lead/#520 presentation work is not a prerequisite for this core delivery.

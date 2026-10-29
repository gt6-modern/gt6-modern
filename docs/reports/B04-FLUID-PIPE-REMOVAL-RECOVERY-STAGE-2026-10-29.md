# B04 ordinary catalog fluid-pipe removal recovery — scope and evidence

Historical scope proposal approved in #556, merged
`a62f4b92385002d5fc2990cc6dc43018312f0542`; product authorized by parent. Original base main: `cf64fbde15a56668c7977deefe60fd8bfa784fb9`.
Gas-leak #554 is merged at `6784ef3d7fa4e2808b9dbf0db450e9325d2aca49`.
Scope branch: `agent/dot/b04-removal-recovery-scope-20261029`.
Future product branch: `agent/dot/b04-removal-recovery-20261029`.

## Concrete source gap

Pinned `gregapi/tileentity/connectors/MultiTileEntityPipeFluid.breakBlock:431–444`
first moves channel contents into connected neighbors, respecting output-side
and drain-cover rules, then calls `GarbageGT.trash(mTanks)` for the remainder.
`gregapi/data/CS.GarbageGT:1419–1445` deposits that remainder into the global fluid
garbage collection; it is not unconditional deletion.

Modern `CatalogTransportBlock.onRemove:271–290` already invokes
`CatalogFluidPipeRuntime.flushOnRemoval`. That method attempts neighbor transfers,
then `drainDiscard:738–757` deletes the remaining fluid without pool accounting.
Replace this remainder step only, preserving current neighbor-transfer behavior,
side/cover policy, loaded-neighbor checks and existing removal callback ordering.
Remainder recovery is not additional flow throughput: retain the source distinction
between neighbor movement counted as transfer and final trash disposal.

Reuse ComponentFluidPipeTank's existing debit/restore transaction and
EnderGarbageFluidPool.deposit. Preserve complete component identity, long quantity
accounting through existing bounded int slices and pool saturation/void-excess
semantics. No new pool, schema, scheduler, queue or ownership framework.

## Owned-session reachability and bounded promise

Production callgraph inspection finds no ordinary pipe-removal path holding a
pool session across disposal:

- Removal -> flushOnRemoval -> transferSlices -> TransactionalFluidTransfer.move
  invokes ordinary destination IFluidHandler.fill; it does not open pool sessions.
- A neighboring CatalogEnderGarbageBinRuntime.fluids.fill calls the pool's ordinary
  fill directly (runtime lines 245–256), without session ownership.
- Pool owned sessions originate in garbage-bin funnel and garbage-dump tap/nozzle
  adapters. FluidFunnelBlock.activate, FluidTapBlock.activate and
  FluidNozzleBlock.activate enclose them in synchronous try-with-resources. They
  do not retain sessions across ticks or enqueue block removal.
- Funnel/nozzle held-container operations mutate copied containers and player
  inventory. Tap top-open registered targets mutate tank storage.
- Tap's empty-hand cauldron operation can set a cauldron block while its source
  session is open. CatalogTransportBlock.neighborChanged only requests a drain
  update and refreshes connections; DrainCoverHosts.blockUpdated:54–57 only marks
  work. Connection refresh changes same-block properties, whereas onRemove requires
  a different block. It does not synchronously remove the pipe.

Ordinary server interactions therefore release these sessions before a separate
player removal runs. This is a bounded claim about inspected production callers,
not arbitrary external capability callbacks or manually held public sessions.

Keep EnderGarbageFluidPool's session guard unchanged: its funnel rollback restores
a prior quantity, so bypassing ownership would corrupt another operation. If the
recovery helper receives rejection, restore its exact debit, return zero recovered
and leave the pool unchanged. This negative behavior does NOT prove that a pipe
already being destroyed retains fluid, cancel removal, or establish unconditional
recovery under unsupported reentrant callers. No speculative pool redesign is
required for the ordinary production path established above.

## Exact seven-path product window

1. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
2. `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipeRemovalRuntimeTest.java` (new)
3. `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeRemovalGameTests.java` (new)
4. `docs/LEGACY_MAPPING.md`
5. `docs/PARITY_MATRIX.md`
6. `docs/DECISIONS.md`
7. `docs/reports/B04-FLUID-PIPE-REMOVAL-RECOVERY-STAGE-2026-10-29.md`

CLAIMS is scope-registration only, parent-serialized, not an implementation path.
CatalogTransportBlock, ComponentFluidPipeTank and EnderGarbageFluidPool remain
read-only dependencies. Do not alter gas leakage, thermal sampling, contact damage,
ordinary distribution algorithms, admission guards, foam, meltdown, acid/plasma/
magic hazards, B12 chemistry, MP01 or any B03/Lead/#520 shared entry point.
The B03 motor acquisition window on current main is disjoint; preserve its row
and all other owner rows verbatim. This stage does not complete B04.

## Acceptance

- Red test demonstrates lost ordinary-removal remainder before the change.
- Unit tests cover exact component identities, short/full debit, pool rejection
  with exact helper rollback and pool unchanged, repeated helper invocation,
  and existing long-quantity/saturation behavior where reachable. Do not present
  a manually held pool session as an observed normal destruction path.
- Native player removal uses actual registered pipe blocks and fluid. Cover no
  neighbor, partially accepting neighbor, adjacent garbage bin and one/four/nine
  channels; assert original quantity equals neighbor receipt plus pool recovery,
  with no second credit from repeated/stale invocation. Keep output-side/cover
  restrictions and component separation. Use existing fixtures rather than a new
  test framework. Normal removal must actually dispatch onRemove, not just call
  the runtime helper.
- Verify the existing pool's save/load representation preserves recovered
  components and quantities. A serialization round trip is not a JVM restart.
  Preserve existing unload behavior; do not change it or force unrelated native
  lifecycle reruns for this removal-only stage.
- Run focused tests, relevant native acceptance, full Java 21 cloud test/build,
  exact scope/generated stability checks and method-level reachability reporting.
  Preserve raw logs/XML and tested head/tree/JAR binding. Independent product
  review remains required. No Actions/security review or waived #519 long native.

## Scope-only validation

This proposal changes only CLAIMS and this report. No product/resource changes;
no new full-build result is claimed. Gas-leak #554's 5,364-test combined receipt
remains attributed to its exact tested product, not to new removal behavior.

## Implementation candidate

Only the seven registered paths change. The sole production file is
CatalogFluidPipeRuntime: flushOnRemoval retains its neighbor-transfer loop, then
recovers the remainder through the existing tank session and pool deposit. A
current-host check rejects removed/replaced cached runtimes. Each accepted debit
is counted once; rejection restores that exact debit. Recovery does not inflate
the transfer sensor. Existing pool ownership, schemas, saturation and component
matching remain unchanged. No new core logic or registration is needed.

The native red test used an actual ServerPlayer in survival with an embedded
connection, called player.gameMode.destroyBlock, verified world removal, then
failed exactly at missing remainder credit. It is not the always-creative mock
helper. These actors prove native server interaction, not independent MP01.
Pool persistence tests are serialization round trips, not JVM restarts.

### Method reachability

CatalogFluidPipeRuntime is package-private and its outer methods are not public.
Both changed methods and the public methods of its unchanged adapters are listed
explicitly; imports or parameter types do not count as coverage.

| Method | Test class.method / limitation |
| --- | --- |
| flushOnRemoval | B04FluidPipeRemovalGameTests.removalSingleChannelNoNeighbor; removalFourChannelsNoNeighbor; removalNineChannelsNoNeighbor; removalPartialNeighborBeforeRecovery; removalNeighborGarbageBinConserves, all via player removal and unchanged block onRemove; repeated stale invocation also checked |
| recoverRemovalRemainder | B04FluidPipeRemovalRuntimeTest.namedRemainderDepositsOnceWithoutTransferInflation; rejectedHelperRestoresExactDebitButDoesNotClaimRemovalCancellation; realLongCapacitySlicesAndExistingSaturationSurvivePoolSaveLoad |
| PipeFluidHandler.getTanks, fill, getFluidInTank, drain(int), drain(FluidStack) | CatalogFluidPipeRuntimeTest.nineChannelFillAndOverflowAndCopiesImmutable; quadrupleFillAndDrainNamedChannel |
| PipeFluidHandler.getTankCapacity, isFluidValid | Existing B04FluidPipeThermalGameTests.readAndSimulateArePure; not attributed as a new native run here |
| pumpSource.getTanks | Unchanged; not individually exercised by this stage |
| pumpSource.getFluidInTank | Unchanged; not individually exercised by this stage |
| pumpSource.getTankCapacity | Unchanged; not individually exercised by this stage |
| pumpSource.isFluidValid | Unchanged; not individually exercised by this stage |
| pumpSource.fill | Unchanged; not individually exercised by this stage |
| pumpSource.drain(int) | Unchanged; not individually exercised by this stage |
| pumpSource.drain(FluidStack), restoreExactly | CatalogFluidPipeRuntimeTest.pumpRollbackReturnsOnlyTheMatchingOriginalChannel |
| pumpSource.close | CatalogFluidPipeRuntimeTest.pumpSessionRejectsClosedOrReplacedOwnership |
| drainTarget.fill, commit, close | DrainCoverOwnedTargetTest.catalogRollbackStaysOnOriginalChannelAndRestoresExactReceivedMask; anyIsOneOwnedPathAndDoesNotInventAReceivedDirection |
| cauldron adapter current | Unchanged; not individually attributed by this stage |
| cauldron adapter set | Unchanged; not individually attributed by this stage |

The new native holder contains only tests; each public GameTest method is run by
its exact native id. No structural clone, new state/persistence framework, or new
production class over 800 lines is introduced. Existing helpers are reused; the
already-large runtime only replaces its bounded removal-remainder step.

### Validation progression

Implementation base: `a62f4b92385002d5fc2990cc6dc43018312f0542` (#556).
Native red `removalSingleChannelNoNeighbor` failed specifically at the missing
pool remainder credit after actual survival-player removal; raw native-red.log
and native-red-result.jsonl preserve it. Focused three-test unit suite passed.

First implemented native pass reached all recovery/neighbor assertions, then
all five cases failed an incorrect fixture assumption that a second
ServerPlayerGameMode.destroyBlock call on air returns false. The engine can
return true without changing air. Corrected the fixture to perform the second
call and assert air plus unchanged pool accounting. No production workaround.
Both the initial failures and corrected receipts are retained.

### Final validation and binding

Validated implementation commit `500b19e3f1bcc7e9f428a2b1f1a0f861986d3795`,
tree `0cb4c875466e748120b9c00817d805d09295ec64`, based on
`a62f4b92385002d5fc2990cc6dc43018312f0542` (origin/main rechecked unchanged
before final push). Final receipt commit changes this report only.

- Java 21 full `./gradlew test build --no-daemon --console=plain` passed in
  4m08s: 56 tasks, 7 executed/49 UP-TO-DATE. 5,367 tests in 1,081 XML suites,
  zero failures/errors/skips: core 2,377; NeoForge 2,606; migration 381;
  localization 3. NeoForge tests executed; unchanged other-module successful
  results were reused. Trust uses the environment CA store, not disabled TLS.
- All five new native player-removal methods passed after the fixture correction.
  Four existing gas-leak native regressions passed: natural ticker range/armor,
  channel rejection, nine-channel/downstream conservation, and physical unload.
  Dedicated server exited successfully. Driver bound exact test ids to structure
  metadata and reset/check official pass/fail markers; no all-native claim.
- Exactly seven registered paths differ from the base. No generated/resource
  delta, registration/provider change or datagen run. No B03 active path changed.
- JAR: 43,288,995 bytes, SHA256
  `89dd95ba970101244165376b1eb3adb706a4376138fa47c4f67c458bf46934be`.
- Non-doc `git ls-tree -r -z` listing SHA256:
  `fd400684aecb072c97c03f51e96b42301c3194c474afbc6954cea514875618d1`.

Raw evidence: `/workspace/b04-removal-evidence` contains red/focused/full logs,
initial fixture-failure logs, final native JSONL/metadata, source-binding.json,
final-receipt.json and per-module XML archives. Final documentation head is
bound to the same tested product. No pending blocker; independent product
review and parent-managed merge remain required. No whole-B04, restart or MP01
completion claim; foam/meltdown and other hazard work remain separate.

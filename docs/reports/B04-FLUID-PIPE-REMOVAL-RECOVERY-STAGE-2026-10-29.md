# B04 ordinary catalog fluid-pipe removal recovery — scope proposal

Status: documentation only. Product work awaits independent scope review, merge
and parent handoff. Base main: `cf64fbde15a56668c7977deefe60fd8bfa784fb9`.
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

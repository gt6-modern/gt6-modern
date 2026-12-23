# B04 fluid GameTest identity and shared-pool scope — 2026-11-04

Base main `81335769f19f94429b50c52dea7c3cd5a3f0ebb2`; existing B04 owner
GPTdot. This registers maintenance of two existing tests, not a new delivery
package or B04 completion. No test implementation is authorized until this
registration is independently reviewed, merged and synchronized.

## Exact implementation window

1. `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeThermalGameTests.java`
2. `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04EnderGarbageFluidGameTests.java`

Only the named tests, their necessary local fixture helpers/imports and a
source-bound validation update to this report are in scope. Registration also
updates the existing B04 entry in `docs/COORDINATION/CLAIMS.md` in the parent
serialized window. No runtime, registration, template or other product path is
included. Escalate a demonstrated product defect or additional required path
before expanding scope; preserve all other owners and #537.

## Observed contracts and requirements

`duplicateTickAtSameGameTimeIsNoOp` constructs an independent runtime and
passes a different placed owner. Current `tickServer` explicitly rejects
`owner.fluidPipeRuntime() != this` before time, dirty or temperature changes.
Exercise duplicate time against the actual placed owner's runtime and preserve
an explicit foreign-runtime no-op/identity-protection control. Preserve meaningful
state, temperature and dirty-notification assertions; establish an equivalent
observable for the actual owner rather than deleting a requirement.

`realFunnelTapAndNozzleConsumeAndProduceHeldContainers` uses real placed
attachments and the save-global pool. `EnderGarbageFluidPool.first` prefers
non-gas for taps and gas for nozzles in existing entry order, so freshly added
water and nitrogen need not be selected when other entries exist. Preserve real
funnel/tap/nozzle use, exact selected identity/amount and bucket conservation,
with an independent positive held-container fixture when preexisting selected
media cannot fill a bucket. Never clear, reorder or drain unrelated pool rows;
unique owned fixtures and their cleanup must not alter other users' data. Test
fresh and pre-populated pool cases. Do not narrow unrelated Bronze/nozzle behavior.

## Verification

Run Java 21 compile, required complete `test`/`build`, and individually bound
native tests for both corrected methods and relevant owner identity, pool,
attachment and rollback regressions. Check unique method IDs and record precise
source head/tree, commands, terminal results and retained failure logs. Exercise
pre-populated foreign gas and liquid without removing them. Run native servers
only in the parent-assigned JVM window with isolated world/ports. Report full
GameTest and multiplayer honestly; do not call stage acceptance B04 completion.

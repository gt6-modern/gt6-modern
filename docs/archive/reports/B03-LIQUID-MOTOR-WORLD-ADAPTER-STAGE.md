# B03 liquid motor world adapter stage

## Boundary and source

This is the 24-path world-operation stage registered in #550, based on main
`f43640b00b19715b7f6819f84380c548a9cd5270` (including B04 #551 and the
subsequent docs-only gas-leak scope). It does not
complete B03 or supply motor manufacturing recipes. Motors, fuel, compatible
axles and pumps are supplied interfaces; the native test pays placed block items
and consumes real fuel through actual registered tickers. Material tint remains
later work. Existing models provide orientation/activity and existing cover
rendering; no #520 provider or B04 runtime is changed.

Pinned legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `src/main/java/gregtech/tileentity/energy/generators/MultiTileEntityMotorLiquid.java`:
  `onTick2`, fill/drain/funnel/tap, plunger/magnifier, facing, activity and save state.
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java`: eight registrations
  9145–9149, 9197–9199, source rate/efficiency and crafting boundary.
- Existing #548 LiquidMotorDefinition/LiquidMotorState retain pure source logic
  (`KEEP_LOGIC` / `TRANSLATE_MODEL`); this stage adds `REWRITE_PLATFORM` world,
  capability, registry and versioned semantic save adapters.

One LiquidMotorState owns fuel, exhaust, energy and activity. The adapter emits
front RU, transfers rear exhaust, then vents remaining gas only at a clear rear
collision shape. Stopped motors still admit fuel and spend buffered output;
rejected output still costs the offered packet. Ordinary fluid views drain only
exhaust, while explicit taps select exhaust before input. Attachment transactions
reserve the same state and can roll back the exact rejected amount. Component-
bearing fuel is rejected rather than silently stripped by a semantic conversion.

Old generic machine outer IDs dispatch to the new owner. Valid paid covers survive;
unbacked generic energy is retained opaquely, never credited as fuel or new energy.
Malformed identity/state/cover payloads remain opaque and inactive. Modern semantic
NBT is versioned; this is not 1.7.10 raw-save compatibility. No new gameplay
exception or decision is introduced. Existing stack sizes and catalog identities
are unchanged.

## Test reachability

Abbreviations below name concrete classes and methods, not imports or references.

- **R** = `LiquidMotorRegistrationTest.dedicatedTypeHasExactlyEightSourceIdentitiesAndEveryFacingCreatesDedicatedOwner`
- **S** = `LiquidMotorBlockEntityTest.burnedFuelAndExhaustResumeWithIdenticalNextTickAcrossAllTiers`
- **O** = `LiquidMotorBlockEntityTest.oldGenericOuterIdPreservesPaidCoversWithoutConvertingOpaqueEnergyToFuel`
- **F** = `LiquidMotorBlockEntityTest.foreignFutureAndMalformedCoversRemainOpaqueRatherThanErasePaidItems`
- **L** = `LiquidMotorBlockEntityTest.malformedOldPaidCoverCannotBeSilentlyDiscardedDuringGenericMigration`
- **D** = `LiquidMotorFluidAccessTest.detachedOwnerNeverExposesOrMutatesTanksThroughRetainedViews`
- **C** = `LiquidMotorCoverRendererRegistrationTest.actualClientBootstrapRegistersLiquidMotorCoverRenderer`
- **N** = `B03LiquidMotorGameTests.eightPaidMotorsNaturallyBurnFuelThroughAxlesIntoCompatiblePumps`
- **T** = `B03LiquidMotorGameTests.fluidTransactionsStopExhaustAndStaleCapabilitiesConserveActualFuel`
- **P** = `B03LiquidMotorGameTests.paidToolsSixFacingsAndCoverPolicyKeepMotorAuthority`
- **E** = `B03LiquidMotorGameTests.actualRearTankReceivesBurnedExhaustBeforeAnyGasVenting`
- **U** = `B03LiquidMotorLifecycleGameTests.physicalChunkUnloadRestoresFuelEnergyExhaustAndPaidCover`
- **A/B** = `B03LiquidMotorLifecycleGameTests.prepareLiquidMotorProcessRestart` /
  `verifyLiquidMotorDistinctProcessRestart` (distinct JVMs, persisted marker).

| Production class / changed member | Exercising method |
| --- | --- |
| LiquidMotorBlock entry constructor, entry, newBlockEntity | R, N |
| LiquidMotorBlock placement, ticker, render/state shape | N; R covers all six states; observed client below |
| LiquidMotorBlock tool/cover interaction bridge | P, U |
| LiquidMotorBlock codec-only null-entry constructor | Serialization factory boilerplate; no world fixture uses a null catalog entry |
| LiquidMotorBlock onDestroyedByPlayer | P actual survival destruction; F/L establish unreadable owner; direct unreadable destruction branch remains limited |
| LiquidMotorBlockEntity constructor, state | R, S, N |
| LiquidMotorBlockEntity hasUnreadableState | O, F, L |
| LiquidMotorBlockEntity supportsAttachment, canInstallAttachment | P, U paid cover installation |
| LiquidMotorBlockEntity setMachineOn | T |
| LiquidMotorBlockEntity emitsEnergyTo, nativeEnergyHandler | P, N |
| LiquidMotorBlockEntity fluidHandler | N, T, D, U |
| LiquidMotorBlockEntity openFluidFunnelTarget | T, D |
| LiquidMotorBlockEntity openFluidTapSource | T, D |
| LiquidMotorBlockEntity serverTick | N registered ticker, T, E, U, A/B |
| LiquidMotorBlockEntity protected persistence and old factory recovery | S, O, F, L, U, A/B |
| LiquidMotorBlockEntity tool implementation | P |
| LiquidMotorFluidAccess constructor, getTanks, getTankCapacity, getFluidInTank, isFluidValid | D; T real views |
| LiquidMotorFluidAccess fill(FluidStack, FluidAction) | N, T, D |
| LiquidMotorFluidAccess fill(FluidStack, boolean), removeExactly | T |
| LiquidMotorFluidAccess drain(int, FluidAction), restoreExactly | T |
| LiquidMotorFluidAccess drain(FluidStack, FluidAction) | T typed output simulation, D denied path |
| LiquidMotorFluidAccess close | T try-with-resources; subsequent ordinary fill proves release |
| Gt6Blocks eight-entry dispatch / Gt6BlockEntities type | R, N |
| Gt6BlockEntities old machineFactory motor dispatch | O |
| Gt6MachineCapabilities new fluid/RU registrations | N, T, P |
| CoveredEnergyBlockEntity coverMachineId motor case | O, U, A/B |
| CatalogAxleRuntime canConnect motor producer branch | N actual paid axle placement |
| Gt6Client renderer registration | C and observed client below |

Only changed hunks of shared production classes are claimed here. Existing
unrelated public methods retain their existing mappings. The two new GameTest
classes are acceptance drivers, not a second gameplay implementation. Generated
blockstates are covered by exact semantic diff and double generation.

## Duplication and ownership

No second motor state machine, tank store, renderer or network framework is added.
The small block/registration adapters follow existing platform interfaces. The
motor-specific persistence validates its own semantic fields and uses existing
cover/old-energy readers. No new production class exceeds 800 lines. Six existing
shared code paths contain only the registered motor hunks; B02/B04/Lead and #520
windows remain untouched.

## Validation and evidence

Final Java 21 `./gradlew build test --no-daemon --stacktrace` passed on the
synchronized candidate: **5,359 tests, 1,079 XML, zero failures/errors/skips**.
The final run executes NeoForge tests after the native-fixture corrections;
unchanged core/migration/localization results are Gradle UP-TO-DATE, already
executed or reused with unchanged sources in the preceding successful full run.
Focused adapter run: **7 tests / 4 XML**, all passed. B04 #551's two added tests
are included in the aggregate. Final native: **7 named cases**, including both
phases of the actual two-JVM restart. No GitHub Actions run is claimed.

Final results and source binding are recorded with the tested commit in the PR
receipt and `/workspace/scratch/b03-liquid-motor-world/result.json`. Raw logs, XML,
RCON responses, per-process markers and screenshots remain in that evidence root.
A build result is not native execution; an NBT unit roundtrip is not chunk reload
or process restart. The latter two have separate named native cases above.

Preserved initial outcomes:

- Registration red test failed before the dedicated host/types existed.
- Old malformed paid-cover regression failed before strict preflight validation.
- First native all-tier chain used the existing 64 RU bronze axle fixture and
  failed at 128 RU. The source overload rule was correct; final fixture pays a
  catalog titanium axle rated 1024 RU, leaving transport logic unchanged.
- The first paid-tool native fixture used action name `magnifyingglass` as an item
  path; corrected to the actual `magnifying_glass` registry identity.
- Concurrent full testing/client startup exhausted the 16 GiB cgroup: server exit 137,
  memory.events recorded oom_kill 1. Completed native receipts remain valid; later
  server/client validation is serialized and the failed launch is retained.
- An intermediate new-tool native test compile used a protected cover helper;
  corrected to inspect the public attachment component. It was not a test pass.

Data generation first pass changes only eight registered blockstate files,
adding four up/down idle/active variants each. Existing horizontal variants and
models are identical. Second pass writes zero payload changes. No translations,
recipes, models, textures or unrelated derived ledgers are regenerated differently.

### Final bounded native run

| Mapping | Result observed UTC on 2026-10-29 |
| --- | --- |
| N — eight paid motor/axle/pump chains | PASS 21:05:19 |
| T — transactions, stopping, venting, stale handles | PASS 21:05:20 |
| P — six-facing paid tools, cover, authority, destruction | PASS 21:05:21 |
| E — actual rear tank receives conserved exhaust | PASS 21:05:22 |
| U — physical chunk eviction/disk restoration | PASS 21:05:25 |
| A — bounded persisted restart preparation | PASS 21:05:26 |
| B — distinct JVM exact-state recovery and continuation | PASS 21:11:19 |

Final process UUIDs: preparation `5071f9ea-c76f-4c21-8948-862aeb6aeca3`,
verification `0a03c07c-8aba-4e51-b286-fa8935fa5c43`. Raw per-case timestamps and
result paths are in `native-pass-receipt.json`, `native-final-a/native-rcon.json`
and `native-final-b/native-rcon.json`; the final server logs contain the process
markers. All 23 product/test/generated source hashes stayed identical between
these runs and synchronization of docs-only main `f43640b00`.

## Observed client scope

Java 21 NeoForge client, Xorg dummy display/Mesa software rendering, 1280x720,
Chinese locale. `visual/six-facing-overview.png`, `up-facing.png` and
`down-facing.png` show loaded existing motor models, including vertical front
orientation. The native supplied-fuel chain remained the source of actual motor
state; no energy buffer was injected for the screenshots. The scene commands
rotate existing supplied motors and add viewing platforms after acceptance.

`visual/before-cover.png` and `paid-cover-installed.png` record actual survival
right-click installation from one supplied redstone emitter cover. Server readback
shows an empty player inventory and exactly one east-side cover on 9147; raw
receipt is `visual/paid-cover-receipt.json`. The installed cover is visible using
the existing renderer. This is one cover type at one viewpoint, not exhaustive
cover/light/texture-pack or material-color validation. A running motor was read
back during the cover observation; active/idle texture differences were not
separately compared pixel by pixel. Native tick state and the eight generated
variant contracts cover that logical transition.

## Remaining delivery boundaries

Motor acquisition/manufacturing and material tint are not delivered here. These
world fixtures are not proof of a fresh-world self-supply chain or all-family
presentation. B05 chemistry, B07 structures, B11 integration and MP01 remain their
own boundaries. Owner-waived #519 long native is not rerun or reported as PASS.

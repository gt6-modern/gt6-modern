# B01 dependency: Redstone Alloy crystallisation consumer — 2026-10-27

Status: implementation in progress; focused/full/native/review gates pending.
Scope #518 merged as `3605c2e66a8cc355897f56b5e9d0ae58f7455c0a` and exact CLAIMS
blob `294fcb02dff412829492178b1e913a9486b706d8` was synchronized before product
writes. B00 stays complete. Completed #511/#515 windows are released; B01/B02
remain active for this bounded prerequisite, not complete survival acquisition.

## Source and minimal change

Pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1`:
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java` L1437–1440:
  ordinary HU crystallisation crucibles20251–20254, bottom energy input.
- `src/main/java/gregtech/loaders/c/Loader_Recipes_Other.java` L682–689:
  six consumed noble-gas alternatives; source685 tiny Redstone Alloy dust1 +
  molten alloy560mB + gas1000mB -> boule1 in72000 ticks at numeric16/tick;
  source689 dust1 + molten5040mB + gas9000mB -> nine boules in648000 ticks.
- `src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java`
  cutter644/637: boule -> four gem plates; each plate -> eight tiny gem plates
  plus one tiny-dust residue. Retain all four residues from the full boule.

Only the catalog spelling `crystallisationcrucible` is normalized to the existing
published map `crystallisation_crucible`. Recipes, source timing, forms, runtime
processing/energy/transport, generator, registries and assets are unchanged.
No alternate ingredient or short recipe substitutes for the actual consumer.

## Native acceptance budget and boundary

One paid single-boule job spans independent JVMs. The prepare phase receives
exactly1600HU and advances100 ordinary world ticks, then starves with no energy
buffer. Save and remove its force ticket; assert actual chunk absence and old
block-entity removal, with no subsequent processing-chunk reload before stop.
The verify phase restores the same checkpoint in a different JVM, admits only
remaining1150400HU, and finishes the actual72000-tick recipe. The real cutter
then spends1216mBwater and38912RU over1216ticks to yield32tiny gem plates and
four tiny-dust residues. Stopped-world time earns no work. No manual ticking,
progress mutation, shortened recipe, or assumed tier speedup is allowed.

The actual machine tier, final implementation quantities and saved proof will be
reported after execution. Target runtime is about61minutes of normal20TPS work,
not duplicated full-hour manufacturing runs. Source689 and all four tiers get
unit/source admission coverage rather than a nine-hour native bulk repetition.

Noble gas, molten alloy/seed, machines and energy are explicitly supplied inputs.
This establishes the real previously unreachable consumer, not gas, alloy,
machine or energy acquisition. Cryo-distillation tower/provider work remains
outside this stage. No complete B01 survival or natural-resource claim follows.

## Validation and reachability

Pending implementation and exact method receipts. Focused tests, full test/build,
current-head ordinary review/CI, actual world processing and independent restart
are separate gates. A test class merely naming a production type is not coverage;
final report will map concrete methods and record untested boundaries.

The external observer verifies the requested exact GameTest metadata and actual
vanilla lime result. After the final completion callback it may reload only the
scaffold origin, never a prepared processing checkpoint or a repeated test. All
commands/responses and distinct process identifiers are retained. Any observer
failure remains a failure; separately recovered actual game proof is attributed
explicitly, never rewritten into the raw driver result.

## Duplication and remaining work

One narrow lifecycle fixture reuses existing material/capability interfaces. No
new production framework or structural clone is intended. Actual native, full
CI/review and exact method mapping remain pending. Broader B01 required providers
are unresolved; do not expand this claim to the cryo tower or whole B05/B07.

## Focused result and method reachability — 18:23 UTC

Fail-before: the new all-tier test failed its canonical-map assertion against the
old spelling. After the two-line alias, all ten `BasicProcessingConfigTest`
methods and all three `OtherLateSpecialtySourceParityTest` methods passed:
**13 tests, zero failures/errors/skips**, 25seconds. Raw logs/XML:
`crystal-core-before.log`, `crystal-core-after.log`, and matching external
`crystal-core-before-xml` / `crystal-core-after-xml` directories. No native class
compilation or full build is inferred from that core/migration command.

The only changed production class is `BasicProcessingConfig`:

| Method | Concrete coverage / boundary |
| --- | --- |
| `fromCatalog(MachineCatalogEntry)` | `BasicProcessingConfigTest.allFourCrucibleTiersAdmitActualRedstoneAlloyCrystalRecipesAndBindHuWork` tests all four actual20251–20254 catalog entries and twelve actual685/689 noble-gas recipes, missing inputs/fluids and insufficient recipe power. Existing nine config tests remain passing. |
| Compact constructor `BasicProcessingConfig(...)` | The same all-tier method constructs real configs through `fromCatalog` and asserts their limits; unchanged invalid-constructor branches are not newly exercised by this stage. |
| Record accessors `recipeMapId`, `acceptedEnergyType`, `minimumInputUnits`, `recommendedInputUnits`, `maximumInputUnits`, `efficiencyBasisPoints`, `parallelLimit`, `parallelDuration`, `timeUnit` | Every accessor is asserted in the same all-tier method. Generated record `equals`, `hashCode`, `toString` are pure DTO behavior, exempt from additional gameplay tests. |

Source coverage is independent, not claimed as native execution:
- `OtherLateSpecialtySourceParityTest.redstoneAlloyCrystalVariantsKeepExactSeedGasMoltenYieldAndDuration`
- `OtherLateSpecialtySourceParityTest.redstoneAlloyWaterCuttersKeepExactOutputsIncludingTinyDustResidue`
- Existing `.everySelectedSourceCallHasAtLeastOneReachableModernRecipe` remains unchanged.

Actual registration/runtime consumers are the new
`B02RedstoneCrystalSupplyLifecycleGameTests.prepareSuppliedRedstoneAlloyCrystallisationAfterActualChunkEviction`
and `.independentRestartFinishesRedstoneCrystalAndCutsTinyPlates`. These place
native20251/20061 machines and consume actual registered recipes on world ticks.
Their execution remains pending, not PASS. Tests supply twelve stacks of64
cobblestone only as declared output-blocking fixtures after recipe admission;
all768 blockers are returned to the checkpoint chest, never counted as output.
Only20251 is physically exercised; other tiers have focused admission coverage.
No new production class or structural clone is added; the single lifecycle test
is not a second production runtime. The existing production class stays109lines.

Native fixture compilation passed `:neoforge:compileJava` in36seconds, retaining
existing deprecation warnings (`crystal-native-compile.log`). No GameTest was run
by that compile command. Native actual processing/restart and exact-head full
hosted build/review remain pending at this publication checkpoint.

## First native attempt and fixture synchronization correction — 18:30 UTC

`crystal-attempt1` prepare failed at18:28:38 before any recipe inputs or paid work:
the fixture expected twenty observed remote-machine ticks after a fixed twenty
GameTest ticks. Chunk/ticker startup had not reached that observation yet.
Normal shutdown/exit0 at18:28:44 is not a native pass. Offline saved machine data
confirms IDLE, empty inventory/fluids and zero stored HU; no prepared checkpoint
or manufactured product existed. Raw logs/result/world are retained.

The correction changes only the initial fixture wait to await the same actual
`observedServerTicks() >= 20` condition. It does not lower the requirement, tick a
machine directly, write progress, alter recipe timing or change production code.
Fresh attempt2 is required after compilation/publication; the failed world is
not reset or reused. Exact-head full CI/review must follow the changed fixture.

Corrected fixture compilation passed in8seconds (`crystal-native-compile-startup-fix.log`); actual rerun remains pending.

## Unplanned executor interruption and same-world continuation — 19:28 UTC

Corrected prepare passed18:34:17 with actual100workticks/1600HU, empty buffer,
real chunk eviction and normal shutdown. Independent verify dispatched18:37:13,
but its executor/session disappeared after the last19:00:15 console/RCON record.
There is no terminal raw-driver result or normal shutdown; that original verify
is **incomplete, not PASS**. Original logs and world are preserved. The original
verify process UUID had not yet been persisted and is unknown, not reconstructed.

Read-only saved state at recovery: source685/helium PROCESSING27519/72000,
pending actualboule1, consumed inputs/fluids, stored38400HU, all twelve64-count
cobblestone blockers. Durable work plus energy equals478704HU; remaining payment
is673296HU. Any unsaved ticks/energy are unknown and receive no credit. A frozen
copy of the original saved regions/level.dat and hash receipt is retained in
`crystal-attempt2/verify/frozen-before-continuation/`. Region1177.1177 SHA256:
`0eef6d42467459ec99a43643e0cd309f03106d5bdcf91a020c32747aba473fce`.
Original exec session is unavailable; an unchanged-file nonblocking shared POSIX
world-session-lock probe confirmed no exclusive live world holder before launch.

The coordinator authorized only a native-fixture continuation, not a reset or
production change. The fixture retains its controlled100tick prepare contract.
It additionally validates the same prepared run/process markers, real pending
boule, consumed inputs, PROCESSING state, progress range, physical blockers and
nonnegative/bounded buffer. It derives already-paid durable HU from actual
progress×16+buffer, admits only the remainder, and requires the remaining real
world ticks. Existing buffered energy may legitimately advance work during
startup; progress plus buffer must conserve the same durable sum. No state,
progress, input or output is seeded to recreate the lost run.

The continued process logs its new UUID, prepare UUID/run, actual restored
progress/buffer/payment and extra-interruption flag. Final evidence must retain
those fields, exact1152000HU/38912RU totals and32tiny+4dust outputs. This proves
completion after an extra unplanned interruption, not an uninterrupted original
verify run. The fixture-only new head requires fresh normal review/full CI;
actual continuation is pending at this checkpoint.

Continuation fixture compile passed in9seconds (`crystal-continuation-compile.log`); this is not a native pass.

## Review P2 correction: independently bound replay receipt — 19:49 UTC

Review correctly rejected the first continuation's self-derived prior payment:
a forged high progress value could satisfy its bounds while minting energy credit.
The actual run entered with the frozen478704HU sum, but that observation did not
make the generalized test contract sound. It was gracefully stopped19:47:26;
its raw result is INTERRUPTED and excluded from final acceptance. Its original
world remains intact. A later refreeze exists for diagnostics but is NOT used to
set the acceptance expectation.

The corrected fixture requires three independent test parameters for recovery:
expected run, expected prepare-process UUID and expected paid HU. All must be
present, valid and equal to the restored identity/payment. The ordinary path
without those parameters still requires the original100progress/zero-buffer
controlled checkpoint and1600HU, independently. Negative assertions reject
forged71900progress/zero-buffer against478704HU and reject wrong run/prepare
identities; positive checks permit legitimate progress-to-buffer conversion.

Coordinator approved a clearly separate isolated replay using the immutable
**precontinuation** snapshot, not a reset of the original world. New case
`crystal-frozen-replay1` restores only the actual saved level metadata and complete
relevant scaffold/processing region files. The external runner verifies original
and restored hashes before first launch and supplies fixed receipt constants:
run`abf0c90b-8ae4-43a4-9afe-af446652fe91`, prepare process
`93518b3f-a86c-4dd7-bb4a-4700205ebc87`, paidHU478704, region hash
`0eef6d42467459ec99a43643e0cd309f03106d5bdcf91a020c32747aba473fce`.
It never derives an expected value from the candidate being validated. Other
terrain may regenerate from the saved seed; no resource-acquisition claim is made.
The original prepare result is retained with its original case attribution.

This replay must complete the original remaining work on normal ticks, preserve
all outputs/residues and exact source totals, and record a new independent process.
It is not the uninterrupted original verification run. Corrected fixture compile
passed in7seconds (`crystal-strict-continuation-compile.log`); fresh current-head
review/full CI and strict native replay remain pending. No production code changed.

## Durable actual-payment ledger correction (2026-10-27 20:30 UTC)

The strict isolated replay was interrupted again at 20:14:22 UTC with no terminal
result. Its saved 53,722 ticks plus 38,400 HU are diagnostic only: converting that
candidate state into a new payment receipt would be circular and is not accepted.
Neither this interrupted replay nor the earlier weak continuation is native PASS.

The registered native fixture now optionally writes an external, create-new v1
TSV payment ledger. The initial row identifies run, original prepare process,
current process and the independently pinned starting payment. Every subsequent
row records a monotonic sequence, the **actual successful capability.receive
return quantity**, and the cumulative payment incremented only by those returns.
Each append is forced to durable storage. No progress or buffer value is used to
calculate this cumulative payment. Production, source duration and energy
capabilities are unchanged; this is test evidence, not a general ledger framework.

A fresh explicitly isolated case starts from the original immutable 478,704-HU
snapshot. External observation stops each intermediate phase normally after about
12 minutes; intermediate phases are checkpoints, not PASS. Only after normal
shutdown may the independently summed ledger be compared with saved work plus
buffer, and that ledger sum passed as the next process's expected payment. A
crash between receive, ledger fsync and world save can leave a mismatch: such a
checkpoint is rejected, never repaired by deriving expected payment from the
candidate. Original interrupted worlds and receipts remain preserved.

The existing forged-71,900/zero-buffer and wrong-identity native negatives remain.
The final native test still requires all 72,000 actual work ticks, exact total
1,152,000 HU, actual cutters (38,912 RU, 1,216 water), 32 tiny plates and four tiny
dust residues, blocked output and no repeat. Compile validation and new exact-head
review/CI are recorded separately; this correction does not claim native PASS.

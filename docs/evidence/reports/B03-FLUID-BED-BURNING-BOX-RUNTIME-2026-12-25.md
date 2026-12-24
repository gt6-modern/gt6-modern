# B03 fluidized-bed burning-box paid fuel runtime — 2026-12-25

Scope: #912, source pinned GT6 3703e403. Exact 26 IDs 9000–9012 and 9050–9062, four actual representative runtime hosts. [Native red baseline](https://github.com/gt6-modern/gt6-modern/pull/911#issuecomment-8045920392) cold free HU and no world fluid or item ports, 0 actual paid charcoal/calcite. Independent liquid 1402 existing payment positive.

The dedicated runtime uses the existing 37 reviewed FM.FluidBed rows and separately owns material-form fuel slot, sole molten-calcite tank, output ash and deferred ash, paid heat and burning state. Actual payment matches both inputs before debiting either. Legacy rate/efficiency table, capacity=max(648mB,source rate), full-rate upper HU, low buffer threshold (2×rate), pending ash flush and open mouth, no generic free emitter. Native upper accepted heat and retained heat measured; unaccepted heat is spent per source. No arbitrary conversion from generic stored energy. Legacy no coolant timer; front igniter/extinguisher and cold hand access, five non-front item sides, standard cold drain and live exclusive tap/funnel reversible transaction.

PetCoke binding: reviewed fuel map says gt6modern:pet_coke; the canonical registered material catalog row is gt6modern:petroleum_coke (MT.PetCoke legacy ID 8390, matching pinned MT.java 1529), with block_dust, dust and dust_small forms. One local adapter mapping; no global alias, provider or fuel map changes. All 37 canonical row forms and ash capacities validated; actual extra representative PetCoke native test.

Scoped coexistence: FluidBed state differs from FM.BURN liquid/gas (paired item+fluid payment, deferred ash and source-specific capacity, no cooldown). Repeated host-side single-tank exclusive transfer/refund and identity-bound persistence envelope mechanisms are retained for this stage to avoid changing tested Liquid/Gas in its independently approved scope. Before adding another family using these generic mechanisms or modifying common transaction/refund/envelope behavior, register a dedicated extraction scope and preserve the independent domain states; reuse the same shared mechanics rather than add a third copy and re-run existing real liquid, gas and FluidBed cases. [DECISIONS D199](../../reference/DECISIONS.md#d199--b03-fluidbed-paid-runtime-bounded-host-transactionpersistence-coexistence).

No acquisition recipe, generated resource, shared acquisition provider, upstream supply, all 26 independent native runs, whole B03/MP01 claim.

## Actual acceptance

[Native receipt #918](https://github.com/gt6-modern/gt6-modern/pull/918#issuecomment-8047484010) contains the seven saved lime marker coordinates and marker/region SHA256; local native tree 209fcd9beb0c0bd46f6579cf8f8df918525f8cb4 (commit 51c5330d86d1ecc56a26cd235ff75883d96d87a0), initial draft tree 0b755a65bb1b6990718e62cafa7718623ad485cd (remote 28a53429b9857eface1dcdb7ed060aa53dc79666) includes scope #915 docs only. Actual server/driver/launcher returned 0 at 21:54:02 UTC; not a simulated JVM test. No fixture wrote paid machine state. Old generic save rejection is independently tested.

All four actual FluidBed machines remained cold for 27 observed natural ticks, had six fluid and five (not front) item ports; fuel-only/calcite-only/incomplete pair and stone-blocked mouth neither debited nor generated heat. Actual accepted stock two charcoal dust +144mB molten calcite; 16 natural ticks consumed exactly one dust+72mB, retained one full pair and pending ashes dust_div72 ×9.

| Source id | Paid HU | Upper receiver HU | Retained HU | Wrong receiver HU |
| --- | ---: | ---: | ---: | ---: |
| 9002 | 90000 | 1440 | 88560 | 0 |
| 9004 | 84000 | 1920 | 82080 | 0 |
| 9052 | 90000 | 5760 | 84240 | 0 |
| 9059 | 120000 | 61440 | 58560 | 0 |

Tiny charcoal dust 9059: actual front paid fuel, 1+8mB consumed, 13333=12288+1045 HU, natural ash flush to slot1 and actual cold front payout one, repeat zero. Real Petroleum Coke source PetCoke: paid small dust1+18mB, 120000=61440+58560, pending dark_ashes dust_div72×1. Front ignition/extinguisher consumes tool durability/charge; wrong-side use not paid. Hot ordinary drain rejected; exclusive live tap and funnel debit/refund leave identical paid state. Same world BlockEntity recreation retains fuel, calcite, heat, pending ash and stopped state; not a cold-process restart. Prior actual liquid id1402 control paid diesel2mB=360+120 HU. Existing four gas hosts and liquid transaction/mouth controls also passed.

## Coverage mapping

- `FluidBedBurningBox` (new pure class): `FluidBedBurningBoxTest.allReviewedPairsPayExactlyOnceAndRetainCorrectAsh` exercises all map rows, actual canonical form catalog, canInsert, insert, ignite, tick, exact paired payment and snapshot pending/heat; `coldPartialAndClosedMouthDoNotPayOrEmit` exercises invalid fuel/fluid, partial payment, cold/start/stop and heat conservation; `tankAndSlotSimulationColdDrainTapAndRestore` covers Definition.capacity, filled state, simulated transactions, fuel extraction, drain, identity/heat restore, ignite and tick; `pendingAshCannotBeLostOrDoublePaidWhenOutputFull` exercises deferred output, extraction and no double payment. `B03FluidBedBurningBoxSourceParityTest.exactTwentySixSourceRatesAndRules` covers supports/definition, rate, efficiency, capacity and source symbols.
- `FluidBedBurningBoxRuntime`, `FluidBedBurningBoxFluidAccess`, and touched branches of `MachineBlockEntity`/`MachineBlock`: `B03FluidBedBurningBoxRuntimeGameTests.fluidBedFourHostsRequireActualItemAndCalcitePayment` covers actual loaded host capability, live sided item/fluid handler, simulation/fill/drain, transaction session creation/cleanup/refunds, cold/front/open-mouth/heat/stop, exact identity reconstruction; `fluidBedTinyDustPaidAshRetrievedOnce` covers actual front deposit and cold output withdrawal; `fluidBedActualPetroleumCokeAliasPaysSourceRow` covers real alias physical material and registered forms; `fluidBedDiagnosticPaidLiquidControl` plus three existing native cases are unchanged-source controls. `B03FluidBedBurningBoxRuntimeTest.identityBoundSaveRetainsFuelCalciteHeatAndAsh` verifies runtime save/read, identity, invalid/foreign payload quarantine, null receiver and malformed access refusal for four hosts; `priorGenericEnergyCannotBecomePaidHeat` verifies valid old empty-shell transition and rejection of unpaid generic energy. `sourcePetCokeAliasMapsOnlySameMaterial8390` verifies exact source alias and rejects unrelated names. Direct tap/funnel API resource-specific drain overload and contact damage application are not independently native-tested here; the real ordinary amount-drain path and burning state logic are exercised, and existing world-contact source implementation pattern preserved. No unrelated pre-existing public methods were modified.
- `Gt6MachineCapabilities`: `Gt6MachineCapabilitiesTest.onlyTwentySixSourceFluidBedHostsPublishPairedFuelCapabilities` tests exact identity predicate; `onlyFortyFourSourceFluidBurningBoxesPublishWorldFuelCapability` preserves Liquid/Gas predicate; native four-host paired ports establish actual NeoForge registration, not only catalog discovery.

## Duplication

The two stateful host transaction/save mechanisms are temporarily duplicated as explained in D199; convergence must occur before another family shares them or the common mechanics change, with no third copy. Distinct domain state preserved. No added production class exceeds 800 lines; existing large MachineBlockEntity receives narrow branches only.

## Complete Java and build verification

[Full exact receipt](https://github.com/gt6-modern/gt6-modern/pull/918#issuecomment-8048985446): local 471122fe9ae6ff70f008034e3b244983d5b5c8f6/tree 0b755a65bb1b6990718e62cafa7718623ad485cd. Actual 6,504 Java tests; no fail/error/skip. Light 3,421 (core 2,976, migration442 freshly executed, unchanged localization3 UP-TO-DATE), NeoForge 3,083 freshly executed across 590 distinct classes (machine1533, data505, client128, other571, recipe138, worldgen208; zero duplicate and exact class-set coverage). Offline split full runner uses existing pinned artifact cache, no manual Actions. Total observed runner wall time about 69 minutes including heavy lock coordination, full build exit0 23:03:40 UTC and runner exit0 23:03:49 UTC. Build 5m14s, 45 tasks (31 executed/14 up-to-date); 3 locale catalogs and 32,115 translations, 9,610 packaged loot tables, 4,872 PXL pixel-equivalent artifacts.

Both package CRC pass:

- Sources JAR 32,848,968 bytes SHA256 `7fe56c23f4956ccdd4cae685919e69ee7f60439f0181b42e3e5f65d4ac2a69cf`.
- Runtime JAR 39,812,429 bytes SHA256 `5723261dea351c510ab3210ce69e558935117fb2b4c7692d68c66bcd48163b37`.

Final documentation synchronization onto main a5f367c2 (#916/#919) changes only scope docs and this receipt/mapping/decision/parity; the executable/test/resource diff from the exact verified tree is empty. Product followed the scoped coexistence decision D199 and requires latest Codex/CI before integration.

Verification cost: 8 new `@Test` methods + 1 parameterized (four invocations) and 4 new native GameTests; 94 JUnit assertion call sites and 58 native require call sites. No generated output change.

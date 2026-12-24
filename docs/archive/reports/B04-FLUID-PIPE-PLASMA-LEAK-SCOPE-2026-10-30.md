# B04 catalog fluid-pipe plasma leakage — scope draft

Documentation-only scope registration, refreshed onto main
`427b2e22e32ed5e7945a63f7d5cb6513390ed278`, including #562 overtemperature
and #563 HOT integration. Parent opened one serialized CLAIMS window; B03 is
preparing its next report without concurrent CLAIMS edits. Branch:
`agent/dot/b04-plasma-leak-scope-20261030`; future product branch:
`agent/dot/b04-plasma-leak-20261030`. This candidate changes only CLAIMS and
this scope report. Independent scope review/merge and parent handoff must precede
product implementation; it does not complete B04.

## Verified remaining behavior

NativeTransportRuntime.accepts still rejects plasma in pipes without
PLASMA_PROOF. CatalogFluidPipeRuntime has gas leakage, retained temperature,
contact damage, removal recovery and overtemperature ignition/melting, but no
plasma leakage branch. Its current catalog gas predicate accepts only phase GAS,
excluding PLASMA. These are inspected code gaps, not old pending headings.

Loader_Fluids.java:40–41 declares HeliumPlasma and NitrogenPlasma at 10,000 K.
The existing fluid catalog contains gt6modern:heliumplasma and
gt6modern:nitrogenplasma as PLASMA, and Gt6Fluids.registerCatalog registers both.
Tests can transfer these actual registered fluids through the pipe capability;
no new fluid, synthetic terminal output, nuclear acquisition or upstream chemical
chain is required. Supplied-fluid acceptance is not a survival acquisition claim.
The current transport catalog has 280 fluid pipes, 49 with PLASMA_PROOF.

## Pinned source contract and sample lifetime

Source: legacy-reference/src/main/java/gregapi/tileentity/connectors/
MultiTileEntityPipeFluid.java, onServerTickPre:279–337. For each initially
occupied channel, the source captures tFluid once and observes its temperature.
It then checks magic, gas, plasma and acid in that order; overtemperature is
outside the occupied guard, followed by distribution and received-mask reset.
This stage changes only the gas/plasma portion and plasma admission. Existing
acid/magic admission guards remain until their own effects are implemented.

FL.create in gregapi/data/FL.java:1092–1114 constructs plasma as gaseous and
adds it to FluidsGT.PLASMA. FL.gas:768–771 accepts the fluid's gaseous property
unless explicitly listed as liquid; FL.plasma:758–760 independently tests the
plasma set. GAS and PLASMA are therefore not exclusive source hazards.

For a pipe lacking both proofs, each initially occupied plasma channel performs:

1. Observe the initial fluid temperature using the existing first-positive /
   prefix-maximum thermal state.
2. Gas branch: trash at most 8 mB, count the committed amount as throughput,
   issue the fizz/range-temperature effect.
3. Plasma branch: trash at most 64 mB of the remaining channel, count the
   committed amount, issue the same fizz/range-temperature effect.
4. Run the existing strict overtemperature check and independent per-channel
   RNG. On melting, recover every remaining channel before replacing the center.
5. Distribute any remaining fluid only if the host survives.

Retain an immutable pre-debit fluid identity/classification for both hazard
decisions. Do not reclassify the post-gas tank as empty and skip plasma. With
1–8 mB initially present, gas can empty the tank; the source still enters its
plasma branch using tFluid, transfers zero additional mB, and emits that branch's
effect. An initially empty channel does not run either leak branch, but still
participates in the already implemented retained-heat overtemperature check.
Amounts 9, 64, 72 and greater than 72 distinguish the two ordered debit caps.

GAS_PROOF independently suppresses the 8 mB branch. PLASMA_PROOF independently
suppresses the 64 mB branch. Neither proof changes the material maximum
temperature: a plasma-proof pipe below 10,000 K can still ignite/melt. Do not
invent additional proof combinations in the production catalog for testing.

## Effects, transactions and existing behavior

Both source branches use box(-2,-2,-2,+3,+3,+3) and
UT.Entities.applyTemperatureDamage(entity, retainedTemperature, 2.0F, 10.0F).
UT.java:2980–2986 gives strict >320 K / <260 K thresholds and a minimum 1,
maximum 10 damage magnitude; the existing thermal state already implements it.
Reuse the existing loaded server-world range effect and ToolThermalProtection:
creative players, full heat/universal equipment, fire resistance and the exact
existing source heat-immune entity counterparts retain protection. At 10,000 K
each eligible heat attempt is capped at 10. Two branch calls are not a promise
of 20 health lost: ordinary Minecraft invulnerability frames still apply.
Native assertions must distinguish attempted branch effects, actual health and
fluid accounting without disabling normal entity rules.

Keep the existing modern fizz presentation and its already documented difference
from the old client sound scheduler. No new sound registry or scheduler.

Reuse the existing tank TransferSession, full-component EnderGarbageFluidPool
deposit and exact rollback. A small private amount-parameterized debit helper is
appropriate to avoid copying the gas transaction; retain the existing gas entry
contract and tests. No new transaction/ownership framework, queue or pool bypass.
Only committed debits increase throughput or successful leakage totals. If a
nonempty debit is rejected by pool ownership, restore that exact debit and do
not present it as a successful leak. Distinguish this rejection from the normal
zero remainder after a committed gas branch: the latter still executes the
source plasma effect. Do not use a single ambiguous zero-result check to erase
that distinction. Scope report/implementation tests must state this transactional
adaptation explicitly rather than claim source has the modern rejection case.

Existing overtemperature recovery must still prevent destruction when contents
cannot be accepted by the pool. Rejected disposal does not become a successful
meltdown, and disposal after leakage does not inflate throughput. Keep duplicate
same-tick suppression, current-host checks, stale-handler inertness, component
identity, physical unload behavior and D171's ephemeral 293 K reconstruction.

## Exact nine-path product proposal

1. core/src/main/java/org/gt6modern/core/transport/NativeTransportRuntime.java
2. core/src/test/java/org/gt6modern/core/transport/NativeTransportRuntimeTest.java
3. neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java
4. neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipePlasmaLeakRuntimeTest.java (new)
5. neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipePlasmaLeakGameTests.java (new)
6. docs/LEGACY_MAPPING.md
7. docs/PARITY_MATRIX.md
8. docs/DECISIONS.md
9. docs/reports/B04-FLUID-PIPE-PLASMA-LEAK-STAGE-2026-10-30.md (new)

This separate SCOPE document is the requested preparatory artifact, not a tenth
product implementation path. CLAIMS registration accompanies this candidate under the parent-serialized
window. Remove only NativeTransportRuntime's catalog-pipe plasma admission guard;
retain kind, acid and magic checks. Change gas/plasma classification locally in
the pipe runtime; do not modify global CeramicJugFluidPolicy, machine/drum/jug
policies, fluid/transport catalogs, registration, pool or thermal-protection code.

Inspected current PR file lists: #520 and #561 have no intersection with these
nine paths. B03 #563 intersects only docs/DECISIONS.md and has now merged; the future
window permits only an independent plasma append, preserving HOT/motor and
overtemperature entries. No B03 product path overlaps. A fresh base
and ownership check is required before eventual registration/implementation.

## Acceptance required for the later product stage

- Red tests demonstrate actual plasma capability rejection and absent leakage;
  retain raw failures and distinguish any deliberate branch-disabled control.
- Exercise both registered plasma identities, ordinary non-plasma liquids/gases,
  proof and non-proof pipes, and simulation purity. Check all catalog admission
  rows without weakening acid/magic or other-machine policy.
- Deterministic 1/4/9-channel tests cover 8 then 64, full components, partial
  remainders, initially empty versus gas-emptied channels, gas-proof and
  plasma-proof behavior, throughput, pool rejection/rollback and repeated calls.
- Real native range/equipment/creative/entity tests use actual world hosts and
  registered plasma. Cover the post-gas-empty plasma effect and normal damage
  cooldown, not merely a helper return value.
- Natural ticker and controlled existing RNG seam cover leakage before
  overtemperature, proof without temperature immunity, all-channel recovery on
  melting, rejected recovery leaving the block intact and no double deposit or
  removal-neighbor flush. Preserve source retained/prefix temperature ordering.
- Actual chunk eviction/reconstruction verifies component conservation, stale
  host inertness, D171 reset and resampling. Do not call NBT round trips or chunk
  reload a JVM restart. Run relevant gas, overheat and removal native regressions.
- Complete Java 21 developer-cloud test/build and applicable checks. No resource
  change is proposed; verify generated/resource stability without claiming an
  unexecuted datagen run. Preserve logs, XML totals, exact native IDs/markers,
  head/tree/JAR binding, executed/reused distinction and per-method reachability.
- Independent scope review/merge precedes product work; independent product
  review/merge precedes delivery. No Actions/security review or waived #519 long
  native run. No whole-server, B04 or MP01 completion claim.

## Explicit exclusions and draft status

No acid corrosion, magical-fluid effects/Thaumcraft replacement, foam lifecycle,
Lead presentation, #520/#561 asset/registration work, B12 cold-gas compatibility,
new equipment, new damage framework, full chemistry/nuclear acquisition or MP01.
Already merged contact, gas, ordinary removal and overtemperature work stays
delivered; this proposal adds only the next plasma behavior.

Draft preparation validates only source references, exact path count, ownership
intersection and whitespace. It does not execute or claim new product tests.
Independent scope review/merge and parent product handoff remain pending.
Parent reports 5,391 combined tests on the integrated baseline; this docs-only
candidate reuses that product tree, without claiming a new test execution.

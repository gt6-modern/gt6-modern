# T127E Barometer Gas Cylinders integration report

Date: 2026-08-27  
Task: `T127E-BAROMETER-GAS-CYLINDERS-32055-32057-32078`

## Scope

This slice replaces the generic machine shells for legacy IDs 32055, 32056, 32057 and 32078 with dedicated barometer gas-cylinder blocks and block entities. It owns their exact 8000 mB state, adjustable fill limit, fluid proof policy, six physical NeoForge ports, player container interaction and strict persistence.

## Preserved behavior

- The four material variants retain their exact acid/magic proof flags and `melting point - 50 K` temperature ceilings: Steel 1996 K, Stainless Steel 950 K, Tungsten 3645 K and Tantalum Hafnium Carbide 4213 K.
- Only gases are accepted. POWER_CONDUCTING fluids and plasmas are rejected before mutation; acid and magic fluids require the corresponding proof flag.
- Empty-hand horizontal hits use the exact eight strict `> 14/16` through `> 2/16` bands, normal/sneak deltas and 1-8000 mB clamping.
- Lowering the adjustable limit never deletes already stored gas. Schema, machine identity, fluid identity, proof policy and physical capacity are all validated before live state changes.

## Deliberate modern boundaries

- Every physical face exposes the same single tank through NeoForge capability; unsided access is deliberately absent. This gives real containers and automation an explicit modern route where the legacy block owned its container interaction internally.
- Component-bearing fluid stacks are rejected because the current pure-core snapshot cannot preserve components losslessly.
- Portable inventory-form tank persistence and exact multipart cylinder art remain deferred; placed block state and behavior are complete in this slice.

## Verification contract

Focused core and NeoForge unit tests cover identity, policy, hit bands, transactions and atomic persistence. The registered GameTest places the real Steel catalog block, verifies all six capability faces, and round-trips a registered nitrogen bucket without loss. Full module tests, build, GameTests and `runData` are required before publication.

# T127E Fluid Cap Nozzles integration report

Date: 2026-08-27
Task: `T127E-FLUID-CAP-NOZZLES-32058-32062-32082`

## Scope

This slice replaces the six generic placeable shells for legacy IDs 32058-32062 and 32082 with dedicated horizontal cap-nozzle attachments. It owns their material/proof definitions, real placement, explicit host contract, held-container preflight and exact rollback behavior.

## Preserved behavior

- Only the four horizontal attachment faces are valid; `UP` and `DOWN` placement are rejected.
- Activation calls the distinct `capnozzleFill` operation rather than ordinary funnel fill.
- GAS and PLASMA pass `FL.gas(..., false)`; liquid is rejected, acid requires the matching material proof and `magicProof` remains metadata-only.
- Full containers require complete simulated target acceptance. Partial draining is confined to a singular mutable fluid handler.
- Fluid identity and components are compared across preview and execution. Short target writes, source drift and exceptions restore the target and source exactly or fail loudly.

## Current host boundary

No currently ported production block is a faithful `ITileEntityFunnelAccessible` cap-nozzle host. In particular, the newly dedicated barometer gas cylinder is not a legacy funnel-accessible target, and measuring pots, pumps and steam engines must not be made compatible by guesswork. The host interface is therefore live and tested, but real-world activation remains a conservative no-op until the exact barrel/drum host family is ported.

The runtime GameTest places the real registered attachment against a non-host measuring pot, proves the gas container remains unchanged, verifies all six capability queries are absent and confirms vertical item placement fails.

## Verification contract

Focused core and NeoForge tests cover identity, phase/acid policy, placement and transactional failure modes. Full module tests, build, registered GameTests and deterministic `runData` are required before publication. The later barrel/drum batch must add a production `FluidCapNozzleHost` GameTest before claiming end-to-end fluid insertion through this attachment.

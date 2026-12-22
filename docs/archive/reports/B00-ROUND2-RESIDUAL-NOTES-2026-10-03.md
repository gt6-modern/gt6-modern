# B00 second-review native residual observations

Source: `7b05fc732a84dd489af2a785fb908f6a1c99cdcf`. The [first-review triage](B00-REVIEW-GAMETEST-TRIAGE-NOTES-2026-10-03.md) remains historical evidence. This round retains its 18 IDs and adds the newly observed thermal failure; none is an allowlist.

## Newly observed thermal failure

`quietthermaltickhasnodamagefireorblockmutation` failed in final capture A with “event-free tick damaged an entity or replaced the crucible”. Classification: **provisional test-fixture/shared-weather nondeterminism, exact cause unresolved**. B02 owns thermal/test isolation; B00 owns recording the unexpected failure. It is not labeled inherited or waived because earlier runs passed.

- `ToolSmelteryContainerWorldGameTests.java:228–242` checks unchanged zombie health and the same crucible block type in one assertion (235–237). Its later fire assertion was not reached. The log/XML does not identify the failed conjunct.
- The fixture restores copper U at 1400 K, heat 0, cooldown 100, `new_content=false` and `destroyed=false` (263–288). The corresponding loading path is `ToolSmelteryBlockEntity.java:465–495` and `SmelteryState.java:266–286`. Copper boils at 2835 K; the tungsten crucible's maximum is 4618 K (`material-catalog.tsv:444,1313`, `ToolThermalCatalog.java:42–50,71`, `ToolMaterialProfile.java:8`). With no other input, the thermal tick should not produce the observed damage/replacement.
- However, `ToolSmelteryBlockEntity.serverTick` calls `collectRain` first (329–335). At gameTime %600 ==10, raining, sky-visible, warm/wet and unobstructed conditions can add water (352–367). This test does not control them. `FluidContainerWorldGameTests.java:21–45`, especially 33–34, sets shared weather/rainLevel=1 without restoring it.
- Water boils at 373 K (`material-catalog.tsv:1435`); hot copper plus collected water can emit HEAT_DAMAGE (`SmelteryState.java:45–58,152–157`) without meeting the 2000 K fire threshold. The east-adjacent zombie lies in the damage AABB, offsets (-3,-1,-3) through (+4,+4,+4) (`ToolSmelteryBlockEntity.java:401–409`). The spawned ordinary zombie has no guaranteed protection (`ToolThermalProtection.java:11–26`). This can fail the health conjunct without fire or block replacement.
- Pinned legacy `gregtech/tileentity/tools/MultiTileEntitySmeltery.java:147–150,254–258` also collects rain before boiling damage. `SmelteryState.tick` has no independent random branch; random coordinates apply only after FIRE events (`ToolSmelteryBlockEntity.java:412–435`).

Rain is a reachable explanation, **not the recorded cause**. The capture lacks before/after health, actual block, events, weather, biome, sky visibility and gameTime at failure. The reviewed delta does not alter the thermal classes/material data/test; additional tests can still affect shared-world timing/order, so that absence does not establish causal independence. No thermal code, fixture, gate or baseline was changed.

## Other observations and interruption

The initial 492-case capture on `3046597` passed its exact comparison with the prior reviewed capture, with only an observed igniter pass. That did not prove an igniter repair. Final capture A on `7b05fc7` recorded 493 cases and 14 required failures. All four added native regressions passed. Its comparator remains red for the thermal failure, the reappearing solid-cover dirty-flag assertion and the ore count diagnostic changing 1 to 2. Drill passed this observation; no repair is claimed.

One earlier `7b05fc7` attempt discovered all 493 IDs but stopped making server-thread progress mid-batch. It was interrupted once after more than four minutes without server progress. Its discovery, server log and explicit interruption record are retained. There is no native XML/COMPLETE marker and no valid summary/comparison is claimed for it. A subsequent unchanged-source capture completed in 276.466 seconds. The stall cause remains unresolved; later completion does not establish a repair.

The [per-ID table](data/B00-ROUND2-GAMETEST-TRIAGE-2026-10-03.tsv) retains classifications, evidence limits, earlier observations and exact current messages. No source or test has been changed to reduce the residual count. A complete capture with required failures remains red even when a comparison happens to pass.

Final capture B completed on the same source with 493 cases and 12 required failures; all four added native regressions passed again. Thermal and solid-cover dirty-flag cases passed this observation, while the ore count diagnostic changed 2→1. The B-versus-A comparator therefore remains red. The thermal failure stays in the19-ID union, with the same provisional classification; no further capture was run to seek green.

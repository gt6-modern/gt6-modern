# Multiplayer and duplication hardening

## Execution model

Machine ticks, menu clicks and registered payload handlers mutate gameplay on
the logical server's main thread. The client can request an inventory move or
Engine control, but it cannot supply progress, completed outputs, fluid totals
or energy totals.

The Crusher owns its inventory and processing snapshot independently of every
open menu. Menus expose the same live server slots and read-only data mirrors;
closing one viewer does not return machine slots or cancel/duplicate the active
recipe. Vanilla container teardown owns only the player's carried cursor stack.

## T073 abuse matrix

| Scenario | Assertion |
|---|---|
| 100 rapid Engine controls | Stopped state may toggle; steam, KU and condensate are unchanged until one normal server tick, which converts exactly once |
| Close UI after recipe start | Consumed input is not returned; the buffered result is inserted exactly once |
| Unload/reload at blocked output | Full-progress pending output survives; freeing the slot commits once, and a second reload cannot replay it |
| Disconnected sender/viewer | Payload validation rejects disconnected players; a removed menu cannot write progress |
| Two viewers rapid shift-click | Two input items enter one shared server inventory and become exactly four outputs with no remaining input |

These deterministic tests complement the isolated real dedicated-server
save/restart scenario. The headless client/server smoke also verifies that the
custom payload registration is physical-side safe. Broader long-duration soak
and latency/fault-injection testing remains the release-hardening work in T142.

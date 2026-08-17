# T113 UI component audit

## Current inventory

| Modern machine | Menu/screen | Reusable need proven? |
|---|---|---|
| Kinetic Crusher | `CrusherMenu` / `CrusherScreen` | No: only one real screen exists |
| Bronze Steam Engine | No menu; server-authoritative world interaction | No: a menu would be invented scope |

The pinned legacy reference supplies generic client/container classes and a
large recipe-driven slot layout. Those classes depend on Minecraft 1.7.10 GUI,
inventory, rendering and NEI concepts and are behavior references, not code to
copy into the NeoForge source set.

## Extraction rule

Do not add a shared screen superclass or reusable machine widget until at least
two real modern machine screens demonstrate the same semantic need. Review the
following separately when that happens:

- slot groups and player-inventory placement;
- directional progress indicators;
- fluid/tank presentation;
- signed GT6 energy packet or buffer presentation;
- selectors, filters, tooltips and accessibility narration.

The `verifyMachineUiExtractionGate` Gradle task is wired into `check`. It expects
the current one-screen inventory and deliberately fails when a second screen is
added, so reuse is reviewed at the moment evidence becomes available.

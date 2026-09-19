# T113 UI component audit

## Current inventory

| Modern machine | Menu/screen | Reusable need proven? |
|---|---|---|
| Kinetic Crusher | `CrusherMenu` / `CrusherScreen` | No: furnace-textured two-slot progress and energy display |
| Tool Crafting Table / Storage | `ToolCraftingTableMenu` / `ToolCraftingTableScreen` | No: variable source/storage slot grid with no progress, tank or energy widget |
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
the current reviewed two-screen inventory and deliberately fails when that
inventory changes. Comparing the two real screens found only the container
screen lifecycle boilerplate supplied by Minecraft; their machine-specific
layout and state presentation do not establish a shared GT6 widget contract.

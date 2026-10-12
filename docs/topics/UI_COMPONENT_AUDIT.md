# T113 UI component audit

## Current inventory

| Modern machine | Menu/screen | Reusable need proven? |
|---|---|---|
| Kinetic Crusher | `CrusherMenu` / `CrusherScreen` | No: furnace-textured two-slot progress and energy display |
| Tool Crafting Table / Storage | `ToolCraftingTableMenu` / `ToolCraftingTableScreen` | No: variable source/storage slot grid with no progress, tank or energy widget |
| Bumbliary | `BumbliaryMenu` / `BumbliaryScreen` | Existing G08 bee inventory and status; no new shared widget contract |
| Bumblelyzer | `BumblelyzerMenu` / `BumblelyzerScreen` | Existing G08 bee analysis output; no new shared widget contract |
| Ender Garbage Bin32709 | `EnderGarbageBinMenu` / `EnderGarbageBinScreen` | No: source nine-slot 3×3 inventory with no progress, tank, energy or shared widget state |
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
the current reviewed five-screen inventory and deliberately fails when that
inventory changes. The original two-screen comparison found only the container
screen lifecycle boilerplate supplied by Minecraft; their machine-specific
layout and state presentation do not establish a shared GT6 widget contract.

B00 (2026-10-03) reconciles this inventory with the already-merged G08 screens and their existing `Gt6Client.registerScreens` bindings. The strict gate now checks all four real screens and all four bindings; no shared widget framework is introduced.

B04 Ender Garbage Bin (2026-10-12) adds the fifth real screen and its exact menu registration. Its source trash texture and fixed nine-slot layout do not establish a shared GT6 widget contract with the four existing screens. The gate retains every existing screen and registration check and adds the Bin; no shared screen superclass or widget library is introduced. This independent main stage does not include the unmerged Filter screen.

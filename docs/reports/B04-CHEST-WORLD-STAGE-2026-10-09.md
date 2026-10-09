# B04 Chest world-host stage — 2026-10-09

## Current safety transition — 2026-10-09 04:18 UTC

Source commit `db887a9609c6dee47524f9a8874b98dea5057cbb` removes this PR's three-Chest `stacksTo(16)` default and restores the previous default64 for `storage_item/0177`, `storage_item/500178` and `storage_item/32745`. Only the registration special case/unused import and the single compatibility-strategy test expectation changed. Inventory, world, menu and cover logic are unchanged.

Official focused validation passed 66/66 with no failures/errors/skips: runtime40, menu11 and host15. This two-file transition has not yet rerun the unified native or complete build gate; the prior636 native and3468 Java results belong to the preceding source, not this transition.

The legacy source16 target remains OPEN until a proven safe pre-load migration or gate exists. Restoring64 avoids introducing this particular lower-default limit, but does not restore items already lost, establish all old-save compatibility, or certify client synchronization. Continue testing on backed-up copies.

## Earlier world-host evidence (before the safety transition)

## Existing modern-save warning (historical pre-transition source)

**Use only disposable copies of backed-up worlds. Existing modern-save compatibility is not complete; this WIP is not release or merge ready.** This PR already lowered `storage_item/0177`, `storage_item/500178` and `storage_item/32745` from 64 to 16. Previously legitimate 64-count stacks can be truncated by vanilla EnderChest loading. The safe compatibility strategy is still under review; the stage tests below do not establish old-save safety. This is distinct from import compatibility with GregTech 6 worlds and from the separate, not-yet-applied fluid-pipe stack-limit work.

## Task
B04 — Storage, transport and automatic control. This is the ordinary Chest world-host stage within the complete package, not package completion.

## Changed
- `CatalogChestRuntime`: one 54-slot backing inventory, full ItemStack components, bounded simulation/execution, versioned atomic persistence and one-time removal handoff.
- `MachineBlockEntity`: exact legacy-class selector, real item capability, six-row menu provider, server/player validity, blocked-above opening rule and persisted inventory. Cached capabilities reject operations when unattached, removed, unloaded or no longer the current block entity in the loaded chunk.
- `MachineBlock`: opens the Chest menu, exposes fullness to comparators and drops remaining inventory once on real replacement. A same-block facing change preserves inventory.
- `Gt6MachineCapabilities` / `Gt6Items`: STORAGE_ITEM capability registration; current Chest BlockItems stack to 16.
- `CatalogChestWorldHostTest`, `B04CatalogChestGameTests`, `B04CatalogChestLifecycleGameTests`: registry/world/menu/vanilla hopper/removal/physical-unload coverage.

## Legacy references
Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:
- `gregapi/block/multitileentity/example/MultiTileEntityChest.java`: inventory, `onBlockActivated2`, comparator, GUI, inventory drop and item-stack semantics.
- `gregtech/loaders/b/Loader_MultiTileEntities.java:132–146`: material-set Chest and reinforced Chest registrations, 54-slot inventory and stack size 16.
- Same loader `:186–245`: 60 live material-set registration calls, including the active `ANY.W` call at line 235. The ordinary and reinforced Chest families therefore have 120 source registrations before modern unique-ID verification; mossy Chest is separate. This report does not claim those variants have been generated or registered.

## Behavior preserved
- Ordinary Chest storage has 54 slots, normal per-item stack limits and exact component identity.
- Both players' menus refer to the same authoritative backing store; shift-transfer conservation is checked with two independent mock players.
- Sturdy underside above the Chest prevents a fresh opening.
- Vanilla hopper extraction operates on production ticks through the real capability.
- Replacement drops inventory once; same-block state changes do not drop it.
- Real chunk eviction preserves saved contents; reload constructs a fresh block entity. Previously cached raw and covered capabilities cannot extract, insert or cause a load while the old host is gone, and remain invalid after reload.

## Intentional differences
- Minecraft 1.21.1 vanilla six-row menus and versioned modern ItemStack serialization replace 1.7.10 GUI/NBT implementation details. No legacy world-save compatibility is promised.
- No additional gameplay deviation is declared by this stage. Unimplemented Chest/family responsibilities below remain open rather than being counted as intentional changes.

## Validation
- Recovered focused command: `:neoforge:test --tests '*CatalogChestRuntimeTest' --tests '*CatalogChestMenuContractTest' --tests '*CatalogChestWorldHostTest' --console=plain`, through the configured repository wrapper. Exit 0: 40 runtime + 11 menu + 15 host = 66 tests, no failures, errors or skips. Original interrupted execution had no terminal evidence and is not counted.
- Final native test sources compiled against the configured Java 21 / NeoForge 1.21.1 classpath.
- The 4 GiB combined native run captured at `2026-10-09T00:23:11Z` passed all five new Chest tests: `placedchestsexpose54slotcapabilityonallsides`, `chestmenuservestwomockplayerswithconservedslots`, `hopperbelowchestextractsnameddiamonds`, `blockreplacementdropsexactlyonceandrejectsstalehandlers`, `physicallyunloadedchestreloadswithsavedcontentsandstaleviewsreject`.
- The combined run overall was 581 total / 574 passed / 7 failed. Its other failures and environmental prerequisites remain owned by the combined validation pass; this is not a green package-wide result.
- Root `test` / `build` have not been re-run for this latest combined candidate by this stage. Earlier Chest runtime-only build evidence is not claimed for later world-host changes.

## Documentation updated
This stage report records the current evidence and the corrected live source denominator. `LEGACY_MAPPING.md`, `DECISIONS.md` and `PARITY_MATRIX.md` are left to the package's coordinated documentation update; this report does not silently advance their completion state.

## Risks / TODO
- Current `storage_item/0177`, `storage_item/500178` and `storage_item/32745` are selected by exact `MultiTileEntityChest` class. The first two are unexpanded template identities, not an assertion that they represent Lead. Existing IDs were not repurposed.
- Material-set expansion, real acquisition/recipes and associated assets must be completed through coordinated generator/registration ownership. The current 44 storage catalog rows are not the complete variant denominator.
- Remaining Chest-specific interactions and presentation, including applicable wrench/pincers and lid/trapped behavior, need explicit source coverage and coordinated implementation. Dungeon loot and key/lock narratives remain B09 responsibilities.
- Two server mock players do not demonstrate real network multiplayer, client screen behavior, disconnection/reconnection or a cross-process world restart. These remain package acceptance work.
- Locker, Drawer, MassStorage, Bookshelf, BottleCrate, Hopper, Queue, Filter/Prefix, Inserter, garbage endpoints and item pipeline 10060 remain separate storage-family responsibilities.
- No merge, package closure or main-branch validation is implied.

## Next task
Continue the already-active B04 package's remaining storage families and end-to-end acceptance. Do not open another delivery package.

# B04 supported storage cover/tick follow-up

## Scope and evidence

The source baseline is final combinedf2b90d90953864dcbb7a2596a2acec263cac5951.
Safe repaire1c911db was integrated as54ed557e6 before this sibling repair; the
combined four active cover hooks and Bookshelf post-cover countdown remain intact.

New raw-live preservation is limited to377 expanded supported identities:
- Material Bookshelf7100–7159 and17 NativeWoodStorageVariant Bookshelves
- Material Locker7300–7359, Drawer4000–4059, standard Mass6000–6059
- Hopper8000–8059 and Queue Hopper8200–8259

Registered blocks are MachineBlock for Bookshelf/Mass and dedicated
CatalogLockerBlock/CatalogDrawerBlock/CatalogHopperBlock. Each receives its actual
pre-loot explosion and player/entity destruction guard. The existing MachineBlock
mass-storage explosion-context wrapper remains authoritative.

Locker preserves rejected main state and covers together as one raw envelope,
blocks cached access and detector output, and restores both only after staging.
Other listed hosts preserve the opaque cover slot independently of valid inventory;
prior cached covers are cleared and unavailable for execution or refunds. Missing
whole root remains a partial-update no-op. A supported empty cover set is an
authoritative replacement. Shared generic codec behavior is unchanged.

The no-energy return covers actual supported runtimes, after their cover hooks:
60Locker,60Drawer,83Bookshelf,1genericChest, in addition to incoming60Safe repair.
Key owns its independent60-host fix and will be integrated separately. Existing
MaterialChest120, Bottle, Bin, Dump, Mass and Hopper early returns are preserved.

## Audit corrections and exclusions

The initial audit mislabeled reinforced500–559 as generic live-cover Chests. Final
MaterialChestLockerVariant includes WOOD_CHEST, so these are already protected by
the strict whole-envelope Chest path. Their generic-energy leak count is zero.
7800228 is unsupported foreign wood;7839 is supported native Blue Spruce. No
placeholder, Charging Locker, Filter, Storage Inserter or Loot Crate is enabled.
Existing-main wooden shelf/logistics Mass/barrel-box/generic Chest/Bin preservation
is assessed separately; no claim that the whole package has been fixed.

## Validation status

No JVM, compilation, build, datagen or native run was permitted for this patch.
`git diff --check` passes. Independent read-only static review checked production
entrypoints and test APIs. New tests cover fresh/cached malformed tag type, future
schema, unknown attachment, strict side-list/host-state/field shapes, input/output
copies, supported exact configuration recovery, one payout, coverless recovery,
legal faces and Locker atomic inventory retention. Native candidates exercise all
204 sibling tickers with300 receiver-free ticks and300 receiver ticks, real crucible
thermal state, unchanged overflow/energy snapshot, idle visual/chunk state, and
representative healthy controllers. Actual block mining and DESTROY/DECAY explosion
entrypoints are exercised for old/new identities of each newly protected family.
A separate cached Locker test retains sided/unsided handlers and the equipment-swap runtime across quarantine, rejects all reads/writes/swap access, and checks unchanged inventory, player equipment, raw envelope and tick state before recovery through the same handler. Locker has no container menu. All those runtime results remain unexecuted acceptance gates.

## Legacy references

Read-only legacy pin3703e40308c8c030763fd6297dea8b210d2a77b1:
- gregtech/tileentity/inventories/MultiTileEntityLocker.java:onTick2
- gregtech/tileentity/inventories/MultiTileEntityDrawerQuad.java:onTick2
- gregtech/tileentity/inventories/MultiTileEntityHopper.java:onTick2
- gregapi/tileentity/inventories/MultiTileEntityBookShelf.java:onTick2,allowCovers
- gregapi/tileentity/inventories/MultiTileEntityMassStorage.java:onTick2,attachCoversFirst
- gregapi/block/multitileentity/example/MultiTileEntityChest.java:onTick

Only NeoForge persistence/world adapters need change; no new core semantics or
intentional gameplay divergence. Current-version opaque record retention prevents
loss while restoring supported behavior, without claiming legacy NBT compatibility.

## Separate existing-main follow-up after b4f8ed7c2

The separately approved extension adds exactly 26 already supported owners:
BookshelfVariant's six vanilla shelves, logistics Mass 6200187,
ItemBarrelBoxVariant's 17 barrels/boxes, Mossy Chest 32745, and historical Bin 32709.
The shared strict preservation classifier now has 403 identities. Source evidence
is Loader L142, L151, L155–172 and L181, the inspected Shelf/Mass/Chest cover/tick
methods above, and MultiTileEntityEnderGarbageBin.allowCovers=false. Existing modern
Bin migration promises recovery of historical paid generic-shell covers, never
active cover functionality; canInstallAttachment now explicitly rejects Bin too.

Every added identity participates in the fresh/cached malformed-data unit/native
matrices, exact supported configuration/recovery checks, real mining and both
explosion entrypoints. A dedicated Bin native candidate verifies no cover host-state
change across 300 ticks after opaque-to-supported recovery and no installable face.
The existing early Bin return and dedicated Mass tick path remain unchanged. All
new test results remain unexecuted; static source checks do not establish runtime
acceptance. No extra placeholder, recipe, capability family or schema was added.

### Independent cross-field finding (open at this checkpoint)

Review of b4 identified that a malformed main inventory payload can return before
opaque-cover decoding on non-Locker hosts. The 26-owner extension does not fix this
ordering by itself. Combined-invalid outer/main/cover input remains an open data-loss
case until a separate whole-envelope retention correction is implemented and reviewed;
the standalone malformed-cover matrix is not evidence for that combined case.

## Separate combined-invalid correction after e86b8b2c1

The load-order gap recorded above is corrected in source. The same 403-owner scope
now stages present main data through the existing family codec before any live
load or rejecting dispatch. Invalid outer identity/schema/type or invalid main
preserves the complete original root, including unknown metadata and paid covers;
saves defensively copy that original root. Cached covers are cleared and dynamic
automation/player/menu gates, tick and visible signal gates isolate stale runtime
state until a complete supported main snapshot is supplied. Valid inventory plus
opaque covers retains independent inventory access.

Inspected Bookshelf, Drawer, Hopper, Mass, Chest and Bin load methods all propagate
validation failures; staging callbacks are inert and Bin staging cannot access a
global pool. Existing codecs determine valid optional state and defaults. Missing
root remains a no-op. Healthy missing-main partial updates preserve existing cached
state where previously specified; healthy Locker retains its empty-shell behavior.
Already quarantined owners, including Locker, ignore missing-main updates without
replacing the original opaque owner. Explicit supported empty main can recover.

New unit candidates combine malformed/future main, wrong outer identity/schema/type
and malformed or supported covers on fresh/cached representatives, verify input and
output copying, exact raw reload, healthy old-shell controls and empty/full recovery.
Native candidates keep actual handlers/player/menu references through rejection,
exercise reads and simulated/executed writes, 300 ticks, real mining and both
pre-loot explosion modes, then recover through those same references. Existing
rejection tests now expect stale covers to be inaccessible while retaining inventory
and exact incoming raw state. Healthy partial-update tests are unchanged.

No JVM, build or native execution was performed. These remain unrun acceptance
candidates; static source review cannot establish runtime success.

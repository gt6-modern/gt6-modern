# T127E fluid-tap integration record

The six exact catalog rows 32080/32728-32732 now register as dedicated
`FluidTapBlock` instances. Their horizontal `FACING` blockstate points from the
tap to its host and is the persisted attachment identity; the generic PLACEABLE
BlockEntity family does not own these six blocks, and the tap exposes no fluid
capability itself.

The server controller resolves only a `FluidTapHost` on that exact host face.
The first concrete host is the registered measuring pot. It opens an exclusive
server-thread `FluidTapTransactionalSource` session; ordinary pot capability
mutations are rejected for the session lifetime, and rollback restores the exact
drained stack or fails fast. Plain arbitrary `IFluidHandler` sources remain
rejected before drain.

Dispatch order matches the inspected legacy activation method: the catalog Ender
Garbage Bin item (legacy 32709) voids all contents before gas/acid classification;
then eligibility is checked; then an empty hand selects the vanilla cauldron
branch before an explicit top-open `FluidTapFillableHost`; otherwise one held
container copy is filled. Cauldron 1000/667/334 mB changes compensate both source
and world state if the block update fails. Held items precompute the isolated
filled result and prove inventory capacity before source drain: stack-one
survival replaces the hand, larger stacks consume one only after insertion, an
inventory-full attempt is a no-op, and creative never consumes the input.

Compatibility boundary: the old Sandwich and OpenBlocks-specific branches, plus
XP and Mob essence conversion/spawning, are not implemented without their modern
owner APIs. External-mod void bins are likewise excluded; only the already
cataloged GT Ender Garbage Bin identity is recognized. `magicProof` remains exact
registration metadata but is not consulted, matching the pinned activation code.

Verification covers the exact six registrations, identity-sensitive 28-acid
classifier, actual GAS/PLASMA/magic liquids, void-before-filter order, rollback on
short/throwing targets and cauldron failures, inventory-full/stack/creative player
transactions, source-facing selection, real 1000/667/334 cauldrons, top-open
failure conservation, and the absence of tap fluid capabilities.

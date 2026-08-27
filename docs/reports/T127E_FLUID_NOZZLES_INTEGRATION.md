# T127E fluid-nozzle integration record

The exact catalog rows 32079 and 32746-32750 now register as dedicated
`FluidNozzleBlock` instances outside the generic PLACEABLE BlockEntity family.
Each block is horizontal-only; its persisted `FACING` points to the host and the
opposite face is presented back to that host. The nozzle exposes no fluid
capability of its own.

The controller opens only an explicit `FluidTapHost` transaction. This shared
name mirrors the legacy `ITileEntityTapAccessible` interface, which owns both
`tapDrain` and `nozzleDrain`; arbitrary platform fluid handlers are never used as
sources. The registered measuring pot supplies the first exclusive transactional
source, including snapshot-safe rollback when its contents exceed a subsequently
lowered adjustable limit.

Dispatch preserves the inspected order. The catalog Ender Garbage Bin (32709)
voids all source contents before any classification. Ordinary transfer accepts
legacy gas semantics: catalog GAS and PLASMA, plus unlisted platform fluids whose
fluid type is gaseous; liquids are rejected, then the exact legacy acid set is
applied. `magicProof` remains metadata-only because the activation code does not
read it. A held container is always isolated to one copy and previewed before any
source drain. Stack-one survival replaces the hand, larger stacks consume one
only after output insertion, full-inventory multi-stack attempts do nothing, and
creative players retain their input.

The empty-hand Liquid XP, Mob Essence and OpenBlocks branches are explicitly
deferred until their modern owner APIs exist. External-mod void bins, legacy
fizz sounds and small attachment art are likewise outside this batch. Tests lock
the six registrations and proof pairs, actual gas/plasma/liquid/acid identities,
short and throwing target conservation, real item placement and host-side access,
void-before-filter behavior, capability absence, and all supported player-stack
transactions.

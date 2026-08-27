# T127E fluid-tap controller integration checklist

The controller owner must resolve only legacy IDs 32080/32728-32732 and persist
facing. Resolve the host-facing source, not an arbitrary exposed port. Dispatch
voiding before gas/acid checks. For an empty hand, select vanilla cauldron first,
execute the exact source drain, then update its level on the server thread; then
try the top-open target. For a held item, call the one-item transfer and consume
the original only after successful inventory insertion; creative does not consume.

The source must implement `FluidTapTransactionalSource`; plain `IFluidHandler`
is deliberately rejected before draining because it cannot guarantee rollback.
Sandwich, XP/Mob essence and OpenBlocks are compatibility exclusions until their
owners provide replacement APIs. Add registered-block GameTests only with the
controller wiring.

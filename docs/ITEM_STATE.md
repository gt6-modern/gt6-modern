# Item state and Data Components

## Ownership rule

GT6 Modern uses a custom Data Component only when a particular `ItemStack`
genuinely owns durable state that must follow that stack through inventory,
drop, transfer and save operations. Registry identity, stack count and vanilla
container semantics do not justify a custom component.

Placed-machine and transport state belongs to its `BlockEntity`. Breaking a
Crusher, Bronze Steam Engine, Bronze Fluid Pipe or Brass Item Pipe in the
current slice drops the ordinary stateless BlockItem; it does not move
inventory, active recipes, fluids, topology or energy into the item. A later
machine-retention feature would be a separate gameplay decision with explicit
loss/duplication tests, not an automatic serialization shortcut.

## T071 audit, extended by T103 and T127

The current 151 items are classified as follows:

| Category | Count | State owner |
|---|---:|---|
| Core material/form items | 133 | Registry identity plus vanilla stack count |
| Host-specialized deepslate ore BlockItems | 4 | Registry identity plus vanilla stack count |
| Machine BlockItems | 2 | Placed `BlockEntity`; dropped item is stateless |
| Transport BlockItems | 2 | Placed `BlockEntity`; dropped item is stateless |
| Side-attachment items | 5 | Configuration/state begins only on a placed host side |
| Full fluid buckets | 5 | Vanilla bucket item identity |

No current item owns custom durable state, so T071 intentionally registers zero
`gt6modern` Data Component types. `Gt6ItemStateAudit` enumerates every current
item, verifies complete runtime coverage and fails startup if custom component
registration and ownership declarations disagree. This keeps the decision
auditable without inventing state merely to exercise an API.

When a real item-owned use case arrives, its component must have a stable ID,
validated codec, network codec only when client presentation requires it,
explicit default/absence semantics and an adjacent-version migration plan under
the T070 policy.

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

## T071 audit, extended by T103 and T127A–T127C

The current 2,651 items are classified as follows:

| Category | Count | State owner |
|---|---:|---|
| Core material/form items | 133 | Registry identity plus vanilla stack count |
| Host-specialized deepslate ore BlockItems | 4 | Registry identity plus vanilla stack count |
| Machine BlockItems | 2 | Placed `BlockEntity`; dropped item is stateless |
| Transport BlockItems | 2 | Placed `BlockEntity`; dropped item is stateless |
| Side-attachment items | 5 | Configuration/state begins only on a placed host side |
| Full fluid buckets | 681 | Vanilla bucket item identity |
| Capability-derived form containers | 326 | Persistent namespaced material Data Component; form remains registry identity |
| Standalone durable tools/armour | 503 | Vanilla durability/equipment components |
| Standalone books | 31 | Vanilla book-component family |
| Standalone bottles/cans | 275 | Vanilla container-component family; 152 fixed bottles expose exact fluid capabilities |
| Stateless standalone items | 588 | Registry identity plus vanilla stack count |
| Standalone BlockItems | 101 | Registry identity; placed subsystem state remains block-owned |

T127B introduces the first justified custom component,
`gt6modern:material_id`. It is a validated namespaced string with persistent
and network codecs. Exactly the 326 form containers declare that component as
their owner; all other items remain assigned to vanilla or external owners.
The 119 placeable forms copy it into schema-1 BlockEntity state and preserve it
through pick/drop. `Gt6ItemStateAudit` enumerates every runtime item and fails
startup if the registry/component boundary diverges from these declarations.
T127C adds 676 buckets beyond the five-fluid starter set and completes 152
fixed bottles through item fluid capabilities. Their selected contents are
represented by the resulting registry item identity, so neither path needs a
second custom Data Component.

When a real item-owned use case arrives, its component must have a stable ID,
validated codec, network codec only when client presentation requires it,
explicit default/absence semantics and an adjacent-version migration plan under
the T070 policy.

# Brass Item Pipe

## Selected legacy type

T084 selects the normal medium member of the first GT6 item-pipe family:

- loader call: `addItemPipes(25000, 25202, 32768, 1, ...)`;
- medium registration: base ID `25000 + 2`, display name `Brass Item Pipe`;
- connector family: `TD.Connectors.PNEUMATIC_ITEM`;
- physical diameter: `8/16` block;
- route step cost: `32768`;
- buffer: one item slot;
- bandwidth: one successful stack movement per second per traversed pipe.

This family is chosen before axles because legacy axles transport RU rotation,
not the current KU packet family. Inventing a KU axle would collapse two
deliberately separate energy systems.

## Modern routing

`core.transport.ItemPipeRouting` runs deterministic weighted Dijkstra over the
T080 component snapshot. Nodes whose one-second transfer capacity is already
spent are excluded before routing. Routes are ordered by total step cost and
then stable node identity, and retain the exact predecessor path.

The entry BlockEntity owns one schema-v2 saved slot (schema-v1 data migrates with
all side masks open). Once per half-second it may attempt routing, but each pipe on a successful route is charged against a strict
one-stack-movement-per-second window. The stack moves directly from the entry
buffer to an `IItemHandler` adjacent to the selected reachable output pipe, as
in the legacy network scan; intermediate pipes do not become item owners.
Simulation, execute and rollback protect against endpoint changes.

Fixed route and direction order replace legacy randomness. Side input/output
configuration now persists as independent six-bit masks: empty hand temporarily
stands in for the unported monkey wrench, after cover interaction declines the
face, and cycles open -> input-only -> output-only -> closed -> open. These
masks gate transfer direction only; they do not alter physical pipe topology.
Restrictive pipe variants and pull/suction behavior remain explicit future
work. `gt6modern:brass` is reserved here only as a semantic
transport material ID; Phase 1 material forms and recipes are unchanged.

T085 gives the pipe generated connection-aware multipart geometry. Its 8/16
centre and per-side arms match the selected legacy medium diameter. Six Boolean
block-state properties are recomputed on the logical server after placement and
neighbour changes; an arm appears for the same item-pipe family or a real item
capability on that face. Collision and selection share the same cached 64-shape
geometry as the visible model.

The generated model currently references Minecraft's built-in Yellow Terracotta
texture. This is project-owned placeholder assembly, not copied legacy art.

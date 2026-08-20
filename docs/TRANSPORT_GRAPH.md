# Pure transport graph

T080 introduces the structural foundation for later pipe and cable systems.
It is intentionally a pure Java model: it does not read a Minecraft world,
subscribe to chunk events, move resources or render connections.

## Identity

- `TransportNodeId` is a namespaced dimension ID plus integer `x`, `y`, `z`.
- Nodes in different dimensions can never share an edge.
- `TransportEdge` stores an undirected connection in canonical node order.
- A component ID is always its lexicographically smallest node.

These rules make snapshots and tests independent of insertion order, hash-map
iteration and traversal order.

## Mutations

`TransportGraph` owns node, edge and component membership on one calling
thread. Actual mutations increment a topology revision; duplicate add/connect
and absent disconnect/remove requests do not.

- Adding a node creates one singleton component.
- Connecting different components merges only those components.
- Disconnecting an edge traverses its former component to distinguish a cycle
  edge from a bridge and splits membership only when necessary.
- Removing a node removes all incident reciprocal edges and partitions only
  the removed node's former component.

No operation scans an unrelated component, and there is no full-network
per-tick rebuild.

## API boundary

Queries return sorted immutable node, edge and component snapshots. The graph
does not expose mutable adjacency or component state. It is not thread-safe;
the future NeoForge world adapter must serialize mutations on the server
thread.

T080 does not model connector family, covers, sided direction, transfer
capacity or flow. T081 maps server-side `TransportNodeHost` BlockEntities onto
the graph. Place/removal and neighbour notifications inspect only a seven-block
local neighbourhood. Chunk load reads only that chunk's BlockEntity map on the
next level tick; chunk unload uses the graph's per-chunk position index. Level
unload discards transient topology and later chunk-load events rebuild it.
T082 adds a typed medium Bronze fluid-pipe host using stable family identity.
T083 adds a pure conservation-checked pressure planner plus transactional 900 mB
Bronze pipe storage and 450 mB/t per-edge flow. T084 adds the medium Brass item
pipe as a separate family with weighted cached-component routes and one stack
movement per second. T085 projects the already verified physical connectivity
into six server-owned Boolean block-state properties, generated multipart
models and matching cached 8/16 collision shapes. Rendering reads topology and
real endpoint capabilities; it does not become a second transport authority.

No graph data is persisted separately in T081. BlockEntities remain the source
of truth, preventing stale saved edges and making world reload deterministic.

## T127D complete transport catalog

The structural graph remains unchanged, but it now has a complete generated
medium catalog and world shell. The pinned loader expands to 1,096 definitions:

- 52 rotational axles;
- 480 electric wires and 150 insulated cables;
- 126 item pipes and 280 fluid pipes;
- six redstone wires, one laser wire and one logistics wire.

`NativeTransportRuntime` constructs a bounded runtime for every tuple. It
resets reservations once per server tick, uses simulate/execute-style item and
fluid reservations, rejects fluids outside each pipe's temperature and
gas/acid/plasma/magic proof contract, keeps EU and RU conductors family-specific
and stores redstone signal only on redstone media. Immutable catalog lookup is
by stable ID, legacy numeric ID, kind, material and variant.

NeoForge registers every definition under
`gt6modern:transport/<kind>/<legacy_id>` as a Block, stateless BlockItem and
schema-versioned BlockEntity. Six connection properties and the existing
attachment component remain local world state; the native transport
capability exposes the typed runtime without declaring Forge Energy semantics.
Datagen emits a separate block model, inventory model, blockstate and self-drop
loot table for all 1,096 registrations. Placeholder iron art is explicitly a
T127H presentation gap, not missing transport behavior.

The generic catalog runtime is the authoritative per-medium constraint and
reservation layer; it does not claim that every catalog BlockEntity already
routes to every machine inventory/tank. The proven Bronze-fluid and Brass-item
lanes remain the end-to-end physical routing references. T127E binds the
complete machine catalog to these native endpoints and is the point where each
producer/consumer family receives its world transfer tests.

## Legacy reference

The inspected reference is the pinned GregTech6 snapshot (materialized on
demand into the Gradle cache, D075):

- `ITileEntityConnector` and `TileEntityBase09Connector` for explicit,
  reciprocal connection state;
- `ITileEntityItemPipe.Util.scanPipes` and `MultiTileEntityPipeItem` for
  visited network discovery;
- `MultiTileEntityPipeFluid` for iterative connected-pipe traversal.
- `MultiTileEntityAxle`, `MultiTileEntityWireElectric`,
  `MultiTileEntityWireRedstone`, `MultiTileEntityWireLaser`, and
  `MultiTileEntityWireLogistics` for the complete connector families and
  their loader-expanded limits.

The modern graph preserves their structural invariants, not their Minecraft
1.7.10 tile APIs or per-transfer recursive scanning strategy. See D036 and the
corresponding `LEGACY_MAPPING.md` row.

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

## Legacy reference

The inspected reference is pinned under `legacy-reference`:

- `ITileEntityConnector` and `TileEntityBase09Connector` for explicit,
  reciprocal connection state;
- `ITileEntityItemPipe.Util.scanPipes` and `MultiTileEntityPipeItem` for
  visited network discovery;
- `MultiTileEntityPipeFluid` for iterative connected-pipe traversal.

The modern graph preserves their structural invariants, not their Minecraft
1.7.10 tile APIs or per-transfer recursive scanning strategy. See D036 and the
corresponding `LEGACY_MAPPING.md` row.

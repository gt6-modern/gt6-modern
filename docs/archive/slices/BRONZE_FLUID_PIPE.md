# Bronze Fluid Pipe

## Selected legacy type

T082 selects the medium member of the pinned GT6 Bronze fluid-pipe family:

- loader call: `addFluidPipes(26120, 26142, 150, ...)`;
- medium registration: base ID `26120 + 2`, display name `Bronze Fluid Pipe`;
- physical diameter: `8/16` block;
- connector family: `TD.Connectors.PIPE_FLUID` on every side;
- one 900 L tank and displayed 450 L/t bandwidth.

This is the first transport because the existing Bronze Steam Engine already
has steam input and distilled-water output. It provides an immediately useful
progression path without prematurely combining fluid, item and energy networks.

## Modern boundary

`core.transport.StarterTransportTypes` owns stable semantic identity:

- concrete type: `gt6modern:bronze_fluid_pipe`;
- compatible family: `gt6modern:fluid_pipe`;
- material: `gt6modern:bronze`.

`neoforge.transport.BronzeFluidPipeBlockEntity` is the world host. The T081
lifecycle adapter sees it through `TypedTransportNodeHost`; adjacent typed hosts
connect only when both sides expose the same family. T082 opens all six physical
sides and stores no redundant connection mask.

T083 adds a schema-v1 900 mB tank, all-side fluid capability and
server-authoritative pressure flow. The pure planner includes the source in the
average, balances into lower-pressure pipes first, then fills machine endpoints,
and limits each edge to 450 mB/t. Every platform move uses simulation followed
by execute and exact rollback, so a changing endpoint cannot duplicate or lose
fluid. An incoming-side marker prevents direct tick backflow.

For reproducible tests, fixed Minecraft direction order replaces legacy random
target ordering. Temperature/material hazards, cauldron special handling and
break-time dumping are still explicit parity gaps.

T085 replaces the temporary full cube with generated multipart geometry. The
medium pipe keeps its legacy 8/16 diameter: an 8/16 centre cube extends an arm
to each connected block face. Six Boolean block-state properties are the
client-visible rendering state, and placement or neighbour changes recompute
them on the logical server. A fluid arm appears for the same transport family
or a real adjacent fluid port. The Bronze Steam Engine is checked by physical
side rather than its temporary stopped capability state, so stopping the engine
does not visually disconnect an attached pipe. Collision and selection use the
same cached 64 connection shapes as the generated multipart model.

The current generated model references Minecraft's built-in Cut Copper texture;
final project art remains a later asset task and no legacy texture is copied.

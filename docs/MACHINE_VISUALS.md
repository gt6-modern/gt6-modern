# Machine facing, state, and necessary dynamic visuals

T111 makes the first two machines readable through normal Minecraft resources.
T112 adds one narrowly bounded Steam Engine energy-color layer after proving
that normal resources are insufficient. Gameplay truth stays in the existing
pure core and server BlockEntities; the client only displays a validated
presentation projection.

## State contract

| Machine | Server truth | `machine_state` | Visible meaning |
|---|---|---|---|
| Kinetic Crusher | `ProcessingPhase.IDLE` | `idle` | No selected process |
| Kinetic Crusher | `ProcessingPhase.PROCESSING` | `processing` | Active or power-paused selected process |
| Kinetic Crusher | `ProcessingPhase.OUTPUT_BLOCKED` | `output_blocked` | Finished work waiting for output capacity |
| Bronze Steam Engine | `stopped == true` | `stopped` | Player/control-disabled; dark gray insert |
| Bronze Steam Engine | enabled, no KU offered this tick | `ready` | Ready/empty/insufficient output; blue insert |
| Bronze Steam Engine | enabled, KU packet offered this tick | `running` | Producing an output pulse; green insert |

Stopped takes precedence even if old stored energy is present. `running` means
that the engine offered a real KU packet; it does not claim that a receiver
accepted it, matching the selected legacy running-loss behavior.

Each block also keeps `facing=north|east|south|west`. Facing and state are
independent, so each machine has exactly 12 valid blockstates. The machine item
uses the neutral `idle` or `ready` model.

## Ownership and synchronization

- Core owns processing and steam/KU rules.
- The server BlockEntity computes the small visual enum.
- A normal block update is sent only when that enum changes.
- No client tick predicts state.
- No custom visual payload exists.
- No duplicate state is added to BlockEntity NBT; a loaded server reconstructs
  the property from authoritative state on its next tick.

This keeps compatibility behavior explicit and lets resource packs replace all
six models without touching gameplay code.

## Resource translation

The pinned GT6 revision supplies 42 exact non-logo CC0 files. Crusher models
combine the six-face `colored` directory, tinted with canonical Bronze, with
one of `overlay`, `overlay_active` or `overlay_running`. The two supplied
front-texture `.mcmeta` files remain normal resource-pack animation.

Steam Engine models combine the exact `front`, `back` and `side` colored and
three discrete colors are a readable T111 frame around the T112 energy core,
not a claim of full legacy geometry parity. T112 moves the static insert to the
exact `engine_hull` layers and reuses the exact `engine` layers for the dynamic
core; it imports no additional art.

## T112 necessity audit

The 32 legacy stored-energy colors cannot be represented cleanly by the current
resource state matrix. Adding the band beside four facings and three semantic
states would create 384 blockstate variants and force a block/chunk model update
whenever energy crosses a band. T112 therefore adds one small BlockEntity
renderer for the Engine only:

- `SteamEngineVisualBands` maps 0..24,000 stored KU into the exact 0..31 legacy
  palette;
- the server sends one bounded integer in the standard BlockEntity update tag
  only when the band changes;
- the same validator handles initial chunk tags and NeoForge live BlockEntity
  packets;
- the client draws one 6×6 `engine` base/overlay quad on the machine front;
- no custom payload, client prediction, per-tick packet or gameplay mutation is
  introduced.

The Crusher remains entirely model/resource driven because its motion is
already represented by exact `.mcmeta` animation. The pinned Engine increments
and synchronizes `mPiston`, but the active legacy `setBlockBounds2` and
`getTexture2` implementation never reads that phase; it only participates in KU
sign selection. T112 deliberately does not invent a moving piston, rod, cage or
pipe animation.

Vertical machine facing and any future genuinely moving geometry remain outside
this task and still require a separate visible-behavior audit.

## Acceptance evidence

Unit and resource tests pin enum projection, the two 12-state definitions, six
generated models, all 32 palette boundaries, minimal update tags, both client
tag-entry paths, colors, item parents and every packaged texture. Two datagen
runs must have an identical aggregate digest. The isolated graphical lane then
joins the real server with the Optimized FPS baseline, asserts server state
through RCON and captures screenshots 16–19 described in
`qa/README.zh_CN.md`. Screenshot 19 holds all five Engines at the same stopped,
south-facing blockstate and varies only stored KU, making the blue-to-red result
independent of the static model variants.

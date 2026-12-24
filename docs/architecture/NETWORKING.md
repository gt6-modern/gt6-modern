# Networking hardening

## Authority boundary

The logical server owns inventories, tanks, energy, recipe completion and
machine controls. A client payload expresses a request only; it never contains
authoritative machine contents or a completed result.

T072 registers one NeoForge 1.21.1 play-to-server payload under protocol
version `1`:

| Payload | Encoded body | Trigger |
|---|---:|---|
| `gt6modern:toggle_steam_engine` | one packed `BlockPos` (8 bytes) | empty-hand use of a Bronze Steam Engine |

The target dimension is implicitly the sender's current server level. The
handler runs on the main server thread and validates that the sender is still
connected, alive, not a spectator, inside the world bounds, within 8 blocks, allowed to interact,
and targeting an already-loaded Bronze Steam Engine. It checks chunk presence
before resolving the BlockEntity, so a forged request cannot force-load a
chunk. Rejected requests are no-ops.

An accepted request toggles only the engine's persisted stopped flag. The
server sends localized feedback through Minecraft's built-in message path; no
custom response payload is needed. Existing Crusher progress and KU display
continue to use vanilla menu data slots. No custom payload is emitted per tick
or for unchanged state.

The current empty-hand control is an early vertical-slice substitute for the
legacy soft-hammer interaction. A future tool system may bind the same
server-side action to a real soft hammer without weakening validation.

T073 adds explicit disconnect rejection and adversarial lifecycle/concurrency
tests. See `docs/architecture/MULTIPLAYER_HARDENING.md`.

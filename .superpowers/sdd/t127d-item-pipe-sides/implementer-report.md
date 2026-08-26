# T127D Item Pipe Side Configuration — Implementer Report

## Scope

- Branch: `agent/codex-terra-b/t127d-item-pipe-sides`
- Base: `bbd203901effa6146fefb827618fa6f26663fe59`
- Legacy evidence: `MultiTileEntityPipeItem` toggles `mDisabledInputs` and
  `mDisabledOutputs`, refuses item-pipe-to-item-pipe configuration, and gates
  directional item transfer.

## Delivered behavior

- `BrassItemPipeBlock.useWithoutItem` gives side attachments first refusal.
  After `PASS`, empty hand temporarily cycles an uncovered non-pipe face:
  open → input-only → output-only → closed → open.
- The server performs the mutation and sends a block-entity update; client
  interaction returns success without mutating state.
- Six-bit input/output masks gate external handlers and active endpoint
  emission without changing physical connectivity, routing order, capacity, or
  return suppression.
- Saved item-pipe state is schema v2. Schema v1 loads both masks open; absent,
  out-of-range, or future side state is rejected.
- Tests cover every face and all four modes, independent faces, persistence,
  malformed state, attachment priority, pipe refusal, and client/server
  interaction authority.

## Changed files

- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntity.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntityTest.java`
- `docs/topics/BRASS_ITEM_PIPE.md`

No registry, catalog, datagen, restrictive-variant, global-ledger, CLAIMS,
PARITY, DECISIONS, or LEGACY_MAPPING files were modified.

## Validation

- PASS: `gradlew.bat :neoforge:compileTestJava :neoforge:jar --console=plain --no-daemon`
- ATTEMPTED, environment-blocked before test discovery:
  `gradlew.bat :neoforge:test --tests org.gt6modern.neoforge.transport.BrassItemPipeBlockEntityTest --console=plain --no-daemon`
  NeoForge ModDev reported `build/classes/java/main is not a valid mod file` while
  starting the Gradle test executor. Compilation succeeded first; this is not a
  test assertion failure.
- PASS: `git diff --check`

## Review notes

- Compliance: ✅ task-only write surface and no shared governance mutation.
- Deviation: runtime test executor could not boot locally, so no runtime test
  assertions were observed in this seat. The targeted test classes compiled.
- Risk: interaction tests exercise the extracted decision seam; a reviewer
  should run the NeoForge runtime suite in a healthy ModDev environment.

# T127D Item Pipe Side Configuration — Implementer Report

## Scope

- Branch: `agent/codex-terra-b/t127d-item-pipe-sides`
- Base: `bbd203901effa6146fefb827618fa6f26663fe59`
- R4 product/test HEAD: `51433e49fddb4daf7094e10bdeb7cb7f4fe16da8`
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

## R2 remote-gate remediation

- The R1 topology oracle incorrectly used `COVER_CONTROLLER` as though a
  stopped controller blocked physical connections. That cover gates host item
  access only. The oracle now installs `SHUTTER`, whose stopped state is the
  existing connection-blocking cover contract: after a side mask is cycled,
  same-family connection remains allowed; a stopped shutter then denies it.
- No production transport or attachment semantics changed.
- PASS: `gradlew.bat :neoforge:compileTestJava --console=plain --no-daemon`.
- ATTEMPTED: targeted `:neoforge:test --tests
  org.gt6modern.neoforge.transport.BrassItemPipeBlockEntityTest` compiled test
  sources, then again stopped before assertions because NeoForge could not
  start Gradle Test Executor 1 (`InvocationTargetException`).

## R3 remote-gate remediation

- The R2 Shutter oracle omitted the independent `COVER_CONTROLLER` that puts
  the attachment host into its stopped state. It now follows the established
  transport test seam: a North controller and East shutter, then zero signal,
  so the East shutter is the asserted physical connection gate after a side
  mask cycle. This is a test-only correction; no production semantics changed.
- ATTEMPTED: `gradlew.bat :neoforge:test --tests
  org.gt6modern.neoforge.transport.BrassItemPipeBlockEntityTest --console=plain
  --no-daemon` compiled test sources, then stopped before assertions at the
  known NeoForge Gradle Test Executor startup `InvocationTargetException`.

## Review notes

- Compliance: ✅ task-only write surface and no shared governance mutation.
- Deviation: runtime test executor could not boot locally, so no runtime test
  assertions were observed in this seat. The targeted test classes compiled.
- Risk: interaction tests exercise the extracted decision seam; a reviewer
  should run the NeoForge runtime suite in a healthy ModDev environment.

## R1 verifier remediation

- I-1 active endpoint oracle: `sendToAdjacentInventory` now delegates to a
  package-visible production-bound endpoint loop. Its test executes open,
  input-only, output-only and closed states against a real `ItemStackHandler`;
  output-disabled and closed states retain the source stack. This makes removal
  or inversion of the active output-mask guard observable.
- I-1 topology and open-path invariants: a cycled item-pipe face remains
  transport-connectable to the same family; a controller supplies stopped host
  state and a stopped Shutter independently denies that connection. The active
  endpoint test also asserts return-side suppression and the one-stack-per-
  second counter window.
- I-1 interaction wiring: the protected block entry point now delegates to a
  minimal production `useWithoutItem` access seam. Tests invoke that production
  method and assert attachment-first short-circuiting, exact adjacent lookup,
  pipe refusal, client non-mutation and server mutation.
- I-1 persistence: schema-2 round-trip now reasserts inventory conservation,
  received-from return suppression and transfer counter state. Malformed tests
  cover both missing masks, invalid direction, negative/excess counter, future
  schema and invalid mask bits.
- M-1: `BRASS_ITEM_PIPE.md` now says schema v2 and records schema-v1
  default-open migration.

## R1 validation

- PASS: `gradlew.bat :neoforge:compileTestJava :neoforge:jar --console=plain --no-daemon`
- ATTEMPTED, environment-blocked: targeted `:neoforge:test --tests
  org.gt6modern.neoforge.transport.BrassItemPipeBlockEntityTest` again compiled
  all sources but failed when NeoForge could not start Gradle Test Executor 1
  (`InvocationTargetException` / the existing ModDev startup issue), before
  test assertions ran.
- PASS: `git diff --check`

## R4 final persistence remediation

- `loadPipeData` now parses and validates schema, direction, counter and masks
  into locals and deserializes inventory into a temporary handler before
  committing any live field. Rejected loads therefore retain all prior live
  state.
- The malformed-state matrix starts with a distinctive Gold stack, independent
  masks, received side and charged counter; every future/incomplete schema,
  missing/invalid mask, invalid direction and negative/excess counter tag also
  carries a different valid inventory. Each rejection asserts the entire saved
  state remains identical, including inventory count, masks, received side and
  counter window/capacity.
- PASS: `gradlew.bat :neoforge:compileTestJava :neoforge:jar --console=plain --no-daemon`.
- ATTEMPTED: targeted `:neoforge:test --tests
  org.gt6modern.neoforge.transport.BrassItemPipeBlockEntityTest` compiled all
  sources but stopped before assertions at the local NeoForge Gradle Test
  Executor startup `InvocationTargetException`.

## Latest-main integration

- `VALIDATED_BASE`: `ccfd13c5a472a7fc1e33b24dc438baccc5ca23ec`.
- Integrated the merged Seat A Crusher work by an ordinary merge commit
  `2774df6539fd1bdba25251cb9cbd2d0da8bfd948` (parents
  `940f031e0345cf508cdcee41707da21f29b693dc` and
  `ccfd13c5a472a7fc1e33b24dc438baccc5ca23ec`). No conflicts occurred.
- The final product tree retains only the Seat B Brass item-pipe production,
  test, topic, and this report paths when compared with the validated base.
- This Windows seat did not run Java/Gradle validation after integration;
  status is `UNVALIDATED_REMOTE`. The controller must run full `test` and a
  separate `build` on 192.168.88.9 at the final pushed commit.

## R5 final-review persistence remediation

- I-1: `loadPipeData` now validates the one-slot inventory envelope before it
  can be committed: `Size == 1`, an `Items` list, at most one slot-0 entry,
  and canonical re-serialization equality after temporary-handler decode.
  This rejects missing/wrong `Size` or `Items`, empty compounds, out-of-range
  slots, and entries that decode permissively to a different inventory.
- I-2: a present `received_from` value with a non-string NBT type is now
  rejected rather than treated as absent.
- The malformed-state matrix additionally covers invalid output masks,
  missing/wrong-type counter fields, wrong-type `received_from`, and the
  inventory structural/semantic cases above. Every case reuses the complete
  live-state equality oracle, so it would expose either partial commit or
  silent Gold-to-empty/Diamond substitution.
- `git diff --check` passed. `gradlew.bat :neoforge:compileTestJava
  --console=plain --no-daemon` was attempted but did not start because this
  Windows seat has neither `JAVA_HOME` nor `java` on `PATH`; status remains
  `UNVALIDATED_REMOTE` and no local test result is claimed.

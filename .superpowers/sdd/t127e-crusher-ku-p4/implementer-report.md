# T127E-CRUSHER-KU-P4 implementer report

## Status

READY_FOR_REVIEW R4 (writer local Gradle unavailable; controller-owned exact-HEAD remote validation passed)

## Base and head

- Base: `bbd203901effa6146fefb827618fa6f26663fe59`
- Product/test handoff head: `a6585a73c6d550441fbed92196194ef54855939f`

## Changed

- Added bounded (maximum four) Crusher batch selection. Input consumption, scaled
  deterministic output and scaled duration are one storage transaction; recipe KU/t is unchanged.
- Added an explicit completed-work state so the real powered Crusher only exposes
  output after an observed KU PUSH then later PULL transition.
- Preserved the received KU phase when its buffer is depleted and persist the Crusher's
  pending-pull/observed-phase state. Awaiting completion keeps the processing visual.

## Legacy references

- `legacy-reference/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1300`
  configures tier-one Crusher 20021 with KU, rear input, `parallel=4` and
  `parallelDuration=true`.
- `legacy-reference/src/main/java/gregapi/tileentity/machines/MultiTileEntityBasicMachine.java:489-505,621-771,808-840`
  establishes signed phase recording, bounded parallel selection, duration scaling
  and push-to-pull completion.

## Validation

- PASS: `:core:test --tests org.gt6modern.core.machine.ProcessingStateMachineTest --rerun-tasks`
- PASS: `:neoforge:compileJava`
- PASS: `:neoforge:test --tests org.gt6modern.neoforge.machine.CrusherStorageAdapterTest`
- R1 PASS: `:neoforge:test --tests org.gt6modern.neoforge.machine.PoweredCrusherTest`
- R1 PASS: `:neoforge:test --tests 'org.gt6modern.neoforge.machine.*Crusher*' --tests org.gt6modern.neoforge.machine.MultiplayerAbuseAndDuplicationTest`

## R1 fix

- The former push-only powered test was updated to require a later push then pull.
- A mutation-sensitive powered test now proves push-only depletion plus reload does
  not complete and the later transition completes exactly once.
- A second powered regression proves full output plus a first pull remains blocked;
  output recovery alone does not complete, while a new push-to-pull completes once.
- Cap/power/overflow: storage tests select 0..4, cap five inputs at four, and reject
  `Math.multiplyExact` output overflow before inventory consumption; powered tests pin
  four-way duration 512 and 16 KU per tick.
- Reload: four-way PROCESSING, AWAITING and OUTPUT_BLOCKED powered boundaries preserve
  conservation and require the correct later pull transition.
- Persistence: schema 3 validates completion-gate/processing-phase combinations fail closed.

## R3 regression disposition

Remote full test at `5e0e0dba` found one failure in the old multiplayer blocked-reload
test: its synthetic `tickProcessing` path persisted an impossible OUTPUT_BLOCKED gate state.
The fail-closed schema-3 validation remains unchanged. The test now drives real signed KU:
progress packets, a first pull blocked by full output, reload, then a fresh push-to-pull
completion, preserving exactly-once output semantics.

- PASS: `:neoforge:test --tests MultiplayerAbuseAndDuplicationTest --tests PoweredCrusherTest --tests CrusherPersistenceTest --no-daemon --max-workers=8`

## R4 verifier-findings disposition

- I-1: schema-2 migration now normalizes gate state from the persisted processing
  phase, preserves a valid persisted observed phase before the persisted KU phase,
  and falls back to `pull` only when neither exists. This cannot manufacture a
  stored-current-PULL/observed-PUSH transition. The blocked-reload oracle keeps
  16 KU with current PULL across reload and proves a no-packet tick cannot commit.
- I-2: inventory, processing, KU and completion metadata are now all parsed and
  validated into temporary values before the first live write. The malformed
  gate matrix uses distinct unconsumed live/source inventories, progress and KU,
  then proves missing/wrong/inconsistent and extra gate metadata leave all live
  serialized state structurally unchanged.
- I-3: tests now prove output-capacity fallback from five inputs to the largest
  fitting batch, a four-way real signed-KU PROCESSING reload, and KU simulation,
  32/64 whole packets, depletion and snapshot phase preservation.
- M-1: this report is bound to product/test head
  `a6585a73c6d550441fbed92196194ef54855939f` and final report-only branch
  head `6ee2d34ff50fe88ec2cf237ce1eea19fd545f91b`. Controller-owned remote
  Docker validation on that exact final branch passed: full `test` 637 tests,
  0 failures, 0 errors, exit 0; separate `build` 48 tasks, exit 0.

## Untested scope

- This writer environment has no Java runtime (`JAVA_HOME` and `java` absent),
  so no local Gradle command was run or claimed for R4. The controller has
  completed the exact-HEAD remote Docker validation recorded above.

## Self-assessment

- Requirements: bounded parallel scaling and the persisted KU phase gate are implemented;
  no registry, datagen, ledger or other tier was changed.
- Deviation: no documentation/decision files changed, as required by the dispatch boundary.
- Risk: the phase gate is exercised through the real powered ticker but needs independent
  mutation-sensitive platform persistence review, especially output-full timing.
- Improvement: add a narrow integration fixture that injects signed native KU packets and
  asserts every await/reload/output-blocked boundary directly.

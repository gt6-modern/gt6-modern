# T127E-CRUSHER-KU-P4 implementer report

## Status

DONE_WITH_CONCERNS

## Base and head

- Base: `bbd203901effa6146fefb827618fa6f26663fe59`
- Product/test evidence head: `43369be98ef2554ccdc59bbf0d1b7c643ba9d3d2`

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

## Untested scope

- Full root `test` and `build`, and the broader NeoForge Crusher processor/persistence
  suites, were not run before handoff.

## Self-assessment

- Requirements: bounded parallel scaling and the persisted KU phase gate are implemented;
  no registry, datagen, ledger or other tier was changed.
- Deviation: no documentation/decision files changed, as required by the dispatch boundary.
- Risk: the phase gate is exercised through the real powered ticker but needs independent
  mutation-sensitive platform persistence review, especially output-full timing.
- Improvement: add a narrow integration fixture that injects signed native KU packets and
  asserts every await/reload/output-blocked boundary directly.

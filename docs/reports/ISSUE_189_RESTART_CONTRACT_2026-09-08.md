# Issue 189 — Crusher restart contract validation

## Task

`Issue 189 — make the Phase 5 process-restart contract fail closed`

## Changed

- `qa/scenarios/phase5_powered_chain.sh`
  - Adds a single-snapshot restart validator for exact phase, Long progress, no rollback, terminal inventory, and RCON failure handling.
  - Allows `PROCESSING`, `AWAITING_COMPLETION`, and `OUTPUT_BLOCKED` on the first restored read; allows completed-before-read `IDLE`; requires `IDLE` after the completion wait.
  - Uses the current Copper Ore 1 → Crushed Copper 2, 128-tick recipe for the saved process-restart scenario.
- `qa/tests/phase5-powered-chain-test.sh`
  - Exercises the production scenario/helper through fake external RCON/server boundaries, including every rejection and acceptance branch found during RED/real-server iteration.
- `qa/run-acceptance.sh`
  - Invokes the Shell fixture and reports Copper saved progress against 128 ticks.
- `docs/reports/ISSUE_189_RESTART_CONTRACT_2026-09-08.md`
  - Records the contract, fixture correction, and final validation evidence.

### Contract implemented

Each checkpoint performs one full RCON read so phase, progress, inventory, and output come from the same snapshot.

- Active phases require Long-typed `progress` greater than or equal to the saved progress.
- `IDLE` permits omitted progress because the modern codec deliberately writes only its phase for idle state.
- Missing/malformed/unknown phase, missing/non-Long active progress, rollback, and failed RCON fail closed.
- Terminal inventory validation extracts each flat item compound, identifies exact NeoForge INT Slot 0/1 within that compound, and checks identity/count only on the same Slot 1 stack.
- Final state requires exactly two `gt6modern:copper_crushed` in Slot 1, no Slot 0 input, and `IDLE` after waiting.

## Legacy references

- Fixed legacy baseline: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`. This QA-only task did not claim or perform new legacy gameplay-symbol research.
- Modern semantic source: `core/src/main/java/org/gt6modern/core/machine/ProcessingStateSnapshot.java` and `ProcessingPhase.java`.
- Modern persistence source: `neoforge/src/main/java/org/gt6modern/neoforge/machine/ProcessingSnapshotNbt.java`.
- Current recipe source: `core/src/main/java/org/gt6modern/core/recipe/generated/GeneratedReviewedProcessingRecipes.java` and generated `processing_recipes/crusher/iron_ore.json`; checked evidence showed Iron Ore → Crushed Hematite 6 / 1152 ticks. The existing reviewed Copper path is Copper Ore → Crushed Copper 2 / 128 ticks.
- Slot-schema source: NeoForge 21.1.230 `ItemStackHandler.java` lines 139–151 and 160: serialization writes `putInt("Slot", i)` and deserialization reads `getInt("Slot")`.
- Runtime evidence: disposable dedicated-server full SNBT for active Iron and terminal Copper states.

## Behavior preserved

- Processing resumes after a real server process restart without rolling progress backward.
- No input is reintroduced or duplicated after restart.
- Output identity and exact count are bound to the actual output slot, not an unrelated substring or stack.
- A legitimate recipe completion racing the first restored read is accepted.
- The final checkpoint still requires completed `IDLE`; an active or blocked state cannot be mislabeled as completed.
- Energy is injected only before saving. The restarted engine/machine finish from persisted state without test-side post-restart refueling.

### Why the restart fixture uses Copper

The earlier Iron fixture was stale: the reviewed recipe is now Iron Ore 1 → Crushed Hematite 6, duration 1152 ticks at 16 KU/t. Real runs advanced from 21 to 424/1152 and then remained at exactly 424 because the saved pulse engine could no longer supply a full 16-KU packet. Increasing the timeout could not complete an under-supplied recipe.

Copper Ore 1 → Crushed Copper 2, duration 128 ticks at the same 16 KU/t, preserves the same save/process-restart/no-reinjection contract and fits within the fixture's pre-save energy budget. This changes only the QA fixture, not production engine or recipe behavior. The captured 1152-tick Iron active snapshot remains a parser regression fixture for nested `outputs` preceding `progress`.

## Intentional differences

None in production behavior. The QA scenario intentionally replaces its obsolete Iron fixture with the current bounded Copper fixture for the reason above.

## Validation

- Meaningful initial RED: the pre-fix production scenario accepted missing active progress; `quality-red.log` exited 1 with `Expected current scenario to reject fixture: missing`.
- Focused REDs also reproduced nested-output truncation, runtime INT Slot/id-last rejection, Slot-last cross-compound binding, Slot-first rejection, and missing final-IDLE enforcement (`quality-binding-red.log`, `quality-slot-first-red.log`, `quality-final-phase-red.log`, plus restart investigation logs).
- Final Shell fixture: GREEN; evidence `.tmp/survival-m1-20260908/quality-green-final.log`.
- Final full `test build`: GREEN in 10 seconds; 52 tasks (3 executed, 49 up-to-date), including source checks; evidence `.tmp/survival-m1-20260908/quality-build-final.log`.
- Final disposable dedicated-server restart (`restart07`): GREEN. PID changed 22034 → 22580; Copper saved at 21/128; run spanned 2026-09-08T12:07:26Z–12:08:52Z; exit 0; `server_world` passed; evidence `.tmp/survival-m1-20260908/quality-restart-07.log` and `quality-restart-07-summary.json`.
- Independent final review raised one Important finding (final checkpoint still allowed an active phase). The failing production-scenario fixture was added first, `require_completed` was implemented only for the second checkpoint, and directed re-review closed at 0 Critical / 0 Important / 0 Minor.

Earlier real runs were diagnostic, not acceptance claims: the first exposed nested SNBT/stale Iron expectations; restart02/03 proved legal Iron restoration but under-supply at 424/1152; restart04 completed Copper but exposed runtime INT Slot/id-last parsing; restart05/06 validated the corrected Copper path before later binding/final-phase hardening.

## Documentation updated

- Added this report.
- `LEGACY_MAPPING.md`: unchanged; no new legacy subsystem classification.
- `DECISIONS.md`: unchanged; no production intentional difference.
- `PARITY_MATRIX.md`: unchanged; this closes QA enforcement rather than changing subsystem implementation status.

## Risks / TODO

- No unresolved Issue 189 restart-contract finding remains in the reviewed scope.
- The Shell parser is deliberately limited to the observed flat ItemStack compounds inside the current full machine SNBT; it is not a general SNBT parser and adds no parsing dependency.
- No live world was touched; real runs used the root-provided disposable acceptance runtime.

## Next task

Return the frozen candidate to the root controller for commit/PR gates. Do not implement another task from this report.

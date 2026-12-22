# Codex Task Prompt

Use this as the normal prompt for each Codex work session.

```text
Read AGENTS.md and docs/PORTING_PLAN.md first.

Execute ONLY task TXXX.

Before editing:
1. inspect repository status;
2. read docs/topics/ARCHITECTURE.md, docs/LEGACY_MAPPING.md,
   docs/DECISIONS.md and docs/PARITY_MATRIX.md as relevant;
   read docs/topics/LOCALIZATION.md for any task with player-visible text;
3. inspect the exact files/symbols in legacy-reference relevant to TXXX;
4. summarize the legacy behavior/invariants you intend to preserve;
5. state what belongs in core and what belongs in neoforge.

Then implement only what TXXX requires.
Do not start any later task.

Before finishing:
- satisfy every acceptance criterion under TXXX;
- add/update tests;
- run ./gradlew test;
- run ./gradlew build;
- run any task-specific validation commands;
- update docs/LEGACY_MAPPING.md, docs/DECISIONS.md and
  docs/PARITY_MATRIX.md when relevant;
- provide the AGENTS.md completion report;
- STOP.
```

## Choosing the task

The generic prompt above is task-agnostic. T000/T001 example prompts
("First run", "Example next run") that used to appear in this section are
historical examples; both tasks are long completed and the task structure has
changed since. Always pick the current task ID and its acceptance criteria
from `docs/PORTING_PLAN.md` — that plan is the source of truth for what to
execute next.

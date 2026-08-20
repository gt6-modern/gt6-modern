# Codex Task Prompt

Use this as the normal prompt for each Codex work session.

```text
Read AGENTS.md and docs/PORTING_PLAN.md first.

Execute ONLY task TXXX.

Before editing:
1. inspect repository status;
2. read docs/ARCHITECTURE.md, docs/LEGACY_MAPPING.md,
   docs/DECISIONS.md and docs/PARITY_MATRIX.md as relevant;
   read docs/LOCALIZATION.md for any task with player-visible text;
3. inspect the exact files/symbols in the materialized legacy snapshot
   (`~/.gradle/caches/gt6-legacy/<commit>`, see `docs/LEGACY_REFERENCE.md`)
   relevant to TXXX;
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

## First run

```text
Read AGENTS.md and docs/PORTING_PLAN.md.

Execute T000 only.

Create the minimal Java 21 project for Minecraft 1.21.1 + NeoForge.
Use a structure that separates a pure-Java `core` module from the
Minecraft/NeoForge `neoforge` module. `neoforge` may depend on `core`;
`core` must not import Minecraft or NeoForge.

Choose and pin exact compatible build/plugin/NeoForge versions and
record those versions in project documentation. Set up JUnit for core.

Acceptance:
- ./gradlew test passes;
- ./gradlew build passes;
- core contains zero imports from net.minecraft or net.neoforged;
- neoforge builds against Minecraft 1.21.1;
- a minimal mod entry point exists;
- do not add GT6 gameplay content;
- update project docs;
- report and STOP.

Do not execute T001.
```

## Example next run

```text
Read AGENTS.md and docs/PORTING_PLAN.md.
Execute ONLY T001.
Follow all T001 acceptance criteria.
Report and STOP.
```

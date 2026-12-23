# B00 fourth Codex review corrections — 2026-10-03

### Task

B00 — 恢复主线和统一基础契约, continuing [draft PR #370](https://github.com/gt6-modern/gt6-modern/pull/370). Address the P1 and two P2 findings in [review 5402661670](https://github.com/gt6-modern/gt6-modern/pull/370#pullrequestreview-5402661670) against `4f02ad4`, then obtain exact-head independent re-review. This is a candidate, not COMPLETE_ON_MAIN.

### Changed

- Saved material aliases: confirmed beyond the previous adapter-only repair. `MaterialFormStacks.material` now supplies the canonical catalog identity without changing raw components. Item/block display, recipe adapter, smeltery and coinage use that boundary; handler crafting already calls it. No core alias table, schema, ratio, exact Item/Tag selector or native ingredient change.
- [Transactional generic cover loads](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4174788719): compound and legacy-list payloads are staged before one live commit. Invalid modern host state, malformed/unknown later legacy entries, duplicate sides and non-compound legacy lists preserve the prior live set. Valid complete/legacy/empty payloads replace the whole set.
- [World-aligned passive-cell artwork](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4174788723): all 39 passive identities use an unrotated default model. Six-way runtime FACING for energy dispatch remains. Boxes/converters retain their rotated variants. Actual datagen changed exactly 39 blockstates; texture/model bytes and B10's separate plate_gem work were untouched.
- Added 15 JUnit tests and four native alias regressions. Necessary visual census regeneration changes only machine-oriented 704→665 and top-bottom-side 18→57, preserving all 9,176 entries and representatives.

All implementation/test edits were authored by Viito `CodeBuddy-CN/deepseek-v4.1-flash`; GPT reviewed/applied the returned edits and ran actual commands. Generated blockstates and census came from existing repository generators.

### Legacy references

Pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `src/main/java/gregapi/data/MT.java`:633 (osmium),1090 (MnO2/Pyrolusite),1108 (CaCO3/Calcite).
- `src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java`:555–609, especially602 (four small dusts to one dust).
- `src/main/java/gregapi/cover/CoverData.java` constructor, `writeToNBT`, `mStopped`; modern SIDE_ATTACHMENTS T091 requires rejection before live replacement.
- `src/main/java/gregtech/tileentity/batteries/eu/MultiTileEntityBatteryEU8.java`, `MultiTileEntityBatteryAdvEU8.java`, `MultiTileEntityPowerCell.java`, and `batteries/lu/MultiTileEntityBatteryLU8.java`: `getTexture2` selects artwork using world side, not facing rotation.

### Behavior preserved

All three saved aliases survive real ItemStack serialization, display with canonical existing translations, craft through mixed alias/canonical grids, and process in real smeltery fixtures; osmium tiny plates also hammer into a canonical coin. Raw components, names, removed components, counts and exact selector semantics remain unchanged. Unsupported materials/forms remain rejected. Raw placement/save/drop copying and exact native ingredient readers deliberately retain their original representation.

Modern corrupt cover payloads no longer partially mutate the live component. Complete configured saves, host stopped state, valid legacy migration and empty-list clearing are covered. Passive artwork remains world-aligned while energy direction remains six-way.

### Intentional differences

None introduced in this round. The earlier explicitly documented configured-cover drop difference remains in the [third-review report](B00-CODEX-REVIEW-ROUND3-2026-10-03.md); this round does not claim to restore legacy configured host-item NBT.

### Validation

- Focused red against original production: **22 tests, 8 expected failures** across the three findings.
- Reviewed fixes: **22/22 focused tests pass**. Actual `:neoforge:runData` passes, writing exactly39 passive blockstates.
- First full build found one stale visual-census freshness assertion. Its log/XML are retained. `node qa/derive-visual-families.js` regenerated the two derived counts; the required full test/build then **passes**, with **2,907 Java tests, zero failures/errors/skips** (core1,504; NeoForge1,077; migration323; localization3), in5m27s. Unchanged module results were legitimately up-to-date; the final NeoForge suite re-executed.
- Python gate suite: **53/53 PASS**.
- Two complete, source-frozen native captures with explicit4GiB game heap: **501 cases each;14 then13 required failures**, durations288.053s and256.687s. **All four added native regressions pass in both.** Gradle used3GiB and4workers; no timeout, missing test, required-flag change or suppressed failure.
- A versus the prior complete capture remains **RED**: igniter and solid-cover assertions reappear, and the ore diagnostic changes count2→1. B versus A remains **RED**: ore count1→2 and embedded igniter coordinates differ; solid-cover passes in B, which is an observation rather than a repair.

Runtime/source: `15272556eb23d40a399f0d97141a7a8ac6495fa7`; tree: `38fc19dbf527099b0c0937404282994e77dced70`. [Raw validation and source hashes](data/B00-REVIEW-ROUND4-2026-10-03/validation-summary.json). JAR36,863,249bytes, SHA-256 `9bd54bf149c3b6006102700bdf1abf5ce5e24c71014ff8828752eec0f4311bfd`.

Actual Viito usage this round: **142,420tokens /3.90 provider-reported credit units**,14 completed calls including rejected drafts. Since continuous-loop approval: **577,161tokens /14.72units**,45 calls. Earlier first-review fixes589,289/14.78 and initial implementation846,037/21.23 remain separate. Currency was not supplied.

### Documentation updated

This report, source-attributed raw validation/model-usage evidence, and the [20-ID residual history](data/B00-ROUND4-GAMETEST-TRIAGE-2026-10-03.tsv). Relevant B00 claim, legacy mapping, decision and parity entries updated; unrelated work preserved.

### Risks / TODO

Full gameplay remains red. The igniter is already in the20-ID history, with the same missing-entity failure class previously observed; it passed the immediately preceding candidate. Current runA's first10-tick callback reaches `ToolAutomaticLifecycleGameTests.saved():94` from line55 with no world block entity, before the cooldown/recovery assertions. `AutoToolBlockEntity` directly extends `BlockEntity` and does not use the changed alias, generic-cover or artwork paths; its code/registration are unchanged. This does not exclude indirect suite layout/timing effects. Product removal, fixture teardown and the disappearance actor are not established. Retain B02's low-confidence environment/intermittent-lifecycle classification, not an inherited-failure waiver or a proven fixture cause.

All other classifications retain their source-limited history and current observations. Normal-terrain and actual-server-restart gates are still not satisfied by the flat same-JVM lane. No all-green, cooldown-repair, merge-ready or complete-package claim is made.

### Next task

Obtain exact-head Codex re-review and continue valid B00 corrections if needed. Human review remains pending; no merge or auto-merge.

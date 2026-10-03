# B00 second Codex review corrections — 2026-10-03

This candidate’s evidence is historical. Codex review on `e2219a7` subsequently identified cover-return, actual-drain filtering and saved-material alias gaps. The [third-review report](B00-CODEX-REVIEW-ROUND3-2026-10-03.md) records the next correction and validation.

### Task

B00 — 恢复主线和统一基础契约, continuing [draft PR #370](https://github.com/gt6-modern/gt6-modern/pull/370). Address the two findings on `0b9be484c0cd9089d622bb0648761c146a64cc96`, validate the combined candidate and obtain an independent re-review. The Owner authorized continuing this same repair/re-review loop until no review issues remain; the PR stays draft for human review.

### Changed

- [P1 portable battery family](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4173414613): confirmed. `BATTERY_ENERGY` described stored charge but did not establish a capability. The actual passive-cell BlockItem/catalog identity now supplies EU/LU family, voltage window, single-item transfer eligibility, capacity and Power Cell directionality. Box admission checks family; counting and each transfer check the full contract. Old wrong-family or component-only persisted stacks remain extractable but cannot transfer energy. Fresh ordinary/filled-cell defaults and explicit zero charge remain distinct. Existing synthetic battery fixtures are replaced with actual catalog items.
- [P2 portal cover eligibility](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4173414608): confirmed. Both host predicates include portal runtimes, allowing real item/fluid-filter installation before activation or pairing. Actual inactive/unpaired capability queries still return null; paired handlers retain their policy wrappers.

The same-path review also found a reachable buffer overspend: capability counts correctly include empty cells, but four such cells with only one packet buffered could cause a four-packet offer. The candidate correction limits the offer to whole packets actually held; its native regression exercises both partial-buffer and full multi-packet output.

Viito `CodeBuddy-CN/deepseek-v4.1-flash` authored every implementation/test edit, including corrections. GPT reviewed and applied the accepted edits and executed validation. Defective or truncated model drafts were reviewed rather than treated as test evidence.

### Legacy references

All references use pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregapi/tileentity/energy/TileEntityBase10EnergyBatBox.java`: `canInsertItem2`, `onTick2` battery capability counts and packet scans.
- `gregapi/tileentity/energy/TileEntityBase08Battery.java`: item family, single-stack and voltage checks; actual injection/extraction packet-count limits.
- `gregapi/tileentity/energy/TileEntityBase09PowerCell.java`: injection refusal and empty-item replacement after extraction below the maximum packet size.
- `gregtech/tileentity/portals/MultiTileEntityMiniPortal.java`: inventory/fluid relays and opposite-side neighbor selection.
- `gregapi/cover/covers/CoverFilterItem.java` and `CoverFilterFluid.java`: resource-specific filtering.

### Behavior preserved

No cross-family conversion through box inventory; capability counts remain independent of charge/headroom, while transfers consume actual charge and capacity. Whole-packet transfers retain the existing bounded modern component representation. One-way Power Cells cannot recharge and return their empty item on depletion. Stored foreign items are recoverable without granting a capability. Existing cover policies, inactive/unpaired portal behavior, dedicated energy direction, catalog IDs and G08 are retained. Core arithmetic is unchanged; item identity and host exposure belong in NeoForge.

### Intentional differences

The outgoing packet offer is deliberately limited to available buffered whole packets. Pinned `TileEntityBase10EnergyBatBox.onTick2` can request more packets than its buffer holds; that overspend/negative-buffer behavior is not preserved. This follows the repository’s no-duplication and valid-persistence invariants. The existing modern bounded charge component/schema is retained. The portal regression uses a documented same-dimension, opposite-side pairing fixture to exercise the actual relay/filter path; it does not claim new cross-dimensional discovery coverage.

### Validation

Final source commit: `7b05fc732a84dd489af2a785fb908f6a1c99cdcf`; tree: `52e810f8fb680a13903d8c9f13237a51b8f25855`.

- `./gradlew test build --no-daemon --console=plain`: **PASS** in 5m25s; 2,883 Java tests, zero failures/errors/skips (core 1,501; NeoForge 1,056; migration 323; localization 3). This includes ten added JUnit tests. [Build log](data/B00-REVIEW-ROUND2-2026-10-03/test-build.log).
- `python3 -m unittest discover -s qa/tests -p test_gametest_gate.py`: **53/53 PASS**.
- Both focused helper checks passed. Final native capture A: **COMPLETE, 493 cases, 14 required failures**. Final native capture B: **COMPLETE, 493 cases, 12 required failures**. Both raw exits are 1; all **four added world regressions pass in both captures**. Both summaries identify the exact published source commit `7b05fc7`.
- Exact comparison A versus initial: **RED**, for the newly observed thermal failure, reappearing solid-cover dirty-flag assertion and ore diagnostic count 1→2. B versus A: **RED**, for ore count 2→1. No missing IDs or required-flag changes; thermal/solid-cover passing transitions are observations, not repairs. [Validation and source attribution](data/B00-REVIEW-ROUND2-2026-10-03/validation-summary.json).
- Resources and generators are unchanged by this round; the existing full build verification tasks remain valid/up-to-date. The earlier actual datagen evidence remains attributed to that unchanged resource state.

One final-source attempt discovered 493 cases but stopped making server-thread progress mid-batch. It was interrupted once and retained as incomplete, without native XML or a COMPLETE marker. It is not a valid comparator baseline or a pass. Two subsequent unchanged-source captures completed using the existing runner’s 600-second timeout; the conditional five-minute diagnostic capture was not needed. No gate or source was changed to suppress the stalled attempt.

The initial corrected source `3046597` also passed test/build and a complete 492-case native capture (13 required failures, all three then-added native regressions passing). Its exact comparison to the prior reviewed capture passed, with only an observed igniter pass. A subsequent source trace found the concrete buffer-overspend case above, so final validation uses the new source and two new captures rather than reusing that earlier run. The [initial raw capture](data/B00-REVIEW-ROUND2-2026-10-03/initial/summary.json), build and comparator remain preserved.

Built JAR: 36,845,876 bytes; SHA-256 `22ee5b498b6b2de810f199439aac57080e424e1ca610d053c80b11686b6b64ba`.

This round’s actual Viito usage is **287,808 tokens / 6.81 reported credit units**, 19 completed calls including rejected/truncated drafts. Prior first-review fixes used 589,289 tokens /14.78 units; the initial implementation used 846,037 tokens /21.23 units. These are separate accounting periods; the provider did not supply a currency. [Full per-call accounting](data/B00-REVIEW-ROUND2-2026-10-03/viito-usage.json).

### Documentation updated

This report, per-round raw validation/model-usage evidence, and relevant clarifications in `LEGACY_MAPPING.md`, `DECISIONS.md` and `PARITY_MATRIX.md`. The branch claim retains B10's independently published current ownership; main is untouched.

### Risks / TODO

The full native suite remains red. The [19-ID triage](data/B00-ROUND2-GAMETEST-TRIAGE-2026-10-03.tsv) retains the previous 18-ID history and newly observed thermal failure. [Residual notes](B00-ROUND2-RESIDUAL-NOTES-2026-10-03.md) trace a reachable shared-rain/thermal interaction without claiming the unlogged cause. The interrupted attempt’s cause is unresolved. No failure was suppressed or converted into an allowlist, and no later pass is labeled a repair.

Independent re-review and human review are pending. No merge or auto-merge is authorized.

### Next task

Obtain Codex re-review, addressing subsequent valid findings within this same PR scope. No new delivery package is started.

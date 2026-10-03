# B00 Codex review fixes — 2026-10-03

This is the first-review candidate’s historical evidence. Codex subsequently identified portable energy-family binding and portal cover eligibility gaps. The [second-review report](B00-CODEX-REVIEW-ROUND2-2026-10-03.md) records their correction and current validation.

### Task

B00 — 恢复主线和统一基础契约: address the eleven findings on [draft PR #370](https://github.com/gt6-modern/gt6-modern/pull/370), validate the combined candidate and request re-review. This is the same restoration package and branch; no merge, main update or next-package implementation is included.

Source commit: `89847a6b3ed81f5ab49f4b456ad06fbe5347afb6`.
Source tree: `27023e83b7a889fba77af36a993d43e7be5f5023`.
This report/evidence update changes no runtime source. The initial candidate report remains historical evidence; this report describes the review-fix candidate.

### Changed

| Review comment | Adjudication and implementation |
| --- | --- |
| [4172685917](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685917): early handler returns | Fixed. Runtime selection happens behind one common item/fluid policy boundary, including drill, survival steam, formed inventory and portal relay. Coarse and resource predicates apply to the chosen handler. Null-sided probes and uncovered raw handler identity remain unchanged. |
| [4172685924](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685924): boiler ITEM advertisement | Fixed. Steam-shell host requirements follow the actual runtime handlers: burning box exposes items, boiler exposes fluids. |
| [4172685930](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685930): emitter signal source | Fixed. Cover-capable catalog machines advertise signal-source support. Native wire connection/power-on/power-off tests exercise Minecraft consumers. |
| [4172685935](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685935): required/optional green count | **Finding disproved for the pinned Minecraft version.** Minecraft 1.21.1 `GameTestServer.java:185` logs the misleading required-tests wording with `this.testTracker.getTotalCount()`; the exact runtime source and bytecode agree. Retained comparison to `native_total`, documented why, and added three mixed optional/required regressions. Substituting `required_count` would reject the real native output. |
| [4172685939](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685939): battery inventory loss | Fixed. Actual block removal snapshots and clears every raw inventory slot before ejecting it. Components and charge survive; same-block state updates do not eject. Real-world tests cover all four and sixteen slots and repeated removal. |
| [4172685943](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685943): model/state mismatch | Fixed. Exact dedicated-host dispatch precedes texture-family routing. Regenerated 154 six-facing-only blockstates: 40 boxes/chargers, 39 passive cells and 75 converters. Every registered dedicated state and model reference is checked. Generic turbines/electromagnets and G08 outputs remain unchanged. |
| [4172685950](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685950): dedicated endpoint covers | Fixed for battery boxes/crystal chargers and packet converters: host requirements, interactions, item filters, energy input/front-output gates, controller-driven cover policies, persistence, visuals, invalidation, rendering and redstone. **Passive-cell portion rejected against pinned legacy:** `TileEntityBase08Battery.java:136` explicitly returns false from `allowCovers`. Passive cells remain cover-free; the test asserts that exception. |
| [4172685955](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685955): endpoint schema versions | Fixed. All three dedicated payloads write schema version 1 and the actual namespaced catalog identity. Typed validation precedes endpoint-state mutation. The previous genuinely unversioned dedicated layout is an explicit v0 migration. Wrongly typed markers are not v0; malformed/unsupported passive saves cannot regain the filled-cell default. |
| [4172685960](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685960): provenance source mismatch | Fixed. Inventory scanning and path enumeration now use pinned Git contents as well as pinned digests. Dirty, deleted, added or differently checked-out files cannot contaminate the ledger. Four new regressions preserve LF/CRLF independence; three drift regressions fail the original generator. Real generated inventory stays byte-identical. |
| [4172685962](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685962): passive charge/reset exploit | Fixed. The real loot output is decorated with current charge and catalog capacity, and actual BlockItem placement restores carried charge, including zero. Fresh untagged filled Power Cells retain their catalog default. Native tests repeat the exact dropped stack through two placement cycles for partially charged/empty ordinary cells and Power Cells. |
| [4172685967](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4172685967): old family factory cast | Fixed. The old family factory dispatches to the dedicated class before the invalid generic cast, with type-safe family callbacks/rendering. Old modern schema-1/2 machine envelopes validate identity and migrate only compatible packet-family charge, clamped to the endpoint capacity. Valid cover identities/configuration migrate independently of energy-family compatibility. Subsequent saves use the dedicated BE id and schema. Tests exercise real `BlockEntity.loadStatic`, then save and load again. |

All implementation/test edits were authored by Viito `CodeBuddy-CN/deepseek-v4.1-flash`; GPT reviewed the outputs, rejected defective drafts, applied accepted edits and ran the actual commands. No model claim substitutes for execution evidence.

### Legacy references

All legacy references are pinned to `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregapi/tileentity/energy/TileEntityBase08Battery.java`: `writeItemNBT2`, charge loading and `allowCovers` (line 136).
- `gregapi/tileentity/energy/TileEntityBase09PowerCell.java`: no injection and empty-cell behavior.
- `gregapi/tileentity/energy/TileEntityBase10EnergyBatBox.java`: inventory, tick, input/output and packet semantics.
- `gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java`: conversion and sided reception/emission.
- `gregapi/tileentity/base/TileEntityBase06Covers.java`; `gregapi/cover/covers/CoverControllerCovers.java`; item/fluid filters and redstone-emitter covers.
- `gregapi/tileentity/base/TileEntityBase09FacingSingle.java` and registered battery/converter subclasses: facing/asset contracts.
- Existing inventory sources/assets under that same pinned commit, with D165's blob-content digest basis.

### Behavior preserved

Charge and item conservation, existing catalog ids, EU/LU and converter input-family isolation, six-way endpoint direction, null-sided probes, formation restrictions, passive no-cover behavior, and existing G08 content remain intact. Cover-controller state controls attachment policies independently of the endpoint's stopped flag. Existing core packet arithmetic and converter waste behavior are unchanged.

### Intentional differences

No new legacy gameplay divergence. Modern schemas deliberately use namespaced ids and versioned semantic state. This adds migration for earlier **modern** saves; it does not promise 1.7.10 world compatibility. Dedicated endpoints now use blockstates matching their actual properties; active overlays without a runtime state channel are not claimed by this correction.

### Validation

- `./gradlew test build`: **PASS**, 2,873 Java tests, zero failures/errors/skips: core 1,501; NeoForge 1,046; migration 323; localization 3. The initial run's sole failure was a stale derived visual manifest after the 154 blockstate changes. The existing `node qa/derive-visual-families.js` generator refreshed it; `--check` and the complete rerun passed. [Final build log](data/B00-REVIEW-2026-10-03/test-build-final.log).
- Python gate suite: **53/53 PASS**. [Log](data/B00-REVIEW-2026-10-03/python-tests.log).
- Native datagen and focused model/resource checks: **PASS**. Nine focused resource tests cover every dedicated identity and generic exclusions. Exactly 154 blockstate resources changed; no model/G08 output changed. [Datagen log](data/B00-REVIEW-2026-10-03/datagen.log).
- Full native capture A: **COMPLETE**, 489 unique cases, **13 required failures**, raw exit 1. [Evidence](data/B00-REVIEW-2026-10-03/run1/summary.json).
- Full native capture B, unchanged runtime source: **COMPLETE**, same 489 cases, **14 required failures**, raw exit 1. [Evidence](data/B00-REVIEW-2026-10-03/run2/summary.json).
- All **10 newly added world regressions pass in both captures**: charge/drop/placement, four/sixteen-slot removal, cover eligibility/interactions/persistence/gates/front emission, and generic/box/converter vanilla wiring.
- A versus the previous PR capture: **comparison FAIL**, with drill sampling reappearing and the ore self-drop diagnostic changing count 2 to 1. Brass and cold-iron passed this observation; they are not claimed repairs. [Exact comparison](data/B00-REVIEW-2026-10-03/compare-run1-vs-pr-head.json).
- B versus A: **comparison FAIL**, because the igniter missing-BE assertion reappeared. No missing ids, changed messages or required-flag changes. [Exact comparison](data/B00-REVIEW-2026-10-03/compare-run2-vs-run1.json).
- [Per-ID residual triage](data/B00-REVIEW-GAMETEST-TRIAGE-2026-10-03.tsv) preserves the prior 18-ID history, both new observations, exact diagnostics, evidence, uncertainty and package ownership. Historical membership is not an allowlist or proof of unrelatedness.

Both native captures truthfully retain `git_revision=24f4a0f…`: they ran the frozen reviewed working-tree changes before publication completed. The 185 raw changed-file blobs and the complete reconstructed Git tree were verified against published source commit `89847a6…`, tree `27023e83…`. The [validation summary](data/B00-REVIEW-2026-10-03/validation-summary.json) records that attribution and the changed-blob identities. No raw capture metadata was rewritten.

Built NeoForge JAR: 36,824,993 bytes; SHA-256 `4c01bb4f99fbde3a34ed8344b50c9da704beb4922838801034f997e097276513`.

This follow-up's actual returned Viito usage: **589,289 tokens / 14.78 provider-reported credit units** across 39 completed calls, including rejected revisions. No currency conversion was supplied. This is separate from the initial B00 implementation's recorded usage. [Breakdown](data/B00-REVIEW-2026-10-03/viito-usage.json).

### Documentation updated

This report and raw native/comparison/build evidence; the current review triage; the deterministic visual-family manifest; review clarifications in `LEGACY_MAPPING.md`, `DECISIONS.md` and `PARITY_MATRIX.md`. Historical reports and assertions retain their original attribution.

### Risks / TODO

The whole-gameplay suite remains red. Known residuals require their owning package's investigation; B00's restored baseline does not waive them. Drill finite sampling is a reachable failure mechanism, not a recording of the random draws; the changed wrapper route is explicitly traced rather than assumed unrelated. Igniter, brass and cold-iron observations remain intermittent/unresolved where stated. No gate was weakened and no rerun-to-green was performed.

Codex re-review and human review remain pending at the time of this evidence commit. The PR stays draft and unmerged. Main and auto-merge are untouched.

### Next task

Codex re-review outcome and human review of PR #370. No new delivery package is started by this follow-up.

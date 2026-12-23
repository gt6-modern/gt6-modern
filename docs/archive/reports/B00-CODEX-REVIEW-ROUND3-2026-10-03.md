> Historical third-review snapshot. The [fourth-review report](B00-CODEX-REVIEW-ROUND4-2026-10-03.md) records subsequent corrections and current validation; these original results retain their source attribution.

# B00 third Codex review corrections — 2026-10-03

### Task

B00 — 恢复主线和统一基础契约, continuing [draft PR #370](https://github.com/gt6-modern/gt6-modern/pull/370). Address the three P1 findings in [review 5401458468](https://github.com/gt6-modern/gt6-modern/pull/370#pullrequestreview-5401458468), reviewed head `e2219a7b90ba413eae1839ba1aef14f1917615e4`, and continue independent re-review until no in-scope review issues remain. No merge or next-package implementation is included.

### Changed

- [4173746834, cover loss](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4173746834): confirmed. A shared server-only helper clears all six attachment slots before returning their items using the existing manual-removal mapping. Battery boxes and converters invoke it on true removal; same-block updates retain covers. The restored generic machine had the same reachable omission, so its removal caller uses the helper too, preserving its existing steam inventory path.
- [4173746838, drained-fluid filter bypass](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4173746838): confirmed. The wrapper asks the delegate what an untyped simulated drain actually returns, evaluates that fluid, and executes only a matching typed drain. This handles mixing-bowl input-first visible tanks versus output-only drain selection, in both allow/deny directions, without mutation during simulation or rejection.
- [4173746841, saved material aliases](https://github.com/gt6-modern/gt6-modern/pull/370#discussion_r4173746841): confirmed. Saved material IDs are canonicalized before catalog support validation. CatalogMaterial recipe matching also accepts the exact existing runtime alias, while raw components and exact Item/Tag selectors retain their prior meaning. Actual ItemStack save/load and recipe round trips cover calcium_carbonate→calcite, manganese_dioxide→pyrolusite and osmium→osmium_elemental.

All implementation/test edits were authored by Viito `CodeBuddy-CN/deepseek-v4.1-flash`. GPT reviewed the returned edits, rejected defective/truncated drafts, applied accepted changes and ran actual commands.

### Legacy references

Pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`:

- `gregapi/tileentity/base/TileEntityBase04MultiTileEntities.getDrops`, `TileEntityBase06Covers.writeItemNBT`/`onToolClick`, `TileEntityBase05Inventories.breakBlock` and dedicated energy host inheritance.
- `gregapi/cover/covers/CoverFilterFluid.interceptFluidDrain`; `gregtech/tileentity/portals/MultiTileEntityMiniPortal.drain`; `gregtech/tileentity/tools/MultiTileEntityMixingBowl.getFluidTankDrainable2`/`getFluidTanks2`.
- `gregapi/data/MT.java`: Os L633, MnO2/Pyrolusite L1090, CaCO3/Calcite L1108; `OreDictPrefix.canGenerateItem`.

### Behavior preserved

Installed cover item counts return once; existing battery components and same-block attachment retention remain intact. Filter decisions use the actual drain resource, preserving output-only selection and fluid quantities. The three supported saved material aliases remain recognizable and match their recipes without rewriting component patches, item counts, names or removed components. Wrong forms, unrelated materials, invalid IDs and exact Item/Tag semantics remain closed. No new schema, alias table, resource generation or G08 change is introduced.

### Intentional differences

Pinned legacy retains configured covers inside the dropped host item's NBT. Modern break handling returns plain standalone cover items, resetting their configuration consistently with existing manual removal. This preserves the consumed cover materials without adding a new cover-item persistence schema. The difference is explicit; no claim of configured host-item NBT parity is made.

### Validation

- Saved-material focused red: 16 tests, two expected failures against the original implementation. Green: 16/16 pass.
- Fluid-wrapper focused red: all five added tests fail against the original implementation. Green: 19/19 pass, including existing runtime-cover and portal checks.
- Full `./gradlew test build --no-daemon --console=plain`: **PASS**, 2,892 Java tests, zero failures/errors/skips (core 1,504; NeoForge 1,062; migration 323; localization 3), in 5m47s. Python gate suite: **53/53 PASS**.
- Three new cover-removal world regressions and one real portal→mixing-bowl drain regression compile. Two default-heap attempts timed out and remain invalid. A SIGQUIT dump showed the native recipe-reload test under 98%-occupied default-heap/GC pressure. With an explicit 4 GiB heap, unchanged source completed capture A: **497 cases, 12 required failures, all 4 added world regressions pass**, in 270.671 seconds. Capture B also completed in **270.012 seconds, 497 cases, 12 required failures**, and all 4 new regressions passed again. Both summaries identify exact source `ba6b7f4`. No gate or failure set was suppressed. A versus the prior reviewed complete capture **passes** with 4 added passing IDs; B versus A remains **red** only for the ore count diagnostic changing1→2, with no new/missing IDs or required-flag changes. [Raw validation/source attribution](data/B00-REVIEW-ROUND3-2026-10-03/validation-summary.json).

Source commit: `ba6b7f40d66713cd46657f607158f3e566ffe2b4`; tree: `5070b9a234584752bb85d2df660926f63cbe2a98`. Built JAR: 36,857,812 bytes; SHA-256 `84c8d97bda1bcbef275c3138113d8b1eaeeafd7688123f4e4dc1d0a0587fde6f`.

This round’s actual Viito usage: **146,933 tokens /4.01 reported credit units**, 12 completed calls including rejected/truncated drafts. Since the continuous-loop approval: **434,741 tokens /10.82 units** across 31 calls. Earlier first-review fixes (589,289/14.78) and initial implementation (846,037/21.23) remain separate periods. The provider did not supply a currency.

### Documentation updated

This report and raw per-round validation/model-usage evidence; the relevant legacy, decision and parity clarifications. Historical reports retain their original source attribution.

### Risks / TODO

The preceding candidate's full native suite remained red, including a newly observed, provisionally fixture-classified thermal failure and one incomplete attempt. Those results are preserved in the [second-review report](B00-CODEX-REVIEW-ROUND2-2026-10-03.md). The [20-ID history](data/B00-ROUND3-GAMETEST-TRIAGE-2026-10-03.tsv) also retains the newly logged raw-iron extra-water assertion from an incomplete attempt. [Source-grounded residual and memory notes](B00-ROUND3-RESIDUAL-NOTES-2026-10-03.md) distinguish observations, inferences and completed captures. The full gameplay suite remains red; the 4GiB capture setting is a tested resource precondition, not a production optimization or waiver.

### Next task

Obtain exact-head Codex re-review. Human review of the draft PR remains pending; do not merge or enable auto-merge.

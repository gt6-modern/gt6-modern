# T128-RCP-SRC-HANDLERS implementation report

## Outcome

The pinned `Loader_Recipes_Handlers.java` slice contains 64 T120 recipe keys. This batch implements and resolves only the 38 `AdvancedCraftingXToY` keys whose runtime behavior is closed by the D086 prefix x registered-material-set model. The other 26 `AdvancedCrafting1ToY` keys remain `UNREVIEWED`; none is marked partially migrated or terminal because the legacy empty-slot modulo selector is not yet modeled.

## Implementation

- Added a minimal core rule DSL with direct, legacy-tag-derived, and divisible-prefix-family plans. Material expansion is the exact intersection of registered input and output form variants.
- Added the complete 64-rule catalog for pinned lines 552-612, 615-616, and 624-625. Its runtime view contains exactly the 38 `XToY` rules.
- Registered one NeoForge custom crafting recipe/serializer (`gt6modern:handler_material_conversion`). It unifies component-backed form containers, registered starter items, and live common-tag identities; accepts only identical form + material inputs; requires the exact occupied-slot count; verifies that both input and output forms are registered for that material; and preserves the material component in the output.
- Added `batch-014-handler-rules` and resolution 025 with exactly the 38 runtime-proven source keys.
- Added a deterministic independent audit. It parses the pinned source and raw form catalog independently from the DSL, checks the reviewed key set, compares all prefix mappings and material-set expansions, and records the exact `1ToY` blocker.

## Parity evidence

- Legacy commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`.
- Legacy source SHA-256: `1a7d8b0a749f4bbc32534e373ed59e5dd4a05bdfae6e8ad0874b640012722167`.
- Source entries / DSL rules: 64 / 64.
- Runtime-proven / audit-only: 38 / 26.
- Prefix mappings: 183.
- Expanded material recipes independently compared: 27,898.
- Expansion SHA-256: `f664e4c813e2244393d4e3b160a8825f9a9cbfffa3ca107781f2a1f93be745be`.
- Semantic ledger outcome for this source path: 38 `MIGRATED`, 26 `UNREVIEWED`, 0 `PARTIALLY_MIGRATED`.

The independent oracle rejects a changed pinned source hash, parses all direct `AdvancedCrafting1ToY/XToY` argument/count tuples, independently expands the `STANDARD_ORE`/`DENSE_ORE` scans and the divisible `wireGt[1..16]` loop, then intersects raw `materialFormVariants`. The core DSL expansion must match every resulting row.

## Validation

Passed locally with JDK 21:

- `:core:test --tests org.gt6modern.core.recipe.rule.HandlerCraftingRuleCatalogTest`
- `:neoforge:test --tests org.gt6modern.neoforge.recipe.HandlerMaterialConversionRecipeTest --tests org.gt6modern.neoforge.recipe.HandlerMaterialConversionRecipeResourceTest`
- `:migration-tools:test --tests org.gt6modern.tools.migration.HandlerRecipeRuleAuditGeneratorTest --tests org.gt6modern.tools.migration.HandlerRecipeResolutionLedgerTest`
- `:migration-tools:verifyHandlerRecipeRuleAudit`
- `:migration-tools:verifyReviewedContent`
- `:migration-tools:verifySemanticCoverage`
- `:neoforge:compileJava`
- `:core:build :neoforge:build` (517 NeoForge tests; forced final rerun green)
- `:migration-tools:test :migration-tools:check :migration-tools:build --rerun-tasks` (22/22 tasks; shared pinned legacy root)

The audit and focused migration tests use the shared read-only pinned legacy checkout at `C:\Users\45928\.codex\gt6-modern-parallel-20260831-b3\01-vanilla\legacy-reference` through `-Phandler_recipe_legacy_root=...`.

Independent-review correction: the first candidate recognized only component-backed form containers and checked only output-form support. The corrected runtime resolver now accepts the registered `gt6modern:copper_ingot`/`c:ingots/copper` identity as well as component-backed inputs, and rejects a generic `form_ingot` stack whose `MATERIAL_ID` is forged to `gt6modern:iron` (iron supports `billet` but not `ingot` in the complete catalog). Both cases are mutation-sensitive tests. Regenerating twice left the rule expansion digest unchanged (`f664e4c8...45be`) and the source ledger at 38 `MIGRATED` / 26 `UNREVIEWED`.

Remote full-gate correction: the first reviewed candidate exposed that `ProgressionReachabilityChecker` rejected the new non-static batch and that `ReviewedContentGeneratorTest` still expected five batches. The corrected progression model records one `handler-rules` runtime carrier with 38 rules separately from its 55 static graph recipes; it reports 93 migrated recipe/rule entries, models reachability only for the 55 concrete graph recipes (4 reachable / 51 unreachable), and explicitly marks 38 dynamic material-set rules unmodeled instead of silently skipping or fabricating static rows. The reviewed manifest now locks six batches, 38 handler rules, `batch-014-handler-rules`, and `gt6modern:handler_material_conversion`.

## Explicit exclusions and blockers

- Lines 552-574, 615-616, and 625 are modeled and audited but not runtime-registered. `AdvancedCrafting1ToY` relies on empty-slot modulo disambiguation through the legacy shapeless-manager selector, so a prefix/material expansion alone is not runtime parity.
- The legacy Thaumcraft-container exclusion in `AdvancedCraftingXToY` is unreachable in the current Phase 12 platform because no Thaumcraft container integration is registered. This batch does not add external-mod compatibility.
- No 007-009 dynamic-row adjudication, CLAIMS, unrelated source path, or external 012-016 file was changed.

## 自评

1. 合规清单：✅ 完整覆盖独占 64 keys；✅ 最小 prefix x material-set DSL；✅ 固定 legacy 独立展开 parity；✅ 38 项真实 runtime 闭环后才写 `MIGRATED`；✅ 26 项继续 `UNREVIEWED` 且审计锁定 blocker；✅ 使用 `batch-014-handler-rules`；✅ 未扩展 007-009/012-016/CLAIMS/其他 sourcePath；✅ 有 focused core/NeoForge/migration tests 与生成器 verify；⏳ 分支 push/草稿 PR 后立即关闭及作者 overlap 检查在提交后执行。
2. 偏离与原因：共享 legacy 路径协调消息到达前，曾在本 worktree 执行一次 `git submodule update --init --recursive`。收到消息后立即停止使用该副本；后续读取、审计和测试只使用指定共享 pinned checkout，且没有删除/改写 submodule 或 junction。为使完整 migration `check` 也遵守此约束，Gradle 现支持 `-Plegacy_reference_root=...`，默认行为仍保持原路径。
3. 已知风险点：① 单个 custom recipe 承载 38 条规则，虽然输入键歧义会在静态初始化时 fail-closed，仍应由 verifier 复核 NeoForge recipe-book/同步生命周期；② starter identity 有注册实例 fast path，外部物品则依赖 live common-tag reload；③ `XToY` 的 Thaumcraft container 特例当前按“依赖不存在，因此不可达”处理；④ 26 条 `1ToY` 的 DSL 只是确定性审计模型，不能被误读为生产注册。
4. 改进建议：后续 `1ToY` brief 应明确现代空槽 selector 的 UI/匹配契约，并要求冲突网格样例；共享 legacy checkout 最好在分派首条消息中固定，以避免并行 worktree 的多余初始化。

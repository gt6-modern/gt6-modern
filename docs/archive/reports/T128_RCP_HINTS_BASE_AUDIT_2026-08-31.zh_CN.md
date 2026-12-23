# T128 Hints 基础展示配方审计报告（2026-08-31）

### Task

`T128-RCP-HINTS-BASE — Loader_Recipes_Hints.java 基础 DidYouKnow 展示分片`

### Changed

- 新增 `migration/generated/t128-hints-base-audit.json`，逐键记录 L49、58、67、76、85、94、103、112 共 8 个 `RM.DidYouKnow.addFakeRecipe` 调用的主题、归属、源证据与裁定阻塞。
- 新增 `HintsBaseDisplayAuditTest`，锁定认领键集与旧 inventory 精确相等、8 个 coverage 行继续 `UNREVIEWED`、没有 resolution033、源证据不被整体误标为 foreign-only，以及 legacy fake/现代展示层边界。
- 本批 `readyRecipeCount=0`，没有创建 `migration/resolutions/033-t128-hints-base.json`，也没有修改语义账本、summary 或任何运行时配方。

逐项结论：

| Legacy line | 展示主题 | 归属核对 | T128 结论 |
|---:|---|---|---|
| 49 | Cinnabar 熔汞、装瓶与冷却提示 | GT6/原版主流程；`TC_Shimmerleaf` 只是一个可选替代步骤 | `UNREVIEWED`，等待展示层等价物 |
| 58 | SENSE 工具获取原版生物头提示 | GT6 工具 + 原版掉落 | `UNREVIEWED`，等待展示层等价物 |
| 67 | Crucible 炼钢提示 | GT6 Crucible、Engine、Burning Box 与材料 | `UNREVIEWED`，等待展示层等价物 |
| 76 | Zinc 镀锌流程提示 | GT6 Crucible、Faucet、Bathing Pot 与材料 | `UNREVIEWED`，等待展示层等价物 |
| 85 | Printer 打印手册提示 | GT6 Printer/Ink 身份 + 原版 Book | `UNREVIEWED`，等待展示层等价物 |
| 94 | GT6 Bookshelf 增强附魔提示 | GT6 Bookshelf + 原版 Enchanting Table | `UNREVIEWED`，等待展示层等价物 |
| 103 | Tap 向容器/炼药锅供水提示 | GT6 Tap/容器 + 原版 Cauldron | `UNREVIEWED`，等待展示层等价物 |
| 112 | 稀有气体来源与 Boule 用途提示 | GT6 材料/机器 + 原版 End Stone | `UNREVIEWED`，等待展示层等价物 |

### Legacy references

- 固定只读源 commit：`3703e40308c8c030763fd6297dea8b210d2a77b1`。
- `src/main/java/gregtech/loaders/c/Loader_Recipes_Hints.java` L49–126：本分片 8 个 `RM.DidYouKnow.addFakeRecipe` 调用及其完整 item/fluid 展示内容。
- `src/main/java/gregapi/recipes/Recipe.java` L293–305：`addFakeRecipe` 明确“只用于 NEI 展示”，并设置 fake 标志；L487–522 的 `findRecipe` 路径显式排除 `mFakeRecipe`。
- `src/main/java/gregapi/data/RM.java` L62：`DidYouKnow`/`Other` 的旧版展示 map 身份；该 map identity 的 T128 终态属于另一个已认领分片，本批不接管。
- 现代证据：D086 明确 fake NEI 条目永不进入 core、显示等价物留到 JEI/EMI 阶段；`PARITY_MATRIX.md` 的 EMI/JEI 当前仍为 `NOT_STARTED`；`LegacyRecipeCatalogGenerator` 按既定策略只计数并排除 `addFakeRecipe`。

### Behavior preserved

- 逐键保留 8 个提示主题和组成证据，没有把展示列表误写成可执行配方，也没有借现有材料、机器或流体身份声称提示 UI 已完成。
- L49 的 Thaumcraft Shimmerleaf 仅是汞流程中的替代提示；审计保留这一外部引用，同时保留同一调用点的 GT6/原版主体，因此整条不判为 `PHASE_13_COMPAT`。
- 其余 7 条都是 GT6 base gameplay 与原版对象组合的帮助内容，`pureForeignOnlyCount=0`。

### Intentional differences

- None。本批只记录当前缺口，没有新增 gameplay 或展示层差异。
- D086 已有的边界继续生效：fake 条目不进入 core；未来展示等价物仍须由 JEI/EMI 或其他玩家帮助层的独立任务决定。

### Validation

- `:migration-tools:test --tests org.gt6modern.tools.migration.HintsBaseDisplayAuditTest --console=plain --no-daemon`：`BUILD SUCCESSFUL`，4 tests，0 failure/error/skip。
- `gradlew test build --console=plain --no-daemon`（JDK 21）：`BUILD SUCCESSFUL in 2m 31s`，48 actionable tasks。
- `git diff --check`：通过。
- `migration/generated/semantic-coverage-ledger.json` 与 `semantic-coverage-summary.json` 未修改；resolution033 不存在。

### Documentation updated

- 新增本审计报告。
- `docs/DECISIONS.md`、`docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md` 均未改：D086 和现有 parity 状态已经给出边界，本批没有终态 resolution 或新 intentional difference。

### Risks / TODO

- 未来不能仅因单个材料、机器、流体或 tap runtime 已存在，就把这些复合帮助内容判为已迁移；需要真正的玩家可见展示载体和逐条内容等价验证。
- L49 若未来拆成 base 提示与 Thaumcraft 兼容提示，必须保持 inventory 原调用点到现代多目标的显式映射，不能静默丢掉任一侧。
- 本批没有实机 UI 验证，因为现代 EMI/JEI 集成尚未开始，且没有新增运行时/UI 行为。

### Next task

由 T128 控制者继续安排其他已认领分片；本实现不处理 Hints tree 分片、RM map identity 或外部 resolution012–016。

## 自评

1. 合规清单：✅ 只覆盖固定 8 个 keys；✅ 不改 CLAIMS；✅ legacy 固定只读；✅ audit-only；✅ 0 terminal 不创建 resolution033；✅ 不碰 Hints tree/RM/外部012–016；✅ 8 条都保持 `UNREVIEWED`。
2. 偏离与原因：无。
3. 已知风险点：L49 的一个 Thaumcraft 替代项最容易被错误放大为整条 foreign-only；测试明确锁定其 GT6/原版主流程证据和混合归属。
4. 改进建议：后续 fake/display 分片应把“旧版不可执行”与“现代显示已实现”分别举证，避免用前者直接推导 `INTENTIONAL_DROP`，或用相关 runtime 身份直接推导 `MIGRATED`。

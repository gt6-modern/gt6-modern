# T128 tree/display hints blocker 审计报告（2026-08-31）

### Task

`T128-RCP-HINTS-TREES — Loader_Recipes_Hints.java tree/display 分片审计`

### Changed

- 新增 `tools/migration/scripts/generate-hints-tree-display-audit.ps1`，从固定 T120 inventory 与 pinned legacy 源确定性生成本分片审计；生成前校验源文件 SHA、inventory 文件 SHA pin 及 12 段完整规范化 `addFakeRecipe` 调用摘要。
- 新增 `migration/generated/t128-hints-trees-audit.json`，逐键覆盖独占的 12 个 `addFakeRecipe` 调用点，并记录源文件与逐调用 SHA-256。
- 新增 `HintsTreeDisplayAuditTest`，锁定精确键/行集合、逐调用摘要、旧版 fake-only 语义、可执行 recipe catalog 排除与分类计数；只断言目标 12 keys 仍为 `UNREVIEWED`、无 `reviewSource`、且 resolution028 不存在，不永久锁死全局 ledger/summary 的基线哈希。
- 新增 `tools/migration/scripts/test-hints-tree-display-audit-mutation.ps1`，在系统临时目录把 L198 调用体的 `IL.Food_Hazelnut.get(1)` 变异为 `.get(2)`，验证生成器非零退出且不写输出。
- ready 子集为 0，因此没有创建预留的 `migration/resolutions/028-t128-hints-trees.json`，也没有新增 runtime recipe 或 viewer integration。

逐项审计结论：

| 旧源行 | 显示主题 | 结论 | 最小充分理由 |
|---:|---|---|---|
| 128 | 六种黑沙/矿砂尘块 → 9 dust 提醒 | `UNREVIEWED` | `DidYouKnow.addFakeRecipe` 仅展示；无现代 viewer card |
| 144 | Sand/RedSand/SoulSand/Stone/Glass/QuartzSand 尘块提醒 | `UNREVIEWED` | `DidYouKnow.addFakeRecipe` 仅展示；无现代 viewer card |
| 162 | Rubber 树、树脂袋、Resin/IC2 Resin、250 mB Rubber Resin | `UNREVIEWED` | GT-owned 指引不能整体按 foreign-only 裁定；无现代 viewer card |
| 171 | Maple 树、钻孔、树液袋、250 mB Maple Sap | `UNREVIEWED` | 非执行型树木交互指引；无现代 viewer card |
| 180 | Willow 叶→stick、原木 Coke Oven 双倍 Charcoal | `UNREVIEWED` | worldgen 树身份不等于这组玩家指引 |
| 189 | Blue Mahoe 叶→stick | `UNREVIEWED` | worldgen 树身份不等于这组玩家指引 |
| 198 | Hazel 叶→Hazelnut + stick | `UNREVIEWED` | 非执行型产物指引；无现代 viewer card |
| 207 | Cinnamon 不再生树皮、knife/axe/saw、GT + HaC 输出 | `UNREVIEWED` | 含 GT-owned 主体，不能因一个 HaC 输出整条标 Phase 13；无现代 viewer card |
| 216 | Coconut 叶→Coconut | `UNREVIEWED` | worldgen 树身份不等于这组玩家指引 |
| 225 | Rainbow 树钻孔、树液袋、250 mB Rainbow Sap | `UNREVIEWED` | 非执行型树木交互指引；无现代 viewer card |
| 234 | Blue Spruce 身份/栖息地、空输出识别卡 | `UNREVIEWED` | worldgen 树身份不等于玩家可见识别卡 |
| 244 | `WoodDictionary.LIST_SAPLINGS` 动态树木产物卡循环 | `UNREVIEWED` | 一个 T120 语法键会动态展开多卡；既无展开 parity，也无 viewer 模型 |

分类计数：尘块显示 2、固定树种指引 9、动态 tree dictionary 显示 1，合计 12。共同 blocker 为 `recipe-viewer-display-layer` 12；L244 另有 `dynamic-tree-dictionary-expansion` 1。

### Legacy references

- pinned legacy commit：`3703e40308c8c030763fd6297dea8b210d2a77b1`。
- `src/main/java/gregtech/loaders/c/Loader_Recipes_Hints.java` L128、L144、L162、L171、L180、L189、L198、L207、L216、L225、L234、L243–257。
- `src/main/java/gregapi/recipes/Recipe.java` L293–304：`addFakeRecipe` 注释明确只用于 NEI 展示，`findRecipe` 找不到 fake recipe；L487–522 的查找路径显式排除 `mFakeRecipe`。
- `docs/DECISIONS.md` D078：静态可执行 recipe catalog 排除 `addFakeRecipe`；D086：fake NEI 条目永不进入 core，显示等价物留给 JEI/EMI 阶段。
- 当前现代树域：`OverworldTrees` / `TreeShapePlanner` / `Gt6TreeFeature` 只承载九种树 worldgen 形态；它们不提供上述 fake display cards。

### Behavior preserved

- 审计精确保留 12 个 T120 source key、源行、显示主题和旧版 fake-only 属性。
- 两个尘块卡分别保留六种输入集合与 9 dust 提示边界。
- 九个固定树种卡逐项保留 habitat、工具/交互步骤、物品/流体提示；Rubber 的 IC2 与 Cinnamon 的 HaC 可选输出没有被误用来覆盖 GT-owned 主体。
- L244 保留 `WoodDictionary.LIST_SAPLINGS` 动态展开性质，未把单个语法调用伪装成一个固定 recipe。
- 所有内容仅成为可验证的 blocker 证据；没有宣称可执行 recipe 或玩家可见 viewer parity。

### Intentional differences

- None。本批没有新增 gameplay difference；只是如实保持 12 个键为 `UNREVIEWED`。
- D086 已决定 fake rows 不进入 core；本批不重复创建设计决策，也不以 worldgen 树身份冒充 display replacement。

### Validation

- `powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-hints-tree-display-audit.ps1` 连续两次：均为 12 entries，SHA-256 均为 `cfde6a0065e5a307249c4f985617c7a73d85a5968898e265a4fc4de88c132810`。
- `powershell -ExecutionPolicy Bypass -File tools/migration/scripts/test-hints-tree-display-audit-mutation.ps1`：通过，输出 `mutation rejected: Loader_Recipes_Hints.java:198 call digest drifted and no output was written`。
- `./gradlew.bat :migration-tools:test --tests org.gt6modern.tools.migration.HintsTreeDisplayAuditTest --console=plain --no-daemon`（JDK 21）：`BUILD SUCCESSFUL in 10s`，本类 5 个测试通过。
- `./gradlew.bat test build --console=plain --no-daemon`（JDK 21）：`BUILD SUCCESSFUL in 30s`，48 actionable tasks（15 executed、33 up-to-date）。
- `git diff --exit-code d63fc8daee9b78630eacbbbf02c52ca65921868b -- migration/generated/semantic-coverage-ledger.json migration/generated/semantic-coverage-summary.json`：通过；这只是完整候选相对基线未改两份全局 coverage 产物的 diff 证据，不作为长期测试 oracle。
- `Test-Path migration/resolutions/028-t128-hints-trees.json`：`False`。
- `git diff --check`：通过。
- 控制者负责的远端独立 full gate 尚未在本 Agent 内执行；本报告不把本地通过提升为远端验收。

### Documentation updated

- 新增本报告。
- `docs/LEGACY_MAPPING.md`、`docs/DECISIONS.md`、`docs/PARITY_MATRIX.md` 均未改：本批没有 terminal resolution、runtime 行为或新 intentional difference。

### Risks / TODO

- T130/JEI/EMI 方案必须先定义非执行型指引卡的数据模型、玩家可见呈现与本地化，再重新裁定这 12 个键。
- L244 还需要对 pinned `WoodDictionary.LIST_SAPLINGS` 做可重复展开/对拍；一个语法键不代表一张固定卡。
- 当前审计只证明旧版展示语义及现代缺口，不证明各树种交互/掉落本身的 runtime 完成度。

### Next task

由 T128 控制者选择下一 source-owner 分片；本实现不开始其他任务。

## 自评

1. 合规清单：✅ 只处理指定 12 keys；✅ pinned source 只读；✅ 未改 CLAIMS、同文件 base/display 分片或外部 012–016；✅ 未写 runtime recipe；✅ 0 terminal 未创建 resolution028；✅ 全局 ledger/summary 未变；✅ 完整调用证据与 mutation fail-closed 测试、审计 JSON、局部测试、报告齐全。
2. 偏离与原因：无。
3. 已知风险点：审计将 worldgen 身份与 player-facing display parity 明确分离；未来 viewer 方案可能改变 blocker 名称，但在真实展示等价物出现前不能形成 terminal resolution。
4. 改进建议：后续 fake/display 分片都应在简报中给出「是否有现代 viewer card」的唯一 terminal 门槛，并单独检查混合 GT-owned/foreign 输出，避免整条误标 `PHASE_13_COMPAT`。

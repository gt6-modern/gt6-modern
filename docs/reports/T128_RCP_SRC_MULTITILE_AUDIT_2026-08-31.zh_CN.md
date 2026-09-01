# T128 MultiTile 内联配方 blocker 审计报告（2026-08-31）

### Task

`T128-RCP-SRC-MULTITILE — Loader_MultiTileEntities.java 内联配方迁移审计`

### Changed

- 新增 `tools/migration/scripts/generate-multitile-inline-recipe-audit.ps1`，从固定的 `legacy-inventory.json` 确定性生成本批审计。
- 新增 `migration/generated/t128-recipes-multitile-audit.json`，逐键覆盖独占的 77 个 recipe 注册调用点；全部标为 `BLOCKED`，账本状态保持 `UNREVIEWED`。
- 新增 `MultiTileInlineRecipeAuditTest`，锁定 77 个键的集合相等、来源目录逐行/逐方法对齐、分类/阻塞计数、关键旧版参数语义，以及语义账本/summary 字节不变。
- ready 子集为 0，因此未创建 `migration/resolutions/022-t128-recipes-multitile.json`，也未创建预留的运行时批 `batch-011-multitile-inline`。

审计分类：

| 分类 | 调用点 |
|---|---:|
| reactor Canner：任意物品 + 缺失形态 | 24 |
| reactor Canner：任意物品 | 1 |
| reactor Centrifuge：任意物品 + 缺失形态 | 20 |
| power-cell Canner：任意物品 + 能量栈状态 | 4 |
| wall Welder：selector + 任意物品 + 缺失形态 | 22 |
| redstone Laminator：动态材料展开 + 任意物品 + 缺失形态 | 6 |
| **合计** | **77** |

最小充分 blocker 计数（同一调用点可有多个 blocker）：`item-reference-model` 77、`form-runtime-model` 72、`circuit-selector` 22、`energy-bearing-stack-state` 4、`dynamic-material-expansion` 6。

### Legacy references

- 只读共享固定源：`C:/Users/45928/.codex/gt6-modern-parallel-20260831-b3/01-vanilla/legacy-reference`，commit `3703e40308c8c030763fd6297dea8b210d2a77b1`。
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java`：
  - L742–790：燃料棒 Canner/Centrifuge 内联配方；
  - L1096、L1100：Hydrogen/Helium-3 power cell 充放填充配方；
  - L1143–1165：普通/致密 wall Welder 配方；
  - L1905–1910：`ANY.Rubber.mToThis` 循环内 redstone wire Laminator 配方。
- 现代边界核对：`ProcessingRecipe`/`MaterialFormStack`/`MaterialFormVariant`、`StarterMaterialForms`、`StarterRecipeMaps` 以及 T127C 流体目录。
- 本任务没有修改或接管 `Loader_MultiTileEntities.java` 的机器 catalog、machine resolution 或 registration 键。

### Behavior preserved

- 审计逐键保留旧版 77 个调用点的 recipe map、源行和方法重载对应关系；目录调用数与 inventory 键数严格相等。
- 燃料棒族锁定 `OP.stick`/`OP.bolt`、空棒/已注册棒物品、`OP.scrapGt`/`OP.dustTiny`/`OP.dustDiv72` 和 Tritium 500 mB 语义。
- power-cell 族锁定 Hydrogen/Helium-3 双向 Canner 配方及 `NBT_ACTIVE_ENERGY` 状态栈要求。
- wall 族锁定 `OP.plate`/`OP.plateDense`、`ST.tag(10)` selector 和注册 wall 输出。
- redstone cable 族锁定 `ANY.Rubber.mToThis` 动态材料展开与 plate/foil 两种输入形态。
- 这些语义目前只作为可验证的阻塞证据保留；没有宣称运行时 parity。

### Intentional differences

- 本批不把 blocker-only 审计伪装成部分迁移：77 个语义账本键仍为 `UNREVIEWED`，不写 `PARTIALLY_MIGRATED`/终态。
- ready=0，因此不创建 resolution022 或运行时配方批；这是账本门禁结果，不是删除或改变旧版玩法。

### Validation

- `powershell -ExecutionPolicy Bypass -File tools/migration/scripts/generate-multitile-inline-recipe-audit.ps1`：两次生成均为 77 entries，SHA-256 均为 `b793b17855459a03bf890c4ce503c523c6c0e7f6ab7f72774c135e4e8e731467`。
- `gradlew :migration-tools:test --tests org.gt6modern.tools.migration.MultiTileInlineRecipeAuditTest --console=plain --no-daemon`（进程级 JDK 21）：`BUILD SUCCESSFUL`，5 tests 通过。
- `gradlew test build --console=plain --no-daemon`（主控提供的只读共享 pinned junction + 进程级 JDK 21）：最终复跑 `BUILD SUCCESSFUL in 25s`，48 actionable tasks。
- `git diff --exit-code e5626cbcff5089bc4ca455cde178b4c2a0c1f8c1 -- migration/generated/semantic-coverage-ledger.json migration/generated/semantic-coverage-summary.json`：通过，语义账本及 summary 字节未变。
- `Test-Path migration/resolutions/022-t128-recipes-multitile.json`：`False`。

### Documentation updated

- 新增本报告。
- `docs/LEGACY_MAPPING.md`、`docs/DECISIONS.md`、`docs/PARITY_MATRIX.md` 均未改：本批没有新增 runtime 行为、终态 resolution 或 intentional gameplay difference。

### Risks / TODO

- 未来迁移须先获得任意 item-stack 引用模型；72 个调用点还依赖缺失形态，22 个依赖 selector，4 个依赖能量状态栈，6 个依赖材料集合动态展开。
- blocker 是当前 ready=0 的最小充分集合，不声称穷尽未来 item/NBT/组件模型的全部设计要求。
- 审计依赖 inventory/catalog 的既有生成格式；测试通过精确键集、行/方法频次和参数片段锁定漂移，但不会代替未来 runtime parity test。

### Next task

由 T128 控制者选择下一个 source-owner 批；本实现不提前扩展 item/form/selector/energy 模型，也不开始其他任务。

## 自评

1. 合规清单：✅ 只审计固定 77 个 recipe 键；✅ 未改机器 catalog/resolution ownership；✅ 只读共享 commit `3703e403`；✅ 锁定 item/form/selector/energy/dynamic blockers；✅ ready=0 未创建 resolution022/runtime batch；✅ 77/77 保持 `UNREVIEWED`；✅ 未改 CLAIMS、其他 sourcePath 或外部 012–016；✅ 生成器、测试、报告均为 batch-local。
2. 偏离与原因：收到共享源磁盘协调消息前曾执行一次本 worktree submodule init；收到后立即向控制者披露并停止使用，未复制/修改 legacy，后续只读主控提供的 pinned junction。该动作未进入 git diff；本批未使用远端服务器。
3. 已知风险点：最可能被挑战的是 blocker 分类的未来命名；测试用精确键集、源目录参数锚点和计数防止其静默漂移，但它仍是审计分类，不是 runtime contract。
4. 改进建议：后续 source-owner 简报应显式给出「blocker-only 保持 UNREVIEWED」规则与 ready=0 时 resolution/runtime batch 均不得创建，避免把审计完成误写成迁移进度。

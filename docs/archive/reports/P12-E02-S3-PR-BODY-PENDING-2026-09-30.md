# 待发 PR（github-write 工具恢复后创建）

- 标题：`feat(P12-E02 S3): one authority for the chance ceiling and an explicit recipe-model boundary`
- base：`main`；head：`agent/captain/e02-recipe-model-boundary` @ `8d5e52e5c`
- **状态**：分支已推，PR **因写工具故障未能创建**（`pull_request_review_write` → `unknown method`；`add_issue_comment`/`issue_write`/`create_pull_request` → `missing required parameter`，字段明明在参数里）

## PR 正文（原文，可直接粘贴）

### 内容（P12-E02 S3）

处理审查债 `[review][H1] #277`「双配方模型并行」。切片定义：`docs/reports/P12-E02-S3-RECIPE-MODEL-BOUNDARY-2026-09-30.md`；认领：`docs/COORDINATION/CLAIMS.md`。

| 交付 | 位置 | 结果 |
|---|---|---|
| ① 常量归一 | `core/.../recipe/UniversalProcessingRecipe.java` | **9 个源码行 / 24 个 token** 的裸 `10_000`/`10000` → 全部改引用 **`ProcessingRecipe.MAX_CHANCE_BASIS_POINTS`**；该文件字面量 **= 0**（含散文），权威引用 16 处 |
| ② 边界显式化 | `UniversalProcessingRecipe:7-27`、`UniversalRecipeIndex:10-25` | javadoc 写明：是什么 / 与 `ProcessingRecipe`/`RecipeIndex` 的分工 / **为何暂不合并** / chance basis-points 权威归属 / `0` 值分歧 |
| ③ 索引决策可证伪 | 新增 `UniversalRecipeIndexLabourTest` | 度量口径 + **结论：不分桶** |

**未动**：`ProcessingRecipe`/`RecipeIndex`/两个 planner 的匹配行为、`#334` 的归一、`UniversalProcessingRecipe` 的校验与默认值语义、任何既有断言。

### ① 先红后绿（grep 型守卫，非人工检查）

新增 `UniversalChanceBasisPointsAuthorityTest`（3 条）：

```
RED（修改前）：
  universalRecipeSourceCarriesNoBareBasisPointLiteral() FAILED
  org.opentest4j.AssertionFailedError: UniversalProcessingRecipe still spells the
    chance ceiling as 10_000 ==> expected: <false> but was: <true>
    at UniversalChanceBasisPointsAuthorityTest.java:46
  3 tests completed, 1 failed  → BUILD FAILED

GREEN（修改后）：tests=3 failures=0 → BUILD SUCCESSFUL
```

守卫实现：定位 repo root → 读源码 → **剥掉块注释与行注释** → 断言无裸 `10_000`/`10000` 且**必须**出现 `ProcessingRecipe.MAX_CHANCE_BASIS_POINTS`（因此不会因「直接 grep」误判）。RED 阶段另两条对照断言（默认补齐 / 权威值接受 / 权威值+1 两模型都拒）**已通过** → 证明归一**只改结构不改行为**。

### ③ 索引结论：**不分桶**

可复现口径（未 instrument 生产代码）：

```
[E02-S3 labour] realCatalogRows=1073 noMatchCandidatesExamined=1073 perScanNanos=138841
[E02-S3 labour] syntheticRows=64 matchingPosition=40 candidateWindow=41
```

- 真实 1,073 行目录**最坏情况**（无匹配、扫全表）≈ **0.139 ms/次**；配方查找不在每 tick 每物品的路径上。
- `find*` 在调 matcher 前已先过 energyProfile / recipe map / selector / 能量预算 → **候选窗口 = 最低匹配 id 位置 + 1**（实测 40 → 41），实际扫描远短于全表。
- 切片定义 §1 明确不得在未测出退化时把分桶当缺陷修；**未测出退化**；分桶还需额外保住「首个匹配次序 / 重复 id 校验 / selector+能量策略」三条 → 无收益的复杂度（YAGNI）。

### 门禁

| 命令 | exit | 计数 |
|---|---|---|
| `:core:test --rerun` | **0** | 346 类 / **1401 项 / 0 失败 / 0 错误** |
| `:neoforge:test --rerun` | **0** | 275 类 / **951 项 / 0 失败** |
| `build -x test` | **0** | BUILD SUCCESSFUL（legacy 先 populate 至 pinned `3703e403`，跑完已清空） |

点名的既有测试全绿：`UniversalProcessingPlannerTest` **6/0**、`UniversalRecipeMatchingBoundTest` **1/0**、`RecipeIndexTest` **11/0**；新增 `UniversalChanceBasisPointsAuthorityTest` 3/0、`UniversalRecipeIndexLabourTest` 2/0。

### ⚠️ 需 owner 决策：两模型对 `0` 的解释确实不同

本片**未选边**（切片 §5 要求「先停下报告」），只把分歧**写进 javadoc** 而非静默略过：

- **旧模型**：`ProcessingRecipe:240-242` `return chance == UNSET_CHANCE ? FULL_CHANCE : chance;` → 存储的 `0` 归一为**必出**。
- **新模型**：`UniversalProcessingPlanner:64-71` `int chance=…; if(chance<10000){ … if(roll<chance) hits++; }` → `chance=0` 时 `roll<0` 恒假 → **从不产出**。neoforge 侧投骰点同语义（`ToolJuicerBlockEntity:133`、`ToolMixingBowlBlockEntity:133`、`ToolSiftingBlockEntity:134`、`ToolRecipeTransaction:75,82`、`ToolAnvilBlockEntity:197,201`）。
- 已排除隐藏归一：JSON 编解码 `UniversalProcessingRecipeJson:75-80/204-206` 原样透传；`UniversalProcessingRecipeManager.normalizeShared` 只做 JSON 往返规范化。

**一个关键事实（决定了修复分两层）**：`0 → 必出` 的归一在 **main 上尚不存在**——它在 mydanyi 的 **#334（未合并）**，且 #334 只覆盖 `UniversalProcessingRecipe` 的**存储侧**（`:41`/`:84-90`），**不覆盖** planner 投骰与上述 neoforge 投骰点。故即使 #334 合入，读原始 `0` 的 planner/neoforge 路径仍会把 `0` 当「从不」。

**建议方向（供 owner 裁）**：legacy `3703e403` 的 `Recipe.java:755-767` 证明 stored `0` = **必出**，故方向应是**归一而非记档分歧**；但它是**行为变更**（波及 planner + 5 处 neoforge 投骰点），应**另开切片**并带 legacy 证据，同时先落 #334 的存储侧。本 PR 不做该行为变更。

### 范围说明

- **不合并两套模型**（#277 的 A/B 属 owner；40 条旧配方是已验收、行为锁定面）。
- 同一常量的裸字面量在 planner/规则层还有大量站点（`UniversalProcessingPlanner:66,69,70` 等），但**不能机械扫**：`BasicProcessingConfig:24 FULL_EFFICIENCY = 10_000` 是**效率** basis points、`ExtruderRuleDefinitions:175`/`ExtrusionPrefixRuleDefinitions:95` 的 `10000(+200)` 是**模具 id 基址**，语义不同。是否扩到 planner/规则层建议另开条目。

**等外部复审；不自行合并。**

## 同样待发的另两份（同一故障）

1. mydanyi 8 个 PR 的复审评论 → 见 `docs/reports/P12-PR-REVIEW-mydanyi-8-2026-09-30.md`
2. #8 共享红石映射几何的 issue → 见 `docs/reports/P12-E02-S2-FOLLOWUP-B-RULINGS-2026-09-30.md` 末尾「待发 issue」一节
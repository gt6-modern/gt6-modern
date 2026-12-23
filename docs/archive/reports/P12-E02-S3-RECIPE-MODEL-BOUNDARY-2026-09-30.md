# P12-E02 S3 —— 双配方模型：常量归一、边界显式化、索引可证伪

- 能力包：**P12-E02**（通用机器库存/槽位、tank、原子事务、版本化保存、服务端权限）
- 切片：**S3 = 处理 `[review][H1] #277`「双配方模型并行」**
- 分支：`agent/captain/e02-recipe-model-boundary`；owner：captain
- 基线：main `cf2adf1a2`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #277（2026-09-10 全方位审查 H1），mydanyi 2026-09-29 复核确认「仍成立」并**降级**了其中一条子主张

## 0. 现状（已在 main 实测，非引自 issue 原文）

两套配方模型并存，规模都不小：

| 模型 | 文件 | 行数 |
|---|---|---|
| 旧（T127F 线，40 条已验收运行时配方） | `ProcessingRecipe.java` | 236 |
| | `RecipeIndex.java` | 203 |
| 新（#258 线，1,073 条 universal recipes） | `UniversalProcessingRecipe.java` | 84 |
| | `UniversalRecipeIndex.java` | 69 |

**已实测的语义分叉（仍在）**：`ProcessingRecipe:50-51` 定义了具名常量
```java
/** Basis points denominator of the legacy chance system: 10000 = 100%. */
public static final int MAX_CHANCE_BASIS_POINTS = 10000;
```
而 `UniversalProcessingRecipe` 在 **9 个源码行 / 24 个 token** 写**裸字面量** `10_000`（`:40` 默认补齐、`:51` 校验上界、`:78-83` 六条表项、`:86`；实现时实测，非 5 处）——**同一个语义常量双份**，且新模型这侧没有引用旧模型的常量。

> #334 已修复「`chance==0` 语义相反」这一**行为**分叉（已验证归一方向与 legacy 一致）。本片处理的是**结构**分叉，不重开 #334。

## 1. issue 原文中已过时/被降级的部分（不要当任务做）

- mydanyi 复核指出：**「没有接 `SchemaMigrationPlan`」类主张应降级**（同一 issue 的旧评论里有类似过度推广，见 #290 的处理方式）。本片**不**推广迁移框架。
- issue 旧评论里「`UniversalRecipeIndex` 无索引 → 必然卡顿」的判断**过强**：其 `find*` 在调 matcher 前已先检查 recipe map / selector / 能量，并非对每条配方做完整匹配；构造器用 `TreeMap` 按 id 排序、**首个匹配次序是确定的**。本片**不得**在未测出耗时/TPS 退化的前提下，把「分桶」当作性能缺陷来修。

## 2. 交付（最小、可证伪）

1. **常量归一（核心）**：`UniversalProcessingRecipe` 的 5 处 `10_000` 改为引用 `ProcessingRecipe.MAX_CHANCE_BASIS_POINTS`；若两模块依赖方向不允许，则在 core 内提取单一权威常量并由**两侧**引用（不得把旧模型的常量复制到新模型再留两份）。
2. **边界显式化（文档 + 代码注释）**：在 `UniversalProcessingRecipe`/`UniversalRecipeIndex` 的类 javadoc 写明：它是什么、与 `ProcessingRecipe` 的分工、**为什么暂不合并**（见 §3），以及 `chance` 的 basis-points 语义归属。
3. **索引决策可证伪**：为 `UniversalRecipeIndex.find*` 的「线性扫描」补一条**度量型**测试或基准（候选数口径可复现），并在 PR 里给出结论：**分桶或不分桶**。分桶**必须保持**：首个匹配次序、重复 id 校验、输入选择器与能量策略（mydanyi 的复核已明确指出这三条约束）。

## 3. 明确不在本片范围

- **不合两套模型为一个**。理由：40 条旧配方属**已验收面**（独立审查 + 行为锁定），合并需逐条重验，且 T129 出口门禁前是否必须统一属 owner 决策；`#277` 的 A/B 选项（合并 vs 划界冻结）**未定案**，本片不擅自选边。
- 不改 `chance==0` 语义（#334 已完成）。
- 不动 planner 的匹配行为、不动 legacy、不动 schema 版本策略（另见 #290）。

## 4. 验收标准

1. `10_000` 裸字面量在 `UniversalProcessingRecipe` 中**归零**，且两侧引用**同一**权威常量（用 grep 型守卫或测试锁定）。
2. 常量归一后，`chance` 校验/默认行为**逐项不变**（**注意**：`0 → 必出` 的归一在 `main` 上**尚不存在**——它在 mydanyi 的 **#334（未合并）** 里，且 #334 只覆盖 `UniversalProcessingRecipe` 的存储侧，**不覆盖** `UniversalProcessingPlanner:66` 的投骰与本片 §5 所列的 neoforge 投骰点。故两模型对 `0` 的分歧在 main 上**真实存在且分两层**）：既有的 `UniversalProcessingPlannerTest`（实际 6 条用例）保持绿，并补一条「两模型对同一 basis-points 值解释一致」的对照断言。
3. 索引部分：给出可复现的候选数/耗时口径 + **明确结论**（分桶或不分桶 + 理由）；若分桶，须有「首个匹配次序不变」「重复 id 仍报错」「selector/能量策略不变」三条断言。
4. 不得放宽/删除任何既有断言；不得在未测出性能退化的前提下声称性能缺陷。

## 5. 风险与注意

- **公共面**：`ProcessingRecipe` 的常量可能被多处引用 → 改名/移动需全仓核对（`grep` 出全部引用点并逐个确认）。
- 本片极易滑向「顺手把两个模型合并」——**那是另一个决策**，需要 owner 先给 A/B 结论。若实施中发现不合并就**无法**完成第 1 条（例如两侧常量语义其实不同），**停下报告**，不要自行选边。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。
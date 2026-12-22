# P12-E02 S6 —— 打断 `material ↔ material.generated` 包级循环

- 能力包：**P12-E02**；切片：**S6 = 处理 `[review][M14] #316`**
- 分支：`agent/captain/e02-material-cycle`；owner：captain
- 基线：main `7b99600ea`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #316（2026-09-10 审查 M14），mydanyi 2026-09-29 复核：「包级互引仍存在，但**目前是结构债务，不是已证实的运行故障**」；#296 复核把「仍需处理的生成包组织问题」也归到本 issue

## 0. 现状（已在 main 实测，环只有两个文件参与）

**向下边（material → material.generated）—— 只有 1 处**
- `core/.../material/StarterMaterials.java:6` `import org.gt6modern.core.material.generated.GeneratedBulkMaterials;`
- `:119`（在 `createRegistry()` L111 内）`for (Material material : GeneratedBulkMaterials.values()) { registry.register(material); }`

**向上边（material.generated → material）—— 不可避免，6 个类型**
- `core/.../material/generated/GeneratedBulkMaterials.java:7-12` import `ElementStats` / `Material` / `MaterialId` / `MaterialTags` / `RgbaColor` / `ThermalProperties`

**该包只有 1 个文件**：`GeneratedBulkMaterials`（`public final class`，`private` 构造，唯一公开面 `public static List<Material> values()`），由 **`tools/migration/.../ReviewedContentGenerator.java`**（`:175` 路径、`:735` 模板）生成。

**关键观察**：`createRegistry()` 已经在做「**多集合合并**」——紧随其后就是 `for (Material material : ChemistryMaterials.values())`（同类写法）。即注册表本就是多个来源的组合，只是其中一个来源恰好住在**被它引用的**包里。

## 1. 交付（断环，**保持产物与行为不变**）

**目标**：消除「`material` 包 import `material.generated`」这一条边；`material.generated → material` 是**本质需要**（生成物要构造 `Material`），不消除。

**候选方案（实施者择一，须在 PR 说明选择理由与代价）**
- **(A) 组装点上移**：`createRegistry()` 保留原签名与位置（有大量调用者，不得改动调用点），但把「把 `GeneratedBulkMaterials.values()` 并入」这一步移出 `material` 包——例如由 `createRegistry()` 接受一个「额外来源」参数并保留一个无参重载，把**调用 generated 的那一步**放到 `material` 包**之外**的组装位置。
  - 代价：需决定「谁来做最终组装」，且不得让所有既有调用者都变成「拿到不完整注册表」。
- **(B) 由生成物反向注册**：让 `GeneratedBulkMaterials` 不被 `material` 直接引用，而是经由一个**中立的 seam**（如 core 内一个不属于 `material` 包的装配类）把两侧合起来。
  - 代价：多一个装配类。
- **(C) 若核查发现 `StarterMaterials` 其实**不必**包含 generated 材料**（即 `createRegistry()` 语义可以只含手写起步集，generated 由上层另并），则可直接删掉该边——**但必须先用证据证明调用者不依赖它在内**（例如逐调用者核对，并跑全量测试）。**不得**在未证明的情况下删边。

### 硬约束
1. **不得改变注册表内容**：`createRegistry()` 的最终材料集合必须**逐项不变**（含 generated 的那些）；这是断环，不是裁剪内容。
2. **不得改动** `createRegistry()` 的既有调用点（`StarterProcessingRecipes:18`、`GeneratedReviewed*Recipes:27/29/98`、`CatalogRecipeFormResolver:66`、`Crafted*` 等）——它们不关心装配发生在哪。
3. **必须同步改生成器**：`ReviewedContentGenerator:735` 的模板若因方案变化而需要改（例如生成物改为不直接被 `material` 引用），**生成器与其测试必须在同一提交内更新**，并跑 `:migration-tools:generateReviewedContent` 验证幂等（`git status` 零 diff）。
4. **加架构守卫**：`core/build.gradle` 已有 `VerifyCoreArchitectureTask`（`:15-25`，`FORBIDDEN_IMPORT` 模式）——**扩展它**（或同风格新增），使「`org.gt6modern.core.material`（不含 `material.generated` 自身）import `org.gt6modern.core.material.generated`」**成为构建失败**。守卫在改动前**必红**。

## 2. 验收标准

1. **守卫先红后绿**：新增的循环守卫在断环前**必须报红**（给红原文，指出 `StarterMaterials.java:6`）；断环后通过，且 `build` 的 `verifyCoreArchitecture` 一并通过。
2. **注册表逐项不变**：用一条**集合相等**断言锁定——`createRegistry()` 的材料 id 集合（与数量）在改动前后相同（给出前后计数与集合比较结果）。
3. **生成物幂等**：`:migration-tools:generateReviewedContent` 跑后 `git status` **零 diff**（若方案改了生成器模板，则改动与生成结果必须自洽）。
4. 既有测试全绿；**不得放宽/删除任何断言**。
5. 其他包级循环**不在本片**（若守卫顺带发现新环，**报告**，不要在同一 PR 里顺手打断）。

## 3. 不在本片范围

- `#296`（recipe ↔ machine）与 `#315`/`#288`（transport 双实现）——分属不同环/不同主题；
- 任何**材料内容**（增删材料、改属性）——本片只动**装配位置**；
- `material.generated → material` 这条向上边（本质需要，不消除）。

## 4. 风险与注意

- **最容易犯的错**：为了让守卫变绿而**顺手删掉 generated 材料的并入**——那会静默改变注册表内容。**硬约束 1** 就是防这个，必须用「集合相等」断言证明。
- 本片触及**多个模块**（core + tools/migration + core/build.gradle）：任何跨模块改动都要跑全门禁，且生成器侧要验证幂等。
- 若实施中发现**无法在不改变注册表内容的前提下断环**（例如所有方案都要动调用点），**停下报告**并给出「为什么」——那意味着本环的正确解法涉及更大的装配重构，属 owner 决策。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。
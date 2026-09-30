# P12-E02 S4 —— form 键单一权威补全（正向已有、逆向缺失）

- 能力包：**P12-E02**；切片：**S4 = 处理 `[review][M5] #287`**
- 分支：`agent/captain/e02-form-key-authority`；owner：captain
- 基线：main `685842d11`（切片定义/认领 commit `c3f5c7138` 的父提交；实现分支基点为 `c3f5c7138`）；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：issue #287（2026-09-10 审查 M5），mydanyi 2026-09-29 复核结论「**已部分修复，尚未完全收敛**；原题「三处」的范围已过时」

## 0. 现状（已在 main 实测）

权威类 **已存在**：`core/src/main/java/org/gt6modern/core/content/MaterialFormKeys.java`
- `:18` `public static final String FORM_PATH_PREFIX = "form_";`
- `:27-28` `public static NamespacedId formItemId(String formPath) { return NamespacedId.parse("gt6modern:" + FORM_PATH_PREFIX + formPath); }`

**但权威只提供了正向操作（formPath → itemId），没有逆向（itemId/path → formPath、是否是 form 项）**，于是调用方各自手写前缀字符串，形成残留：

| # | 站点 | 手工写法 | 类别 |
|---|---|---|---|
| 1 | `core/.../recipe/rule/FormingRuleCatalog.java:325` | `new NamespacedId("gt6modern", "form_" + form)` | **正向**重建（绕过 `formItemId`，也绕过命名空间常量） |
| 2 | `neoforge/.../item/MaterialFormStacks.java:25` | `ResourceLocation.fromNamespaceAndPath("gt6modern", "form_" + formPath)` | **正向**，且用 `ResourceLocation` 而非 `NamespacedId` |
| 3 | `core/.../recipe/rule/FoodIngredientMillingRuleCatalog.java:64` | `path.startsWith("form_")` | **逆向**判定 |
| 4 | `neoforge/.../recipe/OreDictionaryFurnaceNativeDomain.java:112` | `path.startsWith("form_")` | **逆向**判定 |
| 5 | `neoforge/.../recipe/OreDictionaryFurnaceNativeDomain.java:115` | `path.substring("form_".length())` | **逆向**解析 |
| — | 另有 3 处测试站点（`OtherCokeOvenConsumptionTest:166`、`OtherCokeOvenSourceParityTest:177`、`NetherRackDropsTest:86`/`SurfaceRockBlockTest:124`） | 同上 | 测试侧 |

权威的实际使用面很窄（生产只有 4 个文件：`FormCatalogEntry`、`MaterialFormKeys` 自身、`RecipeItemSelector`、`CatalogRecipeFormResolver`）。

> **注意 #287 的另一半**：mydanyi 复核指出生产代码还有 **12 个直接拼接点**属于「配方键格式」（FoodMaterialItems、四个 Wood* 规则、FormingCraftingRecipeProvider、Furnace* 等），范围**大于**本片。本片**只处理 `form_` 前缀的键**（与 `MaterialFormKeys` 同一语义域）；配方键的其余拼接属独立的收敛工作，不在本片。

## 1. 交付（最小、可证伪）

1. **补全权威的逆向操作**（`MaterialFormKeys`）：
   - `public static boolean isFormPath(String registryPath)` —— 判定；
   - `public static String formPathOf(String registryPath)` —— 解析（对非 form 路径应**明确抛错或返回空**，二者择一并写入 javadoc，不得静默返回原串）。
   - 两个方法都必须**基于 `FORM_PATH_PREFIX`**，不得再写字面量。
2. **路由全部 5 个生产站点**到权威（正向用 `formItemId` / 逆向用新方法）；测试侧 3 处**可选**统一（若改，必须保持断言强度不变）。
3. **加 grep 型守卫测试**：禁止生产代码出现裸 `"form_"` 字面量（权威类自身除外）。实现要**剥掉注释**再匹配，避免因注释/文档误判（参考 P12-E02 S3 的 `UniversalChanceBasisPointsAuthorityTest` 做法）。

## 2. 验收标准

1. `grep` 型守卫：生产源码中除 `MaterialFormKeys` 外**无裸 `"form_"`**（含 `"form_" +` 与 `startsWith("form_")`）；守卫在改动前**必红**（给红/绿原文）。
2. 行为零变更：`FormingRuleCatalog`、`MaterialFormStacks`、`OreDictionaryFurnaceNativeDomain`、`FoodIngredientMillingRuleCatalog` 的既有测试全绿；对 `formPathOf` 补**边界用例**（非 form 路径的行为、空前缀、含 `form_` 但不是前缀的情形）。
3. `MaterialFormKeysTest` 保持在绿，并补新方法的用例。
4. 不得放宽/删除任何既有断言；不得改任何注册名/键值（这是**纯结构归一**，产物必须逐字节不变）。

## 3. 不在本片范围

- 配方键其余 12 个拼接点（mydanyi 复核已划出，另开条目）；
- `#335`（form 词汇方言别名）——那是**词汇**问题，本片是**前缀键**问题；两者都改 `RecipeItemSelector` 附近，但**不得合并**，避免一片做两件事；
- 任何 `form_` 之外的前缀/键格式。

## 4. 风险与注意

- `MaterialFormKeys` 在 `core/content`，`MaterialFormStacks` 在 `neoforge` —— neoforge 依赖 core 是允许方向；但**core 不得**反向依赖 neoforge（架构边界）。
- `OreDictionaryFurnaceNativeDomain:115` 用 `path.substring(...)` 取的是**注册表 path**，不是完整 id；引入 `formPathOf` 时必须区分「传 path」与「传 id」，写错会静默取错片段 → 该方法应只接受 **path** 并在 javadoc 写明。
- 若发现某个站点其实需要**与 `FORM_PATH_PREFIX` 不同的语义**（例如它处理的是别的命名空间的前缀），**停下报告**，不要强行归一。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。
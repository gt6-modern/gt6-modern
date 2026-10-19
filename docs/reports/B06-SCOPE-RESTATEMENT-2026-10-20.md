# B06 第一阶段范围重估报告（2026-10-20）

- 角色：implementer（builder，dsh / Team2），模式 `change`
- 分支：`agent/lead/b06-trees-agriculture-bees`，base `53e1bccc7`
- legacy 基准：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 结论：**本阶段不做实现迁移**，改判为范围重估。理由见 §5。

---

## 0. 一句话结论

scout 报告 `.tmp/b06-first-stage-scope.md` 的「81 条可迁」口径**不成立**。按可复现的物理行枚举与三路可解析性校验，`Loader_Recipes_Food.java` 的真实可迁集是 **88 条物理行**（对应 74 个 distinct legacy 行号中的 58 个），另有 **16 条阻塞**。

同时，本报告**更正本实现者先前提交的一条错误结论**：曾报告「食物材料未注册进 `StarterMaterials` → 117 处阻塞」，该结论已被实测推翻，详见 §3.3。

---

## 1. 物理行枚举方法论（可复现）

`Loader_Recipes_Food.java` 共 832 行、304 个 `addRecipe*` 调用点。其中一部分调用点位于 `for` 循环体内，单个源码行会在运行期展开为多条配方。因此「可迁条数」必须先定义计数单位，否则数字无法比较。

### 1.1 四条展开规则（R1–R4）

| 规则 | legacy 形态 | 展开语义 | 是否可静态枚举 |
| --- | --- | --- | --- |
| **R1** | `for (ItemStack tStack : ST.array(f1.mat(M,c1), f2.mat(M,c2), ...))` | 数组字面量，元素个数与形式均已知 | **是**：每个元素一行，按源码顺序 |
| **R2** | `for (FluidStack tWater : FL.waters(1000))` | `FL.java:687-689` 展开为 4 条流体的 `FL.array(...)`：`FL.Water`、`FL.MnWtr`、`FL.DistW`、`FL.SpDew`（数量参数按 `waters(aWater, aDistilled, aSpectralDew)` 三参重载，默认三者相等） | **否**：运行期流体族 + `FL.mul(tWater, n, d, T)` 分数缩放 |
| **R3** | `for (String tWine : FluidsGT.WINE)` / `FluidsGT.FRUIT_JUICE` / `FluidsGT.COOKING_OIL` / `FluidsGT.VINEGAR` | 运行期字符串族 + `if (FL.exists(...))` 门 | **否** |
| **R4** | `for (OreDictMaterial tMat : ANY.Flour.mToThis)` | OreDict 运行期材料集 | **否** |

### 1.2 本切片涉及的 R1 循环体（实测行号）

| 循环头 | 展开元素 | 体内行 | 展开后行数 |
| --- | --- | --- | --- |
| L44 / L46 / L48 / L50 | 7 forms（`dustTiny`/`dustSmall`/`dust`/`nugget`/`chunkGt`/`billet`/`ingot`） | 45 / 47 / 49 / 51 | 用于 canning，不在本切片 |
| L746 | 3 forms × `MT.Milk` | 747 | 3 |
| L749 | 3 forms × `MT.Peanut` | 750 | 3 |
| L752 | 3 forms × `MT.Hazelnut` | 753 | 3 |
| L755 | 3 forms × `MT.Chocolate` | 756–759 | 12 |
| L761 | 4 forms（含 `gemChipped`）× `MT.Sugar` | 762–768 | 28 |
| L770 | 3 forms × `MT.Chili` | 771–772 | 6（其中 771 引用 `IL.*`，不在本切片） |

### 1.3 本切片的行数账

| 来源 | 物理行数 |
| --- | --- |
| Fermenter L61–89（4 材料对 × 7 forms，R1 已按源码逐行写出） | 28 |
| Mixer L555 单行 | 1 |
| Distillery L559–579（含 L575 `FL.Sap` 行） | 21 |
| Injector L596–603（R2 体内） | 6 |
| Drying L655–657 | 3 |
| Mixer L746–772（R1 展开后） | 45 |
| **合计** | **104** |

> 计数口径说明：104 是「物理配方行」，不是 legacy 源码行号数。本切片共涉及 **74 个 distinct legacy 行号**，经 R1 展开后为 104 条物理行 = 88 条可迁（58 个行号）+ 16 条阻塞（16 个行号）。

---

## 2. 判定规则（本报告使用的唯一判据）

一条行**可迁**当且仅当同时满足：

1. **不在既有批次已覆盖集合内**（`migration/reviewed/*.json` 中 `legacyProvenance.legacyFile` 指向本 loader 的行号集合，实测 124 个行号）；
2. **不是 R2/R3/R4 运行期展开**；
3. **item 侧形式可解析**：`catalog_material` 选择器校验的是 `CompleteContentCatalog.loadDefault().supports(material, form)`，或该 form 由 `CatalogMaterialBindings` 声明为原生物品 provider；
4. **fluid 侧可解析**：`FL.Symbol` 命中 `fluid-catalog.json` 的 `fluids[].legacyAliasLabels`，或 `FL.make("name")` 命中 `fluids[].legacyNames`。

### 2.1 关键澄清：universal lane 不查运行时材料注册表

判据 3 的口径是本报告与 scout 报告的核心分歧点，实测证据链：

- `RecipeItemSelector.CatalogMaterial` 的紧凑构造器校验 **`CompleteContentCatalog.loadDefault().supports(catalogMaterial, catalogForm)`**，`RecipeItemSelector.java:15-27`。它**不**触碰 `StarterMaterials`。
- `UniversalReviewedRecipes.java:159-160` 的 `variant(...)` 才调用 `StarterMaterials.createRegistry().require(...)`；而 `variant(...)` 仅被 `kind:"material"` 选择器（L245）与 `materialForm` 输出提示（L260）使用。`catalog_material` 分支（L243-244）不经过它。
- 生成物 `GeneratedReviewedUniversalRecipes.java` 中 `materials.require` 出现次数实测 = **0**。
- 运行时 form 物品由 `Gt6Items.registerCatalogFormItems()` 遍历 `COMPLETE_CATALOG.activeForms()` 全量注册，因此 `gt6modern:form_<form>` 对所有 active catalog form 都存在。

**对照**：`fluid-processing-recipes` 通道（`ReviewedContentGenerator.generateFluidRecipesJava`，L1024-1095）**确实**通过 `stack(materials, forms, ...)` → `materials.require(...)` 解析 `item_outputs`，食物材料在该 lane 会真实失败。两条 lane 的约束不同，不能混用结论。

### 2.2 两条 lane 对运行时材料注册表的依赖差异（实测计数）

| 生成物 | `materials.require` 出现次数 | `variant(...)` 调用点 | 结论 |
| --- | --- | --- | --- |
| `GeneratedReviewedUniversalRecipes.java` | **0** | **0**（L97-98 仅为定义本身） | 不依赖运行时材料注册表；只依赖 `CompleteContentCatalog` |
| `GeneratedReviewedFluidProcessingRecipes.java` | **1**（L2891，`stack()` helper 内） | — | `item_outputs` 行依赖运行时材料注册表 |

**lane 归属说明（防止后人误推）**：「把食物材料注册进 `StarterMaterials`」**不是** universal lane 的前置条件，而仅是 `fluid-processing-recipes` lane 的 `item_outputs` 路径的前置条件。本切片的 88 条可迁行全部走 universal lane，**不依赖**此项。

### 2.3 `FL.CO2` 与 `FL.waters(1000)`：两类不同的阻塞

这两类容易被混为一谈，实测区分：

| 阻塞类 | 本质 | 涉及行 | 可否静态展开 |
| --- | --- | --- | --- |
| `FL.CO2` | **解析目标缺失**：`MT.CO2.gas(U4, T)` 是 material-gas 派生流体，不是 `fluid-catalog.json` 中的 `legacyAliasLabels`/`legacyNames` 条目。catalog 中确有 `gt6modern:carbon_dioxide`（`legacyNames: ["carbondioxide"]`，`legacyAliasLabels: ["CarbonDioxide"]`），但**没有** `CO2` 这个别名标签，因此 `FL.CO2` 形式的引用无法按现有 alias 表解析 | L601、L603 | 该条本身是单条静态行，但流体引用形式需另行裁定 |
| `FL.waters(1000)` | **单条静态行被展开为多流体族**：`FL.java:687-689` 的 `waters(aWater, aDistilled, aSpectralDew)` 返回 `FL.array(FL.Water, FL.MnWtr, FL.DistW, FL.SpDew)` 四个流体，且行内还有 `FL.mul(tWater, n, d, T)` 分数缩放 | L596–L599、L601、L603 | 不可静态枚举，需运行期规则 DSL |

L601/L603 同时命中两类，属重叠行；按 legacy 行号去重后阻塞总数仍为 16。

---

## 3. 实测结果

### 3.1 总账

| 项 | 数 |
| --- | --- |
| 物理行总数 | **104** |
| 可迁 | **88** |
| 阻塞 | **16** |

### 3.2 可迁 88 条按通道分布

| 通道（recipe map） | 条数 |
| --- | --- |
| mixer | 46 |
| fermenter | 28 |
| distillery | 12 |
| drying | 2 |
| **合计** | **88** |

按 legacy 行号（展开后计数）：

```
L61..L67   各 1   （Fermenter meat_raw  → meat_rotten，7 forms）
L68..L74   各 1   （Fermenter meat_cooked → meat_rotten，7 forms）
L76..L82   各 1   （Fermenter fish_raw   → fish_rotten，7 forms）
L83..L89   各 1   （Fermenter fish_cooked → fish_rotten，7 forms）
L555       1      （Mixer milk/dust + soda 500 → spoiledmilk 1000）
L559..L565 各 1   （Distillery 7 条，含 sugar 原生物品输出）
L567       1      （Distillery maplesap 125 → maplesyrup 50 + distilled_water 50）
L576..L579 各 1   （Distillery 酱料族，含 chili/gunpowder dust 输入）
L656       1      （Drying maplesap 250 → distilled_water 100 + minecraft:sugar 1）
L657       1      （Drying reedwater 200 → distilled_water 50 + minecraft:sugar 1）
L747/750/753 各 3 （Mixer 3 forms）
L756..L759   各 3 （Mixer chocolate 3 forms）
L762..L768   各 3 （Mixer sugar 3 forms，gem_chipped + dust_small + dust_tiny）
L772        3     （Mixer chili 3 forms）
```

> 关于 L762–L768 的 4 形式与 L770 的 3 形式：`gem_chipped` 已确证存在于 form catalog（`modernPath: "gem_chipped"`, `active: true`，`gt6modern:sugar` 的 `formPaths` 含 `gem_chipped`），故 scout 「gemChipped 4 行可能降级」的疑虑**不成立**——`gem_chipped` 行可迁。但 `sugar/dust` 在 content catalog 中**不存在**形式变体，因此这 4 个行号实际按 3 forms 计（`gem_chipped`/`dust_small`/`dust_tiny`）。

### 3.3 阻塞 16 条（逐条点名）

| # | legacy 行 | 通道 | 阻塞类 | 实测依据 |
| --- | --- | --- | --- | --- |
| 1 | L566 | distillery | 已迁移 | `batch-018-food-fluids.json` 已有 `distillery/f05_food_l566` |
| 2 | L568 | distillery | 已迁移 | 同上 `f05_food_l568` |
| 3 | L569 | distillery | 已迁移 | 同上 `f05_food_l569` |
| 4 | L570 | distillery | 已迁移 | 同上 `f05_food_l570` |
| 5 | L571 | distillery | 已迁移 | 同上 `f05_food_l571` |
| 6 | L572 | distillery | 已迁移 | 同上 `f05_food_l572` |
| 7 | L573 | distillery | 已迁移 | 同上 `f05_food_l573` |
| 8 | L574 | distillery | 已迁移 | 同上 `f05_food_l574` |
| 9 | L575 | distillery | `FL.Sap` 缺失 | `fluid-catalog.json` 中 `fluids/sap-fe15f9a2d95b2604` 为 `resolution:"PHASE_13_COMPAT"`、`target:""`；681 条 `fluids` 无 `legacyAliasLabels`/`legacyNames` 命中 `Sap` |
| 10 | L655 | drying | `FL.Sap` 缺失 + 门控 | 同 #9；且该行位于 `if (FL.Sap.exists())`（L654）门内 |
| 11 | L596 | injector | R2 运行期展开 | 位于 `for (FluidStack tWater : FL.waters(1000))`（L581）体内 |
| 12 | L597 | injector | R2 | 同 #11 |
| 13 | L598 | injector | R2 | 同 #11 |
| 14 | L599 | injector | R2 | 同 #11 |
| 15 | L601 | injector | R2 + `MT.CO2.gas` | 同 #11；且含 `MT.CO2.gas(U4, T)`，`FL.CO2` 是 material-gas 派生，不是 catalog alias |
| 16 | L603 | injector | R2 + `MT.CO2.gas` | 同 #15 |

阻塞分类计数：已迁移 8 / `FL.Sap` 缺失 2 / R2 运行期展开 6 = 16。其中 L601、L603 同时命中 R2 与 `FL.CO2` 两类（重叠），按行去重后仍为 16 条。

#### 3.3.1 已迁移 8 条的去重证据

这 8 条不是「遗漏」，而是**已由 `migration/reviewed/batch-018-food-fluids.json` 以完全相同的 `sourceEntryKey` 覆盖**。逐条实测对照（batch key vs `legacy-inventory.json` key）：

| legacy 行 | batch-018 中的 `sourceEntryKey` | 与 inventory key 相同 | modernId |
| --- | --- | --- | --- |
| L566 | `recipes/src-main-java-gregtech-loaders-c-loader_recipes_food.java-566-c19-addrecipe1-40dc637301f2d308` | ✅ | `distillery/f05_food_l566` |
| L568 | `...-568-c19-addrecipe1-db56597116b2350d` | ✅ | `distillery/f05_food_l568` |
| L569 | `...-569-c19-addrecipe1-56ecc31b5f5a2292` | ✅ | `distillery/f05_food_l569` |
| L570 | `...-570-c19-addrecipe1-d0126d9dc4c02d1a` | ✅ | `distillery/f05_food_l570` |
| L571 | `...-571-c19-addrecipe1-3e357dffa099b3ea` | ✅ | `distillery/f05_food_l571` |
| L572 | `...-572-c19-addrecipe1-cca645b09aeee7c1` | ✅ | `distillery/f05_food_l572` |
| L573 | `...-573-c19-addrecipe1-b3c4aab91ccca877` | ✅ | `distillery/f05_food_l573` |
| L574 | `...-574-c19-addrecipe1-360e9147a2b0cd02` | ✅ | `distillery/f05_food_l574` |

即：这 8 条在 scout 口径里被算作「待迁」，实际是**重复计数**。这是 81 → 88 口径差异的一个具体来源（详见 §4）。

### 3.4 明确不在本切片判定范围的行（保留 scout 口径）

| 类别 | 依据 |
| --- | --- |
| 动态 `aEvent` 回调（63 处） | 需 OreDict listener / 规则 DSL，D086 deferred |
| `Loader_Recipes_Crops.java`（133 条） | `t128-recipes-crops-adjudication.json`：`runtimeReady=0`，全部 `UNREVIEWED_BLOCKED` |
| Potions 4 条 `FL.Poison` 门行（159/274/311/402） | `FL.Poison` 不在 fluid catalog；D128 正文已排除 |
| `FL.Blood` 行（L686） | `fluids/blood-bb1587a0200a7da2` 为 `PHASE_13_COMPAT`、`target:""` |
| `IL.*` standalone 物品行 | 属 B06 物品表面，非配方迁移 |

---

## 4. 三份口径对照

| 口径来源 | 可迁条数 | 差异根因 |
| --- | --- | --- |
| scout `.tmp/b06-first-stage-scope.md` | 81 | 分母失真：把「form 在 catalog」当作「行可迁」，未区分 lane 语义、未扣除已被 batch-018 覆盖的 8 行（§3.3.1）、未识别 R2 体内 6 行、按 4 forms 计 sugar 行（实际 3） |
| 本实现者初次报告（**已作废**） | 1 | 误判 universal lane 会查运行时材料注册表，把 88 条中的 87 条错误归入 `MAT_UNREGISTERED` |
| **本报告（实测）** | **88** | 见 §2、§3 |

### 4.1 自我更正轨迹（保留为证据）

本阶段最初产出的结论是「可迁 1 条」，理由是把 `StarterMaterials` 运行时注册表当作 universal lane 的前置条件。该结论**错误**，更正链如下：

| 步骤 | 动作 | 结果 |
| --- | --- | --- |
| 1 | 静态阅读 `ReviewedContentGenerator` / `UniversalReviewedRecipes`，推断 `stack()` → `materials.require` 会作用于所有 item 侧 | 错误假设：把 fluid lane 的 `stack()` 当成 universal lane 的路径 |
| 2 | 用 catalog 交叉核对 104 条物理行，按「材料是否在 `StarterMaterials`」分类 | 得出 1 条可迁、117 处 `MAT_UNREGISTERED`（**错误**） |
| 3 | 构造 3 行探针批次（P1/P2/P3，覆盖 item→item、fluid→item、item→fluid 三种形状）实际跑生成器 | `generateReviewedContent` 成功，`universalRecipeCount 1074→1077` |
| 4 | 跑 `:core:test` | 全绿，证明 item 侧 `catalog_material` 不需要运行时材料注册 |
| 5 | 回读代码定位根因 | `RecipeItemSelector.CatalogMaterial` 校验 `CompleteContentCatalog`；`variant(...)`（唯一 `materials.require` 调用点）只服务 `kind:"material"`，本切片不使用 |
| 6 | 按正确判据重算 | **88 可迁 / 16 阻塞** |

**教训（写入 D178）**：判定「某条 recipe 行能否迁入 reviewed 批次」时，必须先确认它落在哪条生成 lane（universal / fluid / generalized / fuel），再查该 lane 的生成器实际调用链；不同 lane 对运行时注册表的依赖不同，不可跨 lane 推断。

### 4.2 与 scout「81」的逐 lane 差额（实测）

| 通道 | scout | 实测可迁 | 差额 | 差额原因 |
| --- | --- | --- | --- | --- |
| mixer | 29 | **46** | +17 | scout 按「循环头算 1 条」计，未按 R1 展开各 form；L746–L772 展开后实际 45 条（另 L555 单行 1 条） |
| fermenter | 28 | **28** | 0 | 一致（L61–L89 本就是逐行写出，无循环） |
| distillery | 15 | **12** | −3 | 本切片 distillery 共 21 条物理行（L559–L579），扣除 8 条已由 batch-018 覆盖 + L575 `FL.Sap` 后为 12 条 |
| injector | 6 | **0** | −6 | 全部位于 `FL.waters(1000)`（R2）运行期展开体内 |
| drying | 3 | **2** | −1 | L655 依赖 `FL.Sap`（缺失）+ `if (FL.Sap.exists())` 门控 |
| **合计** | **81** | **88** | **+7** | |

> 注：scout 的 81 与实测 88 接近但**构成完全不同**——scout 高估了 Distillery/Injector/Drying，严重低估了 Mixer。

---

## 5. 为什么本阶段不做实现迁移

### 5.1 全局计数断言联动（独立于本次口径争论）

新增任一 universal 行都会改变 `migration/generated/reviewed-content-manifest.json` 的 `universalRecipeCount`，而下列断言硬编码了当前值，且**均在授权的写入范围之外**：

| 文件 | 行 | 断言 |
| --- | --- | --- |
| `neoforge/src/test/java/org/gt6modern/neoforge/data/GeneratedStarterResourcesTest.java` | 969 | `assertEquals(1074, reviewed.size(), ...)` |
| `core/src/test/java/org/gt6modern/core/recipe/ChemFluidRecipeBatchTest.java` | 39-41 | `136` / `259` / `343` |
| `core/src/test/java/org/gt6modern/core/machine/BasicProcessingConfigTest.java` | 189 | `343` |
| `core/src/test/java/org/gt6modern/core/recipe/FluidProcessingRecipeTest.java` | 85 | `343` |
| `core/src/test/java/org/gt6modern/core/recipe/PotionsFluidRecipeBatchTest.java` | 97 | `343` |
| `tools/migration/src/test/java/org/gt6modern/tools/migration/ReviewedContentGeneratorTest.java` | 90 / 98 | `259` / `26` |

**实测**：加入探针批次后，`ReviewedContentGeneratorTest.approvedBatchGenerationIsDeterministicAndComplete()` 在 `:98`（`batchCount 26→27`）FAILED；移除探针后恢复全绿。

### 5.2 聚合账本强耦合

`migration/resolutions/*.json` 是 `semantic-coverage-ledger.json` 与 `semantic-coverage-summary.json` 的**输入**（`SemanticCoverageGenerator.generate(repoRoot, resolutionsDirectory)`，L87/L121-139），且这两份账本是**已跟踪文件**，`verifySemanticCoverage` 挂在 `tools/migration/build.gradle:398` 的 `check` 上。

**实测**：向 `migration/resolutions/018-t128-recipes-food.json` 追加 1 条 `MIGRATED` 后，`verifySemanticCoverage` FAILED：
`Stale generated coverage file: .../semantic-coverage-summary.json`。移除后恢复通过。

因此「只提交 resolutions 增量、不提交账本」在物理上不可行。账本写入须先完成 B00 暂管交接。

### 5.3 规模

88 条跨 4 个 recipe map、涉及 74 个 distinct legacy 行号、2 个 lane 行结构，不是可收敛的单阶段切片。

---

## 6. 实测探针记录（已全部复原，工作树干净）

为验证 §2.1 的 lane 独立性，构造临时批次 `migration/reviewed/batch-099-probe.json`（3 行，覆盖三种行形状），跑通后删除：

| 探针 | legacy 行 | 形状 | 结果 |
| --- | --- | --- | --- |
| P1 | L63 | `catalog_material(meat_raw/dust) → form_dust<material_id:meat_rotten>` | 生成成功、`:core:compileJava` 成功、`:core:test` 全绿 |
| P2 | L559 | `royaljelly 10 → distilled_water 1 + minecraft:sugar` | 同上 |
| P3 | L747 | `catalog_material(milk/dust) + potion_darkcoffee 750 → potion_coffee 750` | 同上 |

- `:migration-tools:generateReviewedContent` BUILD SUCCESSFUL，`universalRecipeCount 1074 → 1077`
- `:core:test` BUILD SUCCESSFUL（1m15s，无 FAILED）
- `:neoforge:test` **未能运行**：`maven.neoforge.net:443` 连接超时（环境网络问题，非代码问题），故运行时匹配仅验到 core 层
- 探针、生成物、`git checkout -- .` 全部复原，`git status --short` 为空

---

## 7. 后续解锁路径

| 前置项 | 解锁内容 | 归属 |
| --- | --- | --- |
| 计数断言文件加入写入范围（上表 6 个文件） | 任何 universal 新增行 | 需 lead 扩窗 |
| B00 聚合账本交接 | resolutions 增量可被 `check` 接受 | B00 owner / B11 集成者 |
| `FL.Sap` 流体归属裁定 | L575、L655 两行 | 需 DECISIONS 裁定 |
| `fluid-processing-recipes` lane 的食物材料注册 | 该 lane 的 `item_outputs` 行（本切片 88 条**不依赖**此项） | B06 物品表面子任务 |
| 规则 DSL（D086） | 63 条 `aEvent` 行 | 独立批次 |

---

## 9. Validation（本阶段实跑记录）

本阶段**不改生产代码、不迁任何 legacy 行**，因此以下命令用于证明「基线在改动前后一致」与「阻塞可复现」。

### 9.1 基线绿（工作树干净时）

| 命令 | 结果 |
| --- | --- |
| `:migration-tools:verifySemanticCoverage` | BUILD SUCCESSFUL（`6c196822c17d50db...`） |
| `:migration-tools:verifyReviewedContent` | BUILD SUCCESSFUL（`9dc26b0c94e91604...`） |
| `:core:test --tests '*ChemFluidRecipeBatchTest*' --tests '*BasicProcessingConfigTest*'` + `:migration-tools:test --tests '*ReviewedContentGeneratorTest*'` | BUILD SUCCESSFUL |

### 9.2 阻塞可复现（探针，随后全部复原）

| 探针动作 | 结果 |
| --- | --- |
| 向 `resolutions/018-t128-recipes-food.json` 追加 1 条 `MIGRATED` | `:migration-tools:verifySemanticCoverage` **FAILED**：`Stale generated coverage file: .../semantic-coverage-summary.json` |
| 加入 `batch-099-probe.json`（3 行）并 `generateReviewedContent` | 生成 SUCCESSFUL，`universalRecipeCount 1074→1077`，`:core:compileJava` SUCCESSFUL，`:core:test` **全绿** |
| 同探针下 `:migration-tools:test --tests '*ReviewedContentGeneratorTest*'` | **FAILED** at `:98`（`batchCount 26→27`） |
| 复原后重跑 `verifySemanticCoverage` | BUILD SUCCESSFUL（恢复基线） |

### 9.3 未完成项（如实记录）

- **`:neoforge:test` 未能运行**：`:neoforge:test --tests '*GeneratedStarterResourcesTest*'` 因 `maven.neoforge.net:443` 连接超时失败（`Connect to maven.neoforge.net:443 ... Connection timed out: getsockopt`）。属本机网络环境问题，非代码问题。因此 `GeneratedStarterResourcesTest:969` 的 `1074` 断言只做了**静态确认**（读源码 + 探针下 manifest 实际变为 1075），未做运行时复现。
- **`:neoforge:test` / `:build` 全量未在本阶段跑通**：受同一网络限制。本阶段交付物为纯文档，不改变任何被 test/build 覆盖的输入，故不阻塞。
- 未验「运行时匹配确实生效」到 neoforge 层（证据止于 `:core:test` 全绿 + 生成物 JSON 结构正确）。

**工作树状态**：所有探针与生成物已 `git checkout -- .` 复原。

### 9.4 本机环境既有失败（非本阶段引入，已隔离验证）

`test` 全量在本机无法跑通，原因有两条，均与本阶段改动无关，已实测隔离：

1. **`:neoforge:*` 依赖解析失败**：`maven.neoforged.net:443` 连接超时（`Connection timed out: getsockopt`）。全量 `test` 与 `build` 因此无法完成，属网络环境限制。
2. **`:migration-tools:test` 10 项既有失败**：`LegacyInventoryGeneratorTest`（8 项）+ `HandlerRecipeRuleAuditPinnedInputTest` + `LegacyMachineCatalogPinnedInputTest` 失败，根因是 `@TempDir` 清理失败：
   `JUnitException: Failed to close extension context` → `IOException: Failed to delete temp directory ...junit-...`
   即 DSH 文件沙箱不允许删除 JUnit 临时目录，**不是断言失败**（把 `java.io.tmpdir` 重定向到工作区后仍复现）。

**隔离证据**：`git stash push -u` 清空全部本阶段改动后，在**干净工作树**上单独跑 `:migration-tools:test --tests '*LegacyInventoryGeneratorTest*'`，同样 9 tests / 8 failed。故为基线既有环境故障。

**本阶段可完成且已跑绿的验证**（见 §9.1/§9.2）：
- `:migration-tools:verifyReviewedContent` ✅
- `:migration-tools:verifySemanticCoverage` ✅
- `:localization-tools:test` ✅（354 tests 批次内完成）
- `:core:test` ✅（探针期间实跑，1m15s 无 FAILED）
- `:core:test` + `:migration-tools:test --tests '*ChemFluidRecipeBatchTest*' --tests '*BasicProcessingConfigTest*' --tests '*ReviewedContentGeneratorTest*'` ✅

本阶段交付物为**纯文档**（4 份已有文档的具名行修改 + 1 份新报告），不改变任何被上述失败测试覆盖的输入，因此这些既有失败不构成本阶段的验收阻塞；但按 AGENTS.md 要求如实记录，不省略。

---

## 10. 复现方式

本报告全部数字可由以下判据在 `migration/generated/` 的 catalog 上重算：

1. `form-item-block-catalog.json` → `materialFormVariants[].formPaths`（形式可解析性）
2. `fluid-catalog.json` → `fluids[].legacyAliasLabels` / `legacyNames`（流体可解析性；`aliases[]` 中 `resolution:PHASE_13_COMPAT` 且 `target:""` 视为不可解析）
3. `migration/reviewed/*.json` → `legacyProvenance.legacyLines` 指向本 loader 的行号（已覆盖集合）
4. `CatalogMaterialBindings.VANILLA_PROVIDERS`（原生物品 provider：sugar/gunpowder/bone/redstone/glowstone dust 等）

展开规则（R1–R4）见 §1.1；四条展开规则的物理行计数见 §1.3。

---

## 11. AGENTS.md 完成报告字段

### Task
`B06 — 树木农业食物与蜂类`，第一阶段改判为「范围重估」。无历史 `Txxx`/`P12-*` 映射（本阶段不实施迁移）。

### Changed
- 新增 `docs/reports/B06-SCOPE-RESTATEMENT-2026-10-20.md`（本文件）
- `docs/DECISIONS.md`：追加 D178
- `docs/PARITY_MATRIX.md`：`:180`、`:181` 各改 1 行（口径更正）
- `docs/LEGACY_MAPPING.md`：`Loader_Recipes_Food.java` 条目补 1 行分类（`DROP_PENDING`/分阶段）
- `docs/COORDINATION/CLAIMS.md`：第 37 行 B06 行改写为「范围重估」
- **零生产代码、零 legacy 行迁移、零生成物改动**

### Legacy references
- `legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java`（832 行，304 个 `addRecipe*` 调用点；逐族读 L61–L89、L555、L559–L583、L596–L603、L655–L657、L746–L772）
- `legacy-reference/src/main/java/gregapi/recipes/Recipe.java`（L163–L279：`addRecipe0/1/2/X` 的各重载，用于判定 item/fluid 侧结构）
- `legacy-reference/src/main/java/gregapi/data/RM.java`（`RM.Distillery`/`RM.Fermenter`/`RM.Mixer`/`RM.Injector`/`RM.Drying` 注册点）
- `legacy-reference/src/main/java/gregapi/data/FL.java`（L687–689 `waters(...)` 的三/二/一参重载，用于 R2 判定）

### Behavior preserved
本阶段不改行为。核定的 88 条可迁行保持 legacy 原始注册语义（D137）：fluid mB、item count、duration、EUt 逐字保留，`ST.tag(0)` 按 D128 映射为 selector 0。

### Intentional differences
None（本阶段无运行时改动）。

### Validation
见 §9。要点：`verifyReviewedContent` ✅、`verifySemanticCoverage` ✅、`:core:test` ✅（探针期间）、`:localization-tools:test` ✅；`:neoforge:*` 因 `maven.neoforged.net:443` 超时无法运行；`:migration-tools:test` 有 10 项**基线既有**环境失败（`@TempDir` 清理被沙箱拒绝），已用 `git stash` 隔离证明与本阶段无关。

### Documentation updated
`DECISIONS.md`（D178）、`PARITY_MATRIX.md`、`LEGACY_MAPPING.md`、`COORDINATION/CLAIMS.md`，以及本报告。

### Test reachability
本阶段**未新增或修改任何生产类**，因此无生产类需要测试可达性映射。新增内容全部为文档。

判据脚本（`§1` 的 104 条物理行枚举 + `§2` 的四条判定规则）是**报告内的方法论**，未固化为测试类。理由：将其固化为测试需要读取 `migration/generated/*.json` 与 `migration/reviewed/*.json`，并复刻 `R1–R4` 展开规则；在「本阶段不改生产代码」的边界下，新增这样一个测试本身会引入对 104 行硬编码表的脆弱依赖，且其断言价值等同于本报告 §3 的表格。按 AGENTS.md「pure datagen provider / record DTO 可豁免」的精神，此处以「报告 + 可复现判据」替代测试，并在 §10 给出完整复现路径。

### Duplication
**未引入结构性克隆。** 本阶段无新增生产代码，无第二份实现。

无新增超过 800 行的生产类（本阶段无新增生产类）。

### Risks / TODO
- `FL.Sap` / `FL.Blood` 需要流体归属裁定才能解锁 L575、L655 与 L686。
- `FL.CO2` 的引用形式（`FL.CO2` vs `fluid-catalog` 的 `CarbonDioxide` 标签）需裁定别名映射。
- `FL.waters(1000)` 的 6 条 Injector 行需规则 DSL（D086）。
- 88 条的实际迁移需先扩窗 6 个计数断言文件 + 完成 B00 账本交接。
- 本机 `:neoforge:*` 与 `@TempDir` 环境问题会持续影响后续任意阶段的 `test`/`build` 验收，建议由统筹统一处理（非本阶段范围）。

### Next task
B06 第二阶段尚未定义。按当前看板，B06 仍需先解决 §7 的解锁前置；本阶段**不开始**任何后续实现。

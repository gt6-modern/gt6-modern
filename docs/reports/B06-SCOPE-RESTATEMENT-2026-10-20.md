# B06 第一阶段范围重估报告（2026-10-20，R1 修订）

- 角色：implementer（builder，dsh / Team2），模式 `change`
- 分支：`agent/lead/b06-trees-agriculture-bees`，base `53e1bccc7`
- legacy 基准：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 结论：**本阶段不做实现迁移**，改判为范围重估。理由见 §5。

> **本次修订（R1）**：撤回原报告「88 条可迁」的精确断言。该数字不可靠，理由见 §4。
> 本报告不再声称任何精确可迁总数，改为给出可复现的判定方法与逐行可审计枚举。

---

## 0. 一句话结论

**`Loader_Recipes_Food.java` 的静态可迁集基数无法可靠地归结为一个精确数字。** 它依赖文本级结构判定——监听器闭包边界、`for` 循环体边界、`IL.*` 前缀的归类、`addRecipe2` 多输入的处理——这些判定在不同实现者之间产生了 63 / 81 / 88 / ≥97 四个都自称「实测」的不同结果。本报告不声称精确值，只交付三件事：

1. 一套可复现的判定方法（§1、§9）；
2. 一张逐行可审计的分类表（§3）；
3. 一份口径分歧的根因记录（§4）。

---

## 1. 可复现的判定方法

### 1.1 调用点计数（这一点四方一致）

```
addRecipe* 调用点总数 = 304
```

判定方法：对 `legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java` 全文匹配 `\.addRecipe[0-9X]*\s*\(`。304 这个数在 scout、verifier、实现者三方独立解析中完全一致，可作为可靠锚点。

### 1.2 花括号栈上下文判定（总数可靠，分布不可靠）

对每个 `addRecipe*` 调用点，按其**所在上下文**分类。方法：逐字符扫描花括号栈，忽略字符串字面量与注释中的花括号，判定该调用点所处的最近邻块类型：

| 上下文 | 判定规则 | 语义 |
| --- | --- | --- |
| `in_listener` | 位于 `new OreDictListenerEvent_Names(){...}` 的 `addAllListeners()` 体内 | 运行期回调，需 OreDict listener / 规则 DSL |
| `in_loop` | 位于 `for(...){...}` 循环体内（且不在 listener 内） | 运行期族展开 |
| `top_level` | 其余 | 类体顶层静态代码 |

**四方在这一步的分布不一致**（见 §4），但**三者之和恒为 304**。

### 1.3 本实现者本次实测值（仅作对照，不作权威）

| 上下文 | 计数 |
| --- | --- |
| `top_level` | **200** |
| `in_listener` | **65** |
| `in_loop` | **39** |
| 合计 | **304** |

> 与 lead 实测的 202 / 63 / 39 相比，`top_level` 与 `in_listener` 各差 2，`in_loop` 一致。
> 差异集中在监听器边界附近的少量调用点，**不足以支撑任何精确总数断言**。这正是本报告撤回精确数字的直接原因。

### 1.4 监听器区边界（关键锚点，已逐行验证）

| 行 | 内容 | 意义 |
| --- | --- | --- |
| L91 | `new OreDictListenerEvent_Names() {@Override public void addAllListeners() {` | **监听器区起点** |
| L550 | `}};` | **监听器区终点** |
| L552 | `RM.Mixer.addRecipe0(T, 16, 16, FL.array(...), FL.array(...), ZL_IS);` | **L552 起回到顶层静态代码** |

本实现者实测：`in_listener` 的调用点分布在 L125–L548，共 65 个。**L552 及之后全部不属于监听器区**——这是三方最容易出错的地方。

### 1.5 `for` 循环体边界（已逐行验证）

| 行 | 内容 | 意义 |
| --- | --- | --- |
| L581 | `for (FluidStack tWater : FL.waters(1000)) {` | 循环起点 |
| L602 | `}` | **循环终点** |
| L603 | `RM.Injector.addRecipe0(..., FL.array(FL.MnWtr.make(250), MT.CO2.gas(U4,T)), ...);` | **L603 在循环体外**（顶层） |

> **L603 归属修正（I2）**：原报告将其归入「`FL.waters` 运行期展开」，**错误**。L581 的 `for` 由 L602 的 `}` 关闭，L603 是顶层静态行。
> 其真实阻塞原因是 `FL.CO2`（material-gas 派生，fluid catalog 无 `CO2` 别名标签）+ `FL.array` 多流体输入，**不是循环展开**。

### 1.6 四条形式展开规则（`for` 体内行的物理行展开）

仅用于把 `in_loop` 的调用点展开为可计的物理行；对 `top_level` 行无影响。

| 规则 | legacy 形态 | 展开语义 | 可静态枚举 |
| --- | --- | --- | --- |
| **R1** | `for (ItemStack tStack : ST.array(f1.mat(M,c1), ...))` | 数组字面量，元素与形式均已知 | 是 |
| **R2** | `for (FluidStack tWater : FL.waters(1000))` | `FL.java:687–689` 的 `waters(aWater, aDistilled, aSpectralDew)` → `FL.array(Water, MnWtr, DistW, SpDew)` 四流体 | 否 |
| **R3** | `for (String tWine : FluidsGT.WINE)` 等 | 运行期字符串族 + `FL.exists` 门 | 否 |
| **R4** | `for (OreDictMaterial tMat : ANY.Flour.mToThis)` | OreDict 运行期材料集 | 否 |

R1 在本切片涉及的循环头：L44/46/48/50（canning，不在本切片）、L746/749/752/755/761/770（Mixer）、L719（Mixer）。

---

## 2. 判定规则（本报告采用的判据）

一条 `top_level` 行被判为**静态可迁**当且仅当同时满足：

1. 不在既有 reviewed 批次已覆盖的行号集合内；
2. 不是 R2/R3/R4 运行期展开；
3. item 侧可解析（见 §2.1–§2.2）；
4. fluid 侧可解析（`FL.Symbol` 命中 `fluid-catalog.json` 的 `fluids[].legacyAliasLabels`，或 `FL.make("name")` 命中 `fluids[].legacyNames`）；
5. **若为 `addRecipe2`（双 item 输入），还需该结构在现有 universal schema 中确已被验证**——见 §2.3。

### 2.1 `IL.Food_*` **不是**不可解析（重要更正）

原报告与 scout 都把 `IL.Food_*` 一并当作「外部 mod / 不可迁」。**这是错的。**

- `FoodItemTagBindings`（`core/src/main/java/org/gt6modern/core/food/FoodItemTagBindings.java`）把 legacy `MultiItemFood` 的 metadata 映射为 `gt6modern:standalone_multi_item_food_<meta>`。
- `form-item-block-catalog.json` 的 `standaloneItems` 中该族实测 **266 条**（`registryId` 前缀 `gt6modern:standalone_multi_item_food_`）。
- 抽样核实（实测存在）：

| legacy 符号 | metadata | catalog registryId | enUs |
| --- | --- | --- | --- |
| `IL.Food_Cheese` | 1000 | `gt6modern:standalone_multi_item_food_1000` | Cheese |
| `IL.Food_Butter` | 32117 | `gt6modern:standalone_multi_item_food_32117` | Butter |
| `IL.Food_Butter_Salted` | 32119 | `gt6modern:standalone_multi_item_food_32119` | Salted Butter |
| `IL.Food_Dough` | 32000 | `gt6modern:standalone_multi_item_food_32000` | Dough |

- **只有 `IL.FR_` / `IL.HaC_` / `IL.FZ_` / `IL.IE_` / `IL.TE_` 前缀是外部 mod**（Forestry / Harvestcraft / …），不可解析。

**结论**：`IL.Food_*` 行**不构成阻塞**，应按可解析处理。

### 2.2 两条 lane 对运行时材料注册表的依赖差异（实测计数）

| 生成物 | `materials.require` 出现次数 | `variant(...)` 调用点 | 结论 |
| --- | --- | --- | --- |
| `GeneratedReviewedUniversalRecipes.java` | **0** | **0**（L97-98 仅为定义本身） | 只依赖 `CompleteContentCatalog` |
| `GeneratedReviewedFluidProcessingRecipes.java` | **1**（L2891，`stack()` helper 内） | — | `item_outputs` 依赖运行时材料注册表 |

**lane 归属**：「把食物材料注册进 `StarterMaterials`」**不是** universal lane 的前置，而仅是 `fluid-processing-recipes` lane 的 `item_outputs` 路径的前置。

证据链：
- `RecipeItemSelector.CatalogMaterial` 紧凑构造器校验 `CompleteContentCatalog.loadDefault().supports(material, form)`，不触碰 `StarterMaterials`。
- `UniversalReviewedRecipes.java:159-160` 的 `variant(...)` 才调用 `StarterMaterials.createRegistry().require(...)`，且只被 `kind:"material"` 选择器（L245）与 `materialForm` 输出提示（L260）使用。
- 三行探针批次（P1/P2/P3，§6）实测：`generateReviewedContent` 成功、`:core:compileJava` 成功、`:core:test` 全绿。

### 2.3 `addRecipe2` 双 item 输入：**零先例，待验证**

现有 1,074 条 universal recipe 的实测结构：

| 项 | 实测值 |
| --- | --- |
| `List.of(new RecipeIngredient(` 出现次数 | 1,074 |
| 单条 recipe 含 ≥2 个 `RecipeIngredient` | **0** |
| `new RecipeIngredient(` 总数 | 1,074 |

即**全部现有行都是 `itemInputs=1`**。

- `UniversalProcessingRecipe` 的 record 签名是 `List<RecipeIngredient> itemInputs`，**结构上允许 N 个**。
- `UniversalProcessingPlanner.matchBatch(...)` 接收 `List<RecipeItemStack> items`，**理论上支持多输入匹配**。
- **但没有任何一条已生成的 recipe 走过这条路**，端到端未被验证。

**结论**：`addRecipe2` 行（L729/730/731/733–737）是否可迁**取决于 schema 是否真支持 N 输入**，列为**待探针验证**，不是既成事实。本报告不把它们计入任何可迁数。

---

## 3. 逐行可审计分类表

类别定义：

| 类别 | 含义 |
| --- | --- |
| **A** | 静态可迁（item/form 与 fluid 均可解析，结构已知） |
| **B** | 运行期不可解析（`aEvent` / `tOutput` / 外部 mod 前缀） |
| **C** | 流体缺失（`FL.Sap` / `FL.Blood` / `FL.CO2`） |
| **D** | 已被既有 reviewed 批次覆盖 |

> 下表只列**本阶段确实读过并逐行判定过**的行；不代表全部 304 个调用点已分类完毕。未列出的行维持 `UNREVIEWED`。

### 3.1 A 类（静态可迁）

| 行 | map | 结构摘要 | 依据 |
| --- | --- | --- | --- |
| L664 | Centrifuge | `FL.Cream 250 → IL.Food_Butter 1`（+`NF`） | 流体 `grcmilk_cream` 可解析；`IL.Food_Butter` → `standalone_multi_item_food_32117`（§2.1） |
| L666 | Mixer | `OP.stick.mat(MT.WoodTreated,0)` + `FL.MilkSoy 50 → FL.Cream 50` | stick 形式 + 两流体均可解析 |
| L667 | Mixer | 同上，`FL.Milk 50 → FL.Cream 50` | 同上 |
| L668 | Mixer | 同上，`FL.MilkGrC 50 → FL.Cream 50` | 同上 |
| L669 | Mixer | 同上，`FL.Juice_Coconut 50 → FL.Cream_Coconut 50` | 同上 |
| L670 | Mixer | `OP.stick...` + `FL.Cream 250 → IL.Food_Butter 1` | 同 L664 |
| L694 | Coagulator | `FL.Milk 1000 → IL.Food_Cheese 1` | `IL.Food_Cheese` → `_1000` |
| L695 | Coagulator | `FL.MilkGrC 1000 → IL.Food_Cheese 1` | 同上 |
| L696 | Coagulator | `FL.MilkSoy 250 → OM.dust(MT.Tofu)` | `soymilk` 可解析；`tofu/dust` 在 catalog |
| L725 | Mixer | `OM.dust(MT.OatAbyssal)` + `FL.Juice_Hellderberry 100 → IL.Food_Dough_Abyssal 1` | 材料/流体可解析；`IL.Food_*` 前缀（需确认具体 meta） |

### 3.2 待验证（`addRecipe2` 双输入，结构未验证）

| 行 | map | 结构摘要 | 状态 |
| --- | --- | --- | --- |
| L729 | Mixer | `dust.mat(MT.NaCl,1)` + `IL.Food_Butter 9 → IL.Food_Butter_Salted 9` | **待探针**：双 item 输入 + 双 item 输出 |
| L730 | Mixer | `dustSmall.mat(MT.NaCl,1)` + `IL.Food_Butter 2 → IL.Food_Butter_Salted 2` | 同上 |
| L731 | Mixer | `dustTiny.mat(MT.NaCl,1)` + `IL.Food_Butter 1 → IL.Food_Butter_Salted 1` | 同上 |
| L733 | Mixer | `OM.dust(MT.Sugar)` + `OM.dust(MT.Cocoa)` → `OM.dust(MT.Chocolate, U*2)` | 同上（纯 item→item） |
| L734 | Mixer | `gemChipped.mat(MT.Sugar,4)` + `OM.dust(MT.Cocoa)` → `OM.dust(MT.Chocolate, U*2)` | 同上；`gem_chipped` 在 catalog 存在 |
| L735 | Mixer | `OM.dust(MT.Sugar,U4)` + `OM.dust(MT.Cocoa,U4)` → `OM.dust(MT.Chocolate,U2)` | 同上 |
| L736 | Mixer | `gemChipped.mat(MT.Sugar,1)` + `OM.dust(MT.Cocoa,U4)` → `OM.dust(MT.Chocolate,U2)` | 同上 |
| L737 | Mixer | `OM.dust(MT.Sugar,U9)` + `OM.dust(MT.Cocoa,U9)` → `OM.dust(MT.Chocolate,2*U9)` | 同上 |

> `MT.NaCl` → `gt6modern:salt`（material catalog 有），但 `salt/dust` 在 content catalog **无**变体；`gunpowder/dust`、`sugar/dust` 由 `CatalogMaterialBindings` 的原生 provider 提供。这些细节不影响「待验证」这一结论。

### 3.3 B 类（运行期不可解析）

| 行 | map | 结构摘要 | 依据 |
| --- | --- | --- | --- |
| L674 | Coagulator | `FL.Honey 200 → tOutput` | `tOutput` 由 L673 `OreDictManager.INSTANCE.getFirstOre("dropHoney",1)` 运行期赋值 |
| L675 | Coagulator | `FL.HoneyGrC 200 → tOutput` | 同上 |
| L676 | Coagulator | `FL.HoneyBoP 200 → tOutput` | 同上 |
| L679 | Coagulator | `FL.Honeydew 200 → tOutput` | `tOutput` 由 L678 `getFirstOre("dropHoneydew",1)` 赋值 |
| L681 | Coagulator | `FL.RoyalJelly 100 → tOutput` | `tOutput` 由 L680 `IL.FR_Royal_Jelly.get(1, IL.HaC_Royal_Jelly.get(1))` 赋值；**`IL.FR_`/`IL.HaC_` 为外部 mod** |
| L684 | Coagulator | `FL.Glue 144 → tOutput` | `tOutput` 由 L683 `ST.make(MD.TiC, "materials", 1, 36)` 赋值；`MD.TiC` 为外部 mod |
| L686 | Coagulator | `FL.Blood 160 → tOutput` | `tOutput` 由 L685 赋值 + `FL.Blood.exists()` 门；**同时命中 C 类** |

### 3.4 C 类（流体缺失）

| 行 | map | 结构摘要 | 依据 |
| --- | --- | --- | --- |
| L575 | Distillery | `ST.tag(0)` + `FL.Sap 125 → FL.DistW 50` + `OM.dust(MT.Sugar)` | `FL.Sap` 在 fluid catalog 为 `PHASE_13_COMPAT` + `target:""` |
| L603 | Injector | `FL.array(FL.MnWtr 250, MT.CO2.gas(U4,T)) → FL.Mineralsoda 250` | **顶层行**（循环外，§1.5）；`FL.CO2` 无 catalog 别名 + `FL.array` 多流体 |
| L655 | Drying | `FL.Sap 250 → FL.DistW 100` + `OM.dust(MT.Sugar)` | 同 L575；且位于 `if (FL.Sap.exists())`（L654）门内 |
| L686 | Coagulator | `FL.Blood 160` | `FL.Blood` 为 `PHASE_13_COMPAT` + `target:""`；**同时命中 B 类** |

### 3.5 D 类（已被覆盖）

| 行 | map | 依据 |
| --- | --- | --- |
| L566 / L568 / L569 / L570 / L571 / L572 / L573 / L574 | Distillery | `batch-018-food-fluids` 中 `sourceEntryKey` 与 `legacy-inventory.json` 的 `entryKey` **完全字符串相等** |

去重证据（实测，逐条字符串比对）：

| 行 | batch-018 `sourceEntryKey` 后缀 | modernId |
| --- | --- | --- |
| L566 | `...-566-c19-addrecipe1-40dc637301f2d308` | `distillery/f05_food_l566` |
| L568 | `...-568-c19-addrecipe1-db56597116b2350d` | `distillery/f05_food_l568` |
| L569 | `...-569-c19-addrecipe1-56ecc31b5f5a2292` | `distillery/f05_food_l569` |
| L570 | `...-570-c19-addrecipe1-d0126d9dc4c02d1a` | `distillery/f05_food_l570` |
| L571 | `...-571-c19-addrecipe1-3e357dffa099b3ea` | `distillery/f05_food_l571` |
| L572 | `...-572-c19-addrecipe1-cca645b09aeee7c1` | `distillery/f05_food_l572` |
| L573 | `...-573-c19-addrecipe1-b3c4aab91ccca877` | `distillery/f05_food_l573` |
| L574 | `...-574-c19-addrecipe1-360e9147a2b0cd02` | `distillery/f05_food_l574` |

---

## 4. 口径分歧记录（本阶段的交付物之一）

### 4.1 四个「实测」数字

| 来源 | 数字 | 方法 | 差异根因 |
| --- | --- | --- | --- |
| scout（`.tmp/b06-first-stage-scope.md`） | **81** | 按 map 白名单 + 排除 `aEvent`/`IL.*`/`MD.*`/`OP.*` 的静态筛选 | ①把 `IL.Food_*` 整体当不可解析（应可解析，§2.1）；②未识别 `addRecipe2` 无先例（§2.3）；③监听器边界含混 |
| 本实现者原报告 | **88** | 花括号栈 + R1 展开 + 三路可解析性 | ①把 `IL.Food_*` 当可解析（方向对），但 ②把 L603 误归循环内、③未区分 `addRecipe2` 的结构风险、④`top_level`/`in_listener` 分布与 lead 差 2 |
| verifier | **≥97** | 较宽的静态筛选（含部分 `IL.Food_*` 与 `addRecipe2`） | ①把更多 `IL.Food_*` 计入可迁；②把 `addRecipe2` 视为已支持；③监听器边界更宽 |
| scout 复核 | **63** | 仅取「top_level 且无任何 item 侧歧义」的最保守子集 | ①排除全部 `addRecipe2`；②排除 `IL.Food_*`；③排除全部循环展开 |

### 4.2 差异的四条独立来源

| 分歧点 | 影响 | 本文立场 |
| --- | --- | --- |
| **监听器区边界** | 决定 L125–L548 区间的逐行归属。本实现者实测 listener 首行 L125、末行 L548；边界取 L91 起点 / L550 `}};` 终点 | 边界本身可验证（§1.4）；**区间内的逐行归属**在不同扫描器下差 2 行 |
| **`for` 循环体边界** | 决定 L596–L603 归属。L581 的 `for` 由 **L602 的 `}`** 关闭，故 **L603 在循环外** | 已逐行验证（§1.5），**无歧义** |
| **`IL.*` 归类** | 把 `IL.Food_*` 当不可解析会系统性少算；把所有 `IL.*` 当可解析会系统性多算（含外部 mod 前缀） | 按前缀区分（§2.1）：`IL.Food_*` 可解析、`IL.FR_/HaC_/FZ_/IE_/TE_` 不可 |
| **`addRecipe2` 处理** | 现有 1,074 条 universal recipe **全部单输入**，双输入无先例 | 列为**待验证**，不计入任何可迁数（§2.3） |

### 4.3 为什么不能给出精确总数

上述四条分歧中，只有「`for` 循环体边界」已完全消歧。其余三条：
- 监听器边界附近的逐行归属依赖扫描器对嵌套匿名类 / lambda 的处理；
- `IL.*` 的可解析性是**前缀级判定**，边界前缀（如 `IL.Food_*` 内是否还有子族不可解析）未穷举；
- `addRecipe2` 的可行性**需端到端探针**，本阶段未做。

**因此本报告放弃精确总数，只交付方法 + 逐行分类 + 分歧记录。** 任何引用本包「可迁 N 条」的下游文档都应改为区间表述并指向本报告。

---

## 5. 为什么本阶段不做实现迁移

### 5.1 全局计数断言联动：**6 个文件 / 10 条断言**

新增任一 universal 行都会改变 `migration/generated/reviewed-content-manifest.json` 的 `universalRecipeCount`，而下列断言硬编码了当前值，且**全部在授权的写入范围之外**（实测明细）：

| # | 文件 | 行 | 断言 |
| --- | --- | --- | --- |
| 1 | `neoforge/src/test/java/org/gt6modern/neoforge/data/GeneratedStarterResourcesTest.java` | 969 | `assertEquals(1074, reviewed.size(), ...)` |
| 2 | `core/src/test/java/org/gt6modern/core/recipe/ChemFluidRecipeBatchTest.java` | 39 | `assertEquals(136, originalReviewedSlice().size())` |
| 3 | 同上 | 40 | `assertEquals(259, GeneratedReviewedFluidProcessingRecipes.all().size())` |
| 4 | 同上 | 41 | `assertEquals(343, StarterFluidProcessingRecipes.all().size())` |
| 5 | 同上 | 330 | `assertEquals(343, index.size())` |
| 6 | `core/src/test/java/org/gt6modern/core/machine/BasicProcessingConfigTest.java` | 189 | `assertEquals(343, recipes.size())` |
| 7 | `core/src/test/java/org/gt6modern/core/recipe/FluidProcessingRecipeTest.java` | 85 | `assertEquals(343, index.size())` |
| 8 | `core/src/test/java/org/gt6modern/core/recipe/PotionsFluidRecipeBatchTest.java` | 97 | `assertEquals(343, index.size())` |
| 9 | `tools/migration/src/test/java/org/gt6modern/tools/migration/ReviewedContentGeneratorTest.java` | 90 | `assertEquals(259, manifest.get("fluidRecipeCount").getAsInt())` |
| 10 | 同上 | 98 | `assertEquals(26, manifest.get("batchCount").getAsInt())` |

**实测**：加入探针批次后，`ReviewedContentGeneratorTest.approvedBatchGenerationIsDeterministicAndComplete()` 在 `:98`（`batchCount 26→27`）FAILED；移除探针后恢复全绿。

### 5.2 聚合账本强耦合

`migration/resolutions/*.json` 是 `semantic-coverage-ledger.json` 与 `semantic-coverage-summary.json` 的**输入**（`SemanticCoverageGenerator.generate(repoRoot, resolutionsDirectory)`，L87/L121-139），且两份账本是**已跟踪文件**，`verifySemanticCoverage` 挂在 `tools/migration/build.gradle:398` 的 `check` 上。

**实测**：向 `migration/resolutions/018-t128-recipes-food.json` 追加 1 条 `MIGRATED` 后，`verifySemanticCoverage` FAILED：
`Stale generated coverage file: .../semantic-coverage-summary.json`。移除后恢复通过。

因此「只提交 resolutions 增量、不提交账本」在物理上不可行。账本写入须先完成 B00 暂管交接。

### 5.3 规模与不确定性

即使忽略上述两条硬约束，本切片也**无法给出可收敛的规模**：4 个 recipe map、跨监听器/循环/顶层三种上下文、`addRecipe2` 结构未验证、`IL.Food_*` 边界未穷举。在此前提下列实施计划，等于把 §4 的分歧直接固化成配方。

---

## 6. 实测探针记录（已全部复原，工作树干净）

为验证 §2.2 的 lane 独立性，构造临时批次 `migration/reviewed/batch-099-probe.json`（3 行，覆盖三种行形状），跑通后删除：

| 探针 | legacy 行 | 形状 | 结果 |
| --- | --- | --- | --- |
| P1 | L63 | `catalog_material(meat_raw/dust) → form_dust<material_id:meat_rotten>` | 生成成功、`:core:compileJava` 成功、`:core:test` 全绿 |
| P2 | L559 | `royaljelly 10 → distilled_water 1 + minecraft:sugar` | 同上 |
| P3 | L747 | `catalog_material(milk/dust) + potion_darkcoffee 750 → potion_coffee 750` | 同上 |

- `:migration-tools:generateReviewedContent` BUILD SUCCESSFUL，`universalRecipeCount 1074 → 1077`
- `:core:test` BUILD SUCCESSFUL（1m15s，无 FAILED）
- 探针、生成物、`git checkout -- .` 全部复原

**未做**：`addRecipe2` 双 item 输入的端到端探针（§2.3 的结论即建立在此未验证之上）。

---

## 7. 后续解锁路径

| 前置项 | 解锁内容 | 归属 |
| --- | --- | --- |
| 6 个文件 / 10 条计数断言加入写入范围 | 任何 universal 新增行 | 需 lead 扩窗 |
| B00 聚合账本交接 | resolutions 增量可被 `check` 接受 | B00 owner / B11 集成者 |
| `addRecipe2` 双输入端到端探针 | L729/730/731/733–737 的可迁性判定 | 本包后续 |
| `IL.Food_*` 前缀族穷举 | 边界前缀下是否有不可解析子族 | 本包后续 |
| `FL.Sap` / `FL.Blood` 流体归属裁定 | L575、L655、L686 | 需 DECISIONS 裁定 |
| `FL.CO2` 别名映射裁定 | L603 | 需 DECISIONS 裁定 |
| 规则 DSL（D086） | 监听器区 65 个调用点 + 循环区 39 个调用点 | 独立批次 |

---

## 8. Validation（本阶段实跑记录）

本阶段**不改生产代码、不迁任何 legacy 行**。

### 8.1 G2 gate runner 环境事实（实测）

| 命令 | BASE | HEAD | 说明 |
| --- | --- | --- | --- |
| `:core:verifyCoreArchitecture` | 退出 0 | 退出 0 | ✅ |
| `:migration-tools:verifyReviewedContent` | 退出 0 | 退出 0 | ✅ |
| `:migration-tools:verifySemanticCoverage` | 退出 0 | 退出 0 | ✅ |
| `:neoforge:validateLocales` | 退出 0 | 退出 0 | ✅（gate runner 实测） |
| `:migration-tools:test` | 11 项失败 | 11 项失败 | 基线既有 |
| `test` / `build` / `:neoforge:*` | 未运行 | 未运行 | `maven.neoforged.net:443` 配置期超时 |

本实现者本轮实测（`--offline`）：`:core:verifyCoreArchitecture` + `:migration-tools:verifyReviewedContent` + `:migration-tools:verifySemanticCoverage` → **BUILD SUCCESSFUL**。

### 8.2 `:migration-tools:test` 既有失败根因

11 项失败分两类，均为基线既有：

1. `@TempDir` 清理失败 —— `JUnitException: Failed to close extension context` → `IOException: Failed to delete temp directory ...junit-...`（DSH 文件沙箱拒绝删除 JUnit 临时目录）。
2. `git clone --shared` 的 `Win32 error 5`（拒绝访问）。

**隔离证据**：用 `git stash push -u` 清空全部本阶段改动后，在**干净工作树**上单跑 `:migration-tools:test --tests '*LegacyInventoryGeneratorTest*'`，同样 9 tests / 8 failed。故与本阶段无关。

### 8.3 datagen 幂等

**未取证**。`datagen` 依赖 `:neoforge:*`，受 `maven.neoforged.net:443` 超时阻断。本阶段不改任何生成输入，故理论上无漂移可能，但**不声称已验证**。

### 8.4 阻塞可复现（探针，随后全部复原）

| 探针动作 | 结果 |
| --- | --- |
| 向 `resolutions/018-t128-recipes-food.json` 追加 1 条 `MIGRATED` | `:migration-tools:verifySemanticCoverage` **FAILED**（`Stale generated coverage file`） |
| 加入 `batch-099-probe.json`（3 行）并 `generateReviewedContent` | 生成 SUCCESSFUL，`:core:test` 全绿 |
| 同探针下 `:migration-tools:test --tests '*ReviewedContentGeneratorTest*'` | **FAILED** at `:98`（`batchCount 26→27`） |
| 复原后重跑 `verifySemanticCoverage` | BUILD SUCCESSFUL |

**工作树状态**：所有探针与生成物已 `git checkout -- .` 复原。

---

## 9. 复现方式

### 9.1 调用点与上下文分类

```
# 1) 调用点总数（四方一致 = 304）
Select-String -Path legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java `
  -Pattern '\.addRecipe[0-9X]*\s*\(' | Measure-Object

# 2) 上下文分类：逐字符花括号栈，忽略字符串/注释中的花括号
#    - new OreDictListenerEvent_Names(){...} 体内 -> in_listener
#    - for(...){...} 体内（非 listener）       -> in_loop
#    - 其余                                    -> top_level
#    本实现者实测：top_level=200 / in_listener=65 / in_loop=39，合计 304
```

### 9.2 边界锚点（逐行验证）

| 锚点 | 行 | 内容 |
| --- | --- | --- |
| 监听器起 | L91 | `new OreDictListenerEvent_Names() {@Override public void addAllListeners() {` |
| 监听器止 | L550 | `}};` |
| 回到顶层 | L552 | `RM.Mixer.addRecipe0(...)` |
| 循环起 | L581 | `for (FluidStack tWater : FL.waters(1000)) {` |
| 循环止 | L602 | `}` |
| 循环外 | L603 | `RM.Injector.addRecipe0(...)` |

### 9.3 可解析性判据

1. `form-item-block-catalog.json` → `materialFormVariants[].formPaths`（形式）
2. `fluid-catalog.json` → `fluids[].legacyAliasLabels` / `legacyNames`（流体；`aliases[]` 中 `resolution:PHASE_13_COMPAT` 且 `target:""` 视为不可解析）
3. `migration/reviewed/*.json` → `legacyProvenance.legacyLines`（已覆盖集合）
4. `CatalogMaterialBindings.VANILLA_PROVIDERS`（原生物品 provider）
5. `FoodItemTagBindings` + `form-item-block-catalog.json` 的 `standaloneItems`（266 条 `standalone_multi_item_food_*`）
6. 现有 `GeneratedReviewedUniversalRecipes.java` 中 `new RecipeIngredient(` 计数（判断 `addRecipe2` 是否有先例）

---

## 10. AGENTS.md 完成报告字段

### Task
`B06 — 树木农业食物与蜂类`，第一阶段改判为「范围重估」。无历史 `Txxx`/`P12-*` 映射。

### Changed
- 新增 `docs/reports/B06-SCOPE-RESTATEMENT-2026-10-20.md`（本文件）
- `docs/DECISIONS.md`：D178（重写为区间表述）
- `docs/PARITY_MATRIX.md`：`:180`、`:181`
- `docs/LEGACY_MAPPING.md`：Food 静态切片分类
- `docs/COORDINATION/CLAIMS.md`：第 37 行
- **零生产代码、零 legacy 行迁移、零生成物改动**

### Legacy references
- `legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java`（832 行，304 调用点）
- `legacy-reference/src/main/java/gregapi/recipes/Recipe.java`（L163–L279，`addRecipe0/1/2/X` 重载）
- `legacy-reference/src/main/java/gregapi/data/RM.java`（`RM.Distillery/Fermenter/Mixer/Injector/Drying/Coagulator/Centrifuge` 注册点）
- `legacy-reference/src/main/java/gregapi/data/FL.java`（L687–689 `waters(...)` 三重载）

### Behavior preserved
本阶段不改行为。

### Intentional differences
None。

### Validation
见 §8。要点：`:core:verifyCoreArchitecture` / `:migration-tools:verifyReviewedContent` / `:migration-tools:verifySemanticCoverage` 三项在 HEAD 实测退出 0；`:neoforge:validateLocales` 由 gate runner 实测退出 0；`:migration-tools:test` 11 项基线既有失败（`@TempDir` 清理 + `git clone --shared` Win32 error 5），已用 `git stash` 隔离证明与本阶段无关；`test`/`build`/`:neoforge:*` 因 `maven.neoforged.net:443` 超时未运行，**datagen 幂等未取证**。

### Documentation updated
`DECISIONS.md`（D178）、`PARITY_MATRIX.md`、`LEGACY_MAPPING.md`、`COORDINATION/CLAIMS.md`，及本报告。

### Test reachability
本阶段**未新增或修改任何生产类**，无生产类需要测试可达性映射。

§1 的上下文分类与 §9 的复现判据未固化为测试。理由：固化需复刻花括号栈扫描 + 304 调用点硬编码表，会新增一个对文本结构高度敏感的测试；而其断言价值恰是「结构判定不可靠」这一结论本身——把它固化成测试等于假装它可靠。按 AGENTS.md 的豁免精神，以「报告 + 可复现判据」替代。

### Duplication
**未引入结构性克隆。** 无新增生产代码，无第二份实现。无新增超过 800 行的生产类。

### Risks / TODO
- 精确可迁总数**未知**，四条分歧来源中仅 `for` 边界已消歧（§4.2）。
- `addRecipe2` 双输入无端到端先例（§2.3），需探针。
- `IL.Food_*` 前缀族的可解析边界未穷举。
- `FL.Sap` / `FL.Blood` / `FL.CO2` 需流体与别名裁定。
- 本机 `:neoforge:*` 依赖超时 + `@TempDir` 沙箱问题会持续影响验收；datagen 幂等未取证。
- 任何下游文档引用「可迁 N 条」应改为区间并指向本报告。

### Next task
B06 第二阶段尚未定义。本阶段**不开始**任何后续实现。

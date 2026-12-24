# T128-RCP-SRC-FOOD：`Loader_Recipes_Food.java` 逐项审计与最小迁移报告（2026-08-31）

## 结论

- pinned legacy：`3703e40308c8c030763fd6297dea8b210d2a77b1`。
- 目标 sourcePath：`src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java`。
- T120 inventory 精确包含 **304** 个互异 `sourceEntryKey` / 304 个互异源码行；recipe catalog 覆盖 298 行，另有 6 个 `addRecipeX` 提取缺口。
- 本批只迁移 L742 的 1 条纯流体 Mixer 配方；`migration/resolutions/018-t128-recipes-food.json` 只有这一条 `MIGRATED`。其余 **303** 条没有 runtime/proven parity slice，继续保持 `UNREVIEWED`，没有用 blocker 审计伪造 `PARTIALLY_MIGRATED`。
- D085 已把 Food/Potions 配方移出 T127F 并归到 T127H 或其专属 food/potions 子批。L742 runtime 明确属于该既有归属下的 T127H dedicated food sub-batch；T128-RCP-SRC-FOOD 只是 source-audit 协调号，不授权或拥有 runtime，也不新增 accepted decision。

## 唯一迁移切片：L742

legacy 调用：

```java
RM.Mixer.addRecipe0(T, 16, 16,
    FL.array(FL.make("potion.darkcoffee", 125), FL.Milk.make(125)),
    FL.make("potion.coffee", 250), ZL_IS);
```

逐字段对应：

| 字段 | legacy | modern |
|---|---:|---|
| map | `RM.Mixer` | `StarterRecipeMaps.MIXER` |
| selector | `addRecipe0` | `0` |
| input 1 | dark coffee 125 mB | `gt6modern:potion_darkcoffee`, 125 mB |
| input 2 | milk 125 mB | `gt6modern:milk`, 125 mB |
| output | coffee 250 mB | `gt6modern:potion_coffee`, 250 mB |
| duration | 16 ticks | 16 ticks |
| energy | 16 EU/t | electricity 16 units/tick |

三种 fluid 均是 T127C catalog 的 GT-owned runtime `gt6modern:` identity：`milk` alias 在 resolution 004 为 `MIGRATED`，`potion.coffee` 与 `potion.darkcoffee` 是 `EXPLICIT_CREATE` catalog fluid；Mixer map 已存在；调用没有 item、chance 或 NBT 输入输出。仓库内不存在相同 `sourceEntryKey` 或 `mixer/coffee_with_milk` recipe id。`FoodFluidRecipeBatchTest` 还验证三种 fluid 的 `EXPLICIT_CREATE` provenance，以及索引只在 selector、两种输入量和可用功率满足 legacy 条件时命中。

## 304 行 map 分布

下表直接从 T120 inventory 的每行 evidence 提取 receiver；因此也包含 recipe catalog 漏掉的 6 条 Mixer `addRecipeX`。

| map | 行数 | map | 行数 | map | 行数 |
|---|---:|---|---:|---|---:|
| Autoclave | 1 | Bath | 6 | Boxinator | 1 |
| Centrifuge | 8 | Coagulator | 13 | Compressor | 1 |
| CryoMixer | 1 | Distillery | 23 | Drying | 4 |
| Fermenter | 73 | Injector | 6 | Juicer | 7 |
| Melter | 9 | Mixer | 118 | Mortar | 8 |
| Press | 5 | RollingMill | 1 | Shredder | 2 |
| Slicer | 2 | Smelter | 9 | Squeezer | 6 |

合计 304。这里的“map identity 存在”不等于配方行为已迁移；只有 L742 具备完整 reviewed batch、生成 runtime 和字段级行为测试。

## 303 条未迁移行的主分桶

主分桶使用固定优先级：已迁移 → catalog 提取缺口 → catalog unresolved reason → selector → item symbol → material/form → static fluid/map parity。它是审计分类，不写入 coverage resolution。

| 主分桶 | 行数 | 继续保持 `UNREVIEWED` 的原因 |
|---|---:|---|
| migrated-fluid-slice | 1 | L742 已进入 batch-007 与行为测试 |
| dynamic-argument | 101 | catalog 不能静态化动态参数；需 listener/rule DSL 或显式展开与 parity |
| loop-context | 41 | 运行期循环/listener 生成；单个静态调用行不能代表完整展开集 |
| extraction-gap | 6 | L394–397、L523–524 的 `addRecipeX` 不在 recipe catalog |
| selector-dependent | 58 | 静态行带 `ST.tag(...)`；不能仅凭 selector token 推断 item/NBT 与输出语义均已覆盖 |
| item-symbol | 6 | `IL.*`、`ST.make`、vanilla item 或运行期 stack/output identity 未进入当前 recipe value model |
| material-form | 16 | `OM.*` / `OP.*` / prefix `.mat(...)` 需要完整消费端 material-form item binding |
| fluid-map-parity | 75 | 静态流体行在模型形状上接近可表达，但尚未逐 fluid alias/可选 fallback/数量/输出/索引做 reviewed runtime parity |

上述 8 类合计 304；除 L742 外均不宣称 partial 或 terminal coverage。

## 交叉 blocker 证据

同一行可以同时命中多项，所以下列数字不相加：

- `IL.Food_*`：43 行；`IL.*` 总计 45 行。Food 文件没有 `IL.Drink_*` token，但大量 drink 语义通过 fluid identity 表达。
- `ST.tag(...)`：61 行，必须保留 selector/NBT 语义审查。
- `ST.make(...)`：9 行；`Items.*` / `Blocks.*`：14 行。
- `OM.*` / `OP.*` / prefix `.mat(...)`：110 行。
- `FL.*`：218 行，覆盖 milk、juice、coffee、alcohol、oil、water 等 food/drink fluids；catalog identity 与 recipe behavior 是两个独立门禁。
- `aEvent` / `aStack*` / `tOutput` / `tStack`：90 行，说明 listener 或运行期 item resolution 不能被静态常量替代。

## catalog 提取缺口

仅以下 6 行不在 `migration/generated/recipe-catalog.json`，inventory 仍完整保留：

- L394–397：四条多 item/fluid 的 Mixer `addRecipeX` chum 配方；包含 event stack、vanilla/cross-mod item、material dust 与 fluid arrays。
- L523–524：Peat listener/loop 中两条 Mixer `addRecipeX`；包含 `tMat`、`aEvent.mStack` 与非当前 generalized model 的多 item 输入输出。

## 生成物与边界

- reviewed input：`migration/reviewed/batch-007-food-fluids.json`。
- coverage resolution：`migration/resolutions/018-t128-recipes-food.json`，仅 1 entry。
- runtime source 与 reviewed-content manifest 只通过 `ReviewedContentGenerator` 产生，不手工修改生成文件。
- NeoForge datagen 生成 `neoforge/src/generated/resources/data/gt6modern/gt6modern/fluid_processing_recipes/mixer/coffee_with_milk.json`；首轮只新增该 JSON，紧接的第二轮 HashCache 为 `written: 0`，没有其他 tracked writes。
- 生成器精确改动 8 个 tracked output：fluid recipe Java 新增 1 个构造项；manifest 的 batch count/id、fluid recipe count/id 与 payload digest 更新；另外 6 个 material/localization JSON 仅因组合 batch id 增加 `batch-007-food-fluids` 而单行变化，内容计数不变。
- 本分支不修改 `docs/COORDINATION/CLAIMS.md`、其他 legacy sourcePath、外部 resolution 012–016，也不把自测提升为 T129 completion。
- 本隔离分支已运行 semantic coverage generator；tracked ledger 只把 L742 从 `UNREVIEWED` 改为 018 的 `MIGRATED`，summary 对应 terminal/MIGRATED `+1`、UNREVIEWED/pending `-1`，本 sourcePath 为 `MIGRATED=1 / UNREVIEWED=303`。后续并行分支集成仍需 controller 在组合 resolution 集上统一重生成。
- progression report 同步增加唯一的 `batch-007-food-fluids` 节点：recipe total `55→56`、unreachable `51→52`、`no-producer` blocker `83→85`；L742 的 dark coffee 与 milk 在当前 migrated graph 都没有 producer，因此没有虚构可达性。

## 验证

批次本地门禁：

```text
:migration-tools:test --tests org.gt6modern.tools.migration.FoodRecipeSourceResolutionTest
:migration-tools:verifyReviewedContent
:migration-tools:generateSemanticCoverage
:migration-tools:verifySemanticCoverage
:migration-tools:generateProgressionReport
:migration-tools:check
:migration-tools:build
:core:test --tests org.gt6modern.core.recipe.FoodFluidRecipeBatchTest
:neoforge:test --tests org.gt6modern.neoforge.data.GeneratedStarterResourcesTest
:neoforge:runData
```

远端全仓 Gradle 验证仅在 batch controller 分配中央槽后执行；未获得槽前不触碰远端宿主。

本地执行结果：source-audit、core behavior 与 packaged generated-resource focused tests 均 `BUILD SUCCESSFUL`；后者从 classpath 解码 `coffee_with_milk.json` 并与 runtime recipe 做对象等价断言。`verifyReviewedContent` 通过，digest 为 `7658a5543d2bc2c3dd193942abf804823a5420523d9d34e4c1f45893a90976ed`；semantic coverage generator/verify digest 为 `be18200c75a84fe008b64450c25b50ab87c0dab59aa936fa393678b4e85495b1`；完整 `:migration-tools:check` 和 `:migration-tools:build`（组合 18 tasks）均 `BUILD SUCCESSFUL`；`git diff --check` 无输出。summary 仍有 21,939 个 `UNREVIEWED` 与 2,999 个 `PARTIALLY_MIGRATED`，因此这些自测不构成 T129 completion。

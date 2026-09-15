# Task 4b（批 D2）报告 — 形态/材料目录扩展批 + 解锁迁移

## 状态

DONE — 两个提交（目录扩展 `128b300` + 解锁迁移 `bb321df`）；`gradle test build`（gradle.bat 9.2.1 直连，`GRADLE_USER_HOME=.tmp\gradle-home`，JDK 21 = LibericaJDK-21，`--rerun-tasks` 强制重跑）BUILD SUCCESSFUL。批 D 审查两条硬性要求均满足：**12 条真实非 100% chance 条目**（Autoclave `mChances = {10000,5000,5000}` 万分比逐字迁移）且**全部走批 A `ProcessingRecipe.generalized`**（物品+流体混合输入/输出，非 D029 纯流体模型）。

## 目录扩展清单（commit 1 `128b300`，156 files）

- **形态（core `StarterMaterialForms`，legacy OP.java L137–140 材料量逐字）**：`crushed_purified`（10·U/8）、`crushed_purified_tiny`（10·U/72）、`crushed_centrifuged`（11·U/8）、`crushed_centrifuged_tiny`（11·U/72）。
- **新 tag `MaterialTags.ORE_PROCESSING`（forms/ore_processing）**：processed-ore 形态的门控与 `ORE_FORMS`（世界矿石方块门控）解耦——4 个 starter 矿石两者兼得，新矿石材料只带 ORE_PROCESSING，因此**不**触发矿石方块/世界生成扩散（其世界矿石内容批另待）。这是本批唯一的核心模型级新概念（D081）。
- **材料（core 新类 `ChemistryMaterials`，7 项，逐项锁定 T120 material-catalog：legacySymbol 身份、`setMcfg`/`uumMcfg` 组分比、RGBA 工厂参数、legacy `heat()` 语义）**：bauxite（rutile 1 + ilmenite 2 + alumina 2；heat(2800)→2800/5600）、ilmenite（Fe1+Ti1+O3；无 heat→默认 1000/3000）、rutile（Ti1+O2；2041/3560 = Ti.mp+100/Ti.bp）、potassium_hydroxide（K1+O1+H1；633/1600）、sodium_hydroxide（Na1+O1+H1；596/1661）、potassium_aluminate（K1+Al1+O2；1920/3840）、sodium_aluminate（Na1+Al1+O2；1920/3840）。化合物用 composed-material kind（`Material#alloy`）表示。注册进 `StarterMaterials.createRegistry()`（25→32）。
- **零速率能量语义**：`EnergyRequirement`/`KineticPowerRequirement` 允许 0（legacy `mEUt = 0`），`RecipeEnergyBinding.isEnergyTypeAccepted` 对 0 速率配方放行（不汲取机器能量即无需家族绑定；Autoclave 机器在 T127E 目录仅收 TU，正速率 EU 会被拒绝——测试锁定）。
- **宿主侧涟漪（目录即内容管线自动跟进）**：material-form 物品 133→182（+49：7 新材料×7 旧形态 + 4 starter 矿石×4 新形态）；`c:` tag 家族 +4（purified_ores / tiny_purified_ores / refined_ores / tiny_refined_ores）；7 新材料 en/zh 名称（T120 oreDictionaryName，中文名：铝土矿/钛铁矿/金红石/氢氧化钾/氢氧化钠/铝酸钾/铝酸钠）；4 新形态名称（洗净/微量洗净/精炼/微量精炼 × 矿石）。**贴图**：4 新形态×3 形状族×base+overlay = 24 张从 pinned legacy **逐字节精确导入**（materialicons/{METALLIC,COPPER,SHINY}/crushedPurified|crushedPurifiedTiny|crushedCentrifuged|crushedCentrifugedTiny{,_OVERLAY}.png，SHA-256 源/目成对核对一致，CC0，已记 `docs/ASSET_PROVENANCE.md`）；7 新材料形状族暂全部映射 METALLIC（legacy SET_DULL/SET_CUBE 未移植，占位选择已在 D081 记录）。
- **007 仲裁重跑**（脚本幂等，两次 SHA-256 相同）：form-pending 95→43、material-pending 69→121（重分类，无新可迁条目；correctionNote 追加 D2 段）。

## 解锁迁移（commit 2 `bb321df`，36 files）

- **`migration/reviewed/batch-004-autoclave-bauxite.json`**（新 kind `generalized-recipes`，12 条）：`Loader_Recipes_Chem.java` L274–285 Autoclave 铝土矿族全部 12 行逐字锁定——KOH 六行 + NaOH 六行；输入 dust/dustSmall/dustTiny Bauxite（1/4/9 与 2×: 2/8/18）+ KOH/NaOH dustSmall 6 或 dust 3；流体入 steam 48000/96000 mB、出 distilled_water 1050（=300+750）/2100（=600+1500）mB；时长 1500/3000；chances {10000,5000,5000}（万分比，作用于三个物品输出）；EUt 0（能量由消耗的蒸汽携带，D081）；输出 KAlO2/NaAlO2 dust 2|4 + crushedCentrifugedTiny Ilmenite 2|4（50%）+ crushedCentrifugedTiny Rutile 1|2（50%）。每条四键 provenance（reviewBasis/legacyFile/legacyLines/registrationSite = RM.java RM.Autoclave）。
- **生成器**：`ReviewedContentGenerator` 第四种 batch kind `generalized-recipes`（itemInputs 物品输入列表、outputs + 必填同长 outputChances 0..10000、fluidInputs/fluidOutputs、electricity 家族非负速率、map 白名单 {autoclave}、材料 ⊆ starter∪批次∪D081 扩展、形态 ⊆ 11 形态目录、provenance 强制、重复 variant/流体身份拒绝）；产物 `GeneratedReviewedGeneralizedRecipes.java`（`ProcessingRecipe.generalized` 构造）；manifest 增 `generalizedRecipeCount`/`generalizedRecipeBatchIds`。
- **neoforge 数据面**：`ProcessingRecipeData` codec 增可选 `item_inputs`/`output_chances`/`fluid_inputs`/`fluid_outputs`/`energy_type`/`energy_units_per_tick` 字段——4 个 starter 破碎机 JSON 保持旧单输入形态**字节不变**（往返等价测试）；generalized 形态解码走完整 T127C 流体目录校验；`kinetic_power_per_tick` 放宽为非负并加速率一致性检查。datagen 产出 12 个 `processing_recipes/autoclave/*.json`；两次 runData 第二次零写入。专服断言（qa/run-acceptance.sh）新增 `Loaded 16 GT6 Modern processing recipes`。
- **008 仲裁重跑**（幂等两次 SHA-256 相同）：`migrated-generalized-slice` 12（指向 batch-004，证据含 mChances/EUt0 语义与 AutoclaveGeneralizedRecipeBatchTest）+ 原 migrated-fluid 23；D081 扩展重分类：material 128→121、form 17→5、circuit-selector 32→38、item-input 5→6（dynamic 194、fluid-not-in-catalog 15 不变）；migratable 0。

## 迁移条数与统计

- 迁移：**12 条**（真实 chance+物品+流体混合；低于简报 20–60 目标，见自审 1）。
- 运行时配方计数：processing 4→16（含 12 新）、fluid 24 不变；core 物品 133→182；材料 25→32；形态 7→11。
- 语义覆盖账本重生成（两次独立 Gradle 调用 generate→verify 均过）：决策在 PARTIALLY_MIGRATED 内部重分布，类目总数不变（recipes 类目 711 partial / 2458 unreviewed）。

## 旧版引用（已逐行核对）

- `gregapi/data/OP.java` L137–140（crushedPurified/crushedCentrifuged(±Tiny) 的 `setMaterialStats(10*U8/10*U72/11*U8/11*U72)` 与命名）；`gregapi/data/MT.java` L1086/1131/1140/1149/1157/3748/3749（七材料定义，经 T120 catalog definitionSha256 锁定）。
- `gregapi/oredict/OreDictMaterial.java` L248（默认熔沸点 1000/3000）、L906–913（`heat(x)` 单参 → 沸点 2x）。
- `gregapi/recipes/Recipe.java` L179–181（`long[] aChances` 的 addRecipe2 族签名——Autoclave 行精确匹配 `(T, 0, dur, long[], in1, in2, fluidIn, fluidOut, outputs...)`）、L741–771（`getOutputs` chance 仅作用于物品输出的逐个 Bernoulli）；`gregapi/data/RM.java` L91（Autoclave map 声明，机器 TU）。
- `gregtech/loaders/c/Loader_Recipes_Chem.java` L274–285（12 行逐字）；`gregapi/data/FL.java`（Steam/DistW 常量→T127C steam/distilled_water 绑定）。

## 行为保留

- 12 条配方的物品输入形态/数量（含 dustTiny×18 的 2× 档）、蒸汽/蒸馏水 mB、时长、chances 万分比全部逐字；`300+750`/`600+1500` 按旧版求值后值（1050/2100）锁定并在 provenance 注明。
- EUt=0：配方不汲取机器能量，过程能量语义由被消耗的蒸汽承载（与旧版 Autoclave TU 蒸汽机一致；正向 EU 对 TU-only 机器被绑定检查拒绝——有测试）。
- 4 个 processed-ore 形态的每物品材料量与 legacy 前缀统计逐字；模板输入（count 0）语义保留待后续批次使用。
- 生成管线确定性：generate 两次全等（测试内 + tracked verify 任务）、runData 两次零写、007/008 脚本各两次运行 SHA-256 相同、coverage generate→verify 两次独立调用 SUCCESSFUL。

## 有意差异（D081/D082）

- `ORE_PROCESSING` 与 `ORE_FORMS` 解耦：新矿石材料暂无矿石方块/世界生成（内容批未做）；4 新形态的物品/模型/tag/翻译已就位。
- 化合物用 `MaterialKind.ALLOY`（composed kind）表示；bauxite 组分引用尚未注册的 `alumina`（组分不做注册表校验，属其自身批次）。
- 7 新材料形状族占位 METALLIC（SET_DULL/SET_CUBE 未移植）。
- generalized kind 的 map 白名单本批仅 `autoclave`；能量家族钉 electricity（0 速率下家族为虚设，沿 D080 钉家族先例）。
- 简报提及的 Pyrotheum/Lava 显式流体映射未做：pyrotheum 本就在 T127C 目录（gt6modern:pyrotheum），其唯一消费行（007 的 29 条 Bath Pyrotheum）仍被 chunkGt 形态与 IL.TE_Slag_Rich 物品符号阻塞，扩展映射不解锁任何条目，按「宁少勿凑数」留待后续。

## 测试清单与结果

- core 新增 `ChemistryMaterialsTest`（6 用例：注册 32、组分/热学/颜色逐字、rutile 钛锚定表达式、形态能力拆分）；新增 `AutoclaveGeneralizedRecipeBatchTest`（6 用例：12 条集合、逐条 chance/能量/绑定、单行逐字、倍量档、RecipeIndex 物品+流体匹配与不足蒸汽/缺第二输入拒绝、钠系化学）；更新 `MaterialFormModelTest`（11 形态+材料量）、`StarterMaterialsTest`（32）、`ProcessingRecipeTest`（0 合法/-1 拒绝）、`FluidProcessingRecipeTest`（0 合法/-1 拒绝）、`RecipeEnergyBindingTest`（零速率旁路 + TU-only Autoclave 正速率拒绝）。
- migration-tools：`ReviewedContentGeneratorTest`（batch-004 manifest 计数 4/12、generalized 确定性、chance 10001 与缺 provenance 拒绝）；`ChemFluidsResolutionLedgerTest`（新决策汇总 9 类精确计数、12 条 migrated-generalized 指向 batch-004 且带 mChances 证据、L274/L285 锚点）；`OreProcessingResolutionLedgerTest`（007 新计数 43/121）。
- neoforge：`ProcessingRecipeSerializationTest` 新增 generalized 往返（chances/流体/零速率）与 10001 拒绝；`GeneratedStarterResourcesTest`（canonical/translated 5105→5154）、`Gt6ItemStateAuditTest`（5150/186）、`Gt6ItemsTest`/`StarterRegistrationPlanTest`（182）、`StarterMaterialTextureCatalogTest`（32）、`MaterialFormTagResolverTest`（182 + 新 tag 家族锚点）、`GeneratedItemTagsTest` 等全绿。
- 验证命令：`:neoforge:runData`×2（第二次 written: 0）；007/008 脚本各×2 幂等；`:migration-tools:generateSemanticCoverage`→`verifySemanticCoverage` 两次独立调用 SUCCESSFUL；`gradle test build --rerun-tasks` → **BUILD SUCCESSFUL**。

## 提交

- `128b300`（main）— 156 files changed, 1,777 insertions(+), 300 deletions(-)：形态/材料/能量模型扩展 + 宿主物品·贴图·tag·翻译·datagen 资产 + 007 重跑 + D081 + ASSET_PROVENANCE。
- `bb321df`（main）— 36 files changed, 2,422 insertions(+), 235 deletions(-)：batch-004、generalized-recipes 生成器 kind、neoforge codec/提供器、008 重跑、coverage、D082、LEGACY_MAPPING/PARITY_MATRIX、qa 断言、全部测试。
- HANDOFF.md 的未提交改动系父会话既有内容，未纳入；`.superpowers/`、`.tmp/`、`docs/PLANS/` 为既有未跟踪目录，未动。

## 自审

1. **迁移条数 12 < 简报目标 20–60**：D081 目录扩展后逐条核查批 C/D 仲裁表，本域唯一完全解锁且满足两条硬性要求的就是这 12 行；其余被解锁重分类的候选全部卡在**输出形态限制**（`ProcessingRecipe` 要求至少一个物品输出，而 CatalyticCracking L374–376（模板 Pt+纯流体出）、DistillationTower L352–360、CryoDistillation L363–365 均无物品输出或另缺 Ice/Ash 材料与 `FL.lube` 动态）或 `ST.tag` 电路物品——按「宁少勿凑数」留仲裁而非硬凑。若审查者认为应同时扩展「流体出+物品出混合模型」或 Ice/Ash 材料来凑到 20+，那是明确的后续批次边界。
2. **ORE_PROCESSING 新 tag 是本批引入的核心语义概念**（而非仅数据）：把「可矿石加工」与「有世界矿石方块」拆开。4 个 starter 矿石同时具有两 tag；若未来某材料应同时拥有矿石方块与 processed-ore，行为自洽。风险：其他以 ORE_FORMS 判断「矿石加工能力」的潜在代码——已 grep 确认 ORE_FORMS 消费点仅为 ore 方块族与测试。
3. **物品管线涟漪比预期大**（+49 物品、+24 贴图、+4 tag 家族、模型/语言/coverage 全量再生成）：这是「目录即内容」管线的既定行为（bulk 批先例），但意味着本批实际交付超出「纯 core 目录扩展」的直觉范围；全部计数断言已同步且有测试锚定。
4. **EUt=0 的家族钉 electricity 在 0 速率下是虚设**：绑定检查对 0 速率旁路（有测试：正速率 EU 对 TU-only Autoclave 被拒）。若未来出现「0 EUt 但机器仍需通电」的旧版行，需 revisit；当前旧版语义（能量=消耗的蒸汽）已照实建模。
5. **qa/run-acceptance.sh 新增 16 条 processing 断言未实机验证**（本机沙箱无法跑 WSL Docker 专服）；断言值与 reload listener 日志格式（`Loaded {} GT6 Modern processing recipes`）及 provider 聚合（4+12）一致，完整验收随下次 run-acceptance 一并执行。批 D 报告同款遗留（专服 GameTest）同样适用。
6. **迁移测试对 json 数据的 gradle 输入缓存盲区**：resolutions/*.json 变更不会自动使 `test` 任务失配，本次全部以 `--rerun-tasks` 强制重跑验证（否则账本测试可能假绿）。后续批次若改账本需注意。
7. **两处 inventory key 手抄险情**（L279/L285 的十六进制后缀）曾被生成器拒绝后修正——生成器的 `requireInventoryKey` 防线有效，最终 batch 全部通过；这正是「值锁定不猜测」机制的意义。

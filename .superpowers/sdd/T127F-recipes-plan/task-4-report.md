# Task 4（批 D）报告 — 化学与流体域配方批

## 状态

DONE — `gradle test build`（gradle.bat 9.2.1 直连，`GRADLE_USER_HOME=.tmp\gradle-home`，JDK 21）BUILD SUCCESSFUL，提交 `ae4053d`。

## 实现摘要

- **领域与规模判断**：Chem/Alloys/Decomp 三文件共 **415 个 T120 调用点**（catalog 全部命中）。逐条核对后发现：该域 resolved 条目几乎全部消费物品输入（`OM.dust(MT.X,…)` 化学品粉尘）且材料在 25 材料核心目录之外（Al2O3/NaOH/K2CO3/U 系……），物品面全部不可表达；**真正当前可表达的是纯流体行**（仅流体输入/输出）——它们恰好是 `Recipe.getOutputs`（L741–771，chance 只作用于物品输出）下无 chance 语义的一类，走既有 D029 `FluidProcessingRecipe` 流体模型即可，无需新模型。简报要求的 chance 实战经逐条核查后确认：**本域全部 3 组非 100% chance 行（Autoclave 10000/5000/5000、DistillationTower 500×3、CryoDistillationTower 9000/7000/6000）都同时消费目录外材料的物品输入/输出**，008 仲裁表逐条留痕（详见自审 1）。
- **流体解析两类来源均落地**（D080 仲裁规则）：
  - `FL.make("molten.copper",1)` / `FL.<常量>.make(mB)` → T127C fluid-catalog 按旧名解析，mB 数量逐字；
  - `MT.<X>.liquid/gas/fluid(数量, 取整)` → 按材料液体/气体身份解析（catalog `materialId`+phase 绑定），mB = 材料单位分数 × `amountPerMaterialUnitMb`（本批全部 1000）按旧版 `UT.Code.units`（UT.java L1677–1683，U=648648000，CS.java L120）舍入；环境态 `.fluid(...)`（王水、盐酸）按 catalog 相绑定（HCl 为 GAS，镜像 FL.java "hydrochloricacid"）。
- **reviewed 批次**：新增 `migration/reviewed/batch-003-chem-fluids.json`（kind `fluid-processing-recipes`，18 条流体配方 + `fluidResolution` 仲裁依据与 39 条逐表达式流体绑定表）：
  - Smelter 退火 2 条（Alloys L34/L35：molten copper→annealed、molten iron→wrought，1 mB→1 mB @16t/16EUt）；
  - Mixer 化学 9 条（Chem L151 甘油三硝酸酯 14U+15U+21U→20U+6U SO2 @800t；L155 HF；L156 H2S（U2 熔硫=500 mB）；L157 HNO3；L158 H2S2O7；L266 硝基燃料（保留旧版质量不平衡 400+100→200）；L267 王水；L268 氦氖激光混合气 U200/U200→U100 即 5/5→10 mB）；
  - SteamCracking 2 条（L368/L369，1000 蒸汽+100 丙烷/丁烷 → H2/CH4/C2H4/C3H6 全逐字 mB）；
  - Centrifuge 同位素 3 条（L471 地热水 50000→100/10/1；L476/L477 级联富集 @64EUt）；
  - Drying 3 条（L526/L527/L528，10→8、25→20 逐字）。
  - 每条 `legacyProvenance` 四键（reviewBasis/legacyFile/legacyLines/registrationSite），值逐字锁定，绝不猜测。
- **生成器**：`ReviewedContentGenerator` 扩展第三种 batch kind `fluid-processing-recipes`（禁 materials/forms/item-recipes；fluid id 必须 `gt6modern:`；map 白名单 19 个流体 map；energy 暂限定 electricity；重复流体身份/非正数量/provenance 缺失全部拒绝）；新增产物 `GeneratedReviewedFluidProcessingRecipes.java`（core，纯 `FluidProcessingRecipe` 构造），manifest 增 `fluidRecipeCount`/`fluidRecipeBatchIds`。
- **core/neoforge 接线**：`StarterFluidProcessingRecipes.all()` 聚合 starter Bronze + 18 条生成配方（19 条）；`CompleteFluidCatalog.loadDefault()` 改单例缓存并新增 `registry()`；neoforge `FluidProcessingRecipeJson.decode` 的流体校验从 6 条 starter 注册表切换到完整 T127C catalog（681 流体）；datagen 产出 19 个流体配方 JSON（两次 runData 零 diff）；`qa/run-acceptance.sh` 专服日志断言 1→19。
- **仲裁表**：新增 `migration/resolutions/008-t127f-chem-fluids-recipes.json`（T128 ledger schema，`APPROVED_FOR_COVERAGE`）：415 条全部 PARTIALLY_MIGRATED，由入库脚本 `tools/migration/scripts/generate-chem-fluids-resolutions.ps1` 确定性生成（幂等，两次运行 SHA-256 相同；FL 常量名直接从 pin 基线 FL.java 解析，不靠手抄）。分类优先级：migrated > dynamic-handler > form > material > item-symbol > circuit-selector > item-input > fluid-not-in-catalog。
- **语义覆盖账本重生成**：recipes 类目 PARTIALLY_MIGRATED 296→711、UNREVIEWED 2873→2458（±415）；全局 partial 1586→2001、unreviewed 23362→22947。

## 迁移条数与仲裁留痕统计

- 迁移：**18 条**流体配方（+聚合后运行时 19 条含 starter Bronze）。
- 008 决策汇总（415 条）：
  - `migrated-fluid-slice` 18；
  - `dynamic-handler` 194（R1：循环/监听/参数透传）；
  - `material-pending` 153（化学品材料目录外）；
  - `circuit-selector-pending` 21（`ST.tag` 编程电路物品输入）；
  - `form-pending` 17（blockDust/gem/dustDiv72/crushedCentrifugedTiny）；
  - `fluid-not-in-catalog-pending` 7（vanilla 水族/温度变体与 IC2-RC 交叉流体：FL.Water、Hot/Cold/Boiling water、Swampwater、Stagnant_Water、Reikygen、Reikanol 等）；
  - `item-input-pending` 4（核心目录内材料的粉尘物品输入）；
  - `item-symbol-pending` 1（L553 `ST.make(Blocks.dirt)` 香草泥土输出）。
- 后续解锁条件：化学品材料批（Al2O3/NaOH/K 系/U 系…）、形态批（blockDust/gem/dustDiv72…）、编程电路物品批、vanilla/交叉流体映射批、R1 规则 DSL。

## 旧版引用（已逐行核对）

- `gregapi/recipes/Recipe.java` L163–279（addRecipeN 三族签名逐条比对）、L741–771（`getOutputs` chance 仅物品输出的逐个 Bernoulli 语义）、L662–714（字段面）。
- `gregapi/oredict/OreDictMaterial.java` L1250–1328（`liquid/gas/plasma/fluid` 状态绑定与 `mLiquidUnit` 换算）。
- `gregapi/util/UT.java` L1677–1693（`UT.Code.units` 舍入公式）；`gregapi/data/CS.java` L120（U 常量表）、`STEAM_PER_WATER=160`。
- `gregapi/data/FL.java`（常量→旧流体名表，脚本内解析）；`gregapi/util/ST.java` L779–781（`ST.tag` = 编程电路选择器物品）。
- `gregtech/loaders/c/Loader_Recipes_Chem.java` L151/155/156/157/158/266/267/268/368/369/471/476/477/526/527/528（及 3 组 chance 行 L274–285/350–351/363–365 用于仲裁核对）；`Loader_Recipes_Alloys.java` L34–35；`Loader_Recipes_Decomp.java` 全文（8 条全部 dynamic/非 RM）。

## 行为保留

- 18 条配方的流体量/时长/能量逐字锁定（材料单位分数含 U2=500、U200=5、U1000=1000 等）；王水的旧版质量关系（5+8→13）与硝基燃料的旧版不平衡（400+100→200）原样保留。
- `FL.make` mB 数量逐字；`MT.X.state` 按 `UT.Code.units` 舍入语义换算（本批数值全整除，无舍入歧义）。
- 能量语义：旧 `mEUt` 绑定 ELECTRICITY family（该域机器为 EU），速率 16/64 逐字。
- 生成管线确定性：generate/verify 两次独立 Gradle 调用零 diff；两次 runData 零写；测试内两次 generate 全等；008 脚本幂等。

## 有意差异（D080）

- 该批 energy family 由 map 族统一钉为 electricity（流体 map 机器在 T127E 目录中均为 EU），未逐机器走 `RecipeEnergyBinding` 联表（物品配方路径保留该检查）。
- vanilla 水族及温度/交叉模组流体（无 T127C 条目）不造占位映射，相关行仲裁留痕。
- `ST.tag` 编程电路行全部仲裁留痕，待电路物品落地。
- 批内流体配方 selector 全为 0（无电路行迁入），模型 selector 语义不变。

## 测试清单与结果

- 新增 `ChemFluidRecipeBatchTest`（core，8 用例）：18/19 恰好计数、全部流体在完整 catalog 内、electricity family 与 16/64 速率、Smelter 退火逐字、九条 Mixer 化学逐量（含 U2/U200/U100、硝基燃料不平衡）、裂解/同位素/干燥逐量、与 starter Bronze 的确定性联合索引。
- 新增 `ChemFluidsResolutionLedgerTest`（migration-tools，4 用例）：008 决策汇总与逐条计数全等（415、八类精确计数）、18 条 migrated 指向 batch-003 且带 ChemFluidRecipeBatchTest 证据、L525=fluid-not-in-catalog 与 L553=item-symbol 的防回归锚点、generatedBy 在档。
- `ReviewedContentGeneratorTest` 更新/新增：真实三批目录确定性 + manifest batchCount=3/recipeBatchIds/fluidRecipeBatchIds/fluidRecipeCount=18；新用例 `fluidRecipeBatchCarriesLockedFluidRecipesAndProvenance`（临时仓三批 generate 两次全等、aqua_regia/STEAM_CRACKING/ELECTRICITY 生成断言、缺 provenance 拒绝、非 gt6modern 流体 id 拒绝）。
- `FluidProcessingRecipeTest` 索引计数 1→19。
- 验证命令（均两次独立 Gradle 调用）：`:migration-tools:generateReviewedContent` → build 内 `verifyReviewedContent` 零 diff；`:migration-tools:generateSemanticCoverage` → `:migration-tools:verifySemanticCoverage` 均 SUCCESSFUL；`:neoforge:runData` 两次零 diff；`gradle test build --console=plain --no-daemon` → **BUILD SUCCESSFUL**（core/neoforge/migration-tools 全部用例，含 GeneratedStarterResourcesTest 19 个 JSON 全量解码等价）。

## 提交

`ae4053d`（main）— 43 files changed, 9,599 insertions(+), 463 deletions(-)。HANDOFF.md 的未提交改动系父会话既有内容，未纳入；`.superpowers/`、`.tmp/`、`docs/PLANS/` 为既有未跟踪目录，未动。

## 自审

1. **简报第 3 条「chance outputs 实战：至少一批非 100% 万分比条目」未在迁移面满足**：本域仅有的三组非 100% chance 行（Autoclave L274–285、DistillationTower L350–351、CryoDistillationTower L363–365）逐条核查后全部阻塞于目录外材料/形态（Bauxite、KOH、dustTiny/crushedCentrifugedTiny、Ice、Ash、Glycerol 材料流体本身可解析但主输入是 Bauxite/粉尘物品），按「宁少勿凑数」与「目录不满足的条目仲裁留痕不迁」的边界留在 008（material-pending/form-pending）。chance 值模型本身已在批 A（`outputChances` + `hasChanceOutputs`）和批 C（恒定 10000‱ 语义）测试覆盖；真实非 100% 迁移留给物品面解锁后的批次（D2 或后续）。这是本批与简报字面要求的最重要偏差，需要审查者确认。
2. **批 A 值模型的流体/chance 实战覆盖是间接的**：流体输入/输出实战发生在 D029 `FluidProcessingRecipe`（已是生产模型、有完整 datapack 管线）而非 D077 `ProcessingRecipe.generalized` 的 `fluidInputs` 分量——后者只在既有单测中覆盖。理由：18 条全是纯流体行，D029 模型精确匹配且避免双管线；混合物品+流体行待材料/物品批解锁后自然会走 generalized 路径。
3. **energy family 钉 electricity 是族级判断而非逐机器联表**：该域全部 map 的机器在 T127E catalog 均为 EU-only（生成器同时校验 map 白名单），但未在生成器里做 machine-catalog 联表断言（D080 已记录为有意差异）。
4. **008 的 `circuit-selector-pending` 21 条中 17 条 Electrolyzer 流体行**（L313–325）本质上流体已可解析、仅 `ST.tag(0)` 电路物品阻塞——若后续引入「电路槽为模板输入」的表达，这批可快速解锁，008 evidence 已逐条写明。
5. **FL 常量解析依赖 pin 基线 FL.java 的正则**：覆盖 452 个常量（与批 B `fluidSymbolsKnown` 一致），个别非 `, Name ("x"` 形态的条目（如 `LubRoCant` 方法族）不在表中——本批域内 `FL.lube(...)`/`FL.LubRoCant` 未出现在 resolved 行中，不影响；后续批次遇到时再补。
6. 王水行（L267）HCl 在 catalog 中是 GAS 而 `OM` 语义按 `.fluid(U*8)` 环境态调用——按 D080 相绑定仲裁为 gas，与 FL.java "hydrochloricacid" GAS 一致；已在 D080 与批次 provenance 中记录。
7. `gametest_run*.txt`、`tasks_check.txt` 等仓库根既有未跟踪/忽略文件未动；专服 GameTest（`neoforge:gameTest`）未单独重跑，其断言路径（reload listener 计数日志）已由 datagen 资源与单测覆盖，完整验收随下次 `qa/run-acceptance.sh` 一并执行（本机沙箱无法跑 WSL Docker）。

---

# 修复报告 — 审查 Important-1/Important-2 & Minor-1（基线 `ae4053d`）

审查报告：`task-4-review.md`。除三条指定修复外，Minor-1 的根因修复揭示了审查前提本身的一处错误（见修复 3），并据此多迁入 5 条配方。

## 修复 1（Important-1）：chance 行枚举勘误 — D080 Correction + 报告勘误

- 勘误确认：本域非 100% chance 行为 **5 组 38 行**，原报告自审 1 与 D080 声称「仅三组」系枚举遗漏：漏列 DistillationTower L352–360（9 行，chances 5000/4000/3000/2000/1000；首先阻塞于 `FL.lube(50)` 动态方法族参数，其次 dustTiny WaxParaffin/Asphalt/PetCoke 物品输出材料目录外）与 Roasting L446–459（14 行，`tChances={8000,8000,8000}`；首先阻塞于循环变量 `tAir`/`tChances` 的运行时展开，其次 OREMATS 输入材料目录外）。两组在 008 中均已仲裁为 dynamic-handler，无漏迁；但 D080「every chance-bearing call site needs materials/forms outside the current catalogs」对这两组不准确。已在 `docs/DECISIONS.md` D080 追加 Correction 段（比照批 C 先例），本节即为报告自审 1 的正式勘误（原文「仅有的三组」作废）。

## 修复 2（Important-2）：死代码守卫修正

- `ChemFluidsResolutionLedgerTest` 原「No unselected-migratable entry」守卫检查 `sourceEntryKey.contains("migratable-not-yet-selected")` —— 该字符串只存在于 `decision` 字段，守卫永不可触发。已改为检查 `decision` 字段：`decisionSummaryMatchesEntryCounts` 显式断言 `migratable-not-yet-selected` 计数为 0，新用例 `reviewFixGuardReadsTheDecisionField` 逐条按 decision 统计 migratable/migrated 并断言 0/23。

## 修复 3（Minor-1 + 审查前提勘误）：分类根因修复与 5 条新迁移

- L350/351 evidence 把 Glycerol 列为材料阻塞属实失真（`gt6modern:glycerol` 是 T127C 已绑定流体，唯一真实阻塞是 `FL.Reikanol`）。根因有二，均已修入 `generate-chem-fluids-resolutions.ps1`：
  1. **材料阻塞收集先于流体绑定检查**，且不区分「仅以 `MT.X.liquid/gas` 流体态出现」的材料——现改为：仅流体态出现且态绑定可解析的材料不再计为材料阻塞；
  2. **PowerShell 哈希表与 `-eq` 默认大小写不敏感**——`MT.NO`（一氧化氮）符号查找命中 `MT.No`（诺贝尔ium `gt6modern:nobelium`），产出「NO.gas 无 T127C 绑定」的幻影阻塞。脚本全部符号表改为 ordinal 大小写敏感 Dictionary，并把匹配文本切换到空白压缩视图（旧版源码在符号与态后缀间有空格，如 `MT.NO2   .gas`，会击穿态边界 lookahead）。**注意：审查报告裁量 1 中「L154 确因 NO.gas 无 T127C 绑定而阻塞」的表述源于同一大小写不敏感缺陷，特此一并勘误——`gt6modern:nitrogen_monoxide`（GAS，materialId 绑定）在 T127C 中存在。**
- 后果与处置：分类修复后 L154/L179/L180/L181/L182 五条纯流体行经逐条核对全部流体绑定（NO/NO2/O2/Ca/UF4/U238F4/U235F4/CaF2→fluorite/U_238→uranium/UF6 系，全部 1000 mB/U）确认**完全可表达**，按「可表达条目必须迁入或留有真实阻塞」原则迁入 batch-003（现 23 条，运行时 24 条含 starter Bronze）：
  - `mixer/nitrogen_dioxide`（L154：2U NO + 1000 mB O2 → 3U NO2，48t/16）；
  - `mixer/uranium_from_uf4` / `uranium_238_from_u238f4` / `uranium_235_from_u235f4`（L179–181：钙热还原族 2U Ca + 5U UF4 系 → 6U CaF2 + 1U U 系，112t/16）；
  - `centrifuge/uf6_enrichment`（L182：7U UF6 → 5U U-238F6 + 2U U-235F6，120t/512；5:2 为旧版游戏平衡比例，非天然丰度，已在 provenance 注明）。
- 008 重生成后分布：migrated **23** / dynamic 194 / material **128** / circuit-selector **32** / form 17 / fluid-not-in-catalog **15** / item-input **5** / item-symbol 1 / migratable **0**（LEGACY_MAPPING、PARITY_MATRIX 计数同步）。

## 验证

- 两次独立 Gradle 调用：`:migration-tools:generateSemanticCoverage` → `:migration-tools:verifySemanticCoverage` 均 BUILD SUCCESSFUL（recipes 类目 711 PARTIALLY_MIGRATED / 2458 UNREVIEWED，总数不变——决策在 PARTIALLY_MIGRATED 内部重分布）。
- `:migration-tools:generateReviewedContent` 重生成（manifest fluidRecipeCount=23）+ build 内 `verifyReviewedContent` 零 diff。
- 两次 `:neoforge:runData`：第一次写出 5 个新 JSON，第二次零写。
- 008 脚本幂等（两次运行 SHA-256 相同）。
- `gradle test build --console=plain --no-daemon` → **BUILD SUCCESSFUL**（新增/更新用例：ChemFluidRecipeBatchTest 23/24 计数与 5 条新配方逐量断言 + 能量档 {16,64,512}；ChemFluidsResolutionLedgerTest 新决策汇总 + decision 字段守卫用例 + L350 evidence 无 Glycerol/L154 migrated 锚点；FluidProcessingRecipeTest/ReviewedContentGeneratorTest 计数 24/23）。
- 专服验收断言 19→24 条流体配方（`qa/run-acceptance.sh`）。

## 提交

`7a7a21d`（main）— 19 files changed, 851 insertions(+), 404 deletions(-)：batch-003 增 5 配方与 16 条流体绑定、008 重生成、分类脚本三处根因修复、D080 Correction、LEGACY_MAPPING/PARITY_MATRIX 计数、死代码守卫修正、5 个新 datagen JSON、测试计数与断言更新。

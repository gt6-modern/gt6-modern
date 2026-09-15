# Task 3（批 C）报告 — 矿石处理链审核批（第一批真实配方迁移）

## 状态

DONE — `gradle test build`（gradle.bat 9.2.1 直连，`GRADLE_USER_HOME=.tmp\gradle-home`，JDK 21）BUILD SUCCESSFUL，提交 `650aa4f`。

## 实现摘要

- **核心发现（决定本批形态）**：批 B catalog 中 `Loader_Recipes_Ores.java`（280 条）+ `Loader_OreProcessing.java`（14 条）共 294 条调用，其中 resolved 仅 57 条（50 条 Sifting 泥土/草、3 条 Smelter Monazite、3 条 Drying Biotite/SluiceSand、1 条 Centrifuge DarkAsh）。逐条核查后：**没有任何一条能用当前 core 目录（25 材料 / 7 形态）表达**——全部依赖目录外材料（Ash/Sand/Stone/SluiceSand/Basalt/RareEarth/Monazite/Biotite…）、目录外形态（crushedPurified、crushedCentrifuged(±Tiny)、gem 族、blockDust、rockGt、chunkGt、dustDiv72）、`IL.*`/`ST.*` 具体物品或逐材料运行时数据。真正的 ore→crushed→dust 链在旧版由 Prefix×Material 动态 Handler（`RecipeMapHandlerCrushing` / `RecipeMapHandlerPrefixShredding` / `IOreDictListenerEvent`）运行时展开（R1）；`Loader_OreProcessing` L123–133 的 `OreProcessing_Maceration`→`RM.pulverizing` 在 pin 基线只镜像 IC2/TE/Railcraft，不落 GT map。因此本批按简报第 5 条**不迁任何动态条目**，迁移面为简报第 2 条钦定、值已锁定的 4 条 Crusher 配方（Cu/Au/Fe/Sn）。
- **reviewed 批次**：新增 `migration/reviewed/batch-002-ore-processing.json`（kind `processing-recipes`，recipes-only schema）；4 条 Crusher 配方从 `batch-001-metals.json`（recipes 置空）迁入，**值逐字不变**（Cu/Sn 1 ore→2 crushed @128t、Au 1 ore→2 crushed @384t、Fe 1 ore→2 dust @384t，全部 16 KU/t），每条带 `legacyProvenance`（reviewBasis / legacyFile=RecipeMapHandlerCrushing.java / legacyLines=78–137 / registrationSite=Loader_Recipes_Handlers.java:77 / RM.java:135）。
- **生成器**：`ReviewedContentGenerator` 扩展双批次类型——`materials`（原约束不变）与 `processing-recipes`（禁 materials/forms、必非空 recipes、provenance 四键必填且 legacyFile 必须以 `legacy-reference/` 开头，永不猜测）；manifest 新增 `recipeBatchIds`。`generateReviewedContent` 重生成后 `GeneratedReviewedProcessingRecipes.java` **字节零 diff**（git 无改动），neoforge 4 条 Crusher datagen JSON 亦不变。
- **仲裁表/缺口清单**：新增 `migration/resolutions/007-t127f-ore-processing-recipes.json`（T128 ledger schema，`APPROVED_FOR_COVERAGE`）：两文件全部 **295 个 T120 调用点** + `recipes/gt.recipe.crusher-0036f6fa75545c74` 共 **296 条** PARTIALLY_MIGRATED 仲裁，每条含 catalog id↔旧文件:行号、机器可读决策与理由。
- 语义覆盖账本重生成：recipes 类目 UNREVIEWED 3169→2873（296 条进入仲裁）。

## 迁移条数与缺口

- 迁移（经新管线再生）：4 条 Crusher（覆盖并替换旧生成路径，语义/字节不变）。
- 缺口（007 逐条决策汇总）：
  - `dynamic-handler` 100（R1：listener/循环展开，含 Sluice L418/420、Bath L423+、Centrifuge L469+、OreProcessing 全部 14 条监听体）；
  - `form-pending` 95（静态具体，但形态未入 core 形态目录）；
  - `material-pending` 69（材料未入 core 材料目录，含 L82–85 熔岩→nugget 链）；
  - `item-symbol-pending` 30（IL./ST. 具体 mod/vanilla 物品）；
  - `fake-recipe-not-migrated` 1（L338 ByProductList NEI 假配方，R2）；
  - `carried-crusher-slice` 1（本批迁移面）。
- 后续批次解锁条件：形态批（crushedPurified/crushedCentrifuged/gem/blockDust/rockGt/chunkGt/dustDiv72）、材料批（Ash/Sand/Stone/SluiceSand/Basalt/RareEarth/…）、流体绑定（批 D）、R1 规则 DSL 批（Handler 展开 + `mOreMultiplier`/`mToolQuality` 入库后 Crusher 扩到 25 材料）。

## 旧版引用（已核对）

- `gregapi/recipes/handlers/RecipeMapHandlerCrushing.java` L78–137：crushed→dust→gem 输出回退、`128*stackSize*max(1,toolQuality+1)` 时长、16 EUt、副产品 10000‱ 恒定。
- `gregtech/loaders/c/Loader_Recipes_Handlers.java` L64–172（Crusher/Shredder handler 族）、L672–673（Sluice Petrotheum 行，chances 10000/5000/10000——副产品万分比语义样板）。
- `gregapi/data/RM.java` L135（Crusher map 声明）、L957–965（`mortarize`=Mortar+Shredder）、L977–1018（`pulverizing` 仅跨 mod 镜像）。
- `gregtech/loaders/b/Loader_OreProcessing.java` 全文（L123–133 Maceration 监听、L296–354 OreProcessing_Ore、L356–373、L385+ 逐材料 crushed 链挂监听）。
- `gregtech/loaders/c/Loader_Recipes_Ores.java` 全文（L43–105 静态行、L108–221 Bath/循环、L223–279 Sifting、L334–336 Smelter、L355–370 同位素 Centrifuge、L383–483 逐材料 Sluice/Bath/MagneticSeparator/Centrifuge/Sifting/SteamCracking 循环）。

## 行为保留

- 4 条 Crusher 配方 ratios/duration/EUt/chance 逐字锁定并通过 `OreProcessingRecipeChainTest` 断言（Fe 无 crushed 目标 → 直落 dust 的回退语义保留）。
- 能量经 `RecipeEnergyBinding` 联表（Crusher 接受 KU/RU；16 KU/t 校验通过）。
- 输出 chance 语义按旧版万分比（10000‱=恒定；模型 UNSET=0 同样恒定，L756–767）。
- 生成管线确定性：generate/verify 两次独立 Gradle 调用零 diff；测试内两次 generate 全等。

## 测试清单与结果

- 新增 `OreProcessingRecipeChainTest`（core，4 用例）：逐材料 ratio/duration/power、恒定 chance 语义、能量联表、恰好 4 条集合。
- `ReviewedContentGeneratorTest` 更新/新增（migration-tools，共 4 用例）：真实双批目录确定性 + manifest batchCount=2/recipeBatchIds；新用例 `processingRecipeBatchCarriesLockedRecipesAndProvenance`（临时仓双批 generate 两次全等、recipeBatchIds、crusher/copper_ore 生成、缺 provenance 拒绝）。
- 验证命令：`:migration-tools:generateReviewedContent` →（build 内 `verifyReviewedContent` 零 diff）；`:migration-tools:generateSemanticCoverage` → `:migration-tools:verifySemanticCoverage`（两次独立调用，均 SUCCESSFUL）；`gradle test build --console=plain --no-daemon` → **BUILD SUCCESSFUL**（migration-tools 23 用例、core/neoforge 全部既有用例无回归）。

## 提交

`650aa4f`（main）— 18 files changed, 5,699 insertions(+), 362 deletions(-)。HANDOFF.md 的未提交改动系父会话既有内容，未纳入。

## 自审

1. **"完整 ore→crushed→dust 链"未在数据面扩展**：这是本批最重要的判断——不是偷懒而是简报第 5 条（R1 不迁）与第 2 条（4 条覆盖）共同决定的边界；所有静态剩余条目的阻塞原因已逐条机器可读化（007）。若审查认为应把某些 unresolved-but-concrete 条目（如 L193–211 Bath Pyrotheum 行）以人工展开方式迁入，需要先落形态（chunkGt）与流体（Pyrotheum），属后续批。
2. **007 由脚本起草、人工复核抽样**：296 条决策由确定性脚本（`.tmp/gen-007.ps1`，未提交）对 catalog+inventory 分类生成，分类规则（dynamic>form>material>item 优先级）记录于 D079；抽查 3 类样本一致。若需完全人工可再逐条复核。
3. `batch-001-metals.json` 的 recipes 移空是历史审核数据的编辑（非生成物），manifest batchIds 因此变为两个——这是预期结果而非回归。
4. `docs/PLANS/`、`.superpowers/`、`.tmp/` 为既有未跟踪目录，未动。

---

# 修复报告 — 审查 Important-1 & Minor-1（基线 `650aa4f`）

审查报告：`task-3-review.md`。修复 `resolutions/007` 中 29 条静态 Bath Pyrotheum 行（`Loader_Recipes_Ores.java` L193–221）的误分类，并把分类脚本入库。

## 修复 1（Important-1）：L193–221 误标 dynamic-handler → 新类别 form-fluid-item-pending

- 根因：原脚本的 dynamic 检测把局部别名 `tStack`/`tPyrotheum`（L191–192 一次性赋值自具体 `OP.chunkGt`/`MT.Pyrotheum.liquid` 表达式）当作运行时变量，模板 evidence「expands per material at runtime」与原文不符。
- 修正：分类脚本将 `tStack`/`tPyrotheum` 移出动态变量表；这 29 条直线静态行走正常阻塞链并命中新组合类别 `T127F-C/form-fluid-item-pending`，evidence 逐条写明真实阻塞——输出形态 `chunkGt` 缺失 + 流体 Pyrotheum 无 core 绑定（批 D）+ `IL.TE_Slag_Rich.get(1, IL.IE_Slag.get(1))` 跨 mod 物品符号，并显式声明「NOT runtime-generated」。
- 统计变化：dynamic-handler 100→**71**、新增 form-fluid-item-pending **29**；其余四类不变（form 95 / material 69 / item 30 / fake 1 / carried 1，总计 296 不变）。
- 一致性更新：D079（计数 + Correction 段，澄清并取代原报告自审 1 中与账本矛盾的表述）、`docs/LEGACY_MAPPING.md`（矿石域行计数）、`docs/PARITY_MATRIX.md`（ Ore-processing 行计数）、007 头部新增 `correctionNote` 与 `generatedBy`。
- 语义覆盖账本重生成：recipes 类目仍为 PARTIALLY_MIGRATED 296 / UNREVIEWED 2873（仅决策标签变化，总数不变）。

## 修复 2（Minor-1）：分类脚本入库

- 新增 `tools/migration/scripts/generate-ore-processing-resolutions.ps1`（含分类优先级注释：dynamic > form+fluid+item > form > material > item），007 由其确定性生成；实测幂等（两次运行 SHA-256 相同），007 头部 `generatedBy` 指向该脚本。

## 覆盖测试（新增 `OreProcessingResolutionLedgerTest`，3 用例）

1. `staticPyrotheumRowsAreFormFluidItemPendingNotDynamic` — L193–221 全部 29 条 decision=`form-fluid-item-pending`，evidence 必含 chunkGt/Pyrotheum/TE_Slag_Rich/NOT runtime-generated；区间外无同类裸条目。
2. `decisionSummaryMatchesEntryCounts` — 汇总与逐条计数全等，总数 296，六类精确计数（71/29/95/69/30/1/1）。
3. `ledgerRecordsTheCorrectionAndItsGenerator` — `generatedBy` 与 `correctionNote`（dynamic-handler 100 -> 71）在档。

## 验证

- 两次独立 Gradle 调用：`:migration-tools:generateSemanticCoverage` → `:migration-tools:verifySemanticCoverage` 均 BUILD SUCCESSFUL（零 diff）。
- `gradle test build --console=plain --no-daemon` → **BUILD SUCCESSFUL**（migration-tools 26 用例全绿 = 原 23 + 新 3；core/neoforge 无回归）。
- 007 重生成 diff 审核确认仅触及 29 条 + 头部 + decisionSummary，无其他条目漂移。

## 提交

`c2841dc`（main）— 7 files changed：007 修正、脚本入库、新测试、D079/LEGACY_MAPPING/PARITY_MATRIX 计数与 Correction、semantic-coverage-ledger 重生成。

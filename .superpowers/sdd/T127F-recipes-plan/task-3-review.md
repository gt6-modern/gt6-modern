# Task 3（批 C）审查结论 — 矿石处理链审核批

审查者：独立任务审查者（T127F 批 C）。基线 8866a14 → 650aa4f。
输入：task-3-brief.md、task-3-report.md、task-3-review-package.txt；独立抽读 `legacy-reference/.../Loader_Recipes_Ores.java`（全文 486 行）、`Loader_OreProcessing.java`（全文 557 行）、`gregapi/data/RM.java` L954–1024、`migration/reviewed/batch-001/002*.json`、`migration/resolutions/007-*.json`（抽样 + 计数）、`migration/generated/recipe-catalog.json`（条目定位）、core 目录源码（StarterMaterials/StarterMaterialForms/GeneratedReviewedProcessingRecipes）。

## 特别核实：实现者核心疑虑的独立验证

**独立结论：实现者的判断成立——两文件中确实没有任何一条静态 addRecipe 条目能被当前 25 材料 × 7 形态目录完整表达；实现者没有漏看可迁条目。但 007 仲裁表对其中一组静态行的分类标签有误（见 B-Important-1）。**

目录核实：材料 = 5 starter（iron/copper/gold/tin/bronze，`StarterMaterials.java`）+ 20 bulk（`batch-001-metals.json`）= 25；形态 = ore/crushed/dust/small_dust/tiny_dust/ingot/nugget（`StarterMaterialForms.java`）= 7。与简报一致。

对 `Loader_Recipes_Ores.java` 全部静态候选行的逐类核查（最接近目录表达的候选全部落空）：

| 旧版行 | 内容 | 为何不能表达（独立核实） | 007 分类 |
|---|---|---|---|
| L51–54 | MagneticSeparator SluiceSand→Stone/Fe/Nd/Ni/Co/Mn | 输出材料 Fe/Nd/Ni/Co/Mn **全部在 25 材料目录内**，但输入材料 SluiceSand 不在目录 | material-pending ✓ |
| L82–85 | 熔岩 Centrifuge→nugget Cu/Sn/Pb/Au/Ag | 输出多数在目录，但输入是流体 FL.Lava（批 D）且输出含 Basalt（目录外） | material-pending ✓ |
| L161–171 | 静态 Bath Au/Cu/Sn/Sn-矿 (Aqua Regia) | 材料、数值全部具体，但形态 crushedPurified/crushedCentrifuged(±Tiny) 不在 7 形态目录 + 流体 | form-pending ✓（evidence 准确） |
| L193–221 | 静态 Bath crushed+Pyrotheum→chunkGt×5+slag | 材料（Au/Ni/Co/Pb/Sn/Cu/Pt/Ir/Os/Cr/Mn/Mo/Nd/Ag/Bi/Zn/Pd…多在目录）与形态 crushed 均在目录，但输出形态 chunkGt、流体 Pyrotheum、`IL.TE_Slag_Rich` 物品均缺 | **dynamic-handler ✗（误标，见 Important-1）** |
| L312–331 | 砂岩 Sifting/Magnetic/Centrifuge→nugget/dust | 输入 `ST.make(BlocksGT.Sands,…)` 具体方块物品 + 输出 Deepslate/RedSand 材料缺 | item-symbol/material-pending ✓ |
| L361–380 | 同位素 Centrifuge（含 **Li，Li 在 25 材料目录内**） | dustTiny 输出在目录，但输入形态 crushedCentrifuged(±Tiny) 缺 | form-pending ✓（evidence 准确点名形态） |
| L43–105 其余、L284–309、L334–358 | DarkAsh/Sluice/Biotite/RareEarth/Monazite/gem 族等 | 输入输出材料或形态在目录外 | material/form-pending ✓ |
| L108–158、L174–188、L385–484 | Bath/Sluice/Amber/MATERIAL_ARRAY 大循环 | 真动态（循环变量 tMat/aMat） | dynamic-handler ✓ |

`Loader_OreProcessing.java` 全文核实：整个类除 L194 一条 `CR.shaped`（木螺栓，bolt/Wood 形态均不在目录）外全部是 listener 注册（`OreProcessing_Maceration`/`Ore`/`GlassTube`/`PlantSqueezing`/`Decomposition`/`Shapeless`/`CraftFrom`），配方体全部在 `onOreRegistration` 回调内运行时展开（R1）。关键的 crushed→dust 腿（L128 `crushed.addListener(new OreProcessing_Maceration(dust, 1, …))`）经实读 `RM.java` L977–1018 确认：`pulverizing` 只注册 IC2 macerator / TE pulverizer/sawmill / Railcraft rockCrusher 镜像，**不落任何 GT RecipeMap**——实现者"pin 基线只镜像跨 mod"的说法属实。oreByproduct 相关：L338 `RM.ByProductList.addFakeRecipe` 为 NEI 假配方且在监听器内，不迁（R2）正确。

因此：完整 ore→crushed→dust 链在旧版确实由 `RecipeMapHandlerCrushing`/`RecipeMapHandlerPrefixShredding`/`IOreDictListenerEvent` 动态展开，静态层面无可用目录内条目；本批以 4 条 T120 手工展开的 Crusher 配方为迁移面、其余 295 调用点全部仲裁延后，是符合简报第 2/5 条的正确边界。T127F 后续策略应据此走「形态批 → 材料批 → 流体批 → R1 规则 DSL」解锁路径。

## A. 规格合规性：✅（8 项中 7 项干净通过，1 项附条件通过）

1. **resolutions/ + reviewed/ 批次文件** ✅ — `migration/resolutions/007-t127f-ore-processing-recipes.json`（T128 ledger schema，APPROVED_FOR_COVERAGE，296 条目计数与 decisionSummary 1+100+1+95+30+69=296 吻合）+ `migration/reviewed/batch-002-ore-processing.json`（kind processing-recipes，每条 legacyProvenance，生成器强制四键且 legacyFile 必须以 `legacy-reference/` 开头、缺 provenance 拒绝——有测试覆盖）。
2. **矿石链范围 + 4 条 Crusher 语义不变** ✅ — 4 条配方（Cu/Sn 1 ore→2 crushed @128t、Au @384t、Fe 1 ore→2 dust @384t、16 KU/t）值锁定，`OreProcessingRecipeChainTest` 逐条断言；`GeneratedReviewedProcessingRecipes.java` 与 4 个 Crusher datagen JSON 均**不在提交 650aa4f 的变更列表中**（字节零 diff 由 git 佐证）。
3. **reviewed batch → core 生成代码 → neoforge datagen 管线复用** ✅ — `ReviewedContentGenerator` 扩展双 kind（materials / processing-recipes），manifest 增 `recipeBatchIds`；`ReviewedContentGeneratorTest.processingRecipeBatchCarriesLockedRecipesAndProvenance` 验证双批目录确定性、crusher/copper_ore 生成与 provenance 拒绝路径。
4. **RecipeEnergyBinding + chance 万分比** ✅ — 测试断言 16 unitsPerTick 且 `RecipeEnergyBinding.isEnergyTypeAccepted` 对每条通过；输出 chance 全部 `FULL_CHANCE`（10000‱ = 旧版恒定语义，对应 `RecipeMapHandlerCrushing` L78–137 副产品 10000‱）。
5. **动态 Handler 不迁 + 缺口清单** ✅（附条件）— 295 个调用点全部 PARTIALLY_MIGRATED 仲裁、六类机器可读决策；但其中 29 条静态行（L193–221）被误标为 dynamic-handler（见 B-Important-1），缺口分类账本的准确性需在下批修正。不迁任何动态条目本身执行到位。
6. **可追溯 catalog id → 旧文件:行号** ✅ — 007 每条 sourceEntryKey 内嵌文件与行号、evidence 复述 `文件:行号`；batch-002 每条带 legacyFile/legacyLines/registrationSite。抽核 L161/L193/L200/L363/L364/L82/L51/L247/L290/L322/L338 等条目行号与旧版原文一致。
7. **测试：core 级链测试 + 生成器确定性** ✅（注）— 新增 `OreProcessingRecipeChainTest` 4 用例锁现存全部 4 条（iron 无 crushed 直落 dust 的回退语义有断言）；确定性由测试内两次 generate 全等 + 报告称 generate/verify 两次独立 Gradle 调用零 diff。注：简报字面要求的「ore→crushed→dust 整链」中 crushed→dust 腿在旧版属动态展开，随 R1 政策延后，测试只能覆盖现存数据面——这是简报第 2/5 条共同决定的固有限制，非实现缺陷，但后续批需补齐。
8. **文档更新** ✅ — `docs/LEGACY_MAPPING.md` 增两行（两 loader + handler 族分类）、`docs/PARITY_MATRIX.md` 增「Ore-processing recipe migration / CORE_MODEL」行、`docs/DECISIONS.md` 增 D079（含分类规则记录）。

边界约束复核：本批未触碰化学/食物/vanilla 域 ✅；core 仅新增测试文件，import 全部为 core/JUnit，无 Minecraft/NeoForge ✅。

## B. 代码质量：通过（无 Critical；1 Important、3 Minor、1 ⚠️）

- **Important-1（007 仲裁表分类失真，29 条）**：`Loader_Recipes_Ores.java` L193–221 是直线静态调用（具体 `MT.*` 材料 + `OP.crushed` 目录内形态），unresolved 仅仅因为局部变量 `tStack`/`tPyrotheum`；007 因脚本「dynamic > form > material > item」优先级将其归入 `T127F-C/dynamic-handler`，evidence 文本「expands per material at runtime (listener/loop variables)」与旧版原文不符（如 L200 `OP.crushed.mat(MT.Pt, 1)` 完全具体）。真实阻塞是形态 chunkGt + 流体 Pyrotheum + `IL.TE_Slag_Rich/IE_Slag` 物品。这与实现者报告自审 1 的表述（把 L193–211 描述为需先落形态/流体的 unresolved-but-concrete 条目）自相矛盾。**不迁的决策本身不受影响**（任何分类下本批都不能迁），但 dynamic-handler=100 / form-pending=95 的统计失真，且 R1 规则 DSL 批若按此账本估算工作面会把 29 条静态行误当 Handler 展开处理。建议下批修正这 29 条的 decision 与 evidence（并同步 decisionSummary 与 D079 计数）。
- **Minor-1**：007 由未提交的 `.tmp/gen-007.ps1` 脚本起草、仅抽样复核，且 evidence 为模板文本（Important-1 正是模板文本掩盖了事实差异）。建议把分类脚本入库或对六类各做全量人工核对后再进入 R1 批。
- **Minor-2**：`ReviewedContentGenerator.combine()` 取 `first.kind()` 作为组合批 kind；当 materials 批与 processing-recipes 批并存时组合对象的 kind 语义未定义（当前两批场景无实际影响，validate 在 per-batch 阶段完成）。可在下一批扩展时收紧。
- **Minor-3**：batch-002 iron 条目 `legacyLines:"78-81"` 与其余三条 `"78-137"` 粒度不一致（无害，reviewBasis 已说明回退语义）。
- **⚠️ 未独立复跑**：审查环境未执行 Gradle（`test build` 全绿、generate/verify 两次零 diff 均引自实现者报告）；已用替代证据交叉验证——生成文件不在提交 diff 中（字节零 diff 的 git 佐证）、`GeneratedReviewedProcessingRecipes.java` 中 128/384/384/128 与测试断言一致、manifest/ledger 计数自洽。

## 总结

- **A 规格合规性：✅**（第 5 项附条件：缺口清单存在但 29/296 条分类标签需修正）。
- **B 代码质量：通过**（Important-1 建议在下一批次开头修正 007 的 L193–221 分类与计数，不阻塞本批合入）。
- **对 T127F 后续策略的裁决性意见**：实现者「无目录内可表达静态条目、主链为 R1 动态展开」的核心判断经独立逐行核查**成立**；后续按「形态批（crushedPurified/crushedCentrifuged/chunkGt/gem/rockGt/blockDust）→ 材料批（SluiceSand/Stone/Basalt/RareEarth/Monazite/Biotite…）→ 流体批（D）→ R1 规则 DSL（含 mOreMultiplier/mToolQuality 入库）」的解锁顺序推进是有证据支撑的路线。

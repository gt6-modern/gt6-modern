# T127F 批 D（化学与流体域配方批）审查 — task-4-review

- 审查对象：提交 `ae4053d`（基线 c2841dc，43 files / +9,599 −463）
- 输入：`task-4-brief.md`、`task-4-report.md`、`task-4-review-package.txt`
- 审查方法：独立抽查 legacy 原文（`Loader_Recipes_Chem.java` / `Loader_Recipes_Alloys.java` / `Recipe.java` L735–771）、`migration/resolutions/008-*.json`、`migration/reviewed/batch-003-chem-fluids.json`、core 生成代码与全部新增测试；对 chance 行做全域独立扫描（`new long[]`/`Chances` 全匹配 + Alloys/Decomp 零命中确认）。

---

## A. 规格合规性：✅（有条件通过；第 3 条字面未满足，经独立核查裁定为正当豁免）

| # | 简报需求 | 结论 | 证据 |
|---|---|---|---|
| 1 | 只迁化学/流体域静态条目，不碰矿石域/vanilla/形变/动态 Handler | ✅ | diff 仅触及 Chem/Alloys/Decomp 三文件条目；批 C 矿石域产物未被改动；`fluid-not-in-catalog`（7 条 vanilla 水族/交叉流体）与 `circuit-selector-pending`（21 条 `ST.tag`）全部留痕不迁，无占位映射。 |
| 2 | reviewed batch → 生成器扩展 → neoforge datagen JSON | ✅ | `batch-003-chem-fluids.json`（kind `fluid-processing-recipes`，18 条）→ `ReviewedContentGenerator` 第三 batch kind（禁 materials/forms/item-recipes、map 白名单 19 个、provenance 四键强制、非 `gt6modern:` 流体 id 拒绝）→ `GeneratedReviewedFluidProcessingRecipes.java`（core，纯 `FluidProcessingRecipe`）→ 19 个 datagen JSON（含 starter Bronze）。 |
| 3 | chance outputs 实战：至少一批非 100% 万分比条目 | ❌ 字面未满足 → **裁定豁免**（见疑虑 1） | 本批迁移面 0 条非 100% chance。独立核查确认：域内全部 chance 承载行（Autoclave L274–285 ×12、DistillationTower L350–351、L352–360 ×9、CryoDistillationTower L363–365 ×3、Roasting L446–459 ×14）均被目录外材料/形态/流体或不可静态解析的动态参数阻塞，当前目录下确无可表达的 chance 条目。按简报自身边界（「目录不满足的条目仲裁留痕不迁」「宁少勿凑数」）此为简报内部冲突，豁免成立；chance 值模型仅剩批 A/C 单测覆盖，真实非 100% 迁移必须作为 D2/物品面批次的硬性前置目标跟踪。 |
| 4 | 流体输入/输出实战：`MT.X.liquid/gas` 与 `FL.make` 两类来源 | ✅ | `FL.make`/`FL.<const>.make`：Smelter 退火（Alloys L34–35）、Drying（L526–528）、SteamCracking（L368–369）；`MT.X.liquid/gas/fluid`：Mixer 化学 9 条（L151/155–158/266–268）+ Centrifuge 同位素（L471/476/477）。39 条逐表达式 fluidBinding 表在 batch-003。抽查逐字核对全部一致（见 B 节抽查清单）。 |
| 5 | 每条配方 provenance：catalog id → 旧文件:行号 | ✅ | 18/18 条带 `sourceEntryKey`（catalog id）+ 四键 `legacyProvenance`（legacyFile/legacyLines/registrationSite/reviewBasis）；抽查 Alloys L34/L35、Chem L151/155/156/157/158、L471/476/477、L526–528 与 legacy 原文行号、数值逐项吻合。生成器对缺 provenance 拒绝生成（有测试）。 |
| 6 | 测试：core 配方断言 + 生成器确定性 | ✅ | `ChemFluidRecipeBatchTest`（18/19 计数、catalog 全量流体校验、electricity 16/64、逐量断言含 U2/U200/U100、硝基燃料不平衡保留、同位素级联、联合索引确定性）；`ReviewedContentGeneratorTest` 双次 generate 全等 + 三批 manifest；`ChemFluidsResolutionLedgerTest` 锁 415/八类计数。chance 断言缺失与第 3 条联动（无迁移面对象）。 |
| 7 | 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS | ✅ | D080（决策+有意差异）、LEGACY_MAPPING 新增 Chem 域行、PARITY_MATRIX 两行更新。 |

**选择范围**：18 条低于简报「目标 30–80」下限，但 008 脚本的兜底类 `migratable-not-yet-selected` 为 0（独立抽查 L154 NO+Oxygen→NO2 确因 `NO.gas` 无 T127C 绑定而阻塞），即当前目录下可表达条目已全部迁入，符合「宁少勿凑数」。

### 特别裁量 1：非 100% chance 行是否全部阻塞于目录外 — **实质成立，枚举不完整**

独立扫描（`new long[]` 字面量 + `tChances` 变量 + Alloys/Decomp 零命中）结果：域内 chance 承载行共 **5 组 38 行**，而非实现者声称的 3 组：

1. Autoclave L274–285（10000/5000/5000 ×12）— 阻塞：Bauxite/KOH/NaOH/KAlO2/NaAlO2/TiO2 材料 + `crushedCentrifugedTiny` 形态 ✓（实现者已列）。
2. DistillationTower L350–351（500×3）— 阻塞：`FL.Reikanol` 无目录绑定 ✓（实现者已列；注：该二行 item 输出为 `ZL_IS`，chance 数组实为死参数，属流体例行）。
3. **DistillationTower L352–360（5000/4000/3000/2000/1000 ×3，共 9 行）— 实现者未列**。008 中判为 `dynamic-handler`（catalog unresolvedReason=dynamic-argument，源于 `FL.lube(50)` 方法族调用），且物品输出 WaxParaffin/Asphalt/PetCoke 材料目录外。阻塞成立，但阻塞原因是动态参数/物品输出，不是实现者所述的「三组」枚举。
4. CryoDistillationTower L363–365（9000/7000/6000）— 阻塞：Ice/Ash dustTiny 物品输出材料目录外 ✓（实现者已列）。
5. **Roasting L446–459（`tChances`={8000,8000,8000} ×14 行）— 实现者未列**。008 中判为 `dynamic-handler`（L446 loop-context、其余 `FL.make(tAir,…)` 动态参数），且 OREMATS 输入材料目录外。阻塞成立，同样不在实现者枚举内。

**结论**：没有发现任何实现者漏看的、目录内可表达的非 100% chance 条目——「全部阻塞」这一实质判断经独立验证成立，第 3 条的豁免因此有效。但报告自审 1 与 D080 中「本域仅有的三组非 100% chance 行」的枚举**事实性错误**（漏 2 组 23 行），且 D080「every chance-bearing chemistry call site needs materials/forms outside the current catalogs」的表述对 L352–360/L446–459 不准确（它们首先阻塞于动态参数）。属记录准确性缺陷（见 B-Important-1），不影响迁移正确性。

### 特别裁量 2：18 条全走 D029 纯流体模型、批 A `generalized` 流体分量未实战 — **裁定为可接受的架构选择，非本批规格违约；但构成需显式移交的跟踪缺口**

- 简报第 4 条字面只要求「两类流体来源的解析」落地，未指定承载模型；D029 `FluidProcessingRecipe` 是已投产的纯流体模型（完整 datapack/ reload/专服管线），18 条全是纯流体行，语义精确匹配，避免物品/流体双管线重复，选择合理且已在 D080 记录。
- 简报序言「检验批 A 值模型的流体/chance 实战」的实际结果：**两项均未通过真实生产数据检验**——chance 0 条（豁免见上）、`ProcessingRecipe.generalized` 的 `fluidInputs` 分量 0 条，后者仍只有既有单测覆盖。这不构成本批违约（受目录约束无混合行可迁），但批 D 名义上的验收目的落空一半以上；必须作为硬性要求写入 D2/物品面批次的简报（首条混合物品+流体行走 generalized、首条真实非 100% chance 行落地），不得再顺延。

---

## B. 代码质量：通过（附 2 项 Important，建议 review-fix 提交修正，参照批 C 先例）

### 数值抽查（全部通过）

| 配方 | legacy | 生成值 | 核对 |
|---|---|---|---|
| mixer/glyceryl | L151：14U/15U/21U → 20U+6U SO2，800t，EUt16 | 14000/15000/21000 → 20000+6000，800t，16 | ✓ |
| mixer/hydrogen_fluoride | L155：U+U → 2U，32t | 1000+1000 → 2000，32 | ✓ |
| mixer/hydrosulfuric_acid | L156：U + S.liquid(U2) → H2S(U2*3)，24t | 1000+500 → 1500，24 | ✓ |
| mixer/nitric_acid、disulfuric_acid | L157/L158：6U+4U→10U、4U+7U→11U，160/176t | 6000+4000→10000、4000+7000→11000 | ✓ |
| mixer/nitro_fuel | L266：2*U5+U10→U2，16t（旧版不平衡） | 400+100→200 | ✓ |
| mixer/aqua_regia | L267：5U HNO3 + 8U HCl → 13U，64t | 5000+8000→13000 | ✓ |
| mixer/helium_neon | L268：U200+U200→U100，16t | 5+5→10 | ✓ |
| smelter ×2 | Alloys L34/L35：1mB→1mB，16t，EUt16 | 逐字 | ✓ |
| steam_cracking ×2 | L368/L369：1000+100 → 2/27/42/19 与 5/9/78/3，64t，EUt16 | 逐字 | ✓ |
| centrifuge ×3 | L471：50000→U10/U100/U1000；L476/L477 级联，EUt64 | 100/10/1；1000→100/10；1000→100 | ✓ |
| drying ×3 | L526/527/528：10→8、10→8、25→20，16t | 逐字 | ✓ |

`Recipe.java` L741–771 独立复核：`mChances` 逐 item 输出 Bernoulli（`nextInt(tMax) < tChance`），流体输出 `getFluidOutputs`（L735–739）无 chance——「chance 仅物品输出」的读法正确，纯流体行走 D029 无 chance 语义损失成立。

### 发现

**Critical**：无。

**Important-1（记录准确性，须修正）**：报告自审 1 与 D080 声称「本域仅有的非 100% chance 行」为三组（Autoclave/DistillationTower L350–351/Cryo），遗漏 DistillationTower L352–360（9 行，5000/4000/3000/2000/1000）与 Roasting L446–459（14 行，tChances 8000）两组共 23 行。两组在 008 中均已仲裁（dynamic-handler），迁移面无错漏，但决策记录的枚举与「needs materials/forms outside the current catalogs」表述与源码不符。建议在 D080 追加勘误段（比照批 C 对 task-3 Important-1 的 correction 先例），并在报告自审 1 修正。依据：`Loader_Recipes_Chem.java` L352–360/L443–459 vs `task-4-report.md` L75、`docs/DECISIONS.md` D080。

**Important-2（测试死代码，须修正）**：`ChemFluidsResolutionLedgerTest.vanillaWaterFamilyRowsAreFluidPendingNotMigratable` 第三段守卫检查 `entry.get("sourceEntryKey").contains("migratable-not-yet-selected")`——该字符串只会出现在 `decision` 字段，永远不会出现在 sourceEntryKey 中，因此「No unselected-migratable entry may remain」守卫是不可触发的死代码，提供了虚假保障（若未来脚本把可表达条目漏选，此测试仍绿）。应改为检查 `entry.get("decision")`。依据：`tools/migration/src/test/java/.../ChemFluidsResolutionLedgerTest.java` L110–117（review-package 行 1640–1647）。

**Minor-1（仲裁分类精度）**：L350/L351 的 evidence 把 `Glycerol` 列为 material-pending 阻塞项，但 `gt6modern:glycerol` 在 T127C 有流体绑定（batch-003 自身 mixer/glyceryl 即在用），该二行为纯流体行，唯一真实阻塞是 `FL.Reikanol`；更准确的分类是 `fluid-not-in-catalog-pending`。根因是脚本 blockMats 检查先于流体绑定检查且不区分行内是否消费物品面。延留决策本身正确，仅 evidence 文本失真。同类问题：脚本对 `MT.X.state` 流体绑定与材料身份的优先级在 fluid-only 行上应让位于流体绑定。

**Minor-2（性能）**：`CompleteFluidCatalog.loadDefault()` 已改单例（holder 惰性初始化，正确），但 `registry()` 每次 decode 调用都重建 681 条 DomainRegistry（`FluidProcessingRecipeJson.decode` 每配方一次）。19 条 reload 成本可忽略，规模增长后应缓存 registry 视图。

**Minor-3（测试断言强度）**：`energyIsElectricityAtTheLockedLegacyRates` 断言 EUt ∈ {16,64} 是对当前数据集的归纳而非逐行锁定（若新增 32 EUt 行会误报）。逐量测试已覆盖关键行，可接受。

**⚠️ 无法独立核实项**：
- 「生成与验证分开两次 Gradle 调用零 diff」「两次 runData 零写」「008 脚本幂等（两次 SHA-256 相同）」——本审查未重跑 Gradle；以报告记录 + `ReviewedContentGeneratorTest` 的 JVM 内双次 generate 全等断言 + 生成代码与 batch JSON/legacy 原文三方逐值核对（本审查独立完成，全等）作为间接证据，可信度高。
- 专服 GameTest / `qa/run-acceptance.sh` 19 条断言未在本机执行（实现者已声明随下次验收一并跑），风险低（单测+datagen 解码测试已覆盖同一断言路径）。

### 结构与边界核查

- core 新增/改动文件（`GeneratedReviewedFluidProcessingRecipes`、`CompleteFluidCatalog`、`StarterFluidProcessingRecipes`、两个测试）无任何 `net.minecraft.*`/`net.neoforged.*` import ✓。
- 生成器 fail-closed 校验完整：provenance 缺失/非 `gt6modern:` 流体/重复流体身份/非正数量/越界 map/非 electricity 均拒绝，且均有测试 ✓。
- 008 计数 18+194+17+153+1+21+4+7=415 与 inventory 域键数吻合；ledger 测试锁死 ✓。
- `GeneratedReviewedFluidProcessingRecipes` 排序（modernId）确定性、`List.of` 不可变、无副作用 ✓。

### 总体判定

**规格合规性：✅（第 3 条字面未满足，经独立核查裁定为目录约束下的正当豁免；两项特别裁量分别裁定为「实质成立、枚举须修正」与「非违约、缺口须显式移交 D2」）。代码质量：通过**，条件是 Important-1（D080/报告枚举勘误）与 Important-2（死代码守卫修正）在 review-fix 提交中落地，并确保 D2/物品面批次简报硬性包含：≥1 条真实非 100% chance 条目迁移、≥1 条混合物品+流体行走批 A `generalized` 路径。

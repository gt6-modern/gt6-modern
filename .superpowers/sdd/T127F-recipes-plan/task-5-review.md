# T127F 批 D2（task-5）审查 — 形态/材料/流体目录扩展批 + 解锁迁移

审查基线：`7a7a21d → bb321df`（`128b300` 目录扩展 + `bb321df` 解锁迁移）。审查方式：需求简报 + 实现者报告 + 审查包全文（3397 行）逐行阅读，并对 legacy 原文（Loader_Recipes_Chem.java / Recipe.java / RM.java / OP.java / MT.java / OreDictMaterial.java）、`migration/reviewed/batch-004-autoclave-bauxite.json`、core 生成代码、resolutions/007/008、贴图 SHA-256 与关键测试做了独立抽查与实际运行（`:core:test --rerun-tasks` 对 `AutoclaveGeneralizedRecipeBatchTest`、`ChemistryMaterialsTest` 强制重跑 BUILD SUCCESSFUL）。

---

## A. 规格合规性

### 需求 1：小而连贯的目录扩展（form > material > fluid，每项 T120/legacy provenance）— ✅

- **形态**：4 个 processed-ore 形态（crushed_purified/crushed_purified_tiny/crushed_centrifuged/crushed_centrifuged_tiny）。已独立核对 legacy `OP.java` L137–140：`setMaterialStats(10*U8 / 10*U72 / 11*U8 / 11*U72)` 与命名 "Purified/Tiny Purified/Refined/Tiny Refined" 逐字一致；core `MaterialAmount.ofWholeFraction(10,8 / 10,72 / 11,8 / 11,72)` 精确对应。
- **材料**：`ChemistryMaterials` 7 项。已独立核对 `MT.java` L1086/1131/1140/1149/1157/3748/3749：legacySymbol 身份（TiO2 9192 / NaOH 8268 / NaAlO2 8012 / KOH 8015 / KAlO2 8023 / Ilmenite 9120 / Bauxite 9105）、RGBA 工厂参数（如 rutile 110,80,120；KOH 250,220,220；bauxite 200,100,0）、`uumMcfg`/`setMcfg` 组分比（bauxite = TiO2 1 + Ilmenite 2 + Al2O3 2 等）全部逐字。热学语义核对：`OreDictMaterial.java` L906–913 单参 `heat(x)` → 沸点 2x（bauxite 2800→5600、KAlO2/NaAlO2 1920→3840 ✓）；Ilmenite 无 heat() 调用 → 默认 1000/3000 ✓；rutile `heat(Ti.mMeltingPoint+100, Ti.mBoilingPoint)`，Ti 在 MT.java L410 为 1941/3560 → 2041/3560 ✓。
- **流体**：Pyrotheum/Lava 显式映射未做，但理由成立且已记录（pyrotheum 本就在 T127C 目录，其消费行卡在 chunkGt 形态 + IL.TE_Slag_Rich 物品，扩展映射不解锁任何条目；「宁少勿凑数」）。属简报优先级列表内的合理裁量，非违规。
- 扩展走既有 starter/bulk 注册模式（`StarterMaterialForms.createRegistry` / `StarterMaterials.createRegistry` 25→32），未见第三种注册路径。

### 需求 2：目录扩展后重跑 007/008、解锁条目重新分类、batch-004 reviewed 迁移 — ✅

- 两个脚本 diff 已入审查包：`generate-chem-fluids-resolutions.ps1` 增量正确（batch-004 key 映射、7 个新材料符号、4 个新形态 token 从 pendingFormTokens 移入 coreForms）；`generate-ore-processing-resolutions.ps1` 同步 coreForms；各带 correctionNote 追加 D2 段。幂等双跑由报告声明（SHA-256 相同），账本测试锁定了新计数（007: form 95→43 / material 69→121；008: material 128→121 / form 17→5 / circuit 32→38 / item-input 5→6 / migrated-generalized 12，总数 415 与逐决策计数一致——`ChemFluidsResolutionLedgerTest`、`OreProcessingResolutionLedgerTest` 均断言 summary 与 entries 双向一致）。
- batch-004 值锁定已抽查：`migration/reviewed/batch-004-autoclave-bauxite.json` kind=`generalized-recipes`、12 条、`APPROVED_FOR_GENERATION`，首条 chances `{10000,5000,5000}`、EUt 0、duration 1500、四键 provenance（reviewBasis 含 300+750=1050 求值注记 / legacyFile / legacyLines 274 / registrationSite RM.Autoclave）齐全。
- core 断言（`AutoclaveGeneralizedRecipeBatchTest` 6 用例 + `GeneratedReviewedGeneralizedRecipes` 12 条）与 datagen（12 个 `processing_recipes/autoclave/*.json` 实际存在于 `neoforge/src/generated`）均已核实。

### 需求 3：仍不迁条目保持仲裁留痕 — ✅

008 `migratable 0` 由测试锁死（`migratable-not-yet-selected` 必须为 0）；解锁重分类后的所有条目均落在带 evidence 的既有决策桶，无静默丢弃。

### 需求 4：测试（目录扩展单测 + 新配方断言含 chance 混合语义 + 生成器确定性）— ✅

`ChemistryMaterialsTest`（6 用例，逐项 T120 锁定）、`MaterialFormModelTest`（11 形态 + 4 组精确材料量 + BRONZE 拒绝）、`StarterMaterialsTest`（32）、`AutoclaveGeneralizedRecipeBatchTest`（12 条集合、逐条 chance/能量/绑定、单行逐字、倍量档、RecipeIndex 流体不足 47999 mB / 缺第二输入拒绝）、`RecipeEnergyBindingTest`（零速率旁路 + TU-only Autoclave 正速率 EU 拒绝）、`ProcessingRecipeTest`/`FluidProcessingRecipeTest`（0 合法 / -1 拒绝）、`ReviewedContentGeneratorTest`（batch-004 确定性、chance 10001 拒绝、缺 provenance 拒绝）、`ProcessingRecipeSerializationTest`（generalized 往返 + 10001 拒绝）。本审查实际强制重跑 core 关键两组测试通过。

### 需求 5：文档更新 — ✅

DECISIONS（D081/D082 完整：context/decision/legacy/intentional/tests）、LEGACY_MAPPING（两行 Ore/Chem 域更新含新计数）、PARITY_MATRIX（两行迁移状态更新）、ASSET_PROVENANCE（24 张 CC0 贴图新行，源 revision 正确）。

### 硬性要求 1：≥1 条真实非 100% chance 条目（万分比）— ✅

12 条全部携带 `{10000, 5000, 5000}`（万分比，5000 = 50%）。legacy 原文 L274–285 逐行核对：输入形态/数量（dust 1|2、dustSmall 4|8、dustTiny 9|18；KOH/NaOH dustSmall 6 | dust 3）、steam 48000/96000、DistW `300+750`/`600+1500`（求值 1050/2100，注释掉的 `/*+2175*/` 部分确实不参与求值）、时长 1500/3000、三物品输出（KAlO2/NaAlO2 dust 2|4、crushedCentrifugedTiny Ilmenite 2|4、TiO2 1|2）全部逐字。chance 仅作用于物品输出的语义与 `Recipe.java` L741–771（逐个 Bernoulli，`tChance>=tMax` 直通）一致；作用面（三个物品输出而非流体）与 L192 签名 `addRecipe2(aOptimize, aEUt, aDuration, long[] aChances, in1, in2, fluidIn, fluidOut, outputs...)` 的 chances→mOutputs 对位一致。

### 硬性要求 2：≥1 条物品+流体混合走 `ProcessingRecipe.generalized` — ✅

12 条全部经 `GeneratedReviewedGeneralizedRecipes` 用 `ProcessingRecipe.generalized` 构造（core 生成代码逐条核实），且生成器硬性拒绝无流体侧的 generalized 条目（`must declare at least one fluid side`），未走 D029 纯流体模型。

### 三条疑虑裁定

**疑虑 1（12 < 20–60 目标）— 裁定：属实，无漏看，✅（带注记）。**
独立抽查 legacy Chem 域后确认实现者的三条阻塞理由全部成立：
- CatalyticCracking L373–376：`OP.dust.mat(MT.Pt, 0)`（模板 0 计数）+ 输入侧流体 + 输出 `ZL_IS`（无物品输出）——core `ProcessingRecipe` 构造器 L152 `outputs.isEmpty()` 抛异常，确实不可表达（另 Reikanol/BioEthanol 等流体多不在目录）。
- DistillationTower L352–360：虽有物品输出（dustTiny WaxParaffin/Asphalt/PetCoke ×3），但这三个材料不在 32 材料目录，且输出流体含动态 `FL.lube(...)` 方法族实参——双重阻塞属实。
- CryoDistillation L363–365：`OP.dustTiny.mat(MT.Ice/Ash, 1)`，Ice/Ash 不在目录——属实（MT.java L1013/L1228 确认其存在但未迁移，属后续材料批）。
- 更广扫描：新解锁的 KOH/NaOH/TiO2/Ilmenite/KAlO2/NaAlO2 在 Chem 域的其余消费行（L49–58 动态 tWater、L94–95 Bath 出料 AlO3H3、L103–106 出料 blockDust/Al2O3/HF、L132–141 出料 NaCl/KCl/Na2SO3/KNO3/…及 H2O/SaltWater 等目录外流体、L244–259 BurnMixer 第二输入 C/Graphite/CoalCoke/PetCoke、L260 H2SO4 混酸系）均仍卡在出料材料/动态变量/目录外流体，无一漏网可迁。008 账本 `migratable 0` 与此独立结论吻合。
- 结论：12 条是该目录扩展后全域唯一可表达集合；20–60 目标未达是模型边界所致而非审查不充分，已在 D082 intentional differences 与报告自审 1 中如实披露，符合「宁少勿凑数」。注记：若后续批想冲 20+，正确路径是实现「无物品输出混合模型」或补 Ice/Ash/WaxParaffin/Asphalt/PetCoke 材料——这是后续批次边界，不应在本批追责。

**疑虑 2（ORE_PROCESSING 新 tag 引发 +49 物品、24 贴图涟漪）— 裁定：合理且必要，✅。**
- 语义拆分本身正确：legacy `crushedPurified` 等 prefix 的 `setCondition(crushed)` 只约束物品存在性，与世界矿石方块无关；宿主侧从 ORE_FORMS 派生矿石方块（`StarterOreBlockFamilies`），若沿用 ORE_FORMS 门控 processed-ore 形态，则 bauxite/ilmenite/rutile 会错误触发矿石方块 + 世界生成——与「不碰形变/vanilla」边界直接冲突。独立 grep 确认 `MaterialTags.ORE_FORMS` 消费点仅 ore/crushed 形态定义与测试，无其他隐患代码。
- +49 物品是「目录即内容」管线的算术必然（3 矿石材料 ×(3 dust 形态+4 processed 形态)=21 + 4 化学品 ×3 dust=12 + 4 starter 矿石 ×4 新形态=16 = 49），模型 JSON 清单（49 个新 item model 文件）与之一一对应；不给新目录项配套物品/模型/tag/翻译反而会造成目录与内容管线不一致。24 贴图 = 4 形态 ×3 形状族 ×(base+overlay)，源文件存在于 pinned legacy（materialicons/{METALLIC,COPPER,SHINY}/crushedPurified* 等），本审查抽检 METALLIC/crushedPurified.png 源目 SHA-256 成对一致（2604562…A2614），ASSET_PROVENANCE 已记录，无 logo 内容。未触碰 vanilla 与形变（批 E）。裁定未越界。

**疑虑 3（EUt=0 合法化）— 裁定：legacy 语义属实，建模忠实，回归风险受控，✅（带 Minor 风险注记）。**
- legacy 原文：L274–285 第二实参 `aEUt = 0`（签名 L192 核实位序）；`RM.Autoclave`（RM.java L91）为普通 RecipeMap，蒸汽 48000/96000 mB 是被消耗的实输入——过程能量确实由蒸汽携带，机器侧无能量汲取。`EnergyRequirement`/`KineticPowerRequirement` 从「必须为正」放宽为「非负」，`RecipeEnergyBinding` 对 0 速率旁路家族 join（0 速率不汲取机器能量即无家族可绑），均有测试锁定正反两向（TU-only Autoclave 上正速率 EU 被拒、0 速率放行）。
- 回归风险评估：放宽是全局的——任何 map 上未来出现的 0 速率配方都会绕过家族校验。若旧版存在「EUt=0 但机器仍需通电」的行，该建模会错放。当前域内已核查的 0-EUt 行（Autoclave 全族、Bath L94/95 等）均为蒸汽/流体携能语义，且 D081 明确记录 revisit 条件；现有正速率路径的严格性未被削弱（`-1` 仍拒绝、家族 join 逻辑不变）。风险受控，见 B 节 Minor-2。

---

## B. 代码质量：**通过**

总体：两提交边界清晰（目录扩展 / 解锁迁移），核心模型改动最小且带完整决策记录；生成器第四种 kind 的校验面（provenance 四键强制、map 白名单、材料 ⊆ starter∪批次∪D081、形态 ⊆ 11 形态、chance 与输出同长且 0..10000、重复 variant 拒绝、必含流体侧）防御性强且有反向测试；neoforge codec 双形态兼容以「旧 4 个破碎机 JSON 字节不变 + 往返等价测试」锚定。测试与断言计数全部同步（182/32/11/16/5154/5150），本审查抽查运行通过。

### 发现

**Critical：无。**

**Important：无。**

**Minor：**

1. **`ChemistryMaterials.java` javadoc 行号偏移**（`L273-284` vs 报告/账本/batch-004 的 `L274-285`）。实际行首为 274（本审查核实）；注释与权威 provenance 不一致，属笔误，建议下批顺手修正。
2. **零速率家族旁路是全局策略而非 per-map**（`RecipeEnergyBinding.isEnergyTypeAccepted`，D081 已声明）。0 速率配方在任何 map 上都跳过家族校验，未来若迁入「EUt=0 但需通电」语义的旧版行会静默错放。当前无实例且 D081 记录了 revisit 条件，可接受；建议后续在旁路处保留一条针对已知 0-EUt map 集合的白名单或 TODO 引用。
3. **generalized JSON 形态要求 `input` 字段与 `item_inputs[0]` 冗余重复**（`ProcessingRecipeData` 的 `fieldOf("input")` 对两种形态均必填，datagen 与测试均双写）。解码端未显式校验两者一致（不一致时 `input` 被忽略、以 `item_inputs` 为准）。功能正确但属 schema 冗余，未来 recipe schema 版本化时可考虑合并。
4. **generalized JSON 若缺省 `energy_type` 会静默回落 KINETIC_PUSH 家族**（`toCore` orElseGet 分支）——生成器侧强制 electricity，但手写数据包可造出「autoclave + 隐式 kinetic 家族」的 generalized 配方并通过解码。仅数据包作者可触发，非迁移路径，风险低。
5. **`qa/run-acceptance.sh` 的 16 条 processing 断言未实机验证**（报告自审 5 已如实声明，与批 D 遗留同性质）。断言值 4+12 与 provider 聚合及日志格式一致，可信度高，但严格说验收证据为 ⚠️ 待下次 run-acceptance 补。
6. ⚠️ **无法在本环境核实的项**：`gradle test build --rerun-tasks` 全绿与两次 runData 零写入（仅凭报告 + 本审查的 core 子集强制重跑佐证）；007/008 脚本两次运行的 SHA-256 幂等（凭账本测试的确定性断言佐证）；semantic coverage generate→verify 两次独立调用。以上均为可重复命令，风险低。

### 合规边界核查

- core 无 Minecraft/NeoForge import：`core/` 全部新增/修改文件（StarterMaterialForms、ChemistryMaterials、MaterialTags、StarterMaterials、EnergyRequirement、KineticPowerRequirement、RecipeEnergyBinding、GeneratedReviewedGeneralizedRecipes、全部测试）仅引用 `org.gt6modern.core.*` 与 JDK——审查包 diff 全文核实。
- vanilla/形变未触碰；动态 Handler（R1）未展开；静态条目边界保持。
- 提交规范：两 commit hash、stat（156/36 files，1777+/300-、2422+/235-）与 `git show --stat` 实测一致；工作树未纳入 HANDOFF.md 等既有改动。

---

## 结论

- **A. 规格合规性：✅**（5 项需求 + 2 硬性要求全部满足；三条疑虑均裁定为属实/合理/忠实，其中迁移条数 12 < 20–60 为已披露且经本审查独立证实的模型边界，不构成违规。）
- **B. 代码质量：通过**（无 Critical/Important；6 条 Minor，其中 2 条 ⚠️ 为环境限制无法实机复跑的验证项。）

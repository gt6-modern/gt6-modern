# T127G Task 1 审查报告 — 煤系材料解锁 CokeOven 39 行

审查者：verifier（三重核对）。输入：task-1-brief.md / task-1-report.md / task-1-review-package.txt（BASE 89a8609 → 2419cea）。审查方法：legacy 原文独立逐行核对（Loader_Recipes_Other L775–L815、OP.java、MT.java、OreDictMaterial.java、CS.java、FL.java、Loader_Recipes_Vanilla L682、Loader_Recipes_Chem L250–254/L398–403）、T120 目录与产物实测计数（batch-005 / 三账本 / progression / manifest / lang / 贴图 SHA）、小范围独立复跑测试。

## A. 规格合规性（简报 6 项 + 四疑虑裁定）

| # | 需求 | 结论 | 独立证据 |
|---|---|---|---|
| 1 | 六材料按 T120 目录身份注册，数值逐字 | ✅ | material-catalog.json 六条 identity 的 factoryArgumentExpressions/propertyCalls 与 `CoalFamilyMaterials.java` 逐字段比对一致：Coal 70/70/70+uumMcfg(0,C 1U)+heat(1700, C.mBoilingPoint)；CoalCoke 140/140/170（`steal(Coal)` 仅纹理共享未移植，如实披露）；Lignite setMcfg(7, C2U/H2O4U/DarkAsh1U)+无 heat→1000/3000；LigniteCoke setMcfg(7, C2U/DarkAsh1U)；Oilshale CaCO3:MilkyQuartz:Clay=2:1:1+heat(500,1000)；Asphalt dust 工厂无 mcfg。`C.mBoilingPoint`→4300 经 MT.java L392 `carbon()`(3800,4300) 求值正确。工厂链标签（coal()→G_GEM_ORES/BRITTLE/FLAMMABLE/MORTAR/INGOTS/COAL；oredustcent→ore+dust+DECOMPOSABLE+CENTRIFUGE；dust()→G_DUST+MORTAR）与 MT.java L160/L166/L220-222 原文一致 |
| 2 | 007/008/009 强制重跑 + 账本/锁计数同步；15 转可迁移、24 维持 form-pending | ✅ | 三账本 decisionSummary 实测：009 = 440/192/155/138/37/20/1/15（合计 998，item-symbol 137→138 与 material 53→37 的重分类净变化自洽）；008 = material 121→117、item-input 6→10（Chem L252/L253 TiO2+CoalCoke 行、L400/L401 Roasting Coal/CoalCoke 行，legacy 原文核实确为 OM.dust 消耗行）；007 = 295+1 分布不变。batch-005 sourceEntryKey 实测 15 条，行号 776/779/781/782/792/795/797/798/807/809–814 与 legacy 原文核心形态行一一对应；其余 24 行（gem/chunkGt/billet/oreRaw/blockRaw/blockIngot/blockGem/blockDust）维持 form-pending（测试 `rescuedCokeOvenFamilyIsLocked` 锁 24+15=39） |
| 3 | CokeOven 走 reviewed batch-005 → core 生成代码 → neoforge datagen；值逐字 L775–L815 | ✅ | batch-005 kind=generalized-recipes 15 条；`GeneratedReviewedGeneralizedRecipes.java` 15 条 ProcessingRecipe.generalized（COKE_OVEN，dur 3600，chances {10000}，EUt 0/ELECTRICITY）；datagen 产物 `processing_recipes/coke_oven/*.json` 实测 15 个文件，抽读 coal_crushed_tiny（9×crushed_tiny→1×ingot coal_coke，creosote 500）、lignite_crushed（creosote 750）、oil_shale_dust（oil 250，fluid_inputs 字段按省略编码）全部逐字 |
| 4 | Oil 按流体的 legacy 名解析而非 material 绑定 | ✅（裁定见疑虑 3） | 009 脚本 fluidByMaterial 缺失时回退 legacy 流体名（"oil"→gt6modern:oil，phase=LIQUID 校验）；生成器本体接受显式 `gt6modern:` 流体 id（batch-005 JSON 直接写 gt6modern:oil）；产物 JSON 实测 `gt6modern:oil` 250 mB。实现者对简报措辞与代码现状错位的说明属实（见 B-Minor-1 措辞问题） |
| 5 | 测试：身份锁定 + 逐行配方断言 + 三账本锁计数 + 生成器确定性双跑 | ✅ | 新增 `CoalFamilyMaterialsTest`（5 用例）/`CokeOvenGeneralizedRecipeBatchTest`（6 用例：15 条集合、全行语义、coal 逐字、lignite 750、oilshale 250、RecipeIndex 匹配+计数不足拒绝+跨 map 隔离）；账本/计数锁测试更新 15 处（diff 逐一见审查包）；verifier 独立复跑 `:core:test --tests CokeOvenGeneralizedRecipeBatchTest --tests CoalFamilyMaterialsTest :migration-tools:test --tests DeformationVanillaResolutionLedgerTest` → exit 0 |
| 6 | 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS | ✅ | D087 新段、LEGACY_MAPPING 009 域行+新增煤系行、PARITY_MATRIX 两行更新，全部数字与产物实测一致（见 C） |

边界约束：不注册 gem/chunkGt/billet/oreRaw/block* ✅（形态目录 11→12 仅增 crushed_tiny）；不碰世界生成本体 ✅（diff 无任何 worldgen/placed-feature/vein 变更，`StarterOverworldOreVeins` 未动）；core 无 Minecraft/NeoForge import ✅（新增 core 类逐件检查，均为纯 Java）；全量 `gradle test build` 实现者报告全绿（verifier 抽查子集通过；全量未独立复跑，见 ⚠️）。

### 四疑虑独立裁定

**疑虑 1（ORE_FORMS 涟漪 → 8→14 矿石方块，无世界生成）：不越界，合理且结构性必需。**
- 简报排除的是「世界生成本体」；本批零 vein/放置变更（diff 全量核对无 worldgen 目录），ore vein 归属 `StarterOverworldOreVeins` 未动。注册方块≠世界生成。
- 结构上无可回避：`StarterMaterialForms.CRUSHED`/`CRUSHED_TINY` 均以 `MaterialTags.ORE_FORMS` 门控，15 条迁移行需要 coal/lignite/oil_shale 的 crushed/crushedTiny 输入物品，不带 ORE_FORMS 则行不可表达。D081 的 bauxite「仅 ORE_PROCESSING」先例在此不可用——bauxite 行只需 crushedCentrifugedTiny（ORE_PROCESSING 门控），本批行需要裸 crushed。
- legacy 侧 coal() 工厂本身 put(G_GEM_ORES,...)（MT.java L166），ORE_FORMS 是 T120 身份的忠实推论，非自造。
- 已注册但不可自然获得的矿石方块与 progression 报告「CokeOven 行 unreachable（coal 非初始物品）」的诚实分类互相印证；D087(b) 与 Risks 已记录。coal_ore 与 vanilla minecraft:coal_ore 不同命名空间，无冲突。

**疑虑 2（crushed_tiny 形态 + MaterialKind.SIMPLE）：合理反推，非越权扩展。**
- 简报要求「15 条核心行应转为可迁移」，其中 5 条（L782/L798/L810/L812/L814，legacy 原文核实）输入为 crushedTiny——不注册该形态则 15 条目标无法达成，排除清单（gem/chunkGt/billet/oreRaw/block*）未含 crushedTiny。实现者的读法（排除清单穷尽「本批不做的形态」）与 D086「首迁候选」语境一致，成立。
- 数值逐字核对：OP.java L136 `crushedTiny = create(...).setMaterialStats(9*U72).setCondition(crushed)` 与 core `MaterialAmount.ofWholeFraction(9, 72)` 一致；`setCondition(crushed)`（条件继承自裸 crushed 的 ORES 条件）映射为 ORE_FORMS 门控合理；9 tiny = 1 crushed（9×9/72 = 9/8）守恒。命名族（"Tiny Crushed Ores"/`c:tiny_crushed_ores`/"Tiny Crushed … Ore"/微量粉碎…矿石）与 legacy 前缀名逐字。
- `MaterialKind.SIMPLE`：T120 目录确认 Asphalt 无 setMcfg/uumMcfg；伪造组分违反「不得自造」。SIMPLE 带构造校验（无 elementStats、无 components），是诚实表示。两者均入 D087。

**疑虑 3（Oil 解析落点在 009 脚本而非 generalized 生成器）：实现者对简报第 4 点的理解错位不影响正确性。**
- 独立核实：`ReviewedContentGenerator` 对 generalized 配方的流体侧只校验 `gt6modern:[a-z0-9_]+` id 模式（batch-005 JSON 直接使用显式 `gt6modern:oil`），本无 material 绑定逻辑——简报预设「生成器只支持 material 绑定」的前提不成立。真正按 material 绑定解析流体的是 009 脚本 `fluidByMaterial`，扩展落在该处是最小且正确的改动点。
- 回退语义核对：`MT.Oil.liquid` → material 绑定缺失 → legacy 名 "oil"（FL.java L403 原文核实）→ gt6modern:oil，phase 校验 LIQUID 通过。Glyceryl→"glyceryl"≠"glycerol" 不会误匹配。EXPLICIT_CREATE 语义（无 material 绑定）恰好是该回退的唯一触发场景，方向正确。
- 生成产物 JSON 实测 `gt6modern:oil` 250 mB，七条 Oilshale 行全对。

**疑虑 4（Creosote 500/750、Oil 250 的 legacy 默认液体单位 U 换算）：数值正确（≥5 行逐行独立核对）。**
- 换算链独立复核：OreDictMaterial.java L312-313 `mLiquidUnit = U`（默认）；`liquid(aMaterialAmount, ...)` L1307-1311 `rFluid.amount = units(aMaterialAmount, mLiquidUnit, rFluid.amount, ...)`，即 aMaterialAmount/U × 每材料单位流体量；MT.Oil（L1198）/MT.Creosote（L1210）均为 lqudflam 工厂、无液体单位覆盖，对应 FL.SimpleLiquid 每单位 1000 mB；CS.java L120 `U2=U/2, U4=U/4`。故 U2=500、3*U4=750、U4=250 mB。
- 逐行抽查（legacy 原文 L775–L815）：L776 nugget Coal 9→ingot CoalCoke 1+Creosote U2 dur 3600 ✅；L779 ingot 1 / L781 crushed 1 / L782 crushedTiny 9 同值 ✅；L792/L795/L797/L798 Lignite 同形态→LigniteCoke+3*U4=750 ✅；L807/L809/L810/L811/L812/L813/L814 Oilshale 七前缀→dustTiny Asphalt 1+Oil U4=250，dur 全 3600 ✅。EUt 槽全为 `addRecipe1(T, 0, 3600, ...)` 第二参 0 ✅。24 条 form-pending 行（含 L778/L780/L787-789 等 7200/32400 dur 行）未迁，无值进入产物。

## B. 代码质量发现

- **Critical**：无。
- **Important**：无。
- **Minor**（进账本，终审统一甄别）：
  1. D087 与报告表述「大小写敏感的 legacy 流体名匹配（"oil"→gt6modern:oil）」措辞不精确：009 脚本回退实际将 MT 符号 ToLower() 后在以小写流体名为键的字典做精确查找（generate-deformation-vanilla-resolutions.ps1 回退分支）。当前流体目录无仅大小写不同的两个 legacy 名，行为等价；但若未来出现大小写仅异的名对，该措辞描述的保障并不存在。建议下一批材料重跑时在脚本注释内更正表述。
  2. 同一回退分支内 `$wantPhase` 与主分支重复计算（两处相同 switch），可提升为主路径共享变量——纯冗余，无行为影响。
  3. 6 个新矿石方块（含 coal_ore 与 vanilla 同名异 namespace）在 Task 2+ 世界生成落地前仅创造栏可见、生存不可获得；已记录于 D087/Risks，无需本轮处理，但 Task 2 勘察应把「煤/褐煤/油页岩矿脉归属」列为显式输入。
  4. `qa/run-acceptance.sh` 31 条 processing 断言与专服冒烟未实机执行——实现者已如实标注，沿前批累积验收债；非本批新增失真。
- **⚠️（无法在本环境核实）**：全量 `gradle test build --rerun-tasks` 未由 verifier 独立重跑（仅抽查 core/migration-tools 关键测试子集，exit 0）；实机 GameTest/专服/真实客户端行为未验证。两者均以实现者报告 + 产物实测间接佐证。

## C. 文档核对（数字 vs 产物实测）

| 文档 | 声明 | 实测 | 结论 |
|---|---|---|---|
| D087 | batch-005 15 行；Creosote 500/750、Oil 250；ore blocks 8→14；OP L136；OreDictMaterial L313；FL L399/L403 | 15 ✅；三个 mB 值 ✅（产物 JSON 抽读）；14 ✅（Gt6BlocksTest 锁 + 6 blockstate/loot 文件族）；L136/L313/L399/L403 行号内容逐一对上 ✅ | 一致 |
| LEGACY_MAPPING 009 域行 | 440/192/155/138/37/20/1/15 migrated/0 migratable | decisionSummary 实测逐项相等，998 总数 ✅ | 一致 |
| LEGACY_MAPPING 新增煤系行 | MT L1311/L1522/L1523/L1527/L1528/L1646、L392、OP L136、L313 | 行号与原文逐条核实 ✅ | 一致 |
| LEGACY_MAPPING progression 行 | 55 条形态 / 4 reachable / 51 unreachable | progression-report.json 实测 55/4/51 ✅ | 一致 |
| PARITY_MATRIX「Deformation + vanilla」行 | 15 migrated、item-symbol 138（vanilla L682 加入）、material 37、24 form-pending | 账本实测 ✅；Loader_Recipes_Vanilla.java L682 原文核实为 `ST.make(Items.coal,1,0), OM.dust(MT.Coal)` Mortar 行 ✅ | 一致 |
| PARITY_MATRIX「Bulk recipe generation」行 | 4 Crusher+23 化学流体+12 Autoclave+15 CokeOven+1 Bronze=55 | 4+23+12+15+1=55 ✅；manifest batchCount 5、generalizedRecipeCount 27、ids 含 batch-005 ✅ | 一致 |
| ASSET_PROVENANCE 新行 | 6 张 crushedTiny{,_OVERLAY}.png，SHA-256 源/目成对一致，CC0 | 6/6 成对哈希实测相等 ✅；源文件存在于 pinned 子模块（注意：实际路径前缀为 `src/main/resources/assets/...`，表格沿 T110 起的省略惯例记 `assets/...`，与既有 39+24 张条目写法一致，不算失真） | 一致 |
| 报告/账本 summary | 008 material 121→117、item-input 6→10；007 零变化；en_us 5197 键 | 008/007 实测 ✅；en_us.json 实测 5197 键 ✅；物品 182→225 与新增模型/条目清点自洽（40 形态物品 + 3 ore 形态物品 = 43） | 一致 |

## 总结论

**PASS（无需修复循环）**。简报 6 项需求全部合规，四条疑虑均裁定为实现者的合理决策且已在 D087 诚实披露；未发现 Critical/Important 级问题；4 条 Minor 建议入账本延后。实现者自评（含合规清单与风险点 1–3）与独立核实结果一致，自评质量高。本任务可作为新工作流首战的良好基线。

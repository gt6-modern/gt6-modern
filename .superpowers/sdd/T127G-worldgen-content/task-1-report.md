# Task 1 报告 — 煤系材料解锁 CokeOven 39 行（T127G 第一批，新工作流首战）

## 状态

DONE_WITH_CONCERNS — 单提交 `2419cea`（main，182 files changed, 4,085 insertions(+), 361 deletions(-)）；`gradle test build --rerun-tasks`（gradle.bat 9.2.1 直连，`GRADLE_USER_HOME=.tmp\gradle-home`）BUILD SUCCESSFUL。15 条 CokeOven 核心形态行全部迁移（batch-005），24 条 form-pending 行按简报边界维持 form-pending。

### Task
`T127G — worldgen content / batch 1: coal-family materials + arbitration rerun + CokeOven static recipe migration`

### Changed

**core（目录扩展）**
- 新类 `CoalFamilyMaterials`（六材料，逐字锁定 T120 material-catalog 的 legacySymbol 身份）：
  - coal（uumMcfg C 1U；heat(1700, C.mBoilingPoint=4300)；RGBA 70/70/70）
  - coal_coke（C 1U；1700/4300；140/140/170）
  - lignite（setMcfg(7, C 2U, H2O 4U, DarkAsh 1U)→相对比 2:4:1；无 heat→1000/3000；100/70/70）
  - lignite_coke（setMcfg(7, C 2U, DarkAsh 1U)→2:1；1000/3000；140/100/100）
  - oil_shale（CaCO3 2 + MilkyQuartz 1 + Clay 1；500/1000；50/50/60；ORE_FORMS+ORE_PROCESSING）
  - asphalt（dust 工厂、无 mcfg → 新 `MaterialKind.SIMPLE` + `Material.simple` 工厂；1000/3000；88/88/99；FURNACE_SMELTABLE + DUST_FORMS，无 INGOT）
  - 组分引用未注册材料（carbon/water/dark_ash/calcium_carbonate/milky_quartz/clay），沿 D081 alumina 先例。
- `StarterMaterialForms.CRUSHED_TINY`（"crushed_tiny"，ORE_FORMS 门控，9·U/72——legacy OP.java L136 `crushedTiny` = 9*U72，9 个 tiny = 1 个 crushed）；形态目录 11→12。
- `StarterMaterials.createRegistry()` 注册 CoalFamilyMaterials（32→38）。
- 标签取舍（legacy 工厂家族映射）：coal/lignite 带 ORE_FORMS+DUST_FORMS+INGOT_FORMS+MORTAR_GRINDABLE+DECOMPOSABLE；coke 系无 ORE_FORMS；oil_shale 带 ORE_PROCESSING；asphalt 带 FURNACE_SMELTABLE（无 ingot → 不进 FurnaceMirrorCandidate 交集，测试仍锁 {copper,tin,bronze}）。

**迁移批次 batch-005-coke-oven（kind `generalized-recipes`，15 条）**
- 值逐字（Loader_Recipes_Other.java L776/779/781/782 Coal；L792/795/797/798 Lignite；L807/809/810/811/812/813/814 Oilshale）：
  - Coal 族：nugget×9 / ingot×1 / crushed×1 / crushedTiny×9 → ingot CoalCoke×1；Creosote U2 = **500 mB**；dur 3600。
  - Lignite 族：同形态 → ingot LigniteCoke×1；Creosote 3*U4 = **750 mB**；dur 3600。
  - Oilshale 族：dust/crushed/crushedTiny/crushedPurified(±Tiny)/crushedCentrifuged(±Tiny) → dustTiny Asphalt×1；Oil U4 = **250 mB**；dur 3600。
  - 全部 chances {10000}、EUt 0 / ELECTRICITY（沿 D081/D082 零速率钉家族先例；旧版 CokeOven 为热驱动机，EUt 槽为 0）。
  - 流体换算依据：`OreDictMaterial.java` L313 默认 liquid unit = U；`liquid()` 按 amount/unit×1000 折 mB（U2=500、3*U4=750、U4=250）。

**仲裁三脚本强制重跑（幂等，各两次运行 SHA-256 相同）**
- 009：$modern 增六材料；**MT.Oil.liquid 的 legacy-name 解析扩展**（最小改动）：material 绑定缺失时回退到大小写敏感的 legacy 流体名匹配（"oil"→gt6modern:oil，phase 校验）——这是简报第 4 点要求的「按 legacy 名而非 material 绑定解析」的落点（生成器本身接受显式 gt6modern 流体 id，无需改动）；新增 `T127G/migrated-coke-oven-slice`（15 条，target=batch-005）；reviewedBatch 由 null → batch-005。决策分布：dynamic 440、no-catalog-extraction 192、form-pending 155、**item-symbol 137→138**（vanilla.java L682 Mortar vanilla coal 行：Coal 入目录后真实阻塞项浮现为 vanilla Items.coal 输入——诚实重分类，非泄漏）、material 53→37、migrated 15、migratable 仍 0。
- 008：$modern 增六材料；4 行（Chem L252/253/400/401，OM.dust(TiO2/CoalCoke/Coal) 消耗行）material-pending→item-input-pending（121→117、6→10）。
- 007：$modern 增六材料；重跑零变化（295+1 条分布不变）。

**生成器（tools/migration）**
- `ALLOWED_GENERALIZED_RECIPE_MAPS` + `coke_oven`；catalog 材料白名单 + 六煤系 id；`ALLOWED_GENERALIZED_FORMS` + `crushed_tiny`；空流体侧序列化为 `List.of()`（fluidVolumesJava 改为返回完整表达式，fluid/generalized 两处调用点同步）。
- 重跑 generateReviewedContent：GeneratedReviewedGeneralizedRecipes 12→27 条；manifest batchCount 5 / generalizedRecipeCount 27 / generalizedRecipeBatchIds +batch-005。

**neoforge 宿主涟漪（目录即内容）**
- 物品 182→225（+43：六材料×各自 tag 支持的形态，+4 starter 的 crushed_tiny）；ORE_FORMS 涟漪：coal/lignite/oil_shale 矿石方块（stone+deepslate，8→14，含 blockstate/model/loot/blockitem）；**世界生成不扩散**——矿石 vein 目录 `StarterOverworldOreVeins` 独立，本批未动。
- 形态管线：`MaterialFormTagNames` 新 tag 家族 `c:tiny_crushed_ores`；`StarterMaterialTextureCatalog` 加 crushed_tiny 纹理名 + 六材料 METALLIC 占位（SET_LIGNITE/SET_STONE/SET_ROUGH 未移植，沿 D081 占位政策，D087 记录）；翻译：六材料 en/zh 名称（煤/焦炭/褐煤/褐煤焦/油页岩/沥青）+ "Tiny Crushed … Ore"/微量粉碎…矿石；语言键 5154→5197。
- 贴图：METALLIC/COPPER/SHINY 三族 crushedTiny{,_OVERLAY}.png 共 6 张逐字节导入（SHA-256 源/目成对一致，CC0，记 `docs/topics/ASSET_PROVENANCE.md`）。
- codec：`ProcessingRecipeData.fromCore` 对 generalized 形态的**空流体侧按省略字段编码**（非空列表校验下唯一无损表示），往返测试锁定。
- datagen：15 个 `processing_recipes/coke_oven/*.json`；runData 两次，第二次零写入。
- `qa/run-acceptance.sh`：processing 配方断言 16→**31**（未实机验证，本机沙箱限制，沿前批遗留惯例）。

**core 生成代码**：`GeneratedReviewedGeneralizedRecipes.java` 再生成（27 条，coke_oven 用 `StarterRecipeMaps.COKE_OVEN`，已有常量）。

### Legacy references

- `gregtech/loaders/c/Loader_Recipes_Other.java` **L775–L815**（39 行逐行核对；15 条迁移 + 24 条维持 form-pending 的 gem/chunkGt/billet/oreRaw/blockRaw/blockIngot/blockGem/blockDust 行）。
- `gregapi/data/MT.java` L1522（Coal）、L1523（CoalCoke，`steal(Coal)` 仅纹理共享，未移植）、L1527（Lignite）、L1528（LigniteCoke）、L1646（Oilshale）、L1311（Asphalt）、L392（`carbon()` 3800/4300 —— Coal/CokeCoke 的 `C.mBoilingPoint` 实参求值来源）、L166/L103/L104/L160/L220-222（coal/dust/oredustcent 工厂链的标签家族）、L1210/L1198（Creosote/Oil 材料定义：均无 liquid unit 覆盖 → 默认 U）。
- `gregapi/data/OP.java` L136（crushedTiny = 9*U72，condition=crushed）、L135（crushed = 9*U8）、L137-140（对照）。
- `gregapi/oredict/OreDictMaterial.java` L313（`mLiquidUnit = U` 默认）、L1307-1311（`liquid()` 折算）、L248（无 heat 默认 1000/3000）、L527+（setMcfg 首参 = common divider）。
- `gregapi/data/CS.java` L120（U 常量及分数族）。
- `gregapi/data/FL.java` L399（Oil_Creosote "creosote"）、L403（Oil_Normal "oil"）。
- T120 产物：material-catalog.json（六身份 definitionSha256 锁定）、fluid-catalog.json（creosote AUTOGENERATED_LIQUID/mat=gt6modern:creosote、oil EXPLICIT_CREATE/无绑定）、recipe-catalog.json、legacy-inventory.json（15 条 sourceEntryKey）。

### Behavior preserved

- 15 条配方的输入形态/数量（含 crushedTiny×9 = 9U/8 材料量的等价拆分）、输出（含 Oilshale→dustTiny Asphalt 的 1/9 单位**旧版原值，未再平衡**）、Creosote 500/750、Oil 250、时长 3600、chances {10000}、EUt 0 全部逐字。
- 六材料身份（组分比/RGBA/热学）逐字 T120；coal/coke 沸点 4300 经 pinned carbon 定义求值（非猜测）。
- crushed_tiny 每物品材料量 9·U/72 与 legacy 前缀统计逐字；9 tiny = 1 crushed 守恒。
- 确定性：007/008/009 各两次运行 SHA-256 相同；generateReviewedContent 两次全等（测试内）；runData 两次零写；generateSemanticCoverage→verifySemanticCoverage 两次独立调用 SUCCESSFUL；`gradle test build --rerun-tasks` 全绿。

### Intentional differences（D087）

- 六材料形状族占位 METALLIC（SET_LIGNITE/SET_STONE/SET_ROUGH 未移植）；仅导入 crushed_tiny 所需 6 张 CC0 贴图。
- Coal/Lignite/Oilshale 带 ORE_FORMS → 注册矿石方块（8→14），但**不加世界生成**（vein 目录归 Task 2+）。
- `MaterialKind.SIMPLE` 为本批新增核心模型概念（无组分材料的诚实表示，替代给 Asphalt 伪造组分）。
- Oilshale 行产 1/9 单位沥青系旧版数值，照抄不改。
- Lignite 的 `setLocal("Lignite Coal")` 显示别名未移植（身份用 T120 oreDictionaryName "Lignite"）。
- 009 的 oil legacy-name 回退仅在「material 绑定缺失且 legacy 名精确匹配（含 phase）」时生效（Glyceryl≠glycerol 类不会误匹配）。

### Validation

- `gradle test build --rerun-tasks` → **BUILD SUCCESSFUL**（core 212+migration-tools 52+neoforge 176 用例全绿）。
- 新增测试：core `CoalFamilyMaterialsTest`（5 用例：注册 38、coal/coke 碳组分+1700/4300、褐煤族 divider-7 组分+默认热学、oilshale/asphalt 身份、形态能力/标签家族）；core `CokeOvenGeneralizedRecipeBatchTest`（6 用例：15 条集合、全行语义（dur 3600/单入单出/chance 10000/EUt 0/无流体入）、coal 行逐字、lignite 750、oilshale 250、RecipeIndex 匹配+计数不足拒绝+跨 map 隔离）；neoforge `ProcessingRecipeSerializationTest` 新增空流体侧往返（省略字段编码）。
- 更新测试计数：StarterMaterialsTest 38、MaterialFormModelTest 12 形态、ChemistryMaterialsTest 38、AutoclaveGeneralizedRecipeBatchTest（27 聚合/12 autoclave 过滤）、ReviewedContentGeneratorTest（5 批/27 条/batch-005 锁）、DeformationVanillaResolutionLedgerTest（009 新分布+migrated 切片+correctionNote）、ChemFluidsResolutionLedgerTest（117/10）、ProgressionReachabilityCheckerTest（55/4/51）、Gt6ItemsTest 225/14、StarterRegistrationPlanTest 225、MaterialFormTagResolverTest 225+新 tag 锚、Gt6ItemStateAuditTest 5196/232、GeneratedStarterResourcesTest 5197、Gt6BlocksTest 14 矿石/2569、StarterMaterialTextureCatalogTest 38。
- 未实机项（如实标注）：qa/run-acceptance.sh 的 31 条 processing 断言与专服冒烟未实机执行（本机沙箱限制，沿批 D/E/F 同款遗留，累积到可运行环境集中执行）。

### Documentation updated

- `docs/DECISIONS.md`：**D087**。
- `docs/LEGACY_MAPPING.md`：009 域行更新（migrated 15/新分布）+ 新增煤系材料/crushed_tiny 分类行 + progression 行（55 条形态）。
- `docs/PARITY_MATRIX.md`：「Deformation + vanilla interaction migration」行（15 migrated）+「Bulk recipe generation」行（55 条）。
- `docs/topics/ASSET_PROVENANCE.md`：6 张 crushedTiny 贴图条目。

### Risks / TODO

- 31 条专服断言未实机验证（见上）。
- 六材料 METALLIC 占位 + SET_LIGNITE/SET_STONE/SET_ROUGH 未移植（后续形状批次）。
- 煤系矿石方块已注册但无世界生成放置（Task 2+ 决定 vein 归属；legacy 中煤/褐煤/油页岩矿脉存在）。
- legacy `setBurning`（燃烧产物 DarkAsh/Stone）未建模（属燃烧/灰分类未来批）。
- ~165 条同款可 rescue 的全常量行（Nanofab/Massfab/Mixer-alloy 等）仍留待后续批（D086）。

### Next task

T127G Task 2（世界生成本体批，见 `docs/PLANS/T127G-worldgen-content-plan.md`）——不实现。

---

## WORKFLOW 自评四段（强制）

### 1. 合规清单

1. ✅ 六材料按 T120 目录身份注册（legacySymbol/definitionSha256 定位，数值逐字；Coal/Coke 的 `C.mBoilingPoint` 经 pinned MT.java L392 求值）。
2. ✅ 007/008/009 强制重跑 + 账本/锁计数测试同步（007 零变化也如实入档；009 material-pending 15 条转 migrated；24 条 form-pending 维持）。
3. ✅ CokeOven 走 reviewed batch-005（kind=generalized-recipes，按行内容选择——有物品+流体输出、chance 表面）→ core 生成代码 → neoforge datagen JSON；值逐字 L775–L815。
4. ✅ Oil 按 legacy 流体名解析：009 脚本 legacy-name 回退（生成器走显式 gt6modern:oil id，无需扩展——简报预设的「生成器只支持 material 绑定」实际不成立于 ReviewedContentGenerator 本体，存在于仲裁脚本的 fluidByMaterial 检查，已在脚本处最小扩展并在此说明）。
5. ✅ 测试：材料身份锁定（CoalFamilyMaterialsTest）+ 逐行配方断言（CokeOvenGeneralizedRecipeBatchTest）+ 三账本锁计数更新 + 生成器确定性双跑（测试内两次 generate 全等 + verifyReviewedContent 入 check）。
6. ✅ LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（D087）更新；ASSET_PROVENANCE 补 6 张贴图。
7. ✅ `gradle test build` 全绿；仓库身份提交（Codex）。
8. ✅ 边界：不碰世界生成本体、不注册 gem/chunkGt/billet/oreRaw/block* 形态、不迁 24 条 form-pending 行、不碰 R1 动态域。
9. ⚠️ 唯一超出简报字面的必要扩展：`crushed_tiny` 形态与 `MaterialKind.SIMPLE`——简报说「15 条核心行应转为可迁移」，其中 5 条（L782/798/810/812/814）输入是 crushedTiny，11 形态目录中没有该形态；不注册则 15 条目标无法达成，注册则恰是简报排除清单之外的形态（排除清单未含 crushedTiny）。SIMPLE 是 Asphalt 无 mcfg 的诚实表示（伪造组分违反「不得自造」）。两者均已记入 D087。

### 2. 偏离与原因

- 简报第 4 点把「material 绑定流体解析」归给「批 D2 的 generalized 生成器」：实际 ReviewedContentGenerator 接受任意 `gt6modern:` 流体 id（正则校验），无 material 绑定逻辑；真正按 material 绑定解析流体的是 009 仲裁脚本（fluidByMaterial）。故 legacy-name 扩展落在 009 脚本（最小改动），生成器仅补 coke_oven/材料/形态白名单与空流体侧序列化。属简报措辞与代码现状的轻微错位，非执行偏离。
- 008 重跑出现 4 行重分类（material→item-input）、009 出现 1 行（material→item-symbol，vanilla L682）：均为材料解锁后「下一个真实阻塞项」浮现的诚实结果，账本与测试如实记录（未伪装成不变）。
- 提交为单提交（简报未要求拆分；批 D2 曾拆两提交因其含独立目录扩展+迁移两阶段，本批材料与配方互为前提，一体交付）。

### 3. 已知风险点（最可能被挑战的 1–3 处）

1. **coal/lignite/oil_shale 的 ORE_FORMS 涟漪**：为使 crushed/crushedTiny 输入物品存在，三材料带 ORE_FORMS → 宿主注册 6 个矿石方块（+blockitem/模型/战利品表）。简报说「不碰世界生成本体」——我没有加任何 vein/放置，但「注册矿石方块」是否被审查者视为越界（尤其 coal_ore 与 vanilla 同名不同 id）值得复核。已 grep 确认 ORE_FORMS 消费点仅矿石方块族与测试。
2. **asphalt 的 FURNACE_SMELTABLE**：legacy FURNACE 标签的忠实映射；因无 INGOT_FORMS 不进熔炉镜像候选集（测试锁定 {copper,tin,bronze} 未变）。但若后续给沥青补 ingot 形态，该测试会红——这是预期行为（批 E 自审 5 同款语义）。
3. **crushedTiny 的 5 条迁移行依赖本批新增形态**：若审查者认为「不注册新形态」是简报的绝对边界（简报原文只排除 gem/chunkGt/billet/oreRaw/block*），则这 5 行应降级为 form-pending、迁移数变 10。我的读法是排除清单穷尽了「本批不做的形态」，crushedTiny 是达成「15 条可迁移」目标的隐含前提。

### 4. 改进建议（对简报/规范/流程）

1. 简报第 2 点「除非其形态恰在本批注册」与本批新增 crushed_tiny 的关系宜显式写明（本次靠排除清单反推 + D086 的「首迁候选」语境判断）。
2. 简报第 4 点对「生成器」的指称建议改为具体类/脚本名（ReviewedContentGenerator vs generate-deformation-vanilla-resolutions.ps1 的 fluidByMaterial），避免实现者重复排查。
3. 仲裁脚本的 $modern 硬编码映射已在三个脚本三处复制（CONVENTIONS §8.6 的老问题），建议下批抽出共享材料表（ps1 内 dot-source 单一 json），否则每次材料批都要三处同步 + 三次重跑。
4. 计数锁测试的更新量（本批 15 处）建议在 CONVENTIONS 里注明「材料批的预期涟漪面 = 全部计数锁测试清单」，方便实现者一次定位。

# Task 6（批 E）报告 — 形变矩阵 + vanilla 交互批

## 状态

DONE_WITH_CONCERNS — 单提交 `a912fba`；`gradle test build --rerun-tasks`（gradle.bat 9.2.1 直连，`GRADLE_USER_HOME=.tmp\gradle-home`）BUILD SUCCESSFUL（47 tasks）。**本批迁移配方数为 0**：对形变 + vanilla 交互域全部 998 个 T120 调用点的穷尽核查证明，在当前 core 模型（仅 material/form 物品 I/O、11 形态、32 材料、water/steam/distilled_water 流体）下**没有任何一行静态条目可表达**——简报预设的「Other.java 中 ingot→plate 的 Bender/Lathe 静态行」在 pinned legacy 中并不存在：金属形变矩阵本体（Bender/Lathe/Wiremill/RollingMill/Anvil 等）全部由 `Loader_Recipes_Handlers.java` 的动态 `RecipeMapHandlerPrefix` handler 注册（R1 边界，简报明令不碰），Other/Extruder 的静态行则被未注册输出形态、`IL.*`/`ST.make` 独立物品 I/O、石系材料三重阻塞。按「宁少勿凑数」不硬凑，交付仲裁账本 + vanilla 改写清单 + 熔炉镜像候选集锁定（D083/D084）。

## 迁移清单（batch-005：未创建）

零条。决策记录于 D083：`migration/reviewed/` 未新增文件；009 账本 `reviewedBatch = null` 并被 `DeformationVanillaResolutionLedgerTest` 锁定。逐类证据：

- **形变矩阵本体**（ingot→plate/stick/bolt/foil/gearGt）：`Loader_Recipes_Handlers.java` L175–L295 的 `RecipeMapHandlerPrefix` 注册（Anvil ingot→plateDouble、RollingMill ingot→plate、Wiremill stick→wireFine 4 等）——运行时 Prefix×~800 材料展开，R1 rule-DSL 批（简报边界）。
- **Other.java Mixer 合金行 L53–L100**（dust Cu3+Sn1 → `IL.Compound_Bronze.get(36)` 等）：extractor 判 dynamic-argument（裸别名 `dust.mat(...)` + `tPrefixA` 循环）；即使静态化，输出是 `MultiItemRandomTools` 独立物品（每个 U9 材料量、熔炉 1:1 出 nugget），注册通用 `compound` 形态会为全部 DUST_FORMS 材料凭空造物品（语义发明），不迁。
- **Extruder 静态行**（Module 生成器 × `IL.Shape_*` 模板，石板/石杆/石齿轮）：输入是 `IL.Module_*`/`ST.make(Blocks.stone)` 物品符号（0 数量模板语义批 A 已建模，但 Shape/Module 是具体物品而非 material-form，模型无法承载），输出材料 Blackstone/Basalt/Stone 未注册、形态 plate/stick/bolt/gearGt 未注册——「优先实战模板语义」因此无法在本批落地。
- **Furnace GT 直加项**：静态行仅有 ANY.Clay 循环（clay/ceramic 未注册）；dust→ingot 直加全部经 `Listener_Furnace_Smelting`（动态监听器）。更根本的阻塞：1.21.1 vanilla smelting JSON 的 result 无法携带 data component，组件背书的 `gt6modern:form_dust`/`form_ingot` 单物品+`MATERIAL_ID` 身份既不能按材料过滤输入、也不能在输出保材料身份（D083）。
- **唯一全形态匹配行** Other.java L122（`dust Obsidian + dust tMat → dust RefinedObsidian`）是 tMat 循环行且材料未注册。

## 仲裁统计（migration/resolutions/009-t127f-deformation-vanilla-recipes.json）

998 条（Other 416 catalog + 165 addrecipex-only / Extruder 175 / Furnace 7 / Vanilla 71+27 addrecipex-only 的 T120 inventory 键全集），生成器 `tools/migration/scripts/generate-deformation-vanilla-resolutions.ps1`（幂等：两次运行 SHA-256 相同）：

| 决策 | 条数 |
|---|---|
| T127F-E/dynamic-handler（R1） | 479 |
| T127F-E/no-catalog-extraction（addRecipeX ST.array 多输入行，批 B 提取器不产出） | 192 |
| T127F-E/form-pending（plate/stick/bolt/foil/gearGt/wireFine/toolHead*…） | 131 |
| T127F-E/item-symbol-pending（IL.Shape_*/IL.Module_*/IL.Compound_*/ST.make） | 137 |
| T127F-E/material-pending | 38 |
| T127F-E/circuit-selector-pending（ST.tag） | 20 |
| T127F-E/fluid-not-in-catalog-pending | 1 |
| T127F-E/migratable-not-yet-selected | **0**（测试锁死） |

pendingFormTokens 清单由四个域文件的 `X.mat(/X.dat(/OP.X.` token 减 coreForms 与循环变量推导固化（70 项）。

## vanilla-changes 清单摘要（migration/generated/vanilla-recipe-changes.json）

新 `VanillaRecipeChangesGenerator`（tools/migration，`generate|verify` 双模式，接入 `check`）解析 pinned legacy 六个 loader（Vanilla/Other/Woods/Food/OreDict/Temporary）的全部 `CR.remove` / `CR.shaped|shapeless` 调用点：

- **delete 82**：`CR.remove` 网格删除（reeds→sugar_cane、bone、quartz×coal 合金系、Other L354–L394 双尘合金网格族等），每条含 change id、legacy file:line、网格槽文本、dynamic 槽标记、1.7.10→1.21.1 物品映射。
- **modify 38**：`DEL_OTHER*` 旗标替换（bucket L79/81、anvil、compass、clock、iron door/bars、压力板/炼药锅/漏斗 tStack 动态替换等），含 deleteFlags、输出物品与 `inferredVanillaRecipeIds` 锚（16 个有稳定 1.21 配方 id 的输出）。
- **add 91**：vanilla 输出新增（paper、furnace、glass_bottle、glowstone、石英系等）。
- 另计 336 条 GT 材料形态输出、无 DEL 旗标的合成调用为显式 out-of-scope（后续 crafting 批）。未映射 token 保留原拼写；清单头部 `scopeNote`/`furnaceMirrorPolicy` 记录 D083/D084 策略。两次生成 SHA-256 相同。

## 与 smelting JSON 的关系（需求 2 说明）

旧版 GT6 熔炉 = vanilla 表（`RecipeMapFurnace` 镜像 + 删除全部 OreDict 可解析行）+ GT 直加项（Listener 重加 dust→ingot 等 + ANY.Clay 循环）。现代镜像的载体应为 `data/gt6modern/recipe/smelting/*.json`（vanilla SmeltingRecipe），但 1.21.1 smelting result 不携带 data components——`form_dust`/`form_ingot` 是组件背书单物品，输入无法按材料过滤（ingredient 无法测 MATERIAL_ID 值以产出正确 ingot）、输出会丢材料身份。故镜像整体延后（D083）；`FurnaceMirrorCandidateTest`（core）锁定未来镜像批的候选集 **{copper, tin, bronze}**（FURNACE_SMELTABLE ∩ dust ∩ ingot；iron 被 NEVER_FURNACE 排除；gold 当前目录无该 tag，一并锁定，属后续材料批决策点）。

## 旧版引用（已逐行核对）

- `gregtech/loaders/c/Loader_Recipes_Handlers.java` L175–L186（Anvil ingot→ingotDouble…/plate→plateDouble…/stick→stickLong）、L187–L199（chunkGt→plateTiny+scrap 带 chances(10000,9000)）、L208–L214（AnvilBendBig/Small：plate→plateCurved、stick→spring/foil×2+scrap）、L262–L295（RollingMill ingot→plate、nugget→plateTiny；Wiremill stick→wireFine 4 等；RollBender plate→plateCurved）——形变矩阵真身，全动态。
- `gregtech/loaders/c/Loader_Recipes_Other.java` L53–L100（Mixer 合金行）、L122–L129（Injector/Compressor RefinedObsidian）、L354–L394（CR.remove 合金网格）、L776–L804（CokeOven Coal/Lignite）。
- `gregtech/loaders/c/Loader_Recipes_Extruder.java` L44–L165（Module_Stone/Basalt/Blackstone_Generator × Shape_Extruder_*/Shape_SimpleEx_* 全矩阵；wax/glass/Sn 循环段）。
- `gregtech/loaders/c/Loader_Recipes_Furnace.java` L53–L59（OreDict 行删除）、L60–L121（vanilla 表遍历 + 反向 Mortar/Shredder/Sifting）、L124–L140（ANY.Clay 直加）、L143–L170（Listener_Furnace_Smelting：TD.Processing.FURNACE 门控、mTargetSmelting→mTargetSolidifying 链、UT.Code.units 折量、dust 族 mExp=F→0 XP）。
- `gregapi/util/CR.java` L55–L100（RECIPES_TO_DELATE、CLASSES_NATIVE/SPECIAL、stopBuffering 网格扫描删除）、L129–L148（DEL_OTHER_RECIPES/_IF_SAME_NBT/_SHAPED/_NATIVE、DEL_IF_NO_DYES 旗标语义）。
- `gregtech/items/MultiItemRandomTools.java` L64–L70（Compound_* = U9 材料量、add_smelting 1:1 nugget）。
- `gregapi/recipes/maps/RecipeMapFurnace.java`（vanilla 表镜像，勘察 §3 佐证）。

## 行为保留

- 998 条调用点的 provenance（catalog id → 旧文件:行号）全部落入 009 账本（sourceEntryKey + evidence + testEvidence），值域信息（EUt/duration/flags）保留在 recipe-catalog 引用链上。
- vanilla 改写清单逐条保留 legacy 网格/输出原文（无猜测改写），映射与配方 id 锚仅在 1.21 有稳定对应时给出。
- 熔炉镜像候选集与 legacy TD.Processing.FURNACE 语义对齐（dust→ingot、0 XP；iron NEVER_FURNACE 排除）。
- 确定性：009 脚本、vanilla-changes 生成器均两次运行 byte-identical；semantic coverage generate→verify 独立调用通过。

## 有意差异（D083/D084）

- 0 条迁移 vs 简报 20–60 目标（上述穷尽证据；宁少勿凑数）。
- 不实现运行时 crafting 改写（旧版 stopBuffering 全表扫描无现代等价物）；datapack 落地（在 gt6modern datapack 内 override/delete minecraft 配方 id、逐 id 决策含 ConfigsGT.RECIPES 可配置项取舍）延后到实现批（D084）。
- vanilla-recipe-changes 的 id 推断只覆盖有稳定 1.21 锚的输出；网格锚定删除以 legacy 网格文本为权威。
- 熔炉镜像延后至组件可承载的物品身份方案（per-material 物品 id 或自定义 component-aware 配方处理）。

## 测试清单与结果

- migration-tools 新增 `DeformationVanillaResolutionLedgerTest`（5 用例：summary==entries 且总数 998、逐桶计数、addrecipex↔no-catalog-extraction 关联、四个域文件覆盖唯一性、Extruder L44/Mixer L53/Injector L127/Furnace L71 抽查、generator 与未建 batch-005 记录）；`VanillaRecipeChangesGeneratorTest`（5 用例：确定性+tracked 校验、schema 不变量（唯一 id、modify⇒DEL 旗标、add⇒无旗标、minecraft id 形态、锁定 82/38/91+336）、id 锚统计、reeds/bucket/压力板抽查、D083/D084 策略注记）。
- core 新增 `FurnaceMirrorCandidateTest`（3 用例：候选集 {bronze,copper,tin}、iron NEVER_FURNACE 排除、gold 当前无 tag 排除）。
- 验证命令：`:migration-tools:generateVanillaRecipeChanges`×2（SHA-256 相同）；009 脚本×2（SHA-256 相同）；`:migration-tools:generateSemanticCoverage`→`verifySemanticCoverage`（--rerun-tasks，SUCCESSFUL）；`gradle test build --rerun-tasks` → **BUILD SUCCESSFUL**（含 `verifyVanillaRecipeChanges` 入 `check`）。
- 语义覆盖账本重生成：recipes 类目 partial 711→1709（+998）、unreviewed 2458→1460（-998）；全局 partial 2999 / unreviewed 21949 / coverage 1432 bp。

## 文档更新

- `docs/DECISIONS.md`：D083、D084。
- `docs/LEGACY_MAPPING.md`：形变/vanilla 域仲裁行 + CR 改写清单行（KEEP_LOGIC/TRANSLATE_MODEL/DROP_PENDING）。
- `docs/PARITY_MATRIX.md`：新增「Deformation + vanilla interaction migration」行（CORE_MODEL/M5）。

## 提交

- `a912fba`（main）— 14 files changed, 23,337 insertions(+), 1,015 deletions(-)：009 账本（10,501 行）、vanilla-recipe-changes.json（2,961 行）+summary、生成器/脚本/gradle 任务、三组测试、D083/D084、LEGACY_MAPPING/PARITY_MATRIX、coverage 重生成。
- HANDOFF.md 的未提交改动系父会话既有内容，未纳入；`.superpowers/`、`.tmp/`、`docs/PLANS/` 为既有未跟踪目录，未动。

## 自审

1. **0 条迁移是本批最大风险点**：简报明确 20–60 目标与「batch-005 迁移」。本实现以逐行证据（含唯一的全形态匹配行 L122 的循环/材料阻塞、Compound 物品的 U9 语义、1.21.1 smelting result 无 component 的平台事实）支撑「零可表达」结论，并由账本 `migratable-not-yet-selected=0` 测试锁死。若审查者认为应通过目录扩展凑数：plate/stick 形态扩展在本域解锁的静态行为零（矩阵是动态 handler），compound 形态扩展则是语义发明——两者都应是 R1/物品身份批的决策，而非本批。
2. **简报与 legacy 实际布局的偏差**：简报把「Bender/Mixer/Lathe 金属形变行」归于 Loader_Recipes_Other.java；实际 Other 只有 Mixer 合金行（输出 Compound 物品），Bender/Lathe 家族在 Handlers（动态）。报告与 D083 已如实记录该偏差。
3. **no-catalog-extraction 桶（192 条）本质是提取器缺口**：addRecipeX（ST.array 多输入）行不被批 B 提取器产出。账本将其显式命名而非伪装成 dynamic-handler，是为后续静态多输入提取批留的诚实接口；但意味着这 192 行的值域（EUt/duration）目前无 catalog 锚，evidence 只有行号。
4. **vanilla-recipe-changes 的 id 映射是人工策展表**（~120 token + 16 配方 id 锚）：未映射 token 保留原拼写且 schema 测试放行 `unmapped:` 前缀；若后续批要求全覆盖需扩表。dynamic 替换输出（tStack）只记 unmappedLegacyItem。
5. **FurnaceMirrorCandidateTest 锁定的 gold 行为是「当前目录无 tag」而非 legacy 语义结论**：legacy 中 MT.Au 是否 FURNACE 属 T120 材料目录批次决策，测试注释已声明；若后续材料批给 gold 补 tag，此测试会（应当）红。
6. **semantic-coverage-ledger.json 巨量 diff（9,494 行变动）**：纯 009 并入引起的重分布，无手改；verify 任务与 `--rerun-tasks` 全量重跑已覆盖「gradle 输入缓存盲区」（前批自审 6 同款问题）。
7. **qa/run-acceptance.sh 未动**：本批无运行时配方变化（processing/fluid 计数不变 16/24），无需新断言；专服断言沿用既有。

## 下一步（不实现）

按 recce 分批：批 F（进度链可达性校验 + 动态域收口）或先行物品身份/静态多输入提取批（解锁 192 条 addRecipeX 与 Extruder 模板语义的前提）。

---

# 修复报告（task-6 review 两条 Important）

## Important-1（D083 理由勘误）— 已修复

- **事实修正**：原 D083/报告/清单 `furnaceMirrorPolicy` 声称「1.21.1 smelting JSON result 不能携带 data component」不实——自 1.20.5（含 1.21.1）配方 result 走 ItemStack codec，支持 `components` 字段。真实且充分的阻塞在**输入侧**：vanilla smelting ingredient 只按 item id/tag 匹配、无法按组件值过滤，组件背书单物品 `gt6modern:form_dust`/`form_ingot` 无法按 MATERIAL_ID 路由（铜尘会熔成任意材料的锭）。
- **落点**：D083 追加 Correction 段（比照 D080 先例）；`VanillaRecipeChangesGenerator` 的 `scopeNote`/`furnaceMirrorPolicy`/类 javadoc 改写为输入侧理由并注明 result 侧自 1.20.5 支持组件（清单已再生成，`fullManifestGenerationIsDeterministic` 测试即二次运行校验）；`FurnaceMirrorCandidateTest` javadoc 同步改写。延后结论不变。

## Important-2（CokeOven 误桶）— 已修复

- **问题**：全常量静态 CokeOven 煤系族（`Loader_Recipes_Other.java` L775–L815，实为 39 行：Coal 15 + Lignite 15 + Oilshale 9；审查报告引述的 L776–L798/24 条是截断 grep 的近似）被批 B 提取器的 dynamic-argument 旗标连坐进 dynamic-handler/R1 桶。
- **修复**（009 脚本，批 C Pyrotheum 先例）：rescue 规则——receiver 为 RM.CokeOven 且每个 dynamic 实参都是「已知前缀 `.mat(MT.X, n)` 字面量」（coreForms ∪ pendingFormTokens 白名单，排除 tPrefixA/tMat 等循环变量）的行进入静态阻塞管线；evidence 附 `Rescued static row` 标记；correctionNote 记录修正与残余同类行（估 ~165 条 Nanofab/Massfab/Mixer-alloy 等，留后续批）。
- **重新分类**：39 行 → 24 form-pending（gem/chunkGt/billet/oreRaw/blockRaw/blockIngot/blockGem 前缀行）+ 15 material-pending（nugget/ingot/crushed/crushedTiny/dust 核心形态行，阻塞材料 Coal/CoalCoke/Lignite/LigniteCoke/Oilshale/Asphalt；Creosote 与 Oil 流体绑定在 T127C 目录可解析）。总 998 不变、migratable 仍 0。
- **计数变化**：dynamic-handler 479→440、form-pending 131→155、material-pending 38→53；其余桶不变。
- **该族定位**（已记入 D083 Correction / 009 correctionNote / LEGACY_MAPPING / PARITY_MATRIX）：煤系材料入目录后本域最干净的首批迁移候选。

## 修复后验证

- 009 脚本幂等重跑两次 SHA-256 相同；`generateVanillaRecipeChanges --rerun-tasks` 再生成（policy 文本变更）后 `verify` 过；`generateSemanticCoverage --rerun-tasks` → `verifySemanticCoverage --rerun-tasks` 均 SUCCESSFUL；`gradle test build --rerun-tasks` 全绿（见下方提交）。
- 测试同步：`DeformationVanillaResolutionLedgerTest` 计数更新（440/155/53）+ 新增 `rescuedCokeOvenFamilyIsLocked`（39=24+15 逐行范围断言）+ CokeOven 抽查（L776 material-pending 含 Coal 与 Rescued 标记、L775 form-pending）+ correctionNote 断言（Important-2/CokeOven/ingredient）；`ledgerRecordsItsGeneratorAndBatchOutcome` 增补。

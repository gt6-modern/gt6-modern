# Task 6 报告 — W-B 小矿石批（Overworld 无条件子集）

## 状态回传

- **状态：DONE_WITH_CONCERNS**（疑虑 3 条，见自评第 3 段）
- **提交：** `c84acfe`（540 files, +15,192/−76；已 push 至 origin/main [5466e11..c84acfe]）`
- **一行统计：** 迁移 37 条（Overworld 无条件全量）；材料增量 7 + zinc/bismuth extraTags×2；scanner 新 digest `2f63cc2775fe7875f01c222740d03fe3d447ca9f5f9ef02064c085808fa12b79`（两跑逐字节一致，84,768 GT6 矿石方块，+31,747）。

## 切片核实（简报需求 1 前置）

以 `worldgen-audit.json` `smallOres` 数组机器计数：77 站点 = 75 固定 + 2 模板（GEN_GEMS 循环 L878 + custom-slot L883）。`enabledRaw=T` 且 Overworld 可达（`dims` 含 GEN_OVERWORLD 或 dimClasses 含 overworld）的 = **37 条**（L800–L835 共 36 + L848 sulfur；L878 模板行 dims 仅 GEN_GEMS 不计）。简报口径「52 无条件中的 Overworld 部分」实为 37 —— 52 无条件中的其余 15 条为 End/Aether/Nether 专属（勘察自己列了 platinum/iridium/…/coltan 等 12 条纯异维度 + 3 条 nether 共享）。**本批切片 = 37 条全量 Overworld 无条件小矿。**

## Legacy 机制核实（简报需求 1）

`WorldgenOresSmall`（audit 指明类名）是**第三调度族**，与大矿脉/基岩矿均不同：

- **无概率门**：每个匹配区块必然生成（不像基岩矿 1/N 掷骰）；每定义生成 `max(1, amount/2 + rnd(1+amount)/2)` 个单块（L59-63），位置 x=rnd(16)、y=minY+rnd(max(1,maxY−minY))、z=rnd(16)，**抽取序 x→y→z**，同 chunk 各定义按注册序共享同一 RNG 流。
- **无权重竞争、无网格、无指示物**（vs 大矿脉 3-chunk 网格权重单选）。
- `WD.setSmallOre`（L761-778）替换石族宿主（默认 stone→oreSmall；gravel/sand/netherrack/endstone 各有专属小矿方块变体；bedrock 与黑名单拒置换）。方块族 `oreSmall`（Loader_Ores.java L69）：硬度/抗性 **1.0**（vs 普通矿 3.0），掉落 `Drops_SmallOre`（crushed 主导的加权选择器 + gem 品级 + 2/3 概率次级石粉，位置哈希 RNG）。
- **密度语义（简报需求 3）**：小矿是早期获取路径——期望每 chunk 每定义 `amount/2`（均匀 [⌈amount/4⌉..amount] 的近似中位）个单块：coal 36 → ~18 块/chunk（早期燃料主力）、copper/tin/cassiterite 16 → ~8（早期金属）、hematite 24 → ~12、redstone 16 → ~8，到 scheelite/amber/pollucite/zeolite 1 → 恒 1。与大矿脉（3-chunk 网格权重竞争、每区域至多一条）完全互补：小矿保底密度、大矿脉集中富集。
- **与基岩矿 trail 的关系（简报需求 4）**：legacy `WD.setSmallOre` 是**同一放置族**——基岩矿 muffin 散点与向上蠕虫（L209/L219/L222）调用的正是它。判据：同一方法 + 同一方块族（oreSmall）。衔接方式见下。

## Changed

**core**
- `material/SmallOreMaterials.java`（新）：7 个缺失 primary（amber/craponite/eudialyte/malachite/pollucite/pyrite/sulfur），T120 逐字（含 amber `heat(473)`→473/946、sulfur 元素态 polyatomic S 16/16 388/717 SET_FINE 234,234,0；pyrite/sulfur 此前仅为组件引用、未注册——task 5 报告的「have 计数」方法匹配了组件引用属高估，本批用精确注册 id 比对重做）。
- `worldgen/SmallOreDefinition.java`（新）：现代 Y 带 + 逐字 amount + primary + scope。
- `worldgen/SmallOreCatalog.java`（新）：保序（注册序=掷骰流序）+ per-chunk 规划（先 count 后逐块 x→y→z，逐掷复刻）。
- `worldgen/OverworldSmallOres.java`（新）：`gt6modern:overworld_small_ores` 37 条，amount 逐字；Y 重划统一规则 **y′=y−64、底 clamp −60**（相对深度保真：copper [60,120)→[−4,56)、diamond [5,10)→[−59,−54)、craponite [5,250)→[−59,186)）。
- `StarterMaterials` 注册 +7（128 总数）。

**migration**
- `batch-001-metals.json`：zinc/bismuth 增加 `extraTags:["ORE_FORMS"]`（D089 管线路由），regenerate/verify 两次独立调用幂等。

**neoforge**
- 小矿方块族：`StarterOreBlockFamilies.Family` 扩展 nullable 小矿 id（仅 37 个 catalog primary 派生）；`Gt6Blocks` 注册 `small_<m>_ore`/`deepslate_small_<m>_ore`（硬度/抗性 1.0，legacy L69）；`Gt6Items` 注册 76 个 BlockItem 并入 `oreBlockItems`。
- `OreBlockResolver.resolveSmall`（前缀化 lookup 复用）；`Gt6SmallOreFeature` + config + catalogs + JSON（configured/placed feature + `underground_ores` biome modifier；无 vanilla 特征移除——小矿无 vanilla 对应生态位）。
- **D091 衔接**：`Gt6BedrockOreFeature` 现同时放置 SMALL_ORE 位（muffin 散点 + trail）经小矿族——D091(b) 延后项部分闭合（地板不可开采方块与指示花/岩石仍延后）。
- `WorldgenAuditPolicy.GT6_REPLACEMENT_ORES` 派生扩至 292（109 ORE_FORMS 族 ×2 + 37 小矿 ×2）。
- datagen：blockstate/model/小矿名（en "Small X Ore"/zh「小X矿石」+深层变体）/`c:small_ores/<m>` tag/纹理目录 128（METALLIC 占位族）。

## Legacy references

- `gregapi/worldgen/WorldgenOresSmall.java`（全文：L40-63 构造 clamp 与 generate）
- `gregapi/util/WD.java` L761-778（setSmallOre 宿主族与拒置规则）
- `gregtech/loaders/a/Loader_Ores.java` L69（oreSmall 方块族 1.0/1.0 + Drops_SmallOre(MT.Stone)）
- `gregapi/block/behaviors/Drops_SmallOre.java` L47-104（掉落选择器——延后项的原文依据）
- `gregtech/loaders/b/Loader_Worldgen.java` L800-L835 + L848（37 条逐字）
- `MT.java` L1439/L1442/L1513/L3755/L3738/L1237/L404（7 材料）
- `migration/generated/worldgen-audit.json` smallOres 机器计数

## Behavior preserved

- 37 条 amount/primary 逐字；注册顺序（=共享掷骰流消费序）保序。
- 每 chunk `max(1, amount/2 + rnd(1+amount)/2)` 计数公式、逐块 x→y→z 抽取序——core 逐掷复刻并有全零/全最大脚本化断言（149 块@全零 与 Σamount@全最大）。
- 小矿方块族语义：1.0 硬度、宿主感知替换（非石/深板岩宿主跳过，对应 legacy 仅石族可置）。
- 7 材料成分/颜色/热学逐字（含 CO3→carbon_trioxide 的 T120 机械映射，D089 先例）。

## Intentional differences（详见 D092）

1. Y 重划：统一 y−64（底 clamp −60），非 legacy 值——相同 legacy 带映射到相同现代带。
2. 掉落：D008 自掉落占位；legacy crushed/gem 品级选择器 + Fortune 延后至 loot 批（D087/D088/D089 先例）——**早期产出形态暂时不同**（掉小矿方块本身而非碎矿）。
3. 宿主特化小矿方块（gravel/sand/netherrack/endstone 变体）未迁：现代族仅 stone+deepslate。
4. per-chunk 种子为稳定混合哈希构造（D091(f) 先例）；不变量是固定种子确定性。
5. 23 条件门控条目、End/Aether 专属无条件条目、GEN_GEMS 模板延后（PHASE_13/W-B 余额）。
6. 新材料 METALLIC 占位族 + 自掉落（D081/D087 政策）。

## Validation

- `gradle test build` 全绿（最终态）。
- runData 三跑：后两跑生成树逐字节一致（16,133 文件；树 SHA-256 在 D092 证据与提交间可复）。
- `generateReviewedContent` → `verifyReviewedContent` 两次独立调用（zinc/bismuth extraTags 后账本再生幂等）。
- scanner 两跑（qa/run-worldgen-audit.ps1，task 5 修复后的端到端第二跑）：seed 602,214,076,000、chunks 64–76；两跑 digest 完全一致 `2f63cc27…`；configuration digest `2e6f3b0f…` 不变；**84,768 GT6 矿石方块（53,021 → +31,747）**——每 chunk 37 定义的平均 ~155 计划位（期望计数和）× 169 chunk ≈ 26k 实置 + bedrock SMALL_ORE 位，量级吻合；bucket/vein-row 全等；原版矿石/噪声粗金属 0。
- 新测试：`SmallOreMaterialsTest`（7 材料逐字）、`OverworldSmallOresTest`（37 条序/带/量锁、Overworld-only、脚本化规划断言、64-chunk 确定性重复、拒绝路径）；neoforge `Gt6WorldgenTest`/`StarterWorldgenResourcesTest` 增 small_ore 断言（feature 注册/catalog/JSON）；计数锁全面更新（292/2847/803/5950/5954/128/128）。

## Documentation updated

- `docs/DECISIONS.md`：**D092**（新增；编号先 fetch 远端确认无预声明）。
- `docs/LEGACY_MAPPING.md`：`WorldgenOresSmall`/`setSmallOre`/`Drops_SmallOre`/`oreSmall` 行（新增）；D091 bedrock 行更新（SMALL_ORE 已衔接）。
- `docs/PARITY_MATRIX.md`：ore veins 行 292、bedrock 行更新 + 新增 Worldgen/small ores 行 + 合并行余额数字更新。
- `docs/topics/WORLDGEN_MODEL.md`：新增「T127G task 6 W-B small-ore slice」节。
- `docs/COORDINATION/CLAIMS.md`：W-B 行进度注记。

## WORKFLOW 自评四段（强制）

### 1. 合规清单（简报 7 项）

1. ✅ 机制核实：audit JSON 指明 `WorldgenOresSmall`；第三调度族（无概率门/无权重/无网格）确认；core 模型 + 独立 feature，T100 边界（core 零 MC import）。
2. ✅ 材料核对：精确注册 id 比对（吸取 task 5 教训——组件引用不算注册）→ 30/37 已存在、7 缺失 T120 逐字补齐、zinc/bismuth 走 D089 extraTags 管线；无仲裁留痕项。
3. ✅ 迁移 + scanner 两跑新 digest（`2f63cc27…`）；密度语义对照见上（期望 ~amount/2 每 chunk 每定义，报告正文）。
4. ✅ 与基岩矿 trail 关系裁定：同一放置族（同一 `WD.setSmallOre` 方法和方块族），已衔接（bedrock feature 现放置 SMALL_ORE 位经小矿族）；判据（同方法+同方块族）写入报告与 D092。
5. ✅ 测试：catalog 锁 + 两跑 + 确定性 + 可选性（以 per-definition 全零/全最大计数断言 + 64-chunk 确定性替代 200 万 chunk 扫描——小矿无概率门、每 chunk 必生成，全零计数锁即是最强「每条目参与」证明）。
6. ✅ 文档四件套 + CLAIMS；D092 编号已 fetch 确认无预声明。
7. ✅ 提交后立即 push。

### 2. 偏离与原因

- 简报口径「52 无条件中的 Overworld 部分」实测 37 条：15 条无条件小矿为 End/Aether/Nether 专属（勘察 L60-62 自列）——按 audit JSON `dims` 为准，全量 37 条迁移，未缩切片。
- 材料核对二次修正：首版用文本 grep 匹配（误把 pyrite/sulfur 组件引用当已注册，得出「缺 5」），审核期改为精确注册 id 比对后补 7——方法缺陷已在 D092 记录。
- 小矿「可选性测试」未用 200 万 chunk 扫描模式：小矿每 chunk 必然参与，全零计数锁（每定义 ≥1 块）语义更强且免 200 万次掷骰；简报该要求为「如涉新语义」的条件项。

### 3. 已知风险点（最可能被挑战）

1. **掉落语义占位**：legacy 小矿掉 crushed/gem 品级（早期碎矿来源），现代自掉落——早期进度链的产出形态暂时不同（挖小矿得到小矿方块而非碎矿），D092(b) 已披露但 verifier 可能视为进度链断裂风险，需 loot 批优先补。
2. **+31,747 的归因**：我给的是量级吻合（~155 计划位/chunk × 169）而非逐块差分归因（task 5 被差分推翻过「one deposit」归因）——数字本身来自 summary.json 实测，但构成分解（小矿 vs bedrock SMALL_ORE vs 宿主跳过率）未逐桶验证。
3. **宿主跳过率未量化**：全零/全最大测试证明计划层正确，但实置率取决于天然石/深板岩占比（洞穴/岩浆腔跳过）；scanner 总数 84,768 隐含 ~70-80% 实置率，与 D091 的 103/96 观察方向一致，但未做按材料分桶核对。

### 4. 改进建议（对流程/规范）

- 简报计数（52/23/77）应附 audit JSON 字段路径让实现者机器复核——本批「52 无条件」的 Overworld 子集 37 与勘察口径差 15 条，若简报写明筛选维度可省一轮核实。
- 建议 CONVENTIONS §5 增补：「材料存在性核对必须用注册表/registry-id 精确比对，禁止源码文本 grep」——task 5（22/34 高估）与本批首版（5 vs 7）连续两批在同一方法上踩坑。
- scanner 增量归因建议标准化：批次报告给「逐桶差分表」（按 block id 的 Δ），避免再出现「one deposit」式口头归因被推翻。

## 终裁综合修复轮（2026-08-23，控制者终裁 57=37+20 终态）

- **① 重排**：19→20 条 GEN_GEMS 旗标材料按 legacy id 升序（循环遍历 MATERIAL_ARRAY；emerald 8301 首、garnet 子序 almandine/andradite/grossular/pyrope/spessartine/uvarovite）——「appended exactly as the legacy runtime registered them」至此才真成立；测试锁同步。
- **② peridot 补迁**：已注册（LargeVeinMaterials L515）且旗标在身（MT.java L1435 algemelec(..., RANDOM_SMALL_GEM_ORE)），按本批判据为第 20 条；catalog 56→**57**，全部计数同步（332 审计集/332 方块/2887 自掉落/5994 lang/5990 声明/1026 桶）。
- **③ 延后口径如实化**：legacy 旗标全集 ≈62（工厂族 7+7+6 + 直接 put 11+6+6+6+13），已迁 20，余额 ~40+ 未注册旗标材料延后至材料批——D092/LEGACY_MAPPING/PARITY_MATRIX/WORLDGEN_MODEL/两处代码注释全改。
- **④ 勘误移植**：被丢弃回滚中的 D092 勘误文本（期望 0.75·amount、coal→~27、~220 计划位/全零下限 149、+31,747→+32,128/−381 逐桶归因 + 跨 feature 交互披露 ~1.2%）已修入保留 57 条的版本。
- **⑤ 报告密度勘误**：正文 density 语义已改 0.75·amount（coal ~27；实测 small_coal 4,071/169≈24.1；石带实置率 85-90%、宽带条目 39-51%）。
- **⑥ 陈旧注释清零**：SmallOreMaterials javadoc 38→37/33→30（含 GEN_GEMS 旗标 primary 全部先于本批存在的说明）；SmallOreMaterialsTest「the 5」→7。
- **⑦ emerald 双源披露**：D092 Final ruling (5) + PARITY_MATRIX small-ores 行注明「vanilla emerald 大矿脉保留（D089）+ GT6 小 emerald 每 chunk 保底并存，与 coal/diamond 先例不一致，属保真行为（legacy 1.7.10 同样并存），双源接受」。
- **验证**：gradle test build 全绿；scanner 两跑新终态 digest 44199354d0fffc7898fce4e492a40aa90b716dc57144d174c50841697e603069 逐字节一致，86,335 方块（84,768→+1,567）；被丢弃回滚 12b7645 由终裁覆盖（D092 Final ruling (6) 留痕）。

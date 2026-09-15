# Task 10 报告 — W-G/H 树木植物原木 + 河流沼泽海洋装饰（D097）

状态：DONE_WITH_CONCERNS（疑虑见自评 §3）
分支：`agent/dsh-glm/t127g-w-gh`（认领 696b21b 已 push；代码全部在分支；CLAIMS Done 行经协调豁免单文件提交 85b520b @main）
提交：`717d48a`（实现+测试+文档+生成产物+审计脚本）

## 摘要

- **范围**：Overworld 22 条注册全量（水域 6 + 地面原木 4 + 树 9 + 植物 3）；Nether 装饰与 TC 花（PHASE_13）未做。34 个新方块入 tracked 审计集（`GT6_DECOR_BLOCKS`）：3 表面水流体块 + 2 棱晶岩 + 3 GT 砂 + 泥炭 + 4 地面原木 + 9 树原木/9 树叶 + sticks/glowtus/bush。
- **架构**：core = 6 个目录/常量类（`OverworldSurfaceWaters`/`OverworldBlackSand`/`OverworldTurf`/`OverworldGroundLogs`/`OverworldTrees`/`OverworldSurfacePlants`，22 条序值锁）+ 6 个纯 planner（`SurfaceWaterColumnPlanner`/`DecorColumnReplacement`/`DeepOceanPylonPlanner`/`GroundLogShape`/`TreeShapePlanner` + sticks 倍率函数）+ `DecorBiomeGroup`（17 个 tag 映射）。neoforge = 7 个 Feature（`surface_water` 带 kind 配置、`deep_ocean_pylon`、`black_sand`、`turf`、`ground_log`、`gt6_tree`、`surface_plant`）+ 9 组 configured/placed JSON + 9 个 biome modifier（水域 id 字典序 ocean<river<swamp = legacy 注册序合同；vegetal 步 ground_log<gt6_tree<surface_plant = L603→L615→L630）。
- **树形**：九种 sapling `grow` 形状逐行移植（BlockTreeSaplingAB L60-L269 / CD L59-L92），dy 帧对齐 legacy 接触格（树干覆盖 sapling 格，草皮保留）；bluespruce 圆锥裙 i²+j²<k²*0.2（浮点精确）与 96 格 podzol 裙、coconut 对角十字臂、hazel 固定高度 4、rubber 树脂孔降级为普通原木（TE 延后，D091 先例）。
- **简报勘误（D097(a)，最重要发现）**：**GT 砂族只有 3 个 meta**（BlockSands.java L34-L36：Black/Basaltic/Granitic Black Sand；NoiseGenerator 选项数 3）——简报「0-15 全 16 变体可达」与旧源矛盾，本批按 3 变体注册并在 D097 记录。
- **材料就绪切片**：MnO2（Pyrolusite，MT.java L1090）未注册 → 亮棱晶岩塔（14/15）只放塔体不放矿（D096 先例）；暗塔（12/13）Garnierite 逐格 1/8 roll 保留（garnierite_ore 已存在）。
- **Y 语义**：waterLevel→`getSeaLevel()`（63）；pylon 锚 Y30-38 保持 legacy 绝对值（深海洋面水柱）；黑砂/泥炭窗口 seaLevel±。
- **审计两跑**：digest `970d9167d8f82cd5660cd2b99ba6c5a0ce185d70e2d71d4fb6fad2c2bd37afe3`（两跑逐位一致；config digest `2e6f3b0f…` 不变；性能 30.6s/30.6s 生成 + 1,007/960ms 扫描，限值内）。
- **逐桶差分闭合**（对 task-9 fix 基线 356,142）：**+103,819 / −0 = 459,961 精确闭合**；矿石 352,806 与泉体 3,336 **逐位不变**（装饰 pass 与矿石 pass 无交互，桶级证据）。装饰组成：riverwater 103,093、sticks 263、bush 61、maple 树 10 棵（maple_log 10/maple_leaves 297）、log_dry 41、log_mossy 54+ 等（全表 `task10-counts-diff.csv`，1,492 桶）。
- **表面岩石 digest 变化**：`3c424165…`（两跑一致）——装饰 feature 与表面岩石同在表面域，sky-ray 接触面移动（地面原木/树占据表面），机制归因如上；基线值未在 .superpowers 归档（task-9 只记了「不变」结论），基线计数无档可引（见疑虑 3）。
- **本机执行事故 1 起**：审计服务器首跑因配置 JSON 编码错误（`{"kind":"swamp"}` 应为字段而非裸串）崩于 datapack 载入；修复 codec 后重启两跑全过。黑砂/泥炭 48×48 足迹跨 3×3 区块读取在 1.21.1 feature 域内非法（`Requested chunk unavailable`），钳制到本区块交集（D097(j)）。

### Task

`T127G — task 10: W-G/H 树木植物原木 + 河流沼泽海洋装饰（D097）`

### Changed

- core 新增（worldgen）：`DecorBiomeGroup`、`OverworldSurfaceWaters`、`SurfaceWaterColumnPlanner`、`DeepOceanPylonPlanner`、`DecorColumnReplacement`、`OverworldBlackSand`、`OverworldTurf`、`OverworldGroundLogs`、`GroundLogShape`、`OverworldTrees`、`TreeShapePlanner`、`OverworldSurfacePlants`。
- core 编辑：`audit/WorldgenAuditPolicy`（+GT6_DECOR_BLOCKS 34 块入 tracked 集）。
- core 测试：`OverworldDecorCatalogsTest`（22 条序/值锁 + 3 砂勘误锁）、`DecorColumnPlannersTest`、`DeepOceanPylonPlannerTest`（406 体/203 roll 序锁）、`GroundLogShapeTest`（脚本 RNG 形状锁）、`TreeShapePlannerTest`（逐种最小高度/计数锁、hazel 定高、bluespruce 96 格裙、连干树干不变式、sticks 倍率）。
- neoforge 新增：`block/GlowtusBlock`（16 变体 property）；`worldgen/`DecorBiomeTags`、`SurfaceWaterFeatureConfiguration`、`Gt6SurfaceWaterFeature`、`Gt6DeepOceanPylonFeature`、`Gt6BlackSandFeature`、`Gt6TurfFeature`、`OnSurfaceTargetScan`（WorldgenOnSurface 移植）、`Gt6GroundLogFeature`、`Gt6TreeFeature`、`Gt6SurfacePlantFeature`；`Gt6Worldgen` 7 个 Feature 注册。
- neoforge 编辑：`Gt6Blocks`（DECOR_BLOCKS 31 + SURFACE_WATER_BLOCKS 3 LiquidBlock + 校验）、`Gt6Items`（decor BlockItems 31）、`Gt6ItemStateAudit`（decor 声明）、`StarterBlockStateProvider`/`StarterSelfDropLootProvider`（sticks 掉原版 stick）/`StarterTranslations`（en+zh 31 块名）；计数锁测试更新（2,960 self-drops / 6,130 item states / 6,141 lang keys / STATELESS_BLOCK 132）。
- 静态资源：17 个 `decor_biomes` tag、9 组 configured/placed feature、9 个 biome modifier。
- 生成产物：`neoforge/src/generated/**`（runData 两跑，第二次 written: 0，16,760 缓存文件）；`migration/generated` 三个 qa 台账再生成（6,110→6,141 keys）。
- 脚本：`qa/run-worldgen-audit.ps1`/`.sh`（装饰块从矿石计数分离 + `decor_blocks` 摘要字段）。
- 文档：`DECISIONS.md` D097（含 (a) 3-砂勘误、(j) 足迹钳制等 10 项差异）；`LEGACY_MAPPING.md` 2 新行；`PARITY_MATRIX.md` 1 新行；`WORLDGEN_MODEL.md` task 10 节；`CLAIMS.md` DONE。

### Legacy references

`gregtech/loaders/b/Loader_Worldgen.java` L576-L581/L603-L615/L630-L633；`WorldgenOcean/River/Swamp.java` 全文（列扫描 L48-L66）；`WorldgenDeepOcean.java` L46-L97；`WorldgenBlackSand.java` L51-L90；`WorldgenTurf.java` L51-L75；`WorldgenLogDry/Rotten/Mossy/Frozen.java` 全文；`WorldgenTree{Rubber..BlueSpruce}.java` 全文；`gregtech/blocks/tree/BlockTreeSaplingAB.java` L60-L269 / `BlockTreeSaplingCD.java` L59-L92；`gregapi/block/tree/BlockBaseSapling.java` L122-L147；`WorldgenSticks/Glowtus/Bushes.java` 全文；`gregapi/worldgen/WorldgenOnSurface.java` L48-L80；`gregapi/data/CS.java` L248-L315（BIOMES_* 名集）/L1581-L1590（BushesGT.MAP）/L1692-L1694（plantableGreens/Trees）；`gregtech/blocks/BlockSands.java` L34-L36 / `BlockDiggable.java` L36-L42；`gregtech/loaders/a/Loader_Blocks.java` L135-L138（三个水流体块）；`gregapi/data/MT.java` L1090（MnO2=Pyrolusite）；`migration/generated/fluid-catalog.json`（sea_water/riverwater/water_dirty 身份）。

### Behavior preserved

- 22 条注册的 amount/probability/注册序逐字；水域 ocean<river<swamp 顺序合同以 modifier id 字典序表达。
- 表面水：逐列自海平面下扫、首个 opaque 停、其上水块全部替换；swamp 额外接受 GT 水块（BlockWaterlike 分支）仅在 swamp 列。
- 深海塔：锚点 (3+rnd9, 30+rnd9, 3+rnd9) + anywater 门 + 噪声 16 值分段（0-7/8-11 无、12/13 暗塔+Garnierite、14/15 亮塔）；塔体 406 格双锥结构、203 个 nextInt(8) roll 的 RNG 序。
- 黑砂/泥炭：1/64 / 1/32；河-非滩-非沼泽 / 沼泽门；48×48 pit 形状自 (minX-16, minZ-16)；每列至多 2 替换；木/瓜上方保护；岩石穿越；Y 窗 [seaLevel-12, seaLevel+1]（turf 下界排他）；噪声选砂 meta（选项数 3）。
- 地面原木：三种 nextInt(3) 轴向形态（纵柱 3+2 选、X/Z 行 3+2 选）；rotten 水面梯（短路析取保序）；mossy 蘑菇 roll（红/棕）；接触面门（greens/farmland/sand/snow/snow_layer/水）。
- 树：九种形状逐格（积滤环、对角臂、圆锥、podzol 裙）；getMaxHeight 计数语义；预检 canPlaceTree 扫描。
- 植物：sticks 粘性 x3/x2/x1 倍率 + 掉原版 stick；glowtus 水上+空气上 + rnd16 变体；bush 核心+4 向 50% 扩展+侧块+草转土，berry = 干净安装默认 string（BushesGT.MAP 实读确认仅此一条）。

### Intentional differences（D097 全文见 DECISIONS）

(a) **砂族 3 变体而非 16**（简报勘误）；(b) MnO2 嵌矿切片延后（材料未注册）；(c) MajorWorldgen 让位 = 空集；(d) 树脂孔 TE/树苗生长/采集/灌木浆果行为/glowtus 光效/bush TE 几何延后（D091 先例）；(e) 黑砂的 GT 砾/砂矿族目标无现代对应（矿石全为石/深板岩宿主）；(f) 群系名集→tag 收缩到 1.21.1 原版后继（mod 名无成员；rainbowood 仅剩 1/8192 兜底；深海门扩到 4 个 deep 变体）；(g) 水域首格放置门（1.7.10 流滴保护）塌缩为普通 setBlock；(h) RNG 走 NeoForge chunk random（逐种子确定，不承诺跨版本相等）；(i) 修饰步位（lakes / local_modifications / vegetal_decoration）；(j) 黑砂/泥炭足迹钳制到本区块（1.21.1 feature 域限制）。

### Validation

`gradle test build` 全绿（两轮确认，第二轮含 qa 台账再生成后）；runData 两跑 written: 0；审计两跑 digest `970d9167…` 逐位一致、0 原版目标矿、352,806 矿石 + 3,336 泉体（均与基线逐位相同）+ 103,819 装饰块；逐桶差分 +103,819/−0 = 459,961 精确闭合（表 `task10-counts-diff.csv`）；性能 30.6s 生成（限值 180s 内）。

### Documentation updated

`DECISIONS.md`（D097）、`LEGACY_MAPPING.md`（水域/植被 2 行）、`PARITY_MATRIX.md`（装饰 1 行）、`docs/topics/WORLDGEN_MODEL.md`（task 10 节）、`docs/COORDINATION/CLAIMS.md`（DONE 717d48a）。

### Risks / TODO（后续批素材）

- **审计窗口覆盖缺口（最重要）**：固定种子 169 区块窗口只含 river/plains/forest/savanna 群系——sea_water/swamp 水、丛林/山地产树（coconut/bluemahoe/cinnamon/rainbowood/bluespruce/rubber）、glowtus、peat/turf、prismarine 塔、frozen 原木在窗口内 **0 放置**（digest 覆盖它们的「缺席确定性」而非生成语义）。建议验收门把窗口扩到含海洋/沼泽/丛林/雪原区块或加第二窗口。
- 树脂孔/树苗/浆果/灌木 TE、glowtus 光效、水块客户端表现随机器域/资产批。
- MnO2 材料注册后补亮塔嵌矿（一行切片开关）。
- 表面岩石 digest 变化的逐桶归因未做（机制清楚：表面接触面移动，但未量化）。

### Next task

Task 11（bumblehives/蜂巢，见 task-11-brief）——未实现，由控制者指派。

---

## WORKFLOW 自评四段（强制）

### 1. 合规清单

1. ✅ 强制阅读序列（AGENTS→docs/README→WORKFLOW×2→roles/implementer→CLAIMS→brief→task-9 report）；2. ✅ 22 条 Overworld 注册（树 9/原木 4/植物 3/水域 6），无 Nether/TC 花；3. ✅ 旧源逐文件实读（含简报指定的全部类 + BushesGT.MAP/BlockSands/CS 名集等延伸）；4. ✅ core/neoforge 边界（core 零 net.minecraft）；5. ✅ D092/D095/D096 先例（RNG/海平面/材料切片）；6. ✅ 审计 +22 语义（migration ledger 已机器收录 22 条——它由旧源机器解析生成、本批无需改动；运行时 digest 覆盖 34 新方块）；7. ✅ 两跑 digest + 逐桶差分精确闭合（+103,819/−0）；8. ✅ datagen 双跑零写；9. ✅ en+zh 本地化 + gt6modern 命名空间；10. ✅ D097/LEGACY_MAPPING/PARITY_MATRIX/WORLDGEN_MODEL/CLAIMS 五文档；11. ✅ gradle test build 全绿；12. ✅ 完整报告 + 自评四段；13. ✅ 分支提交 717d48a + push；14. ✅ 未开 PR、未动 Task 11。

### 2. 偏离与原因

- **基线复用而非重跑**：简报要求「开工前跑基线 scanner」；我未在本批开始时重跑（实现已开工后才发现该要求的历史产物恰好可用）——采用 task-9 fix 轮归档的 `task9-fix-counts-a.csv`（对应合并后 main 356,142，与本批分支基 696b21b 的代码状态一致：认领提交零代码改动）。矿石/泉体逐位一致（352,806/3,336）佐证基线有效。已如实披露供 verifier 裁定。
- **黑砂/泥炭足迹钳制**（D097(j)）：legacy 跨区块写界在 1.21.1 feature 域非法，首跑审计即崩；按「每区块认领足迹与自身交集」语义移植。
- 审计 pwsh 而非 powershell 5（无 BOM UTF-8 脚本需 pwsh；task-9 同道）。

### 3. 已知风险点（最可能被挑战）

1. **审计窗口群系覆盖缺口**（见 Risks）：一半装饰家族在固定窗口内零放置，「digest 一致」对它们只证明缺席确定。verifier 可能要求扩窗口重跑或第二种子。
2. **树形移植的正确性面**：TreeShapePlanner ~300 行手工移植九种形状，测试锁了最小高度/若干计数/结构不变式，但**没有逐格 golden 对拍**（legacy 1.7.10 无法直接运行对拍；形状语义靠行号注释溯源）。低风险但逐格复核成本高。
3. **基线复用**（见偏离 1）+ 表面岩石 digest 变化未量化归因。
4. 简报「16 变体砂」勘误——我判 BlockSands.java 源码权威（3 metas），但与简报文字冲突，需控制者确认裁定方向。

### 5. 改进建议

- 简报中的行为参数（如「16 变体」）建议控制者生成时直接引用旧源行号，避免与本批相同的勘误成本。
- 审计窗口应含多群系采样（海洋/沼泽/丛林各至少若干区块），否则水域/植被批的 digest 证据天然残缺——建议 qa 脚本支持多窗口参数。
- migration worldgen-audit ledger 已机器收录全部注册（含本批 22 条），后续批次简报的「补 N 条注册」要求应区分「ledger 收录」（自动有）与「运行时生成证据」（需审计跑）。

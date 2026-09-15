# Task 10 简报 — W-G/H 树木植物原木 + 河流沼泽海洋装饰（T127G Task 10）

## 项目位置与分支纪律（硬约束）
GT6 Modern（E:\src\gt6-modern）。任务分支 `agent/dsh-glm/t127g-w-gh`（认领 696b21b 已 push）；push 分支；禁直推 main；完成后控制者 verifier→PR→merge。旧参考 legacy-reference@3703e403 只读。执行协议 docs/WORKFLOW/ + CONVENTIONS 全部硬约束。

## 前序接口
- **基线动态**：开工前 fetch + 跑基线 scanner 记录基线 digest（Task 9 已合并 6440397；不假设旧 digest，两跑新 digest + 逐桶差分闭合沿 Task 8/9 标准）。
- 勘察口径：树 9 / 地面原木 4 / 植物 3 / 河流沼泽海洋 6 = 22 条 Overworld 注册；Nether 装饰 3 条、TC 花 5 条（L716-720 暮色+TC 双条件）不做（PHASE_13）。
- 方块实体渲染/生长逻辑（树苗生长、植物成熟、采集交互）——放置本体先行，行为域按 D091 先例延后留痕。

## 注册事实（控制者已核实，Loader_Worldgen.java；实现前仍须复读原文）
- L576-578 水域顺序强约束：ocean.seawater(WorldgenOcean) → river.riverwater(WorldgenRiver) → swamp.dirtywater(WorldgenSwamp)，均 GEN_OVERWORLD/GT/PFAA（river/swamp 另含 TWILIGHT、swamp 含 EREBUS——异维度成员不做）。
- L579-581：ocean.prismacorals(WorldgenDeepOcean)、river.magnetite(WorldgenBlackSand)、swamp.turf(WorldgenTurf)。
- L603-606 地面原木 4：log.dry(1,8)、log.rotten(1,3)、log.mossy(1,8)、log.frozen(1,8)（参数 = aAmount, aProbability 分母；类在 gregtech/worldgen/tree/WorldgenLog*.java）。
- L607-615 树 9：rubber(1,5)、maple(1,5)、willow(1,4)、bluemahoe(1,3)、hazel(1,32)、cinnamon(1,3)、coconut(1,1)、rainbowood(1,4)、bluespruce(1,32)（gregtech/worldgen/tree/WorldgenTree*.java，逐文件读源记录树形）。
- L630 sticks(2,2)；L632 plant.glowtus(16,2)；L633 plant.bush(1,4)。

## 生成器行为要点（控制者已读源码；实现前必须再核原文，行号以 pinned 基线为准）
- Ocean/River/Swamp：逐列从 waterLevel 向下扫描，遇 opaque cube 停，把水柱顶面首个水块经 PLACEMENT_ALLOWED 闸门换成 GT 流体块，其余 storage 直写；biome 门 = BIOMES_OCEAN / BIOMES_RIVER∧¬BIOMES_OCEAN / BIOMES_SWAMP。Swamp 额外接受已是 BlockWaterlike 且当前列 biome∈SWAMP 的块（swamp 可覆盖 river 水体）。现代语义 = surface-water 替换 pass；biome tag 化（先例 stone_layer_biomes 的 1.21.1 后继映射）；顺序用 biome modifier id 排序表达（先例 fluid_spring：add_overworld_ocean → river → swamp 字典序）。
- DeepOcean：chunk 内 (3+rnd9, 30+rnd9, 3+rnd9) 局部坐标需 anywater；NoiseGenerator(aMinX+8,32,aMinZ+8,16) 分段：<12 与 8-11（corals）都 return F；12/13 暗棱晶岩塔+1/8 逐格 Garnierite 矿、14/15 亮棱晶岩塔+MnO2 矿。塔体 l=0..10 双向锥形。现代：MnO2/Garnierite 材料与矿石方块若未注册则嵌入矿部分按材料就绪切片延后（先例 D096），塔体本身照放。
- BlackSand：1/64 概率、checkForMajorWorldgen 让位、排除 OCEAN_BEACH/SWAMP、需含 RIVER；48×48 Pit.SHAPE（复用现代 ClayPitShape 先例）自 aMinX-16 起，Y∈[waterLevel-12, waterLevel+1]，每列最多替换 2 块，目标 dirt(meta<2)/gravel/sand/clay/GT 砾沙矿族 → BlocksGT.Sands meta=NoiseGenerator(aMinX/4,360,aMinZ/4,3)（0-15 全 16 变体可达）→ 注册 GT 砂块族（16 变体）。树/瓜正下方 dirt 不替换。
- Turf：1/32、MajorWorldgen 让位、需含 SWAMP；同 Pit.SHAPE，dirt → BlocksGT.Diggables meta2（peat 泥炭），每列最多 2 块 → 需泥炭方块。
- 树 9：各自树形/高度/叶分布不同——逐文件读源（WorldgenTreeRubber/Maple/Willow/BlueMahoe/Hazel/Cinnamon/Coconut/Rainbowood/BlueSpruce.java）并把形状写进 core planner；需要每树 log+leaves 新方块族。树苗、树脂/枫糖采集等机器域交互延后（DECISIONS 记录）。
- 地面原木 4：WorldgenLogDry/Rotten/Mossy/Frozen——读源记录各自差异；新 GT 变体 log 方块族。
- sticks：WorldgenOnSurface 族；amount×biome 倍率：WOODS/SWAMP×3、RIVER/PLAINS/SAVANNA（或 "Wasteland Forest"）×2、TAIGA/MESA/WASTELANDS×1、其他 0；放 MTE 32756（地面小树枝）。现代：新装饰方块，掉 stick。
- glowtus：仅 JUNGLE/"Fire Swamp" biome；水块 Y+1 放 16 变体水生花（Glowtus，meta=rnd16）。发光渲染细节延后，功能位先落。
- bush：!FROZEN 且 PLAINS/WOODS；核心+随机 4 向扩展+侧挂（MTE 32759，berry 由 BushesGT.MAP 噪声选择，clean install 默认 Items.string）。**BushesGT.MAP 必须实读**核对 clean-install 默认集；现代 berry 目录若不存在则照抄默认集并记差异。

## 架构与先例（硬要求）
- core：定义/目录/纯决策（树形 planner、列扫描、shape 复用）；neoforge：方块注册（Gt6Blocks 模式）、Feature + configured/placed + biome_modifier JSON（静态资源）、biome tags、datagen。
- RNG 政策沿用 D092/D095(e)/D096(f)：stable chunk-seed 家族，不承诺跨版本 RNG 相等。
- Y 语义：surface 特征相对海平面（waterLevel→1.21.1 sea level），禁止机械平移。
- 审计：worldgen-audit.json 补 22 条注册与新增方块族；固定种子确定性；所有文档数字实测。
- 命名 gt6modern 命名空间；本地化 en_us+zh_cn（StarterLanguageProvider 模式）。
- DECISIONS 新增 D097（预声明；撞号按 CLAIMS 后合并方让位）。LEGACY_MAPPING/PARITY_MATRIX/WORLDGEN_MODEL 同步；CLAIMS Done/Elapsed 随合并回填。

## 延后清单（写入 D097 与 PARITY）
TC 花 5 条（PHASE_13）；异维度列表成员；树苗/生长与采集交互；BlackSand/Turf 的 MajorWorldgen 让位探测（现代无 GT 结构等价前为空集——如实记录）；Glowtus 客户端发光资产；bush 成熟/采摘行为。

## 交付
1. 实现+测试+审计全绿：gradle test build（直连路径 CONVENTIONS §4，生成与验证两次独立调用；datagen 双跑零 diff）。
2. 完整报告（含 WORKFLOW 自评四段）写 .superpowers/sdd/T127G-worldgen-content/task-10-report.md；提交后立即 push 分支。
3. 状态契约回传：DONE/DONE_WITH_CONCERNS/NEEDS_CONTEXT/BLOCKED + 提交 hash + 一行统计 + 疑虑。
4. 停止：不得开始 Task 11。

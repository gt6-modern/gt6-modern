# P12-G03 S4 —— 基岩矿抽取机 + 基岩指示石 lane：切片定义与验收标准

- 能力包：**P12-G03**（基岩矿、不可开采地板、指示花和抽取交互；当前 `PARTIAL`）
- 切片：**S4 = 关闭 G03 剩余的两个行为缺口（gap 5 / gap 6）+ 两项验收加严（gap 1(b)/1(c)）**
- 分支：`agent/captain/g03-s4-bedrock`；owner：captain（本文件即认领依据，CLAIMS.md 同步追加一行）
- 基线：main `70246fe3f`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：Codex 对 PR #264 的 P1 线程 `r4058810735`（缺口 5）、`r4096393802`（缺口 6）、`r4096393795`（平台测试）、`r4096393799`（D139 排除项）

## 0. 为什么是这一片（而不是别的）

`docs/PARITY_MATRIX.md` 把 "Extraction" 与 "the separate bedrock indicator-rock lane" 记为 **deferred**，`docs/LEGACY_MAPPING.md:375` 同；P12-G03 无 ACTIVE owner；`BedrockOreFloor*` 与 `BedrockIndicatorFlowerPlacementPlanner` 已存在但只覆盖各自的半边。本片把这两条 lane 收口，并补上 #264 要求的验收加严。

## 1. Gap 5 —— 基岩矿抽取机（Bedrock Mining Drill）

### legacy 行为（pinned）
- 机器定义：`gregtech/loaders/b/Loader_MultiTileEntities.java:1178` `"Bedrock Mining Drill Head"`（材料 `MT.TungstenSteel`）、`:1283` `"Bedrock Mining Drill Controller"`（材料 `MT.Ti`，登记 id 17999）。
- 行为类：`gregtech/tileentity/multiblocks/MultiTileEntityBedrockDrill.java:57`（`TileEntityBase10MultiBlockBase` + `ITileEntityEnergy` + `ITileEntityLiquids`）。
- 结构/运行契约（tooltip `:123-127`，即面向玩家的权威描述）：
  1. **3×3 的 Bedrock Mining Drill Head 基座，正压在 Bedrock Ore 之上**；
  2. 其上为 **3×4×3 的 Dense Titanium Walls** 塔；
  3. 控制器位于塔内顶部中央、**朝上**；
  4. 运行需要 **Lubricant + Power**，且**必须有 3×3 的基岩(-矿)可挖**；
  5. 对 HBM 的基岩矿也有效（**不要求满 3×3 全是基岩矿**）。
- 负向契约：基岩矿**不可**被常规粉碎/锤击 —— `gregapi/recipes/handlers/RecipeMapHandlerCrushing.java:51`、`gregapi/recipes/maps/RecipeMapHammer.java:90` 显式 `aData.mPrefix == oreBedrock` 拒绝。
- NEI 侧：`gregapi/data/RM.java:153` `BedrockOreList = new RecipeMap(null, "gt.recipe.bedrockorelist", …)`，由 `WorldgenOresBedrock.java:106-131` 用 `addFakeRecipe` 填充（**展示用，不是处理配方**）。

### 现代映射
- `core`：结构图样校验 + 运行状态机（钻头基座/塔/控制器相对位置、3×3 基岩矿判定、润滑剂与能量门限、每 tick 抽取节流）；纯逻辑、可确定性测试。
- `neoforge`：多方块注册与方块/部件、润滑剂与能量端点、抽取产出（基岩矿材料 payload）、存档/区块生命周期。
- 现状：生成侧已有 `BedrockOreFloorBlock(+BlockEntity)` / `BedrockOreFloorState` 持久化基岩矿材料，**无消费方**（`git grep -ln BedrockOreFloor` 仅命中 worldgen/registration/test）。

### 验收标准
1. 结构校验：3×3 钻头 + 3×4×3 致密钛壁 + 控制器朝上 → 成立；缺任一要素（含错位、朝向错、混入非钻头方块）→ 不成立且给出原因。
2. 3×3 基岩判定：3×3 全基岩矿 / 部分基岩矿+部分基岩（legacy 的 HBM 兼容语义）→ 可运行；3×3 含非基岩方块 → 不可运行。
3. 资源门限：无电力 → 不产出；无润滑剂 → 不产出（且必须给出哪一项缺失）；两者齐备 → 按 legacy 节流产出基岩矿材料。
4. 产出正确性：产出 = 被开采基岩矿的材料 payload（对照 legacy `Loader_Worldgen` 的 `ore.bedrock.*` 材料映射），**不得**产出无关材料。
5. 负向：基岩矿不进入常规粉碎/锤击配方（与 legacy `RecipeMapHandlerCrushing:51` / `RecipeMapHammer:90` 一致）。
6. 持久化：运行中存档→重启→继续，无复制/丢失（`core` 侧状态机测试 + 存档往返）。
7. 无越权：不在未形成结构时抽取；不在多人下由客户端决定产出。

## 2. Gap 6 —— 基岩矿床的 1-in-4 指示石 lane

### legacy 行为（pinned）
`gregapi/worldgen/WorldgenOresBedrock.java:141-178`（`generate`）：
- `:147` 仅当启用指示石/花且满足街道/坐标条件时进入；
- `:149` 指示石 payload = `OP.oreRaw.mat(<矿脉材料>)`（Hexorium 特例：按变体选 `MT.HexoriumBlack` 等）；
- `:155-157` 以 **4 → 8 → 16** 的半径递增做三轮采样（`tD` 倍增），每轮取点并在 `tMinHeight..tMaxHeight` 自上而下找接触面；
- `:158-161` 接触面必须是不透明、非木质/树叶方块，且上方可替换；
- `:162-166` **花的半边**：`tFlowers && tContact != dirt && (!tRocks || aRandom.nextInt(4) > 0)` → 放花（放置后若 `canBlockStay` 失败则回退为空气）；
- `:167-170` **石头的半边**：`tRocks && tContact 为 grass/ground/…` → `placeBlock(…, (short)32757, ST.save(NBT_VALUE, tRock), …)` 放置**带矿脉材料 NBT 的指示石**。

现代现状：`BedrockIndicatorFlowerPlacementPlanner` 自述「Pure replay of the **flower half** of `WorldgenOresBedrock` L147-L177」、「The reserved rock result remains empty until the separate rock surface is ported」（`:7`、`:12-14`、`:98-99`）。P12-G04 的 `StoneLayerIndicatorRocks` 属石层 lane，**不覆盖**基岩矿床。

### 现代映射
- `neoforge/worldgen`：在既有 planner 上补**石头半边**——1-in-4（`nextInt(4) > 0` 的反面）由石头胜出时，放置指示石方块并携带矿脉材料 payload；花/石互斥；三轮半径递增与接触面判定沿用既有实现（不得另写一套）。
- 资源/方块：复用现代「表面岩石/原矿」承载方块（若需新方块，须同步 `ASSET_PROVENANCE.md` 与资源锁）。

### 验收标准
1. 比例：固定种子下石头:花 ≈ 1:3（`nextInt(4) > 0` 语义），且**花/石互斥**（同一采样点不会两者都放）。
2. payload：指示石携带的材料 == 该矿床的矿脉材料（Hexorium 按变体选色）；**不携带时不得放置**。
3. 接触面：仍然只在 legacy 允许的表面（grass/ground/…）放置；水面/树叶/木质/不可替换 → 不放。
4. 状态机：三轮半径递增（4/8/16）与既有花侧一致；失败回退（`canBlockStay` 类语义）不回退石侧已放置的方块。
5. 确定性：固定种子可复现（planner 级测试）。
6. 不得声称 G04 的石层指示石覆盖本 lane（文档口径）。

## 3. Gap 1(b)/1(c) —— 两项验收加严（纯增量、零行为变更）

- **1(b)**：`SmallOreDropLootResourcesTest` 补一条显式断言：D139 的 `stone_layer_*` 载体**不在** `StarterOreBlockFamilies.smallOreIds()` / `SmallOreCarriers` 的载体集合内（依据 `docs/DECISIONS.md` D147 与 `:508` 的 D139 保留政策）。
- **1(c)**：`ProspectorItem` 的**平台**行为必须由 NeoForge 测试/GameTest 证明：注册存在、使用真的调用 `ToolCompat.prospectOre/prospectStone` 探测、action-bar 播报、每次使用扣 10 点耐久。纯 `core` 的 `ProspectorProbeTest` 不能代替。

## 4. 交付顺序与门禁

顺序：**1(b) → 1(c) → gap 6 → gap 5**（先纯增量与可独立验证的世界生成，再做多方块）。

每个子项的门禁：
- `:core:test --rerun`、`:neoforge:test --rerun`、`build -x test`（宿主 JDK21，`--offline`，必要时 init-script 补 3g 堆）；
- 世界生成改动：固定种子确定性测试 + 资源锁；
- 多方块改动：结构校验测试 + 存档往返 + 负向（非基岩不抽取）；
- 文档：`PARITY_MATRIX.md` / `LEGACY_MAPPING.md` 对应行由 `deferred` 改为实际状态，`DECISIONS.md` 记录任何有意差异。

## 5. 不在本片范围

- P12-G04 的石层/层内矿与随机小宝石；
- P12-H02/H04 的最终美术（本片只锁行为与最小资源）；
- 基岩矿地板（`BedrockOreFloor*`）的生成侧已有实现，本片不重做，只做消费侧；
- 48 个 dust 形态键（归 issue #323）。

## 6. 风险

- 多方块结构契约以 **tooltip 文案**为权威描述（`MultiTileEntityBedrockDrill:123-127`），实现前须再逐行核对 `MultiTileEntityBedrockDrill` 的结构校验代码，确认 tooltip 与实际一致（若不一致，以代码为准并在决策记录里注明）。
- legacy 的 HBM 基岩矿兼容语义在现代无对应模组，需在决策记录里明确「不要求满 3×3 基岩矿」的现代口径。
## 7. 代码级契约（Lead 实测补录，2026-09-27）

以下均取自 pinned legacy 代码本体（非 tooltip 转述），作为 gap 5/6 的**权威验收依据**。

### 7.1 Gap 5 结构（`MultiTileEntityBedrockDrill.checkStructure2` L82-118）
- 前置：`yCoord >= 5`。
- **矿层采样**：对 `i,j ∈ {-1,0,1}` 取 `getBlockOffset(i, -5, j)`（控制器下方 5 格）：
  - `BlocksGT.oreBedrock` → 该材料**计入两次**（权重 2）；
  - `BlocksGT.oreSmallBedrock` → 计入**一次**；
  - `IL.HBM_Bedrock_Coltan` → `Coltan×2 + Columbite + Tantalite`；`IL.HBM_Bedrock_Oil` → `Oilshale`（**现代无 HBM，记为有意差异**）；
  - 其它且非基岩（`!WD.bedrock`）→ **结构判定失败**。
- **塔体**：`(i, -4, j)` = id **18103**（Bedrock Mining Drill Head 底圈）；`(i, -3, j)`、`(i, -2, j)`、`(i, 0, j)` = id **18026**；`(i, -1, j)` 在「i、j 恰有一个为 0」的四个边中点用 id 18026 **meta 3**，其余（四角与中心）meta 0。实现前须在 `Loader_MultiTileEntities` 侧核对 18026/18103 的方块身份。

### 7.2 Gap 5 运行契约（`onTick2` L149-200，仅服务端）
- **背压/自动输出**：若输出槽 0 有物品，先 `ST.move` 到**上方**相邻容器（`SIDE_TOP`）。
- **单次运行条件**（全部满足）：`mEnergy >= 32768` **且** 输出槽为空 **且** 结构有效 **且** `mTank.drainAll(100)`（100 mB 润滑剂，**全有或全无**；tank 容量 16,000）。
- **单次消耗**：`mEnergy -= 32768`（能量类型 `mEnergyTypeAccepted = TD.Energy.RU`，**即 RU 而非 EU**）；润滑剂 100 mB。
- **产出选择**：
  - `rng(1000) == 0` → 重掷石型 `mType`（决定产出破损矿的**宿主石**）；
  - `tSelector = rng(128)`；仅当 `tSelector < mList.size()` 才**出矿** → 出矿概率 = `|mList| / 128`（满 3×3 基岩矿 = 18 → **14.06%**；`oreSmallBedrock` 只算 1 份，故混矿按权重降低）；
  - 材料取 `mList[tSelector]`，其中 **1/32** 概率替换为该材料的**副产物**；
  - Hexorium 走 20 路分色（白 10 / 黑 7 / 红 1 / 绿 1 / 蓝 1）；
  - 产出为**破损矿石方块**（`oreBrokenNetherrack` / `ores_broken[mType]` / Deepslate 约 50% / 香草石兜底）→ 现代需映射到本仓的破损矿宿主集合；
  - `tSelector >= mList.size()` 时**无矿产出**——但**必出石**（按石型表；仅当现代缺基岩尘形态时那 1/1000 分支才真无产出），且本次能量与润滑剂**已扣除**（不得"无产出即免单"）。
- **能量侧**：输入包大小 1024–4096（tooltip L139）；已存量 `> 40000` 时拒收（L275 `return 0`）；**包超过上限会 `explode(6)`**（L278）——现代若改成不爆炸，必须在决策记录记为有意差异。

### 7.3 Gap 6 采样契约（`WorldgenOresBedrock.generate` L141-178）
- 进入条件：`!GENERATING_SPECIAL && CAN_GENERATE_BEDROCK_ORE && rng(mProbability) == 0`，且 `generateVein(...)` 成功（L142-143）。
- 指示石 payload：`OP.oreRaw.mat(<矿脉材料>)`；Hexorium 特例按变体选色（L149）。
- 三轮半径递增 `tD = 4, 8, 16`（L155），每轮每点落到 `tMinHeight..tMaxHeight`（`min(height()-2, waterLevel-1)` 与 `min(height()-1, tMinHeight*2+16)`，L152-153）自上而下找**首个不透明、非木/叶**接触面，且上方可替换（L157-161）。
- 花/石判定：`tFlowers && tContact != dirt && (!tRocks || rng(4) > 0)` → 放花（L162-166）；`tRocks && tContact ∈ {grass, ground, …}` → 放**带 NBT payload 的指示石**（id `(short)32757`，`ST.save(NBT_VALUE, tRock)`，L167-170）。
- 即：**石头与花互斥，石头占 1/4**（`rng(4) > 0` 为花），且石头只在 legacy 指定的地表材质上放置。
## 8. Gap 6 的现代映射与实现路径（Lead 侦察补录）

### 8.1 现状（关键：**仲裁已存在，只差石头结果**）
- `core/src/main/java/org/gt6modern/core/worldgen/BedrockIndicatorFlowerPlacementPlanner.java`
  - `place(...)` L51 起为纯 replay；**L98 `if (indicatorRocks && random.nextInt(4) == 0)` 已经执行 legacy 的 1/4 石头仲裁**；
  - javadoc L13-14 自述：`The reserved rock result remains empty until the separate rock surface is ported`（**实现后必须同步改掉这条过时声明**）。
- 现代已有可复用的承载设施（G06/D093 表面岩石 lane）：`SurfaceRockBlock`、`SurfaceRockPayload`、`SurfaceRockPlacement`、`SurfaceRockPlacementPlanner`、`SurfaceRockVariant`、`SurfaceRockDrops`、`SurfaceRockGameTests`、`SurfaceRockFeatureConfiguration`。
- legacy 对应物：`WorldgenOresBedrock` L167-170 `placeBlock(..., (short)32757, ST.save(NBT_VALUE, tRock), ...)`，其中 `tRock = OP.oreRaw.mat(<矿脉材料>)`（L149，Hexorium 按变体选色）。

### 8.2 实现步骤（建议顺序）
1. **core**：让 planner 在石头分支产出**石头放置结果**（坐标 + 载体材料 payload），与既有花结果并列返回；**不得改动**现有花分支语义与仲裁概率；花/石互斥由同一仲裁天然保证（`nextInt(4) == 0` 为石）。
2. **core 测试**（`BedrockIndicatorFlowerPlacementPlannerTest` 扩展）：固定种子下 石:花 = 1:3；互斥（同点不同时产出花与石）；石头 payload == 该矿床矿脉材料；仅在三轮半径递增与 `tMinHeight..tMaxHeight` 采样点、且接触面满足 legacy 条件时产出。
3. **neoforge**：在 `BedrockIndicatorFlowerPlacement` / `Gt6BedrockOreFeature` 中把石头结果落到世界（复用 `SurfaceRockBlock` + `SurfaceRockPayload` 的放置路径），并保证**只在 legacy 允许的地表材质**（grass/ground/…）上放置；资源/方块若为新增须同步 `ASSET_PROVENANCE.md` 与资源锁测试。
4. **GameTest/资源锁**：至少覆盖「石头被放置且 payload 正确」与「地表材质不允许时不放置」。
5. **文档**：`docs/PARITY_MATRIX.md`（L70/L76 的 deferred 行）与 `docs/LEGACY_MAPPING.md:375` 由 deferred 改为实际状态；`DECISIONS.md` 记录任何有意差异；同步改掉 §8.1 的过时 javadoc。

### 8.3 不得混淆
P12-G04 的 `StoneLayerIndicatorRocks`（石层指示石，主世界+下界 10 块）**不覆盖**本 lane；本 lane 属**基岩矿床**的指示石，两者在文档与测试命名上都须区分。
## 9. Lead 裁定与契约补正（2026-09-28）

### 9.1 契约补正（对 `MultiTileEntityBedrockDrill` 313 行全读后，§7 的遗漏项）
- **id/design 身份**：`Loader_MultiTileEntities:1160` = 18026 **Dense Titanium Wall**（MT.Ti，`NBT_DESIGNS 7`）；`:1178` = 18103 **Bedrock Mining Drill Head**（MT.TungstenSteel，`NBT_DESIGNS 0`）；`:1283` = 17999 **controller**（MT.Ti，接受 `TD.Energy.RU`）。
- **部件 mode**：`(i,-1,j)` 在「i、j 恰有一个为 0」的四个边中点用 **design 3 + `ONLY_ENERGY_IN`**，其余 5 格用 **design 0 + `ONLY_FLUID_IN`**；`(i,0,j)` 的 9 格**包含控制器自身格**；成立条件 `tSuccess && (tBedrock || tOverride)`。
- **普通基岩语义**：`Blocks.BEDROCK` 允许且**权重 0**；若 3×3 全为普通基岩 → **结构成立但 `|mList| = 0` ⇒ 只出石、永不出矿**（必须保留）。
- **无矿分支也会产出**（§7.2 之前遗漏）：`tSelector >= |mList|` 时按石型表产出（Nether→netherrack，Overworld→`ores_broken[mType]` 对应的石型，兜底 vanilla cobblestone；`rng(1000)==0` → Bedrock 尘，现代若无对应形态则丢弃并记录）。**能量与润滑剂在该分支同样已扣除。**
- **能量细节**：capacity **40,000**；`>40000` 拒收；**`aSize > 4096` → `explode(6)`**；demanded 4096 / min 1024 / recommended 2048 / max 4096。
- **流体细节**：tank 只接受 `FluidsGT.LUBRICANT`；plunger 清空；无润滑提示 "NO LUBRICANT!!!"；`getStateRunningPossible = mStructureOkay && mTank.has(100)`。
- **`isInsideStructure` 范围**：x,z ∈ ±1、**y ∈ [y-5, y]**（含矿床层）。

### 9.2 扩展点裁定
- **G1**：矿床采样条件落在 **`core/multiblock/BedrockDrillDeposit`**（与 `StarterMultiblockStructures` 同处；D156 须写明「钻机专用条件、非框架泛化」）；由本机 core 状态机把它与 `MultiblockFormationCheck` 的结果合成 `canRun`。
- **G2**：`y >= 5` 前置放入 `BedrockDrillDeposit` 入参并单列失败原因；**不改** `MultiblockFormationCheck`。
- **G3**：选 **(i)** —— 在 `MultiblockStructureRuntime.classify` 中比较 `spec.mode()`，**但仅在 spec 显式声明 mode 时强制**；未声明的既有定义行为必须逐字不变（需两条测试：未声明→不变、声明→强制）。若现有定义全部声明 mode 且语义不明，退回 (ii)（`MultiblockPartSpec.requiredMode` + probe 支持）并说明。
- **G4**：**不改** `contains()`（边界仍由 parts 推导，dy ≥ -4）；矿床层归 `BedrockDrillDeposit` 所有；「legacy `isInsideStructure` 含 dy=-5、现代结构体不含矿床层」作为现代口径写入 D156。
- **G5**：阶段 2 只注册所需 **3 个机器**（18026 / 18103 / 17999），材质照 legacy（MT.Ti / MT.TungstenSteel）；其它致密壁（18025/18027…）不在本片范围。**语言键必须由生成器产出**（D154：`StarterLanguageProvider` 是 lang 唯一写者），随后 `:neoforge:runData` 两轮（第二轮 `written: 0`）；lang 计数变化会带动 `migration/generated/*`，故必须重跑 `:migration-tools:generateReviewedContent` 并报告 digest。

### 9.3 决策草案（细节写入 **D156**）
- **(a) 能量**：沿用 **RU 1:1**、每次 **32,768**、capacity 40,000、包 1024/2048/4096、`>40000` 拒收（数字是 RU 原生量，不换算）。
- **(b) 产出形态**：复用该材料的现代 **`ore`** 形态（`gt6modern:form_ore` + `MATERIAL_ID`；注意 `ore_raw` 只对已评审子集（D094/D102/D107 overrides，如 Meteoric Iron / Ancient Debris / CrystalOres）可用，钻机的矿床材料不在其中——`MaterialFormStacks.create(gt6modern:malachite,"ore_raw")` 会抛 Unsupported），验收断言「产出材料 == 采样材料」；维度/石型选宿主 → 单一形态（记差异）。无矿分支按 9.1 的石型表；Bedrock 尘先查现代是否有该形态，有则用、无则丢弃并记录。
- **(c) 超额输入**：**保留爆炸**，威力映射到现代 power 并在 D156 写明具体值；测试断言仅包超上限时触发。
- **(d) HBM 列**：现代无对应 → 删除 override 分支，记为有意差异。
- **(e) 基岩语义**：现代 `BEDROCK_ORE_FLOOR`(large) 权重 **2**、`BEDROCK_SMALL_ORE_FLOOR`(small) 权重 **1**、`Blocks.BEDROCK` 权重 **0** 且不失败、其它方块失败；全普通基岩 → 结构成立但不可出矿（保留 legacy 语义，写成用例）。
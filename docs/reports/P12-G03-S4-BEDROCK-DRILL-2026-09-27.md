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
# P12-E03 切片设计报告 — legacy basic_processing 语义核对

- 任务：T6 [E03] legacy basic_processing 语义核对与切片设计（agents-steam / impl-e03）
- 约束：只读 legacy，不改生产代码。
- 旧版基线：`legacy-reference` @ `3703e40308c8c030763fd6297dea8b210d2a77b1`（已验证 `git log -1` 命中 pinned commit）。
- 日期：2026-09-04

## 0. 关键事实：该能力包在 main 已有实现

`docs/COORDINATION/CLAIMS.md` 记录 P12-E03 为 DONE（PR #159，head `d5e9d0bd`，2026-09-04 合并）。本工作区验证：`git merge-base --is-ancestor d5e9d0bd main` 为真。`docs/DECISIONS.md` D129、`docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md` 均已按已合并状态回填；`docs/PLANS/PHASE12-capability-packages.md` 第 54 行的 `PARTIAL` 行早于合并、未随 #159 更新。

**对团队的含义**：T7（实现首批处理器族）不应从零重写；应以「对 `d5e9d0bd` 的语义核对 + 缺口补齐」形式进行。本报告即该核对的设计基线。

## 1. legacy 真实语义（含出处）

legacy 单方块处理机的统一行为基类是 `gregapi/tileentity/machines/MultiTileEntityBasicMachine`（电版 `MultiTileEntityBasicMachineElectric` 仅改 TE 名，无额外逻辑；通量版 `MultiTileEntityBasicMachineFlux` 同理）。各处理器族（Crusher/Centrifuge/Sifter/Bath/Arc/Smelter/Drying/SteamCracking 等）不写处理循环，只通过 MTE 注册传入 `RecipeMap`（`mRecipes`）与能源参数。以下行为均出自该基类（行号按 pinned 文件）。

### 1.1 配方 map 消费

- 机器容量完全由 `RecipeMap` 派生：物品输入/输出槽数、流体输入/输出 tank 数全部取自 `mRecipes.mInputItemsCount / mOutputItemsCount / mInputFluidCount / mOutputFluidCount`（`getDefaultInventory`，L524–531；tank 创建 `readFromNBT2`，L159–162）。槽位布局 = 输入槽 + 输出槽 + 1 显示槽 + 流体 tank 显示槽（L530、L465–466）。
- 配方查找：`mRecipes.findRecipe(this, mLastRecipe, …)`，以 `mInputMax` 为能量上限做 available-energy 过滤（RF 时除以 `RF_PER_EU`）（L712）；找不到时若 `mCanUseOutputTanks` 允许，还会用**输出 tank** 的流体再查一次（L717–719）。`mLastRecipe` 优先复用（`mCanBeBuffered` 缓存，L721/L734）。
- 最少输入门槛：`mMinimalInputItems / mMinimalInputFluids / mMinimalInputs` 三重检查（L708–710）。
- 流体输入 tank 只接受 `mRecipes.containsInput(...)` 认可的流体；先匹配已含同类流体的 tank，再匹配空 tank（`getFluidTankFillable2`，L564–571；`funnelFill` 同规则 L903–914）。

### 1.2 并行度（parallel）

- `mParallel` 为每批最大并行次数（NBT `NBT_PARALLEL`，L130）。
- `canOutput(Recipe)` 返回 `rMaxTimes`（初值 `mParallel`），随输出槽剩余堆叠空间逐项收缩（L620–667）。
- 并行放大分两档：
  - `mParallelDuration == false`（默认）：输出总量按 `tMaxProcessCount` 倍放大，能耗/时长不变——但电类机器受 `mInput / tRecipe.mEUt` 上限约束（`UT.Code.bind(1, tMaxProcessCount, mInput / max(1, mEUt))`，L743），即并行倍数受实际供电能力限制。
  - `mParallelDuration == true`：并行倍数先用 `aRecipe.getAbsoluteTotalPower() * rMaxTimes <= mInputMax * 600` 封顶（L628，链式处理最多 30–120 秒当量），随后 `mMaxProgress = mMinEnergy * duration * tMaxProcessCount / efficiency`（L768）——即「并行 batch 串行拉长时间、单倍功率」。
- 消耗输入时再次用 `isRecipeInputEqual(tMaxProcessCount-1, …)` 确认可用份数（L731/744），输入不足自动降倍。

### 1.3 堵塞输出（blocked output）

- `canOutput` 在以下情况返回 0 并 `mOutputBlocked++`：输出槽被占用且（`mMode & 1` 或 `mNeedsEmptyOutput`）要求全空；输出物类型不匹配；堆叠空间不足；流体输出 tank 满（> `max(16000, 1+amount*mParallel)` 且非 VOID_OVERFLOW 流体）或空 tank 不足（L631–666）。
- 配方通过但输出放不下 → `FOUND_RECIPE_BUT_DID_NOT_MEET_REQUIREMENTS`，本轮不消耗输入、不开工（L723/736）。
- 完成 tick 输出失败时产物**保留**在 `mOutputItems/mOutputFluids` 缓冲，进度钉在 `mProgress = mMaxProgress`，能量状态清零，等待下次输出可放（L837–841）——现代实现对应 `ProcessingPhase.OUTPUT_BLOCKED`（`BasicProcessingRuntime.tick`，L57–61/L83–93）。
- 模式位（螺丝刀切换 `mMode`）：bit0=仅当输出全空才生产；bit1=仅接受空输入槽（L358–364）。

### 1.4 能源约束

- 输入窗口：`mInputMin = mInput/2`、`mInputMax = mInput*2`（L126）；能量包 size 超过 `mInputMax` 会 `overcharge` 爆机（L493–495）。
- `doWork`：仅当 `mEnergy >= mInputMin && mEnergy >= mMinEnergy` 才 active；每 tick 结束无条件 `mEnergy -= mInputMax`（下限 0）（L780–793）——即按最大包数满额扣电，这是 legacy 的真实语义（现代按精确 rate 消费是 INTENTIONAL_CHANGE，见 D129）。
- 能耗/时长：`mEUt < 0` 为发电类（`mOutputEnergy=-mEUt`，`mMaxProgress=duration`）；否则 `mMinEnergy = mEUt * tMaxProcessCount`（非 parallelDuration；TU 例外不乘），`mMaxProgress = mMinEnergy * duration / efficiency`（L761–772）。
- Cheap overclocking：`!mCheapOverclocking` 时，若 `mMinEnergy < mInputMin`，反复 `mMinEnergy *= 4; mMaxProgress *= 2`（L773）——这是「供电不足时隐式降速 4x 能耗 2x 时长」的补偿，现代实现未复刻（D129 已记为有意差异）。
- 停机：软锤重置清空进度/产物缓冲（L366–372）；`mStopped` 时拒绝能量注入（L490）；`doInactive` 且 `CONSTANT_ENERGY` 时进度清零（L894）。
- 点火类（`mRequiresIgnition`，如 BurnMixer；Smelter 不点火、走 cheap overclocking 档）：需 `TOOL_igniter` 点燃（`mIgnited=40`）或已 active 才 apply 配方（L724/737、L373–379）。点火注册仅 BurnMixer（`Loader_MultiTileEntities` L1595–1598）与 Coke Oven（多方块，L1193）。

### 1.5 库存/自动化/持久化（平台面）

- 槽位可访问性按面 mask（`mItemInputs/mItemOutputs` + auto-in/out 面）计算 `ACCESSIBLE[7][]`（L533–545）；`canInsertItem2` 只进输入槽、同物限单槽、`mRecipes.containsInput` 过滤（L548–554）；`canExtractItem2` 只出输出槽（L556–559）。
- 流体 tank 视图按面分流：`getFluidTankFillable2 / getFluidTankDrainable2 / getFluidTanks2`（L564–597）；输出 tank 轮询排水（`SERVER_TIME/20` 轮转，L577）。
- 打掉机器：input/output tank、输出物品与输出流体全部 `GarbageGT.trash` 销毁（`breakBlock`，L600–607）——设计上接受丢失；软锤同理。产物缓冲持久化在 NBT（L243–247）。
- tick 失败保护：`onTickFailed` 清零全部进度/缓冲，防复制（L434–440）。
- `onTick2` 每 tick：能量自增（TU）、流体自动输出、`doWork`、每 600 tick 结构自检（L451–468）；配方重查触发条件：点火中/库存变化/刚开机/每 1200 tick（L800、L895）。

## 2. 切片归属

### core（纯逻辑，禁 net.minecraft/net.neoforged）

对应 `d5e9d0bd` 已有结构：`BasicProcessingConfig`（catalog 行→输入窗口 [mInput/2, mInput, 2*mInput]、效率、并行上限、parallelDuration、TU 标志）、`BasicProcessingPlanner`（配方 map 归一化、双索引、selector、模板存在性、chance 输出、普通/parallelDuration 批次、按族能源 rate）、`BasicProcessingRuntime`（IDLE→PROCESSING→OUTPUT_BLOCKED/PAUSED 生命周期、产物恰好一次缓冲）、`BasicProcessingSnapshot`（版本化 schema-2 持久状态）。

本次核对确认的现代有意差异（均已有 D129 背书）：按计划精确 rate/tick 消费能源（不复刻满额扣电 + cheap overclocking + excess-packet 加速）；共享 tank 容量用 NeoForge 整数上限而非按配方图重算。

### neoforge（平台集成）

`MachineBlockEntity`（schema-2 外层/嵌套状态与 schema-1 迁移、ONE-WAY 自动化视图、原生 packet buffer）、12+12 物品槽与 6+9 弹性 tank 的适配、Gt6MachineCapabilities 端点。D080 的 11 行无 EU 消费者目录行重绑（Smelter/Drying/SteamCracking→HU、Centrifuge→RU）。

## 3. 对 T7/T9 的建议验收基线

1. 不新增配方；map 无配方的机器保持 idle。
2. DOWN 为共享输出端点、其余面为输入端点（完整 side mask 归 P12-E02/E10）。
3. 逐条对 §1.1–1.4 语义写 focused core 单测（并行两档、输出堵塞保留、能源窗口、点火档）；对 §1.5 写 neoforge 适配/persistence 测试。
4. 任何对 legacy 的新偏差先落 `docs/DECISIONS.md` 再实现。
5. 若发现 `d5e9d0bd` 与 §1 语义相悖，作为修复任务处理而非重构。

## 4. 主要 legacy 参考

- `gregapi/tileentity/machines/ITileEntityProcessor.java`
- `gregapi/tileentity/machines/MultiTileEntityBasicMachine.java`（1036 行，行为核心）
- `gregapi/tileentity/machines/MultiTileEntityBasicMachineElectric.java`、`MultiTileEntityBasicMachineFlux.java`
- 处理器族均为 MTE 注册该基类 + 各自 `RecipeMap`（`gregtech/tileentity/multiblocks/*` 为多方块对应物，不在本包范围）

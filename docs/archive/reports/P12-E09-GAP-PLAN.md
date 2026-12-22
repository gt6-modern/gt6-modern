# P12-E09 — 多方块结构形成域：缺口盘点 + 切片计划

- 任务包: `P12-E09` — multiblock part/processor/storage/energy 的结构形成、失效、处理和保存（`PHASE12-capability-packages.md` 状态 `OPEN`）
- 分支: `agent/agents-steam/p12-g08-beehives`（worktree `.wt/e03`）
- 本批交付: **S1 切片**（多方块结构基础框架）+ 本盘点
- legacy 锚定 commit: pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`

## 1. Legacy 多方块体系盘点（pinned legacy-reference）

| 组件 | 位置 | 行数/规模 | 语义 |
|---|---|---|---|
| 控制器接口 | `gregapi/tileentity/multiblocks/ITileEntityMultiBlockController.java` | 81 | `isInsideStructure` / `checkStructure(forceReset)` / `onStructureChange` / `onToolClickMultiBlock`；`Util.checkAndSetTarget` 逐格绑定 part、消耗玩家背包方块（builder wand 修复）、越界保护（被别的控制器占用则失败） |
| 控制器基类 | `gregapi/tileentity/multiblocks/TileEntityBase10MultiBlockBase.java` | 226 | `mStructureOkay/mStructureChanged` 双标志；NBT `NBT_STATE+".str"` 持久化；朝向数据 bit3 打包 formed 给客户端贴图；每 600 tick 重校验 + `doDefaultStructuralChecks`；builder wand / 放大镜工具入口；formed/未 formed 双套贴图（multiblockmains colored/overlay × front） |
| Part 实体 | `gregapi/tileentity/multiblocks/MultiTileEntityMultiBlockPart.java` | 693 | part 持有 `mMode`（`ONLY_ITEM_FLUID_ENERGY` 等 IN/OUT 位掩码）+ 控制器 target 引用；fluid/item/energy/logistics/crucible 全部委托控制器；绑定失效即散架 |
| 机器基类 | `TileEntityBase10MultiBlockMachine`（同包） | — | formed 前置 + RecipeMap 处理循环、输入输出路由 |
| 具体结构 | `gregtech/tileentity/multiblocks/*` | ~40 类 | CokeOven（98 行：3x3x3 空心 26 耐火砖+中心空气）、DistillationTower、LargeBoiler、Crucible、Mixer、Shredder、LargeTurbine 等；每类一个手写 `checkStructure2` 三重循环 |

## 2. main 现状 vs 缺口

**已有（不算结构形成）**：
- T127E：`MULTIBLOCK_PART/PROCESSOR/STORAGE/ENERGY` 4 个目录族 + `MachineBlock/BlockEntity` 壳（`org.gt6modern.neoforge.machine`）
- H03 S9：multiblock_part 45 台 blockstate/model/loot；multiblockmains 146 张纹理已迁移
- H03 S2：`MachineVisualState` running/overlay 通道（形成后视觉可挂接）

**完全缺失**：结构定义、逐格校验、形成触发、part↔controller 绑定、形成失效检测、形成后处理/存储行为。grep 全 Java 源 `Multiblock|multiblock` 无任何运行时代码 —— 与 `OPEN`（"目录/方块壳不算结构形成或运行时完成"）一致。

## 3. 切片计划

| 切片 | 内容 | legacy 对应 | 状态 |
|---|---|---|---|
| **S1（本批）** | 纯核框架：`MultiblockPartSpec`（Kind=CONTROLLER/AIR/MACHINE_PART + family+mode）、`MultiblockStructureDefinition`（含 `hollowBox` 工厂、Coke Oven 首个实例）、`MultiblockFormationCheck/Result`（逐格证据）、`MultiblockFormedState`（formed/design/mode + 中性 packed 编码）；neoforge `MultiblockStructureRuntime`（朝向旋转、世界逐格分类、NBT 快照）+ 9 个测试 | `checkStructure2` 数据化 | ✅ 本批 |
| S2 | part↔controller 细绑定：part BE 记录 controller 引用，邻居变更/600 tick 重校验，破坏一格即失效 | `checkAndSetTarget`/`onStructureChange`/周期重校验 | 待做 |
| S3 | 控制器接入真实机器：formed 状态接入 `MachineVisualState`（H03 S2 通道）→ formed 贴图；放大镜/builder wand 工具钩子 + 本地化 tooltip | 工具入口/`updateClientData` | 待做 |
| S4 | MULTIBLOCK_PROCESSOR 处理循环（RecipeMap、输入输出路由）→ 解锁 F03/F08 | `MultiBlockMachine` | 待做 |
| S5 | MULTIBLOCK_ENERGY/STORAGE 行为（turbine/boiler/tank）→ 与 E06 联合验收 | 对应族 | 待做 |
| S6 | builder wand 消耗背包补方块 + 空气位自动清空 | `checkAndSetTarget` 背包路径 | 待做 |

## 4. S1 验收标准（本批）

1. core 不 import `net.minecraft.*`；结构/校验/状态全部在 `core/multiblock`
2. Coke Oven 定义与 legacy 等价：3x3x3 空心 26 part + 1 内部空气 + 控制器格
3. 形成校验逐格报告 Deficiency（缺失/空气位被占/方块不符）
4. `MultiblockFormedState.packed()/unpack()` 往返无损；默认未形成
5. neoforge 运行时：定义空间 +Z 随朝向旋转；NBT 快照往返；缺 tag 回落 UNFORMED
6. `:core:test :neoforge:test` 全绿；`runData` 双跑 written:0

## 5. 决策记录

- 逐格证据（Deficiency）取代 legacy 纯 boolean，供放大镜/测试消费 —— `INTENTIONAL_CHANGE`（行为等价，诊断增强）
- part mode 的数值位掩码（`ONLY_*`）保留为目录数据，不进 core 常量
- definition space 用 +Z=朝向 的旋转，替代 legacy `getOffsetXN/YN/ZN` 命令式偏移

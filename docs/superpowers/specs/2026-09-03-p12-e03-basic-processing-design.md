# P12-E03 basic_processing 共享运行时设计

## 目标与边界

把机器目录中的整个 `basic_processing` 行为族从通用能量占位壳切换为真实、服务端权威的配方消费者。任意目录行只要其 `recipeMapId` 中存在已加载配方，就共享同一套多物品/多流体事务、并行、并行时长、概率输出、输出堵塞、能量暂停和保存恢复语义。

本包不扩充 P12-F02/F03 的配方内容，不实现 P12-E10 的完整 GUI、多人退出门或逐机器侧面策略，也不重做 P12-E02 的全族通用库存框架。现有专用 `kinetic_crusher` 纵切片保持不变。

## 旧版依据

- `gregapi/tileentity/machines/MultiTileEntityBasicMachine.java`
  - `getDefaultInventory`：配方图决定输入/输出物品槽及流体槽。
  - `canOutput` / `checkRecipe`：先做最坏情况输出容量检查，再确定并行数并原子消费输入。
  - `mParallel` / `mParallelDuration`：普通并行提高每 tick 功率；并行时长保持功率并延长时长，且受 600 tick 工作量上限约束。
  - `getOutputs` / `getFluidOutputs`：开始时逐单位抽取概率输出并缓冲。
  - `doActive`：能量不足暂停；完成输出放不下时保持满进度与缓冲输出，稍后重试。
  - `readFromNBT2` / `writeToNBT2`：保存能量、输入/输出、进度和缓冲输出。
- `gregapi/data/RM.java`：basic processing 使用的配方图最大为 12 个物品输入、12 个物品输出、6 个流体输入和 9 个流体输出。

## 方案选择

### 采用：纯 core 计划器/状态机 + 一个 NeoForge 共享适配器

纯 core 层新增目录归一化配置、批次计划和可保存状态机；NeoForge 层只负责真实 `ItemStack`/`FluidStack`/packet energy 的预检与提交。所有目录机器继续使用既有 `MachineBlockEntity`，由其在 `basic_processing` 家族时委托共享运行时。

这样既能用字面量测试锁住旧版事务和并行语义，也不会把 Minecraft 类型带入 core。新增配方图只需加载配方，不需要再新增 BlockEntity 类。

### 未采用：继续扩展专用 Crusher 状态机

专用 Crusher 只有一进一出、KU 交替相位和独立菜单。强行加入多槽、多 tank 和任意能量族会把已验收纵切片变成条件分支集合，并扩大回归面。

### 未采用：每个配方图单独一个 BlockEntity

basic_processing 当前包含数十个配方图和 247 个目录行。逐图实现会重新制造旧微切片模式，无法满足“全族共享运行时”的能力包边界。

## Core 设计

`BasicProcessingConfig` 从一个 `MachineCatalogEntry` 生成：

- 把 `gt6modern:recipe_map/<path>` 归一化为 core 的 `gt6modern:<path>`；
- 从 `energyAccepted` 解析原生能量族；
- 从目录 `input` 派生 `min/recommended/max = max(1, input/2), input, input*2`；
- `parallel=0` 按旧版默认值 1 处理；
- `efficiency=0` 按 10000 处理；
- 识别 `parallelDuration` 和时间单位 `TU`。

`BasicProcessingPlanner` 先按目录并行上限、全部 consumed item、template item 的存在、全部 fluid input、普通并行的推荐输入功率以及并行时长的 600 tick 工作量上限求最大批次。输出容量由平台用“全部概率输出均命中”的最坏情况预检；预检通过后，计划器才逐输出单位调用注入的 0–9999 roll 并固化精确缓冲输出。

普通并行保持配方时长并把每 tick 能量乘以批次；`parallelDuration` 保持每 tick 能量并把时长乘以批次。零功率配方不从 packet buffer 取能。效率通过向上取整延长运行时长。此现代实现固定按所需能量逐 tick 消费，不复刻旧版用任意超额 packet 加速进度的隐式 overclock；该差异会写入 DECISIONS。

`BasicProcessingRuntime` 只接受完整计划。它在能量不足时暂停，在完成输出不匹配时进入 `OUTPUT_BLOCKED`，恢复容量后只提交一次；保存快照包含配方 ID、批次、精确物品/流体缓冲输出、功率、进度和总时长。

## NeoForge 设计

`BasicProcessingInventory` 固定提供旧版配方图上限 12 输入 + 12 输出槽。对外 capability 只能向输入槽插入、只能从输出槽抽取；内部事务按 material/form 身份跨槽预检和精确消费，并能拆分大于单堆上限的缓冲输出。

`BasicProcessingFluidStorage` 固定提供 6 输入 + 9 输出 tank。对外 capability 只向输入填充、只从输出排出；内部事务按 fluid identity 跨 tank 预检/消费/提交。容量采用 NeoForge `int` 上限作为共享运行时的弹性上界，替代旧版根据完整 recipe map 内容动态放大的 tank；逐图容量与侧面策略留给 P12-E02/E10。

`BasicProcessingMachineRuntime` 在同一个服务端 tick 内完成：按能源族查找目录指定 recipe map（同时查询 generalized 与 fluid-only selector 两个索引）→ 求最大批次 → 最坏输出预检 → 固化概率输出 → 提交输入 → 按功率推进 → 完成或堵塞。目录的 `steamcracking` 拼写归一化为已加载的 `steam_cracking`。`MachineBlockEntity` 在 basic family 时不再执行发电占位逻辑，并公开 item/fluid/native packet capabilities。

外层机器保存 schema 升到 2；schema 1 能量/太阳能存档继续迁移读取。旧 basic 壳把空的 emitted family 当成通用 heat placeholder；只有与新 receiver 同族的旧能量才保留，其他族丢弃而不进行隐式转换。basic processing 的库存、tank、selector 与运行快照使用独立 schema 2 子结构，并从子 schema 1 以 selector 0 迁移。损坏或不完整的 basic 子结构拒绝加载，而不是部分恢复造成复制。

## 验收

- core 测试覆盖目录归一化、普通并行、并行时长、全部输入、逐单位概率、零功率、能量暂停、堵塞和一次性完成/恢复。
- NeoForge 测试覆盖真实 ItemStack/FluidStack capability 方向、跨槽/跨 tank 原子事务、NBT 往返和整个 catalog family 的共享运行时构造。
- `MachineBlockEntity` 测试证明 basic family 暴露三种真实端点且保存 schema 迁移成立。
- 远端 Docker 分别运行 focused tests、完整 `test` 与完整 `build`。
- 独立 reviewer 检查后只创建 Ready PR，绝不自行合并。

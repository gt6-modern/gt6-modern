# T127E 完整机器与多方块目录报告

日期：2026-08-21

旧版基线：`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`

结论：**T127E 已完成第一阶段（目录 + 语义账本 + 运行时骨架）；Phase 12 尚未完成。** 本任务完成了全部机器的身份、参数、族分组与注册/持久化骨架，配方数据和完整 GUI/美术仍属 T127F/T127H。

## 1. 本任务交付

### 1.1 确定性机器目录（T127E 核心）

新增 `tools/migration/.../LegacyMachineCatalogGenerator.java`（约 1,300 行），从固定旧版 `Loader_MultiTileEntities.java` 解析：

- **1,354 个活跃注册变体**（排除 12 个注释行，与 T120 扫描器一致）；
- 全部变体归入 **26 个行为族**，无 unknown 遗留；
- 每条含：modern block id、family、legacy class/id、材料表达式、纹理、recipe map、能源接受/发射家族、侧面映射、input/output/capacity/efficiency、tank 参数、parallel、hardness/resistance、fuelmap、designs、source 定位；
- 输出 `migration/generated/machine-catalog.json` + `-summary.json` + `core/.../machine/generated/machine-catalog.tsv`（runtime 读取）。

家族分布（summary 节选）：basic_processing 251、burning_box_generator 116、placeable 117、tool_machine 204、energy_converter 93、fluid_tank 88、gear_box 61、nuclear_reactor 49、multiblock_part 45、battery_box 42、storage_item 44、multiblock_processor 32、steam_engine 28、boiler_tank 26、multiblock_storage 25、sensor 21、portal 19、multiblock_energy 18、laser_chain 15、transport 12、autotool 10、flux_compat 35、buildcraft_compat 5、crystal_charger 4、fluid_pump 4、computer 2。

### 1.2 T128 语义账本整合

`migration/resolutions/006-t127e-machines.json` 用 T120 真实 entryKey 解析全部机器候选：

- `machines`：255/255 终态（224 MIGRATED + 23 MODERN_REPLACEMENT + 8 PHASE_13_COMPAT）；
- `multitile_registrations`：1,354/1,354 终态（1,314 MIGRATED + 40 PHASE_13_COMPAT）；
- `energy_transport`：82/82 终态（61 MIGRATED + 9 PHASE_13_COMPAT + 12 由 T127E 补全的抽象/传输类）；
- 全局账本：**4,171 终态、1,290 部分、23,658 未审核**（机器相关类别零 UNREVIEWED / 零 PARTIALLY_MIGRATED）。

T127D 的 54 条机器类 `PARTIALLY_MIGRATED` 移交 T127E（005 不再输出它们，避免重复 source key）。

### 1.3 core 运行时骨架

- `MachineFamily`（26 族枚举）、`MachineCatalogEntry`、`MachineCatalog`（TSV 加载，1,354 条，按 id/family/legacyId 查询）；
- `EnergyMachineState` + `EnergyMachineSnapshot` + `EnergyTickResult` + `EnergyMachinePhase`：覆盖燃烧箱/锅炉/蒸汽机/转换器/电池盒/水晶充电器/激光/齿轮箱/多方块能量/反应堆的能量生产-存储-发射语义，含显式溢出损失、守恒记账、暂停与快照恢复；
- `StarterRecipeMaps` 扩展 68 个 legacy `RM.*` recipe map id（T127F 配方数据接入点）。

### 1.4 neoforge 注册与资源

- `MachineBlock`（catalog-driven 世界壳，水平朝向）、`MachineBlockEntity`（能量族通用壳：native packet 能力、serverTick 发射、schema-1 NBT 持久化）；
- `Gt6Blocks` 批量注册 1,354 个 `machine/<family>/<legacyId>` block（strength 取自 catalog）；
- `Gt6BlockEntities` 每族一个 BlockEntityType（含 26 族的 block 集合）；
- `Gt6MachineCapabilities` 为 10 个能量族注册 NATIVE_PACKET_ENERGY 能力；
- `MachineBlockAssetsProvider`：为 1,354 个机器 block 生成 blockstate + block model + item model（路径含 `/` 的显式处理，沿用 T127D 教训），loot 由 self-drop 覆盖。

## 2. 验证

- `:migration-tools:generateMachineCatalog` / `verifyMachineCatalog`：通过，digest `5c2d1da68c0426e7fe3d2173dce0ad99f8d0cc7fed9b375884cd3fb182fa3cf4`；
- `:migration-tools:test`：全通过（含新 `LegacyMachineCatalogGeneratorTest`）；
- `verifySemanticCoverage`：通过，ledger digest `e492b3ac0d29f503da4fb376e04b43f262bced7842b42964c6c7e740f3e32ce8`；
- `:core:test`：全通过（含 EnergyMachineStateTest/MachineCatalogTest）；
- `:neoforge:test`：全通过（含 MachineBlockEntityTest）；
- 两次 `runData`：13,661 文件，第二次 zero writes（确定性）；
- `./gradlew build`：通过；
- 修复：机器 blockstate 的 `variants` 由数组改为 object（提交 `613f3c0`），真实客户端加载验证通过；
- **完整自动验收（WSL Docker 容器 `eclipse-temurin:21-jdk`，`qa/run-acceptance.sh`）：全部通过** —— 构建/单元测试通过、Datagen 一致性通过、真实专用服务器世界测试通过（Phase 5 能量链、Phase 6 流体、Phase 8 传输、Phase 9 红石/过滤/覆板 + 保存重启）、无界面客户端资源加载通过；Core 151 测试、NeoForge 167 测试；测试 JAR SHA-256 `7febe4d769db7be01925517fc7c56bc9ff1bda659c1e25b9d884ed9778210250`。

## 3. 有意差异（D075）

- 数字 MultiTile ID → namespaced catalog path；
- 可变注册表 → 生成式不可变 TSV/JSON；
- 版本化语义 NBT 取代 raw legacy NBT；
- Flux-only / BuildCraft-only 类保持 PHASE_13_COMPAT（D073）；
- 抽象/GUI 辅助类为 MODERN_REPLACEMENT；
- 占位 iron 纹理为 T127H 呈现，不是玩法身份；
- 完整配方数据留 T127F，完整 GUI/美术留 T127H。

## 4. 下一任务

T127F — Complete recipes and progression（本任务不实现它）。

## 5. 能量壳加固（2026-08-21 后续）

目录能量壳在 `3a821ed` 之后的加固（对应决策 D076，未包含于第一阶段提交）：

- 发射改为 **probe/commit**：每 tick 先以 simulate 探测相邻 `NATIVE_PACKET_ENERGY` 接收者需求，再按序提交整包；未送达单位经 `returnUndelivered` 退回缓冲（上限为容量，超出部分记为显式 `overflowDiscarded`）；
- 提交发射时从缓冲扣除包单位与转换损耗；缓冲不足以覆盖两者时按比例缩减，保证 `emit + loss == stored`（全额消耗、无赤字）；转换损耗不退还；
- 生产溢出跨 tick 累加到 `overflowDiscarded`（此前为单 tick 覆盖）；
- `receivePacket` 对 size×amount 算术溢出安全拒绝（返回 0）；
- 机器存档 schema 版本不匹配时跳过并输出服务器警告，区块照常加载，机器从默认空缓冲启动（schema 版本仍是前向兼容面）；
- `MachineCatalog.loadDefault()` 单例缓存；`MachineBlock` CODEC 构造器语义与能量能力文档化；
- 新增/补强测试：`EnergyMachineStateTest`（损耗扣除、全额排空、缩减发射、溢出累计、退回封顶与无操作、记账复位、溢出安全）、`MachineBlockEntityTest`（探测/分发、类型跳过、probe→commit 一致、unsupported schema 跳过、真实持久化内容断言）、`MachineBlockAssetsProviderTest`（blockstate object-map 格式回归，对应 `d9c9eee` 修复）。
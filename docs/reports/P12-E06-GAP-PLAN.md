# P12-E06 缺口盘点与首批切片计划（电池/转换器/充电器/gear/laser/nuclear）

- 基线：main `2d5bdd070`，分支 `agent/agents-steam/p12-e06-battery`
- pinned legacy：`3703e403`（worktree 子模块未初始化，legacy 证据取自主检出同 commit）
- 状态：盘点完成；首批切片 S1 已锚定，实施待下一 attempt（同 P12-G03 先例：行为变更切片需足量上下文逐行核对 legacy）

## 1. main 已有（验证过）

| 能力 | main 证据 |
|---|---|
| 通用能量壳（接收/发射/暂停/溢出，覆盖 catalog 全部能量族行） | `MachineBlockEntity` + `EnergyMachineState/EnergyMachinePhase/EnergyTickResult`（core.machine）：serverTick → probeDemand → emitToReceivers；solar 行为活动发射（D 级已审） |
| native packet handler 六面/sided 暴露 + catalog facing | `Gt6EnergyHandler`、`Gt6EnergyCapabilities`（createSided）、`MachineEnergySides`（ISSUE-178） |
| solar panels | `SolarPanelState/Snapshot/Environment`、`ToggleSolarPanelPayload`、`SolarPanelGameTests` |
| 能量 NBT/快照/适配器 | `PacketEnergyBuffer/Snapshot/Nbt`、`KineticEnergyBuffer/Nbt`、`Packet/KineticEnergyCapabilityAdapter` |
| 传输/能量包 conservation 测试 | `BoundedPerTickTransferConservationTest`、`TransportMidTransferSaveReloadTest` |

## 2. catalog 体量（E06 域）

battery_box 42（EU 27/LU 12/QU 1）、energy_converter 93（RU 41/EU 19/KU 18/MU 5/CU 5/HU 5）、crystal_charger 4、nuclear_reactor 49、laser_chain 15、gear_box 61、multiblock_energy 18。

## 3. 缺口清单（优先级降序）

1. **battery_box 电池耗尽语义**：legacy `MultiTileEntityBatteryBox(.Large)` —— 电池槽内电池物品放电填充内部 buffer、电量可视化、耗尽电池变空电池。main 仅有通用 buffer shell，无电池物品交互。legacy 锚点已定位（`energy/storage/MultiTileEntityBatteryBox.java`）。
2. **energy_converter 家族间转换语义**：legacy `TileEntityBase10EnergyConverter` —— EU↔RU↔HU 等族间转换与损耗；main 的 shell 仅做同族接收/发射，无族间转换。锚点已定位。
3. **crystal_charger 充电语义**：legacy `MultiTileEntityCrystalCharger(.Large)` —— 对手持/槽内充电物品充能。
4. nuclear_reactor / laser_chain / gear_box：多方块/多块结构依赖，属 P12-E09/E10 依赖域，靠后。

## 4. 首批切片 S1（建议）

**battery_box 电池放电填充语义**（42 行 catalog 覆盖最大、语义独立、可 focused 测试）：
- core：`BatteryBoxState`（槽位内电池物品扫描 → 按 legacy 放电速率转移至 buffer）纯逻辑。
- neoforge：BE 接线 + container 槽位。
- legacy 逐行核对源：`MultiTileEntityBatteryBox.java`（energy/storage 包）。
- 验收：focused 测试锁放电速率/空电池转换/满 buffer 暂停；datagen 双跑 written:0。

S1 未在本 attempt 实施的原因：legacy BatteryBox 需逐行核对电池物品放电速率/槽位数/空电池转换语义（约 500+ 行 legacy），当前上下文余量不足以保证逐行核对准确性标准；同 P12-G03 先例，先交付盘点计划，实施待下一 attempt。

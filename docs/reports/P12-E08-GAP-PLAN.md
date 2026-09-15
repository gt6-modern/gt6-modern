// P12-E08 传感器/计算机/传送门域缺口盘点

- 基线：main `3c28de1e1`，分支 `agent/agents-steam/p12-e08-sensor`
- pinned legacy：`3703e403`
- 状态：盘点完成；E08 域（sensor 21 / portal 19 / computer 2 / autotool 10 = 52 行）仅 cover 系已有纯核行为，其余为铁占位方块壳——缺口清单如下。

## 1. main 已有

| 能力 | main 证据 | 对应 legacy |
|---|---|---|
| Cover 系纯核行为（7 种 cover） | `core/machine/Cover*Behavior/Mode`（controller/ fluid filter/ item filter/ redstone emitter/ resource filter/ shutter） | legacy cover 体系（GT5/6 Covers） |
| Cover 注册/铁占位方块 | `MachineBlockEntity` + `Gt6MachineCapabilities`（item/fluid/energy sided handler） + NEI 身份 | 同上 |
| TreeHole（可交互容器） | `TreeHoleBlock(+Entity/Placement)` | legacy TreeHole |

## 2. 缺口清单（优先级降序）

1. **sensor 21 行**：legacy GT6 传感器（成对 detector/emitter、可编程 Redstone 输出）——main 仅有铁占位方块壳。RedstoneEmitterCoverBehavior 已有但为纯核行为类，未接入 BE/方块注册。
2. **portal 19 行**：legacy GT6 传送门系统（多方块结构/维度链接）——main 仅有铁占位方块壳。依赖多方块框架（E09）。
3. **computer 2 行**：legacy GT6 计算机/终端——main 仅有铁占位方块壳。低优先（2 行）。
4. **autotool 10 行（EU/KU 能量工具站）**：main 仅有铁占位方块壳；需要能量接入+物品交换语义。
5. **cover 行为接入 BE**：RedstoneEmitter/ItemFilter/FluidFilter/ResourceFilter/Shutter/Controller 纯核行为类已写但未接入 MachineBlockEntity 的 sided handler 管线。

## 3. 实施顺序建议

1. **S1：cover 行为接入 MachineBlockEntity sided handler**（cover 纯核已写，仅接线）——最小可验证切片。
2. **S2：sensor 基础交互**（redstone 输出/检测器对标 legacy GT6 传感器）。
3. **S3：portal 多方块框架对接**（依赖 E09）。
4. **S4：computer 终端**（2 行，最低优先）。

## 4. 验收标准

- S1：每 cover 的 sided handler 行为与纯核行为类一致（focused 测试锁定）；datagen 双跑 written:0。
- S2-S4：逐个切片按混合来源路径实施（CC0 A 类 / 原创+tint B 类）；legacy 语义逐行核对。

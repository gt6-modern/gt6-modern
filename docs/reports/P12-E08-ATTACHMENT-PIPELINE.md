# P12-E08 S1a — Attachment 框架管线审计报告

- 基线：main `3c28de1e1`，分支 `agent/agents-steam/p12-e08-sensor`
- 性质：只读审计；未改任何资产与生产代码。

## 1. 框架架构（24+ 类，4 层）

### 第 1 层：类型/值对象

| 类 | 角色 |
|---|---|
| `AttachmentId` | 稳定 ID（Comparable，Base64 解码） |
| `AttachmentSide` | 六面枚举 DOWN/UP/NORTH/SOUTH/WEST/EAST（匹配 MC Direction ordinal） |
| `AttachmentKind` | 分类（COVER / 等） |
| `AttachmentAccessPolicy` | record(5 boolean)：allowsConnection/ItemInsert/ItemExtract/FluidFill/FluidDrain；ALLOW_ALL/BLOCK_ALL 常量 |
| `AttachmentFields` | 通用字段容器 |
| `AttachmentHostState` | record(stopped: boolean) — 宿主机全局停止/运行 |
| `AttachmentMetrics` | 传感器度量（current/max/selectedMode 等） |
| `AttachmentVisual` | 视觉快照接口 |

### 第 2 层：行为接口与实现

| 类 | 角色 |
|---|---|
| `AttachmentBehavior`（接口） | 每 cover 语义：id/defaultAttachment/validate/interact/**accessPolicy**/allowsItemInsert/Extract/allowsFluidFill/Drain/controlledHostStopped/visualState |
| `CatalogAttachmentBehavior` | 数据驱动实现——从 `AttachmentCatalogEntry` 构造，evaluate → AttachmentRuntimeAction |
| `CatalogAttachmentRuntime` | 共享公式：proportionalSignal/booleanSignal/redstoneSignal/transferLimit/selectedMode |

### 第 3 层：注册与目录

| 类 | 角色 |
|---|---|
| `AttachmentRegistry` | behavior 注册表（register/behavior/require） |
| `CompleteAttachmentCatalog` | 条目目录（entries/get/byItem/createBehaviorRegistry） |
| `AttachmentCatalogEntry` | 单条目数据 |

### 第 4 层：运行时状态

| 类 | 角色 |
|---|---|
| `SideAttachment` | 单面 attachment（id + configuration + state） |
| `SideAttachmentSet` | 六面集合（revision 追踪、install/remove/interact/accessPolicy 分发） |
| `SideAttachmentSetSnapshot` | 持久化快照 |
| `SideAttachmentVisualSnapshot` | 客户端视觉快照 |

## 2. 数据流（cover 过滤点）

```
MachineBlockEntity
  └─ SideAttachmentSet (per BE instance)
       └─ SideAttachment (per face)
            └─ AttachmentBehavior.accessPolicy(side, attachment, hostState)
                 → AttachmentAccessPolicy (5 boolean flags)
                      ├─ allowsItemInsert  → gate itemHandler(side).insert
                      ├─ allowsItemExtract → gate itemHandler(side).extract
                      ├─ allowsFluidFill   → gate fluidHandler(side).fill
                      ├─ allowsFluidDrain  → gate fluidHandler(side).drain
                      └─ allowsConnection  → gate nativeEnergyHandler(side)
```

**确切接入位置**：`MachineBlockEntity` 的三个 sided handler 方法——
- `itemHandler(Direction side)` L158
- `fluidHandler(Direction side)` L168
- `nativeEnergyHandler(Direction side)` L185

每个方法应在返回底层 handler 之前检查 `SideAttachmentSet.accessPolicy(side)` 对应的 boolean 标志。若 policy 阻止操作 → 返回 null（或受限 handler）。

## 3. MachineBlockEntity 应接入的确切位置

`MachineBlockEntity` 需新增/持有 `SideAttachmentSet` 实例。接入步骤：

1. **持有状态**：`private final SideAttachmentSet attachments = new SideAttachmentSet();`
2. **过滤接线**：`itemHandler/fluidHandler/nativeEnergyHandler` 三个方法在返回前检查 `attachments.accessPolicy(AttachmentSide.fromDirection(side), hostState)` 对应 boolean；阻止时返回 null。
3. **持久化**：`SideAttachmentSetSnapshot` 序列化进 `gt6modern_machine` NBT。
4. **安装/移除**：玩家右键放置 cover → `attachments.install(side, attachment)`；扳手拆卸 → `attachments.remove(side)`。

## 4. 兼容性说明

- `covers` 的 7 种纯核行为类（CoverController/ItemFilter/FluidFilter/ResourceFilter/RedstoneEmitter/Shutter + 基类 ResourceFilter）已实现 `AttachmentBehavior` 接口——可直接注册进 `AttachmentRegistry` 并通过 `SideAttachmentSet` 使用。
- `CatalogAttachmentRuntime` 共享公式（proportionalSignal/booleanSignal/redstoneSignal/transferLimit）已在纯核层完成，与 MachineBlockEntity 接线解耦。

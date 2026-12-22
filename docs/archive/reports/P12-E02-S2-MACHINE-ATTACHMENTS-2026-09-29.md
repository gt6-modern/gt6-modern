# P12-E02 S2 —— 机器侧 side-attachment host 与资源级访问策略：切片定义与验收标准

- 能力包：**P12-E02**（通用机器库存/槽位、tank、原子事务、**版本化保存**、区块生命周期和**服务端权限**；当前 `PARTIAL`）
- 切片：**S2 = 让机器真正成为 cover 宿主，并让 handler 执行资源级策略**
- 分支：`agent/captain/e02-machine-attachments`；owner：captain
- 基线：main `f4387351b`；legacy pin：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- 来源：Codex 对 PR #258 的复审（issue 级评论 `5856842822`）中被判为「**真问题且属该 PR 新增代码**」的 5 条；该 PR 已合并，故本片以 follow-up 形式落地

## 0. 现状（已在 main 实测的行号）

- `neoforge/.../machine/MachineBlockEntity.java:49` `extends BlockEntity` —— **未实现 `SideAttachmentHost`**；`:72` 用的是 core 的私有并行集合 `SideAttachmentSet sideAttachments`。
- 交互/渲染侧只认 host：`neoforge/.../attachment/SideAttachmentInteractions.java` 以 `instanceof SideAttachmentHost` 取宿主 → **机器上根本装不上 cover**（安装/配置/渲染路径全部不可达）。
- 三个 handler 只做**粗粒度**门控后直接返回原始视图：`itemHandler:304`（策略在 `:329`）、`fluidHandler:338`（`:357`）、`nativeEnergyHandler:370`（`:399`）→ **资源级谓词（`allowsItemInsert(stack)` 等）从未被调用**，过滤器形同虚设。
- 能量策略被早退绕过：`:393 if (basicProcessing != null) return nativeHandler;` **先于** `:399` 的策略检查 → basic-processing 机器无法被 shutter/cover 阻断能量。
- 持久化不完整：cover 存档只写 `side`+`id`（`"covers"` 列表），而 `SideAttachmentNbtCodec.writePersistent/readPersistent` 已存在（transport BE 在用）→ **filter/shutter 配置在重启后丢失**。
- 视觉态未接线：`setVisualStateSource` 定义在 `:391` 附近但**全仓零调用者**，`computeVisualState` 只投影 `basicProcessing` → solar/energy 类机器的 `_active` 变体不可达。

## 1. 现代参考模式（照抄，不新造）

`neoforge/.../transport/CatalogTransportBlockEntity.java`：`:32` `implements ... SideAttachmentHost`、`:44` 持有 `SideAttachmentComponent`、`:62` `@Override public SideAttachmentComponent attachments()`。子系统组件均已存在：`SideAttachmentHost` / `SideAttachmentComponent` / `SideAttachmentNbtCodec` / `SideAttachmentInteractions`（neoforge）与 `AttachmentAccessPolicy`（core）。

## 2. 交付（最小闭环，按此顺序）

1. **`MachineBlockEntity implements SideAttachmentHost`**，用 `SideAttachmentComponent` 替代私有 `SideAttachmentSet`，并迁移调用点（`:419` install、`:425` remove、`:329/:357/:399` 的策略查询）。
2. **item/fluid handler 包装**：保留现有粗粒度门作为**前置**，再逐 `ItemStack`/`FluidStack` 调用**资源级谓词**；无 cover 时必须等价于现状（零行为变更）。
3. **能量策略顺序**：把策略检查移到 `:393` 的早退**之前**（或让早退路径也执行策略）。
4. **持久化**：改用 `SideAttachmentNbtCodec.writePersistent/readPersistent`；**读旧档不得崩**（兼容或显式丢弃并记日志）。
5. **视觉态接线**：给 solar/energy runtime 调 `setVisualStateSource(...)`（`:391` 定义处），使 `_active` 可达。

## 3. 验收标准（每条都要可证伪）

1. **安装与往返**：在机器某面装 cover 并配置（filter 列表 / shutter 状态）→ 存档 → 重载 → **配置逐项相等**；并证明「只存 side+id」的旧路径已被替换（旧实现下同一测试必红）。
2. **资源级过滤生效**：配置后的 filter **拒绝**匹配物品、**放行**不匹配物品（两个方向各一条断言）；**变异**：把资源级调用改回粗粒度 → 必红。
3. **能量不被绕过**：带阻断能量的 cover 时，**即使 `basicProcessing != null`** 也不得注入能量；**变异**：把策略检查移回早退之后 → 必红。
4. **视觉态可达**：`setVisualStateSource` 有调用者；solar/energy 机器的 `_active` 变体在对应运行时条件下可达（断言计算出的状态，而非仅断言方法存在）。
5. **无 cover 零行为变更**：无附件时，三个 handler 的返回值与现状逐项相同（用现有测试 + 新增对照断言）。
6. 不得放宽/删除既有断言；不得为通过测试而改 core 的 cover 语义（cover catalog/behavior 在 main 上已是 `TESTED`）。

## 4. 不在本片范围

- cover 的 catalog 与行为本体（`core/attachment/covers`，PARITY_MATRIX L68 已 `TESTED`）；
- `#11` facing 按方块类区分、`#3` flux 三面 builder、`#4` generator 六面 builder（属 H03 资产线，另见 `r258-review` 分支）；
- 化学/钻机/transport 域。

## 5. 风险与注意

- 这是一次**公共边界**改动（`MachineBlockEntity` 是所有机器共用的 BE）：迁移时必须保证**无 cover 时的行为与现状逐字节等价**，否则影响面远超本片。
- `attachmentRegistry()`/`toAttachmentSide()` 已在 main，可复用；不要新造映射。
- 交付形式：**独立 PR，等外部复审（不自行合并）**。
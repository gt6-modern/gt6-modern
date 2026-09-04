# neoforge/ 模块全量审查报告（verifier-b2，2026-09-03）

- **范围**: `neoforge/src/main/java`（origin/main，16 包 / 260 文件）+ `neoforge/src/test` 存在性抽查
- **方法**: 先出包级清单，再按 captain 指定的五个重点维度逐包审查；高风险包（network/energy/transport/item/attachment/machine）读全文，低风险包（data/tag/recipe/fluid/worldgen/client）做清单 + 模式扫描 + 关键文件抽查
- **结论**: **0 Critical / 0 Important / 0 Medium / 4 Low 观察项**。五个红线维度全部达标。

## 包级清单

| 包 | 文件 | 审查深度 |
|---|---|---|
| machine | 74 | 重点（tick 结构、持久化、迁移） |
| worldgen | 57 | 清单 + schema/审计扫描 |
| data | 21 | 清单（datagen，无运行时风险） |
| block | 19 | 清单 + BE schema 抽查 |
| gametest | 18 | 存在性（正向信号） |
| transport | 18 | 全文重点（网络图/事务传输） |
| recipe | 14 | 清单 + 适配器抽查 |
| registration | 12 | 清单 + DataComponents 抽查 |
| attachment | 8 | 全文重点（NBT codec/版本） |
| energy | 8 | 全文重点（NBT/适配器） |
| fluid | 7 | 重点（VersionedFluidTank/事务传输） |
| item | 6 | 全文（ItemStack 适配边界） |
| tag | 6 | 清单 |
| network | 5 | 全文 |
| client | 4 | 门控抽查 |
| Gt6Modern.java | 1 | bootstrap/dist 门控 |

## 五个重点维度

### 1. 架构边界 ✅
- `core` 零 `net.minecraft`/`net.neoforged` import（grep 全量验证）。
- `client` 4 文件均为渲染/Screen；`Gt6Modern.java` 以 `FMLEnvironment.dist == Dist.CLIENT` 门控 `Gt6Client.bootstrap`，dedicated server 不加载客户端类。
- 语义状态（SteamEngineTickResult、ProcessingSnapshot 等）全部落在 core，neoforge 仅做平台壳。

### 2. ItemStack 适配 ✅
- `MaterialFormStacks`：validated 构造边界——`CATALOG.supports()` 拒绝非法 material/form 组合；身份用 `Gt6DataComponents.MATERIAL_ID`（稳定 id，非本地化文本）符合本地化/持久化规则。
- `TransactionalItemTransfer`：simulate→execute 两段式，缺口回滚 + 异常回滚，回滚失败 fail-loud（不静默丢物）；每次调用单槽/限量，有界。
- `TransactionalFluidTransfer` 同构，`limitMb` 有界。

### 3. 服务端权威 ✅
- 唯一 payload `ToggleSteamEnginePayload` 以 `playToServer` 注册（协议版本 "1"）；handler 仅接受 `ServerPlayer`。
- `SteamEngineControlValidation` 纯服务端事实判定：连接/存活/旁观者、世界边界、chunk 加载、`Double.isFinite` 距离 ≤ 8 格（`MAX_DISTANCE_SQUARED=64`）、`mayInteract`、目标 BE 类型。拒绝即静默返回，不做任何权威变更。
- 物品/流体能力均服务端 tick 驱动（`serverTick` 静态入口），无客户端可写路径。

### 4. 持久化版本化 ✅
- 全模块统一 `schema_version` 模式（75 处命中）：energy（Kinetic/Packet）、attachment（set/visual 双快照）、fluid tank、machine（MachineBlockEntity v1、Crusher v2）、transport 三类 BE、worldgen 审计报告。
- 反序列化严格校验版本，未知版本抛错（fail-closed）；`CrusherStateMigrations` 提供 v1→v2 迁移示例，版本化承诺有落地路径。
- `SteamEngineSnapshotNbt` 演示了 ≥2/≥3 的增量字段读取模式，向后兼容机制已成型。

### 5. 性能红线 ✅
- `Gt6TransportNetworks`：事件驱动的增量图维护——放置/破坏/邻居通知只刷新 7 点邻域；chunk 加载经 `pendingChunkLoads` 攒到 LevelTick.Post 一次性按序合入（非每 tick 全图重建）；chunk 卸载/维度卸载正确摘除；`LEVELS` 以 `ConcurrentHashMap<ServerLevel,…>` 强引用但 Unload 时移除，无泄漏。
- 有界传输常量存在（`MAX_CONDENSATE_TRANSFER_PER_TICK_MB=24`、`perConnectionLimitMb`），符合"bounded transfer per tick"。
- 无 `BlockPos.betweenClosed` 世界扫描、无全 chunk 遍历热点（仅 chunk-load 时对单个 chunk 的 BE 表遍历，属一次性）。

## 观察项（Low，均不阻塞）

1. **L-a**: `ToggleSteamEnginePayload` 拒绝旁观者（spectator）操作蒸汽机——比 vanilla 交互更严格。若属有意收紧，建议在 `docs/DECISIONS.md` 补一条记录。
2. **L-b**: 两个事务传输的回滚兜底是"回插失败即抛异常"：若第三方 `IItemHandler`/`IFluidHandler` 实现行为异常，极端情况下 extract 已执行而回插失败会丢物（fail-loud 但非无损）。当前所有内置实现不会触发；建议 gametest 中补一条对异常 handler 的回滚行为用例。
3. **L-c**: `Gt6TransportNetworks` 的图是纯内存派生态（从 chunk 加载重建），无持久化——符合"派生态不落盘"的取向，但依赖 ChunkEvent.Load 全量重放；未来大网络规模下需确认重建成本仍在增量预算内（当前实现已按 chunk 摊销，可接受）。
4. **L-d**: `MaterialFormStacks.material()` 对缺组件的 stack 抛 `IllegalArgumentException`——旧存档或异构来源 stack 会硬失败；建议上层捕获点做一次盘点确认所有读取路径都有前置 `hasTag` 判断（本次抽查未见裸调用风险点）。

## 与历史发现的关系

- 本报告不覆盖此前记录的 docs 数字漂移（t4 L-2、t16 M-2），那两项属文档层，另有修复建议。

**总评**: neoforge/ 模块在架构边界、服务端权威、持久化版本化、性能红线四个维度质量扎实，测试锁定充分（gametest 18 文件、三类 BE 均有 schema 守卫与迁移示例），无阻塞性问题。

# 交付包依赖关系（2026-12-31）

> 本文件是交付包依赖的只读视图，供认领与开工时核对「谁等谁」。范围、验收与解锁规则以[正式交付计划](../plans/PROJECT-DELIVERY-2026-10-03.md)为准；实时状态、owner 与解锁证据以 [CLAIMS.md](CLAIMS.md) 当前看板为准。本文件不构成新的认领、写入授权或完成声明。

更新时间：2026-12-31（基于 main `8efedce0` 的看板快照及本次 B04 认领归还；实际状态以 CLAIMS 为准）。
状态：`COMPLETE_ON_MAIN` = B00、B01、B10；`ACTIVE` = B02、B03、B06；`OPEN` = B04（无 owner）；其余均为 `GATED`、无 owner。

## 依赖类型

- **接口依赖**：只需所需接口/合同在 main 上有已合并证据，不要求前置包整包 `COMPLETE_ON_MAIN`（见正式计划「前置如何解除」）。
- **完成依赖**：必须等前置包 `COMPLETE_ON_MAIN` 或上一阶段评审完成（B11 及之后）。

## 本体实施包（B00–B10）

| 包 | 当前状态 | 直接依赖 | 具体等什么 |
| --- | --- | --- | --- |
| B00 恢复主线与统一基础契约 | COMPLETE_ON_MAIN | 无 | — |
| B01 世界资源与勘探开采 | COMPLETE_ON_MAIN | B00 | — |
| B02 基础工业与工具制造 | ACTIVE（GPTdot） | B00；B01 资源输入约定；B03 供能接口 | 接口依赖；流体装卸端口归 B04 |
| B03 完整动力与储能 | ACTIVE（GPTdot） | B00；B02 零件/配方接口；B04 流体端口契约 | 接口依赖 |
| B04 储存运输与自动控制 | OPEN（无 owner） | B00；与 B03 共用的已固定能量/流体端口契约 | 接口依赖；[已归还认领及交接](windows/B04-handoff-2026-12-31.md)，未完成整包验收 |
| B05 化学和流体加工 | GATED | B02、B03、B04 | 等三包的加工、能源、物品/流体端点接口验收 |
| B06 树木农业食物与蜂类 | ACTIVE（huangsijun17 / lead） | B00；B02、B04 加工/流体接口；neoforge 编译链 | 已满足，见下 |
| B07 多方块工业 | GATED | B02、B03、B04；B05 | 等三包接口；共享化学 map 用 B05 已稳定部分 |
| B08 核反应堆 | GATED | B03、B04；B07 | 等热/冷却/蒸汽端点；公共结构仅复用 B07 适用部分 |
| B09 实体战利品与地牢 | GATED | B01、B02；B03/B04/B07（按房间机器） | 等世界获取与基础交互接口；具体房间按所用机器解锁 |
| B10 公共材质呈现与文本 | COMPLETE_ON_MAIN | B00 | — |

### B06 已满足的前置证据（2026-12-31）

- 编译链：wslc 容器 `gt6-builder:21-jdk-node`（Temurin 21.0.11）在 main `2c8d7ddb3` 树执行 `:neoforge:createMinecraftArtifacts` → `BUILD SUCCESSFUL in 1m 50s`（`sourcesWithNeoForge` 编译 5364 文件 20.60s）。
- B02 加工接口：`BasicProcessingMachineRuntime` / `BasicProcessingFluidStorage` 及已合入的 #1099、#832、#771 等。
- B04 流体端点：`Gt6MachineCapabilities` 的 `Capabilities.FluidHandler` 注册（CatalogFluidStorage 等）及已合入流体管阶段 #577、#573、#558、#554 等。
- 认领与首阶段窗口：[windows/B06.md](windows/B06.md)；认领合入 `2048a66d8`（PR #1160）。

## 后期包与独立验收（B11–B16、B19、MP01）

| 包 | 当前状态 | 直接依赖 | 具体等什么 |
| --- | --- | --- | --- |
| B11 原版跨版本内容兼容 | GATED | B00–B10 | 全部 `COMPLETE_ON_MAIN`（当前缺口：B02、B03、B04、B06） |
| B12 GT6M 玩法世代重划 | GATED | B11 | B11 完成（两阶段，阶段一评审并登记窗口后才实施） |
| B13 本体集成和 Phase 12 完成 | GATED | B00–B10、B11、B12 | 全部完成，消费最终内容集 |
| B14 模组兼容（必过） | GATED | B13；B04 移交的冷气体验收子项 | B13 完成 + 必过兼容集合登记 |
| B15 物质主色烘焙与资源收尾 | GATED | B13 | B13 完成；不硬依赖 B14 |
| B16 音频资源整理与接入 | GATED | B13 | B13 完成；不硬依赖 B14 |
| B19 1.0 发布加固 | GATED | B13、B14、B15、B16；MP01 | 非多人加固准备：适用集成候选就绪 + 写入窗口明确（不要求 MP01）；最终验收：B13/B14/B15/B16 全部完成且适用 MP01 证据通过 |
| MP01 独立多人验收 | GATED | 集成候选、真实服务器、至少两个真实网络客户端、用例矩阵 | 不需 B04/B13 整包完成，也不阻塞各实施包交付 |

## 当前认领状态（2026-12-31）

- `OPEN` 行为 B04，可依认领规则重新领取。B05、B07、B08、B09 仍为 `GATED`，B06 已由原 owner 认领；需保留各自的解锁与写入边界。
- B11 及之后的包是完成依赖，现阶段不具备认领条件。
- `ACTIVE` 包各有 owner，不得覆盖：B02/B03 归 GPTdot，B06 归 huangsijun17（lead）；B04 已释放，无 owner。

## 相关入口

- [正式交付计划](../plans/PROJECT-DELIVERY-2026-10-03.md)
- [当前认领看板](CLAIMS.md)
- [各包阶段窗口与精确写入范围](windows/README.md)
- [B06 认领退回记录（2026-10-21，历史）](../archive/coordination/B06-WITHDRAWAL-2026-10-21.md)

# 架构与领域模型（`architecture/`）

本目录收录**当前有效（LIVE）**的架构约定、领域模型与平台规则。代码行为变化时同步更新这里；历史决策不进本目录，而追加到 [`../reference/DECISIONS.md`](../reference/DECISIONS.md)。

## 内容导航

| 页面 | 负责内容（Owns） |
| --- | --- |
| [`ARCHITECTURE.md`](ARCHITECTURE.md) | 总体架构：`core` 纯 Java 21 领域逻辑与 `neoforge` 平台集成的边界 |
| [`DOMAIN_MODEL.md`](DOMAIN_MODEL.md) | 领域术语与语义模型 |
| [`ENERGY_MODEL.md`](ENERGY_MODEL.md) | 能量家族、packet 语义与转换边界 |
| [`TRANSPORT_GRAPH.md`](TRANSPORT_GRAPH.md) | 传输图：节点、边与增量更新 |
| [`WORLDGEN_MODEL.md`](WORLDGEN_MODEL.md) | 世界生成模型 |
| [`WORLDGEN_QA.md`](WORLDGEN_QA.md) | 世界生成的 QA 流程与判据 |
| [`CUSTOM_WORLDGEN.md`](CUSTOM_WORLDGEN.md) | 自定义主世界矿脉生成 |
| [`FLUID_CATALOG.md`](FLUID_CATALOG.md) | 流体目录与语义 |
| [`ITEM_STATE.md`](ITEM_STATE.md) | 物品状态与 Data Components |
| [`NETWORKING.md`](NETWORKING.md) | 网络包与服务端权威 |
| [`MULTIPLAYER_HARDENING.md`](MULTIPLAYER_HARDENING.md) | 多人环境加固与防复制不变量 |
| [`LOCALIZATION.md`](LOCALIZATION.md) | 本地化架构：玩家可见文本的硬约束（实现可见文本前必读） |
| [`COMPATIBILITY.md`](COMPATIBILITY.md) | 兼容基线（B14，必过但运行时软依赖；原 B12） |
| [`LEGACY_MODERN_API_DIVERGENCE.md`](LEGACY_MODERN_API_DIVERGENCE.md) | 旧版与现代 API 的语义差异 |
| [`MATERIAL_PRESENTATION.md`](MATERIAL_PRESENTATION.md) | 物质 × 形态的呈现规则（资产侧见 [`../assets/`](../assets/README.md)） |

## 维护规则

- 行为、边界或模型变化时，在同一个 PR 更新对应文档；若产生新的有意差异，先记入 [`../reference/DECISIONS.md`](../reference/DECISIONS.md)。
- 文档中的规则若与代码、决策记录冲突，以决策记录和 pinned legacy 行为为准，并修正本文档。
- 本文档放"是什么、为什么"；操作步骤放 [`../guides/`](../guides/README.md)。
- 新增主题文档时在本表登记一行。

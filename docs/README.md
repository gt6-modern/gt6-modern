# GT6 Modern 文档门户

本页是 `docs/` 的唯一入口。文档按**用途**与**时效**分层：现行文档互相链接且由 CI 校验链接，历史证据整体冻结在 [`archive/`](archive/README.md) 且正文不再改写。

## 新会话 / 新贡献者：从这里开始

1. 根目录 [`AGENTS.md`](../AGENTS.md) — 工作方法、架构边界与完成报告格式。
2. [`docs/plans/PROJECT-DELIVERY-2026-10-03.md`](plans/PROJECT-DELIVERY-2026-10-03.md) — 当前正式交付计划（18 个已定义包 B00–B16、B19：B00–B13 本体实施包、B14 必过兼容（运行时软依赖）、B15–B16 资源/呈现、B19 发布加固；B17–B18 预留；独立 MP01 多人验收）。
3. [`docs/coordination/CLAIMS.md`](coordination/CLAIMS.md#current-delivery-board) — 唯一实时认领看板；只领取/更新既有行，阶段窗口与精确写入范围见 [`coordination/windows/`](coordination/windows/)。
4. [`HANDOFF.md`](../HANDOFF.md) — 当前基线与下一步摘要。
5. [`docs/reference/PORTING_PLAN.md`](reference/PORTING_PLAN.md) — 保留的项目目标、里程碑和行为要求。
6. [`docs/reference/DECISIONS.md`](reference/DECISIONS.md) — 全部决策与 Correction 记录（编号 `Dxxx` 为稳定锚点）。

> 实现工作请遵循 [`CONTRIBUTING.md`](../CONTRIBUTING.md) 与 [`GOVERNANCE.md`](../GOVERNANCE.md)。

## 目录地图

| 目录 | 用途 | 时效 | 维护方式 |
| --- | --- | --- | --- |
| [`architecture/`](architecture/) | 架构、领域模型、平台规则（能源、传输、世界生成、本地化、网络等） | **LIVE** | 随行为变化更新，改前先读对应决策 |
| [`assets/`](assets/) | 美术、呈现、来源与许可记录 | **LIVE** | 新资产导入必须同步登记 |
| [`guides/`](guides/) | 可操作指南：构建版本、CI、翻译、批量迁移、旧参考规则 | **LIVE** | 流程变化时更新 |
| [`plans/`](plans/) | 现行有效计划与实施计划书 | **LIVE** | 只增不改历史已批准范围；新计划用新文件 |
| [`coordination/`](coordination/) | 唯一认领看板、角色协作手册、阶段窗口 | **LIVE** | 由当前 owner 更新 |
| [`workflow/`](workflow/) | 执行循环、代码规范、角色模板 | **LIVE** | 流程约定变更时更新 |
| [`reference/`](reference/) | 权威记录与矩阵：决策、移植计划、旧版映射、验收矩阵、迁移对照 | **APPEND_ONLY** | 只追加/修正结论，不改写历史条目编号与含义 |
| [`evidence/`](evidence/README.md) | 仍被工具写入或被当前窗口授权追加的证据：PXL 锁表、视觉清单/截图、收口报告 | **MAINTAINED** | 只按工具或已登记窗口的授权更新；规则见本目录 README |
| [`archive/`](archive/README.md) | 冻结的静态历史报告、旧计划、旧看板、切片记录 | **FROZEN** | 不再维护、不追加、不据以认领任务 |
| [`github-settings.md`](github-settings.md) | 仓库治理设置、合并规则与回读/回滚流程 | **LIVE** | 随 [`github-settings.json`](github-settings.json) 同步 |

每个目录都有自己的 `README.md` 说明用途、内容范围、维护责任与边界；新增目录必须同时新增该目录的 `README.md`，`tools/github/test_governance_files.py` 会检查 `docs/` 下每个含文件的目录都有说明页。

## 时效约定

- **LIVE**：描述当前系统或当前流程；过期即为缺陷，应随改动更新。
- **APPEND_ONLY**：决策编号、矩阵条目与验收证据是审计锚点，只追加新条目或 `Correction`，不删改既有编号与语义。
- **MAINTAINED**：仍会被工具重新生成或由当前窗口追加的证据；更新方式受该工具或窗口约束，历史段落不可改写。
- **FROZEN**：静态历史快照，以文中日期与提交为准；其中的路径是当时的路径，不再改写。当前事实永远以 LIVE 文档和 `main` 为准。

## 架构与领域（`architecture/`）

| 文档 | 内容 |
| --- | --- |
| [`ARCHITECTURE.md`](architecture/ARCHITECTURE.md) | 模块边界：`core` 纯 Java 领域逻辑，`neoforge` 平台集成 |
| [`DOMAIN_MODEL.md`](architecture/DOMAIN_MODEL.md) | 领域术语与语义模型 |
| [`ENERGY_MODEL.md`](architecture/ENERGY_MODEL.md) | 能量家族、packet 语义与转换边界 |
| [`TRANSPORT_GRAPH.md`](architecture/TRANSPORT_GRAPH.md) | 传输图：节点、边与增量更新 |
| [`WORLDGEN_MODEL.md`](architecture/WORLDGEN_MODEL.md) / [`WORLDGEN_QA.md`](architecture/WORLDGEN_QA.md) / [`CUSTOM_WORLDGEN.md`](architecture/CUSTOM_WORLDGEN.md) | 世界生成模型、质量保证与自定义矿脉 |
| [`FLUID_CATALOG.md`](architecture/FLUID_CATALOG.md) | 流体目录与语义 |
| [`ITEM_STATE.md`](architecture/ITEM_STATE.md) | 物品状态与 Data Components |
| [`NETWORKING.md`](architecture/NETWORKING.md) / [`MULTIPLAYER_HARDENING.md`](architecture/MULTIPLAYER_HARDENING.md) | 网络包与服务端权威/防复制加固 |
| [`LOCALIZATION.md`](architecture/LOCALIZATION.md) | 本地化架构（玩家可见文本的硬约束） |
| [`LEGACY_MODERN_API_DIVERGENCE.md`](architecture/LEGACY_MODERN_API_DIVERGENCE.md) | 旧版与现代 API 的语义差异 |
| [`COMPATIBILITY.md`](architecture/COMPATIBILITY.md) | 兼容基线（B14，必过但运行时软依赖；原 B12） |
| [`MATERIAL_PRESENTATION.md`](architecture/MATERIAL_PRESENTATION.md) | 物质 × 形态的呈现规则 |

## 资产与呈现（`assets/`）

[`ASSET_PROVENANCE.md`](assets/ASSET_PROVENANCE.md)（来源与许可总账，导入资产前必读）、[`MACHINE_VISUALS.md`](assets/MACHINE_VISUALS.md)、[`STATIC_MATERIAL_TEXTURES.md`](assets/STATIC_MATERIAL_TEXTURES.md)、[`FLUID_PIPE_ASSET_PROVENANCE.md`](assets/FLUID_PIPE_ASSET_PROVENANCE.md)、[`UI_COMPONENT_AUDIT.md`](assets/UI_COMPONENT_AUDIT.md)、[`advanced-button-assets.json`](assets/advanced-button-assets.json)。

## 操作指南（`guides/`）

[`BUILD_VERSIONS.md`](guides/BUILD_VERSIONS.md)（固定版本与构建路线）、[`CI.md`](guides/CI.md)（GitHub Actions、检查与合并门禁）、[`TRANSLATING.md`](guides/TRANSLATING.md)、[`BULK_MIGRATION.md`](guides/BULK_MIGRATION.md)、[`LEGACY_REFERENCE.md`](guides/LEGACY_REFERENCE.md)（旧版参考的固定提交与只读规则）、[`REPO-HOUSEKEEPING.md`](guides/REPO-HOUSEKEEPING.md)。

## 权威记录（`reference/`）

- [`DECISIONS.md`](reference/DECISIONS.md)：全部决策。单文件、编号稳定；`D130` 存在历史重复编号，按原文保留。
- [`PORTING_PLAN.md`](reference/PORTING_PLAN.md)：保留的行为范围与里程碑。
- [`LEGACY_MAPPING.md`](reference/LEGACY_MAPPING.md)：旧符号 → 现代归属/分类。
- [`PARITY_MATRIX.md`](reference/PARITY_MATRIX.md)：领域行为验收状态矩阵。
- [`MIGRATION_MAP.md`](reference/MIGRATION_MAP.md)：本次文档重构的旧路径 → 新路径全量对照（外部旧链接按此查找）。

## 现行计划与协作

- 计划：[`plans/PROJECT-DELIVERY-2026-10-03.md`](plans/PROJECT-DELIVERY-2026-10-03.md)、[`plans/B04-STORAGE-TRANSPORT-CONTROL-2026-10-08.md`](plans/B04-STORAGE-TRANSPORT-CONTROL-2026-10-08.md)、[`plans/TEXEL-PXL-ASSET-PIPELINE-2026-11-18.md`](plans/TEXEL-PXL-ASSET-PIPELINE-2026-11-18.md)。
- 协作：[`coordination/CLAIMS.md`](coordination/CLAIMS.md)、[`coordination/PER-PR-TEAM-PLAYBOOK.md`](coordination/PER-PR-TEAM-PLAYBOOK.md)、[`coordination/windows/`](coordination/windows/)。
- 工作流：[`workflow/WORKFLOW.md`](workflow/WORKFLOW.md)、[`workflow/CONVENTIONS.md`](workflow/CONVENTIONS.md)、[`workflow/roles/`](workflow/roles/)。

## 维护中的证据（`evidence/`）与冻结归档（`archive/`）

- [`evidence/README.md`](evidence/README.md)：PXL 锁表（`evidence/data/`）、视觉族清单与截图（`evidence/screenshots/`）以及仍由当前窗口追加的收口报告（`evidence/reports/`）。其中的文件会被工具重新生成或被授权窗口追加，规则见该页。
- [`archive/README.md`](archive/README.md)：静态历史验收报告、阶段证据、旧计划、旧认领表与切片记录，全部只读冻结，**不得**从归档中领取任务或引用为当前验收结论。

## 文档维护规则

1. 一个主题只有一个活文档；历史报告不复制进活文档，改为链接到实际存放位置（`evidence/reports/` 或 `archive/reports/`）的具体文件。
2. 每个 `docs/` 子目录（含二级目录）必须有一个 `README.md` 说明用途、内容与维护规则；由 `tools/github/test_governance_files.py` 检查。
3. 新增决策追加到 `reference/DECISIONS.md` 下一个 `Dxxx` 编号，不改旧编号；新增交付报告/证据放在 `evidence/reports/`（仍会被继续追加或工具更新的）或 `archive/reports/`（已完成、冻结的），由当前包窗口登记，不再新建 `docs/reports/` 顶层目录。
4. 链接使用相对路径；活文档中的相对链接与纯文本 `docs/...` 路径由 `tools/docs/check_markdown_links.py` 校验（CI 的 `L1 fast lane` 会运行）；`reference/MIGRATION_MAP.md` 的每一行右列也必须是现存目标。
5. `docs/archive/**` 为冻结正文：仅当文件搬迁导致相对链接失效时修正路径，不改写内容、不追加；归档断链基线存于 `tools/docs/archive-link-baseline.txt`。
6. 路径迁移必须在 `reference/MIGRATION_MAP.md` 追加映射；目标必须存在，旧跳板页删除后右列直接指向保留下来的全文。

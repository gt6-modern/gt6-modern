# GT6 Modern 文档索引

入口顺序（新会话/新 agent 必读）：

1. 根目录 `AGENTS.md` — 工作方法与边界（最高优先）
2. [`PORTING_PLAN.md`](PORTING_PLAN.md) — 任务计划与进度（内嵌已完成边界）
3. [`DECISIONS.md`](DECISIONS.md) — 全部决策记录 D001–D0xx（线性追加，含 Correction 段）
4. [`LEGACY_MAPPING.md`](LEGACY_MAPPING.md) / [`PARITY_MATRIX.md`](PARITY_MATRIX.md) — 旧符号分类 / 相等性状态
5. [`LEGACY_REFERENCE.md`](LEGACY_REFERENCE.md) — 固定旧版参考的初始化与只读规则
6. [`../HANDOFF.md`](../HANDOFF.md) — 会话交接（最新状态）

## 目录结构

| 目录 | 内容 | 时效规则 |
|---|---|---|
| `WORKFLOW/` | 多角色 agent 工作流（循环框架/规范/角色模板） | 活文档，随流程改进迭代 |
| `PLANS/` | 各 T 任务的实施计划；Phase 12 新认领以 [`PHASE12-capability-packages.md`](PLANS/PHASE12-capability-packages.md) 的固定 40 个能力包为准 | 随任务冻结；能力包变更须保持 32–50 且净不增长 |
| `reports/` | 冻结的历史报告：T127A–T127F 各批报告、勘察、阶段审计、世界生成 QA 报告 | **写完即冻结**；数字冲突时以最新日期的报告 + `DECISIONS.md` Correction 段为准 |
| `topics/` | 主题参考：架构、能源模型、世界生成模型、本地化、网络、运输图等 | 活文档，随内容演进 |

## topics/ 速查

- 构建/基础设施：`topics/BUILD_VERSIONS.md`、`topics/CI.md`
- 架构与模型：`topics/ARCHITECTURE.md`、`topics/DOMAIN_MODEL.md`、`topics/ENERGY_MODEL.md`、`topics/WORLDGEN_MODEL.md`、`topics/TRANSPORT_GRAPH.md`、`topics/FLUID_CATALOG.md`
- 平台专题：`topics/LOCALIZATION.md`、`topics/TRANSLATING.md`、`topics/NETWORKING.md`、`topics/MULTIPLAYER_HARDENING.md`、`topics/ITEM_STATE.md`、`topics/ASSET_PROVENANCE.md`、`topics/COMPATIBILITY.md`
- 纵切片记录（冻结快照性质）：`topics/STEAM_SLICE.md`、`topics/BRONZE_FLUID_PIPE.md`、`topics/BRASS_ITEM_PIPE.md`、`topics/STARTER_RECIPES.md`、`topics/FLUID_RECIPES.md`、`topics/MACHINE_VISUALS.md`、`topics/STATIC_MATERIAL_TEXTURES.md`、`topics/UI_COMPONENT_AUDIT.md`、`topics/SIDE_ATTACHMENTS.md`、`topics/BULK_MIGRATION.md`、`topics/WORLDGEN_QA.md`、`topics/CODEX_TASK_PROMPT.md`

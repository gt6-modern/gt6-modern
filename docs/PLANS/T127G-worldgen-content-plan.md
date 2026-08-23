# T127G 实施计划 — Complete world and gameplay content

依据：`docs/PORTING_PLAN.md` T127G 节 + T127F 收口报告 §4 + HANDOFF T127G 前置。基线：HEAD `89a8609`；旧参考 `legacy-reference@3703e403` 只读。执行协议：`docs/WORKFLOW/`（多角色循环，每任务 实现→验证→修复→记账）。

## 全局约束

- 每 Y 高度/宿主规则必须按 MC 1.21.1 重划，禁止机械平移旧版 Y（含负 Y 平移禁令）。
- 每个世界生成批次后跑固定种子确定性测试（T102 scanner/qa 脚本模式）。
- Overworld/Nether/End 与 GT6 自有基础进度**不得**归入 PHASE_13_COMPAT；纯外国维度注册才可。
- 核心规则沿用 `docs/WORKFLOW/WORKFLOW.md` §核心规则（不并行实现者、账本恢复、文档数字实测、≤5 轮熔断等）。
- 每任务一个可审提交序列；`gradle test build` 全绿为提交前置。

## 任务

### Task 1：煤系材料解锁 CokeOven 39 行（跨批热身 + 流程首战）
T127F 收口标注的最高杠杆静态配方批：Coal/CoalCoke/Lignite/LigniteCoke/Oilshale/Asphalt 材料入目录（T120 provenance）→ 强制重跑 007/008/009 三仲裁脚本并更新锁计数（HANDOFF 前置 a 条）→ CokeOven 39 行（24 form-pending 中可表达部分 + 15 material-pending 核心行）走 reviewed batch 迁移。这也是新工作流（docs/WORKFLOW/）的首次全流程运行。

### Task 2：世界生成旧源勘察 + 目录审计
子 agent 勘察（读为主）：legacy 41 大矿脉注册（已迁 4）、77 小矿、48 基岩矿、35 vanilla 式矿、流体泉、岩层、岩石/矿坑/蜂巢、树木植物/原木、河流沼泽海洋——每类确切符号/文件/规模/参数（材料/权重/尺寸/Y/维度/生物群系）。产出 `docs/T127G_RECCE_*.zh_CN.md` + machine-readable 审计清单，供后续批次排序。T127G 计划文件依此细化 Task 3+。

### Task 3+：按勘察结果分批迁移（每批 = 勘察定义的一类内容）
预期批次（以勘察为准）：大矿脉余额 → 小矿 → 基岩矿 → vanilla 式矿 → 岩层/岩石 → 树木植物 → 流体泉/其他。每批：目录/定义 → reviewed batch → 注册/worldgen 适配 → 固定种子确定性测试 → 账本推进。批大小以单批可审为准。

### 收口：T127G 终审
最终宽范围审查（全量 diff + 跨批接口 + deferred 甄别 + 文档诚实性 + 仓库卫生）→ 收口修复 → HANDOFF 更新 → 停在 T127H 前。

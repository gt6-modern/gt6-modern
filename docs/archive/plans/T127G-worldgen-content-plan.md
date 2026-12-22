# 历史归档 — 不可认领

> HISTORICAL：本文件保留旧记录，不再提供当前任务、状态或执行顺序。当前只按 [正式交付计划](https://github.com/gt6-modern/gt6-modern/blob/main/docs/PLANS/PROJECT-DELIVERY-2026-10-03.md) 与 [CLAIMS 看板](https://github.com/gt6-modern/gt6-modern/blob/main/docs/COORDINATION/CLAIMS.md#current-delivery-board) 领取。

归档于 2026-10-03（UTC+8）；[固定源版本](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PLANS/T127G-worldgen-content-plan.md)。原文如下，相对 Markdown 链接改指源版本。

---

# T127G 实施计划 — Complete world and gameplay content

> 状态（2026-08-31）：本文件及勘察批次表保留为历史证据/包内检查点，不再提供新的可认领项目任务。T127G 剩余工作只按 `PHASE12-capability-packages.md` 的 P12-G01–P12-G09 认领；`Task 3+`、W-*、文件或账本分片不得继续扩张 CLAIMS。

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


### 收尾批 CW-1：含水方块（waterlogged）家族的统一处理（issue #61 扩展）

**依据**：issue #61（表面水域装饰未处理含水海草 waterlogged 状态）+ 团队评论 issuecomment-5468793373 的裁定口径 + 用户补充（遗迹等结构中的含水容器）。范围从单点（seagrass）扩展为含水方块族全普查+统一口径。

**问题定义**：1.21.1 中大量方块持有 waterlogged=true——海草族（seagrass/tall_seagrass/kelp/kelp_plant）、装饰族（chain/coral 系列/sign/banner/fence/door/stairs/slab 等）、结构容器（沉船/遗迹废墟/海底神殿等自然结构中的含水箱子、含水告示牌、含水楼梯等）——其 getFluidState() 硬编码返回 vanilla 水（模组无法改指向自定义流体）。现有 worldgen pass 的 classify 把这些格子归 OTHER/NOT_OPAQUE 并跳过——GT6 流体替换后与含水块视觉/物理不匹配；含结构容器时还可能影响战利品交互与渲染。

**受影响面（普查结论，实现时复核）**：
- Gt6SurfaceWaterFeature.classify（issue #61 主诉，WATER/OTHER 分支）
- Gt6BlackSandFeature / Gt6TurfFeature（DecorColumnReplacement 的 NOT_OPAQUE 分支同口径审视）
- OverworldSurfaceRockFeature.classifyContact（接触面若为含水块的语义）
- VanillaClayPitFeature.classify（矿坑盆壁遇含水块）
- 类似流体持有状态：bubble_column、以及结构生成路径中自然带入的含水方块（遗迹箱子/告示牌等——GT6 pass 不得破坏其含水状态与战利品容器语义，只跳过）

**统一口径（captain 裁定，随批入 DECISIONS 顺延新号）**：
1. 判定用 state.getFluidState().is(FluidTags.WATER)（tag 查询，热路径无逐 property 开销，天然覆盖全部含水方块：植被/装饰/结构容器/第三方模组）；
2. 含水格子在替换 pass 中视为水体家族：跳过不替换、保留原样（海草、含水箱子等原样保留），但水柱扫描连贯（不中断）；
3. 不试图改写含水方块的 fluidstate（vanilla 硬限制，决策记录注明）；
4. 结构容器特则：含水箱子/告示牌等除跳过外，须断言 pass 前后其 BlockEntity 与 blockstate 完全不变（防误替换破坏战利品）；
5. legacy 奇偶性说明：legacy 1.7.10 无 waterlogged 机制故无对应行为——此为现代化差异，非奇偶破坏。

**每文件验收**：core planner 单测（waterlogged 格归类 WATER 且不替换、水柱扫描不中断）+ neoforge fixture 测试（至少覆盖 seagrass/tall_seagrass/kelp/kelp_plant + 含水箱子带 BlockEntity 前后不变断言）+ 固定种子抽查（海草保留 + 遗迹结构完整性）+ 双跑零 diff + test build 两次。

**关联修复（顺带批）**：ore.bedrock.russelite 的 NetherBedrockOres 目录补注册（T128-WORLDGEN-2 草案裁定第 3 条，若该批已在别处交付则跳过）。

**排期**：下一 session 首批（good first issue 口径已定，可直接开工）；CLAIMS 认领行引用 issue #61。

### 收口：T127G 终审
最终宽范围审查（全量 diff + 跨批接口 + deferred 甄别 + 文档诚实性 + 仓库卫生）→ 收口修复 → HANDOFF 更新 → 停在 T127H 前。


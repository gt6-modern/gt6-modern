# HISTORICAL — 仅供历史追溯，不可认领

> 本文件是 2026-10-03 归档的旧计划。下文任务、状态、并行额度、执行规则和完成预测均已停用，不得据此领取或重做任务。
> 当前执行入口：[PROJECT-DELIVERY-2026-10-03.md](../../plans/PROJECT-DELIVERY-2026-10-03.md)；唯一认领入口：[CLAIMS.md](../../coordination/CLAIMS.md)。

归档来源：[原文件（main@241aecc6d05ded784e83f284af6685cfa7e27ed8）](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PLANS/PHASE12-capability-packages.md)。正文保留原历史内容；原有相对链接指向固定来源版本。

---

# Phase 12 有限能力包计划（2026-08-31 重基线）

状态：自本计划合入 `main` 后取代 T127E–T129 的自由微切片方式，成为 Phase 12 新认领的唯一任务清单。

最新执行修订：Owner 于 2026-09-08 批准 [九个完整功能包 + 一个 Issue 的十任务批次](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PLANS/TEN-TASKS-2026-09-08.md)，覆盖下文及 Survival M1 的旧 3/5 项上限。本批按完整功能边界认领，不以测试/审核角色或阶段切片凑数；40 包分母、单包单 owner、独立审查与外部合并门保持。

2026-09-08 Owner 批准的执行修订见 [Survival M1](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/PLANS/SURVIVAL-M1-2026-09-08.md)：并行上限改为最多 5 个经依赖/资源核对的能力包；允许真实功能阶段 PR，未满足整包验收仍为 PARTIAL。该修订覆盖下文旧的 3 包上限和第一波限定，不改变 40 包分母或最终验收。#159/#161 已合并；下表旧交付描述须结合主分支代码核对，不能直接作为重复认领依据。

基线：`main@7bda550f`；旧版参考：`legacy-reference@3703e40308c8c030763fd6297dea8b210d2a77b1`。

## 1. 为什么重划分

`docs/COORDINATION/CLAIMS.md` 已累计 133 个历史执行包，其中 T127G 60 个、T128 46 个。近期又出现按几十个账本 key、单个源文件片段或纯审计结果建立独立任务的做法。它提高了认领、构建、审查、PR 和聚合账本冲突成本，却没有形成有限的项目完成分母。

语义账本是覆盖证据，不是任务列表。当前 `main` 的 29,119 条候选中有 4,180 条终态、2,999 条部分迁移、21,940 条未审核，待关闭 24,939 条；资产 20,139 条和配方 3,169 条占待关闭面的 93.5%。这些条目必须由少量生成规则、真实运行时能力和成组裁定批量关闭，不得继续一条或几十条一个任务。

本计划把 T127E–T129 冻结为 **40 个能力包**。能力包是项目交付单位；文件、账本 key、审计分片和子 agent 角色都只能作为包内检查点。

## 2. 状态定义

| 状态 | 含义 | 是否计入完成 |
|---|---|---|
| `COMPLETE_ON_MAIN` | 验收边界已经在当前 `main`，有测试/报告/账本证据 | 是 |
| `DELIVERED_PR` | 完整能力包已在开放的 Ready PR，尚未进入 `main` | 否 |
| `PARTIAL` | `main` 或开放 PR 只有部分能力，尚不满足整包验收 | 否 |
| `OPEN` | 尚无满足能力包验收的实现 | 否 |
| `GATED` | 依赖尚未完成，禁止提前认领 | 否 |
| `BLOCKED` | 有明确外部阻塞，必须记录解除条件 | 否 |

开放 PR、已完成审计、目录身份和运行时骨架都可以成为证据，但不能自动把一个能力包标成完成。只有整包验收进入 `main` 后才能改为 `COMPLETE_ON_MAIN`。

## 3. 已完成并进入 main 的 Phase 12 基础设施/目录边界

以下 11 个既有 T 任务继续保留完成记录；括号内说明其完成边界，不能外推为后续运行时已经完成。

| 任务 | 状态 | 已完成边界 |
|---|---|---|
| T120 | `COMPLETE_ON_MAIN` | 29,119 条、13 类的确定性旧版内容清单和 provenance |
| T121 | `COMPLETE_ON_MAIN` | 仅接受 reviewed batch 的材料迁移生成器 |
| T122 | `COMPLETE_ON_MAIN` | capability 驱动的形态/物品生成边界 |
| T123 | `COMPLETE_ON_MAIN` | reviewed-source 配方生成管线，不代表完整配方图 |
| T124 | `COMPLETE_ON_MAIN` | 确定性翻译 key/content catalog 和缺失/陈旧报告 |
| T125 | `COMPLETE_ON_MAIN` | 社区翻译许可安全的对账流程，不代表所有文本已翻译 |
| T126 | `COMPLETE_ON_MAIN` | locale QA、占位符检查和贡献工作流 |
| T127A | `COMPLETE_ON_MAIN` | 1,497 个材料候选全部终态，材料目录完整 |
| T127B | `COMPLETE_ON_MAIN` | 形态、物品和方块身份/注册/基础资源面完整；具体行为仍由 E/F/G/H 包负责 |
| T127C | `COMPLETE_ON_MAIN` | 681 个运行时流体、453 个别名候选和固定容器目录完整 |
| T127D | `COMPLETE_ON_MAIN` | 能量/运输/覆板目录及通用契约完成；真实机器端点仍由 E 包负责 |

## 4. T127E–T129 固定 40 个能力包

### T127E — 机器与多方块（10 包）

| ID | 能力与整包验收边界 | 当前状态 | 当前证据/剩余边界 |
|---|---|---|---|
| P12-E01 | 1,354 个机器/多方块身份、26 行为族、注册、资源骨架和语义目录 | `COMPLETE_ON_MAIN` | T127E 目录报告；`machines`、`multitile_registrations` 已终态。身份完成不代表行为完成 |
| P12-E02 | 通用机器库存/槽位、tank、原子事务、版本化保存、区块生命周期和服务端权限 | `PARTIAL` | Crusher、容器、流体附件等已有真实切片；尚未覆盖全部需要这些能力的族 |
| P12-E03 | `basic_processing` 全族真实配方消费、并行、堵塞输出和能源约束 | `COMPLETE_ON_MAIN` | PR #159 已合并（`d5e9d0bd`，2026-09-04）：247 行全部接入一个事务性消费者，双配方索引、selector、chance 输出、普通/parallelDuration 批次、堵塞输出保留、schema-2 持久化（D130）；缺口审计（`docs/reports/P12-E03-GAP-AUDIT.md`）逐条核对 legacy 语义，点火档按 D132 推迟。E10 退出门（完整 GUI/side mask/多人/区块）仍开放 |
| P12-E04 | `tool_machine` 与 `autotool` 全族工具/玩家交互、耐久、权限和事务语义 | `PARTIAL` | Tap/Funnel/Nozzle/Hand Crank 等已有切片；不得再按单 ID 建项目任务 |
| P12-E05 | burning box、boiler、steam engine、generator 与热/蒸汽生产链 | `PARTIAL` | Bronze Steam Engine 与通用能量壳存在；全族生产、损耗、排放和保存未闭合 |
| P12-E06 | battery、converter、charger、gear/laser/nuclear 能量存储与转换族 | `PARTIAL` | 目录和通用状态机存在；receive-to-convert、真实世界端点及全族测试未闭合 |
| P12-E07 | fluid tank、pump、drum、cup/jug/can 等流体存储与输送族 | `PARTIAL` | 多个容器、鼓、旋转泵已在 main；剩余族和 world effects 需统一完成 |
| P12-E08 | sensor、computer、portal、placeable control 与机器侧运输设备 | `PARTIAL` | 个别 placeable/控制切片存在；完整传感、控制、传输和权限链未闭合 |
| P12-E09 | multiblock part/processor/storage/energy 的结构形成、失效、处理和保存 | `OPEN` | 目录/方块壳不算结构形成或运行时完成 |
| P12-E10 | 26 行为族统一退出门：GUI/菜单、保存重启、区块卸载、多人、无复制/丢失 | `GATED` | E02–E09 全部完成后执行；不得拆成每机器一个退出任务 |

### T127F — 配方与生存进度（9 包）

| ID | 能力与整包验收边界 | 当前状态 | 当前证据/剩余边界 |
|---|---|---|---|
| P12-F01 | 通用配方值模型、旧版提取器、reviewed batch 生成管线和 provenance | `COMPLETE_ON_MAIN` | T127F 批 A/B 及既有生成器已建立；不代表配方内容完成 |
| P12-F02 | 矿石处理完整链：ore/crushed/purified/centrifuged/dust/by-product | `PARTIAL` | 分支候选已用 8 个 reviewed profile 生成 316 条 Crusher/Shredder/Sluice/Centrifuge/Bath 配方，并将 resolution 007 的 F02 自有条目全部裁定为 MIGRATED；focused、ledger、完整 test/build、verifier、双次零写入 datagen，以及与已合并 P12-E03 head `d5e9d0bd` 的一次性组合 test/build 均已通过。仍须完成独立审查；P12-F02 PR 未合并，main 状态不变 |
| P12-F03 | 化学、流体、离心、电解、蒸馏、发酵和高炉类处理域 | `PARTIAL` | T127F 化学流体批及部分开放 PR 有证据；完整 map/消费者未闭合 |
| P12-F04 | 成型、热加工、合金、木材、挤压和 vanilla 改写域 | `PARTIAL` | 既有 reviewed batches/裁定存在；未形成完整可执行域 |
| P12-F05 | 食物、作物、药水和生物材料处理域 | `PARTIAL` | PR #118/#120 等提供部分实现/审计；未审核条目不能算完成 |
| P12-F06 | 燃料、锅炉、发电机和能量转换配方/燃料图 | `PARTIAL` | 目录和少量燃料证据存在；须与 E05/E06 联合验收 |
| P12-F07 | 手工、工具、装配、维修、OreDict listener 与物品转换域 | `PARTIAL` | 多个开放审计 PR 仍保留 UNREVIEWED；审计不等于运行时能力 |
| P12-F08 | 动态循环/handler/OreDict 规则 DSL：规则+特例而非逐调用展开 | `OPEN` | 当前 unresolved dynamic/loop 项必须在这一包内批量表达 |
| P12-F09 | 新生存世界端到端可达性：初始资源→机器链→全部非创造限定内容，零死端/意外环 | `GATED` | `ProgressionReachabilityChecker` 和当前报告已在 main，但 55 条迁移配方仅 4 条可达；依赖 E02–E09 与 F02–F08，离线报告必须由真实机器消费测试支撑 |

### T127G — 世界与玩法内容（9 包）

| ID | 能力与整包验收边界 | 当前状态 | 当前证据/剩余边界 |
|---|---|---|---|
| P12-G01 | 世界生成清单、现代 adapter、固定种子确定性/分布审计框架 | `COMPLETE_ON_MAIN` | T100–T103、T127G 勘察和审计工具已建立 |
| P12-G02 | Overworld 大矿脉、小矿及 stone/deepslate/gravel/sand 宿主族 | `PARTIAL` | 主体和多个材料/宿主 PR 已交付；须以完整 catalog+自然生成验收收口 |
| P12-G03 | 基岩矿、不可开采地板、指示花和抽取交互 | `PARTIAL` | 生成主体在 main，PR #77/#80 等含后续行为；需组合为一次能力验收；2026-09-09 补充：缺口评估文档 PR #264（head 1faacfcbc，纯文档 +47/−11）——内部预审通过（Overworld 33/Nether 39 条数勘误等 5 findings 已修），待双人外部审查 |
| P12-G04 | 岩层、层内/转换矿、mNoDeep、指示石和随机小宝石 | `PARTIAL` | 多个批次/开放 PR 已提供证据；纯 audit-only 分片不算完成 |
| P12-G05 | 流体泉、海洋/河流/沼泽、水浸保护、黑沙/泥炭/珊瑚 | `PARTIAL` | 泉与含水修复已在 main；完整自然调度及环境族仍需验收 |
| P12-G06 | 树、原木、植物、灌木、Glowtus、地表岩石和粘土坑 | `PARTIAL` | 多项实现已在 main/开放 PR；按完整自然生成和玩家交互收口 |
| P12-G07 | Nether 与 End 基础矿物、装饰及固定维度归属 | `COMPLETE_ON_MAIN` | PR #6–#9、#17、#41 等已合入；纯外国维度仍归 Phase 13 |
| P12-G08 | 蜂巢/实体、战利品、DungeonGT 与剩余 GT6 自有 gameplay 内容 | `OPEN` | 不得把 GT6 自有内容误标成兼容项；需要实体/结构决策和真实掉落 |
| P12-G09 | T127G 全域退出门：跨 Overworld/Nether/End 固定种子、可获得性、性能和回归 | `GATED` | G02–G08 完成后执行；勘察行数或审计表完成不能替代该门 |

### T127H — 资产与本地化（7 包）

| ID | 能力与整包验收边界 | 当前状态 | 当前证据/剩余边界 |
|---|---|---|---|
| P12-H01 | 当前完整注册表的 blockstate/model/item model/lang 结构覆盖锁 | `COMPLETE_ON_MAIN` | PR #48 已合入；新增内容必须持续满足同一门禁 |
| P12-H02 | 材料、形态、物品和通用方块的 provenance 资产族及生成规则 | `PARTIAL` | PR #205 开放，**纯资产交付**：13,853 个资产（13,591 png + 262 mcmeta）已导入并逐文件哈希锁定（`docs/reports/data/P12-H02-ASSET-SHA256.tsv`，IDENTICAL 13,838 / WHITESPACE_NORMALIZED_MCMETA 15，聚合 SHA `24B60D905BDCFB5F243806B7A6076DE2F15A8B08CEEE98F2606CB88105D8F48D`；`sha256` 列锁定已提交 blob、`legacy_path` 列记录 pinned 树精确大小写），logo/衍生品筛查 0 命中、全量 CC0 1.0；尚未进入 main。**呈现运行时门未闭合**：D152 已降级为 Deferred / plan-of-record，source family/form/fluid/bucket 的模型与客户端接线（含 681 流体 per-fluid source sprite，当前仍用共享 placeholder）属后续 H02 呈现批次；本包不声称 presentation 或实际客户端验收完成，用户审美验收保持独立。并行#203（agents-steam，6087a14fa）B0-C4独立批次证据保留于CLAIMS；其分支报告的剩余项不是本包的合并或验收结论 |
| P12-H03 | 机器、多方块、运输、覆板的模型、状态、GUI、动画和声音 | `PARTIAL` | Crusher/Steam/Cover 有部分锁定；1,354 机器不能按单机器切任务 |
| P12-H04 | 世界内容、植物、树、矿物、实体和环境视觉/声音 | `PARTIAL` | Glowtus、粘土等已有资产；需随 G02–G08 完整覆盖 |
| P12-H05 | 全部玩家文本的 `en_us`/`zh_cn`、术语一致性、参数兼容和字体白名单 | `PARTIAL` | PR #49/#50/#54 已合入并清理材料术语；未来 E/F/G 内容及非材料文本仍需最终闭合；2026-09-09 补充：S3 form 术语批 PR #269（head d63a7e3f7 已 merge main）——308 个 form.* zh 模板值重写 + fail-closed chineseFormPattern + 回归测试；1,329 键（S1/S2）已随 #247 在 main；内部预审通过（键集相等 13,052、BMP 扫描通过），待双人外部审查 |
| P12-H06 | 每个视觉族的真实客户端截图、资源重载、缺失纹理和审美验收证据 | `PARTIAL` | PR #56 有 manifest 管线但真实客户端验收未完成 |
| P12-H07 | T127H 全内容呈现退出门：零资源/语言/provenance 缺口 | `GATED` | E/F/G 内容冻结且 H02–H06 完成后执行 |

### T128 — 语义清单关闭（3 包）

| ID | 能力与整包验收边界 | 当前状态 | 当前证据/剩余边界 |
|---|---|---|---|
| P12-R01 | 确定性 inventory/ledger/resolution 生成与 fail-closed 门禁 | `COMPLETE_ON_MAIN` | D069/T128 基础设施已经在 main；账本结构完整性不等于内容完整 |
| P12-R02 | 集成所有已审交付，加入 triage，按 E/F/G/H 能力证据统一重生成并裁定剩余类别 | `PARTIAL` | PR #53 及大量开放 PR 是输入；只保留审计结论而无运行时能力的 key 必须回到所属能力包 |
| P12-R03 | 29,119 条全部终态、零 `UNREVIEWED`、零 `PARTIALLY_MIGRATED`、零重复/孤儿 | `GATED` | E10、F09、G09、H07 和 R02 全部完成后一次关闭 |

### T129 — Phase 12 出口验收（2 包）

| ID | 能力与整包验收边界 | 当前状态 | 当前证据/剩余边界 |
|---|---|---|---|
| P12-X01 | 自动化候选门：全量 test/build、双 datagen、GameTest、专服、保存/区块/多人、性能基线 | `GATED` | R03 完成后在同一候选提交执行 |
| P12-X02 | 真实客户端/服务端最终验收，记录 exact JAR、commit、ledger digest 和回滚点 | `GATED` | X01 通过后执行；这是 Phase 12 唯一完成声明门 |

当前 40 包状态：`COMPLETE_ON_MAIN` 7、`PARTIAL` 23、`OPEN` 3、`GATED` 7。这里的 15% 是能力包管理状态，不是游戏内容百分比。

## 5. 认领与并行规则

1. 新认领只能使用上表的 `P12-*` ID；历史已终态 CLAIMS 行保持审计轨迹，历史 `ACTIVE` 行只允许回填真实状态或映射到一个固定能力包，不得复制出新任务。
2. 仓库同时最多 **3 个能力包 ACTIVE**。10 个 agent 应服务这 2–3 个包：实现、旧版核对、测试设计、独立验证、修复和集成；不能机械地产生 10 个项目任务。
3. 每个能力包只有一个写入 owner 和一个最终任务分支/Ready PR。包内分析、测试矩阵、文件分片和临时子分支不新增 CLAIMS 行，不单独开最终 PR。
4. 聚合生成物（semantic ledger/summary/triage）默认只由能力包 owner 或 P12-R02/R03 集成者重生成；并行贡献者不得各自提交整份聚合文件。
5. 纯审计、纯计数、只保持 `UNREVIEWED`、只处理少量 key 或单文件行段的工作不能单独宣告能力包完成。结果回填到所属能力包。
6. 若能力包确实需要拆分，必须先修改本计划，并满足：总包数仍在 32–50、拆分两侧都有独立运行时验收、同时合并一个等量或更大的旧包，避免净增长。仅“方便分十个 agent”不是拆分理由。
7. 状态更新以 `main` 为准。开放 PR 只能记录为证据；合入并通过整包验收后才改 `COMPLETE_ON_MAIN`。

过渡规则：现有 `T127H-VISUAL` ACTIVE 行映射到 `P12-H06`，在关闭前占用 3 个 ACTIVE 名额中的 1 个；继续更新原 CLAIMS 行，不新增重复认领。重基线不会自动关闭、合并或批准任何既有开放 PR，它们只作为对应能力包的输入等待正常审查。

## 6. 工期模型

### 旧微切片方式

近期资产批约 63–65 个 key 一个任务。若把当前 24,939 个 pending 条目继续机械外推，将产生约 **390 个新任务**，即约 **39 轮十任务批次**。即使不现实地假设每个工作日完整交付一轮，也要约 8 个工作周，而且这只是在处理账本/资产切片，尚未完成机器运行时、多方块、完整进度链、真实客户端和 T129。

考虑每任务独立分支、构建、审查、PR、共享聚合冲突和返修，旧方式没有可靠完成日期；**4–8 个月是风险窗口，不是承诺日期**，并且任务分母仍会增长，所以必须每周按退出门重新估算。

### 新能力包方式

以下是容量规划窗口，不是发布日期承诺；每周用最近完成能力包的整体验收周期重估。计划分母固定为 40 包，其中 6 包已在 `main` 完成，24 包已有部分基础，真正从零开始 3 包，另有 7 个依赖门。粗略把 PARTIAL 计 0.5、OPEN 计 1、GATED 退出工作计 0.5，剩余约 18.5 个等效包；3 条并行能力线每条每周关闭 0.5–0.8 个等效包，对应约 8–12 周。该模型只用于排期，不用于完成度百分比。

- T129 / Phase 12 完成：**8–12 周**；从 2026-08-31 起约为 2026 年 10 月下旬至 11 月下旬。
- T140–T145 / 1.0：在 T129 后再需约 **4–8 周**；总计约 12–20 周，即 2026 年 11 月下旬至 2027 年 1 月中下旬。该窗口不包含所有可选 Phase 13 外部模组兼容；若 owner 将可选兼容加入 1.0 必选范围，必须另行扩展预测。

估算前提：不新增 GT6 基础内容范围；远程构建机稳定；外部兼容继续留在 Phase 13；真实运行时缺口未发现需要重写核心架构的阻塞。每周只按能力包退出门和 T128 类别终态变化汇报，不按 PR 数或账本行数汇报“完成度”。

## 7. 下一批执行顺序

第一波只允许从以下三个包中选择；因为现有 `T127H-VISUAL`/P12-H06 已占一个 ACTIVE 名额，在它结束前最多再启动其中两个：

1. `P12-E03` — basic processing 真实消费者；
2. `P12-F02` — 与 E03 联动的完整矿石处理链；
3. `P12-H02` — 把现有资产 PR 按视觉族整合，停止 key 微切片。

P12-R02 只做现有开放 PR 的一次性集成准备，不得抢在相应运行时能力前把 `UNREVIEWED` 强行改终态。完成第一波整包验收后再从依赖图选择下一包。


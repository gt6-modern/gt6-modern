# 多 Agent 当前交付看板（CLAIMS）

生效：2026-10-03（UTC+8），Owner 已批准任务重划并直接发布仓库。当前 **B00–B13 共 14 个交付包**，其中 12 个本体包、1 个可选兼容包、1 个发布包；2026-10-18 Owner 另批准 **MP01 一个独立后续多人测试任务**，同在本看板跟踪。

范围、依赖与完成标准以 [正式交付计划](../PLANS/PROJECT-DELIVERY-2026-10-03.md) 为准；完整现状与旧包/Issue 对应见 [重基线核对报告](../reports/PROJECT-REBASELINE-2026-10-03.md)。本表是唯一实时认领处，禁止在旧计划、历史报告、Issue 下另建平行任务队列。

## 认领规则

1. 先同步 main，读 AGENTS、正式计划及本表。只领取 OPEN 的既有行；GATED 转 OPEN 必须填写所需接口的已合并证据。
2. 查同域旧负责人、分支及 PR 是否仍在写入。真实在途工作保留原 owner 并迁入所属 Bxx；已过时的 ACTIVE/DONE/READY 不直接继承为当前状态。新 owner 不得覆盖有效在途认领。
3. 在同一行填写 owner、分支/base SHA、实际写入范围、依赖/验收证据和更新时间，改 ACTIVE；先提交认领并同步 main，再实现。竞争时保留先成功的有效认领。
4. 全仓 ACTIVE 实现包不设数量硬上限；每包一个 owner，认领仍须满足依赖条件、登记精确写入范围并解决共享文件冲突。保留已有有效在途 owner；协作者/测试/审查/Issue 不新增任务行，也不绕过共享文件占用。
5. 代码按包开分支和 PR，允许可审查的完整功能阶段；仍须独立审查。DELIVERED_PR 只表示候选待审，阶段合并不等于整包完成。达到整包 DoD 且当前 main 证据有效，才标 COMPLETE_ON_MAIN。
6. 公共注册入口同一时段只设一个写入者，在“写入范围”栏登记；聚合账本由 B00 恢复 owner 暂管，显式交接后由 B11 集成者维护。
7. **完结门槛（叠加在规则 5 之上）**：标 `COMPLETE_ON_MAIN` 前必须同时满足下列两项，缺任一项只能保持 `DELIVERED_PR`/`ACTIVE`。
   - **测试可达**：默认档——写出「新增/修改的生产类 -> 覆盖它的测试类 + 具体测试方法名」，判定用标识符边界检索，不能只写文件名、不能只算 import/参数类型出现。加强档（public 方法 >= 10 或文件 >= 200 行）——逐 public 方法列出覆盖它的测试方法。uncovered 的类/方法须在包报告中逐个说明理由或声明豁免（纯 datagen provider 由双跑零 diff 承担、无可测行为的纯 record/DTO 属可声明豁免）。详见 `docs/WORKFLOW/CONVENTIONS.md` §9.1。
   - **重复不增加**：本包不得引入**结构性克隆**（同能力第二份实现且每份 >= 100 行，或重复体含状态/持久化/网络/注册逻辑）；确需并存须在 `docs/DECISIONS.md` 记决定并写明收敛条件。**机械小工具重复**（< 30 行纯工厂/构造辅助）与 **RuleCatalog 行表** 不构成阻塞，仅记账。运输三 lane 的有界共存以 D159 为准。详见 §9.2。
   - **类规模不失控**：本包新增的生产类不得超过 800 行（生成物豁免）；超限须说明拆分计划或引用承接 Issue，见 `docs/WORKFLOW/CONVENTIONS.md` §9.4。
   这三条是对既有工作的新增判据，不追溯已标 `COMPLETE_ON_MAIN` 的历史包（如 B00/B01 的既有缺口另由 Issue 承接）；不追溯在途 `ACTIVE` 包已登记的写入窗口；不替代独立审查、test/build 与 GameTest 验收。

状态定义：OPEN 可领；ACTIVE 实现中；PARTIAL 部分交付且暂停实现；DELIVERED_PR 待独立审查/合并；GATED 缺前置；BLOCKED 有明确阻塞；COMPLETE_ON_MAIN 完整交付且当前主线验收成立。继续写入的 PARTIAL/DELIVERED_PR 必须转 ACTIVE。

## Current delivery board

2026-10-18 当前更新：Owner 将 B01 收口、B02 与 B03 完整实施交由 GPTdot；各自首阶段精确窗口见末尾登记。B04/B10 原 owner 保留，B08 及其他包状态不变。全部真实多人验收独立归 MP01；历史段落中的旧 ACTIVE 数量、释放状态和多人门按其原时点保留，不覆盖当前看板。代码/资产实施须等本次认领 PR 审查合入并同步后开始；本次未实施任何产品功能。

以下状态是此次发布的起点，**没有替任何 AI 预占实现任务，也没有把已有实现清零**。B00 首先核对恢复；B10 可并行领取限定范围。其余按前置解锁，不能把历史 TESTED 或合并过 PR 当成整包已完成。

| ID / 交付包 | 状态 | Owner | 分支 / base SHA | 当前允许写入范围与共享入口占用 | 解锁条件 / 交付证据 | 更新（UTC+8） |
| --- | --- | --- | --- | --- | --- | --- |
| B00 恢复主线和统一基础契约 | COMPLETE_ON_MAIN | GPTdot（基础合同已交付；聚合账本暂管，未向 B11 交接） | main `3bb4bb706fc386e58a0a7a0d12c6a465a6d0076c`；#433 merge `f89bcf46e06aa3e1300b9411a45926d50d49975a`；#434 merge `3bb4bb706fc386e58a0a7a0d12c6a465a6d0076c` | 本阶段实现窗口收口，释放产品共享入口，不继续占用历史实现路径；后续实现另登记精确范围。聚合账本仍由 B00 恢复 owner 暂管，显式交接前不转给 B11。历史窗口保留为来源记录，不再构成当前独占。#387/#389 自动化与纯维护提案保持各自状态和领域归属，不接管其他包玩法。 | #370/#374 恢复七检查点、#424 目录合同及 #430/#433 仓库合同均已审查合入；#404/#396/#423 已解决。885/805 有效 native 输入等价完整实跑各 1439/1439 PASS，官方逐 ID 记录完全相等；#325 已据此结案。#433 精确 head `776f3cfbaa3cb4f9083a3d0679d467a6ee3c0f6e` 的 CI run `38977826378` 成功，原始 XML 4936 tests、0 failure/error/skip。test/build、双轮生成零变化及后续纯 LF/文档差分适用性见 [最终报告](../reports/B00-FINAL-ACCEPTANCE-2026-10-16.md)。不同 head 结果分别署名，不称同树全链重跑；B12 cold 外部前提失败独立保留。B11/B13 其他前置未齐，不解锁。#421 最终归属评论在本状态提交合入后收口。 | 2026-10-17 09:46 |
| B01 世界资源与勘探开采 | ACTIVE | GPTdot（整包收口、集成与验证；独立审查另行执行） | `agent/dot/b01-world-resources-closure` / `ee22b7328b6200d9b25b41cc5783c37c87b5d1ed` | 继续完整 B01：三维度矿物/岩层/泉/水域/地表岩石与粘土、探矿和基岩抽取的获取、掉落、保存及当前主线验收；保留 #380 已合成果。首轮精确窗口见下文“B01 世界资源收口窗口 2026-10-18”。B02 独占高级部件和工具头制造，B01 只消费其提供方完成自身端点生存集成，不加廉价旁路。公共注册、生成器、聚合账本、B03 动力算法、B04 运输/端口及 B07 形成/part API 均不占用；发现必需生产修复先登记窄窗口。 | #370/#374 基础接口与 #380（merge `20f6552971a280aca7744846358e11cfb4e72c4f`）提供已合前置。立即复验独立世界资源/掉落/持久化和端点；B02 提供方逐项接入，不等 B02 整包关闭。固定 seed/config/声明顺序 exact 零差异不变；手动客户端视觉已获豁免，真实多人统一移交 MP01，不冒称已实测。高级部件完整生存链及当前 main 验收尚未闭合，不标 COMPLETE_ON_MAIN、不解锁 B11。 | 2026-10-18 |
| B02 基础工业与工具制造 | ACTIVE | GPTdot | 当前内部阶段 `agent/dot/b02-hand-forming-survival` / `df0501171db26c2462e924e82ae77521132545e0`；协调分支 `agent/dot/b02-hand-forming-scope` stack #470 冻结 `a0f2a0f6e71ecccd2f831ec8f177be66d3152888`，仅文档合并顺序依赖，无涡轮产品前置；此前 selector `agent/dot/b02-crafting-result-selection` 已随 #467 合入 `76cde87338d3d37027844e8b35b8b88fdf05aa87`，#462 依赖已合；历史首阶段 `agent/dot/b02-industrial-tool-manufacturing` / `ee22b7328b6200d9b25b41cc5783c37c87b5d1ed` (audited product baseline `48b446a20f0ef0b9b7224deb45a85bba4e524d6f`) | 实际供料工具磨损修复见 [actual-supplier repair](#b02-actual-supplier-tool-wear-repair-window--2026-10-22)，须审查合并并交接后实施。CI155 审计兼容修复追加窗口见 [B02 audit repair](#b02-hand-forming-audit-compatibility-extension--2026-10-21)，仅登记后实施。当前六配方 hand-forming 精确窗口见 [本阶段登记](#b02-hand-forming-survival-window--2026-10-19)：石砧/燧石刀/铁锉头/铁锉/铁棍/铁扳手，自有既有provider与测试、两个新native类、source parity及六生成配方，复用既有砧/支付/菜单，不占 Gt6DataGenerators 或共享runtime。登记合并并交接后实现，JVM按root串行。以下保留此前阶段/证据：完整 B02：基础加工、矿石处理、手工/自动加工、成型合金木材、装配维修及自有菜单、状态、侧面规则、版本化保存、资源和验收。流体装卸端口归 B04，动力曲柄归 B03。首个实际功能阶段为自然石岩/木棍→可实际使用的硬锤→铁锤头→铁硬锤/既有 B01 探矿器；精确路径见下方，不新增任务行。此前内部阶段 [B02 crafting-result selection window — 2026-10-18](#b02-crafting-result-selection-window--2026-10-18) 新增显式结果选择，保留 D148 探矿器和铁硬锤相同材料成本；首阶段 #461 与窗口 #465/#466/#468 已合入；#467 与 #462 已按依赖合入；selector阶段已交付，不代表完整B02完成。既有精确产品/兼容测试窗口保持，不新增路径。后续 powered forming、完整零件/工具与机族收口仍由本包负责，按实际缺口登记新窄窗口。 | B00 #370/#374/#424/#430/#433/#434 基础合同已合入且 COMPLETE_ON_MAIN；B01 #380 的资源/材料及探矿器端点可消费；B03 已恢复的原生 packet 接口和 B04 已有流体端口可复用，不等待 B03/B04 整包完成。首阶段不改供能/流体算法。已有 Compressor/rolling/extrusion 配方定义及 FormingRecipeBootstrap 实际注册已核实，不重复添加。 | 2026-10-22 04:01 |
| B03 完整动力与储能 | ACTIVE | GPTdot | 当前阶段 `agent/dot/b03-custom-gearboxes` / `05e15fe904c08e5b628ef5da4026b014541e6d8a`；历史阶段 `agent/dot/b03-steam-turbine` / `df0501171db26c2462e924e82ae77521132545e0`；历史 `agent/dot/b03-power-storage` / `ee22b7328b6200d9b25b41cc5783c37c87b5d1ed` | 当前13真Custom Gearbox阶段见下方“B03 Custom Gearbox complete stage window — 2026-10-22”，118精确路径；B10三路径交接6333884708及root/B04测试/client窄登记已确认，完整scope审查合入并实际释放writer后才实施；保留52双身份、#350继续open。以下保留此前窗口历史：当前额外两条来源方向反馈翻译窄窗口见 [B03 turbine direction feedback translation extension](#b03-turbine-direction-feedback-translation-extension--2026-10-19)，仅两key及真实locale/coverage/count-digest派生；其余生产范围不扩。当前 steam-turbine 阶段精确写入范围以 [本阶段登记](#b03-single-block-steam-turbine-stage-window--2026-10-19) 为准：15 个源定义单方块涡轮的自有运行、配方、测试和报告；共享注册/生成器仅具名 turbine predicate 与15 IDs，30 派生资源固定清单；其他包共享入口不扩写。#463 已合入 `2786350f1cbbbbf9d77d585ee947f5c945e14184`，真实 axle provider 可复用；协调 #470 的 #469 依赖已合入 df050117；另外仅 turbine cover identity/renderer/旧 outer-ID factory、CatalogAxleRuntime.canConnect turbine-only producer predicate 与具名资产回归窄窗口，登记合并并 root handoff 后才实现，B01/B02 优先。以下初期 axle 登记为保留历史，不限制本次已具名新窗口：完整 B03：燃料→热/蒸汽→动力，曲柄、电池、转换器、激光、轴/齿轮、MU/QU，含自有配方/获取、UI/资产/文本、版本化保存与验收；不含 B07 大型多方块或 B08 核。初期实施窗口严格限本文件下方 B03 RU axle stage 登记；其余内部阶段先核来源、接口及共享窗口再实现，不新增微任务包。与 B02 并行但不写其加工/菜单/配方算法；B04 owner 已同意 CatalogTransportBlock/BlockEntity 中轴专属窄窗口，保留所有既有运输/覆板逻辑。 | B00 注册/保存基础与当前 main 真实 HandCrank、RotationalPump、packet converter、BasicProcessing 接口已具备；只解锁已核接口所需阶段，不称 B00/B02/B03/B04 整包完成。见下方固定提交证据及边界。初期 axle 已由 #463 合入；本次 steam-turbine 仍仅协调认领，实现与验证 NOT_RUN。B02 自造零件供材仍未验依赖，有限真实燃料链不冒称全部生存闭合。 | 2026-10-19 21:18 |
| B04 储存运输与自动控制 | ACTIVE | GPTdot | 当前阶段 `agent/dot/b04-tachometer-assembly` / `1a32d05f7a7d61be0261c059f194e5235c41abc6`；历史阶段 `agent/dot/b04-tachometer-axle` / `2786350f1cbbbbf9d77d585ee947f5c945e14184`；历史 `agent/dot/b04-storage-transport-control` / `f350810fb5e8cd76b29b367fb8a3028514764fe1` | 当前装配/reset阶段仅九文件（含 Gt6DataGenerators 单 provider 注册），精确范围见 [本阶段窗口](#b04-tachometer-source-assembly-and-reset-window--2026-10-19)。#473 已合入 `ce64899d639e3ce9c9efb614311ce81f45088844`；本登记合并及 root 共享注册 handoff 后实施，10004 上游供材与 gearbox 保持开放。更新时间 2026-10-19 13:53 UTC。以下保留上一阶段历史：此前 Tachometer 阶段：精确生产仅 SensorMeasurementKind.java 的 TACHOMETER/divisor1/transport-family 与 SensorTransportMeasurements.java 的 axleRotationReading 分派；四现有测试、三新增测试及报告/聚合账本末尾窄追加全部以 [本阶段精确窗口](#b04-tachometer-axle-provider-window--2026-10-19) 为准。依赖 #463 已合入 `2786350f1cbbbbf9d77d585ee947f5c945e14184`；协调 PR #469 合并并 root handoff 后才实现，B01/B02 优先；更新时间 2026-10-19 13:13 UTC+8。以下既有内容保留历史及其他有效窗口，不扩大本阶段：此前新增窄窗口 #458 standalone 32745 loot chest 呈现与 opener 接线，精确路径/协调见下文，不改变其他族或碰撞选区。完整 B04：物品/流体储存、管道/电线、泵、tap/funnel/nozzle、覆板、sensor/computer/portal 与控制型 placeable，连同自有获取/配方、GUI/模型/文本、版本化保存及守恒/卸载/服务端正确性验收；真实多人验收归 [MP01](../PLANS/PROJECT-DELIVERY-2026-10-03.md#mp01)，不阻塞 B04 收口；core/attachment、core/transport 及本包 machine/fluid 逻辑，neoforge/attachment、transport 和本包储存/流体装卸/传感/控制实现与对应测试/资源/报告。初期窄共享窗口：SideAttachmentInteractions、Gt6Attachments 仅 B04 覆板方向/控制；MachineBlock/MachineBlockEntity、CoveredEnergyBlockEntity 及 BatteryBoxBlockEntity/EnergyConverterBlockEntity 仅本包控制入口与回归，不改 B03 动力算法、能量/流体合同或 B01 钻机语义。先闭合 #344 与 item1005 机器控制；item1025 保持 cover-only，已关闭 #340 只回归。D159 三条运输 lane 保持有界并存。初期不占 Gt6Blocks/Gt6Items/Gt6BlockEntities/Gt6Client/Gt6MachineCapabilities、公共生成器和聚合账本；需要新增接线时先回填窄窗口并协调。明确避开 B01 的 Gt6DataGenerators、StarterBlockStateProvider、StarterItemModelProvider、CatalogMaterialBindings、reviewed universal/progression 派生及 Cutter fixture 窗口，和 B10 的 MachineBlockAssetsProvider、相应测试/模型/纹理/provenance 批次及 #375/#378/#379；自有呈现涉及其共享入口时先协调。另登记 #344 窄窗口：CatalogTransportBlock.java 仅新增 getDirectSignal 委托既有强信号 helper，不改网络弱信号/连接/运输逻辑；配套新增 B04AttachmentRedstoneSideGameTests。传感首批由同一 B04 owner 独占 SensorRuntime.java、新增 core/machine/sensor 的 SensorMeasurementKind/SensorReading、neoforge/machine/SensorContainerMeasurements 及 B04 前缀自有测试，先处理类型化物品/stack/流体单位采样。后续登记同一 owner 的 sensor 独占窄接线：MachineBlockEntity.java 仅 sensor 构造/真实目录分派/测量支持状态与读数/输出；SensorRuntime 移除临时 fluid-first 路径，未实现来源明确未支持。旧 SensorPlatformIntegrationTest.sensorEntry 与 SensorRedstoneNeighbourGameTests.sensorBlock 仅将 findFirst 的错误 Thermometer fixture 改为实际 31004 Itemometer，保留其他断言；新增本包 B04SensorContainerGameTests 验真实五类及未支持来源。传感接线不写 MachineBlock、不改既有 SensorState/Mode/RedstoneLogic，其他共享测试仅下述明确例外。另登记 item1005 的 B04 控制独占窄窗口：core/attachment 的 AttachmentBehavior、CatalogAttachmentBehavior、SideAttachmentSet；neoforge/attachment 的 SideAttachmentComponent、SideAttachmentHost、SideAttachmentInteractions；neoforge/machine 的 MachineBlock、MachineBlockEntity、CoveredEnergyBlockEntity、BatteryBoxBlock/BatteryBoxBlockEntity、EnergyConverterBlock/EnergyConverterBlockEntity、BasicProcessingMachineRuntime。仅实现1005的实际机器开停、邻居变化刷新、宿主资格和既有状态保存兼容；BasicProcessing仅start/energy接收/stop保存边界，保留进行中work/产出及B02配方算法。MBE基于已发布sensor `93161a935b555cfe2234e71126e7439b96ae3c55`，禁止改sensor方法/状态接口；保留#344取侧/强输出补丁及1025 cover-only，其他controller不接入。新增 B04MachineSwitchBehaviorTest、B04MachineSwitchRuntimeTest、B04MachineSwitchGameTests；既有 UniversalBasicProcessingRuntimeTest 仅新stop字段schema迁移与1–3兼容期望，保留原配方/产出断言。StarterTranslations.java 仅新增 `message.gt6modern.cover.machine_controller.on` / `.off` 两键的en_us/zh_cn文本（已核B01/B10无该具体键占用），由现有生成器同步 lang/en_us.json、lang/zh_cn.json 对应两键及 lang/coverage/zh_cn.json 对应覆盖计数；保留现有1025键，不改生成器/其他语言键。1005的sensor native-B冻结已于2026-10-09 02:04交接解除；1005与后续模块串行整合，不与sensor同时写MBE。另登记 catalog ITEM_PIPE 首批9文件独占窗口：新增 core/src/main/java/org/gt6modern/core/transport/CatalogItemPipeState.java、neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java；修改同 neoforge/transport 包 CatalogTransportBlockEntity.java、CatalogTransportBlock.java、Gt6TransportCapabilities.java（仅为 ITEM_PIPE 注册 ItemHandler）；新增 core/src/test/java/org/gt6modern/core/transport/CatalogItemPipeStateTest.java、neoforge/src/test/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntimeTest.java，及 neoforge/src/main/java/org/gt6modern/neoforge/transport/B04CatalogItemPipeGameTests.java、B04CatalogItemPipeLifecycleGameTests.java。CatalogTransportBlock 的#344 getDirectSignal强输出委托原样保留；不改MachineBlockEntity、SideAttachment*、BasicProcessingMachineRuntime、专用能量方块或B01/B10/其他公共注册生成入口。D159三lane保持独立，旧Brass/Bronze不改；真实ITEM_PIPE按源合同20tick stack预算计费，旧reserve仅保留原兼容抽象且不得重复扣真实预算。先在独立候选生成，遵循当前1005源码/Gradle冻结，收到交接后串行应用。 另登记传感下一小批8文件窗口：SensorMeasurementKind.java 与 SensorRuntime.java 增加时钟31003、全服人数31017、TPS31016的真实来源；新增 core/machine/sensor/TpsMeasurementWindow.java 及 core 测试 B04TpsMeasurementWindowTest.java；SensorContainerMeasurements.java 仅明确拒绝非容器类型，既有 B04SensorContainerMeasurementsTest 仅使全类型空来源循环限定原五容器并增加非容器拒绝断言；新增 neoforge/machine 的 B04WorldSensorRuntimeTest.java 与 neoforge/gametest/B04WorldSensorGameTests.java。保留原五容器语义/9项原生及Thermometer未支持边界；TPS按20个实例loaded ticks墙钟窗口及既有server tick节拍，测试用可控时间，不增全局框架。只读现有世界day time/服务器玩家数据，不改MBE、MachineBlock、光学/热提供方、重量元数据或B00 loader；独立候选生成，与1005/transport按冻结窗口串行应用验证。另登记 TPS 全局 Post 阶段源一致修正窄窗口：新增 neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPostTickEvents.java 与 neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04TpsPostTickGameTests.java；SensorRuntime.java 仅将 TPS 实例20 loaded-tick墙钟采样与输出提交拆开，MachineBlockEntity.java 仅 TPS 登记/专属Post提交及原邻居、比较器刷新入口，保留1005新增控制区块和其他sensor语义。使用既有 NeoForge ServerTickEvent.Post，在当前server的20tick边界提交；仅跟踪TPS宿主，不遍历全世界BE、不建设通用框架。验收覆盖Post前后真实红石消费者、卸载/移除/替换与server实例生命周期清理。现8文件WIP的per-BE提前输出近似不得宣称TPS完成，完成此修正及当前组合验收后再更新证据；MBE与1005串行精确合并，冻结期间只生成独立候选。用户已确认本包必要源码/固定旧版/测试/审查反馈可分批交 Viito CodeBuddy-CN/deepseek-v4.1-flash 实现，排除密钥。另登记两条 machine_controller 语言键的 reviewed-content 派生窄窗口：B01/B04 统筹 dot 已确认 B01 #380（head `b3858c36`）成果完整保留、实现写入停止后串行交接，承认三文件与 B01 在途 PR 重叠，不扩大 B01/B10 其他共享占用。仅在 B04 当前 main 基线的独立候选使用既有 `generateReviewedContent`，更新 `migration/generated/community-translation-reconciliation.json` 的 `canonicalZhValuesAvailable` 15174→15176；`migration/generated/localization-qa.json` 的 en_us/zh_cn `keyCount`、`canonicalKeyCount` 及 en_ud `canonicalKeyCount` 同步 +2；`migration/generated/reviewed-content-manifest.json` 仅 `payloadDigest` 由 `d748361a`→`3bd11096`（摘要前缀，仅对应本独立候选）。此窗口只修复上述两键造成的 `verifyReviewedContent` 构建不一致，不改生成器算法、配方、映射或公共完成状态；不复制、删除或覆盖 #380 的未合入 batch/count/配方及其他派生输出。两包未来集成时必须基于组合源码用正式生成器重新生成摘要和相关产物，禁止选择任一分支整文件或摘要覆盖另一方。 另登记 PR #381 首轮审查修复窄窗口（同一 B04 owner，保持 ACTIVE/WIP）：P1 仅修改 `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java`，复用批内候选/加权路由、按源槽游标推进，只对实际成功路径扣预算并在饱和/失效后重选；新增 `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04RouteBatchTest.java` 与 `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04RouteBatchGameTests.java`，验证2048槽高容量完整吞吐、结构计数、拒收/短交付、替代路及共享瓶颈，不改 `CatalogItemPipeState`/`ItemPipeRouting`。P2 仅在既有 B04 窗口的 `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java` 拒绝所有物品管宿主之间的 Item Filter，并在 `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`、本次必要例外新增的 `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntity.java` 与 `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlock.java` 使 catalog/Brass 两条 lane 的真实连接与显示互相拒绝；新增 `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04ItemPipeBoundaryTest.java` 和 `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04ItemPipeBoundaryGameTests.java`。此例外不改 Brass 运输算法/库存/预算，不改 shared graph/interface、Bronze、注册、模型资产/语言或 D159 三lane独立语义；原“旧Brass/Bronze不改”仅就上述 Brass 跨lane互认接线放开。已核对 B01 #380 与 B10 #375/#378/#379 的当前改动文件，无本九文件占用；其他包及既有共享窗口原样保留。模型候选先隔离，GPT 审核及实际组合验证后仅发布任务分支，不合并。 另登记 Chest 世界接入最小窄窗口（同一 B04 owner 串行独占）：生产仅 `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogChestRuntime.java`、同包 `MachineBlock.java` / `MachineBlockEntity.java` / `Gt6MachineCapabilities.java`，以及 `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java`。仅按精确 legacyClass `MultiTileEntityChest` 识别目录现有三类宿主，接入共享54槽库存、sided capability/cover策略、vanilla sixRows服务端菜单、既有权限与距离/同BE/上方阻挡检查、比较器、版本化嵌套保存加载及普通onRemove散落一次；`Gt6Items` 只把上述Chest物品堆叠上限设为16。保留1005控制、sensor/TPS和其他Machine宿主语义；不改ID、材质、注册目录、配方、资产、生成器、B09，不新增Gt6Menus/Screen。测试仅新增 `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogChestGameTests.java` / `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogChestLifecycleGameTests.java`；报告为 `docs/reports/B04-CHEST-WORLD-STAGE-2026-10-08.md`。已核对B01 #380与B10 #375/#378/#379当前改动文件无上述路径占用；原Gt6Items/Gt6MachineCapabilities不占用约束仅对此Chest窄接线放开，其他共享入口及B01/B10窗口不变。先生成隔离候选并审核，应用与Gradle验证串行；材料族、真实呈现及完整Chest/B04验收仍为WIP，不作整包完成声明。 另登记同一 B04 owner 下的三条独立候选分工，仍只计一个ACTIVE包；候选可并行，公共源码、生成与Gradle验收由B04 owner唯一串行整合。（1）fluid首轮：`core/src/main/java/org/gt6modern/core/transport/fluid/CatalogFluidPipeState.java` 与同路径对应core测试；`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java` / `ComponentFluidPipeTank.java` / `B04CatalogFluidPipeGameTests.java` 及 `neoforge/src/test/java/org/gt6modern/neoforge/transport/` 对应专有测试。`BronzeFluidPipeBlockEntity.java` 和对应测试只允许NeoForge层持有完整FluidStack组件及旧schema兼容修复，不把Minecraft类型放入core、不泛改所有tank；`BronzeFluidPipeBlock.java` 的no-ticket边界若确证有缺口须另行精确协调，不预占。D159仍保留独立lane。（2）energy首轮：新增 `core/src/main/java/org/gt6modern/core/transport/energy/` 及对应core测试的专有纯逻辑；`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogEnergy*` 和同包 `B04CatalogEnergy*GameTests`、对应 `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04CatalogEnergy*Test`。先接EU真实机器路由、损耗/过载/绝缘/卸载合同，不改B03端点算法；后续 `CatalogRedstone*` / `B04CatalogRedstone*` 专有候选限红石运输源合同，LU/logistics按实际来源和消费者确认，不以空壳宣告闭合。（3）sensor/data首轮：`core/src/main/java/org/gt6modern/core/machine/sensor/` 与对应sensor测试；`neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java` / `SensorContainerMeasurements.java` / `SensorPostTickEvents.java`，新增专有 `SensorEnvironmentMeasurements.java` / `SensorDataProvider.java` / `SensorPanelInteractions.java` / `DataSwitchRuntime.java` 及对应 `B04Sensor*` / `B04DataSwitch*` 测试。先按固定旧版来源补光照/温度、平均/hex/双朝向及实际测量来源，不把缺失B03/B08提供方恒0冒充支持；USB/HDD未定后续类只保留任务范围，不登记为已写文件。sensor/data负责Extender最小来源合同，storage侧具体Filter/10060消费者由Chest分工接入，协作以明确接口交接。三分工均不直接改 `CatalogTransportBlock.java` / `CatalogTransportBlockEntity.java` / `Gt6TransportCapabilities.java`、`MachineBlock.java` / `MachineBlockEntity.java`、menu/注册/公共翻译；必要接线仅交基于精确preimage的窄patch，由既有唯一集成者应用并保留Chest/1005/sensor/TPS及运输已有成果。已核对B01 #380与B10 #375/#378/#379无上述独立路径占用；不占B01/B10资源/生成器，不新开包、不更改其他owner和公共完成状态。 另登记上述并行分工所需两个只读源复用窄入口，仍由B04唯一集成者按精确preimage串行应用：（a）`neoforge/src/main/java/org/gt6modern/neoforge/machine/CeramicJugFluidPolicy.java` 仅将class和 `classify(FluidStack)` 的可见性改为public，供fluid lane复用已存在的真实温度/gas/acid/plasma/magic/source分类；分类规则和算法不变，不复制新表，不转移Chest物品族所有权。（b）同包 `ToolSmelteryBlockEntity.java` 仅增加只读 `temperatureKelvin()` getter，返回既有 `materials().temperatureKelvin()`，供Thermometer采样；不改热机状态、算法或B02消费者。配套新增 `SensorEnvironmentMeasurements.java` 与 `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04TemperatureSensorGameTests.java`；已有B04 sensor tests中的未支持Thermometer fixture仅迁到仍未支持的GeigerCounter 31020，保留原gate断言。既有 `BronzeFluidPipeBlockEntityTest.java` 仅将future-schema fixture由2改3，并新增真实schema1旧VersionedFluidTank到新BE的迁移断言，与已登记组件持有/旧schema兼容范围一致。已核对B01 #380及B10 #375/#378/#379无两个源入口路径冲突；不扩大其他公共source行为。 另登记本轮光照/能量消费必需的窄共享接线，仍由B04唯一集成者串行按preimage应用：（a）`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java` 仅使LightSensor宿主不遮挡自身所测光照，保留Chest菜单/比较器与1005、其他sensor/机器行为；光照采样复用既有世界光照源，不改公共模型/资源。（b）同包 `MachineBlockEntity.java` 仅修改 `nativeEnergyHandler` 中portal远端能力查询：使用 `getChunkNow`、已加载chunk的BE映射及五参capability查询，拒绝未加载/缺失或已移除BE，不强加载或创建BE；保留合法无BE提供方、既有配对/路由/能量协议和Chest/1005/sensor/TPS。此窄窗用于已登记EU真实机器路由的无票消费者边界，不扩展portal配对算法或B03端点语义。 另登记EU首轮已审共享消费接线（同一B04唯一集成者）：`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`、`CatalogTransportBlockEntity.java`、`Gt6TransportCapabilities.java` 仅增加ELECTRIC_WIRE宿主/runtime及native packet能力注册、既有邻接/lifecycle路由入口；保留ITEM_PIPE/流体/其他lane、#344与1005覆板控制。配套 `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04CatalogEnergyGameTests.java` / `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04EnergyRoutingGameTests.java` 为本包专有测试；所有共享改动精确preimage串行整合，不改B03端点算法。 另登记重量sensor所需真实元数据提供方最小窄窗口：`core/src/main/java/org/gt6modern/core/content/FormCatalogEntry.java` 末尾增加materialWeightExpression并保留既有12参构造；同包 `CompleteContentCatalog.java` 兼容schema1/2读取，缺失重量表达式不得冒充已支持真实来源；`core/src/main/java/org/gt6modern/core/recipe/rule/RuleMaterialEvaluator.java` / `RuleMaterialProfiles.java` 仅新增formWeight解析，不改formAmount；`tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyFormContentCatalogGenerator.java` 及对应focused测试仅提取固定旧版mWeight/setMaterialStats/setOreStats来源。派生仅 `migration/generated/form-item-block-catalog.json` 与 `core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv` 的版本/重量字段；不改summary、resolution、recipes、variant、counts或其他生成产物。`neoforge/src/main/java/org/gt6modern/neoforge/recipe/ItemStackRecipeAdapter.java` 仅公开既有resolveMaterialIdentity供统一只读身份解析，不复制映射或改配方算法。已核当前开放B01 #380与B10 #375/#378/#379，上述生产/派生及对应已有focused测试均无文件交集；B00统筹dot协调本窄窗，保留其他包/在途分支成果。先独立候选与源核对，当前native冻结结束后串行整合；不改其他共享窗口及公共完成状态。 另登记EU/LU实体几何所需只读输出方向窄入口：`neoforge/src/main/java/org/gt6modern/neoforge/machine/EnergyConverterBlockEntity.java` 仅增加 `emitsEnergyTo(EnergyTypeId, Direction)`，复用既有params.outType/front/connectionAllowed判断真实输出类型与侧；不改转换、扣能、速率或存储，不以stopped切断连接几何。候选先隔离，当前native冻结结束后由唯一集成者串行应用；已核B01 #380及B10 #375/#378/#379无该路径占用。 另登记本轮fluid实际消费者必要窄窗：（a）`neoforge/src/main/java/org/gt6modern/neoforge/machine/FluidTapBlock.java` 仅把既有 `transferToCauldron` 和嵌套 `CauldronWorldAccess` 改为public，以复用已验锅level/334与667mB数量plan及精确回滚事务；不改其算法、不新增映射表，不开放 `FluidTapTransfer.isLegacyWater`。此需求来自NeoForge既有锅wrapper的1000mB粒度与旧版数量plan差异，不声称锅没有capability；首次接入仅默认minecraft:water完整identity，组件异常不得丢弃。（b）`neoforge/src/main/java/org/gt6modern/neoforge/transport/FluidPipeTransferController.java` 及对应既有测试仅修复目标matching/empty channel选择，不改带宽/压差/源扣减或其他lane；本包 `ComponentFluidPipeTank.TransferSession` 窄实现既有 `FluidTapTransactionalSource.restoreExactly` 以复用上述回滚，不泛改所有tank。已核当前B01 #380和B10 #375/#378/#379无这两个新增共享路径占用；当前native树冻结，先独立候选和源核对，验收前不得声明流体管道或锅链完成。 另将已登记温度源窄窗补齐为本轮Progress/Gibbl真实只读提供方：（a）`neoforge/src/main/java/org/gt6modern/neoforge/machine/BasicProcessingMachineRuntime.java` 仅增加瞬态 `completedLastTick`，两种tick overload每次入口清false、仅依据实际 `ProcessingTickEvent.COMPLETED` 置true、成功load后清false；新增只读 `progressSensorValue` / `progressSensorMax`，完成tick为1/1、idle为0/1、其他为state.progressTicks/durationTicks（max至少1）。不改推进、配方或NBT schema。（b）同包 `ToolSmelteryBlockEntity.java` 在已登记temperatureKelvin getter之外，仅新增contents总materialUnits与contents-only weightKg getter；重量排除坩埚本体7U，不借用包含本体的SmelteryState.weight；容量直接复用既有 `SmelteryState.CAPACITY_UNITS`，不新增状态。Boiler无新共享改动，sensor使用既有survivalSteam/boiler.snapshot().steam及1202真实480000SU最大值。仅对应自有sensor/focused tests；已核B01 #380和B10 #375/#378/#379无两源路径占用，保留1005/配方/热机消费者行为，当前native冻结期间只生成隔离候选。 另登记Drawer实际正面覆板限制的最小共享入口：`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentHost.java` 仅新增默认true的 `canInstallAttachment` hook；同包 `SideAttachmentInteractions.java` 仅在既有安装入口先询问host hook，拒绝时不安装、不消耗物品；`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` 仅为已选Drawer宿主拒绝其正面安装，其余宿主继承原行为。保留#344、1005/1025、Item Filter/P2及现有覆板能力规则，不扩大为通用禁装重构；Drawer/Locker世界接线由B04唯一集成者按preimage串行应用，独立runtime focused不等于world/native通过。已核当前B01 #380与B10 #378无新增路径交集，其他共享占用保持。 另登记Extender/USB真实消费者所需最小共享窄窗：（a）`neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java` 的 `registerCapabilities` 仅在PLACEABLE族按 `ExtenderRuntime.supports(entry)` 的已选8个profile、COMPUTER族按 `UsbDataSwitchRuntime` 的两类宿主显式选择注册本包item capability；不得向全部placeable/computer暴露库存，不改B03能量或其他family。（b）`neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Menus.java` 仅注册两种本包 `UsbDataSwitchMenu` 类型；`neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java` 的 `registerScreens` 仅增加对应两条screen绑定，保留全部原注册。menu/screen为本包新增自有文件，本批不写B10现有模型/纹理/provider；新文本与资源如需公共生成入口另列具体键/path。（c）`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentComponent.java` 仅只读汇总 `selectedMode`，同包 `SideAttachmentHost.java` 仅新增默认模式支持/消费hook；`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` 仅按明确USB、Extender runtime的真实来源合同选择消费，不改变既有1005/1025全局控制或其他宿主行为。已核当前main及开放B01 #380、B10 #375/#378/#379，上述六条共享路径无文件交集；原有B01/B10锁、Drawer front hook和其他包成果保留。当前native冻结期间只作独立候选，交接后由唯一集成者按精确preimage串行应用；未来Filter等未明确selector不纳入此窗口。 另登记sensor实际面板的独立client窄接线：同一 `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java` 的 `registerBlockEntityRenderers` 仅在SENSOR族分支注册本包新增 `SensorPanelRenderer`，renderer继续绘制既有covers；与本行USB的 `registerScreens` 是不同区域。不得改B10模型/材质/provider、其他family renderer或其资源，不用面板图替代真实sensor读数。已复核当前开放#375/#378/#379/#380均无Gt6Client路径交集；当前native冻结只生成隔离候选，交接后由唯一集成者精确应用。 另登记Extender/重量sensor复用已有无票物品端点的单符号可见性窗口：`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java` 仅将 `loadedItemEndpoint(Level, BlockPos, Direction)` 从package-static改为 `public static`，整个实现及其noTransportNodeHost、已加载双箱partner检查、composter语义不变，不抽新helper或复制边界逻辑。storage与sensor已协调同意；由调用者补真实45tick双箱伙伴卸载回归。已核B01/B10当前开放PR无该路径交集；当前native冻结不改实现，交接后由唯一集成者串行应用。 另登记4个已注册真实long-distance fluid管段取得链窄窗：`neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java` 仅将 `long_distance_fluid_pipeline/{stainless_steel,tungsten,adamantium,draconium}` 纳入 `selfDroppingBlockIds`；同包 `Gt6CreativeTabs.java` 仅展示这4个既有items；`neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java` 仅对应4段en/zh键。自有 `FluidPipelineCraftingRecipeProvider` 与测试只定义这4段的source配方和正式派生recipe/loot/lang。B01统筹dot已协调 `Gt6DataGenerators.java` 同注册段仅追加本域 `FluidPipelineCraftingRecipeProvider` 注册，保留#380全部provider/现有调用，不重排或覆盖；生成时叠加B01源由正式generator核互相保留，不以陈旧孤立输出整包覆盖。已核其余3共享路径与开放B01/B10 PR无交集；不改B10模型/材质/provider、不改generic longdistpipe_01或造alias，10061制作配方按后续精确来源窗口办理。 另登记native真实天空fixture的test-only窗口：`neoforge/src/main/java/org/gt6modern/neoforge/gametest/SolarPanelGameTests.java` 仅两处timeout160/80的GameTest注解加 `skyAccess=true`；同包 `ToolSmelteryRainGameTests.java` / `ToolMixingBowlRainDisplayGameTests.java` 各一处timeout650注解加同字段，共4行。依据既有harness默认封顶Barrier与实际canSeeSky消费，不改生产、超时、断言或主动清顶；配套自有 `B04EnergyContactGameTests` 另作待实跑回归。已核4开放外部PR无上述路径占用。 另补齐已审Drawer/Locker真实world接线窄窗：`MachineBlockEntity.java` 仅按两runtime真实selector构造、分面库存、合法玩家/loaded-current-host守卫及独立版本化保存；`MachineBlock.java` 仅委托新增 `DrawerLockerInteractions`、对应比较器与一次拆除掉落，保留Chest/portal/1005/sensor；`Gt6MachineCapabilities.java` 的STORAGE_ITEM登记仅加Drawer/Locker selector。`SideAttachmentHost` / `SideAttachmentInteractions` 沿用上述Drawer front gate窗口，`CatalogItemPipeRuntime.loadedItemEndpoint`仅上述public可见性。`StarterTranslations.java` 只新增 `message.gt6modern.drawer.access_sided` / `message.gt6modern.drawer.access_anywhere` 两键en/zh，派生等待统一正式generator，不覆盖4管段键。新增自有 `CatalogDrawerLockerWorldHostTest`；NF runtime33+host12实跑通过，core11不变证据复用，native仍待跑。全部shared按远端preimage串行应用，不覆盖sensor/其他并行成果。 另明确本轮已审sensor面板对首批“不改SensorState/RedstoneLogic”约束的窄例外：仅补源级bindInt采样、1..32767零填环形平均（max不平均）、比较/scale/full等显示setpoint、DISPLAY/PERCENT显示截取、hex/十进制编辑限额及soft-hammer reset；`SensorMode`枚举不改。`MachineBlockEntity` / `MachineBlock` 仅panel工具交互、front/input独立六向与真实server权限/工具消耗、按input采样，schema2保存完整ring/指标/模式与双向状态，schema1迁移；client紧凑schema1只读visual且不带ring，renderer继续covers。`SensorRuntime` 只加snapshot加载/方向注释，旧10类/TPS测量算法不变。`StarterTranslations.java` 仅 `gui.gt6modern.sensor.averaging`，正式派生由统一generator生成；19路径重基保留Drawer/Locker及前述共享窗。 另据pinned Loader_MultiTileEntities.java:907将10061唯一endpoint配方纳入既有 `FluidPipelineCraftingRecipeProvider`：ZPZ/PMP/ZPZ，Z为Plastic合法plate组件OR、P为ANY.W真实medium FLUID_PIPE目录交集（当前 `gt6modern:transport/fluid_pipe/26202`）、M为ANY.W合法casing_machine form，产 `gt6modern:machine/fluid_tank/10061` ×1，无wrench。四管段加此配方共5条本域正式JSON/对应测试，不伪造sintered管、不推广其他machine recipes，B01注册/派生互相保留要求不变。 另登记Drawer两键与sensor面板一键的正式语言派生窄窗口：仅用现有generateReviewedContent更新 `migration/generated/community-translation-reconciliation.json` 的canonicalZhValuesAvailable 15176→15179、`migration/generated/localization-qa.json` 对应canonical/keyCount +3及 `migration/generated/reviewed-content-manifest.json` 的payloadDigest；本次1089份预览中其余1086字节不变。由B01/B04统筹dot串行协调，保留B01 #380未合入配方/batch与其他成果，不改生成器算法、source/material/recipe或公共完成状态。对应lang/en_us.json、lang/zh_cn.json及coverage/zh_cn.json仅这三键与覆盖计数，用正式generator产生，不覆盖其他语言或资源。 另补齐已登记loadedItemEndpoint跨包复用所必需的类可见性：`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java` 仅类声明 `final class` 改为 `public final class`，constructor及其他成员保持原可见性，helper实现不变。另登记同包 `CatalogTransportBlockEntity.java` 仅提供 `loadedSignalView(Level): SignalGetter` 只读factory，复用既有LoadedSignalView给本包红石/Hopper/Extender，不复制扫描或增区块票；红石自有runtime及Block/BE增量后续按已审preimage串行验证，未齐selector consumer不称完成。 另将4真实管段语言键的正式report派生纳入同一最小窗口：`community-translation-reconciliation.json` 的canonicalZhValuesAvailable 15179→15183、`localization-qa.json` 对应canonical/keyCount +4、`reviewed-content-manifest.json` 仅派生payloadDigest，路径均为 `migration/generated/`。与前次3键阶段分开记录，须既有官方generator预览确认只有对应4新键/4loot/5recipe及上述真实统计差异，保留其他原键与B01 provider/batch，不泛化生成器算法或其他配方范围。 另登记selector真实逻辑的最小共享窗口：`core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java` 仅CoverSelectorManual/Redstone/Tag/ButtonPanel四类分支与ButtonPanel版本化字段，兼容旧3字段；同包 `SideAttachmentSet.java` 仅单cover validate+revision原位更新方法，新增自有 `SelectorAttachmentLogic.java` 保留source placed/load/blockUpdate/pre/post tick及interaction返回值语义。`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java` 仅selector放置/点击和真实螺丝刀/凿子消费；Component/Host沿用已登记模式hook范围，由USB与红石实际consumer测试验收。无通用事件框架，不改1005/1025或B10资产。 另由B00/B04统筹dot协调真实medium流体管唯一提供方窄窗：`core/src/main/java/org/gt6modern/core/recipe/rule/CatalogRecipeFormResolver.java` 仅 `resolve` 沿既有electric-wire先例，将 `pipe_medium` 前缀解析到 `CompleteTransportCatalog` 的FLUID_PIPE/medium/material真实交集，不硬编码四材料、不扩其他pipe前缀或伪造form组件。配套既有resolver/forming/platform output focused与本包真实Welder consumer测试；四目标遵循原3 curved plate→1真实pipe、selector3、LU16与既有duration/predicate，unknown拒绝。保留原Welder规则、B02 ToolCraftingStateAdapter工具role、B01 CatalogMaterialBindings/配方provider，平台生产adapter无需改。最新main B02仍GATED无owner，开放#375/#378/#379/#380无上述生产/测试路径交集；公开binding仍由B00合同统筹，此为明确交接的最小B04消费窗口。 另登记固定legacy流体管BlockItem堆叠上限的单constructor窄窗：`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockItem.java` 仅对FLUID_PIPE的large/huge/quadruple/nonuple四variant设maxStackSize16（40材料×4=160项）；tiny/small源上限64；medium源上限32（工厂94，另有40项目标，当前现代默认64且仍待独立安全兼容），不并入本窗160项→16 allowlist；所有非fluid项原样。源为MultiTileEntityPipeFluid工厂95–98，完整40×7=280流体管分母；配套本包堆叠focused只锁此分类和边界。不改Gt6Items全局Properties、注册ID/生成器或其他族，stack16生产发布前必须先确定旧现代/WIP存档中原合法64个目标管的安全读取/可提取保留策略，新增插入仍16；不得整箱判坏、泛收损坏NBT或抬全物品上限，storage迁移写窗另行最小协调。已核当前main与开放#375/#378/#379/#380无此类路径占用；当前native冻结只独立候选，交接后精确应用。 另登记Hopper无票红石查询所需BlockGetter窄接口：`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java` 的 `weakSignal` / `strongSignal` / 私有 `host` 仅把Level参数放宽为BlockGetter，原getter算法与#344取侧不变；`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java` 的 `getSignal` / `getDirectSignal` 两个cover分支仅移除instanceof-Level门并直接传原BlockGetter。`CatalogTransportBlock` 对应门由energy分工协调同一唯一集成者，storage不重复写；其余生产算法不在此窗口。 另登记ButtonPanel真实螺丝刀反馈的2键最小文本窗：`StarterTranslations.java` 仅 `message.gt6modern.cover.selector.reset_enabled` / `message.gt6modern.cover.selector.reset_disabled` 的en/zh；既有正式lang/en_us.json、lang/zh_cn.json、coverage/zh_cn.json及migration/generated三reviewed reports仅该2键对应的真实+2计数/覆盖与payloadDigest，由官方预览校验，不预写绝对计数、不覆盖并行键。1005/1025与其他selector键原样保留。 另将energy的Catalog读取分支补齐为同一只读view精确窗口：`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java` 的弱/强cover分支仅直接传BlockGetter，移除同类Level门；同包 `CatalogTransportBlockEntity.java` 仅 `LoadedSignalView.getDirectSignal` 的Catalog分支保持 `max(native, cover)`，避免wire14被cover7截断，其他host不动。配套独立六面真实回归锁定emitter-only7、wire14+cover7→14、无cover接收面0与一次方向反转。storage已登记的SideAttachmentInteractions三签名和MachineBlock两cover调用由其分工提供精确patch，不重复写；本窗口不混入尚未交接的redstone v5依赖补丁。 另在已登记pipe_medium真实提供方基础上明确放开另外6个source前缀，仍仅 `core/src/main/java/org/gt6modern/core/recipe/rule/CatalogRecipeFormResolver.java` 的 `resolve`：pipe_tiny→tiny、pipe_small→small、pipe_large→large、pipe_huge→huge、pipe_quadruple→quadruple、pipe_nonuple→nonuple，pipe_medium保留。仅解析真实FLUID_PIPE/variant/material交集，前述“其他pipe前缀不扩”限制仅对这6个明确映射解除；保留全部既有recipe/predicate与CarbonNanofab五输出，不改制造规则/工具role/材料bindings。新增本包280项真实解析测试只证明身份解析，不宣称全部生存可达；stack16及库存迁移仍不在实现范围，先独立2-file候选，共享v5验证优先。复核开放#375/#378/#379/#380无该resolver路径交集。 另登记本轮完整门所需独立source-parity预期修正：`tools/migration/src/test/java/org/gt6modern/tools/migration/ExtrusionPrefixSourceParityTest.java` 仅私有form helper继既有native electric-wire先例补pipe_medium→真实FLUID_PIPE/medium/material交集，以独立item描述建立预期，不调用生产resolver自证。保留全部58条source调用及数值/mould/predicate断言，只修medium已落源后的availability假负例；其他6个pipe前缀候选不混入本次测试修复，不改生产制造规则或生成产物。已核开放#375/#378/#379/#380无该测试路径交集。 另登记三Chest旧现代存档的安全过渡回退：`neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java` 仅撤本PR的Chest `stacksTo(16)` 分支及unused import，恢复0177/500178/32745原默认64；`neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java` 仅将对应单项命名/期望改为迁移前兼容策略64，其他world/menu/cover/inventory断言不变。source16目标仍OPEN，真正pre-load迁移或门禁未落实前不降限，不声称恢复已截断物品或完成所有旧save兼容；通过66 focused后发布，其他管道160→16/medium40→32仍不动。另登记下一阶段6prefix的独立Extrusion oracle后续窗口：同一 `ExtrusionPrefixSourceParityTest` 私有form helper仅按tiny/small/large/huge/quadruple/nonuple与已落medium显式variant映射构造真实FLUID_PIPE/material/variant预期，不调用生产resolver；保留58 source调用及全部predicate/HU/duration/mould/数量断言。只在对应6prefix生产候选验证时共同启用，独立候选不改当前medium-only已绿阶段，不纳入Chest回退/compact-packet修复的本次复审基线。上述3路径已复核开放#375/#378/#379/#380均无交集。 另补齐下一阶段selector→红石真实闭环的限定窗口（不纳入当前af9d4c99 compact-packet复审基线）：`core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentRuntime.java` 仅Tag选择值读取既有metrics.selectedMode，普通手动/红石/按钮既有分支不改；已登记SelectorAttachmentLogic、CatalogAttachmentBehavior、SideAttachmentSet及NF Host/Component/Interactions仅四种selector实际placed/load/blockUpdate/pre/post tick、手动/Tag交互与拆除一次reset0。Tag复用既有selector_tag及SELECTOR_CONFIGURATION组件0–15，不新建16个ID，16–24拒装不消耗并保留原配方用途。`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java` 与同包 `CatalogTransportBlock.java` 仅REDSTONE_WIRE模式hook/selector生命周期，保留v5已验证的loaded-region/no-ticket传播及非红石lane；`neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java` 仅四selector分支的source design/mode可视投影，其他cover/render路径不变，配套本包unit/native/resource tests。沿用已登记两reset翻译及官方派生，不另扩语言范围；USB消费另阶段，纹理与provenance待精确文件清单后单独登记，不占B10公共模型生成器。当前只独立候选，统一门运行期间禁止共享源码漂移。已复核#375/#378/#379/#380上述Java路径无交集；B01三份语言派生交叠继续按既有串行官方再生窗，不覆盖其未合入成果。 另按pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1` 补齐selector自有纹理精确窗：从 `assets/gregtech/textures/blocks/machines/covers/` 的redstoneselector、manualselector、selectortag各17张PNG及buttonselector 24张PNG，共75张，逐文件原字节移植到 `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/` 同名四目录；唯一规范化为 `buttonselector/underlay_0_to_F.png` → `underlay_0_to_f.png`，不重绘、不引入logo或其他纹理。`docs/topics/ASSET_PROVENANCE.md` 仅追加命名小节“B04 selector cover surfaces (2026-10-09)”记录pinned来源、LICENSE.assets及逐文件映射/校验；明确该文件与B10 #379有路径交集，保留其现有和未合入段落，不替换旧记录。本批不写MachineBlockAssetsProvider及其模型，不覆盖B10 #375/#378/#379资产；已核四PR无上述75目标纹理。此窗同属后续独立selector阶段，不混入当前af9验证候选。 另由B04统筹登记两个既有Hopper/Queue模板的B10精确呈现交叉窗：`neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java` 仅8000190/8200191专用分支、六向state helper及固定碗身/朝向管口model helper；不改全局S9表/其他族。该provider与B10 #375/#378实际同文件，按不同分支窄写入并保留其成果，禁止整文件旧像覆盖。新增专属 `neoforge/src/test/java/org/gt6modern/neoforge/data/B04HopperAssetsTest.java`，既有B10 broad test不动。官方datagen仅 `assets/gt6modern/blockstates/machine/storage_item/{8000190,8200191}.json` 两文件及 `models/block/machine/storage_item/` 同两base(DOWN)和各_up/_north/_south/_west/_east，共12blockmodels（2改10新）；六向直接选model，不旋转整碗，machine_state省略覆盖idle/active。现有两item父模型及automation/{hopper,queuehopper}/{colored,overlay}/{top,bottom,side}共12PNG保持字节不变，无新texture/provenance导入、ID或60材料扩展。另自有 `CatalogHopperBlock.java` 仅UP支撑shape合同及新增 `B04HopperShapeTest.java`，保留fullcube collision/selection、opacity3、默认DOWN及UP-only covers。先独立候选，官方生成须核14目标JSON、无其他模型漂移；此前Hopper翻译派生单独枚举，不混称模型副作用。已复核B10两PR没有这两Hopper输出路径，非声明provider整文件无交集。 另登记本轮组合全门的独立oracle/呈现锁最小修复窗：`tools/migration/src/test/java/org/gt6modern/tools/migration/ExtruderSourceParityTest.java` 仅复用已审独立七prefix form helper补source265塑料tiny/small预期，保留25调用loop及全部数量/谓词/能耗/时长断言，不改生产配方；`neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java` 仅严格保留旧31纹理并加入已源验证selector75及renderer路径锁。`docs/reports/screenshots/visual-families-manifest.json` 仅官方node再生两Hopper由single→multi分类（总9176不变、族9→10）；`neoforge/src/test/java/org/gt6modern/neoforge/data/VisualFamiliesManifestTest.java` 仅增加multi-variant一literal、原9保留。这两visual路径与B01 #380真实同文件，必须以当前内容精确增量合并，保留B01已有字段及其他族，不用旧副本覆盖；另两测试已核#375/#378/#379/#380无交集。另登记Hopper审查两真实缺口自有窗口：`CatalogHopperBlock.java` 保留vanilla拆除loot条件语义，`HopperWorldRuntime.java` 的top-cover掉落物拾取资格按本包既有现代cover规则收敛，配套新增 `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04HopperDropPickupReviewTest.java`，不添加源未要求的inventory-fullness comparator功能、不改碰撞/支撑/模型；新增测试先独立验证再按冻结窗口集成。另预约MassStorage四个精确共享宿主区域：`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` 仅MassStorage runtime构造/getter/raw capability/server tick/版本化保存与portable生命周期；同包 `MachineBlock.java` 仅本类交互/拆放/邻居分派；`MachineBlockItem.java` 仅MassStorage CUSTOM_DATA小键的放置前校验和tooltip；`Gt6MachineCapabilities.java` 仅STORAGE_ITEM MassStorage白名单。保持已落地packet/selector/Hopper/sensor/Chest/Extender与其他包行为；不占Gt6Blocks/Gt6Items/Gt6Menus/Gt6Client、不增registry，候选先独立，实际shared/JVM需统筹单窗口交接，未声称实现或验收完成。 另登记quadruple完整manual族80配方最小窗：新增 `neoforge/src/main/java/org/gt6modern/neoforge/data/FluidPipeBundleCraftingRecipeProvider.java`，同包 `Gt6DataGenerators.java` 仅在既有FluidPipeline provider后追加本provider调用，保留B01 #380和全部既有provider；新增 `neoforge/src/test/java/org/gt6modern/neoforge/data/FluidPipeBundleCraftingRecipeProviderTest.java` 与 `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04FluidPipeBundleCraftingGameTests.java`。官方新资源限 `neoforge/src/generated/resources/data/gt6modern/recipe/fluid_pipe_bundle/quadruple/<material>.json` 与 `unpack_quadruple/<material>.json` 各40，source MultiTileEntityPipeFluid L97四同材质medium→一quad、L100一quad→四medium，40材质无aRecipe过滤。复用source_crafting/source_shapeless，不改载体、九联、stack、B02工具或B01 bindings；独立候选后再单窗口官方生成/验证，不称上游40材质皆已取得。已核#375/#378/#379/#380无新provider/test/80资源路径交集，Gt6DataGenerators与B01同文件仅限定调用追加。另登记sensor dirty审查最小测试窗：新增 `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorDirtyPersistenceTest.java`，五项detached-host单元回归；`SensorRuntime.java` 仅实际持久采样变化标志，`MachineBlockEntity.java` 仅sensor tick dirty分支条件化，保留TPS post commit、compact packet、其他机器逻辑，不扩大sensor类型，不把单元测试当GameTest。 另补齐MassStorage原已预约四host窗口的两个自有测试路径：`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04MassStorageHostWiringTest.java` 仅基础宿主接线FML回归；`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassStorageLifecycleGameTests.java` 仅后续本域生命周期native fixture，当前仍独立草稿、不纳入基础实测候选。原31基础测试预期保留，新增基础8项按真实候选验证；不扩GUI/registry/global stack/保底loot，不将编译或FML结果当native通过。宿主仍仅前述4文件20精确hunk与本包生命周期，保留sensor/Hopper/selector/packet，单shared/JVM窗口由统筹交接。 另登记b799独立审查的运输覆板最小修复窗：`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java` 仅onRemove现有非同block guard内、原flush之后/super之前drain并掉落已安装covers，不改其他运输内容掉落或同block状态更新；`neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java` 的registerBlockEntityRenderers仅为CATALOG_TRANSPORT绑定既有SideAttachmentRenderer，保留所有其他注册，非客户端目视验收。新增 `neoforge/src/test/java/org/gt6modern/neoforge/client/CatalogTransportCoverRendererRegistrationTest.java` 与 `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportCoverRemovalGameTests.java`，后者覆盖item/fluid/wire/cable实际拆除覆板掉落；编译不等于native通过。另在既有 `HopperWorldRuntime.java` / `B04HopperDropPickupReviewTest.java` 窗口内修复拒绝首loose实体后继续扫描后续可接受实体，不增加新路径、不放宽过滤策略；沿用本包已有审查报告追加现代行为说明。所有候选先隔离，单shared/JVM窗口接入；不包含USB/Quad/Mass新功能。 另登记MassStorage基础正面交互最小窗：新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MassStorageInteractions.java` 与 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassStorageInteractionGameTests.java`；既有 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java` 仅useWithoutItem/useItemOn中cover分派之后的两个本域入口。范围为正面六区提取、中央36主背包槽批存、持物插入，以及面/封存/覆板拒绝和守恒；不加入工具、胶带、动态显示或GUI，不改变已验证39项基础runtime/portable合同。先隔离候选，实际共享接入和JVM仍由统筹另行交接，不改当前native运行源码，不把登记当实现或验收。 另登记21b05e6审查P2的MassStorage调度窄窗：新增 `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogMassStorageSchedulingTest.java`；既有 `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogMassStorageRuntime.java` 仅tick两重载及私有到期门，`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` 仅Mass tick分支。先判自动输出资格/到期再探下方target，无目标也推进调度状态，保留100tick清洁周期与脏态触发、输出数量/库存/其他宿主语义。五项独立回归先真实RED再GREEN；不混Garbage/P1、工具或其他新功能。 另登记21b05e6审查P1的item-only EnderGarbage回收最小10路径窗：既有 `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogMassStorageRuntime.java` 仅normal removal按源上限512栈生成world drops并将紧凑surplus交同存档sink；同包 `MassStorageRemoval.java` 仅一次sink传递与缓存；`MachineBlock.java` 仅normal onRemove传同存档sink及EnderGarbageDump32710空getDrops；`MachineBlockEntity.java` 仅Dump构造/raw item capability/server DOWN tick；`Gt6MachineCapabilities.java` 仅STORAGE_ITEM中Dump32710的显式额外predicate。新增同包 `EnderGarbageItemPool.java`、`CatalogEnderGarbageDumpRuntime.java`；新增 `neoforge/src/test/java/org/gt6modern/neoforge/machine/EnderGarbageItemPoolTest.java`、`CatalogMassStorageBoundedRemovalTest.java`；新增 `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04EnderGarbageRecoveryGameTests.java`。遵循源512stack和INT_MAX饱和边界，sealed与explosion合同独立保留，item-only、不实现fluid或Bin32709接收；Bin仅身份排除用于防Dump回流。基于当前已验证P2/basic精确hunk串行接入，保留sensor/selector/其他host，不用旧整文件覆盖。已核开放#375/#378/#379/#380的完整改动路径无此10项交集。先隔离候选，实际shared/JVM仍需统筹交接。 另登记MassStorage T1普通工具最小窗：新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MassStorageToolInteractions.java`、同包 `MassStorageToolRoutingEvents.java` 与 `B04MassStorageToolGameTests.java`；既有同包 `MachineBlock.java` 仅useItemOn中cover处理之后/basic MassStorageInteractions之前的工具分派。事件仅对Mass宿主、明确T1工具、潜行且useBlock DEFAULT改为TRUE，不执行交互或扣费；任意cover存在阻止Mass工具。`neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java` 仅新增 `message.gt6modern.mass_storage.contains`、`.empty`、`.auto_output_on`、`.auto_output_off`、`.reset_filter_on`、`.reset_filter_off`、`.overflow_on`、`.overflow_off`、`.sealed` 九键en/zh及本域调用小函数；官方生成 `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`、`zh_cn.json` 仅对应九键。若coverage/reviewed派生受影响，按正式生成实际差异另列最小范围，不覆盖其他语言键或B01/B10产物。保留P1/P2/basic全部已通过hunk；不含T2 partial、胶带、GUI或动态显示。先独立候选，统筹批准共享/JVM交接后实测，登记不表示验收通过。 另将上述T1九键官方派生补齐为精确coverage窗：`neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json` 仅随九键使canonical_keys/translated_keys各加9，missing/extra保持原空集合；不改算法或其他语言/呈现输出。reviewed派生待官方实际差异再单独核准，不预写摘要。 另登记ccfb65文档审查4231869366的决策账本窄窗：`docs/DECISIONS.md` 仅以最新任务分支完整正文为基底追加具名“B04 item-only EnderGarbage recovery and intentional Dump differences (2026-10-09)”一节，记录已实现512stack/INT_MAX、fire/lava/void no-net-change简化及其饱和损失差异、四个映射黑名单的有限覆盖、item-only/air64与验证边界，并给pinned来源。此文件与B01 #380真实同路径，保留其全部现有正文/其他决策，不用过时共享副本覆盖；正文只发task分支，不写main。状态用Implemented scope，不宣告独立审查或整包完成，不承诺尚待修的空槽扫描优化。 另登记MassStorage T2a钳锤/partial精确8路径窗：既有 `core/src/main/java/org/gt6modern/core/machine/storage/MassStorageState.java` 仅partial debit及真正空时清filter；`neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogMassStorageRuntime.java`、同包 `MassStorageForms.java`、`MassStorageToolInteractions.java`、`MassStorageToolRoutingEvents.java` 仅源有界钳锤提取及既有唯一路由。新增 `core/src/test/java/org/gt6modern/core/machine/storage/MassStorageToolExtractionTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogMassStorageToolTransferTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassStorageExtractionToolGameTests.java`。共5现有加3新文件，不改pool/removal/MachineBlock、胶带、Gt6Items、组件、翻译、GUI或动态显示；保留P1/P2/T1已通过hunk，先隔离候选，shared/JVM按统筹单窗口接入验证。 另登记reviewed语言验证false-UP-TO-DATE的单文件修复窗：`tools/migration/build.gradle` 仅既有configureEach内为 `generateReviewedContent` / `verifyReviewedContent` 两任务追加生成器实际读取的四文件inputs：`neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`、同目录 `zh_cn.json`、`neoforge/src/test/resources/assets/gt6modern/lang/en_ud.json`、`localization/mappings/legacy_gt6_keys.json`。保留其他migration任务、生成器算法、输出门槛与缓存策略，只补漏声明；已核开放B01 #380及B10 #375/#378/#379无此build.gradle路径交集。九键三reviewed输出待官方实际diff另列精确增量，不泛化修改其他派生。 另依据本轮官方generateReviewedContent实际diff登记T1九键的三精确reviewed派生：`migration/generated/localization-qa.json` 仅五处keyCount/canonicalKeyCount由15190到15199；`migration/generated/community-translation-reconciliation.json` 仅canonicalZhValuesAvailable到15199；`migration/generated/reviewed-content-manifest.json` 仅payloadDigest。三路径与B01 #380同文件，保留当前全部其他字段、配方/batch与既有成果，不复制或覆盖其未合入输出；其余官方派生零差异，不扩大生成器/其他报表窗口。与已登记四inputs补丁统一验证，强制执行verify以排除原UP-TO-DATE漏输入。 另登记MassStorage T2b六卷胶带精确9Java窗：新增 `neoforge/src/main/java/org/gt6modern/neoforge/item/DuctTapeItem.java`、同包 `DuctTapeStateAdapter.java`；`neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java` 仅既有12000/12001/12002/12003/12008/12009六ID分支；同包 `Gt6DataComponents.java` 仅tape_remaining；`neoforge/src/main/java/org/gt6modern/neoforge/item/Gt6ItemStateAudit.java` 仅六ID组件所有权；新增 `neoforge/src/test/java/org/gt6modern/neoforge/item/DuctTapeItemTest.java`，既有同test包 `Gt6ItemStateAuditTest.java` 仅六ID声明/对应490计数；新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassStorageDuctTapeGameTests.java`。第九Java `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java` 仅双语四键 `tooltip.gt6modern.duct_tape.description`、`.remaining`、`.unstackable_use`、`message.gt6modern.mass_storage.insufficient_tape`；官方locale仅 `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`、`zh_cn.json` 对应四键及 `lang/coverage/zh_cn.json` 对应计数。reviewed三派生待正式实际diff再明确，不预写摘要。六卷默认stack64，仅count1能使用，旧显式组件保留；不新增物品ID/asset、不改T1/router/MachineBlock或其他随机工具。保其他owner/既有源码，先隔离候选，shared/JVM另按统筹交接。 另将 `docs/DECISIONS.md` 已登记B04 append-only范围补充具名“T2a partial extraction and soft-hammer conservation (2026-10-09)”一节：记录不可由单一source-selected形态表示的partial/U36余量保留、仅实际接收或成功生成扣减的现代守恒差异；soft hammer仅whole/partial均零才清filter，pincers保既有reset-filter模式，不把源slot0怪分支解释为whole提取。保源128栈及末≤一栈顺序，给pinned行号和本轮证据。正文仍仅task分支、重取远端全文后追加，保留B01及全部旧决策；不混胶带/未测代码。 另依据T2b四键官方实际diff登记三reviewed精确增量：`migration/generated/localization-qa.json` 仅五count15199→15203；`migration/generated/community-translation-reconciliation.json` 仅canonicalZhValuesAvailable同增4；`migration/generated/reviewed-content-manifest.json` 仅payloadDigest。保B01 #380其余全部字段、batch/配方及其他输出，不扩大算法/报表范围；locale3仍前述四键/coverage变化，使用已修四inputs强制verify，不以缓存替代实际比较。 另登记MassStorage当前可安装覆板的三类源委托修正精确5Java窗：新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MassStorageCoverToolRouting.java`；既有同包 `MassStorageToolInteractions.java`、`B04MassStorageToolGameTests.java`、`B04MassStorageDuctTapeGameTests.java` 及 `neoforge/src/main/java/org/gt6modern/neoforge/item/DuctTapeItem.java`。仅1029/1030按基类全工具宿主委托、1021自身cutter(work1000)/magnifier(work1)优先，其余交宿主；工具/胶带两入口复用同一分类，覆板已消费不得重复执行或扣费。前述T1/T2b任意cover阻止限制仅在这三类上按源解除，其余覆板阻止、无cover原链保持；不泛放SHUTTER/filter或controller边区重定向。无新语言键，复用现1021消息，不改全局SideAttachmentInteractions或安装资格门；RUNNING_STATE现代额外安装差异仍未闭合。配套新增2真实native，模型候选先隔离，按精确最新preimage串行验证，旧685冻结不混变更。 另登记MassStorage D1显示精确窄窗共11Java：既有 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`、同包 `MachineBlockItem.java` 仅Mass display投影同步/tooltip；`neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java` 仅Mass renderer绑定/颜色消费；`neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java` 仅19指定Mass profile/model tint分支；同data包 `StarterTranslations.java` 仅下述单键。新增main machine/MassStorageDisplayState.java、client/MassStorageRenderer.java、client/MassStorageDisplayFormat.java（均org/gt6modern/neoforge域）；新增 `neoforge/src/test/java/org/gt6modern/neoforge/machine/MassStorageDisplaySyncTest.java`、同test client/MassStorageDisplayFormatTest.java；既有同test data/MachineBlockAssetsProviderTest.java仅19Mass断言。官方模型仅 `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/` 下6000186、6200187、6983至6999共19JSON；6000186缺material保中性fallback，不假定钢材、不做任意喷漆框架。新 `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/mass_storage/duct_tape.png` 逐字节取pinned legacy blocks/iconsets/DUCT_TAPE.png非logo CC0，`docs/topics/ASSET_PROVENANCE.md`仅B04 duct_tape具名追加及来源/hash。双语仅 `tooltip.gt6modern.mass_storage.capacity`（Can store items of one type. Capacity: %1$s / 可存储一种物品，容量：%1$s）；contents复用既有参数键，官方en_us/zh_cn/coverage3输出仅单键/对应计数，reviewed待实际D1差异后另核。provider/test与B10 #375/#378同路径、provenance与#379同路径，reviewed与B01 #380交叠；冻结前重取最新完整正文，精确hunk/append保留全部其他owner内容，禁止整旧文件覆盖。D1不含1018 Progress或全局cover安装门、GUI；先隔离小批投影/sync/format再renderer，单shared/JVM由统筹交接。 另依据D1单capacity键官方实际diff登记三reviewed精确增量：`migration/generated/localization-qa.json` 仅五count15203→15204；`migration/generated/community-translation-reconciliation.json` 仅canonicalZhValuesAvailable同增1；`migration/generated/reviewed-content-manifest.json` 仅payloadDigest。保留B01 #380其他全部字段/batch/配方与其余输出，不扩大算法或报表范围；19模型及locale3仍已有D1窗，使用已修输入声明做forced比较。 另登记be848三真实审查修复精确7路径（1删2新）：删除 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MassStorageCoverToolRouting.java`，同一纯实现迁入新增 `core/src/main/java/org/gt6modern/core/machine/storage/MassStorageCoverToolRouting.java`，新增对应 `core/src/test/java/org/gt6modern/core/machine/storage/MassStorageCoverToolRoutingTest.java`；既有 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MassStorageToolInteractions.java` 仅core import；`neoforge/src/main/java/org/gt6modern/neoforge/item/DuctTapeItem.java` 仅core import及依赖本批D1同步状态的只读client预测，真实封存仍server权威；`neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6DataComponents.java` 仅tape_remaining持久codec读旧v0裸int/新v1compound、写v1，网络int codec不变；`neoforge/src/test/java/org/gt6modern/neoforge/item/DuctTapeItemTest.java` 仅client predicate与旧int迁移/版本回归。迁移保所有旧tape合法值，不扩大其他component/schema、不清除旧数据、不留重复路由类。D1与client修复须组合验证后发布，不独立抢发依赖未在远端的预测；Emitter提示按已核源strong/weak不改。 另登记B04既定manual管道分母内九联精确80配方窗：仅修改 `neoforge/src/main/java/org/gt6modern/neoforge/data/FluidPipeBundleCraftingRecipeProvider.java` 及 `neoforge/src/test/java/org/gt6modern/neoforge/data/FluidPipeBundleCraftingRecipeProviderTest.java`，新增 `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04NonupleFluidPipeCraftingGameTests.java`；官方新增 `neoforge/src/generated/resources/data/gt6modern/recipe/fluid_pipe_bundle/nonuple/<material>.json` 与同目录 `unpack_nonuple/<material>.json` 各40。依据pinned MultiTileEntityPipeFluid L98九个同材small→一nonuple、L101一nonuple→九small，无aRecipe过滤；40材料核真实small/nonuple目录交集。旧四联窗“不九联”仅对此80解除，既有quadruple/unpack_quadruple80输出严格逐字保留、独立旧native不改，不改Gt6DataGenerators/载体/工具role/stack/B01bindings。先连接器只读和隔离候选，实际模型落盘/共享接入由统筹安排，未交付不宣称全340manual可得。 另对九联批验证修正补唯一既有测试路径：`neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04FluidPipeBundleCraftingGameTests.java` 仅把实际isCreative恒true的旧mock player换成已验证fresh FakePlayer并显式断言!isCreative；原生产、四联80JSON与产物/数量期望全部保留。前述“独立旧native不改”仅就此玩家fixture修正解除。旧CraftingMenu结果只证明当时产物/数量，不再称真实非creative生存；新断言后须同九联重测，当前687冻结不应用。 另登记 B04 D2 的 item1018 Progress Scale 精确窄窗：`core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java` 仅1018原始比例值/反相/strong位语义；`core/src/main/java/org/gt6modern/core/machine/storage/MassStorageCoverToolRouting.java` 仅1018 cutter/screwdriver/magnifier及其他工具宿主委托，保留已迁入core的其他路由。`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentComponent.java`、`SideAttachmentInteractions.java` 仅1018采样及weak/strong输出；同neoforge根下 `machine/MachineBlockEntity.java`、`machine/MassStorageToolInteractions.java` 仅现有Mass whole/capacity提供方与真实工具适配，保D1同步与三项审查修复；`client/SideAttachmentRenderer.java` 仅1018固定前景。`data/StarterTranslations.java` 仅新增 `message.gt6modern.cover.progress_scale.scales_up` / `.scales_down` 两键，复用既有strong/weak；官方派生 `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`、`zh_cn.json`、`coverage/zh_cn.json` 只相应键/覆盖增量。仅导入 `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/progressredstone/circuit.png` 的pinned非logo CC0原字节，`docs/topics/ASSET_PROVENANCE.md` 仅追加单映射。测试窗口：新 `core/src/test/java/org/gt6modern/core/attachment/ProgressScaleAttachmentTest.java`，既有同core根 `machine/storage/MassStorageCoverToolRoutingTest.java`；新 `neoforge/src/test/java/org/gt6modern/neoforge/attachment/B04MassProgressCoverTest.java`、`client/ProgressScaleCoverResourceTest.java`，既有 `data/SpecializedCoverAssetLockTest.java` 保106旧PNG并加1；新 `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04MassProgressCoverGameTests.java`。所有共享入口与现有D1/三修按同owner独占租约串行接入，隔离生成不覆盖冻结树；B10新增generated总窗及provenance其他内容完整保留，本次仅上述语言增量/单overlay，不占MachineBlockAssetsProvider或全目录重写。不给其他宿主伪造progress，不扩全catalog、1025、RUNNING_STATE安装门、USB、schema或公共packet；未完成组合门/独立审核前不称交付。 另登记 B04 电/激光两类 sensor consumer 精确9路径窄窗：修改 `core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java` 仅两kind；`neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`、`SensorPostTickEvents.java` 仅两类每tick Post测量/提交与既有TPS %20窗口分离；同machine包 `MachineBlockEntity.java` 仅相应sensor Post资格/注册/提交，新增 `SensorTransportMeasurements.java` 只读实际已加载相邻运输测量。新增测试 `core/src/test/java/org/gt6modern/core/machine/sensor/B04TransportSensorKindTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorTransportMeasurementsTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04TransportSensorGameTests.java` 及同包 `B04TransportSensorLifecycleGameTests.java`。保留其余9类采样、TPS %20、真实sample dirty、compact packet与selector，不改transport state/能量算法或写provider、不扩重量/pressure/注册/UI/新schema。MBE与D1/D2及be848修复在同owner租约下串行精确patch，保所有已有hunks；本登记不是上述共享文件的整体接管。先隔离生成，组合验证与独立复审前不宣称交付，B10及其他既有窗口全文保留。 对上述电/激光consumer补唯一测试路径 `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04TransportSensorRuntimeTest.java`，验证两类normal tick不采样/不dirty；实际总窗为10路径（原5生产不变），不扩大功能或其他文件所有权。 D1全门暴露无material解码为空串的颜色注册错误，沿用既有Gt6Client Mass颜色消费窗仅修两个callback的中性-1 fallback，不改material catalog/TSV或伪造材质；补新增自有测试 `neoforge/src/test/java/org/gt6modern/neoforge/data/MassStorageColorRegistrationTest.java`，通过真实颜色注册event callback验证19项Mass及overlay，保全部其他颜色注册/断言。旧失败候选不得作为完整门通过发布，修后重跑组合门。 另登记 B04 Mass 的 RUNNING_STATE 新安装门独立两路径窄窗：`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java` 仅compatibleHost中Mass实例的新安装判断，拒绝12个没有真实running合同的条目、1025为精确例外、1005沿既有专门门；其他host、旧saved covers及注入回归不改变。新增同main attachment包 `B04MassRunningCoverPlacementGameTests.java`，真实玩家验证12拒装不消费、1025允许、1005仍拒及代表性非Mass既有允许。此窗独立于1018 D2，未纳入当前D1+三修+color发布，不实现1025完整路由、不改运行算法/存档；隔离候选待租约串行接入。 另登记 B04 sensor 真实红石 query 方向修复独立两路径窄窗（同一 B04 owner，2026-10-10 04:16 UTC+8）：`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java` 仅 `getSignal` 的 sensor 分支将 API query direction 以 `direction.getOpposite()` 转为 `sensorRedstoneOn` 所需物理输出面，并修正本分支方向说明；cover、portal、`getDirectSignal` 及其他宿主逻辑原样保留，不新增 sensor 强输出。`neoforge/src/test/java/org/gt6modern/neoforge/machine/SensorPlatformIntegrationTest.java` 仅修正既有 API-query 方向错误期望，并补六向真实 query 回归，区分消费者到源的查询方向和源的物理输入/输出面，保留其余断言。依据官方 SignalGetter：南侧灯查询北侧源传 NORTH；MBE.sensorRedstoneOn 按物理输入面抑制，直接传查询方向会使该灯错误得到0；pinned legacy Sensor:247 的 OPOS 输入面抑制为源合同。前述 sensor 接线不写 MachineBlock 的限制仅就此 sensor 弱信号转换解除，原电/激光 consumer10 窗不变，不改 MBE、测量/采样/dirty/Post/TPS、schema、cover/portal 方向或全局强信号合同。按精确最新 preimage 串行接入并验证，隔离候选不覆盖冻结树；B10 最新追加范围及全部其他 owner/窗口原样保留，未完成组合门和独立复审前不称交付。 另登记 B04 Mass item1025 controller 第一批工具转发精确5路径窄窗（同一 B04 owner，2026-10-10 04:37 UTC+8）：既有 `core/src/main/java/org/gt6modern/core/machine/storage/MassStorageCoverToolRouting.java`、`core/src/test/java/org/gt6modern/core/machine/storage/MassStorageCoverToolRoutingTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MassStorageToolInteractions.java`、`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`，新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassControllerCoverToolGameTests.java`。仅 Mass 宿主1025自身 screwdriver(work1000)/magnifier(work1)，以及边缘到既有1021 emitter、1018 progress scale、1029/1030 conductor或另一1025的工具转发；普通中心点击必须阻止落入 generic USE 切换。本批不实现普通边缘 USE、胶带、filters或shutter消费者。复用既有 `SensorPanelInteractions.wrenchTarget` 连续0.25/0.75判定，不新增helper、不伪造hit；原点击面/原XYZ与目标coverSide分开传递，conductor宿主fallback用目标面，emitter/scale用原点击面及原坐标。缺目标返回work0，双1025不递归，消费与扣费只发生一次。前述1025禁止、controller边区不重定向及相关 SideAttachmentInteractions 不改限制仅对本段明确小范围解除，1025仍为cover-only；其他窗口约束全部保留。本批不改 MachineBlockEntity、MachineBlock、全局attachment behavior、schema、注册或安装资格，不碰B10资源、不新增locale。与D2/安装门等同owner重叠路径按最新精确preimage串行接入，先隔离候选，shared/JVM须统筹交接；不得覆盖冻结树或把登记视为实现/验收。保留sensor query方向修复、B10最新追加范围及全部其他owner/窗口。 另登记 B04 Mass item1025 controller 第二批胶带精确3路径窄窗（同一 B04 owner，2026-10-10 05:34 UTC+8）：既有 `neoforge/src/main/java/org/gt6modern/neoforge/item/DuctTapeItem.java`、`neoforge/src/test/java/org/gt6modern/neoforge/item/DuctTapeItemTest.java`，新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassControllerCoverTapeGameTests.java`。仅复用第一批既有 core `MassStorageCoverToolRouting.controllerRoute` / `Selection` 与 `SensorPanelInteractions.wrenchTarget` 的原始 double XYZ，使1025边缘经1021/1018/1029/1030一次转发至宿主seal；1021/1018保原点击面、1029/1030按既有Selection保目标宿主面，不重投影或递归。中心、缺失、blocked或另一1025均不seal、不扣work；full到used的失败前转换、余额判定、最低work、耗尽移除与creative原语义保留。client原面与目标面ID均仅取 `visibleVisuals(true)` 对应side的视觉投影，不读authoritative attachments，预测只读；服务端继续权威封存。原点击面 `mayUseItemAt`、obstruction及事件context不得替换为resolved面。测试须覆盖真实player入口、真实视觉投影的只读预测、原面遮挡与事件拒绝，保旧断言且不手工放松。此窗仅解除第一批不含胶带的相应限制，不改第一批工具文件或core、不增packet/schema/MBE接口或新router，不写locale/resources，不混普通filter/shutter交互或左击。精确3路径外不写；保留main `8416e74` sensor方向窗、`47210656` 第一批工具窗、B10最新追加范围及全部其他owner/原文。先独立候选，shared/JVM接入仍须统筹串行交接，登记不代表实现或验收；既有D1发布批准未解决，本协调登记不代替其发布、不接管其上传、代码推送、PR或合并。 另登记 B04 Mass item1025 controller 第三批 ItemFilter/Shutter 工具与普通右击转发精确12路径窄窗（同一 B04 owner，2026-10-10 06:28 UTC+8）：既有在途候选的 `core/src/main/java/org/gt6modern/core/machine/storage/MassStorageCoverToolRouting.java`、`core/src/test/java/org/gt6modern/core/machine/storage/MassStorageCoverToolRoutingTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MassStorageToolInteractions.java`、`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`，新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassControllerCoverUseGameTests.java`；前四路径按当前候选实际位置核对，其中core router/test与Mass工具尚未合入main，不以本登记冒充已交付。core仅在 `controllerRoute` 增加被选中1023 ItemFilter的screwdriver(work1000)/soft-hammer(work10000)/magnifier(work1)及1026 Shutter的screwdriver(work1000)/magnifier(work1)，direct `route` 保持不变；其余工具返回0/BLOCKED，不回退Mass宿主。NF复用现有真实工具识别、live hand与prepare/write单次事务及权限/removed/耐久/creative守卫；空filter重复reset仍付10000，magnifier付1而不改attachment状态。仅Mass+外层1025普通右击在generic交互之前分派，已识别T1工具先交既有工具入口；保原点击面/raw XYZ与目标coverSide，复用连续wrenchTarget，不伪造hit、不递归。只有普通非空样品对空ItemFilter设置已有registry-ID目标，样品数量/components不变，已设相同或不同ID均不覆盖；仅实际首次配置发反馈与click声。空手/中心/缺目标/第二controller/普通shutter及其他未实现目标均不调用generic USE或Mass前面板；最外层shift+empty拆除仍只移除并返还外层1025一次，目标cover不变。保持server权威及canUseStorage，工具失败不发生无关磨损或宿主效果。仅有现存registry-ID语义，不改 `ResourceFilterCoverBehavior`、`AttachmentResourceIds`、全局filter消费者或schema；metadata/wildcard、完整saved-item/drop及其他controller消费者仍明确未完成，不新增左击事件，不把1024 fluid filter或selector注入状态冒充Mass正常安装，不加Mass管道topology接口。第六Java `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java` 仅新增双语 `message.gt6modern.cover.filter.empty`（Filter is empty. / 过滤目标为空。）与 `message.gt6modern.cover.item_filter.target`（Filters for: %1$s / 过滤目标：%1$s）；复用既有mode/cleared/configured键，magnifier mode与空/已存registry-ID目标分两条非overlay消息，不伪造metadata或样品名称。官方派生仅 `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`、`neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`、`neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`、`migration/generated/community-translation-reconciliation.json`、`migration/generated/localization-qa.json`、`migration/generated/reviewed-content-manifest.json`：用现有datagen/reviewed生成器生成并核对只含这两键及对应覆盖/统计/payloadDigest实际差异，不手写统计、不预写绝对计数或摘要值。已核B01 #380三reviewed实际交叠及B10 #375/#378/#379当前路径；承认B10的generated总窗，基于最新组合内容串行精确增量保留B01全部batch/配方/字段和B10所有产物，不整文件覆盖并行成果。新增native holder通过真实安装1025/1023/1026与玩家main/offhand入口验成本、样品不耗、目标不覆盖、空手不切换、外层拆除一次、权限/失败/持久化及update-tag隐私；保留第一批工具和第二批胶带全部回归，core focused、已有filter/shutter/component、自动化renderer/sync/resource、官方生成验证及当前组合test/build仍须串行完成。用户已取消人工client visual门槛，自动化验收保留；登记不是实现、验收或B04完成。仅就本段解除第一批不含filter/shutter与普通边缘USE的对应限制，不扩MachineBlock/MBE、注册/安装门、renderer或资产路径；保留main `09337e9` 胶带、sensor方向、第一批工具及所有旧owner/窗口原文。共享源码/JVM仍由统筹按最新preimage交接，冻结候选不覆盖；本次main仅协调文档，不接替既有D1待审批上传，不提交代码、推任务分支、创建/更新PR或合并。 另登记 B04 四档重量 sensor consumer 精确10路径窄窗（同一 B04 owner GPTdot，2026-10-10 10:35 UTC+8）：修改 `core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java` 仅31010–31013分类与weight family；`neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java` 仅普通tick重量采样，复用既有reading/sample dirty/output；`neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolSmelteryBlockEntity.java` 仅只读 `contentsWeightKg()` getter，基于真实contents求重，排除vessel与pendingInput，不改thermal状态/算法。新增 `core/src/main/java/org/gt6modern/core/machine/sensor/SensorWeightMeasurements.java` 负责纯重量算术/材料计算；`neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorWeightMeasurements.java` 负责实际已加载相邻库存与小坩埚来源读取；`neoforge/src/main/java/org/gt6modern/neoforge/machine/ItemStackWeightAdapter.java` 负责只读物品材料适配。测试仅新增 `core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorWeightMeasurementsTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ItemStackWeightAdapterTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorWeightMeasurementsTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04WeightSensorGameTests.java`。本阶段覆盖完整catalog forms与已有canonical/tag/vanilla映射、coin材料及杯/壶/thermos固定壳材，复用现有profiles；452 formWeight表达式已静态核可解析，不等于运行验收。未知物品按既有无材料来源处理，其他复合物品/工具/容器仍有parity缺口，不称全旧 `OM.anydata` 覆盖。遵循pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1` 的 `gregtech/tileentity/sensors/MultiTileEntityWeightometer{Light,Medium,Heavy,SuperHeavy}.java`、`gregapi/util/OM.java` 与 `gregtech/tileentity/tools/MultiTileEntitySmeltery.java:388`（LGPL-3.0-or-later行为参考）：provider优先、真实可见槽、double累加后单次截断/上限65535，不强加载、不提取或改库存；coin/三壳材按已核原始材料来源，不附加液体重量。旧电/激光窗口“不扩重量”仅对本10路径阶段解除，保留EU/LU Post、TPS %20及所有既有语义；不改MachineBlock/MBE、SensorPostTickEvents、B01 CatalogMaterialBindings、注册/生成器、schema/packet、B10 renderer/资源或其他提供方。已复核B01 #380与B10 #375/#378/#379当前路径无本10项交集；本阶段沿既有sensor/thermal提供方窄窗串行精确接入，全部其他owner与历史限制原文保留，不接管整文件。实际源码/JVM仍须统筹交接，冻结树不覆盖；本次main仅协调登记，不代表实现/验收或B04完成，不修改PR #381待审代码，不提交代码、推任务分支、更新PR或合并。 另登记 B04 重量阶段必要文档独立3路径窄窗（2026-10-10 11:11 UTC+8）：B00 聚合账本临时 owner dot 向同一统筹下的 B04 owner GPTdot 显式交接 append-only 权限；`docs/LEGACY_MAPPING.md` 仅在末尾追加唯一具名小节“B04 weight sensor source mapping (2026-10-10)”，`docs/PARITY_MATRIX.md` 仅在末尾追加唯一具名小节“B04 weight sensor stage (2026-10-10)”，新增自有 `docs/reports/B04-WEIGHT-SENSORS-STAGE-2026-10-10.md`。重量10代码路径及全部限制不变；不写 `docs/DECISIONS.md`，本阶段没有获批游戏语义变更，仅如实记录实现范围、固定来源、当前实际验证与未覆盖项，不整体重写旧B04状态或历史测试。已确认B01 #380与两账本同文件重叠；同owner dot 统筹确认B01实现暂停、无并行账本写者，本轮B04唯一共享树写入窗口串行追加。B01 #380全部已有及未合入代码/账本变更保留原分支，B04不改写、删除或提前搬入其正文，不接管B01任务；将来整合若有EOF冲突，必须保留两侧独立追加，禁止任一整文件覆盖。此交接仅解决append位置协调，不改变B01审核意见、状态或其他owner权限；保留当前main及任务分支全部旧章与已有成果。本阶段完整源码验证仍进行中，不宣称整包完成；三文档正文仅随B04任务分支提交，本次main只登记CLAIMS，不写账本/报告本体、代码或PR，不合并。 另登记 B04 真实 catalog fluid pipe 压力 sensor 功能阶段精确11代码路径及3文档路径窄窗（同一 B04 owner GPTdot，2026-10-10 11:47 UTC+8）：沿 `agent/dot/b04-storage-transport-control` / PR #381 的重量阶段 head `9d37a57809e8ffb29a10d237f820f78d00c887cb` 串行继续，重量发布锁已由统筹解除；这是既有 B04 内下一功能阶段，不新增认领或 ACTIVE 包。修改 `core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java` 仅两既有身份31001 Gibblometer、31023 KiloGibblometer的kind、`isPressureFamily`及纯单位换算；修改 `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java` 仅真实内部long存量/总容量只读聚合，`neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java` 仅窄只读pressure provider出口；新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPressureMeasurements.java`；修改 `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java` 仅pressure Post采样提交，`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` 仅pressure Post宿主包装，`neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPostTickEvents.java` 仅pressure分派。测试仅新增 `core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorPressureKindTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/transport/B04PipePressureReadingsTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorPressureMeasurementsTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PressureSensorGameTests.java`；不改既有kind测试文件。依据pinned legacy `3703e40308c8c030763fd6297dea8b210d2a77b1` 的 `gregtech/tileentity/sensors/MultiTileEntityGibblometer.java:40–41`、`MultiTileEntityKiloGibblometer.java:40–41`、`gregapi/tileentity/connectors/MultiTileEntityPipeFluid.java:513–514`及共享SensorTE Post合同：本阶段仅消费本包280个真实catalog FLUID_PIPE（1/4/9 channel）的全channel当前存量及capacity乘channel数，先long聚合再分别除1000/1000000并沿既有SensorState最终signed-int截断/饱和；server Post读正常pipe transfer之后的current inventory，不把存量冒充flow，不由读者tick/advance/reset/publish提供方。仅已加载相邻真实provider，无来源按既有(0,0)，不强载或创建BE，不泛化任意IFluidHandler；复用既有dirty、平均/模式/setpoint、display/signal、六面输入抑制、保存及卸载生命周期，保留重量普通tick、TPS节拍及EU/LU Post全部语义。本阶段不宣称boiler/basic-machine/smeltery/multiblock全压力provider支持，不写B03/B07/B01实现、不改MachineBlock、注册、schema/packet、renderer/locale/generated或其他提供方；前述禁止扩pressure或Post/MBE的旧阶段限制仅对本段精确范围解除，其余原约束保留。已复核当前开放 #381/#380/#378：11代码路径与B01 #380及B10 #378无交集，全部现有同owner sensor/transport修改依最新精确preimage串行接入，不接管整文件。文档窄窗由B00/B01统筹dot向本阶段B04显式串行交接：`docs/LEGACY_MAPPING.md` 仅末尾追加唯一具名小节“B04 pipe pressure sensor source mapping (2026-10-10)”，`docs/PARITY_MATRIX.md` 仅末尾追加唯一具名小节“B04 pipe pressure sensor stage (2026-10-10)”，新增自有 `docs/reports/B04-PIPE-PRESSURE-SENSORS-STAGE-2026-10-10.md`；`docs/DECISIONS.md`不改，无获批新差异。承认两账本与B01 #380同文件重叠；B01暂停实现/审核状态不变，所有未合入正文保留原分支，不搬入、不改写或删除，将来EOF冲突必须保留两侧独立追加，不整文件覆盖。B04唯一共享追加写者按统筹窗口串行执行，保留当前main、任务分支历史正文、B10及全部其他owner/窗口。实际源码与JVM交接及候选绑定验证另行进行，登记不代表实现/验收或B04完成；本次main仅CLAIMS，不写代码、账本/报告正文、任务分支或PR，不合并。 追加上述压力阶段唯一必要测试例外（2026-10-10 11:49 UTC+8）：现已实核 `core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorMeasurementKindTest.java` 的 `unknownNamesDoNotGuessADefaultKind` 仍将 `MultiTileEntityGibblometer` 与 `MultiTileEntityKiloGibblometer` 显式拒绝；两种真实来源接入后该旧期望失效。仅允许从此方法拒绝列表移除这两条断言，精确正向kind映射由本阶段新 `B04SensorPressureKindTest.java` 严格验证；null、empty、FQCN、generic Weightometer、Geiger及其他未知/未支持断言原样保留，不改别的方法。仅就此解除前段“不改既有kind测试文件”，本压力阶段现合计12代码路径、3文档路径，原11+3路径及全部行为、owner、串行共享/账本追加限制原样保留；本次main仍只追加CLAIMS，未写测试源码、PR或其他文件，不代表实现或验收。 追加压力阶段完整回归的单文件fixture隔离窗口（2026-10-10 13:19 UTC+8）：仅 `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolSmelteryRainGameTests.java`，归本行既有B04 owner串行管理。当前压力候选完整native 758项为753 PASS、5 FAIL，新增压力12项全部PASS；额外失败为既有smeltery雨天测试。该原测试单独PASS，与同defaultBatch的太阳能测试同跑且不含pressure仍复现失败，已定位为fixture共享全局雨/晴状态冲突。仅允许对此雨天测试设置专属batch并恢复它修改的天气状态，以隔离测试间干扰；保留生产行为、既有skyAccess、超时、测试断言和required门，不改SolarPanelGameTests、其他fixture或世界运行逻辑，不隐藏、过滤、豁免失败。本阶段相对原12代码/测试+3文档窗口仅新增这一文件，现为13代码/测试+3文档共16路径；通过Viito生成后由统筹审核、应用及重跑完整同源门，最终只从validator冻结候选发布。既有本文件四行天空fixture登记及B01/B10所有owner/计划/共享窗口原文保留，未发现其他ACTIVE行对此文件的占用；只解除本次必要的batch/天气清理测试范围，未扩大生产权限。此次main只追加CLAIMS，未写源码、PR或其他文档，不代表修复已实施、验证通过或B04完成。 追加同一B04包的Progressmeter31018两提供方功能阶段窗口（2026-10-10 14:01 UTC+8）：基于任务分支已发布压力head 1cbbbb4414ad184cef372d5d3d60a9639271534f，保留其独立审核PENDING状态及全部旧阶段/owner，不新增任务或领取B03/B07/B08。范围精确为10代码/测试+3文档：① core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java 仅31018精确kind/除数1及progress分类；②新增 neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java，仅通过getChunkNow和既有BE map读取相邻已加载有效宿主；③ neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java 仅progress后阶段注册/分类/commitProgressPost，normal tick不采样；④ neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java 仅progress有效宿主谓词/后阶段包装、既有sample dirtying/显示更新与共享显式notifier调用；⑤ neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPostTickEvents.java 仅在TPS modulo20分支前加入每普通server-post的progress派发；⑥新增 neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java；⑦新增 neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ProgressSensorRuntimeTest.java；⑧新增可发现native holder neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ProgressSensorGameTests.java；⑨ core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorMeasurementKindTest.java 仅对应31018精确支持期望及必要回归，其余未知kind断言保留；⑩ neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PressureSensorGameTests.java 仅配合下述private字段重命名，机械修改反射target及对应error字符串，压力断言/fixture/行为不改。两真实提供方仅复用已有public MachineBlockEntity.massStorage().wholeCount()/capacity()（不计insertion槽及fractional partialUnits，不以transfer cover限制遥测）与绝缘红石线现有 redstoneRuntime().progressValue() / max16000（保留1000*rawSignal/MAX_RANGE的衰减精度，不用0–15显示信号或max15000）。不改transport provider，不新增capability fallback，不tick/改source时钟、不缓存provider；不支持/卸载/移除来源为(0,0)。纯分类/换算归core，真实读取/生命周期/后阶段通知归NeoForge。仅在MachineBlockEntity机械将private pendingSensorPressureDustFaces→pendingSensorPostDustFaces、notifySensorPressureNeighbours→notifySensorPostNeighbours、retrySensorPressureDust→retrySensorPostDust、sensorPressureDustDependenciesLoaded→sensorPostDustDependenciesLoaded，相关注释说明pressure/progress；保留既有pressure入口、算法、事件顺序、显式state回调、loaded direct/comparator路径及迭代dust依赖闭包，不引入framework/scheduler/interface或持久schema，不把TPS/transport/其他sensor迁入此路径。复用已验证相邻source非FULL边界与deferred dust恢复；不承诺任意vanilla setChanged/comparator二跳布局无强载，不借此重写全局链。三文档仅 docs/LEGACY_MAPPING.md 末尾追加唯一具名“B04 Progressmeter two-provider source mapping (2026-10-10)”小节，docs/PARITY_MATRIX.md 末尾追加唯一具名“B04 Progressmeter two-provider stage (2026-10-10)”小节，以及新增自有 docs/reports/B04-PROGRESS-SENSORS-STAGE-2026-10-10.md；保留两账本与B01 #380双方所有历史/未合入追加，仍由B04唯一共享写者按统筹窗口串行操作，不整文件覆盖他人成果。无新intentional divergence，不改DECISIONS、注册、MachineBlock、renderer、公共datagen/生成资源或B03/B07/B08文件，不占spawner/item-fluid-electric pipe/barrel/加工/bridge-extender额外provider。验收包括真实两provider/纯读取、normal tick不采样且非20tick的post恰一次、模式/平均/最大值、真实红石consumer及六面排除input、保存/同步、实际source/sensor卸载替换与dust依赖恢复、旧pressure回归和完整同源test/build/native。实际实现须先统筹sole-writer交接，源码/生成输出由Viito生成并独立审核、validator绑定后冻结；本次仅main CLAIMS协调登记，未写源码或PR，不代表Progressmeter已实现、pressure审结或B04完成。 追加同一B04包的Progressmeter电线/电缆提供方功能阶段窗口（2026-10-10 16:24 UTC+8）：以前序已发布4c66f428de3b3819b0b6817cc3c9f5414c7514d9及其独立clean审查为基线，仅登记本阶段，不把基线证据当新阶段通过，不新增package claim。精确5Java+3文档路径：① neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java 仅在现有redstone分支之后追加真实electric wire/cable分支及三类provider注释；② neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java 追加电线/电缆、over-max、纯读取回归，把原firstNonRedstoneTransportLegacyId的广义拒绝fixture收窄为仍不支持的明确ITEM_PIPE，保留unsupported断言；③ neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ProgressSensorRuntimeTest.java 追加该实际provider的普通tick/post/mode/持久sample覆盖；④新增 neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ElectricProgressSensorGameTests.java 负责真实routing/post/consumer；⑤新增 neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ElectricProgressSensorLifecycleGameTests.java 负责non-FULL及物理重建/替换。三文档为 docs/LEGACY_MAPPING.md 末尾追加唯一具名“B04 electric-wire Progressmeter source mapping (2026-10-10)”小节、docs/PARITY_MATRIX.md 末尾追加唯一具名“B04 electric-wire Progressmeter stage (2026-10-10)”小节，以及新增自有 docs/reports/B04-ELECTRIC-PROGRESS-SENSORS-STAGE-2026-10-10.md。两账本继续既有B04唯一共享写者/统筹串行EOF追加协议，完整保留B01 #380及其他owner的历史与未合入独立追加，不整文件覆盖。 本阶段legacy合同为MultiTileEntityWireElectric的mTransferredAmperes/mAmperage，与查询side无关；现代仅调用现有public energyRuntime().state().packetsThisTick()/packetBandwidth()，实际ELECTRIC_WIRE和ELECTRIC_CABLE均由既有supports(kind)判定。读取原始amperes/rating，不改为EU/watts/lastWattage、剩余budget或receiver重算，不将超额value钳到max。epoch归provider：正常live ticker和真实executed routing调用advanceTick，same-gameTime幂等，下一普通idle tick清零；FULL可访问但不tick的source可保留旧epoch，sensor应原样读取，不自行advanceTick/tickServer/copyForTick或按worldtime归零，不声称普遍current-world-tick统计。物理重建telemetry不持久，fresh idle为(0,rated bandwidth)，不可用/移除/不支持才(0,0)。保持source无副作用及非FULL拒绝，保留已有mass/redstone语义、post调度/host/notification/lifecycle。验收要求真实handler到EU端点和31018到红石consumer、两种ticker/receipt先后顺序、next-idle/non20post、模拟/拒绝/部分接收及over-bandwidth、纯读取不改counter/burn/epoch、六面input排除/vertical、source非FULL恢复与独立物理重建/save/newBE/旧host失效，当前pressure/progress全回归及完整同源native/test/build/Python/protected资源门；non-FULL不冒充物理删除，vanilla setChanged/comparator边界不扩大。无需新core测试窗口，既有ElectricWireStateTest不改。禁止改MachineBlockEntity、SensorRuntime、SensorPostTickEvents、transport provider、registry/capability/资源/生成物、energy endpoints或generic framework；B03电池/轴、B07委托、B08辐射与B01/B10资源窗口保持不动，item/fluid pipe、barrel/process、spawner及forwarding仍另行source-ready协调。无获批新行为差异，不改DECISIONS。实施仍需统筹sole-writer交接；此次main仅CLAIMS登记，不写实现或PR、不宣称新阶段或B04完成，保留既有owner/全部窗口。 追加同一B04包的Progressmeter catalog item/fluid pipe功能阶段窗口（2026-10-10 17:13 UTC+8）：以前序任务分支 bd58aedea8a7ad90232e005bc14b168a728da1ad 及独立clean审查为基线，保持GPTdot同一owner、ACTIVE/WIP及全部旧窗口，不新增package claim。精确10Java路径：① neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java，仅纯current-window progressReading；② neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java，仅自有真实outgoing counter/读取/普通tick reset及自有保存兼容；③ neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java，仅两个窄Optional只读provider桥，不改ticker或顶层schema；④ neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java，仅两真实provider分支及各自epoch说明；⑤新增 neoforge/src/test/java/org/gt6modern/neoforge/transport/B04ItemPipeProgressTest.java；⑥新增 neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipeProgressTest.java；⑦ neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java，仅新增pipe回归并把现已支持的ITEM_PIPE拒绝fixture换为明确仍未支持的LOGISTICS_WIRE，保留普通chest及既有family断言；⑧ neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ProgressSensorRuntimeTest.java，仅新provider normal-tick排除/post提交回归；⑨新增 neoforge/src/main/java/org/gt6modern/neoforge/transport/B04PipeProgressSensorGameTests.java；⑩新增 neoforge/src/main/java/org/gt6modern/neoforge/transport/B04PipeProgressSensorLifecycleGameTests.java。四文档仅 docs/LEGACY_MAPPING.md、docs/PARITY_MATRIX.md 末尾追加本stage具名来源/验收小节，docs/DECISIONS.md 末尾追加item当前window投影及fluid现存unsupported-media边界的必要澄清，新增自有 docs/reports/B04-PIPE-PROGRESS-SENSORS-STAGE-2026-10-10.md。B00聚合账本权限继续保留，本次只向B04串行交接该stage必要append-only窄窗，不接管全局决策或完成状态；继承B01 #380双方历史/未合入追加均保留的EOF协调，冲突保留双方、不整文件覆盖。Item读数严格使用目标真实ServerLevel时间的既有remainingCapacity纯投影：(capacity-remainingCapacity(gameTime))*64 / capacity*64；计stack movements而非item个数，不改lazy成功扣预算、ticker、routing、state或save字节，不新增dirty/advance/reset。未来/负数/回退时间按既有floorDiv window合同，FULL非ticking源可投影0但保存预算不变，无权威server时间不可用；与legacy global PRE reset的差异如实澄清。Fluid只累计transferSlices真实已提交TransactionalFluidTransfer.move返回量（含真实removal flush），在既有可用/server/duplicate-time守卫之后由普通distinct-time tick清零；duplicate同时间保留，不计cauldron、incoming fill、外部pull/extract、simulation、rollback或final discard，不改现tick返回或路由/守恒/cover算法。Fluid自有envelope写schema2及非负long transferred_amount，schema1读为0并保留所有现有channel/mask/epoch；schema2缺失/错型/负数及未知schema原子拒绝，same-time物理重建保留真实计数，下一普通idle tick清零，读者不tick/推进时钟。不钳制over-max；总容量为capacity*channelCount。保留既有unsupported-media拒绝和catalog-fluid报告边界，不实现/伪造legacy leakage、hazards或损毁，不以D119独自扩大pipe政策。验收须真实路由/partial/long slices/cauldron排除/flush、schema迁移及原子性、pure reads、current-window与raw epoch区分、真实31018 Post红石consumer、non-FULL与物理重建分离、旧host失效与既有pressure/progress/electric回归及当前候选完整native/test/build/Python/protected门；不预认测试通过。禁止改core、MachineBlockEntity、SensorRuntime生产、SensorPostTickEvents、capability/注册/资源/生成物、NativeTransportRuntime.reserve、Brass/Bronze lane、B03/B07/B08或B01/B10窗口；原electric阶段禁止扩pipe/provider及DECISIONS的限制仅在本精确窗口解除，其他限制保留。已核当前main其他ACTIVE owner窗口无上述Java占用，源码仍须统筹sole-writer交接及Viito候选审核/验证冻结；此次main仅CLAIMS登记，不改任何实现、账本正文或PR，不代表阶段实施或B04完成。 追加 PR #381 pipe Progressmeter 独立审查 P1 的架构修复窗口（2026-10-10 18:17 UTC+8，同一B04 owner GPTdot）：针对已发布 head 70f729a2ea98147bb9b29b86c6c8763c6b0d21bb 的 https://github.com/gt6-modern/gt6-modern/pull/381#discussion_r4237279810 ，仅允许3代码/测试+3文档路径。修改 `core/src/main/java/org/gt6modern/core/transport/CatalogItemPipeState.java`，新增public `SensorReading progressReading(long gameTime)`，把现有纯item current-window投影归回core；公式、long算术、floorDiv window、纯读取和lazy成功扣预算/保存合同全部不变，无Minecraft/NeoForge依赖。新增 `core/src/test/java/org/gt6modern/core/transport/B04ItemPipeProgressProjectionTest.java`，在独立纯core环境覆盖投影、边界/时间/纯读取不变性；修改 `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java`，其原方法仅改为薄delegate调用state，不保留重复计算。三文档仅 `docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md`、`docs/reports/B04-PIPE-PROGRESS-SENSORS-STAGE-2026-10-10.md` 追加本review修复、实际验证与证据记录，保留全部历史。仅就本段解除前一pipe阶段“禁止改core”的必要两路径限制；不改D167语义或DECISIONS，不改其他provider、transport算法、ticker、schema、原NF集成测试、native holders或sensor Post合同。B00聚合权限与B01双方EOF追加协调原样保留，不接管账本；当前其他ACTIVE owner无本3代码路径明确占用，保留所有owners/history与既有窗口。下一个clock阶段暂停，先完成本审查修复的候选生成、审核及当前源码验证，再冻结发布和独立复审；登记不代表已修复/测试通过或B04完成。本次main仅CLAIMS追加，不写实现、账本正文或PR。 追加同一B04包的direct live-clock Progressmeter功能阶段精确10 code/test/config+3docs窗口（2026-10-10 19:00 UTC+8，同一owner GPTdot）：以前序任务分支3ec2ebffc18ae62e91fc49e9069debb1e561ce03及独立clean审查为基线，保持B04 ACTIVE，不新增package。精确路径为 1. `core/src/main/java/org/gt6modern/core/machine/BarrelOperatingState.java`；2. `neoforge/src/main/java/org/gt6modern/neoforge/machine/BronzeDrumBlockEntity.java`；3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogFluidStorageBlockEntity.java`；4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`；5. `neoforge/src/main/resources/META-INF/accesstransformer.cfg`；6. `core/src/test/java/org/gt6modern/core/machine/B04BarrelProgressTest.java`；7. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ClockProgressMeasurementsTest.java`；8. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ClockProgressSensorGameTests.java`；9. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ClockProgressSensorLifecycleGameTests.java`；10. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java`；11. `docs/LEGACY_MAPPING.md`；12. `docs/PARITY_MATRIX.md`；13. `docs/reports/B04-CLOCK-PROGRESS-SENSORS-STAGE-2026-10-10.md`。前五生产/config分别只允许BarrelOperatingState增加sealedTicks()/maximumTicks()纯scalar getters；BronzeDrumBlockEntity及CatalogFluidStorageBlockEntity增加package-visible只读SensorReading投影，后者明确排除Cell、不暴露mutable state；SensorProgressMeasurements接两个真实barrel host和vanilla SpawnerBlockEntity，保持已有providers/loaded-source gates；accesstransformer.cfg仅追加 `public net.minecraft.world.level.BaseSpawner spawnDelay` 单字段与用途注释，保留现有Biome.getTemperature条目，不wildcard、不移除final、不加mixin/reflection/Gradle机制。四个新测试覆盖core纯读、adapter和native/lifecycle；既有B04SensorProgressMeasurementsTest仅改名/替换spawnerYieldsZero为实际默认delay20/Long.MAX_VALUE断言（或迁至新测试保留覆盖），保留ordinary chest、明确catalog chest、logistics-wire及其他原断言，不泛改unsupported fixture。范围是36个发酵barrel身份（14wood+1plastic+20metal+1logistics，含三个dedicated metal drum），不与13个MassStorageBarrel混淆；Cell不是barrel，logistics即使不可seal也按真实0/0来源。barrel只读live sealed/max时钟，不tick/重新选recipe/结束transaction session/改fluid；discovery、increment、full tick、completion reset及reload savedN/0直至自然discovery重算max保持，maximum/reading不新增持久化。Spawner读live int spawnDelay及Long.MAX_VALUE原始max，保留-1和高于32767值，由已有sensor pipeline饱和；不得save-to-NBT读取、借gameTime/client spin或min/max配置伪造，不支持minecart/trial spawner。真实附近server player倒数/无玩家暂停，FakePlayer证据须标明模拟，不冒充真实多人。三文档仅两账本末尾追加本stage具名小节和新增自有report，继承B04 sole-writer串行EOF交接，保留B01 #380全部历史与未合入独立追加、B00聚合owner/totals及全局完成状态；不整体覆盖。当前fresh开放PR381/380/378已核：本10 code/test/config与B01/B10无交集，两账本原有共享重叠依既有协议保留。无新difference获批，不在本阶段授权DECISIONS改动；若发现必要新差异先协调。保持core纯逻辑/NF真实host职责，不改MachineBlockEntity、注册/capability、provider ticker/recipe/schema/session算法、renderer/locale/generated，B02/B03/B07/B08与bridge/extender边界不动。验收含36身份/Cell排除、busy-session纯读取、barrel真实发酵与saved/portable恢复、spawner exact live int与可表示Delay保存、AT实际compile/native访问、自然Post消费者/模式、source非FULL与物理新BE恢复分离及当前全门；不预认验收或B04完成。源码须统筹交接后应用、验证冻结；本次main仅CLAIMS，不改实现或PR。 另追加对旧BasicProcessing提供方提案的更正（同日）：旧段completedLastTick/progressSensorValue/progressSensorMax及“其他为state.progressTicks/durationTicks”只是尚未实现提案，后一句不能授权blocked-output实现或当交付证据。legacy minEnergy归零后的blocked值/最大值为raw authoritative work/work而不是ticks/duration；完整成功是瞬态1/1、其后idle0/1。该provider保持未实现/待B02提供phase-aware authoritative work value/max及真实completion-event transient contract，且须界定rate/rounding/phase/overflow与D130现代执行差异；不得重复按energy除ticks、反推虚构legacy excess-work或持久化successful。此更正保留旧原文为历史但暂停其错误通用tick投影实施资格，不授权本stage修改BasicProcessingMachineRuntime、B02算法或B07 controller/委托。 追加同一B04包的Progressmeter一跳extender/bridge forwarding功能阶段窗口（2026-10-10 20:00 UTC+8，同一owner GPTdot）：以已发布bb9608332b7752c363aca5a6221bcc177e788971及其独立clean审查为前置，保持B04 ACTIVE与所有历史，不新增package。精确2production+3newtest+3docs：1. `neoforge/src/main/java/org/gt6modern/neoforge/machine/ExtenderTargetResolver.java`；2. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`；3. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ForwardedProgressMeasurementsTest.java`；4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedProgressSensorGameTests.java`；5. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedProgressSensorLifecycleGameTests.java`；6. `docs/LEGACY_MAPPING.md`；7. `docs/PARITY_MATRIX.md`；8. `docs/reports/B04-FORWARDED-PROGRESS-SENSORS-STAGE-2026-10-10.md`。ExtenderTargetResolver仅新增package-visible progress目标选择入口，复用现有resolve/Target和loaded/live identity守卫，必要时只放开Target至同package，保留itemsAt/fluidsAt全部规则；SensorProgressMeasurements只在world-level measure识别第一邻居真实machine.extender，解析一次终点后调用现有leaf measureSource，leaf不得递归回world测量。Universal30255/30755允许所有已实现direct progress源（含mass、catalog redstone/electric/item/fluid、36发酵barrel、vanilla block spawner）；INV/BOTH30000/30002/30500/30502只透明转发item pipe，真实已有provider为catalog ITEM_PIPE，不能用CONTROL位一刀切拒绝。TANK30001/30501保持无progress委托；INV/BOTH对非itempipe不得错误读取，Brass未实现telemetry不能以ZERO冒充完成。第一relay access精确为sensor input.opposite；extender access==front走second，否则走front（含front==second），bridge走access.opposite；终点face为outbound.opposite，保留准确side及原能力消费者行为。每次只查当前loaded sensor邻居与所选终点，不扫六面/网络、不建cache、不强载，不跟随第二relay、filter、paired portal，不新增part→controller或跨维度路由；指回sensor无源，旧/removed/replaced host不继续有效。读者不transfer/tick/advance/save/reload/查recipe，保留各provider真实量纲/epoch和item真实ServerLevel时间；(0,0)仍遵循现有FULL/平均mode，不另加断源强关输出。测试为精确八档/六面与双向姿态/动态换向、Universal→spawner和INV→非零itempipe、真实自然Post消费者/模式、纯读取守恒、拒链/失效替换、relay及终点non-FULL不少于45自然Post与独立物理save/unload/newBE恢复；保留原extender/progress/clock回归和当前完整native/test/build/Python/逐ID门，不把手动fixture当自然时序或多人验收。三docs仅两账本EOF具名追加与新增自有report，继承B04唯一串行追加写者协议；B01 #380同文件历史与未合入独立追加完整保留、不整文件覆盖，B00聚合owner/totals不改。fresh main d8711678 与其他开放PR380/378已核：5生产/测试路径无他人交集，仅既有两账本共享追加重叠；不覆盖B01/B10窗口。禁止改ExtenderRuntime、MachineBlockEntity、SensorRuntime、SensorPostTickEvents、core、注册/capability算法、资源/生成物、其他sensor family或provider执行；不改B02/B03/B07/B08，BasicProcessing保持paused/未实现，等待phase-aware authoritative work和transient completion合同。实施若确需扩大窗口先说明具体失败流并协调；现阶段不扩portal、全部传感器或所有forwarding。不提出新gameplay差异、不改DECISIONS；源码须统筹sole-writer交接后应用/验证冻结。此次main仅CLAIMS登记，不写实现或PR，不宣称阶段已通过或整包完成。 追加同一B04包的现成sensor来源整组一跳delegation窗口（2026-10-10 21:06 UTC+8，同一owner GPTdot）：以前序2a0e7ba860347b3f5c6032a9d1b5a821732be575及独立clean审查为基线，保持ACTIVE及全部历史，不新增package。精确6production+4newtest+4docs共14路径：1. `neoforge/src/main/java/org/gt6modern/neoforge/machine/ExtenderTargetResolver.java`；2. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorTransportMeasurements.java`；3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorPressureMeasurements.java`；4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorWeightMeasurements.java`；5. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorEnvironmentMeasurements.java`；6. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`；7. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ForwardedSensorMeasurementsTest.java`；8. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorGameTests.java`；9. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorInventoryGameTests.java`；10. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorLifecycleGameTests.java`；11. `docs/LEGACY_MAPPING.md`；12. `docs/PARITY_MATRIX.md`；13. `docs/DECISIONS.md`；14. `docs/reports/B04-FORWARDED-SENSOR-SOURCES-STAGE-2026-10-10.md`。六生产仅在现有resolver提供窄sensor Target上下文与必要items(Target)/physical inventory endpoint复用，接EU/LU两flow、两pressure、四weight、温度、亮度及五container的透明选择/非透明fallback；保持原Target五字段、progressTarget非空BE合同、acceptsProgressTarget、items/fluid facade和Progressmeter既有行为。Universal选择loaded终点允许合法无BE；INV/BOTH仅真实itempipe透明，其他profile保持relay自身上下文/facade，TANK环境返回self不依赖outbound。准确保留world/pos/state/nullableBE/face；第二relay/filter/pairedportal只遮蔽BE而保留已验证loaded坐标供环境测量，绝不继续寻址或通过重查BE/能力null自动查找复活；有BE state却缺失/removed/stale实例及非FULL目标视为不可用，不假装合法空BE。所有lookup保持loaded/live身份，不扫网络、不cache、不递归、不强载。重量透明终点保持provider优先；非透明INV/BOTH仍经原relay能力/cover门，只补实际terminal的pending-loot守卫、Dump sparse/full quantity、近半双箱和正确sided/raw-container身份，不把INV→坩埚变透明专用weight、不改运输54槽facade或pool schema。未展开loot在任何terminal item访问前拒读，玩家正常打开后恢复；双箱近半重量不依赖远半加载，Dump保留active-slot和饱和即停。环境接受显式上下文，不重解析被屏蔽BE，真实温度provider优先/max取源block，六邻格仅getChunkNow；合法无BE空气/火/光源照常测量。沿原normal-tick/Post、单位/平均/latestmax/输出通知合同，不把所有传感器改Post或缺源统一关信号。已批准明确新有意边界，预留 **D168 — B04 environmental sensor loaded measurement boundary**：Luminometer首邻位置不可用，或已确认relay所选目标不可用/身份失效时skip本轮，不读缓存光照代替、不回退relay格、不填0、不强载、不缓存身份；本次采样不推进lastReading/ring/index/current value/max及由采样派生的display/redstone，旧输出可持续至来源恢复（用户操作/既有其他更新不冻结）。恢复后下一普通节拍重新解析仅采一次，不补历史。loaded合法空BE或no-chain遮蔽BE但坐标有效时仍读该格环境。Thermometer原direct不可用已skip，新的delegated不可用沿用；不得称Luminometer新skip为原合同或全无差异，须明确相对固定GT6持续查询/ring更新和现代direct缺chunk仍读light-engine缓存的变化，不声称原getter必然强载。此Decision只在任务分支DECISIONS末尾新增，main本次只CLAIMS预留；fresh已查main及其他开放PR380/378最大D166、任务分支D167，均无D168，最终发布再核编号竞态。四文档只B04末尾具名追加/newreport，B00聚合owner/totals和19/21派发状态不改；承认3账本与B01 #380同文件重叠，继承唯一串行EOF窗口，全部历史/未合入独立追加保留，冲突保留两侧不整文件覆盖。fresh main/owners/PR380/378核本10代码测试无交集，B01/B10共享资源窗口不动。验收须真实8档/六侧矩阵、flow/pressure非零Post消费者、multi-channel long压力、四weight终点guard与纯读、五container透明/fallback及cover边界、空BE/遮蔽BE环境和光照skip恢复、source/relay非FULL至少45自然观测及独立physical oldBE removed/newBE恢复，保留原progress/facade回归及当前focused/targeted/fullnative/test/build/Python逐ID真实结果；不预设固定失败白名单，不冒充多人/独立restart。明确范围外：不补direct液体方块sensor源、Itemometer→Dump全量或所有容器pending-loot重写；不新建fluid-pipe热模型，不改MBE/ExtenderRuntime/SensorPostTickEvents/core/注册/capability或热/运输/库存provider算法/资源/schema，不扩B02/B03/B07/B08、portal跨维度/多跳/part→controller。BasicProcessing仍paused待真实owner phase/work及completion合同。实施须统筹sole-writer交接，若必需扩窗先报告具体失败流；本次main仅CLAIMS，不写实现或DECISIONS正文/PR，不宣称全sensor/forwarding/B04完成。 追加本组sensor delegation实际native失效路径所需唯一第15路径（2026-10-10 21:51 UTC+8，同一B04 owner GPTdot）：仅新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` 的 `commitSensorTransportPost` 方法窄修改，复用本类已存在、pressure/progress正在使用的 `notifySensorPostNeighbours` 与 `retrySensorPostDust`。本组窗口由6production+4newtest+4docs共14路径变为7production+4newtest+4docs共15路径，其他14路径及限制不变。具体必要性：lifecycle native-r1 EU source缺失后观察旧raw0/32，r2加真实readiness等待后证实missing source chunk被加载；已定位transport Post在redstoneChanged时直接vanilla updateNeighborsAt，经ServerLevel/CollectingNeighborUpdater邻格getBlockState到Level.getChunk(FULL)，sensor z488016北邻z488015恰位于不可用sourcechunk。不得用fixture提前手动写0/0掩盖自然非零到缺源transition。允许仅将此方法的邻居/比较器通知改为既有ServerLevel guarded共同notifier，信号不变但存在pending face时复用现有retry；保持真实transport Post采样、setChanged、display更新及provider单位/epoch，保留共享notifier的现有loaded依赖/cache/100Post重试合同，不新建framework、不改其算法或其他MBE方法、pressure/progress行为。修后仍须真实natural transition/no-load恢复及原sensor/native回归验证，不预认修复通过。fresh main a9825aab 与任务branch2a0e7ba8核未变；PR380 head b3858c36、PR378 head c66b45e0的当前文件范围均无MachineBlockEntity.java，其他ACTIVE owner窗口无该方法/文件互斥占用；沿本行原有MBE sensor窄窗由唯一统筹串行应用，不接管其他功能。仅就本方法解除前段禁止改MBE限制，D168仍为光照不可用skip边界，不扩provider/B02/B03/B07/B08/portal或其他scope；所有owners/history、B00聚合权限和原EOF文档协议原样保留。源码尚未改此方法，CLAIMS先登记再交接实现，代码仍走PR381任务分支、不得合并；本次main只协调文档，不写实现/DECISIONS正文/PR。 追加同一 B04 包的 coherent 容器 source-consumer 整组窗口（2026-10-10 22:52 UTC+8，同一 owner GPTdot）：基于已发布 `12660947df51e7e83a61be4a7093c48b88aa0108` / tree `f4a09c71ed5c7587dd0568d51033614e49a4a422`，exact-head 独立审查已 clean（PR381 issuecomment-6098716459），前阶段 15 路径成果完整保留。保持 B04 ACTIVE，不新增 package、不改 B00 聚合计数或 19/21 身份派发。精确 3 production + 4 new tests + 4 docs 共 11 路径：1. `core/src/main/java/org/gt6modern/core/machine/sensor/SensorContainerMeasurements.java`；2. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorContainerMeasurements.java`；3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`；4. `core/src/test/java/org/gt6modern/core/machine/sensor/B04ContainerSensorMeasurementsTest.java`；5. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesTest.java`；6. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesGameTests.java`；7. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourceLifecycleGameTests.java`；8. `docs/LEGACY_MAPPING.md`；9. `docs/PARITY_MATRIX.md`；10. `docs/DECISIONS.md`；11. `docs/reports/B04-CONTAINER-SENSOR-SOURCES-STAGE-2026-10-10.md`。core 新 helper 承接现五容器纯公式、long 累加、sum-before-divide、稀疏 next-active quantity cursor 与所有暴露槽 native slot-limit maximum；不引入 Minecraft/NeoForge 类型、source interface 族或缓存框架。NF 同名 helper 保留现 measure 签名作 thin delegate，仅承担精确 source/blockstate、cover、loaded/live terminal、pending loot 和已验证完整双箱身份；SensorRuntime 仅 measureContainer 接线，normal tick、ring/current max/mode/Post/通知保持。Dump full quantity 仍先过现 source/relay handler 与 cover/active/slot gate，再经既有 active-slot cursor 读取可见槽真实数量；long raw 最后由原 SensorState 饱和，native slot-limit maximum 含 tombstone 不改，容量 metadata 仍 O(savedSlots)，不改 pool、public facade、transfer、schema 或算法。纳入全部 11 精确 fluid-block 身份：vanilla WATER/LAVA 两类、RIVER/OCEAN/SWAMP 三 surface、现 fluidBodyBlocks 六 spring（liquid_extra_heavy_oil、liquid_heavy_oil、liquid_medium_oil、liquid_light_oil、gas_natural_gas、watergeothermal），不是任意 fluid tag/LiquidBlock/waterlogged，也不把 owned 六类推到 B12。capability 非 null 即权威（含 zero tanks），仅 null handler 才按所选合法 Target state fallback，maximum 固定 0；river 按 pinned source-only 1000，ocean/swamp 非 source 也 1000；vanilla 仅 LEVEL0/source 1000。六 spring 明确选择现代 source-style/pickup 一致方案：仅 LEVEL0/source Fluidometer 1000/0、Bucketometer 1/0、KiloBucketometer 0/0，非 source 全 0/0；不 drain/pickup/模拟 finite，不改 B01 任何 source block/provider/worldgen/save/pickup/FluidSpringBlockEntity 或 PR380。预留 **D169 — B04 owned spring-body sensor quantity mapping**：明确 pinned worldgen meta15=2000 到现代 source 1000 的有意 sensor 量值变化，旧 finite 部分量不恢复；D106 仅现 source-style 背景，不能冒称已批准此 sensor 值或完全 legacy parity。预留 **D170 — B04 complete container read-only availability sampling**：direct/Universal/INV-BOTH 的 pending-loot guard 在任何内容读取前；完整 54 槽配对双箱需真实已验证两半 loaded/live、均无 pending loot，否则整个读数 0/0，不能强载/展开 loot/退成 27 槽或读部分后伪装完整；正常玩家打开后及 partner 恢复后自然采样恢复。此 0/0 仍正常推进现容器采样/ring/max，保留 FULL 0/0→15 与平均残留，不套 D168 环境 skip；现 Weight 近半 27 槽语义保持。fresh main 08508a6d、PR380 b3858c36、PR378 c66b45e0 均最大 D166，任务分支最大 D168，现 CLAIMS 无 D169/D170 占用；仅在 CLAIMS 预留，最终任务分支发布前再核编号，不在 main 写 DECISIONS。三账本依既有 B04 唯一串行 EOF 协议追加，保留 PR380 所有历史与未合入独立追加、其他 owners 与 B00 聚合权限；fresh 7 code/test 路径与其他开放 PR 无交集。此前 direct fluid-block/Itemometer Dump/一般容器 loot 的排除仅由本 11 路径明确窗口接续，不重开原 delegation 七生产范围：resolver、MBE、Weight、公共 facade 不改，SensorRuntime 仅上述容器接线；无 B02/B03/B07/B08、portal 多跳、新热模型、注册/生成资源/provider 修改，BasicProcessing 继续 paused。验收须覆盖 11 身份 source/non-source 独立 oracle、实际五 sensor 与 direct/八 profile、Dump long/full count/稀疏与 gate 纯读、pending 单/双箱真实正常开箱、54/27 区别、source/relay/partner non-FULL 至少 45 自然观测不强载及独立 removed/new-instance 恢复、真实 mode/红石消费者，保留当前全门与逐 ID 回归，区分手动 tick、模拟玩家和自然 native 证据；本登记不预认任何新测试通过或阶段/B04 完成。源码须统筹 sole-writer 交接后应用验证，需扩大窗口先报告必要流；本次 main 仅 CLAIMS 协调，不写实现或 PR、不合并。 追加同一 B04 ACTIVE 包的既有电池盒/晶体充能器 buffer Progressmeter 整组消费窗口（2026-10-11 02:38 UTC+8，同一 owner GPTdot）：以前组已发布 PR381 head `c3fc3773f6a2c5b473172e7fb512710df126b3b1` / tree `98bbf8bf940661860881b4b353569f82cbf6fffb` 为基线，前组真实门868 discovered/864 PASS/4 actual required prerequisite FAIL、Java4033 PASS（1742 NeoForge fresh+2291 reused）、Python53 PASS；这些仅为比较基线，不是本组验证。项目统筹批准 B04 只读消费 B00 已恢复的现有 BatteryBoxBlockEntity.energyStored()/bufferMax() 合同；B03 仍 GATED，不新增认领、不改动力或持久化算法。精确 1 production+3 new tests+3 docs 共7路径：1. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`；2. `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04BatteryProgressMeasurementsTest.java`；3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BatteryProgressSensorGameTests.java`；4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BatteryProgressSensorLifecycleGameTests.java`；5. `docs/LEGACY_MAPPING.md`；6. `docs/PARITY_MATRIX.md`；7. `docs/reports/B04-BATTERY-PROGRESS-SENSORS-STAGE-2026-10-10.md`。唯一生产改动为 SensorProgressMeasurements 的 BatteryBoxBlockEntity leaf 与来源说明：四类40真实目录宿主的 value=实际 machine buffer energy，max=既有 input*320*inventorySize（4/16槽），raw long不缩放、不借 installed battery charge/totalEmittedUnits/packet budget/stopped伪造读数、不将瞬时overshoot夹至max。Universal30255/30755沿既有resolver透明读取；其余六档保原不委托，保原六面、有效身份/loaded/一跳和所有其他来源。BatteryBoxBlock/Entity、CoveredEnergyBlockEntity、LegacyVoltages、portable battery与energy/provider、SensorRuntime、SensorPostTickEvents、MachineBlock/Entity、ExtenderTargetResolver/Runtime、core、schema、注册/capability、资源/生成物、DECISIONS全部只读；不打开B02/B03/B07/B08、不新增gameplay差异。保持19/21身份、原Post/ring/latestmax及signed-int saturation，0/0 FULL仍15，不引入D168 skip。验收40精确目录独立oracle、pure repeated reads、真实EU/LU receive/emission及自然Post红石consumer、全八relay/六侧/rotation/no-chain、overshoot与高档long/pipeline saturation、non-FULL至少45自然观察不强载及独立physical save/unload/newBE重建，诚实区分手动fixture/自然tick/同JVM恢复和真实重启；保留相关B00电池及B04回归、当前完整native逐ID/test/build/Python门，四required失败保持真实。两账本仅具名EOF追加，沿既有B04唯一串行写者协议保留B01全部历史/未合入独立追加及B00聚合owner/totals；fresh PR375/378/379/380核四Java路径无交集，仅PR380两账本共享追加重叠。前组冻结已交接，CLAIMS先发布再应用本组源码；独立候选可并行准备，JVM按统筹时段串行。若确需provider或其他额外窗口先报告并协调。代码仍走PR381任务分支及独立复审，不合并、不称B04完成；本次main仅同一行协调追加。 追加同一 B04 ACTIVE 包的 catalog fluid-pipe 保留温度→Thermometer→控制/生命周期整组窗口（2026-10-11 04:02 UTC+8，同一 owner GPTdot）：280 个现有 FLUID_PIPE 目录身份尚无 retained-temperature provider，本组实现该真实提供方及既有消费者，不把 maximumTemperature 当当前温度，不新增包或解锁 B02/B03/B07/B08。以前一 battery 组最终发布且独立复审通过的 PR381 head 为串行整合基线；当前 frozen candidate tree `813de7c48f59f0297bb7d4acacdc181944bdf091` 及父任务报告的 Java4044 fresh/Python53、native882 discovered/878 PASS/4 actual required prerequisite FAIL、14 new PASS 仅为前组比较证据，不冒称本组已验收或前组已发布。精确 4 production+5 new tests+4 docs 共13路径：1. 新增 `core/src/main/java/org/gt6modern/core/transport/CatalogFluidPipeThermalState.java`；2. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`；3. `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`；4. `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorEnvironmentMeasurements.java`；5. 新增 `core/src/test/java/org/gt6modern/core/transport/CatalogFluidPipeThermalStateTest.java`；6. 新增 `neoforge/src/test/java/org/gt6modern/neoforge/transport/B04FluidPipeThermalRuntimeTest.java`；7. 新增 `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04FluidPipeTemperatureMeasurementsTest.java`；8. 新增 `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeThermalGameTests.java`；9. 新增 `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04FluidPipeThermalLifecycleGameTests.java`；10. `docs/LEGACY_MAPPING.md`；11. `docs/PARITY_MATRIX.md`；12. `docs/DECISIONS.md`；13. 新增 `docs/reports/B04-FLUID-PIPE-THERMAL-STAGE-2026-10-10.md`（交付跨日时使用实际日期）。core 仅纯 long 温度状态：初值293K，每次真实 provider epoch 首个正量通道覆盖旧值，后续正量通道取max，全空向biome ambient精确±1K且不越界；不引入泛化热框架。runtime 在既有 unavailable/client/duplicate-gameTime 守卫之后，每通道实际 cauldron/普通分配前顺序观察完整 FluidStack，GT 目录温度权威、非目录用平台 full-stack temperature API；读数、fill/drain/SIMULATE均不推进温度。BE 仅增加 optional fluid-pipe temperature reading；SensorEnvironmentMeasurements 保留 ToolSmeltery/ToolMold 优先级并在环境 fallback 前消费真实管温及目录独立最大值。当前温度依 pinned legacy 生命周期不保存，新 BE/runtime 293K，次个合法 flow tick 才从恢复槽读取；保留 schema1/2 流体/组件/masks/progress/last_flow_game_time，不用同实例 load 冒称物理重建。预留 **D171 — B04 catalog fluid-pipe retained-temperature timing and lifetime**：统筹明确批准以现有每gameTime一次真实 pipe flow phase 执行上述旧温度转移，既有 Thermometer normal-tick cadence 消费最新完成状态，不宣称全局 legacy PRE→sensor POST 等价；loaded但不tick保留旧温度，同saved gameTime reload不绕duplicate guard。fresh main `68decd4a` 的 DECISIONS 最大D166，B04 branch最大D170，B01 PR380 `ef2b3820` 最大D166，当前CLAIMS无D171；发布前复核编号，只在main CLAIMS预留，DECISIONS随后在任务分支已批准窗口EOF新增。D167 unsupported medium/gas/acid/plasma/magic rejection原样保留，不新增hazard/leakage/meltdown、不改ratings或接受集合。SensorRuntime/Post/State/Mode、MachineBlock/Entity、ExtenderTargetResolver/Runtime、ComponentFluidPipeTank、native接受/运输算法、Brass/Bronze、工具热源/环境helper、catalog/注册/capability、schema、资源/生成器及其他owners全部只读。透明Universal30255/30755仍既有一跳/六面/rotation；其他六档保既有self/environment fallback，不强改0/0，D168 unavailable skip/ring retention不变。验收覆盖全部280定义及1/4/9通道、hot→cold→empty/排空tick保留/biome回温/纯读与同时间守卫、实际普通容器及cauldron运输、真实Thermometer/provider优先/平均与latest max/模式输出、实际玩家覆板路径下温度→红石controller/shutter→真实stop/resume、source/relay non-FULL至少45自然观察不强载和独立physical save/unload/newBE重建；区分controlled采样层与整MBE、同JVM恢复与跨进程重启，不用定义枚举替代全身份原生获取。保全部旧断言，沿统筹正式capture做focused/new native/full native逐ID比较、全test/build/Python53及protected-source/resource drift；四required FAIL仍报告实际，不设count allowlist。三账本仅具名EOF追加，由B04唯一串行写者保留B01全部历史/独立追加及B00聚合owner/totals。现battery源码保持freeze；独立候选可准备，实际整合需battery新head+Codex clear+统筹写权交接，JVM须统筹时段。语义源码/测试/helper全部经用户已授权Viito CodeBuddy-CN/deepseek-v4.1-flash生成，精确请求/完整原始结果保存、排除密钥；必要额外路径先报告。仍只向现PR381任务分支交付并独立复审，不合并、不称B04完成；本次main仅同一行协调追加。 追加同一 B04 ACTIVE 包的真实跨世界 portal 资源→红石控制→断连/卸载/替换恢复整组窗口（2026-10-11 05:22 UTC，同一 owner GPTdot）：独立基于 fresh main `c59939ea8cd71eb0cf3ad5f7eec3232df42ef7ef`，任务分支 `agent/dot/b04-portal-cross-world-lifecycle`；既有 thermal PR382 head `f40c4e5457e28caf70642c5ce9cbaa85ef0de8fe` 已冻结并独立复审，无代码依赖，不合并、不新增包或解锁 B02/B03/B07/B08。精确 4 production + 2 existing unit tests + 2 new native holders + 1 existing native fixture + 3 docs 共12路径：1. `core/src/main/java/org/gt6modern/core/machine/portal/PortalRedstoneRelay.java`；2. `neoforge/src/main/java/org/gt6modern/neoforge/machine/PortalRuntime.java`；3. `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`；4. 新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/PortalRelayAccess.java`；5. `core/src/test/java/org/gt6modern/core/machine/portal/PortalRedstoneRelayTest.java`；6. `neoforge/src/test/java/org/gt6modern/neoforge/machine/PortalLifecycleTest.java`；7. 新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PortalCrossWorldGameTests.java`；8. 新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04PortalLifecycleGameTests.java`；9. `neoforge/src/main/java/org/gt6modern/neoforge/machine/PortalCoverGameTests.java`；10. `docs/LEGACY_MAPPING.md`；11. `docs/PARITY_MATRIX.md`；12. 新增 `docs/reports/B04-PORTAL-CROSS-WORLD-STAGE-2026-10-11.md`（交付跨日改实际日期）。本明确窗口正式接续前 thermal 对 MachineBlockEntity 的只读限制，由同一 B04 sole writer 串行掌握；仅 portal facade 字段/构造与 rawItemHandler/rawFluidHandler/nativeEnergyHandler 的 portal 分支，以及必要的 portal 既有 tick/生命周期 capability 可用性通知。普通机器/加工/multiblock、sensor cadence/Post/notifier、运输、覆板算法、注册不改。core 只加 disconnect 覆盖 pending redstone/comparator 为零操作，保 partner current 等 receiver 自身下次 commit、普通 stage max-latch 和无 fresh sample 20 次保持/第21次清零；Runtime unregister 调用并提供最小只读注册节点身份校验，保现 public relay 坐标合同。portal 专属动态三媒体分面视图每操作解析当前宿主和有向 pair，核本端/对端 live registered BE 身份及 loaded/live endpoint，保六面/cover、完整 components、SIMULATE/native packet 合同与无缓冲守恒；用 getChunkNow 和已知 state/BE capability overload，不强载。不要求对称配对，不改有向最近目标算法/距离/19目录身份，不新增 scheduler、sensor 透明委托、多跳或通用 relay 框架。PortalRedstoneChannels、MachineBlock、Gt6MachineCapabilities、SensorRuntime、ExtenderRuntime/Resolver、build/AT、资源/语言、DECISIONS 全只读；若 null-cache 恢复、相邻 chunk 全 BE no-load 或新 gameplay 决定确需扩窗先报告协调。PortalCoverGameTests 仅补真实目标 portal 宿主/cleanup，原所有过滤/drain/错误流体/真实 MixingBowl/模拟/守恒断言保留，旧同维度显式登记不得算新跨世界证据。先以 Overworld/Nether 实体 portal、玩家 diamond 激活、自然配对和自然 receiver tick 复现 pending15 断连无法覆盖及合法本地 BlockCapabilityCache 持远端裸 handler 在远端 portal 消失但箱子仍 live 时继续转移两个预期失败，再窄修。验收真实三媒体六面/组件/模拟/守恒/cover、现 main mass-storage Progressmeter→portal→1025/controller/shutter→真实容器两轮自然 stop/resume、有向第三portal/异channel/距离、source/partner 不可用45自然gameTime无强载、端点查询层隔离证据、真实 save/unload/oldBE removed/newLevelChunk/newBE 重建与旧视图失效/新视图恢复；诚实区分受控 seam、自然 tick、同 JVM 恢复和独立重启。全 targeted/native逐ID/test/build/Python53及protected/resource drift，独立 main 比较基线882 discovered/878 PASS/4 actual required prerequisite FAIL，保每次真实失败，不设计数白名单。两账本具名 EOF 追加，仅本 owner 串行写并保 B01/thermal 历史及未合入追加、B00 聚合权限/totals；fresh 全open PR仅380/382，代码测试窗口均无交集，仅两账本重叠。语义代码/测试/helper全部由已授权 api.viito.cc 的 CodeBuddy-CN/deepseek-v4.1-flash 生成，完整保存请求/原始结果/失败与usage并排除密钥。CLAIMS先发布读回再写代码，JVM由统筹串行GO，必要checkpoint官方readback；代码只走新任务分支/草稿PR/独立复审，不合并、不宣称整个B04完成。所有历史owner/状态与其他窗口原样保留；本次main仅同一B04行协调追加。 追加同一 B04 ACTIVE 包的 Storage Inserter32751 真实玩家批存→现有 MassStorage 完整阶段（2026-10-11 10:58 UTC，同一 owner GPTdot）：独立基于已合 #380/#382/#384 的 fresh main `1ed6503b7919b81725c91d385fb2f9f4db562ac5`、tree `7e8646d53c241963a5b425738c5442941b40e0da`，任务分支 `agent/dot/b04-storage-inserter`；不新领包、不解锁 B02/B03/B07/B08。精确16路径：新增 `core/src/main/java/org/gt6modern/core/machine/storage/StorageInserterScan.java`、`core/src/test/java/org/gt6modern/core/machine/storage/StorageInserterScanTest.java`；新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/StorageInserterInteractions.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/StorageInserterInteractionsTest.java`；既有 `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`；新增 `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04StorageInserterGameTests.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04StorageInserterLifecycleGameTests.java`；新增 `neoforge/src/main/java/org/gt6modern/neoforge/data/StorageInserterCraftingRecipeProvider.java`、`neoforge/src/test/java/org/gt6modern/neoforge/data/StorageInserterCraftingRecipeProviderTest.java`；既有 `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java` 仅在现 FluidPipeBundle provider 后增加本包 provider，保已合 B01 注册；正式生成新增 `neoforge/src/generated/resources/data/gt6modern/recipe/b04/storage_inserter.json`；`docs/LEGACY_MAPPING.md`、`docs/PARITY_MATRIX.md`、`docs/DECISIONS.md` 仅本阶段具名 EOF 追加；新增 `docs/reports/B04-STORAGE-INSERTER-STAGE-2026-10-11.md`（交付跨日采用实际日期）。本明确窗口由同一 B04 sole writer 串行接续已合 portal 的 MachineBlockEntity 窄窗，仅32751安装资格与远程MassStorage目标权限，不加持久字段/runtime、改portal或通用覆板系统；MachineBlock仅两玩家点击入口的32751分派，已有cover保原配置/拆除优先，无cover时允许手持cover物品正常批存。纯core仅源有界scan次序，不建通用扫描框架。固定legacy3703源码47–104：点击面相邻起点、最多7次下探、四向0..49列与柱内1..7、朝向走廊、已有filter先/空仓后（保重复遇见和零数量保留filter）；非空主手仅主手，空主手仅9..35，不扫hotbar/armor/offhand；源nonautoinsert与空仓native-max1规则。现代箭/火把同族适配在决定中明确，禁止泛化所有tool/projectile。保source普通ServerPlayer资格并拒绝FakePlayer；客户端不改数量，真实gameMode入口和两普通玩家串行操作不冒充TCP多人。源玩家距离与权限、target同服/loaded/currentBE/removed/removal/sealed及现有cover front过滤/快门均核验；目标远程许可不错误加8格距离，源两族不存在stopped状态不得虚构。明确现代差异：legacy direct insertItems绕目标cover，现代遵守既有itemHandler(front)许可；32751拒绝新装cover，旧存档cover保留并可原工具手动拆除，不静默删除、不宣称自动迁移退还。复用现有MassStorage组件/材料分数/部分容量/overflow/守恒及保存，无新算法替代。source153真实PhP/SDE/PwP：四ANY.Steel四重管+三ANY宝石+hardhammer/wrench；现Steel26142→26145与真实Welder handler326/selector3/LU16/576ticks链、已合canonical gem provider复用，不降廉价替代、不接管B02工具制造或B01自然获取。验收普通玩家/过滤优先/扫描/权限/真实原料加工与CraftingMenu/工具磨损、组件换算/overflow/重复操作、45自然tick不可用不强载、物理save/unload/newLevelChunk/newBE；跨JVM和TCP多人未运行则实报。先对未改生产的已合main跑真实组合native基线，不把旧882当组合证据，再focused/fullJava test/build/Python53/正式native逐ID比较与datagen双轮及protected资源drift；保所有FAIL/INVALID及原四前置红，无allowlist和缩短周期/降低断言。用户2026-10-11最新明确要求后续直接实现，停止Viito/CodeBuddy调用，保此前请求/取消记录。三账本保全部B01/thermal/portal/其他owner历史和聚合完成边界；当前仅open383，与本阶段只有DECISIONS具名EOF潜在交集，不写其B10资产provider或任何模型/纹理。所有额外路径须先统筹扩窗；CLAIMS main仅同一行CAS追加并读回，生产走任务分支/草稿PR/独立审核，发布仍待统筹最终GO，不合并新PR、不称B04整包完成。 追加同一 B04 ACTIVE 包的四种 Filter 30256–30259 普通物品/流体运输完整阶段（2026-10-11 14:04 UTC，同一 owner GPTdot）：独立基于 fresh main `8d576c549a5d5a810a10be913c35461156d70898`、tree `e7c5de898d64a51d55bbd78fae12a3677203202f`，任务分支 `agent/b04-filter-blocks-20261011`；不 stack 未合的 PR385，也不覆盖其 16 路径增加，不新增包或解锁 B02/B03/B07/B08。现 open PR 仅 #383 B10 与 #385 Inserter；前者 model provider/generated boiler batch 全只读，后者 head `790c07e4d40ee8ebaf65740383d970d1b2d7a6cb` 冻结且独立复审，无合并授权。精确 65 分支路径窗口：core `machine/filter/{FilterProfile,FilterState}.java` 及对应两 Test；neoforge `machine/{FilterRuntime,FilterItemIdentities,FilterPrefixResolver,FilterStateCodec,FilterPortable,FilterInteractions,FilterMenu}.java` 及对应七 Test；新增 `machine/FilterModelData.java`、`client/{FilterModels,FilterScreen}.java`、`client/{FilterModelsTest,FilterScreenResourcesTest}.java`；新增 `data/FilterBlockCraftingRecipeProvider.java` 及其 Test、`machine/tool/B04BendingCylinderCraftingTest.java`；新增 `machine/B04Filter{GameTests,MenuGameTests,LifecycleGameTests,AcquisitionGameTests,TestSupport}.java`。共享既有 9 文件只在具名窄窗：`MachineBlock.java` Filter-only placement/drop/两个点击入口；`MachineBlockEntity.java` Filter field/construction/accessor、item/fluid raw dispatch、ITEM/FLUID attachment eligibility、versioned save/load/update 及 Filter ModelData；`MachineBlockItem.java` Filter portable preflight/tool/config tooltip；`Gt6MachineCapabilities.java` STORAGE_ITEM 正确媒体 Filter predicate 和新窄 fluid registration；`Gt6Menus.java` 两 ghost menu 注册；`Gt6Client.java` 两 screen 和 BAKED_MODEL_INSTALLERS 中 exact4ID wrapper 注册；`StarterTranslations.java` 具名 Filter 双语言消息；`Gt6DataGenerators.java` 单独 Filter provider 注册，保已合 B01、不引入385 provider；`machine/tool/ToolCraftingStateAdapter.java` 仅 `bending_cylinder`→`craftingToolBendingCylinder`、crafting 100 wear、破损 1–25 主材料 scrap。三账本 `docs/{LEGACY_MAPPING,PARITY_MATRIX,DECISIONS}.md`、`docs/topics/ASSET_PROVENANCE.md` 仅本组具名 EOF，新增 `docs/reports/B04-FILTER-BLOCKS-STAGE-2026-10-11.md`（跨日用真实日期）。正式生成新增 `data/gt6modern/recipe/b04/filter_blocks/{items,fluids,items_fluids,prefix,reset_items,reset_fluids,reset_items_fluids,reset_prefix,blank_cover,item_filter_cover,fluid_filter_cover,reset_item_filter_cover,reset_fluid_filter_cover,electrum_medium_item_pipe,galvanized_medium_fluid_pipe}.json` 共15；语言仅 `assets/gt6modern/lang/{en_us,zh_cn,coverage/zh_cn}.json`。GUI 唯二导入 `assets/gt6modern/textures/gui/machines/{filter,filter_prefix}.png`，逐字节 pinned legacy Filter.png/FilterPrefix.png、CC0/无logo溯源。生产 Java 完整前缀为 core 或 neoforge 的 `src/main/java/org/gt6modern/{core,neoforge}/`，Test 在对应 `src/test/java`；GUI 为 neoforge/src/main/resources，生成物为 neoforge/src/generated/resources。预留 **D172 — B04 Filter legacy carrier, metadata/component and prefix-provider translation**，fresh main 最大 D171，当前无 D172；不重复 B10 旧 D167。四档精确 STORAGE_ITEM profile：30256 items、30257 fluids、30258 both、30259 prefix items 且 fluid 自身放行；54 ghost 或1 prefix 代表格，服务器 cursor/shift copy 不消费，空左清/右转流体或 exact→relaxed→wildcard，空 whitelist 拒绝/blacklist 放行，prefix unset 即使 inverted 仍拒 items。core 仅语义 profile/state/predicate；平台保真实 ItemStack/fluid 组件、菜单、工具、capability 与保存。源 item carrier+metadata 与 optional NBT 明确分层：material_id/selector/bumble species+scan/普通 damage 保留第一次放宽，GT TOOL_STATE 属 optional；wildcard 只跨已证旧 carrier，Standalone legacyIdentity 和实际 MachineBlockItem/CatalogTransportBlockItem 的 gt.multitileentity 来源为权威，未知/模板多代表映射明确 bounded pending。Prefix 直接选择可含 UNIFICATABLE，只有 fallback 排它与 NO_PREFIX_FILTERING；全 generic forms 直接 catalog，starter/tag/vanilla 与 native pipe medium/restrictive 只用已证 provider，不宣称通用外模 OreDict。流体容器只读 count1 副本；material fallback 源 ambient293K/实际相态，禁止见 molten 名就把固体转流体；TANK-only shift 无 material fallback，右键只 IS_CONTAINER 且非 IS_CRATE。路由 access==front→second 并绕自身过滤，其余含 null→front 过滤，endpoint face 为 outbound.opposite；主/第二可相同、非对面、垂直；工具真实 wrench/monkeywrench/screwdriver/soft hammer/magnifier 用既有 action/wear/权限。稳定 facade 每操作核 loaded/current host+endpoint，保完整组件、simulate/部分接受/守恒、typed 与 amount drain 先模拟再限定执行、旧 facade 动态 cover；ExtenderTargetResolver/Runtime 不改，保 no-chain/self delegation 与全部 sensor/cover 旧断言，不加 stop/control relay 或 B07 scheduler。世界 versioned state 保配置/反转/双向；drop 只保配置/反转、放置按源码 inverse 与 pitch±65 重算 facings；portable 以 machine-id bound CUSTOM_DATA staged validation，6个 reset recipe 真清状态，不掉 ghost 或邻库。视觉只 exact4ID 世界 BakedModel wrapper，复用原 colored/overlay in/out/side 素材，front 优先、second 次之，36对方向 bounded cache 在资源 reload 重建；通过 ModelData 直接世界轴不叠水平 blockstate 旋转，旧 blockstate schema/item model/B10 generator/静态模型不改。手工视觉用户豁免，自动面级/资源/注册测试仍必做，不冒充截图通过。source 配方沿1963–1967原pattern/普通或robust镀锌壳，canonical covers1000/1023/1024，以及 actual electrum item pipe25102/galvanized fluid pipe26262；管 `PPP/wzh` 真 curved plates，不用 generic pipe 或廉价替代。最小工具 z bridge 源 GT_Tool_BendingCylinder43–45、Loader_Tools145(6U)、ToolStats178–187；不扩其他工具/制造/serializer。原生真实 LaserWelder20333→steel normal/robust casings、Bath22002 molten_zinc coating（128/224mB、1152/2016ticks，curved plate16mB144ticks）→ survival CraftingMenu covers/pipes/四Filter→放置配置→真实 chest/drum/pipe transport；不缩周期，起始材料/能源/工具明确 supplied，不称 B02 自然工具制造或新世界全获取已完。验收 focused/core/platform、全部媒体/六面/null/rotation/ghost 权限 stale/wrong/distant/双人同步、45自然tick不可用无强载、physical save/unload/newchunk/newBE、hold facade/端点replacement、drop/place/reset。TCP多人/断连和独立进程restart需单独真实证据，不以同进程 ServerPlayer 或 BE重建替代。单heavyJVM由统筹授权当前owner串行，先有限 main 既有 extender/sensor/cover/lifecycle 基线，再候选 targeted/full fresh test/build/Python53、double datagen第二轮零漂移与原1800capture/default60watchdog正式full；保原所有 FAIL/INVALID。main929旧baseline INVALID 无有效 compare，不复用882/385950当main、不把缺失比较当0回归；未有有效全比较则明确 BLOCKED。现冻结source/legacy/旧失败raw/完整归档不改，根已仅授权清理两个已持久可重建旧展开目录；新stage先小官方 checkpoint 含可恢复main/协调/cleanup，再历史递增保留，旧完整身份不以partial覆盖。用户已改GPT直接实现，禁Viito/CodeBuddy/api.viito.cc。额外路径先统筹扩窗，CLAIMS此同一行CAS读回后才写生产；代码仅新任务分支/草稿PR/@Codex独立审核，不合并、不称B04整包完成。 另登记2026-10-12 Filter 阶段正式 build 实证触发的必要 generated accounting 窄窗（本阶段65→68路径）：`migration/generated/community-translation-reconciliation.json` 仅随本组35个新语言键将 canonicalZhValuesAvailable 15208→15243；`migration/generated/localization-qa.json` 仅同步 en_us/zh_cn keyCount、canonicalKeyCount 及 en_ud canonicalKeyCount，保留 en_ud 实际3键和所有 issue/complete 状态；`migration/generated/reviewed-content-manifest.json` 仅上述当前输出的 payloadDigest。必须用既有 :migration-tools:generateReviewedContent 官方生成；独立只读投影1090输出已证只有这3路径变化，不改生成器、历史批次/配方/全局完成状态或 B01 窗口。4208个 fresh Java XML 已通过；原1800秒 Java 观察超时和后续 verifyReviewedContent stale 失败原样保留，修账后 build 续跑只做未完成任务，不重做已完成 tests。 另登记2026-10-12 Filter 阶段 T113 UI inventory 必要窄窗（68→70路径）：`neoforge/build.gradle` 仅 `verifyMachineUiExtractionGate` 在现有排序清单登记第五个 FilterScreen，保留原四 Screen 的绑定断言，并新增 FilterScreen 与 FILTER/FILTER_PREFIX 两个真实菜单的绑定约束及五屏日志；不关闭门禁、不改 test/watchdog/timeout 或构建依赖。`docs/topics/UI_COMPONENT_AUDIT.md` 仅新增 Filter ghost/prefix 槽、流体样本图标及规则/方向提示的比较结论，当前清单四→五；保留 B00 历史四屏结论。Filter 不含进度/真实tank/能量控件，和原四屏仍无第二个相同 GT6 widget 合同，故不抽共享 UI 框架；现有 D172/本阶段报告自段记复核结论，不扩 ARCHITECTURE。原 build 在旧四屏门失败的 raw 保留，4208fresh XML不重跑，继续正常 build 验收。 追加同一 B04 ACTIVE 包的 Long Distance Item Pipeline 10060 完整自有阶段（2026-10-11 19:50 UTC，同一 owner GPTdot）：显式 stack 已冻结并经 Codex 精确 head 复审的 PR386，base branch `agent/b04-filter-blocks-20261011`，parent `933d89d86dd5c9743371e533fddc960110ba0780`，tree `d14c268a22b945a58e2fa08258bde2ebed958a90`，任务分支 `agent/b04-item-pipeline-20261011`；不继承 PR385、不静默换底、不复制386已拥有的25102配方和 bending-cylinder bridge，不新增包或解锁其他包。精确49路径窗口：`core/src/main/java/org/gt6modern/core/machine/LongDistanceFluidPipelineNetwork.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/LongDistanceFluidPipelines.java`, `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java`, `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6BlockEntities.java`, `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java`, `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`, `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`, `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterBlockStateProvider.java`, `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`, `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`, `core/src/main/java/org/gt6modern/core/machine/LongDistancePipelineNetwork.java`, `core/src/test/java/org/gt6modern/core/machine/LongDistancePipelineNetworkTest.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/LongDistancePipelines.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/LongDistanceItemPipelines.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/LongDistanceItemPipelineBlock.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/LongDistanceItemPipelineBlockEntity.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/LongDistanceItemPipelineSegmentBlock.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/LongDistanceItemPipelineBlockItem.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/ItemPipelineState.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/ItemPipelineToolInteraction.java`, `neoforge/src/test/java/org/gt6modern/neoforge/machine/LongDistanceItemPipelinesTest.java`, `neoforge/src/test/java/org/gt6modern/neoforge/machine/LongDistanceItemPipelineBlockEntityTest.java`, `neoforge/src/test/java/org/gt6modern/neoforge/machine/ItemPipelineStateTest.java`, `neoforge/src/test/java/org/gt6modern/neoforge/machine/ItemPipelineToolInteractionTest.java`, `neoforge/src/test/java/org/gt6modern/neoforge/machine/LongDistanceItemSegmentPhysicalTest.java`, `neoforge/src/test/java/org/gt6modern/neoforge/data/ItemPipelineEndpointAssetsTest.java`, `neoforge/src/test/java/org/gt6modern/neoforge/client/ItemPipelineEndpointColorTest.java`, `neoforge/src/test/java/org/gt6modern/neoforge/registration/ItemPipelineRegistrationTest.java`, `neoforge/src/main/java/org/gt6modern/neoforge/data/ItemPipelineCraftingRecipeProvider.java`, `neoforge/src/test/java/org/gt6modern/neoforge/data/ItemPipelineCraftingRecipeProviderTest.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelineGameTests.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelineCoverGameTests.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelineLifecycleGameTests.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelinePhysicalUnloadGameTests.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelineToolGameTests.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelineAcquisitionGameTests.java`, `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelineTestSupport.java`, `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_pipeline/platinum_medium_item_pipe.json`, `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_pipeline/segment.json`, `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_pipeline/endpoint.json`, `neoforge/src/generated/resources/assets/gt6modern/models/block/longdistpipe_01.json`, `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/10060.json`, `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`, `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`, `docs/LEGACY_MAPPING.md`, `docs/PARITY_MATRIX.md`, `docs/DECISIONS.md`, `docs/reports/B04-LONG-DISTANCE-ITEM-PIPELINE-STAGE-2026-10-11.md`. 其中 MachineBlockAssetsProvider 与 B10 的共享窗口仅 10060 的 item endpoint 底层 tint 分支，保留 PR383 大锅炉全部代码和生成资源，不占有全文件；其余注册/client/datagen入口仅此阶段具名分派，保留386和既有 owner 修改。唯一 item/meta0 段升级现有 `longdistpipe_01`；四个 fluid 段ID/温限/钨色/原 `pipeline_fluid` namespace 不变。仅在本域抽取一次两介质 core graph 和 loaded lifecycle，原fluid API薄委托，禁止复制graph或通用transport重构。10060专用六向block/BE，复用六面covers、1005控制和现有policy；source后接段、receiver前接段/后接真实sided库存，receiver自身stop/cover不增加入向第二门。无最短距离、本地库存、active tick搬运、GUI或extract；source stop保claim，receiver已缓存outbound可复用；query/simulate可建立唯一claim但不改物品。每操作重取current loaded能力，读/insert stack copy、exact remainder、heldfacade失效恢复；world版本化stop/hint/covers，hint仅提示/重建claim、不worldticket；item仅携带covers，不存stop/route/远端内容。旧generic10060的family BE ID在Gt6BlockEntities.machineFactory窄分派，专用codec仅接受匹配id/schema的旧cover envelope并实际loadStatic验证，不改全部MachineBlockEntity。三新source配方为25202 `PPP/wzh`、item段 `SPS/PwP/SPS`、endpoint `ZPZ/PMP/ZPZ`；复用真实Platinum casing/curvedplate消费者和38625102，不用错误generic pipe或廉价替代。材料/能源/工具起始输入明确供应，不宣称矿源到全工具生存链完成。所有差异在新D173与阶段报告自段记录：source扫描可加载而现代loaded-only/physical-middle-unload拒绝、确定遍历、modern持久化。先root批准精确可恢复副本清理与新独立恢复，第一可恢复checkpoint早于长跑；保所有冻结源/真实legacyGit/旧失败raw/档案。唯一heavyJVM由root串行授予本stage，先未改stack fresh原15corefluid及cover/recipe/resource、真实受影响fluid native基线，再新专项/full fresh test build（外层3600秒观察）/Python/官方双datagen与JAR；正式full仅原1800秒capture/default60秒watchdog一次，targeted180秒仅启动观察，不变case工艺和timeout。旧954/929 INVALID不继承pass，缺完整baseline则compare BLOCKED、不说0回归；TCP客户端和独立进程restart需真实证据，未跑则保开放门，不把同进程Player/BE重建替代。四个可能的生成accounting输出不在此49路径授权内，必须先正式投影确认delta再扩窗；不手改digest。用户后续代码明确由GPT直接实现，禁Viito/CodeBuddy。新stage checkpoint同identity替换须保全部历史payload，依赖不同current稳定identity合法。代码只走任务分支/草稿PR和独立@Codex审核；不合并、不称B04整包完成。386经用户授权合并后由root按真实祖先关系retarget和复验。 Gt6Client 的本窗仅10060 block/item材质tint及新BE覆板renderer；PR383作者提出的17201–17205五ID材质tint潜在窗口独立保留，本阶段不改该五ID注册，不代表代其批准。 另登记本stage49→50路径必要诊断适配：`neoforge/src/main/java/org/gt6modern/neoforge/gametest/FluidPipelinePhysicalUnloadGameTests.java`仅将历史私有反射诊断定位从原fluid类转至本次真实shared helper/core字段；保留全部物理卸载/新chunk新BE/stop/无强载/守恒/恢复断言及600tick和行为，反射失败仍失败。不为测试在生产薄adapter保留无用兼容字段。原样933d基线先跑，修改只随候选sharedgraph集成。 另登记本阶段原生自然制造实证触发的必要共享窄窗（50→52路径，2026-10-11 20:55 UTC）：`core/src/main/java/org/gt6modern/core/machine/BasicProcessingConfig.java` 仅在既有目录配方图归一化分支补 `rollbender`→`roll_bender`；`core/src/test/java/org/gt6modern/core/machine/BasicProcessingConfigTest.java` 仅追加真实 RollBender 20121–20124（含20123）到已注册源弯板配方图、RU能源/窗口/并行合同的回归，保留所有既有映射断言。实际 catalog 四行均为 recipe_map/rollbender，而 MetalWorkingRuleDefinitions 将源 Handlers298/303 配方注册为 roll_bender，当前公开 itemHandler 准入拒绝正确 Pt plate；无已存在别名可复用。只修此真实获取链阻塞，不顺带补其他别名、不改 recipe、材料、数量、工艺时长或原6000tick验收；继续原真实 capability 输入、自然加工与生存合成，禁止注入输出绕过。D173和本阶段报告记录首轮48/51及真实失败依据，首轮raw保留，修复结果分开记。 另登记本阶段完整4261项fresh Java实证触发的第53路径（2026-10-11 21:54 UTC）：`neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`仅更新10060合法专用注册/stack16造成的两项历史宽泛夹具断言。三Chest的精确类、54槽、stack64、保存/掉落/权限断言全保留；空非Chest负例固定实际目录 `gt6modern:machine/storage_item/2000179`（legacyId2000、MultiTileEntitySafeMechanical），显式核family/class及generic MachineBlock，不再取顺序first、不按instanceof宽泛筛除。10060独立断言专用block/BE、非Chest/Container/MenuProvider、未连接零槽插入退回/抽取空与stack16；其余非Chest仍逐项stack64。生产不改。首轮只有这2项FAIL，其他4259项通过，raw/XML及正常exit1保留；同一候选test/build续跑保留未变模块当轮fresh证据，修复结果另存，不冒充首轮全绿。；2026-10-12新增独立完整阶段：`agent/b04-ender-garbage-bin-20261012` / main `fe9eccced89a2f9b3c6e9aa94e74335c7d676ab7`，32709 Ender Garbage Bin九槽GUI/红石/自然周期/真实配方→save-owned item及fluid池→32710 Dump真实库存/流体消费者，top funnel、tap/nozzle、版本保存/双进程重启。与未合#385/#386/#397独立，不继承或覆盖其代码；具体47路径见本文件“B04 Ender Garbage Bin32709阶段精确窗口”。CatalogMaterialBindings仅源1289的EnderEye/gem→vanilla Eye及测试；MachineBlockAssetsProvider仅32709形状；Gt6Client仅Bin Screen/32709必要tint，保留B10 17201–17205。GPT直接实现，不调用外部模型。聚合会计/UI账本若产生新变化须追加明确窄窗；本stage后续已批准的T113第五screen精确审计见本文件末尾。 另登记2026-10-12 Universal Extender/Bridge30255/30755红石与比较器完整运行阶段，仍同B04 owner GPTdot、GPT直接实现（不用CodeBuddy/Viito）；具名独立分支 `agent/dot/b04-universal-extender-signals`，起点已合#386/#397的main `1a9618837c6c3c1843e0b54f43a53cc7156365f6`，#385/#398合并后精确增量重基保留其全部成果。本阶段独占17实现/测试/文档路径：`core/src/main/java/org/gt6modern/core/machine/ExtenderRedstoneState.java`、`core/src/test/java/org/gt6modern/core/machine/ExtenderRedstoneStateTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/ExtenderRuntime.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/ExtenderSignalAccess.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`、`neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`、`neoforge/src/main/java/org/gt6modern/neoforge/mixin/ComparatorExtenderSignalMixin.java`、`neoforge/src/main/resources/gt6modern.extender-signals.mixins.json`、`neoforge/src/main/templates/META-INF/neoforge.mods.toml`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ExtenderSignalContractTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ExtenderSignalGameTests.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ExtenderSignalLifecycleGameTests.java`、`docs/LEGACY_MAPPING.md`、`docs/DECISIONS.md`、`docs/PARITY_MATRIX.md`、`docs/reports/B04-UNIVERSAL-EXTENDER-SIGNALS-2026-10-12.md`；另main仅本 `docs/COORDINATION/CLAIMS.md` 协调文档（用户已明确允许），总18路径。core仅三 transient signal采样纯规则；ExtenderRuntime仅本族30255 tick缓存front/other-five/analog和30755按query实时取源；MachineBlock仅本族weak/strong/analog入口，MBE仅本族loaded-only cover输入及signal tick；SideAttachmentInteractions仅本族base-aware zero-inclusive emitter/progress输出包装，不改变其他族cover路径。新独立ComparatorBlock mixin只redirect当前MC1.21.1 getInputSignal的两个analog调用（直连与隔一solid/itemframe分支），require2/allow2，唯两universal profile传真实消费物理面，非本族严格原调用；新json与mods模板仅本配置注册，既有crafting mixin不变。weak query与comparator physical-face遵循源不同合同各只转换一次，普通strong0，cover可覆盖0，实际重入环cut0但不一刀切拒合法relay链；schema1/facing、八族item/fluid和sensor原样。Bridge无方向外部analog明确0并记有意限制，不静默max；vanilla与GT有向消费者保真。上述三聚合docs仅追加本阶段来源/差异/证据，不改全局完成状态。不得写ExtenderTargetResolver/CatalogTransportBE/通用注册资产或配方provider；复用已合Pt25202，gt:circuit3现代canonical尚未核实，明确获取阻塞不造廉价占位或声称生存闭环。候选先隔离，恢复源码后按preimage精确hunk整合，单JVM/验收另由统筹授权；六向API/四向真实vanilla direct+solid、强0、cover0、fallback、链环、卸载重载/当前宿主以及既有回归为本阶段验收。与已授权四PR合并并行，不合本新PR，不宣称全B04完成。 另在Universal30255/30755阶段精确追加6路径：`neoforge/src/main/java/org/gt6modern/neoforge/data/UniversalExtenderCraftingRecipeProvider.java`、`neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`（仅注册该provider）、`neoforge/src/test/java/org/gt6modern/neoforge/data/UniversalExtenderCraftingRecipeProviderTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04UniversalExtenderCraftingGameTests.java`，及官方生成 `neoforge/src/generated/resources/data/gt6modern/recipe/b04/universal_extender.json` / `universal_bridge.json`，实现/测试/docs共23路径加CLAIMS共24。已核既有form-item-block目录sourceEntryKey对应MultiItemTechnological.java702的30303/Circuit_Advanced/OD_CIRCUITS[3]，唯一既有注册物 `gt6modern:standalone_multi_item_technological_30303`（Gt6Items.java300–310完整standalone注册），不再称该身份缺失；该catalog仍DEFERRED_RECIPE，只证明所供原料的合法使用，不声称上游电路制造闭合。源Loader1960/1975的9格pattern、SS casing_machine_quadruple/spring/gear_gt/rotor与原数量完整保留，OP.pipeMedium依法分别复用SS真实FLUID_PIPE26162和Pt真实ITEM_PIPE25202，无新alias/form/替代品、无复制管配方。新增两正式source_crafting配方及真实CraftingMenu→placement→signal消费者验证；Gt6DataGenerators保B01/B04全部provider与#398新入口，其他旧资源/派生会计未获本窗改权。如正式generator出现必要新增派生差异，先报精确来源再协调。当前已合#385的main65cacbc为最新恢复底，#398合后统一精确hunk整合。 另登记已合 #386 的晚到审查独立后续：`agent/dot/b04-filter-review-followup-20261012`，核实时 main `bf420c4d77a26113a38754fa6e5c223d887ec98c`，最终发布基于 #398 合后最新 main，不混入 #398 或 Universal signals 分支。精确22路径：`neoforge/src/main/java/org/gt6modern/neoforge/data/FilterBlockCraftingRecipeProvider.java`、`neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`、`neoforge/src/main/java/org/gt6modern/neoforge/client/FilterScreen.java`、`neoforge/src/test/java/org/gt6modern/neoforge/data/FilterBlockCraftingRecipeProviderTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/client/FilterScreenResourcesTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/FilterRuntimeTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04FilterGameTests.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04FilterAcquisitionGameTests.java`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/items.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/fluids.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/items_fluids.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/prefix.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/reset_item_filter_cover.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/reset_fluid_filter_cover.json`、`neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`、`neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`、`migration/generated/community-translation-reconciliation.json`、`migration/generated/localization-qa.json`、`migration/generated/reviewed-content-manifest.json`、`docs/DECISIONS.md`、`docs/PARITY_MATRIX.md`、`docs/reports/B04-FILTER-REVIEW-FOLLOWUP-2026-10-12.md`；另 main 仅本 CLAIMS 文档，共23路径。生产只改两 cover alias 的局部 ingredient alternatives（四 Filter 加两 reset 共六 recipe，reset 保持 fresh canonical 输出），以及 prefix UI 复用全部有效 form 本地化模板加一个 any_material 双语键；不改 SideAttachmentInteractions、全局 alias/注册、FilterRuntime/core rule/codec/schema。pinned MultiTileEntityFilter L106–112/265 证明 fluid rule 只匹配 fluid ID，保留该源语义，以不同 components 的白/黑名单 unit/native 与 D172 澄清区别于 ItemStack exact contract，不迎合错误 finding 改为 components-exact。上述三 generated 会计仅正式生成器派生；不写 bulk-translation-diff；docs 仅本阶段事实/证据，不改全局完成状态。候选隔离，最终按 fresh-main preimage 集成，保留 #398 Bin 三键/六screen八binding 与 signals 全部窗口；JVM/datagen/native 窗口由统筹串行授权。独立 draft PR + @Codex review，不在先前四 PR 合并授权内，不合并、不宣称全 B04 完成。 另经正式 LocalizationCoverageProvider.java37–38 与 GeneratedStarterResourcesTest.java287–288 核实，为本次 prefix any_material 新键追加唯一官方派生 `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`：canonical_keys/translated_keys 从 #398 保留的15246增为15247，无缺失/额外键；不改 provider 或硬验证。故本 Filter late-review 后续为23实现/测试/资源/docs路径加 main CLAIMS 共24路径；实际候选以已合 #398 的 main `24d7f0aa0492564df32eb11ab60c79bbd010fc7c` 为底，保留 Bin 三键、六screen八binding和全部已合代码。  另登记同一 B04 owner 的原版六木书架完整功能阶段：`agent/dot/b04-vanilla-bookshelves` / `60fc439d28c687d1edfa1749b6cd3940d4a16475`；只展开 pinned Loader L181 的 sourceId7000–7005，保历史 Oak7000226/save/stack64，其余新五stack16，28×1槽/源配方/自动化/附魔红石消费者/动态两面显示/版本化保存及真实重启同包。B00交接仅六身份生成器与直接派生/1390→1395计数；B10交接仅六模型及40条已列源书纹理与provenance，导入须核CC0/非logo。精确125路径窗口（另本CLAIMS共126）：`tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`、`tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`、`tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogPinnedInputTest.java`、`tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`、`core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`、`core/src/main/java/org/gt6modern/core/machine/BookshelfVariant.java`、`core/src/test/java/org/gt6modern/core/machine/BookshelfVariantTest.java`、`core/src/main/java/org/gt6modern/core/machine/BookshelfState.java`、`core/src/test/java/org/gt6modern/core/machine/BookshelfStateTest.java`、`migration/generated/machine-catalog.json`、`migration/generated/machine-catalog-summary.json`、`migration/resolutions/006-t127e-machines.json`、`core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntime.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java`、`neoforge/src/main/java/org/gt6modern/neoforge/recipe/OreDictionaryBookRegistry.java`、`neoforge/src/main/java/org/gt6modern/neoforge/recipe/BookshelfSourceItems.java`、`neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`、`neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`、`neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`、`neoforge/src/main/java/org/gt6modern/neoforge/data/CatalogBlockTagsProvider.java`、`neoforge/src/main/java/org/gt6modern/neoforge/data/BookshelfCraftingRecipeProvider.java`、`neoforge/src/main/java/org/gt6modern/neoforge/client/MassStorageRenderer.java`、`neoforge/src/main/java/org/gt6modern/neoforge/client/BookshelfRenderer.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntimeTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/recipe/OreDictionaryBookRegistryTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/recipe/BookshelfSourceItemsTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/data/BookshelfCraftingRecipeProviderTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/data/BookshelfAssetsTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/client/BookshelfRendererContractTest.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfAcquisitionGameTests.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfGameTests.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfLifecycleGameTests.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfRestartGameTests.java`、`neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7000226.json`、`neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7000226.json`、`neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7000226.json`、`neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7001.json`、`neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7001.json`、`neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7001.json`、`neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7001.json`、`neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7002.json`、`neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7002.json`、`neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7002.json`、`neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7002.json`、`neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7003.json`、`neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7003.json`、`neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7003.json`、`neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7003.json`、`neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7004.json`、`neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7004.json`、`neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7004.json`、`neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7004.json`、`neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7005.json`、`neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7005.json`、`neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7005.json`、`neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7005.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/oak.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/spruce.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/birch.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/jungle.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/acacia.json`、`neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/dark_oak.json`、`neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`、`neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`、`neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`、`neoforge/src/generated/resources/data/minecraft/tags/block/mineable/axe.json`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_vanilla_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_vanilla_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_enchanted_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_enchanted_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_colored_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_colored_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_matdict_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_matdict_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_thaumonomicon_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_thaumonomicon_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/scroll_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/scroll_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_red_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_red_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_green_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_green_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_blue_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/folder_blue_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/record_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/record_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/frame_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/frame_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tablet_computer_metallic_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tablet_computer_metallic_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_shape_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_shape_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_dusty_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/book_dusty_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/hard_drive_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/hard_drive_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_simple_shape_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/extruder_simple_shape_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_white_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_white_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_gray_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_gray_side.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_black_back.png`、`neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/books/tape_black_side.png`、`docs/LEGACY_MAPPING.md`、`docs/DECISIONS.md`、`docs/PARITY_MATRIX.md`、`docs/topics/ASSET_PROVENANCE.md`、`docs/reports/B04-VANILLA-BOOKSHELVES-2026-10-12.md`、`migration/generated/community-translation-reconciliation.json`、`migration/generated/localization-qa.json`、`migration/generated/reviewed-content-manifest.json`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java`（仅STORAGE_ITEM ItemHandler宿主谓词追加bookshelf非空，其他capability不动）、`neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`（仅1390→1395目录数量与新五木stack16/Oak64兼容期望，保其他产品断言）；完整test/build实际门禁追加 `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`（仅五新增身份导致的1365→1370与保留键/拼写断言）、`neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`（仅五新书架stateless machine计数，保完整runtime/declaration集合相等断言）、`docs/reports/screenshots/visual-families-manifest.json`（仅现有node qa/derive-visual-families.js官方确定性输出，不改算法/视觉完成状态）。magnifier在既有批准入口去掉仅%s的冗余翻译包装，直接发送存储物品getDisplayName以保本地化及完整SHOW_ITEM；不放宽AssetCoverage白名单。三项语言会计仅现有generateReviewedContent对本阶段新语言键的直接计数/digest产出，不改算法或全局完成状态。未列路径须先精确追加；不改7900/7800/metal其他模板、DungeonRoomPlacers/Gt6DungeonFeature、B03算法或generic模板框架。代码在独立候选，基于freshmain三方整合保留在途signals/filter及他包成果；当前0JVM，正式验证由父任务串行授权。tier12不导入BOOK_GT_BACK/SIDE潜在logo衍生，明确复用CC0的book_colored_back/side与蓝tint，仅此视觉差异记录DECISIONS/provenance。 另登记2026-10-13 01:32（UTC+8）Mechanical Safe完整60材质阶段：同B04 owner GPTdot，独立分支 `agent/dot/b04-mechanical-safes-draft` / 实际代码基线 `aba13d7b459c18a1ca4dc5ae2ec4f0fc5dc98000`（Bookshelf冻结tree `733a99b9d014af68c5c7a1eebc216c04c0027a34`）；60/60现有本体材质及240种所需材质form均已核验，无人为单材质拆阶段。精准354产品/测试/派生路径见下文Mechanical Safe精确窗口，另本CLAIMS共355。只展开固定Loader:134及186–245的2000–2059，2000保留历史registry2000179且max64，新59身份max16；15槽、六向front GUI、首次受保护交互及潜行放置绑定UUID、非owner服务端交互/生存破坏拒绝、全侧无自动化、世界保存owner及slot、普通/源爆炸散落内容一次、真实配方/材料呈现/资源/重启验收同stage。KeyLocked/B09不进入本合同，不能冒用DungeonSafeBlockEntity。采用专用MechanicalSafeBlock六向shell，仅Gt6Blocks本族构造分派；不改全局MachineBlock状态。源aMachine为wrench、按材质quality及工具磨损，不用pickaxe替代。共享生成器/MBE/菜单/资产入口仅本族窄追加，保留Bookshelf/BottleCrate及B10所有成果；不同worktree并行，JVM与正式生成串行由父统筹放行。 2026-10-13 02:53 同一B04 owner新增 Key Locked Safe 完整60材质族独立候选窗口：基线9ebc5ec97f94badcb67b325272fc7e9d14b4f9d1（tree d7aa6701c1af4300522915f179b06c07c188be37），任务分支agent/dot/b04-key-locked-safe；仅下方“B04 Key Locked Safe exact-path window”所列408文件，复用已存在15槽菜单/屏幕/采收合同，独立工作树，不与Mechanical验证树或唯一JVM并写/并跑。钥匙无owner、任意面绑定/开关、空白复制不翻转；B09自然4种非零钥匙仅消费，blank获取明确DEFERRED，不改十个standalone钥匙/B09生产。B01仍PARTIAL，owner与原独占共享窗口已释放，ACTIVE仅B04/B10。 另登记2026-10-13 03:39（UTC+8）同一B04 owner GPTdot的完整60材质书架＋60材质瓶箱阶段：独立分支 `b04/material-storage-20261012`，冻结代码基线 `a886d600874a962fdf344e6d3970e8f2571cdca5` / tree `7b8850e94e994b0a579ba2d93a951992ce97eb62`。仅下文“B04 Material Bookshelves and Bottle Crates exact-path window”所列652产品路径，另本CLAIMS共653；展开固定Loader L143/L144，不做Chest/Locker/GT原生17木，不改变Safe120或六木现有身份语义。旧7100188/8600189保留默认64；新118身份16；28×1/9格运行时、源工具配方、MAGICAL与只书架frame的GLOWING、材质casingMachine纹理/颜色/overlay、金属声/火0、旧paid cover恢复与版本化守恒同stage。共享入口仅本120族精确消费者，B01 PARTIAL已释放窗口不恢复；保留B10已合及在途成果，不改其其他呈现路径。Key Locked Safe验证树继续冻结且唯一JVM仍归原worker；本阶段只在独立树编码，正式generate/runData与测试须父统筹交接后串行，runData独立调用完成再测试。用户免真实客户端视觉验收，自动资源/模型/服务器验收仍必需；不能冒称真实客户端或独立TCP观察。代码GPT直接实现，不用外部模型；产品只任务分支/草稿PR/@Codex独立审核，不合并，不关闭B04。 另登记2026-10-13 04:34（UTC+8）同一B04 owner GPTdot的60金属Chest＋60普通Locker完整阶段：独立分支 `b04/chest-locker-20261012` / 冻结代码基线 `58cfda486b9f6897d27fd48b7ea0c8b17cb53257`。仅下文“B04 Material Chest and Locker exact-path window”680产品路径，另本CLAIMS共681；四running detector1015/1016/1017/1019纳入同owner两条精确SideAttachment窗口，其他generic cover不启用。旧0177/7300183保留default64及paid-cover回收，旧7300183直接fullness comparator作为明确向后兼容差异保留，新59Locker遵源无直接fullness，不改Extender comparator mixin。独立工作树，不运行Java/Gradle直到父统筹交接唯一JVM。 另登记2026-10-13 05:36（UTC+8）同一B04 owner GPTdot的GT原生17木书架＋17木瓶箱完整34产品阶段：独立分支 `b04/native-wood-20261012` / 冻结代码基线 `080cb0fdeed8735cc8ef6c778445e86c2b82ffde`、tree `53a00351a2e913148b8fc266b2e01a7098f358a2`。精确208产品路径见下文“B04 GT native wood Bookshelves and Bottle Crates exact-path window”，另本CLAIMS共209。仅固定Loader L181–184的17本体PlankData映射，33新增身份；Dead7900227保64，外模index200旧7800228原行/64/保存不动，BlueSpruce独立7839/8939。17源CC0木纹已存在且字节相同，不增PNG；仅扩大现六木/材料运行时的精确身份消费者。保留B10共享入口其他批次、B01 PARTIAL和已释放窗口；不改公共MBE/MachineBlock/Gt6Client/上游B02/B06木链。独立工作树编码，当前唯一JVM仍属Chest/Locker验证；生成/测试必须父统筹明确串行交接。Safe发布阻塞未解除前不发布混合PR绕过；代码只任务分支/草稿PR/独立审核，不合并、不关闭B04。  另登记本包组合候选的有限共享入口、验证 fixture、目录衔接及正式生成输出窗口，精确逐路径与限制见下文“B04 composed-candidate shared and generation windows — 2026-10-16 09:44 UTC+8”。仅该节明确列出的增量；B00 同 owner 串行协调，用户已批准本轮由 GPTdot 串行整合 Button/USB 与 B10 共用资源生成器，保留 B10 修改；下节限定共享文件增量及 #422 属性分派修复的派生输出，不接管 B10 整包、不释放 B10 其他所有权；不新增包或完成声明。  2026-10-17 11:14（UTC+8）追加 Brass progress 窄窗口（B00 已完成后续接）：仅 `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntity.java`、`neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`、`neoforge/src/test/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntityTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java`、`neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ForwardedProgressMeasurementsTest.java`。实现真实 counterWindow/transfersThisWindow 的只读进度及现有 leaf 分派，按固定源 getPipeContent/getMaxPipeCapacity 各乘64；跨窗读0，读取不清零/扣预算；验证真实运输、重复读取、保存/恢复及现有 Universal/INV/BOTH 转发。禁止改变运输计费/容量预算/保存schema/relay权限，不改 ExtenderTargetResolver，不代造 B03/B08 遥测；BasicProcessing 完成tick合同另协调。分支 `agent/dot/b04-brass-progress` / base `0dcf7cae9bc8275e521af8625be044ab3ce38fc5`。  追加上述 Brass progress 的唯一原生阳性回归路径：`neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedProgressSensorGameTests.java`，只新增真实 Brass→chest 运输后通过实际 ServerLevel 的 direct/既有 Universal relay measure 读64/64、自然跨窗读0/64、重复读取NBT不变及物品守恒测试。沿用现有模板和批次，Brass case 仅使用 helper.startSequence 自然轮询，不注册 PROBES，不通过已有 onServerTickPre/onServerTickPost 全局 dispatch，不新增 listener，不造协议/监听框架、不手动全局Post、不改world time或伪设counter；不改变其他provider/relay权限。  另登记同一 B04 owner GPTdot 的 BasicProcessing phase-aware Progressmeter 阶段，精确29路径及限制见下方“B04 BasicProcessing progress contract and exact-path window — 2026-10-17”。旧通用 ticks/duration 提议保持历史，此阶段用显式 D130 现代数量合同接续：普通 basic 与现有真实 B07 processing controller/合法 part 均在目标内，完成由 MBE 两处真实 tick 的 COMPLETED 事件记录当前 world gameTime，非持久 bool；blocked 使用正rate最终work或零rate现代推进单位，long不可表达用Optional无样本贯穿Post并关闭输出，禁止伪ZERO。复用B07现有binding/formed/反向成员状态，不重造委托框架；仅修实际part重建后正常结构复核未重发绑定的窄恢复流。SensorProgressMeasurements及其Brass测试签名适配与当前 Brass PR #439 重叠，实施分支 `agent/dot/b04-processing-progress`，必须等 PR #439 审核合并并统筹交接后基于届时 main 实施，保留其全部结果；本次仅合同文档候选，未实施、未验证、不改变其他owner窗口或B04总状态。  另登记当前 Brass PR #439 审查修复的最小 core 增量，仅 `core/src/main/java/org/gt6modern/core/transport/BrassItemPipeProgress.java` 与 `core/src/test/java/org/gt6modern/core/transport/BrassItemPipeProgressTest.java` 两路径；纯 final helper 将现有20-tick窗口 ×64 投影移入 core，BE 隔离 guard 后传真实字段，不改运输预算或保存。P2 不可读 retriever quarantine 保持 ZERO(0,0)，只在已登记六个 Brass 路径内修复，不能改 CatalogState。此两路径登记合并后先修复/复审 PR #439，PR #439 最终审核合并后再启动 BasicProcessing；两阶段依赖无循环，B04 仍 ACTIVE。  另登记 BasicProcessing 原生 Coke Oven 17000 验收暴露的配方图别名漏项，两条必要精确路径：`core/src/main/java/org/gt6modern/core/machine/BasicProcessingConfig.java`、`core/src/test/java/org/gt6modern/core/machine/BasicProcessingConfigTest.java`。仅在既有 alias 链追加 `cokeoven`→`coke_oven`，并用真实 catalog 17000 与已注册 `source_0775` 的 canonical coal 准入/匹配作回归；保留已有 RollBender 及其他映射断言，不改配方、能源、shape、NBT。细则见下方“B04 BasicProcessing Coke Oven canonical-map alias — 2026-10-17”；代码继续在 `agent/dot/b04-processing-progress` / PR #447 经独立审核与 CI，B04 状态及其他 owner 不变。  截至2026-10-17，BasicProcessing 已在 PR #447 实施（发布3a9e0eab/tree3897c997，与本地fa5512同树），Coke canonical alias为生产路由修正；旧06bb的104 focused/4964 full及两普通Canner原生PASS保留原归属，新树32 focused、Coke、两physical及跨三JVM的ABC均PASS。不得冒称八原生同head重跑；官方 CI 39016196286 的 attempt 1 因 runner shutdown FAIL 保留；同 run attempt 2 已 PASS，3a9e0eab 实际 1020 suites / 4965 tests 零 failure/error/skip，产品 head full/build gate PASS；最终文档复审/合并门仍待完成。详见本阶段证据新节及PARITY_MATRIX。B04继续ACTIVE，缺失上游provider及B04/B07整包适用验收仍未完成；历史所记真实multiplayer/disconnect未运行事实保留，现移交独立 MP01，不再作为本包收口门。 | 历史登记：2026-10-13 02:53；历史更新：2026-10-12 23:53  另登记2026-10-13原版六木 Bottle Crate 完整产品阶段：同B04 owner GPTdot，GPT直接实现，不调用Viito/CodeBuddy；独立分支 `agent/dot/b04-vanilla-bottle-crates` / 代码基线 `eaf9af81e5bf0c9530cdcd6e378c2f3ffd63a964`（其后仅CLAIMS更新）。精确78产品/测试/文档/资源路径见下文“B04 原版六木 Bottle Crate 阶段精确窗口”，另本CLAIMS共79路径；只做源8700–8705六原版木种，8700保留历史registry `8700229`，新增8701–8705，旧metal8600189不冒称完成。9槽整叠瓶装物、全侧自动装卸、无GUI/无覆板、源X/Z点选和不同碰撞/选区高度、携带内容的单件掉落与原生放回、版本化保存/跨进程重启、源sfr/PGP/BPB配方及CC0瓶身动态渲染。木螺栓复用现ANY.Wood/bolt，胶水复用已注册250mB胶/史莱姆瓶及源合法1000mB容器与原生余物，固定B02供应边界不假称原料全链完成；不引入廉价替代、不新增通用流体/材料框架。已与书架owner协调：不同worktree独立子族，书架冻结期间可准备窄共享补丁，发布前显式保留双方更改并重生成/验收，不能写对方目录；唯一JVM窗口由父统筹串行批准。Gt6Client/Gt6Items不占用，新五stack16限MachineBlockItem构造；旧Oak stack64兼容保留，装有内容的物品强制1。三个聚合docs仅本stage追加，不改B04总状态。代码只任务分支/草稿PR和独立@Codex review，不合并。  当前更新（2026-10-17 20:10 UTC+8）：PR #447 已于 12:08:03 UTC 合入 main，merge `8b2b8a96271d881b02ffda92309247e7524a7c9c`，最终 head `7a5dce7563d1ffef5ffec8da42a1437c0015bb58` 已经 Codex 代码复审无发现；产品 full test/build 证据仍归属 `3a9e0eab9f7c351f9a935c5ee57646400711b508` 的 CI run `39016196286` attempt 2（4965 tests），其后三提交仅四文档，未冒称当前 main 重跑。安全审查因额度失败，按 Owner 针对 #447 的一次性例外合入，不记为安全审查 PASS。上述本阶段“最终复审/合并待完成”是合入前历史，当前由本更新取代；B04 仍 ACTIVE，其他验收缺口不关闭。另登记仅文档的电路边界修正窗口：`docs/topics/ARCHITECTURE.md` 当前 L730–732 的 circuit6/7/8 提供方表述，范围和先协调后编辑的顺序见下方新节；此登记不改该文件，不授权新增 T7–T9 provider。| 2026-10-19 21:53 |
| B05 化学和流体加工 | GATED | — | — | 尚未认领 | B02/B03/B04 所需加工、能源和物品/流体端点验收 | 2026-10-03 |
| B06 树木农业食物与蜂类 | GATED | — | — | 尚未认领；2026-10-21 认领已退回（见下）。原认领范围：`Loader_Recipes_Food.java` 静态配方切片迁入既有生成通道 | 前置不满足，见「B06 认领退回记录」。开工前提：本机 `neoforge` 编译链可用（`:neoforge:createMinecraftArtifacts` 需可通过），否则该包任何阶段无法验收；另需 B02/B04 加工接口证据 | 2026-10-21 |
| B07 多方块工业 | GATED | — | — | 尚未认领；拥有公共形成/part API | B02/B03/B04 接口及所需 B05 共享化学 map | 2026-10-03 |
| B08 核反应堆 | GATED | — | — | 尚未认领；核心/棒/中子/热/冷却/蒸汽同包 | B03/B04 热与流体端点；仅复用 B07 适用结构，不借通用壳宣告实现 | 2026-10-03 |
| B09 实体战利品与地牢 | GATED | — | — | 尚未认领；保留 #360 新成果 | B01/B02 世界获取和交互接口；具体房间按所用 B03/B04/B07 机器解锁 | 2026-10-03 |
| B10 公共材质呈现与文本 | ACTIVE | huangsijun17 (dsh-captain) | `agent/captain/b10-asset-naming` / `8ee71ec23a19d7d2668d702bf823a1ae2e50884f` | B00 前限定范围：#367 资源 ID 修复（`neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/plateGem/{top,sides}.png` → `plate_gem`；引用点 `MachineBlockAssetsProvider.java`、生成物 `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32086.json`；`ASSET_PROVENANCE.md` 登记旧→新映射）+ #369 文档落点（`AGENTS.md` Asset rules + 3 处短注释：`MachineBlockAssetsProvider` 路径表、`CatalogFormVocabulary` 别名表、`MaterialFormKeys.formItemId`）。不触碰 Gt6Blocks/Gt6Items/Gt6Client/公共生成器等 B00 独占共享入口。**2026-10-10 追加登记写入范围（经 Owner 同意）**：`MachineBlockAssetsProvider.java` 与 `neoforge/src/generated/**` —— 用于 #376 的机器纹理引用修复（`agent/captain/b10-presentation` #375、`agent/captain/b10-texture-refs` #378，Codex 已审；#378 审出的范围缺口正是本登记要修的）与 #377 资产导入（`agent/captain/b10-extender-assets` #379）。**约束**：不触碰 B00 独占入口本身；若与 `agent/dot/b04-storage-transport-control` 等在途写入重叠，B00 优先并 rebase 后再合；本登记只声明写入范围，不改变「阶段合并 ≠ 整包完成」 | 全面呈现待 B00 注册/资源合同稳定；#368 随本包闭合，不另开任务；先提交本认领并同步 main 再写代码 | 2026-10-03 |
| B11 本体集成和 Phase 12 完成 | GATED | — | — | 尚未认领；聚合账本在显式交接前由 B00 暂管；真实多人验收独立归 MP01 | B00–B10 全部 COMPLETE_ON_MAIN；同一候选适用集成验收，不以 MP01 完成为前置 | 2026-10-18 |
| B12 可选模组兼容 | GATED | — | — | 尚未认领；只做明确选定的外部兼容 | B11 完成并确认本次兼容集合；不是本体必做分母 | 2026-10-03 |
| B13 1.0 发布加固 | GATED | — | — | 尚未认领 | B11 完成；若发布含 B12，所选兼容同时通过；最终发布消费适用 MP01 证据，非多人加固可先开展 | 2026-10-18 |
| MP01 独立多人验收 | GATED | — | — | 全项目真实多客户端 smoke、并发、断线/重连与 soak；范围及完成标准见[计划 MP01](../PLANS/PROJECT-DELIVERY-2026-10-03.md#mp01)；尚无执行认领 | 相关功能的集成候选、服务器/至少两真实网络客户端及用例矩阵须先明确；不等待 B04/B11 整包关闭，也不阻塞其实施交付。结果独立供最终整体验收/发布使用；NOT_RUN | 2026-10-18 |

## 历史迁移与证据

- [旧 CLAIMS 全文](archive/CLAIMS-before-2026-10-03.md)保留全部历史认领、负责人、分支、PR 和原始测试记录；不可从其中领任务。
- [核对报告](../reports/PROJECT-REBASELINE-2026-10-03.md)逐行映射 190 条历史认领、40 个旧包及核对时 39 个开放 Issue。历史完成记录继承为证据，不自动成为 Bxx 完成声明。
- E02 的 dsh-captain / wb-captain、E06/F06 的 wb-captain 等均为旧记录中的身份；本次没有替这些负责人接受新包，也没有取消其真实在途工作。实际承接者须核对当前分支/PR，并在对应行记录迁入依据。
- 本次只发布计划和看板；B00 的恢复与 B10 的修复尚未由本次提交实施。运行验证由领取者对实际代码候选执行。

## B04 Ender Garbage Bin32709阶段精确窗口（2026-10-12）

同一B04 owner GPTdot；独立base fe9eccced89a2f9b3c6e9aa94e74335c7d676ab7，分支 `agent/b04-ender-garbage-bin-20261012`。完整双媒体回收，46交付路径及本协调文件共47路径；共享文件仅上述32709/32710具名接线，既有Item pool和非本阶段行为保持。普通破坏canDrop=false源语义、fluid void-excess饱和及失败事务精确回滚均需测试，不借机改通用框架。原始全量native无效记录不能充当基线，双TCP客户端须独立证明。

- `core/src/main/java/org/gt6modern/core/content/CatalogMaterialBindings.java`
- `core/src/test/java/org/gt6modern/core/content/CatalogMaterialBindingsGemProviderTest.java`
- `core/src/main/java/org/gt6modern/core/machine/EnderGarbageRules.java`
- `core/src/test/java/org/gt6modern/core/machine/EnderGarbageRulesTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogEnderGarbageBinRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/EnderGarbageFluidPool.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogEnderGarbageDumpRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/EnderGarbageBinMenu.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/EnderGarbageBinScreen.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Menus.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/EnderGarbageBinCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/gui/machines/trash.png`
- `neoforge/src/generated/resources/data/gt6modern/recipe/ender_garbage_bin/32709.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/32709.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogEnderGarbageBinRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/EnderGarbageFluidPoolTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/EnderGarbageBinMenuTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/EnderGarbageBinCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MachineBlockAssetsProviderTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04EnderGarbageBinGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04EnderGarbageBinMenuGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04EnderGarbageFluidGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04EnderGarbageRestartGameTests.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/reports/B04-ENDER-GARBAGE-BIN-STAGE-2026-10-12.md`
- `docs/COORDINATION/CLAIMS.md`

- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java` — 仅32709按源注册stack16；其他机型参数/分支保持。

- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java` — 仅既有非Chest遍历的32709断言按源改为16，其余非Chest及三Chest仍64；不继承未合10060例外。

- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`

上述三份额外派生输出仅通过真实ReviewedContentGenerator同步本stage三条tooltip keys引起的canonical计数、coverage与payloadDigest；不手改绕gate，不改变其他会计或UI账本。

- `neoforge/build.gradle` — 仅T113 verifyMachineUiExtractionGate加入EnderGarbageBinScreen清单及Gt6Client注册配对，保留原四screen检查，计数four→five。
- `docs/topics/UI_COMPONENT_AUDIT.md` — 仅追加Bin九槽、无进度/能量widget的第五screen审计及当前计数。
- `docs/topics/ARCHITECTURE.md` — 仅T113段追加第五screen审计结果，不引入共享widget或通用screen框架。

本独立main的第五screen仅EnderGarbageBinScreen；不带入未合#386 Filter screen，未来合并按两者集合机械兼容，不能覆盖彼此登记。


## B04 原版六木 Bottle Crate 阶段精确窗口

2026-10-13 00:20（UTC+8）；仅本节具名84路径加本CLAIMS。共享入口只允许8700–8705子族分支。MachineBlock/Entity/Item负责宿主交互、形状、无覆板、能力、物品保存和恰好一次掉落；Gt6MachineCapabilities只补本族storage白名单；MassStorageRenderer只增加本族renderer dispatch，不改现有质量储存/覆板呈现。生成器仅源Loader184六项有限展开与旧8700229身份，保留书架Loader181和其他条目；计数测试只更新两独立五项展开的集合及新增物品stack16期望。三个locale会计及zh coverage只由正式生成器派生，不手工改摘要。

- `core/src/main/java/org/gt6modern/core/machine/BottleCrateState.java`
- `core/src/test/java/org/gt6modern/core/machine/BottleCrateStateTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBottleCrateRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BottleCrateInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BottleCratePortable.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/BottleCrateRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/BottleCrateCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogBottleCrateRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/BottleCratePortableTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/BottleCrateCraftingRecipeProviderTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04BottleCrateAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04BottleCrateGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04BottleCrateLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04BottleCrateRestartGameTests.java`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogPinnedInputTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `migration/generated/machine-catalog.json`
- `migration/generated/machine-catalog-summary.json`
- `migration/resolutions/006-t127e-machines.json`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MassStorageRenderer.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/reports/B04-VANILLA-BOTTLE-CRATES-2026-10-12.md`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8700229.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8700229.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8700229.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8700229.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8701.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8701.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8701.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8701.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8702.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8702.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8702.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8702.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8703.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8703.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8703.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8703.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8704.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8704.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8704.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8704.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8705.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8705.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8705.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8705.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/oak.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/spruce.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/birch.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/jungle.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/acacia.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/dark_oak.json`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/bottle_crate/bottle_cap.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/bottle_crate/bottle_sides.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/bottle_crate/bottle_top.png`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`

新数据/资源以本节84路径为限；若正式生成产生另一必要会计路径，先登记再应用。此阶段准备/实现与书架并行，编译/datagen/native必须串行；独立草稿PR、独立审查及当前候选验收后才交付，阶段不关闭B04整包。

2026-10-13 00:51（UTC+8）补登必要身份派生与真实物品状态归属；保留其他工作者范围和现有测试断言：
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java` — 六木命名有限展开导致的实际变体计数，保留双语键一致性。
- `docs/reports/screenshots/visual-families-manifest.json` — 仅由 `node qa/derive-visual-families.js` 正式派生，不修改生成器或放宽新鲜度门禁。
- `neoforge/src/main/java/org/gt6modern/neoforge/item/Gt6ItemStateAudit.java` — 仅六个 Bottle Crate 真实 portable CustomData 所有权分类。
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java` — 对应六身份状态归属与有限计数调整，其余类别不变。

2026-10-13 01:10（UTC+8）按固定Loader_MultiTileEntities:102/184补齐六木Bottle Crate的aWooden工具/音效合同；与已登记书架同路径合并而不覆盖书架：
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CatalogBlockTagsProvider.java` — 仅追加六个Bottle Crate至原生mineable/axe。
- `neoforge/src/generated/resources/data/minecraft/tags/block/mineable/axe.json` — 仅正式datagen重生两族集合。
既有MachineBlock窄窗口加入木音效，Bottle Crate lifecycle native例通过普通ServerPlayer.gameMode.destroyBlock验证实际生存采收、单carrier与内容守恒。两个现有stage在独立叠加树整合，不编辑书架运行树，不新增第三实现包。


## B04 Mechanical Safe 六十材质完整阶段精确窗口

2026-10-13 01:32（UTC+8）。同一B04 owner GPTdot；354精确路径加本CLAIMS共355。fresh基线878449391b4dd943d93c5335c6d2f9e924167da7的B01 PARTIAL/owner与窗口释放完整保留；当前仅B04/B10为ACTIVE，不新开交付包。

原料接口为现有四form（plate_quintuple、gear_gt_small、gear_gt、stick）与60个GT6_OWNED材质，供给实际注册组件后经真实CraftingMenu→放置→15槽使用，不声称B02全部原料制造链。ANY.W用既有成员Tungsten和Sintered Tungsten，不缩成单一材质输入。源Safe.onExploded覆盖Inventory随机trash流程，setToAir仍经breakBlock散落内容；不得误写成爆炸清空库存。专用六向shell必须验UP/DOWN前面GUI和禁cover、服务端owner破坏权限。Owner只持久化world NBT，不附到物品或编造物品owner显示。

共享范围：Gt6Blocks.java只选择60个MechanicalSafeBlock实例；MachineBlockEntity只本族构造、六向读取、权限/保存/菜单/cover接线；SideAttachmentInteractions只本族owner门；MachineBlockItem只旧代表64/新59×16，保留其他族；Gt6Menus/Gt6Client各新增一个真实菜单screen；neoforge/build.gradle只既有UI清单/配对检查增加该screen，不改变任务语义、阈值或依赖。机器目录生成器只L134该族展开，不扩metalset其他族。MachineBlockAssetsProvider只复用已核非logo CC0机械safe的六张既有纹理并按材料着色，新GUI图独立溯源；已有6纹理不重写。正式目录/资源及三份官方locale会计与visual-family manifest按同一组合源码重生，不手写摘要。现有计数/stateowner/locale/stack测试仅60族身份的必要后果，不删除断言。三聚合docs只本stage证据追加，不改B04总状态。

- `core/src/main/java/org/gt6modern/core/machine/MechanicalSafeState.java`
- `core/src/test/java/org/gt6modern/core/machine/MechanicalSafeStateTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogMechanicalSafeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MechanicalSafeMenu.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MechanicalSafeScreen.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MechanicalSafeCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogMechanicalSafeRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MechanicalSafeMenuTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MechanicalSafeCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MechanicalSafeAssetsTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MechanicalSafeAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MechanicalSafeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MechanicalSafeLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MechanicalSafeRestartGameTests.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/gui/mechanical_safe.png`
- `docs/reports/B04-MECHANICAL-SAFE-STAGE-2026-10-12.md`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogPinnedInputTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `migration/generated/machine-catalog.json`
- `migration/generated/machine-catalog-summary.json`
- `migration/resolutions/006-t127e-machines.json`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Menus.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`
- `neoforge/build.gradle`
- `docs/reports/screenshots/visual-families-manifest.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2000179.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2000179.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2000179.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2000179.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/lead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2016.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2016.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/bismuth.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2047.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2047.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/antimony.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2022.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2022.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/nickel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2037.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2037.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/constantan.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2009.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2009.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2057.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2057.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/arsenic_copper.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2001.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2001.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/aluminium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2008.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2008.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/brass.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2005.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2005.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/tin_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2021.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2021.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/cobalt.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2038.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2038.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/ardite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2058.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2058.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/arsenic_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2056.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2056.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/bismuth_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2023.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2023.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/germanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2006.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2006.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/invar.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2010.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2010.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2018.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2018.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/hsla_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2002.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2002.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/gold.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2003.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2003.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/silver.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2046.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2046.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/manganese.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2039.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2039.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/manyullyn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2054.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2054.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/lumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2025.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2025.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/knightmetal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2019.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2019.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/steel_galvanized.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2043.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2043.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/meteorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2024.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2024.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/meteoric_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2020.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2020.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/gilded_iron.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2049.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2049.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/molybdenum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2044.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2044.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/syrmorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2007.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2007.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/electrum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2011.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2011.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/stainless_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2027.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2027.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/thaumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2040.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2040.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/manasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2053.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2053.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/efrine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2052.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2052.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2012.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2012.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/titanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2051.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2051.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/netherite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2013.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2013.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/chromium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2004.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2004.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/platinum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2045.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2045.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/octine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2030.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2030.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/desh.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2042.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2042.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/terrasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2014.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2014.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/tungstensteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2017.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2017.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/tungsten_carbide.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2031.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2031.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/duranium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2035.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2035.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/draconium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2048.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2048.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/ultimet.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2055.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2055.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/workers_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2026.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2026.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/tungsten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2059.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2059.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/palladium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2015.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2015.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/iridium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2029.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2029.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/osmium_elemental.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2028.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2028.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/void_metal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2041.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2041.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/elven_elementium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2032.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2032.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/tritanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2033.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2033.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/adamantium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2034.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2034.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2036.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2036.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/draconium_awakened.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2050.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2050.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/mechanical_safe/infinity.json`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MechanicalSafeHarvest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MechanicalSafeHarvestTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MechanicalSafeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java`

只允许以上具名文件；未列派生差异必须先报告协调。唯一JVM窗口尚未批准，独立源码准备不冒称测试通过。完整产品仍须正式生成两轮、核心/平台/native/save/restart和test/build、独立审查及任务分支草稿PR；本登记不授权合并。


## B04 Key Locked Safe exact-path window — 2026-10-13 02:53 (UTC+8)

同一B04 owner GPTdot；这是现有B04内部并行产品，不新增ACTIVE行。代码仅任务分支与草稿PR，未授权合并。此窗口只改Key Locked Safe及必需接线，不重构Mechanical、不接管B09；其他已登记owner/范围及B01 PARTIAL原样保留。完整60族来自legacy3703 Loader L135/L186–245；旧3000180保留lead/stack64，新59项stack16。没有空白钥匙自然来源，复制仅显式blank fixture验收，不冒称完整生存制造闭环。

共享接线可在独立候选工作树写入；当前Mechanical验证树冻结、唯一JVM窗口仍由统筹串行交接。Mechanical菜单/屏幕/采收类仅复用，不改其owner gate。worldgen/dungeon下唯一新增B04KeyLockedSafeNaturalKeyGameTests为本族消费测试，不改B09生产。仅官方generator的本族相关派生可入树，未列派生差异先协调；不改semantic-ledger/summary、triage、progression。重启测试使用现有JAVA_TOOL_OPTIONS入口，不改build.gradle。

### 独占源、测试和报告（16）

- `core/src/main/java/org/gt6modern/core/machine/KeyLockedSafeState.java`
- `core/src/test/java/org/gt6modern/core/machine/KeyLockedSafeStateTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogKeyLockedSafeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/KeyLockedSafeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/KeyLockedSafeKeyRoutingEvents.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04KeyLockedSafeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04KeyLockedSafeAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04KeyLockedSafeLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04KeyLockedSafeRestartGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/KeyLockedSafeCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogKeyLockedSafeRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/KeyLockedSafeMenuTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/KeyLockedSafeAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/KeyLockedSafeCraftingRecipeProviderTest.java`
- `docs/reports/B04-KEY-LOCKED-SAFE-STAGE-2026-10-12.md`
- `neoforge/src/main/java/org/gt6modern/neoforge/worldgen/dungeon/B04KeyLockedSafeNaturalKeyGameTests.java`

### 窄共享接线、计数与状态文档（21）

- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`

### 精确派生路径（371）

- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `migration/generated/machine-catalog.json`
- `migration/generated/machine-catalog-summary.json`
- `migration/resolutions/006-t127e-machines.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3000180.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3000180.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3000180_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3000180.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3000180.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/lead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3001_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3001.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3001.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/aluminium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3002_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3002.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3002.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/gold.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3003_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3003.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3003.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/silver.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3004_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3004.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3004.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/platinum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3005_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3005.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3005.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/tin_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3006_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3006.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3006.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/invar.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3007_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3007.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3007.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/electrum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3008_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3008.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3008.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/brass.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3009_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3009.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3009.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3010_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3010.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3010.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3011_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3011.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3011.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/stainless_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3012_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3012.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3012.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/titanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3013_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3013.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3013.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/chromium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3014_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3014.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3014.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/tungstensteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3015_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3015.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3015.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/iridium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3016_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3016.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3016.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/bismuth.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3017_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3017.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3017.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/tungsten_carbide.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3018_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3018.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3018.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/hsla_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3019_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3019.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3019.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/steel_galvanized.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3020_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3020.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3020.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/gilded_iron.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3021_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3021.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3021.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/cobalt.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3022_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3022.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3022.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/nickel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3023_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3023.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3023.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/germanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3024_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3024.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3024.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/meteoric_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3025_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3025.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3025.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/knightmetal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3026_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3026.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3026.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/tungsten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3027_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3027.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3027.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/thaumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3028_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3028.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3028.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/void_metal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3029_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3029.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3029.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/osmium_elemental.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3030_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3030.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3030.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/desh.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3031_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3031.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3031.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/duranium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3032_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3032.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3032.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/tritanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3033_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3033.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3033.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/adamantium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3034_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3034.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3034.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3035_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3035.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3035.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/draconium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3036_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3036.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3036.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/draconium_awakened.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3037_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3037.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3037.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/constantan.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3038_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3038.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3038.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/ardite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3039_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3039.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3039.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/manyullyn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3040_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3040.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3040.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/manasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3041_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3041.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3041.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/elven_elementium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3042_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3042.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3042.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/terrasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3043_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3043.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3043.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/meteorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3044_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3044.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3044.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/syrmorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3045_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3045.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3045.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/octine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3046_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3046.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3046.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/manganese.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3047_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3047.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3047.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/antimony.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3048_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3048.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3048.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/ultimet.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3049_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3049.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3049.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/molybdenum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3050_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3050.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3050.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/infinity.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3051_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3051.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3051.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/netherite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3052_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3052.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3052.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3053_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3053.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3053.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/efrine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3054_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3054.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3054.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/lumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3055_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3055.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3055.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/workers_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3056_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3056.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3056.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/bismuth_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3057_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3057.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3057.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/arsenic_copper.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3058_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3058.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3058.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/arsenic_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3059_open.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3059.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3059.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/key_locked_safe/palladium.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `docs/reports/screenshots/visual-families-manifest.json`

只读验证 LegacyMachineCatalogPinnedInputTest，现有pinned loader已包含本族，不改fixture。总计408实现/测试/派生路径，另本CLAIMS登记文件。待完成官方catalog/datagen两轮零差异、focused/native/实际取key/持久化/重启/test/build与独立审核，未通过部分必须如实记录，不宣称B04整包完成。


## B04 Material Bookshelves and Bottle Crates exact-path window

2026-10-13 03:39（UTC+8）。本节是现B04单owner行的精确窄写入范围，不新建包或owner。共652产品/测试/文档/派生路径，另 `docs/COORDINATION/CLAIMS.md` 为本次协调写入，共653。16生产、19测试、5文档、12聚合、600逐产品文件；未用路径无需修改。聚合派生只由正式生成器更新本120产品直接影响，Safe与六木输出不变；新增范围须先精确登记。

- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `core/src/main/java/org/gt6modern/core/machine/MaterialStorageVariant.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBottleCrateRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BottleCratePortable.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MaterialStorageCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CatalogBlockTagsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialBookshelfModels.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/item/Gt6ItemStateAudit.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MaterialStorageVariantTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MaterialStorageCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MaterialStorageAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/MaterialBookshelfModelsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogBottleCrateRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/BottleCratePortableTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageRestartGameTests.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/reports/B04-MATERIAL-BOOKSHELVES-BOTTLE-CRATES-2026-10-12.md`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `migration/generated/machine-catalog.json`
- `migration/generated/machine-catalog-summary.json`
- `migration/resolutions/006-t127e-machines.json`
- `migration/generated/reviewed-content-manifest.json`
- `migration/generated/localization-qa.json`
- `migration/generated/community-translation-reconciliation.json`
- `docs/reports/screenshots/visual-families-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/data/minecraft/tags/block/mineable/pickaxe.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7100188.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7100188.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7100188.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7100188.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/lead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8600189.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8600189.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8600189.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8600189.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/lead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7101.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7101.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7101.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7101.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/aluminium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8601.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8601.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8601.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8601.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/aluminium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7102.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7102.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7102.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7102.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/gold.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8602.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8602.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8602.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8602.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/gold.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7103.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7103.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7103.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7103.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/silver.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8603.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8603.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8603.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8603.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/silver.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7104.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7104.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7104.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7104.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/platinum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8604.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8604.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8604.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8604.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/platinum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7105.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7105.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7105.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7105.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/tin_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8605.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8605.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8605.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8605.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/tin_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7106.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7106.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7106.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7106.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/invar.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8606.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8606.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8606.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8606.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/invar.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7107.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7107.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7107.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7107.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/electrum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8607.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8607.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8607.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8607.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/electrum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7108.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7108.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7108.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7108.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/brass.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8608.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8608.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8608.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8608.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/brass.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7109.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7109.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7109.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7109.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8609.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8609.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8609.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8609.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7110.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7110.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7110.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7110.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8610.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8610.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8610.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8610.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7111.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7111.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7111.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7111.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/stainless_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8611.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8611.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8611.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8611.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/stainless_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7112.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7112.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7112.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7112.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/titanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8612.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8612.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8612.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8612.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/titanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7113.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7113.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7113.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7113.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/chromium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8613.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8613.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8613.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8613.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/chromium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7114.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7114.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7114.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7114.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/tungstensteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8614.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8614.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8614.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8614.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/tungstensteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7115.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7115.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7115.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7115.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/iridium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8615.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8615.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8615.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8615.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/iridium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7116.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7116.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7116.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7116.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/bismuth.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8616.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8616.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8616.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8616.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/bismuth.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7117.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7117.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7117.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7117.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/tungsten_carbide.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8617.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8617.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8617.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8617.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/tungsten_carbide.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7118.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7118.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7118.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7118.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/hsla_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8618.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8618.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8618.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8618.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/hsla_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7119.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7119.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7119.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7119.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/steel_galvanized.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8619.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8619.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8619.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8619.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/steel_galvanized.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7120.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7120.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7120.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7120.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/gilded_iron.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8620.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8620.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8620.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8620.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/gilded_iron.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7121.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7121.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7121.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7121.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/cobalt.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8621.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8621.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8621.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8621.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/cobalt.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7122.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7122.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7122.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7122.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/nickel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8622.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8622.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8622.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8622.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/nickel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7123.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7123.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7123.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7123.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/germanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8623.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8623.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8623.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8623.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/germanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7124.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7124.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7124.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7124.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/meteoric_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8624.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8624.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8624.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8624.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/meteoric_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7125.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7125.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7125.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7125.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/knightmetal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8625.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8625.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8625.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8625.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/knightmetal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7126.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7126.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7126.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7126.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/tungsten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8626.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8626.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8626.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8626.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/tungsten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7127.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7127.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7127.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7127.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/thaumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8627.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8627.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8627.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8627.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/thaumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7128.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7128.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7128.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7128.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/void_metal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8628.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8628.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8628.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8628.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/void_metal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7129.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7129.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7129.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7129.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/osmium_elemental.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8629.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8629.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8629.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8629.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/osmium_elemental.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7130.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7130.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7130.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7130.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/desh.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8630.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8630.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8630.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8630.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/desh.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7131.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7131.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7131.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7131.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/duranium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8631.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8631.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8631.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8631.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/duranium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7132.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7132.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7132.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7132.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/tritanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8632.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8632.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8632.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8632.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/tritanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7133.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7133.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7133.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7133.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/adamantium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8633.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8633.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8633.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8633.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/adamantium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7134.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7134.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7134.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7134.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8634.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8634.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8634.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8634.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7135.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7135.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7135.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7135.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/draconium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8635.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8635.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8635.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8635.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/draconium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7136.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7136.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7136.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7136.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/draconium_awakened.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8636.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8636.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8636.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8636.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/draconium_awakened.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7137.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7137.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7137.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7137.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/constantan.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8637.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8637.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8637.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8637.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/constantan.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7138.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7138.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7138.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7138.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/ardite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8638.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8638.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8638.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8638.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/ardite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7139.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7139.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7139.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7139.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/manyullyn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8639.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8639.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8639.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8639.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/manyullyn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7140.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7140.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7140.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7140.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/manasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8640.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8640.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8640.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8640.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/manasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7141.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7141.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7141.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7141.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/elven_elementium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8641.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8641.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8641.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8641.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/elven_elementium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7142.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7142.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7142.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7142.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/terrasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8642.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8642.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8642.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8642.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/terrasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7143.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7143.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7143.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7143.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/meteorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8643.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8643.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8643.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8643.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/meteorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7144.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7144.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7144.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7144.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/syrmorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8644.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8644.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8644.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8644.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/syrmorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7145.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7145.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7145.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7145.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/octine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8645.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8645.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8645.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8645.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/octine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7146.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7146.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7146.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7146.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/manganese.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8646.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8646.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8646.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8646.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/manganese.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7147.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7147.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7147.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7147.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/antimony.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8647.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8647.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8647.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8647.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/antimony.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7148.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7148.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7148.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7148.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/ultimet.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8648.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8648.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8648.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8648.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/ultimet.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7149.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7149.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7149.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7149.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/molybdenum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8649.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8649.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8649.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8649.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/molybdenum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7150.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7150.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7150.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7150.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/infinity.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8650.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8650.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8650.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8650.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/infinity.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7151.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7151.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7151.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7151.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/netherite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8651.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8651.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8651.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8651.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/netherite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7152.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7152.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7152.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7152.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8652.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8652.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8652.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8652.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7153.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7153.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7153.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7153.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/efrine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8653.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8653.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8653.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8653.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/efrine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7154.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7154.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7154.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7154.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/lumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8654.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8654.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8654.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8654.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/lumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7155.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7155.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7155.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7155.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/workers_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8655.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8655.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8655.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8655.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/workers_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7156.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7156.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7156.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7156.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/bismuth_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8656.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8656.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8656.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8656.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/bismuth_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7157.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7157.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7157.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7157.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/arsenic_copper.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8657.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8657.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8657.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8657.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/arsenic_copper.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7158.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7158.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7158.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7158.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/arsenic_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8658.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8658.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8658.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8658.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/arsenic_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7159.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7159.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7159.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7159.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bookshelf/palladium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8659.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8659.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8659.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8659.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_bottle_crate/palladium.json`

## B04 material bookshelf inherited wrench correction window (2026-10-13 04:00 UTC+8)

Existing B04 owner GPTdot adds one exact production path to the material bookshelves/bottle-crates phase after a source-confirmed independent review finding: `neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java`. This narrow window restores the inherited horizontal wrench target selection and 10000-work tool use for the 60 material and six existing wooden bookshelves, with regression coverage in the already claimed material native test file. Preserve source cover attachment/facing semantics; no general interaction framework or other product expansion. The 652-path phase becomes 653 product paths plus this CLAIMS coordination document (654 total). B01 remains PARTIAL/released; all other owners, shared windows and the no ACTIVE-package hard-cap rule remain unchanged.


## B04 Material Chest and Locker exact-path window (2026-10-13 04:34 UTC+8)

Existing B04 owner GPTdot, branch `b04/chest-locker-20261012`, frozen code base `58cfda486b9f6897d27fd48b7ea0c8b17cb53257`. Fresh main read before claim: `6225c5ef9d06be70e50ed846f4e811d9747e191c`. Exactly 680 product/source/test/resource/document paths below, plus this CLAIMS document (681 total). Only pinned Loader L132/L138 and its 60 metalset calls: 60 metal Chests + 60 ordinary Lockers; preserve other 1634 catalog rows, existing Safe120 and material/vanilla furniture. No reinforced wood Chest, Charging Locker, GT wood, B02 production, generic paint system or general framework expansion. Existing 54-slot/4-slot inventory and versioned save contracts stay in place. Source-exact tools, lid/openers, Locker six directions, 120 recipes, material visuals and per-slot 2/3 explosion loss are this stage's obligations. Historical item0177 and7300183 keep default64; paid incompatible covers survive privately for one-time recovery. The historical Locker's direct fullness comparator is an explicit compatibility exception; new59 ordinary Lockers do not expose direct fullness. Extender comparator mixin is untouched.

The two SideAttachment paths are limited to four running detectors1015/1016/1017/1019, correct ordinary-Locker running metrics, source tool wear/configuration and exact eligibility; no broad activation of catalog/generic cover behavior. Public generators/provider/provenance/derived artifacts are limited to these120 exact identities and corresponding generated text/accounting, preserving B10's in-flight families and all other code. B10's shared provider/generated registration is respected by disjoint target-family edits; any indivisible overlap must be reported before writing. B01 remains PARTIAL/released, no old ACTIVE hard cap is restored, no new B04 owner/row is created. Code is directly implemented by GPT in an isolated tree. The current material-furniture verification tree and sole JVM are reserved to their existing worker; this stage performs no Java/Gradle/datagen/native until explicit orchestration handoff. Actual client visual observation is waived by the user; automated model/resources and server validation remain required. Independent TCP multiplayer, upstream B02 manufacturing and generic spray/depaint remain separate real dependencies, not silently declared complete. Product code only task branch/draft PR and independent @Codex review; no merge and no whole-B04 closure.

- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `core/src/main/java/org/gt6modern/core/machine/MaterialChestLockerVariant.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/ChestLockerCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CatalogBlockTagsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogChestRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogLockerBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/DrawerLockerInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ChestInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MaterialChestOpeners.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialChestRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MassStorageRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialLockerModels.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentComponent.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogPinnedInputTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MaterialChestLockerVariantTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/ChestLockerCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/ChestLockerAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestMenuContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogDrawerLockerWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogLockerRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/ChestInteractionsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MaterialChestOpenersTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/MaterialChestRendererTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/MaterialLockerModelsTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogChestGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogChestLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogLockerSwapGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogLockerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerRestartGameTests.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/reports/B04-MATERIAL-CHEST-LOCKER-STAGE-2026-10-12.md`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/metal_colored.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/metal_plain.png`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `migration/generated/machine-catalog.json`
- `migration/generated/machine-catalog-summary.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/data/minecraft/tags/block/mineable/pickaxe.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/metal_chest_closed.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/locker_vertical.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `docs/reports/screenshots/visual-families-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/0177.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/0177.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/0177.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/0177.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/lead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7300183.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7300183.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7300183.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7300183.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/lead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/1.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/1.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/1.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/1.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/aluminium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7301.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7301.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7301.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7301.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/aluminium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/2.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/2.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/2.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/gold.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7302.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7302.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7302.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7302.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/gold.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/3.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/3.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/3.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/silver.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7303.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7303.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7303.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7303.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/silver.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/platinum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7304.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7304.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7304.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7304.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/platinum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/5.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/5.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/5.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/5.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/tin_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7305.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7305.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7305.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7305.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/tin_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/invar.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7306.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7306.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7306.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7306.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/invar.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/electrum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7307.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7307.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7307.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7307.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/electrum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/brass.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7308.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7308.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7308.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7308.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/brass.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/9.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/9.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/9.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/9.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7309.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7309.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7309.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7309.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/10.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/10.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/10.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/10.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7310.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7310.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7310.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7310.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/11.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/11.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/11.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/11.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/stainless_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7311.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7311.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7311.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7311.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/stainless_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/12.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/12.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/12.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/12.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/titanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7312.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7312.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7312.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7312.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/titanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/13.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/13.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/13.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/13.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/chromium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7313.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7313.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7313.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7313.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/chromium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/14.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/14.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/14.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/14.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/tungstensteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7314.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7314.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7314.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7314.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/tungstensteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/15.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/15.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/15.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/15.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/iridium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7315.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7315.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7315.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7315.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/iridium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/16.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/16.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/16.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/16.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/bismuth.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7316.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7316.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7316.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7316.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/bismuth.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/17.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/17.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/17.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/17.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/tungsten_carbide.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7317.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7317.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7317.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7317.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/tungsten_carbide.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/18.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/18.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/18.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/18.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/hsla_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7318.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7318.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7318.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7318.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/hsla_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/19.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/19.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/19.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/19.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/steel_galvanized.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7319.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7319.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7319.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7319.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/steel_galvanized.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/20.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/20.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/20.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/20.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/gilded_iron.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7320.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7320.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7320.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7320.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/gilded_iron.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/21.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/21.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/21.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/21.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/cobalt.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7321.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7321.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7321.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7321.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/cobalt.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/22.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/22.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/22.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/22.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/nickel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7322.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7322.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7322.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7322.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/nickel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/23.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/23.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/23.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/23.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/germanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7323.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7323.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7323.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7323.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/germanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/24.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/24.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/24.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/24.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/meteoric_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7324.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7324.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7324.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7324.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/meteoric_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/25.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/25.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/25.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/25.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/knightmetal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7325.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7325.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7325.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7325.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/knightmetal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/26.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/26.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/26.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/26.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/tungsten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7326.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7326.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7326.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7326.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/tungsten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/27.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/27.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/27.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/27.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/thaumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7327.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7327.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7327.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7327.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/thaumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/28.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/28.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/28.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/28.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/void_metal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7328.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7328.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7328.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7328.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/void_metal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/29.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/29.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/29.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/29.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/osmium_elemental.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7329.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7329.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7329.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7329.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/osmium_elemental.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/30.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/30.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/30.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/30.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/desh.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7330.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7330.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7330.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7330.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/desh.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/31.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/31.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/31.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/31.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/duranium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7331.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7331.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7331.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7331.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/duranium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/32.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/32.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/32.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/32.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/tritanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7332.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7332.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7332.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7332.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/tritanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/33.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/33.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/33.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/33.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/adamantium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7333.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7333.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7333.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7333.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/adamantium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/34.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/34.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/34.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/34.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7334.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7334.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7334.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7334.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/35.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/35.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/35.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/35.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/draconium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7335.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7335.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7335.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7335.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/draconium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/36.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/36.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/36.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/36.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/draconium_awakened.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7336.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7336.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7336.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7336.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/draconium_awakened.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/37.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/37.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/37.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/37.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/constantan.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7337.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7337.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7337.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7337.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/constantan.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/38.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/38.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/38.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/38.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/ardite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7338.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7338.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7338.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7338.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/ardite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/39.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/39.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/39.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/39.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/manyullyn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7339.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7339.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7339.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7339.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/manyullyn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/40.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/40.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/40.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/40.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/manasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7340.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7340.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7340.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7340.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/manasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/41.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/41.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/41.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/41.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/elven_elementium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7341.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7341.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7341.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7341.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/elven_elementium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/42.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/42.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/42.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/42.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/terrasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7342.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7342.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7342.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7342.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/terrasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/43.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/43.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/43.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/43.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/meteorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7343.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7343.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7343.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7343.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/meteorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/44.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/44.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/44.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/44.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/syrmorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7344.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7344.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7344.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7344.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/syrmorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/45.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/45.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/45.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/45.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/octine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7345.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7345.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7345.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7345.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/octine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/46.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/46.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/46.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/46.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/manganese.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7346.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7346.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7346.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7346.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/manganese.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/47.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/47.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/47.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/47.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/antimony.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7347.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7347.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7347.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7347.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/antimony.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/48.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/48.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/48.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/48.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/ultimet.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7348.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7348.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7348.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7348.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/ultimet.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/49.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/49.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/49.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/49.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/molybdenum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7349.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7349.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7349.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7349.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/molybdenum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/50.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/50.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/50.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/50.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/infinity.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7350.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7350.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7350.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7350.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/infinity.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/51.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/51.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/51.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/51.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/netherite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7351.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7351.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7351.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7351.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/netherite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/52.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/52.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/52.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/52.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7352.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7352.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7352.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7352.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/53.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/53.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/53.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/53.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/efrine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7353.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7353.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7353.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7353.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/efrine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/54.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/54.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/54.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/54.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/lumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7354.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7354.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7354.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7354.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/lumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/55.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/55.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/55.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/55.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/workers_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7355.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7355.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7355.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7355.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/workers_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/56.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/56.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/56.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/56.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/bismuth_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7356.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7356.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7356.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7356.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/bismuth_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/57.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/57.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/57.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/57.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/arsenic_copper.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7357.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7357.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7357.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7357.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/arsenic_copper.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/58.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/58.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/58.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/58.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/arsenic_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7358.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7358.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7358.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7358.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/arsenic_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/59.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/59.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/59.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/59.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_chest/palladium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7359.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7359.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7359.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7359.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_locker/palladium.json`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MechanicalSafeHarvest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/tool/ToolItemStateAdapter.java`
- `core/src/main/java/org/gt6modern/core/machine/tool/ToolActionCatalog.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CompleteMaterialAppearance.java`
- `core/src/main/java/org/gt6modern/core/machine/MaterialStorageVariant.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialBookshelfModels.java`
- `core/src/main/java/org/gt6modern/core/attachment/AttachmentMetrics.java`
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Items.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6BlockEntities.java`
- `docs/COORDINATION/CLAIMS.md（本规划不写；父任务开工前自行登记现B04行）`


## B04 Chest/Locker exact existing asset-test correction (2026-10-13 04:44 UTC+8)

The existing B04 owner GPTdot adds exactly one product-test path: `neoforge/src/test/java/org/gt6modern/neoforge/data/MachineBlockAssetsProviderTest.java`. Its historical7300183 assertion explicitly expected untinted colored faces; the source-confirmed normal Locker colored layer now requires tint0. Change only that identity's expected tint, preserving4000185 and all unrelated assertions. The material Chest/Locker stage is now681 product paths plus CLAIMS (682 total). No production, provider, B10 family or other window is expanded. All prior ownership, B01 PARTIAL/released state and the no ACTIVE-package hard-cap rule remain unchanged.


## B04 Chest/Locker exact catalog-count fixture correction (2026-10-13 04:45 UTC+8)

After a complete relevant catalog/identity/translation/Locker-type test-source scan against frozen parent58cfda486, existing B04 owner GPTdot adds exactly `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`: only its two catalog-size assertions change1636→1754 for the118 added Chest/Locker identities. All unrelated energy/solar/runtime assertions remain unchanged. This is the only additional uncovered count fixture found by that scan; the already listed generator, B00 identity, item-audit, translations and Chest/Locker fixtures carry the remaining stage-specific updates. Stage scope is now682 product paths plus CLAIMS (683 total). No new production behavior/window or ownership change.

## B04 GT native wood Bookshelves and Bottle Crates exact-path window (2026-10-13 05:36 UTC+8)

Existing B04 owner GPTdot; task branch `b04/native-wood-20261012`; frozen code base `080cb0fdeed8735cc8ef6c778445e86c2b82ffde` (tree `53a00351a2e913148b8fc266b2e01a7098f358a2`). Exactly 208 product/source/test/resource/document paths below, plus this CLAIMS document (209 total). No new package or second owner is created. B01 remains PARTIAL with its released windows; ACTIVE remains B04 and B10, with no repository-wide numeric cap restored.

Scope is exactly17 GT-owned wood identities in each of Bookshelf and Bottle Crate:34 products and33 new registry identities. Dead bookshelf retains7900227/default64; the legacy7800228 index200 foreign Beech row and item remain unchanged and are not activated by this family; Blue Spruce index239 uses7839/8939. Source Loader L181/L182/L183/L184 is preserved per identity. Existing17 CC0 planks textures are byte-identical to pinned legacy source; no new PNG is authorized. Native component-backed planks recipes, source tools/bolt/glue semantics, inherited runtime interactions, precise assets/text, versioned lifecycle and real-server evidence are included. Upstream B02/B06 plank manufacture/place/harvest fidelity is an explicit provider boundary, not claimed as passed.

Shared source/generator/model/locale/provenance consumers are restricted to these34 exact identities and their deterministic derived outputs, retaining all B10 work and other B04 stages byte-for-byte outside required shared edits. MachineBlockEntity, MachineBlock, Gt6Blocks/Gt6Items, Gt6Client, renderers, BottleCratePortable production and the upstream wood providers remain read-only. No paint framework, wooden Chest/Drawer, logistics or optional cross-mod expansion. Formal JVM generation/tests are serialized by the parent after Chest/Locker validation; do not mutate its frozen tree. User-waived actual client visual observation does not waive automatic models/resources or server verification. Stage publication waits for the authorized true parent draft chain and does not bypass the pending Safe publication decision with a mixed PR. No merge or B04-complete claim is authorized here.

- `core/src/main/java/org/gt6modern/core/machine/NativeWoodStorageVariant.java`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBottleCrateRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/item/Gt6ItemStateAudit.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/BookshelfCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/BottleCrateCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CatalogBlockTagsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `core/src/test/java/org/gt6modern/core/machine/NativeWoodStorageVariantTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/NativeWoodStorageAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/NativeWoodStorageCraftingRecipeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/BottleCratePortableTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04NativeWoodStorageAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04NativeWoodStorageGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04NativeWoodStorageLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04NativeWoodStorageRestartGameTests.java`
- `migration/generated/machine-catalog.json`
- `migration/generated/machine-catalog-summary.json`
- `migration/resolutions/006-t127e-machines.json`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7006.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7006.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/rubberwood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8706.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8706.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8706.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8706.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/rubberwood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7007.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7007.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/maple.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8707.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8707.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8707.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8707.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/maple.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7037.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7037.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/willow.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8737.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8737.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8737.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8737.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/willow.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7038.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7038.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/blue_mahoe.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8738.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8738.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8738.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8738.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/blue_mahoe.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7039.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7039.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/hazel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8739.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8739.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8739.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8739.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/hazel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7097.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7097.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7097.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7097.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/cinnamon.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8797.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8797.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8797.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8797.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/cinnamon.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7098.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7098.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7098.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7098.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/coconut.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8798.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8798.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8798.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8798.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/coconut.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7099.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7099.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7099.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7099.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/rainbowood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8799.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8799.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8799.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8799.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/rainbowood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7054.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7054.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/compressed_wood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8754.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8754.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8754.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8754.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/compressed_wood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7055.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7055.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/wood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8755.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8755.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8755.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8755.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/wood.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7062.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7062.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7062.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7062.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/treated.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8762.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8762.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8762.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8762.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/treated.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7063.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7063.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7063.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7063.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/crate.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8763.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8763.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8763.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8763.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/crate.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7900227.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7900227.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7900227.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7900227.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/dead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8800.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8800.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8800.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8800.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/dead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7901.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7901.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7901.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7901.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/rotten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8801.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8801.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8801.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8801.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/rotten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7902.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7902.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7902.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7902.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/mossy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8802.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8802.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8802.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8802.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/mossy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7903.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7903.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7903.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7903.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/frozen.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8803.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8803.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8803.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8803.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/frozen.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7839.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/7839.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/7839.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/7839.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bookshelf/blue_spruce.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8939.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8939.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8939.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8939.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/bottle_crate/blue_spruce.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/data/minecraft/tags/block/mineable/axe.json`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/reports/B04-NATIVE-WOOD-STORAGE-2026-10-12.md`

### B04 native wood exact derived-accounting and stack-fixture addition (2026-10-13 05:39 UTC+8)

Same owner and stage; six necessary exact paths are added to the208-path window (214 product paths plus CLAIMS =215). StarterMachineVariantTranslationTest retains all assertions while changing1735→1768 for33 new IDs. The three reviewed-content accounting files are only the existing generator's direct bilingual-count/digest outputs. The visual-family manifest is only the existing official script's deterministic output; no visual-completion status or algorithm changes. CatalogChestWorldHostTest's all-storage stack expectation gains the exact native identity mapping, preserving Dead7900227/default64 and foreign7800228/default64. Scanning current catalog1754/count1735/408 and furniture identity/type consumers found all other necessary current count/source-hash updates already within the original scope. Hash expectations must be derived from the frozen parent after excluding only the newly expanded34 set, with a stronger1753-row unchanged-parent gate; no other family's assertions are weakened.

- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `docs/reports/screenshots/visual-families-manifest.json`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`


## B04 Reinforced Wood Chest exact-path window (2026-10-13 06:16 UTC+8)

Owner remains GPTdot on the existing B04 ACTIVE row; this is the finite L133 reinforced wooden Chest stage, not a new package. Planned task branch `agent/dot/b04-reinforced-wood-chests`; direct implementation parent is the in-flight GT native wood candidate `52fc4e8305b27413499fb8d88876e60a32f6cce5`, inheriting its actual final corrections before validation/publication. Its Chest/Locker ancestor is `f548b9c3a2d75c35e60e54ad201927b6507e1664`. Preparation and scope registration only until the parent releases inode capacity and the implementation window; no JVM may start without the parent's single-lane approval. Existing live trees are read-only to this worker. Publishing must preserve the real parent chain and may not bypass the pending Safe cancellation decision through a mixed PR.

Scope: exactly 60 L133 products (source IDs500–559), 59 new identities; legacy modern `500178` retains legitimate stack64 and paid-cover recovery-only data. Reuse the existing54-slot Chest runtime/menu/lid/tool/explosion path; no new runtime, schema, generic material framework or repainting. Source runtime fire/spread is150 for all60: the declaration UNBURNABLE?0:100 is not consumed by Chest's Base05→Root inheritance. Catalog/source evidence preserves12 declared0 and48 declared100 separately. Wood hardness/resistance are half the paired metal values; axe0/wood sound and hand harvest must not inherit metal requiresCorrectToolForDrops. Crafting C accepts exactly vanilla chest and trapped_chest; ANY.W ring/stick slots independently allow W/TungstenSintered mixtures. No Drawer, MassStorage, GT native-wood expansion, B02 upstream manufacture or external providers.

The 350 exact product/test/derived paths below plus this CLAIMS document form a 351-path window. Shared generators, assets, tags, translations and aggregate docs are limited to this family; preserve concurrent GT native-wood/Chest/Locker changes and B10 public-presentation semantics. The parent's integration controls shared-file writes and inherited fixes; no other worktree may be overwritten. B01 remains PARTIAL with its prior window released; no ACTIVE-count hard cap is reinstated. All existing board rows and owners remain unchanged. Automatic resource/model gates, true acquisition/native lifecycle, three-process/two-restart evidence, and final test/build/full native acceptance remain required; the client visual waiver is not a claim of observed visuals or TCP multiplayer. No merge or B04 completion is authorized by this entry.

- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `core/src/main/java/org/gt6modern/core/machine/MaterialChestLockerVariant.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/ChestLockerCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialChestRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CatalogBlockTagsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogPinnedInputTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MaterialChestLockerVariantTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/ChestLockerCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/ChestLockerAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/MaterialChestRendererTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/ChestInteractionsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MaterialChestOpenersTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogChestGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogChestLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ReinforcedWoodChestAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ReinforcedWoodChestGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ReinforcedWoodChestLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ReinforcedWoodChestRestartGameTests.java`
- `core/src/test/java/org/gt6modern/core/machine/ReinforcedWoodChestSourceContractTest.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/reports/B04-REINFORCED-WOOD-CHEST-STAGE-2026-10-12.md`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/wood_colored.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/wood_plain.png`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `migration/generated/machine-catalog.json`
- `migration/generated/machine-catalog-summary.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/data/minecraft/tags/block/mineable/axe.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/wood_chest_closed.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `docs/reports/screenshots/visual-families-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/500178.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/500178.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/500178.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/500178.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/lead.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/501.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/501.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/501.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/501.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/aluminium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/502.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/502.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/502.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/502.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/gold.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/503.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/503.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/503.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/503.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/silver.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/504.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/504.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/504.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/504.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/platinum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/505.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/505.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/505.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/505.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/tin_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/506.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/506.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/506.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/506.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/invar.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/507.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/507.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/507.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/507.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/electrum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/508.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/508.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/508.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/508.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/brass.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/509.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/509.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/509.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/509.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/510.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/510.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/510.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/510.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/511.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/511.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/511.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/511.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/stainless_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/512.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/512.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/512.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/512.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/titanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/513.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/513.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/513.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/513.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/chromium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/514.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/514.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/514.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/514.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/tungstensteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/515.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/515.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/515.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/515.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/iridium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/516.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/516.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/516.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/516.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/bismuth.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/517.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/517.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/517.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/517.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/tungsten_carbide.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/518.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/518.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/518.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/518.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/hsla_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/519.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/519.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/519.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/519.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/steel_galvanized.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/520.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/520.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/520.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/520.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/gilded_iron.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/521.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/521.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/521.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/521.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/cobalt.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/522.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/522.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/522.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/522.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/nickel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/523.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/523.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/523.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/523.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/germanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/524.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/524.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/524.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/524.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/meteoric_steel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/525.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/525.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/525.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/525.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/knightmetal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/526.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/526.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/526.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/526.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/tungsten.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/527.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/527.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/527.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/527.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/thaumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/528.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/528.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/528.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/528.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/void_metal.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/529.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/529.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/529.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/529.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/osmium_elemental.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/530.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/530.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/530.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/530.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/desh.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/531.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/531.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/531.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/531.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/duranium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/532.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/532.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/532.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/532.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/tritanium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/533.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/533.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/533.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/533.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/adamantium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/534.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/534.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/534.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/534.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/535.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/535.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/535.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/535.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/draconium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/536.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/536.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/536.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/536.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/draconium_awakened.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/537.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/537.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/537.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/537.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/constantan.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/538.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/538.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/538.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/538.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/ardite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/539.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/539.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/539.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/539.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/manyullyn.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/540.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/540.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/540.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/540.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/manasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/541.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/541.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/541.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/541.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/elven_elementium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/542.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/542.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/542.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/542.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/terrasteel.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/543.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/543.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/543.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/543.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/meteorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/544.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/544.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/544.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/544.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/syrmorite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/545.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/545.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/545.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/545.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/octine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/546.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/546.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/546.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/546.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/manganese.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/547.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/547.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/547.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/547.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/antimony.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/548.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/548.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/548.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/548.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/ultimet.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/549.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/549.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/549.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/549.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/molybdenum.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/550.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/550.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/550.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/550.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/infinity.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/551.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/551.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/551.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/551.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/netherite.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/552.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/552.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/552.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/552.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/553.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/553.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/553.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/553.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/efrine.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/554.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/554.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/554.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/554.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/lumium.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/555.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/555.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/555.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/555.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/workers_alloy.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/556.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/556.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/556.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/556.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/bismuth_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/557.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/557.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/557.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/557.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/arsenic_copper.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/558.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/558.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/558.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/558.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/arsenic_bronze.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/559.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/559.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/559.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/559.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/reinforced_wood_chest/palladium.json`
- `docs/COORDINATION/CLAIMS.md`


Reinforced wooden Chest count-fixture addition (2026-10-13 07:00 UTC+8): `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java` is added to this same stage, only its two catalog count expectations 1787→1846. Drawer/Mass later inherits this validated parent before its own 1964 expectations; no cross-worktree overwrite.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`

## B04 Drawer＋Standard MassStorage 120产品独占窗口 — 2026-10-13 06:57 UTC+8

Owner GPTdot；B04保持ACTIVE，B01保持PARTIAL；分支 `codex/b04-drawer-mass-storage-20261012`，源码父 `915b8d38`（继承 `9a308a9b99867b6ac848e0e63dea0c119df68052`）。同一B04 owner在独立稀疏工作树实施60 Drawer＋60 Standard、118新身份，最终父1846→1964；保留所有前序在途窗口与成果。共享生产文件由本阶段集成者唯一写入；与强化木树独立，最终按其已验证提交串行继承生成物。当前只允许源码与静态检查，Java/Gradle/datagen/native仍等待父移交唯一JVM窗口。精确范围如下，生成路径仅这120身份与60材质；不重写库存系统、不合并PR。外部代码发布仍待父解除已知父链阻塞。

- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `docs/COORDINATION/CLAIMS.md`
- `docs/reports/screenshots/visual-families-manifest.json`
- `migration/generated/localization-qa.json`
- `migration/generated/machine-catalog-summary.json`
- `migration/generated/machine-catalog.json`
- `migration/generated/reviewed-content-manifest.json`
- `migration/resolutions/006-t127e-machines.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4000185.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4001.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4002.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4003.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4004.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4005.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4006.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4007.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4008.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4009.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4010.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4011.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4012.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4013.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4014.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4015.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4016.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4017.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4018.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4019.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4020.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4021.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4022.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4023.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4024.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4025.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4026.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4027.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4028.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4029.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4030.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4031.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4032.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4033.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4034.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4035.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4036.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4037.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4038.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4039.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4040.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4041.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4042.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4043.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4044.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4045.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4046.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4047.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4048.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4049.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4050.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4051.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4052.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4053.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4054.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4055.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4056.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4057.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4058.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4059.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6000186.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6001.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6002.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6003.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6004.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6005.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6006.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6007.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6008.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6009.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6010.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6011.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6012.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6013.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6014.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6015.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6016.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6017.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6018.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6019.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6020.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6021.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6022.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6023.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6024.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6025.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6026.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6027.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6028.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6029.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6030.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6031.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6032.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6033.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6034.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6035.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6036.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6037.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6038.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6039.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6040.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6041.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6042.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6043.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6044.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6045.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6046.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6047.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6048.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6049.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6050.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6051.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6052.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6053.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6054.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6055.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6056.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6057.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6058.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6059.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4000185.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/4059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6000186.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/6059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/drawer_vertical.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4000185.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/4059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6000186.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/6059.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4000185.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4001.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4002.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4003.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4004.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4005.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4006.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4007.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4008.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4009.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4010.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4011.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4012.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4013.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4014.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4015.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4016.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4017.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4018.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4019.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4020.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4021.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4022.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4023.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4024.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4025.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4026.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4027.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4028.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4029.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4030.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4031.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4032.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4033.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4034.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4035.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4036.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4037.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4038.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4039.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4040.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4041.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4042.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4043.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4044.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4045.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4046.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4047.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4048.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4049.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4050.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4051.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4052.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4053.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4054.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4055.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4056.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4057.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4058.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/4059.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6000186.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6001.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6002.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6003.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6004.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6005.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6006.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6007.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6008.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6009.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6010.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6011.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6012.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6013.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6014.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6015.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6016.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6017.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6018.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6019.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6020.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6021.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6022.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6023.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6024.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6025.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6026.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6027.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6028.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6029.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6030.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6031.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6032.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6033.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6034.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6035.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6036.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6037.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6038.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6039.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6040.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6041.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6042.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6043.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6044.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6045.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6046.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6047.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6048.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6049.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6050.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6051.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6052.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6053.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6054.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6055.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6056.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6057.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6058.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/6059.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/adamantium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/aluminium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/antimony.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/ardite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/arsenic_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/arsenic_copper.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/bismuth.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/bismuth_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/brass.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/chromium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/cobalt.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/constantan.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/desh.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/draconium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/draconium_awakened.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/duranium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/efrine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/electrum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/elven_elementium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/germanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/gilded_iron.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/gold.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/hsla_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/infinity.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/invar.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/iridium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/knightmetal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/lead.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/lumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/manasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/manganese.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/manyullyn.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/meteoric_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/meteorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/molybdenum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/netherite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/nickel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/octine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/osmium_elemental.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/palladium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/platinum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/silver.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/stainless_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/steel_galvanized.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/syrmorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/terrasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/thaumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/tin_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/titanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/tritanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/tungsten.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/tungsten_carbide.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/tungstensteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/ultimet.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/void_metal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_drawer/workers_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/adamantium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/aluminium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/antimony.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/ardite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/arsenic_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/arsenic_copper.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/bismuth.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/bismuth_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/brass.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/chromium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/cobalt.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/constantan.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/desh.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/draconium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/draconium_awakened.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/duranium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/efrine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/electrum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/elven_elementium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/germanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/gilded_iron.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/gold.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/hsla_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/infinity.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/invar.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/iridium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/knightmetal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/lead.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/lumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/manasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/manganese.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/manyullyn.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/meteoric_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/meteorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/molybdenum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/netherite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/nickel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/octine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/osmium_elemental.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/palladium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/platinum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/silver.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/stainless_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/steel_galvanized.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/syrmorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/terrasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/thaumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/tin_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/titanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/tritanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/tungsten.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/tungsten_carbide.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/tungstensteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/ultimet.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/void_metal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/standard_mass_storage/workers_alloy.json`

Drawer/Mass necessary old-family count fixtures (2026-10-13 07:04 UTC+8): only 19→78 assertions, reflecting 59 added Standard variants. Existing runtime filtering and all assertions are preserved. This adds two product paths to the finite window (612 product paths plus CLAIMS, 613 total).
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04MassStorageHostWiringTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MassStorageDisplaySyncTest.java`

Drawer/Mass path-list correction (2026-10-13 07:11 UTC+8): initial extraction incorrectly omitted uppercase Java class/document filenames from the approved implementation handoff. The following 49 already-planned paths complete the exact scope; no new feature or owner is added. Correct deduplicated window: 661 product/source/test/generated/document paths plus CLAIMS = 662. Earlier 611/613 figures were incomplete and are superseded. Existing source edits are within this approved handoff set; subsequent edits resume after this corrected list is committed and read back.
- `core/src/main/java/org/gt6modern/core/machine/MaterialDrawerMassVariant.java`
- `core/src/main/java/org/gt6modern/core/machine/storage/CompartmentDrawerLayout.java`
- `core/src/test/java/org/gt6modern/core/machine/DrawerMassSourceContractTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MaterialDrawerMassVariantTest.java`
- `core/src/test/java/org/gt6modern/core/machine/storage/CompartmentDrawerLayoutTest.java`
- `docs/DECISIONS.md`
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`
- `docs/reports/B04-DRAWER-STANDARD-MASS-STAGE-2026-10-12.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MassStorageDisplayFormat.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MassStorageRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialLockerModels.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/DrawerMassCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogDrawerBoundaryGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogDrawerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogDrawerMenuGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogDrawerToolGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04DrawerMassAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04DrawerMassGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04DrawerMassLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04DrawerMassRestartGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogDrawerBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogDrawerRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/DrawerLockerInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/MassStorageDisplayFormatTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/DrawerMassAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/DrawerMassCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MachineBlockAssetsProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MassStorageColorRegistrationTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogDrawerLockerWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogDrawerRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/DrawerMassPhysicalContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogPinnedInputTest.java`

Drawer/Mass item-state audit fixture (2026-10-13 07:13 UTC+8): add only `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`, the existing STATELESS_MACHINE_BLOCK count expression gains 118 to reflect this finite family under the unchanged production classification. Preserve the full registered==declared set-equality guard. Deduplicated window is now 662 product/source/test/generated/document paths plus CLAIMS = 663.
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`

Drawer/Mass official locale-derived outputs (2026-10-13 07:18 UTC+8): add the two exact paths below, only actual output of the existing official datagen/reviewed-content generators for this family's 120 replayable names. Preserve all inherited keys and unrelated reconciliation fields; do not hand-edit counts or alter generation algorithms. The current B10 shared-window hold and parent-owned JVM lane remain in force. Deduplicated scope: 664 product/source/test/generated/document paths plus CLAIMS = 665.
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `migration/generated/community-translation-reconciliation.json`

Drawer/Mass shared presentation handoff (2026-10-13 07:19 UTC+8): parent confirmed the existing B10 author coordination at https://github.com/gt6-modern/gt6-modern/pull/378#discussion_r4235648593 (hunk-wise coexistence), https://github.com/gt6-modern/gt6-modern/pull/378#discussion_r4235663087 (B00/B04 priority, B10 rebases), and https://github.com/gt6-modern/gt6-modern/pull/378#discussion_r4235897567 (combined verification). Independent exact-head checks found #399 laser S4 and #400 finite multiblock S9 mappings do not overlap this family; preserve those changes and their separate provenance appendices. #383 changes the generic s9 facing path to horizontal and removes up/down from the two old representatives. This B04 stage uses an earlier precise MaterialDrawerMassVariant branch: all60 Drawers use their source six-facing blockstates and all60 Standard products remain horizontal, so future hunk integration must retain #383's generic behavior without routing Drawers through it. No whole-file replacement, B10 author-branch write, or PR merge is authorized. These exact source/derived paths are released for this B04 stage; the JVM/datagen lane is still held until the parent explicitly transfers it.

B04 source explosion-trash correction (2026-10-13 07:26 UTC+8): a newly verified Base05Inventories.onExploded → CS.GarbageGT.trash chain proves selected valid whole stacks enter the existing global garbage pool before clearing, rather than being destroyed. Correct Drawer within its existing scope, and narrowly expand already-claimed MachineBlockEntity.applyChestLockerExplosion for the three exact MaterialChestLockerVariant families (metal Chest L132, reinforced wood Chest L133, ordinary Locker L138), after verifying no overriding explosion callback in their full inheritance paths. Reuse EnderGarbageItemPool world ownership, component identity, source blacklist and INT_MAX saturation; no new pool/schema/protocol. MassStorage's explicit slotKill(1) and Safe overrides are excluded. Prior source-only/targeted PASS evidence does not establish the corrected contract. Only the current Drawer/Mass candidate changes; the active reinforced Chest tree is untouched. Add three exact regression paths below, preserving historical GameTest IDs; tests must verify real world-pool credit, once-only behavior and recovery/persistence consumers. Deduplicated window: 667 product/source/test/generated/document paths plus CLAIMS = 668.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/ChestInteractionsTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ReinforcedWoodChestLifecycleGameTests.java`


## B04 Material Hopper and Queue Hopper exact-path window (2026-10-13 07:34 UTC+8)

同一 B04 owner GPTdot 的完整60材质 Hopper＋60 Queue阶段，独立分支 `agent/gptdot/b04-material-hopper-queue-20261012`，固定生产父 `62faccb800efc52caef76165b351384e287ec969`，含强化木最终及已修正的全局垃圾池接线；Drawer/Mass最终回归与1964正式生成在途，交接后继承最终父，不以1846作最终oracle。120产品118新身份，1964→2082，旧8000190/8200191保64，其余16。精确1248产品/测试/文档/有限派生路径，另CLAIMS共1249；独立稀疏树无generated全量checkout。先源码/静态，当前唯一重型JVM仍Drawer/Mass，未经父明确交接不跑Java/Gradle/datagen/native。复用Hopper既有运行时/传输/世界/菜单/保存合同，品质显式0、真实chest/trapped_chest/源工具配方、ANY.W逐格合法混用、120材质tint及仅colored GLOWING、六向消费者和真实池→Dump守恒。12PNG只读复用，不改全局池机制/其他产品族。B10 #378既有协调 discussion_r4235648593、r4235663087、r4235897567继续有效：B00/B04优先、B10 rebase，shared入口精确hunk保双方；Hopper使用专用六向分派，不引入#383通用水平或其它族hunks。B01 PARTIAL、B10状态与窗口及B04单owner不变；不恢复全仓3ACTIVE上限。Safe发布阻塞未解除前不得推产品分支/草稿PR，不绕真实父链、不合并、不关闭B04。有限1200生成路径已与原计划完整bullet集合独立核对，保留大写Java类名；其它条件路径须先登记。

- `core/src/main/java/org/gt6modern/core/machine/MaterialHopperVariant.java`
- `core/src/main/java/org/gt6modern/core/machine/storage/HopperProfile.java`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`
- `core/src/test/java/org/gt6modern/core/machine/HopperSourceContractTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MaterialHopperVariantTest.java`
- `core/src/test/java/org/gt6modern/core/machine/storage/HopperProfileTest.java`
- `docs/DECISIONS.md`
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`
- `docs/reports/B04-MATERIAL-HOPPER-QUEUE-STAGE-2026-10-12.md`
- `docs/reports/screenshots/visual-families-manifest.json`
- `docs/topics/ASSET_PROVENANCE.md`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/machine-catalog-summary.json`
- `migration/generated/machine-catalog.json`
- `migration/generated/reviewed-content-manifest.json`
- `migration/resolutions/006-t127e-machines.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8000190.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8001.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8002.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8003.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8004.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8005.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8006.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8007.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8008.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8009.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8010.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8011.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8012.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8013.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8014.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8015.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8016.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8017.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8018.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8019.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8020.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8021.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8022.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8023.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8024.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8025.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8026.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8027.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8028.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8029.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8030.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8031.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8032.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8033.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8034.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8035.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8036.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8037.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8038.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8039.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8040.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8041.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8042.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8043.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8044.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8045.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8046.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8047.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8048.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8049.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8050.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8051.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8052.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8053.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8054.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8055.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8056.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8057.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8058.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8059.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8200191.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8201.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8202.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8203.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8204.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8205.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8206.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8207.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8208.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8209.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8210.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8211.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8212.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8213.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8214.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8215.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8216.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8217.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8218.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8219.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8220.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8221.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8222.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8223.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8224.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8225.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8226.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8227.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8228.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8229.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8230.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8231.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8232.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8233.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8234.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8235.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8236.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8237.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8238.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8239.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8240.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8241.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8242.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8243.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8244.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8245.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8246.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8247.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8248.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8249.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8250.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8251.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8252.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8253.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8254.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8255.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8256.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8257.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8258.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/8259.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8000190.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8000190_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8000190_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8000190_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8000190_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8000190_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8001_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8001_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8001_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8001_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8001_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8002_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8002_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8002_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8002_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8002_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8003_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8003_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8003_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8003_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8003_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8004_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8004_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8004_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8004_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8004_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8005_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8005_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8005_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8005_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8005_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8006_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8006_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8006_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8006_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8006_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8007_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8007_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8007_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8007_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8007_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8008_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8008_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8008_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8008_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8008_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8009_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8009_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8009_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8009_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8009_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8010_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8010_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8010_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8010_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8010_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8011_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8011_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8011_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8011_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8011_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8012_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8012_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8012_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8012_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8012_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8013_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8013_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8013_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8013_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8013_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8014_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8014_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8014_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8014_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8014_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8015_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8015_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8015_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8015_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8015_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8016_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8016_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8016_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8016_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8016_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8017_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8017_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8017_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8017_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8017_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8018_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8018_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8018_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8018_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8018_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8019_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8019_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8019_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8019_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8019_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8020_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8020_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8020_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8020_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8020_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8021_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8021_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8021_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8021_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8021_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8022_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8022_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8022_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8022_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8022_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8023_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8023_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8023_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8023_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8023_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8024_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8024_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8024_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8024_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8024_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8025_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8025_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8025_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8025_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8025_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8026_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8026_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8026_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8026_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8026_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8027_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8027_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8027_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8027_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8027_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8028_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8028_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8028_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8028_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8028_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8029_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8029_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8029_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8029_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8029_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8030_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8030_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8030_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8030_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8030_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8031_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8031_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8031_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8031_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8031_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8032_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8032_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8032_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8032_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8032_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8033_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8033_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8033_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8033_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8033_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8034_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8034_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8034_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8034_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8034_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8035_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8035_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8035_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8035_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8035_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8036_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8036_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8036_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8036_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8036_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8037_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8037_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8037_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8037_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8037_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8038_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8038_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8038_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8038_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8038_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8039_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8039_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8039_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8039_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8039_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8040_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8040_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8040_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8040_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8040_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8041_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8041_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8041_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8041_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8041_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8042_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8042_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8042_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8042_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8042_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8043_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8043_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8043_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8043_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8043_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8044_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8044_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8044_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8044_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8044_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8045_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8045_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8045_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8045_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8045_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8046_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8046_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8046_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8046_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8046_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8047_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8047_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8047_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8047_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8047_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8048_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8048_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8048_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8048_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8048_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8049_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8049_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8049_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8049_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8049_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8050_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8050_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8050_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8050_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8050_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8051_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8051_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8051_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8051_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8051_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8052_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8052_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8052_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8052_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8052_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8053_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8053_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8053_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8053_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8053_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8054_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8054_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8054_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8054_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8054_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8055_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8055_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8055_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8055_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8055_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8056_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8056_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8056_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8056_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8056_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8057_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8057_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8057_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8057_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8057_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8058_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8058_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8058_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8058_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8058_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8059_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8059_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8059_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8059_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8059_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8200191.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8200191_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8200191_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8200191_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8200191_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8200191_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8201.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8201_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8201_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8201_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8201_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8201_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8202.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8202_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8202_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8202_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8202_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8202_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8203.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8203_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8203_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8203_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8203_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8203_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8204.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8204_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8204_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8204_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8204_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8204_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8205.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8205_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8205_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8205_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8205_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8205_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8206.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8206_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8206_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8206_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8206_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8206_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8207.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8207_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8207_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8207_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8207_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8207_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8208.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8208_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8208_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8208_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8208_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8208_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8209.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8209_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8209_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8209_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8209_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8209_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8210.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8210_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8210_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8210_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8210_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8210_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8211.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8211_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8211_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8211_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8211_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8211_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8212.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8212_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8212_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8212_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8212_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8212_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8213.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8213_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8213_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8213_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8213_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8213_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8214.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8214_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8214_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8214_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8214_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8214_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8215.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8215_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8215_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8215_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8215_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8215_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8216.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8216_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8216_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8216_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8216_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8216_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8217.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8217_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8217_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8217_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8217_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8217_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8218.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8218_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8218_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8218_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8218_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8218_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8219.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8219_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8219_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8219_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8219_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8219_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8220.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8220_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8220_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8220_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8220_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8220_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8221.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8221_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8221_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8221_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8221_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8221_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8222.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8222_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8222_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8222_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8222_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8222_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8223.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8223_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8223_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8223_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8223_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8223_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8224.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8224_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8224_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8224_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8224_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8224_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8225.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8225_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8225_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8225_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8225_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8225_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8226.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8226_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8226_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8226_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8226_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8226_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8227.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8227_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8227_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8227_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8227_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8227_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8228.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8228_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8228_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8228_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8228_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8228_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8229.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8229_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8229_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8229_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8229_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8229_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8230.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8230_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8230_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8230_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8230_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8230_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8231.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8231_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8231_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8231_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8231_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8231_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8232.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8232_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8232_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8232_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8232_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8232_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8233.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8233_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8233_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8233_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8233_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8233_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8234.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8234_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8234_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8234_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8234_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8234_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8235.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8235_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8235_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8235_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8235_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8235_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8236.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8236_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8236_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8236_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8236_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8236_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8237.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8237_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8237_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8237_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8237_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8237_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8238.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8238_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8238_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8238_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8238_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8238_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8239.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8239_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8239_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8239_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8239_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8239_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8240.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8240_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8240_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8240_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8240_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8240_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8241.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8241_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8241_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8241_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8241_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8241_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8242.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8242_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8242_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8242_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8242_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8242_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8243.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8243_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8243_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8243_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8243_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8243_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8244.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8244_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8244_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8244_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8244_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8244_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8245.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8245_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8245_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8245_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8245_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8245_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8246.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8246_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8246_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8246_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8246_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8246_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8247.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8247_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8247_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8247_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8247_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8247_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8248.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8248_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8248_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8248_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8248_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8248_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8249.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8249_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8249_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8249_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8249_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8249_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8250.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8250_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8250_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8250_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8250_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8250_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8251.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8251_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8251_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8251_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8251_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8251_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8252.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8252_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8252_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8252_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8252_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8252_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8253.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8253_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8253_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8253_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8253_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8253_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8254.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8254_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8254_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8254_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8254_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8254_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8255.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8255_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8255_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8255_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8255_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8255_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8256.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8256_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8256_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8256_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8256_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8256_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8257.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8257_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8257_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8257_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8257_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8257_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8258.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8258_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8258_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8258_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8258_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8258_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8259.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8259_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8259_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8259_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8259_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/8259_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8000190.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8002.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8003.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8004.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8005.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8006.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8007.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8008.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8009.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8010.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8011.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8012.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8013.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8014.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8015.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8016.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8017.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8018.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8019.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8020.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8021.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8022.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8023.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8024.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8025.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8026.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8027.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8028.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8029.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8030.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8031.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8032.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8033.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8034.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8035.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8036.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8037.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8038.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8039.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8040.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8041.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8042.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8043.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8044.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8045.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8046.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8047.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8048.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8049.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8050.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8051.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8052.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8053.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8054.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8055.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8056.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8057.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8058.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8059.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8200191.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8201.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8202.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8203.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8204.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8205.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8206.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8207.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8208.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8209.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8210.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8211.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8212.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8213.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8214.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8215.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8216.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8217.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8218.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8219.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8220.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8221.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8222.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8223.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8224.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8225.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8226.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8227.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8228.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8229.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8230.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8231.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8232.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8233.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8234.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8235.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8236.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8237.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8238.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8239.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8240.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8241.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8242.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8243.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8244.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8245.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8246.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8247.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8248.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8249.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8250.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8251.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8252.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8253.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8254.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8255.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8256.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8257.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8258.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/8259.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8000190.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8001.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8002.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8003.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8004.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8005.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8006.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8007.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8008.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8009.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8010.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8011.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8012.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8013.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8014.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8015.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8016.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8017.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8018.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8019.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8020.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8021.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8022.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8023.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8024.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8025.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8026.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8027.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8028.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8029.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8030.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8031.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8032.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8033.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8034.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8035.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8036.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8037.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8038.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8039.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8040.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8041.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8042.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8043.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8044.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8045.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8046.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8047.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8048.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8049.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8050.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8051.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8052.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8053.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8054.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8055.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8056.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8057.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8058.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8059.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8200191.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8201.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8202.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8203.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8204.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8205.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8206.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8207.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8208.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8209.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8210.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8211.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8212.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8213.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8214.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8215.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8216.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8217.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8218.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8219.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8220.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8221.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8222.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8223.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8224.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8225.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8226.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8227.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8228.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8229.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8230.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8231.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8232.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8233.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8234.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8235.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8236.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8237.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8238.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8239.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8240.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8241.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8242.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8243.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8244.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8245.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8246.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8247.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8248.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8249.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8250.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8251.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8252.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8253.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8254.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8255.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8256.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8257.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8258.json`
- `neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/storage_item/8259.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/adamantium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/aluminium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/antimony.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/ardite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/arsenic_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/arsenic_copper.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/bismuth.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/bismuth_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/brass.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/chromium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/cobalt.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/constantan.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/desh.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/draconium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/draconium_awakened.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/duranium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/efrine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/electrum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/elven_elementium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/germanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/gilded_iron.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/gold.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/hsla_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/infinity.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/invar.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/iridium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/knightmetal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/lead.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/lumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/manasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/manganese.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/manyullyn.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/meteoric_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/meteorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/molybdenum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/netherite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/nickel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/octine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/osmium_elemental.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/palladium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/platinum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/silver.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/stainless_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/steel_galvanized.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/syrmorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/terrasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/thaumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/tin_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/titanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/tritanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/tungsten.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/tungsten_carbide.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/tungstensteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/ultimet.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/void_metal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/material_hopper/workers_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/adamantium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/aluminium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/antimony.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/ardite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/arsenic_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/arsenic_copper.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/bedrock_hsla_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/bismuth.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/bismuth_bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/brass.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/bronze.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/chromium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/cobalt.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/constantan.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/desh.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/draconium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/draconium_awakened.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/duranium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/efrine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/electrum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/elven_elementium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/germanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/gilded_iron.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/gold.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/hsla_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/hsla_tungsten_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/infinity.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/invar.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/iridium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/knightmetal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/lead.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/lumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/manasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/manganese.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/manyullyn.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/meteoric_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/meteorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/molybdenum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/netherite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/nickel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/octine.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/osmium_elemental.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/palladium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/platinum.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/silver.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/stainless_steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/steel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/steel_galvanized.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/syrmorite.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/terrasteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/thaumium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/tin_alloy.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/titanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/tritanium.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/tungsten.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/tungsten_carbide.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/tungstensteel.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/ultimet.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/void_metal.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/queue_hopper/workers_alloy.json`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialLockerModels.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/HopperCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialHopperQueueAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialHopperQueueGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialHopperQueueLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialHopperQueueRestartGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogHopperBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogHopperRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/B04HopperAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/HopperCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MassStorageColorRegistrationTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04HopperDropPickupReviewTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogHopperRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MaterialHopperPhysicalContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogPinnedInputTest.java`

Hopper/Queue necessary item-state fixture (2026-10-13 07:39 UTC+8): add only the following exact test path; existing STATELESS_MACHINE_BLOCK expected count gains 118 for the new Hopper identities. Preserve the full registered==declared set-equality guard and unchanged production classification. Deduplicated window: 1249 product/source/test/generated/document paths plus CLAIMS = 1250.
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`


Drawer/Mass independent storage stack fixture (2026-10-13 07:49 UTC+8): full test exposed the existing all-storage expected-stack chain missing the exact MaterialDrawerMassVariant branch. Add only the path below, with old two64/new11816 expectations obtained from that precise family. Preserve the complete iteration/assertions and production classification. Deduplicated Drawer/Mass scope:668 product/source/test/generated/document paths plus CLAIMS =669. The Drawer worker exclusively changes its active candidate after current test termination.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`

Hopper/Queue inherited independent storage stack fixture (same handoff): add the same exact test path only for a MaterialHopperVariant.maxItemStack branch (old two64/new11816). First inherit Drawer’s committed fixture fix, then add this family in the separate Hopper tree; never edit the active Drawer tree or run a competing JVM. Preserve all other branches and all-storage assertions. Deduplicated Hopper/Queue scope:1250 product/source/test/generated/document paths plus CLAIMS =1251.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`


## B04 Item Barrel / Plastic Box finite stage write window (2026-10-13 07:58 UTC+8)

Existing B04 owner GPTdot remains ACTIVE; no additional package or owner. Dedicated local branch `b04/item-barrel-box-20261012` starts at Hopper source-only `6cd8bf809e6c47aaa22c4560af069806d681f6d7` (tree `317940d279be8a631a6d72e78b407c4518c884dc`); inherit Hopper official 2082 generation and shared fixes before validation. All17 historical identities already exist:13 Item Barrels and4 Plastic Boxes; zero new registrations,2082 stays2082. Bind15 true native-component acquisition recipes and four source fresh-output reset conversions6996→6993→6994→6995→6996. Filled/filter/name/paid-cover state is intentionally cleared by resets and must be explicitly tested/documented; no unrelated recipe protection changes. Skyroot/Weedwood plank-provider acquisition remains BLOCKED. B02/B05 natural input supply is not established by these component recipes. Reuse MassStorage runtime/display/removal; only finite wood sound, declared fire0/100 and axe effects, retaining historical empty64/payload1. No new inventory, model or general compatibility framework.

Exactly52 product/source/test/document/derived paths below, plus this CLAIMS file. Preserve B01 PARTIAL and all other packages; ACTIVE count has no hard ceiling. B10 #378 shared hunks coexist with B04 priority and B10 rebase; this stage does not write MachineBlockAssetsProvider, Gt6Client or MaterialLockerModels. Drawer currently owns the only heavy JVM; all Java/Gradle/datagen/native work waits for parent handoff. Official generated files are not hand edited. Full repository native is scheduled once by parent on the composed Hopper+Barrel/Box candidate. Publication remains blocked until parent unlocks the unpublished Safe ancestor chain; no direct push, PR or merge by this worker.

- `core/src/main/java/org/gt6modern/core/machine/ItemBarrelBoxVariant.java`
- `core/src/test/java/org/gt6modern/core/machine/ItemBarrelBoxVariantTest.java`
- `core/src/test/java/org/gt6modern/core/machine/ItemBarrelBoxSourceContractTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/ItemBarrelBoxCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CatalogBlockTagsProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockItem.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemBarrelBoxAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemBarrelBoxGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemBarrelBoxLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemBarrelBoxRestartGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/ItemBarrelBoxCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/ItemBarrelBoxAssetsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/ItemBarrelBoxPhysicalContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/registration/Gt6ItemsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/item/Gt6ItemStateAuditTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MassStorageColorRegistrationTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/StarterMachineVariantTranslationTest.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/reports/B04-ITEM-BARREL-PLASTIC-BOX-STAGE-2026-10-13.md`
- `neoforge/src/generated/resources/data/minecraft/tags/block/mineable/axe.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `localization/mappings/generated_bulk_gt6_keys.json`
- `migration/generated/localization-qa.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/reviewed-content-manifest.json`
- `docs/reports/screenshots/visual-families-manifest.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6998.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6992.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6991.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6990.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6999.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6988.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6987.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6986.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6997.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6985.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6984.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6996.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6995.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6994.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/6993.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/convert_6995_to_6996.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/convert_6994_to_6995.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/convert_6993_to_6994.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/item_barrel_box/convert_6996_to_6993.json`


## B04 Conveyor Cover initial exact-path window (2026-10-13 08:30 UTC+8)

同一 B04 owner GPTdot；内部实现者 implement_b04_conveyor_covers。独立分支 `b04/conveyor-covers-20261013` / source-only parent `3fa412a0744b57f3dbdebeeb93e21c6b1fac0a16`。本轮只登记已核实必需的十档 core/获取/名称窗口；runtime、视觉、生成产物及其测试待实际接缝逐路径确认后追加，不预占计划全部 hook。本族完整目标仍含真实安装、server tick、保存、视觉、原生与三进程验收；此次登记不是缩减产品要求或完成声明。主实现者唯一写 Gt6DataGenerators；不同独立树不改前序验证树。当前唯一重型 JVM 属 Drawer，所有 Java/Gradle/datagen/native 为 NOT_RUN 且须根明确交接。Safe 发布等待未解除，禁止产品发布/评论/合并；保留 B01 PARTIAL、B10及其他全部条目，无三ACTIVE数量cap，依赖与写冲突约束继续有效。官方 neoforge/build.gradle runData --output 为 src/generated/resources，配方及语言派生不得误写 main/resources；正式生成窗口后追加十 recipe / en_us / zh_cn / coverage 实际路径。Motor 制造仍 B02 提供方边界；B04 relay 宿主尾项仍本包后续责任。

- `core/src/main/java/org/gt6modern/core/attachment/ConveyorCoverProfile.java`
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `core/src/test/java/org/gt6modern/core/attachment/ConveyorCoverProfileTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentBehaviorTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/conveyor-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/ConveyorCoverCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/ConveyorCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/attachment/conveyor-recipes-source.tsv`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyFormContentCatalogGenerator.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyFormContentCatalogGeneratorTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/LocalizationResourcesTest.java`

### Conveyor verified consumer/restore paths (2026-10-13 08:32 UTC+8)

核实现有调用后追加以下必需路径。Bookshelf/Drawer/Locker/Hopper恢复复用raw侧handler，不写其runtime；MassStorage只同次抽取未交付whole的owned-state恢复，sealed/partial/filter不放宽。两item pipes回真实raw库存且保receivedFrom；BatteryBox不改能源算法。HopperWorldRuntime只公开现EjectionTarget复用，危险目标规则不改；Pool只加精确accepted。未知或relay所有权不泛开，B04 relay仍后续本包尾项。SideAttachmentComponent仅管道锁进口更新与已有保存visual通路；不会启用其他TRANSFER_ITEM。ConveyorCoverTooltips仅精确10既有item的客户端tooltip，不新注册身份。四资源固定legacy3703 CC0；现有asset lock若实际受影响先单独补登记。新增GameTests门全部NOT_RUN；不冒称现有Test helper为world tick证据。StarterTranslations替换无需修改的StarterLanguageProvider，因为后者只委托catalog；新keys统一经过原coverage消费者。

- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/ConveyorCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/ConveyorCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentComponent.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/HopperItemTransfer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/HopperWorldRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/EnderGarbageItemPool.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogMassStorageRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BatteryBoxBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/ConveyorCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/ConveyorCoverTooltips.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04ConveyorCoverAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04ConveyorCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04ConveyorCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04ConveyorCoverRestartGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/ConveyorCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/ConveyorCoverHostContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/ConveyorCoverTextureTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/ConveyorCoverTextureResourceContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/ConveyorCoverTooltipsTest.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/in.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/in.png.mcmeta`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/out.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/conveyor/out.png.mcmeta`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/reports/B04-CONVEYOR-COVER-ACCEPTANCE-2026-10-13.md`


## B04 two narrow regression fixtures (2026-10-13 10:30 UTC+8)

Same B04 owner GPTdot; no additional package or owner, B01 stays PARTIAL and all dependency/write-conflict constraints remain. Add only the exact paths and test-only changes below. The current Barrel formal-native candidate stays frozen; these changes are prepared in their own existing stage trees and runtime checks wait for the sole JVM handoff.

Drawer/Mass: add `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04WeightSensorGameTests.java` only to repair `actualGt6DrawerUsesSidedCapability`: use the actual six-direction `CatalogDrawerBlock.FACING` for the real Drawer fixture instead of `HorizontalDirectionalBlock.FACING`. Preserve the sensor's own horizontal facing, all weight/sided-access/output assertions, timeout and production sensor semantics. Drawer/Mass deduplicated scope becomes 669 product/source/test/generated/document paths plus CLAIMS = 670. This fixes a known fixture mismatch, not the separate unresolved LU formal-run finding; do not mark that finding resolved.

Conveyor: add `core/src/test/java/org/gt6modern/core/attachment/ProgressScaleAttachmentTest.java` only so `unrelatedGenericBehaviorUnchanged` uses the still-generic `CoverRobotArm` fixture rather than Conveyor, whose tool-paid direction behavior is now explicitly implemented. Preserve every generic-behavior assertion and the whole ProgressScale contract. No RobotArm production activation or broader assertion weakening.

The user confirmed continuation of the previously cancelled Mechanical Safe upload on 2026-10-13 10:29 UTC+8. Product publication may resume in its real dependency order using existing verified stage scopes and draft PR review workflow; this does not authorize merging PRs or changing other package ownership.


### Conveyor verified generated outputs and existing asset lock (2026-10-13 10:37 UTC+8)

Same B04 owner and serial shared-writer rules. Add exactly the following20 paths after checking the actual providers. Ten recipes and seven bilingual keys use official runData output under src/generated/resources; never hand-edit generated files. The three form catalog outputs may change only the exact12040–12049 full names, preserving all unrelated identities and existing DEFERRED acquisition verdicts; unchanged summary output stays untouched. SpecializedCoverAssetLockTest may only extend107→109 source-pinned cover PNGs, their two mcmeta contracts and actual Conveyor front/back surface calls; preserve all other locks. ReviewedContentGenerator reads generated en/zh: the last three localization/manifest outputs may only reflect the seven keys, canonical counts and resulting payload digest. Do not change reviewed recipes, progression or completion verdicts. All generation/JVM waits for root's explicit single-lane handoff; this registration is not a test-pass or completion claim.

- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12040.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12041.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12042.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12043.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12044.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12045.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12046.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12047.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12048.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/conveyor_cover/12049.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `migration/generated/form-item-block-catalog.json`
- `migration/generated/form-item-block-summary.json`
- `core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`


### Conveyor loaded-neighbour control refresh (2026-10-13 11:08 UTC+8)

Add exactly `neoforge/src/main/java/org/gt6modern/neoforge/machine/CoveredEnergyBlockEntity.java` for the existing BatteryBox Conveyor consumer. Its final `refreshMachineControl` and `refreshAttachmentHostState` currently read `Level.getSignal` before the transfer's loaded-only check. Only when the current host actually carries one of the exact ten Conveyor covers, feed both refreshes the existing `CatalogTransportBlockEntity.loadedSignalView` contract. Preserve all other hosts' existing behavior, attachment eligibility, item/energy algorithms, persistence and controller semantics; no new energy host or generic control framework. Validate an unloaded neighbouring chunk through the real BatteryBox tick/cover-control consumer. This one verified path extends the preceding20-path registration; it does not permit additional energy files or change any package ownership.


## B04 Pump Cover independent source preparation window (2026-10-13 11:22 UTC+8)

Same B04 owner GPTdot, no new package/owner. Prepare the ten existing Pump identities12020–12029 in an independent sparse stage based on validated Barrel `ce5976631c50af1c4aa96df9dce0ef6849b766fd`; inherit the final Conveyor parent before shared integration or validation. Only the six new paths below are claimed now. They do not overlap Conveyor's active shared files. Fixed legacy3703 defines global phase5/20ticks, literal250×4^i transfer budgets and `TXO/dPw/OMT` recipes with real material components and retained/damaged screwdriver+wrench. No cable substitution, no new registrations or global clock framework. Motor/natural material production remains its real B02 provider boundary.

This is source-only parallel preparation, NOT_RUN and not a completed Pump consumer. Do not edit shared behavior, hooks, existing storage/processing, generators, translations, assets or generated outputs until their exact necessary paths are separately registered and the Conveyor writer hands them off. No extra JVM/Gradle/datagen/legacy clone; Conveyor has the sole runtime-validation lane. Ordinary machine/tank provider and owned recovery contracts must be verified before the runtime stage; pipe-only tests cannot establish all-host coverage. No PR merge authorization.

- `core/src/main/java/org/gt6modern/core/attachment/PumpCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/PumpCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/pump-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/PumpCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/PumpCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/attachment/pump-recipes-source.tsv`


### Conveyor confirmed BatteryBox visual-packet review repair (2026-10-13 11:36 UTC+8)

Extend the already registered `neoforge/src/main/java/org/gt6modern/neoforge/machine/CoveredEnergyBlockEntity.java` scope only for the confirmed P2 client packet-consumer seam: route `onDataPacket` through its existing `handleUpdateTag`, which already decodes `gt6modern_cover_visuals`. NeoForge21.1.230's default `onDataPacket` instead calls `loadWithComponents`, so BatteryBox currently ignores the visual-only installation/direction/removal packets. Preserve normal full-tag loading, the existing visual representation and all server-side energy/control/storage algorithms; do not add a rendering framework or more energy host eligibility. Add the actual `getUpdatePacket`→fresh client block entity `onDataPacket`→received-visual comparison to the previously registered Conveyor visual/host tests, covering install, screwdriver direction, removal and chunk initial tag independently. Brass already consumes its visuals in `loadAdditional`; no new Brass packet production change is authorized by this note. Runtime edits occur only after the current frozen test command terminates, with new evidence bound to the repaired candidate.


### B04 Mechanical Safe legacy front-cover P2 repair integration (2026-10-13 12:03 UTC+8)

Same B04 owner GPTdot; PR408 review r4254430211 requires preserving and returning old invalid front covers without blocking the safe menu. Extend only the existing Safe write window in the nine paths below. Safe author prepares the narrow migration repair in its independent tree; Conveyor author is the sole integration writer and JVM owner, combining exact source repair b7b3bed9acbd68d8abd094a44c1c7c4e784e272a with its current candidate after its first test run has terminated. Coordinate MachineBlockEntity hunks explicitly; preserve both Conveyor runtime and Safe migration, all five legal covers, owner/menu restrictions and historical stack sizes. Reuse existing paid-cover recovery: keep invalid front covers outside live policy/visual state, persist pending ownership, and drain once on real server tick or removal. No generic migration framework, new package claim, other Safe types or expanded host eligibility. Validate six-facing load/save and old schema, real menu/refund and pre-first-tick break, and the existing three-process restart sequence including pending-to-refunded persistence. Static review is not runtime acceptance; publish the PR fix only after source-bound validation. Key and later PR publication inherit the corrected Safe parent without overwriting shared state.

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MechanicalSafeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MechanicalSafeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MechanicalSafeRestartGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `docs/DECISIONS.md`
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`
- `docs/reports/B04-MECHANICAL-SAFE-STAGE-2026-10-12.md`


### B04 Key Locked Safe legacy front-cover migration repair (2026-10-13 12:33 UTC+8)

Same B04 owner GPTdot. Historical3000180 used a generic template permitting front covers; the current Key consumer handles covers before menu interaction. Independently prepare this bounded repair in the existing Key stage while Conveyor retains the sole frozen integration tree and JVM lane. Only the eight existing-scope paths below may change. MachineBlockEntity uses separate keyed pending-cover ownership and existing versioned covers serialization/drop machinery; detach only the invalid current-front cover from live state, persist it, and drain exactly once on real tick or removal. Preserve Mechanical Safe's new pending recovery hunks and all Chest/Bottle paths when inheriting the repaired parent. Preserve the five legal covers and all key/lock state; migration must never unlock the safe. No catalog/assets/locale/count changes, generic migration framework or new package slot. Unit/native tests cover old schema1 and versioned schema2, six facing directions, locked and unlocked states, real menu access after proper unlock, tick refund and pre-first-tick harvest, and real three-process pending/refunded persistence with no replay. Old validation does not prove this new candidate; publication remains paused until the corrected Mechanical parent and Key repair are actually validated. No JVM starts without explicit lane handoff, and no PR merge is authorized.

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/KeyLockedSafeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04KeyLockedSafeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04KeyLockedSafeRestartGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `docs/reports/B04-KEY-LOCKED-SAFE-STAGE-2026-10-12.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`


### Conveyor exact tool-durability consumer repair (2026-10-13 12:42 UTC+8)

The first source-bound native lifecycle run found that Drawer/Hopper public crowbar handlers remove a Conveyor before its exact consumer can enforce sufficient tool durability. Add only the two production paths below to the same B04 Conveyor window. For the exact ten Conveyor identities12040–12049 only, bypass this premature generic removal branch and route through existing SideAttachmentInteractions Conveyor handling, preserving all other cover behavior, host access checks and paid item return. Queue shares the verified Hopper path. Do not relax tool cost, manufacture free removal, expand eligibility or refactor generic cover behavior. Expand already-claimed lifecycle tests across real Drawer/Hopper/Queue hosts for insufficient remaining durability, sufficient paid removal and exactly-once refund. Edit only after the currently frozen Safe ABC reaches a terminal result; all new assertions and production must be rerun against the new candidate before publication.

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogDrawerBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogHopperBlock.java`


### Conveyor rotated Bookshelf tool dispatch repair (2026-10-13 12:46 UTC+8)

Add exactly `neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java` for the confirmed rotated-host consumer defect. Real wrench rotation preserves world-side covers, so a previously legal side Conveyor can become front/back; clicking its book-slot center currently consumes crowbar/screwdriver before the cover handler. After the existing identity and held-stack checks, only when the hit face already has an exact12040–12049 Conveyor and the tool is crowbar/screwdriver, return PASS_TO_DEFAULT_BLOCK_INTERACTION so the existing MachineBlock and SideAttachmentInteractions enforce owner/distance/held-item/tool-cost checks and handle the cover. Keep wrench, normal book slots and all other covers unchanged. Do not grant new installation faces or bypass access checks. Extend the existing claimed Conveyor lifecycle test with actual legal installation, wrench rotation, book-slot-center sufficient/insufficient work and exactly-once paid return. The current frozen Safe ABC must finish before edits; validate the repaired candidate, not its predecessor. This is one bounded B04 consumer path, not a generic bookshelf interaction rewrite.


### B04 Pump independent runtime-source preparation (2026-10-13 13:02 UTC+8)

Same B04 owner GPTdot, independent Pump stage, no additional ACTIVE package. Extend its six previously registered files with exactly the seventeen new paths below while Conveyor's integration tree and sole JVM remain frozen. This is uncompiled source preparation, not a completed Pump runtime or permission to edit any shared consumer/generator. Implement source-pinned ten identities12020–12029 and phase5/20tick budgets, tooltip/texture and tests against the real existing APIs; defer any needed shared hook until separately registered and handed off. Reuse FluidTapTransactionalSource/TransactionalFluidTransfer instead of a new generic transfer framework. All extraction requires known owned rollback and actual sided policies; BasicProcessing may debit multiple same-fluid output tanks and must later preserve each exact tank debit, not expose public output fill. Unknown/relay ownership remains unsupported, ordinary provider and B04 relay gaps are not relabeled done. The verified planned host set is Catalog fluid pipes, Bronze fluid pipe, BasicProcessing local fluids and1202 water input; real storage tanks are endpoints, not automatically cover hosts. Boiler UP restriction concerns water filling, not installation. No world-fluid, air deletion or garbage-pool behavior. Fixed legacy CC0 assets must match pinned bytes and use real front/back consumers after later integration. New native fixtures must use actual recipes/result-slot take, naturally ticking real pipes/tanks, a real20351 Mixer ricewater recipe and actual boiler supply, not injected output/getter-only proof. Preserve no-JVM/no shared writes until root hands off; current checkpoint must clearly remain INCOMPLETE/NOT_RUN. No PR merge authorization.

- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/PumpCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/PumpCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/PumpCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/PumpCoverTooltips.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/PumpCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/PumpCoverHostContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/PumpCoverTextureTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/PumpCoverTextureResourceContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/PumpCoverTooltipsTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PumpCoverAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PumpCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PumpCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PumpCoverRestartGameTests.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pump/in.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pump/in.png.mcmeta`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pump/out.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pump/out.png.mcmeta`


### Safe paid-cover unreadable-payload review follow-up (2026-10-13 13:15 UTC+8)

PR408 review r4254870248 confirms that strict displaced-cover decoding can escape loadAdditional for malformed tags, missing attachment identities or unsupported schema; Key has the same bounded pattern. Within the already registered Mechanical/Key repair paths, use staged decoding with caught failures and lossless raw Tag copies, preserving ordinary owner/key/closed/menu/inventory state. Keep the original pending slot and one independent opaque quarantine slot per Safe kind, not a generic records framework. Known paid covers may still refund exactly once while unreadable data is preserved across save/load; a repaired/readable quarantine may decode on a later load and refund once. Only while unreadable paid-cover data exists, isolate native harvesting and explosion removal, including onExplosionHit before its loot generation, so corrupt data is not discarded and empty-shell drops cannot be duplicated. Normal owner/key-authorized menu access remains unchanged. Never manufacture items from unknown payloads or silently overwrite a full slot. The unsupported externally forged combination of two unreadable slots plus another live invalid front cover retains that live record and remains isolated with diagnostics. Production changes are confined to existing MachineBlockEntity, MechanicalSafeBlock and KeyLockedSafeBlock; regressions use existing MachineBlockEntityTest and the two family GameTests plus their already claimed documentation. Conveyor is the sole integration writer/JVM owner and must preserve Chest/Bottle/Key/Mechanical pending paths when combining small commits. New malformed-payload fixes require source-bound compilation, unit and actual native tests before republishing; earlier valid-payload evidence is not relabeled as testing this new repair.


### Pump bounded shared-consumer candidate window (2026-10-13 13:21 UTC+8)

Same B04 owner GPTdot, no new package. Permit the twenty-nine exact existing paths below only in the independent Pump candidate tree while Conveyor's validation tree remains frozen and solely owned by its author. This is parallel candidate preparation, not concurrent edits to the same tree or an extra JVM. Main currently lists B02 GATED/unclaimed and fluid ports belonging to B04; this window does not claim B02 manufacturing or change processing recipes/energy algorithms. Before final integration and testing, normally merge the final Conveyor/Safe/Key fixes and preserve each narrow hunk; never replace shared files with old whole-tree overlays. Root remains sole main CLAIMS writer; Conveyor keeps sole JVM/datagen lane until explicit handoff.

Exact hunk limits: CatalogAttachmentBehavior only ten Pump screwdriver/outward visuals; SideAttachment interactions/components only exact Pump eligibility, same existing authorization/distance/current-host/paid tools, pipe IN normalization and old paid-cover recovery. Existing Conveyor guarantees must remain intact. MachineBlockEntity only exact BasicProcessing/1202 Pump tick before existing processing, loaded-only control reads, and narrow true sided owned-source access. CatalogTransportBlockEntity and BronzeFluidPipeBlockEntity only Pump pre-normal-distribution, existing supported loaded endpoint/side policies, pipe-IN normalization and loaded control. CatalogFluidPipeRuntime only a bounded same-call original-channel debit/rollback, preserving received masks, capacities and thermal/routing algorithms; do not expose the runtime class broadly. BasicProcessingFluidStorage only per-original-output-tank debit tracking and exact undelivered rollback, keeping public output fill/input drain prohibited, with identity/duplicate/over-restore rejection. Reuse existing FluidTapTransactionalSource and TransactionalFluidTransfer; no new generic transaction/clock framework. Renderer only Pump's pinned front/back; generator registration only existing Pump recipes; StarterTranslations only Pump keys; Form generator only exact12020–12029 full names/PUV1 preserving other identities and acquisition verdicts. Tests below only corresponding Pump regressions and necessary independently enumerated asset/language counts; do not weaken old assertions. Four docs are Pump-only appendices. Generated files are not manually edited and will be registered separately before official generation. Actual per-channel/per-tank recovery, real host tick and acquisition, components, filter/control/loaded boundaries, real recipes and restart must be validated later; no completion claim from source preparation.

- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentComponent.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BasicProcessingFluidStorage.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyFormContentCatalogGenerator.java`
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentBehaviorTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/SideAttachmentComponentTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/CompleteAttachmentPlatformTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/BasicProcessingFluidStorageTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineAttachmentHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineAttachmentPlatformTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineRuntimeCoverRegressionTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/LocalizationResourcesTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/AssetCoverageLockTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyFormContentCatalogGeneratorTest.java`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`


### Pump BasicProcessing component-preserving fluid persistence seam (2026-10-13 13:28 UTC+8)

The actual BasicProcessing fluid provider currently saves only fluid identity and amount, losing transferred FluidStack components on reload. Extend the already claimed BasicProcessingFluidStorage.java hunk to schema2 full FluidStack serialization with registry access and backward-compatible schema1 fluidId/amount loading. Add exactly `neoforge/src/main/java/org/gt6modern/neoforge/machine/BasicProcessingMachineRuntime.java` only to pass its already available registries into the existing fluids.save/load calls. Preserve input/output separation, per-tank capacities and ordering, recipes, ongoing work, energy algorithms and all unrelated machine state. MachineBlockEntity already forwards registries and needs no additional persistence change for this seam. Use existing claimed BasicProcessingFluidStorageTest and Pump native/restart tests to verify real registered water with CUSTOM_NAME/CUSTOM_DATA, exact per-tank components/amounts, legacy schema1, malformed/unavailable payload handling and no silent conversion into plain fluid. No arbitrary provider expansion, new fluid registry, or generic tank serialization framework. This remains independent candidate preparation with no JVM until handoff, and must merge the final parent before validation.


### Pump historical paid-cover recovery dispatch (2026-10-13 13:37 UTC+8)

Legacy modern generic saves can retain paid Pump covers on Drawer/Hopper/Bookshelf although new Pump installation on these unsupported hosts remains denied. Their early tool handlers currently exempt only Conveyor, so old Pump can bypass sufficient crowbar durability or have its tool swallowed in book-slot clicks. Add exactly the three existing production paths below to the independent Pump candidate window: extend the established Conveyor skip/defer predicates to the exact ten Pump identities only. Drawer/Hopper crowbar reaches the existing central paid Pump recovery; Bookshelf crowbar/screwdriver defers to that same central handler, where unsupported configuration remains denied but paid removal remains available. Preserve host permissions, all other covers and existing Conveyor repairs; do not broaden supported Pump hosts or installation faces. Use the already claimed B04PumpCoverLifecycleGameTests for actual legacy NBT load and real block useItemOn, insufficient/sufficient tool durability, inventory/paid item preservation and exactly-once return. No additional JVM, shared-tree editing or generated path is authorized.

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogDrawerBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogHopperBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java`


### Pump paid Chest legacy-recovery durability boundary (2026-10-13 13:40 UTC+8)

Independent review identifies the same insufficient-crowbar bypass in the inactive paid-cover recovery path of `neoforge/src/main/java/org/gt6modern/neoforge/machine/ChestInteractions.java`: it consumes chestLegacyCovers directly rather than central Pump dispatch. Add this one existing path only for exact12020–12029 Pump recovery: require a prepared tool state whose damage does not exceed maximum before removing the paid record or returning its item. Preserve Chest permissions, other covers' established behavior, item identity/state and exactly-once recovery; this is not new Chest Pump support or a new installation allowance. Extend the already claimed Pump lifecycle regression with real historical record loading and real Chest interaction, checking insufficient work leaves both tool/record intact and sufficient work returns once. No JVM or generation outside the root handoff.


### Conveyor historical Chest recovery durability companion fix (2026-10-13 13:44 UTC+8)

The same independently confirmed Chest inactive paid-cover path also carries exact12040–12049 Conveyor records, bypassing central sufficient-work checks. Extend Conveyor's scope by exactly `neoforge/src/main/java/org/gt6modern/neoforge/machine/ChestInteractions.java`, plus its already registered MachineBlockEntity.java for a package-private immutable Optional<AttachmentId> chestLegacyCoverId(side) query, coordinated with the Pump candidate's identical getter signature. For exact Conveyor only, reject a prepared crowbar state above maximum durability before removing the inactive record or refunding; preserve permissions, other covers and no-new-Chest-installation semantics. Current fulltest remains frozen until terminal; then add the existing Conveyor lifecycle regression using actual old Chest NBT loadStatic and real block interaction,99/100 remaining work, inactive record preservation and exactly-once return, and rerun source-bound validation. Pump and Conveyor changes live in separate candidates and must be normally merged preserving both exact predicates; no whole-file replacement or extra JVM.


### Pump official generated output window (2026-10-13 13:45 UTC+8)

Register exactly eighteen expected changed outputs below for the already prepared Pump candidate. Generate only after normal inheritance of final Conveyor/Safe/Key and explicit sole-JVM/datagen handoff. Use the actual existing form/runData/reviewed-content providers, never hand-edit generated files or copy stale aggregate outputs over a newer parent. Ten new recipe files are expected to add ten to the predecessor's51667 generated-resource count; eight Pump bilingual keys and exact12020–12029 full display names affect existing locale files. Form catalogs may change only those full names, preserving identities, counts, ownership and DEFERRED acquisition verdicts. Reviewed outputs may change only resulting locale counts/digest, not progression or completion verdicts. The form-item-block-summary.json provider output is expected unchanged for name-only corrections; if it changes, report the exact cause and scope before retaining that diff. Require repeat official generation with zero write/remove and stable hashes. Registration is not evidence that generation or tests ran.

- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12020.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12021.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12022.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12023.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12024.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12025.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12026.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12027.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12028.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pump_cover/12029.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `core/src/main/resources/org/gt6modern/core/content/generated/form-item-block-catalog.tsv`
- `migration/generated/form-item-block-catalog.json`
- `migration/generated/reviewed-content-manifest.json`
- `migration/generated/localization-qa.json`
- `migration/generated/community-translation-reconciliation.json`


### Key Safe main-state fail-closed review repair (2026-10-13 13:55 UTC+8)

PR409 review r4255183404/r4255183411 confirms two main-state gaps distinct from paid-cover recovery. Within the original Key product scope, coordinate exactly four paths below. CatalogKeyLockedSafeRuntime exposes a narrow read-only unreadable-main-state predicate and rejects the impossible key_id=0/opened=true tuple before committing parsed inventory; existing raw-state preservation and atomic restoration remain in force. KeyLockedSafeBlock checks that main-state predicate as well as existing cover quarantine at onExplosionHit before vanilla loot/removal, preventing raw lock/inventory loss and duplicate empty shells. Preserve valid negative/nonzero keys, correct opened/closed states, fresh unbound defaults, authorized shared-menu behavior, and all Mechanical/Conveyor paths. No new framework, MBE/core changes, fabricated keys or silent raw-data discard. Existing RuntimeTest and family GameTests cover atomic failure, untouched raw save/resave, fail-closed interaction/harvest, real explosion/no-drop/no-removal and repair/reload returning to valid behavior. Key author prepares an independent small commit without JVM; Conveyor integrates only after its frozen fulltest terminates, then runs source-bound focused/actual native/restart and final candidate gates. Downstream Material final ref/PR is paused until the corrected parent is verified, while already issued immutable object uploads may finish without duplicate retry.

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogKeyLockedSafeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/KeyLockedSafeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04KeyLockedSafeGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogKeyLockedSafeRuntimeTest.java`


### Key Safe invalid-present outer-envelope preservation (2026-10-13 13:57 UTC+8)

The bounded review also confirms that matching-machine saves carrying key_locked_safe can hit MachineBlockEntity's unsupported/missing/non-numeric outer schema early return, leave a fresh empty/unbound runtime, and overwrite the original lock/Items on the next save. Extend only the existing `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java` Key hunk and the same already claimed Runtime/KeyBlock/tests: retain a copy of the original complete invalid-present Key outer CompoundTag for lossless resave and isolate interaction, rebind, harvest and pre-loot explosion until a valid supported envelope is explicitly restored. Do not rewrite unknown schema as supported or silently discard unknown fields. Preserve all non-Key family parsing and valid legacy schema1/2 generic records without a Key main-state tag; those are not malformed-present Key data. Recovery must atomically replace quarantine only after complete successful validation. Test matching identity with absent/wrong-type/unsupported outer schema, original data equality after save, no unauthorized rebinding or drops, and correct-envelope recovery with original key/inventory. No generic loader framework or extra JVM; include in the same independent small Key repair and source-bound combined regression.


### Key outer-envelope matrix completion (2026-10-13 14:37 UTC+8)

PR409 reviews r4255442129/r4255442133 refine the same bounded loader repair, with no new paths. For a matching machine identity, unsupported/missing/non-INT outer schema must preserve and isolate the complete raw envelope regardless of whether the historical inner key_locked_safe name is present, absent or renamed. For supported outer schemas1/2 only, absence of typed Key payload is the legitimate old generic empty shell: explicitly reset existing runtime inventory to fifteen empty slots, key0, closed and no stale main quarantine, and replace cover/pending state from the newly loaded record, rather than return retaining the previous instance. Present malformed inner payload stays opaque/fail-closed and must never take the empty-shell branch; valid inner payload loads atomically. Keep current foreign/missing machine-identity rejection and all non-Key family behavior unchanged unless another independently confirmed case is separately coordinated. Extend existing MBE/Runtime unit and Key native tests across fresh/reused instances, inner absent/renamed/malformed/valid, each outer schema category, and transitions into/out of quarantine. This supersedes the earlier present-inner-only condition for unknown outer schema, not the preservation or permission guarantees. Keep the current Conveyor formal run frozen to terminal, then integrate the small repair and verify affected paths before republishing. Material final ref/PR remains paused; pending immutable uploads are tracked without blind retries.


### Key invalid-present identity/root preservation and snapshot reset (2026-10-13 14:39 UTC+8)

Historical/source review confirms the same save-loss path when Key's MACHINE_DATA field is present but not a CompoundTag, or its machine identity is absent, wrong-typed or foreign: current rejection leaves no retained input, and a fresh instance's next save replaces it with empty state. Extend only the existing Key MBE envelope field to raw Tag, copy and resave that invalid-present input without applying any foreign state, and use the existing interaction/harvest/pre-loot isolation until a valid matching snapshot is loaded. This is lossless rejection, not accepting another machine's identity or changing other family loaders. A genuinely absent root MACHINE_DATA field remains the established no-op, including partial update tags; test fresh and reused behavior explicitly. For a valid supported matched Key full snapshot whose covers field is absent, commit an empty live-cover set rather than retaining the previous instance's five covers; present malformed cover data must not be reclassified as absent. Replace both pending slots from the incoming full snapshot, preserving actual new paid records without replaying stale ones. Keep the separately specified legacy generic-shell reset and atomic typed-payload load. These are confirmed same-loader hunk extensions in already registered paths, no new framework or extra JVM.


### Key live-cover atomic validation and raw preservation (2026-10-13 15:33 UTC+8)

PR409 review r4255842289 confirms that Key's supported envelope commits runtime/pending before the shared readCovers logs and ignores malformed present live covers, losing paid records on fresh saves or retaining stale records on reused instances. Within the existing MachineBlockEntity.java Key-only hunk, stage and fully validate live covers before any runtime, pending or live-cover commit. Present decode failure preserves the complete incoming raw envelope through the existing quarantine and returns without applying partial state or ticking/refunding it. Do not change other families' readCovers or shared codec. Validate outer schemas1/2 against absent/valid identity-list/valid versioned compound/valid empty list, malformed tag or list elements/fields, missing registry identities, invalid/duplicate sides and invalid schema/configuration/host-state fields, on fresh and reused instances. In particular, reject a present sides list with non-compound elements and a wrong-typed present host_state rather than allowing NBT default-empty reads to discard data. Preserve genuinely optional absent fields according to the existing supported format; malformed-present is not absence. Valid absent live covers clears old live state, valid payload applies only after complete staging. Extend only the already claimed MachineBlockEntityTest.java and B04KeyLockedSafeGameTests.java for raw resave equality, no old/new mixed refunds, permissions/pre-loot isolation and explicit valid repair. This is one bounded Key decoder, not a new generic migration framework. Prepare small source/test commit without JVM; preserve current Conveyor formal freeze, then run affected source-bound Key gates before republishing.


### B04 Robot Arm independent source preparation (2026-10-13 16:32 UTC+8)

GPTdot retains the existing B04 ownership; this is a bounded parallel subtask, not a new package claim. Reserve only the following 16 new paths for isolated source preparation based on the validated Conveyor candidate, with final integration after the Pump parent is stable. No edits to shared registration, tick/signal/interaction paths, existing translation/provenance/coordination documents, B01 circuit providers or generated outputs in this stage. No JVM, Gradle, datagen or runtime/event subscriber activation; Conveyor remains sole heavy validation owner until an explicit handoff to Pump. New recipe provider is unregistered. Report NOT_RUN and unconnected status accurately.

Pinned legacy 3703e40308c8c030763fd6297dea8b210d2a77b1 defines only Robot Arm 12080–12089, global intervals 512 through1, at most one successful slot pair and64 items, no energy fee. Preserve signed source/target raw-slot selection, independent direction, pipe inward restrictions, exact tool work and any-face permission semantics at the designated slot endpoint; do not treat sided index as raw slot or reuse Conveyor real-face assertions unchanged. CR.DEF_REV excludes MIR, so asymmetric CCC/MSM/PES recipe must reject its mirror. Motor12000–12009 and piston12060–12069 identities already exist; no new identities. Circuit0–5 bindings are missing, circuit6 has30306, existing7/8 are empty,9 missing, and native high-tier providers/manufacturing remain unresolved. Keep source higher-tier-to-lower-tier acceptance; do not fake provider availability or alter B01 in this window. Asset copies require byte-exact pinned origin/license records in the new dedicated report. Shared host/runtime adapter scope and necessary low-tier circuit binding coordination require a later explicit exact-path integration entry.

- `core/src/main/java/org/gt6modern/core/attachment/RobotArmCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/RobotArmCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/robot-arm-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/RobotArmCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/RobotArmCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/attachment/robot-arm-recipes-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/RobotArmCoverTexture.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/RobotArmCoverTextureTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/RobotArmCoverTextureResourceContractTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/attachment/robot-arm-circuit-providers-source.tsv`
- `docs/reports/B04-ROBOT-ARM-COVER-PREPARATION-2026-10-13.md`
- `docs/reports/B04-ROBOT-ARM-COVER-ASSET-SOURCES-2026-10-13.md`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/in.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/out.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/in.png.mcmeta`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/robotarm/out.png.mcmeta`


### Material Bottle Crate old-cover preservation repair (2026-10-13 17:35 UTC+8)

PR410 exact256fc762 review r4256966807 confirms that Bottle Crate main-payload decode failure returns before old cover loading, so a later save drops independently valid paid covers. Source inspection confirms the shared Bottle load branch affects the existing Oak/Lead old-cover recovery identities. Reserve only the following existing paths, with MBE and MachineBlock changes strictly Bottle-only. Stage incoming historical live cover data off-host independently of valid/malformed/future crate decoding; valid or genuinely absent cover snapshots replace the prior private recovery layout instead of mixing or replaying cached records. A malformed-present cover record must retain its original raw Tag losslessly and be isolated from refund/tick/harvest and pre-loot explosion that would discard it, until an explicit valid snapshot replaces it. Keep readable paid-cover recovery exact-once and preserve the existing unreadable crate main-payload handling; do not solve this by simply swallowing codec failures or moving a lossy shared read earlier. Preserve old valid identity-list and compound formats and true optional fields; test malformed element/type/schema/identity/configuration without mistaking them for absence.

Test bounded fresh/reused instances across crate valid/malformed/future and covers valid/absent/malformed, raw-save equality, isolation/no mixed old/new refund, valid repair/reload and exact-once paid recovery. New material variants remain without old automatic-cover eligibility. No Key/Safe/other-family changes, no generic codec/ownership framework or new identity. MachineBlock gates are limited to unreadable Bottle legacy cover preservation before native harvest or explosion loot. Documentation updates append only this stage and distinguish old full validation from new source-bound focused/native/restart results. The Material worker authors an independent small repair without JVM; Pump's current frozen run must reach terminal before any combined validation edit. Root remains sole CLAIMS writer. Chest/GT-wood final refs wait for a verified repaired Material parent; in-flight immutable objects finish once and are reused, with no unknown-write retries.

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageRestartGameTests.java`
- `docs/reports/B04-MATERIAL-BOOKSHELVES-BOTTLE-CRATES-2026-10-12.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/LEGACY_MAPPING.md`


### Material Bottle atomic whole-record clarification (2026-10-13 17:36 UTC+8)

The same confirmed path is bounded to original Oak8700229 and Lead8600189. Use one copied raw incoming envelope quarantine for those identities when either present crate main or present covers cannot be fully decoded, rather than allow a partial main/cover commit or replay of cached private state. Fully stage both components before committing; preserve malformed/future input losslessly and isolate all player, automation, ordinary harvest, pre-loot/direct explosion and pending-refund paths until a valid supported snapshot atomically replaces it. Genuine supported old generic records with missing crate payload remain legitimate empty shells and missing covers an empty layout; a genuinely absent outer update field remains no-op. Do not silently normalize malformed-present fields or discard unknown record data. Document the deliberate fail-closed behavior and distinguish a correctable opaque save from ordinary usable inventory. This refines the prior independent staging description without expanding beyond those two legacy Bottle identities. Add only `neoforge/src/main/java/org/gt6modern/neoforge/machine/BottleCrateInteractions.java` for the corresponding click/wrench quarantine gate. Existing registered Lifecycle tests are optional if the GameTests/Restart and MBE unit files fully cover the bounded matrix; no unrelated path is added. The existing MachineBlock and MBE gates must preserve all other families and higher-stage storage behavior during later combination.


### Material opaque old-Oak fire preservation (2026-10-13 18:17 UTC+8)

PR410 exact10db21bc review r4257332045 confirms that original Oak8700229's fire consumption bypasses the new player/explosion isolation and removes its opaque paid-cover record. Within the existing claimed MachineBlock.java, add only conditional zero returns in getFlammability and getFireSpreadSpeed when the current host hasUnreadableBottleCrateSnapshot. Keep readable Oak's original150 flammability and all other material/family behavior unchanged; this is quarantine-specific protection, not blanket fireproofing. NeoForge FireBlock.checkBurnOut uses the flammability hook before setBlock/removeBlock and its spread path uses the spread hook. Existing Lava/flowing-fluid/piston source checks do not justify new production hooks: lava places nearby fire, these crate registrations are not newly ignitedByLava, flowing fluid rejects blocksMotion, and movable NORMAL states with block entities are rejected by PistonBaseBlock. Verify those actual host-state facts in the existing B04MaterialStorageGameTests.java, and test real vanilla fire consumption around opaque Oak/Lead plus explicit valid repair restoring ordinary Oak fire behavior. Do not use a direct fire tick as evidence of a normal server tick; label an engine-entrypoint test honestly or observe real scheduled fire ticks. Update only the existing Material report and DECISIONS/PARITY_MATRIX/LEGACY_MAPPING appendices. Total six existing paths, no identity change, generic removal guard or extra JVM. Prepare an isolated small source/test commit, preserve Pump's current frozen boiler run to terminal, then combine and validate affected source-bound gates before updating the same PR. Chest/GT-wood final publication waits for the repaired Material parent; immutable uploads retain normal single-call result tracking.


### Material opaque old-Bottle entity-destruction hook (2026-10-13 18:18 UTC+8)

The same bounded source audit confirms WitherBoss and EnderDragon use the block canEntityDestroy hook before direct destroyBlock/removeBlock, bypassing harvest and explosion gates. Extend only the already claimed MachineBlock.java with one canEntityDestroy override: reject solely when this host hasUnreadableBottleCrateSnapshot, otherwise preserve the original superclass result. Existing B04MaterialStorageGameTests.java may verify that policy with real unspawned Wither/Dragon instances and valid-repair compatibility; label this as the real consumer permission hook, not a full spawned-boss encounter. Preserve all ordinary readable block behavior, and do not add unrelated entity/tick frameworks. Existing Enderman tag exclusion and piston/fluid contracts require no new production override. Same six-path small repair and sole Pump JVM window apply.


### B04 Robot Arm isolated runtime candidate window (2026-10-13 18:38 UTC+8)

The sixteen-file preparation aa190936 has independent static review and a verified recovery artifact. Continue within the same B04 owner in an isolated Robot Arm tree, based on Pump ca6035f5 plus its own preparation. Pump remains the sole JVM/Gradle/datagen owner and its source remains frozen: do not edit its tree or run a second JVM. This window permits an independent runtime candidate, not final combination/publication; normally merge any final Pump follow-ups before later execution. The recipe provider remains unregistered, generated files and B01 circuit/provider work remain outside this scope. Do not claim acquisition or entire B04 completion.

Implement exactly ten identities12080–12089 and four direction/signed-slot modes. A designated endpoint uses true raw slot numbers and any-face source permissions, not accessible-slot membership; the other endpoint uses real physical sided order. Queue raw0/input and raw-last/output need explicit reverse mapping from its public0/1, not raw1=last. Drawer designated slots use owned144-slot storage plus any-face cover predicates, while ordinary endpoints retain the compressed sided map. Bookshelf/Locker/Battery retain actual slot and item restrictions; Mass/Barrel/Box retain virtual0/input and1/whole-count output with existing exact snapshot rollback. Both item-pipe lanes preserve their separate policy, original receivedFrom/recordInput behavior and source-proven physical fallback semantics; simulations may not alter origin. Use fresh operation-scoped views and existing ownedSource/current/loadedChunk helpers with exact raw-slot/component/outstanding restitution; do not change shared transfer algorithms or add a generic transaction framework.

Known local runtimes only; never query unknown capabilities, follow relay/part/delegate aliases, or fallback from unknown BE to world ejection. Keep an explicit owner identity set including both vanilla double-chest halves; current same-level loaded owners are required and intersecting sets are rejected. Preserve raw Container/WorldlyContainer permission semantics for whitelisted exact vanilla inventories. No public reversed-write capability, energy logic changes, catch-up, synthetic tick or broadened automatic eligibility. Exact tools: crowbar10000, monkeywrench1000, screwdriver200, magnifier1, with actual sufficient-durability/permission/distance checks before mutation and source pipe-IN rules. Legacy unsupported covers may be paid-recovered but not newly installed/configured. Four host pre-tick hooks preserve controller-refresh/cover/preexisting machine order; signalView extension is exact Robot family only. Keep original Safe/Key/Bottle quarantine and other owners' hunks untouched.

New paths (11):
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/RobotArmCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/RobotArmCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/RobotArmItemEndpoints.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/RobotArmCoverHostContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/RobotArmCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/RobotArmItemEndpointsTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/RobotArmCoverBehaviorTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04RobotArmCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04RobotArmCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04RobotArmCoverRestartGameTests.java`
- `docs/reports/B04-ROBOT-ARM-COVER-RUNTIME-2026-10-13.md`

Existing narrow-hunk paths (14):
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentComponent.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/ConveyorCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BatteryBoxBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogDrawerBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogHopperBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ChestInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`

Tests must distinguish raw from sided indices, prove Queue/Drawer/Mass/component rollback and two pipe origins, current-owner/unload/alias rejection, clock and controller behavior, real tools and actual saved/restarted state. Native methods must be uniquely named and cover only implemented boundaries. Initial implementation is NOT_RUN until the sole validation window is handed off. Report an actual missing interface before adding any path or changing storage/energy/transfer frameworks. Only the new dedicated runtime report is writable documentation in this candidate window; broader stage ledger appendices and official generation need a separate final integration entry.


### Robot Arm existing asset-lock integration (2026-10-13 18:53 UTC+8)

Source inspection confirms the already existing `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java` enumerates all cover PNGs and the exact renderer texture calls, so the two pinned Robot Arm PNGs and renderer integration require a narrow update. Add this single test path to the isolated Robot Arm candidate window: retain all111 prior assets and checks unchanged, add the two exact pinned source/hash entries, change the expected PNG count111 to113, and add the matching robotArm.front/back renderer/animation assertions. Do not weaken equality, omit existing entries, use a wildcard count or regenerate locks from unverified candidate bytes. Same no-JVM/frozen-Pump conditions apply until handoff.


### Robot Arm runtime official outputs and stage ledger window (2026-10-13 19:29 UTC+8)

After Pump explicitly releases the sole JVM and its final parent is normally merged, the isolated Robot Arm runtime may run official generation and validation. Reserve only these six generated output files plus four append-only stage ledgers, in addition to its existing dedicated runtime report. Expected language change is five real Robot messages: en/zh/coverage15982 to15987 and the matching canonical locale availability/key counts. Reviewed content may update payloadDigest but not catalog translationKeyCount or recipe/material/form counts. Existing item identities, catalog summaries, recipes, tags, models and all other generated paths should have zero diff. Stop and report any actual additional output before keeping it; do not hand-edit generated JSON. Recipe provider remains unregistered and B01/circuit provider manufacturing remains outside this window, so no acquisition-complete claim is allowed. Append source mapping, behavior/host boundaries, tests with exact source hashes/cache and environment-failure distinctions, and pinned resource provenance only; preserve all prior stages and other owners. Run generation separately from dependent classpath packaging when needed, repeat independently for stable zero-write/hash proof, then report actual—not predicted—counts. No simultaneous JVM or edits to the still-frozen Pump tree.

- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `docs/topics/ASSET_PROVENANCE.md`


### Robot Arm generic-behavior regression fixtures (2026-10-13 19:51 UTC+8)

The completed full-Java attempt at 8bd384d89bebb800d4c2627b9e073ad5fedf0df0 executed2107 core tests with2105 PASS and two existing generic-fixture failures; preserve that failed attempt and do not count prior NeoForge focused XML as fresh full-run evidence. Reserve exactly these two existing test paths for narrow compatibility assertions after the currently frozen remaining-module run reaches a terminal state:
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentBehaviorTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/ProgressScaleAttachmentTest.java`

Keep all other ITEM_MOVER generic assertions. Exclude only the exact Robot Arm family from the generic free-use expectation and positively assert its empty-hand/tool calls remain ignored with unchanged attachment, because paid platform handling owns that family. Replace the progress-scale unrelated-generic fixture with the real still-generic CoverRetrieverItem sibling while retaining handled/inversion assertions. No production changes, paid-tool relaxation, broad exclusions or assertion deletion. Commit separately, rerun core and full validation with exact head/cache evidence, and retain both original failing JUnit records.


### B04 Retriever1031 isolated source preparation (2026-10-13 20:00 UTC+8)

Within the existing B04 owner, reserve seven new files below for a separate isolated source-preparation branch while Robot Arm owns the sole JVM and frozen runtime tree. This does not claim another package. Read pinned legacy3703e403 and modern9d6b79fd source; do not edit the active Robot tree or shared integration files, run JVM/Gradle/datagen, register a provider or publish generated outputs. Initial tests remain NOT_RUN. Implement only exact1031 profile/identity/tool-cost/global-phase constants and a source-concordant unregistered crafting provider with independent tests/source evidence. Recipe is RPR/CQC: two Electrum curved plates, one LV piston12061, two circuit3 ingredients, one Item Filter1023, plus source-confirmed single-item reset. Circuit3 and natural piston manufacturing are not currently closed: do not synthesize tags, substitute higher tiers, register an unusable provider or claim natural acquisition. A later separately coordinated consumer must implement inbound pipe scan, direct external-source-to-cover-neighbor transfer and traversed-prefix accounting; reverse Conveyor/path-only routing is not equivalent. Document finite metadata identity and source boundaries without changing existing Filter Cover1023 intent or B01/B02 providers. Stop for a missing interface/path before expanding scope.

- `core/src/main/java/org/gt6modern/core/attachment/RetrieverCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/RetrieverCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/retriever-cover-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/RetrieverCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/RetrieverCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/data/retriever-cover-recipe-source.tsv`
- `docs/reports/B04-RETRIEVER-COVER-SOURCE-PREP-2026-10-13.md`


### Robot Arm real sneaking-tool dispatch repair (2026-10-13 20:09 UTC+8)

Native attempt at9d6b79fd stopped after27 results (6 PASS/21 FAIL), with a subsequent malformed empty-cover fixture load terminating the server and six cases NOT_RUN; keep the actual result manifest, crash and world. Independent source review confirms ServerPlayerGameMode secondary-use bypasses block dispatch for sneaking screwdriver on exact Robot covers; existing MassStorage routing explains its successful branch. Reserve this one new production path:
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/RobotArmToolRoutingEvents.java`

Add a narrow LOWEST RightClickBlock hook only for an uncancelled event with default useBlock, sneaking screwdriver, already-loaded/current finite host and exact live Robot cover on the clicked side. Permit normal block dispatch; do not directly charge, configure, install or bypass existing tool durability, authority, distance and permission checks. Preserve explicit DENY, cancellation, other cover/tool behavior and existing routing owners. Add positive and negative real-route assertions in the already reserved Robot lifecycle test; retain genuine Bookshelf COBBLESTONE manual-input fixture, which source confirms valid, rather than masking earlier failed-sequence errors. Correct only the independently demonstrated missing-cover load fixture after confirming expected removal. No execution during source edits; preserve original failures and rerun affected/full Robot native suite with exact head evidence.


### B04 Retriever1031 isolated finite-runtime candidate (2026-10-13 20:35 UTC+8)

The existing B04 owner may implement this separate sparse candidate based on Robot89b40ffa plus reviewed Retriever prep d0184566 while Robot retains the sole JVM and frozen tree. No JVM/Gradle/datagen, writes into Robot, generated outputs, recipe registration, B01/B02 provider changes or broad shared-document rewriting. All execution initially NOT_RUN. Exact scope: inbound connected/capacity-eligible item-pipe scan, external source directly to cover-side neighbor, one successful1–64 slot pair and traversed-prefix accounting, not reverse Conveyor or path-only routing. Keep Catalog and Brass networks independent, source excluding pipe inventories, phase global signed%20==15 and gated pending-resume consumption. Reuse finite current-owner transactional endpoints and same-package Conveyor worldTarget without modifying their semantics. SignalView extension is exact1031 only. Carrier+variant sampling ignores optional data; add only a minimal metadata-only FilterItemIdentities extraction while preserving all existing Filter block behavior. No sample accepts all even inverted; real paid tools, server authority, permissions and no ordinary insertion/extraction through the Retriever face. Strict typed old-generic migration and new schema; malformed or future snapshots must fail closed and remain losslessly preserved, including paid covers, rather than disappear on fresh-owner save. Packet exposes only validated visual inversion, no raw sample; use existing server magnifier feedback for installed sample, static exact1031 tooltip only. Preserve other family/platform routing, controller-before-cover-before-existing-machine order, current loaded owner and no forced adjacent chunk loading. Native tests must distinguish genuine unload from FULL inaccessibility, paired client lifecycle from same-epoch anti-replay, independent process restart from synthetic tests, and failed/source-bound evidence from fresh PASS. Stop for any additional path/interface before expansion.

Existing narrow-hunk source/test paths (16):
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentBehaviorTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/ProgressScaleAttachmentTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/B04SelectorAttachmentLogicTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentComponent.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/ConveyorCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogItemPipeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/FilterItemIdentities.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/SideAttachmentComponentTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/FilterItemIdentitiesTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/LocalizationResourcesTest.java`

New source/test/report paths (15):
- `core/src/main/java/org/gt6modern/core/attachment/RetrieverCoverState.java`
- `core/src/test/java/org/gt6modern/core/attachment/RetrieverCoverStateTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/RetrieverCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/RetrieverCoverSamples.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/RetrieverPipeNetwork.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04RetrieverCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04RetrieverCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04RetrieverCoverRestartGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/RetrieverCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/RetrieverCoverTooltips.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/RetrieverCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/RetrieverCoverSamplesTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/RetrieverCoverTextureTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/RetrieverCoverTooltipsTest.java`
- `docs/reports/B04-RETRIEVER-COVER-RUNTIME-2026-10-13.md`

Pinned resources and their exact provenance/lock window (4):
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/retrieveritem/normal.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/retrieveritem/inverted.png`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java`
- `docs/topics/ASSET_PROVENANCE.md`

Copy only pinned legacy3703e403 CC0 LICENSE.assets 16x16 static PNGs: normal SHA256 c4b860dcc9d973fe0d457204d5e0e106e86e09e4c96d7758004d64a09ceff3bd; inverted6b6b96a216f6b914c0d21758314902fd5e6a24191f0d5398c694a8404722e1aa. No invented animation or mcmeta. Append only these two resources and their source/license to provenance; inspect the existing full-cover lock and, where its enumeration requires, preserve all113 old entries and add exact two hashes/renderer assertions with count115. Do not weaken locks or rewrite prior stages. No LEGACY_MAPPING/DECISIONS/PARITY_MATRIX edits until final integration reservation. Circuit3 and piston natural manufacture remain blocked; no natural-acquisition completion claim.


### Retriever malformed-envelope durable preservation hooks (2026-10-13 20:38 UTC+8)

Source inspection of the two pipe loadAdditional methods confirms atomic cover-load rejection alone is not lossless for a fresh owner: its subsequent save would lose the incoming paid-cover snapshot. In the already reserved two pipe BE paths, keep an opaque copy of the entire incoming BE CompoundTag only for demonstrated1031-related malformed/future envelopes, write it back unchanged, stop tick/IO and reject existing as well as newly acquired capability mutation and cover tools while quarantined. A valid complete snapshot must clear quarantine atomically; do not broaden this into a new generic storage framework or change unrelated pipe behavior. Structurally valid but unparseable sample text can remain verbatim in the existing1031 configuration with fail-closed transfer, invalid magnifier feedback and deliberate paid sample-clear recovery; never interpret invalid as empty/all-pass.

Reserve two additional exact existing block paths solely to preserve these opaque1031 hosts across ordinary harvest/pre-loot, direct explosion and entity destruction (and existing applicable vanilla fire hooks, if flammable); preserve all other block behavior and normal chunk unload/reload. Verify no duplicate refund/drop or destructive bypass, using the existing validated storage guard patterns, not arbitrary world removal suppression.
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BrassItemPipeBlock.java`

Keep production mutation within the now37-path candidate window. Test fresh and reused owners, malformed/future raw snapshots, unchanged unknown fields and paid cover persistence, cached capability refusal, valid complete recovery, no ordinary/free repair or destruction bypass. Current validation remains NOT_RUN until the sole JVM handoff.


### Retriever exact secondary-use event routing (2026-10-13 20:59 UTC+8)

Pinned1031 source accepts tool clicks and consumes cover right-click/sample capture without excluding sneaking, while vanilla secondary use skips the block route for held items. Reserve one additional new path, bringing the finite candidate to38 paths:
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/RetrieverToolRoutingEvents.java`

Use LOWEST RightClickBlock only when uncancelled, useBlock DEFAULT, actual secondary use with a nonempty hand, hit position consistent, already-loaded/current supported Brass or Catalog item pipe, and clicked side exactly a live1031 Retriever. Set only useBlock TRUE to reach existing block handling; do not mutate state, consume sample or charge in the event itself. Preserve explicit DENY/cancellation, game-mode/permission/distance/paid-tool gates and every other cover. Respect quarantine by refusing the route; do not alter Robot or Mass routing events. Test real gameMode entry for source-permitted sneaking screwdriver/soft hammer/magnifier/crowbar and sample capture/consumption, and negative unauthorized/other-cover/cancel/DENY paths using already reserved native files. No JVM until handoff; no additional source paths.


### Retriever official language outputs and serial validation (2026-10-13 21:24 UTC+8)

Robot final e6005aa0 has completed execution, full durable archive verification and JVM/legacy release. After normal finite merge of its five final documents into the statically reviewed Retriever28ac606b candidate, grant Retriever the sole serial JVM for actual compile, focused/full Java, official generation and real native/ABC/formal validation. Preserve all source-head/cache distinctions, prior failed evidence and default formal environment failures. Do not start another JVM concurrently or rewrite an active frozen source. Registry/resource generation must use the official provider pipeline, not hand-edited JSON. Reserve only these six generated files for the eight real StarterTranslations Retriever message keys (expected15987 to15995), matching canonical locale coverage and reviewed payloadDigest:
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`

Expected total resources remain51677; no recipes/tags/models/catalog identity/translationKeyCount/material/form/recipe count changes. Stop and report any additional path/count delta before keeping it, and rerun official generation independently for full hash stability. Keep Retriever recipe provider unregistered and circuit3/piston manufacture/acquisition OPEN. No independent TCP or client visual acceptance claim; source-only tests become PASS only upon actual execution. Existing dedicated runtime report and two-resource provenance window remain authorized; broader final stage-ledger appendices require a later reservation.


### B04 fluid-cover independent source preparation (2026-10-13 21:32 UTC+8)

Within existing B04 ownership, prepare Vent1022, PressureValve2000 and Drain1020 in separate sparse source-only branches while Retriever holds the sole JVM. Reserve only these21 new files (seven per family). No integration/shared source edits, JVM/Gradle/datagen, provider registration, generated files, world mutation, fake fluid/provider/tag, or extra package claim. Read pinned legacy3703e403 directly, use modern fixed source parent, label every authored test NOT_RUN. Profile/recipe contracts are preparatory and do not constitute runtime, environment collection, acquisition or natural manufacturing completion.

Source constraints: Vent global signed%360==30+60*side, stopped gate,256000mB environment air and covered-face then ANY first-positive acceptance; actual air/netherair/enderair exist, custom dimensions remain explicit limits. PressureValve only single-tank fluid pipes, rejects adjacent fluid pipes, post-tick host-local age>2, full-only tank transfer and conditional gas exhaust (never fallback when an existing tank refuses); preserve actual fluid temperature/frost/heat protection semantics as future consumer requirements. Drain has independent rain/world-fluid/block-update/XP/entity/biome branches and full-accept-before-destructive-commit; do not present a rain/water subset or generic action as complete. The three covers inherit host tool forwarding rather than inventing screwdriver mode or soft-hammer setting; crowbar10000 is distinct from crafting wrench800/screwdriver400. Exact legacy recipes: Drain RRR/RwR/RRR eight ANY.Iron sticks plus wrench; Vent RRR/RXR/RRR eight ANY.Iron sticks plus ANY.Iron rotor; Valve TCT/wPd two Brass screws, Brass curved plate and Brass plate plus wrench/screwdriver. ANY.Iron is the source iron/steel family, not only elemental iron or all metals; CR.DEF_REV is not mirror. Preserve real tool remainders. If an ingredient/tag/interface is absent, leave provider unregistered and report rather than expand scope. Natural part manufacturing and external worlds remain OPEN. Do not add textures before source hashes/license and separate exact resource window are confirmed.

- `core/src/main/java/org/gt6modern/core/attachment/VentCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/VentCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/vent-cover-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/VentCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/VentCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/data/vent-cover-recipe-source.tsv`
- `docs/reports/B04-VENT-COVER-SOURCE-PREP-2026-10-13.md`
- `core/src/main/java/org/gt6modern/core/attachment/PressureValveCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/PressureValveCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/pressure-valve-cover-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/PressureValveCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/PressureValveCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/data/pressure-valve-cover-recipe-source.tsv`
- `docs/reports/B04-PRESSURE-VALVE-COVER-SOURCE-PREP-2026-10-13.md`
- `core/src/main/java/org/gt6modern/core/attachment/DrainCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/DrainCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/drain-cover-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/DrainCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/DrainCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/data/drain-cover-recipe-source.tsv`
- `docs/reports/B04-DRAIN-COVER-SOURCE-PREP-2026-10-13.md`


### B04 Vent1022 isolated finite-runtime candidate (2026-10-13 21:58 UTC+8)

Reserve only these25 candidate paths, in addition to normal import of the seven reviewed Vent-prep new files. Base a separate sparse candidate on current Retriever0ce9d8d5 and cherry-pick only Ventc30e1b69's seven-file delta, preserving the latest115-entry asset-lock fixes and Retriever protections. Retriever remains sole JVM owner: no JVM/Gradle/datagen, active-tree writes, generated output, public branch publication or recipe registration from this candidate until explicit handoff. Initially all compile/tests/native are NOT_RUN; retain actual branch/head boundaries. No other package claim.

Finite hosts: existing BronzeFluidPipe; CatalogTransport FLUID_PIPE; MachineBlockEntity only entry.family()==BASIC_PROCESSING with real basicProcessing runtime. Exclude formed multiblocks, survival1202, relays/extenders/filter proxies, item pipes and unknown capabilities. Reuse existing host covered-face then null/ANY fill handlers through a narrow owned/current/loaded adapter, first positive acceptance stops even if partial; do not unwrap tanks or change FluidStorage, capability registration, Gt6Fluids or basic machine APIs. Preserve Catalog existing temperature/gas/recipe/state limits. Bronze lane has its own existing weaker supported-fluid contract; do not falsely claim new thermal/gas guarantees. Exact core Vent access policy allows inherited connections and interaction ignores generic free inversion/direction; only paid crowbar10000 is a cover tool action, other tools retain ordinary host dispatch. No invented screwdriver/soft-hammer modes or free removal.

Server pre-work after controller refresh uses server.getTickCount signed%360==30+60*side and host stopped gates, produces at most256000mB on phase. Require already-loaded adjacent chunk; noncollision nonliquid is collectible even if not literal air, with no adjacent forced load. Only three native dimensions choose registered air/netherair/enderair; custom dimension/biome and GC parity remain OPEN. Do not synthesize energy/source fluid or imply natural parts manufacture. Provider remains unregistered; the source contract alone is not acquisition closure.

- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `core/src/test/java/org/gt6modern/core/attachment/VentCoverProfileTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java`
- `docs/topics/ASSET_PROVENANCE.md`
- `docs/reports/B04-VENT-COVER-SOURCE-PREP-2026-10-13.md`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/VentCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/VentCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/VentCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/VentCoverTooltips.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04VentCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04VentCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04VentCoverRestartGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/VentCoverHostContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/VentCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/VentCoverTextureResourceContractTest.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/vent/front.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/vent/back.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/vent/sides.png`
- `docs/reports/B04-VENT-COVER-RUNTIME-STAGE-2026-10-13.md`

Copy only legacy3703e403 CC0 LICENSE.assets static16x16 vent PNGs: front SHA2561a900f4d7210e53c4dd9cfd396937112d2030b3e597bca909dda8260cb9eb921; back3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9; sides0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689. Append only their actual source/license to provenance. Preserve all115 old lock entries and add exact three hashes with both enumeration/table counts118, no weakened assertions or generated lock assumptions. Render source front/back/thin sides without falsely closing actual fluid connection. Languages only StarterTranslations source now, no hand-written generated JSON. Six official language/manifest paths and final shared stage ledgers require a later reservation.

Test natural global phase across six sides and three native dimensions, collision/liquid refusal versus nonair-open geometry, stopped/controller, full/partial/face-refusal-to-ANY with no second fill after partial, exact family/no multiblock, current-owner and real unload/no force-load, paid interaction and preserved host tools, persisted cover/gas and independent JVM phases. No synthetic production tick or cached result relabeling. Stop for any extra path/interface before expansion.


### Retriever final stage-ledger appendices (2026-10-13 22:45 UTC+8)

After the ongoing final9c38b10d Java/build run reaches a terminal state, permit the existing Retriever owner to append precise final results and source boundaries to these three stage ledgers, in addition to its already reserved runtime report. Preserve every earlier stage and other owner's text; no bulk replacement or broadened production changes.
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`

Bind actual results to their run heads, distinguish fresh execution from cache, and retain first-failure/correction history. Current confirmed9c38b10d evidence:14 native PASS, three independent JVM ABC r2 PASS on same world with distinct process IDs, and default formal1314/1306 PASS/8 required environment FAIL (same prior two fire/seed/terrain/restart preconditions, not all-green). Earlier4761 Java PASS is bound to0ce9d8d5; final9c38 build is still pending at reservation time and must not be relabeled until actual completion. Official two-run generation51677 resources/hash stable and exact eight language keys15995 are separate source-bound evidence. Explain controlled post-PASS marker-read tickets in the ABC driver and do not use them to claim consumer no-force; that property is tested separately. Unknown handler/commit-after-throw contract, registered AttachmentType deletion NOT_COVERED, independent TCP NOT_RUN, recipe unregistered and natural circuit3/piston acquisition OPEN remain explicit. Cover/packet/quarantine/native fixture repairs must not be erased from history. Final durable checkpoint must include complete current overlay, actual source chain and retained real shallow facts plus stopped worlds/evidence, with official roundtrip restoration verification before completion claims.


### B04 PressureValve2000 isolated finite-runtime candidate (2026-10-13 22:47 UTC+8)

Reserve38 paths within existing B04 ownership: import only the seven Valve prep files from2c174619 (never Drain files), add16 runtime/test/resource/report files and touch15 existing paths narrowly. Create a separate sparse candidate based on reviewed Vent b308f1f8 with normal merge of Retriever9c38b10d, preserving both ancestors and later final-parent fixes. No changes to active validation trees. Retriever retains sole JVM until explicit handoff; candidate compile/Java/native/ABC/datagen initially NOT_RUN. No recipe registration/generated output/shared three-ledger edits or public branch publication in this window.

Finite hosts are BronzeFluidPipe and Catalog FLUID_PIPE with exactly one tank; reject4/9 channels, other hosts, and neighboring fluid pipe installation/connection. Server post-work, local loaded-instance age>2 and not stopped: first disconnect the covered face, then compare actual long storedAmount/capacity for full. Use a Valve-specific typed owned source wrapping existing ComponentFluidPipeTank.TransferSession, exact same-identity outstanding rollback and current/loaded owner, no sided-admission self-rejection after disconnection, no flushOnRemoval and no change to global storage/flow/temperature/receivedFrom. Handle actual long quantities through bounded typed int pieces without losing clamp remainder. Target classification must distinguish unavailable, supported tank, present unsupported/refusing handler and confirmed no tank. Any actual/unknown tank refusal stays tank branch; never turn a Pump resolver null into permission to erase gas. Only confirmed no tank plus no collision and known catalog GAS permits exhaust. Effects only after actual successful exhaust; no speculative sound/damage.

Use actual fluid temperature, source range[-2,+3], heat>320/frost<260, multiplier2/cap10 and existing ToolThermalProtection exact exemptions. Source no-TFC multiplier is1, not initialization80. Document modern hotFloor/freeze damage-type/tag/death-message differences versus plain legacy heat/frost rather than claiming exact type parity; unknown external fluid gas/temperature remains unsupported. No new global damage/protection framework.

Source mConnections persists independently from covers: post-tick disconnection survives cover removal. Add only a versioned pressure_valve_disconnect compound (schema_version exact int1, mask exact int0..63, no extra keys) in the existing complete pipe payload. Missing new field means0 only when loading a complete old pipe payload; partial root updates must preserve existing state. Invalid/future/wrong-type/extra-key mask Tag must be copied and saved losslessly, never replaced with0 or thrown away on fresh-owner save. Its unreadable state stops relevant tick/cached and new side+unsided IO/owned sessions/tools/ordinary harvest/drop/explosion/entity destruction until valid complete recovery. Keep original fluid/components and existing Retriever opaque handling independent. Preserve normal chunk unload; forced worldedit replacement is outside this contract. Post-tick only sets the target bit; removing cover does not clear it. Exact Valve or retained historical-mask face may use the existing authorized host wrench10000 path for deliberate reconnect/disconnect, with permission/distance/hit/current-owner and prepared durability state checked before atomic mask/payment application; neighbor-fluid-pipe remains prohibited while Valve exists. Other faces/tools retain current modern behavior. Core exact2000 generic interaction/action must not invent a mode/consumer, and connection ALLOW_ALL delegates precise face policy to the actual host rather than pretending permanent generic false matches source timing. Keep every other family assertion intact.

Source geometry: covered host selection is full cube, but collision is original host plus six-oriented4x4x8 Valve cuboid; nonopaque/nonsolid does not mean zero collision. Render exact front/holder sides without an extra full-face panel. Copy two pinned legacy3703e403 CC0 LICENSE.assets16x16 PNGs, front SHA256 c387e4fdee1e12821557f20e469168b38b0d173416bf94054bea6867c61f5f5e and side edb1753aff88e8694a099f7803a285cf43aaf8bb75c2959f3e6f87c62ec51255. Preserve all118 inherited assets, add two exact hashes/renderer/bounds assertions and120 counts with sorted table. Append only these resource sources/licenses to ASSET_PROVENANCE. Language source only; official generation later. Provider stays unregistered and natural Brass/tool acquisition OPEN.

Imported seven prep paths (tests/report may gain exact runtime contracts):
- `core/src/main/java/org/gt6modern/core/attachment/PressureValveCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/PressureValveCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/pressure-valve-cover-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/PressureValveCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/PressureValveCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/data/pressure-valve-cover-recipe-source.tsv`
- `docs/reports/B04-PRESSURE-VALVE-COVER-SOURCE-PREP-2026-10-13.md`

New16 candidate paths:
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/PressureValveCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/PressureValveCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/PressureValveOwnedSource.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/PressureValveTankSource.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PressureValveWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PressureValveLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PressureValveRestartGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/PressureValveCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/PressureValveCoverHostContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/PressureValveTankSourceTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/PressureValveCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/PressureValveCoverTooltips.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/PressureValveCoverTextureResourceContractTest.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pressurevalve/front.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/pressurevalve/side.png`
- `docs/reports/B04-PRESSURE-VALVE-COVER-RUNTIME-2026-10-13.md`

Existing15 narrow-hunk paths:
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/TransportAttachmentGeometry.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/TransportAttachmentGeometryTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java`
- `docs/topics/ASSET_PROVENANCE.md`
- `core/src/test/java/org/gt6modern/core/attachment/B04SelectorAttachmentLogicTest.java`

Tests must distinguish local age2/3, pre/post order, stop/resume, full vs capacity-1, long above int max, refusal/short execute/rollback/components, presence-aware unknown neighbors, no force-load/current-owner, independent saved disconnect mask and paid manual reconnect, unknown mask fresh/reused preservation/valid recovery, actual thermal protection/range and geometry. Native only proves implemented finite cases; actual restart needs three independent processes. Do not simulate production ticks or reuse old PASS under new hashes. Stop and report any missing API/path before expanding scope.


### Vent inherited generic-fixture integration (2026-10-13 22:49 UTC+8)

Read-only inspection after the Vent candidate checkpoint confirms two inherited tests still assume Vent is generic: ProgressScaleAttachmentTest selects CoverVent for free-use inversion; B04SelectorAttachmentLogicTest assigns all FLUID_MOVER the directional policy. Reserve exactly these two existing test paths in the separate Vent candidate before its JVM handoff:
- `core/src/test/java/org/gt6modern/core/attachment/ProgressScaleAttachmentTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/B04SelectorAttachmentLogicTest.java`

Use a truly still-generic family (e.g. current CoverDrain, without asserting it must remain generic forever) for the unrelated progress fixture, keeping handled/inversion assertions. Add a positive exact Vent ALLOW_ALL policy expectation in the all-family selector contract, preserving every other family assertion and keeping the dedicated Vent ignored-interaction checks. Do not weaken tests, change production or alter the active Retriever tree. CatalogAttachmentBehaviorTest was inspected and its current explicit family table does not include Vent, so it needs no change for this finding. Keep PressureValve's separately authorized expectation change distinct, then merge both final parent fixes normally. Re-run static delta review and actual tests when the sole JVM is handed over; existing source-only archive remains a historical candidate, not proof of these newer changes.


### Vent official language generation and serial validation handoff (2026-10-13 22:53 UTC+8)

Retriever final production9c38b10d completed14 native, three independent JVM ABC, default formal1314/1306/8 unchanged environment failures and final4761 Java/build; its JVM is stopped. After its final documentation head is delivered and normally merged into reviewed Vent5ef7bea0, and after the real legacy checkout is explicitly released and moved, Vent receives the sole serial JVM. Do not copy or relabel Retriever evidence as Vent validation. Use existing verified shared toolchain/cache and an independent project cache; preserve frozen run heads, actual failures, fresh versus reused results and stopped worlds. No other simultaneous JVM.

Reserve only these six official generated outputs for the four actual Vent message keys (expected15995 to15999) and corresponding canonical locale metadata/reviewed payloadDigest:
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`

Run official generation independently twice and compare all resource hashes; expected51677 generated resources unchanged. No hand edits, recipe/tag/model/catalog identity/translationKeyCount/form/material counts changes, or provider registration. Stop and report additional outputs before retaining them. The candidate's three source PNGs and118 asset lock remain source scope, not justification for broad generated changes. Vent finite three-native-dimension/three-host contract, custom biome/GC and natural parts/acquisition OPEN, Bronze weaker inherited fluid limits, independent TCP NOT_RUN and no client visual acceptance remain explicit. Compile/focused/full tests then actual native/ABC/default formal gates must report only real results. Final three ledger appendices will be reserved separately.


### Vent final evidence ledgers (2026-10-13 23:55 UTC+8)

Reserve these three existing documentation paths for append-only Vent1022 finite-consumer evidence after the current serial validation reaches its actual terminal results:
- `docs/LEGACY_MAPPING.md`
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`

Preserve every inherited stage and other owner's entries. Record the exact production/tested commit separately from the later docs-only head. Current evidence: official two-run generation at8978beec stable51677 resources/four new keys15999 and full4778 Java/build (4775 fresh plus3 locale cache); native r1 one FAIL/one capture INVALID/six NOT_RUN, r2 six PASS/two fixture FAIL, r3 eight actual PASS at2196c36e after independently reviewed fixture-only loaded-chunk and empty-dimension player-presence corrections. Keep historical worlds/logs and do not relabel them. Three-process original-world ABC and default formal are still pending at this reservation; write their real outcomes only when observed. Preserve exact source contracts, Bronze's weaker inherited fluid restrictions, custom dimensions/biomes/GC and natural recipe parts OPEN, no provider registration, embedded-player versus independent TCP distinction and waived manual visual acceptance. Do not claim whole B04 complete or all default formal tests green if environmental failures remain. The runtime report was already in scope; this adds only the three ledgers, not product code or generated resources. Root remains sole main CLAIMS writer; no merge authorization is added.


### Drain1020 finite runtime source window (2026-10-13 23:59 UTC+8)

Continue the same B04 ACTIVE implementation package, owner GPTdot, in a separate source-only candidate based on the reviewed PressureValve9b43d507. This is not another ACTIVE package or a claim that B04 is complete. Vent remains the sole JVM/Gradle/datagen owner; do not mutate its active checkout, Valve's frozen checkpoint, or other owners' files. Merge actual finalized parent evidence normally later, before serial validation.

Reserve exactly38 paths: seven Drain-only source-prep imports from mixed2c174619 (never import its Valve files), sixteen new runtime/assets/tests/report paths, and fifteen narrow existing paths.

Seven source-prep imports:
- `core/src/main/java/org/gt6modern/core/attachment/DrainCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/DrainCoverProfileTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/drain-cover-source.tsv`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/DrainCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/DrainCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/data/drain-cover-recipe-source.tsv`
- `docs/reports/B04-DRAIN-COVER-SOURCE-PREP-2026-10-13.md`

Sixteen new paths:
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/DrainCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/DrainCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/DrainCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/DrainCoverTooltips.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/DrainCoverHostContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/DrainCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/DrainCoverOwnedTargetTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/DrainCoverTextureResourceContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/DrainCoverTooltipsTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04DrainCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04DrainCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04DrainCoverRestartGameTests.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/front.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/back.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/sides.png`
- `docs/reports/B04-DRAIN-COVER-RUNTIME-2026-10-13.md`

Fifteen existing narrow paths:
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentRuntime.java`
- `core/src/test/java/org/gt6modern/core/attachment/ProgressScaleAttachmentTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/B04SelectorAttachmentLogicTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/ComponentFluidPipeTank.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java`
- `docs/topics/ASSET_PROVENANCE.md`

Finite host boundary: existing BronzeFluidPipe and CatalogTransport FLUID_PIPE only, current loaded owner and exact cover, refreshed controller before natural pre-work, signed global server tick phases. Do not implicitly add MachineBlockEntity/basic-processing/1202/relay/unknown handlers via Pump's broader support list.

Implement only source-backed available consumers: rain100/10 with real weather/biome/temperature/exposure/support rules; vanilla source water/lava1000 with exact full owned acceptance before source removal; verified vanilla river/frozen-river source at mapped sea-level minus15 through sea-level,16000 without source deletion; real existing riverwater/sea_water/water_dirty surface-water blocks with their source outputs and partial acceptance; top walk-over exact Squid/squidink, Slime/slime and MagmaCube/blaze at20/5. Preserve source side then ANY first-positive/full-single-path semantics within the same owned host, or disclose narrower side-only behavior. Block-update notification must actually reach fluid hosts and defer safely to the next pre-work tick rather than reenter world deletion inside callbacks.

Existing tank debit rollback is not credit rollback. Add only a narrow owned credit transaction in the existing tank/channel implementation, mutually exclusive with debit, retaining exact identity/components/quantity and Catalog receivedFrom state. World-source removal requires current-owner and original-block revalidation, exact full acceptance, rollback of only this session's credit on refusal/change/failure, and deferred neighbor notifications after a known-source commit. No generic framework, public drain-to-guess rollback, arbitrary mod handler atomicity claim or fake world provider. Protect Valve/Retriever opaque guards and existing exclusive-session invariants. Read all involved chunks without force-loading.

Explicitly OPEN: XP/Mob/Sewage and blue/pink/compatibility slime fluids without real providers, GT quanta depletion and arbitrary IFluidBlock/gas world branches, optional biome/BlockMetaType mappings, hosts outside the two finite pipe families, full acquisition and whole B04 parity. Do not create registry fallbacks, fluid/block identities, energy/config fields or compatibility plugins. Existing recipe provider stays unregistered; do not run generation or edit Gt6DataGenerators/generated outputs/three final ledgers in this source window.

Exact1020 interaction suppresses generic world-drain pseudo actions and free configuration; preserve genuine paid crowbar10000, controller and shape/permission rules. Catalog kind is WORLD_FLUID, not FLUID_MOVER. Keep all unrelated policy tests; move ProgressScale's unrelated free-inversion fixture to the still-generic real item1029 CoverRedstoneConductorIN rather than weakening assertions. Exact1020 six-side/outward policy tests must preserve catalog defaults.

Three CC0 source PNGs are original16x16 opaque RGBA; Drain front SHA256 ea558072582225073d8199f12fa0e4a0b62c9da87f50108207431689b3667393, back3a9ee5f389dda29955f504ccea94ba002b2d6c59ae9981d340e17727e59f89c9, sides0256a6939c3593ee24eff57651ab94ea8120e4bfebbb71d69a3132c3cc330689. Preserve original120 asset entries and hashes, add sorted three for exact123 and both count assertions. Use existing thin-panel transforms; no new geometry path required.

Author tests for exact phase/stop/resume, rain/exposure, all known source identities, source versus flowing/waterlogged, full/partial/short acceptance, original-channel credit rollback and components, owner replacement/unload/no-force, exact entity callbacks, actual hit/paid interactions, packet/lifecycle and three-process original-world restart. Source-only tests are NOT_RUN until the sole JVM is explicitly handed off; do not inherit other stage PASS results. Stop and report any additional path/API needed before expanding scope. Root remains sole main CLAIMS writer; no merge authorization added.


### PressureValve official language generation and conditional serial handoff (2026-10-14 00:53 UTC+8)

Reviewed source-only PressureValve9b43d507 is frozen and recoverably archived; no JVM result is claimed yet. Vent's final actual production/evidence parent must be delivered and normally merged first, preserving Retriever final ledgers and Vent's later fixture/policy changes. Vent retains the sole JVM until its final build, durable archive verification and explicit release. Only after that release and the real legacy checkout handoff may PressureValve take the serial JVM. Drain remains a separate source-only candidate and may not run Java/Gradle concurrently.

Reserve these six official generated paths for the five real PressureValve message keys (four tooltips plus unsupported-host message), expected canonical15999 to16004:
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`

Run two separate official generation invocations and compare all51677 resource hashes. Keep exact generated accounting and reviewed payloadDigest; no hand-edited generated files, recipes/tags/models/catalog identity/material counts or provider registration. Stop and report any unexpected output before retaining it. Source PNGs and exact120 asset lock stay within prior scope.

Before validation, reconcile parent integration normally: retain Vent's exact ALLOW_ALL test and latest unrelated generic-fixture replacement; add PressureValve's separately reviewed exact2000 assertions without deleting parent cases. Test source freeze must include full actual parent, not an old provisional tree. Preserve genuine future-mask/partial opaque snapshots, owned transaction session behavior, actual hit geometry and loaded-only dispatch; no general compatibility or thermal damage-type parity claims beyond the report.

Compile/focused/full tests, actual native/lifecycle, three independent original-world ABC processes, and default formal gates must report real terminal outcomes on precise heads. Keep failed worlds/logs/XML and fresh versus reused distinctions. Existing Vent/other-stage results do not count as PressureValve validation. No independent TCP or natural acquisition is implied. Final evidence ledgers will be reserved separately; root remains sole main CLAIMS writer. This handoff adds no merge authorization.


### PR406 main integration after Filter merge (2026-10-14 01:27 UTC+8)

The user requested merging fully reviewed PRs. PR402 entered main via3563ee61 with exact head0686773. PR406 head10ad860f now has a real merge conflict; no conflict override or unreviewed merge is allowed. Reserve these eight existing paths for a normal isolated merge of current main into the existing Bookshelf branch:
- `docs/PARITY_MATRIX.md`
- `docs/reports/B04-VANILLA-BOOKSHELVES-2026-10-12.md`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`

Only PARITY has a textual stage-append conflict: retain both complete independent stage entries. Four generated accounting files must be derived by the official generators, never guessed or hand-merged. The automatically merged en_us/zh_cn currently contain15254 keys (main15247 plus Bookshelf7), including Filter's any_material key. Preserve all main product fixes and current AGENTS/CLAIMS through a real merge; do not overwrite a prior product tree. Code and source translations currently merge automatically. Report any further conflicting product path before editing it.

After Valve's current full build reaches a terminal result and explicitly releases the sole JVM, this isolated PR406 integration receives a temporary serial validation slot: two independent official generation passes with whole-resource hash comparison, Bookshelf/Filter focused and root test/build. Keep actual heads, fresh versus reused results and all failure evidence; previous4366/14native/ABC3 are historical, not new merged-head execution. Coordinate the exact main baseline with the merge owner before running. Publish only a reviewed minimal integration head, request Codex re-review, and merge only after the user's complete-review conditions are met. Root remains sole main CLAIMS writer.

### PR411 paid Chest recovery and Locker detector review fixes (2026-10-14 01:27 UTC+8)

PR411 fbdf5262/tree900df418, parent Materialdf8, received two concrete review findings: discussion_r4261755466 (undecodable historical paid Chest covers lose raw data) and discussion_r4261755477 (Locker restored detector-face mask missing before first cover removal). Reserve only these eight existing paths in an independent candidate based on that exact published head:
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ChestInteractions.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogDrawerLockerWorldHostTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerGameTests.java`
- `docs/reports/B04-MATERIAL-CHEST-LOCKER-STAGE-2026-10-12.md`

Retain the entire malformed incoming Chest envelope and paid-cover data, fail closed for affected inventory/cached capabilities/menu/tools/destruction/explosion/fire/boss paths, and stage valid full recovery before committing inventory plus covers. A valid complete coverless snapshot clears old recovery state; a partial update must not silently discard the old opaque envelope. Preserve all earlier Safe/Key/Bottle/Material protections and Chest deposit-before-remove pool semantics. No new generic codec/framework.

Initialize Locker detector-face bookkeeping even when no level is attached; world notifications remain server-only. Preserve the previous face removal edge across actual load-then-crowbar operations and complete coverless replacement. Rejected snapshots may not half-commit inventory/covers/mask. Add targeted real snapshots, cached ownership, physical lifecycle and detector/conductor removal regression coverage in the listed tests; do not fabricate native PASS or weaken payment/unload assertions.

No JVM until an explicit serial slot is handed off; no remote publication before static review and the agreed real validation. Future publication updates the same PR411 branch and requests re-review on the new exact head. Forward-port the reviewed fix normally into the active combined Valve/Drain lineage before final combined acceptance. NativeWood and later stacked publication must inherit the corrected real parent rather than the obsolete fbdf tree. Three shared final ledgers and generated resources are not added by this fix window.


### B04 PR406 review corrections — 2026-10-13 17:53 UTC

Owner: dot, within the existing B04 package. This extends the PR406 integration window recorded above; it does not claim another package or relax dependency/write-conflict requirements.

Codex findings on head `10ad860f17fbe011df0d1bfa03199a4bb169a202`: https://github.com/gt6-modern/gt6-modern/pull/406#discussion_r4261966984 and https://github.com/gt6-modern/gt6-modern/pull/406#discussion_r4261966999. Both are confirmed against source. Existing frozen integration test/build must reach a terminal state before source changes. Publication and merging remain blocked until correction, affected validation, and review of the updated head.

Additional exact source/test write paths:
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/recipe/OreDictionaryBookRegistryTest.java`

Scope: restore paid wrench routing before ordinary slot interaction, without importing unrelated unmerged cover handlers; replace full inventory/component network projection with a bounded 28-slot visual-tier projection, preserving authoritative full-component disk persistence and atomic client projection decoding. Update tests that previously expected client inventory replication. Existing PR406 report/PARITY and official generated-output window remains as recorded above. No changes to MachineBlock, MachineBlockEntity, renderer, registry IDs, unrelated families, or another owner's files are authorized by this entry. After fixes, run affected unit and Bookshelf/Filter native integration tests on the exact corrected source; old native/ABC results remain historical. The temporary sole JVM remains with PR406 through the agreed validation, then transfers to the PR411 fix before the pending Valve/Drain validations.


### B04 Crafting Cover1001 source preparation — 2026-10-13 17:54 UTC

Owner: dot, inside the existing B04 package. Parallel source preparation only; it does not reserve a separate ACTIVE package. Base is the frozen Valve integration `4e5cabe12dfc2460e7b96e481d3a7dedbf846135`; current PR406/411 corrections must be incorporated before final combined acceptance or publication.

Exact new-file write reservation:
- `core/src/main/java/org/gt6modern/core/attachment/CraftingCoverState.java`
- `core/src/test/java/org/gt6modern/core/attachment/CraftingCoverStateTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CraftingCoverCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/CraftingCoverCraftingRecipeProviderTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/CraftingCoverTexture.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/CraftingCoverTextureTest.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/0.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/1.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/2.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/3.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/4.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/5.png`
- `docs/reports/B04-CRAFTING-COVER-SOURCE-PREP-2026-10-13.md`

Prepare only exact1001 design-state handling using the existing attachment mode (six displayed designs with compatible interpretation of old legal mode values), the pinned vertical vanilla crafting-table/registered Blank1000 recipe provider and focused tests, six source-original CC0 texture assets and narrow texture mapping/tests, and a source-preparation report. This is NOT integrated runtime, generated output, native execution, acquisition completion, or B04 completion. Do not register the provider or change shared behavior/interaction/renderer/owner persistence files in this initial window. Those exact runtime/test paths will be reserved separately once concrete owner-boundary gaps are scoped. No JVM, datagen, new product PR, client-acceptance claim, or generic recovery framework. Existing IDs, legal host-side restrictions, paid chisel100/crowbar10000 source semantics and passive access policies must be preserved in later integration. Legacy reference remains pinned3703e40308c8c030763fd6297dea8b210d2a77b1/treea164302f62a326208fd2076de6fb7cdb0b4602ee; use it read-only at its current real checkout, never a symlink.


### B04 Crafting Cover1001 runtime source window — 2026-10-13 18:02 UTC

Owner: dot, same B04 package. Continue separately from source-preparation `da07ed08114a250a2bf989cdd10b8d70927f0919`/tree `e3052953245d5f94b146416b77c248766472f3a4`; no JVM while PR411 has the sole slot. Existing 13-path prep scope remains available for necessary integration corrections. Additional exact paths:
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentRuntime.java`
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentBehaviorTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentRuntimeTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/CraftingCoverInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterItemModelProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/SideAttachmentComponentTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineAttachmentPlatformTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/ItemPipelineStateTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntityTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/EnergyEndpointCoverGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04CraftingCoverAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04CraftingCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04CraftingCoverRestartGameTests.java`
- `docs/topics/ASSET_PROVENANCE.md`

Implement exact1001 opening before generic held-item/sneak fallbacks, vanilla per-player CraftingMenu with source stillValid=true, paid chisel100 and crowbar10000, six visuals, correct existing item texture, and no per-tick action or passive state rewriting. Preserve normal authoritative reach/current-owner/permission/held-stack checks, seven existing concrete host families and their legal sides. Tests must exercise recipe consumption, normal crafting/remainders/close, independent grids, source menu lifetime, paid transitions/removal, supported old records and host contents through fresh-owner round-trip, unload and genuine process restart. Simulated/embedded players are not separate TCP-client proof.

Compatibility is the existing schema/configuration and all previously valid signal/mode/slot values, including old legal numeric strings. Display modulo six without rewriting persisted values; only a paid chisel transition changes mode. Do not add a new schema, stricter decode, owner opaque-member framework, or modify the six owner production files. Existing malformed/future-payload catch-and-resave gaps in generic MachineBlockEntity/CoveredEnergyBlockEntity/LongDistanceItemPipelineBlockEntity are recorded as separate known limitations, not claimed solved by this stage. Preserve all prior identity-specific protections.

Provider registration, generated model/recipe/accounting outputs, new localization, shared final ledgers, publication and full acceptance remain outside this source-only window until separately coordinated. ASSET_PROVENANCE append is limited to the six pinned source textures. No unrelated machine or cover changes; source-prep report must distinguish authored tests from executions. Runtime source will be independently reviewed and integrated with PR406/411 corrections and the pending Drain stage before final combined validation.


### B04 PR406 compact-visual lifecycle assertion — 2026-10-13 18:05 UTC

Owner: dot, same PR406 review-correction window. Add exactly `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfLifecycleGameTests.java` to the existing source/test reservation. Static review of correction6e608ca2 found that allSixHostsRoundTripBooksFacingCountdownAndLatch still expects a visual packet to reset disk-restored redstoneDelay107 to -1; compact visual projection intentionally preserves authoritative inventory/redstone state. Update this existing regression to assert unchanged prior persistent state and updated visual tiers. Do not reintroduce inventory/component synchronization, weaken lifecycle gates, or alter unrelated tests. Source-only until the sole JVM returns from PR411; run this affected lifecycle test with the corrected Bookshelf/Filter native set.


### B04 Crafting1001 existing block crowbar dispatch — 2026-10-13 18:10 UTC

Owner: dot, existing Crafting1001 runtime source window. Add exactly `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogDrawerBlock.java` and `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogHopperBlock.java`. Their existing broad crowbar interception runs before shared cover interactions. Narrow only that interception to defer exact CraftingCoverState.ID to the new paid Crafting1001 handler, just as the existing conveyor/pump/robot-arm exclusions do. Preserve legacy-front removal and all other handlers/host permissions; no owner persistence changes. Native tests within already-reserved Crafting files must exercise these dispatch paths and unsuccessful payment. The reserved CraftingCoverInteractions class may contain the narrowly scoped secondary-use event route necessary for actual held-item/sneaking block use, preserving prior event cancellation and explicit deny. No JVM until a separate slot is granted.


### B04 Crafting1001 retained-cover recovery routing — 2026-10-13 18:23 UTC

Owner: dot, same Crafting1001 runtime source window. Add exactly `neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java` for routing paid crowbar recovery of an already-installed exact1001 before ordinary bookshelf slot interaction. This path also has the separately isolated PR406 correction; preserve that correction when combining the branches before validation.

Static review of78a62d8f found the shared Crafting handler wrongly requires new-installation permission even for recovery of a retained paid cover. Normal Bookshelf rotation can retain a cover on its new book face, and historical Drawer/Hopper front covers already have a source-defined paid recovery path. In the previously reserved Crafting handler/tests, separate current-owner/reach/held-stack/permission checks from new-installation/ordinary-use side restrictions, allowing only existing exact1001 paid crowbar recovery on those faces. Do not expand legal installation sides or bypass cancellation/access rules. Verify via actual block/game-mode dispatch for rotated Bookshelf and retained Drawer/Hopper front cover, including insufficient payment. No new owner persistence or generic recovery framework. No JVM until separately granted.


### B04 PR411 comparator isolation follow-up — 2026-10-13 19:07 UTC

Owner: dot, existing PR411 correction window, no new paths. Codex on actual81574da1 found https://github.com/gt6-modern/gt6-modern/pull/411#discussion_r4262819950: opaque Chest still exposes cached inventory through comparator output and does not notify output changes on entering/leaving isolation. Within the existing MachineBlock/MachineBlockEntity/host-test/native-lifecycle/report reservation, gate this comparator output and notify after the opaque state is set or cleared using the existing setChanged neighbour-output contract. Add actual comparator/lamp transition regressions and preserve whole owner snapshots and normal Chest behavior. Source-only until PR406 releases the sole JVM; new source must be validated and re-reviewed before merging.

### B04 combined review-fix and remaining cover integration — 2026-10-13 19:07 UTC

Owner: dot, same B04 package, an isolated descendant of frozen Valve4e5cabe12dfc2460e7b96e481d3a7dedbf846135. No new package claim. Reuse that existing checkout and build area rather than duplicating a full resource tree; preserve old source commits and execution evidence. Initial work is source-only while PR406/411 own the serial JVM. Current/future source changes from those correction tasks must be reconciled before final validation.

Exact integration write window (union of previously reserved stage paths and the confirmed missing mainline corrections):
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentBehavior.java`
- `core/src/main/java/org/gt6modern/core/attachment/CatalogAttachmentRuntime.java`
- `core/src/main/java/org/gt6modern/core/attachment/CraftingCoverState.java`
- `core/src/main/java/org/gt6modern/core/attachment/DrainCoverProfile.java`
- `core/src/test/java/org/gt6modern/core/attachment/B04SelectorAttachmentLogicTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentBehaviorTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/CatalogAttachmentRuntimeTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/CraftingCoverStateTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/DrainCoverProfileTest.java`
- `core/src/test/java/org/gt6modern/core/attachment/ProgressScaleAttachmentTest.java`
- `core/src/test/resources/org/gt6modern/core/attachment/drain-cover-source.tsv`
- `docs/DECISIONS.md`
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`
- `docs/reports/B04-COMBINED-COVERS-INTEGRATION-2026-10-13.md`
- `docs/reports/B04-CRAFTING-COVER-SOURCE-PREP-2026-10-13.md`
- `docs/reports/B04-DRAIN-COVER-RUNTIME-2026-10-13.md`
- `docs/reports/B04-DRAIN-COVER-SOURCE-PREP-2026-10-13.md`
- `docs/reports/B04-FILTER-REVIEW-FOLLOWUP-2026-10-12.md`
- `docs/reports/B04-MATERIAL-CHEST-LOCKER-STAGE-2026-10-12.md`
- `docs/reports/B04-VANILLA-BOOKSHELVES-2026-10-12.md`
- `docs/topics/ASSET_PROVENANCE.md`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/standalone_multi_item_technological_1001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/standalone_multi_item_technological_1020.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/crafting_cover/1001.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/drain_cover/1020.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/fluids.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/items.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/items_fluids.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/prefix.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/reset_fluid_filter_cover.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/filter_blocks/reset_item_filter_cover.json`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04CraftingCoverAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04CraftingCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04CraftingCoverRestartGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04DrainCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04DrainCoverRestartGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04DrainCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/CraftingCoverInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/DrainCoverHosts.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/DrainCoverRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/SideAttachmentInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/CraftingCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/DrainCoverTexture.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/DrainCoverTooltips.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/FilterScreen.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/SideAttachmentRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/CraftingCoverCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/DrainCoverCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/FilterBlockCraftingRecipeProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterItemModelProvider.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BookshelfLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04FilterAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04FilterGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BookshelfInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogDrawerBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogHopperBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ChestInteractions.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/EnergyEndpointCoverGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogFluidPipeRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/ComponentFluidPipeTank.java`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/0.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/1.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/2.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/3.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/4.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/crafting/5.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/back.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/front.png`
- `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/cover/drain/sides.png`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/DrainCoverHostContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/DrainCoverRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/attachment/SideAttachmentComponentTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/CraftingCoverTextureTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/DrainCoverTextureResourceContractTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/DrainCoverTooltipsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/client/FilterScreenResourcesTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/CraftingCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/DrainCoverCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/FilterBlockCraftingRecipeProviderTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/SpecializedCoverAssetLockTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogBookshelfRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogChestWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogDrawerLockerWorldHostTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/FilterRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/ItemPipelineStateTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineAttachmentPlatformTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/recipe/OreDictionaryBookRegistryTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/BrassItemPipeBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/BronzeFluidPipeBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntityTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/DrainCoverOwnedTargetTest.java`
- `neoforge/src/test/resources/org/gt6modern/neoforge/data/drain-cover-recipe-source.tsv`

Order and boundaries:
1. Forward-port the missing Filter402 product paths from the real path-limited10ad860f→40f12a4a integration diff. Its dedicated Filter code/tests and six recipe outputs remain pre-fix in the Valve/Drain/Crafting branches. Preserve later StarterTranslations entries and add only the missing any_material entry. Do not import stale coordination/rebaseline files or pretend incomplete original0686773 ancestors are present.
2. Bring the actual reviewed PR411 correction and its new comparator follow-up forward, preserving later MachineBlock barrel/box/chest/drawer fire and material-wrench-storage rules, existing owner guards, and deposit-before-remove. Preserve all report histories; never relabel prior runs as combined-head results.
3. Bring PR406 compact-visual production/tests and necessary corrected fixtures forward. The Valve branch already has paid wrench handling plus later paid-cover dispatch: retain it rather than replacing BookshelfInteractions with an older version.
4. Normally merge Drain79e02dc9 and Crafting4f842601. Resolve additively: Vent/Valve/Drain ALLOW_ALL tests, Drain's CoverRedstoneConductorIN generic fixture, exact Crafting handler, Drain generic exclusion/NONE guards, and both provenance sections. Keep the existing conditional finite Drain environment/event-loading limits, source thermal differences and all stated unsupported dependencies.
5. Register only the two prepared Drain/Crafting recipe providers in Gt6DataGenerators, integrate the real existing legacy item texture mappings for1001/1020 (both existing generated item models currently use iron_nugget), and generate only from official tools once the JVM is granted. The enumerated generated outputs may change only as official output; do not hand-edit counts/digests or replace newer outputs with old branch versions. If additional paths change, stop and extend the exact window before committing them.
6. Freeze a real combined head, review conflicts semantically, perform focused corrections/policy tests, two independent official generation passes and a combined test/build. Run affected native behavior and still-unrun Valve/Drain/Crafting/restart stages serially. Reuse only unchanged-code evidence with explicit original-head attribution; do not claim unrun whole-head passes or independent TCP proof. Final shared ledgers are append-only after measured results. Publication/merge remains subject to the actual latest review/dependency requirements.

Do not write main product files directly, change another owner's code, delete worlds/evidence, introduce source/build/world symlinks, invent Git ancestry, broaden finite-stage promises, or launch a second JVM. Preserve user-pending cleanup/cancellation boundaries.


### B04 PR407 normal main integration — 2026-10-13 20:10 UTC

Owner: dot, same B04 package. PR406 was merged normally as main3687f5cebef13243be6385ac489edf732cfbac8b after latest77496fb0 review and requirements. PR407 head93af951e51a79be7867da6d9ef2022cb796639b6 is now based on main and has merge conflicts; preserve its real ancestry and normally merge latest main. Read-only merge establishes actual base10ad860f and exactly five conflicts: PARITY plus four derived JSON files; no Java conflicts. Reserve these eight paths for this isolated integration and truthful validation reporting:
- `docs/PARITY_MATRIX.md`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `docs/reports/B04-VANILLA-BOTTLE-CRATES-2026-10-12.md`

Preserve both PARITY append histories and main's exact paid-wrench/compact Bookshelf repairs, plus all Bottle code and prior evidence. The clean language merge has15260 keys; neither old side's accounting/digest is valid. Generate outputs only through official runData/generateReviewedContent, repeat to establish deterministic bytes, and inspect additional drift before extending scope. Do not hand-edit counts/digests, overwrite newer outputs with an old branch, or claim the conflict-bearing preview as a valid tree. Reuse the retired Bookshelf checkout only after its archive worker explicitly hands it off; keep old heads, worlds, logs and archive receipts. No new full checkout or source/build/world symlink.

Source-only conflict preparation may proceed inside this window; official generation and all JVM validation remain blocked until measured disk headroom meets the existing budgets and the serial slot is granted. Then run focused Bottle/Bookshelf/shared-host contracts, affected native regressions and the required combined test/build; keep old restart/full-suite evidence tied to its actual inputs. Publish only the resolved validated normal-merge candidate, request fresh Codex review and satisfy repository/dependency conditions before merging. Root remains sole main CLAIMS writer; combined Valve/Drain/Crafting validation uses its separate frozen checkout and no concurrent shared-file writer. No world/evidence deletion is authorized by this entry.


### B04 PR407 bounded bottle visual synchronization correction — 2026-10-14 08:49 UTC

Owner: dot, existing B04 owner; latest PR407 head32feb06daf52d6dbeca644a849bffd29a6253400. Codex review4268584474 identifies full ItemStack component payloads in Bottle Crate tracking updates. Reserve only these eight existing paths for a narrow client visual projection, matching renderer and client occupancy prediction, regression tests and truthful report:
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogBottleCrateRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/client/BottleCrateRenderer.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/BottleCrateInteractions.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/CatalogBottleCrateRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04BottleCrateGameTests.java`
- `docs/reports/B04-VANILLA-BOTTLE-CRATES-2026-10-12.md`

Preserve authoritative full server inventory, save/load and portable ItemStack components exactly; only client-bound tracking/update representation and client prediction may change. Bound the nine-slot visual data; preserve empty/filled glass, fluid identity and potion appearance without serializing arbitrary carried components. No registry, catalog, recipes, translations, asset imports or generated-output changes are authorized. Validate large-component packet bounds, atomic client-only decoding and full server save/portable retention, plus affected native click/render-data behavior.

Review4268584485's UV scaling claim must be judged against exact Minecraft1.21.1 API: TextureAtlasSprite directly interpolates normalized coordinates and vanilla FaceBakery divides model UVs by16 before access. Do not multiply existing normalized inputs by16 merely to satisfy that claim; preserve source evidence and request re-review.

Write only the isolated PR407 checkout. The separate combined317ed75b checkout remains frozen for its current evidence; no concurrent edits there. Its later forward-port of this fix requires a new explicit source baseline. Combined validation owns the serial JVM until normal shutdown/release; PR407 source work may proceed without JVM, then uses the same queue. Preserve prior outcomes and archives. Root remains the sole main CLAIMS writer. Publish corrected source only after review and actual tests, request latest-head Codex review, and merge only after all applicable findings and repository/dependency gates are resolved. No world/evidence deletion or broad framework refactor.


B04 PR407 bounded-display window addendum — 2026-10-14 08:59 UTC: add exactly `docs/DECISIONS.md` as the ninth path. Append a dated amendment immediately below the existing 2026-10-12 Bottle Crate presentation bullet, preserving its historical wording and every other decision. Explicitly supersede only the old full-item-snapshot display contract with fixed nine-cell visual projection, document third-party component-dependent cosmetic fallback, unchanged full server persistence/portable ownership and unchanged Minecraft1.21.1 normalized UV semantics. This is the scoped consequence of review4268584474, not permission for unrelated decisions or registry/asset changes. All other isolation, review and serial-JVM conditions above remain unchanged.


### B04 combined native fixture corrections — 2026-10-14 10:07 UTC

Owner: dot, existing B04 package, isolated descendant of frozen317ed75b2113e1dbdfe7de57a94a0e52497368a0. Retain failed native55-r2 evidence (27 pass,23 fail,one crash-started,4 unattempted); do not relabel it. Reserve exactly these five paths for source-backed fixture corrections and reporting:
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04CraftingCoverLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04DrainCoverWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PressureValveWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PressureValveLifecycleGameTests.java`
- `docs/reports/B04-COMBINED-COVERS-INTEGRATION-2026-10-13.md`

Correct only: NeoForge cancellation already forces useBlock/useItem FALSE; Drain default owners must be outside vanilla GameTest's persistent structure-ticket footprint while retaining their own transient tickets and no-persistent assertion; seven immediate Valve cases must wait on actual owner age>2, not generic Vent fresh-tick readiness; real24B source to10B drum must conserve10B accepted+14B retained using saved long amounts (the next tick skips the non-full source); absent registered GAS<260K must produce an explicit individual GameTest failure instead of uncaught server-crashing Optional exception. Do not invent a fluid, change phase/temperature gates, disable the case, or count unavailable cold-native coverage as PASS. No production/runtime/catalog/registry change is authorized by this fixture window. Preserve the dedicated age1/2/3 threshold case and all strict ownership/unload checks.

Root-reviewed external proposal is44 additions/15 deletions across four test holders, with exact317 base hashes; require independent review, new real source commit/binding/checkpoint and source-specific rerun before any result claim. PR407 owns the sole JVM until explicit normal release. Source-only corrections may proceed in the isolated combined checkout, but do not touch PR407 files or its genuine legacy checkout. No source/build/world symlinks, evidence/world deletion, all-red reclassification, or main product writes. Future integration of the separate Bottle visual fix requires its own reviewed baseline.


### B04 root coordination update — 2026-10-14 10:30 UTC

PR407 is MERGED at `0abc9ee5bb96da18d219cb2abc5387bbeec4c8c4`, ordinary parents `2d58c087b1715f3a147af552f9b31903555a6588` + reviewed `2c8382e67696cf026c1dd74dcec990ca3413154e`. Latest-head Codex clean: https://github.com/gt6-modern/gt6-modern/pull/407#issuecomment-6166185559 ; all four review threads resolved. Tested product tree `cc2108be347a7c1fa50af0e8f1b26ea97b56e7b9`: 66 focused, 4,396 full Java, 21 targeted native PASS with clean lifecycle. Native21 is not full-default native or TCP evidence. Branch retained. Close the PR407 correction write window.

Combined fixture baseline `8a8311ca19d2a2d8314e4db1ea56cfee8100dda2` remains separate. Native55-r3 was interrupted by session transport loss: 38 lime, 2 red, 41 submitted, no terminal receipt. Original process state UNKNOWN; no normal shutdown or full acceptance claim. Full partial evidence preserved. Do not start another JVM pending reliable lifecycle/isolation resolution. Within the existing Drain holder + combined report window, permit source-only correction of demonstrated fixture prerequisites: use a real lava-accepting finite-capacity host for the lava short-capacity case; preserve natural mob physics, remove autonomous goals rather than NoAI, assert non-peaceful difficulty for the future fresh test world. Retain all source conservation, exact fluid, actual collision callback, 20/5 timing and non-vacuous per-species yield checks. No production or catalog changes. New commit and fresh validation required; no old result relabeling.

Reserve root-owned PR408 integration window on `agent/dot/b04-mechanical-safes-stacked` (verify actual branch before writing), beginning from actual Safe head `0c1e1b0f85dcf61d4565d58b02709c9d1a7287a9` and latest main including this coordination update. Preserve true merge-base `93af951e51a79be7867da6d9ef2022cb796639b6` and real ordered parents Safe + main. Inherit main-only paths verbatim, including all Bottle bounded visuals, Bookshelf wrench/compact and Filter fixes; do not import unrelated combined/source features. Root remains sole CLAIMS author.

Explicit overlapping resolution paths:
- `docs/DECISIONS.md`
- `docs/PARITY_MATRIX.md`
- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineBlockEntityTest.java`
- Safe integration evidence may append only to its existing Safe stage report, after verifying its exact path.

Current preflight has 11 overlaps and 5 conflicts, including two automatically merged gameplay/test files. Preserve Safe quarantine, unreadable-record guards, exact-once pending refunds, ownership/facing plus Bottle saveVisual/loadVisual and large-packet regressions. Resolve parity prose by retaining both sides' evidence and historical source attribution. Generated conflicts require official generation and a second deterministic pass, not hand-edited accounting. Source-only preparation may proceed now; JVM/datagen/build/native execution is blocked as above. Fresh-source tests, new-head Codex re-review and normal repository requirements remain mandatory before any future merge. No PR408 publication or merge is claimed here.


### B04 isolated native recovery — 2026-10-14 11:08 UTC

The original native55-r3 remains INTERRUPTED / original process UNKNOWN. Its world and evidence are preserved; no claim of original process exit or machine-wide JVM exclusivity is made. The earlier unconditional no-new-JVM coordination hold is narrowed only for the following independently reviewed isolated recovery attempt, after its source/driver checkpoint readback and root launch grant.

New isolated source is `f918595ea70abfb87f3f9cd197ed9ef6cbe4a6e4`, tree `c48b210865013fc21b1ad76d523b45d747066ec4`, real parent `8a8311ca19d2a2d8314e4db1ea56cfee8100dda2`. Only the Drain native holder and combined report changed; independent fixture review CLEAR, runtime still NOT_RUN. The official combined checkpoint is byte/SHA and manifest verified. PR408 unfinished source preparation is separately checkpointed; its generation remains NOT_RUN with four unresolved generated files.

New recovery uses independently cloned modern and genuine pinned legacy repositories, private toolchain/cache seed copies, HOME/TMP/project cache/build outputs/ports/world/logs, and no symlink/hardlink/alternates or reused old world. Stable source-before/source-after/target cache hashes verified the seeds. This isolates writable paths, not physical RAM or the old unknown process.

Only targeted native55 is submitted for this controlled attempt. External driver independent review CLEAR: launcher 256 MiB, daemon 1 GiB, server 3 GiB, offline and one worker; startup MemAvailable at least 6 GiB, runtime below 2 GiB latches RESOURCE_INVALID and attempts normal save/stop. OOM, long GC, abnormal/incomplete shutdown and execution timeout cannot count as product acceptance. Actual JVM identity and namespace are written atomically, RCON requires verified process identity and owned non-conflicting ports, and same-observation namespace is required for exit proof. No old process is killed or manipulated. Source must remain byte-bound throughout.

This is a deliberate bounded recovery under remaining shared-memory uncertainty, not assurance that simultaneous worst-case heap maxima fit. If resource or lifecycle gates fail, preserve the failure and stop further launches. All other new JVM work, generation, full Java and ABC remain blocked until this new process reaches a verified terminal state and root grants the next lane. Cold-gas prerequisite failure remains explicit; do not fabricate content, skip it, or relabel partial native results as full-default acceptance.


### B04 sequential lane handoff — 2026-10-14 11:29 UTC

The new isolated f918 native55 attempt completed all 55 cases: 53 PASS / 2 FAIL. Exact failures are Valve physical eviction and unavailable catalog GAS below 260 K. Normal save/stop, exit 0, cleanup_accepted and actual server PID401/startticks3494226 absent in its original observer scope are recorded; source before/after matches. The test driver returns failure for real test failures, not resource/abnormal termination. No OOM/resource-invalid/long-GC condition was observed. This does not turn the old interrupted r3 into a completed run.

Release the new native lane and reserve it sequentially for PR408 official generation/verification, once final external wrapper review and root grant are satisfied. Reuse only the new isolated toolchain/private Gradle dependency home with normal Gradle locking; PR408 has independent source/build/project cache/HOME/tmp/runData/logs and a real separately cloned pinned legacy. The prior receipt proves observed server exit plus launcher completion, not invented per-PID exits for unobserved Gradle processes. Do not claim machine-wide exclusivity.

Authorized official task sequence: runData then generateReviewedContent, repeated twice, followed by verifyMachineCatalog, verifyReviewedContent, validateLocales and verifyMachineUiExtractionGate. Keep the six previously reserved generated paths as the allowed byte-difference window, while monitoring all tracked/untracked source outputs and both complete generated roots; any extra changed payload stops the sequence and is preserved. No hand-edited counts or silent deletion. Runtime observation must verify actual heap/paths/process identity, startup 6 GiB and runtime 2 GiB memory gates; offline, one worker, no build/configuration cache. Only this world-free driver-owned verified process group may receive one SIGTERM after invalidation; no SIGKILL, old process signals or game-world manipulation. Wait for exact new process exits before the next stage. New content still requires final-source tests and Codex review before merge.

Meanwhile, the combined Valve fixture investigation is source-only within its existing holder/report window. Initial evidence indicates the eviction fixture at a chunk corner retains neighboring owned transient tickets while releasing only the owner ticket. Any correction must release/restore its own complete ticket set and retain original 1800-tick budget, actual removal, stale-handler and all subsequent assertions. Cold-gas native remains unresolved; no invented production content or silent test bypass.


### PR408 build observer correction — 2026-10-14 11:46 UTC

Repeated first-step attempts were stopped by observer false positives during legitimate Gradle/NFRT infrastructure startup, before providers ran; each retained INVALID evidence, verified termination and zero source/generated drift. Do not misclassify these as product failures.

The observer role list is narrowed to proving actual target task execution, not an exhaustive allowlist of every infrastructure helper. A non-target Java child may continue as an explicitly unclassified trusted build-infrastructure process only with pinned JDK, unique run nonce, captured exact parent lineage, private working/environment paths and no forbidden old write paths. It cannot satisfy target-task execution proof or claim a fixed heap not observed. Missing origin/nonce/lineage/path checks still invalidate. Exact runData/migration task markers and their 2 GiB/1 GiB settings remain required; the explicit NFRT wrapper remains 1 GiB. Actual low-memory and lifecycle invalidation remain mandatory.

For this world-free PR408 build only, extend the previous SIGTERM limit narrowly: after resource invalidation, each verified current-run infrastructure JVM that detached from the original launcher group may receive at most one single-PID SIGTERM, immediately revalidating PID/starttime/executable/nonce ownership. Do not signal old r3, other tasks, unknown processes, or use SIGKILL. Preserve partial outputs and wait in the same observer for actual exits before any further stage. Independent review is required for the revised observer before retrying the existing authorized official sequence. No product or generation scope expands.


### B04 / PR408 validation handoff — 2026-10-14 12:20 UTC

PR408 official integration generation and all four verification tasks passed. Two real merges are frozen: `3132791e2b26d3bafdc99303d0053815a7c5f602` (Safe0c1 + main867a), then `8df17c69f35941d9c197348fdd4195934b9cd7c5` (313279 + main7ddf), tree `ed35c28862f94191621eb2d6a2758e73aa653d3a`; the second merge is CLAIMS-only. All 68,176 raw tracked files match index. Official full checkpoint and all 90,937 members were read back. Generation determinism is 47,897 identical payloads, second runData zero writes/deletes. This is not yet Java/native/restart acceptance or publication.

Combined corrected source `1c2e8096165a6ec75ff4949ba3fe760ead24a1a6` completed a new full 55-target invocation: 54 PASS, one explicit missing catalog cold-gas prerequisite FAIL. The owned-neighbor-ticket physical eviction case now passed without weakening its assertions. Normal save/stop/exit0 and original-observer actual server PID199/startticks3805075 exit are verified; source unchanged and no resource invalidation. Old interrupted r3 remains UNKNOWN. The cold failure is not skipped, relabeled or resolved by these results.

Hand the released new lane to PR408 frozen8df Java acceptance: two focused module steps, four explicit fresh module tests, then build, each with source binding, fresh XML and exact lifecycle/resource evidence. Only this Java sequence is launched after root/independent review; target Test executors use 3 GiB, startup floor 7 GiB, runtime floor 2 GiB, one worker. Existing trusted-infrastructure and scoped invalidation rules remain. Native35 and Safe restart ABC are separately prepared but remain unlaunched until their own review and subsequent lane grant. No concurrent new JVM stage; other work is source/read-only.


### B00 目录契约续接窗口 2026-10-16

Owner 于 2026-10-16 明确要求处理 B00 未完成项。沿用原 B00 owner GPTdot，恢复 ACTIVE；源码由 GPT 直接实现，不委派外部编码模型。当前 main 基线为 328d05ebfe787e36c0eb7feb2b29c0a300f51937；任务分支 agent/dot/b00-catalog-contract-followup。

#404 的材料和能源字段分别处理：395 条 MT.DATA.* 在 materialExpression，不是电压列；按固定旧版 3703e40308c8c030763fd6297dea8b210d2a77b1 的具体 tier 数组映射 materialId。能源解析修复仅覆盖实际源表达式，不能把没有 NBT_CAPACITY 的 battery/charger 人为填成运行时派生容量；已有 BatteryBox 的 tier 运行时算法不改。实际受影响行数以修复后的源对照测试为准，不沿用“395 台零电压”误读。

本次精确写入范围：
- tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java
- tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java
- tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java
- core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java
- migration/generated/machine-catalog.json
- core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv
- docs/COORDINATION/CLAIMS.md
- docs/reports/B00-CATALOG-CONTRACT-FOLLOWUP-2026-10-16.md

官方生成也读取/写出 migration/generated/machine-catalog-summary.json 和 migration/resolutions/006-t127e-machines.json；本轮身份、族、计数不应变化，要求它们字节不变，否则停下核对范围。保留 B04 未合入候选对同生成器的既有身份/族展开；分支独立准备、共享增量显式合并，不整文件覆盖。Java/Gradle 验证与 B04 共用串行执行窗口，避免资源竞争。

#325/#389 先复核现有 native reporter / gametest_gate.py 和当前候选完整证据。手动 candidate gate 已是记录在案的选择；JSON/nightly、源集搬迁和其他纯维护方案不自动升级为 B00 新硬门。当前 17 个开放关联 Issue 逐项归因，不整体关闭；#348 保留已闭合结论。B11/B13 未认领，聚合账本在明确交接前仍由 B00 暂管。

验收必须包含源对照边界回归、正式生成零差异、test/build 及当前组合树适用 capture/逐 ID 比较。修复只经任务分支/PR 独立审查交付；本次状态更新不是修复通过或整包完成证明。

#### 被替换的 B00 行历史快照（2026-10-05；不再授权当前状态）

```text
| B00 恢复主线和统一基础契约 | DELIVERED_PR | dot（统筹/审核/验证）；Viito CodeBuddy-CN/deepseek-v4.1-flash（实现） | `agent/dot/b00-native-acceptance-repairs` / `a10db9a1a6631e8dd5db6f2b25f128f4961536fd` | 已合并 #370 的 B00 后续修复：DungeonGT 确定性规划、单 chunk 放置及书架槽适配；彩色整块分派/资产、barrel nozzle 接口、fixture 隔离及配方候选类顺序；#374 首轮审查修复彩色掉落绕过爆炸条件、三个专用金属 drum 缺失 nozzle 宿主；保留 G08 和已合并 B10/#371 | [原 PR #370](https://github.com/gt6-modern/gt6-modern/pull/370) 已由外部合并，所合入 head 为 `7ca8613`，不含本轮修复；[后续草稿 PR #374](https://github.com/gt6-modern/gt6-modern/pull/374)。原修复候选的 flat A/B 各 511 例、507 通过，仅 4 项环境前置条件红；seed `602214076000` 的对应 4 项正常地形/跨进程重启门及 dungeon 原生回归通过；原候选 test/build 3,024 Java、53 Python 通过，47,288 生成文件零变化。审查前 `1e55d3b` 组合树 datagen/test/build 通过，合计 3,025 Java 测试，53 Python 复验通过；第二次 datagen 写入/移除均为 0，两轮校验的 47,288 生成文件均字节不变；详见 [当前 parity](../PARITY_MATRIX.md#b00-normal-world-repair-follow-up-open-2026-10-05)，不得将原候选的原生证据视为本组合树重跑。首轮两项 P2 修复后的 focused 16/16 通过；当前 flat A/B 各 515 例、511 通过，仅原四项环境前置条件红，四个新增原生回归双通过，逐 ID 比较通过；当前 test/build 合计 3,036 Java、53 Python 通过，datagen 写入/移除 0、47,288 文件字节不变；新 head 独立复审待完成；1005 留 B04/B03，1025 仅控制 cover，DungeonGT 完整语义留 B09；本轮未合并、未解锁 | 2026-10-05 23:09 |
```


### B00 #404 旧目录快照回归追加 — 2026-10-16 06:02 UTC+8

正式 build 在 B00MachineIdentityTest 的旧整行 SHA-256 断言处失败。该快照钉住 eaf9af81 的材料/能源占位值；本次已逐字段对照固定旧版验证的 395 个 materialId、159 个 input、114 个 output、38 个 capacity 更正会合法改变该快照。仅追加上述单个测试文件窗口：保留 1,388 行、原 12 个 storage 排除项、每个字段及行序的完整哈希覆盖，更新已核验目录的固定快照并保留旧基线说明；不得删除断言、屏蔽字段或将运行时结果当期望值。产品源码与生成范围不扩大。原失败 XML/回执保留，修正后重新运行完整门禁；当前尚未通过 build。


### B00 / B04 pinned-legacy CI checkout window — 2026-10-16 06:32 UTC+8

Owner: GPTdot, coordinating the existing B00 baseline and B04 validation work. This addendum supplements the existing rows; it changes no package owner, status, dependency or completion claim. Exact shared write window:

- `.github/workflows/ci.yml`: supply the read-only `GregTech6/gregtech6` source at the repository-pinned commit `3703e40308c8c030763fd6297dea8b210d2a77b1` to the existing CI source validators before they run; the observed missing-source failure is hosted CI run `38815462700`. No source-validator bypass, assertion reduction, changed legacy pin, permission expansion, secret requirement, dependency upgrade or replacement of test/build commands.

- `docs/DECISIONS.md`: append a bounded amendment to D129 decision (3), superseding its CI no-submodule-checkout policy and the corresponding claim that CI cannot verify fresh source re-derivation. Preserve D129 (1)/(2) source-absent local compatibility, tracked-artifact tests, the wrapper-jar pin check and historical evidence. No unrelated decision or gameplay-policy change.

Both exact paths are reserved in the current B00 board row under GPTdot, the single writer coordinating B00 #424 and B04 #408 validation. The missing-source failure in run `38815462700` shows that the actual source-validating CI task requires the pinned source; adding that source is stronger verification, not a validator bypass. D129's earlier CI checkout policy must therefore be explicitly amended with the workflow correction. The workflow and D129 amendment implementations are separate reviewed changes; this registration does not implement either or assert that full CI is green. Recheck latest main and competing claims before applying them.

### B04 composed-candidate shared and generation windows — 2026-10-16 09:44 UTC+8

Owner: GPTdot, continuing the existing ACTIVE B04 claim on `agent/dot/b04-storage-transport-control`; no new package claim. Registration baseline: actual main `a33481f5c7fececd4d508d391424f7c528a4b171`, with merged #425 CLAIMS blob `bc2f9801afe1c1698d2cd06c2a2e521e813b350c`, including the B00 board-row CI/D129 scope, B00 snapshot-test window and merged #418 handoff. Retain the B00 current row, its #404 implementation window and historical evidence unchanged.

Dependencies remain explicit: B00 #424 supplies the catalog parameter contract; B04 #408, #409, #410, #411 and #401 are in-flight dependency/integration references, not proof of latest-main delivery. Reconcile their actual latest heads, reviews and dependency order before publication/merge. Do not copy a complete older branch over another owner's work. #418 is already on this baseline and must not be applied twice. B03/B08 real providers and B12 external cold-gas compatibility remain outside this registration; no dependent-package implementation or completion is claimed.

Shared entry points below have only the named B04 consumer increments. B10 retains its current MachineBlockAssetsProvider/resource/provenance ownership outside Button32711 and USB/HDD19000/19001. The repository coordinator has explicitly approved GPTdot serial integration of this shared file for this round, retaining B10 changes and submitting the unified result for review. This records the coordinator's integration decision, not a claim that B10's author handed over the package. GPTdot is the only writer of the composed shared file during this integration; B10 ownership and independent in-flight branches remain intact. Preserve the latest-main sensor delta and all B10 outputs; no directory wildcard is granted. B00 catalog integration and B04 changes use one serial writer and one separately released validation lane.

#### Exact shared consumer increments

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`: B04 Button/USB/universal-control interaction, lifecycle and detector dispatch only; preserve storage, covers and existing machine behavior.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`: Compose Button/USB runtime, universal-control/detector and #401 relay boundaries; retain independent sensor/storage/cover state and B00 contracts.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java`: USB inventory/data and B04 universal-control capability registrations only.
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java`: Dedicated Button32711 and USB/HDD19000/19001 constructors only.
- `neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Menus.java`: B04 USB menu registration only.
- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`: B04 Button/USB render, screen and client integration only.
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`: Register the composed B04 cover circuit/recipe, USB acquisition and #401 recipe providers only.
- `neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java`: Call the B04 Button and USB translation registrations; preserve unrelated keys.
- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`: Button32711 and USB/HDD19000/19001 specialized branches, plus exact preservation of B10 #422 head `951020607e4985c437887587255d52c93fae2a8d` property-driven dispatch and helpers. Keep all three #422 dispatch corrections; retain current-main sensor assets and every other B10 branch. The B04 dedicated early branches remain ahead of the general B10 dispatch.
- `neoforge/src/test/java/org/gt6modern/neoforge/data/MachineBlockAssetsProviderTest.java`: Assertions for those same three B04 identities only; preserve other B10 asset expectations.
- `docs/topics/ASSET_PROVENANCE.md`: Append source/provenance for the B04 Button/USB assets only; preserve B10 entries.
- `docs/DECISIONS.md`: Append actual B04 stage decisions only; no global completion changes.
- `docs/LEGACY_MAPPING.md`: Append actual B04 source mappings only; preserve existing package mappings.
- `docs/PARITY_MATRIX.md`: Append measured B04 candidate evidence and outstanding gates only; no inherited-run relabeling.

#### Shared validation fixtures only

The following finite paths are limited to the already prepared mock-player cleanup/lifecycle boundaries, declared required-profile correction and exact Locker fixture correction. Preserve all behavior assertions, test identities and honest failure classification; do not remove tests, weaken requirements, alter known-red baselines or implement B01/B02/B06 gameplay. Shared validation belongs to the existing B00/B04 coordination, not new claims on those packages.

- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04MachineSwitchGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PressureValveWorldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B01NaturalBedrockLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B01WorldResourceAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04FluidPipelineAcquisitionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04MediumFluidPipeSupplyGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04SensorPanelGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B04WorldSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/BasaltBrickIdentityGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/CellPlacementCollisionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/FoodBaleIdentityGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/FoodExtendedConsumptionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/FoodItemConsumptionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/FoodVanillaTrackerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/GameTestPlayers.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/GameTestPlayersGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/LegacyColoredMaterialGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/LegacyGrassVariantGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/LegacyMachineColorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/RequiredGameTestProfiles.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/SensorRedstoneNeighbourGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolAnvilGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolAnvilHammerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolAnvilSplitGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolAnvilVanillaIronGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolAutomaticAnvilGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolBasinGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCoinLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCoinPlacementGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCoinageAliasGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCoinageAutomationGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCoinageConfigurationGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCoinageHammerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCoinageInputGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolColdCrucibleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCraftingConfigurationGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCraftingExternalAtomicityGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCraftingOutputGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCraftingSelectorTagGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCraftingSourceLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCraftingSupplyGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCraftingTableGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolCrucibleReloadGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolFaucetBlockedHeatGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolFaucetConfigurationGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolFaucetFlowGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolFaucetPlacementGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolGrindstoneContinuityGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolGrindstoneDisenchantGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolGrindstoneGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolGrindstoneSharpeningGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolGrindstoneSupplyGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolJuicerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolJuicerRecipeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMixingBowlGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMixingBowlLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMixingBowlRecipeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMixingBowlRemainderGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldConfigurationGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldInspectionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldInteractionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldInventoryGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldPortableGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldSideInteractionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldThermometerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMoldTransferGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolMortarFamilyGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolSiftingBehaviorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolSiftingInputGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolSiftingLastInteractionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolSiftingLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolSiftingPotionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/ToolThermalExceptionsGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/TreePlantServerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogChestGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogDrawerMenuGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04CatalogLockerSwapGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ChestLockerLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourceLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ContainerSensorSourcesGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorInventoryGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassControllerCoverTapeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassStorageDuctTapeGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassStorageInteractionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MassStorageLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04MaterialStorageGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04WeightSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolAnvilBendSideGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolAnvilChanceReviewGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolAnvilPotionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolAnvilSourceReviewGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04SelectorTagInteractionGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/worldgen/G02NaturalOreLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/worldgen/G04NaturalOreLifecycleGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/gametest/RequiredGameTestProfilesTest.java`

#### B00/B04 catalog transition

Serialize with the existing B00 #404 owner; preserve B00 material/energy parameter correction and B04's existing identity/family expansion. The exact shared generator/regression paths are:

- `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyMachineCatalogGenerator.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/LegacyMachineCatalogGeneratorTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B00MachineIdentityTest.java`
- `core/src/test/java/org/gt6modern/core/machine/MachineCatalogTest.java`

Only independently derived snapshot expectations change with the reviewed catalog fields; preserve row counts, row ordering, exclusions and complete field coverage. Official `:migration-tools:generateMachineCatalog` may update only these payloads for the composed 2,082-row catalog:

- `migration/generated/machine-catalog.json`
- `core/src/main/resources/org/gt6modern/core/machine/generated/machine-catalog.tsv`

`migration/generated/machine-catalog-summary.json` and `migration/resolutions/006-t127e-machines.json` must remain byte-identical to the composed B04 pre-generation baseline: this parameter-only transition does not change that candidate's identities, families or counts. Any unexpected output requires scope reconciliation before application. The projection is not official generated output or an acceptance result.

#### Exact official runData outputs

The following 51 paths are the finite expected write set for Button/USB presentation and acquisition, #401 recipes, the four cover-recipe families, six circuit tags and B04 language additions. Only official generation may change them; preserve unrelated language keys. Current-main sensor outputs are preservation inputs, not additional B04 write permission.

- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/computer/19000.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/computer/19001.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/placeable/32711.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json`
- `neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/computer/19000.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/computer/19001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32711.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32711_down.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32711_east.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32711_north.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32711_south.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32711_up.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32711_west.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/computer/19000.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/computer/19001.json`
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/placeable/32711.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/pressure_valve_cover/2000.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/retriever_cover/1031.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/retriever_cover/reset_1031.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/robot_arm_cover/12080.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/robot_arm_cover/12081.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/robot_arm_cover/12082.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/robot_arm_cover/12083.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/robot_arm_cover/12084.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/robot_arm_cover/12085.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/robot_arm_cover/12086.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/universal_bridge.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/universal_extender.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/cable_1.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/cable_2.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/cable_3.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/cable_4.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/hdd_1.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/hdd_2.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/hdd_3.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/hdd_4.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/hdd_switch.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/stick_1.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/stick_2.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/stick_3.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/stick_4.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/usb_switch/usb_switch.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/vent_cover/1022.json`
- `neoforge/src/generated/resources/data/gt6modern/tags/item/circuit0.json`
- `neoforge/src/generated/resources/data/gt6modern/tags/item/circuit1.json`
- `neoforge/src/generated/resources/data/gt6modern/tags/item/circuit2.json`
- `neoforge/src/generated/resources/data/gt6modern/tags/item/circuit3.json`
- `neoforge/src/generated/resources/data/gt6modern/tags/item/circuit4.json`
- `neoforge/src/generated/resources/data/gt6modern/tags/item/circuit5.json`

No generated-output removal is registered: the inspected Button and USB branches retain their prior base-model paths while emitting the listed outputs. If official generation proposes a stale removal or any unlisted payload change, stop and register its exact path and source-backed reason before applying it. No cache-directory or whole-tree deletion permission is implied.

Only the existing official reviewed-content generator may update these three accounting payloads for the new language inputs; no hand-edited counts/digests or aggregate completion change:

- `migration/generated/community-translation-reconciliation.json`
- `migration/generated/localization-qa.json`
- `migration/generated/reviewed-content-manifest.json`

Only the existing official visual-family derivation may update:

- `docs/reports/screenshots/visual-families-manifest.json`

#### B10 #422 preservation in the coordinated shared provider

At publication preparation main is `a33481f5c7fececd4d508d391424f7c528a4b171` after #425; #422 is still open at `951020607e4985c437887587255d52c93fae2a8d`. Preserve that PR's exact three property-driven dispatch replacements and hosting-block helper methods through narrow patch integration, not a whole-file replacement. If #422 merges or its head changes first, rebase and reconcile instead of applying it twice. This does not mark #422 merged or grant unrelated B10 work.

The 102 exact output paths below are #422's existing generated blockstate delta. Official runData may regenerate these affected outputs against the composed runtime. Do not copy #422's older generated files over B04's dedicated storage/runtime states: some listed identities now have dedicated B04 branches, so the correct result may retain their composed pre-generation bytes. Existing B10 changes and B04 properties must both survive. Only actually changed files belong in the resulting product delta; the list is a bounded integration window, not a requirement to change all 102 files. The existing official visual-family derivation remains the sole writer of the manifest listed above, using the actual resulting generated files, not #422's older counts.

- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17302.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17303.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17304.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17305.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17306.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17307.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17309.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17312.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17996.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17997.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17998.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_processor/17999.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17001.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17002.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17003.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17004.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17005.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17006.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17007.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17022.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17023.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17024.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17025.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17026.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17027.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17042.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17043.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17044.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17045.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17046.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17047.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17062.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17063.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17064.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17065.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17066.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/multiblock_storage/17067.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/nuclear_reactor/9200.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/nuclear_reactor/9300-734.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/nuclear_reactor/9300-736.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/placeable/30000.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/placeable/30001.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/placeable/30002.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/placeable/30255.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1300.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1301.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1302.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1303.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1304.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1305.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1306.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1307.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1308.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1309.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1310.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1311.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1312.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1313.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1350.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1351.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1352.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1353.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1354.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1355.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1356.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1357.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1358.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1359.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1360.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1361.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1362.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/steam_engine/1363.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/2000179.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/3000180.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/30256.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/30257.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/30258.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/30259.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/4000185.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6000186.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6200187.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6983.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6984.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6985.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6986.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6987.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6988.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6989.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6990.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6991.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6992.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6993.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6994.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6995.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6996.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6997.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6998.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/6999.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7300183.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/7500184.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/tool_machine/5000181.json`
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/tool_machine/5500182.json`

Registration is not execution permission for an occupied JVM lane. Preserve B00 terminal logs/XML/reports before any source switch; bind the actual composed commit and exact writer scope after reviewed integration. Official generation, compilation, JUnit, build, native and restart results remain unproven for the new composition until actually run. Changed official output must be reviewed and committed, then bindings refreshed before acceptance; final generation determinism requires two actual zero-change passes. Preserve the #418 cold-gas boundary and historical full-suite failures exactly. No B00/B04/B11 COMPLETE_ON_MAIN claim or relaxation of independent review/CI/merge requirements is made here.


## B04 PR429 UI inventory gate repair — 2026-10-17 00:59 UTC+8

同一 owner GPTdot，仅为 B00 固定主线验收依赖修复 PR #429 的实际 CI 阻断，B00 优先，不扩产品实现。精确窗口：`neoforge/build.gradle` 的 `verifyMachineUiExtractionGate` 将已存在的 `UsbSwitchScreen` 纳入严格八屏幕清单，并分别验证 `USB_SWITCH` / `HDD_SWITCH` 的既有绑定，保留全部旧检查；`docs/topics/UI_COMPONENT_AUDIT.md`、`docs/topics/ARCHITECTURE.md`、`docs/DECISIONS.md` 仅补 T113/D061 的实际 Mechanical Safe、USB/HDD screen 契约和 7→8 清单计数。不得修改生产 screen/menu、跳过或放宽门禁，不改其他审计结论。已验 885 源与旧证据保留，新 PR head 须独立复审和实际 CI，不冒称旧结果在新 head 重跑。


## B00 issue396 existing JUnit evidence retention — 2026-10-17 01:16 UTC+8

同一 owner GPTdot，在已登记 `.github/workflows/ci.yml` 窄窗口内，仅于既有 build 后以 always 条件保存 core、tools/migration、tools/localization、neoforge 四模块的原始 `build/test-results/test/TEST-*.xml` 到本仓库 GitHub Actions artifact，保留 7 天，用于核对实际 test case/skip，不改变测试逻辑、成功判定或既有手工 candidate gate，不新增 nightly/JSON 验收硬门。保持 contents:read，不上传源码、环境、凭据、完整运行日志或宽泛 build 目录。不以历史“62类”替代当前实际测试集合。


## B04 BasicProcessing progress contract and exact-path window — 2026-10-17

Implementation is present on `agent/dot/b04-processing-progress` in [PR #447](https://github.com/gt6-modern/gt6-modern/pull/447); B04 remains ACTIVE and no additional package is claimed. The Brass prerequisite PR #439 and coordination PRs #440/#449 are merged. Published code head `3a9e0eab9f7c351f9a935c5ee57646400711b508` has tree `3897c9970022576fe1eda94b580847111b8c19a1`, identical to local validation commit `fa5512dbebea8261b5a92e84f888ca73a914ab65`. Focused, native, physical-unload and A/B/C restart results are recorded below and in PARITY_MATRIX. Hosted attempt 2 passed full test/build for this code head; final documentation review/merge gates remain open. The original coordination base `15856309745f6352a89b261870020239b5cef265` is retained as registration history, not an acceptance baseline. This section supersedes only the paused universal tick-count proposal and preserves its history, B02/B07 ownership and all other write windows.

### Exact phase contract

Use the already stored final task snapshot: p=progressTicks, d=durationTicks, r=energyUnitsPerTick. PROCESSING, including energy-shortage pause, reads p/d. OUTPUT_BLOCKED reads W/W where W=d*r for r>0; with r=0 it reads d/d in modern advancement units, one unit per successful progress tick, not network energy. TU is not a reason to replace a positive stored rate. The completed result from either real MBE processing tick is exposed as 1/1 only while its nonpersistent recorded gameTime equals the current gameTime of that same live source level; ordinary idle reads 0/1. A later actual noncompletion result clears the marker; load/removal/new-instance handling cannot revive it. Do not substitute observedServerTicks, current inventory, recipe lookup or a persisted success flag.

This is the D130 modern work contract, not numerical legacy work compatibility. Legacy efficiency rounding and excess-packet acceleration differ. The sensor projection does not change task advancement, energy payment, recipe inputs/outputs, planner, persisted format or global sensor arithmetic. The separately registered Coke Oven canonical-map alias correction below repairs existing recipe routing; it does not change recipe rules.

Before multiplying blocked positive-rate work, check r<=Long.MAX_VALUE/d. An unrepresentable product returns Optional.empty; never saturate, wrap, throw from a normal sensor read, or turn that empty into ZERO. Existing absent/removed/unrecognized-source fallbacks retain present ZERO and their old behavior. Propagate the Optional through both direct and existing one-hop Progressmeter reads. Post clears lastReading on empty, inserts no averaging sample, clears only redstone output, and notifies consumers on the effective output transition. Retain the ring, mode, set point and last valid display; that display is explicitly a retained display, not a fresh valid measurement. Resume real sampling when representable. Preserve the existing SensorState long-to-int saturation for valid readings.

### Controller and part boundary

Ordinary basic and actual BasicProcessing-backed B07 controllers use the same projection. Reading a direct controller's retained task does not require formed=true; an unformed controller's completion timestamp still expires with world time. A part delegates only through its existing binding to a same-level loaded, current, nonremoved real controller with a matching structure id, formed=true, and authoritative reverse membership for that exact current part position. Validate live ownership using existing host predicates and loaded chunk access. Do not infer authority from coordinates/binding alone, scan for a controller, force a chunk, recurse through a second part/relay, tick or recheck the structure during measurement. Pinned progress delegation has no item/fluid/energy mode-bit filter; do not invent one. Existing sensor relay profiles remain unchanged: universal can forward this terminal; inventory-only/both retain their item-pipe-only rule.

There is no existing progress delegate resolver to duplicate. Reuse MultiblockPartRuntime.binding and MultiblockControllerRuntime.definition/formedState/isBound inside a narrow MBE resolver. For actual independent part reconstruction, reassert missing/different part bindings only during a normal successful structure recheck of a BasicProcessing-backed controller, using its existing authoritative desired/bound part set and loaded-only access. Preserve nonprocessing/drill behavior, existing shape tests, and current bind data format. Reads never repair bindings. Before a real rebind, an unavailable/invalid part retains the established absent-source result; it must not borrow stale controller state.

The actual processing-controller fixture is Coke Oven 17000 with its real shape and parts. Missing B07 controller implementations are not removed from the overall completion goal and cannot be declared supported from catalog shells. This bounded stage does not implement new structures, other sensor families, or B07's full industrial package. Pinned Bedrock Drill 17999 has no ITileEntityProgress provider; direct and valid-part Progressmeter reads remain present 0/0. This preserves unsupported behavior, not an outstanding provider.

### Production hunks — six paths

- `core/src/main/java/org/gt6modern/core/machine/BasicProcessingSnapshot.java`
- `core/src/main/java/org/gt6modern/core/machine/sensor/SensorState.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorProgressMeasurements.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorRuntime.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/UniversalControlPorts.java`

Hunk ownership:
- BasicProcessingSnapshot: pure read-only Optional phase projection only; keep constructors and save domain unchanged.
- SensorState: one narrow operation to clear redstone without tick/averaging/reset; no other mode or arithmetic changes.
- MachineBlockEntity: two actual processing-result/gameTime captures; timestamp lifecycle; one read-only processing/part provider using existing authority; the processing-controller normal-recheck binding restoration described above; Progress Post availability-transition/client and neighbor notification. No broad machine/control rewrite.
- SensorProgressMeasurements: Optional return/signature, new processor and authorized-part leaf reads; retain every existing family, loaded-source rule and Brass ×64 window.
- SensorRuntime: Progress Post Optional handling and no-sample output clear only; other families and kind support unchanged.
- UniversalControlPorts: adapt the direct measureSource caller without changing MachineControlPort, existing source whitelist, relay permissions, or enabling new raw-control providers. Its currently admitted sources are representable; do not silently flatten a new processor overflow.

### New focused/native acceptance files — four paths

- `core/src/test/java/org/gt6modern/core/machine/B04BasicProcessingProgressProjectionTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04BasicProcessingProgressMeasurementsTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BasicProcessingProgressSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BasicProcessingProgressSensorLifecycleGameTests.java`

Core covers phase values, zero/positive TU policy, rounding example, exact Long.MAX_VALUE and first-overflow boundaries without changing task state. Platform covers normal/pause/block, both real tick-result captures, event-vs-empty-inventory distinction, successful/failed load behavior, repeated reads, valid controller and authorized part, wrong structure/wrong owner/forged binding/replaced target, unformed parts, and direct/universal forwarding. Native lifecycle must use normal machine ticks/Post and actual world time, real registered inputs/recipes and formed Coke Oven; verify physical unload/new part and controller instances, no forced loads, normal rebinding, completion followed by unticked/unformed expiry, reload of blocked work, and no persisted completion. Oversized arithmetic fixtures may be constructed as valid domain snapshots, clearly distinguished from natural recipe execution.

### Existing test signature adaptations — fourteen exact paths

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BatteryProgressSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BatteryProgressSensorLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ClockProgressSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ClockProgressSensorLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ElectricProgressSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedProgressSensorGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedProgressSensorLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ForwardedSensorLifecycleGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ProgressSensorGameTests.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04BatteryProgressMeasurementsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ClockProgressMeasurementsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ForwardedProgressMeasurementsTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04ProgressSensorRuntimeTest.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorProgressMeasurementsTest.java`

Only adapt Optional return handling and add directly related assertions; preserve every existing numeric oracle, side/relay restriction, timing/window, loaded/reload and no-mutation assertion, including the merged Brass cases. Existing expected readings are present; use an explicit presence assertion/unwrap, not an empty-to-ZERO fallback. No old test case is removed or weakened.

### Existing output-clear regression — one path

- `core/src/test/java/org/gt6modern/core/machine/sensor/SensorStateTest.java`

Assert no sample/ring/index/current quantity/display/mode/set-point change, redstone becomes 0, and subsequent real sampling recovers normally. Do not reclassify lastReading.empty as a real ZERO sample.

### Documentation — four paths

- `docs/COORDINATION/CLAIMS.md`
- `docs/DECISIONS.md`
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`

The implementation window remains the original 29 paths plus the two Coke Oven alias/regression paths below: 27 product/test paths and these four documents. Preserve B00/B10 generated and aggregate ownership. No new resource, recipe, translation, dependency, capability registration, generic routing framework, scheduler, save schema or global planner change is included. The following results update this BasicProcessing stage only; other stages' historical evidence is unchanged.

### Implementation and evidence update — 2026-10-17

- Code: PR #447 head `3a9e0eab9f7c351f9a935c5ee57646400711b508`, tree `3897c9970022576fe1eda94b580847111b8c19a1`; local `fa5512dbebea8261b5a92e84f888ca73a914ab65` is tree-identical. Codex reviewed that code head with no findings on 2026-10-17; a later documentation head still requires its own review.
- Earlier `06bb58603ce6b9a29c8a5a0bd628828867951878`: 104 focused Java tests and 4,964 full Java tests/build passed; two ordinary Canner native cases passed. These retain their original source attribution.
- Alias-corrected local `fa5512dbebea8261b5a92e84f888ca73a914ab65`: 32 focused Java tests, the real 3,600-tick Coke Oven case, two physical unload/new-instance cases, and all three distinct-process A/B/C restart stages passed. A→B→C saved-world continuity and source/index preservation are recorded in `restart-chain-summary.json`. See PARITY_MATRIX for the exact run identifiers and source attribution; this is not a claim that all eight native stages were rerun on one head.
- Hosted full test/build gate: [run 39016196286](https://github.com/gt6-modern/gt6-modern/actions/runs/39016196286) for `3a9e0eab9f7c351f9a935c5ee57646400711b508`: attempt 1 failed after runner shutdown and remains retained; attempt 2 completed SUCCESS. Its raw JUnit artifact contains 1,020 suites / 4,965 tests (core 2,171; NeoForge 2,439; migration 352; localization 3), with zero failures/errors/skips. Full test/build for the published product head is PASS; artifact 12095234811 and its ZIP SHA-256 are recorded in PARITY_MATRIX. Final documentation review/merge gates remain open; the earlier 4,964-test build keeps its separate source attribution.
- Remaining: review of the final documentation update and normal merge gates; missing real upstream providers, real multiplayer/disconnect acceptance, and the rest of B04/B07 package acceptance remain open. This stage does not mark either package complete.

## B04 Brass progress review follow-up: two-path core window — 2026-10-17

Status: PENDING IMPLEMENTATION / NOT RUN for this review follow-up. Same B04 owner GPTdot, existing implementation branch `agent/dot/b04-brass-progress` and PR #439. This is a CLAIMS-only scope increment; it does not change any other owner's scope, status or historical evidence.

After this coordination registration merges, implement the P1 pure projection in exactly these two additional core paths:
- `core/src/main/java/org/gt6modern/core/transport/BrassItemPipeProgress.java`
- `core/src/test/java/org/gt6modern/core/transport/BrassItemPipeProgressTest.java`

Use a small final helper with `reading(long counterWindow, int transfers, int capacity, long gameTime)`. Its value is `transfers * 64L` when `counterWindow == Math.floorDiv(gameTime, 20L)`, otherwise 0; its maximum is `capacity * 64L`. The block entity supplies its real saved/live counter fields only after its existing isolation guard. The helper is a pure read: no field reset, budget consumption, game-time change, schema change or transport-policy change.

P2 remains within the six already registered Brass platform/test paths: the block entity, SensorProgressMeasurements, BrassItemPipeBlockEntityTest, B04SensorProgressMeasurementsTest, B04ForwardedProgressMeasurementsTest, and B04ForwardedProgressSensorGameTests. An unreadable retriever quarantine must remain ZERO(0,0), rather than advertising a usable capacity. No CatalogState change or further core file is included.

Dependency order is: merge this coordination-only registration; fix and validate PR #439 within its existing six paths plus these two core paths; obtain review of its final head and merge it through the normal gates; then begin the separately registered BasicProcessing implementation on `agent/dot/b04-processing-progress` from the then-current main. The BasicProcessing stage does not block this Brass review fix. Existing earlier Brass results remain historical evidence, not acceptance of this pending correction.


## B04 BasicProcessing Coke Oven canonical-map alias — 2026-10-17

Status: IMPLEMENTED IN PR #447; focused, real Coke Oven and hosted product-head full test/build validation PASS with the source attribution above. Final documentation review/merge gates remain open. Same ACTIVE B04 owner GPTdot and existing branch `agent/dot/b04-processing-progress`. Coordination PR #449 registered exactly these two additional paths:

- `core/src/main/java/org/gt6modern/core/machine/BasicProcessingConfig.java`
- `core/src/test/java/org/gt6modern/core/machine/BasicProcessingConfigTest.java`

The real native Coke Oven acceptance exposed a production admission mismatch: catalog 17000 supplies `recipe_map/cokeoven`, which previously normalized to `cokeoven`, while registered `source_0775` uses `StarterRecipeMaps.COKE_OVEN` (`coke_oven`). The existing alias chain now maps only `cokeoven` to `coke_oven`. Its regression uses the real catalog entry and registered source recipe to verify canonical coal admission/matching; existing aliases and RollBender assertions remain. This is a production routing correction, not an intentional gameplay difference or a synthetic-recipe workaround.

No recipe, energy contract, structure shape, NBT/save format, general planner or other alias is changed. The existing native Coke Oven acceptance remains part of the BasicProcessing stage. This is a prerequisite correction within that stage, not a new package or a claim that B02/B07 is complete.

Registration history: main `6d43da67faf69f91f23f80b09cedbbfbe5ac419d` recorded B02/B07 as GATED with owner — and these two paths only in B04's earlier RollBender window. PR #449 merged the separate coordination registration. All owners, statuses and other write windows remain unchanged. Implementation continues through PR #447's independent review and CI gates.


## B04 merged progress evidence and circuit-boundary documentation window — 2026-10-17 20:10 UTC+8

Same ACTIVE B04 owner GPTdot. Coordination branch `agent/dot/b04-circuit-boundary-coordination`, base main `8b2b8a96271d881b02ffda92309247e7524a7c9c`. This registration changes only CLAIMS; it neither implements the architecture correction nor claims another package.

### Current BasicProcessing stage evidence

[PR #447](https://github.com/gt6-modern/gt6-modern/pull/447) merged at 2026-10-17 12:08:03 UTC as `8b2b8a96271d881b02ffda92309247e7524a7c9c`, with previous-main parent `552f86d7a884635be4b784cd73c60c9aacb6311e` and reviewed-head parent `7a5dce7563d1ffef5ffec8da42a1437c0015bb58`. [Codex code review of that final head](https://github.com/gt6-modern/gt6-modern/pull/447#issuecomment-6232124659) completed with no findings; its earlier concrete timestamp finding is resolved. The separately failed security review was caused by usage quota and was covered by the Owner's one-time exception for #447; it is not a security-review PASS or permission for future exceptions.

[CI run 39016196286](https://github.com/gt6-modern/gt6-modern/actions/runs/39016196286), attempt 2, remains successful evidence for product head `3a9e0eab9f7c351f9a935c5ee57646400711b508`: 1,020 suites / 4,965 tests, zero failures/errors/skips. The three later commits through `7a5dce7` change only CLAIMS, DECISIONS, LEGACY_MAPPING and PARITY_MATRIX; all product/test files are unchanged. No new full-suite execution on the documentation head or merge commit is claimed. Preserve earlier focused/native/physical/restart attribution, first failures and package boundaries. This update supersedes only the preceding BasicProcessing and Coke Oven statements that final documentation review/merge remain open; it does not rewrite their historical evidence or mark B04/B07 complete.

### Exact next documentation window

After this coordination registration is independently reviewed and merged, the same owner may edit exactly `docs/topics/ARCHITECTURE.md`, limited to the circuit-provider statement currently at L730–732 in the B01 controller-acquisition paragraph. Correct the unconditional statement that B02 must supply native circuit7/8 against these IDs. Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/java/gregtech/items/MultiItemTechnological.java:700–705`, registers native T1–T6 as 30301–30306. Preserve existing tag identities and higher-to-lower acceptance; distinguish real native manufacturing dependencies from T7–T9 acquisition, which needs a real justified provider or an explicit separately approved design decision.

The correction must preserve the ten already implemented Robot Arm runtime identities and the current recipe provider's native-circuit tiers 0–6 boundary. It must not invent T7–T9 native circuits, manufacture evidence, expand B02/B03/B08 ownership, activate recipes, change tags/generated outputs, or claim survival acquisition or whole-package completion. No runtime, core, NeoForge or test path is added. No gameplay difference is introduced by this documentation correction.

### Ownership and verification

The current B01 row is PARTIAL with its old exclusive windows released; B02/B03/B08 remain GATED and unowned. The earlier ARCHITECTURE windows concern T113 screen documentation only and do not cover this circuit paragraph. Preserve B00 aggregate-ledger custody, B10 asset/provenance windows and all unrelated owners/statuses. Open PR #443 changes CLAIMS governance rules; this branch changes only the B04 row and this appended section, not those rules.

Coordination validation is a one-file diff and exact preservation of other rows and prior sections. Architecture content remains unchanged until this registration merges. No JVM, Gradle, datagen, native acceptance or new CI execution is claimed for this documentation-only registration. The subsequent bounded architecture edit still requires its own review and normal merge gates.


## Independent multiplayer acceptance documentation window — 2026-10-18

Owner directive: all real multiplayer acceptance belongs to one independent later testing task, not to B04 or other implementation-package completion. GPTdot coordinates this documentation-only change; B04 remains ACTIVE and all other package owners/statuses remain unchanged. Coordination base: main `48b446a20f0ef0b9b7224deb45a85bba4e524d6f`; branch `agent/dot/multiplayer-acceptance-coordination`.

After this CLAIMS-only registration is independently reviewed and merged, reserve exactly these five documentation paths for the scope update on a separate task branch:

- `docs/PLANS/PROJECT-DELIVERY-2026-10-03.md`: define one independent MP01 task for all real multi-client smoke, concurrent interaction, disconnect/reconnect and multiplayer soak acceptance; move these acceptance obligations out of implementation packages. Activate after the relevant implementations have an integrated candidate. Track MP01 independently from B04 and B11 implementation closure; do not make either closure wait on MP01 or make MP01 wait on B11 completion. Distinguish B11 integration-code delivery from later whole-project multiplayer evidence. Final overall/release acceptance consumes the applicable MP01 evidence, including selected B12 compatibility when enabled.
- `docs/COORDINATION/CLAIMS.md`: register that independent task as GATED/unowned, with its exact activation and completion evidence requirements; update only current multiplayer ownership/gate wording and link historical B04 pending acceptance to MP01. Do not mark B04 complete or claim the test task has started.
- `docs/PORTING_PLAN.md`: align T129/T142/T145 and current task-sizing/entry-point references with the active plan, retaining behavioral requirements and historical evidence.
- `docs/PARITY_MATRIX.md`: add the current Owner scope decision and clarify the current T129 multiplayer evidence ownership; preserve historical NOT_RUN/failed/passed results and source attribution.
- `AGENTS.md`: align only current task/claim entry-point wording with the explicitly approved independent testing task; do not expand other rules.

Implementation packages still own server authority, permissions/payload validation, deterministic unit/integration/GameTests, dedicated-server runtime correctness, conservation, save/chunk lifecycle and all other applicable existing gates. No test deletion, disabled assertion, fake PASS, changed known-red baseline, production implementation, B03/B08 takeover or package-completion claim is authorized by this window. MP01 is one explicitly Owner-requested testing boundary, not permission for arbitrary micro-slices, parallel queues or a new ACTIVE-count cap.

This registration does not implement the plan change. Preserve every existing claim, source record, shared-file window and in-flight change. PR #443 has separate governance edits in shared documents; preserve those unrelated hunks during integration rather than importing or replacing its whole files. Parent coordination confirmed no other worker is writing these scope-update hunks. Validation here is exact one-file append/preservation; Gradle/native/multiplayer execution is NOT_RUN for this documentation-only registration. The subsequent scope update requires its own independent review and normal merge gates.


## Owner-directed parallel package registration and MP01 transfer — 2026-10-18

Coordination prerequisite [PR #459](https://github.com/gt6-modern/gt6-modern/pull/459) merged as `ee22b7328b6200d9b25b41cc5783c37c87b5d1ed` after clean exact-head Codex code and security reviews. This five-document update implements that multiplayer scope decision and registers Owner-requested B01/B02/B03 work plus the bounded B04 #458 fix. No product implementation or new test execution is claimed. GPTdot is sole CLAIMS writer; internal workers use separate source candidates and parent-serialized shared hunks/JVM windows. No ACTIVE-package count cap is introduced. B08 remains GATED/unowned.

The three replaced pre-registration rows are retained below as historical evidence, not current claims:

```text
| B01 世界资源与勘探开采 | PARTIAL | —（暂停实现，owner 与原独占共享窗口已释放；历史：dot（统筹/审核/验证）；Viito CodeBuddy-CN/deepseek-v4.1-flash（实现，用户已确认源码范围）） | `agent/dot/b01-world-resources` / `a9b76f06c4c65514d0f40bf0b8df0b5356628ff6` | 当前无 B01 实现写入者；全部原 B01 独占共享窗口已释放，不再因 B01 历史登记占用。已由其他包登记接管的窄窗口继续按该包当前认领执行，不受本次释放影响。剩余工作可显式交接；接手者先复核依赖和共享冲突，按认领协议登记 owner/范围并转 ACTIVE 后再写入。以下仅保留原实施范围与交接证据，不构成当前独占：完整 B01：core/worldgen、neoforge/worldgen 及自有 block/item/loot、基岩钻专用运行与探矿、对应测试/自有资源/报告；先复核 #372。不写 B10 的 MachineBlockAssetsProvider、公共呈现/纹理批次；不改 B07 公共形成/part API、不重新纳入已搁置 #364。协调后的 B01 独占窄写入窗口：Gt6DataGenerators.java 仅增加本包端点配方/标签 provider；新增本包 reviewed universal Welder-wall batch，并由既有生成器更新 GeneratedReviewedUniversalRecipes.java、reviewed-content-manifest.json、reviewed-universal-provenance.json 及对应派生输出，差异只解释 B01 配方。B00 临时整合 owner dot 已交接本窗口；不改生成器算法或全局完成状态。另登记 Prospector 专属视觉窄窗口：StarterItemModelProvider.java 仅替换本包探矿器重复占位模型写入及其 models/item/prospector.json、专属派生纹理；不改其他物品模型。另登记 fluid spring 专属视觉窄窗口：StarterBlockStateProvider.java 仅更新本包泉模型/状态生成，及自有 spring block/BE 的持久化流体派生视觉状态、对应生成资源与测试；不写 Gt6Fluids 或公共流体呈现。另登记 B00 交接的窄提供方窗口：CatalogMaterialBindings.java 仅补旧版五种普通 gem 的 canonical vanilla provider 及 focused 测试，移除本包局部重复表，不扩词汇；本包 Welder-wall 的 progression-report.json 与 ProgressionReachabilityCheckerTest/ReviewedContentGeneratorTest 仅同步新配方条目、计数和真实阻塞 verdict，保留其他 verdict/B11 完成状态。另登记 canonical diamond provider 集成的独立期望窄窗口：tools/migration/src/test/java/org/gt6modern/tools/migration/CompressorCutterSourceParityTest.java 仅补 diamond/gem → minecraft:diamond 的 Cutter 独立 parity fixture，保留全部来源、数量、流体、余料与产出断言；不改生产配方或其他包语义。Gt6Blocks/Gt6Items/Gt6Client 仍不占用；保留其他包成果 | 当前交付：[#380](https://github.com/gt6-modern/gt6-modern/pull/380) 已于 2026-10-11 合并，merge `20f6552971a280aca7744846358e11cfb4e72c4f`，保留世界资源/掉落、自然基岩钻、探矿器与端点配方、泉呈现及审计修复成果。见 [B01 验收报告](../reports/B01-WORLD-RESOURCES-ACCEPTANCE-2026-10-08.md)；其 3,073 Java、53 Python、104 driver checks、双轮 datagen 与真实 End A/B 等为报告所列候选证据，不冒称当前 main 整包复验。剩余：B02 高级零件/锤头与钛致密板等制造提供方及完整生存链集成、当前 main 整包验收仍未闭合；手动客户端视觉已由用户豁免，未声称实际观察。故为 PARTIAL，非 COMPLETE_ON_MAIN，不解锁 B11。当前 ACTIVE 仅 B04、B10；B01 的 owner 与原独占共享窗口已释放。GPTdot 继续 B04，不继续占用 B01。以下保留原解锁/认领历史（其中旧 PR 状态和计数仅对应登记时点）：按[正式计划 §1.2](../PLANS/PROJECT-DELIVERY-2026-10-03.md#1-新-ai-如何领取)“前置接口的已合并证据具备后…转为 OPEN”：本行门为“B00 相关注册/资源/保存合同合入”。[#370](https://github.com/gt6-modern/gt6-modern/pull/370) 已合入 `d1a95971e7949f4f7eadfbd0d0f33b267ea041b6`，[#374](https://github.com/gt6-modern/gt6-modern/pull/374) 已合入 `c5942174a1145165dff71917b7725e0562f1b51a`；main `de827c2d` 相对已审 head `82b8165e` 仅 form 词汇 Javadoc 差异。注册/资源/保存恢复及 #374 的 3,036 Java、53 Python、双轮 515 例（仅 4 个 flat 环境前置红）、47,288 生成文件零变化为接口证据；seed `602214076000` 正常地形/重启结果只继承相关源码未变的原候选证据，非当前组合树重跑。仅解锁 B01，不声明 B00 COMPLETE_ON_MAIN、不解锁其他包；B01 整包仍须当前候选验收。旧 #199/#200/#201/#264/#326/#327 均已合并；同域留存分支无后续实现，当前开放 #375/#378/#379 全归 B10；本行于 `a9b76f06` 独立解锁后认领，当时仅 B10 与 B01 ACTIVE；完整范围按计划 §5 验收，阶段 PR 不等于整包完成 | 2026-10-13 01:29 |
| B02 基础工业与工具制造 | GATED | — | — | 尚未认领；流体端口归 B04、动力曲柄归 B03 | B00 基础与资源/零件 ID、B03 供能接口证据；不要求 B03 整包先完成 | 2026-10-03 |
| B03 完整动力与储能 | GATED | — | — | 尚未认领；已交付端点的恢复先归 B00 | B00 基础、B02 零件和 B04 流体端口合同；不等待对方整包关闭 | 2026-10-03 |
```

## B01 世界资源收口窗口 2026-10-18

完整 B01 owner 为 GPTdot。分支 `agent/dot/b01-world-resources-closure`，实际 base 为发布认领时已核对的 main SHA。内部阶段仍属于 B01，不另建交付包或第二 owner。

本轮精确写入范围为以下三个文件；CLAIMS 仅由 root 串行维护：

1. `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B01WorldResourceAcquisitionGameTests.java`：保留现有七项 GameTest 的全部断言，增加控制器与钻头在实际工具工作台的消耗、防重复取得，以及致密钛墙在真实 Welder 的运行输出验收。现有墙测试只执行配方索引匹配和输出转换，未执行真实机器 tick；本阶段补足该具体消费缺口。输入高级零件可以作为本阶段端点前置，但不得将其描述为已经证明制造可达。
2. `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B01ManufacturingIntegrationGameTests.java`（新增）：在 B02 提供方可用后，消费其真实制造输出，串联探矿器、墙、控制器和钻头的取得链；不制造假的中间输出、不在 B01 实施 B02 配方。该文件可在首个提供方交付后开始。
3. `docs/reports/B01-WORLD-RESOURCES-CLOSURE-2026-10-18.md`（新增）：精确候选身份、当前验收证据、提供方/消费方合同与未闭合条件。历史 B01 报告原样保留，不把旧候选测试计数改写成当前结果。

现有三维度审计、世界资源/掉落/持久化与端点测试可在获得统一 JVM/生成窗口后直接运行。无生产修复已被证明必需，故不预占生产文件；如测试揭示真实缺陷，先提供来源证据、受影响行为和最窄文件窗口，经 root 协调登记后实施。

不占用 B02 的制造配方、BasicProcessingMachineRuntime 或公共生成器；不占用 B03 动力实现、B04 运输/流体端口、B07 多方块 API、B10 通用呈现。所有共享入口和聚合账本继续保持原 owner。

## 已核对的 B02 → B01 端点合同

当前 GitHub main 的 `B01WorldResourceRecipeProvider.java` blob 为 `11ae07bb01c72c831275ac7734b4f2a4f39ef8a2`；`B01WorldResourceAcquisitionGameTests.java` blob 为 `01c90f8c7c413b94e02a9afb7dfba64b9be47636`。

- 探矿器：`iron/tool_head_hammer` + `minecraft:stick`。
- 控制器：`standalone_multi_item_technological_30502`、`12045`、`gt6modern:circuit6`（当前 30306，嵌套更高 tier tags）、`titanium/casing_machine_dense`、`tungstensteel/gear_gt`、`tungstensteel/tool_head_drill`。
- 钻头：Diamond 或 Diamantine gem，`tungstensteel/tool_head_drill`、`gear_gt` 和 `casing_machine_dense`。
- 墙：四片 `titanium/plate_dense`，非消耗 selector 10，512 ticks，64 LU/t；产出 `machine/multiblock_part/18026`。
- 更高 circuit tier 并非这条最低制造链的必需前置。B02 后续扩展时，需协调现有 circuit7/8 empty-tag 断言和 tag provider 的精确窗口；本轮不先行修改。

来源：`https://github.com/gt6-modern/gt6-modern/blob/main/neoforge/src/main/java/org/gt6modern/neoforge/data/B01WorldResourceRecipeProvider.java`；`https://github.com/gt6-modern/gt6-modern/blob/main/neoforge/src/main/java/org/gt6modern/neoforge/gametest/B01WorldResourceAcquisitionGameTests.java`。


## B02 tool manufacturing first-stage window — 2026-10-18

### Ownership and exact first implementation window

This is one B02 package claim, not a new microtask. Register the row and this section, commit/synchronize main, then implement in the dedicated branch. Root alone writes CLAIMS. No code has been written during preparation.

New files:
- `neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java`
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B02ToolManufacturingSourceParityTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ToolManufacturingGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ToolManufacturingLifecycleGameTests.java`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/stone_hardhammer.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/iron_hammer_head.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/iron_hardhammer.json`
- `docs/reports/B02-TOOL-MANUFACTURING-2026-10-18.md`

Shared narrow write:
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`: register only this recipe provider, retaining all existing provider registrations. Coordinate this hunk with B03; do not overwrite the entire file.
- `docs/LEGACY_MAPPING.md`, `docs/PARITY_MATRIX.md`: stage-only EOF evidence additions, parent-serialized with other packages.
- `docs/DECISIONS.md`: only if this stage establishes a necessary intentional difference; otherwise unchanged.

No MachineBlockEntity, machine/planner/energy algorithms, item registry, catalog/generated identities, common recipe manager, B00 aggregate ledger, B10 visual/assets/provenance or B01 production changes are claimed. B01 owns downstream Prospector integration tests in its separate window. Any additional needed path requires coordination before writing. Java/Gradle/datagen/native work uses the root-authorized validation lane.

## Verified source contract

Pinned `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`:
- `src/main/java/gregtech/loaders/a/Loader_Tools.java:256,279–285`: stone-group hammer bootstrap, mirrored `XX / XXS / XX`, six same-material rockGt plus a supported handle. Initial provider is the real Stone + vanilla wood-stick route; additional stone/handle variants remain B02 obligations.
- `Loader_Tools.java:327`: hardhammer head `II / IIh / II`, six iron ingots and hardhammer; hardhammer predicate excludes ANTIMATTER, Wood, COATED, WOOD, BOUNCY and STRETCHY. Nested `OreProcessing_Tool:422–454,514–574` requires positive tool types and material/head availability and binds I to actual material ingot. The six-iron recipe is not a cheaper shape or arbitrary substitute.
- `Loader_Tools.java:333` and `gregapi/recipes/AdvancedCraftingTool.java:64–137`: one matching head plus allowed stick, shapeless, produces material-aware hardhammer. Confirm iron's handle/material mapping before publishing the third recipe.
- `gregapi/item/multiitem/MultiItemTool.java:182`: maximum wear is primary material tool durability ×100 × tool multiplier.
- `gregapi/item/multiitem/tools/ToolStats.java:71`: default multiplier1; hardhammer has no override.
- `gregtech/items/tools/early/GT_Tool_HardHammer.java:70–73`: crafting cost400, real hardhammer role.

Modern reusable contracts:
- Existing registered `gt6modern:standalone_tool_hardhammer`, with version1 `gt6modern:tool_state`; construct real primary/secondary material, exact maximum durability, zero damage/energy/capacity/voltage and mode `hardhammer` or established `default`.
- `ToolCraftingStateAdapter.matchesCraftingTool` and `prepareCraftingRemainder` consume this actual state; hardhammer crafting wears400 and preserves nonbroken stack, with existing source scrap behavior when broken.
- `SourceCraftingRecipe`/`SourceShapelessRecipe` provide actual native manager/menu transactions. Do not create a second serializer or merely stamp a tool tag.
- Canonical iron ingot is `minecraft:iron_ingot` in `CatalogMaterialBindings`; hammer head is existing `gt6modern:form_tool_head_hammer` with `gt6modern:material_id=gt6modern:iron`.
- Existing B01 `prospector` recipe consumes the real head and wooden stick. Its existing 256 durability/quality0/wear10 policy remains unchanged.

Planned native recipe IDs are `gt6modern:b02/stone_hardhammer`, `gt6modern:b02/iron_hammer_head`, and `gt6modern:b02/iron_hardhammer`.

## Acceptance and remaining package work

Use native CraftingMenu transactions from obtainable Stone rocks, wood sticks and canonical iron; verify matching/mirrored source pattern, exact consumption, real stateful hammer role and400 wear, invalid/extra/mixed ingredients, result pickup/repeated crafting/shift-click and no duplication. Save/reconstruct inventory and demonstrate tool state survives, then prove the newly crafted tool actually performs an existing supported hammer operation and crafts the next head. B01 separately consumes this output into its real Prospector. Do not manufacture a fixture tool and present it as crafted acquisition.

Run focused tests/source parity, official datagen twice with exact three-resource delta and zero second-run changes, full `./gradlew test` and `./gradlew build`, relevant native/lifecycle tests; retain any blockers and exact execution-source attribution. Independent TCP multiplayer follows the separately approved project policy, not an implied new package gate. Source contract tests must include exact pinned paths/lines, masks/predicates and durability provenance.

Existing dense-plate definitions are already present: `CompressorRuleDefinitions` has all16 branches including plates×9→dense; `FormingRuleCatalog` expands them and rolling/extrusion; `FormingRecipeBootstrap` registers `forming`. Subsequent B02 work should establish actual reachable inputs/machine acquisition and real consumption rather than duplicate those recipes. Motors/pistons/native circuits1–6, advanced parts, all remaining machine menus/sides and full B02 survival closure remain owned/open. No native circuits7–9 are invented. Stage merge does not mark B02 complete.

## Source links

- [Pinned tool bootstrap/head registrations and expansion](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/a/Loader_Tools.java#L256-L333)
- [Pinned material-aware head assembly](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/recipes/AdvancedCraftingTool.java#L64-L137)
- [Pinned tool durability construction](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/item/multiitem/MultiItemTool.java#L182)
- [Pinned hardhammer crafting cost](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/items/tools/early/GT_Tool_HardHammer.java#L70-L73)
- [Current existing forming bootstrap](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/neoforge/src/main/java/org/gt6modern/neoforge/recipe/FormingRecipeBootstrap.java)
- [Current existing compressor rules](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/core/src/main/java/org/gt6modern/core/recipe/rule/CompressorRuleDefinitions.java)

### Final preparation confirmations

Pinned `MT.java:56` assigns normal created materials the `ANY.WoodPlastic` handle; iron has no later override. `AdvancedCraftingTool.matches` accepts the material group's wooden stick, so the finite iron-head + vanilla-stick shapeless recipe is source-legal. `MT.java:582` defines Iron `.qual(3,6.0,256,2)` and `MT.java:1631` defines Stone `.qual(1,2.0,16,1)`: initial max wear is therefore1600 for the Stone hardhammer and25600 for Iron, with the existing hardhammer container use costing400. Read these through existing `RuleMaterialProfiles.toolDurability`, rather than adding a new material table. First successful head craft leaves the Stone tool with damage400. These outputs are usable by the already implemented tool-crafting and machine-action adapters. This stage does not claim missing world-mining hardhammer behavior is implemented by recipe registration.

[Normal handle default](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/data/MT.java#L56), [Iron source stats](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/data/MT.java#L582), [Stone source stats](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/data/MT.java#L1631).


## B03 RU axle stage — ownership and interface agreement

Owner: GPTdot. Package branch: `agent/dot/b03-power-storage`. Audited baseline: `48b446a20f0ef0b9b7224deb45a85bba4e524d6f`. This is one functional stage within whole B03, not a new delivery package. Root remains the sole CLAIMS writer. Implementation begins only after this registration is independently reviewed, merged and the authoritative new source workspace is handed over.

### Merged interface evidence

All links below are immutable current-main source evidence, not claims of freshly rerun tests.

- [HandCrankBlockEntity](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/neoforge/src/main/java/org/gt6modern/neoforge/machine/HandCrankBlockEntity.java): real next-server-tick signed RU emission from the existing player-authorized pulse; normal packet -16×1. Preserve D120's explicit per-click difference.
- [RotationalPumpBlockEntity](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/neoforge/src/main/java/org/gt6modern/neoforge/machine/RotationalPumpBlockEntity.java) and [RotationalPumpState](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/core/src/main/java/org/gt6modern/core/machine/RotationalPumpState.java): rear-only RU; small16001 accepts absolute16..64, work threshold8192, real world-fluid removal, 1000mB output tank, 2048RU cost per successful bucket. The default crank is a compatible real source.
- [EnergyConverterBlockEntity](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/neoforge/src/main/java/org/gt6modern/neoforge/machine/EnergyConverterBlockEntity.java): dedicated EU→RU motor, RU→EU dynamo and packet converters already exist. A finite charged-source chain may exercise sustained real work without generic free-production shells.
- [BasicProcessingMachineRuntime](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/neoforge/src/main/java/org/gt6modern/neoforge/machine/BasicProcessingMachineRuntime.java): real family-qualified reception and recipe energy consumption. B02 owns its machine GUI/sided-access obligations; its current first stage is tool manufacturing. B03 consumes the existing contract without changing recipes or machine energy algorithms.
- [Gt6TransportCapabilities](https://github.com/gt6-modern/gt6-modern/blob/48b446a20f0ef0b9b7224deb45a85bba4e524d6f/neoforge/src/main/java/org/gt6modern/neoforge/transport/Gt6TransportCapabilities.java) already registers the native energy delegation. No capabilities-registration change is needed.

### Pinned source and actual gap

Read-only legacy baseline: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`.

- `src/main/java/gregapi/tileentity/connectors/MultiTileEntityAxle.java`: `transferRotations`, `addToEnergyTransferred`, `onTick2`, energy injection/sides, rotation latch, progress.
- `src/main/java/gregapi/tileentity/connectors/TileEntityBase11ConnectorStraight.java`: `connect` disconnects perpendicular axes; the path is straight.
- `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java`: `kinetic` registrations, 52 axle identities, four wood and48 metal profiles, exact speed/power/diameter and source recipes.
- `src/main/java/gregtech/tileentity/sensors/MultiTileEntityTachometer.java`: actual `mTransferredLast` current value and `mPower*mSpeed` maximum; custom gearbox has a separate provider.

Current CatalogTransportBlockEntity exposes EU-wire and laser handlers only. ROTATIONAL_AXLE has no real native packet handler/routing. NativeTransportRuntime's abstract conductor/reservation is not evidence of real physical axle transfer. Implement source-derived straight routing, spin-up consumption, signed packet count/accepted accounting, actual overload pop-off, real per-host tick telemetry and versioned state. No fabricated getter or arbitrary global-clock replacement. Inspect inherited connection/placement/pop-off methods before coding their modern adaptation.

### Exclusive new files

- `core/src/main/java/org/gt6modern/core/transport/energy/RotationalAxleState.java`
- `core/src/test/java/org/gt6modern/core/transport/energy/RotationalAxleStateTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogAxleRuntime.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/transport/B03AxleRuntimeTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03AxleTransferGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03AxleLifecycleGameTests.java`
- `docs/reports/B03-ROTATIONAL-AXLE-STAGE-2026-10-18.md`

### Shared exact hunk windows

- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlockEntity.java`: axle-only construction, native handler dispatch, real ticker, typed read-only actual-transfer telemetry, versioned axle connection/visual state persistence and packet projection. Preserve all item/fluid/EU/laser/redstone/cover/control behavior and existing opaque-snapshot preservation.
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogTransportBlock.java`: axle-only straight-axis connection and placement/tool-orientation behavior, existing-geometry projection and required actual overload pop-off integration. No non-axle connection/shape/loot behavior change.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/HandCrankBlockEntity.java`: only if needed, bound its existing RU target lookup to the current already-loaded endpoint; preserve D120 pulse, potion, redstone and load-revocation semantics.
- `docs/LEGACY_MAPPING.md`, `docs/PARITY_MATRIX.md`, `docs/topics/ARCHITECTURE.md`: serial B03-only appended source/contract/evidence paragraphs, preserving every other owner's content and B00 aggregate verdict.
- `docs/topics/ENERGY_MODEL.md`: correct only axle-runtime and precise staged-provider statements against new actual evidence; preserve prior historical evidence and deferred families.
- `docs/DECISIONS.md`: append only if a necessary source-vs-modern gameplay difference is identified; no preauthorized gameplay redesign.

No writes to MachineBlockEntity, BasicProcessingMachineRuntime, Gt6MachineCapabilities, Gt6TransportCapabilities, SensorRuntime, SensorMeasurementKind, registration classes, shared generators, resources or generated outputs. If functional acquisition/rendering requires additional files, register the exact source/provider/output window before editing. Existing basic connection geometry can be reused; do not introduce a global blockstate-property/datagen expansion without this coordination.

### B02/B04 overlap contract

B02's registered first stage adds only tool-manufacturing recipes and its Gt6DataGenerators provider call; it does not change BasicProcessing GUI/sided access or packet semantics. Future B02 machine changes require their own exact window. B03 treats its consumers as external and does not change their algorithm or fixtures. B04 retains all sensor dispatch and shared transports except the specifically handed-off axle hunks above. B03 publishes raw genuine committed axle telemetry, not sensor scaling/modes. B04 Tachometer may be unlocked only for actually implemented/reviewed/merged providers. Custom gearbox remains unsupported until its real B03 runtime exists. The 52 catalog identities are not proof of all52 acquisition or whole-package completion.

### Verification and execution budget

Before implementation, verify every52 catalog profile independently against pinned loader identities/speed/power/diameter; keep expected values independent of the production profile parser. Core tests cover both signs, whole packets, first spin-up, idle/off-axis rejection, real accepted/short/refused transfer, accumulated power overload, exact speed boundary and overspeed, arithmetic bounds, real host tick publication, no simulation mutation, snapshot schema/invalid/future/foreign identity and transient counters.

Native tests use actual placed crank→axle(s)→small rotational pump and a finite sustained battery/motor chain where source inspection confirms exact fixture tiers. Prove fluid removal/output and source debit, not only buffer growth. Cover six directions and all source profiles where appropriate, perpendicular rejection, blocked cover/disconnect, actual overload break/drops once, stale handles/replacement, true chunk unload/reload, save restoration with no minted impulse or telemetry, and A/B/C independent-process restart. Pure/unit and native evidence stay distinct; physical client/manual exemptions do not replace native gates.

No JVM/Gradle/datagen launches while another owner holds the shared lane. Source preparation is independent. After root grants the lane and freezes the composed candidate: focused core/platform checks, relevant native profiles and genuine restart, then required test/build and official generation determinism when applicable. Run one authorized stage at a time with current source/tree binding and fresh output; retain failures and all known baseline boundaries. Do not infer PASS from old evidence, silence or synthetic ticker calls. Exact invocations and heap/resource envelope are taken from the restored repository's current accepted driver, not invented here.

### Remaining package work

Only1102/1202 currently consume actual solid-fuel/boiler state through SurvivalSteamRuntime. Other unreplaced energy families still use generic production shells. Steam turbines/liquid motors/electromagnet, QU/ZPM, custom gearboxes, remaining thermal/steam/fuel tiers and acquisition/UI/end-to-end acceptance remain within B03 and require later internal stages with exact windows. This claim does not call B03 complete, activate B08/B11, or replace independent latest-head review/CI/merge requirements.



## B04 / B00 / B10 — standalone Mossy Stone Chest 32745 rendering window (#458)

Owner: GPTdot, continuing B04 with B00 coordination. Dedicated branch: `agent/dot/b04-loot-chest-rendering`; base must be the current main after the root's serialized CLAIMS update. Inspected code matches main's MaterialChestRenderer; source restoration and final base verification remain prerequisites. The repository coordinator approved the exact 32745 narrow window on 2026-10-18; this is not a claim of B10 author approval or transfer of the B10 package.

#### Scope and preserved contracts

Fix only the existing standalone `gt6modern:machine/storage_item/32745` visual path: consume the pinned loot chest sheets, render the existing single chest geometry with Stone tint, deliver a closed inventory model, and connect the existing transient opener animation/synchronization. Preserve `MaterialChestLockerVariant.forEntry` rejection of L151 and `all()`'s exact 180 members. Do not synthesize a material-family entry, modify recipes/tags, expand the family, change generic storage policies, change cover preservation, or migrate persistent data.

Pinned source: `GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:151` registers 32745 / MultiTileEntityChest / MT.Stone / lootchest. `src/main/java/gregapi/block/multitileentity/example/MultiTileEntityChest.java` supplies onTick lid increments/sound thresholds and nested MultiTileEntityRendererChest/MultiTileEntityModelChest colored/plain sheet, cubic hinge and source UV behavior. No core implementation change is required.

#### B04 implementation files, exact allowed edits

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/CatalogChestRuntime.java`: add a bounded standalone loot identity predicate (32745 ID, source L151, class, Stone material and lootchest identity), reusable by the existing consumers; preserve the existing inventory `handles` semantics.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`: only allow that standalone loot entry to construct the existing MaterialChestOpeners. Keep isMaterialChest, all material-family behavior, persistent schemas, paid-cover classification and existing compact update handling unchanged.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`: only admit that standalone loot entry to the existing client animation ticker and scheduled server opener recheck. Do not alter collision/selection/support shapes, cover, harvest, explosion, container or generic server-tick behavior.
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MaterialChestRenderer.java`: use the loot colored/plain sheet pair and catalog Stone appearance for that exact entry without calling the family resolver on it; preserve metal/wood paths, coordinate transform, geometry, UV, ambient lighting, hinge and reload lifetime.
- `neoforge/src/main/java/org/gt6modern/neoforge/client/MassStorageRenderer.java`: admit the exact loot entry to existing chest rendering and open-lid render bounding box; keep other storage dispatch and cover rendering unchanged.

The opener additions are necessary, not a separate gameplay extension: current constructor, client ticker and scheduled recheck are family-gated, so a renderer-only patch would draw a permanently closed chest or leave interrupted menus holding the lid open. The existing compact packet already supports opener count whenever an opener exists. Collision/selection changes are deliberately excluded from this visual wiring correction; the source inset evidence can be reported separately without expanding this window.

#### B00 shared client entry, narrow handoff

- `neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java`: only register the exact standalone loot entry with the existing block/item material-tint callbacks. No new BER registration: STORAGE_ITEM already registers MassStorageRenderer. No unrelated model installers, rendering, registries or color routes.

#### B10 shared generator and assets, coordinator-approved narrow window

- `neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java`: only add the exact 32745 branch for an empty world model and closed inventory model using loot sheets; reuse the existing chest cuboid/UV implementation via a sheet-name parameter while preserving metal/wood outputs byte-for-byte; correct the stale comment which still describes all three chest rows as placeholders. Do not change any other B10 family, variant, output or generator behavior.
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/loot_colored.png`: byte-identical import from `legacy-reference/src/main/resources/assets/gregtech/textures/model/gt.multitileentity/lootchest.colored.png`.
- `neoforge/src/main/resources/assets/gt6modern/textures/block/machine/chests/loot_plain.png`: byte-identical import from `legacy-reference/src/main/resources/assets/gregtech/textures/model/gt.multitileentity/lootchest.plain.png`.
- `neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/storage_item/32745.json`: generated 32745 world-state reference only.
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/32745.json`: generated empty world shell with loot particle texture only.
- `neoforge/src/generated/resources/assets/gt6modern/models/item/machine/storage_item/32745.json`: generated reference to the loot closed model only.
- `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/storage_item/loot_chest_closed.json`: new generated closed source-geometry inventory model only.

No other generated resource changes are authorized by this window. Existing metal/wood 120 chests and all 180 chest/locker product contracts remain regression assertions. Pinned LICENSE.assets/COPYING.assets declare CC0-1.0; inspect both images and document source path/hash before importing.

#### Tests and validation files

- `neoforge/src/test/java/org/gt6modern/neoforge/client/MaterialChestRendererTest.java`: add loot dispatch, four-facing vertices/tint/sheets, bounding box and closed-model UV coverage; remove only 32745 from the old non-rendered list; preserve all 120-family rendering checks and other negative cases.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MaterialChestOpenersTest.java`: add loot transient packet/world-save and animation/controller regression cases without weakening existing family expectations.
- `neoforge/src/test/java/org/gt6modern/neoforge/data/LootChestAssetsTest.java`: new narrow identity, generated-resource, closed-model, source-byte/dimensions and family-exclusion assertions.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04LootChestVisualGameTests.java`: new exact 32745 real-menu opener transitions, scheduled interruption/distance cleanup and compact synchronization coverage using existing server-test conventions. No claim of actual client rendering observation.

Run the unchanged core MaterialChestLockerVariant tests and ChestLockerAssetsTest contracts. Run focused new/modified tests, existing CatalogChestWorldHostTest and applicable cover-preservation regressions. Run source/resource verification and deterministic runData repetition. Run mandatory `./gradlew test` and `./gradlew build`; run the exact new server GameTests in the parent-approved serialized JVM window. Root owns scheduling, evidence attribution and approval of any environment-specific execution route. No JVM is authorized by this draft itself.

#### Documentation windows

- `docs/topics/ASSET_PROVENANCE.md`: append only the two pinned CC0 loot-sheet sources, hashes and geometry/tint consumer mapping.
- `docs/LEGACY_MAPPING.md`: append only standalone loot chest rendering/opener mapping as REWRITE_PLATFORM with retained source behavior.
- `docs/PARITY_MATRIX.md`: append only #458 implementation/validation evidence, explicitly distinguish automated geometry/resource/server checks from manual visuals waived by the user.
- `docs/COORDINATION/CLAIMS.md`: root alone serializes this window and the coordinator's narrow shared-file decision; implementation worker does not edit.

No DECISIONS change is anticipated because no intentional gameplay difference is introduced. No new language text is needed; existing Mossy Stone Chest en_us/zh_cn labels are retained.

#### Implementation and merge gates

No code, test or asset edits until current main restoration is confirmed and this registration is independently reviewed and merged, and root confirms the source/JVM handoff. Preserve concurrent MP01 and other package changes; do not use this draft to take over B10 ownership. Develop on the dedicated branch and use a draft PR with independent Codex review; every content update requires latest-head rereview. Merge only under the user's existing conditions: resolved review findings, necessary CI passing, no conflicts and repository requirements met. Close #458 only once the fix is merged and verified on main. Do not claim B04 complete solely from this issue.

Read-only asset inspection completed before implementation: both source sheets are 64×64 non-logo chest atlases. `lootchest.colored.png` is 904 bytes, SHA-256 `2173d8eee124c6c2256c953af27bca7fe25abe5de5e138d4ba2121aef538c1cc`; `lootchest.plain.png` is 973 bytes, SHA-256 `680cad00851d1929123b40cd3897483009eb36e15993afc965288ebd5ddec15e`. The colored sheet happens to match the existing wood colored source bytes; retain the explicit loot source mapping, and do not substitute the wood plain sheet, which differs.

Coordinator decision (2026-10-18): only the listed 32745 generator branch, two loot source atlases, exact generated resources and provenance rows are reserved. Existing 180-family outputs and unrelated generated bytes must remain identical. B10 owner huangsijun17 and all other B10 windows remain unchanged. The current B10 row and open PR file lists were checked: shared provider/provenance paths overlap, but no open B10 PR lists the exact 32745 resources or these loot atlases. Integrate hunks serially and preserve all pending B10 changes; stop if a newly conflicting exact reservation appears.


## B02 crafting-result selection window — 2026-10-18

Owner: GPTdot, existing whole B02 claim. No new package row. Implementation branch: `agent/dot/b02-crafting-result-selection`, dependent on #461's independently reviewed, validated and merged product tree. Coordination-only branch: `agent/dot/b02-result-selection-scope`, based on main `e09112988e7cc8a321130df5a5fc85b36f5d8c85`.
Do not begin implementation until this narrow write window is merged and handed off.

## Authorization and behavior

Owner: “两套材料都不改，增加合成结果选择功能”. Preserve D148's Iron hammer-head +
vanilla stick → Prospector recipe, fixed stats and cost. Restore the source-backed
same-input Iron hardhammer recipe only together with working explicit selection in
the existing GT tool crafting table. Do not change ingredients, add a selector item,
or claim the vanilla crafting table gains a selection UI.

Pinned source: AdvancedCraftingTool.java64–137 defines head/handle eligibility and
actual shapeless output; Loader_Tools.java333 registers HARDHAMMER. RM.java125/176
and Loader_Recipes_Hints.java46 show ToolHeads is a crafting-display map; they do
not establish a dedicated manufacturing machine. Selection UI is the Owner-approved
modern collision-resolution behavior, recorded as an amendment/addendum to D148
without changing its existing recipe.

## Minimal server-owned design

- ToolCraftingTransaction exposes matching native CraftingRecipe holders from the
  exact existing organized/blueprint-expanded CraftingInput. Sort stable recipe IDs;
  preserve the ordinary RecipeManager default when a menu first opens or inputs change.
- Each server ToolCraftingTableMenu owns its chosen recipe ID and validated input
  snapshot. Selection is transient menu state, not a new block/item save schema.
  Validate on broadcast/button/craft; reuse a validated match snapshot while inputs and recipe-manager generation are unchanged, avoiding needless full-recipe scans each broadcast. If inputs, recipe-manager reload generation, matching recipe identity or assembled output changed,
  discard stale selection/click and refresh; never silently craft a different output
  from the one last shown. Recipe reload re-resolves actual holders by ID.
- Previous/next buttons use existing vanilla container-button packets and
  clickMenuButton, accepting only known button IDs for a valid, nonspectator player
  in the correct crafting view. No custom global packet or client-supplied output/ID.
- DataSlots synchronize selected index and available count. The actual selected
  ItemStack remains normal server slot synchronization; client draws the buttons and
  index/count, with result item tooltip. Screen state never authorizes craft.
- The result hologram must be per-menu, because table inventory slot31 is currently
  shared by all viewers. Use a menu-local non-extractable result holder at the same
  menu slot index/location; preserve the physical71-slot inventory and remaining ghost
  slots. No BlockEntity edits are expected. This prevents two simultaneous viewers'
  independent selections from overwriting each other's displayed result.
- craft consumes the selected matching holder through the existing preflight,
  original snapshot checks, cursor limits, paid tool remainders and commit path.
  No direct output minting; blueprint supply, adjacent remainder/fluid behavior and
  existing shift-click policy remain unchanged.

## Exact write paths

Existing shared production files, B02-only narrow sections:
- neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolCraftingTransaction.java
- neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolCraftingTableMenu.java
- neoforge/src/main/java/org/gt6modern/neoforge/client/ToolCraftingTableScreen.java
- neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java
  (only `gui.gt6modern.tool_crafting.result_selection.previous`, `.next`, `.position`; previous/next button labels also serve as tooltips/narration, and position is one parameterized index/count label; root serializes shared translation updates)

Existing B02-owned files:
- neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java
- neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java
- tools/migration/src/test/java/org/gt6modern/tools/migration/B02ToolManufacturingSourceParityTest.java

New files:
- neoforge/src/generated/resources/data/gt6modern/recipe/b02/iron_hardhammer.json
- neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02CraftingResultSelectionGameTests.java
- neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02CraftingResultSelectionLifecycleGameTests.java
- docs/reports/B02-CRAFTING-RESULT-SELECTION-2026-10-18.md

Generated translation outputs, exact three keys only:
- neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json
- neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json

Necessary generated derivations, root-serialized official generation only:
- neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json (canonical/translated counts for the three keys)
- migration/generated/community-translation-reconciliation.json (`canonicalZhValuesAvailable` only)
- migration/generated/localization-qa.json (en_us/zh_cn key counts and all three locale canonical counts only)
- migration/generated/reviewed-content-manifest.json (`payloadDigest` only)

No generator algorithms, other translation keys, aggregate completion status or unrelated generated bytes may change. Regenerate from combined current inputs, never copy an old whole-file or digest over another owner's changes.

Coordinated documentation appends only:
- docs/DECISIONS.md (D177 implementation evidence only, preserve D148 recipe)
- docs/LEGACY_MAPPING.md
- docs/PARITY_MATRIX.md

No CLAIMS edits by implementer, no registry/network/build changes, no B01 provider
changes, no B04 transport/port implementation changes. If the verified framework
requires another file, report it and register the narrow window first.

## Acceptance

Real head manufactured through #461 then head+stick matched by both recipes; server
menu displays each output and commits each selection with exact same consumption.
Switch repeatedly without taking, invalid button IDs, full/incompatible cursor,
input removal/mutation, paid-tool remainder routes, stale selection after recipe
reload, close/reopen, repeated output click and existing shift-click behavior.
Two same-server players with separate menus prove isolated selection and shared
inventory mutation cannot duplicate or craft the other viewer's output. This is a
native server concurrency test, not claimed MP01 independent TCP acceptance.

Provider/source tests must prove unchanged D148 and both inputs, Iron max durability
25600, Wood handle and source predicates. Official datagen twice, one new recipe plus
exact translation-key delta, zero second-run byte changes; focused tests, relevant
existing ToolCrafting transaction regressions and targeted native lifecycle tests.
Also verify client button placement, disabling for zero/one match and storage view, keyboard narration, both en_us/zh_cn and language/resource reload. This registration does not waive B02 client acceptance. Full mandatory test/build and latest-head independent review remain required.

### Coordination and current evidence

Only CLAIMS and DECISIONS change in this registration. Product code, tests, resources and runtime verification are NOT_RUN here. #461 is the two-recipe predecessor; its earlier three-recipe plan remains historical and the colliding Iron assembly is enabled only together with this selection stage. B02 stays ACTIVE; B01 and all other owners/windows are unchanged.

Current source inspection confirms ToolCraftingTableMenu.broadcastChanges writes physical slot31 and ToolCraftingTransaction selects only RecipeManager.getRecipeFor; D177 addresses these exact gaps. The existing 71-slot world inventory and persistence remain unchanged, and no core change is needed because this stage adapts native recipes, menus and client presentation in NeoForge. Do not persist per-viewer selection or add a ToolHeads machine: RM.ToolHeads is a crafting display map, not evidence for such a machine.

Root delegates this documentation-only registration and retains serialized CLAIMS/translation/ledger coordination. Open PR changed-file lists were checked on 2026-10-18: #461 owns the predecessor provider/tests and must finish first; #462 has only B01 tests/report. No open PR occupies these tool-table/translation production hunks. Existing DECISIONS appends and #443 process proposals must be preserved. Recheck exact overlap at implementation handoff; no B01 provider, B03/B04 algorithm, registry, network or build-file edits are authorized. Any newly required file must first receive a narrow registered window.

Implementation starts only after this coordination PR is reviewed and merged, #461 is merged, and root explicitly hands off the current combined source/validation lane. Every content update requires latest-head independent review; necessary CI, resolved findings, no conflicts and repository merge requirements remain gates. Parent coordinates merge; no stage marks whole B02 complete or MP01 PASS.


## B02 basic-processing energy-side correction handoff — 2026-10-18

B02 owner GPTdot authorizes its B01 closure worker to implement this bounded shared production correction after this registration is reviewed/merged and root hands off the serialized source window. This is a B02-owned fix supporting the B01 Welder endpoint, not a new package/owner or permission to change processing algorithms.

- Production: `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlockEntity.java`, only the `nativeEnergyHandler` basicProcessing branch. For BASIC_PROCESSING and a non-null queried side, use existing `MachineEnergySides.parseLegacyMask(entry.energyAcceptedSides())` and `sideAllowed` with the block's current facing and queried side. Preserve the null context-free probe, all preceding cover/portal/steam/drill/multiblock gates and non-basic-processing paths. Do not edit the parser, recipe, energy buffer algorithm, rates, registrations or catalog.
- New native test: `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02BasicProcessingEnergySideGameTests.java`. Use actual level capability lookup across the 247 catalog rows, four horizontal facings, six faces and null probe; verify real Welder UP acceptance, five forbidden faces cannot mutate stored energy, and the pre-existing cover gate still denies access.
- B01's already registered `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B01WorldResourceAcquisitionGameTests.java` may retain/strengthen its actual ticked Welder endpoint assertions; do not move B01 ownership or alter its resource recipes. Record the correction and exact-head validation in its already registered closure report.
- Evidence: pinned `src/main/java/gregapi/tileentity/machines/MultiTileEntityBasicMachine.java:93,151,511` defines default mask127, OR of SBIT_A and rotated side acceptance; `Loader_MultiTileEntities.java:1491` and current Welder20332 catalog use SBIT_U, LU128. Current modern basicProcessing capability dispatch ignores that declared mask. Read-only audit found all247 masks supported by the existing parser; no helper expansion is needed.
- Validation: focused native side/facing/cover matrix, existing processing regression and actual B01 Welder consumer, mandatory test/build, latest-head Codex review, necessary CI and normal merge gates. This registration reports no production fix or test PASS. No B03/B04 energy/transport algorithms or other MachineBlockEntity hunks are handed over.

## B04 loot-chest non-occlusion review-fix window — 2026-10-18

Same B04 owner GPTdot; bounded supplement to the existing32745 rendering/opener window for [PR464 P2](https://github.com/gt6-modern/gt6-modern/pull/464#discussion_r4307079854). The inset visible chest still inherits full-cube occlusion/light blocking; correct only these two shared production hunks after registration/merge and serialized handoff.

- `neoforge/src/main/java/org/gt6modern/neoforge/machine/MachineBlock.java`: add the exact existing `CatalogChestRuntime.isLootChest` predicate to constructor properties `.noOcclusion()` handling and `getLightBlock` zero-light-block handling only. Retain collision, outline, support, sound, strength, drop and every other family's semantics. Existing tick/recheck window remains unchanged.
- `neoforge/src/test/java/org/gt6modern/neoforge/data/LootChestAssetsTest.java`: add regression for32745 non-occlusion/light blocking and unchanged collision/support; preserve existing material chest/locker and all unrelated negative assertions.
- Use the already registered B04 loot-stage report/evidence destinations, focused regression, applicable mandatory checks and latest-head re-review. No broad chest refactor, new asset, new gameplay decision or other-owner window change. This is only scope registration; the fix and its validation are pending.


### B04 loot visual-family derived manifest supplement — 2026-10-18

The same32745 loot stage may update only `docs/reports/screenshots/visual-families-manifest.json` as the deterministic consequence of its new generated empty world-shell model. `VisualFamiliesManifestTest.trackedManifestIsTheExactDeterministicDerivation` runs `node qa/derive-visual-families.js --check` and the unregenerated candidate fails that freshness gate. Generate with the unchanged `node qa/derive-visual-families.js` from the current combined generated resources, then verify with `node qa/derive-visual-families.js --check`. Only the32745-derived family census delta is authorized; preserve all concurrent B10 model-derived entries, all other family values, screenshot/status fields and historical evidence. Do not edit the generator, test expectations or screenshot artifacts, and do not replace the file from a stale branch. This necessary derived-output supplement does not expand B04 product behavior or B10 ownership.


### B02 crafting-result selection manufacturing regression supplement — 2026-10-18

The D177 selection stage additionally owns a narrow compatibility adjustment in existing `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ToolManufacturingGameTests.java`: replace the assumption that ordinary RecipeManager default selection of Iron hammer-head + vanilla stick must be `gt6modern:b01/prospector` with explicit server-menu selection of that preserved recipe before crafting, using the stage's normal selection path. Both Prospector and Iron hardhammer are valid same-input candidates under D177; do not require a particular RecipeManager default ordering. Preserve the same real Stone hardhammer → Iron hammer-head → Prospector manufacturing chain, ingredient/payment and duplicate-output checks, D148 initial max durability256, and actual stone-probe use with exactly10 paid wear. Limit any helper adjustment in this class to enabling that explicit selection; retain existing lifecycle callers and their assertions. No B01 recipe/provider, costs, tool stats or unrelated native test changes are authorized. Implementation follows this registration's merge and root handoff, with the existing manufacturing/lifecycle native regressions and D177 acceptance revalidated. This supplements the current selection-stage path list; the completed first-stage registration and history remain unchanged.


### B02 basic-processing side-guard Canner fixture supplement — 2026-10-18

The B02-owned basic-processing energy-side guard handoff to the B01 closure worker additionally permits one fixture correction in existing `neoforge/src/main/java/org/gt6modern/neoforge/gametest/UniversalProcessingGameTests.java`, only method `realCannerTicksTheRegisteredNamedFoodRecipe`: replace its direct `nativeEnergyHandler(Direction.NORTH)` energy lookup with the actual level `NATIVE_PACKET_ENERGY` capability at the machine's absolute position on `machine.facing().getOpposite()`, and explicitly assert the capability is non-null before receiving energy. Canner20161's pinned `Loader_MultiTileEntities.java:1379` and current catalog specify `SBIT_B`; its default NORTH facing therefore accepts the absolute SOUTH side. Preserve the existing32 EU ×16 packets supply and every real ticker, ingredient consumption, output identity/custom-name and quantity assertion. No other method, production behavior, parser, recipe or resource changes are included. Apply only after merged registration/root handoff and rerun this native Canner consumer regression with the already registered side-guard acceptance.


### B02 selection revision-bearing pickup compatibility supplement — 2026-10-18

Pinned native `handleContainerClick` handling can still execute `clicked` for an old state ID. For D177's stale-click guarantee, successful result pickup therefore uses a revision-bearing action through the existing vanilla container-button mechanism, rather than authorizing craft from a bare result-slot click. This remains within the registered transaction/menu/screen window; no new protocol or B04 menu change is introduced. In addition to the already registered `B02ToolManufacturingGameTests.java`, permit only result-pickup invocation compatibility updates for successful requests and valid revision-bearing requests exercising rejection/payment paths in these existing files under `neoforge/src/main/java/org/gt6modern/neoforge/gametest/`: `ToolCraftingSupplyGameTests.java`, `ToolCraftingOutputGameTests.java`, `ToolCraftingExternalAtomicityGameTests.java`, `ToolCraftingSelectorTagGameTests.java`, `ToolCraftingSourceLifecycleGameTests.java`, `B02ToolManufacturingLifecycleGameTests.java`, and `B01WorldResourceAcquisitionGameTests.java`. Route successful pickups and valid requests testing payment, remainder-capacity, permission or repeated-output rejection through the same revision-bearing existing container-button TAKE action used by the client, retaining every original success/failure assertion. Otherwise those negative tests could pass vacuously through the now-inert bare result-slot click. Only tests intentionally verifying unversioned/raw-packet rejection or shift-click rejection retain their original raw paths. Preserve all payment, inventory, remainder, atomicity, recipe and lifecycle assertions. This is not permission to weaken tests or change their unrelated setup/expectations. The B01 acquisition class is actively owned by the B01 closure worker: B02 may apply this invocation-only adjustment only after that worker's fix is committed and merged, or an explicit root-serialized handoff of the exact current file; preserve its stronger Welder capability/ticked-consumer tests and never overwrite the file from a stale baseline. No other native caller path is added. Implementation waits for merged registration/root handoff; revalidate these existing native callers alongside D177 stale-click and selection acceptance.


### B02 side-guard downstream energy-fixture compatibility window — 2026-10-18

Same B02 owner GPTdot, root-serialized handoff to the B01 closure worker for PR462 review r4307538989. A complete read-only scan of nativeEnergyHandler/NATIVE_PACKET_ENERGY callers found these six additional fixture files; no production consumer change is needed. Preserve the correct BASIC_PROCESSING side guard, null probe, cover precedence, parser and source masks. This registration changes CLAIMS only; fixture implementation waits for merge/root handoff. Existing owners, prior windows, assertions and historical validation evidence remain intact.

Exact additional write window (including only imports needed by the named edits):
- `neoforge/src/main/java/org/gt6modern/neoforge/attachment/B04PumpCoverWorldGameTests.java`: only energy lookup in `b04pump_actual_electric_mixer_consumes_inbound_water_and_exports_produced_ricewater`, `b04pump_real1005_stops_mixer_processing_without_stopping_inbound_pump`, and `mixerNeighborPolicy`. Mixer20351 is EU/SBIT_D: replace NORTH supply with actual level NATIVE_PACKET_ENERGY at the machine position on DOWN, assert non-null. Preserve packet amounts, stopped-receive/payment/pump/output assertions and tick budgets. Keep the real DOWN fluid cover and connection policy, without bypass/removal.
- `neoforge/src/main/java/org/gt6modern/neoforge/transport/B04CatalogItemPipeGameTests.java`: only `catalogHopperInputsAreConsumedByRealCanner` energy lookup. Canner20161 is EU/SBIT_B: actual level capability at the machine position on `facing().getOpposite()`, assert non-null; preserve received-packet and real canner/pipe consumer assertions.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04BasicProcessingProgressSensorGameTests.java`: only `supplyCanner(MachineBlockEntity,int)` energy lookup, using actual level capability at the source position on `facing().getOpposite()`, with non-null assertion and unchanged packet amounts. Same-file progress/completion callers and external lifecycle/restart callers retain their source unchanged.
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04ItemPipelineAcquisitionGameTests.java`: only `charge` helper and its three invocations in `naturalWeldingAndBendingSupplySurvivalCraftedPipelineAndChestConsumer`. Pass explicit source-correct face: Welder20333 LU/SBIT_U remains UP; Bender20123 RU/SBIT_B uses `facing().getOpposite()`. Helper uses actual level capability with non-null assertion. Preserve512 packet units, exact energy budgets, crafting and real chest-consumer assertions.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineAttachmentHostTest.java`: only `connectionBlockingCoverGatesEnergyEvenWhenBasicProcessingIsPresent`. Crusher20021 KU/SBIT_B uses `facing().getOpposite()` consistently for baseline direct handler, blocking-shutter installation and blocked-handler assertion. Preserve the unit direct API and cover-before-basic-return check; do not substitute null side.
- `neoforge/src/test/java/org/gt6modern/neoforge/machine/MachineAttachmentPlatformTest.java`: only `connectionBlockingCoverGatesEnergyOnEveryEarlyReturnFamily`. Select relative rear only for20021, assert its baseline non-null so intended coverage cannot silently skip; keep1102/1202/17999 faces and behavior unchanged, retain `gated >= 2` and blocked-handler-null assertion.

Pinned legacy `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java` at3703e40308c8c030763fd6297dea8b210d2a77b1:20021 line1300 KU/SBIT_B;20123 line1357 RU/SBIT_B;20161 line1379 EU/SBIT_B;20333 line1492 LU/SBIT_U;20351 line1504 EU/SBIT_D. Current catalog agrees. Use relative rear instead of hardcoded world SOUTH.

Acceptance: rerun both affected unit classes and all named native consumers, including both mixerNeighborPolicy callers; preserve actual cover/pump/pipe/recipe behavior. The shared supplyCanner helper also requires `B04BasicProcessingProgressSensorLifecycleGameTests.blockedCannerSurvivesPhysicalUnloadAndResumesNaturalPost` and `restartAPrepareRealBlockedCompletedAndFormedTasks` followed by restart B/C verification, with no additional source window in that lifecycle class. Ordinary one-process results do not substitute for physical unload or distinct-JVM restart acceptance. Retain r1-r7 and CI39139200565's two unit failures as historical evidence; neither those earlier native passes nor this registration claim the new regression set has run. Use existing B01/B02 closure evidence destinations, mandatory CI and latest-head review. No production guard weakening, unrelated method/fixture edits, new recipe/resource or broad B04 takeover is authorized.


### B02 D177 manual client visual acceptance waiver — Owner clarification 2026-10-18

The Owner subsequently stated: “客户端视觉验收   不用你做了”, and clarified cloud-computer use: “你继续用你的电脑吧，我点错了 不是让你用我的电脑测试的意思”. This explicit instruction supersedes the earlier D177 selection-stage sentence “This registration does not waive B02 client acceptance.” only for the assistant's manual client visual acceptance work. The unperformed manual visual observations remain NOT_OBSERVED, not PASS; do not invent screenshots, client observations or completed keyboard/language/resource-reload visual checks. Record the Owner waiver consistently in the D177 implementation evidence/report/parity entries already registered for B02. All automated tests, server behavior, payment/selection/concurrency and lifecycle acceptance, required CI, independent review and dependency gates remain in force. This clarification does not authorize use of the user's computer or waive other owners' unrelated acceptance. It resolves PR467 review r4307830246's documentation contradiction without changing product behavior or historical results.


## B04 Tachometer axle-provider window — 2026-10-19

Dependency satisfied by reviewed/validated PR463 merged at2786350f1cbbbbf9d77d585ee947f5c945e14184. Same B04 owner GPTdot, internal functional stage only. Coordination branch agent/dot/b04-tachometer-scope; implementation branch agent/dot/b04-tachometer-axle. Implementation waits for this registration's merge and root handoff; B01/B02 active validation has priority. No additional package row.

Production narrow writes:
- core/src/main/java/org/gt6modern/core/machine/sensor/SensorMeasurementKind.java: add TACHOMETER("MultiTileEntityTachometer",1L) and include in isTransportFlowFamily only.
- neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorTransportMeasurements.java: Tachometer dispatch reads existing axleRotationReading only; retain other sensor kinds.

Existing tests, only affected kind/routing expectations and focused regressions:
- core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorMeasurementKindTest.java
- core/src/test/java/org/gt6modern/core/machine/sensor/B04TransportSensorKindTest.java
- core/src/test/java/org/gt6modern/core/machine/sensor/B04SensorPressureKindTest.java
- neoforge/src/test/java/org/gt6modern/neoforge/machine/B04TransportSensorRuntimeTest.java

New files:
- neoforge/src/test/java/org/gt6modern/neoforge/machine/B04TachometerMeasurementsTest.java
- neoforge/src/main/java/org/gt6modern/neoforge/machine/B04TachometerGameTests.java
- neoforge/src/main/java/org/gt6modern/neoforge/machine/B04TachometerLifecycleGameTests.java
- docs/reports/B04-TACHOMETER-AXLE-STAGE-2026-10-19.md

Documentation: root-serialized stage-only EOF evidence in docs/LEGACY_MAPPING.md and docs/PARITY_MATRIX.md; no new intentional difference assumed. Exact source references: pinned MultiTileEntityTachometer42–56, MultiTileEntityAxle90–96/105–130/166–167, Loader_MultiTileEntities1998. Measure real axle RU last-tick abs(speed)*acceptedPower against maxSpeed*maxPower; this is not RPM. Reuse existing Post sampling, single-hop relay, loaded-only observation, save and redstone contracts. Do not change MachineBlockEntity, PostTickEvents, axle runtime, energy algorithms or add synthetic provider behavior. Acquisition chain remains missing; no cheap substitute or package-complete claim.

Acceptance:
1. Catalog31019 maps to TACHOMETER/divisor1/transport-flow-only, mapped count19→20;31020, unknown and FQCN remain unsupported. Existing EU/LU classifications/readings stay unchanged.
2. Ordinary sensor tick does not sample/advance ring/dirty state. Real server Post commits31019 through the existing chain, including unchanged samples dirtying persisted averaging state. Reads never advance/reset axle accounting or use a synthetic freshness clock.
3. Real placed crank→axle→small rotational pump and finite battery→motor→axle→pump chains prove provider-equal readings, correct source debit, actual water removal/1000mB output and redstone/lamp response through actual ticks/events. Both RU signs yield absolute accepted units; cover startup consumption, sustained/short/refused transfer, simulation and repeated reads. After next publication on stop, value becomes0 with rated positive max; distinguish published previous-tick data from current counters.
4. Six sensor input orientations/output faces retain no output toward input and existing DISPLAY/PERCENT/comparison/SCALE/FULL/NOT_FULL, averaging, hex, setpoint and compact numeric synchronization. Reuse unchanged shared mode tests; new native case proves31019 dispatch and actual consumer output.
5. Null/missing/wrong source, generic gearbox shell and unreadable/quarantined axle cannot fabricate source/max. Idle real axle is(0,ratedMax), absent source preserves existing(0,0) and FULL0>=0 behavior. Removal/replacement/overload invalidates old host identity.
6. Existing universal extender/bridge single-hop relay works with a real axle; inventory/fluid-only relay cannot gain mechanical forwarding, chains/self-loops reject. Missing source/relay chunks never force-load or gain tickets; resolve current loaded identity.
7. Fresh BE restoration preserves mode/setpoint/averaging/input/front facings and compact sync. True physical unload/reload prunes/re-registers Post hosts. Independent dedicated-server restart verifies persisted sensor history and Post recovery while axle transient telemetry/impulses do not survive; do not confuse saved averaging history with newly measured source values or reuse old server/host instances.
8. Regress existing EU/LU transport sensors, Post lifecycle/dirty state, shared mode/panel/save, forwarding and463 real axle chains. Under root's exclusive JVM lane, focused tests, affected native/lifecycle/restart, ./gradlew test and ./gradlew build must pass against identified final candidate; latest-head independent review, official CI and conflict/merge gates remain. No asset/generation output change is expected or registered.
Source detail: pinned MultiTileEntitySensorTE.java124–160 defines Post sampling/averaging/eight modes/redstone. MultiTileEntityGearBox.java182–217 with max mMaxThroughPut*16 remains unsupported until B03 supplies a real provider. Manual client visuals remain NOT_OBSERVED under the Owner exemption, not a substitute for automated resource/display checks. MP01 real multiplayer remains separate. This stage claims only axle-source functional integration, not gearbox integration or31019 survival crafting; retain those acquisition/provider gaps explicitly.


## B03 single-block steam-turbine stage window — 2026-10-19

Same B03 owner GPTdot; internal functional stage, no new package row. Coordination branch agent/dot/b03-steam-turbine-scope; implementation branch agent/dot/b03-steam-turbine. Implementation starts only after this registration merges and root hands off the precise window. B01/B02 active validation has priority. Updated implementation baseline df0501171db26c2462e924e82ae77521132545e0 includes merged469,462,467 and all retained product changes.
Base dependency: merged axle PR463, main2786350f. Aim: finite fuel1102 → boiler1202 → turbine1512 → real axle → pump16001, plus the complete 15 single-block turbine configurations. No generic free-energy shell.

## Source and units
Pinned3703: gregtech/tileentity/energy/converters/MultiTileEntityTurbineSteam.java:48–138; gregapi/tileentity/energy/TileEntityBase10EnergyConverter.java:70–81 and conversion/injection; TileEntityBase11Motor.java reversal/tool payment; gregtech/loaders/b/Loader_MultiTileEntities.java:793–812; gregapi/data/MT.java:3690; gregapi/data/CS.java:240.
Catalog numeric input already incorporates STEAM_PER_EU=2. For recommended input I: minimum I/2, maximum2I, tank8I, threshold2min=I. Drain whole tank at threshold; floor(steam/2) storage energy now and the same next tick, with source converter ratio/waste behavior. Preserve pending next-tick energy and modulo200 distilled-water counter. Pinned MultiTileEntityTurbineSteam.java:51 declares its own STEAM_PER_WATER=200, shadowing the imported CS global160; :98–105 uses the class-local200. Both turbine and piston engine have their own200 override. Back-only steam input, front-only signed RU, four perpendicular sides discharge distilled water in source order; unaccepted water is discarded by source. No fluid drain capability.

Each recipe is TwT/GSG/TMT: w paid wrench, S stick_long1, G gear_gt2, M casing_machine_double1 of chassis material; T rotor4 of rotor material. ANY.Steel remains the full supported source-equivalence predicate for every steel chassis ingredient, not just display material steel.

|ID|Chassis recipe material|Rotor|Input steam mB|Output RU|
|---|---|---|---:|---:|
|1512|bronze|bronze|48|16|
|1515|bronze|brass|72|24|
|1518|bronze|invar|96|32|
|1522|ANY.Steel|ANY.Steel|192|64|
|1525|ANY.Steel|chromium|288|96|
|1527|ANY.Steel|ironwood|384|128|
|1528|ANY.Steel|steeleaf|384|128|
|1529|ANY.Steel|thaumium|384|128|
|1530|titanium|titanium|768|256|
|1531|titanium|fiery_steel|768|256|
|1535|titanium|aluminium|1152|384|
|1538|titanium|magnalium|1536|512|
|1540|tungstensteel|void_metal|2304|768|
|1545|tungstensteel|trinitanium|3072|1024|
|1548|tungstensteel|graphene|6144|2048|

Modern catalog display material for ANY.Steel chassis is gt6modern:steel; other chassis IDs are bronze/titanium/tungstensteel. Rotor IDs are the names above prefixed gt6modern:, except ANY.Steel resolved through supported material equivalence.

## Supply dependency, not a completion claim
B02 owner confirms only #461 stone hardhammer → paid iron hammer head → prospector has accepted manufacturing evidence; #467 iron hardhammer selection has now merged as76cde873; its accepted evidence still does not close turbine parts/tool supply. No bronze stick_long, gear_gt, casing_machine_double or bronze/brass/invar rotor survival-production chain has been accepted. All higher-tier supplies likewise lack stage evidence. Existing WelderRuleDefinitions has rotor (four curved plates+ring) and double casing (six double plates+two long sticks or four sticks); ExtruderRuleDefinitions:29–44 uses mold suffixes2/23 (not arbitrary numeric selectors); :156–187 requires nonconsumed technological_10002/10202 for long sticks or10023/10223 for gears. FormingCraftingRecipeProvider contains mold recipe generation, but its exact ingredients/tool chain still requires acquisition proof. Welder requires LU rate16 and SMITHABLE/non-FLAMMABLE/non-ANTIMATTER material predicates; easy-heatable branches remain. Extruder machine/RU supply, Welder machine/LU supply, molds, curved plates/rings/double plates and initial alloy forms have not been accepted in B02’s actual chain. alloy-rules.tsv has bronze/brass. Definitions are not proof of acquisition. Runtime and supplied-input manufacturing tests can proceed; end-to-end resource→parts→turbine remains an explicit B02 supply dependency, never replaced by cheaper recipes.

## Exclusive new files
core/src/main/java/org/gt6modern/core/machine/SteamTurbine.java
core/src/test/java/org/gt6modern/core/machine/SteamTurbineTest.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/SteamTurbineBlock.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/SteamTurbineBlockEntity.java
neoforge/src/test/java/org/gt6modern/neoforge/machine/SteamTurbineBlockEntityTest.java
neoforge/src/test/java/org/gt6modern/neoforge/registration/SteamTurbineRegistrationTest.java
neoforge/src/test/java/org/gt6modern/neoforge/data/SteamTurbineAssetsTest.java
neoforge/src/test/java/org/gt6modern/neoforge/client/SteamTurbineCoverRendererRegistrationTest.java
neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03SteamTurbineGameTests.java
neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03SteamTurbineLifecycleGameTests.java
neoforge/src/main/java/org/gt6modern/neoforge/data/B03SteamTurbineRecipeProvider.java
neoforge/src/test/java/org/gt6modern/neoforge/data/B03SteamTurbineRecipeProviderTest.java
docs/reports/B03-STEAM-TURBINE-STAGE-2026-10-19.md

## Exact shared production windows
neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java: imports and catalog dispatch only for legacyClass MultiTileEntityTurbineSteam; retain all other branches.
neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6BlockEntities.java: dedicated turbine type registration and exact15 block set, associated imports; machineFactory(BlockPos, BlockState) adds only the SteamTurbineBlock → SteamTurbineBlockEntity dispatch before generic fallback. Existing family registration and all other dispatches remain unchanged; old gt6modern:machine_energy_converter outer IDs must load via this branch.
neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java: dedicated turbine fluid/packet capability registrations, associated import and stale turbine-shell comment only.
neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java: new B03SteamTurbineRecipeProvider invocation only.
docs/topics/ENERGY_MODEL.md and docs/topics/ARCHITECTURE.md: turbine-specific source/runtime contracts only.
docs/LEGACY_MAPPING.md and docs/PARITY_MATRIX.md: serial B03 turbine stage append only.
neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java: registerBlockEntityRenderers only adds the dedicated turbine type with SideAttachmentRenderer::new adjacent to the existing dedicated energy registrations; no family loop, screen or other renderer changes.
neoforge/src/main/java/org/gt6modern/neoforge/machine/CoveredEnergyBlockEntity.java: coverMachineId() only adds SteamTurbineBlock.entry().id().toString() identity branch; no cover format, validation, helper or other host behavior changes.
neoforge/src/test/java/org/gt6modern/neoforge/data/DedicatedEnergyBlockAssetsTest.java: GENERIC_CLASSES removes only MultiTileEntityTurbineSteam; genericAndBasicOutputsUnchanged changes generic expected count20→5 and corresponding label to electromagnets. Preserve all eight-variant electromagnet, basic processing, battery and converter assertions; turbine12-variant coverage belongs to new SteamTurbineAssetsTest. Any further shared test conflict returns for coordination.

## Visual decision and exact resource window
Retain accepted D145 two-state idle/active channel and existing slow-clockwise rs artwork; no new speed/direction visual enum, model, texture or translation. New block declares six-valued FACING plus existing MachineBlock.VISUAL_STATE; its own server tick projects genuine activity. Current generator MachineBlockAssetsProvider.java:173–180 calls blockDefinedBlockstateJson; :2357–2400 already emits six facings×two states from the block definition. Therefore NO production write window in MachineBlockAssetsProvider.java is needed. Existing model/item/PNG bytes stay unchanged.
Only generated blockstates below change from4×2 to6×2; recipe JSONs below are new. Official datagen twice must produce only these30 files and repeat zero delta.
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1512.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1512.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1515.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1515.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1518.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1518.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1522.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1522.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1525.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1525.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1527.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1527.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1528.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1528.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1529.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1529.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1530.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1530.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1531.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1531.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1535.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1535.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1538.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1538.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1540.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1540.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1545.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1545.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/energy_converter/1548.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/steam_turbine_1548.json

## Acceptance and limits
Independent15-row numeric/material/source recipe fixtures; simulation and actual fill, threshold/capacity/rounding, stopped/input/output sides, two-tick conversion, signed CW/CCW, tool payment/permission, mode and source overload. Do not expose synthetic steam-packet input as a substitute for fluid consumption. Validate protected cover access and saved paid data, valid legacy migration, future/malformed rejection, stale-owner capability revocation.
Actual finite fuel/water chain1102→1202→1512→axle→16001 must demonstrate steam debit and physical water removal, starvation/stopping, six directions, disconnect/replacement, physical chunk eviction and independent-process ABC with a pending second-half energy tick. Old-runtime evidence never substitutes for changed-source acceptance.
Focused core/platform tests, finite all15 registration/asset/recipe tests, native gameplay, two datagens, official final-head build/CI, latest code/security review and resolved findings. Resource-to-parts survival supply remains separately evidenced; no whole15 acquisition claim without it. Client/manual and multiplayer follow active accepted exemptions/MP01, never label unobserved as PASS.
Do not modify B02 processing, MachineBlockEntity, SurvivalSteamRuntime, EnergyConverterLogic, generic attachment helpers, axle runtime outside the turbine-only canConnect predicate below, or other B04 transport. These are consumed dependencies. No new nuclear/multiblock/MU/QU/gearbox or broad thermal-family implementation. Any demonstrated required extra hunk returns for a narrow registration first.


## PR470 review reconciliation, read-only 2026-10-19
Reviewed all five exact threads at head8591cab8e29b8ebc9a18f79edfbaa38e088d8d04. Four integration findings accepted; condensate ratio finding is disproved by pinned source, not adopted.
- r4310612704 / PRRT_kwDOT9rCO86ty9TL: keep200. Pinned3703 MultiTileEntityTurbineSteam.java:22 imports CS.*, but :51 explicitly declares class-local200; :98–105 division/modulus resolves to it. CS.java:242 global160 does not override the local constant. ENERGY_MODEL.md:69–70 mentions engine override but does not establish that only engine overrides. Turbine-specific docs update explicitly names both overrides. Core SteamTurbineTest must assert consumed total199 gives0 distilled/remainder199, then a valid threshold batch201 gives2 distilled/remainder0 (1512 tank384 admits both), plus rejected condensate discard and source side order. SteamTurbineBlockEntityTest must save/fresh-load remainder199 before second batch and retain pending energy independently. This catches an accidental160 implementation without relaxing batch thresholds.
- r4310612700 / PRRT_kwDOT9rCO86ty9TK: accepted. DedicatedEnergyBlockAssetsTest.java:40–41 generic class list and :168–187 generic assertions currently include15 turbines+5electromagnets. Exact narrow test update authorized above; independent new SteamTurbineAssetsTest checks all15×12 variants, rotations and resolving unchanged model assets.
- r4310612707 / PRRT_kwDOT9rCO86ty9TM: accepted. Gt6BlockEntities.java:321–338 registers old family ID and :341–361 machineFactory falls through to MachineBlockEntity. Add only turbine dispatch as above. Existing new SteamTurbineBlockEntityTest includes actual BlockEntity.loadStatic for all15 states with outer id gt6modern:machine_energy_converter, source-valid legacy payload, real paid cover data, resulting dedicated type/identity, save and fresh-load; registration test also checks dedicated type exact15 membership. No edit to MachineBlockEntity or generic migration framework.
- r4310612710 / PRRT_kwDOT9rCO86ty9TP: accepted. Gt6Client.java:272–280 registers only existing dedicated battery/converter cover renderers; :281–296 family loop cannot register new dedicated type. New SteamTurbineCoverRendererRegistrationTest follows existing CatalogTransportCoverRendererRegistrationTest actual bus/bootstrap event capture, asserts turbine provider creates SideAttachmentRenderer; no changes to existing transport test or renderer implementation.
- r4310612712 / PRRT_kwDOT9rCO86ty9TQ: accepted. CoveredEnergyBlockEntity.java:165–175 currently identifies only two dedicated block classes; :183 saves identity and :210–212 validates it. Add only turbine identity branch. Existing new SteamTurbineBlockEntityTest tests paid installed cover → envelope catalog identity → fresh turbine owner load → same paid data and one-drop/no-replay boundary, including old outer-ID path. Native B03SteamTurbineGameTests and independent-process lifecycle file verify paid cover preservation across actual reload/removal. No cover persistence schema or generic helper extension.

B02 supply update: B02 owner has identified stone anvil32025 source acquisition (seven stone+hammer, Loader_MultiTileEntities:2185) as next upstream work, not yet implemented/accepted. Existing mold chain requires hardhammer+file+wirecutter and tungsten-carbide double plate10000 or steel double plate10200. Directly supplying10002/10023 is not low-tier survival acquisition proof. True wrench acquisition remains a B02 dependency along with rotor/casing materials.

Shared-file serialization: Gt6Blocks dispatch is locked to the exact legacyClass MultiTileEntityTurbineSteam predicate and the15 listed IDs; Gt6BlockEntities/Gt6MachineCapabilities turbine-only registration must preserve every other current owner's registration. Gt6DataGenerators adds only this provider invocation. Gt6Client and CoveredEnergyBlockEntity are limited to the exact turbine-only renderer/host-identity hunks above. Coordinate before publishing any overlapping registration hunk; never replace shared files from a stale branch. Merged PR469 Tachometer writes separate sensor files and does not share these production hunks.

## PR470 connection-dispatch reconciliation and complete host audit, 2026-10-19
r4310686580 / PRRT_kwDOT9rCO86tzIud is valid. Add exactly one shared source window:
neoforge/src/main/java/org/gt6modern/neoforge/transport/CatalogAxleRuntime.java: canConnect(Direction), immediately beside the existing EnergyConverterBlockEntity producer predicate (:185–186), plus a SteamTurbineBlockEntity import only. Add a dedicated turbine predicate checking turbine.emitsEnergyTo(StarterEnergyTypes.KINETIC_ROTATION, face.getOpposite()). That new host method belongs to already-exclusive SteamTurbineBlockEntity and must require RU, non-null front side and existing cover connection permission/current-owner validity. Do not require fuel or a running tick to configure a valid idle producer. Keep permitsChange preflight, placement/wrench player authorization, reciprocal changes, saved masks, routing, endpoint consumer allowlist, packet accounting/spin-up/overload and monotonic traversal unchanged. No universal producer interface or arbitrary capability-based producer discovery.

Reuse already-registered neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03SteamTurbineGameTests.java for actual placed/wrench-configured turbine→axle links in all six directions; never force a connection mask. Assert front connects, rear/perpendicular do not, paid blocking cover prevents connection, permission failure does not mutate either host or tool, idle correctly oriented turbine can connect, and later finite fuel steam causes actual accepted RU/pump work. Reuse SteamTurbineBlockEntityTest for emitsEnergyTo side/type/cover/current-owner boundaries. No additional existing axle test edit or new test path required; retain and run B03AxleRuntimeTest/RotationalAxleStateTest unchanged as algorithm regressions.

Read-only end-to-end and type-dispatch audit performed across production and tests for EnergyConverterBlock, EnergyConverterBlockEntity, CoveredEnergyBlockEntity, turbine IDs/class and capability/renderer/provider paths:
- SurvivalSteamRuntime.java:54–55 sends real burning-box heat upward through existing native capability; :72–76 sends real boiler steam to pos.above() on DOWN through IFluidHandler and debits only accepted steam. New turbine directly above boiler must face UP, so DOWN is its pinned back input (MultiTileEntityTurbineSteam.java:116,128–129). No upstream type dispatch or SurvivalSteamRuntime edit needed. Native layout stacks1102/1202/1512/axle/pump; pump faces UP so its rear is DOWN and source water sits above its front. Water tank receives drained output on a perpendicular side. Separate six-direction cases can feed turbine back through the same real fluid API without claiming six directly vertical boiler outlets.
- CatalogAxleRuntime.handler:60–68 rejects disconnected faces; canConnect:177–188 therefore needs the producer branch above. endpoint:295–311 is deliberately a finite RU CONSUMER whitelist. Turbine only consumes steam fluid and emits RU, so adding it there would be wrong. Existing RotationalPumpBlockEntity.nativeEnergyHandler:73–75 is rear-only and endpoint already admits it; no pump or routing edit needed.
- Gt6Blocks catalog dispatch, Gt6BlockEntities dedicated registration plus old-family factory migration, Gt6MachineCapabilities dedicated fluid/packet registration, CoveredEnergyBlockEntity identity and Gt6Client renderer are all in the amended explicit windows. Old outer-ID factory returns the dedicated type, so capabilities use its new dedicated registrations rather than changing generic family registrations. Test actual loadStatic then capability access to prove this.
- CatalogEnergyWireRuntime:135 producer recognition is EU-only; CatalogLaserWireRuntime:119 is LU-only. Turbine emits RU, so neither needs a turbine branch. EnergyConverterBlock interaction/ticker constructors and corresponding endpoint tests are packet-converter-specific; SteamTurbineBlock owns its equivalent callbacks in the already-exclusive new file. CoveredEnergyBlockEntity-typed generic cover paths accept the new subclass without further dispatch changes. Existing cover helpers/render implementation require no edits.
- MachineBlockEntity energy-family switch remains for generic hosts and does not serve the new dedicated turbine. PacketEnergyConverter classification deliberately excludes turbines; B00EnergyEndpointRestorationTest and EnergyEndpointPersistenceTest selected converter fixtures stay unchanged. MachineBlockAssetsProvider:173–180 already uses blockDefinedBlockstateJson for the turbine s6 generator branch; dedicated facing-only classifier remains packet-only. New turbine state declaration produces12 variants; no provider production hunk. Existing turbine translations/models/textures stay unchanged. Only DedicatedEnergyBlockAssetsTest generic class/count adjustment was found necessary among existing turbine-specific tests.
This audit found no additional mandatory shared product hunk beyond the single canConnect predicate and previously listed four corrections. It is a read-only compatibility conclusion, not execution evidence; final focused/native/full-CI acceptance still applies.


## B02 hand-forming survival window — 2026-10-19

Owner: existing B02 owner GPTdot. This is an internal complete functional stage of B02, not a new package. Planning only; implementation waits for merged registration and isolated current-main handoff. Implementation branch: `agent/dot/b02-hand-forming-survival`.

## Binding and outcome

Read-only audit uses merged PR467 tree `b05ef5980f53c2aa6f6931c45e0093953217e57e` (main merge `76cde87338d3d37027844e8b35b8b88fdf05aa87`), including B01 and B03 dependencies. Legacy is pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`.

Deliver real craftable Stone anvil, Flint knife, Iron file and Iron wrench, with actual Iron ingot → double ingot → plate → curved plate and ingot → stick → ring processing. Reuse existing Stone/Iron hardhammer manufacture and D177 result selection. This establishes low-tier forming tools and basic forms; it does not claim Bronze/Brass alloy, turbine rotor, high-tier B01 supplies, or all B02 complete.

## Six exact new recipes; all outputs count one

1. `b02/stone_anvil`: `gt6modern:machine/tool_machine/32025`. Legacy `Loader_MultiTileEntities.java:2185`, pattern `RRR / hR  / RRR`: seven vanilla stone blocks plus paid hardhammer. Initial durability10000; no added handle/material conversion. Crafting hammer cost400, damaged real-tool remainder.
2. `b02/flint_knife`: `Loader_Tools.java:256-258`, Wood handle branch, pattern `SX`, mirrored: one ordinary wooden stick plus one vanilla flint. Primary Flint, secondary Wood, knife mode, max durability4800, initial damage0. The nearby L266 branch is Obsidian-only and DOES NOT authorize Stone knife. Flint `.qual(1,2.5,48,1)` is `MT.java:1058`; default tool durability multiplier1 is `ToolStats.java:71` and knife override1 is `GT_Tool_Knife.java:66`.
3. `b02/iron_file_head`: `Loader_Tools.java:304`, pattern ` P  /  Pk`: two Iron plates plus paid knife. Material condition: not antimatter, not Wood, not coated, toolTypes>=2, quality<=2; listener additionally requires toolTypes>0 and first registration. Iron has types3, quality2, durability256 (`MT.java:582`). Output material-tagged Iron file head. Knife remainder costs100.
4. `b02/iron_file`: `Loader_Tools.java:347` and `AdvancedCraftingTool.java:85-108`: one actual Iron file head and one Wood stick, shapeless, primary Iron/secondary Wood, max durability25600, initial damage0. The Pb argument at registration is a display sample, not a lead-only material restriction. Match actual head material's normal handle. No extra ingredient or free part.
5. `b02/iron_stick`: `Loader_Recipes_Handlers.java:418`, `X  /  f`, one Iron ingot plus paid file → ONE Iron stick. Conditions not antimatter/not coated. `Loader_OreProcessing.OreProcessing_CraftFrom:512-565` confirms output amount1 and X=ingot. File costs400. Do not increase output to two rods or add a lossless shortcut.
6. `b02/iron_wrench`: `Loader_Tools.java:310`, direct tool recipe `PhP /  P  /  P `, four Iron plates plus paid hardhammer. Conditions not antimatter/not Wood, types>=2, quality>=1. `mUseNormalHandle=false`; loader451 sets primary Iron/secondary Iron, max durability25600, initial damage0. No wooden handle. Hammer costs400. Wrench crafting remainder costs800 when later used as a crafting tool; world wrench action costs100 per10000 returned work.

Exact patterns above are source rows separated by `/`; implementation/parity tests must use literal source whitespace and mirror flags, not these prose delimiters.

Pinned source links:
- https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/a/Loader_Tools.java#L256-L347
- https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L2185
- https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/c/Loader_Recipes_Handlers.java#L418
- https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/tileentity/tools/MultiTileEntityAnvil.java#L95-L133
- https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/recipes/AdvancedCraftingTool.java#L85-L108

## Anvil applicability, cost and existing runtime

`gregtech/tileentity/tools/MultiTileEntityAnvil.java:95-133` selects Anvil/BendSmall/BendBig and calls findRecipe with Long.MAX_VALUE. It does not compare aQuality or anvil material against Iron. Modern `ToolAnvilBlockEntity.java:115-163` likewise uses findManual(Long.MAX_VALUE), existing material predicates, actual hammer identity and paid action before consumption. No new tier bypass or runtime edit is needed.

Existing `AnvilRuleDefinitions` includes source175 two ingots→double ingot;193 double ingot→one plate plus up-to-nine scrap;208 plate→curved plate;214 stick→ring plus up-to-two scrap. Main outputs are guaranteed; scrap chances are per item and must not be asserted as always full. Existing double-plate and long-stick combinations can be exercised without new recipes. Iron must satisfy the existing smithable/self-forging predicates in real native execution.

No potion effects: actionWork=max(10000,ceil(recipeTotalWork/4)); Stone anvil10000 therefore exhausts after each successful operation. Each step needs a newly crafted/placed Stone anvil. Preserve actual hammer charge computed from returned work. Both pinned source128 and modern breakWornAnvil emit **48–63 Stone scrap**, then remove the block. This is not four scrap. No artificial durability, haste, creative mode, cheaper anvil, or seeded Bronze anvil in the survival chain.

Current paid-remainder implementation is `ToolCraftingStateAdapter`: file/hardhammer400, knife100, wrench800. Fully broken tool cannot match; a valid final use can break into source scrap remainder (knife1–5, file1–7, wrench1–17, hammer1–25). Test the existing behavior rather than replacing it with infinite tagged items.

## Missing acquisition evidence

Parsed all2488 JSON recipes under generated and main data roots, inspecting result/output payloads: no acquisition result for Stone anvil32025, standalone knife/file/wrench or Iron file-head/stick. Checked native dynamic recipe definitions and existing providers as well. Runtime machine/extrusion/anvil definitions remain present; this absence claim is about these six hand acquisition paths, not absence of every processing route. Preserve the existing three B02 recipe outputs byte-for-byte.

## Exclusive implementation windows requested

Existing:
- `neoforge/src/main/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/B02ToolManufacturingRecipeProviderTest.java`

New:
- `tools/migration/src/test/java/org/gt6modern/tools/migration/B02HandFormingSourceParityTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02HandFormingSurvivalGameTests.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02HandFormingLifecycleGameTests.java`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/stone_anvil.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/flint_knife.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/iron_file_head.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/iron_file.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/iron_stick.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b02/iron_wrench.json`
- `docs/reports/B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md`

Serialized append-only evidence windows, only this B02 stage:
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`

Existing generated Stone-anvil loot (`neoforge/src/generated/resources/data/gt6modern/loot_table/blocks/machine/tool_machine/32025.json`) already self-drops under D008; world-break acceptance reuses that unchanged contract.

No menu/screen/serializer, core rule, shared tool adapter, anvil runtime, B01/B03 class, registry, translation, or decision change is proposed. If actual execution exposes a missing primitive requiring another file, report and register it first. The existing data provider is already registered; do not add a duplicate provider or Gt6DataGenerators edit.

## Bounded acceptance

1. Source parity includes complete enclosing handle/material loops, listener gates, count, mirror/pattern, material state and remainder costs. Provider TempDir assertions cover exactly nine outputs after adding six, deterministic bytes, all existing outputs unchanged.
2. Natural input boundary: vanilla wood/sticks, gravel-derived Flint, mined/smelted Iron and cobblestone→Stone are ordinary upstream resources. Exercise real loot/crafting/smelting operations on placed natural world fixtures; document world-fixture origin. Reuse existing B01 natural Stone-rock acquisition and merged B02 hardhammer crafting, never seed the six outputs or intermediate Iron plate/rod/ring. Do not claim a fresh-world all-technology progression from supplied fixtures.
3. Actual RecipeManager selection and legal D177 TAKE transaction for source crafting; consume seven Stone and400 hammer wear for each anvil. Place the actual crafted BlockItem and verify10000 initial durability. Use real Survival player, no buffs.
4. Feed actual Iron ingots and derived outputs through live block interactions with top/large-bend/small-bend targeting; demonstrate double ingot→plate→curved plate and file-produced stick→ring. Each success removes the exhausted Stone anvil and drops48–63 Stone scrap, pays actual hammer work, consumes exact inputs and returns correct material. Preserve random partial recipe scraps separately.
5. Actual Flint knife→paid two-plate file head→Wood-handle file→paid Iron rod. Actual four-plate wrench has Iron/Iron state. Use the manufactured wrench via ordinary block interaction on an explicit existing axle consumer fixture: CatalogAxleRuntime.useWrench validates permissions, changes one real connection and charges100 durability. This proves usable output, not acquisition of the fixture or complete B03 chain.
6. Actual inventory save/restore between manufacture steps; place, manually break/reacquire and replace a fresh crafted anvil through normal loot, preserving contents and counts; do not revive an already exhausted anvil. Verify failed material/face/slot/permission/broken-tool transactions leave inventory and durability unchanged. Exact final tool use must preserve source scrap remainder, with no duplicate tool/output. Test valid requests rather than requests rejected solely by revision checks.
7. Official datagen twice: whole generated-tree manifests, exactly six new recipe JSONs, unchanged previous outputs, zero byte changes on second run. Relevant provider/source-parity and existing anvil tests, bounded native cases, mandatory full test/build CI and latest-head code/security review. Native case names/count freeze after implementation, before launch. JVM lane requires root grant.

No manual client visual observation is claimed. Preserve NOT_OBSERVED and existing Owner waiver; automated/runtime/CI gates remain. MP01 remains separate. Deliver useful manufactured output handoff to B01/B03 with exact commit and actual evidence, without claiming their remaining chains complete.

Documentation serialization: this registration stacks frozen PR470 head a0f2a0f6e71ecccd2f831ec8f177be66d3152888 and merges after470 solely to retain both CLAIMS sections. It has no dependency on implementing the turbine. Product baseline includes merged462/467/469 at df0501171db26c2462e924e82ae77521132545e0. Existing B02ToolManufacturingRecipeProvider already has its own registration; this stage must not touch Gt6DataGenerators or duplicate its invocation. B03 alone owns its turbine provider addition; any future overlap requires root's explicit serialized integration with B02/B03/B04 owners. Current B04 Tachometer sensor paths remain separate.


## B03 turbine direction feedback translation extension — 2026-10-19

Same B03 owner GPTdot; narrow extension of merged PR470, not a new package. Coordination branch agent/dot/b03-turbine-direction-scope; implementation remains agent/dot/b03-steam-turbine. Baseline a820fa31671858a5d1524d747b2e5b50580ed2ac preserves470/471/472/473 and subsequent main changes. Only the new translation writes wait for this registration's merge/handoff; already-registered turbine implementation may continue.

Pinned3703e40308c8c030763fd6297dea8b210d2a77b1 gregapi/tileentity/energy/TileEntityBase11Motor.java:80–92 returns Clockwise/Counterclockwise after monkeywrench reversal and on magnifier inspection. Existing StarterTranslations/EN/ZH have no equivalent feedback key. Preserve that source feedback using localized components, without omitting it or hardcoding English.

Exact source window:
- neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java, catalog only: message.gt6modern.steam_turbine.clockwise = EN "Clockwise", ZH "顺时针"; message.gt6modern.steam_turbine.counterclockwise = EN "Counterclockwise", ZH "逆时针". No other keys or wording changes.

Exact allowed generated paths, only genuine effects of these two keys:
- neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json
- neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json
- neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json
- migration/generated/community-translation-reconciliation.json
- migration/generated/localization-qa.json
- migration/generated/reviewed-content-manifest.json

Use existing official ./gradlew :neoforge:runData twice, then ./gradlew :migration-tools:generateReviewedContent and the applicable verification gates; repeat the complete generation sequence to prove zero byte delta. Only two added locale entries, their coverage and directly derived canonical counts/payload digests may change. Do not hand-edit generated counts/digests; if a listed file does not change under genuine generation, leave it unchanged. No generator algorithm, batch, model, PNG, recipe, asset provenance or other locale edit is authorized. This overrides the old turbine no-translation statement only for the named two-key feedback; D145 visuals and gameplay/payment/side/persistence contracts remain.

Existing turbine-exclusive tests/report may verify both component keys and actual monkeywrench/magnifier behavior within already-registered paths; no new test path/shared test rewrite. Preserve paid reversal, read-only magnifier behavior and permission/current-owner rejection. Automated locale/coverage/resource gates, full test/build, exact-head CI and Codex code/security review remain required. Manual client observation stays NOT_OBSERVED under the existing Owner waiver.

Shared-file serialization: only these two B03 keys and six bounded derived paths are claimed. B02 hand-forming and B04 Tachometer currently have no translation writes. If another owner acquires an overlapping text change, root must serialize combined-source integration and regenerate without overwriting either owner. No general translation ownership or other text scope is created.

B06 退回详情与保留证据见 [B06 认领退回记录](B06-WITHDRAWAL-2026-10-21.md)。

## B04 Tachometer source assembly and reset window — 2026-10-19

Same B04 owner GPTdot; internal functional stage only. Dependency PR473 is merged at `ce64899d639e3ce9c9efb614311ce81f45088844` (real axle measurement, reviewed head `645de5400a79baed536dfe628756a2fdd07f4ff1`). Proposed coordination branch `agent/dot/b04-tachometer-assembly-scope`; implementation branch `agent/dot/b04-tachometer-assembly`. This registration authorizes only the source assembly and fresh-stack reset of sensor31019 from supplied exact ingredients. It does not close its full survival acquisition chain or B04. Implementation starts after this registration is reviewed/merged and root explicitly hands off the shared provider-registration hunk; use a new independent worktree from the then-current main.

### Pinned behavior and dependency boundary

- Pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java:1998`: shaped rows `WGW`, `YXY`, `WPW`; W is four RedAlloy fine wires, G is one colorless glass block, Y is two full-size Brass gears, P is one TinAlloy double plate, X is one `IL.Tacho_Meter`; output is one `gt6modern:machine/sensor/31019`. `src/main/java/gregapi/block/multitileentity/MultiTileEntityRegistry.java:208` uses `CR.DEF_REV_NCC`, without MIR. All nine ingredients are consumed; the handheld Tachometer is an ingredient, not a wear-paying crafting tool. No small-gear, ingot, ordinary-wire, single-plate or cheaper substitute.
- Loader line1998 also registers one31019 → one default31019 with `CR.shapeless(..., CR.DEF_NCC, ...)`. `gregapi/util/CR.java:161–168,456` excludes KEEPNBT/DISMANTLE; `gregapi/recipes/AdvancedCraftingShapeless.java:81–96` copies input NBT only when KEEPNBT is set. `MultiTileEntityRegistry.java:221–235` creates the identity's default item, including any default item NBT, rather than carrying custom input state. Modern `SourceShapelessRecipe.assemble` already copies the fixed output; reuse it without serializer/runtime changes.
- `src/main/java/gregtech/items/MultiItemRandomTools.java:532,537` identifies registered `gt6modern:standalone_multi_item_random_tools_10004` and its separate `TXT/PCP/TdT` recipe (Brass small gear, two Brass plates, four Brass screws, redstone and screwdriver). That item's manufacturing and upstream alloy/part supply remain B02 dependencies; its current DEFERRED_RECIPE status is not remedied here. Supplied input10004 proves assembly only. Do not add its recipe or claim fresh-world/survival-chain closure.

### Exact write window

New files:
- `neoforge/src/main/java/org/gt6modern/neoforge/data/TachometerCraftingRecipeProvider.java`
- `neoforge/src/test/java/org/gt6modern/neoforge/data/TachometerCraftingRecipeProviderTest.java`
- `neoforge/src/main/java/org/gt6modern/neoforge/machine/B04TachometerAcquisitionGameTests.java`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/tachometer.json`
- `neoforge/src/generated/resources/data/gt6modern/recipe/b04/tachometer_reset.json`
- `docs/reports/B04-TACHOMETER-ASSEMBLY-RESET-STAGE-2026-10-19.md`

Existing shared production file:
- `neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java`: exactly one registration of the new provider using the existing server-data registration pattern. Root owns serialization against the active B03 turbine provider registration and all other owners. Obtain the exact current-file handoff before editing; preserve every existing/concurrent provider call. No import is needed for the same-package provider. Do not replace from a stale branch or register twice.

Root-serialized, stage-only EOF evidence:
- `docs/LEGACY_MAPPING.md`
- `docs/PARITY_MATRIX.md`

Use existing `gt6modern:source_crafting` / `gt6modern:source_shapeless` serializers and material-component ingredients (`wire_fine/red_alloy`, `gear_gt/brass`, `plate_double/tin_alloy`). The colorless glass binding is the pinned NeoForge21.1.230 item tag `c:glass_blocks/colorless`, whose built-in member is `minecraft:glass`; stained glass, glass panes and tinted glass are not substitutes. Preserve source provenance keys for `aRegistry.add` and `CR.shapeless` at Loader line1998. No new core, catalog, registration identity, translation, asset, ingredient serializer, material/tool runtime, sensor runtime, axle/energy provider or PR473 measurement-file change is authorized. If execution exposes a genuinely missing primitive outside this list, stop and register the narrow additional window first.

### Bounded acceptance

1. Provider/source assertions verify exact pinned identity, source symbols/line, three rows, count1, mirrored=false and all component/material bindings. Exactly two generated recipe outputs; no additional item recipe. Verify full Brass gear differs from small gear, and wrong materials/forms/missing ingredient/colorless-glass substitutes reject. Keep source-line parity in the provider test rather than adding another module or parser.
2. Use real RecipeManager and the existing D177 revision-bearing tool-table TAKE path with a Survival player. Consume the supplied nine exact inputs once and obtain one31019; debit one10004 rather than damage/return it. Repeated stale/empty TAKE, raw result click and rejected shift-click must not duplicate or pay. Preserve the existing shift-click rejection contract, not a new successful shift-crafting path. Do not seed the output sensor.
3. Reset a customized31019 through the actual recipe/menu. One input becomes one default same-identity output, with input custom name and persisted sensor/panel/history data not copied. Compare output to the identity's canonical default stack; do not claim all identity-default data is erased. Extra occupied recipe slots and wrong items reject; repeated TAKE cannot duplicate. Test relevant components actually supported by the existing stack/save path; no generic serialization edit.
4. Place the actually assembled item and, separately, reset output to verify the existing defaults/identity and one actual crank→axle→Tachometer→redstone/lamp consumer chain through real ticks and Post. Document supplied upstream material/10004 fixtures clearly. Reuse PR473's already verified measurement/lifecycle contracts; no new independent-server restart framework or reimplementation of those fixtures is required for this recipe-only stage.
5. Run official datagen twice after the shared-registration handoff: first pass adds exactly the two named JSONs and leaves all pre-existing generated bytes unchanged; second pass has zero changes. Run focused provider/native cases and relevant existing source-crafting/reset regressions with exact source binding. Freeze actual test names/count before root grants the exclusive JVM lane. Final-head official full test/build, latest-head independent Codex code/security review, resolved findings, conflict-free tree and repository merge gates remain required.

No manual client observation is claimed: retain NOT_OBSERVED under the Owner waiver. MP01 remains the separate later real-multiplayer task. Gearbox measurement remains a B03-provider dependency; Geiger31020 remains B08. Neither is part of this stage. This registration alone reports no product change or test PASS.

## B03 turbine-host structural coexistence decision window — 2026-10-19

Same B03 owner GPTdot; documentation-only extension to the active steam-turbine stage and AGENTS / CONVENTIONS §9.2. Coordination branch `agent/dot/b03-turbine-host-decision-scope` is stacked on corrected B04 scope PR476 head `d7d09006ef5248a5c6a0dc9addc9d760a9cbd71c`; merge PR476 first. This is only a document serialization dependency, not a dependency on implementing B04 assembly/reset.

- **Exact additional write:** `docs/DECISIONS.md`, one new append-only decision recording bounded coexistence of `neoforge/src/main/java/org/gt6modern/neoforge/machine/SteamTurbineBlock.java` and `neoforge/src/main/java/org/gt6modern/neoforge/machine/EnergyConverterBlock.java`. Verify an unused decision ID against then-current main immediately before writing; preserve all existing decisions/evidence. No other owner or transport-lane decision is changed.
- **Required rationale:** Explicitly acknowledge the duplicated public host/lifecycle structure under §9.2, rather than labeling it absent. Explain why the already ACTIVE, source-backed turbine stage retains a separate host while reusing existing base/interaction facilities: turbine-specific tool behavior, opacity/visual state and ticker behavior differ. This decision records bounded current necessity; it does not authorize new structural clones or waive testing.
- **Convergence condition:** When a future change must synchronously modify the shared public host lifecycle in both classes, open a joint exact write window to evaluate extracting a shared host skeleton with regressions for both hosts. Re-review the decision before introducing a third equivalent host. Keep present lifecycle/save/network/registration contracts explicit; do not perform an opportunistic broad refactor in this stage.
- **Acceptance and boundaries:** The new decision must accurately describe actual final code and link the two classes, the active turbine stage and §9.2. Existing turbine report may cite it under its already-registered report window. This extension authorizes no production/test/resource edits and introduces no gameplay difference. All active-stage source, focused/native/lifecycle, official generation/full build and latest-head review/security/CI gates remain intact. Scope registration itself reports no product or test PASS.

## B02 hand-forming audit compatibility extension — 2026-10-21

Same B02 owner GPTdot; minimal test-only extension of the registered hand-forming stage. Coordination branch `agent/dot/b02-hand-forming-audit-scope` starts from PR477 head `10815f062b4fb3352341f274df5bedf9aa7be70b`; merge PR477 first. This is documentation serialization only, not a B03 product dependency. Implementation waits for this registration's independent review, merge and root handoff.

- **Observed need:** PR474 head `65a2a7eda98e42afcfe89c76db20ace6861c4a92`, CI155 run `39649840408`, failed only `ToolsCraftBAuditTest.modernIdentitiesExistButCannotCarryLegacyCraftingResultSemantics` at line186. Its all-tools zero-runtime-recipe assertion conflicts with the already-registered single `b02/iron_file` recipe; this does not demonstrate implementation of the full legacy material-dynamic tool family.
- **Exact additional write:** `tools/migration/src/test/java/org/gt6modern/tools/migration/ToolsCraftBAuditTest.java`, only that compatibility test (including its method name). Permit exactly one complete fixed-JSON match for the Iron file: Iron material-component file head plus Wood stick, count1, complete fresh tool state with maximum durability25600, and pinned `Loader_Tools.java:347` FILE provenance. Reject extra/different file recipes and retain zero matching recipes for the other nine tools. Keep all ten historical audit keys `UNREVIEWED` and all other audit assertions unchanged; do not derive expected JSON from the production recipe under test.
- **Existing report only:** `docs/reports/B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md` may append the CI155 failure and subsequent exact-head repair/validation evidence under its existing scope. No new production, generated-resource, audit-ledger or shared-runtime write is authorized.
- **Acceptance:** Run the focused migration audit and the stage's required full test/build and exact-head CI; obtain new independent Codex review after implementation changes. Preserve all existing stage acceptance and merge gates. This registration changes documentation only and claims no repaired test PASS or package completion.

## B02 actual-supplier tool wear repair window — 2026-10-22

Same B02 owner GPTdot, necessary repair within PR474 hand-forming stage, not a new package. Coordination branch `agent/dot/b02-actual-supplier-wear-scope` starts from main `0919d00aa6e40896c22750f9b8c097484f2c57d9`. Root serializes the shared transaction path; implementation waits for this registration's independent review, merge and explicit handoff. No other active owner may concurrently edit that path.

- **Verified need/source:** PR474 security finding `discussion_r4341222815` exposes template-derived remainders despite selecting an actual supplier whose damage/energy differs. Pinned `3703e40308c8c030763fd6297dea8b210d2a77b1`, `src/main/java/gregapi/tileentity/tools/MultiTileEntityAdvancedCraftingTable.java:407–413,435–476`, selects excess-grid, consumption-storage, then last-grid, and computes the container from the actual consumed stack. A pristine file template must not repair a worn storage file. Existing source recipe/tool-state adapters already compute wear correctly for their supplied input.
- **Exact production window:** `neoforge/src/main/java/org/gt6modern/neoforge/machine/ToolCraftingTransaction.java`, only actual-supplier planning/effective-input/remainder flow and necessary private supplier eligibility helpers. Preserve source priority, selector/blueprint positioning, D177 recipe identity/revision/output checks, cursor capacity, existing fluid refill and adjacent remainder routing, snapshot validation and external commit behavior. No menu, packet, recipe adapter/serializer, provider, registration, generated data or core change.
- **Transaction constraints:** Plan on isolated snapshots using actual selected stack copies. Preserve the existing per-grid-slot supplier selection, immediate remainder routing and slot-release order, including legitimate reuse of an earlier slot's remainder by a later slot; do not mandate an all-inputs-first reservation algorithm. Multiple uses of one actual tool must accumulate wear rather than reuse pristine state, while each consumed ingredient quantity is paid exactly and retained templates are not cloned or consumed in place of their suppliers. Validate actual substitutions against the selected recipe and displayed output before commit, and derive each recipe-defined remainder from its actual supplying state rather than template state; preserve the recipe's ordinary-ingredient semantics without imposing a new remainder-evaluation algorithm. Preserve mutable wear/energy substitution where valid rather than forcing whole-component equality. An unusable candidate must not mask a later legal supplier for a required crafting-tool slot; do not globally prohibit broken tool-state items as ordinary recipe ingredients or impose tool wear on recipes that consume them. Rejected matching/output/capacity/stale requests leave owned and adjacent state unchanged. Retain existing external-handler simulation/commit guarantees; this repair does not claim a new general rollback mechanism.
- **Exact new test:** `neoforge/src/main/java/org/gt6modern/neoforge/gametest/B02ToolSupplyWearGameTests.java`. Use real RecipeManager `b02/iron_stick`, Survival menu and revision-bearing TAKE for the actual acquisition regression, never replace that main case with a substitute recipe or direct transaction bypass. First reproduce template0/storage5000 → erroneous400 on unchanged product; repaired crafts must produce5400 then5800, pay one ingot/output each, retain template and total tool count. Verify final-use file breaks into1–7 correct-material scrap, broken supplier skips to usable fallback or rejects atomically if none, and blocked/stale/exhausted cases preserve inventory. Additionally, in this same new native class, register: (1) two crafting-tool positions in one TAKE with only one usable physical supplier, verifying immediate remainder reuse, cumulative wear and exact material/output conservation; (2) worn and broken tool-state stacks as ordinary ingredients, verifying normal recipe consumption/remainder without crafting-tool wear or global broken-stack rejection; (3) differentiated-wear candidates asserting the exact existing priority: own excess-grid, other excess-grid in21–29 order, storage70–35, consumption20–0, then last-grid21–29, including unusable-candidate fallback. Use actual recipes where available. For cases(1–2), which have no identified current production recipe, narrowly isolated temporary SourceCraftingRecipe fixtures installed into the test RecipeManager are allowed only inside this native class and through real Survival/menu/revision-bearing TAKE; restore recipe-manager state afterwards, add no production/generated recipe, and do not represent these fixtures as survival acquisition. They test existing transaction guarantees, not new gameplay or an adapter API. Reuse existing adjacent item/fluid and D177 regressions unchanged. No edits to those existing suites are registered.
- **Existing evidence windows:** `docs/reports/B02-HAND-FORMING-SURVIVAL-STAGE-2026-10-19.md` may append diagnosis, fail-before/pass-after evidence and method-level reachability for the changed production class. `docs/LEGACY_MAPPING.md` and `docs/PARITY_MATRIX.md` permit only root-serialized EOF evidence for this actual-supplier repair, preserving all historical entries. No other ledger or decision scope is added.
- **Acceptance:** Focused reproduction and repaired native regressions, applicable existing transaction suites, full test/build and exact-final-head CI, then latest-head independent Codex code/security review with all findings resolved before merge. Old CI results remain attributed to their original head. This documentation registration claims no product fix, test PASS, broader B02 completion or real-multiplayer observation; MP01 remains separate.

## B03 Custom Gearbox complete stage window — 2026-10-22

Same B03 owner GPTdot; internal functional stage, not a new package. Scope-only registration on main `05e15fe904c08e5b628ef5da4026b014541e6d8a`. Implementation branch `agent/dot/b03-custom-gearboxes`; coordination branch `agent/dot/b03-custom-gearbox-scope`. Exactly118 unique paths including this CLAIMS file (117 product/test/resource/evidence paths). No implementation or JVM work in this PR; scope approval is not product start permission. #488 and #489 are merged; current B03 remains ACTIVE.

## 范围、来源及边界

13 Custom Gearbox：24779、24789、24799、24809、24819、24829、24839、24849、24859、24869、24879、24889、24899；13所需medium轴：24771、24781、24791、24801、24811、24821、24831、24841、24851、24861、24871、24881、24891。保全部旧registry身份与52轴现有算法。

pin3703e40308c8c030763fd6297dea8b210d2a77b1 `MultiTileEntityGearBox`全运行合同：6面gear+轴配置、互锁矩阵、signed换向、多源最低speed损失/冲突jam、轮转whole-packet分流与余量拒收、free轴直通、超速损gear、真实工具库存支付、cover/on-off、版本保存与物品装拆无复制、上一tick实际gearbox输出RU和rating=maxSpeed×16，13箱+13medium轴源装配配方，六面世界/物品呈现。

运行依赖已存在：native packet接口、ToolItemStateAdapter真实识别/付费，canonical工具`monkey_wrench`/`softhammer`/`saw`，以及真实BucketItem `lubricant_bucket`（normal/early）、`seed_oil_bucket`（early）与空桶余物。上游制造声明supplied-input boundary，不假称fresh-world。250mB容器及OP.bottle等其他源等价成员未在本阶段完整支持，写入报告而不宣称穷尽配方parity。既有extrusion/welder/mixer规则不重写；不等B02/B04整包关闭。

## 精确共享行为限额

- D186收敛：CoveredEnergyBlock新薄骨架仅cover交互/信号/neighbor刷新/移除bridge；EnergyConverterBlock、SteamTurbineBlock移入共同桥，保各自CODEC、默认state、typed owner/ticker、涡轮特有tool/unreadable veto。不改两既有BE算法/保存。
- **必要身份分支**：CoveredEnergyBlockEntity.coverMachineId() L165–179只认识BatteryBox/EnergyConverter/SteamTurbine，未加gearbox会返回null；saveAdditional L187 `envelope.putString(MACHINE_ID, coverMachineId())`不能写合法identity；readCovers L211–215显式拒绝null/mismatch。仅加CustomGearboxBlock identity分支，保存/加载带cover回归，不扩通用identity机制。此条取代早期“该文件完全不动”提议。
- Gt6Blocks仅13类派发；Gt6BlockEntities仅专用type及旧family-ID恢复工厂；Gt6MachineCapabilities仅native RU注册。
- Gt6DataGenerators仅一个recipe provider；MachineBlockAssetsProvider在catalog loop构造id/path后、AdvancedButton分支前增加CustomGearboxAssets三资源早分派并continue。无第二assets writer，无S4/S7/S9修改。
- Gt6Client仅中心BAKED_MODEL_INSTALLERS一项CustomGearboxModels与dedicated CUSTOM_GEARBOX现有SideAttachmentRenderer注册；wrapper自有quads着色，不增全局color listeners。完整保留B10在途client hooks。
- SensorTransportMeasurements仅gearbox TACHOMETER叶子；原axle provider/自然Post/forwarding不动。
- StarterTranslations仅gearbox反馈/tooltip keys；lang与localization QA为真实派生，不能改计数冒绿。
- 2026-10-22 ownership纠正：B10协调provider/provenance窄hunk，不能单独授权Test或Gt6Client。Test由root/B04具名登记新增13箱断言（保留现Locker/Button/USB等全部断言），Gt6Client两个hook由B00/root精确裁决，保留383/451/454等在途成果。39 JSON明确=13×3（blockstate/block model/item model）；6源资源=4PNG+2mcmeta。其他B10族不动；visual-families-manifest仅正式派生，root串行整合，无截图/derive脚本改动。B10已在6333884708确认三路径阶段停写交接；root/B04已认可Test13-ID新增断言和client两hook用于登记。实施仍等完整scope审查合入、同步与协调方实际唯一writer释放。
- 13既有loot JSON与StarterSelfDropLootProvider **不占用**：保持self-drop，通过CustomGearboxBlock.getDrops装饰正常loot的gear/axis组件，setPlacedBy恢复；onRemove不重复掉gear。无法做到时先申请具体扩窗。

## 不占用

EnergyConverterBlockEntity、SteamTurbineBlockEntity、CatalogAxleRuntime、MachineBlock通用dispatch、Gt6Items、Gt6Fluids、Gt6RecipeSerializers、工具通用adapter、B04通用流体/采样框架、B10其他素材/模型、QA运行脚本。发现必要缺口先报告具体调用证据并登记，不自行扩写。

## 精确允许路径草案

下面列表是窄允许范围，不要求制造不必要diff；没有glob。源码新文件可按实现删减，但不得用此授权替换别的路径。

### 新增生产/测试
```text
core/src/main/java/org/gt6modern/core/machine/CustomGearboxDefinition.java
core/src/test/java/org/gt6modern/core/machine/CustomGearboxDefinitionTest.java
core/src/main/java/org/gt6modern/core/machine/CustomGearboxState.java
core/src/test/java/org/gt6modern/core/machine/CustomGearboxStateTest.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/CoveredEnergyBlock.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/CustomGearboxBlock.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/CustomGearboxBlockEntity.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/CustomGearboxInteractions.java
neoforge/src/main/java/org/gt6modern/neoforge/data/B03CustomGearboxRecipeProvider.java
neoforge/src/main/java/org/gt6modern/neoforge/data/CustomGearboxAssets.java
neoforge/src/main/java/org/gt6modern/neoforge/client/CustomGearboxModels.java
neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03CustomGearboxGameTests.java
neoforge/src/main/java/org/gt6modern/neoforge/gametest/B03CustomGearboxLifecycleGameTests.java
neoforge/src/test/java/org/gt6modern/neoforge/machine/CoveredEnergyBlockTest.java
neoforge/src/test/java/org/gt6modern/neoforge/machine/CustomGearboxBlockEntityTest.java
neoforge/src/test/java/org/gt6modern/neoforge/machine/CustomGearboxInteractionsTest.java
neoforge/src/test/java/org/gt6modern/neoforge/machine/CustomGearboxSourceParityTest.java
neoforge/src/test/java/org/gt6modern/neoforge/data/B03CustomGearboxRecipeProviderTest.java
neoforge/src/test/java/org/gt6modern/neoforge/data/CustomGearboxAssetsTest.java
neoforge/src/test/java/org/gt6modern/neoforge/data/CustomGearboxTranslationsTest.java
neoforge/src/test/java/org/gt6modern/neoforge/client/CustomGearboxModelsTest.java
neoforge/src/test/java/org/gt6modern/neoforge/client/CustomGearboxClientRegistrationTest.java
neoforge/src/test/java/org/gt6modern/neoforge/registration/CustomGearboxRegistrationTest.java
```

### 具名共享Java
```text
neoforge/src/main/java/org/gt6modern/neoforge/machine/EnergyConverterBlock.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/SteamTurbineBlock.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/CoveredEnergyBlockEntity.java
neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6Blocks.java
neoforge/src/main/java/org/gt6modern/neoforge/registration/Gt6BlockEntities.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/Gt6MachineCapabilities.java
neoforge/src/main/java/org/gt6modern/neoforge/data/Gt6DataGenerators.java
neoforge/src/main/java/org/gt6modern/neoforge/data/MachineBlockAssetsProvider.java
neoforge/src/main/java/org/gt6modern/neoforge/data/StarterTranslations.java
neoforge/src/main/java/org/gt6modern/neoforge/client/Gt6Client.java
neoforge/src/main/java/org/gt6modern/neoforge/machine/SensorTransportMeasurements.java
neoforge/src/test/java/org/gt6modern/neoforge/data/MachineBlockAssetsProviderTest.java
neoforge/src/test/java/org/gt6modern/neoforge/machine/B04SensorTransportMeasurementsTest.java
```

### 协调/证据/必要派生文档
```text
docs/COORDINATION/CLAIMS.md
docs/DECISIONS.md
docs/LEGACY_MAPPING.md
docs/PARITY_MATRIX.md
docs/topics/ASSET_PROVENANCE.md
docs/reports/screenshots/visual-families-manifest.json
docs/reports/B03-CUSTOM-GEARBOX-STAGE-2026-10-21.md
```

### 6个固定来源资源：4 PNG +2 mcmeta
```text
neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/gearbox_axle.png
neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/gear.png
neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/gear_clockwise.png
neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/gear_clockwise.png.mcmeta
neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/gear_counterclockwise.png
neoforge/src/main/resources/assets/gt6modern/textures/block/machine/gearbox/gear_counterclockwise.png.mcmeta
```

### 固定生成输出：39模型相关+26配方+4本地化派生
```text
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24779.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24779.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24779.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24789.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24789.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24789.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24799.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24799.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24799.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24809.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24809.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24809.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24819.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24819.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24819.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24829.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24829.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24829.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24839.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24839.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24839.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24849.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24849.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24849.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24859.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24859.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24859.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24869.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24869.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24869.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24879.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24879.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24879.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24889.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24889.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24889.json
neoforge/src/generated/resources/assets/gt6modern/blockstates/machine/gear_box/24899.json
neoforge/src/generated/resources/assets/gt6modern/models/block/machine/gear_box/24899.json
neoforge/src/generated/resources/assets/gt6modern/models/item/machine/gear_box/24899.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24779.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24789.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24799.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24809.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24819.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24829.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24839.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24849.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24859.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24869.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24879.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24889.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/custom_gearbox_24899.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24771.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24781.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24791.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24801.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24811.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24821.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24831.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24841.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24851.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24861.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24871.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24881.json
neoforge/src/generated/resources/data/gt6modern/recipe/b03/medium_axle_24891.json
neoforge/src/generated/resources/assets/gt6modern/lang/en_us.json
neoforge/src/generated/resources/assets/gt6modern/lang/zh_cn.json
neoforge/src/generated/resources/assets/gt6modern/lang/coverage/zh_cn.json
migration/generated/localization-qa.json
```

## 测试与发布门

core穷举256配置/所有面与正负符号、jam/loss/余量/模拟无副作用/拒收/三出口/超速10tick边界；13身份/速度/源配方独立断言。native实际工具支付、库存事务/权限、bucket填充/TAKE/空桶返还、曲柄或电机→轴→gearbox→实际pump和Tachometer→lamp、附件与六面红石、保存/破坏/reload、独立进程A/B恢复且无瞬态能量重放；仅13真箱旧shell ID恢复与unreadable保护；52轴身份不迁移。

联合host必须运行现有EnergyConverterGameTests/Stopped、EnergyEndpointCoverGameTests/World/Removal/Controller、EnergyEndpointPersistence以及B03SteamTurbineGameTests/Lifecycle；不是给这些既有测试文件扩大写权限。单位回归B00EnergyEndpointRestorationTest、EnergyEndpointPersistenceTest、SteamTurbineRegistrationTest、SteamTurbineBlockEntityTest与原Tachometer套件。若有真实因骨架变更须修的断言，先具名说明登记，不先放行目录。

新helper/model/registration测试证明唯一writer、13命中/邻居不命中、中心client注册可达、真实六面layer/材质/gear+轴/正反动画资源打包、item组件显示与运行model data一致；不得用测试fixture当制造完成。生产>=200行/10public逐方法可达报告；D186骨架收敛审查；无结构clone新增；类规模规则不变。

全部本stage适用native/生命周期、官方test/build、双datagen零diff、视觉族derive --check及最终head独立Codex审查/CI通过，按依赖合入main后才称阶段交付。手动客户端NOT_OBSERVED保原豁免，MP01独立，不伪造PASS。Issue350、B03整包继续按未完成项保留，不以此stage替代全部生存/其余动力完成。

## 2026-10-22 identity/依赖复核
同源52轴实际双现代identity（48 machine/gear_box +4 machine/transport，与52 transport/rotational_axle）已核，须独立跟踪兼容决策；本窗口保留其所有注册/资产/存档身份，不默选canonical，不删/重定向。13真箱ID不相交，未证有必须先治理52轴的注册/调用前置。#489已合0919d00，全部B10 PR不自动成为功能前置；仅具体共享hunk协调、组合验收与唯一writer仍是开工门。详见Issue350评论6333582594、6333778190、6333884708。

## Binding shared-file handoff and preservation

B10 owner huangsijun17 explicitly agreed in https://github.com/gt6-modern/gt6-modern/issues/350#issuecomment-6333884708 that GPTdot is the single composed-candidate writer for the three increments below and B10 will not write these three paths during this stage. Preserve all11 in-flight B10 PRs and their independent branches; this does not take them over. Coordinator/root separately approved the13-ID provider-test assertions and two client hooks for this registration. Actual write-slot release remains pending scope review/merge and coordinator handoff.

- MachineBlockAssetsProvider.java: only add the13-ID early-dispatch plus continue inside run(), after id/path construction and before AdvancedButtonRuntime.handles. No loop restructuring or adjacent USB/HDD, tree-hole, chest/locker dispatch edits. Predicate must select exactly the13 IDs listed above, count==13 asserted; never family==GEAR_BOX. Preserve this s9Model line byte-for-byte: `if (entry.family() == MachineFamily.GEAR_BOX) return new S9Model(s9PlainCubeJson("gearbox/gearbox"), false);`.
- ASSET_PROVENANCE.md: append exactly six source files,4PNG+2mcmeta, preserving all B10 entries.
- visual-families-manifest.json: official `node qa/derive-visual-families.js` derived changes only, never manual edits.
- MachineBlockAssetsProviderTest.java: append assertions only for these13 true-box IDs/count and their dispatch; preserve all existing B04/B10 assertions individually. Existing separate CustomGearboxAssetsTest may verify the predicate rejects non-target entries.
- Gt6Client.java: only CustomGearboxModels::install in BAKED_MODEL_INSTALLERS and dedicated CUSTOM_GEARBOX registration with existing SideAttachmentRenderer::new, with required import; no color handlers/listener reorder. B00 current row released historical product exclusivity. #383 has explicit five-boiler tint grant6114899976; #451 has in-flight named color window. #454 lists Gt6Client with+0/-0, NOT a current content diff; preserve its future CrossingModels installer proposal when composing, without falsely claiming current conflicting content. Their own scope/review corrections remain separate.

39 writable model-related JSONs =13*(blockstate+block model+item model).48 nonwood machine/gear_box axle shells'144 JSONs and four machine/transport wooden axle shells'12 JSONs are preservation-only, not claimed writes; their git diff must remain empty. Preserve all52 transport-axis identities, algorithms and assets.52 duplicate modern identities remain tracked only in Issue350; no canonical choice, retirement, redirection or migration. Generic GEAR_BOX native packet exposure, creative duplicate items and AssetCoverageLockTest two-map obligations are known static facts, not new implementation scope. AssetCoverageLockTest remains run-only.

Required delivery evidence: the156 historical shell JSONs unchanged; official datagen twice with second round changed=0; officially derived manifest-only delta; all pre-existing provider assertions retained with only13-ID additions. Full test/build, declared native lifecycle/source/runtime tests, D186 dual-host regressions and latest-head independent review remain required. Neither52 identity governance nor merger of every B10 PR is an unsupported prerequisite for this13-box stage. Issue350 and whole B03 stay open.

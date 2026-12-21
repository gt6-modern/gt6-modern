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

## Owner resumption and bounded B01 dependency window — 2026-10-27

Owner explicitly resumed B00/B01 work on 2026-10-27. Fresh inspection of main `067ef1ce002ca9c2f76047ee2c33009bcbf1c37f` confirms B00 remains COMPLETE_ON_MAIN and B01 is the highest unfinished package. This supersedes the 2026-10-25 pause only for B01 and the exact B02 manufacturing dependency below. B03/B04 and all unrelated B02 work remain paused; other owners and merged work are preserved. No package is completed by this registration.

Current B01/B02 rows were PARTIAL with released owners; no competing implementation claim was found. Open PR #510 belongs to the B10 registration-resolution gate and its registration/assets paths are excluded here. The old #501 proposal is refreshed on current main, not treated as an active old reservation. GPTdot owns the bounded stage and serial shared-file integration. Product writes start only after this scope PR is independently reviewed, merged, and synchronized. Until then the ACTIVE rows describe the pending reviewed window, not implementation evidence.

## Historical Owner pause and claim release — 2026-10-25

Owner explicitly requested submission/preservation of work already in hand, then stopping this work for a higher-priority task. **GPTdot is not claiming or implementing B00–B04 until the user explicitly resumes it.** B01–B04 are PARTIAL and their current GPTdot implementation/shared-entry reservations are released. Historical owners, scope entries, merged PRs and acceptance evidence below are retained as history, not continuing write permission. B00 remains COMPLETE_ON_MAIN; this pause neither reopens its completed delivery nor grants new B00 work. Existing aggregate-ledger history is preserved without an active B00–B04 implementation reservation.

The advanced-manufacturing scope draft prepared on branch `agent/dot/b02-advanced-manufacturing-scope` was not merged or activated, and no product code was written. It is preserved only as paused handoff material, not a live claim. Do not start that proposed stage, tests, new review cycles or automatic follow-on work under the earlier instruction. Other owners/packages and their valid reservations are unchanged. Resumption requires explicit user direction and a fresh ownership/dependency check; no package-completion claim is added.

## Current delivery board

2026-10-18 当前更新：Owner 将 B01 收口、B02 与 B03 完整实施交由 GPTdot；各自首阶段精确窗口见末尾登记。B04/B10 原 owner 保留，B08 及其他包状态不变。全部真实多人验收独立归 MP01；历史段落中的旧 ACTIVE 数量、释放状态和多人门按其原时点保留，不覆盖当前看板。代码/资产实施须等本次认领 PR 审查合入并同步后开始；本次未实施任何产品功能。

以下状态是此次发布的起点，**没有替任何 AI 预占实现任务，也没有把已有实现清零**。B00 首先核对恢复；B10 可并行领取限定范围。其余按前置解锁，不能把历史 TESTED 或合并过 PR 当成整包已完成。

| ID / 交付包 | 状态 | Owner | 分支 / base SHA | 当前允许写入范围与共享入口占用 | 解锁条件 / 交付证据 | 更新（UTC+8） |
| --- | --- | --- | --- | --- | --- | --- |
| B00 恢复主线和统一基础契约 | COMPLETE_ON_MAIN | GPTdot（基础合同已交付；聚合账本暂管，未向 B11 交接） | main `3bb4bb706fc386e58a0a7a0d12c6a465a6d0076c`；#433 merge `f89bcf46e06aa3e1300b9411a45926d50d49975a`；#434 merge `3bb4bb706fc386e58a0a7a0d12c6a465a6d0076c` | 本阶段实现窗口收口，释放产品共享入口，不继续占用历史实现路径；后续实现另登记精确范围。聚合账本仍由 B00 恢复 owner 暂管，显式交接前不转给 B11。历史窗口保留为来源记录，不再构成当前独占。#387/#389 自动化与纯维护提案保持各自状态和领域归属，不接管其他包玩法。 | #370/#374 恢复七检查点、#424 目录合同及 #430/#433 仓库合同均已审查合入；#404/#396/#423 已解决。885/805 有效 native 输入等价完整实跑各 1439/1439 PASS，官方逐 ID 记录完全相等；#325 已据此结案。#433 精确 head `776f3cfbaa3cb4f9083a3d0679d467a6ee3c0f6e` 的 CI run `38977826378` 成功，原始 XML 4936 tests、0 failure/error/skip。test/build、双轮生成零变化及后续纯 LF/文档差分适用性见 [最终报告](../reports/B00-FINAL-ACCEPTANCE-2026-10-16.md)。不同 head 结果分别署名，不称同树全链重跑；B12 cold 外部前提失败独立保留。B11/B13 其他前置未齐，不解锁。#421 最终归属评论在本状态提交合入后收口。 | 2026-10-17 09:46 |
| B01 世界资源与勘探开采 | COMPLETE_ON_MAIN | GPTdot（结项 #521 已合；窗口释放） | #521 merge `373fa36ee3b3fba504c885e54261ad8c1b124866` | 正式 B01 范围已结项；本次产品及两文件收尾窗口释放，不占用 #520 共享入口。 | 独立复审 clean；Owner 接受开发云环境检查代替 Actions。冻结提交 d48bb03f 的 5,164 Java 测试及104审计断言通过，与该 merge 全文件树相同；回执 comment6486970679，详细归属见文末。保留原始 observer 失败和 #519 长 native 豁免；不宣称完整自供工业链，不解锁 B11。 | 2026-10-29 |
| B02 基础工业与工具制造 | ACTIVE | GPTdot（独立证据报告支线；Lead 工作台名称/颜色按 Owner 指示延期） | 范围 `agent/dot/b02-closure-evidence-scope-20261029` / main `55dd9b9c5b180c2fb388ab649018060594182dc3`；未来报告 `agent/dot/b02-closure-evidence-20261029`  后续范围 `agent/dot/b02-oven-publication-fixture-scope-20261221`，拟实施 `agent/dot/b02-oven-publication-fixture-20261221`。| 仅登记文末单文件证据报告窗口；独立范围审查、合入并同步 main 后才写报告。无产品/共享入口占用，不修改其他 owner。#537 呈现 DEFERRED / NOT COMPLETE，不阻塞并行 B03/B04。；[Juicer 液面显示窗口](windows/B02.md#b02-juicer-32722-液面显示2026-12-15) 仅覆盖专用客户端模型和回归；认领审查合入前不写产品。 [装罐机真实重启验证窗口](windows/B02.md#b02-装罐机真实重启验证--2026-12-16) 仅登记下方单文件原生验收，独立审核合入前不改测试。 [LV 装罐机装配窗口](windows/B02.md#b02-lv-装罐机-20161-装配--2026-12-16) 仅登记具名 20161 的源版付费装配及验证。 [青铜线材轧机窗口](windows/B02.md#b02-青铜线材轧机-20151-装配-2026-12-16) 仅登记具名 20151 的源版装配及验证。 [青铜压机窗口](windows/B02.md#b02-青铜压机-20231-装配-2026-12-16) 仅涉及 20231 的装配及验收。 [基础电路压制与焊接窗口](windows/B02.md#b02-基础电路-30301-压制与焊接-2026-12-16) 仅补具名的铜板、基础板及其焊接。 [基础电路上游零件窗口](windows/B02.md#b02-基础电路上游-30001-与-30101-2026-12-16) 仅补具名的铜布线和基础零件。 [不锈钢浸浴机窗口](windows/B02.md#b02-不锈钢浸浴机-22002-装配-2026-12-16) 仅登记 22002 装配及原生验收。 [实产熔融锡窗口](windows/B02.md#b02-坩埚实产锡至浸浴机-2026-12-16) 仅登记一个现有物理链原生验收文件。 [切割微型红石合金晶片窗口](windows/B02.md#b02-切割微型红石合金晶片至基础零件-2026-12-16) 仅登记一个现有切割及压制链原生验收文件。 [不锈钢双壳至浸浴机窗口](windows/B02.md#b02-不锈钢双壳至浸浴机-2026-12-16) 仅登记一个现有外壳、机器壳与浸浴机装配原生验收文件。 [不锈钢机械外壳缺失修复窗口](windows/B02.md#b02-不锈钢机械外壳手工配方-2026-12-16) 仅补本档源版手工配方及验证。 [小外壳工作台诊断窗口](windows/B02.md#b02-不锈钢小外壳工作台基线诊断-2026-12-16) 仅登记一个精确原生复核文件。 [动态工作台配方加载顺序修复](windows/B02.md#b02-动态工作台配方加载顺序-2026-12-16) 仅修复已实证的同一动态条目启动缺失。 #755 的配方代际验收见同节补充范围。 [铜锡合金至浇铸验收](windows/B02.md#b02-铜锡合金至浇铸验收-2026-12-16) 仅登记独立原生验收文件。 [现行主线整包证据核对](windows/B02.md#b02-现行主线整包证据核对-2026-12-16) 仅登记已有报告的补记。 [钨族坩埚 1024 装配窗口](windows/B02.md#b02-钨族坩埚-1024-装配2026-12-18)。 [青铜轧机 20111 装配窗口](windows/B02.md#b02-青铜轧机-20111-装配2026-12-18)。 [一级激光雕刻机 20321 装配窗口](windows/B02.md#b02-一级激光雕刻机-20321-装配2026-12-18)。 [二级电路 30302 最短生存链](windows/B02.md#b02-二级电路-30302-最短生存链2026-12-18)。 [钨族坩埚碳化钨热验收](windows/B02.md#b02-钨族坩埚碳化钨合金实证2026-12-18)。 [二级激光雕刻机与铝外壳](windows/B02.md#b02-二级激光雕刻机-20322-与铝外壳装配2026-12-18)。 [碳化钨锭钨模浇铸](windows/B02.md#b02-碳化钨锭钨模浇铸实证2026-12-18)。；[干净检出掉落表打包门窗口](windows/B02.md#b02-干净检出掉落表打包门修复2026-12-21)仅改共享 Gradle 验证任务的来源目录判断。；[钢炉收料测试就绪窗口](windows/B02.md#b02-钢炉收料测试就绪2026-12-21)仅改钢炉 GameTest 的首个真实服务器 tick 等待。；[高级制造测试场地隔离](windows/B02.md#b02-高级制造测试场地隔离2026-12-21)仅改具名测试和专用测试模板。  新增待审：[钢炉配方发布与砧测试隔离](windows/B02.md#b02-钢炉配方发布-与砧测试隔离2026-12-21)，只登记共享测试夹具。| #535 最终 head `efd960dcf0a847753479660220f6c2e4b89efba5` 已合为 `6664d6f659dc0086c2bd7e4caad4b835af859178`；最终5194测试、5 native（含两次真实区块磁盘重载）通过，中文装罐机界面/交互已观察，限该场景；[最终回执](https://github.com/gt6-modern/gt6-modern/pull/535#issuecomment-6493796487)。此前门禁阻塞/未观察记录保留为历史；B02未结项，证据映射待核对。 | 2026-12-21 |
| B03 完整动力与储能 | ACTIVE | GPTdot（砖制固体燃烧箱1199范围待审；产品待范围合入）；#569 手摇曲柄原生测试修复同 owner 窄窗口 | 范围 `agent/dot/b03-brick-burning-box-scope` / main `9d510b0cef7adfc0461447ffec627ac64b835def`；拟产品 `agent/dot/b03-brick-burning-box-1199` | 仅文末1199精确产品路径及共享窄窗口；范围独立审核合入并同步前不写产品。保留 #520、#561、B04 与延期 Lead。；2026-11-04 #569 三份测试源码窗口见文末，不占1199或B04产品路径 | #563 HOT运行时及 #572 八配方获取均已合并；#572 产品 `dd96d415e` 的5393 Java测试、3定向 native 与双生成见阶段报告；不是 B03 全包完成。 | 2026-11-03 |
| B04 储存运输与自动控制 | ACTIVE | GPTdot（TPSmeter 单测试范围登记；原 owner 内容保留）：GPTdot（流体 GameTest owner 身份与共享池测试范围登记；原 owner 内容保留）：GPTdot（Pump/Vent 目录管测试契约范围登记；原 owner 内容保留）：GPTdot（酸液泄漏范围登记，待普通审查合入；以下为历史：等离子体泄漏九路径范围待审；产品待合入交接；历史 owner：GPTdot（过热起火/熔毁范围待审；产品待独立范围合入和交接）） | 范围 `agent/dot/b04-tps-acquisition-scope-20261104` / main `b4d8939949298476f9b9610e3dfd9091416a0d61`；以下按原时点保留：范围 `agent/dot/b04-fluid-gametest-scope-20261104` / main `81335769f19f94429b50c52dea7c3cd5a3f0ebb2`；以下为历史：范围 `agent/dot/b04-cover-contract-scope-20261104` / main `5decd0c5f9ef196a45566d679d891228f6cf5e21`；以下为历史：当前提案 `agent/dot/b04-plasma-leak-scope-20261030` / main `427b2e22e32ed5e7945a63f7d5cb6513390ed278`；#562 过热已合 `701f9b61b654fe1d449956c9fc673c1bbbdbc7dc`。以下旧分支仅历史：当前提案 `agent/dot/b04-overtemperature-scope-20261029` / main `085378e41fca7baef3298bc8d30dcc591c89a363`；#558 普通移除回收已合；以下仅历史： 当前提案 `agent/dot/b04-removal-recovery-scope-20261029` / main `cf64fbde15a56668c7977deefe60fd8bfa784fb9`；#554 气体泄漏已合 `6784ef3d7fa4e2808b9dbf0db450e9325d2aca49`；以下仅历史： 当前提案 `agent/dot/b04-gas-leak-scope-20261029` / main `be69732c81e213b8da2bb1590573573bb745fd43`；历史接触阶段：当前提案 `agent/dot/b04-pipe-contact-scope-20261029` / main `55dd9b9c5b180c2fb388ab649018060594182dc3`；以下旧阶段仅作历史： 当前阶段 `agent/dot/b04-sensor-assembly-scope` / main `3e12d38fccd9a75b1f08f811471e9b6593a9a52e`；以下保留既有阶段历史： 当前阶段 `agent/dot/b04-tachometer-assembly` / `1a32d05f7a7d61be0261c059f194e5235c41abc6`；历史阶段 `agent/dot/b04-tachometer-axle` / `2786350f1cbbbbf9d77d585ee947f5c945e14184`；历史 `agent/dot/b04-storage-transport-control` / `f350810fb5e8cd76b29b367fb8a3028514764fe1` | 当前允许写入范围与共享入口占用已迁出：[看板行单元格原文](windows/B04-board-cell.md)；阶段窗口与精确路径见 [windows/B04.md](windows/B04.md) | 2026-11-04（前次 2026-11-04（前次 2026-10-30）） |
| B05 化学和流体加工 | GATED | — | — | 尚未认领 | B02/B03/B04 所需加工、能源和物品/流体端点验收 | 2026-10-03 |
| B06 树木农业食物与蜂类 | GATED | — | — | 尚未认领；2026-10-21 认领已退回（见下）。原认领范围：`Loader_Recipes_Food.java` 静态配方切片迁入既有生成通道 | 前置不满足，见「B06 认领退回记录」。开工前提：本机 `neoforge` 编译链可用（`:neoforge:createMinecraftArtifacts` 需可通过），否则该包任何阶段无法验收；另需 B02/B04 加工接口证据 | 2026-10-21 |
| B07 多方块工业 | GATED | — | — | 尚未认领；拥有公共形成/part API | B02/B03/B04 接口及所需 B05 共享化学 map | 2026-10-03 |
| B08 核反应堆 | GATED | — | — | 尚未认领；核心/棒/中子/热/冷却/蒸汽同包 | B03/B04 热与流体端点；仅复用 B07 适用结构，不借通用壳宣告实现 | 2026-10-03 |
| B09 实体战利品与地牢 | GATED | — | — | 尚未认领；保留 #360 新成果 | B01/B02 世界获取和交互接口；具体房间按所用 B03/B04/B07 机器解锁 | 2026-10-03 |
| B10 公共材质呈现与文本 | ACTIVE | huangsijun17 (dsh-captain) | `agent/captain/b10-asset-naming` / `8ee71ec23a19d7d2668d702bf823a1ae2e50884f` | 当前允许写入范围与共享入口占用已迁出：[看板行单元格原文](windows/B10-board-cell.md)；阶段窗口与精确路径见 [windows/B10.md](windows/B10.md) | 全面呈现待 B00 注册/资源合同稳定；#368 随本包闭合，不另开任务；先提交本认领并同步 main 再写代码 | 2026-10-03 |
| B11 本体集成和 Phase 12 完成 | GATED | — | — | 尚未认领；聚合账本在显式交接前由 B00 暂管；真实多人验收独立归 MP01 | B00–B10 全部 COMPLETE_ON_MAIN；同一候选适用集成验收，不以 MP01 完成为前置 | 2026-10-18 |
| B12 可选模组兼容 | GATED | — | — | 尚未认领；只做明确选定的外部兼容 | B11 完成并确认本次兼容集合；不是本体必做分母 | 2026-10-03 |
| B13 1.0 发布加固 | GATED | — | — | 尚未认领 | B11 完成；若发布含 B12，所选兼容同时通过；最终发布消费适用 MP01 证据，非多人加固可先开展 | 2026-10-18 |
| MP01 独立多人验收 | GATED | — | — | 全项目真实多客户端 smoke、并发、断线/重连与 soak；范围及完成标准见[计划 MP01](../PLANS/PROJECT-DELIVERY-2026-10-03.md#mp01)；尚无执行认领 | 相关功能的集成候选、服务器/至少两真实网络客户端及用例矩阵须先明确；不等待 B04/B11 整包关闭，也不阻塞其实施交付。结果独立供最终整体验收/发布使用；NOT_RUN | 2026-10-18 |

## 历史迁移与证据

- [旧 CLAIMS 全文](archive/CLAIMS-before-2026-10-03.md)保留全部历史认领、负责人、分支、PR 和原始测试记录；不可从其中领任务。
- [核对报告](../reports/PROJECT-REBASELINE-2026-10-03.md)逐行映射 190 条历史认领、40 个旧包及核对时 39 个开放 Issue。历史完成记录继承为证据，不自动成为 Bxx 完成声明。
- E02 的 dsh-captain / wb-captain、E06/F06 的 wb-captain 等均为旧记录中的身份；本次没有替这些负责人接受新包，也没有取消其真实在途工作。实际承接者须核对当前分支/PR，并在对应行记录迁入依据。
- 本次只发布计划和看板；B00 的恢复与 B10 的修复尚未由本次提交实施。运行验证由领取者对实际代码候选执行。
- **阶段窗口已拆分（2026-12-16）**：原 CLAIMS.md 的阶段窗口与精确路径清单已迁至 [windows/](windows/)（按包 B00、B01、B02、B03、B04、MP01 与 misc 分文件）。本文件只保留认领规则、当前 14 行看板（各行链接到对应窗口文件）与本节；看板单元格不再内联路径清单（见 AGENTS.md 与 docs/WORKFLOW/CONVENTIONS.md 第 6 节）。

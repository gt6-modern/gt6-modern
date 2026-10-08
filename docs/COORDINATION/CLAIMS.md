# 多 Agent 当前交付看板（CLAIMS）

生效：2026-10-03（UTC+8），Owner 已批准任务重划并直接发布仓库。当前固定 **B00–B13 共 14 行**，其中 12 个本体包、1 个可选兼容包、1 个发布包。

范围、依赖与完成标准以 [正式交付计划](../PLANS/PROJECT-DELIVERY-2026-10-03.md) 为准；完整现状与旧包/Issue 对应见 [重基线核对报告](../reports/PROJECT-REBASELINE-2026-10-03.md)。本表是唯一实时认领处，禁止在旧计划、历史报告、Issue 下另建平行任务队列。

## 认领规则

1. 先同步 main，读 AGENTS、正式计划及本表。只领取 OPEN 的既有行；GATED 转 OPEN 必须填写所需接口的已合并证据。
2. 查同域旧负责人、分支及 PR 是否仍在写入。真实在途工作保留原 owner 并迁入所属 Bxx；已过时的 ACTIVE/DONE/READY 不直接继承为当前状态。新 owner 不得覆盖有效在途认领。
3. 在同一行填写 owner、分支/base SHA、实际写入范围、依赖/验收证据和更新时间，改 ACTIVE；先提交认领并同步 main，再实现。竞争时保留先成功的有效认领。
4. 最多 3 个 ACTIVE 实现包，每包一个 owner。历史在途迁入后若超额，先收敛已有工作，再增加新实现。协作者/测试/审查/Issue 不新增任务行，也不绕过共享文件占用。
5. 代码按包开分支和 PR，允许可审查的完整功能阶段；仍须独立审查。DELIVERED_PR 只表示候选待审，阶段合并不等于整包完成。达到整包 DoD 且当前 main 证据有效，才标 COMPLETE_ON_MAIN。
6. 公共注册入口同一时段只设一个写入者，在“写入范围”栏登记；聚合账本由 B00 恢复 owner 暂管，显式交接后由 B11 集成者维护。

状态定义：OPEN 可领；ACTIVE 实现中；PARTIAL 部分交付且暂停实现；DELIVERED_PR 待独立审查/合并；GATED 缺前置；BLOCKED 有明确阻塞；COMPLETE_ON_MAIN 完整交付且当前主线验收成立。继续写入的 PARTIAL/DELIVERED_PR 必须转 ACTIVE。

## Current delivery board

以下状态是此次发布的起点，**没有替任何 AI 预占实现任务，也没有把已有实现清零**。B00 首先核对恢复；B10 可并行领取限定范围。其余按前置解锁，不能把历史 TESTED 或合并过 PR 当成整包已完成。

| ID / 交付包 | 状态 | Owner | 分支 / base SHA | 当前允许写入范围与共享入口占用 | 解锁条件 / 交付证据 | 更新（UTC+8） |
| --- | --- | --- | --- | --- | --- | --- |
| B00 恢复主线和统一基础契约 | DELIVERED_PR | dot（统筹/审核/验证）；Viito CodeBuddy-CN/deepseek-v4.1-flash（实现） | `agent/dot/b00-native-acceptance-repairs` / `a10db9a1a6631e8dd5db6f2b25f128f4961536fd` | 已合并 #370 的 B00 后续修复：DungeonGT 确定性规划、单 chunk 放置及书架槽适配；彩色整块分派/资产、barrel nozzle 接口、fixture 隔离及配方候选类顺序；#374 首轮审查修复彩色掉落绕过爆炸条件、三个专用金属 drum 缺失 nozzle 宿主；保留 G08 和已合并 B10/#371 | [原 PR #370](https://github.com/gt6-modern/gt6-modern/pull/370) 已由外部合并，所合入 head 为 `7ca8613`，不含本轮修复；[后续草稿 PR #374](https://github.com/gt6-modern/gt6-modern/pull/374)。原修复候选的 flat A/B 各 511 例、507 通过，仅 4 项环境前置条件红；seed `602214076000` 的对应 4 项正常地形/跨进程重启门及 dungeon 原生回归通过；原候选 test/build 3,024 Java、53 Python 通过，47,288 生成文件零变化。审查前 `1e55d3b` 组合树 datagen/test/build 通过，合计 3,025 Java 测试，53 Python 复验通过；第二次 datagen 写入/移除均为 0，两轮校验的 47,288 生成文件均字节不变；详见 [当前 parity](../PARITY_MATRIX.md#b00-normal-world-repair-follow-up-open-2026-10-05)，不得将原候选的原生证据视为本组合树重跑。首轮两项 P2 修复后的 focused 16/16 通过；当前 flat A/B 各 515 例、511 通过，仅原四项环境前置条件红，四个新增原生回归双通过，逐 ID 比较通过；当前 test/build 合计 3,036 Java、53 Python 通过，datagen 写入/移除 0、47,288 文件字节不变；新 head 独立复审待完成；1005 留 B04/B03，1025 仅控制 cover，DungeonGT 完整语义留 B09；本轮未合并、未解锁 | 2026-10-05 23:09 |
| B01 世界资源与勘探开采 | ACTIVE | dot（统筹/审核/验证）；Viito CodeBuddy-CN/deepseek-v4.1-flash（实现，用户已确认源码范围） | `agent/dot/b01-world-resources` / `a9b76f06c4c65514d0f40bf0b8df0b5356628ff6` | 完整 B01：core/worldgen、neoforge/worldgen 及自有 block/item/loot、基岩钻专用运行与探矿、对应测试/自有资源/报告；先复核 #372。不写 B10 的 MachineBlockAssetsProvider、公共呈现/纹理批次；不改 B07 公共形成/part API、不重新纳入已搁置 #364。协调后的 B01 独占窄写入窗口：Gt6DataGenerators.java 仅增加本包端点配方/标签 provider；新增本包 reviewed universal Welder-wall batch，并由既有生成器更新 GeneratedReviewedUniversalRecipes.java、reviewed-content-manifest.json、reviewed-universal-provenance.json 及对应派生输出，差异只解释 B01 配方。B00 临时整合 owner dot 已交接本窗口；不改生成器算法或全局完成状态。另登记 Prospector 专属视觉窄窗口：StarterItemModelProvider.java 仅替换本包探矿器重复占位模型写入及其 models/item/prospector.json、专属派生纹理；不改其他物品模型。另登记 fluid spring 专属视觉窄窗口：StarterBlockStateProvider.java 仅更新本包泉模型/状态生成，及自有 spring block/BE 的持久化流体派生视觉状态、对应生成资源与测试；不写 Gt6Fluids 或公共流体呈现。另登记 B00 交接的窄提供方窗口：CatalogMaterialBindings.java 仅补旧版五种普通 gem 的 canonical vanilla provider 及 focused 测试，移除本包局部重复表，不扩词汇；本包 Welder-wall 的 progression-report.json 与 ProgressionReachabilityCheckerTest/ReviewedContentGeneratorTest 仅同步新配方条目、计数和真实阻塞 verdict，保留其他 verdict/B11 完成状态。另登记 canonical diamond provider 集成的独立期望窄窗口：tools/migration/src/test/java/org/gt6modern/tools/migration/CompressorCutterSourceParityTest.java 仅补 diamond/gem → minecraft:diamond 的 Cutter 独立 parity fixture，保留全部来源、数量、流体、余料与产出断言；不改生产配方或其他包语义。Gt6Blocks/Gt6Items/Gt6Client 仍不占用；保留其他包成果 | 按[正式计划 §1.2](../PLANS/PROJECT-DELIVERY-2026-10-03.md#1-新-ai-如何领取)“前置接口的已合并证据具备后…转为 OPEN”：本行门为“B00 相关注册/资源/保存合同合入”。[#370](https://github.com/gt6-modern/gt6-modern/pull/370) 已合入 `d1a95971e7949f4f7eadfbd0d0f33b267ea041b6`，[#374](https://github.com/gt6-modern/gt6-modern/pull/374) 已合入 `c5942174a1145165dff71917b7725e0562f1b51a`；main `de827c2d` 相对已审 head `82b8165e` 仅 form 词汇 Javadoc 差异。注册/资源/保存恢复及 #374 的 3,036 Java、53 Python、双轮 515 例（仅 4 个 flat 环境前置红）、47,288 生成文件零变化为接口证据；seed `602214076000` 正常地形/重启结果只继承相关源码未变的原候选证据，非当前组合树重跑。仅解锁 B01，不声明 B00 COMPLETE_ON_MAIN、不解锁其他包；B01 整包仍须当前候选验收。旧 #199/#200/#201/#264/#326/#327 均已合并；同域留存分支无后续实现，当前开放 #375/#378/#379 全归 B10；本行于 `a9b76f06` 独立解锁后认领，当前仅 B10 与 B01 ACTIVE（2/3）；完整范围按计划 §5 验收，阶段 PR 不等于整包完成 | 2026-10-08 05:29 |
| B02 基础工业与工具制造 | GATED | — | — | 尚未认领；流体端口归 B04、动力曲柄归 B03 | B00 基础与资源/零件 ID、B03 供能接口证据；不要求 B03 整包先完成 | 2026-10-03 |
| B03 完整动力与储能 | GATED | — | — | 尚未认领；已交付端点的恢复先归 B00 | B00 基础、B02 零件和 B04 流体端口合同；不等待对方整包关闭 | 2026-10-03 |
| B04 储存运输与自动控制 | GATED | — | — | 尚未认领 | B00 基础及与 B03 共用的能量/流体端口合同 | 2026-10-03 |
| B05 化学和流体加工 | GATED | — | — | 尚未认领 | B02/B03/B04 所需加工、能源和物品/流体端点验收 | 2026-10-03 |
| B06 树木农业食物与蜂类 | GATED | — | — | 尚未认领 | B00 相关合同；加工阶段需 B02/B04 接口 | 2026-10-03 |
| B07 多方块工业 | GATED | — | — | 尚未认领；拥有公共形成/part API | B02/B03/B04 接口及所需 B05 共享化学 map | 2026-10-03 |
| B08 核反应堆 | GATED | — | — | 尚未认领；核心/棒/中子/热/冷却/蒸汽同包 | B03/B04 热与流体端点；仅复用 B07 适用结构，不借通用壳宣告实现 | 2026-10-03 |
| B09 实体战利品与地牢 | GATED | — | — | 尚未认领；保留 #360 新成果 | B01/B02 世界获取和交互接口；具体房间按所用 B03/B04/B07 机器解锁 | 2026-10-03 |
| B10 公共材质呈现与文本 | ACTIVE | huangsijun17 (dsh-captain) | `agent/captain/b10-asset-naming` / `8ee71ec23a19d7d2668d702bf823a1ae2e50884f` | B00 前限定范围：#367 资源 ID 修复（`neoforge/src/main/resources/assets/gt6modern/textures/block/machine/placeables/plateGem/{top,sides}.png` → `plate_gem`；引用点 `MachineBlockAssetsProvider.java`、生成物 `neoforge/src/generated/resources/assets/gt6modern/models/block/machine/placeable/32086.json`；`ASSET_PROVENANCE.md` 登记旧→新映射）+ #369 文档落点（`AGENTS.md` Asset rules + 3 处短注释：`MachineBlockAssetsProvider` 路径表、`CatalogFormVocabulary` 别名表、`MaterialFormKeys.formItemId`）。不触碰 Gt6Blocks/Gt6Items/Gt6Client/公共生成器等 B00 独占共享入口 | 全面呈现待 B00 注册/资源合同稳定；#368 随本包闭合，不另开任务；先提交本认领并同步 main 再写代码 | 2026-10-03 |
| B11 本体集成和 Phase 12 完成 | GATED | — | — | 尚未认领；聚合账本在显式交接前由 B00 暂管 | B00–B10 全部 COMPLETE_ON_MAIN；同一候选整体验收 | 2026-10-03 |
| B12 可选模组兼容 | GATED | — | — | 尚未认领；只做明确选定的外部兼容 | B11 完成并确认本次兼容集合；不是本体必做分母 | 2026-10-03 |
| B13 1.0 发布加固 | GATED | — | — | 尚未认领 | B11 完成；若发布含 B12，所选兼容同时通过 | 2026-10-03 |

## 历史迁移与证据

- [旧 CLAIMS 全文](archive/CLAIMS-before-2026-10-03.md)保留全部历史认领、负责人、分支、PR 和原始测试记录；不可从其中领任务。
- [核对报告](../reports/PROJECT-REBASELINE-2026-10-03.md)逐行映射 190 条历史认领、40 个旧包及核对时 39 个开放 Issue。历史完成记录继承为证据，不自动成为 Bxx 完成声明。
- E02 的 dsh-captain / wb-captain、E06/F06 的 wb-captain 等均为旧记录中的身份；本次没有替这些负责人接受新包，也没有取消其真实在途工作。实际承接者须核对当前分支/PR，并在对应行记录迁入依据。
- 本次只发布计划和看板；B00 的恢复与 B10 的修复尚未由本次提交实施。运行验证由领取者对实际代码候选执行。
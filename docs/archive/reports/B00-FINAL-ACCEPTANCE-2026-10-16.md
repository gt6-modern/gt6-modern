# B00 当前主线验收证据收口 — 2026-10-16 / 2026-10-17状态更新

## Task
B00 — 恢复主线和统一基础契约。本报告初版已由 #434 独立审查并合入；下列运行证据保持原始提交归属。当前交付及完成状态依据见文末2026-10-17更新。原始补轮证据固定于 main `805cf6ea5fc151641da3469c62f6193b2c43868c`，tree `0c09dc9c82fca2539f529ab46f279deaf0180bbe`。

## Changed
本轮只整理已有原始运行和官方比较结果，不改变产品、测试或验收流程。#325 的当前候选完整汇总及稳定性补证已具备；#423 仓库行尾缺陷已由 #433 修复合入；#421 最终账本评论待本次状态文档合入后更新。

## Legacy references
固定 `legacy-reference`：`3703e40308c8c030763fd6297dea8b210d2a77b1`。本次未修改、规范化或重新运行 legacy 源。

## Behavior preserved
### 当前候选完整运行与逐 ID 比较
- 首轮 `885571c98ab0961802ca894276cd37785929a47a`：默认 profile 实际 1439/1439 PASS，原始回执 SHA-256 `81b9940be07f8b6346fadb364e8d00935fd8efb951e2cf0fac5361c55dfa7d68`。
- 补轮 main805：实际 `:neoforge:runGameTest --rerun`，1439/1439 PASS。原生 XML、discovered.tsv、COMPLETE、完整汇总与成功退出一致。源快照、raw/canonical index 前后不变；服务器和 Gradle 自然退出，无资源 INVALID。
- 未修改的 `qa/gametest_gate.py` 执行 validate_run、validate_summary、require_complete_actual、compare_summaries。比较 `ok=true`，1439 条 ID/required/状态/失败信息记录完全相等；unexpected_failures、changed_failures、required_changes、fixed_failures、missing_failed_ids、missing_baseline_ids、added_passing 全为空。
- 两轮 discovered.tsv SHA-256 均为 `3af28816532d315b7a4c94611179747ac127c887f2c29cfe4ddba7d46c711d7a`。标准 summary 是按原始回执和报告事后重建，不冒称原 runner 即时输出。

### 不同提交的证据适用性
885→805 共49路径：39份动画元数据仅CRLF→LF且JSON值相同；6份文档；.gitattributes、CI工作流、属性回归脚本、neoforge/build.gradle 已审UI清单任务。其余路径、模式、生产代码、测试夹具、注册/profile划分、报告器及固定legacy输入保持一致；重建完整tree与官方Git tree相符。

这支持经核对的有效 native 输入等价双次实跑；不称同head双轮或全树字节相同。属性/源相关JUnit由独立hosted CI证明，不由native比较替代。

### 四个原失败与跨 profile 边界
809→885 原1439集合中的四个失败，对应夹具风险与修复前后原始比较仍保留：
1. `b04drain_known_water_lava_full_only_and_bronze_short_preserves_source`：B04 Drain夹具空间/清理互扰。
2. `b04drain_surface_waters_partial16000_never_remove_original_blocks`：同类Drain夹具干扰。
3. `endergarbagedumplifecycle`：共享垃圾池item-ID过滤夹具干扰。
4. `lusensorsaveandcompactroundtrip`：发现全局Post跨例重采样风险，改用自然Post后两轮完整运行通过；未证明该风险是失败当次的唯一因果。

这四项均在885和805完整运行中通过。809→885仅四个测试文件变化，无生产代码变化。历史12–13/14红数不作为当前结果或允许失败额度。历史逐项分类、断言及复现记录参见 [#325原分类](https://github.com/gt6-modern/gt6-modern/issues/325#issuecomment-5892436510)，当前四项归因见 [本轮前置核对](https://github.com/gt6-modern/gt6-modern/issues/325#issuecomment-6220243499)。

ordinary profile 9项通过、跨真实JVM重启证据沿用各自明确署名的既有记录。独立B12 cold实际失败仍保留：42种注册GAS最低280 K，无被实际宿主接受的<260 K真实provider。该外部兼容前提未伪造、未跳过改成PASS。

## Intentional differences
无新增行为差异。人工candidate gate为现有仓库选择：保留完整实际ID、XML、COMPLETE、汇总、退出状态及逐ID/断言比较，避免把昂贵全服运行自动扩成每次提交硬门。[qa/README](https://github.com/gt6-modern/gt6-modern/blob/805cf6ea5fc151641da3469c62f6193b2c43868c/qa/README.md) 与 [既有决策说明](https://github.com/gt6-modern/gt6-modern/issues/325#issuecomment-6202497845) 为依据。#387/#389的JSON/nightly提案仍开放；人工补轮并不交付其两个nightly观察。

## Validation
上述运行和官方比较已完成，独立复核结论CLEAR。本报告编写未再启动测试。

可追溯文件及SHA-256（原始文件已保留，摘要不是公开下载链接）：
- `B00-STABILITY-CAPTURE-2026-10-16.md`：`ce297990989ec6d4675176824a9af35c3afacbc9b791d3d09c962fefe6347871`
- `stability-comparison.json`：`33b035a59690cbc26717993572acf76244e9f9cc67260d229e14aec66cef2ae2`
- `exact-transition.json`：`b2fec7625d7380be3a7fc0a5e9ef91f7c21b36839a7fcca37596c4288a766a09`
- main805原始receipt：`c89a8c1442c0ed97327172e0d02dfb6fd9347339ba0dea5dc81aba35573e9538`
- main805原始results.xml：`040b1e843fb887eb086324ea9331915c81bcc61cdf8ce04aa1fe8184f6ff4597`
- 885重建summary：`b43587b705ef2c79dbb7f3830f845f7d2f8c87043e47dc77b71c48ddb1f17cc4`
- 805重建summary：`ca4b50b86833f6d062175b31e1191e98033124d8873de7814008a0d414c28241`
- 官方gate脚本：`2f916a14213674b016e613ad0d9d7e3c72ae02d678525a1399d623e209eb40e3`

其他已交付证据保留准确提交归属：#424 的4403 Java属于afd99800；#429所载4936 Java、双轮datagen零变化、114 targeted native和21重启阶段属于809；ordinary9属于885。#430最终443616c的[hosted CI](https://github.com/gt6-modern/gt6-modern/actions/runs/38938910635)有936 suites/4528 tests、0 failures/errors/skips，原始XML artifact12062814256，ZIP SHA-256 `fab3403129e61ecd732cab77cbebb951c700b7b4dac325b4219a7a4552ac1c7f`。这些结果保持原head署名；对main805的适用性如下，不能改写为main805全部重跑。

### test / build / datagen 对 main805 的完整适用性映射
1. **809完整build与JUnit**：integrated-java-budget-v2 manifest的final_head明确为809。有效build回执 SHA-256 `316e89c08f737bd1df01209f4f937bb04e6ed08aea161717c8daf080a9ef5316`，exit0、invalid_reasons=[]，四模块test真实执行；2153 core +352 migration +3 localization +2428 neoforge =4936 fresh、0 reused。此前被资源门终止的s6（exit143）保留INVALID，不计成功；使用其后有效s6-retry。
2. **809两轮正式生成**：两次`:neoforge:runData`均exit0、generated_resource_delta={}。回执分别为 `d6c59561dea426454e660cc062b1542b74e392c46c619c669dd3410570e014ee` 和 `88a0b6405ed5ee469b88b89748779b380f178dd2b4206cdbd46334d9b5f2f7cb`。809→885仅上述四个GameTest夹具；885→805的49路径没有生成器、生成配置或生成产物变化，39份换行修复为main/resources导入元数据而非生成输出。因此双轮生成零变化证据仍适用于805的生成合同，不需为文档/换行变更重新造双轮。
3. **夹具更新后的完整build**：[#429最终CI](https://github.com/gt6-modern/gt6-modern/actions/runs/38936738801)在head `6f1a28d1f24fcd360d0d80ab6b728668a17b6dd1` completed/success，涵盖885夹具和后续严格UI清单修正。GitHub精确compare 6f1→805仅45路径：39份mcmeta、3份文档、.gitattributes、CI及属性脚本；Java、JUnit测试、生成器及build逻辑无变化。这是805代码/build输入的直接已执行证据，不借用430较小集合冒充组合build。
4. **新增属性/checkout差异**：#430 head443616c的独立hosted CI与原始4528项零skip XML负责该变化；其分支尚无完整B04组合，所以计数不与809的4936混并或替换。39份mcmeta只移除CR，JSON值不变；PNG不变。新增artifact步骤只保留现成XML，不改变验收逻辑。
5. **最终组合实际native**：805的本次1439全量运行和885逐ID等价比较，补充最终组合的真实启动/注册/资源读取/夹具执行证据。

据此，计划§5要求的本包test/build、适用GameTest和生成检查已有可映射证据；没有发现需额外全套JVM/生成重跑的具体缺口。原始回执提取与精确差异清单保存在 `test-build-datagen-mapping.json`。

### B00 DoD逐项结论
- **恢复既有交付/目录/能源/覆板/双模型及提供方合同**：沿用已合入#370/#374的七检查点恢复与独立审查；[恢复报告](https://github.com/gt6-modern/gt6-modern/blob/805cf6ea5fc151641da3469c62f6193b2c43868c/docs/reports/B00-FOUNDATION-RESTORATION-2026-10-03.md)的候选状态文字是历史，不作为当前状态。#424继续补齐目录材料/能量参数，#404已解决；当前完整build/native与上述差异映射保留其验收适用性。未发现新的B00产品合同缺口。
- **生成器与产物一致**：上述两轮零变化和不变输入/产物映射满足。
- **可靠测试基线/已知红逐ID追踪/可执行候选门**：#325本轮补证满足；专用ordinary/restart和B12外部失败有独立归属，不要求硬塞默认flat lane。
- **仓库契约**：#396已交付；#423的Gt6Loot.java单文件LF修复已由#433审查合入，具体合并与CI证据见文末。
- **独立审查、合入与状态发布**：本最终报告已由#434审查合入；本次更新CLAIMS完成行，#421最终归属评论在该状态提交合入后收尾。无需等待#389提案实现、纯维护重构或其他领域整包完成，亦不因此提前解锁B11/B13。

## Documentation updated
初版仅发布本报告；本次同步既有CLAIMS的B00完成行，不改其他包。LEGACY_MAPPING、DECISIONS、PARITY_MATRIX及原始运行证据均不变。

## Risks / TODO
- #325：当前完整运行/有效输入稳定性缺口已补齐，已按[结案证据](https://github.com/gt6-modern/gt6-modern/issues/325#issuecomment-6228113211)关闭。不能宣称永无flaky。
- #423：原Gt6Client已由#429修复；main805全仓55,485个明确LF blob只读检查仍发现Gt6Loot.java的47个CRLF。这是修复前快照；该唯一余项现已随#433合入并关闭，见[补证](https://github.com/gt6-modern/gt6-modern/issues/423#issuecomment-6228112664)。固定legacy原始blob不归一化。
- #389保持OPEN提案，不自行标implemented或not_planned。
- #421需更新最终归属/证据账本，明确#396/#404已解决、维护提案不自动纳入DoD、跨包问题保留领域责任；聚合账本尚未向B11移交。
- B00本包DoD已闭合，本次仅更新B00状态；其他包并未因此完成，B11/B13不解锁。

## Next task
本状态文档经独立审查合入后，发布#421最终归属账本评论并收口其承接问题。test/build/datagen映射已完成，不新增验证流程或自动开始下一包。


## 2026-10-17 已合入交付与最终主线适用性

- #432协调登记已合入 `39ed14769e187879c93b121e8034d63e36806be7`。
- [#433](https://github.com/gt6-modern/gt6-modern/pull/433)最新审查head `776f3cfbaa3cb4f9083a3d0679d467a6ee3c0f6e`，合并为 `f89bcf46e06aa3e1300b9411a45926d50d49975a`。Gt6Loot.java仅47处CRLF→LF，blob `d207ae08059e222ba81082ea1a29027d3387fc97` → `b170362584c4816d48beb333390a2bb16c6daf9e`，2051→2004字节；无B09逻辑改动。autocrlf=false/true/input的独立实际checkout字节一致且diff干净。
- #433的[官方CI run38977826378](https://github.com/gt6-modern/gt6-modern/actions/runs/38977826378)在上述精确head成功。原始JUnit XML artifact `12080088858`，ZIP SHA-256 `adbc8f372486c793f23fa8c265800089d8f2dc3b6abfc999c8184d924b24a774`：1017 suites、4936 tests（core2153、neoforge2428、migration352、localization3），failure/error/skip均0。这是修复分支的实际执行，不是把809历史结果重新署名。
- [#434](https://github.com/gt6-modern/gt6-modern/pull/434)的报告head `21ecbf9e6aaa6d7a2a9e1bbf7df3e7d4a995116e`已审查，合并为当前基线 `3bb4bb706fc386e58a0a7a0d12c6a465a6d0076c`。
- 精确compare 805→3bb仅三个路径：CLAIMS、本文及Gt6Loot.java。唯一Java变化是上述纯换行；生成器、生成产物、注册/profile、测试夹具、依赖和构建逻辑均不变。因此前述native等价双轮及datagen适用性保留；修复head CI提供最新完整build/JUnit实跑，报告合并只追加文档。当前状态候选也仅修改CLAIMS与本文，不更改任何执行输入。
- 恢复七检查点、目录/词汇/提供方/配方转换、生成合同、可靠测试基线与仓库checkout合同已具备适用当前组合的独立审查和执行证据，B00本包完成。#421仅待本状态提交合入后的归属评论；#387/#389及纯维护建议保持开放/原领域，不是遗漏的B00必做实现。聚合账本继续由B00暂管，释放的是实现入口，未向B11交接。B11须B00–B10全部完成，B13须其完整前置满足，均不在本次解锁。

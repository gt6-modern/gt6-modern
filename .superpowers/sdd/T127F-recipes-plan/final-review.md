# T127F 最终代码审查（宽范围，覆盖 05c8e2c..394fa61 全部 12 提交）

审查者：最终代码审查者（跨批一致性 / deferred Minor 甄别 / 收口文档诚实性 / 遗漏面 / 仓库卫生）。
输入：`docs/PLANS/T127F-recipes-plan.md`、SDD 账本 `progress.md`、`final-review-package.txt`（9,340 行全量 diff，已通读）、仓库实况核对（git status、.gitignore、legacy-inventory 计数、progression-report 数值、batch-001 kind 字段）。
任务级审查（task-N-review.md）已核实的单批细节不重复；本审查只做跨批与收口层判定。

---

## 1. 总体结论

**T127F 可以宣告完成，停在 T127G 之前。无 Critical、无阻塞性 Important。**

依据：

1. **六批全部兑现且证据闭环**（对照计划任务清单逐条，见 §4）：批 A 值模型（D077）→ 批 B 提取器（D078）→ 批 C 矿石仲裁+4 条 Crusher（D079）→ 批 D 化学流体+23 条（D080）→ 批 D2 目录扩展+12 条 generalized（D081/D082）→ 批 E 零迁移穷尽仲裁+vanilla 清单（D083/D084）→ 批 F 校验器+D085/D086 收口。计划 6 项任务全部有对应提交、决策记录与测试锁定。
2. **核心数字独立复核一致**：40 条运行时配方（4+23+12+1，`progression-report.json` 实测 40/4 可达/36 不可达/4 死端/0 环）；1,709 仲裁 = 296+415+998（各账本测试锁定 summary==entries 且我重算了 007/008/009 每桶加和）；vanilla 82/38/91+336 有 `VanillaRecipeChangesGeneratorTest` 锁定；705 dynamic = 71+194+440。
3. **跨批接口无漂移、无意外死代码**：批 A 的 `ProcessingRecipe.generalized`/`RecipeItemInput`/`EnergyRequirement` 零速率/`RecipeEnergyBinding` 在批 D2（Autoclave 12 条）、批 F（checker 政策）与 neoforge codec 中使用口径一致；`EnergyRequirement`/`KineticPowerRequirement` 放开 0 值后，双速率一致性由构造器校验强制（`energyRateMustMatchLegacyKineticAlias`）。EUt=0 旁路（D081）在 `RecipeEnergyBinding.isEnergyTypeAccepted` 中只在 rate==0 时绕过家族 join，正速率仍严格拒绝（Autoclave TU-only 反例测试锁定），批 F reachability 将其显式记为 out-of-scope——自洽。
4. **诚实性总体良好**：三处任务级审查 Important（Pyrotheum 29 行、chance 五组勘误+MT.NO 大小写、D083 理由勘误+CokeOven 39 行救援、1,711→1,709）均以 correction 注记写回决策/账本并被测试锁定；批 E 的零迁移有穷尽扫描与独立复审背书，不是偷懒。发现的两处收口文档小瑕疵见 §3 Minor-1/Minor-2。

T127G 前置：无硬阻塞（与 HANDOFF 判断一致）。§5 列出一个可一次分派的收口修复包（均为 Minor，建议但不阻塞）。

---

## 2. 跨批一致性核查明细（审查重点 1）

| 核查项 | 结论 |
|---|---|
| 批 A 值模型 ↔ 批 C/D2 生成代码 | 一致。`ReviewedContentGenerator` 三种 batch kind（processing/fluid-processing/generalized-recipes）的校验规则（provenance 强制、chance 万分比、gt6modern 流体 id、首输入必须 consumed）与 core 构造器校验同构；生成 Java 与手写测试锁同一组值。 |
| EUt=0 旁路（D081 revisit 条件） | 自洽。旁路仅限 rate==0；D2 遗留的「全局策略 revisit」本质是问「未来非零 EUt 的蒸汽载能配方怎么办」，属规则 DSL/机器能量批议题，见 §6 甄别。 |
| generalized 路径 ↔ 批 E/F 消费 | 一致。checker 对 count-0 模板输入「不要求」与 `RecipeIndex` 匹配「要求在场但不消耗」是两个不同问题域的两种显式策略，均在报告 assumptions 中声明，非漂移。 |
| neoforge codec 双形状 | 一致且向后兼容：四条 crusher JSON 保持 byte-identical 旧形状（`usesGeneralizedShape` 判定）；`energy_type` 缺省回落 KINETIC_PUSH 并强制 rate 等式。已知限制：codec 不表达 `specialValue`/`flags`（generalized `toCore` 硬编码 0/LEGACY_DEFAULTS），当前 40 条配方无一使用，见 Minor-6。 |
| 提取器 ↔ 仲裁脚本 ↔ 账本测试 | 闭环：脚本读 recipe-catalog.json，账本计数被 `OreProcessing/ChemFluids/DeformationVanillaResolutionLedgerTest` 锁死且守卫 `migratable-not-yet-selected == 0`；批次 B 修复（无花括号循环/非 RM receiver）有专门测试。发现一处批间潜在陷阱（checker 对 `kind:"materials"` 内容批会抛异常），见 Minor-3。 |

## 3. 发现分级

### Critical
无。

### Important
无（以下两项曾为候选，核定后降级：仓库卫生项修复成本极低且不影响已交付内容 → 归入收口修复包；compat DROP_PENDING 在 D078 已有实质记录 → Minor）。

### Minor

1. **收口报告 §2 表格 009 行的 per-file 分解不实**（`docs/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md`）：表 cell 写「Other 416+165、Extruder 175、Furnace 7、Vanilla 71+27」，但该 cell 自身加和仅 861 ≠ 998；实测 legacy-inventory：Other 581（=416+165 ✓）、Extruder 175、Furnace 7、**Vanilla 235**（不是 71+27=98）。总数列 998 与各桶计数正确且有测试锁定，仅此分解 cell 误导。修法：改为「Other 581、Extruder 175、Furnace 7、Vanilla 235」。
2. **提交文档引用未入库文件**：`docs/T127F_RECIPES_REPORT`、`HANDOFF.md` 引用 `docs/PLANS/T127F-recipes-plan.md` 与 `.superpowers/sdd/T127F-recipes-plan/progress.md`，但两目录均未跟踪（`git status`：`?? docs/PLANS/`、`?? .superpowers/`）。追溯链在仓库内断裂。修法见 §5。
3. **`ProgressionReachabilityChecker.load` 的 kind 陷阱**：内容批若声明 `"kind":"materials"`（`ReviewedContentGenerator` 已支持该 kind）且无配方数组，checker 会抛 "declares kind materials but carries no recipes"。当前 batch-001 无 kind 字段所以不触发，但这是生成器与 checker 之间的接口漂移。修法：`case "materials"` 与 `kind == null` 同样 continue。
4. **compat 域 DROP_PENDING 未按计划原文「记 DECISIONS」成条**：计划全局约束要求 compat（~1,500+）整块 DROP_PENDING 并记 DECISIONS。实质已覆盖（D078 排除 gregtech/compat 并在 summary 计数 `skippedCompatCalls`），但没有一条决策显式给出 compat 域的 DROP_PENDING 定性与规模。建议在 T127G 前或随首个材料批补一段（LEGACY_MAPPING 一行即可），避免 Phase 13 前无人认领。
5. **`LegacyRecipeCatalogGenerator.receiverOf` 死方法**（批 B 遗留，本审查在 diff 中确认仍在）：一行删除。
6. **codec 不表达 `specialValue`/`flags`**：generalized JSON 形状硬编码 `0`/`LEGACY_DEFAULTS`；若未来某配方真的带 specialValue 或非默认 flags，`usesGeneralizedShape` 会选中 generalized 形状但 `toCore` 丢数据（round-trip 静默失真）。当前零影响；应在规则 DSL/特殊值地图（Crucible K/Fusion LU）批实现字段时一并补 codec，此处只需在 D077 或 D082 补一句已知限制注记（可选）。
7. **生成器 `System.lineSeparator()` 跨 OS**（批 F 遗留，确认存在于三个生成器）：tracked 生成文件以 Windows CRLF 入库，Linux CI 上 verify 任务将判 stale。修复需重生成大文件（recipe-catalog.json 189k 行），churn 大；若团队保持 Windows-only 可延后，但**任何启用非 Windows CI 之前必须修**。
8. **收口报告 §6 批 B「报告自审一处引用不实」等任务报告层瑕疵**：均已被后续 correction 注记取代，不需要改历史报告。

## 4. 遗漏面核查（对照计划任务清单逐条）

| 计划承诺 | 兑现 | 备注 |
|---|---|---|
| T1 值模型：多物品输入（0 数量模板）/流体/chance/`specialValue`/泛化能量/三标志 | ✅ | `specialValue`/`flags` 在 codec 侧暂不可表达（Minor-6），模型侧完整且有测试。 |
| T2 提取器：静态解析、unresolved 计数、两次运行零 diff | ✅ | `verifyRecipeCatalog` 接入 check；IL/ST 无仲裁表为 D078 记录的故意保守。 |
| T3 矿石批：完整链 reviewed→datagen 端到端 | ✅ | 4 条 Crusher + 007 账本 296 条；「完整链」的其余部分被独立核实为全部阻塞（dynamic/目录缺口），仲裁穷尽即兑现。 |
| T4 化学流体：chance+流体实战、`MT.X.liquid` 映射 | ✅ | 批 D 审查硬性要求（非 100% chance + generalized 混合行）移交批 D2 并兑现（12 条 Autoclave）。 |
| T4b 目录扩展+解锁重跑 | ✅ | D081 四形态+七材料+182 物品；007/008 重跑并测试锁定新计数。 |
| T5 形变+vanilla：CR 清单单列 DECISIONS；规则化不硬展开 | ✅ | D083（零迁移穷尽证据）+ D084（82/38/91 清单）。Prefix×Material 规则化 = D086 规则 DSL 批，明确延后并记决策。 |
| T6 校验器+Food/Potions 裁剪+三文档收口+R1 延后决策 | ✅ | checker+tracked report 接入 check；D085/D086；PARITY_MATRIX/LEGACY_MAPPING/DECISIONS 均更新（本 diff 内逐行核对）。 |
| 全局约束「每批 ≤ ~300 条」 | ⚠️ 形式偏差 | 008 账本 415 条、009 账本 998 条超 300，但约束针对「审核批」（迁移配方行），实际迁移批（002:4、003:23、004:12）远小于 300；仲裁账本是穷尽清单不是审核批。可接受，无需行动。 |
| 全局约束「compat 整块 DROP_PENDING 记 DECISIONS」 | ⚠️ 部分 | 见 Minor-4。 |
| 「本计划完成后停在 T127G 之前」 | ✅ | HEAD 394fa61，无越界实现。 |

## 5. 需要的修复（可一次分派的收口包，全部 Minor，不阻塞宣告）

一个提交可完成（约半小时）：

1. `git add docs/PLANS/T127F-recipes-plan.md .superpowers/sdd/T127F-recipes-plan/progress.md`（或在 HANDOFF 中把后者改为会话本地说明）；`.gitignore` 追加 `.tmp/`（与 `.superpowers/` 若不入库则一并忽略）。
2. `docs/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md` §2 表 009 行分解改为 Other 581 / Extruder 175 / Furnace 7 / Vanilla 235。
3. `ProgressionReachabilityChecker.load`：`"materials"` kind 的内容批与无 kind 同样跳过（顺带跑 `generateProgressionReport` 确认零 diff）。
4. 删除 `LegacyRecipeCatalogGenerator.receiverOf`。
5.（可选，也可随 T127G）LEGACY_MAPPING 补一行 gregtech/compat 域 `DROP_PENDING`（引用 D078 与 `skippedCompatCalls` 计数）。

不建议在本收口做：lineSeparator 统一（Minor-7，等 CI 决策）、codec specialValue/flags（Minor-6，等规则 DSL 批）、其余 §6 全部条目。

## 6. deferred Minor 甄别表（承重→收口前修 / 可带入后续批）

判定标准：「承重」= 不修会误导 T127G 或破坏追溯链；否则带入。

| 批 | 条目 | 裁定 | 理由 |
|---|---|---|---|
| A | binding 线性扫描缓存 | 带入 | 纯性能，681 行×按 map 查询，当前规模无感；规则 DSL 批扩大用量时再做。 |
| A | 注释与行为不符 | **收口前修（若仍存在）** | 注释性误导会传导给 T127G 读者；随 §5 收口包顺手核对一句注释即可，成本极低。 |
| A | javadoc / 冗余断言 | 带入 | 纯文档/测试美化。 |
| A | 双字段速率债（requiredPower+energy） | 带入 | 结构性去重属规则 DSL 批的模型整理，现在动会触碰全部调用点。 |
| A | 模板在场不可达差异（Index 要求在场 vs checker 忽略） | 带入 | 两个问题域的显式策略，已在报告 assumptions 声明；等模板输入真正被某配方使用时统一。 |
| A | mMaxChances 已知限制 | 带入 | D077 已记录；无现行配方触及。 |
| B | entry 级 resolved 命名歧义 | 带入 | catalog schema 字段语义，重命名要重生成 189k 行文件，等下次 schema 版本变更。 |
| B | 测试正则 drift 风险 | 带入 | 测试健壮性。 |
| B | 死方法 receiverOf | **收口前修** | 已入 §5-4；一行删除，避免被当公共 API 误用。 |
| B | char 字面量假设（`'x'` 跳两字符） | 带入 | 保守方向（提前终止扫描最多漏条目→unresolved，不会误解析）；等提取器扩展 addRecipeX 时一并处理。 |
| B | 嵌套无花括号 for 外层截断（保守） | 带入 | 同上，保守方向错误只会多标 loop-context → dynamic，不产生假 resolved。 |
| B | 报告自审一处引用不实 | 带入（已失效） | 已被后续 correction 与账本取代。 |
| C | 007 脚本死分支（fluid-binding-pending/migratable 路径零命中） | 带入 | 死分支有 `throw "no decision"` 兜底，不会静默错分。 |
| C | 区间外断言偏弱 | 带入 | 测试强度问题，账本计数已由 summary==entries 锁定。 |
| C | 脚本硬编码材料映射与 core 非单一来源 | 带入，**但必须写进 T127G 材料批任务清单** | 真实漂移风险：新增材料（如煤系）不更新 `$modern` 表则脚本重跑不会解锁 CokeOven 39 行。兜底存在（账本计数测试会失败若脚本重跑后分类变而测试未更新），但需要「材料批 = 必重跑三脚本+更新锁计数」成为显式步骤。 |
| D | registry() 每 decode 重建 681 条 | 带入 | 重载期一次性成本（24 个 JSON），非运行时热路径；缓存属优化。 |
| D | EUt 断言强度（∈{16,64,512} 枚举） | 带入 | 测试表达力；未来新增速率时更新即可。 |
| D2 | EUt=0 旁路全局策略（D081 revisit） | 带入 | 本质是「蒸汽载能配方族是否需要专门能量语义」——规则 DSL/机器能量批议题；当前旁路有测试锁定正/零速率两侧行为，不会误导 T127G（世界生成批不触能量）。 |
| D2 | full build 未实机 | **已消解** | 批 F 收口提交已实机 `gradlew test build` 全绿（HANDOFF/账本）。 |
| E | Oil 流体文案矛盾（EXPLICIT_CREATE 无 material 绑定） | 带入 | 流体目录批文案；不影响配方仲裁（fluid-not-in-catalog 计数正确）。 |
| E | no-catalog-extraction 硬编码 evidence（一律写 ST.array） | 带入 | evidence 文案层面；分类本身按 method==addrecipex 判定，无误分。 |
| E | modify-add 启发式（vanilla 输出检测） | 带入 | 计数已锁 82/38/91；启发式局限随 D084 实现批复核。 |
| E | build.gradle 末行格式 | 带入 | 纯格式。 |
| F | HANDOFF 策略不一致记录 | 带入 | 文档一致性小项。 |
| F | starter manifest 升级条件 | 带入 | 工具健壮性。 |
| F | fluidOutputs 复用 FluidInput 类型 | 带入 | 纯类型美学，checker 内部 record。 |
| F | dup 检查顺序 | 带入 | 校验顺序细节。 |
| F | lineSeparator 跨 OS | 带入（有条件） | 见 Minor-7：启用非 Windows CI 前必须修。 |
| F | 入库文档引用 PLANS 文件 | **收口前修** | 已升格为 §5-1/Minor-2；追溯链断裂是收口诚实性问题。 |
| F | Bronze starter 在 checker 中手工声明（core 无单一来源） | 带入 | 手写单例配方；等 starter 配方也走 reviewed 批时自然消除。 |
| F | dead-end 未分「仅被不可达配方消费」次级分类 | 带入 | 报告信息密度增强，非正确性问题。 |

**结论：必须收口前修的仅 4 条**（注释核对、receiverOf、文档引用入库、报告表格数字），外加 2 条「带入但需写进 T127G 前置」（脚本材料映射重跑步骤、compat DROP_PENDING 补记）——均已组织进 §5 的单一收口提交。

## 7. 仓库卫生

- 工作树干净（无已跟踪文件修改）；仅三个未跟踪目录：`.superpowers/`（账本，被 HANDOFF 引用 → 入库或声明会话本地）、`docs/PLANS/`（计划，被入库文档引用 → 应入库）、`.tmp/`（scratch → 应 gitignore）。`.gitignore` 无对应条目，即缺口。
- 无构建产物泄漏（`**/build/`、`**/src/generated/resources/.cache/` 已覆盖；diff 中的 PNG/JSON/NBT 均为有意 tracked 资源/生成物并带 provenance）。
- 生成文件全部有 generate|verify 双模式任务且接入 `check`（verifyRecipeCatalog / verifyVanillaRecipeChanges / verifyProgressionReport / verifySemanticCoverage）。

---

### 审查方法与证据附录

- 通读 final-review-package.txt 全部 9,340 行（12 提交 stat + Java/md/gradle/ps1 全 diff）。
- 独立重算：007 桶加和=296、008=415、009=998、合计 1,709；705=71+194+440；40=4+23+12+1。
- 实况核对：`git log/status/check-ignore`；legacy-inventory 009 域键计数（Other 581/Extruder 175/Furnace 7/Vanilla 235，总 998）；progression-report.json 头部计数（40/4/36/4/0）；batch-001 `kind` 为空（checker 陷阱不触发）。
- 未重跑 `gradlew test build`（批 F 收口提交已实机全绿且账本/任务级审查背书；本审查未改任何生产代码，无引入回归的面）。

# Task 7（批 F）报告 — 进度链校验 + T127F 收口

## Task
T127F — Complete recipes and progression（批 F：ProgressionReachabilityChecker + Food/Potions 裁剪 + R1 收口 + 全批收口报告 + HANDOFF）

## 状态

DONE — 单提交 `b031195`（main）。`gradle test build`（gradle.bat 9.2.1 直连，`GRADLE_USER_HOME=.tmp\gradle-home`）**BUILD SUCCESSFUL**（3m34s，含全模块 test）；提交后 `:migration-tools:check` 复跑绿色（含新 `verifyProgressionReport` 门禁）；工作树只剩既有未跟踪目录（`.superpowers/`、`.tmp/`、`docs/PLANS/`）。

## Changed

1. **`ProgressionReachabilityChecker`**（`tools/migration/src/main/java/org/gt6modern/tools/migration/`，generate|verify 双模式，`--repo-root`）：读取全部 reviewed 批次（batch-002 `processing-recipes`、batch-003 `fluid-processing-recipes`、batch-004 `generalized-recipes`；batch-001 无配方数组按 content-only 跳过，有 kind 却无配方的批 fail-closed）+ 手工声明的 core Bronze starter（`mixer/molten_bronze`，provenance 指向 `StarterFluidProcessingRecipes.java` 并注明值由 `ChemFluidRecipeBatchTest` 锁定）。显式初始可获得集：四条 `StarterOverworldOreVeins` 原矿（item:copper/gold/iron/tin/ore，含世界生成证据文本）；**不授予任何流体**（所有目录流体需机器/配方；授予 vanilla water 属平台假设，且 reviewed 配方不消费 plain water——D080 将那些行留在仲裁）。算法：不动点闭包（count 0 模板输入不要求；chance 0/10000 输出永不解锁；正 chance 计入；机器可用性/能量接线显式 out-of-scope，写入报告 `assumptions`）。输出 `migration/generated/progression-report.json`：逐配方 reachable + blockingInputs（`no-producer` vs `unreachable-producers`，附 producer 清单）、deadEnds（可获得且无消费者的非初始产物）、cycles（迭代 Tarjan SCC，含自环检测）。确定性：全 TreeMap/排序遍历——首版 `Map.of` 初始集迭代序跨 JVM 漂移已被独立发现并改为 TreeMap（两次生成 SHA-256 相同，测试锁死）。Gradle：`generateProgressionReport`/`verifyProgressionReport`，verify 接入 `check`。
2. **`ProgressionReachabilityCheckerTest`**（7 用例）：小图语义——链式闭包+死端、no-producer vs unreachable-producers 分类（含双阻塞稳定排序）、互依赖双配方构成不可达环、自环+chance-0 输出不解锁、模板输入/chance 策略；真实数据——40 条精确形状（4/23/12/1）、仅 4 条 Crusher 可达、36 条不可达且 blocker 仅两种合法状态（化学切片内存在真实 unreachable-producer 链：氢←SteamCracking、硝酸、glyceryl、重水链，测试断言两类计数均 >0）、死端恰为 4 条 Crusher 产物、环 0、双次 render byte-identical 且与 tracked 文件一致、schema 头部断言。
3. **D085**（Food/Potions 裁剪）：legacy 规模复核——`Loader_Recipes_Food.java` 832 行 304 个 `addRecipe*` 调用点、`Loader_Recipes_Potions.java` 428 行 352 个（与勘察表一致）；T127F 零迁移，归属 T127H 或其内专门批；明确两域不在 007/008/009 仲裁计数内（无双计）；T127B 已注册 266 food/218 bottle 物品身份作为未来落点。不改代码。
4. **D086**（R1 动态域收口）：三账本 dynamic-handler 桶 71+194+440=705 行（1,709 仲裁调用点的最大单一分类）+ 勘察 R1/R2；明确延后至「规则 DSL 批」（T127G 后候选），交付物定义（core 规则模型 + 旧版展开对拍 prover + 三账本 dynamic 桶清零）与工作面估计（705 + 192 no-catalog-extraction + ~165 可救援全常量行）；R2 fake 条目永不入 core，展示等价物 JEI/EMI 阶段决策；CokeOven 煤系 39 行保持独立首选路径。PARITY_MATRIX 新增「Progression reachability」行并改写「Bulk recipe generation」行；LEGACY_MAPPING 新增 3 行（Food/Potions、动态 handler 面、reachability 工具）。
5. **收口报告** `docs/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md`：六批交付表、迁移/仲裁统计（39 reviewed + 1 starter = 40；1,709 = 296+415+998；vanilla 82/38/91）、reachability 结论（4/36/4/0 及解读）、已知缺口与解锁路径（煤系材料/CokeOven 首选、ST.array 提取器、形态扩展优先级、源头生产者、熔炉镜像、Food/Potions）、D086 摘要、六批遗留 Minor 汇总（自 progress.md）。
6. **HANDOFF.md**：新增 2026-08-23 批 F 收口段（T127F 状态、收口报告/决策指引、T127G 前置：无硬阻塞 + 煤系材料建议）。
7. `tools/migration/README.md` 新增 progression checker 使用段。

边界遵守：零新迁移配方、零 core/neoforge 运行时改动（checker 只读 reviewed JSON + 手工声明 starter，未触碰 core 快照接口）；core 无 Minecraft/NeoForge import 不受影响。

## Legacy references

- `gregtech/loaders/c/Loader_Recipes_Food.java`（832 行，304 addRecipe* 调用点，逐一计数复核）；`gregtech/loaders/c/Loader_Recipes_Potions.java`（428 行，352 调用点）。
- `gregtech/loaders/c/Loader_Recipes_Handlers.java` L64–295（R1 handler 注册面，D086 证据，沿批 E 已核对结论引用）；`gregapi/recipes/RecipeMap.addFakeRecipe`（R2）。
- reachability 的配方数据面完全来自 reviewed 批次的 legacyProvenance 链（RecipeMapHandlerCrushing.java L78–137/L78–81、Loader_Recipes_Chem.java L151–L528 各行、Loader_Recipes_Alloys.java L34–35 等），checker 不直接解析 legacy 源。

## Behavior preserved

- 闭包语义忠实于「玩家实际能跑什么」：世界生成原矿（T103/D048–D057 已实现的四条 starter 矿脉）为唯一初始集；chance 语义与 D082 基点约定一致（0 永不解锁、正值长期必得）；模板输入语义与 D082 预留位一致。
- 不可达原因按数据事实分类：化学切片的域内依赖（氢/硝酸/甘油/重水链）被如实报告为 unreachable-producers 而非笼统缺失——这是 23 条化学配方的真实拓扑。
- Food/Potions 计数（304/352）来自 pinned 源逐调用点复核，非转抄。

## Intentional differences

- reachability 只做材料/流体图可达性，不建模机器可用性、能量接线、多方块结构（报告 assumptions 显式声明）——不承诺「可达即可无中生有运行」。
- Bronze starter 在 checker 中为手工声明（带 provenance），不是从 core 源码解析；值以 core 测试为准（见自审 1）。
- 初始集不含 vanilla water/任何流体（D085/D080 的既有结论；显式假设，无平台魔术）。

## Validation

- `:migration-tools:generateProgressionReport` ×2 → SHA-256 相同（含修复 `Map.of` 迭代序问题的首版对照）。
- `:migration-tools:test` → 52 用例全绿（含新 7 用例）。
- `gradle test build`（全模块）→ **BUILD SUCCESSFUL**。
- 提交后 `:migration-tools:check`（含 `verifyProgressionReport`）→ 绿。
- 报告锁定的当前形状：40 配方、4 可达、36 不可达、死端 4（copper/gold/tin crushed、iron dust）、环 0。

## Documentation updated

- `docs/DECISIONS.md`：D085、D086。
- `docs/PARITY_MATRIX.md`：新增 Progression reachability 行 + 改写 Bulk recipe generation 行。
- `docs/LEGACY_MAPPING.md`：3 行（Food/Potions DROP_PENDING、动态 handler 面 DROP_PENDING/INTENTIONAL_CHANGE、reachability TRANSLATE_MODEL）。
- `docs/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md`（新）、`HANDOFF.md`、`tools/migration/README.md`。

## 提交

- `b031195`（main）— T127F batch F: offline progression reachability checker, Food/Potions and rule-DSL deferral decisions, T127F closure report；11 files changed。HANDOFF.md 本批按简报要求随提交入库，因此携带了父会话遗留的未提交 2026-08-22 段（该段内容为准确的会话史，非本批捏造；与 task-6「不纳入」的处理不同，属有意取舍，见自审 5）。`.superpowers/`、`.tmp/`、`docs/PLANS/` 维持既有未跟踪状态。

## 自审

1. **Bronze starter 是 checker 内的手工声明**：若 core `StarterFluidProcessingRecipes` 的 Bronze 配方将来改动（id/输入输出/数量），checker 不会自动跟进——但真实数据测试锁定 40 条总数与 `mixer/molten_bronze` 的当前拓扑，且 core 侧 `ChemFluidRecipeBatchTest` 锁值；双端漂移会让本测试红，属可接受的弱单一来源。后续若 starter 增多，应改为从 core 生成代码或 manifest 读取。
2. **dead-end 定义较窄**：仅统计「无任何消费者」的产物；「仅被不可达配方消费」的次级死端（如未来迁移集中被锁链下游消费的产物）未单独分类——报告已含 consumers 信息可推导，未加是为避免语义膨胀，已在收口报告 §6 记为 minor。
3. **环检测未被真实数据覆盖**：当前 40 条无环，Tarjan 实现只有小图测试背书；真实数据集将来出现环时报告会如实列出，但缺乏大型图性能/正确性验证（图规模仅 40，无实际风险）。
4. **`unreachableBlockingInputCounts` 按输入计数而非按配方**：一个配方多个阻塞输入会多次计数，字段名已尽量明确（counts of blocking inputs），收口报告未引用该聚合数字，避免误读。
5. **HANDOFF 提交携带父会话 hunk**：与 task-6 处理相反；选择提交是因为简报明确要求更新 HANDOFF 且该 hunk 为准确史实，继续留脏只会让下一个任务重复面对同样的混合。若审查者倾向剥离，可 `git rebase -i` 拆分（hunk 边界清晰：2026-08-22 段 vs 批 F 段）。
6. **初始集证据引用 core 文件而非数据**：四条矿脉的「mineable with vanilla tools」是合理但未在 checker 中验证的假设（host 侧矿石方块可挖性属 neoforge 层事实，T103 验收已覆盖）；报告 assumptions 文本已如实标注证据来源。
7. **qa/run-acceptance.sh 未动**：本批无运行时配方变化（processing/fluid 计数 16/24 不变），无需新断言；批 D2 遗留的「full build 未实机」⚠️ 已由本批实机 `gradle test build` 间接覆盖（仍非完整 Docker 验收，维持原 minor 定级）。

## 下一步（不实现）

按 PORTING_PLAN：T127G（世界生成扩展：大矿脉 4/41→全部、小矿、基岩矿、流体泉、岩层/岩石/植物/树木/战利品）；T127G 材料批顺带评估煤系材料入目录（解锁 CokeOven 39 行，收口报告 §4.1）。R1 规则 DSL 批（D086）为 T127G 后候选。

---

# 修复报告（task-7 review Important-1）

## Important-1（D086/PARITY_MATRIX 仲裁总量 1,711 → 1,709 勘误）— 已修复

- **问题**：D086 Context（DECISIONS.md「705 of the 1,711 arbitrated call sites」）与 PARITY_MATRIX「Bulk recipe generation」行（「1,711 further call sites arbitrated」）把三账本总量误写为 1,711；账本 JSON `entries.Count` 实际 296（007）+ 415（008）+ 998（009）= **1,709**（审查者直接计数；本次修复前独立复核同值）。dynamic 桶 71/194/440=705 本身无误，延后判定不受影响。
- **落点**：两处各一行勘误（DECISIONS.md L544、PARITY_MATRIX.md L72）；全 docs 及本报告 grep 确认无残余 `1,711`。收口报告 `docs/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md` 本就写 1,709（296+415+998 表格），无需改动。纯文档修复，零代码/生成物变更。
- **验证**：`:migration-tools:check`（含 `verifyProgressionReport` 等六门禁）BUILD SUCCESSFUL；`git status` 仅既有未跟踪目录。

---

# 最终宽范围审查收口修复（final-review.md §5 + 委派清单 7 项）

提交 `591773e`（main，7 files / +54 −15），`gradle test build` BUILD SUCCESSFUL（36s，增量，全部模块含 check 门禁）。

1. **收口报告 §2 表 009 行 per-file 分解勘误**：「Other 416+165、Extruder 175、Furnace 7、Vanilla 71+27」→「Other 581、Extruder 175、Furnace 7、Vanilla 235」（与 legacy-inventory 实测一致，cell 加和 998 成立）；总列 998 与各桶计数本就正确未动。
2. **追溯链修复**：`docs/PLANS/T127F-recipes-plan.md` 入库（git add 提交）；收口报告头部与 HANDOFF 两处对 `.superpowers/sdd/...progress.md` 的引用改为指向入库计划文件并注明「批执行状态/每任务审查记录为会话本地 SDD 文件，不入库」。
3. **`.gitignore` 追加 `.tmp/`**（scratch 目录不再出现在 git status；`.superpowers/` 保持可见未跟踪——会话本地账本，有意不入库也不忽略）。
4. **批 A「fail loudly 注释与 orElse(false) 不符」**：核对后选「改注释」——`orElse(false)` 的拒绝语义正确（未知 legacy unit code 的能量家族无法对目录 join 证明可接受，fail-closed 拒绝是对的），错误在注释的「fail loudly」措辞；`RecipeEnergyBinding.isEnergyTypeAccepted` javadoc 改为「rejected (fail closed) rather than silently bound」。零行为变更。
5. **批 B 死方法 `receiverOf` 删除**（LegacyRecipeCatalogGenerator L432–434；全仓 grep 确认零引用）。
6. **LEGACY_MAPPING 新增 `gregtech/compat/**` 整块 DROP_PENDING 行**：引用 D078（排除决策原文核实于 DECISIONS L454）与 `skippedCompatCalls: 1494` 计数，归属 Phase 13。
7. **HANDOFF T127G 前置段追加两条审查裁定注意事项**：a) 仲裁脚本硬编码材料映射随材料批强制重跑（煤系解锁 CokeOven 39 行依赖）；b) 非 Windows CI 启用前必修 checker 的 lineSeparator 跨 OS 确定性与 kind:"materials" 批异常防御。

附带：收口报告 §6 的批 A「注释与行为不符」与批 B「死方法 receiverOf」两条 minor 标记为已修（删除线注记）。未做（审查裁定带入后续批）：codec specialValue/flags、lineSeparator 统一、checker kind 防御修复本体、其余 §6 deferred 项。

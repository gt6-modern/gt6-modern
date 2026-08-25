# Task 7（批 F）审查 — 进度链校验 + T127F 收口

审查者独立验证基线：仓库 `E:\src\gt6-modern`，提交范围 2cf7fb6→b031195（单提交，作者 `Codex <codex@local.invalid>`，已核实）。审查方法：逐行阅读审查包 diff（checker 624 行 + 测试 258 行全量）、抽查 `migration/generated/progression-report.json` 与 `migration/reviewed/` 原始批数据、独立复核 legacy 源计数、独立复跑 `:migration-tools:verifyProgressionReport :migration-tools:test`（exit 0 绿）。

## A. 规格合规性：✅（6/6 逐条通过；三条疑虑裁定见下）

| # | 简报需求 | 裁定 | 依据 |
|---|---|---|---|
| 1 | `ProgressionReachabilityChecker`（闭包、报告、不可达原因、死端、环、确定性、单测） | ✅ | generate\|verify 双模式 + `--repo-root` 已实现；`migration/generated/progression-report.json` 含逐配方 reachable/blockingInputs（`no-producer` vs `unreachable-producers` 附 producer 清单）/deadEnds/cycles；确定性由全 TreeMap/TreeSet + 排序遍历保证，测试 `reportGenerationIsDeterministicAndTrackedFileMatches` 双次 render byte-identical 且与 tracked 文件一致；7 个单测覆盖小图闭包/死端/环/自环/chance-0/模板输入语义 + 真实数据形状（40/4/36/4/0）。审查者独立复跑 verify 门禁绿。 |
| 2 | Food/Potions 裁剪决策（D085，不改代码） | ✅ | D085 已入库（DECISIONS.md L529 起）：零迁移、归属 T127H 或其内专门批、明确不在 007/008/009 计数内（无双计）。审查者独立复核 pinned 源计数：`Loader_Recipes_Food.java` 832 行、`Select-String 'addRecipe'` 命中 **304**；`Loader_Recipes_Potions.java` 428 行、命中 **352**——与 D085 声明逐字一致。零代码改动已核实（diff 无 core/neoforge/migration 行）。 |
| 3 | R1 动态域收口（D086，账本计数为证据） | ✅（附 Important-1 数字勘误） | D086 已入库：延后决策 + 交付物定义（core 规则模型 + 旧版展开对拍 prover + 三账本 dynamic 桶清零）+ 工作面估计（705 + 192 + ~165）。三账本 dynamic 桶 71/194/440 已由审查者直接读 `migration/resolutions/00{7,8,9}*.json` 的 decisionSummary 独立确认，705 合计正确。PARITY_MATRIX 新增「Progression reachability」行 + LEGACY_MAPPING 新增 3 行均核实。唯 D086/PARITY_MATRIX 中总量写作「1,711」，与账本实际 296+415+998=**1,709** 不符（见 B.Important-1）。 |
| 4 | T127F 收口报告 | ✅ | `docs/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md`（72 行）含六批交付表、迁移/仲裁统计（39+1=40；1,709=296+415+998；vanilla 82/38/91）、reachability 结论（4/36/4/0 及 no-producer/unreachable-producers 归因解读）、已知缺口与解锁路径（煤系/CokeOven 首选、ST.array、形态优先级、源头生产者、熔炉镜像、Food/Potions 六项全在）、遗留 Minor 清单（§6，自 progress.md 汇总六批）。 |
| 5 | 更新 HANDOFF.md | ✅ | 新 HEAD 说明（「2cf7fb6 之后，见 git log」——未硬编码易漂 hash，b031195 为其后首个提交，准确）、T127F 完成状态、T127G 前置（无硬阻塞 + 煤系材料建议）均在。遗留段问题见疑虑裁定 1。 |
| 6 | test build 全绿 + 提交 | ✅ | 提交 b031195 作者/邮箱符合 `-c user.name=Codex -c user.email=codex@local.invalid`；`git status` 仅剩 `.superpowers/`、`.tmp/`、`docs/PLANS/` 既有未跟踪目录。审查者独立复跑 `verifyProgressionReport` + `:migration-tools:test` 绿（exit 0）；实现者报告的 `gradle test build` 全绿无法在本会话完全复现（构建耗时），标 ⚠️ 采信，但批 F 新增门禁与测试已独立验证。 |

**边界约束核实**：✅ 零新迁移配方（progression-report 配方 40 = 既有 reviewed 39 + 已存在的手写 starter）；✅ `git diff --name-only 2cf7fb6..b031195` 无任何 `core/`、`neoforge/` 文件——core 运行时零改动，checker 未触碰 core 快照接口；✅ 生成/验证为两次独立 JVM 调用且 verify 接入 `check`；✅ 初始物品集（四条 StarterOverworldOreVeins 原矿、零流体）与全部策略假设显式写入报告 `assumptions` 头部，无平台假设魔术。

### 三条疑虑裁定

**疑虑 1（HANDOFF 携带父会话 2026-08-22 遗留段）：裁定为可接受，无需本批修复（Minor）。**
审查者逐项核实该段内容与仓库状态的一致性：
- 引用的 commit hash **全部存在且归属正确**：`453eec5`（能量壳加固）、`05c8e2c`（GameTest + 勘察）、`70100a7`（批 A）、后续 `8866a14/c2841dc/7a7a21d/bb321df/2cf7fb6` 亦全部在 log 中（收口报告 §1 表的 7 个 hash 逐一核对无虚构）。
- 引用的 `docs/T127F_RECCE_2026-08-22.zh_CN.md` 已 tracked；`docs/PLANS/T127F-recipes-plan.md` 与 `.superpowers/sdd/...` 维持未跟踪——HANDOFF 中已如实标注为「SDD 账本」路径，非仓库内可达链接，属既有约定。
- 本机构建备注中的 gradle.bat 绝对路径实际存在（已验证），对后续会话有真实操作价值。
结论：该段是准确的会话史实而非捏造，入库使 HANDOFF 成为完整连续的交接记录；与 task-6「不纳入」的处理不一致是实现者已声明的有意取舍，且 hunk 边界清晰、可拆。不构成必须回滚的问题。

**疑虑 2（Bronze starter 手工声明弱单一来源）：裁定为双端测试锁定已足够，不必本批修复（Minor，附升级触发条件）。**
- 值一致性已核实：checker 声明 `molten_copper×3 + molten_tin×1 → molten_bronze×4` 与 core `StarterFluidProcessingRecipes.MOLTEN_BRONZE`（L12–23）及 `FluidProcessingRecipeTest.selectedBronzeRecipePreservesExactLegacyValues` 锁定的值逐字一致。
- 漂移检测闭环成立：core 侧任何 id/流体/数量改动会使 `FluidProcessingRecipeTest`（含 `index.size()==24` 与 `findById`）红；checker 侧拓扑/总数由 40 条形状测试与 tracked 报告双锁。唯一残余缝隙——core 与 core 测试被同时改而漏改 checker——会使 verify 仍绿但报告引用不存在的配方；该缝隙已在实现者自审 1 中如实声明，且单一 starter 规模下暴露面极小。
- 升级触发条件（同意实现者建议）：当 starter 增至多于 1 条时改为从 core 生成代码或 manifest 读取；建议记入遗留 Minor 跟踪而非本批返工。

**疑虑 3（闭包结论 4 可达/36 不可达）：裁定为正确（抽查 2 可达 + 3 不可达全部核实，且独立复跑门禁复现同一形状）。**
- 可达抽查 ①`crusher/copper_ore`：输入 `item:copper/ore`，正是初始集四矿之一 → 可达正确，unlockedNodes=`item:copper/crushed` 与 batch-002 数据一致。②`crusher/iron_ore`：输入 `item:iron/ore` 初始可得，输出 `iron/dust`（iron 无 crushed 形态落 dust，与批 JSON provenance 注记一致）→ 正确。
- 不可达抽查 ①`mixer/glyceryl`：报告列出三阻塞——glycerol `no-producer`（全 40 条无产出者，核实批数据仅作为输入出现）、nitric_acid `unreachable-producers`（producer=`mixer/nitric_acid`，其自身需 NO2+H2O2，H2O2 无 producer，链条成立）、sulfuric_acid `no-producer`（仅被消费）——三输入分类逐条对照 batch-003 L101–124 原始数据全部正确，且是两类阻塞并存的真实样本。②`mixer/hydrogen_fluoride`：hydrogen 阻塞，其唯一 producer 是两条 steam_cracking（propane/butane），二者被 steam `no-producer` 锁死 → unreachable-producers 链正确（steam 在批内确无产出者）。③`smelter/molten_copper_to_annealed_copper`：molten_copper 无 producer 正确——Bronze starter 只消费不产出 molten_copper，批内确无生产者。
- 死端 4（copper/gold/tin crushed、iron dust）与环 0 与上述输入输出面一致；`unreachableBlockingInputCounts`（68+8）为按输入计数，字段名已明示且收口报告未引用该聚合数，无误读风险。

## B. 代码质量：通过（附一项 Important 文档勘误需于后续提交修复）

算法实现（不动点闭包、producer/consumer 双索引、迭代 Tarjan SCC 含自环标记）、fail-closed 加载（有 kind 无配方的批抛异常、跨输入重复 id 拒绝）、确定性渲染（TreeMap 全序 + 证明过的 Map.of 漂移修复）与测试覆盖（小图语义逐项 + 真实形状全锁 + 未知 blocker status 即断言失败）整体质量高。发现如下：

**Critical：无。**

**Important：**
1. **D086 与 PARITY_MATRIX 仲裁总量误写为 1,711，实际为 1,709**。依据：审查者直接读取三账本 JSON 的 `entries.Count` 与 `decisionSummary`：007=296、008=415、009=998，合计 **1,709**；收口报告 §2、HANDOFF、task-7-report 均写 1,709，唯 `docs/DECISIONS.md` D086 Context（L544「705 of the 1,711 arbitrated call sites」）与 `docs/PARITY_MATRIX.md` L72（「1,711 further call sites arbitrated」）写 1,711。同批交付物内两个总数并存且无调和说明，审计者无法判定正误。dynamic 桶 71/194/440=705 本身正确，延后判定不受影响；但这是已入库决策记录中的事实性数字错误，应在下一个提交中做一行勘误（两处 1,711→1,709）。⚠️ 若 1,711 另有计数口径（如含批外条目），账本 JSON 中未见任何支撑证据。

**Minor：**
1. **HANDOFF 遗留段与 task-6 处理不一致**（疑虑 1，裁定可接受）：建议在 progress.md 记一句「HANDOFF 策略以批 F 为准（随批提交）」，避免后续批摇摆。
2. **Bronze starter 弱单一来源**（疑虑 2，裁定本批不修）：升级触发条件（starter >1 条时改 manifest/core 读取）应转入 T127G+ 跟踪清单，防止遗忘。
3. **`GraphRecipe.fluidOutputs` 字段类型为 `List<FluidInput>`**：流体出入同形复用记录类型可用但属类型建模气味，将来加字段（如温度）时易埋雷。建议后续批拆出 `FluidPort`。
4. **重复 id 检查先于 `bronzeStarter()` 加入执行**（checker L473–479）：未来某 reviewed 批若定义 `mixer/molten_bronze` 会绕过 dup 检查，仅被 40 条形状测试间接捕获。一行改动（把 starter 加入后再查重）可消除。
5. **报告行尾用 `System.lineSeparator()`**：确定性为每机器成立；tracked 文件跨 OS（Windows 生成 \r\n、Linux verify 渲染 \n）会使 verify 误报 stale。当前仓库 Windows 单机工作流下无实际影响，标 ⚠️ 供 CI 化时注意。
6. **已入库文档引用未跟踪文件**（`docs/PLANS/T127F-recipes-plan.md`）：沿袭既有约定，但 HANDOFF/收口报告对它的引用在纯 clone 中不可达；如 PLANS 有意不入库，建议文档中统一标注「本地工作文件」。

**无法完全核实项（⚠️）**：全模块 `gradle test build`（3m34s）仅采信实现者报告；本审查独立复跑了批 F 新增的 verify 门禁与 `:migration-tools:test`（绿），核心新增风险面已覆盖。

**结论**：批 F 交付合规、算法正确、测试锁定充分，三条疑虑均裁定无需回滚或本批返工；唯一需后续修复的是 Important-1 的 1,711→1,709 文档勘误（两处一行改动）。

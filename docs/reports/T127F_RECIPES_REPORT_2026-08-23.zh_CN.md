# T127F 配方迁移收口报告（2026-08-23）

基线 commit `3703e40308c8c030763fd6297dea8b210d2a77b1`（GregTech6/gregtech6）。任务起点 05c8e2c（2026-08-22），勘察报告 `docs/reports/T127F_RECCE_2026-08-22.zh_CN.md`，计划 `docs/PLANS/T127F-recipes-plan.md`（批执行状态与每任务审查记录为会话本地 SDD 文件，不入库）。

## 1. 六批交付总览

| 批 | 内容 | 提交范围 | 关键产出 |
|---|---|---|---|
| A（Task 1） | core 值模型扩展 | 05c8e2c..70100a7 | `ProcessingRecipe.generalized`（物品+流体+chance）、模板输入语义、能量零/负值边界；审查后 7 条 minor 延后 |
| B（Task 2） | 静态配方提取器 | 70100a7..8866a14 | `LegacyRecipeCatalogGenerator`（batch B catalog）、Recipe.java 七签名族逐行核对；1 轮修复（2 Important） |
| C（Task 3） | 矿石处理批 | 8866a14..c2841dc | **batch-002：4 条 Crusher 配方**（D079）+ 007 仲裁账本（296 条）；1 轮修复（Pyrotheum 静态行勘误 29 条） |
| D（Task 4） | 化学流体批 | c2841dc..7a7a21d | **batch-003：23 条 fluid-only 配方**（D080）+ 008 仲裁账本（415 条）；1 轮修复（chance 枚举勘误 + 大小写误析连带迁移 5 条） |
| D2（Task 5） | Autoclave 概率批 | ae4053d..bb321df | **batch-004：12 条 generalized 配方**（D081/D082，mChances {10000,5000,5000}、EUt 0 蒸汽载能）+ D081 目录扩展（4 形态、7 材料、182 物品） |
| E（Task 6） | 形变 + vanilla 批 | bb321df..2cf7fb6 | **0 条迁移（穷尽证据）** + 009 仲裁账本（998 条，D083）+ vanilla 改写清单 82/38/91（D084）；1 轮修复（D083 理由勘误 + CokeOven 39 行救援） |
| F（Task 7） | 进度链校验 + 收口 | 见本次提交 | `ProgressionReachabilityChecker` + progression-report.json、D085（Food/Potions 裁剪）、D086（R1 规则 DSL 延后）、本报告 |

## 2. 迁移 / 仲裁统计

**已迁移（reviewed 配方）39 条**：batch-002 Crusher 4（copper/gold/iron/tin ore）+ batch-003 化学/流体 23（Smelter 退火 2、Mixer 化学 11、SteamCracking 2、Centrifuge 同位素 4、Drying 3，含 review-fix 追加的 L154/L179–L182 五条）+ batch-004 Autoclave generalized 12。运行时另含手写 Bronze starter `mixer/molten_bronze` 1 条，**合计 40**。专服验收：16 processing + 24 fluid 配方加载。

**仲裁账本 1,709 条调用点**（全部 PARTIALLY_MIGRATED，migratable-not-yet-selected 均为 0，测试锁死）：

| 账本 | 域 | 总数 | dynamic-handler(R1) | 其余主桶 |
|---|---|---:|---:|---|
| 007 | 矿石处理（Ores + OreProcessing，295 调用点 + crusher list 1） | 296 | 71 | form-fluid-item 29、form 43、material 121、item-symbol 30、fake 1、carried 1 |
| 008 | 化学/流体（Chem 402 + Alloys 5 + Decomp 8） | 415 | 194 | material 121、circuit-selector 38、fluid-not-in-catalog 15、form 5、item-input 6、item-symbol 1、已迁移 35 |
| 009 | 形变/vanilla（Other 581、Extruder 175、Furnace 7、Vanilla 235） | 998 | 440 | no-catalog-extraction 192、form 155、item-symbol 137、material 53、circuit-selector 20、fluid 1 |
| 合计 | | **1,709** | **705** | |

vanilla 改写清单（D084）：delete 82 / modify 38 / add 91 + 336 条 out-of-scope GT 输出合成调用。

## 3. Reachability 结论（批 F 交付物）

`tools/migration` 的 `ProgressionReachabilityChecker`（离线闭包，generate|verify 双模式，接入 `check`）读取全部 reviewed 批次 + Bronze starter，从显式声明的初始可获得集（四条 StarterOverworldOreVeins 世界生成原矿；**不授予任何流体**——所有目录流体都需要机器或配方，授予 vanilla water 属平台假设）计算不动点闭包，输出确定性（两次生成 SHA-256 相同）的 `migration/generated/progression-report.json`。策略显式记录于报告头部：count 0 模板输入不要求、chance 0 输出永不解锁闭包、正 chance 计入（可重复机器长期必得）、机器可用性/能量接线不在闭包范围。

当前 40 条配方：

- **可达 4**：四条 Crusher（世界生成原矿 → crushed/dust）。
- **不可达 36**，逐输入给出原因：
  - `no-producer`（目录/迁移缺口）占绝对多数：蒸汽（解锁全部 Autoclave 与 SteamCracking）、丙丁烷、氟/氦/氖、molten copper/tin/iron/calcium、bauxite/KOH/NaOH 尘、spectral dew、watergeothermal 等；
  - `unreachable-producers`（域内环上游）：氢（由两条不可达的 SteamCracking 产出）、硝酸（mixer/nitric_acid）、glyceryl、重水/半重水链（watergeothermal→semiheavy→heavy）——化学切片内部已有真实依赖结构，仅缺源头。
- **死端 4**：四条 Crusher 的产出（copper/gold/tin crushed、iron dust）在已迁移集内无任何消费者。
- **环 0**：无互依赖环。

**解读**：矿石→crushed/dust 链是当前唯一玩家可达进度；整条化学/流体/Autoclave/Bronze 切片被「源头生产者缺失」（熔融金属的坩埚/熔炼、蒸汽的锅炉、气体电解）整体锁住——这些源头全部在 R1 动态域（D086），与本批仲裁结论互为印证。

## 4. 已知缺口与解锁路径

1. **煤系材料 / CokeOven 首选**（009 correction）：Coal/CoalCoke/Lignite/LigniteCoke/Oilshale/Asphalt 入目录即解锁 CokeOven 39 行静态迁移（24 form-pending + 15 material-pending），是形变域最干净的首批候选；Creosote/Oil 流体绑定已在 T127C 目录可解析。
2. **ST.array 多输入提取器**：009 的 192 条 `no-catalog-extraction`（addRecipeX 多物品输入行）需要扩展批 B 提取器才能进入静态仲裁管线（值域目前无 catalog 锚）。
3. **形态扩展优先级**：plate/stick/bolt/foil/gearGt 等形变输出形态在 009 域内解锁静态行为为零（形变矩阵本体是动态 handler），不应在 R1 DSL 批之前做「目录即内容」扩展；compound 形态则是语义发明，归属物品身份批。
4. **源头生产者**（解锁 reachability 36 条不可达中的大半）：熔融金属生产（坩埚/熔炼动态）、蒸汽（锅炉机器）、电解气体——均为 R1/机器行为批。
5. **熔炉镜像**：D083（含 correction）——输入侧 component 过滤阻塞，候选集 {copper,tin,bronze} 已被 `FurnaceMirrorCandidateTest` 锁定，等 per-material 物品 id 或 component-aware 配方方案。
6. **Food/Potions**：D085，304+352 调用点归属 T127H。

## 5. R1/R2 动态域收口（D086）

705 条 dynamic-handler 行（71/194/440）+ 192 条多输入提取缺口 + ~165 条可救援全常量行为一个明确的「规则 DSL 批」（T127G 后候选）：core 规则模型（前缀 × 材料集 × 形态映射 × chance/EUt 缩放）+ 旧版展开对拍 prover + 三账本 dynamic 桶清零。NEI-only fake 条目（R2，007 中 1 条）永不入 core，展示层等价物在 JEI/EMI 阶段决策。

## 6. 遗留 Minor 清单（SDD 账本汇总，均不阻塞）

- 批 A：binding 线性扫描缓存、~~注释与行为不符~~（最终审查收口已修）、javadoc、冗余断言、双字段速率债、模板在场不可达差异、mMaxChances D077 已知限制。
- 批 B：entry 级 resolved 命名歧义、测试正则 drift 风险、~~死方法 receiverOf~~（最终审查收口已删）、char 字面量假设、嵌套无花括号 for 外层截断（保守方向）、报告自审一处引用不实。
- 批 C：007 死分支、区间外断言偏弱、脚本硬编码映射与 core 非单一来源。
- 批 D：registry() 每 decode 重建 681 条、EUt 断言强度。
- 批 D2：EUt=0 旁路全局策略 D081 revisit；⚠️ full build 未实机（本批 F 已实机全绿，间接覆盖）。
- 批 E：Oil 流体文案矛盾（EXPLICIT_CREATE 无 material 绑定）、no-catalog-extraction 硬编码 evidence、modify-add 启发式、build.gradle 末行。
- 批 F（本批自审见 task-7-report.md）：Bronze starter 在 checker 中为手工声明（core 无单一来源）；dead-end 定义未含「仅被不可达配方消费」的次级分类。

## 7. T127F 结论

六批全部完成：40 条运行时配方、1,709 条调用点穷尽仲裁（零暗漏）、确定性可验证的进度链报告、三个裁剪/延后决策（D085/D086 + 批 E 的 D083/D084）。下一步按 PORTING_PLAN 进入 T127G（世界生成扩展），其前置仅剩：本报告 §4.1 煤系材料决策是否提前（建议随 T127G 材料批一并评估）。

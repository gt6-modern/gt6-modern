# PR 审查优先级队列（stop-that-shit 清点分流）— 2026-08-31

负责人：verifier-a（团队 stop-that-shit-pr-review，任务 t1）

## 0. 关键事实核对（前提修正）

任务描述假设存在 12 个 open PR（#93–#96、#112–#115、#117、#119、#123、#124，可能含 #6）。
实测（`gh pr list --state open` 与 `gh api .../pulls?state=open` 双重确认）：**当前仓库 open PR 数量为 0**。
上述编号全部已 MERGED（#113 为 CLOSED，被 #118 取代）。因此本轮为**对已合并 PR 的追溯性独立审核**（stop that shit 复核），不是合并前把关。构建验证方面：main 分支 CI 因 wrapper-validation 失败（见 t2 结论），且 PR 均已合并，`gh pr checks` 不可作为验收依据，需 Docker 本地构建。

## 1. 清点结果（13 个候选，含 #6）

| PR | 状态 | 标题 | 规模 | 子树 | CLAIMS 行 | PR 描述自评/证据 |
|----|------|------|------|------|-----------|------------------|
| #6 | MERGED | T127G W-I1 下界小矿宿主批 | 83 文件 +1790/−109 | core+neoforge worldgen/registration/data、migration ledger | ✅ 有（L25，但状态停留在"未合并"，已过时） | 极简（37 字符），提及 build/review |
| #93 | MERGED | Aventurine-B 随机宝石 | 147 文件 +3368/−182 | core materials/worldgen + 大量生成资产 | ❌ 无 | 极简，提及构建，无自审 |
| #94 | MERGED | Tiger-Eye-A 随机宝石 | 146 文件 +3212/−103 | 同 #93 | ❌ 无 | 极简，连构建证据字样都无 |
| #95 | MERGED | 彩色 Jasper 随机宝石 | 146 文件 +3137/−98 | 同 #93 | ❌ 无 | 极简，无构建证据字样 |
| #96 | MERGED | Amazonite/Opal 随机宝石 | 111 文件 +2263/−89 | 同 #93 + **改了 .github/workflows/ci.yml** | ❌ 无 | 极简（11 字符） |
| #112 | MERGED | Loader_Fuels 覆盖裁定 | 7 文件 +1198/−233 | migration generated/resolutions + migration-tools 测试 | ❌ 无 | 极简 |
| #113 | CLOSED | 食品流体切片 | — | — | ❌ | 已关闭，被 #118 取代，**不列队** |
| #114 | MERGED | 作物配方来源裁定 | 9 文件 +1725/−23 | migration + tools（含新 ps1 脚本） | ❌ 无 | 极简 |
| #115 | MERGED | 临时配方覆盖审计 | 7 文件 +1879/**−625** | migration + tools | ❌ 无 | 极简；净删 625 行，需查删的是什么 |
| #117 | MERGED | OreDict 配方监听规则审计 | 5 文件 +1936/−0 | **新增生成器 Java 代码 + tools/migration/build.gradle** | ❌ 无 | 极简；后续 #157 修其 LF 输出，暗示产出曾不合规 |
| #119 | MERGED | Woods 71 配方键审计 | 9 文件 +1144/−137 | migration + tools（含外部决议快照资源） | ❌ 无 | 极简；附 .superpowers/reviews 文件 |
| #123 | MERGED | 特殊配方映射身份 | 7 文件 +316/−49 | migration + tools | ❌ 无 | 极简，最小批 |
| #124 | MERGED | IC2 食品罐桥接分类 | 7 文件 +408/−65 | migration + tools | ❌ 无 | 极简 |

通用发现：**所有候选 PR 均无实质 owner 自评**（正文长度 11–231 字符）；除 #6 外**均无 CLAIMS.md 认领行**；#93–#96 四批共享 `StarterMaterials.java` / `OverworldSmallOres.java` / `RandomSmallGemOres.java` 同一批共享文件（顺序合并，无在途冲突，但逐批叠加漂移风险高）。

## 2. 排序标准

① 是否声明已过 owner 自审与构建证据；② 子树重叠与冲突风险；③ 批大小可审性；④ CLAIMS.md 认领行。

## 3. 审查优先级队列（前 3）

1. **PR #6（下界小矿石宿主批）— 最高优先。** 理由：团队目标指定首要对象；唯一含完整运行时代码（core 语义 + neoforge worldgen 注册/数据）且改动面横跨 83 文件；CLAIMS L25 有唯一对应认领行（D099、4 轮审查、Docker 48-task build green 的历史记录可供交叉核验，但 CLAIMS 状态已过时需勘误）；合并时 CI 红灯（wrapper 问题），构建证据必须本地复跑。抽查锚点：固定种子 6,975、netherrack exact 宿主、Efrine 新材料族。
2. **PR #93（Aventurine-B 随机宝石）— 作为 #93–#96 同构四批的代表模板。** 理由：四批结构同构（新 Materials 类 + StarterMaterials/OverworldSmallOres/RandomSmallGemOres 修改 + ~130 生成资产），全量审四批成本高、边际收益低；审最首批 #93（且它规模最大 147 文件）建立核对基线后，#94–#96 用同一检查表做抽样核对。风险点：无 CLAIMS 行、无自审、生成资产数字需与 PARITY_MATRIX/ledger 实测比对。
3. **PR #117（OreDict 规则审计生成器）— 唯一新增可执行 Java 代码并改 build.gradle 的 migration 批。** 理由：#112/#114/#115/#119/#123/#124 均为账本/文档/测试批，风险面小；#117 引入新工具代码且其后继 #157 专门修它输出的 LF 合规（CONVENTIONS 8.5），说明首版输出不合规，需核实合并版是否已干净、+1936 行生成物是否可复算。附带核查 #96 对 ci.yml 的越权改动。

其余排序：#96（含 ci.yml 改动，随 #93 代表批抽查）> #115（净删 625 行需查明）> #112/#114/#119/#123/#124（低风险账本批，抽样核对数字即可）。#113 已关闭不列队。

## 4. 对下游任务的提示

- t3/t4 的"取优先级队列第 1/2 位 PR"应映射为：t3→PR #6，t4→PR #93（或 captain 另定）。
- 所有 PR 已合并，verdict 语义应为"追溯审计结论"（记录进 CLAIMS/账本），不再有合并闸门效力。
- CI 不可用（wrapper-validation 红），构建验证走 Docker `gradle test build`（依赖 t6 解耦成果）。
- CLAIMS.md 需补：T128 各批认领行缺失、L25 PR #6 状态勘误（已合并）。

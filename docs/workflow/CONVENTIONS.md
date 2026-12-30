# GT6 Modern 代码规范与已知反模式（CONVENTIONS）

状态：生效中。implementer/fixer 的硬约束；违例 = verifier 必报发现。来源：T127A–T127F 十四个提交的实测踩坑与审查结论。改进建议经控制者采编后回流本文件。

当前任务划分遵循 [PROJECT-DELIVERY-2026-10-03.md](../plans/PROJECT-DELIVERY-2026-10-03.md)，唯一认领入口为 [CLAIMS 当前看板](../coordination/CLAIMS.md#current-delivery-board)。现行 18 个已定义交付包为 B00–B16、B19（B00–B13 为 14 个本体实施包；B14 必过兼容；B15–B16 资源/呈现实施包；B19 发布加固；B17–B18 预留，不设行不可认领），ACTIVE 实现包不设全仓数量硬上限；认领仍须满足依赖、每包唯一 owner、精确写入范围和共享文件冲突约束；B11/B12 先完成阶段一调研/决策并评审确认、登记精确写入窗口后才可进入阶段二，不得直接开写。历史 T/P12 编号仅作来源映射。根 AGENTS.md 的架构、代码 PR 独立审查和纯文档直推规则保持有效。

## 1. 架构边界

- `core` 生产代码**禁止** `import net.minecraft.*` / `net.neoforged.*`（有 Gradle verify 门禁，违例构建失败）。
- 行为逻辑（状态机、配比、守恒、匹配）进 `core`；注册、NBT、能力、BlockEntity、菜单、网络、资源生成进 `neoforge`。
- 若行为可不依赖 Minecraft 类型表达，必须放 `core`。

## 2. Java 21 实现规范

- 配方/目录类数据用**不可变值对象**（record 或全 final 字段）。
- **禁止**用 `Set.copyOf`/`Map.of`/`HashMap` 迭代序生成 JSON 或任何序列化输出——跨 JVM 不确定。序列化前显式排序（TreeMap/TreeSet/排序流）。
- 生成器输出文件**逐字节确定性**：同一输入两次运行零 diff（verify 门禁强制）。
- 数值语义优先整型/长整型；概率用万分比（10000 = 100%，对齐旧版 `mChances`）；避免浮点承载精确配比。
- ID 用稳定字符串/命名空间身份，**永不持久化 ordinal**。

## 3. 迁移与 provenance

- 每条迁移内容必须可追溯：catalog 条目 id → 旧版文件:行号（四键 provenance：源文件、行号、符号、提交基线 `3703e403`）。
- 旧版行为**先查证后编码**：`rg` 检索 `legacy-reference/`（只读），不凭记忆猜测。
- 静态无法求值的旧版调用标 `unresolved`/相应 pending 分类留痕，**永不猜**。
- intentional difference 必须记 `docs/reference/DECISIONS.md`（下一个 D0xx 编号，先读现有最后编号）。

## 4. 构建与验证调用

- 本机沙箱下 Gradle wrapper 不可用，直连：
  `& "C:\Users\huang\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat" test build --console=plain --no-daemon`
  （或重定向 `GRADLE_USER_HOME` 到工作区 `.tmp/`。）
- **生成与验证必须两次独立 Gradle 调用**（任务图不保证 generate 先于 verify）。
- 涉及 datagen：连续运行两次，第二次必须零写入。
- 每个 implementer/fixer 完成前：`gradle test build` 全绿是提交前置条件。

## 5. 测试规则

- core：确定性单元测试（无 Minecraft 依赖）。
- 生成器：双跑零 diff + 拒绝路径测试（畸形输入必须被拒绝且有断言）。
- 守卫测试必须检查**语义字段**（如 decision 分类），不得写成永不触发的死断言（实测踩坑：批 D 守卫查了错误的键）。
- 抽查类测试镜像旧版原文形态（行号/原文片段入注释），防止对拍漂移。

## 6. Git 与产物卫生

- **本机项目存储根**：GT6 的主仓库、任务 worktree、构建缓存、测试输出、diff/bundle 与临时文件一律放在 `Z:\AI项目\gt6-modern\` 下。固定布局为主仓库 `repo/`、任务工作树 `.worktrees/<task>/`、共享缓存 `.cache/`、临时产物 `.tmp/<task>/`；不得再在 `C:\Users\...\Documents\Codex\` 或其他 C 盘路径创建 GT6 工作树、构建缓存或临时目录。
- **构建缓存定位**：本机运行 Gradle 前，将进程级 `GRADLE_USER_HOME` 指向 `Z:\AI项目\gt6-modern\.cache\gradle-user-home`，并将项目缓存/临时输出显式指向当前工作树或 `Z:\AI项目\gt6-modern\.tmp\<task>`。不得依赖用户目录下的默认 `.gradle` 或系统临时目录保存 GT6 产物。
- **中文路径兼容回退**：只有工具实际因中文路径失败时，才把现有 `Z:\AI项目\gt6-modern` 映射到一个未占用的盘符，并继续操作同一批文件；禁止为绕过中文路径而复制仓库或缓存到 C 盘。
- 提交身份：`git -c user.name=Codex -c user.email=codex@local.invalid commit`。
- 远端：`origin = git@github.com:gt6-modern/gt6-modern.git`（SSH，规范全名；历史 Purrunion/* 路径为 GitHub 重定向）。DSH 沙箱下 git 经 `sh.exe` 包装 ssh 会触发命名管道 EPERM——推送/拉取前设置 `$env:GIT_SSH="C:\Windows\System32\OpenSSH\ssh.exe"` 直连 Windows OpenSSH。
- **每次 commit 后立即 push**（多 agent 协作下远端是唯一协调面；本地积压 = 协调盲区）。push 被拒（他人先推）时 fetch + 融合后重推，不得 force。
- **分支纪律**：代码改动一律在已认领包的任务分支（`agent/<agent-id>/<Bxx-name>`）上进行并 push 该分支，**代码不得直推 main**。分支名、base SHA 和写入范围在 CLAIMS 既有 Bxx 行声明；检查并保留同域有效在途 owner，不重复认领。
- **合并流程**：可审查的完整功能阶段或整包候选通过 PR 提交到 main，描述包含任务简报、独立 verifier 结论、验证结果与剩余整包范围。所有代码 PR 均须至少一次独立审查，不能以实现者自评替代；必须满足根 AGENTS.md 与当前计划要求的 test/build 和适用验收后，按合并授权流程处理。阶段 PR 合并不代表包完成；仅在全部整包验收满足且已进入当前 main 后，将 CLAIMS 同一行标为 `COMPLETE_ON_MAIN`。
- **看板不内联路径清单**：`docs/coordination/CLAIMS.md` 只保留认领规则与当前 19 行看板（18 个已定义交付包 + MP01）；阶段窗口和精确路径清单一律写入 `docs/coordination/windows/<package>.md`（看板对应行链接过去）。新阶段登记追加到对应窗口文件，不得在看板单元格内联路径列表或整段窗口原文（#478）。
- **阶段 PR 的验证成本披露（#444）**：每个非纯文档的可审查功能阶段 PR 在描述里写三行：
  ```
  本阶段新增 @Test: N
  本阶段新增断言: M
  全套 test/build 耗时: T
  ```
  若本阶段没有新增测试且没有修复缺陷（纯重构、纯资源、纯类型搬运），另补一句说明为何仍需跑全套（如改动了共享生成器或影响既有断言）。不设门禁、不要求凑数（允许 `@Test: 0` 并说明理由），存量已合入阶段不追溯；与 §9.4 类规模、#445 影响面是不同维度。
- **生成器改动的影响面披露（#445，git diff 口径）**：改动数据生成器（datagen provider、迁移/审计生成器、PXL 的 `targets.tsv` 或 `.pxl` 源）或其输入时，直接用本 PR 的 git diff 统计受影响生成文件数并写进描述（不必为估数重新生成全量树）：
  ```
  受影响生成文件数（git diff origin/main...HEAD）: N
  预期内: X / 待确认: Y
  原因: 一行
  ```
  统计范围：`neoforge/src/generated/`、`migration/generated/`、PXL 编译产物（`neoforge/src/main/resources/assets/gt6modern/textures/` 下由 `.pxl` 生成的 PNG）及 `docs/evidence/data/` 生成锁表；可用 `git diff --name-only origin/main...HEAD -- neoforge/src/generated migration/generated docs/archive/reports/data <texture 子目录>`。不新增门禁、不改「datagen 连续两次零 diff」要求（§4）；只要求总数与量级在 PR 层面可见。
- **纯文档直推**：遵守根 AGENTS.md；文档、报告等非代码修改可直接提交并推送 main。只提交本次已授权的非代码文件，混入功能代码则改走代码 PR；先同步远端，同文件冲突时融合并保留双方有效内容，不 force push。
- **push 防呆自检**（所有 push 前）：`git branch --show-current`（代码提交应在任务分支）+ `git diff --cached --name-only`（直推 main 的文档提交只含本次非代码文件）——任一不符立即中止。
- 多 agent 并行时先读正式计划与 `docs/coordination/CLAIMS.md` 当前看板；ACTIVE 实现包不设全仓数量硬上限，同包协作者和 Issue 不另开项目任务。认领前核实依赖和 owner，登记精确写入范围并解决共享文件冲突；已有有效在途工作保留原 owner。
- 全局 semantic ledger/summary/triage 的重生成由 B00 恢复 owner 暂管，再显式交给 B13 集成者；各包只交领域来源与 resolution 增量，共享写入按 CLAIMS 所列负责人集成。
- 构建产物不入库（`.gitignore` 已含 `build/`/`bin/`/`.tmp/`/`gametest_run*.txt` 等）；新增临时输出先补 ignore 再提交。
- 运行日志类文件（gametest_run*.txt、tasks_check.txt）不入库。

## 7. 文档同步（何时必须更新）

| 文档 | 触发条件 |
|---|---|
| `docs/reference/DECISIONS.md` | 任何 intentional difference / 延后 / 裁定 |
| `docs/reference/LEGACY_MAPPING.md` | 新符号/子系统被分类（KEEP_LOGIC 等） |
| `docs/reference/PARITY_MATRIX.md` | 子系统状态变化 |
| `HANDOFF.md` | 任务完成、新 HEAD、下一任务前置（仅控制者/收口批次更新） |

**文档中的每个数字必须来自实测**（账本 JSON 计数、测试输出、git log），写入前重数一遍——实测中 3 次文档勘误全部源于手写数字与产物不一致。

## 8. 已知反模式清单（实测踩坑，勿重蹈）

1. PowerShell 大小写不敏感：`-contains`/字典键比较会混淆 `MT.NO`（一氧化氮）与 `MT.No`（镭）；符号比较必须用 ordinal 精确字典。
2. `Set.copyOf` 迭代序、`Map.of` 序列化序 → 跨 JVM 漂移（批 F 实测，改 TreeMap 锁死）。
3. 生成 JSON 含 `/` 的注册路径时模型路径不会自动补 `item/`，需显式。
4. 机器壳测试的包类型必须取自被测壳自身 `nativeEnergyHandler(null).energyType()`，发错家族的包会被静默拒绝——测试「通过但不测任何内容」。
5. `lineSeparator()` 在生成器输出中跨 OS 不一致——非 Windows CI 启用前必须统一为 `\n`（当前已知未修项，涉及时先修）。
6. 仲裁/生成脚本的硬编码材料映射不是单一事实来源——材料目录变化后必须强制重跑脚本并更新锁计数。
7. 一次 Gradle 调用同时请求 generate + 对应 verify 可能以陈旧文件通过——永远两次调用。
8. 单元测试调包级辅助方法带括号；裸标识符是编译错误——改完必跑测试，「编译过」≠「验证过」。

## 9. 覆盖与重复（完结前必查）

### 9.1 测试可达（两档）

**默认档**（全部新增/修改的生产类）：

- 报告须写出「生产类 -> 覆盖它的测试类 + 具体测试方法名」，不能只写文件名。
- 判定用**标识符边界**检索（`\bClassName\b`），不得用裸子串——短类名（`Item`、`Form`）会误命中 `ItemStack`、`FormingRuleCatalog`，把未覆盖判成已覆盖。
- 判定源集：`core/src/test`、`neoforge/src/test`、`tools/migration/src/test`、`tools/localization/src/test`。
- 命中类名不等于有断言：只被 import 或只作参数类型传入不算覆盖，必须落到某个测试方法的行为断言。

**加强档**（触及下列任一即适用）：**public 方法 >= 10，或文件 >= 200 行**。

- 须**逐 public 方法**列出覆盖它的测试方法；无测试的方法逐个说明理由（构造器、纯 accessor、record 组件、已声明豁免）。
- 当前规模参考：该档在 `core` 命中 93 个类、`neoforge` 148 个，合计约占非 GameTest 生产类的 19%——是人工读得完的量级。阈值不得再放宽到 >= 20 方法（只剩 25 个类，会漏掉 `BatteryBoxBlockEntity` 这类 23 方法但承载存档/能量核心的类）。

**豁免**（须在包报告显式声明，不得默认豁免）：

- 纯 datagen provider：由「双跑零 diff」承担覆盖。
- 无可测行为的纯 record/DTO：整类声明豁免并说明理由。

**不做全仓逐 public 方法**：当前 core 1,767 + neoforge 3,918 个 public 方法。逐方法清单会被形式化为 `assertNotNull` 填充，反而稀释现有 5.5 断言/测试的质量（core 2,038 个 `@Test` / 11,299 断言；neoforge 2,392 / 16,113；零断言的测试文件为 0）。

### 9.2 重复代码（按规模分层，不一刀切）

**Important（进修复循环）——结构性克隆：**

- 同一能力存在第二份实现，且每份 **>= 100 行**；或
- 重复体**包含状态、持久化（NBT/Data Component）、网络负载或注册逻辑**。

已登记的实例：#315（`BrassItemPipeBlock` 316 行 / `BronzeFluidPipeBlock` 320 行）、#278（流体容器 4 重实现）、#176（两个 buffer 骨架同构）。

**Minor（记账，不进循环）——机械小工具重复：**

- 小于 30 行的纯工厂/构造辅助，且无状态、无副作用。现状实例：规则目录家族 90 个文件中，`item()` 重复 26 份、`add()` 23 份、`definitions()` 22 份、`material()` 21 份、`ingredient()` 19 份、`form()` 16 份——每份 3-6 行，行为完全相同。
- 处置：记入账本，**仅在本次实际改到该文件时顺带抽取**，不得为此单开重构任务。

**不判——数据表/行定义目录：**

- `RuleCatalog` 的 `ROWS` 行表属数据而非逻辑；每行对应一条 legacy 来源，合并会丢失可追溯性。重复的行表是可接受的。

**三条防误伤限制：**

1. **只算本任务新增**：不追溯存量。修改已有类不算引入重复，否则任何 PR 碰到 `BrassItemPipeBlock` 都会被要求顺手合并 #315。
2. **与既有决定冲突时以决定为准**：运输三 lane 的有界共存已由 D159 豁免（`docs/plans/PROJECT-DELIVERY-2026-10-03.md` §4「#288/#315/#351 共用 D159 的有界共存决定，不强制合一」），本规则不得覆盖该决定。
3. **不得借规则中止在途包**：B04 等 `ACTIVE` 包已登记的精确写入窗口不受影响。

### 9.3 与自动化门禁的关系

- 目前这两条是**人工可核对的门槛**，不设自动门禁：仓库没有 jacoco/kover，也没有重复度插件。
- 引入自动门禁时必须先建基线并对存量豁免（只禁新增、允许存量下降），不得一次性要求全仓清零，也不得在无关任务里顺手接入。
- 重复度自动检测若做，按 §9.2 的分层阈值配置，不得把 Minor 档的小工具重复纳入失败条件。

### 9.4 类规模

- 新增的单个生产类**不得超过 800 行**（不含生成物）。超限须在 PR 描述说明拆分计划，或引用承接该拆分的既有治理 Issue。
- 已超限的类**不追溯**，其规模治理继续由既有 Issue 承接：`StarterTranslations` 5,119（#393）、`MachineBlockEntity` 3,649（#394）、`MachineBlockAssetsProvider` 2,604、`Gt6Blocks` 1,805（#293）、`SideAttachmentInteractions` 1,350。
- **豁免**：`GeneratedReviewed*` 等生成物类的规模由数据决定，不适用本限制；但生成器的改动仍须声明影响面（见 §9.3 与生成检查规则）。
- 阈值依据：当前非 GameTest 生产类中 ≥ 200 行的有 205 个（core 69 / neoforge 136），≥ 500 行的 33 个，≥ 1,000 行的 10 个。800 行落在「已明显偏大但尚未达到需要立即拆分」的区间，不会误伤现有正常类。
- 本限制是人工核对的门槛，不设自动门禁；将来接入行数检查须先对现有超限类建基线豁免，只禁新增。

# GT6 Modern 代码规范与已知反模式（CONVENTIONS）

状态：生效中。implementer/fixer 的硬约束；违例 = verifier 必报发现。来源：T127A–T127F 十四个提交的实测踩坑与审查结论。改进建议经控制者采编后回流本文件。

当前任务划分遵循 [PROJECT-DELIVERY-2026-10-03.md](../PLANS/PROJECT-DELIVERY-2026-10-03.md)，唯一认领入口为 [CLAIMS 当前看板](../COORDINATION/CLAIMS.md#current-delivery-board)。只使用 B00–B13，ACTIVE 实现包不设全仓数量硬上限；认领仍须满足依赖、每包唯一 owner、精确写入范围和共享文件冲突约束；当前可领 B00 和正式计划限定的 B10 前置范围。历史 T/P12 编号仅作来源映射。根 AGENTS.md 的架构、代码 PR 独立审查和纯文档直推规则保持有效。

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
- intentional difference 必须记 `docs/DECISIONS.md`（下一个 D0xx 编号，先读现有最后编号）。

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
- **纯文档直推**：遵守根 AGENTS.md；文档、报告等非代码修改可直接提交并推送 main。只提交本次已授权的非代码文件，混入功能代码则改走代码 PR；先同步远端，同文件冲突时融合并保留双方有效内容，不 force push。
- **push 防呆自检**（所有 push 前）：`git branch --show-current`（代码提交应在任务分支）+ `git diff --cached --name-only`（直推 main 的文档提交只含本次非代码文件）——任一不符立即中止。
- 多 agent 并行时先读正式计划与 `docs/COORDINATION/CLAIMS.md` 当前看板；ACTIVE 实现包不设全仓数量硬上限，同包协作者和 Issue 不另开项目任务。认领前核实依赖和 owner，登记精确写入范围并解决共享文件冲突；已有有效在途工作保留原 owner。
- 全局 semantic ledger/summary/triage 的重生成由 B00 恢复 owner 暂管，再显式交给 B11 集成者；各包只交领域来源与 resolution 增量，共享写入按 CLAIMS 所列负责人集成。
- 构建产物不入库（`.gitignore` 已含 `build/`/`bin/`/`.tmp/`/`gametest_run*.txt` 等）；新增临时输出先补 ignore 再提交。
- 运行日志类文件（gametest_run*.txt、tasks_check.txt）不入库。

## 7. 文档同步（何时必须更新）

| 文档 | 触发条件 |
|---|---|
| `docs/DECISIONS.md` | 任何 intentional difference / 延后 / 裁定 |
| `docs/LEGACY_MAPPING.md` | 新符号/子系统被分类（KEEP_LOGIC 等） |
| `docs/PARITY_MATRIX.md` | 子系统状态变化 |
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

### 9.1 测试可达

- `core` 的纯逻辑类**必须**有确定性单元测试或 GameTest 之一；平台层按 §5 取最窄实用测试，但**每个新增/修改的生产类都要能指明覆盖它的测试类**。
- 纯 datagen provider 允许由「双跑零 diff」承担覆盖，但须在包报告中显式声明该豁免，不得默认豁免。
- 判定方式：用类名检索四个测试源集 `core/src/test`、`neoforge/src/test`、`tools/migration/src/test`、`tools/localization/src/test`；命中即视为可达。未命中的类，逐个说明理由（有 GameTest 覆盖 / 被间接调用 / 豁免）。
- 未覆盖的类不得静默略过：逐类写进包报告的风险节，或在 `docs/DECISIONS.md` 记一条延后决定。

### 9.2 重复代码

- **不得新增**同能力的第二份实现。新增实现前先检索既有实现（类名/能力关键词）；确需并存时，必须在 `docs/DECISIONS.md` 记一条决定，写明为何不能复用与收敛条件。
- **存量重复不追溯清理**（#315、#278、#279、#293、#176、#281、#282 等已在 main 上的已知重复对）：仅在本次实际修改到该文件时顺带收敛，不得为此扩大任务范围。
- 重复代码在审查中是 **Important**，不是 Minor（见 `roles/verifier.md` 的分级）。

### 9.3 与自动化门禁的关系

- 目前这两条是**人工可核对的门槛**，不设自动门禁：仓库没有 jacoco/kover，也没有重复度插件。
- 引入自动门禁时必须先建基线并对存量豁免（只禁新增、允许存量下降），不得一次性要求全仓清零，也不得在无关任务里顺手接入。

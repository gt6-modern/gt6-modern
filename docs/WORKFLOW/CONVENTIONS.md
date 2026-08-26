# GT6 Modern 代码规范与已知反模式（CONVENTIONS）

状态：生效中。implementer/fixer 的硬约束；违例 = verifier 必报发现。来源：T127A–T127F 十四个提交的实测踩坑与审查结论。改进建议经控制者采编后回流本文件。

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
- 双实现者试点下，远端构建任务总和不得超过 16 vCPU / 32 GiB；两席并发默认每席上限 8 vCPU / 16 GiB。每席使用独立 scratch/cache 写入边界和 `--rm` 临时容器，不启动、覆盖或删除既有 GT6 镜像与已停容器。

## 5. 测试规则

- core：确定性单元测试（无 Minecraft 依赖）。
- 生成器：双跑零 diff + 拒绝路径测试（畸形输入必须被拒绝且有断言）。
- 守卫测试必须检查**语义字段**（如 decision 分类），不得写成永不触发的死断言（实测踩坑：批 D 守卫查了错误的键）。
- 抽查类测试镜像旧版原文形态（行号/原文片段入注释），防止对拍漂移。

## 6. Git 与产物卫生

- 提交身份：`git -c user.name=Codex -c user.email=codex@local.invalid commit`。
- 远端：`origin = git@github.com:gt6-modern/gt6-modern.git`（SSH，规范全名；历史 Purrunion/* 路径为 GitHub 重定向）。DSH 沙箱下 git 经 `sh.exe` 包装 ssh 会触发命名管道 EPERM——推送/拉取前设置 `$env:GIT_SSH="C:\Windows\System32\OpenSSH\ssh.exe"` 直连 Windows OpenSSH。
- **每次 commit 后立即 push**（多 agent 协作下远端是唯一协调面；本地积压 = 协调盲区）。push 被拒（他人先推）时 fetch + 融合后重推，不得 force。
- **分支纪律**：代码改动一律在任务分支（`agent/<agent-id>/<task>`，如 `agent/dsh-glm/t127g-w-f`）上进行并 push 该分支。**任何任务/修复轮不得直推 main**。多 agent 场景下分支名在 CLAIMS 认领行声明。
- **并行隔离**：双实现者试点的两个 writer 必须使用不同任务分支、不同 Git worktree/checkout、不同远端 scratch；同一分支始终只有一个 writer。认领 Note 必须声明主要子树和预计合并顺序。共享全局生成物/账本时，由后合并方在最新 main 上重新生成，禁止两席互相复制未提交产物。
- **合并流程**：任务分支完成后，由控制者（或任务 agent 在控制者指令下）**发起 PR（合并请求）到 main**：PR 描述含任务简报路径、verifier 结论路径、分支统计摘要和精确 HEAD。普通实现任务满足 WORKFLOW「全部门禁后的自动合并授权」后，由 Sol high integrator 在不再次请求 owner 的情况下 fresh approve 并使用 expected-head 保护合并；main 一次只合并一个 PR。后合并 PR 必须先集成最新 main、重跑受影响门禁并取得新 HEAD 的 fresh Sol high review。合并即任务终态，CLAIMS 的 Done/Elapsed 随合并回填。
- **集成冲突回退**：Sol high integrator 不直接改生产代码。PR 冲突、测试失败或审查发现退回该任务的 Terra medium implementer/fixer 处理并 push；任何新 HEAD 都使旧批准失效。禁止 force push、在 GitHub 端用未审查内容解决冲突，或让 integrator 审查自己写的修复。
- **自动合并例外**：治理/协调协议、许可证/来源策略、依赖基线、发布、权限/密钥、破坏性基础设施操作、scope expansion 与门禁绕过仍需 owner 明确审核。本次双实现者治理 PR 不得自动合并。
- **协调文档豁免**：`docs/COORDINATION/**`、`docs/WORKFLOW/**`、`HANDOFF.md`、`docs/PLANS/**` 等协调面/流程文档的修改可直接提交并推送 main（认领、裁定、规则更新需要立即对所有 agent 可见，走分支会延迟协调效果）。**豁免操作规程**：先 `git fetch origin` → 只 `git add <豁免路径>` → 单独提交 → push main；同一提交混入任何非豁免文件即违规。同文件冲突时 fetch+融合两侧保留。
- **push 防呆自检**（所有 push 前）：`git branch --show-current`（代码提交应在任务分支）+ `git diff --cached --name-only`（豁免提交应只含豁免文件）——任一不符立即中止。
- 多 agent 并行时先读 `docs/COORDINATION/CLAIMS.md`（认领广播协议）。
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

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

- 本机沙箱下 Gradle wrapper 不可用时可直连，但 `test` 与 `build` 仍须两次独立调用：
  `& "C:\Users\huang\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat" test --console=plain --no-daemon`
  然后单独运行同一路径的 `build --console=plain --no-daemon`（或把 `GRADLE_USER_HOME` 重定向到工作区 `.tmp/`）。
- **生成与验证必须两次独立 Gradle 调用**（任务图不保证 generate 先于 verify）。
- 涉及 datagen：连续运行两次，第二次必须零写入。
- 每个 implementer/fixer 的 exact product/test HEAD 在进入 `IN_REVIEW` 或开 PR 前必须有 `gradle test` 与**单独一次** `gradle build` 全绿证据。优先由 writer 在本席运行；若本席明确缺 Java/Gradle/平台运行时，可把 clean exact HEAD 以 `UNVALIDATED_REMOTE` 提交并 push 供 controller 的隔离 builder 验证，但不得宣称测试通过或任务完成。controller 必须把 builder 的 exact HEAD、命令、计数/退出码写入 report/manifest；失败仍退回同席 fixer，新 HEAD 重新验证。
- 双实现者试点下，root integrator 是唯一资源租约授权者；远端构建任务总和不得超过 16 vCPU / 32 GiB，两席并发默认每席上限 8 vCPU / 16 GiB。每席使用独立 scratch、独立**可写** Gradle cache、唯一 container prefix/label 和 `--rm` 临时容器；共享历史 cache 只能在无并发写入的受控窗口用于 seed，不启动、覆盖或删除既有 GT6 镜像、历史 cache 与已停容器。manifest 必须记录租约起止与 CPU/RSS/OOM 样本。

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
- **并行隔离**：双实现者试点的两个 writer 必须使用不同任务分支、不同 Git worktree/checkout、不同远端 scratch/cache/container prefix；同一分支始终只有一个 writer。dispatch manifest 与认领 Note 必须声明 controller/seat/base/heartbeat、主要子树、共享面所有者和预计合并顺序。两个任务的主要写面包含同一个 generator、全局 ledger 或 registry 时禁止同时 dispatch；小范围共享输出由后合并方在实际 merge commit 上重新生成，禁止两席互相复制未提交产物。
- **合并流程**：任务分支完成后，由控制者（或任务 agent 在控制者指令下）**发起 PR（合并请求）到 main**：PR 描述含任务简报路径、verifier 结论路径、分支统计摘要、`VALIDATED_BASE`、`REVIEWED_HEAD` 和三种角色身份。普通实现任务满足 WORKFLOW「全部门禁后的自动合并授权」后，由未担任该 HEAD verifier 的 Sol high integrator 在不再次请求 owner 的情况下执行 base/head CAS 合并事务；main 一次只合并一个 PR。后合并 PR 必须先集成实际 merge commit、重跑受影响门禁并取得另一个 Sol high verifier 对新 B/H 的 fresh review。合并即任务终态，CLAIMS 的 Done/Elapsed 随合并回填。
- **集成冲突回退**：Sol high integrator 不直接改生产代码。PR 冲突、测试失败或审查发现退回该任务的 Terra medium implementer/fixer 处理并 push；任何新 HEAD 都使旧批准失效。禁止 force push、在 GitHub 端用未审查内容解决冲突，或让 integrator 审查自己写的修复。
- **自动合并例外**：治理/协调协议、许可证/来源策略、依赖基线、发布、权限/密钥、破坏性基础设施操作、scope expansion 与门禁绕过仍需 owner 明确审核。本次双实现者治理 PR 不得自动合并。
- **协调文档豁免（仅非规范事实）**：可直推 main 的只有 CLAIMS 认领/heartbeat/状态/elapsed/merge-SHA 回填、冻结报告、HANDOFF 指针与 docs/PLANS 进度等不改变约束含义的事实更新。`AGENTS.md`、`docs/WORKFLOW/**`、CLAIMS 的协议/规则/状态机字段以及任何实际改变权限、门禁、角色或流程语义的内容都是治理修改，必须走专属分支 + PR + 独立治理审查 + owner 明确批准；**路径本身不构成豁免**。非规范豁免仍须先 fetch → 只 add 精确文件 → 单独提交 → push main；同提交混入其他文件即违规。
- **push 防呆自检**（所有 push 前）：`git branch --show-current` + `git diff --cached --name-only`。代码/治理提交必须在专属分支；非规范协调豁免必须只含允许的事实字段。任一不符立即中止。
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

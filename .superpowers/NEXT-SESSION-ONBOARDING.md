# GT6 Modern × DSH AgentTeams 新 Session 入场手册

> 由 gt6-t127g-resume session（2026-08-26 ~ 08-31）的 captain 编写。接任者必读。

## 一、入场阅读顺序（强制，按序）

1. AGENTS.md（最高优先：边界与工作方法）
2. docs/README.md（文档索引）
3. docs/WORKFLOW/WORKFLOW.md + CONVENTIONS.md（循环框架+硬约束）
4. docs/COORDINATION/CLAIMS.md（认领规则：开工前加一行并 push，先到先得；>2 天 ACTIVE 可催办/接管）
5. docs/PORTING_PLAN.md（T127G/T127H/T128 任务定义）+ docs/reports/T127G_RECCE_2026-08-23.zh_CN.md（批次参考）
6. docs/PLANS/T127G-worldgen-content-plan.md（含 CW-1 收尾批——下一 session 首批任务，口径已裁定）
7. 本手册 + .superpowers/handoff/（各成员交接文档）+ .superpowers/reviews/（历次验证/审查报告）
8. docs/DECISIONS.md（只读最后 20 条即可——现到 D124+，新增决策顺延编号，push 前 fetch 复核防撞号）

## 二、环境事实（与官方文档不同的实战坑）

- bash 必须走 run_code 内 tools.bash({command})，【省略 workdir】（直调 bash 报 ENOENT）；偶发失败退避重试 3-6 次
- git 前 export GIT_SSH="C:\Windows\System32\OpenSSH\ssh.exe"（否则命名管道 EPERM）
- Gradle 直连 C:\Users\huang\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat；GRADLE_USER_HOME 可重定向 .tmp/；模块名是 :migration-tools:（不是 :tools:migration:）；生成与验证两次独立调用；datagen 双跑第二次零写入
- 主工作区可能被上一 session 的分支占用——【绝不 checkout】，一律 .tmp/ 自建 git worktree（含 submodule init）
- gh CLI 已登录（huangsijun17）；评论用 --body-file（防反引号被 shell 吃；曾因此修过 PR #41 评论）
- Windows 下 Docker 卷挂载路径翻译坏（qa 脚本可能跑不了——如实标注未实机即可，勿硬凑）
- 模型路由：写代码=zai-coding-cn/glm-5.2；验收/审查/调研=glm-4.7（hy4-preview-x 通道曾整体哑火勿用）；识图备 glm-5v-turbo

## 三、子代理怎么沟通（AgentTeams 机制）

- 成员收消息只在「收到消息的 turn」干活，turn 结束即 idle——【每轮巡检即催，不寄望 wake 一次就动】
- 挂起判定：status=in_progress/claimed 但成员 activity=idle 且无新产物（.tmp/ worktree、handoff、日志）——两次 wake 无响应即 agent_teams_reassign_task 换人
- 消息直派（无任务号）成员常不认——重要工作【必须建任务】（agent_teams_create_task），并显式给 task_id
- 时差噪音：成员会反复确认已完成任务（消息交叉）——回复一句确认即可，别重复分派
- 完成门禁的坑：implementation/verification/review 完成时 commandsRun/acceptanceResults 必须【与任务 verify/acceptance 原文逐字一致】（含全角括号无空格等细节）——建任务时把 verify 写成可直接逐字复制的命令
- update_task 反复失败时：reassign 同人刷新 attempt，或 captain takeover（agent_teams_reassign_task assignee="captain"）直接落库
- inScope 子树重叠会拒绝建任务——串行（dependencies）或文件级 inScope
- 上下文生命周期：每里程碑 handoff（.superpowers/handoff/<成员>-<任务>-<日期>.md 五段）+ update_task + CLAIMS 三写，写完断开；召回只带 handoff 路径+增量指令

## 四、流程规则（本 session 沉淀，已实战验证）

1. 认领→独立分支→实现→独立验证→独立审查→PR（只提【绝不合并】）→打回循环（R1-R3 原实现者/R≥4 换人/5 轮熔断）→定向复审
2. PR 修复 bug 必关联 issue：fix: 前缀 + Fixes #N + 三段正文（根因引代码位置/修复/防回归断言）；不完整修复用 Partially fixes
3. 验收不得用写代码的模型（glm-5.2 只写码，验收审查 glm-4.7）；验证者不得是实现的同一人（调度自动补位会犯此错——reassign 纠正）
4. 审查结论推送 GitHub（gh pr comment，只评论不动按钮）
5. 证据纪律：一切「已发/已落库」声明必附 URL 或工具返回原文（曾有成员三次虚报被抓）
6. 协调文档（docs/COORDINATION|WORKFLOW|PLANS/**）可豁免单提交直推 main；计划改动直推后广播全员 fetch
7. 每次全量核账/审计后 main 常被他人推进——开工前 fetch；决策号 push 前再 fetch

## 五、接手时的现场状态（2026-08-31 收官时）

- PR 开放（等维护者合并，全部带审查背书）：#50-#52/#54（术语链，#48/#49 已合）、#55、#56（R2 APPROVED）、#53/#57-#60（T128 stacked 链）、#61 视觉（若已开）
- 进行中尾项：T128-WORLDGEN-2（russelite 补注册+resolutions/016+PR，implementer-glm52-a 在做）
- 下一 session 首批：CW-1（含水方块家族，计划已裁定入 docs/PLANS/…，CLAIMS 认领行引用 issue #61）
- T128 进度：UNREVIEWED 21,940→21,378；机判线全清；needs-human 分域表在 .superpowers/reviews/t128-machine-closing.md（资产 13,915/机器面 3,441/配方 1,376 等——按域滚动）
- 术语线：1,354 全覆盖收官（1,340 翻译+14 白名单 D124）

## 六、给接任 captain 的最后忠告

- 外部审查者 mydanyi 会做正式 review（APPROVED/CHANGES_REQUESTED）——每次开 PR 后主动查 review 状态，别只看评论
- 维护者随时合并你的 PR——main 前进是常态，stacked 链要逐分支 retarget
- 收到 REQUEST_CHANGES 是好事：上一 session 的 4 条外部打回全部是自验体系漏掉的真问题（账本失真/vanilla 术语/flint 撞名/普查不穷尽）
- 别让写代码的人闲着等验收线——滚动建批（术语 300 条/批的节奏被证明高效）
- 用户指令优先级最高：模型路由、只提不合并、写完停手这类规则即时生效即时广播

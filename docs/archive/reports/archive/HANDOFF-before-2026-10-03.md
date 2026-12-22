# 历史归档 — 不可认领

> HISTORICAL：本文件保留旧记录，不再提供当前任务、状态或执行顺序。当前只按 [正式交付计划](https://github.com/gt6-modern/gt6-modern/blob/main/docs/PLANS/PROJECT-DELIVERY-2026-10-03.md) 与 [CLAIMS 看板](https://github.com/gt6-modern/gt6-modern/blob/main/docs/COORDINATION/CLAIMS.md#current-delivery-board) 领取。

归档于 2026-10-03（UTC+8）；[固定源版本](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/HANDOFF.md)。原文如下，相对 Markdown 链接改指源版本。

---

# GT6 Modern Handoff

更新时间：2026-09-23 captain 巡检会话补充

## 2026-09-23 巡检补充（issues/PR 审查状态）

- **治理**：PR 无其他人 review 不得合并（含追溯 READY 全部）；wslc 容器优先验证（手册 v1.3，a6b71f498）；大文件改动一律 edit 锚点 + git diff --stat 复核（read 对 ~200KB 文件静默截断曾致 CLAIMS 误删 102 行）。
- **owner 决策 5 项**（#277 双配方/#283 双目录/#288 双 transport/#291 持久化键/#295 GameTest 源集）：captain 建议已挂 issue，danyi 均未回复。
- **open PR 12 个**：#205 #258 #264 #269 #273 #275 #303 #305 #306 #307 #308。无任何人类外部 review；#205 挂两条 CHANGES_REQUESTED（B1 provenance 筛查 / B2 吸收 main 解决 #203 双体系冲突 / B3 决策编号对齐），修复线 2026-09-23 启动。
- **#263 已合并**（2026-09-22 07:36，squash 03f413135）；ls-tree 现值抽查 4 文件与 head blob 一致，内容确认在 main。open 清单由此少一个。
- **#307**（E08-S2 sensor 平台集成测试 + isSignalSource parity 修复）为 09-23 新开 PR，交接时不在清单。
- **#276 合并后 main 预存破窗**：VanillaCensusLedgerGuardTest 3 例失败（守卫测试自身缺陷，非数据问题），#306 修复中；多个新 PR 验证报告引用同一基线失败。

## 2026-09-09 接班 captain 会话补充（PR 清理滚动队列）

- 治理执行：#250 关闭（superseded by #251）；issue #190 归入 P12-R02（已评论）、#191 归档政策落地（docs/topics/REPO-HOUSEKEEPING.md，提交 3c0a8b120）。
- PR #252 判定为污染重提交（350 文件/含泄漏临时文件与冲突标记），已关闭；其 f02/Sluice 内容重建为干净 PR #273：Sluice 统一 WATER_FAMILY 运行时展开（与 Bath 同构，四水等价、无产量系数）、电解水 7 行（含 plain water）进生成器输入 batch-003（23→30 条）；glm-5.3 内部预审 findings 全修；独立全量 gradlew test（core 1153/migration 296 等 1452 tests）+ build 全绿、runData 双跑幂等。状态：待双人外部审查，未合并。
- 新工作手册：docs/COORDINATION/PER-PR-TEAM-PLAYBOOK.md（每 PR 一短命团队、glm-5.3 内部预审、CLAIMS 准完成规则、子代理执行 + AgentTeams 仅作账本——本宿主 AgentTeams 成员 spawn 失效，见该手册 v1.2）。
- 后续队列（按 PR 号串行）：#253 → #255 → #258 → #263 → #264 → #268 → #269 → #271 → #272 → #205 → #206。

## 工具与系统（必读）

### Git MCP
本机配置两个 GitHub MCP 服务器（详见 ~/.dsh/AGENTS.md）：
- `mcp__github__*`（只读）：查 PR/issue/代码搜索，直接用
- `mcp__github-write__*`（可写）：创建/更新 issue、合并 PR、发评论——**调用前必须向用户说明并获得同意**
- 只读查询禁止用 github-write

### AgentTeams
本会话使用 AgentTeams 多代理协作（插件名 agent-teams）：
- 团队名 `agents-steam`：captain + impl-e03 + impl-f02-fix + reviewer + tester
- 成员只在「收到消息的 turn」干活，turn 结束即 idle——**每轮巡检需催促**
- 重要工作必须建任务（agent_teams_create_task）并显式给 task_id
- 验证/审查完成时 commandsRun/acceptanceResults 必须与任务原文逐字一致
- inScope 子树重叠会拒绝建任务——串行或文件级 inScope
- update_task 反复失败时：reassign 同人刷新 attempt，或 captain takeover
- **当前成员上下文已耗尽，建议新会话用子代理（subagent 工具）而非旧成员**
- 子代理完成后会自动通知 captain；需再启用时 send_message 唤醒

### stop-that-shit 技能（强制）
项目 AGENTS.md 中的 Mandatory scope-control skill——每个任务在规划前必须加载 `stop-that-shit:stop-that-shit` 技能。
- 分类模式：review/answer/monitor = 只读；change = 限制在请求结果范围内
- Stop Ladder：用户请求了吗？必要吗？有证据吗？不做会失败吗？
- 防止 scope creep、投机性重构、重复审计循环

### superpowers-zh 技能目录
仅在用户显式调用时使用（如 /chinese-code-review、/chinese-commit-conventions）：
- brainstorming、test-driven-development、systematic-debugging 等通用技能按需加载
- chinese-* 系列仅用户显式要求时触发

### wslc MCP（容器构建）

全局 AGENTS.md 已配置。**实测可用配置**（本项目验证通过）：

```
1. 创建容器（mcp__wslc__container_run）：
   image: "gt6-builder:21-jdk-node"
   command: "/bin/sleep"
   commandArgs: ["2147483647"]
   detach: true
   volume: ["E:\\src\\gt6-modern:/work", "E:\\src\\gt6-modern\\.gradle-ci-home:/home/gradle/.gradle"]

2. 首次使用需复制 gradle 到容器本地（Windows 挂载卷不支持 Gradle 文件日志）：
   container_exec: command="bash" commandArgs=["-c", "mkdir -p /tmp/gradle-home && cp -r /home/gradle/.gradle/wrapper /tmp/gradle-home/ && cp -r /home/gradle/.gradle/caches /tmp/gradle-home/"]
   （如报 immutable workspace 错误：rm -rf /tmp/gradle-home/caches/9.2.1/transforms /tmp/gradle-home/caches/9.2.1/groovy-dsl 后重试）

3. 执行构建（mcp__wslc__container_exec）：
   command: "bash"
   commandArgs: ["-c", "cd /work && GRADLE_USER_HOME=/tmp/gradle-home ./gradlew --no-daemon --no-watch-fs --console=plain :core:test 2>&1 | tail -20"]

4. 长时间构建用 nohup 后台 + 轮询日志（container_exec 有 30s 超时）：
   commandArgs: ["-c", "cd /work && GRADLE_USER_HOME=/tmp/gradle-home nohup ./gradlew ... > /tmp/build.log 2>&1 & echo PID=$!"]
   然后另一个 container_exec: commandArgs: ["-c", "tail -5 /tmp/build.log"]
```

**注意事项**：
- volume 用 Windows 路径 `E:\src\gt6-modern:/work`（wslc 自动翻译，不要用 /mnt/e/）
- command + commandArgs 必须分开传（command="bash" commandArgs=["-c","..."]）
- GRADLE_USER_HOME 必须在容器本地 ext4（/tmp/gradle-home），不能在 Windows 挂载卷上
- --no-watch-fs 必须（Windows 挂载卷不支持 inotify）
- 本地 JDK21 直跑 gradle 仍是备选（更简单但无容器隔离）

### superpowers 目录
`.superpowers/` 包含历史 handoff 文档和审查报告——入场手册在 `.superpowers/NEXT-SESSION-ONBOARDING.md`（部分内容已过时，以本文件为准）

## 项目

GT6 Modern：GregTech 6 → Minecraft 1.21.1 NeoForge 行为移植。
- pinned legacy：GregTech6/gregtech6 @ 3703e403
- AGENTS.md 为最高优先工作规范

## 当前 main 状态

**已回退到外部审查基线**（a928707a9 = 外部 PR #204 合并后），加上：
- 外部 mydanyi E04/F04（PR #265）+ F08（PR #266）已重新合入
- 知识文档已保全（PR #267）：CLAIMS / 25+ GAP-PLAN / DECISIONS D132-D149 / AGENTS.md 构建章节 / qa 脚本

main 不包含我们团队（agents-steam）写的任何代码——全部在分支上待外部审查。

## 治理规则（重要！）

**不再自主合并团队 PR。** 同团队 reviewer 不构成独立审查。所有团队代码 PR 需外部贡献者审查后方可合并。

## 分支代码清单（全部在远端，待外部审查）

| 分支 | 内容 | 规模 |
|---|---|---|
| p12-g08-beehives | G08 蜂域 S1-S5 + E09 多方块 S1-S5 + E08 portal + G03 探矿 + H02 C1-fourth + H03 S10 | ~5,000 行 |
| p12-f03-chem | F03 配方 934+ 条 + H03 纹理 1,197 台 + 材质注册 + schema | ~8,000 行 + 2,400 PNG |
| p12-h05-s2-material-names | H05 翻译键 1,329 + 术语扫描 + 326 形态审校表 | ~3,500 行 |
| h03-s3-textures | H03 S3 纹理 + E09 cherry-pick + S10 视觉 + S11 GUI | ~1,400 PNG |
| p12-e08-sensor | E08 cover + sensor | ~500 行 |
| p12-e06-battery | E06 电池/转换器纯核 | ~300 行 |
| h03-s2-state-channel | D145 状态视觉通道 | ~350 行 |
| p12-h02-visual-consolidation | H02 视觉整合 B0-C4 | ~5,000 行 |
| issue-183-feature-dedupe | Feature 去重 + C1-third | ~500 行 |
| issue-181/182/184/185/186/188-* | 各 issue 修复 | ~1,000 行 |

## Open PR（全部 open 待外部审查）

#252（F02）、#253（F03+H03 大）、#255（ISSUE-183）、#256-#264（各域）、#268（G08+E09 大）、#269（H05）

## 已完成的能力包

E03 ✅ | E06 S1-S3 ✅ | E08 S1-S3 ✅ | E09 S1-S5 ✅（GATE 解锁） | F03 batch-008~020 ✅ | G03 探矿 ✅ | G05 已覆盖 ✅ | G08 S1-S5 ✅ | H02 B0-C4+C1-fourth ✅ | H03 S1-S11（1,197/1,354 纹理）✅ | H05 S1-S3 ✅ | H06 19+ 截图+服务器验证 ✅

## 剩余工作（多数受依赖限制）

| 任务 | 阻塞 |
|---|---|
| E09 S6 builder wand | 无阻塞，可直接做 |
| E08 portal 红石/比较器中继 | 无阻塞 |
| H03 S10/S11 剩余 Screen 接入 | 逐张接入（布局契约已写入 provenance） |
| F03 Chem dynamic-handler 194 条 | 依赖 D086 DSL（P12-F08） |
| F03 Food 303 条 | 前置材质不足 |
| F03 Other/Furnace 998 条 | 依赖 D086 DSL |
| H03 43 台有据保留项 | chest=TESR / crossing=transport 视觉 / button=动态贴图 |
| H02 D136 材料 tint/overlay | 需 T127E 每材料建模拆分 |
| G09 门禁 | 依赖多域完成度确认 |
| E10 GUI/菜单 | 退出统一门 |

## AgentTeams

团队名：agents-steam
成员：impl-e03（implementer）、impl-f02-fix（engineer）、reviewer（reviewer）、tester（verification）
状态：全员空闲（多数上下文已耗尽，建议新会话使用新子代理而非旧成员）

## Worktrees

| 路径 | 分支 | 用途 |
|---|---|---|
| .wt/e03 | p12-g08-beehives | G08/E09 主开发 |
| .wt/f02 | p12-f03-chem | F03/H03 主开发 |
| .wt/h03-s3 | h03-s3-textures | H03 纹理 |
| .wt/h05-s2 | p12-h05-s2-material-names | H05 翻译 |
| .wt/test | p12-h06-real-client | 截图验证 |

## 环境要点

- 构建：本地 JDK21（`JAVA_HOME=C:\Program Files\BellSoft\LibericaJDK-21`）+ `GRADLE_USER_HOME=.gradle-ci-home`
- 或 wslc MCP 容器（全局 AGENTS.md 有配置，但路径翻译有问题，本地 JDK 更可靠）
- legacy 源：`E:\src\gt6-modern\.tmp\gregtech6-legacy`（sparse checkout @ 3703e403）或 `.wt/e03/legacy-reference/src`
- datagen 双跑第二次 written:0 = 幂等标准
- **提交流程**：`git status --porcelain | grep tmp` 零输出才能 push

## 已知问题

1. main 的 Gt6BlocksTest transport 资产断言失败（H02 C1-fourth 引入，干净 HEAD 复现）
2. lang coverage 曾漂移 14897 vs 14896（已在 H05 S3 修复，但部分分支可能仍有旧值）
3. legacy-reference 子模块在 worktree 中经常失效——用 `.tmp/gregtech6-legacy` 替代
4. PowerShell Get-Content|Set-Content 会折叠 Java 文件为单行——改 Java 一律用 edit 工具
5. G08 的 bumble_hive lang 键曾被直写 generated 文件——已在多个分支修复（补生成逻辑）
6. docs/DECISIONS.md 曾折行损坏 + 残留冲突标记 + 缺 D142-D149——已在分支 docs/decisions-repair 重建修复（D135/D138 为历史跳号；原 D137 双重使用，TSV loader 决策重编号为 D150，open PR #268/#253 合并时引用需对齐）


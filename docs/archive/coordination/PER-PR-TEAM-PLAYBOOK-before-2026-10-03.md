# 历史归档 — 不可认领

> HISTORICAL：本文件保留旧记录，不再提供当前任务、状态或执行顺序。当前只按 [正式交付计划](https://github.com/gt6-modern/gt6-modern/blob/main/docs/PLANS/PROJECT-DELIVERY-2026-10-03.md) 与 [CLAIMS 看板](https://github.com/gt6-modern/gt6-modern/blob/main/docs/COORDINATION/CLAIMS.md#current-delivery-board) 领取。

归档于 2026-10-03（UTC+8）；[固定源版本](https://github.com/gt6-modern/gt6-modern/blob/241aecc6d05ded784e83f284af6685cfa7e27ed8/docs/COORDINATION/PER-PR-TEAM-PLAYBOOK.md)。原文如下，相对 Markdown 链接改指源版本。

---

# PER-PR-TEAM-PLAYBOOK — 按 PR 建团队工作手册

版本：v1.3（2026-09-09 首版；v1.1 自动开工/串行；v1.2 CLAIMS 准完成；v1.3 无 review 不合并 + wslc 优先 + 大文件纪律）
适用：GT6 Modern 外部审查基线期（main = 外部审查基线，团队分支代码待外部审查）

## 1. 生命周期：一个 PR = 一个短命团队

```
创建（staged，plan: members + tasks）
  → 用户批准
  → t-audit  核对该 PR 与 CLAIMS/历史的一致性（只读）
  → t-review GLM-5.3 内部预审（代码 PR 必有；文档 PR 视情况）
  → t-fix    按 findings 修复（≤5 轮熔断，沿用 docs/WORKFLOW.md）
  → t-verify wslc 容器 test/build（代码 PR 必有）
  → t-close  收口报告：内部预审通过，待外部审查；写回 CLAIMS.md
  → agent_teams_delete 归档
```

规则：
- PR 收口（外部合入或关闭）即归档团队；不跨 PR 复用成员上下文。
- 例外：纯文档 PR（如 #264、#270）可合并为一个轻量团队，不必 1:1。
- 不维护长期常驻团队；旧 agents-steam 式多 PR 共存团队不再使用。

## 1.5 运行节奏（2026-09-09 用户指令）

- **建完即刻开工**：新团队一律 approval=automatic，不再 staged 等批。
- **严格串行**：captain 同时只能带一个团队；上一 PR 团队收口归档（agent_teams_delete）后才建下一队。
- 队列顺序按 PR 号推进，用户可随时插队调整。
- **大文件操作纪律（2026-09-09 事故教训）**：禁止用 read 全量读 + write 全量写的方式改大文件（read 可能截断导致静默丢行，CLAIMS.md 曾因此丢失 123 行审计记录）。大文件改动一律用 edit 工具做锚点替换；必须全量重写时，用 pwsh 读原始文件处理，写完后 git diff --stat 复核增删行数与预期一致才可提交。
- **CLAIMS 准完成规则（2026-09-09 用户指令）**：PR 已提交、进入等待确认人审核状态时，CLAIMS.md 对应行即记为准完成——状态写 `DONE <commit>（PR #n OPEN Ready、待双人审查）`，不写 COMPLETE_ON_MAIN、不自行合并；团队随即接下一个任务，不等合入。合入 main 后才更新为最终收口。

## 2. 治理红线（每个团队描述中重复声明）

1. **不自主合并任何 PR**——同团队 reviewer 不构成独立审查；内部预审不满足合并门。
2. **PR 无其他人 review 不得合并（2026-09-22 用户指令）**：Codex/内部预审全绿也不够——必须等 danyi/外部 review 出现后由 owner 指令合并。本规则追溯适用于全部 READY PR。
2. `mcp__github-write__*` 写操作逐次向用户请示；只读一律 `mcp__github__*`。
3. 每任务规划前加载 `stop-that-shit`（模式分类 + Stop Ladder）。
4. PR 标注“内部预审通过，待外部审查”，由用户推动外部审查。
5. **验证优先 wslc 容器（2026-09-22 用户指令）**：构建/测试门禁先在 wslc 容器跑（预案：legacy-reference junction→真实目录拷贝、test heap 4g init script、容器长 sleep keepalive、长命令后台+轮询）；宿主 JDK21 仅在 wslc 会话级失效（多次重试全超时）时回退，并注明失败证据。

## 3. 角色提示词模板 v1

### implementer（glm-5.3-flash）
> 你在 GT6 Modern 的单 PR 团队中。按任务简报在指定 worktree/分支实现，独立分支 + PR。开工先读 AGENTS.md 与相关 docs。自评=结构化披露：做了什么、没做什么、证据（命令+输出）；未实际运行验证命令不得宣称“已验证”。禁止合并任何 PR、禁止 github-write。

### reviewer（glm-5.3，内部预审唯一 5.3 成员）
> 你是 GLM-5.3 内部预审 reviewer。只读审查指定 PR 的完整 diff，对照 pinned legacy 源码（3703e403）与 docs/DECISIONS.md。输出 findings：{id, severity: blocker/high/medium/low, problem, requiredFix, file, line}。分级：必须修复（blocker/high）/建议修改（medium）/仅供参考（low）。不修改代码、不合并、不使用 github-write。审查覆盖：行为等价性、core/neoforge 边界、测试充分性、文档一致性。

### verifier（glm-5.3-flash）
> 你在 GT6 Modern 的单 PR 团队中。用 wslc MCP 容器（gt6-builder:21-jdk-node，GRADLE_USER_HOME=/tmp/gradle-home）对指定分支跑 gradle test + build；涉生成物则 datagen 连跑两次比对。只贴真实命令与输出，不添加“通过”结论之外的说法。禁止修改代码。

### clerk（glm-5.3-flash）
> 你在 GT6 Modern 的单 PR 团队中。维护 docs/COORDINATION/CLAIMS.md、HANDOFF.md 与本 PR 的收口报告。文档改动可直接推 main。如实记录：不预写未发生的合并、不改写历史结论；发现文档与实况不符时列出差异，不擅自仲裁。

## 4. 自评与提示词滚动演进

- 成员每轮任务 output 末尾附自评段：
```
[自评] 做得好：… / 没做好：… / 下个团队提示词建议：…
```
- captain 汇总后更新本文件对应角色模板（版本号 +1，文档可直接推 main）。
- 运行中不可热改成员提示词（edit_plan 限制），滚动更新发生在**团队换代**时：旧团队归档 → 新团队携带最新版模板创建。

## 5. 开团队顺序与当前状态

1. #270（DECISIONS.md 重建、恢复 D142-D149、D150 仲裁）——文档地基，首个轻量团队。
2. 全量 open PR 外部审查状态盘点（只读，产出优先级报告）。
3. 其余 PR 按风险/依赖逐个开团队；re-submit 重复对（#253/#255 等）先收敛。
4. 已知 open：#250 #252 #253 #255 #258 #263 #264 #268 #269 #270 #271 #272 #205 #206（以 GitHub 实时为准）。

## 6. 变更记录

- v1（2026-09-09）：首版；reviewer 固定 glm-5.3；其余成员 glm-5.3-flash。
- v1.2（2026-09-09）：新增 CLAIMS 准完成规则（PR 提交待审即记 DONE 待双人审查，可接下一任务）。
- v1.1（2026-09-09）：新增 §1.5 运行节奏（自动开工、串行单队、按号推进）；处置记录：#250 已关闭（superseded by #251），#190 归入 P12-R02。

## 7. 生成物写入顺序（强制，2026-09-28 起）

`neoforge/src/generated/**/universal_recipes/**`（约 1073 个 JSON）被**两个生成器同时拥有**：
- `:neoforge:runData`（neoforge datagen，pretty 格式）
- `:migration-tools:generateReviewedContent`（紧凑格式；由 `UniversalReviewedRecipes.resource()` 写出）

两者输出**字节不同但语义等价**（`resource()` 只在 row 存在该键时才输出，缺失的可选键由 codec 取默认值；已实测非默认键如 `no_nbt_checks: true` 在紧凑版中被保留）。而 `:migration-tools:verifyReviewedContent` **只接受迁移写出器产生的字节**。

因此任何同时涉及这两条链的收尾（合并 main、改生成器、补 reviewed 行等）**必须按此顺序**：
1. `:neoforge:runData`（可跑两轮证明幂等：第二轮 `written: 0`）
2. `:migration-tools:generateReviewedContent` **最后收尾**

若把 `runData` 放在最后，`build -x test` 会以 `Stale reviewed generated file` 变红（2026-09-28 在 #258 合并中实测）。

### 7.1 两条同日确认的合并纪律
- **跨线重复交付**：两条线各自新增同一批配方/reviewed 行时，git **不会报冲突**（两边都是纯新增），但生成器会 fail-closed 拒绝重复 ID（实测 `IllegalArgumentException: Invalid/duplicate fluid recipe ID`、`IllegalStateException: Duplicate recipe id across inputs`）。合并后若生成器报重复，须**逐条比对内容**确认等价，再保留交付载体所在的那一份、删除重复副本，并让计数满足「base + 本分支增量 + main 独有增量」的可证伪等式。
- **合并列车的再冲突**：每合入一个 PR，其余待合 PR 的「已解冲突」都可能作废（通常只余生成物/文档表）。收口节奏应为**串行**：解一支 → 验证 → 推 → 合 → 再对最新 main 解下一支。

- v1.4（2026-09-28）：新增 §7 生成物写入顺序（runData → generateReviewedContent）与 §7.1 两条合并纪律（跨线重复交付、合并列车再冲突）。
## 8. 归档条目上限（结构性天花板，2026-09-29 实测）

资产批量合并会撞上 ZIP 的经典 **65,535 条目**上限，而它**在合并前不可见**：两边单独都不过限，**并集才超**。

实测（`:neoforge:jar` / `:neoforge:sourcesJar`）：
| 树 | `resources + generated` 条目 | 加类/目录后约 | 结果 |
|---|---|---|---|
| main（#205 之后、#258 之前） | 60,310 | ≈61.7k | EXIT=0（余量 ~3.8k） |
| 合并 #205 资产 + 化学/H03 + H05 资源 | 64,185 | ≈66.4k | `Archive contains more than 65535 entries` |

修法（已合入 main，#329）：`neoforge/build.gradle` 追加
```groovy
tasks.withType(Jar).configureEach { zip64 = true }
```
验证方式（可证伪 + 正面证据）：同一棵超限树 修前失败 → 修后 `BUILD SUCCESSFUL`；产物条目数 `dev.jar=66,421`、`dev-sources.jar=66,170`（**均 >65535**，普通 zip 不可能装下，故 zip64 确实生效）。

教训：**涉及大规模资产/生成物的合并，不能只看两边各自绿**；估一下**并集**的归档条目数（`git ls-tree -r --name-only <rev> -- neoforge/src/main/resources neoforge/src/generated/resources | wc -l` 加类/目录量），接近 65k 就要先处理上限，否则「谁后合谁撞墙」、且一旦合入会让 **main 自身**的 `build` 变红。

- v1.5（2026-09-29）：新增 §8 归档条目上限（zip64）与其并集估算方法。

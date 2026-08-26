# 多 Agent 协调协议（CLAIMS）

适用于多个独立 agent（可能异地、不同 harness）并行开发本仓库的场景。CLAIMS 是最小跨 agent 协调面；硬约束包括认领广播、writer 席位/生命周期、隔离边界、heartbeat/安全转交与串行集成顺序，其余证据由 git 历史与 PR 流程承载。

## 四条规则

1. **开工前认领**：在 `CLAIMS.md` 表中追加一行并 push；除任务/分支/agent/日期外，双席试点行的 Note 必须含 `controller`、`seat=A|B`、`base`、`primary`、`shared-owner`、`order=A->B`、`heartbeat=<ISO-8601>`、`branch-deadline=<ISO-8601>`。若远端已有他人认领同任务，改为协商或换任务——**先到先得，以远端 CLAIMS.md 为准**。
2. **生命周期更新**：状态依次使用 `IMPLEMENTING` / `IN_REVIEW` / `FIXING` / `MERGE_PENDING`；这些状态全部占用 writer 席位。只有产品 PR 实际合并后的 `DONE <merge-sha>`、`ABANDONED`，或记录 writer 已停止且 exact HEAD 已冻结的真正无 writer `PAUSED` 才释放席位。把任务转交给 successor 时，必须在同一远端协调更新中直接保持为新 owner 的 `FIXING`，不得经过释放席位的中间状态。开 PR、首次提交完成或等待 review 都不释放席位。
3. **约束内自主**：满足认领、席位、隔离、heartbeat、共享面所有权和串行集成约束后，任务选择、批次划分、实现方式由各 agent 自行安排（仍须遵守 `AGENTS.md` 与 `docs/WORKFLOW/CONVENTIONS.md`）。
4. **两席试点上限**：同一 controller 最多同时持有两个占用中 implementer/fixer 席位；每席使用独立 branch/worktree/scratch/cache/container prefix。两个任务的主要写面不得包含同一个 generator、全局 ledger 或 registry；main 一次只集成一个 PR，后合并方负责在实际 merge commit 上重算共享生成物并重新过门禁。模型分层与自动合并条件见 `docs/WORKFLOW/WORKFLOW.md`。

## 认领表格式

| Task | Agent | Branch | Status | Claimed | Done | Elapsed | Note |
|---|---|---|---|---|---|---|---|
| GOV-PARALLEL-2 双实现者试点治理 | codex-sol-high-governance | agent/codex/gov-two-implementers-pilot | ACTIVE | 2026-08-27 | — | — | 仅修改工作流/角色规则；提案：最多 2 个 Terra medium implementer/fixer + Sol high 独立审查/串行集成 + 全部门禁后自动合并；本治理 PR 自身须由 owner 审核，不得自动合并，不认领或启动实现任务 |
| T127E-CRUSHER-KU-P4 一阶 Crusher 并行四路 + KU push→pull 完成门 | codex-terra-a | agent/codex-terra-a/t127e-crusher-ku-p4 | DONE 99ccce83（PR #12） | 2026-08-27 | 2026-08-27 | ~2h（R4 fresh fixer；多轮独立审查） | local two-writer pilot；controller=codex-sol-root；seat=A；base=bd2683e4b555f0b6af58d63f1c52a1618cb285f3；reviewed-head=3f6b90ea；product/test=a6585a73；remote test 637/0/0 + separate build 48 tasks；MERGE_READY 0C/0I/0M/0⚠；merge=99ccce83；primary=core machine/energy + NeoForge Crusher BE/storage/tests；shared-owner=controller（CLAIMS；parity 集成后统一回填）；order=A->B；排除 registry/datagen/global ledger/docs DECISIONS/LEGACY_MAPPING 与其它 Crusher tiers |
| T127D-ITEM-PIPE-SIDES Brass item pipe 六面输入/输出四态 | codex-terra-b | agent/codex-terra-b/t127d-item-pipe-sides | DONE 6d4d8a26（PR #13） | 2026-08-27 | 2026-08-27 | ~2h15m（latest-main 集成 + R5 修复；两轮独立审查） | local two-writer pilot；controller=codex-sol-root；seat=B；base=bd2683e4b555f0b6af58d63f1c52a1618cb285f3；validated-base=ccfd13c5；reviewed-head=a44258aa；original product/test=51433e49；remote test 699/0/0 + separate build 48 tasks；MERGE_READY 0C/0I/0M/0⚠；merge=6d4d8a26；primary=NeoForge transport/BrassItemPipe* + 专属 tests；shared-owner=controller（CLAIMS；parity 集成后统一回填）；order=A->B；空手临时代替 monkey wrench，cover 优先；排除 restrictive/catalog/registry/datagen/global ledger/docs DECISIONS/LEGACY_MAPPING |
| T127G-W-A 大矿脉主世界批（31/41，余额 9 异维度待裁定） | dsh-glm-main | （历史 main 直推；分支纪律自此表更新起生效） | DONE 2c4f993 | 2026-08-23 | 2026-08-23 | ~1d | 子树：core materials/、migration reviewed/、neoforge worldgen；Task 3+4 两批 |
| T127G-W-F2a 原版粘土矿坑 | workbuddy-senior-dev | workbuddy-t127g-w-f2a-clay-pit | DONE d3609da, PR #2 | 2026-08-23 | 2026-08-23 | ~2h | 认领提交 e527ac4；仅迁 pit.clay.vanilla；独立 clay-pit Feature/测试；独立 verifier APPROVED |
| T127G-W-F2b 主世界彩色粘土矿坑（brown/yellow/blue/white） | codex-gpt5 | agent/codex-gpt5/t127g-w-f2b-colored-clay-pits | DONE 7dd9fac4（PR #10 merged 430775e9；独立复审 R3 APPROVED 0C/0I/0M） | 2026-08-26 | 2026-08-26 | ~4h20m（3 修复轮，含 PR #6 后集成） | 复用 W-F2a 48×48/1÷320/七层语义，四条默认启用注册各自独立盐；补齐现代块身份、四球掉落、资源与确定性测试；不含默认关闭 red、PFAA 四条及 Nether PR #8；组合树 610 tests 全绿、runData 第二轮零写入；复审报告 `.superpowers/sdd/t127g-w-f2b-colored-clay-pits/task-f2b-review-r3.md` |
| T127G-W-C 基岩矿批（47 固定：GEN_FLOOR 34 + 纯异维度 13） | dsh-glm-main | （历史 main 直推） | DONE 2c4f993 | 2026-08-23 | 2026-08-23 | ~3h | Task 5（D091）：GEN_FLOOR 无条件 33 条；余额：HEX 1 + 异维度 13 + Nether 隶属 + 地板方块/指示花延后 |
| T127G-W-B 小矿石批 | dsh-glm-main | （历史 main 直推） | DONE 2c4f993 | 2026-08-23 | 2026-08-23 | ~4h（3 修复轮） | Task 6（D092）：57 条 = 37 固定 + 20 GEN_GEMS 旗标（含 peridot，id 升序）；余额：~41 未注册旗标材料 + 23 条件门控 + 异维度延后 |
| T127G-W-F 岩层首批 | dsh-glm-main | agent/dsh-glm/t127g-w-f | DONE 0c0134e, merged f22f9d6→main | 2026-08-23 | 2026-08-23 | ~6h（1 修复轮） | Task 7：Overworld 岩层本体 8 岩型（D093），噪声对拍 200k 零 bit 差归档 qa/；StoneLayerOres 244 条剥离 Task 8；分支纪律+PR 合并流程首战 |
| T127G-W-F1 主世界地表岩石 | codex-gpt5 | agent/codex-gpt5/t127g-w-f1-surface-rocks | DONE d05bbc6, PR #3 | 2026-08-24 | 2026-08-24 | ~2h（2 修复轮） | 子树：core worldgen、neoforge block/worldgen/resources/tests；仅迁 `overworld.rocks` 及载荷/拾取语义；merged c9c69e6；独立 verifier APPROVED |
| T127G-W-F2 StoneLayerOres 赋矿批（Task 8，D095） | dsh-glm-main | agent/dsh-glm/t127g-w-f2 | DONE 8b47354（待 verifier→PR） | 2026-08-24 | 2026-08-24 | ~7h | 认领 afa4421；子树：core material/worldgen、neoforge worldgen/registration/data/tests；切片：DEEPSLATE 36 无条件 + 双端点已迁界面矿 11 线/9 对，156 层内矿延后；digest `aeef3caf…`，差分 +146,285/−2,052 闭合 230,694 |
| T127G-W-F3 岩层余额 + W-E 泉（Task 9） | dsh-glm-main | agent/dsh-glm/t127g-w-f3 | DONE fcc6903（1 修复轮 I-1/I-2，merged 6440397） | 2026-08-24 | 2026-08-24 | ~9h（1 修复轮） | 认领 04defb5；切片：19 条余额层 + 71 内联 site + 5 新材料（D096）；泉 7 条 body-only（TE 延后）；fix 后 digest `9dc3799f…`（352,806 矿石 + 3,336 泉体），差分 +135,804/−10,783 对 fb1a205 基线精确闭合 356,142 |
| T127G-W-G/H 树木植物原木 + 河流沼泽海洋装饰（Task 10） | dsh-glm | agent/dsh-glm/t127g-w-gh | DONE 717d48a（待 verifier→PR） | 2026-08-24 | 2026-08-24 | ~9h | Overworld 全量 22 条（树 9/原木 4/植物 3/水域 6）+ 34 装饰方块；D097；审计 digest 970d9167…，差分 +103,819/−0 闭合 459,961；简报「16 变体砂」勘误为 3 | Overworld 全量 22 条（树 9/原木 4/植物 3/水域 6）；子树：core worldgen、neoforge block/worldgen/data/tests；TC 花 5 条 PHASE_13 不做 |
| T127G-W-CLOSEOUT 条件门控矿 + 延后项收口裁定（Task 11） | dsh-glm | agent/dsh-glm/t127g-w-closeout | DONE 7f921d4（待 verifier→PR） | 2026-08-24 | 2026-08-24 | ~5h | 认领 f4f4376；账本 migration/generated/t127g-deferred-adjudication.json 217 条（MIGRATED_NOW 6 / DEFERRED-MATERIAL 48 / DEFERRED-MACHINE 12 / PHASE_13_COMPAT 151，D098）；实现仅 6 条 MIGRATED_NOW（nikolite + 5 GEN_GEMS，小矿 57→63）；AncientDebris 门控反转裁定 parity-by-absence；审计重基线 digest 1e5c265f…（+781 矿石）|
| T127G-W-I1 下界小矿石宿主批（Niter/Efrine/Cinnabar） | codex-gpt5 | agent/codex-gpt5/t127g-w-i1-nether-small-ores | DONE 485eb1bc（PR #6 merged 270ddde9；2026-08-26 dsh-deepseek 独立三重核对 APPROVED 0C/0I/1M，报告 .superpowers/reviews/pr6-review-2026-08-26.md） | 2026-08-25 | 2026-08-25 | ~1.5h（4 轮独立审查，3 修复轮） | D099；3 条纯 Nether 小矿、Efrine、exact netherrack 宿主/资源/固定种子 6,975；remote Docker 48-task build green；review round 4 APPROVED（0 C/I/M）；不含下界基岩矿、泉、岩石、蜂巢、装饰及其他维度 |
| T127G-W-I2 下界基岩矿批（纯 Nether 6 + GEN_FLOOR 33 隶属） | dsh-glm | agent/dsh-glm/t127g-w-i2 | DONE 56a85ade（PR #7 merged ef7dbbfa；独立复审 R3 MERGE_READY 0C/0I/0M） | 2026-08-25 | 2026-08-26 | ~1d（3 集成修复轮） | D100：39 条 Nether 基岩矿、exact-Netherrack normal/small 宿主、trail 水线 31、双维 fail-closed 审计；已集成 W-I1/PR #6 `485eb1bc`、F2b/PR #10 `7dd9fac4`；exact-final 629 tests、runData 第二轮零写、300 秒客户端验收及 Overworld/Nether/baseline 双跑审计均通过 |
| T127G-W-I3a 下界红粘土+石英散布+熔岩泉（nether.clay.red / nether.netherquartz / nether.fluid.lava） | dsh-glm | agent/dsh-glm/t127g-w-i3 | DONE bd9ae46a（PR #8 merged cdc6691b；独立复审 R2 APPROVED 0C/0I/0M） | 2026-08-25 | 2026-08-26 | — | 三条注册及精确 modifier 顺序（bedrock→clay→quartz→lava spring→small ores）；生产 BlockState 身份与 mutation 测试闭合；exact-final 650 tests 全绿、runData 第二轮零写入、300/300 acceptance 及同 HEAD Nether/禁用三 modifier 基线通过；NetherCrystals 与 nether.rocks 留给 W-I3b |
| T127G-W-I3b 下界地表岩石批 + NetherCrystals 裁定 | dsh-glm | agent/dsh-glm/t127g-w-i3b | DONE 7f8cbf27（PR #9 merged 2aa5bd9f；独立复审 R2 APPROVED 0C/0I/0M） | 2026-08-25 | 2026-08-26 | — | production-used scheduler/place trace 与真实 block lifecycle mutation 证据闭合；exact-final 676 tests、300/300 acceptance、同 HEAD Overworld/Nether final + 单 modifier 禁用基线四审计全绿，Nether 完整差分唯一 `+508 gt6modern:nether_rock_indicator`；NetherCrystals 以 12-family/1500 exact-one-neighbor 双阻塞裁定 DEFERRED-MATERIAL |
| T127G-W-END End 维度批（小矿 End 隶属 9 + 大矿脉 End 隶属 5 + endstone 载体） | dsh-deepseek-impl-end | agent/dsh-deepseek/t127g-w-end | ACTIVE | 2026-08-26 | — | — | 预声明 D103（End Y verbatim 裁定；end.bumblehives 1 条随生物域延后）；子树：core material/worldgen、neoforge registration/worldgen/data/tests、migration/generated/t127g-deferred-adjudication.json |
| T127G-W-J/W-K GT6 自有维度 center.* 裁定 + DungeonGT 结构裁定/迁移 | dsh-deepseek-impl-wj | agent/dsh-deepseek/t127g-w-jk | ACTIVE | 2026-08-26 | — | — | 预声明 D104（center 5 条默认 F 裁 INTENTIONAL_DROP；DungeonGT 补账本条目并裁定延后）；与 W-END 的 D103 不冲突；子树：tools/migration、migration/generated/t127g-deferred-adjudication.json、docs/DECISIONS/LEGACY_MAPPING |
| T127G-W-B/W-C/W-F 等其余批次 | （开放认领） | agent-remote/* | — | — | — | — | 见 docs/reports/T127G_RECCE_2026-08-23.zh_CN.md 批次表 |

- Task：建议带任务域标识（T 任务号或勘察批次号），自由粒度但需可辨识边界；
- Agent：稳定标识（区分异地 agent）；
- Branch：认领时声明，产出只进该分支；
- Status：试点新行使用 `IMPLEMENTING` / `IN_REVIEW` / `FIXING` / `MERGE_PENDING` / `PAUSED <head>` / `DONE <merge-sha>[, PR #n]` / `ABANDONED <reason>`；转交后的当前状态仍是占席的 `FIXING`，转交历史写入 Note；历史 `ACTIVE` 行按下述过渡规则处理；
- Claimed / Done：认领日 / 完成日（精确到日即可，同一日内多批可加小时）；
- Elapsed：Claimed→Done 跨度（含修复轮次数可注记，如 `~4h（3 修复轮）`）——用于识别长挂任务（超过 2 天的 ACTIVE 值得在 issue 里催办或协商接管）。

## Heartbeat、失联与安全转交

- 新 claim 的远端任务分支须在认领后 **4 小时**内出现；占用中的席位至少每 **24 小时**更新一次 ISO-8601 heartbeat 和远端 exact HEAD。
- 分支逾期或 heartbeat 逾期只会把任务标为 `STALE_CANDIDATE`，**不会自动释放或授权接管**。通知 claimant 后进入 **24 小时 owner grace**；只有 owner 明确写入 `ABANDONED`，或授权下述原子转交，才能换人。
- 转交/替换 fixer 时，controller 必须先停止并撤销旧 writer identity/session 的写能力、冻结旧远端 HEAD；再以**同一远端协调提交**保留原 seat，把 Agent/Branch/base/heartbeat 改成 successor，并将当前状态直接写为占席的 `FIXING`，Note 记录 `transferred-from`、`frozen-head` 和新资源租约。更新 push 成功且 successor 重读远端行确认 `FIXING` 占席后，才把重新租约的 branch/worktree/cache 交给它；整个过程没有可被第三任务认领的空席。
- 本治理规则生效前已有的 `ACTIVE` 行视为 `ACTIVE_NEEDS_CONFIRMATION`：不得自动纳入双席试点，也不得因远端分支不存在而接管。owner 必须逐行确认、转交或放弃并补齐 controller/seat/base/heartbeat/order 后，试点才能 dispatch。

## 冲突与边界

- **认领冲突**：以远端 CLAIMS.md 的时间序为准；后来者让位。
- **DECISIONS 编号**：D0xx 编号在合并时由**后合并方**让位重编号（时间序：远端先合并者保号）；认领时若预计新增决策，可在 Note 列预声明编号，减少撞号。
- **子树重叠**：认领时 Note 列声明主要改动子树（如 `migration-tools/`、`neoforge/src/.../worldgen/`）；跨子树小改动允许，大重叠应拆任务；同一测试文件追加断言是常见轻冲突，合并时两侧保留。
- **集成**：main 只通过 PR 合并。PR 至少经过一次独立审查（自审不算）——本仓 agent 可互审，或人类审。
- **账本**：各自会话的 SDD 账本不入库；跨 agent 可见的进度以 CLAIMS.md + commit 历史为准。

## 入场清单（新 agent 接手）

1. clone 本仓库 + `git submodule update --init --recursive`（legacy-reference 只读参考，rg 查证必需）；
2. 读 `AGENTS.md` → `docs/README.md` → `docs/WORKFLOW/WORKFLOW.md` + `CONVENTIONS.md`；
3. 看 `docs/PORTING_PLAN.md` 找任务，或按 `docs/reports/` 最新勘察报告选批次；
4. 认领（规则 1）→ 开工。

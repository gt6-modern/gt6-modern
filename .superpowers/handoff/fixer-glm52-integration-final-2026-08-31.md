# fixer-glm52 — 串行集成收官（stone-rem + 流体 + 链尾）— 2026-08-31

## Goal
批量集成 mydanyi（agent/codex-sol）与我方链（agent/dsh-glm）的 T128 系列 PR：每条 merge origin/main → 冲突按生成器收敛 → 测试绿 → push → captain 合并。

## Current Progress
- **stone-rem 组 7/7 全部 MERGED**：101 chalky(93ce242b)、103 diorite(e75effb2)、105 basaltic(89af5ec4)、106 andesite(e77f674f)、108 limestone(cfcaea88)、109 schists(a146481d)、110 granites(eb8ea4b5)。stone-layer 计数演进：29→47 层；adjudication site-remainder 锁 94→76（94−18：chalky6+diorite1+basaltic5+andesite1+limestone4+granite1）；子组 other-loader 69→51；byRuling 恒 30/47/129。
- **流体组 8/8 全部 MERGED**：145 b(667e8b6b)、146 c(3febe9c2)、147 d(005ae801)、149 f(87efd240)、150 g(1b21067e)、151 h(08359003)、152 i(d213cda4)、153 j(7da3618b)。模式：semantic-coverage ledger/summary + t128-triage 生成器收敛。
- **59 链尾就绪待合**：HEAD=8146c086。关键教训见 What Didn't Work。
- 131-143 资产/审计 13 条审查（12 APPROVED + #132 flag）此前完成；134-143 集成由 b 承担。

## What Worked
- 通用脚本流水线：.tmp/take-main.py（冲突取 main 侧+数字 bump）、.tmp/resolve-doc-conflicts.py（表格两侧保留）、.tmp/resolve-stone-rem.py（stone-rem 计数一体化）。
- 生成器收敛口诀：generateSemanticCoverage + generateT128Triage 必须 **--rerun-tasks**（up-to-date 缓存陷阱：普通调用不落盘，会造成"假收敛"）。
- 计数先验算后实测：crash-reports 的 "Expected X found Y" 与 test-results XML 的 expected/was 是最快的校准来源。
- commit 后必须重跑生成器验证零 diff（commit 前的 M 可能是首跑归一化）。

## What Didn't Work
- **最大误判（已纠正）**：59 早轮集成时把分支旧 tracked 账本里的 TRIAGE-2 行当成真实 main 状态，报了"D123 vs TRIAGE-2 冲突"并临时改写了 r5 金样。真相：main 语义账本 center 类是 UNREVIEWED，本 PR 的 013 批经重生成后 machineDecisions 正确给出 CANDIDATE_INTENTIONAL_DROP（d123 规则）——作者金样原样通过。教训：冲突解决时取的"main 侧"若来自分支残留 tracked 生成物，必须用 git show origin/main:<path> 直接核验真实 main，不能信工作区。
- 并行竞态：b 的资产组与我并行合并导致多次连锁冲突与 push 被拒（69/70 被作者超越后 reset --hard 弃本地）；动手前先 fetch + merge-base --is-ancestor 检查。
- 精确计数金样在并行合并下必然漂移（110→686→750），改 growth-only 下限断言。

## Next Steps
1. #59 待 captain 合并（HEAD 8146c086，验证齐全）。
2. 中心类 D123 终态落账（语义侧 INTENTIONAL_DROP resolution）与 endium D122 语义侧落账仍是后续批的正当工作（本 PR 只给 CANDIDATE_ 机判）。
3. .tmp/wt-int 与 .tmp/wt-t128r3 worktree 可回收。
4. b 的资产组（134-143）集成由 b 继续，模式同流体组。

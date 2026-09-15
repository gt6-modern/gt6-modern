# Handoff — implementer-glm52-a / t23 (T128-CANDIDATE-REVIEW-1) / 2026-08-31

## Goal
审计 t17 四类机判规则（每类抽 20，>95% 门槛）并把 MODERN_REPLACEMENT 241 条转正入 ledger 终态；PHASE_13 128 留下批。

## Current Progress
- 分支 agent/dsh-glm/t128-candidate-review-1（commit c495588d，stacked 于 t17 分支 9ee1647c，PR #53 未合并），PR #57 已开未合并（base=agent/dsh-glm/t128-ledger-prep，#53 合后改 main）：https://github.com/gt6-modern/gt6-modern/pull/57
- CLAIMS 行 ad59a672 已推 main。审计报告：.superpowers/reviews/t128-candidate-review-1.md
- 审计结果（seed 20260831）：recipe-map 20/20、texture 文件面 40/40、texture 语义面 20/20、adjudication 20/20、foreign-package 11/11 全量——全部 100%，无需修规则。
- 转正：migration/resolutions/012-t128-modern-replacement.json（241 条，decision T128-TRIAGE-1，target/证据/测试三锚定）；ledger UNREVIEWED 21,940→21,699、MODERN_REPLACEMENT 35→276；triage 重生成 machineDecided 380→139，CANDIDATE_MODERN_REPLACEMENT 清零。
- 守卫：T128CandidateReview1Test（241 行批次/21,699 计数/候选清单无残留/PHASE_13 128 不动）。
- 验证：test build 双跑绿（5m42s/1m05s）、runData 双跑零 diff。

## What Worked
- 审计先程序化（legacy 文件存在、RM.java 行定位、目录符号命中、账本映射一致），再人工读少量样本语义——快且可复现。
- resolutions 批次由 python 从 triage 机读生成（241 条零手写），符合「全部须有锚定证据」。
- stacked PR（base=t17 分支），#53 合并后 gh pr edit --base main 即可（GitHub 支持改 base）。

## What Didn't Work
NaN

## 追加：基线核对（captain 提示后实测）
- 实测 #53/#55/#57 全 OPEN 未合并；t23 已按建议 stacked（c495588d，PR #57 base=t17 分支），当前计数自洽。
- 若 #55 先合并：t127g 账本 3 行翻转（MIGRATED_NOW 27→30）→ t23 分支需 merge main → 重跑 generateSemanticCoverage+generateT128Triage → 同步 T128CandidateReview1Test 三处计数（UNREVIEWED 21,699 不变 / MODERN_REPLACEMENT 276 不变 / CANDIDATE_PHASE_13 128→125，CANDIDATE_MIGRATED 6→9，machineDecided 139→142）→ push 同分支。

## Next Steps
1. PR #57 等 #53 合并后改 base 为 main，一起走复审；若打回按流程同分支修。
2. 下一批（T128-CANDIDATE-REVIEW-2）：处理 PHASE_13_COMPAT 128 + MIGRATED 6 + INTENTIONAL_DROP 5（adjudication 映射已审计 100%，转正走同样 resolutions 路径，decision 换 T128-TRIAGE-2）。
3. T128CandidateReview1Test 的 21,699/276 计数锁在下批转正时需同步更新。
4. .tmp/wt-t128r worktree 保留至 PR #57 合并；勿删。

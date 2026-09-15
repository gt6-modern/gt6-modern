# Handoff — implementer-glm52-a / t26 (T128-CANDIDATE-REVIEW-2) / 2026-08-31

## Goal
PHASE_13_COMPAT 128 条机判候选审计后转正入 ledger 终态（第二批）；MIGRATED 6 + DROP 5 留第三批。

## Current Progress
- 分支 agent/dsh-glm/t128-candidate-review-2（commit 52191273，stacked 链 t17←t23←t26），PR #58 已开未合并（base=t23 分支）：https://github.com/gt6-modern/gt6-modern/pull/58
- CLAIMS 行 1f24aff1 已推 main。
- 审计（seed 20260832）：adjudication 映射 PHASE_13 候选 20/20（裁定方向+symbol 一致+底层人工裁定行带理由）；foreign-package 11 条沿用 batch1 全量普查。全 100%。
- 转正：resolutions/013-t128-phase13-compat.json（128 条，decision T128-TRIAGE-2，证据锚定 T127G 账本行或 pinned 异维度类路径）；ledger UNREVIEWED 21,699→21,571、PHASE_13_COMPAT 298→426；triage machineDecided 139→11（仅剩 CANDIDATE_MIGRATED 6 + CANDIDATE_INTENTIONAL_DROP 5）。
- 守卫：T128CandidateReview2Test（128 行/21,571/PHASE_13 清零/6+5 余量）；T128CandidateReview1Test 前向敏感锁松弛为不可变 241 行+上限（测试内注明）。
- 验证：test build 双跑绿（7m47s/1m23s）、runData 双跑零 diff。

## What Worked
- 批间演进：后续批次会让前批计数锁过期——本批把 batch1 测试的计数断言改为不可变锁+上限，第三批照此模式改 batch2 测试（21,571/426/11 → 上限或删除，保留 128 行不可变锁）。
- PHASE_13 转正证据模板：「T127G 账本行 X（category, legacy ref）已裁定 PHASE_13_COMPAT 带记录理由；本行将该人工裁定镜像入 T128 ledger 终态」。

## What Didn't Work
- 无重大翻车；stacked 三层链注意 PR 合并顺序 #53→#57→#58，逐个改 base。

## Next Steps
1. PR #58 等复审（链序 #53→#57→#58，合并后逐层改 base/或直接顺序合并）。
2. 第三批（T128-CANDIDATE-REVIEW-3）：MIGRATED 6 + INTENTIONAL_DROP 5（adjudication MIGRATED_NOW/INTENTIONAL_DROP 映射，audit 已覆盖），resolutions/014，decision T128-TRIAGE-3；转正后 machineDecided 归零、triage 只剩 needsHuman 21,560。
3. 届时同步松弛 T128CandidateReview2Test 计数锁（模式见 batch1→batch2）。
4. .tmp/wt-t128r2 worktree 保留至 PR #58 合并；勿删。

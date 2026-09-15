# Handoff — implementer-glm52-a / t17 (T128-LEDGER-PREP) / 2026-08-31

## Goal
为 T128 语义账本收口建批量分类工作面：把全部 UNREVIEWED 候选按已有目录自动归类，产出「可机判终态建议 / 需人工裁决」两清单；不改现有 ledger 终态。

## Current Progress
- 分支 agent/dsh-glm/t128-ledger-prep（commit 9ee1647c，基线 main f74a754a），PR #53 已开未合并：https://github.com/gt6-modern/gt6-modern/pull/53
- CLAIMS 行已推 main（bb85633b）。报告：.superpowers/reviews/t128-triage-summary.md
- 基线勘误：UNREVIEWED 实测 21,940（任务描述 25,255 是 HANDOFF 旧值；守卫按实时账本计数）。
- 交付：T128TriageGenerator + gradle generate/verifyT128Triage（verify 入 :migration-tools:check）+ tracked migration/generated/t128-triage.json + T128TriageGeneratorTest（覆盖/确定性/只写自身产物/CANDIDATE_ 前缀与理由 四守卫）。
- 结果：380 machineDecisions（MODERN_REPLACEMENT 241 / PHASE_13_COMPAT 128 / MIGRATED 6 / INTENTIONAL_DROP 5）+ 21,560 needsHuman 带原因。
- 验证：test build 双跑绿（6m21s/1m16s）、runData 双跑零 diff、triage 双跑 SHA 一致 0cc4e9c667a866886c4ffc6c0224308f0420bffcaeaf49b6bb1102eb0a973780。

## What Worked
- 先用 python 探查 UNREVIEWED 分布（assets 20,139 / recipes 1,460 / worldgen 337 / entities 4）再设计规则，全部规则锚定 tracked 机器可读源（material/machine 目录、fluid TSV base64 解码、StarterRecipeMaps.java 正则——沿用 t127g ps1 读 java 源的先例）。
- CANDIDATE_ 前缀设计：机判只出建议，终态裁定权留给人工批次，reviewer 好理解。
- GeneratedFiles/Cli 模式直接复制 LegacyFluidCatalogGenerator 惯例。

## What Didn't Work
NaN
NaN
- FORM_PREFIXES 匹配最初 0 命中：legacy camel（dustSmall）归一化后是 dust_small，前缀表也必须归一化并要求后随下划线。

## Next Steps
1. PR #53 等复审；若 REQUEST_CHANGES 按打回流程同分支修。
2. 后续 T128 批次可从 triage 两清单直接取工作面：380 条 CANDIDATE 供 resolution 批次复核盖章；needsHuman 按原因分组派批（机器视觉批、逐配方批、贴图艺术批）。
3. 守卫测试用系统属性 gt6modern.repoRoot（同 ReviewedContentGeneratorTest 惯例），CI 环境需确认该属性由 build.gradle 注入（现状同既有测试，无需改）。
4. .tmp/wt-t128 worktree 保留至 PR #53 合并；勿删。

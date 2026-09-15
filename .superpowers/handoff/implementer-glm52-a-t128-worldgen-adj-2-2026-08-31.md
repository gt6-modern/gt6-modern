# Handoff — implementer-glm52-a / T128-WORLDGEN-ADJ-2（captain 裁定执行，t31 后续） / 2026-08-31

## Goal
执行 captain 对 t31 九条草案的裁定：coltan/bumblehives 延后入账本（D125/D126）、russelite 补录、pfaa×4 PHASE_13。

## Current Progress
- 分支 agent/dsh-glm/t128-worldgen-adj-2（commit b9b251ad，stacked 链 …←t31←本批，已 merge 最新 main 61d3c468 带入 D122 对账），PR #62 已开未合并（base=t31 分支）：https://github.com/gt6-modern/gt6-modern/pull/62
- CLAIMS 行 dd52bb6e 已推 main。
- 重要勘误：russelite「D100 漏项」为误报——NetherBedrockOres L732 已注册修正拼写 russellite（legacy 符号 ore.bedrock.russelite 自带 typo）；无代码改动，resolutions/016 该行 MIGRATED/D100 + 拼写勘误证据。
- resolutions/016（5 行）：russelite MIGRATED/D100 + pfaa×4 PHASE_13（T128-WORLDGEN-2，GEN_PFAA 既定政策）。
- t127g 账本：+ss-ore.special.coltan（DEFERRED-STRUCTURE D125）+bh-overworld.bumblehives（DEFERRED-ENTITY D126，新类别 bumble-hive-entity-deferral）；219→221；生成器双跑稳定。
- ledger UNREVIEWED 21,378→21,373；triage worldgen 余量 16→11（=7 旧延后+D125 对+D126 对）；machineDecided 0。
- 守卫 T128WorldgenAdj2Test + adj1 锁松弛。
- 验证：test build 双跑绿（5m12s/55s）、runData 双跑零 diff。

## What Worked
- 先验证再执行：russelite 裁定前提（漏项）在动手前被实测推翻，避免了无谓的目录补注册和错误账本语义。
- stacked 链落后 main 时先 merge main 再叠加改动（stash→merge→pop→重生成），ps1 两个 section 自然共存。

## What Didn't Work
- 同一 gradle 调用里 generateSemanticCoverage 与 generateT128Triage 的执行顺序不保证——triage 必须在 ledger 之后单独跑，否则吃到旧账本。
- 账本 items 多数行无 decision 字段，测试读取需判空（NPE 一次）。

## 追加：收官令执行（2026-08-31 session 末）
- 术语链 #49-#52/#54 已并入 main（#49 顺带带入 t15 的 AssetCoverageLockTest）；分支再 merge 最新 main（dd52bb6e）→ 头 0287b02e，test build 全绿（3m57s）。
- **PR #62 base 已改为 main 直接对接**（原 stacked 于 #60）——分支含整条 T128 未合并链，合并 #62 即一次落全部机判线工作；MERGEABLE/CLEAN。
- 收官评论已落 PR（#issuecomment-5468864662）。此后停工。
- 勘误追记：captain 更正 #50–#52/#54 仍 OPEN（仅 #49 入 main，携 t15 资产锁）；#62 base 已按收官令恢复 stacked（合并序 #53→#57→#58→#59→#60→#62），MERGEABLE/CLEAN 不变，勘误评论已落 PR。

## 追加：#62 CRITICAL 打回修复（2026-08-31）
- 复审裁定 B 采纳：docs/DECISIONS.md 补 D125/D126 正式条目（D123 七段格式），commit aaf76534，同分支追加。
- 号位复核：远端末位 D123，D125/D126 空闲（D124 保留未用），账本无需改号。
- 验证：test build 双跑绿、runData 双跑零 diff、diff --check 干净；PR #62 MERGEABLE/CLEAN。ADDRESSED 评论已落。

## Next Steps
1. PR #62 等 stacked 链复审（#53→#57→#58→#59→#60→#62）；合并后 worldgen 域只剩 11 条已裁定延后项。
2. D125/D126 若需 DECISIONS.md 正式条目（docs 域，本批 inScope 外），建议随下个 docs 批补写。
3. 下阶段建议：needs-human 21,373 中 assets 19,938 / recipes 1,420 / entities 4 / worldgen 11（延后）。
4. .tmp/wt-t128r5 worktree 保留至 PR #62 合并；勿删。

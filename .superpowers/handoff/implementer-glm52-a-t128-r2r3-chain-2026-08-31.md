# Handoff — implementer-glm52-a / T128 全链 R2/R3 打回修复 / 2026-08-31

## Goal
mydanyi 深审五项打回：#53 根因（分类器误判）→#57/#58 连锁→#59 链传播→#60/#62 守卫修复。

## Current Progress（全部已 push，链序即合并序）

### #53 R2 = 04138b78（agent/dsh-glm/t128-ledger-prep）
- merge origin/main（带入 D122 对账）；triage 重生成后 endium/sugilite = CANDIDATE_MIGRATED（不再 PHASE_13）。
- 分类器新增两条路径所有权规则：materialicons/<set>/（oreBedrock/gemLegendary 全部 164 条 form-prefix 误判源）→ needs-human（form-asset 批）；textures/*/machines/（grindstone 2 条 stone.png）→ needs-human（机器视觉批）。
- golden 测试：T128TriageGeneratorTest.r2GoldenPathOwnershipLocks——负锁（materialicons/machines 路径不得机判）+ 三 offender（DULL/oreBedrock、gemLegendary、grindstone/colored/stone.png）必须在 needs-human + 正锁（steam.png 机判或终态 MODERN_REPLACEMENT、endium=CANDIDATE_MIGRATED）。
- MODERN_REPLACEMENT 候选 241→75。

### #57 R2 = 2fd712b1（agent/dsh-glm/t128-candidate-review-1）
- merge 修好的 #53；resolutions/012 重生成 241→75 行（移除 166 条系统误判）；ledger UNREVIEWED 21,865。
- golden：T128CandidateReview1Test.r2GoldenNoSystematicMisjudgmentClassConverted——本批转换行不得含 materialicons/ 或 /machines/ 路径。

### #58 R2 = 95835a05（agent/dsh-glm/t128-candidate-review-2）
- resolutions/013 重生成 128→126 行：endium/sugilite 两条陈旧 PHASE_13 终态删除（D122 后应为 MIGRATED_NOW 候选）。
- 焦点断言：T128CandidateReview2Test.r2EndSmallOresCanNeverBeTerminalPhase13——两 legacyId 永不得 PHASE_13_COMPAT 终态。
- ledger UNREVIEWED 21,739；triage machineDecided 13（6+5 三批余量+2 返回的 End 行）。

### #59 = c1eac812（agent/dsh-glm/t128-candidate-review-3）
- merge #58 后仅传播：batch 014 十一行不变；跨批计数锁 ceiling 化（UNREVIEWED≤21,728、machineDecided≤2、bySuggestedTerminal 仅容 CANDIDATE_MIGRATED）。

### #60 R2 = 9c55290f（agent/dsh-glm/t128-worldgen-adj）
- 恒假守卫（UNREVIEWED.equals("x")）删除，换真实不变量：本批 183 行全部终态+非空证据（135 MIGRATED+37 MODERN_REPLACEMENT+10 PHASE_13+1 russelite）。
- russelite 拼写归一化：T128TriageGenerator.SPELLING_NORMALIZATION（russelite→russellite）；行移入 batch 015（MIGRATED/D100，归一化写入证据）；焦点锁 russeliteIsResolvedNotParkedInNeedsHuman。
- ledger UNREVIEWED 21,545；worldgen 余量 15。

### #62 R3 = b6dc7aaf（agent/dsh-glm/t128-worldgen-adj-2，PR #62 head）
- merge #60；batch 016 去重（russelite 已在 015，016 仅剩 pfaa×4）。
- 恒假守卫换真实不变量（016 行全终态+证据；恰 4 PHASE_13/0 MIGRATED）。
- **11 个 deferred sourceEntryKey 逐键锁**（T128WorldgenAdj2Test.DEFERRED_KEYS 集合相等，非聚合计数）：4 custom 模板 + DungeonGT 注册/类 + Flowers + coltan 注册/类（D125）+ bumblehives 注册/类（D126）。
- ledger UNREVIEWED 21,541；worldgen 余量恰 11；验证 test build 双跑绿（6m06s/1m02s）+ runData 双跑零 diff。

## What Worked
- 根因先行：#53 的路径所有权规则一举消除全部 166 误判，后续批次全部是机械重生成。
- 跨批计数锁统一用「不可变行数锁 + ceiling」模式，链上每层合并后只需微调 ceiling。

## What Didn't Work
- 生成分支链合并时生成物 JSON 必冲突——一律 checkout 上游版本后重跑生成器，不手并。
- resolutions/016 与 015 的 russelite 行会因 key 重复使 generateSemanticCoverage 抛错——跨批移行时两处都要改。

## 追加：#53 R3（2026-08-31，commit 91ed730e）
- ①center 类对齐：WorldgenCenter* 不再入 foreign-dimension PHASE_13——确定性规则 d123-center-structure（path==worldgen/center/<class>.java）→ CANDIDATE_INTENTIONAL_DROP；测试 r3CenterClassesFollowD123NotForeignDimension。计数变化：PHASE_13 126→121、INTENTIONAL_DROP 5→10、machineDecided 214。
- ②fail-closed：账本读取显式校验（JSON object、string-primitive resolution、已知枚举、sourceEntryKey 碰撞检测），四类畸形中止；拒绝测试 r3MalformedLedgerResolutionsAreRejected（拼写错/数字类型/缺字段/键碰撞）。
- ③PR body 已刷新为 R3 数字（214/21,726 与 75/121/8/10）。
- ④basis 补记 fluidCatalog。
- 验证：test build 双跑绿（4m08s/46s）、runData 双跑零 diff、幂等保持。
- 注意：下游 #57 起的分支账本计数将因 center 变化漂移——复审若通过需逐层重生成（machineDecided 214 会传导）。

## Next Steps
1. 等待 mydanyi 对五个 PR 的定向复审（链序 #53→#57→#58→#59→#60→#62；#59/#60 中间层）。
2. 若复审通过由 captain 决定合并序执行。
3. End 两行（endium/sugilite）现为 CANDIDATE_MIGRATED 等下一转换批（与新 D122 类裁决一起入 TRIAGE-4）。
4. .tmp/wt-t128* 五个 worktree 保留至链合并；勿删。

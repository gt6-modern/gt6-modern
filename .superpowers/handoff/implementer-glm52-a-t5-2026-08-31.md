# Handoff — implementer-glm52-a / t5 (T127G Minor 收口) / 2026-08-31

## Goal
清理已合并 PR #6-#9 的七条遗留 Minor（失真注释、死断言、DECISIONS 排序、CLAIMS hash、modifier 顺序），零运行时行为变更，datagen 零 diff。

## Current Progress
- 分支 agent/dsh-glm/t127g-minor-cleanup，commit aa147775（4 files），基于 origin/main 8ce4ff1c，worktree E:/src/gt6-modern/.tmp/wt-minor。
- PR #43 已开，未合并：https://github.com/gt6-modern/gt6-modern/pull/43
- 七条处置：
  1. FIXED：DECISIONS D101/D100/D099 → D099/D100/D101；另修相邻 D105/D106/D102 → D102/D105/D106（25 行纯移动）。
  2. RULED：NetherLavaSprings mProbability=0 ladder 已在合并的 bd9ae46a 修正，无需再改。
  3. FIXED：NetherQuartz javadoc ±~200 → get(...,200) 返回 0..199（band Y = 40+0..199 仅向上）。
  4. FIXED：NetherClay javadoc 均匀 1/8 非事实 → legacy Worley/cellular（NoiseGenerator L52-L87）零桶成簇；1-in-8 是 D101(a) 审计预算近似。
  5. FIXED：NetherDecorCatalogsTest assertFalse(x!=x) 恒真 → 确定性检查 + 定值锁（seed42 (0,0)/(1,0) 非 clay，JS 复算 mix64/FNV 验证）。400x400 命中 20,065（区间锁 18k-22k 一致）。
  6. RULED：CLAIMS W-I3a 行已引用最终 head bd9ae46a + merge cdc6691b，无 49d4b132 残留（49d4b132/db85b67f 均为祖先提交）。
  7. RULED：modifier 字典序已被 NetherDecorWorldgenResourcesTest.actualNetherModifierDiscoveryKeepsTheLegacyRegistrationOrder 锁定（全部 7 个 add_nether_*.json）。
- 验证：gradle test build 两次全绿（4m2s / 50s）；runData 双跑零 diff（status 前后一致，仅 4 个手改文件）。
- 任务态：t5 = completed（attempt d79974fe-fb4c-45b1-afa5-5d5e0db59bec）。

## What Worked
- 先 grep/git log -S 核实每条是否仍存在：三条（②⑥⑦）在合并前集成轮已被修/被锁，避免重复改动。
- 用 JS BigInt 复刻 NetherClay.columnHash/mix64 得到定值锁期望值（false/false），且 400x400=20,065 与既有区间锁吻合，交叉验证复刻正确。
- 决策重排用 python 脚本按 heading 切块重排（.tmp/reorder_decisions.py），diff 为纯移动（25+/25-）。

## What Didn't Work
- completion gate 无 globstar（延续 t2 教训）：changedPaths 只能上报 in-scope 根字面量；t5 的合法字面量是那 5 个 inScope 字符串本身（core/src/** 不在其中，直接报会 undeclared）。
- heredoc 内嵌 python 在 run_code 双引号串里会解析失败；先 tools.write 脚本文件再 python 执行。

## 追加（captain 召回后的收口对齐，2026-08-31）
- 按队长指令改用团队规范分支名：同提交 aa147775 重推为 agent/dsh-deepseek/t127g-minor-closeout，旧分支 agent/dsh-glm/t127g-minor-cleanup 已删；GitHub 不支持改 PR head，PR #43 已关闭并留言，替代 PR 为 **#44**：https://github.com/gt6-modern/gt6-modern/pull/44（未合并）。
- CLAIMS 认领行已按「认领→完成回填」一步补齐（docs-only 豁免提交 214f6bff 直接推 main，插在 t1 行之后）。

## Next Steps
1. PR #44 等独立复审（注意是 #44，不是已关闭的 #43）；若 needs_revision 在 .tmp/wt-minor worktree 继续（已初始化 legacy-reference submodule），改完重跑 test build + runData 双零 diff 后 push 同分支 agent/dsh-deepseek/t127g-minor-closeout。
2. .tmp/wt-minor worktree 保留至 PR #44 合并；勿删。
3. 若复审质疑「裁定不修」三条：证据在 PR #44 正文（bd9ae46a javadoc、CLAIMS W-I3a 行现文、NetherDecorWorldgenResourcesTest L62-L94）。

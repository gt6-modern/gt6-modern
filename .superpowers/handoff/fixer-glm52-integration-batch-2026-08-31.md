# fixer-glm52 — codex-sol 批量集成（64/65/66/68/70/71/72）— 2026-08-31

## Goal
把 8 条 agent/codex-sol PR 分支与前进中的 main 集成（merge origin/main、表格冲突两侧保留、生成物重跑双跑零 diff、migration-tools 测试过、push merge commit），供 captain 逐条合并。

## Current Progress
- **#64 custom-worldgen-slots**：HEAD a8fa0306（已合入 main，050bc09d）。
- **#65 tree-growth-interactions**：我推 3233a318（merge b2fc1b92 + regen）；作者后续又推进（33977be2）。
- **#68 bedrock-indicator-fluorites/bedrock-indicator-flowers**：我推 5c941341；作者后续推进（8df9bdad）。
- **#71 random-gem-fluorites**：我推 **85f86dc6**（merge c1b8fc1c + 计数校准 fixup）。账本 MIGRATED_NOW=41 / DEFERRED-MATERIAL=36；ore blocks 742、alt-host union 104（+10 fluorite 族）、selfDropping 3_345、lang canonical 6_664、itemstate 6_646。
- **#70 stone-site-materials 完整校准数据（供作者 reopen 时引用）**：我在 9b184d9d 之前完成过完整合并与实测校准（commit 7f635445 未推，被作者超越后弃用，数据有效）：
  - 账本（ps1 断言）：MIGRATED_NOW **37** / DEFERRED-MATERIAL **40** / DEFERRED-MACHINE 7（生成器实跑确认；生成脚本 t127g-deferred-adjudication.ps1）
  - Gt6Blocks 运行时校验与各测试实测：oreBlocks **708**（682 alt-host +24 site 载体 +2 交互）、alt-host union **95**（+1 site 材料）、selfDropping **3_311**、lang canonical **6_608**、ItemStateAudit declarations **6_590**（base 6_578 + 12 crystals）
  - 冲突解决要点：DECISIONS 取 main 侧 + 分支的 site 行号更正（297→299）；ps1 = main custom-slot 守卫 + 分支 totals 调整
- **#69 / #72 / #66**：远端分支均已含最新 main（作者自行 merge），无需我操作。
- 63/64/67 已 MERGED；65-72 被作者 mydanyi temporary close（重整→exact-head 验证→reopen）。

## What Worked
- take-main.py（冲突取 main 侧+数字 bump）与 resolve-doc-conflicts.py（表格行两侧保留、M 版+H 独有句）两个脚本驱动批量解决；计数先算后跑、失败读 actual 再校准（crash-reports 的 "Expected X found Y" 最快）。
- 每条修完立即单独回报 captain；分支被作者超越时立即 reset --hard 放弃本地副本不硬推。
- JS 源里不能含反引号（模板字符串终结符）——python heredoc 含 markdown 表格行必炸；一律走 tools.write 脚本文件。

## What Didn't Work
- 并发竞态：作者 mydanyi 同时在自行 merge main，我两次 push 被拒（69、70）；教训是动手前先 fetch 查 merge-base --is-ancestor origin/main <remote-branch>。
- 计数合并先验算术常偏差（alt-host union 交互、crystals +12 偏移），必须以测试实测为准。

## Next Steps
1. 停工待命：作者 reopen 后若需要 #70 校准数据（708/95/37-40/6_608/3_311/6_590）可直接引用本 handoff。
2. captain 若需只读核验某分支状态：fetch 后 `git merge-base --is-ancestor origin/main origin/agent/codex-sol/<branch>` + 受影响测试类清单见上。
3. .tmp/wt-int worktree 保留（当前在 random-gem-fluorites 分支）。

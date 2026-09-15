# Handoff — implementer-glm52-b / t3 (T127G W-J/W-K)

## Goal
接管 .tmp/wt-wjk 半截工作，把 5 条 center.* 与 DungeonGT 裁定到终态（决策号重编，D104 预声明作废），账本/生成器/文档一致，双跑验证全绿，PR 只提不合并。

## Current Progress
- 分支 agent/dsh-deepseek/t127g-w-jk 基于最新 main（7ba37ac5）重建；worktree 旧的 5 文件改动（基于 103b7d13 的 D104 全文）重放到最新文件上。
- 决策记录为 **D123**（docs/DECISIONS.md L1482；原预声明 D104 作废——远端 DECISIONS 至 D121，D122 已被 W-END PR #41 占用）。
- center.* 5 条 → INTENTIONAL_DROP；overworld.structure.dungeon.large → DEFERRED-STRUCTURE（账本首条，gt-owned-structure 类别）。
- 账本 218 → **219**：MIGRATED_NOW 25 / DEFERRED-MATERIAL 47 / DEFERRED-MACHINE 7 / INTENTIONAL_DROP 5 / DEFERRED-STRUCTURE 1 / PHASE_13_COMPAT 134。
- 实现 commit **77345603**（5 文件：ps1 生成器、账本 json、DECISIONS、LEGACY_MAPPING、PARITY_MATRIX）。
- 验证：生成器双跑字节一致（SHA-256 9e4ffd0b…4c8aa）；gradle test build 两次独立调用全绿（4m1s / 32s，48 tasks，EXIT=0）；runData 两次（第二轮 written: 0，工作树零 diff）。
- 已推送分支并开 **PR #42**（https://github.com/gt6-modern/gt6-modern/pull/42，未合并；body 曾被 shell 反引号吞掉，已用 --body-file 修复）。
- CLAIMS 第 40 行孤儿行已接管，docs-only 直推 main：commit **8ce4ff1c**。

## What Worked
- 老改动只有 5 个文件且都是裁定文本：以 git diff 留底 → checkout -- . → ff 到最新 main → 按语义重放（没有 stash pop 冲突）。
- 断言值不从旧文本抄：main 的账本已被 D100-D118 系列推进（218/25/47/7/139），先读 main 的 ps1 尾部 asserts 再推导新值（219/25/47/7/5/1/134）。
- CLAIMS 直推 main 用 plumbing（hash-object + read-tree + update-index + write-tree + commit-tree + push $C:main），完全不触碰任何工作树（主工作区有 W-END 在途文件，worktree 也不被污染）。

## What Didn't Work
- run_code 里多行双引号字符串（commit -m、PR body）会 TS 语法报错 → 用模板字面量。
- gh pr create 的 body 里反引号被 bash 命令替换吞掉（PR body 丢字）→ 必须写临时文件用 --body-file；PR #42 已修复。
- node 解析 /tmp 路径到 E:\tmp（Git Bash /tmp 与 Windows node 不一致）→ 临时文件放仓库内 build/ 下。

## Next Steps
1. PR #42 等待复审/合并（captain 安排 reviewer；合并后远端 DECISIONS 将含 D123，账本 219）。
2. 若 PR #41（W-END, D122）先合并，无冲突面（不同文件子集，除 DECISIONS.md 追加外）。
3. DungeonGT 后续结构批次（W-J follow-up）依赖：MTE loot-chest/key/lock 域 + 1.21.1 structure-piece 架构决策（见 D123 blocker 清单）。
4. 主工作区仍有 W-END 在途未提交副本（t2 已同步 staged），本任务未触碰主工作区。

# Handoff — implementer-glm52-b / t16（T127H-TERMS 首批 200+）

## Goal
消化 T127H 最大语义缺口：1354 条 material.gt6modern.* zh_cn==en_us。首批 200 条中文翻译，键集/行数锁不破，生成器路径双跑零 diff，AssetCoverageLockTest 新基线。

## Current Progress
- 分支 agent/dsh-deepseek/t127h-terms-batch1（commit 1ec058ef），基于 t15 开放分支 agent/dsh-glm/t127h-asset-coverage（c11f25b0，PR #48）——AssetCoverageLockTest 在那条分支上。
- 实际交付 214 条（超额 14）：
  - 机制：material.* 键走 StarterTranslations.chineseMaterialName(path, fallback)（L311），未覆盖即回退英文。本批在该 switch 插入 214 个 case（按类别分组注释）。
  - 类别：元素/同位素（BMP 字形 only，超重无 BMP 字形者留英文回退）、化合物、合金、矿物、岩石、木材、食物、燃料。
  - 术语表构建于 build/terms.js 并用 validate.js 对 untranslated.tsv 校验（missing/zh==en/non-BMP 三项全零）。
- 生成物：runData 再生 zh_cn.json（428 行 diff）；重测 untranslated 1354→1140，translated=233（214 新 + 19 旧）。
- AssetCoverageLockTest：积压断言 1354→1140 + 新增 translated material.* ≥ 200 下限锁。
- 验证：test build 两次独立全绿（1m11s/47s）；runData 两次 written:0；工作树 diff 仅 3 文件（StarterTranslations.java +220、zh_cn.json、AssetCoverageLockTest +14/-2）。
- PR #49 已开：https://github.com/gt6-modern/gt6-modern/pull/49（base=agent/dsh-glm/t127h-asset-coverage，#48 合并后需 retarget main）。CLAIMS 行已直推 main（3ed20432）。

## What Worked
- 先用 diff.js 从 en/zh JSON 精确导出 1354 清单再选词，保证每条都命中真实积压。
- 术语表用脚本校验三不变量（存在性/zh!=en/无 non-BMP），杜绝 MC 字体 tofu 风险。

## What Didn't Work
- edit 工具对新 worktree 文件必须先 read 再改（哪怕刚创建于别的 turn）。
- Java switch 插入用 node 脚本按 anchor 注入，比手工 edit 可靠（214 行）。

## Next Steps（后续滚动批次，剩余 1140）
1. 优先批次：颜色系列（red/blue/green/…_*）、铀/钚同位素族、wood 变体剩余、常见 mod 专名逐个审定。
2. 复用本批脚本模式：diff.js 导清单 → terms.js 建表 → validate.js 校验 → gen-switch.js 注入 → runData → 测试。
3. 注意 #48/#49 合并序：先 #48 后 retarget #49 至 main。
4. 无 BMP 字形的超重元素（bohrium/dubnium/darmstadtium/meitnerium 等）留待字体安全政策（T127H review）。

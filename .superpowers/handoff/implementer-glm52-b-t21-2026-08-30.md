# Handoff — implementer-glm52-b / t21（T127H-TERMS-B4 第四批 300 条）

## Goal
积压 540 再译 300（批4 计划：Metallurgy 专名音译、剩余 mod 专名、更多假想元素），stacked，锁与生成器纪律保持。

## Current Progress
- 分支 agent/dsh-deepseek/t127h-terms-batch4（commit a45050b3），stacked：batch4 → batch3（6a10b63c，PR #51）→ batch2（PR #50）→ batch1（PR #49）→ t15（PR #48）。
- 交付 300：虚构金属社区译名（振金/精金/亚德曼/奥利哈刚/那夸达/特里尼姆/杜拉尼姆/三钛含 15 个化合物）、Metallurgy 音译 40+、元素变体金属、太空荧石 6、TF 元素 5、髓石 3、粒子、杂项、剩余 122 个假想超重元素（该系全部译完）。
- 校验：census 0 missing / 0 zh==en / 0 non-BMP（merge4+validate4）。
- AssetCoverageLockTest：基线 540→240，下限 800→1100（translated 实测 1133）。
- 验证：lock test 绿；test build 两次独立全绿；runData 两次 written:0。
- PR #52 已开（base=batch3）：https://github.com/gt6-modern/gt6-modern/pull/52。CLAIMS 已直推 main。

## What Worked
- merge4 内置「先前批次撞车删除表」+ 假想元素 DFS 解析直接在合并时重算，避免过期 hyp.json。
- Java 测试文件这次用 python 替换（edit 工具对含 CRLF/尾随空白文件偶发不匹配）。

## What Didn't Work
- edit 工具两处 old_string 未命中（疑似行尾差异）——改 python replace 兜底。

## Next Steps（剩余 240）
1. 收尾批 5（~240 条）：剩余真实超重元素（无 BMP 字形：bohrium/dubnium/darmstadtium/meitnerium/roentgenium/seaborgium/hassium/rutherfordium/nihonium/moscovium/tennessine/oganesson/livermorium/flerovium——需 captain 裁定字体政策：接受 tofu、用音译、或保留英文）+ 剩余 mod 专名逐个终审 + technical.* 7 条内部键（建议与技术负责人确认是否玩家可见）。
2. 合并链：#48→#49→#50→#51→#52 依次 retarget main。

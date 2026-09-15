# Handoff — implementer-glm52-b / t24（T127H-VISUAL 视觉族截图产线）

## Goal
每视觉族代表截图+manifest 产线；Windows 无 Xvfb 则如实标注未实机+可复现命令；manifest 完整性测试；PR 只提不合并。

## Current Progress
- 分支 agent/dsh-deepseek/t127h-visual（commit 93977a44，基于 origin/main 70b9684f），PR #56 OPEN（base=main）：https://github.com/gt6-modern/gt6-modern/pull/56。CLAIMS 已直推（a34af621）。
- 交付：qa/derive-visual-families.js（8 族/795 方块，双跑 SHA 一致 114933ec…4205）、docs/reports/screenshots/visual-families-manifest.json（pending-real-client+captureCommand）、VisualFamiliesManifestTest（族清单精确匹配/每族≥1/representative classpath 存在/成员≥790/脚本接线）。
- 实机不可行依据：qa/run-visual-qa.sh 需 Xvfb（Windows 无）；Docker t4 已证卷路径不可用。manifest policy/PR 正文/报告三处如实标注。
- 报告：.superpowers/reviews/t127h-visual-families.md。
- 验证：定向测试绿；test build 两次独立全绿（1m18s/59s）。

## What Worked
- 族推导纯读 datagen JSON；分类器规则顺序 multipart→liquid→pillar→rotated→facing 两次微调成型。

## What Didn't Work
- Java static import 漏写 Assertions（org.junit.jupiter.api.assertTrue）——9 连编译错。
- 测试 JVM user.dir 不定（config-cache）——settings.gradle 向上回溯根治。
- 复杂 patch 一律 python/JS 脚本落文件，edit 工具对长模板串偶发 TS 解析失败。

## Next Steps
1. Linux 宿主：bash qa/run-visual-qa.sh → 截 8 族代表图放 docs/reports/screenshots/<family>.png，回填 manifest screenshot/status（测试允许 pending，不阻塞）。
2. 优先 bronze_steam_engine（机器族）与 bluemahoe_log（rotated 族）。
3. 新视觉族出现时重跑 derive 脚本并同步 EXPECTED_FAMILIES。

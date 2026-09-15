# Handoff — implementer-glm52-a / t15 (T127H-ASSET-COVERAGE) / 2026-08-30

## Goal
全注册表 blockstate/model/lang 覆盖核查：枚举 main 全部注册 block/item/fluid，核对资产存在且非空（语言锁升级为内容级），缺口清单分组落盘；机械缺口直接修，语义缺口只列；避让 fix-38/fix-39 在途面。

## Current Progress
- 分支 agent/dsh-glm/t127h-asset-coverage（commit c11f25b0，基线 main b1394bae），PR #48 已开未合并：https://github.com/gt6-modern/gt6-modern/pull/48
- 报告：.superpowers/reviews/t127h-asset-coverage.md（会话本地）
- CLAIMS：docs-only 提交 fc5204a7 推 main（DONE c11f25b0, PR #48）
- 结论：机械缺口 = 0。
  - blockstate 3,195/3,195 非空（3 个地表水方块 sea_water/riverwater/water_dirty 避让在途 #39/PR #47）
  - item model 6,175/6,175 非空（含 681 流体桶）
  - lang 双语 100% 可解析非空：machine（26 族）/transport（8 族）参数化族键 + 其余 per-id 键
  - 语言锁内容级实测：en/zh 键集完全相等（6,300=6,300）、零空值、零单侧键
  - 初扫 4,900 缺口全部为参数化族键假阳性（34 族键 en+zh 齐全）
- 语义缺口（只列）：1,354 个 material.gt6modern.* zh==en（T127H 术语审校积压）；#38 流体纹理、#39 液体 blockstate 在途避让。
- 防回归：AssetCoverageLockTest 四用例（blockstate+翻译 / 模型+翻译 / 语言键集与非空 / 未翻译积压边界=恰好 1,354 且全在 material 域）。
- 验证：test build 双跑全绿（1m09s/1m01s）、runData 双跑零 diff（纯测试变更）。

## What Worked
- 先写「打印型」recon 测试跑普查，XML 里抽 CDATA 用 python 分析分类，再固化为断言型 lock 测试——避免先入为主假设 per-id 键模式。
- 参数化族键解析规则：machine/<族>/<id> → machine.gt6modern.<族>；transport/<族>/<id> → transport.gt6modern.<族>。
- python heredoc 在 run_code 双引号串里必炸，一律 tools.write 脚本文件再执行。

## What Didn't Work
- 误报教训：按 per-id 键审计会把 4,900 个机器/运输注册误判缺口——语言审计必须先识别仓库的参数化翻译设计（AGENTS「prefer complete parameterized translations」）。
- Counter 的 len() 是 distinct 键数不是行数（调试浪费一轮）。
- JUnit 单测里 println 输出在 test-results XML 的 system-out CDATA，read 工具直接按行读会截断/换行混乱，用 python 解析可靠。

## Next Steps
1. PR #48 等复审；若 REQUEST_CHANGES 按打回流程同分支修。
2. 若 T127H 术语批启动翻译 1,354 个 material.*：AssetCoverageLockTest.untranslatedChineseBacklog 的 1_354 与域断言需同步调小。
3. #39 合并后：把 surfaceWaterBlocks 纳入 blockstate 断言（当前注释标明避让）。
4. .tmp/wt-assets worktree 保留至 PR #48 合并；勿删。

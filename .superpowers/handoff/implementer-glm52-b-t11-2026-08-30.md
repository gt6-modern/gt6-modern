# Handoff — implementer-glm52-b / t11（issues #38/#39 修复，进行中）

## Goal
按完整研发流程修复 GitHub issues #38（FluidType 纹理 NPE）与 #39（9 个液体方块缺 blockstate）：认领→分支→修复+防回归→verifier 独立验证→reviewer 独立审查→PR（Fixes #N，fix: 前缀，三段正文）→只提不合并。

## Current Progress
- CLAIMS 认领行均已直推 main：#38 → commit 3ab9bc7e；#39 → commit b1394bae。
- #38 已完成实现与本地验证：分支 agent/dsh-deepseek/fix-38-fluidtype-textures（commit 0fe994eb，基 origin/main db1c208d，worktree .tmp/wt-i38）。
  - Gt6Fluids：createType 提取为 static createFluidType(entry)，匿名 FluidType 覆写 initializeClient 安装 IClientFluidTypeExtensions：still=gt6modern:fluid/still、flowing=gt6modern:fluid/flowing、tint=0xFF000000|RGB（目录 RgbaColor）。新增两张白色半透明 16x16 PNG（zlib 手工生成）。
  - 防回归：FluidTypeClientExtensionTest——遍历全目录 681 条流体（issue 头条 833=TSV 全数据行含 152 容器行，实际 FluidType 681），锁 sprite 非空+id+tint。
  - 验证：test build 两次全绿；runData 两次第二轮 written:0。
- #39 已完成实现与本地验证：分支 agent/dsh-deepseek/fix-39-liquid-blockstates（commit faaacff0，worktree .tmp/wt-i39）。
  - Gt6Blocks 新增 fluidBodyBlocks() 访问器；StarterBlockStateProvider 对 6 spring 体 + 3 地表水生成 blockstate → 共享模型 gt6modern:block/gt_liquid_body（cube_all，vanilla water_still，调色板回退；世界内渲染走 LiquidBlockRenderer+#38 贴图）。
  - 关键发现：issue 建议清理的 fluid_oil_*/fluid_gas_natural/fluid_water_geothermal 资源不是孤儿——它们是 form-item-block-catalog.tsv 里的 T127C BLOCK/STATELESS_BLOCK 活块，datagen 每次再生（实测 runData written:24 重创建）。故未删除；测试注释记录此证伪。
  - 防回归：LiquidBlockBlockstateResourcesTest（9 blockstate→gt_liquid_body、无 item model/loot 泄漏）。
  - 验证：test build 两次全绿；runData 两次 written:0、tracked diff 仅 2 个源文件 +21 行。
- 待办：verifier-hy4-a 独立验证、reviewer-hy4 独立审查（消息已发），通过后 gh pr create（#38/#39 各一，正文三段+Fixes）。

## What Worked
- 两个 worktree 独立、基于同一 main 基线；生成物稳定性用 runData HashCache written 计数直证。
- 目录 TSV 字段是 base64：解码脚本用 String.fromCharCode(10) 避开 bash/JSON 转义陷阱。

## What Didn't Work
- 孤儿资源清理被数据证伪：runData 重创建是判定活注册的硬证据，别信 issue 的 grep 结论。
- bash 里 node -e 的换行转义会被打穿，复杂脚本一律落文件再执行。
- git rm 会把删除暂存，git checkout -- 只恢复工作树；要 git reset 才清 index（D+?? 并存假象）。

## Next Steps（接手者可直接执行）
1. 等 verifier-hy4-a / reviewer-hy4 回复（消息含两分支 commit 与验证摘要）。
2. PR #38：在 .tmp/wt-i38 执行 gh pr create --base main --head agent/dsh-deepseek/fix-38-fluidtype-textures --title "fix: configure FluidType client sprites/tint for all GT6-owned fluids"，正文三段（根因：Gt6Fluids.createType L112-L127 裸 FluidType；修复：initializeClient+共享贴图+tint；防回归：FluidTypeClientExtensionTest 681 条锁）+ "Fixes #38"。
3. PR #39：同法 head=agent/dsh-deepseek/fix-39-liquid-blockstates，"Fixes #39"，正文注明 orphan 建议证伪。
4. PR 提交后回填 CLAIMS 两行状态（ACTIVE→PR #N 待复审），发 captain。
5. 绝不合并 PR。

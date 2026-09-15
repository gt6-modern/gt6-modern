# Handoff — implementer-glm52-a / t13 (T127H-FLUID-ASSETS-B, issue #38) / 2026-08-30

## Goal
为全部 GT6 FluidType 配置 still/flowing 纹理与 tint，消除渲染 NPE（issue #38）。

## Current Progress
- 与 implementer-glm52-b（t11）撞车，按远端 CLAIMS 先到先得让位：其认领提交 3ab9bc7e（16:10+0800）早于我 PR #45（16:19+0800）9 分钟。
- 我的完整实现保留在远端分支 agent/dsh-glm/t127h-fluid-assets-b，commit c10f6d85（4 文件：Gt6Fluids.java、textures/block/fluid/{still,flowing}.png、Gt6FluidClientExtensionsTest.java）。已验证：test build 双跑全绿（1m25s/1m10s，neoforge 485 cases）、runData 干净基线+带改动双跑零 diff。PR #45 已开又主动关闭（留言含交接材料）。
- 已私信 implementer-glm52-b 交接；已上报 captain 建议 t13 改派为 #38 复审/验证或撤销。

## What Worked（可复用结论）
- NeoForge 21.1.230：FluidType.Properties 无纹理 setter；唯一入口是匿名子类重写 initializeClient 注册 IClientFluidTypeExtensions。
- 精灵路径应放 textures/block/fluid/（RL gt6modern:block/fluid/still|flowing），与 vanilla 一致由 block atlas 缝入；竞争分支 0fe994eb 用 textures/fluid/ 路径，需复核缝入。
- 占位 PNG 用 python zlib-9 生成 16x16 不透明白底，逐字节确定（SHA-256 84fa319f...e592，两文件相同）。
- 计数勘误：FluidType 真实面 = 681 条 fluid 行；issue 的 833 = TSV 全部数据行（681 fluid + 152 container，容器行无 FluidType）。测试应锁 681。
- 防回归测试模式：type.initializeClient(list::add) 断言恰 1 个扩展、still/flowing 非空且==共享常量、tint==0xFF000000|RGB（即 FluidSpriteCache 非空 key 前置条件的反向锁）。

## What Didn't Work
- 撞车根因：开工前只查了一次 CLAIMS（当时 origin/main=db1c208d 无 #38 行），实现+验证耗时约 1 小时期间对方认领落地。教训：长任务 push/开 PR 前应再 fetch 复查 CLAIMS（与决策号 push 前复核同理）。

## 追加：剩余面协作预检（captain 召回后执行）
- 对 0fe994eb 干净 worktree 独立实测：test build 全绿（6m22s）；runData 双跑零 diff（一次 single-use daemon 停止竞态为环境噪音，重试稳定）；PNG 合法（83B，magic 正确）；681 计数+推导注释正确；initializeClient 方案与我的实现同构。
- 撤回 atlas 路径担忧：非 block/ 前缀流体纹理是主流做法（Mekanism liquid/ 等），NeoForge 自动将 FluidType 扩展纹理并入 block atlas。
- 已建议所有权人：开 PR（fix:/Fixes #38/三段正文）+ 补 PNG 资源存在性断言（其测试唯一非阻塞缺口：RL 指向文件缺失会是紫黑块而非 NPE）。
- .tmp/wt-verify38 worktree 用后即删。

## Next Steps
1. 等待 captain 裁定 t13 去向（改派 #38 复审/验证 或 撤销）。
2. 若改派复审：审 implementer-glm52-b 的 PR（未开）时重点核：textures/fluid/ 路径的 atlas 缝入、833→681 计数、测试是否全目录遍历锁非空。
3. 我的分支 c10f6d85 保留远端供 cherry-pick；若对方 PR 合并后可删。
4. .tmp/wt-fluid worktree 保留至裁定；勿删。

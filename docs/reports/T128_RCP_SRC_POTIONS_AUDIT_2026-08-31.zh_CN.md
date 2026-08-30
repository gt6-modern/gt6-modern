# T128-RCP-SRC-POTIONS 审计与迁移报告（2026-08-31）

## 结论

对 pinned GT6 源码
legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Potions.java
的 352 个 sourceEntryKey 已逐项机器核对。本批只迁移 current-main
FluidProcessingRecipe 能无损表达的 99 条 fluid-only 配方：

| 分类 | 数量 | 本批状态 |
|---|---:|---|
| RM.Mixer.addRecipe0 | 30 | MIGRATED |
| RM.Fermenter.addRecipe1（T127C 已拥有流体） | 69 | MIGRATED |
| 可选 FL.Poison Fermenter | 1 | UNREVIEWED |
| 静态 item-to-fluid Distillery | 16 | UNREVIEWED |
| 动态/循环 tStack item-to-fluid Distillery | 236 | UNREVIEWED |
| 合计 | 352 | 99 migrated / 253 unreviewed |

migration/resolutions/017-t128-recipes-potions.json 只包含上述 99 个
terminal MIGRATED key。其余 253 个 key 没有写入 resolution，生成后的
semantic coverage ledger 仍将它们保留为 UNREVIEWED。

## Pinned 证据

- legacy commit：3703e40308c8c030763fd6297dea8b210d2a77b1
- Loader_Recipes_Potions.java SHA-256：
  8bcd3dae8d14a70a91b64760ef813b967db05cdc64fee7faca6c3fe1960c2df9
- 352 个 inventory entry 均来自同一 sourcePath，源行范围为 35–426。
- 批次编号固定为 batch-006-potions-fluids；coverage resolution 固定为 017。

## 99 条 parity 边界

PotionsResolutionLedgerTest 从 pinned Java 源行重新解析并逐条对照 reviewed
batch，而不是只检查汇总数量。每个已迁移 key 都锁定：

1. 精确 sourceEntryKey、源行和 modern recipe identity；
2. Mixer / Fermenter recipe map；
3. 有序输入和输出流体 identity；
4. 每个输入和输出的原始 mB 数量；
5. 原始 duration ticks；
6. 原始 EUt 及 modern electricity 绑定；
7. selector：addRecipe0 为 0；Fermenter 的 ST.tag(0) 通过 pinned
   ST.tag(long) 中的 IL.Circuit_Selector.getWithDamage(0, aNumber)
   证明为 selector 0。

30 条 Mixer 全部是 1 mB Dragon Breath + 3 mB splash potion -> 3 mB
lingering potion，duration 1、EUt 16。69 条 Fermenter 保留各源行的
50 mB 输入、25/10 mB 输出、64/128 ticks、EUt 16。

## 253 条明确 blocker

### 可选 Poison（1）

源行 401 末尾的 if (FL.Poison.exists()) 只保护下一行 402。FL.Poison
不在 T127C owned fluid catalog 的 case-sensitive legacyAliasLabels 中，
因此本批没有发明外部流体 ownership，也没有把该条件配方改成无条件配方。

### Distillery（252）

这些调用消费 item 并只产出 fluid。current-main 的 FluidProcessingRecipe
没有 item input；ProcessingRecipe / generalized 模型又要求至少一个
item output，故不能无损表达该形状。

- 16 条 catalog-static 调用仍需 vanilla / IL / OM item binding 审核；
- 236 条 catalog-dynamic 调用还依赖循环上下文中的 tStack 展开；
- 二者均没有被误标 PARTIALLY_MIGRATED 或任何 terminal resolution。

完整逐 key 分类与 blocker 在
migration/audits/017-t128-recipes-potions-audit.json。

## 生成与验证

本地 JDK 21 已完成：

    :migration-tools:generateReviewedContent
    :migration-tools:generateSemanticCoverage
    :migration-tools:verifyReviewedContent
    :migration-tools:verifySemanticCoverage
    :migration-tools:test --tests PotionsResolutionLedgerTest --tests ReviewedContentGeneratorTest
    :core:test --tests PotionsFluidRecipeBatchTest --tests ChemFluidRecipeBatchTest
    :migration-tools:generateProgressionReport
    :migration-tools:test
    :core:test

focused 与完整 migration-tools/core test suites 均为 BUILD SUCCESSFUL。
生成哈希：

- reviewed Phase 12 content：
  7c488e53317028d30a05320d0ae69224a80159a3620192f841e2daae04b14ca1
- current T128 semantic coverage：
  aa7b121b83c9c206a93fce6f55d44d579eeef593527a140cf560b9b7758a1147

远端 full/build 与 runData 两次确定性复跑不属于上述本地证据；在取得
中央构建许可并完成前，不宣称 NeoForge datagen 或整仓 build 已通过。

## 治理边界

本批遵守 D085 将 Food/Potions 留给 T127H-era dedicated follow-up 的归属。
它只解决了可证明的 99-entry fluid-only slice，不把 D085 整体或
Loader_Recipes_Potions.java 的剩余 253 项改写为完成，也不触碰
resolution 012–016、CLAIMS.md 或其他 legacy sourcePath。

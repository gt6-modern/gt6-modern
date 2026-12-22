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
6. 原始 mEUt rate 及 machine-catalog energy 绑定：Mixer 为目录可接受的
   electricity/EU，Fermenter 为目录唯一可接受的 heat/HU；
7. selector：addRecipe0 为 0；Fermenter 的 ST.tag(0) 通过 pinned
   ST.tag(long) 中的 IL.Circuit_Selector.getWithDamage(0, aNumber)
   证明为 selector 0，并按 D128 的窄规则替代非消耗 discriminator。

30 条 Mixer 全部是 1 mB Dragon Breath + 3 mB splash potion -> 3 mB
lingering potion，duration 1、EUt 16。69 条 Fermenter 保留各源行的
50 mB 输入、25/10 mB 输出、64/128 ticks、mEUt rate 16，并通过 machine
catalog 中仅有的 17113/22003 两个 Fermenter（均 `energyAccepted=HU`）
绑定为 16 HU/t。

D128 只在 legacy 唯一 item-like 输入是非消耗 `ST.tag(n)`、其余 I/O
均为已证明流体时，允许用 `FluidProcessingRecipe.selector=n` 代替该
discriminator；它不创建、不消耗 programmable-circuit item，也不放宽
任何带真实 item 输入的 D080 row。生成器的 fluid-processing energyType
也只从 `{electricity}` 窄扩为 `{electricity, heat}`，其他值 fail closed。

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
    :core:test --tests PotionsFluidRecipeBatchTest --tests ChemFluidRecipeBatchTest --tests RecipeEnergyBindingTest
    :neoforge:test --tests GeneratedStarterResourcesTest --tests FluidProcessingRecipeSerializationTest
    :migration-tools:generateProgressionReport
    :neoforge:runData（两次）
    check

focused、generated-resource/serialization 与整仓 `check` 均为 BUILD
SUCCESSFUL。第一次 runData 的 HashCache 报告 `written: 69`，对应 69 个
Fermenter JSON 从错误 electricity 修正为 `gt6modern:heat`；生成资源中
69 个 Fermenter 全部为 heat，30 个 Potion Mixer 全部为 electricity，
Potions JSON 恰好 99 个。提交后的第二次 runData 报告 `written: 0`，且
`git status --short` 为空，证明生成结果幂等。

生成哈希：

- reviewed Phase 12 content：
  38d030645539c6d9648456c7998b086147cd964090f41b22f5acf54fbcc68e42
- current T128 semantic coverage：
  47f6ef92ed2912e8f995702c53e4d57acec5e7e3f6ce278522c33ae9ca51124d

远端 full/build 未在本批自行占用；其结果仍待 Controller 统一调度，
不由上述本地证据替代。

## 治理边界

本批的准确归属是：在 T128 source-audit 协调下执行的 T127H dedicated
Potions sub-batch。D085 规定 Food/Potions 属于 T127H dedicated follow-up，
但不构成 T128 通用 runtime 转换授权；accepted D128 才是上述 selector
与 Fermenter heat 的窄范围裁定。本批只解决可证明的 99-entry
fluid-only slice；Loader_Recipes_Potions.java 剩余 253 项继续 deferred，
未由本批审计的 Food 304 项也原样 deferred。本批不触碰 resolution
012–016、CLAIMS.md 或其他 legacy sourcePath。

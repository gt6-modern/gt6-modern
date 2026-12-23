# T128 `Loader_ItemIterator` IC2 food-can 语义边界审计（2026-08-31）

- 任务：`T128-RCP-ITEMITER-IC2-CANS`
- 固定旧版：GregTech6 `3703e40308c8c030763fd6297dea8b210d2a77b1`
- 唯一 sourcePath：`src/main/java/gregtech/loaders/b/Loader_ItemIterator.java`
- 唯一行域：L45、L46、L47、L48、L49、L63

输入是 T120 inventory、T127F recipe catalog 与 pinned 源码；输出是
`migration/resolutions/036-t128-itemiterator-ic2-cans.json`、批次局部测试和本报告。

## 结论

6 个调用全部精确裁为 `PHASE_13_COMPAT`。它们不是“Canner 已迁移”的声明，也没有 runtime target：现代
`StarterRecipeMaps.CANNER` 只证明 map identity，不能证明这六条食物罐头规则已在现代运行时实现。

固定源码 L42 要求 `IL.IC2_Food_Can_Empty.exists()` 与
`IL.IC2_Food_Can_Filled.exists()` 同时成立，L44–50 的五条固定配方才会注册。L61–63 的动态规则也要求同一个
`tCheckCans`，且 L54 已排除 `ST.isGT(tItem)` 的 GT-owned item。`LoaderItemList.java` L2144–2147 又证明 empty、
filled、spoiled、poisonous 四个身份均由 `ST.mkic(...)` 取得；`ST.java` L361–370 的 `mkic` 直接读取
`IC2Items.getItem`。因此 IC2 缺席或两种必要罐头身份任一缺失时，六个调用全部消失；没有独立 clean-install GT6
配方面被本裁定隐藏。

| 行 | 输入 | IC2 罐头语义 | 结论 |
|---:|---|---|---|
| 45 | vanilla rotten flesh | 4 empty → 4 spoiled，spoiled 缺失时 fallback filled | `PHASE_13_COMPAT` |
| 46 | vanilla spider eye | 2 empty → 2 poisonous，poisonous 缺失时 fallback filled | `PHASE_13_COMPAT` |
| 47 | `Food_Potato_Poisonous` | 2 empty → 2 poisonous，poisonous 缺失时 fallback filled | `PHASE_13_COMPAT`；该 IL 身份在 `LoaderItemList.java` L766 只是 vanilla poisonous potato 别名 |
| 48 | vanilla cake | 12 empty → 12 filled | `PHASE_13_COMPAT` |
| 49 | vanilla mushroom stew | 6 empty → 6 filled，并返还 vanilla bowl | `PHASE_13_COMPAT` |
| 63 | registry 中 food value > 0 的非 GT `ItemFood` | 动态 `foodValue` 个 empty → 同量 filled，并保留输入容器 | `PHASE_13_COMPAT`；整条动态规则仍只产生 IC2 can |

## 未扩大范围

- 未把 `RM.Canner` map identity 当作 recipe runtime parity；
- 未创建任何 `migration/reviewed/` 配方批次或现代数据包配方；
- 未改 `Loader_ItemIterator.java` 其他行域；
- 未改外部 012–016 resolution、`CLAIMS.md`、全局决策或其他 sourcePath；
- 未声称 IC2 兼容已经实现，只把这六个纯 optional-mod call site 留到 Phase 13。

## 批次门禁

`ItemIteratorIc2CanResolutionLedgerTest` 锁定：

1. 036 恰好包含本 sourcePath 的六个 T120 key，全部无 runtime `target`；
2. pinned 控制流中的双 can-existence gate、非 GT item 排除与六项 IC2 输入/输出身份；
3. `Food_Potato_Poisonous` 的 vanilla 身份，以及 `ST.mkic` 到 `IC2Items.getItem` 的外模来源；
4. recipe catalog 的五条静态 `resolved` 与 L63 `dynamic-argument` 只是抽取状态，不被误当 runtime parity；
5. 语义 coverage 生成器对该 sourcePath 的终态精确为 `PHASE_13_COMPAT=6`，review source 精确为 036。

## 本地验证

- focused：`ItemIteratorIc2CanResolutionLedgerTest` 4/4 通过；
- 全 migration-tools：58/58 通过，0 failure / 0 error / 0 skipped；
- `:migration-tools:verifySemanticCoverage` 通过，生成器 digest
  `cb7387445ec938836c1fea5c0e9e57d5805ddc4540bd764c7e9491be7ba5a6c5`；
- semantic coverage 双生成逐字节一致：ledger SHA-256
  `34AE4286A8EED17ACAC93F66E7B958145A8A8E5F386C7FAD55577C5393E9CDD8`，summary SHA-256
  `06F951E1B7F23F63EADF728445B278A96545503C51D89A619A2E27970BC6F62E`；
- summary 从认领基线精确变化为 terminal `4180→4186`、unreviewed `21940→21934`、
  `PHASE_13_COMPAT 298→304`；recipe 类别只发生对应的 `+6/-6`；
- 根级全量 `test build` 与远端 Docker gate 由 controller 在十路候选汇合后统一执行，本报告不提前宣称通过。

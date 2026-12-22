# T128-RCP-RM-MAPS-THERMAL：`RM.java` thermal map identity 覆盖报告

## 结论

本批只审计 pinned GT6 `gregapi/data/RM.java` 的 9 个 recipe-map identity source keys：

- 8 个已有 D075 现代 `StarterRecipeMaps` 稳定身份的旧 mutable `RecipeMap` 对象，终结为 `MODERN_REPLACEMENT`；
- `RM.Calciner` 既没有现代 `StarterRecipeMaps.CALCINER`，也没有 T127E machine-catalog consumer，继续保持 `UNREVIEWED`；
- 0 个 key 标为 `MIGRATED` 或 `PARTIALLY_MIGRATED`。

这里的 terminal 只表示旧 map-object 注册表示已由 namespaced `RecipeMapId` 取代。它不表示相应旧 recipe rows、slot/GUI 约束、机器执行、能源接线、进度可达性或运行时 parity 已迁移。

## 边界与证据

- legacy commit：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- source path：`src/main/java/gregapi/data/RM.java`
- legacy lines：L73、L76、L77、L78、L79、L82、L83、L85、L86
- resolution：`migration/resolutions/031-t128-rm-maps-thermal.json`
- decision：D075（完整机器目录把旧 mutable 注册表替换为确定性 catalog，并提供稳定 `RecipeMapId` 接入点；完整 recipe data 仍属于 T127F）
- 明确未触碰：`CLAIMS.md`、同一 `RM.java` 的其他分片、外部 012–016 resolution batches、runtime/data-pack recipes

## 逐项裁定

| legacy line / object | legacy registry id | modern identity | T127E machine consumer rows | 结果 |
| --- | --- | --- | ---: | --- |
| L73 `RM.CrystallisationCrucible` | `gt.recipe.crystallisationcrucible` | `gt6modern:crystallisation_crucible` | 4 | `MODERN_REPLACEMENT` |
| L76 `RM.BurnMixer` | `gt.recipe.burnmixer` | `gt6modern:burn_mixer` | 4 | `MODERN_REPLACEMENT` |
| L77 `RM.CryoMixer` | `gt.recipe.cryomixer` | `gt6modern:cryo_mixer` | 5 | `MODERN_REPLACEMENT` |
| L78 `RM.CokeOven` | `gt.recipe.cokeoven` | `gt6modern:coke_oven` | 1 | `MODERN_REPLACEMENT` |
| L79 `RM.Roasting` | `gt.recipe.roaster` | `gt6modern:roasting` | 4 | `MODERN_REPLACEMENT` |
| L82 `RM.MagneticSeparator` | `gt.recipe.magneticseparator` | `gt6modern:magnetic_separator` | 5 | `MODERN_REPLACEMENT` |
| L83 `RM.Sifting` | `gt.recipe.sifter` | `gt6modern:sifting` | 10 | `MODERN_REPLACEMENT` |
| L85 `RM.Calciner` | `gt.recipe.calciner` | 无 | 0 | `UNREVIEWED` |
| L86 `RM.ImplosionCompressor` | `gt.recipe.implosioncompressor` | `gt6modern:implosion_compressor` | 1 | `MODERN_REPLACEMENT` |

`Roasting` 与 `Sifting` 特别按现代语义名裁定，不能机械沿用旧 registry 尾部的 `roaster` / `sifter`。`CokeOven` 虽已有一小批 reviewed recipes，本批也没有扩大该 recipe coverage；这里只关闭 map identity key。

## Calciner blocker

L85 的 legacy 声明本身只证明旧 `RecipeMap` 存在。当前 `StarterRecipeMaps.java` 没有 `CALCINER` 常量，完整 T127E `machine-catalog.json` 也没有 `recipeMap=Calciner` 行，因此缺少可引用的现代身份与 consumer。仅依据名字新造 target 会违反 fail-closed 规则。

后续最小解锁条件是：在有真实现代 consumer 或 reviewed recipe runtime 的任务中建立 `CALCINER` 身份，并用测试证明其命名、machine binding 和 map semantics；在此之前保持 `UNREVIEWED`。

## 生成与验证

- `ThermalRecipeMapIdentityResolutionTest` 锁定：9 个 exact source keys/lines、旧 symbol/registry id、8 个现代常量路径、精确 machine consumer 数、031 的 exact 8-entry 集合，以及 Calciner 留在 ledger 的 `UNREVIEWED` 状态；
- semantic ledger 实测只改变上述 8 个 source keys（其他 source path 变化 0）：terminal `4180 → 4188`、unreviewed `21940 → 21932`、partial 保持 `2999`，recipes 类别变为 8 terminal / 1709 partial / 1452 unreviewed；
- `:migration-tools:generateSemanticCoverage` 与 `verifySemanticCoverage` 均通过，digest 为 `a0536dc95e8195d5f96c9e48aea94cce81585cae738565b2b2aa4c5ef75ee5a6`；专项测试 3/3 通过，`git diff --check` 通过；
- 完整 `:migration-tools:test` 与独立 `:migration-tools:build` 通过；build 执行并通过 inventory、reviewed content、material/form/fluid、energy/transport/cover、machine、recipe、vanilla changes、progression 与 semantic coverage 全部门禁；
- 本批不运行 datagen，因为没有新增 runtime 或 generated resource。

## 风险与回滚

主要风险是把 `MODERN_REPLACEMENT` 误读为 recipe runtime 完成。031 的批级 `coverageBoundary`、逐条 evidence 和专项测试均明确限定为 identity-only；Calciner 的负向守卫防止凭名称补 target。

回滚只需撤销本批提交；没有 legacy 数据删除、runtime 注册、资源或 `CLAIMS.md` 变化。

## Implementer 自评

- 合规清单：9 个指定 keys 逐项审计；只写 031、本分片测试/报告和 semantic generator 必需产物。
- 偏离与原因：L85 没有充足现代证据，按 fail-closed 要求保持 `UNREVIEWED`，未凑满 9 个 terminal。
- 已知风险点：machine catalog 的 consumer 数只是 identity provenance，不代表处理逻辑已经接线；报告与 resolution 已明确该边界。
- 改进建议：后续 RM identity 分片都应同时锁旧 registry id、现代语义 path 和“无 target 时保持 UNREVIEWED”的负向用例。

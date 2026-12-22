# T128 RM.java 特殊 map identity 分片报告（2026-08-31）

## 1. 范围与基线

- 任务：`T128-RCP-RM-MAPS-SPECIAL`；现代基线 `d63fc8daee9b78630eacbbbf02c52ca65921868b`。
- legacy 基线：`3703e40308c8c030763fd6297dea8b210d2a77b1`；只读源文件 `src/main/java/gregapi/data/RM.java`，SHA-256 `7a10b29a135c8fc213e03e57e876d5b965b2bf904aba6c9c053089d70501ba02`。
- 独占行域：L137、L138、L142、L143、L146、L153、L154、L157、L158、L159、L160，共 11 个 T120 `recipes` key；不含 RM.java 其他行。
- 本批只裁定 legacy `RecipeMap` 对象的现代稳定身份；不增加 recipe data、机器执行逻辑或 GUI，不修改 `CLAIMS.md`，不触碰 012–016 resolution。

## 2. 逐项裁定

| legacy 行 / 符号 | T120 key | 现代证据 | 结果 |
|---|---|---|---|
| L137 `Hammer` | `recipes/gt.recipe.hammer-7753f0cac13f16f6` | `StarterRecipeMaps` 无 `HAMMER` 身份 | 保持 `UNREVIEWED` |
| L138 `Chisel` | `recipes/gt.recipe.chisel-0c2e80d5f31294ad` | `StarterRecipeMaps` 无 `CHISEL` 身份 | 保持 `UNREVIEWED` |
| L142 `ScannerVisuals` | `recipes/gt.recipe.scannervisuals-0989ac153ae34029` | `SCANNER_VISUALS = gt6modern:scanner_visuals` | `MODERN_REPLACEMENT` |
| L143 `ScannerMolecular` | `recipes/gt.recipe.scannermolecular-024b26443350d7df` | `SCANNER_MOLECULAR = gt6modern:scanner_molecular` | `MODERN_REPLACEMENT` |
| L146 `Fusion` | `recipes/gt.recipe.fusionreactor-8770b80b5bf986d7` | `FUSION = gt6modern:fusion` | `MODERN_REPLACEMENT` |
| L153 `BedrockOreList` | `recipes/gt.recipe.bedrockorelist-b91fba033decbd2e` | `BEDROCK_ORE_LIST = gt6modern:bedrock_ore_list` | `MODERN_REPLACEMENT` |
| L154 `ByProductList` | `recipes/gt.recipe.byproductlist-88712eaf86033e8a` | `StarterRecipeMaps` 无 `BY_PRODUCT_LIST` 身份 | 保持 `UNREVIEWED` |
| L157 `BlastFurnace` | `recipes/gt.recipe.blastfurnace-1579d4b3d2e20b29` | `StarterRecipeMaps` 无 `BLAST_FURNACE` 身份 | 保持 `UNREVIEWED` |
| L158 `VacuumFreezer` | `recipes/gt.recipe.vacuumfreezer-20233855c1a903cb` | 仅有独立 `FREEZER = gt6modern:freezer`；不存在 `VACUUM_FREEZER` | 保持 `UNREVIEWED`，禁止误映射 |
| L159 `Assembler` | `recipes/gt.recipe.assembler-c7d3dd7f318f0034` | `StarterRecipeMaps` 无 `ASSEMBLER` 身份 | 保持 `UNREVIEWED` |
| L160 `CNC` | `recipes/gt.recipe.cncmachine-cbc4b25602b7fd62` | `StarterRecipeMaps` 无 `CNC` 身份 | 保持 `UNREVIEWED` |

resolution 029 因此只含 4 个 `MODERN_REPLACEMENT` 条目；剩余 7 个 key 不创建无证据的终态，也不伪造 `PARTIALLY_MIGRATED`。

## 3. 语义边界

- D075 的 machine-catalog 方案把机器所绑定的 legacy recipe-map 字符串转成稳定、语言无关的现代 `RecipeMapId`；本批只复用这个已接受的身份边界。
- `SCANNER_VISUALS` 与 `SCANNER_MOLECULAR` 保持为两个不同身份；`FUSION` 与 `BEDROCK_ORE_LIST` 同样不折叠到其他 map。
- `FREEZER` 与 legacy `VacuumFreezer` 是不同 map。现代存在 `FREEZER` 不能作为 L158 的终态证据。
- map identity 存在不等于任何 recipe 已迁移，也不证明 scanner/fusion/bedrock drill 的输入输出、特殊值、功率、显示列表或运行时行为。

## 4. 验证

- `RmSpecialMapIdentityResolutionTest` 4/4 通过，锁定 11 个分片 key、4 个精确 target、7 个 `UNREVIEWED` 以及 `FREEZER`/`VacuumFreezer` 不混同。
- 完整 `:migration-tools:test` 通过。
- `:migration-tools:generateSemanticCoverage` 与 `:migration-tools:verifySemanticCoverage` 均通过；生成 digest 为 `6884a6eec11bef98b5da704ace69a8134f3bd4c57f96bd618b6852536f939ffa`。
- 全局 ledger 仅发生预期计数变化：terminal `4180 -> 4184`、`UNREVIEWED 21940 -> 21936`、`MODERN_REPLACEMENT 35 -> 39`、partial 保持 `2999`；`recipes` 类别只发生 terminal `0 -> 4`、`UNREVIEWED 1460 -> 1456`、`MODERN_REPLACEMENT 0 -> 4`、partial 保持 `1709`。
- `git diff --check` 通过。
- full `test build` 由控制者在远端 builder 执行；本 agent 只报告实际完成的本地 focused 验证。

## 5. 剩余风险

- 7 个未终态 map 仍阻塞 T129；解锁需要各自独立的现代稳定身份与测试证据，不能从相近 map 名称推断。
- 4 个已终态条目只关闭旧 `RecipeMap` 对象表示层；对应 recipe content 和 machine runtime 仍由 T127E/F 的后续切片负责。

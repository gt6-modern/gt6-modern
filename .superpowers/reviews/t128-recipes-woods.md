# T128-RCP-SRC-WOODS 实现者报告

## Task

`T128-RCP-SRC-WOODS — Loader_Recipes_Woods.java source-local semantic review`

基线：`e5626cbcff5089bc4ca455cde178b4c2a0c1f8c1`；固定旧版：`3703e40308c8c030763fd6297dea8b210d2a77b1`。

## Changed

- 新增 `migration/resolutions/024-t128-recipes-woods.json`，只终态关闭经逐项证明的 15 条纯可选外模配方：Forestry 12 条（L104–117）与 Railcraft/Immersive Engineering 3 条（L157/L158/L172），全部为 `PHASE_13_COMPAT`。
- 新增确定性草拟脚本 `tools/migration/scripts/generate-woods-resolutions.ps1`。脚本显式审计全部 71 条 Woods source keys，但只输出上述 15 条；其余 56 条没有已存在的 proven slice，保持 `UNREVIEWED`，不冒充 `PARTIALLY_MIGRATED`。
- 新增 `T128RecipesWoodsResolutionTest`，锁定 sourcePath、71/15/56 边界、五类 blocker、current-main reachability、旧版可选模组 gate、WoodDictionary 产量/工具变量及 resolution 009 无重叠。
- 新增 batch-local 测试快照 `external-resolutions-012-016-444b3fd.json`：固定其他作者 PR #62 exact head 的 389 个唯一 source keys 与 `73/116/11/185/4` 分批计数；测试要求快照非空、计数和版本均精确匹配，并断言 Woods 15-key set overlap 为 `0`，不依赖候选 checkout 中并不存在的 012–016 文件。

审计分桶（全部来自 T120 inventory 与 pinned source 逐行核对）：

| 组 | 行 | 数量 | 本批处理 |
|---|---|---:|---|
| GT6 fireproof logs/beams/planks/slabs | 48–99 的 41 个活动调用点 | 41 | 保持 `UNREVIEWED`；现代 fireproof block 身份、注册与资源已存在，缺少旧版 `4/16` metadata 木种映射及 recipe parity |
| Forestry fireproof family | 104–117 的 12 个活动调用点 | 12 | `PHASE_13_COMPAT`；整个调用块受 `MD.FR.mLoaded` 保护 |
| GT6 rubber leaves/saplings | 122–125 | 4 | 保持 `UNREVIEWED`；`Leaves_AB`/`Saplings_AB` species metadata 与获取路径未落地 |
| Static wood-dust Squeezer | 126–130 | 5 | 保持 `UNREVIEWED`；身份可解析，但 current-main closure 不含五种输入 dust，不能宣称可达 |
| Railcraft/IE ties/creosote wood | 157/158/172 | 3 | `PHASE_13_COMPAT`；输出均为可选 Railcraft identity |
| WoodDictionary dynamic families | 179/200/215/262/285/302 | 6 | 保持 `UNREVIEWED`；需 per-species yield/tool/selector parity rule，不静态手抄 |
| **合计** | | **71** | **15 terminal + 56 unchanged UNREVIEWED** |

## Legacy references

- `legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Woods.java` L46–130：GT6/Forestry 防火配方与 Squeezer 产量。
- 同文件 L154–180：Railcraft/IE gate、WoodDictionary log 配方、charcoal/creosote 动态产量。
- 同文件 L188–305：Beam/Plank/Stair/Slab per-species 产量、工具配方、CNC lubricant selector 与 petrified-wood Injector 配方。
- `migration/generated/legacy-inventory.json`：该 sourcePath 恰有 71 个 recipe-registration keys。
- `migration/generated/recipe-catalog.json`：71 个调用点的 map、EU/t、duration、args 与 loop-context 证据。
- `migration/generated/progression-report.json`：current-main 可达闭包仅从 Cu/Au/Fe/Sn ore 开始；没有 `wood_rubber/spruce/blue_spruce/maple/rainbowood` dust 可达节点。

## Behavior preserved

- Forestry 与 Railcraft/IE 行不被伪造为 GT6 base 内容；它们只在对应可选模组身份存在时才有意义。
- GT6-owned fireproof 木块不会被偷换成 vanilla 木块；metadata 对应、WaxRefractory plate/foil 数量、Potion Fire Resistance 浴液量与时长全部留在 source/catalog 证据中。
- Rubber leaves/saplings 的 `0/8` metadata 与 `L/72`、`L/4` 两档 Latex 产量保持可见。
- 五条静态 dust Squeezer 的 16 EU/t、16 tick、`L/9` 或 5 mB fluid 产量及 Wood dust 副产物保持可审计，但在输入不可达时不生成虚假可用配方。
- `WoodDictionary.LIST_WOODS/LIST_BEAMS/LIST_PLANKS` 的 per-species `mPlankCountBuzz`、`mStickCountLathe`、`mCharcoalCount`、`mCreosoteAmount`、club/tool 材料与 `ST.tag(0)` selector 继续作为未来 parity rule 的硬边界。

## Intentional differences

None. 本批只做诚实裁定；没有改变运行时、配方值或木种语义。

## Validation

- `generate-woods-resolutions.ps1` 双跑 SHA-256 一致：`C7465C4520927ACB31261A8305A8DB7DFAE6EB1696BCBB4DE8505590D9075F76`。
- PowerShell 静态核对：Woods inventory `71`；resolution 024 `15`；residual `56`；15/15 keys 均属于唯一 sourcePath；与 resolution 009 overlap `0`。
- 修复外部 overlap 非死断言后，以控制者放行的本机共享 Temurin 21 重跑 `:migration-tools:generateSemanticCoverage`、`:migration-tools:test --tests org.gt6modern.tools.migration.T128RecipesWoodsResolutionTest`、`:migration-tools:verifySemanticCoverage`，三项均通过；generate/verify digest 同为 `fe54806929970fb227d82dab970be426917e39ff534ddab77cf588e383f65162`。
- 官方生成结果相对候选提交恰改 15 个键，唯一 sourcePath 为 Woods，全部为 `PHASE_13_COMPAT`；其余 56 个 Woods keys 仍为 `UNREVIEWED`。ledger SHA-256 为 `27235E4050813D0C23B00633D13EF651A587B50624E765CAE019B69C1B01F880`，summary SHA-256 为 `58BD7DB1C91CDA56A6017EF1DD7B302113B55C087C24349E7025B01870F33993`。
- Summary delta：terminal `4180 -> 4195`，partial 保持 `2999`，unreviewed `21940 -> 21925`，recipes terminal `0 -> 15`，recipes unreviewed `1460 -> 1445`，`PHASE_13_COMPAT` `298 -> 313`。
- 2026-08-31 live audit：从其他作者开放堆叠 PR #62 exact head `444b3fdede71622b0d9fe844cf320fc6c16167d5` 读取 resolution 012/013/014/015/016，分别为 `73/116/11/185/4` 条，共 389 个唯一 keys，与 Woods 15-key set 的 overlap 均为 `0`。
- 本地 overlap 守卫不读取候选 checkout 中缺失的外部 resolution 文件；它读取上述 exact-head 导出的 batch-local 389-key 快照（SHA-256 `275857D3F2496A056081CF2A5E611A6719814217797658AC38BA768D07CEAFFB`），并强制断言 schema、head、逐批计数、总数、唯一性与 overlap，避免空循环通过。

## Documentation updated

- 仅本 batch-local 报告；未修改 `CLAIMS.md`、`DECISIONS.md`、`LEGACY_MAPPING.md`、`PARITY_MATRIX.md` 或其他 agent 独占文档。

## Risks / TODO

- 56 条 GT6 base keys 仍为 `UNREVIEWED`，这是有意的诚实边界，不是完成声明。需要后续木块/树木资源、可达 producer 与 WoodDictionary parity rule 批次逐项关闭。
- 本批没有迁移 recipe，因此不存在可以诚实执行的 runtime parity acceptance；守卫只证明为何不应迁移及 15 条 Phase 13 边界。
- 本批按控制者给定的最小门禁验证，未自行扩大到全仓 `test build`，也未连接或修改远端构建宿主。

## Next task

返回 batch4 controller；不开始相邻 sourcePath。

## 自评

1. 合规清单：✅ 完整读取治理/计划/T127F/T128；✅ 只审计 Woods 的 71 keys；✅ resolution024 changed-key set 恰为 15；✅ 56 个无 proven slice 的 base keys 保持 `UNREVIEWED`；✅ 不重复 009/外部 012–016；✅ 保留 OreDict/WoodDictionary 木种、产量与工具语义；✅ focused Gradle 门禁通过；✅ 未修改服务器宿主。
2. 偏离与原因：初次 Gradle 因宿主未配置 Java 而未启动；控制者随后明确放行共享 Temurin 21 路径，本机三项最小门禁均通过。未自行扩大到全仓 `test build`。
3. 已知风险点：resolution 024 的 15 条终态依赖“输出全为外模 identity”的逐行判断；L158 输入是 GT6 treated slab，但输出为 Railcraft tie，仍不承担 base progression，因此归 Phase 13。
4. 改进建议：后续 source-local T128 简报应明确“无 proven slice 时保持 UNREVIEWED”以及 generated ledger 仅在控制者放行后刷新，避免并行 agent 各自误推 PARTIALLY_MIGRATED 或争用构建器。

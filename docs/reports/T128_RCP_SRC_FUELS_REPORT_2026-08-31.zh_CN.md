# T128-RCP-SRC-FUELS：`Loader_Fuels` 语义覆盖报告

## 结论

本批固定审计 pinned GT6 `Loader_Fuels.java` 的 108 个 T120 `UNREVIEWED` recipe source keys。结果为：

- 27 个只会在外部流体名称已注册时生效的调用，按 D072 终结为 `PHASE_13_COMPAT`；
- 81 个 GT6-owned/base 或混合动态调用保持 `UNREVIEWED`；
- 0 个调用标为 `PARTIALLY_MIGRATED` 或 `MIGRATED`；
- 0 个 runtime reviewed rows，因此没有创建预留的 `batch-009-fuels`。

这不是燃料系统已迁移的声明。现代端没有对应的 fuel recipe maps、fluid-only fuel energy model 与机器燃料消耗接线；在这些能力和 parity tests 落地之前，将 base 行改成 partial 会虚增覆盖。

## 审计边界

- legacy commit：`3703e40308c8c030763fd6297dea8b210d2a77b1`
- source path：`src/main/java/gregtech/loaders/b/Loader_Fuels.java`
- T120 source keys：108
- legacy map 分布：`FM.Burn` 56、`FM.Engine` 18、`FM.FluidBed` 5、`FM.Gas` 12、`FM.Hot` 16、`FM.Turbine` 1
- 本批 resolution：`migration/resolutions/020-t128-recipes-fuels.json`
- 明确未触碰：`CLAIMS.md`、其他 source path、外部 012–016 resolution batches

legacy 中六个已经注释掉、因而不属于这 108 个 source keys 的调用继续排除：L214、L215、L219、L224、L225、L226。本批没有把它们重新裁成 coverage rows。

## 27 个 Phase 13 调用

每条 020 entry 都独立记录以下 legacy 语义：fuel map、负的单位/tick 速率表达式、duration ticks 表达式、绝对总能量表达式、输入流体及 mB 数量、输出流体及 mB 数量、原始 optional registry gate。分组如下：

| legacy 行 | 外部流体/gate | 数量 |
| --- | --- | ---: |
| 65、67、69、71、73、75 | `Oil_Canola`、`Oil_Plant`、`Oil_Heavy2`、`Oil_HotCrude`、`Oil_Light2`、`Tar` 的 `.list(...)` 注册过滤 | 6 |
| 78–79 | `JetFuel.list(1)` | 2 |
| 126–127 | `Reikanol.list(1)` | 2 |
| 130–131 | `BioDiesel.list(1)` | 2 |
| 134–135 | `BioFuel.list(1)` | 2 |
| 138–139 | `FL.exists("hootch")` | 2 |
| 142–143 | `FL.exists("fire_water")` | 2 |
| 146–147 | `FL.exists("rocket_fuel")` | 2 |
| 172–173 | `FL.exists("ic2biogas")` | 2 |
| 176 | `LPG.list(7)` | 1 |
| 194、196、198、200 | `Lava_Volcanic`、`Hot_Water`、`Water_Hot`、`Water_Boiling` 的 `.exists()` | 4 |

T127C 的 fluid catalog 已将这些主 alias 判为 D072 `PHASE_13_COMPAT`；`hootch`、`fire_water`、`rocket_fuel`、`ic2biogas` 和 `tarfluid` 不属于 GT6-owned catalog。相反，`naturalgas` 与 `gas.natural` 都解析到 owned `gt6modern:gas_natural_gas`，因此它们没有被错误归到 Phase 13。

## 81 个诚实 blocker

现代 `StarterRecipeMaps` 没有 `Burn`、`Engine`、`FluidBed`、`Gas`、`Hot` 或 `Turbine` fuel map。现有 processing models 要求正向 process energy，且不能表达 legacy `addRecipe0/addRecipe1` 的负 `mEUt` 产能、fluid-only 输入、燃烧副产物和机器按 fuel-map 消耗的组合语义。catalog machine shell 也尚未把真实 fuel inventory/tank 接入 tick。

因此以下两组保持 `UNREVIEWED`：

- 5 个 `FM.FluidBed` 动态材料/形态循环调用；
- 76 个 GT6-owned/base 流体调用，或同时覆盖 owned 与 foreign 名称的动态集合调用。

后续最小解锁条件是：新增独立 fuel domain model；为六张 map 定义 lookup/consume/output 语义；接入 machine tank/inventory；证明 `abs(rate × duration)`、mB 守恒、副产物与 gate parity。仅有材料或流体注册并不足以宣称 recipe runtime parity。

## 变更与生成证据

- 新增 020 resolution batch：27 个 `PHASE_13_COMPAT` entries，81 个 blocker 不写入 resolution entries；
- 新增 `FuelResolutionLedgerTest`：锁定 108 个源调用、六张 map 的精确数量、27 条逐项值/单位/gate、D072 foreign/base 分界、六条注释调用排除和最终 `27 + 81` ledger 状态；
- 重新生成的 semantic ledger 只有 27 个变化行，全部属于本 source path，其他 source path 变化数为 0；
- 全局计数增量：terminal `+27`、partial `+0`、unreviewed `-27`；当前全局为 terminal 4207、partial 2999、unreviewed 21913。

## Codex 自测

- `:migration-tools:generateSemanticCoverage --no-daemon`：通过，digest `1d29371707081be18875164754745c2e3a438f6966d393a8b45bb5bab57770aa`
- `:migration-tools:test --tests org.gt6modern.tools.migration.FuelResolutionLedgerTest --no-daemon`：通过
- `:migration-tools:verifySemanticCoverage --no-daemon`：通过，同一 digest
- `git diff --check`：通过

上述为 Codex 侧静态/生成器验证，不是游戏内 fuel runtime 验收；本批没有新增可运行 fuel 行，因此没有虚构 GameTest 或真人验收证据。

## 风险与回滚

主要风险是将“外部名称不存在时无 base 行缺口”的 Phase 13 终结误读为现代燃料功能已实现。020 的逐条语义字段、专项测试与保留的 81 个 `UNREVIEWED` 状态共同防止这种误读。

回滚只需撤销本批 commit；它不迁移或删除 legacy 数据，不改 runtime 注册，不改 CLAIMS，也不触碰其他 source path/resolution batches。

## Implementer 自评

- 范围遵守：通过；只改 020、本批测试/报告及其两份必需生成产物。
- 语义保真：通过；27 条终结项逐条保留 map、rate、duration、mB、outputs 与 gate。
- ledger 诚实性：通过；81 个无 runtime/parity 的 base 行保持 `UNREVIEWED`，没有 blocker-only partial。
- 验证充分性：本批专项与生成器门禁已通过；完整远端 build/datagen 由主控统一低并发调度。

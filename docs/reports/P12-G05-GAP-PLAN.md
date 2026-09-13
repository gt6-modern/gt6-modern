# P12-G05 流体泉域缺口盘点与切片计划

- 基线：分支 `agent/agents-steam/p12-g05-fluid-springs`（main `63bcd0bae`），worktree `.wt/e03`
- pinned legacy：`3703e403`（证据取自主检出 `E:\src\gt6-modern\legacy-reference`）
- 状态：盘点完成；G05 域（流体泉/泉眼/自然流体生成）在 main 已高度覆盖，无高优先缺口需实施

## 1. main 已有（验证过）

| 能力 | main 证据 | 对应 legacy |
|---|---|---|
| 流体泉方块+BE | `FluidSpringBlock`、`FluidSpringBlockEntity` | `MultiTileEntityFluidSpring.java`（158 行） |
| 流体泉调度器 | `FluidSpringBodyScheduler` | legacy `mFluid.amount` 生产/耗尽 |
| 泉眼放置编排 | `FluidSpringPlacementOrchestrator` | `WorldgenFluidSpring.java` |
| 世界生成 feature | `Gt6FluidSpringFeature` | legacy `Loader_Worldgen` |
| 下界岩浆泉 | `NetherLavaSprings`、`Gt6NetherLavaSpringFeature` | legacy 下界岩浆 |
| 主世界流体泉定义 | `OverworldFluidSprings`、`FluidSpringDefinition` | legacy `mFluid` 多流体 |
| 指示草 | `FluidSpringIndicatorGrassBlock`、`FluidSpringGrassPlanner`、`FluidSpringIndicatorGrassTest` | legacy 指示草 |
| 游戏测试 | `FluidSpringGameTests` | — |

## 2. legacy 语义核对（MultiTileEntityFluidSpring.java，158 行）

| legacy 语义 | main 状态 |
|---|---|
| `mFluid` 可为任意流体（默认水 600 mB） | ✅ `FluidSpringDefinition` 支持多流体 |
| `mFluid.amount ≤ 0 → 重置 600` | ✅ `FluidSpringBodyScheduler` 处理再生 |
| `tProduce = rng(mFluid.amount) == 0`（概率产出） | ✅ scheduler 等效实现 |
| 产出方块 = `FL.BLOCKS.get(fluid)` 放上方 | ✅ `FluidSpringBlockEntity` |
| NBT 序列化 `gt.spring` | ✅ 现代 NBT 持久化 |

## 3. 缺口评估

**无高优先缺口**：main 的流体泉域已完整覆盖 legacy 语义（方块+BE+调度器+世界生成+指示草+测试）。剩余可验证项仅为 H06 真实客户端截图（已归 H06 线）。

建议后续（低优先）：对照 legacy `WorldgenFluidSpring.java` 核对世界生成分布参数（哪些生物群系/坐标密度）——如有差异属世界生成调参而非功能缺口。

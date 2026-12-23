# P12-G08 S2 — 蜂线收口：GAP-1 蜂机配方 + GAP-2 Bumblelyzer 机器壳

基于 S1 审计（6ea6cd1bb）中 GAP-1 与 GAP-2 的实施切片。分支基于 `agent/captain/p12-g08-s2-bee-close`，基线 `6ea6cd1bb`。

## 提交列表

| commit | 内容 |
|---|---|
| `8cd207db8` | S2 主体：Bumbliary 双机配方 + Bumblelyzer 五档机器壳 |
| `7330d6db5` | 修复 runtime 测试访问器（`scan()` → `scanned()`） |
| `609fcddb7` | 泛型修正（`List<? extends Supplier<...>>`）+ 补 Block import |
| `c051a86fd` | item-state audit 声明 5 个 Bumblelyzer BlockItem |
| `a339afbf5` | **修复生产 bug**：tiny paper plate 应查 `catalogFormItems()`（原查 `materialFormItems()` 永远 miss → 机器永远不认盘子） |
| `0c2578308` | 修正直通断言（零消耗 = 盘子留在槽内） |

## GAP-1：Bumbliary 双机合成配方（TDD，source_crafting）

逐行对齐 legacy `Loader_MultiTileEntities.java`（pinned 3703e403）：

- **Bumbliary 32741**（L2222）：`PPP/PBP/TdT` — P=wood_treated 板、B=蜂巢 32755、T=铁螺钉、d=螺丝刀。全忠实。
- **BumbliaryAdvanced 32007**（L2223）：`PRP/HBH/PCP` — P=不锈钢板、B=32741、C=箱子、R=beeCombCrossbred（PHASE_13）、H=千蜜罐。

GAP-1 偏差（PR 内声明，待 Owner 确认是否回补）：
- `R`: PHASE_13 材料未实装 → 以 comb_military 替代；
- `H`: container1000honey 未实装 → 以 honey_bottle 替代。

## GAP-2：Bumblelyzer 完整机器壳（Block/BE/Menu/Screen/注册/资产）

- **五档电压语义**（legacy L1608-1612 锚点，MTE 20541-20545）：maximumPacketSize = 32/128/512/2048/8192 EU，容量 = 600 tick × 档位输入（对齐 legacy BasicMachine 缓冲语义），EU family `gt6modern:electricity`，`consumeExact` 逐 tick 16 EU。
- **扫描配方**（`BumblelyzerLogic`，行为移植 `RecipeMapBumblelyzer.findRecipe`）：未扫描蜂 → 10 mB 蜂蜜 + 1 张 tiny paper 板，64 tick 产出已扫描孪生；已扫描蜂 → 1 tick 直通，零材料消耗。
- **配方层**：tier-1 实机配方 `WXW/ZMP/CYC`（M=casing_machine/不锈钢、C=OD_CIRCUITS→red_alloy 板、W=CABLES_01→铜细线、P=工业钻石、X=发射器→不锈钢板、Y=传感器→不锈钢转子、Z=蜂蜜瓶）；tier 2-5 配方与 legacy 材料映射待后续切片实装电压档专用材料后补齐。
- **持久化**：pending 输出 + 剩余 tick + 每 tick 能耗三字段，断电重载精确续跑（不重复计费）。
- 注册：5 实体方块 + 1 BE type + Menu/Screen + 5 BlockItem（audit 全数声明）+ capability（能源/物品/流体）+ 20 个资产生成 JSON + 中英 lang（coverage 15119→15124）。

## 验证（FNOS Docker，eclipse-temurin:21-jdk）

环境说明：文档指向的 192.168.88.9 无免密访问，本次验证在 FNOS（192.168.50.38）Docker 完成，非 88.9。

- `:core:test` **1417 条全绿**（含 BumblelyzerRuntimeTest 7 条）。
- `:neoforge:test` **969 tests, 25 skipped, 1 failed**；S2 相关 14 条（runtime 7 + shell 7）全绿。
- 迭代过程修掉的问题：Gradle 编译错 2 处、FML audit 缺声明 1 处、**生产 bug 1 处（plate 查错 map）**、测试断言 2 处。
- `VisualFamiliesManifestTest` 1 条失败为 **main 既有红基线**（依赖 node 的 manifest 派生校验，容器环境性），与本切片无关。

## Legacy 对齐与偏差汇总

1. `BatteryBoxBlockEntity.voltageTier` 指针不存在于当前 main（陈旧引用），五档语义直接按 legacy L1608-1612 的 NBT_INPUT 阶梯实装。
2. GAP-1 两处材料替代（comb_military / honey_bottle）如上。
3. Bumblelyzer tier-2..5 实机配方未开（依赖 OD_CIRCUITS/CABLES 各档材料覆盖度），tier-1 已实装。

## 范围

S2 按任务书收口 GAP-1+GAP-2。S3（PHASE_13 守卫口径 = Owner 决策 D-6）未开，待拍板。

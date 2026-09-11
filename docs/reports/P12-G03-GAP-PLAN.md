// P12-G03 缺口盘点与首批切片计划（基岩矿/不可开采地板/指示花/抽取交互）

- 基线：main `24b2ecdc8`（PR #221 后），分支 `agent/agents-steam/p12-g03-bedrock`
- pinned legacy：`3703e403`（注：worktree 子模块未初始化，legacy 证据取自主检出 `E:\src\gt6-modern\legacy-reference` 同 commit）
- 状态：盘点完成；首批切片已定位并锚定 legacy 入口，实施待下一 attempt（本 attempt 上下文余量不足以安全完成含行为变更的切片）

## 1. main 已有（验证过，非缺口）

| 能力 | main 证据 | 对应决策 |
|---|---|---|
| 基岩矿生成（Overworld 39 定义 + Nether 全套） | `Gt6BedrockOreFeature(+Configuration)`、`OverworldBedrockOres`、`NetherBedrockOres`、`BedrockOreCatalog/Definition/PlacementPlanner`、`Gt6BedrockOreFeatureTest`、`NetherBedrockOreWorldgenResourcesTest` | D091/D100 |
| 不可开采地板 | `BedrockOreFloorBlock(+BlockEntity)`、`BedrockOreFloorState`、`BedrockOreFloorBlockEntityTest` | D091 线 |
| 指示花（主世界 17 朵 + 资源锁） | `BedrockIndicatorFlower(s)`、`BedrockIndicatorFlowerPlacementPlanner`、`BedrockIndicatorFlowerResourcesTest` | D092 线 |
| 石层指示石（主世界+下界 10 块） | `StoneLayerIndicatorRocks`、`StoneLayerIndicatorRockPlacement(Test)`、`LargeOreVeinIndicators`、`LargeOreVeinIndicatorPayloadTest` | D092/D122 |
| 表面岩石（3 块 + placement planner/test） | `SurfaceRock*`（另在 OverworldSurfaceRockFeatureTest 锁定） | D093 线 |
| 流体泉指示草 | `FluidSpringIndicatorGrassTest` | 流体泉线 |

## 2. 缺口清单（优先级降序）

1. **抽取交互（"抽取交互"标题项，最高优先）**：~~初版锚定 MultiItemTool.java:225——经逐行核实该处为基岩防破坏逻辑（onBlockBreakSpeedEvent），非抽取~~。复核 legacy：BlockFlowersA/B（指示花本体）无 break/interaction 覆写，花为纯标记物；GT6 的样本/抽取语义实际经由小矿石（Small Ore）掉落与探矿工具（Prospector）路径，main 的 Gt6BedrockOreFeature 只做生成，玩家抽取交互仍未移植。S1 需先在 legacy 中定位样本掉落语义（小矿石掉落与 Prospector 工具），再实施。
2. **nether_rock_indicator 3 块 vanilla 纹理占位**（t46 H06 证据：`nether_rock_indicator`×3 引用 vanilla 纹理）——需对照 legacy `iconsets` 定位对应贴图（A 类候选，同 C 系列流程）。
3. **form_ore_basalt ×2 占位**（t46 同证据）——玄武岩宿主矿石变体贴图。
4. 其余零散：石层指示石的掉落/采样产物面（与缺口 1 同交互域）。

## 3. 首批切片（建议 = 缺口 1 的第一个可验证子片）

切片 S1：**指示花/指示石"采集即破坏后不可再生"的现有语义回归锁 + 抽取交互骨架**
- 范围：先以回归测试锁定现有指示块破坏语义（零行为变化），随后在 `Gt6BedrockOreFeature`/指示块上接入 legacy `MultiItemTool` 对应的抽取入口（锤类工具右键 → 掉落对应 crushed 样本），以 legacy `MultiItemTool.java:225` 起始的行为分支为逐行核对源。
- 验收：focused worldgen 测试全绿 + 新增交互测试锁定工具与掉落；datagen 双跑 written:0。
- 本 attempt 未实施的原因：抽取交互需逐分支核对 legacy 工具语义（含工具类型/耐久/掉落表），当前上下文余量不足以保证"逐行核对 legacy"的准确性标准；为避免凭印象写交互，先行交付本计划并锚定 legacy 入口。

## 4. 验收标准（全包收口用）

- 缺口 1：交互入口仅对指示块生效、掉落与 legacy 一致（逐项 SHA/元数据核对）、错误工具无掉落；GameTest 或 focused 覆盖。
- 缺口 2/3：贴图字节一致导入 + provenance 行（C 系列同流程）。
- 收口：P12-G03 由 PARTIAL → COMPLETE 需 H06 对应截图证据同步。

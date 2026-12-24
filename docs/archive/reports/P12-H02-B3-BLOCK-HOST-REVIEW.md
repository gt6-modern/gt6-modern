# P12-H02 B3 复核报告 — 方块宿主批（族级吸收模式）

- 任务：T-H02-14（B3 方块宿主批：先族级复核，按需实施）
- 基线：分支 `agent/agents-steam/p12-h02-visual-consolidation`（rebase 最新 main `71030d427` 后 head 含 B2 双 commit），专属工作区 `.wt/e03`
- 性质：只读复核 + 报告；未改资产与生产代码（复核结论：无需实施）。
- 日期：2026-09-09

## 1. 9 族基线归属一致性

- `node qa/derive-visual-families.js --check`：exit 0，manifest 字节稳定；逐族计数与 B0 锁定基线一致（9 族 / 3,708 / skipped 0）。
- 生成 blockstate 总数 = 3,708 = manifest 分母，**成员→族映射由 derive 脚本从模型结构推导，不存在手工归属表，归属一致性按构造成立**；本次复核用独立脚本重扫 `models/block` 全目录（3,759 个模型文件），与 blockstate 总数吻合（差额 51 = ore 族 stone/deepslate 双模型等一 form 多 block 情形），无孤儿、无缺失。

## 2. 已合并 batch6 内容逐项核实（#134/#138 吸收面）

| 内容 | main 现状 | 结论 |
|---|---|---|
| ore masks（#134，3 张 `block/material/{metallic,copper,shiny}/ore.png`） | 模型侧以 host(vanilla stone/deepslate) + ore mask + 材料色 tint 双层 elements 呈现（抽查 `deepslate_iron_ore.json` 命中 `FFC8C8C8` 等目录色） | ✅ 一致；host 使用 vanilla 石材是 **D 级设计呈现**（"colored masks over normal Stone/Deepslate hosts"，ASSET_PROVENANCE L65 在册），不是占位缺口 |
| colored clay（#138，4 张 `block/{brown,yellow,blue,white}_clay.png`） | `brown_clay.json` = cube_all + `gt6modern:block/brown_clay`（parent 仅引用 vanilla cube 形状，贴图为已导入 GT6 CC0 资产） | ✅ 一致；provenance L68 在册（`ColoredClayPitResourcesTest` 锁） |
| glowtus（#136，16 张）/ indicator 花（17 张） | provenance L69/L70 在册；专项测试锁（`GlowtusResourcesTest`、`BedrockIndicatorFlowerResourcesTest`） | ✅ 一致 |
| stone-layer / small-ore 宿主（#134 同批结论，D092–D100/D122 各 host lane） | `StaticMaterialModelProvider` 按 family 生成 stone/deepslate/gravel/sand/netherrack/endstone 六类宿主通道 | ✅ 一致 |

## 3. 缺口量化（不属本批实施范围的剩余分母，如实记录）

独立扫描 `models/block` 全部生成模型：
- **modern-or-layered 987**：引用 gt6modern 纹理或带 neoforge_data tint 的模型（材料 ore 宿主、clay、glowtus、indicator、stone-layer、机器/运输子树等）。
- **vanilla-only 2,772**：仅引用 vanilla block 纹理的模型，集中于 T127B/T127G 的材料/装饰方块（asphalt、bars、beam、bale 等）。

定性：这是 **D081 既有占位政策**的已知边界（材料方块形状批未启动），不是族归属错误，也不是 batch6 已合并内容与基线的矛盾。其体量（约占 plain-cube 族的绝大多数）即 H02 剩余分母的主体，属于后续"材料方块形状批"（需逐形状集的项目原创绘制或 legacy CC0 形状批决策），**不在 B3 复核批内擅自实施**——按 stop-that-shit 纪律，未获裁定不批量生成 2,700+ 张形状资产。

## 4. 结论与建议

1. B3 范围内（ore masks / colored clay / stone 宿主 / glowtus / indicator / stone-layer）**无缺口，无需实施**；batch6 已合并结论在 main 全部成立。
2. 建议后续：将"2,772 vanilla-only 方块模型"列为 H02 下一阶段的唯一大项，先由 captain 裁定形状集来源（项目原创 vs legacy CC0 形状集分批导入），再按视觉族分批（每批一 PR + datagen 确定性 + provenance）。在该裁定前，任何批次不得触碰这些模型。
3. provenance 零新增、账本零改动、9 族 manifest 分母不变（`--check` 通过）。

## 5. 验证命令

- `node qa/derive-visual-families.js --check` → exit 0（字节稳定）。
- 独立脚本重扫 blockstates（3,708）与 models/block（3,759）并与 manifest 对账。
- 抽查 `brown_clay.json`、`deepslate_iron_ore.json` 模型接线与 provenance 行对齐。

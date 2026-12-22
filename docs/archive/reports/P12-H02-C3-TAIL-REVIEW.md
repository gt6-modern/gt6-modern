# P12-H02 C3 甄别报告 — census 尾部 84 项（23 小簇）

- 任务：T-H02-24（C3 尾部确认与实施）
- 基线：分支 `agent/agents-steam/p12-h02-visual-consolidation`（head `008aa3baf` 之上），专属工作区 `.wt/e03`
- 性质：只读甄别 + census 标注；结论：**全部 84 项为 by-design / 既有决策覆盖，无需实施**，未改任何资产与生产代码。
- 日期：2026-09-09

## 1. 甄别分布（84/84 逐项标注，census note 已同步）

| 类别 | 数量 | 判定 | 依据 / 决策 ID |
|---|---|---|---|
| 树干/树苗（bluemahoe/bluespruce/cinnamon/coconut/hazel/maple/rainbowood/rubber/willow 的 log、log_top、sapling） | 27 | by-design — G06 已合并呈现；最终树艺归 P12-H04 | D140（G06 owner-approved 树产品适配，PR #204 线） |
| 管道部件（brass_item_pipe_*、bronze_fluid_pipe_*：center/arm×6） | 16 | by-design — T085 记录的"项目原创生成的 multipart 模型引用 vanilla Cut Copper/Yellow Terracotta"即既有呈现；所有者 P12-H03 | T085 / ASSET_PROVENANCE 叙述 |
| 下界晶体（nether_crystal_arsenopyrite…tetrahedrite） | 12 | by-design（推迟）— **D107**：临时项目原创 amethyst 呈现，最终晶体艺归 T127H/H02-H06 后续批 | **D107** → H02 后续"晶体艺批"（本批不实施） |
| 指示石/岩石/基岩矿（bedrock_ore、bedrock_small_ore、nether_rock_indicator_*×10、surface_rock_*×3） | 16 | by-design — vanilla 宿主即设计呈现（指示石显示宿主方块） | D091/D092/D100/D122 指示石与宿主通道 |
| 流体基础设施（fluid_spring、fluid_spring_indicator_grass_{brown,green,yellow}、gt_liquid_body） | 5 | by-design — 共享流体回退/贴图基础设施 | issue #38/#39 修复线（D 记录） |
| 小计 | **84** | 全部 by-design / 决策覆盖 | 无"需替换"子集需在本批实施 |

## 2. 勘误（t41 Minor ①）

- **计数勘误**：t40 曾称本 H02 线导入"18 个 rail 贴图/模型"，实为 **20 个**（rail_booster 10 + rail_detector 10，对应 10 种金属 × 2 类；t40 任务 output 与本线此前文案一并以此为准）。
- **defer 11 项注记已落实**：cfoam（fresh/hardened/owned 变体歧义）与 10 条 plain rail_<metal> 的 census note 已改为具体延后理由；plain rail 的显式候选 `iconsets/RAIL_STRAIGHT_<METAL>.png`（pinned iconsets 实测 11 个金属全有）已逐行标注为下一批导入候选；rail_road 单独标注 STRIPE/REFLECTOR 双变体歧义。

## 3. 结论

- 84 项全部为 by-design 或既有决策覆盖：无"需替换"子集需要本批实施，故仅输出本甄别报告（census note 已逐行标注类别与决策 ID）。
- 唯一实质后续项：12 个 nether_crystal 的最终晶体艺（D107 指定归 T127H/H02），建议单列"H02 晶体艺小批"（来源裁定：legacy 晶体贴图核验 vs 项目原创），与 C1 后续子批并列排期。
- census TSV 84 行 note 已标注；iron_block（2,569→C1 已消化 19+72 后的余量）与 stone（119→C2 已消化 27 后的余量）行的既有标注不变。

## 4. 验证

- census 行数不变（2,772 + 表头）；仅 note/source_class 列更新，分母与族归属不变。
- 未动资产、生产代码、语义账本；`--check` 类锁不受影响。

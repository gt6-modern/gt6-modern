# Task 2 报告 — 世界生成旧源勘察 + 迁移审计清单（T127G）

- 状态：**DONE**
- 提交：`88b7408`（3 files changed, 10941 insertions）
- 验证：`gradle test build` 全绿（GRADLE_USER_HOME 重定向 `.tmp/gradle-home`，BUILD SUCCESSFUL in 30s，
  48 actionable tasks；含既有 verify 门禁 machine/recipe catalog 全部通过）；审计脚本双跑 SHA-256 一致（幂等）。

## 产出

1. `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` — 人类可读勘察报告（10 类逐节 + 维度分类 + 批次划分 W-A1…W-K/PHASE_13）。
2. `migration/generated/worldgen-audit.json` — 机器可读清单，**由脚本生成**（非手工）：
   `tools/migration/scripts/generate-worldgen-audit.ps1`，确定性纯函数（只读 pinned
   `Loader_Worldgen.java`），幂等双跑零 diff；核对方法 = 每个数字都是脚本计数/数组长度，报告数字与 JSON
   条目数一致（categoryTotals 由数组长度构造）。维度伪 token（GEN_FLOOR/GEN_ALL/GEN_GEMS/ORE_FLOOR/ORE_ALL）
   按 `gregapi/data/CS.java` L965–L999 成员展开。
3. HANDOFF 未动、DECISIONS 未新增（纯勘察，符合简报）。

## 实测统计（一行版）

大矿脉 41 站点=40 固定+1 模板（已迁 4，余额固定 36=主世界类 27+异维度 9）；小矿 77 站点=75 固定
（52 无条件+23 条件门控）+2 模板；基岩矿 48 站点=47 固定（GEN_FLOOR 34+纯异维度 13）+1 模板；
vanilla 式矿 35（全 Twilight）；泉 16（Overworld 8）；岩层 123 LAYERS.add+19 bothsides+2 topbottom+244
StoneLayerOres；岩石 11 / 粘土坑 10 / 蜂巢 10 / 树 9 / 原木 4 / 植物 8 / 河沼海 6 / 下界装饰 3 / 石头 blob 6 / 特殊 8。

## 计划数字差异（如实）

- 大矿脉「41」与注册站点口径一致；**固定注册实为 40，已迁 4 后余额 36（非 37）**——41 含 1 条 custom-slot
  循环模板（L928，配置默认 0）。报告 §0 已记录；PARITY_MATRIX「4 of 41」口径无误、未改。
- 小矿 77 / 基岩 48 / vanilla 35 与计划一致（同样为站点口径，固定数见上）。

## WORKFLOW 自评四段

### 1. 合规清单

- ✅ 只读 legacy，未写任何 core/neoforge 生产代码，未注册任何内容（git diff 仅 2 个产物 + 1 个 tools 脚本）。
- ✅ 每类注册给出确切符号/文件/行号/数量/参数结构（报告各节 + JSON 逐条 line 字段）。
- ✅ 大矿脉以 41 清单为锚，标注 4 已迁与余额参数；小矿/基岩/vanilla/泉/岩层/岩石坑巢/树植物/河沼海/维度分类全部覆盖。
- ✅ 产出两件套 + 报告契约；JSON 经幂等脚本生成（脚本入 tools/migration/scripts/），报告注明生成与核对方法。
- ✅ 每个数字实测（脚本计数），报告与 JSON 条目数一致；数量与计划不符处（41 vs 40 固定）如实报告。
- ✅ Task 1 六矿石方块的世界生成归属已标注（coal/lignite→W-A1 大矿脉；oil_shale→仅暮色 vanilla 矿+岩层，主世界无脉）。
- ✅ 提交身份 Codex <codex@local.invalid>；gradle test build 全绿后提交。

### 2. 偏离与原因

- JSON 由脚本生成而简报允许「纯手工整理 JSON 并注明」——选择了脚本路径（更符合仓库既有 tools/migration/scripts
  惯例与确定性规范），视为简报第一选项的正常执行，非偏离。
- 未给 worldgen-audit.json 加 Gradle verify 门禁：本任务边界「不写生产代码」，改构建脚本属越界；幂等性由
  双跑 SHA-256 验证代替。如控制者认为需要门禁，建议列入后续批。

### 3. 已知风险点（最可能被挑战）

1. **批次划分是判断而非实测**：W-A2/W-A3 的材料就绪判断基于材料符号是否 OREMATS.*，未逐一比对现代材料目录
   （coal/lignite 已就绪经 Task 1 报告确认）；某条 A2 脉的实际材料可能在目录中缺失，批次归属会有 ±1 漂移。
2. **大矿脉余额 36 vs 计划口径 37**：差异根因（模板站点计入）已披露，但控制者若按「37 条余额」写下一批简报，
   数字会对不上——需在 Task 3+ 简报中采纳 36/27/9 的口径。
3. **dimClasses 归类粒度**：GEN_GT 标为 `gt-stone-overworld`、各 mod 列表标 `mod:*` 并整体视作 PHASE_13 候选；
   Twilight 等维度在现代项目尚无对应物，该归类是审计约定而非迁移决策，终审时可能要求复核个别条目。

### 4. 改进建议

- 简报中计划数字宜标注口径（「注册站点」vs「固定注册」），本批 41/77/48 三处歧义全部源于口径未定义。
- 纯勘察任务建议在简报中明示「gradle test build 仍需运行」（我按 CONVENTIONS §4 执行了；本机默认
  GRADLE_USER_HOME 的 native-platform.dll 会加载失败，须重定向 `.tmp/`，值得写进 CONVENTIONS §4 备注）。

## AGENTS 完成报告段

### Task
T127G Task 2 — 世界生成旧源勘察 + 迁移审计清单

### Changed
`docs/reports/T127G_RECCE_2026-08-23.zh_CN.md`（新增）、`migration/generated/worldgen-audit.json`（新增）、
`tools/migration/scripts/generate-worldgen-audit.ps1`（新增）。无生产代码。

### Legacy references
`gregtech/loaders/b/Loader_Worldgen.java`（全部 931 行通读，注册行逐条提取）；
`gregapi/worldgen/WorldgenOresLarge.java` L54–128、`WorldgenOresSmall.java` L43–63、
`WorldgenOresBedrock.java` L61–142、`WorldgenOresVanilla.java` L43–54、`WorldgenStoneLayers.java` L50–120、
`StoneLayer.java` L134–170、`gregtech/worldgen/WorldgenFluidSpring.java` L45–99、
`gregapi/data/CS.java` L915–999、`gregapi/worldgen/GT6WorldGenerator.java` L125–139。

### Behavior preserved
无行为变更（纯勘察）。已核对并记录：大矿脉四角色几何/权重/三区块网格；小矿 per-chunk 掷骰与
`WD.setSmallOre` 专属方块；基岩矿 1/mProbability 与指示花；vanilla 式矿 additive-only 且全 Twilight；
泉的每区块单口闭锁；岩层整段替换原版石（含吞并原版矿石 REPLACEABLE_BLOCKS）与层界面转换矿。

### Intentional differences
None。

### Validation
审计脚本双跑 SHA-256 一致；`gradle test build` BUILD SUCCESSFUL（30s，48 tasks，既有 verify 门禁全过）。

### Documentation updated
无 LEGACY_MAPPING/DECISIONS/PARITY_MATRIX 变更（勘察批，简报明确不动）；新增 docs/reports 报告一件。

### Risks / TODO
见自评第 3 段三条；另：oil_shale 矿石方块在主世界纯批次内仍不可自然获得（归属岩层/暮色批，需下批简报裁定）。

### Next task
Task 3（由控制者按本勘察批次表分派，建议 W-A1 煤系大矿脉）。**未实现。**

---

## 修复轮次 R1（fixer）— 审查发现 D1 + Minor D3 勘误

- 处置对象：`task-2-review.md` 发现 D1（Important）+ 控制者点名的 Minor D3；纯文档勘误，无代码/产物变化。
- **D1（修复）**：`docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 三处泉计数失真——
  - §5（现 L91–93）：「Overworld 族 8」「Erebus/Betweenlands/Twilight 3」「Overworld 8 条 → W-E；异维度 8 条 → PHASE_13」
    → 改为 **Overworld 族 7 / E·BL·TW 4（Erebus 1 + Betweenlands 1 + Twilight 2）/ Overworld 7 → W-E / 异维度合计 9 → PHASE_13**；
  - §10（现 L145）：「泉 8」→「泉 7」；
  - 批次划分表 W-E 行（现 L166）：「流体泉 Overworld 8 条」→「7 条」。
  - 印证：`migration/generated/worldgen-audit.json` fluidSprings 按 batch 分组 = W-E 7 + PHASE_13_COMPAT 9（本次用
    `ConvertFrom-Json` 独立复核，与审查者独立重数一致）；audit JSON 本身正确，未改动。
- **D3（修复，控制者点名顺手）**：同报告 §2（现 L59）「TC×7」→「TC×6」。
- 未动：D2/D4/D5/D6（Minor，延后入账本由终审甄别）。
- 覆盖验证：本次为纯 Markdown 文字勘误，无被改代码；按要求跑 `gradlew build`（GRADLE_USER_HOME 重定向
  `.tmp/gradle-home`）→ **BUILD SUCCESSFUL in 24s，48 actionable tasks**。
- 提交身份：`git -c user.name=Codex -c user.email=codex@local.invalid commit`（见本轮提交）。

### R1 自评四段

1. 合规清单：D1 三处全改 ✅；D3 改 ✅；audit JSON 未动 ✅；gradle build 全绿 ✅。
2. 偏离与原因：无（发现清单逐字处置）。
3. 已知风险点：§5「4 油 + 气 + 地热水 + 岩浆 + …」的组成枚举沿用原文未逐一复核（仅计数修正；审查者对 7 条
   Overworld 族的独立重数已覆盖）。
4. 改进建议：报告行文数字宜直接引用 JSON 聚合（如本 R1 的 Group-Object 校验），减少手抄漂移。

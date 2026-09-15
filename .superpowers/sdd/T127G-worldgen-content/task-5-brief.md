# Task 5 简报 — W-C 基岩矿批（GEN_FLOOR 34 条 Overworld）

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第五批：勘察 W-C 的基岩矿（bedrock ores）——GEN_FLOOR 34 条 Overworld 部分优先。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 基岩矿节与 `migration/generated/worldgen-audit.json` 对应条目。

## 前序接口
- Task 4（2d260cb/b4be8f8）：71 新材料 + extraTags 管线 + 31/41 大矿脉完结；scanner digest `f4121483…` 为当前基线；Y 重划规则（g(minY) 阶梯 + 深板岩界）在 D088/D089。
- Task 2 勘察基岩矿口径：48 站点 = 47 固定（GEN_FLOOR 34 + 纯异维度 13）+ HEX 1 条件。本批只做 GEN_FLOOR 34 中的 Overworld 部分（勘察如标注其中另有维度细分，以 audit JSON dimension 字段为准——自行核实后再定切片）。

## 需求
1. **先核实基岩矿生成机制**：legacy 基岩矿与普通矿脉的调度/参数差异（audit JSON 的参数结构 + legacy 原文 WorldgenOresBedrock 类），确认 1.21.1 侧的表达方式（是否为 Y=底界附近的特殊放置、频率/尺寸语义）——机制不同则适配层单独设计，core 语义模型沿 T100 边界。
2. **材料核对**：34 条（或实际 Overworld 子集）所需材料对照现有 38+71 目录，就绪者迁；缺失者按 Task 4 模式补材料批（T120 逐字、最小集）或仲裁留痕（如材料属后续域大票，权衡后留痕）。
3. **迁移**：bedrock ore 定义（core catalog + neoforge 适配）→ 固定种子确定性验证（scanner 模式两跑，注意基岩矿在 74,208/52,822 数字上的增量与新 digest 记录）。
4. **基岩语义**：1.21.1 深板岩基岩层（Y≤-64 附近）的宿主规则明确记录；不得机械平移 legacy Y。
5. 测试：catalog 锁定 + scanner 两跑 + 生成器确定性。
6. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（续号）+ WORLDGEN_MODEL。
7. CLAIMS.md 状态随完成更新（W-C 域内进度注记）。

## 边界与约束
- 只做 Overworld GEN_FLOOR 子集；纯异维度 13 条 + HEX 条件条留后续/PHASE_13 裁定。
- core 无 MC/NeoForge import；构建/两跑按 CONVENTIONS §4。
- 完成后 `gradle test build` 全绿提交并 push（GIT_SSH 直连，见 CONVENTIONS §6）。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-5-report.md`。回传：状态 + 提交 hash + 一行统计（迁移条数/材料增量/scanner digest）+ 疑虑。

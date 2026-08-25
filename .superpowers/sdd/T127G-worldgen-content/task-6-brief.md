# Task 6 简报 — W-B 小矿石批（Overworld 无条件子集）

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第六批：勘察 W-B 的小矿石（small ores）——75 固定中的 Overworld 无条件子集优先。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 小矿节与 `migration/generated/worldgen-audit.json`。

## 前序接口
- Task 5（f026179/ad812ec）：基岩矿 muffin planner 的 **trail/SMALL_ORE 语义已锚定**（floorY+7 起步、skip 规则 `nextInt(3)!=0` 放置）——小矿批的世界放置若与基岩矿 trail 小矿同族，直接衔接；scanner digest `bcd81405…` 为当前基线；D091 的「requires-bedrock 门收窄」注记（地板族落地须扩门）相关时引用。
- 材料目录现状：38+71+12 = 121 注册材料（ChemistryMaterialsTest 锁定）。
- 勘察小矿口径：77 站点 = 75 固定（52 无条件 + 23 条件门控 AA/AE/ARS/HEX/TC/IHL/AncientDebris）。**本批只做 52 无条件中的 Overworld 部分**（audit JSON dimension 字段为准，自行核实子集数量）。

## 需求
1. **先核实小矿生成机制**：legacy 小矿（WorldgenOresSmall？audit 指明类名）与大矿脉/基岩矿的调度差异（单块散布？密度语义？Y 分布？），机制确认后设计 core 语义模型 + neoforge 适配，沿 T100 边界。
2. **材料核对**：子集所需材料对照现有 121 目录，就绪者迁；缺失者按 Task 4/5 模式补材料（T120 逐字、最小集）或仲裁留痕。
3. **迁移**：小矿定义（core catalog + neoforge feature）→ 固定种子确定性验证（scanner 两跑新 digest）。小矿是玩家**早期获取**路径（低于大矿脉进度），放置密度直接影响进度链——报告需给密度语义对照。
4. **与基岩矿 trail 的关系裁定**：若 legacy 小矿与基岩矿 trail 小矿是同一放置族，说明衔接方式；不同族则独立 feature，报告说明判据。
5. 测试：catalog 锁定 + scanner 两跑 + 生成器确定性 + （如涉新语义）200 万 chunk 可选性测试模式。
6. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（预计 D092，**先 fetch 远端确认无人预声明 D092**，CLAIMS Note 可预声明）+ WORLDGEN_MODEL + CLAIMS 状态。
7. 提交后**立即 push**（CONVENTIONS §6）。

## 边界与约束
- 只做 Overworld 无条件小矿；23 条件门控 + 异维度小矿延后（各自留痕）。
- core 无 MC/NeoForge import；构建/两跑按 CONVENTIONS §4。
- 完成后 `gradle test build` 全绿。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-6-report.md`。回传：状态 + 提交 hash + 一行统计（迁移条数/材料增量/scanner digest）+ 疑虑。

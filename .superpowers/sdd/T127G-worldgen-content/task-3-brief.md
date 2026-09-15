# Task 3 简报 — 大矿脉主世界余额迁移（W-A1 批）

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第三批：勘察建议的 W-A1——大矿脉**主世界类**固定余额 27 条中的首个可审切片。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 与 `migration/generated/worldgen-audit.json` 对应条目。

## 前序接口
- T100–T103 已迁模式：`StarterOverworldOreVeins`（4 矿脉直挂金属代理）、`gt6modern:starter_overworld` placed feature、三区块网格、宿主 tag 限定、T102 固定种子确定性 scanner（`docs/topics/WORLDGEN_MODEL.md`、`docs/reports/WORLDGEN_T102/T103_REPORT.zh_CN.md`）。
- Task 1（2419cea）：煤系材料与 6 个矿石方块已注册（coal/lignite/oil_shale 等，生存不可得，本批可能解锁其部分获取路径）。
- 审计口径（Task 2 勘察，**以此为准而非 PORTING_PLAN 的 37 近似**）：大矿脉固定余额 36 = 主世界类 27 + 异维度 9。

## 需求
1. 从 audit JSON 的大矿脉主世界类 27 条中选取**首个切片**（建议 8–12 条，优先：材料已在现代目录内（含 Task 1 煤系）的条目；材料缺失的条目仲裁留痕不迁）。切片选取理由写入报告。
2. 每条矿脉按 T100–T103 既有模式迁移：catalog 定义（材料/权重/尺寸/Y 范围/关联矿物，值以 audit JSON + legacy 原文逐字核对）→ placed feature 挂接 → 固定种子确定性验证（T102 scanner 模式，两跑 digest 一致）。
3. **Y 范围重划**：不得机械平移 legacy Y（1.7.10 海平面 62 → 1.21.1 海平面 63+ 深板岩层界）；每条矿脉的浅层/深层/跨层划分给出 1.21.1 依据并记录（DECISIONS 或报告表格）。
4. **与 vanilla 矿的替换关系**：如切片条目对应 vanilla 有同矿种生成（如铅？银？），参照 T103 的移除-替换模式处理；无对应则纯新增。
5. 材料缺失条目与 oil_shale 归属问题（勘察疑虑 ③）按 T127F 仲裁模式留痕，不强行迁移。
6. 测试：catalog 单测（每条参数锁定）+ 确定性 scanner 两跑 + 专服/客户端冒烟按可达性执行（沙箱限制时如实标注）。
7. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（如需）+ 世界生成行推进。

## 边界与约束
- 只迁本切片矿脉；不碰小矿/基岩矿/vanilla 式矿（后续批）、不碰异维度 9 条（W-A 批次后段或 PHASE_13 裁定）。
- core 无 Minecraft/NeoForge import（矿脉语义参数进 core，feature 适配进 neoforge，沿 T100 边界）。
- 构建按 CONVENTIONS §4；scanner/验收命令两跑。
- 完成后 `gradle test build` 全绿提交。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-3-report.md`。回传：状态 + 提交 hash + 一行统计（切片矿脉数/迁移/仲裁）+ 疑虑。

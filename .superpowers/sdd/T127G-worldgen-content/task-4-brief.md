# Task 4 简报 — W-A2/W-A3 矿脉材料批 + 余额矿脉迁移 + lang key 缺口修复

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127G 第四批：为 24 条余额主世界大矿脉补齐材料并迁移（W-A2/W-A3 合并执行），附带修复深板岩 lang key 缺口。先读 `docs/reports/T127G_RECCE_2026-08-23.zh_CN.md` 与 `migration/generated/worldgen-audit.json`。

## 前序接口
- Task 3（6d2e3e1）：已迁 7/41（4 T103 + 3 W-A1：lignite/coal/bauxite）；verifier 坐实其余 24 条每条至少缺一材料（Garnierite/Galena/Zircon/Tetrahedrite/Stibnite 等矿物种材料 + 部分金属）；scanner digest `2119f4ac…` 为当前基线。
- Task 1（2419cea）：材料批模式（T120 目录身份逐字、MaterialKind、ORE_FORMS 门控涟漪按 D087/D088 披露）。
- 深板岩 lang key 缺口（Task 3 Minor-3，本批起玩家可见必须修）：T103 四金属有键、Task 1/3 煤系+bauxite 系全缺——补齐所有已注册 deepslate 矿石方块的 en_us/zh_cn 键。

## 需求
1. **材料批**：审计 24 条余额矿脉的缺失材料清单（从 audit JSON + Task 3 verifier 的比对推导，自行重核），按 T120 material-catalog 身份逐字注册（沿 Task 1 模式：组分/热量/工厂链标签；无组分者 MaterialKind.SIMPLE）。材料数量控制在满足矿脉迁移的最小集（矿物种 + 直接金属角色），不做全量材料扩张。
2. **矿脉迁移**：材料就绪的矿脉按 Task 3 模式迁移（catalog/feature/scanner 确定性两跑）；仍缺材料的（如需进一步下游材料）仲裁留痕。目标：24 条中尽可能多迁移；切片选取理由与逐条 Y 重划依据（浅序保持 + 深板岩界，参照 D088）写报告。
3. **vanilla 替换关系**：新增矿脉对应 vanilla 同矿种的（如有），按 T103 移除-替换模式处理并记录。
4. **lang key 修复**：所有已注册矿石方块（含 Task 1/3 遗留 + 本批新增）的 deepslate 变体补 en_us/zh_cn 键；补后运行 localization QA 门禁。
5. **W-A3 防重复记账**（Task 3 Minor-2）：bauxite 已入 W-A1，本批审计/账本更新时标注，避免 PARITY_MATRIX/LEGACY_MAPPING 重复计数。
6. 测试：材料单测 + 矿脉参数锁定 + scanner 两跑 digest 一致 + lang QA + 生成器确定性。
7. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（D0xx 续号）+ WORLDGEN_MODEL。

## 边界与约束
- 只做主世界矿脉余额；异维度 9 条、小矿/基岩矿/vanilla式/岩层等后续批。
- core 无 MC/NeoForge import；构建/两跑按 CONVENTIONS §4。
- ORE_FORMS 激活引发的矿石方块/物品涟漪按既有 D087/D088 先例处理并在自评披露。
- 完成后 `gradle test build` 全绿提交。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-4-report.md`。回传：状态 + 提交 hash + 一行统计（材料数/矿脉迁移数/lang 键数）+ 疑虑。

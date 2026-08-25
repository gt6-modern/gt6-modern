# Task 7（批 F）简报 — 进度链校验 + T127F 收口

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127F 最后一批：离线进度链可达性校验器 + 全批次收口。先读仓库根 `AGENTS.md`。

## 前序接口
全部前批报告 `task-1-report.md` … `task-6-report.md`（含修复段）。当前已迁移：4 Crusher（batch-002）+ 23 化学流体（batch-003）+ 12 Autoclave generalized（batch-004）= 39 条 reviewed 配方（运行时含 Bronze starter 共 40）。仲裁账本：007（矿石 296）/008（化学 415）/009（形变+vanilla 998）。

## 需求
1. **`ProgressionReachabilityChecker`**（tools/migration，离线闭包）：输入已迁移配方集（core 生成代码或 reviewed batch JSON）+ 初始可获得物品集（世界生成原矿/原版基础），计算闭包，输出 `migration/generated/progression-report.json`：每个已迁移配方是否可达、不可达的原因（缺哪条上游配方/目录缺口）、死端与环检测。确定性（两次零 diff）+ 单元测试（构造小图验证闭包/死端/环语义）。
2. **Food/Potions 裁剪决策**：读 legacy 规模（352/304 调用），在 DECISIONS 记录 T127F 范围内不迁的理由与后续归属（T127H 或专门批），不改代码。
3. **R1 动态域收口**：汇总 007/008/009 的 dynamic-handler 桶与勘察 R1/R2 风险，在 DECISIONS/PARITY_MATRIX 记录「规则 DSL 批」的明确延后决策与工作面估计（账本计数即证据）。
4. **T127F 收口报告**：`docs/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md`——六批交付、迁移/仲裁统计、reachability 结论、已知缺口与解锁路径（煤系材料/CokeOven 首选/ST.array 提取器/形态扩展优先级）、遗留 Minor 清单（从 SDD 账本 `.superpowers/sdd/T127F-recipes-plan/progress.md` 汇总）。
5. 更新 HANDOFF.md（新 HEAD、T127F 状态、T127G 前置）。
6. `gradle test build` 全绿后提交（`-c user.name=Codex -c user.email=codex@local.invalid`）。

## 边界与约束
- 只加工具与文档；不迁新配方、不改 core 运行时（reachability 若需 core 快照接口，只读复用现有不可变快照）。
- core 无 Minecraft/NeoForge import；生成/验证两次独立调用。
- reachability 的「初始物品集」假设须显式声明（哪些世界内容算初始可得），不做平台假设魔术。

## 报告契约
完整报告写 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-7-report.md`。回传：状态 + 提交 hash + 一行统计与测试小结 + 疑虑。

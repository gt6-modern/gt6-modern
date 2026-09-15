# Task 1 简报 — 煤系材料解锁 CokeOven 39 行（新工作流首战）

## 项目位置
GT6 Modern（E:\src\gt6-modern），T127G 第一批：材料批 + 仲裁重跑 + CokeOven 静态配方迁移。本任务是 `docs/WORKFLOW/` 多角色循环的首次运行。

## 前序接口（先读对应报告了解既有模式）
- T127F 批 D2（128b300/bb321df）：材料批模式（ChemistryMaterials 按 T120 catalog 锁定）+ 形态批 + reviewed batch generalized-recipes kind。报告：`.superpowers/sdd/T127F-recipes-plan/task-5-report.md`。
- T127F 批 E 修复（2cf7fb6）：009 账本 CokeOven 族 rescue（39 行 = 24 form-pending + 15 material-pending，L775–L815），已注明「煤系材料入目录后本域最干净的首批迁移候选」。报告：`.superpowers/sdd/T127F-recipes-plan/task-6-report.md`。
- HANDOFF「T127G 前置」a 条：仲裁脚本硬编码材料映射必须随材料批强制重跑三脚本（007/008/009）并同步账本/锁计数测试。

## 需求（精确取值）

1. **材料入目录**：Coal、CoalCoke、Lignite、LigniteCoke、Oilshale、Asphalt 六种材料按 T120 material-catalog（migration/generated/，T127A 产物）的既有身份数据注册进 core 材料目录（沿用 ChemistryMaterials/批 D2 的注册模式与文件组织）。每个身份的数值/标志以 T120 目录行为准，逐字核对不得自造。
2. **仲裁脚本强制重跑**：007/008/009 三个 ps1 脚本（tools/migration/scripts/）重跑，账本/锁计数测试同步更新（CokeOven 39 行中此前 material-pending 的 15 条核心行应转为可迁移；24 条 form-pending 行维持 form-pending，除非其形态恰在本批注册——本批**不注册** gem/chunkGt/billet/oreRaw/block* 形态）。
3. **CokeOven 迁移**：解锁后的可表达行走 reviewed batch（建议 batch-005-coke-oven，kind 按行内容选 processing-recipes 或 generalized-recipes——Creosote/Oil 流体输出在 T127C 已有身份）→ core 生成代码 → neoforge datagen JSON。值逐字锁定：材料量/Creosote mB/duration/EUt 以 legacy `Loader_Recipes_Other.java` L775–L815 原文为准。
4. **注意 Oil 流体语义**（T127F 批 E 复审遗留）：`gt6modern:oil` 在 fluid-catalog 是 EXPLICIT_CREATE、无 material 绑定；Oilshale 行引用 `MT.Oil.liquid(...)`。迁移时按流体的 legacy 名（oil/creosote）解析身份而非 material 绑定；如批 D2 的 generalized 生成器只支持 material 绑定流体，扩展其 legacy-name 解析路径（最小改动）并在报告中说明。
5. 测试：材料目录单测（六身份值锁定）+ 配方断言（每行 ratio/duration/流体量）+ 三账本锁计数更新 + 生成器确定性双跑。
6. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（如需，下一个编号）。

## 边界与约束
- 只做煤系材料 + CokeOven 族；不碰世界生成本体（Task 2+）、不做形态扩展、不迁 24 条 form-pending 行。
- core 无 Minecraft/NeoForge import；构建/生成/验证调用按 CONVENTIONS §4。
- 完成后 `gradle test build` 全绿，仓库身份提交。

## 报告契约
完整报告（含 WORKFLOW 自评四段）写 `E:\src\gt6-modern\.superpowers\sdd\T127G-worldgen-content\task-1-report.md`。回传：状态 + 提交 hash + 一行统计/测试小结 + 疑虑。

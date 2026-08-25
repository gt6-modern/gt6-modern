# Task 4b（批 D2）简报 — 形态/材料/流体目录扩展批 + 解锁迁移

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127F 第五批：扩展 core 材料形态目录以解锁批 C/D 仲裁表中阻塞的真实配方。先读仓库根 `AGENTS.md`。

## 前序接口
- 批 A（70100a7）：`ProcessingRecipe.generalized` 值模型（**本批必须实战，见硬性要求**）。报告：`task-1-report.md`。
- 批 C（c2841dc）：resolutions/007（form-pending 95 / material-pending 69 / form-fluid-item-pending 29 等）。
- 批 D（ae4053d + 修复）：resolutions/008（material 153 / form 17 / fluid-missing 7 / item-input 4）；报告 `task-4-report.md`（注意读修复报告段的勘误后统计）。

## 硬性要求（批 D 审查裁定，不可豁免）
1. **≥1 条真实非 100% chance 条目迁移**（旧版 mChances 万分比语义，如 Roasting 8000 一类；如仍目录阻塞则先扩目录再迁）。
2. **≥1 条物品+流体混合输入/输出配方走批 A `ProcessingRecipe.generalized`**（不得全走 D029 纯流体模型）。

## 需求
1. 按批 C/D 仲裁表的阻塞统计，选定一组小而连贯的目录扩展：优先级 form（crushedPurified/crushedCentrifuged/chunkGt/dustTiny…）> material（SluiceSand/Basalt/Bauxite/KOH…按 T120 目录核对）> fluid（Pyrotheum/Lava 显式映射）。扩展走既有 starter/bulk 目录注册模式，每项有 T120/legacy provenance。
2. 目录扩展后**重跑批 C/D 的仲裁生成**（007/008 脚本已入库、幂等），解锁条目重新分类，把新可表达条目走 reviewed batch（batch-004）迁移：值锁定 + provenance + core 断言 + datagen JSON。
3. 解锁后仍不迁的条目保持仲裁留痕（统计更新）。
4. 测试：目录扩展单测 + 新迁移配方断言（含 chance 混合语义）+ 生成器确定性。
5. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（如需）。

## 范围指引
目录扩展 + 迁移合计一个可审提交序列（可 2 个 commit：目录扩展 / 解锁迁移）；目标解锁 20–60 条；宁少勿凑数。

## 边界与约束
- 不碰 vanilla/形变（批 E）、动态 Handler 展开（R1，仅静态可表达条目）。
- core 无 Minecraft/NeoForge import；`gradle.bat` 直连；生成/验证两次独立调用。
- `test build` 全绿后提交（`-c user.name=Codex -c user.email=codex@local.invalid`）。

## 报告契约
完整报告写 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-5-report.md`（目录扩展清单、解锁统计、迁移条数、旧版引用、测试清单与结果、提交 hash、自审）。回传：状态 + 提交 hash + 一行统计与测试小结 + 疑虑。

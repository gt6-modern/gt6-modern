# Task 6（批 E）简报 — 形变矩阵 + vanilla 交互批

## 项目位置
GT6 Modern（E:\src\gt6-modern）。T127F 第六批：金属形变域（Other/Extruder 部分）与 vanilla 交互的首批静态迁移。先读仓库根 `AGENTS.md`。

## 前序接口
- 值模型/管线/仲裁模式见 `task-1-report.md` 至 `task-5-report.md`（批 D2 报告含 generalized-recipes batch kind 与 EUt=0 语义）。
- recipe-catalog.json 已含 Other 583 / Extruder 175 域条目；`migration/resolutions/` 模式沿用 007/008。

## 需求
1. 从 recipe-catalog 选取形变域（`Loader_Recipes_Other.java`：ingot→plate/stick/bolt/foil/gearGt 等 Bender/Mixer/Lathe 金属形变行）中**当前目录可表达**的 resolved 静态条目，走 reviewed batch（batch-005）迁移。形态在目录内（dust/ingot/nugget/crushed 系已注册）优先；plate/stick 等未注册形态先仲裁留痕不迁（形态扩展属后续，除非工作量小且连贯——自行判断并说明）。
2. **vanilla 熔炉镜像**（勘察 §3：旧版= vanilla 表+GT 直加项）：只迁 GT 直加项（`Loader_Recipes_Furnace.java` 中目录可表达行），vanilla 表本体不复制。产出物与 smelting JSON 的关系在报告中说明。
3. **vanilla 合成改写清单**：`CR` 的 `RECIPES_TO_DELATE`/替换行为不实现运行时改写，本批产出**机器可读清单**（`migration/generated/vanilla-recipe-changes.json`：删/改/加三类，含 vanilla 配方 ID 级信息），并在 DECISIONS 记录 datapack 时代的落地策略（延后到具体实现批）。
4. 每条迁移配方 provenance：catalog id → 旧文件:行号；值锁定（ratio/duration/EUt/chance）。
5. 测试：core 配方断言 + 生成器确定性 + vanilla-changes 清单 schema 校验。
6. 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS（如需）。

## 范围指引
目标迁移 20–60 条；宁少勿凑数。Extruder 的 `IL.Shape_*` 模板输入若可表达（0 数量模板语义批 A 已建模），优先选几条实战模板语义。

## 边界与约束
- 不碰化学/矿石域（已仲裁）、动态 Handler（R1）、compat。
- core 无 Minecraft/NeoForge import；`gradle.bat` 直连；生成/验证两次独立调用。
- `test build` 全绿后提交（`-c user.name=Codex -c user.email=codex@local.invalid`）。

## 报告契约
完整报告写 `E:\src\gt6-modern\.superpowers\sdd\T127F-recipes-plan\task-6-report.md`（迁移清单、仲裁统计、vanilla-changes 清单摘要、旧版引用、测试、提交 hash、自审）。回传：状态 + 提交 hash + 一行统计与测试小结 + 疑虑。

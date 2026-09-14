# P12-G08 蜂巢/实体域缺口盘点与切片计划

- 基线：分支 `agent/agents-steam/p12-g08-beehives`（main `a134ecdd6`，worktree 更新至 `65a224e7c`），worktree `.wt/e03`
- pinned legacy：`3703e403`（证据取自主检出 `E:\src\gt6-modern\legacy-reference`）
- 状态：盘点完成；首批切片 S1（core 蜂基因/繁育/战斗引擎 + 蜂蜇伤害类型注册）本 attempt 内实施

## 1. legacy 域锚定类（已逐个核对）

| legacy 类 | 位置 | 核心语义 |
|---|---|---|
| `MultiItemBumbles` | `gregtech/items/` (692 行) | 89 个物种 × 8 变体（drone/princess/queen/dead + 扫描版，meta = speciesId*10 + {0,1,2,4,5,6,7,9}）；巢位/花朵扫描 `bumbleCanProduce`（按物种科检查周边方块）；产物巢蜜映射 `meta/100 → Comb_*`；突变概率/突变转移；杂交组合表 `bumbleCombine`；攻击矩阵 `bumbleAttack`（穿甲蜂蜇伤害、骨架/雪傀儡/铁傀儡免疫、军用×10 忽略玩家、nether 着火、jungle×4、sandy×2、shroom 不攻击）；扫描/死亡/加冕状态转移 |
| `IItemBumbleBee` + `Util` | `gregapi/item/bumble/` | 14 基因模型（minhum/maxhum、mintemp/maxtemp、offspring、work、aggro、life、rain、storm、day、night、inside、outside）；`getBumbleGenes(temp, biome, hasSky, day, night, rng)` 生成边界；`getBumbleGenes(princess, drone, rng)` 逐基因随机亲本遗传 + day/night、inside/outside 补全修正 |
| `MultiTileEntityBumbleHive` | `gregtech/tileentity/misc/` (102 行) | 世界生成蜂巢方块实体：9 格内含蜂后/公主+雄蜂+巢蜜，温度计工具查询温/湿，末影龙不可摧毁，仅人工挖掘可掉落 |
| `WorldgenHives` | `gregtech/worldgen/` (205 行) | 各维度蜂巢生成：洞穴封闭位（5 面遮暗+无液体）、地表宿主方块→染料色+物种 ID 映射（草 0xffdd99/0、沙 900、丛林 600、冻结 700、蘑菇 800、下界 0xaa0000/300、末地 0x00aaaa/400 等）；生成时按环境温/湿/降水注入基因 NBT 与蜂后/雄蜂/巢蜜库存 |
| `DamageSourceBumble` | `gregapi/damage/` | `bumble` 伤害类型，`setDamageBypassesArmor`，死亡消息 "was allergic to Bumblebees" |
| `RecipeMapBumblelyzer` | `gregapi/recipes/maps/` | 蜂分析仪动态配方：蜂蜜/蜜露 10 mB + 未扫描蜂 + 小纸片 → 扫描版（已扫描则原样通过，1 tick）；Forestry 蜜蜂分析分支（compat，不在行为移植范围） |
| `MultiTileEntityBumbliary(Advanced)` | `gregtech/tileentity/tools/` | 养蜂机：公主+雄蜂 → Crown 成蜂后（600–1200 tick 倒计时）、寿命倒计时、环境（温/湿/日夜/内外/雨雷）校验、后代生成（同种/异种、1+rng(5)/2 公主、offspring 基因数）、蜂后死亡落 dead、产蜜（workforce/aggressiveness 判定）、顶部点击/铲子激怒蜂群（6000 tick 冷却）、36 槽 GUI |
| 相关 | `Loader_MultiTileEntities` L2041/2222-2223 | 蜂巢 32755-32764、Bumbliary 32741、Advanced 32007 注册行 |

## 2. main 现状盘点

| 能力 | main 证据 | 状态 |
|---|---|---|
| 配方图 ID | `StarterRecipeMaps.BUMBLELYZER` / `BUMBLE_QUEENS` | 仅 ID 占位，无配方、无机器消费 |
| 蜂物品/物种目录 | —（git grep bumble 仅命中配方 ID 与 catalog tsv 噪声） | ❌ 缺失 |
| 基因模型/遗传 | — | ❌ 缺失 |
| 蜂巢方块实体/世界生成 | — | ❌ 缺失 |
| 养蜂机（Bumbliary） | — | ❌ 缺失 |
| 蜂分析仪机器 | — | ❌ 缺失 |
| 蜂蜇伤害类型 | `data/gt6modern/damage_type/` 无 `bumble.json` | ❌ 缺失 |

结论：G08 域在 main 几乎从零，与 G05（已高度覆盖）相反。

## 3. 切片计划（优先级序）

- **S1（本 attempt）**：core 纯逻辑引擎 `org.gt6modern.core.bee`：
  - `BumbleGenes`：14 基因 record，生成边界/clamp 完全对应 `IItemBumbleBee.Util`（humidity ±0.10+rng(0.41)、temp ±15+rng(31)、offspring 1-4、work 1-10000、aggro 100-10000、life 1200-144000、雨/雷概率 = rainfall / rainfall/2、day/night 与 inside/outside 补全修正）；`inherit` 逐基因随机亲本 + 补全修正。
  - `BumbleMeta`：speciesId/variant 编解码与 `scan/kill/crown/drone/princess/queen/dead` 状态转移、`isScanned`、同种判定。
  - `BumbleBreeding`：突变概率表 {500,500,250,25}、突变转移、产物概率表 {2500,5000,7500,10000}、杂交组合矩阵（13/53/93、33/43/63/73/1053 等全部 10 组配对）。
  - `BumbleCombat`：纯伤害计算（base 1+tier；family 9×2、6×4、3×2+火 (1+tier)*10 tick、军用 105/200-203 ×10 且跳过玩家、8 无攻击；骨架/雪傀儡/铁傀儡免疫；防蜂服免疫）。
  - 单元测试全表锁定。
- **S1 平台件**：`gt6modern:bumble` damage type JSON + `bypasses_armor` tag + 中英死亡消息（`StarterTranslations`）；`BumbleDamage` 帮助类（NeoForge `DamageSource` 构造，死亡消息 key `death.attack.gt6modern.bumble`）。
- **S2（后续）**：蜂物品注册（80 物种目录（勘误：盘点稿写 89，实际 pinned 源 `addItems` 为 20 科 × 4 阶级 = 80）、Data Components 版本化基因、creative tab、翻译键）。S2 已实施：物种/阶级/扫描态以 Data Components 承载（D144）。
- **S3（后续）**：蜂分析仪机器 + bumblelyzer 配方装载。
- **S4（后续）**：Bumbliary/Advanced 养蜂机（36 槽、环境校验、蜂群激怒）。
- **S5（后续）**：蜂巢方块实体 + `WorldgenHives` 世界生成（维度/宿主/染色/基因注入）。
- 明确不做：Forestry/Thaumcraft/BoP 等 compat 分支（`RecipeMapBumblelyzer` Forestry 分析、`bumbleCombine` 的 addon 委托、magic bees）。

## 4. 需要的实体/结构决策（供 G08 后续/G09 门参考）

- 蜂不做成实体：legacy 蜂也是纯物品逻辑（巢内虚拟蜂群），S2-S5 均无需 Entity 类型；"实体域" 仅剩伤害类型。
- `bumbleCanProduce` 的世界方块扫描需要平台 `BlockAccessor` 式端口，S5 时定义 core 接口 + neoforge 适配。
- `docs/DECISIONS.md` 注意：main 在 `a134ecdd6` 起即含嵌入式 `<<<<<<< HEAD`/`>>>>>>> origin/main` 行内冲突标记（非本任务引入，建议单独修复）。

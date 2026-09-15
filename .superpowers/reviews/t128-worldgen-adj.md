# T128-WORLDGEN-ADJ-1 裁定补充批报告（t31）

- 分支：agent/dsh-glm/t128-worldgen-adj（stacked 链 t17←t23←t26←t28←t31）
- 输入：needs-human worldgen 198 行（155 注册 + 43 类；任务卡 197 为近似值）

## 处置总览（198 = 182 转正 + 7 延后 + 9 草案）

### 一、转正 182（resolutions/015，decision 混合：T128-WORLDGEN-1 + 镜像切片 D 号）
| 终态 | 数量 | 依据 |
|---|---|---|
| MIGRATED | 135 | 切片已迁移：OW 小矿 37（D092）/ OW 大矿脉 31（D089）/ GEN_FLOOR 基岩 32（D100，逐条断言在 NetherBedrockOres 中）/ 七泉 7（D096）/ 粘土坑 5（D090 vanilla+D105 四色）/ 地表岩 1（D094）/ 地面原木 4、树 9、植物 3、水饰 6（D097）/ 其余切片（水/等） |
| MODERN_REPLACEMENT | 37 | worldgen 类被现代 feature/core 架构取代（BlackSand/DeepOcean/FluidSpring/Log×4/NetherClay/Quartz/Crystals/Racks/Ocean/River/Swamp/Rocks/StoneLayers/Turf/Tree×9/Pit/OresBedrock/Large/Small + 抽象基类 Blob/Object/OnSurface/Fluid→core planner） |
| PHASE_13_COMPAT | 10 | 镜像既有裁定：6 stone 模板（sb-657..660/dd-655/656）+ hexorium（bo-cond）+ pit.clay.red（dd-594）+ WorldgenOresVanilla/WorldgenStone 类 |

### 二、明确延后 7（保留 UNREVIEWED，依据在案）
- overworld.structure.dungeon.large + WorldgenDungeonGT：D123 DEFERRED-STRUCTURE
- WorldgenFlowers：D098 mc-bedrock-flowers DEFERRED-MACHINE
- ore.small. / ore.small.custom / ore.bedrock.custom / ore.large.custom：D098 mc-custom-slot-templates DEFERRED-MACHINE

### 三、草案 9（发 captain 裁定，不拍板）
1. ore.special.coltan + WorldgenColtan：特殊 coltan 矿床结构无既有裁定（材料本体 D089 已迁移；结构本身未审）
2. overworld.bumblehives + WorldgenHives：启用的主世界蜂窝注册无裁定（D098 只裁了 9 条非主世界）
3. ore.bedrock.russelite：GEN_FLOOR-only 但不在 D100 NetherBedrockOres 目录——**疑似 D100 漏项**
4. pit.clay.pfaa.{lateric,bentonite,fullers,kaolinite} ×4：PFAA 粘土坑，D090/D105 未覆盖（依赖 PFAA 石材材料）

## 账本/triage 同步

- ledger：UNREVIEWED 21,560 → **21,378**；MIGRATED 3,988 / MODERN_REPLACEMENT 313 / PHASE_13 436
- triage：worldgen needs-human 198 → **16**（= 7 延后 + 9 草案，逐条对应）；machineDecided 仍 0
- 守卫：T128WorldgenAdjTest（182 行批次按 reviewSource 锁 135/37/10、21,378、worldgen 余量恰 16、machineDecided=0）；前三批测试计数锁按演进模式松弛为下限/上限（不可变行锁保留）

## 验证

- gradle test build 两次全绿；runData 双跑零 diff（见任务 commandsRun）

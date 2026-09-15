# T127F 批 E 审查（task-6）— 形变矩阵 + vanilla 交互批

审查者独立验证记录（基线 bb321df→a912fba，提交 `a912fba`）。审查方法：逐行核对 pinned legacy 四个 loader 文件与 `Loader_Recipes_Handlers.java`/`CR.java`；抽查 recipe-catalog / 009 账本 / material-catalog / fluid-catalog 具体条目；实际重跑 `verifyVanillaRecipeChanges`、三组新测试、009 生成器幂等。

## 特别核实结果（本批裁定依据）

### a) Other.java「Bender/Lathe 静态形变行」是否存在 → **不存在，实现者结论成立**

- `Loader_Recipes_Handlers.java` L175–L295 独立确认：金属形变矩阵本体（ingot→ingotDouble/plate、plate→plateDouble、stick→stickLong、chunkGt→plateTiny+scrap `.chances(10000,9000)`、AnvilBendBig/Small、RollingMill ingot→plate / nugget→plateTiny、Compressor dust→plateGem 等）全部由 `RecipeMapHandlerPrefix(...)` 动态注册，运行时 Prefix×材料展开——R1 边界，简报明令不迁。简报把这些行归于 Other.java 系简报自身的布局误记，报告 §自审 2 如实记录了该偏差。
- Other.java 全部静态形变相关行抽查（ingot→plate/stick/gearGt、dust 形变）逐一有真实阻塞：
  - L47–L50 Compressor wax 行：`tWax` 循环变量（dynamic）+ plate/foil 未注册形态。
  - L123–L130 Injector/Compressor RefinedObsidian 族：`MT.Ge.liquid(U)` 流体 + Obsidian/RefinedObsidian/RefinedGlowstone 材料未注册（含唯一全核心形态输入行 L122/L123 的 `tMat` 循环）。
  - L322 Drying：`stick` 形态 pending + FL.Concrete 不在目录。
  - L818–L871 Nanofab：输出 foil/plate/stick/bolt/gearGt 形态 pending + `ST.tag` 电路选择器 + Graphene/C 材料未注册。
  - L776–L798 CokeOven 煤系族：形态全在核心集（ingot/nugget/crushed/crushedTiny），但 Coal/Lignite/CoalCoke/LigniteCoke 材料不在 32 材料目录（Creosote 流体反而在 T127C 目录，见 B-2）。
- 结论：当前目录下零行可表达成立，属「宁少勿凑数」正当边界，非漏看。

### b) Furnace GT 直加项是否全部阻塞 → **成立**

- `Loader_Recipes_Furnace.java` 独立读取：L53–L134 是 vanilla 表遍历/删除/RoC 反向配方（动态循环上下文，L71 已在账本抽验）；GT 直加项仅两处——L137–L166 `Listener_Furnace_Smelting` 监听器注册（dust 族→ingot，TD.Processing.FURNACE 门控，R1 动态），与 L168–L174 `ANY.Clay` 循环直加（Clay/Ceramic 材料未注册 + plate/plateTiny/dustDiv72 形态未注册）。
- {copper,tin,bronze} 候选集不迁的根因：镜像载体 `data/*/recipe/smelting/*.json` 的 **ingredient 无法按数据组件值过滤**——`gt6modern:form_dust` 是所有材料共享的单物品 id（MATERIAL_ID 组件区分身份），vanilla ingredient 只能按 item id/tag 匹配，无法让铜尘产出铜锭而非锡锭。该阻塞真实成立；仅候选集锁定不迁是正确裁剪。但见 B-1：D083 记录的另一半理由（「result 不能携带组件」）与 1.21.1 实际格式不符。

### c) 192 条 no-catalog-extraction → **确系提取器缺口，非可实现者漏迁**

- 全量统计：Other.java `addRecipeX` 165 行、Vanilla 27 行、Extruder/Furnace 0 行，共 192，**全部**使用 `ST.array(...)` 多输入——与账本桶数 192 精确吻合，且 recipe-catalog 中零 `addrecipex` 条目（批 B 提取器确实不产出数组输入行）。
- 抽查 Vanilla L755–L783、Other L642–L669：即使绕过提取器手工仲裁，这些行仍各自带独立阻塞（`ST.tag` 电路、`tMat2` 循环、Redstone/Gunpowder/Brass 材料未注册、`IL.Shape_*`/`IL.Boomstick`/vanilla 物品输入输出）。分类为提取器缺口并显式留接口是诚实处理，不是逃避。

### 复跑验证（审查者执行）

- `gradlew :migration-tools:verifyVanillaRecipeChanges` + 三组新测试（migration-tools 2 组、core 1 组）→ **BUILD SUCCESSFUL**。
- 009 生成器重跑（998 键、桶计数与账本一致）后 `git status` 干净 → 幂等/字节级确定性成立。

## A. 规格合规性：✅（零迁移裁定为正当边界）

| # | 简报需求 | 裁定 | 依据 |
|---|---|---|---|
| 1 | 形变域静态条目迁移（batch-005） | ✅（零迁移，正当） | 特别核实 a：Other/Extruder 静态行全部被形态/材料/物品符号/循环阻塞；形变矩阵本体在 Handlers（R1）。009 账本 `migratable-not-yet-selected=0` 由测试锁死。20–60 目标未达，但简报自身「宁少勿凑数」条款优先；D083 已按 DECISIONS 规范记录有意差异。 |
| 2 | vanilla 熔炉镜像只迁 GT 直加项 + 与 smelting JSON 关系说明 | ✅（不迁，理由成立但 D083 表述有瑕疵） | 特别核实 b：GT 直加项=ANY.Clay 循环（材料/形态未注册）+ Listener（动态）。报告 §「与 smelting JSON 的关系」按契约说明；候选集锁定 + D083 记录延后。瑕疵见 B-1（result 组件表述不实，但输入侧阻塞独立成立）。 |
| 3 | vanilla 改写机器可读清单 + DECISIONS 策略，不做运行时改写 | ✅ | `vanilla-recipe-changes.json`（delete 82 / modify 38 / add 91 + 336 out-of-scope 计数）schema 完整（change id、legacy file:line、网格/输出原文、1.7→1.21 映射、配方 id 锚、`scopeNote`/`furnaceMirrorPolicy`）；D084 记录 datapack 延后策略；零运行时改写代码。 |
| 4 | provenance 与值锁定 | ✅（按零迁移语义降维满足） | 998 条全部有 `sourceEntryKey`（catalog id → 旧文件:行号）+ evidence + testEvidence；无迁移行故无值锁定对象，账本锁定替代。 |
| 5 | 测试：core 配方断言 + 确定性 + schema 校验 | ✅ | `FurnaceMirrorCandidateTest`（core，3 用例，无 MC import）；`DeformationVanillaResolutionLedgerTest`（5 用例，含 998/逐桶/零迁移锁死）；`VanillaRecipeChangesGeneratorTest`（5 用例，含确定性双跑 + tracked 校验 + 82/38/91+336 锁定）；生成器 generate/verify 双模式接入 `check`。审查者复跑全绿。 |
| 6 | 更新 LEGACY_MAPPING / PARITY_MATRIX / DECISIONS | ✅ | D083/D084、LEGACY_MAPPING 两行（四 loader + CR）、PARITY_MATRIX 新行均在 diff 中。 |

全局约束：core 新测试无 Minecraft/NeoForge import ✅；生成/验证两次独立调用 ✅（`generate|verify` 双模式 + 审查者复跑幂等）；不碰化学/矿石域/R1/compat ✅（009 桶命名与 007/008 域互斥，semantic-coverage 重生成只动 recipes 类目）。

## B. 代码质量：**通过**（2 Important / 4 Minor，均不阻塞本批合并，应带入后续批修正）

### Critical

无。

### Important

1. **D083 的平台事实表述不准确（result 组件）**：D083 与报告多处声称「1.21.1 vanilla smelting JSON 的 result 无法携带 data component」。自 1.20.5 起（含 1.21.1），配方 result 采用 ItemStack codec，JSON 中支持 `"components"` 字段（参见 [Fabric fabric-api #3068](https://github.com/FabricMC/fabric-api/issues/3068)、[FabricMC 讨论 #4398](https://github.com/orgs/FabricMC/discussions/4398) 与 datapack 社区实践）。⚠️ 未在本机 1.21.1 实测，但多源一致。真正且充分的阻塞是**输入侧**：ingredient 无法按组件值（MATERIAL_ID）过滤单物品 id 的 `form_dust`，因此无法按材料路由产出。延后裁定本身正确，但 D083/`furnaceMirrorPolicy`/测试注释应改写为输入侧理由，否则未来若采用「per-material 物品 id」方案时会依据一条错误前提评估工作量。
2. **009 账本 dynamic-handler 桶混入静态行（分类精度）**：CokeOven 煤系族 L776–L798（24 行）是全常量静态调用（`MT.Coal`/`MT.Creosote.liquid(U2, F)` 均为常量表达式），catalog 因 `MT.X.liquid(...)` 参数标 `unresolved/dynamic-argument`，账本随即将其归入 `T127F-E/dynamic-handler (R1)`。按 009 脚本自己对静态行 material-state 流体的豁免规则（批 D 同款），这些行的正确桶是 material-pending（Coal/Lignite/CoalCoke/LigniteCoke 未注册；Creosote 流体已在 T127C 目录 `gt6modern:creosote`）。迁移结论不变（确实不可表达），但桶标签会误导后续批路由：R1 rule-DSL 批 vs 材料/静态多输入提取批。CokeOven 族一旦煤系材料入目录即是首批最干净的迁移候选，账本却把它埋进 479 条 R1 桶。建议后续批重分类（估计还有同类行，未逐条清点 ⚠️）。

### Minor

3. **no-catalog-extraction 的 evidence 文本是生成器硬编码而非源码推导**：ps1 对每个缺失 catalog 的 `addrecipex` 键一律写「(ST.array inputs)」，未回读源码验证。本次抽查 192/192 全部确为 ST.array，当前事实成立；但该断言的可靠性依赖巧合，若未来 pinned 树变化或提取器扩展，evidence 可能失真（关联测试只断言 evidence 字符串本身，等于自我印证）。
4. **`FurnaceMirrorCandidateTest` 锁定的 gold 排除是占位而非语义**：gold 无 FURNACE 也无 NEVER_FURNACE tag，测试将「当前目录缺 tag」锁成不变量。实现者自审 5 已声明；建议在 009/材料批 TODO 中显式登记 gold 熔炉语义为未仲裁项，避免该测试红时被当作回归。
5. **`VanillaRecipeChangesGeneratorTest` 的修改类/新增类语义是启发式**：`DEL_OTHER*` 旗标 ⇒ modify 的映射把「GT 替换配方」与「先删后加」混为一类，且 `modify` 桶对 `tStack` 动态输出只留 `unmappedLegacyItem`。D084 已声明，属可接受近似；后续 datapack 实现批需逐 id 复核（16 个锚 < 38 个 modify）。
6. **`tools/migration/build.gradle` 丢失文件末尾换行**（diff 尾部 `No newline at end of file`），与仓库其余生成文件风格不一致；纯卫生问题。

## 总评

零迁移裁定有逐行证据支撑且被测试锁死，属「宁少勿凑数」的正当执行而非漏看；vanilla-changes 清单与仲裁账本质量高、确定性可复现。两处 Important 均为**记录/分类精度**问题而非行为错误，不阻塞本批；建议在 D083 勘误（result 组件表述）与后续批重分类 CokeOven 族时一并处理，并把「煤系材料 + CokeOven 静态族 + 提取器 ST.array 支持」列为解锁本域最高杠杆的后续工作。

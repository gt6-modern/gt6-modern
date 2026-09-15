# T127F 批 A 审查 — core 配方值模型扩展

审查范围：提交 `70100a7`（基线 `05c8e2c`，9 files，+849/−15，已用 `git diff --name-only` 复核与审查包一致）。审查方法：逐行核对审查包 diff；对照 legacy-reference `gregapi/recipes/Recipe.java`、`gregapi/util/ST.java` 原文核语义；抽查仓库内 `machine-catalog.json`、`FluidVolume`、`EnergyRequirement`、`MaterialFormStack`、`StarterEnergyTypes`、`MachineCatalogEntry` 等被复用类型。`./gradlew test build` 按指示未重跑（以实现者报告为证据），测试文件语义已抽查。

## A. 规格合规性：✅（7/7）

| # | 需求 | 结论 | 依据 |
|---|------|------|------|
| 1 | 多物品输入 + 0 数量模板（匹配不消耗，对应 `IL.X.get(0)`） | ✅ | `RecipeItemInput.java` L23–39：`itemCount == 0` 即模板，构造器拒绝负数。legacy 语义已核实：`ST.java` L133 `valid = stackSize >= 0`，`Recipe.java` L775 对 0 数量输入仍进入匹配循环，L780 `aInput.stackSize >= 0` 恒真、L781 扣减 0 —— 即「必须在场、不消耗」，与实现一致。首项必须是消耗型主输入（`ProcessingRecipe` 构造器校验），保持旧索引键语义。 |
| 2 | 流体输入/输出，复用 T127C FluidCatalog 身份 | ✅ | 复用 `core/fluid/FluidId`/`FluidVolume`（`FluidVolume.java` L7，mB 计量），无平行类型；禁止重复流体身份（构造器 `validateFluids`）。 |
| 3 | chance outputs 万分比（10000 = 100%） | ✅ | `outputChances` 基点制，`MAX_CHANCE_BASIS_POINTS = 10000`；legacy `Recipe.java` L665–666 原文 "A chance of 10000 equals 100%"。「存量 0 = 未设置 = 必出」经 legacy L749–767 核实（`tChance > 0` 才滚动，否则 L766 直接给产出），`outputChanceBasisPoints` 归一化正确。`mMaxChances` 未建模，已作为有意差异记入 D077（简报只要求 `mChances` 语义，合规）。 |
| 4 | specialValue 按 map 类型化 | ✅ | `specialValue: long`（默认 0，拒绝负数），单位归 map 声明，模型只存数值——对应 `mSpecialValue`（L670）+ map 侧 `mNEISpecialValuePre/Post/Multiplier`。 |
| 5 | 泛化 EnergyRequirement，能量类型绑定 map | ✅ | `EnergyRequirement(EnergyTypeId, unitsPerTick)` 替代单档 RU 16；`RecipeEnergyBinding` 经 `MachineCatalog`（`energyAccepted` × `recipe_map/<path>`）联表。已抽查 `migration/generated/machine-catalog.json`：确有 `gt6modern:recipe_map/crusher` 行 `energyAccepted: KU/RU`、`mixer` 行 `RU`，与测试断言一致；family→旧单位码映射（RU/KU/EU/HU）与 `StarterEnergyTypes` 四个既有 family 一一对应；无 catalog 行的 map 放行、未知 family 拒绝。 |
| 6 | 标志三布尔，默认对齐旧版 | ✅ | `RecipeFlags` 默认 `F/F/T`，与 `Recipe.java` L679（`mCanBeBuffered = T`）、L681（`mNeedsEmptyOutput = F`）、L683（`mNoNBTChecks = F`）逐字一致；三个 `with*()` 对应 L704–717 链式 setter。 |
| 7 | RecipeIndex 多输入+流体确定性匹配，零回归 | ✅ | 旧 `find(map, input, power)` 委托到泛化路径：`matchesFluids` 对空流体列表使含流体输入的配方永不匹配，`matchesItems` 对单输入退化为旧 `count >= required` 判断——语义等价。泛化查找 TreeSet 按稳定 recipe ID 去重排序，确定性有正反向注册顺序测试。`git diff --name-only` 确认只改 5 个 core 主文件 + 3 个测试 + DECISIONS.md：neoforge、`StarterProcessingRecipes`、`ProcessingStateMachine` 零改动（旧 6 参构造器兼容方案，侵入最小）。 |

全局约束：只改 core(+测试) ✅；改动文件 import 仅 `java.*` 与 `org.gt6modern.*`，无 `net.minecraft.*`/`net.neoforged.*` ✅；record + `List.copyOf` + 构造期全量验证（负数、空输入/输出、chance 越界、重复身份、速率不一致）✅；D077 决策记录规范（编号衔接 D076）✅。

## B. 代码质量：通过

无 Critical、无 Important 发现。Minor 如下：

### Minor

1. **`RecipeEnergyBinding.java` L49–53 — 联表为全目录线性扫描，无缓存。** `acceptedLegacyUnitCodes` 每次调用遍历全部 `catalog.entries()`；`isEnergyTypeAccepted` 每条配方再调一次，加载期校验代价 O(配方数 × 目录条数)。当前量级无碍；若后续批次在逐 tick 或大批量加载路径复用，应在 `MachineCatalog` 侧或本类内预构建 mapId→codes 索引。
2. **`RecipeEnergyBinding.java` L66–70 — 注释「fail loudly」与实现不符。** 未知 family 走 `orElse(false)` 静默返回 false（拒绝但无异常/日志），并非"loudly"。行为本身可接受（false 即加载期校验失败信号），措辞应改为「rejected rather than silently bound」。同时返回 boolean 使「无 catalog 行放行」与「校验失败」不可区分，调用方无法区分告警级别——本批唯一调用方是测试，暂无实害。
3. **`ProcessingRecipe.java` L33 — javadoc 多余的 `</p>`**（`</ul>` 之后紧跟孤立 `</p>`），HTML 结构瑕疵。
4. **`RecipeIndexTest.java` L157–160 — 冗余断言。** 「Consumed primary still enforces its count」的 `isPresent()` 与 L152–156 第二个 `assertEquals` 输入完全相同，未新增信息（真正的主输入计数不足场景已由 L164 起 `multiConsumedInputsRequireEveryVariant` 覆盖）。建议删除或改为「只有 copper 无 iron 时不匹配」。
5. **`ProcessingRecipe` — `requiredPower`/`energy` 双字段速率冗余是有意的设计债。** 两者强制一致（构造器校验 + 测试），为兼容旧调用方保留；后续批次应在调用方全部迁到 `generalized(...)` 后考虑弃用 6 参构造器与 `requiredPower` 别名，避免长期双源真相。
6. **模板在场判定为 `availableCount < 1` 拒绝**（`RecipeIndex.java` `matchesItems`）：legacy 允许一个「在场但 0 尺寸」的栈满足模板（`stackSize >= 0`）；现代 `MaterialFormStack` 本身强制 `itemCount > 0`，0 数量可用栈不存在，故差异不可达——仅记录，无需行动。
7. **⚠️ `mMaxChances` 非 10000 的真实配方**（如 chance 5000/max 20000）：本批未建模且无法从 diff 判断后续批次是否会遇到；实现者已在 D077 与自审发现 1 中注明扩展路径。属已知限制而非缺陷。

### ⚠️ 未独立复核项

- `./gradlew test build` 全绿：按指示采信实现者报告（含 GRADLE_USER_HOME 沙箱变通说明，与简报第 27 行一致）；未重跑。
- 测试断言中的 `MachineCatalog.loadDefault()` 内容（crusher={KU,RU} 等）：经直接抽查 `machine-catalog.json` 交叉验证为真。

## 总评

规格 7/7 合规，旧版语义出处（`Recipe.java` L662–714、L749–767、`ST.valid`）逐条核对无误，零回归方案（旧构造器兼容 + 旧 find 委托）确实是最小侵入且语义等价。质量通过，全部发现为 Minor，不阻塞批 B。

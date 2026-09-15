# T127F 批 B 审查结论（task-2）— 旧版配方静态提取工具

审查对象：提交 `55c3235`（基线 70100a7）。审查方式：需求简报 + 实现者报告 + 审查包 diff 全读；仓库内抽查 `Recipe.java` L163–279、`Loader_Recipes_Extruder.java` L44、`Loader_Recipes_Furnace.java` L44–136、`Loader_Recipes_Other.java` L467–472 与 `recipe-catalog.json` / `recipe-catalog-summary.json` 对应条目逐字段比对；对 loaders 全树做了无花括号循环体的定向 grep。

## A. 规格合规性：✅（7/7）

| # | 需求 | 结论 | 依据 |
|---|------|------|------|
| 1 | `LegacyRecipeCatalogGenerator`，仿机器目录生成器模式 | ✅ | `tools/migration/src/main/java/org/gt6modern/tools/migration/LegacyRecipeCatalogGenerator.java`：generate/verify 双命令、SHA-256 digest、provenance（legacyCommit 与四个上游目录逐一校验一致，L211–215）、产物入 `migration/generated/` |
| 2 | 解析 loaders 下静态 `RM.X.addRecipeN(...)`，处理多行与注释 | ✅ | `JavaSourceSanitizer`（保偏移）+ 平衡括号提取（`closeParen`/`splitArguments`），多行调用天然支持；注释被剥成空白。测试 1 覆盖。RM.java 静态辅助只计数（148）符合简报的"可先跳过"豁免 |
| 3 | 输出双 JSON，含行号/map 符号/符号解析/EUt/duration/chances/specialValue/标志，仲裁表不猜 | ✅ | entryJson 含 source.path/line、mapSymbol、recipeMapId、逐参数 text/kind/dynamic/resolution；MT/OP/FL 走 T127A/B/C 目录仲裁，OM/IL/ST 留 unresolved（实测 `OM.dust` resolution.status=unresolved，`OP.plate.mat` → `gt6modern:form/plate`，`IL.Shape_Extruder_Plate` unresolved）。签名索引与 `Recipe.java` 逐位核对：simple 1/2/3、extended 5/6/7、raw 7/8/4/9 全部正确（raw 签名 `aOptimize,aInputs,aOutputs,aSpecial,aOutputChances,aFluidInputs,aFluidOutputs,aDuration,aEUt,aSpecialValue`，0 基索引 4=chances、7=duration、8=EUt、9=specialValue）。Extruder L44 条目与原文逐字段一致（EUt=16、duration=64、标志 T,F,F,F,T、extended 族） |
| 4 | 静态不可求值调用标 unresolved + 按文件计数 | ✅ | 三类机器可读原因（non-rm-receiver 251 / loop-context 288 / dynamic-argument 1350），`unresolvedByFile` 覆盖 21 个文件。chance 位歧义（simple/extended index 3/7）只在字面 long/long[]/ZL_LONG 时解读，Bath L467 的 `ST.make(...)` 位实测未被误读为 chance |
| 5 | compat 与 fake 不提取只计数 | ✅ | summary：skippedCompatCalls=1494、skippedFakeCalls=21、skippedFakeFlagCalls=0（兜底逻辑保留且被测试断言覆盖） |
| 6 | Gradle generate/verify 挂接，两次独立调用 | ✅ | `tools/migration/build.gradle`：`generateRecipeCatalog` 与 `verifyRecipeCatalog` 为独立 JavaExec 任务，verify 挂入 `check`（`build` 即执行staleness检查）；报告载明两次独立调用 digest 一致 `4f312061…`（未重跑，简报允许） |
| 7 | 单测覆盖代表性样本 | ✅ | 5 用例：多行接合+注释忽略、chance 数组+FL.make 流体、unresolved 三分类带原因、仲裁表-only 解析、全量确定性+summary 阈值+catalog 不变式（resolved 必有 euPerTick/duration，unresolved 必有 reason） |

边界合规：diff 仅触碰 `tools/migration`（+测试）、`migration/generated/`、`docs/DECISIONS.md`（简报明示允许）；未改 core/neoforge 运行时；`legacy-reference` 零改动。D078 决策记录完整（含 unresolved-as-scope-map 政策与有意差异）。

## B. 代码质量：通过（附发现，无 Critical）

### Critical

无。

### Important

1. **无花括号循环体不会被识别为 loop-context**（`LegacyRecipeCatalogGenerator.java` `loopRegions`，约 L556–624）。`for`/`while` 的 `pendingLoop` 只在下一个 token 为 `{` 时置位，单语句体不追踪。实测证据：`legacy-reference/.../c/Loader_Recipes_Other.java` L467–472 六条 `for (FluidStack tDye : DYE_FLUIDS[...]) RM.Bath.addRecipe1(...)`（全树定向 grep 确认仅此 6 处该形态），目录中（`recipe-catalog.json` L126931 起）被标为 `dynamic-argument` 而非 `loop-context`——因 `tDye` 恰为 dynamic，最终状态仍是 unresolved，**当前数据无错误 resolved**；但若未来（或未被该 grep 形态覆盖的）无花括号循环体参数全为字面量，将被错误标为 `resolved`（一个调用点实际注册 N 条配方）。建议：单语句循环体也纳入 loop 区域，或至少在 D078/semantics 中明示此限制。

2. **非 RM receiver 的 `addRecipe` 被误标 `signatureFamily: "raw"` 并按 RM raw 签名位置抽取字段**（`classify` L311–313：`method.equals("addRecipe") → family="raw"`，不看 receiver）。全 catalog 有 83 条 `receiver: "GameRegistry"` 的原版合成注册（`recipe-catalog.json` L11 起），其 `flags.optimize` 被填成 `new AdvancedCraftingTool(...)` 之类表达式，且 euPerTick/duration/specialValue 会从与 RM 无关的参数位置抽取字面量。因这些条目全部 `unresolved/non-rm-receiver`，不产生错误 resolved，但污染 `bySignatureFamily`（raw=137 混入了原版调用）且字段语义误导批 C。建议：非 RM receiver 一律 family="unknown" 并抑制 eut/duration/specialValue 抽取，或干脆不为非 RM receiver 产出 raw 族字段。

### Minor

3. **entry 级 `status: "resolved"` 与参数级 unresolved 并存**：如 Extruder L44 标 resolved，但其两个 IL.* 输入 resolution 均 unresolved。"resolved" 实际只表示"签名层可解析"，semantics 字符串有说明，但命名易被批 C 误读为"配方已可完全求值"。建议改名（如 `signatureResolved`）或在 summary 中加 inputs-resolved 计数。
4. **测试复制了生产的 CALL_PATTERN 正则与扫描循环**（`LegacyRecipeCatalogGeneratorTest.java` `entries()`，约 L1152–1176），生产正则若变更测试不会失配（drift 风险）。建议把"从 sanitized 源收集 entries"提为生成器包内静态方法供测试复用。
5. **死代码**：`receiverOf`（生成器 L529–531）从未被调用。
6. **字符字面量跳过假设长度为 2**（`closeParen`/`splitArguments`/`loopRegions` 的 `index+2`）：`'\n'`、`'\u00a7'` 等会失步，理论上可致括号配对错位。recipes 参数域几乎不会出现，属理论问题。
7. ⚠️ **报告引用未能定位**：自审发现 1 举例"Furnace L49 `addRecipe1(T,16,Math.max(...),500,…)`"——loaders 内 grep 不到同线 `Math.max(...,500)`，`Loader_Recipes_Furnace.java` L49 亦非 addRecipe 调用；可能是多行形态或行号/文件引用有误。chance 位消歧逻辑本身经代码阅读与 Bath L467 实测确认正确，仅报告引用不实。
8. 行尾 CRLF（`System.lineSeparator()`）与既有生成器一致，HANDOFF 已有约束记录——可接受，非新问题。

### 抽查记录（均通过）

- `Recipe.java` L163–279 三族签名 ↔ 生成器索引：逐位一致。
- Extruder L44（extended 样例）↔ catalog L49905–49989：receiver/族/flags/EUt/duration/参数逐字一致。
- Bath L467（simple 流体族，index 3 为输入非 chance）：chance 位正确不产出，FL.mul(tDye) 正确标 dynamic。
- Chem L44（loop-context + 混合参数）：分类与原因合理。
- summary 统计与报告数字完全一致（2881/2860/21/0/1494/148；971/1889；2529/194/137；54 map）。
- 确定性：文件排序（relativize 路径比较器）、TreeMap 分组、测试内双跑零 diff——语义核实通过，未重跑（依简报）。

## 总评

规格 7/7 达成，核心语义（签名索引、chance 消歧、仲裁表不猜、unresolved 政策）经与 pinned 源码逐位比对正确，产物可作批 C 范围地图使用。两条 Important 均为"范围地图精度/防未来误判"性质，不影响当前已发布数据的正确性（受影响条目全部仍为 unresolved），建议在批 C 开工前以小修复合入：①无花括号循环体检测，②非 RM receiver 不套 raw 族模板。

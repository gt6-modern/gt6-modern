# T8 代码质量审计报告 — 重复内容 / SHA-256 pin 必要性 / 构建测试提速点

- 审计人：auditor2（code-quality-auditor）
- 基线：origin/main @ 6462486f（"ci: manual (workflow_dispatch) trigger only"），只读审计，未改动工作区
- 分级：**C = 必须修复（影响正确性/维护安全性）｜I = 建议改进｜M = 仅供参考**

## 一、重复内容

### I-1. 约 28 个资产账本/解析测试类复制同一套样板（量最大）
`tools/migration/src/test/...` 与 `neoforge/src/test/...` 中 25+ 个测试类各自复制：
- `private static String sha256(byte[])`（`MessageDigest.getInstance("SHA-256")` + HexFormat，异常路径文案各不相同）——至少 25 份拷贝；
- `sha256Lines(List<String>)`、`Asset`/`AssetLock` record、KEYSET/BINDING/SOURCE_MANIFEST 三段哈希断言、"evidence 字段必须包含 fileSha256" 模式。

典型重复组：`FluidAssetResolution053Test` / `T128FluidAssetResolution{A,C,F,I}Test` / `FluidAssetBatchHResolutionLedgerTest` / `FluidAssetResolution{D,E,J}LedgerTest` 几乎同构；`ColoredClay` / `CoverBlock` / `Glowtus` / `MaterialBase` / `T128CoverItem` / `T128OreMask` / `ProcessedMaterial` / `T128SteamEngine` 同构。
**建议**：抽一个 `AssetLedgerTestSupport`（sha256/sha256Lines、keyset+manifest 断言、Asset record），预计净删 800–1500 行。异常文案统一后也便于维护。

### I-2. 生成器主代码各自内联 sha256 工具
`Legacy{Material,Fluid,FormContent,Machine,Recipe,EnergyTransportCover}CatalogGenerator`、`HandlerRecipeRuleAuditGenerator`、`LegacyInventoryGenerator`、`ReviewedContentGenerator`、`SemanticCoverageGenerator`、`T128TriageGenerator` 均有私有 sha256 实现。建议合并为包内 `Digests` 工具类（纯 Java，不违反 core/neoforge 边界）。

### M-3. `neoforge/src/generated/resources` 中 form_ore_shale 与 oil_shale_ore 的 blockstate/model 成对近似文件
属生成产物，重复是数据驱动的正常结果，仅提示：如后续再加矿种，考虑共享 parent model 降低 JSON 体积。

## 二、SHA-256 pin 逐类判定

| # | 位置 | 用途 | 判定 | 理由 |
|---|------|------|------|------|
| 1 | `.github/workflows/ci.yml:67` 顶层 gradle-wrapper.jar pin | 供应链 | **保留（必要）** | wrapper validation 因 legacy 子模块自带旧 wrapper 被 `validate-wrappers: false` 关闭（CI 注释已说明），此 pin 是唯一防线 |
| 2 | 测试内 `STILL_SHA256/FLOWING_SHA256` 等资产字节 pin（20+ 类） | 资产一致性 | **I：冗余，建议降维** | legacy 与 modern 文件均被 git 跟踪，blob 哈希已保证完整性；测试真正有价值的断言是 legacy==modern 字节一致 + 数量/范围断言。绝对哈希 pin 属于把 git 已给保证再抄一遍，且每加一个资产都要手改测试。若保留，至少改为读 `migration/generated` 账本单点维护，而非散落测试常量 |
| 3 | `KEYSET_SHA256/BINDING_SHA256/SOURCE_MANIFEST_SHA256`（生成产物 keyset pin） | 确定性漂移检测 | **M：可接受但重** | verify 任务已重跑生成器对比全部产物（更完整）；测试内哈希 pin 只是抽样重复。注意 CI 以 autocrlf=true 检出 legacy，行尾变化会成批打红这类 pin |
| 4 | 生成产物内嵌 `catalogSha256`（如 LegacyFluidCatalogGenerator 写入自身 JSON） | 自校验 | **I：弱保证** | 自引用摘要防不了篡改（攻击者可重算），其唯一价值是意外漂移检测——而这已由 `verify*Catalog` 任务覆盖；建议文档明确其定位，或移除以简化 |
| 5 | `generate-hints-tree-display-audit.ps1:235,294` pin `Loader_Recipes_Hints.java` 的 SHA-256 | 源文件漂移 | **I：冗余** | legacy 树已由 AGENTS.md 固定 commit（3703e403…）钉死，文件级 pin 与 commit pin 重复；commit 变更时需双处维护 |
| 6 | `qa/run-optimized-fps-compatibility.sh`（外部 mrpack 下载 sha256） | 外部下载校验 | **保留（必要）** | 校验外部网络下载，git 无法覆盖 |
| 7 | `qa/run-worldgen-audit.sh` world_digest / configuration_digest | 审计报告溯源 | **保留（合理）** | 运行产物溯源，非完整性伪装 |
| 8 | `qa/compatibility/optimized-fps-1.21.1-3.1.23.json` 的 sha256 字段 | 下载清单 | **保留** | 同 #6 |

## 三、构建/测试提速点（按预期收益排序）

### I-T1. `tools/migration/build.gradle` verify 链被人工串行化
`verifyMaterialCatalog dependsOn verifyLegacyInventory`、`verifyFormContentCatalog dependsOn verifyMaterialCatalog`、……直到 `verifyRecipeCatalog`：14 个 verify JavaExec 任务被串成一条链，但每个 verify 只读各自 tracked 产物做对比，**互相并无数据依赖**（generate 链的依赖是历史包袱被复制到了 verify 侧）。去掉 verify 之间的伪链依赖后，Gradle 可并行执行（`--parallel`），预计 check 阶段 migration verify 时间近似除以核数。风险低：不改任何生成逻辑。

### I-T2. 每个 verify/generate 都是独立 JavaExec 冷启动 JVM
14+ 个任务各起一个 JVM、各自重读 legacy 树。中期可合并为单入口 `verifyAll`/多 arg 模式（生成器已有 `generate|verify` 子命令骨架），或至少允许 `--args` 批处理；短期先做 T1 即可。

### I-T3. 测试 JVM 并行
`tasks.named('test')` 未配 `maxParallelForks`；migration/neoforge 测试互相独立（只读 repoRoot），`maxParallelForks = Runtime.runtime.availableProcessors()` 加 `junit-platform.properties` `junit.jupiter.execution.parallel.enabled=true` 可显著缩短 `./gradlew test`。注意部分测试写 `migration/generated`？——审计所见测试均为只读断言，可并行；落地时以实际跑通为准。

### M-T4. CI 已 `--no-daemon` 两次调用 gradle（test 然后 build）
`./gradlew test build` 一次调用可省一次配置阶段+启动（--no-daemon 下每次都全量 configure）。改 CI 一行即可。

### M-T5. CI 触发策略
main 最近 CI 为红（wrapper validation 步骤失败，t2 已记录），且当前改为 workflow_dispatch 手动触发——提速角度没问题，但基线未修复前手动触发仍会红，属 t7 范围，此处仅标注关联。

## 四、范围外但需联动
- main 上 migration-tools 有 11 个失败测试（t7 任务范围）；本报告的 I-1/I-T3 改造应在 t7 修复后进行，避免在红基线上重构。
- 未发现 C 级（必须修复）问题：哈希 pin 冗余属维护成本而非正确性缺陷；CI wrapper pin 与外部下载校验均属必要 pin，无"无意义哈希伪装安全"的误导性用例。

## 五、给 t9（实施任务）的建议清单
1. 移除 tools/migration verify 链伪依赖（T1）；
2. CI 合并 `test build` 一次调用（T4）；
3. 测试并行化（T3，跑通为准）；
4. 抽 `AssetLedgerTestSupport` + `Digests`（I-1/I-2，量大可拆两个 PR）；
5. 降维测试内绝对 SHA pin：改断言 legacy==modern + 账本单点（I-2#2），需同步更新 docs 中相关证据描述。

# P12-H02 B3 — Census TSV fail-closed 一致性守卫报告

- 任务：为 docs/reports/data/P12-H02-B3-VANILLA-CENSUS.tsv 增加 fail-closed 一致性守卫，修复守卫暴露的现存违规
- 分支：agent/captain/census-guard（基线 main 00ded7c8d，已合并 agent/captain/census-willow-fix —— 该修复已包含于 main，merge 报告 Already up to date）
- 日期：2026-09-21

## 设计说明

census TSV 是人工注账本（无生成器），守卫落地为 JUnit 门禁：
neoforge/src/test/java/org/gt6modern/neoforge/data/VanillaCensusLedgerGuardTest.java，
与既有资产类门禁（如 C1ThirdBlockShapeAssetsTest）同位于 neoforge test 源集，
由 ./gradlew test / build 自动执行，无需额外 verify 任务。

分类枚举（第 3 列 source_class，全量枚举自当前账本）：
A-legacy-imported(28) / A-legacy-candidate(2497) / A-design(72) / B-review(80) /
by-design(84) / deferred(2) / deferred-A-candidate(10)。
口径依据 docs/reports/P12-H02-PLACEHOLDER-CENSUS-PLAN.md：
A-legacy-imported = 声明 modern 资产存在且与 pinned legacy 逐字节一致；
by-design = 声明"无 modern 工件"是有意设计；A-legacy-candidate/B-review/deferred* 仅做结构校验。

### 结构校验（全文件）

- 精确表头（含第 3 列字面 by-design 的历史表头）；
- 每数据行恰 5 个 tab 字段；model_path 归一化（[a-z0-9_/-]+）且全表唯一；
- source_class 必须属于上述枚举；vanilla_texture 非空；
- 仅 LF 编码（禁止 CR）、文件以 LF 结尾；无冲突标记（<<<<<<< / ======= / >>>>>>>）。

### 语义校验（分类驱动）

对每条 A-legacy-imported 行：

1. note 含 "no standalone modern blockstate/model exists"（willow_log_top 修复后的形态）：
   逐个提取 note 中声明的 gt6modern:block/<ref> 纹理引用，要求对应
   neoforge/src/main/resources/assets/gt6modern/textures/block/<ref>.png 真实存在；
   不要求独立 blockstate/model（与账本声明一致）。
2. 其余（standalone 导入）：
   - src/generated/resources/.../blockstates/<model_path>.json 必须存在；
   - models/block/<model_path>.json（或 <model_path>_variant_*.json）至少一个存在；
   - 必须在 docs/topics/ASSET_PROVENANCE.md 的逐文件表中有 legacy 路径 + modern 文件 + SHA-256 行；
   - 纹理文件在 textures/block/ 下按 provenance 声明名解析，每个副本的 SHA-256 都必须与
     provenance 记录一致（多副本允许，如 legacy/standalone 与 world 双份）；
   - 当 pinned legacy-reference 检出可用时（findLegacyReferenceRoot() 逐级向上探测 +
     Assumptions.assumeTrue 方法级跳过，环境不可用时不假红），逐字节比对 modern 副本与
     legacy-reference/src/main/resources/assets/gregtech/textures/blocks/<legacy路径>。
3. by-design / A-legacy-candidate / B-review / A-design / deferred* 行不做存在性要求。

任何违规以"行号 + 路径"聚合报错，测试失败即门禁红；守卫不做自动修复。

## 守卫暴露并修复的现存违规

除已由 agent/captain/census-willow-fix 修复的 willow_log_top 行外，首次全量运行守卫
暴露 3 处问题，全部按证据修复（未改任何断言放水）。其中账本数据本身零违规，
修复对象全部是守卫实现的解析/规则缺陷：

1. matcher.matches() 改 matcher.find()：provenance 行尾含 "| P12-H02 C1-second |" 尾缀，
   整区匹配失败导致 27 行全部误报"未登记"。修正后真实状态：27/27 standalone 导入均已登记
   provenance。
2. "ambiguous texture name asphalt/concrete/concrete_reinforced.png"：同一导入纹理存在两份
   合法副本（legacy/standalone/iconsets/ 与 world/）。规则改为"多副本允许、逐副本 SHA-256
   必须一致"。
3. "willow_log_top: gt6modern:block/tree/log_top_willow not found"：纹理引用含子目录，
   按文件名匹配失败；改为按相对路径解析后通过。真实文件
   textures/block/tree/log_top_willow.png 一直存在。

结论：账本当前零违规（结构 + 语义 + 字节一致全绿）；未发现 willow_log_top 之外的
账本断言型违规（数量 0，远低于 20 行阈值，无需结构性收口）。

## 验证

1. 守卫全绿：gradlew :neoforge:test --tests '*VanillaCensusLedgerGuardTest*'
   → tests="3" skipped="0" failures="0" errors="0"（字节一致测试在 legacy-reference 可用
   环境下实际执行，未跳过）。
2. 注坏数据验红：向 TSV 追加一行
   guard_injected_fake / stone / A-legacy-imported / iconsets/NOT_REAL.png / ...
   后强制重跑（--rerun，TSV 非任务输入需显式失效），守卫红并精确报告三处违规
   （blockstate 缺失 / model 缺失 / 未登记 provenance）；随后 git checkout -- 还原。
3. 全模块 gradlew test + gradlew build 全绿；datagen 双轮 :neoforge:runData 后
   git status --porcelain neoforge/src/generated 均为 0 条脏文件，幂等不受影响
   （详细退出码见 commit 描述与 CI）。

## 自评

- 做得好：守卫完全分类驱动、fail-closed；对守卫的三条规则缺陷逐一用证据修正而非放宽断言；
  注坏数据负向验证确认守卫确实会红。
- 没做好：首次运行前未在本地脚本层预演 provenance 行的整区匹配语义（matches vs find），
  浪费一轮约 10 分钟构建；TSV 未声明为测试任务输入，账本改动需 --rerun 才能反映
  （JavaExec 型 verify 任务同样受此限制，属仓库既有形态，未在本任务扩大改动面）。
- 下次建议：新门禁先写"负向样例"（注入违规）再做正向全量运行；解析类正则先在本地脚本层
  验证边界（行尾缀、子目录路径）再进 Java。

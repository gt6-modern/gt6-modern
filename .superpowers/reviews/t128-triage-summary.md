# T128-LEDGER-PREP triage 统计摘要（t17）

- 分支：agent/dsh-glm/t128-ledger-prep | 基线：origin/main f74a754a | 产物：migration/generated/t128-triage.json（tracked）
- 基线勘误：任务描述引用 HANDOFF 旧值 25,255；当前 main 的 semantic-coverage-summary 实测 UNREVIEWED = 21,940（25,255 是 t15 前旧基线，后续批次已落 3,315 条 resolution）。守卫断言按实时账本计数，不硬编码。

## 覆盖（守卫断言锁定）

- 21,940 UNREVIEWED = 380 machineDecisions + 21,560 needsHuman（两清单不交不漏，T128TriageGeneratorTest 锁定）

## machineDecisions（380，按建议终态）

| 建议终态 | 数量 | 规则 |
|---|---|---|
| CANDIDATE_MODERN_REPLACEMENT | 241 | recipe-map-symbol（StarterRecipeMaps 匹配 40）+ texture-symbol（37）+ form-prefix+material-symbol（164） |
| CANDIDATE_PHASE_13_COMPAT | 128 | t127g-adjudication（裁定映射 117）+ foreign-dimension-package（11） |
| CANDIDATE_MIGRATED | 6 | t127g-adjudication MIGRATED_NOW 映射 |
| CANDIDATE_INTENTIONAL_DROP | 5 | t127g-adjudication INTENTIONAL_DROP 映射 |

全部建议带 CANDIDATE_ 前缀：终态裁定权留给人工 resolution 批次（fail-closed 纪律）。

## needsHuman（21,560，按类别/原因）

- assets 19,938：未匹配迁移符号贴图 13,915（工具头/机器美术/装饰面）；机器面纹理 3,441（机器视觉批）；数字 meta 纹理 1,915（宿主机器不可机判）；非纹理资产 667
- recipes 1,420：逐条 recipe-registration-call 1,376（需逐配方批量映射）；无现代 RecipeMap 符号匹配 44
- worldgen 198：无裁定行注册 154；无机器可读映射的类 44
- entities 4：实体类尚无迁移目录

## 不变量

- 生成器只写 t128-triage.json（测试断言 GeneratedFiles 键集）；现有 ledger/resolution 终态零改动
- 确定性：纯函数于 tracked 输入（coverage ledger / t127g 账本 / material+machine 目录 / StarterRecipeMaps.java / fluid TSV base64），双跑 SHA-256 一致 0cc4e9c667a866886c4ffc6c0224308f0420bffcaeaf49b6bb1102eb0a973780
- gradle 任务 generateT128Triage/verifyT128Triage，verify 已接入 :migration-tools:check

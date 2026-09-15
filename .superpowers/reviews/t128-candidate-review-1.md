# T128-CANDIDATE-REVIEW-1 规则审计与首批转正报告（t23）

- 分支：agent/dsh-glm/t128-candidate-review-1（stacked 于 t17 的 agent/dsh-glm/t128-ledger-prep，PR #53 未合并）

## 一、规则审计（确定性抽样 seed 20260831，每类 ≥20）

| 规则类 | 抽样 | 核对方法 | 正确 | 准确率 |
|---|---|---|---|---|
| recipe-map-symbol | 20/40 | 现代 StarterRecipeMaps 存在该 id + pinned RM.java 中该 legacy id 定义行定位 | 20 | 100% |
| texture-symbol（文件面） | 20/37 | pinned legacy 树中该纹理文件存在 + 匹配符号在 material/fluid/machine 目录中 | 20 | 100% |
| form-prefix+material-symbol（文件面） | 20/164 | 同上（前缀+符号分解复核） | 20 | 100% |
| texture 语义面 | 20/201 | 匹配符号在目录中（跨两标签抽样） | 20 | 100% |
| t127g-adjudication | 20/128 | 裁定映射方向 + 账本行 legacyRef.symbol 与候选 legacyId 一致 | 20 | 100% |
| foreign-dimension-package | 11/11（全量） | 类文件确实位于该异维度包 | 11 | 100% |

结论：四类规则全部 >95% 门槛（实测 100%），无需修规则，MODERN_REPLACEMENT 241 条放行转正。

## 二、首批转正

- 新批次 migration/resolutions/012-t128-modern-replacement.json（241 条，decision=T128-TRIAGE-1，全部带 target/证据/测试锚定）
- ledger 重生成：UNREVIEWED 21,940 → 21,699（−241）；MODERN_REPLACEMENT 35 → 276
- triage 重生成：machineDecided 380 → 139（CANDIDATE_MODERN_REPLACEMENT 清零；PHASE_13_COMPAT 128 / MIGRATED 6 / INTENTIONAL_DROP 5 留下批）
- 守卫：T128CandidateReview1Test 锁 241 条转正、UNREVIEWED=21,699、候选清单无 MODERN_REPLACEMENT 残留、PHASE_13 128 不动

## 三、PHASE_13_COMPAT 128 条

按任务契约本批不碰，保留 CANDIDATE_ 前缀于 triage 双清单，待下一批裁决。

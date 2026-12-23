# GT6 Modern 当前交接

更新：2026-10-03（UTC+8）。Owner 已批准并要求将新的任务划分及认领入口发布到仓库。

## 从这里开始

1. 读 [AGENTS.md](AGENTS.md) 并加载 stop-that-shit。
2. 读 [正式交付计划](docs/plans/PROJECT-DELIVERY-2026-10-03.md)：B00–B11 为 12 个本体包，B12 可选兼容，B13 发布加固。
3. 只在 [CLAIMS 当前看板](docs/coordination/CLAIMS.md#current-delivery-board) 领取/更新既有 Bxx 行。旧计划、旧 PR 队列、历史认领表均已停用。
4. 查所属包的 [完整历史与 Issue 映射](docs/archive/reports/PROJECT-REBASELINE-2026-10-03.md)，保留已有成果及有效在途 owner。

## 当前事实与下一步

- 代码审计基线为 `241aecc6d05ded784e83f284af6685cfa7e27ed8`；此次发布仅改文档，未执行代码恢复、资源修复或新的 Gradle/实机验收。
- **先领 B00**：最新合并中丢失 36 个机器目录定义、E06 平台端点、机器覆板策略、form 词汇适配与已知红名单。逐项恢复/裁定，同时保留 #360 的 G08 新内容，不能整树回滚。
- **B10 可并行领限定范围**：#367 资源 ID、引用和 provenance，及 #369 文档落点；全面呈现等待 B00 相关合同。
- 全仓 ACTIVE 实现包不设数量硬上限；认领仍须满足依赖、每包唯一 owner、精确写入范围和共享文件冲突约束，保留已有有效在途 owner。B02/B03/B04 按接口证据解锁，不互等整包结束。
- 已有材料、形态、流体、生成工具、加工/世界/生物实现和资产继续继承；账本 29,119 条中 5,465 终态、23,654 待闭合只是审计口径，不能作为游戏完成率。旧 7/40 完成统计不再有效。
- #330/#364 仍搁置；#288/#315/#351 依 D159 保留有界并存。#365/#366 的缺目录前提不成立，不能据此盲删守卫。#313 的 Juicer 安装器接线当前已在，后续验实际显示。
- 代码继续走任务分支、PR 和独立审查；阶段 PR 合并不等于整包完成。整包当前证据闭合才可标 COMPLETE_ON_MAIN；B11 是本体验收门，B13 是发布门。

## 历史记录

- [原 HANDOFF 全文](docs/archive/reports/archive/HANDOFF-before-2026-10-03.md)：保留旧会话、旧队列和工具环境记录，不能直接照其中的“下一任务”执行。
- [旧 CLAIMS 全文](docs/archive/coordination/CLAIMS-before-2026-10-03.md)：保留原负责人、分支、验收报告与 PR 线索；当前状态须核实。
- [旧计划归档](docs/archive/plans/)和 [重基线核对报告](docs/archive/reports/PROJECT-REBASELINE-2026-10-03.md)：查历史范围与映射，不新增微切片。

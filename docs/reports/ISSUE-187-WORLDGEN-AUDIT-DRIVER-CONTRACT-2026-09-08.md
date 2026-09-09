# Issue #187 世界生成审计双实现契约完成报告

### Task

`Issue #187 — worldgen audit sh/ps1 threshold and configuration contract`

### Changed

- `qa/run-worldgen-audit.sh` 与 `qa/run-worldgen-audit.ps1` 现在把两轮报告的配置摘要分别绑定到 driver 本次实际构造的摘要，而不只检查两轮彼此相等。
- block-total 比较改为两侧 ordinal key 并集，第二轮新增 block 不再绕过 baseline 阈值或 replacement 精确门。
- combined `summary.json` 记录 `configuration_text`，可直接验证 D100 字节契约。
- 新增完整 summary/surface 夹具和实际执行两个 production driver 的 42 断言轻量 runner；现有手动 CI 工作流接入该 runner，并显式要求 `bash`、`perl`、`pwsh`、`sha256sum`。

### Legacy references

None. 本维护项不改变或重新解释旧版世界生成玩法。

### Behavior preserved

- baseline bucket allowance：`max(16, ceil(largest * 0.01))`。
- baseline block-total allowance：`max(32, ceil(largest * 0.005))`。
- replacement bucket/block-total 任意非零差均拒绝。
- Overworld 配置文本保持 D100 之前的字节序列；Nether/End 追加 dimension，replacement 追加 catalog/grid spacing。
- 48 项 decoration 及 spring/ore 分类继续使用 ordinal 物品 ID 语义。

### Intentional differences

None. 变更只使既有契约获得可执行覆盖，并关闭两个绕过路径。

### Validation

- TDD RED：两侧有效 control 通过；`repeated-wrong-config` 与 `second-only-block` 在修复前均错误退出 0，共四个目标断言失败。
- 最终双 driver 矩阵：42/42 PASS、exit 0；Bash 为 GNU Bash 5.1.16(1)-release（x86_64 Linux），PowerShell 为 7.6.5/Linux。
- 测试级变异：旧交点用例未能杀死固定 16/32 或 floor 四类变异；补齐绝对下限主导和非整数相对边界后，这四类变异均在 sh/ps1 两侧被杀死。移除预期配置绑定、向 replacement 泄漏 baseline 容差、把绝对下限 16→15 和 32→31 的四类附加变异也均被杀死；所有 mutant 的 valid control 均通过。
- focused core：10 项 fresh PASS，8 秒；两个 Java compile 任务来自缓存，实际 `core:test` 执行。
- 完整 `test build`：exit 0，49 秒；52 actionable tasks 中 41 executed、8 from cache、3 up-to-date。
- 完整 JUnit：1,432 tests，0 skipped、0 failures、0 errors。其中 core 611 与 localization 3 使用缓存结果；NeoForge 592、migration 226 为本次 fresh 运行。不能把 1,432 项全部称为 fresh。
- 最后把 absolute-minimum fixture 从交点修正为真正下限主导输入后，只窄重跑了 42 项 driver 矩阵及 16→15、32→31 两种 minimum mutant；生产 driver 与 Java/build 输入未再变化，因此上面的 focused 与完整 build 证据来自该 fixture 修正之前，不暗示 1,432 项在最后 fixture 之后重新执行。
- 本次没有生成或扫描真实 Minecraft 大世界，也没有执行 GUI/Amulet 验收；实际执行的是两个生产 driver，重型 world/server 生成边界由夹具替代。

### Documentation updated

- `docs/topics/WORLDGEN_QA.md`
- `qa/README.zh_CN.md`
- 本完成报告
- 未修改 `LEGACY_MAPPING.md`、`DECISIONS.md` 或 `PARITY_MATRIX.md`，因为玩法、迁移分类和设计决定未变化。

### Risks / TODO

真实世界生成采样仍由 `qa/run-worldgen-audit.sh` / `.ps1` 的完整审计入口承担；本轻量契约不能替代该验收。本 Issue 无其他范围内未解决事项。

### Next task

由 controller 完成提交、推送和 PR；本任务不实现其他功能。

## WORKFLOW 自评

1. 合规清单：同一完整夹具实际执行 sh/ps1、阈值/配置/拒绝矩阵、RED→GREEN、远端 build、变异验证、CI 接入、无本机 Gradle/PS、无 commit/push/merge，均完成。
2. 偏离与原因：原计划曾考虑给 production driver 增加 fixture 参数；实现改为测试端假 Gradle 边界，避免扩大生产 API，同时仍实际执行完整比较路径。
3. 已知风险点：fixture 不证明 Minecraft 世界生成本身；该限制已在验证和长期 QA 文档中明确，并保留完整真实审计入口。
4. 改进建议：阈值测试应同时覆盖绝对下限主导区、交点和非整数相对主导区，并通过双向常量/取整变异证明边界敏感度，不能只测交点。

# Stop That Shit 全仓审查汇总裁定（verifier-b2，2026-09-03）

- **流程**: docs/WORKFLOW/WORKFLOW.md 跨 agent PR 审批协议（独立 verifier 三重核对 + 模块全量审查 + CI 采信）
- **背景**: 仓库 open PR 实数为 0（t1，gh API 双确认），本轮为 13 个已合并 PR 的**追溯性审计** + 全仓四模块代码审查
- **总裁定**: 13/13 PR 追溯审计 **PASS**；模块审查发现 **2 Critical（tools/，最高优先）+ ~52 Important + 若干 Minor**，无 PR 级阻塞问题

## 1. PR 记分板（追溯审计）

| PR | 内容 | 审计人 | 裁定 | 关键验证 | 遗留项 |
|---|---|---|---|---|---|
| #6 | T127G W-I1 下界小矿宿主批 | verifier-a2 | PASS 0C/0I/0M | D099 五决定落地；remote Docker 48-task green；固定种子 sweep Niter 3969/Efrine 990/Cinnabar 2016 | CLAIMS 状态行过时（已在本轮补注） |
| #93 | Aventurine-B random gems | verifier-b2 | PASS | MT.java L1420-1422 逐字；账本恰 3 行翻转 72/11；块守卫 872 | L-1 兜底表缺 dioptase；L-2 PARITY stone-layers "48-material" 过期 |
| #94 | Tiger-Eye-A gems | verifier-b2 | PASS | L213/L1409-1411 逐字；账本 72→75；守卫 890；main green 覆盖 | 分支 CI 基线红（wrapper-validation，非代码） |
| #95 | color Jasper gems | verifier-b2 | PASS | L212/L1404-1406 逐字（alpha150/SiO2×2+Fe）；账本 75→80；守卫 920；分支 CI success | **M-2 漏更 PARITY_MATRIX（96 vs 实际 99，仍在 main）**；L-4 测试注释 58/3 自相矛盾 |
| #96 | Amazonite+Opal gems | verifier-b2 | PASS | L1429/L1431 逐字；账本恰 2 行翻转 77/6；**ci.yml 越权项核实为有效基线修复**（315c2093 CRLF→legacy SHA pin 转绿） | M-1 越权未在正文披露；L-3 正文账本数字为 rebase 前快照 |
| #112/#114/#119/#124 | T128 fuels/rm-maps 同构批 | verifier-a2 | PASS 各 0C/0I/0M | 每条 gate/常量逐字 + ledger flip 精确隔离 | 无 |
| #115 | RCP-SRC-TEMPORARY | verifier-a2 | PASS 0C/0I/0M | "净删 625 行"定性为生成账本重分类，0 行源码删除 | 无 |
| #117 | OreDict recipe listener rules | verifier-a2 | PASS 0C/0I/0M | 74 keys/16 rules 边界独立实测吻合；legacy SHA 逐字 | 无 |
| #123 | RM modern-replacement | verifier-a2 | PASS 0C/0I/0M | 4 条 REPLACEMENT 与 legacy RM.java 行吻合；FREEZER 区分保持 | 无 |

**通用发现（t1）**: 候选 PR 正文普遍过简（11–231 字符）、无实质 owner 自评、除 #6 外无 CLAIMS 认领行——流程纪律已由本轮 CLAIMS 补注与后续协议收紧覆盖。

## 2. 模块审查记分板

| 模块 | 审查人 | 裁定 | 要点 |
|---|---|---|---|
| core/ | auditor2 | PASS 0C/0I/4M | 无 MC/NeoForge import（gradle verifyCoreArchitecture 门强制）；TransportGraph 增量组件合并/分裂；RecipeIndex 确定性 |
| neoforge/ | verifier-b2 | PASS 0C/0I/0M + 4L | 五红线达标：边界/Dist 门控、事务传输无复制、playToServer+8 项校验、全模块 schema_version+迁移范例、transport 增量图有界传输 |
| tools/（migration+localization） | runner2 | **2 Critical + ~50I** | **C-1**: LegacyMachineCatalogGenerator L619-629 正则转义错误永不匹配 → 生成账本静默缺失（亲证）；**C-2**: 见 TOOLS_FULL_AUDIT 报告；生成器内联 sha256 ×11、测试样板重复 26 类（净删 800–1500 行机会，t8/t10 复核确认） |
| qa/ + 构建脚本 + docs 数字 | verifier-a2 | 1I + 3M（已修） | I-1 qa 断言 24→124 过期已由 t23 修复合并（PR #160）；M-2/M-3/M-4 注释与文档数字已同步 |

## 3. 待修复清单（优先级排序）

1. **P0 — tools/ 2 Critical**（t18 C-1 正则转义导致生成账本静默缺失等）：影响 migration 生成账本可信度，需独立修复批 + 生成账本重刷 + SHA 重锚。
2. **P1 — #95 M-2 PARITY_MATRIX 数字漂移**（Overworld 96 vs 99、58 vs 61、127/254 vs 130/260、"Three unregistered" vs 0）+ t4 L-2（stone-layers "48-material fallback"）+ L-1（RandomSmallGemOres 兜底表缺 dioptase，legacy MT.java L1437 id 8325 应含）——建议一个文档+兜底表修正批一次闭合。
3. **P1 — tools/ I 级 ~50 项**：生成器 Digests 工具类抽取、26 类测试样板抽 AssetLedgerTestSupport（t8/t10 已量化收益）。
4. **P2 — 流程改进**：PR 正文强制披露 scope 外文件（#96 M-1 教训）；正文账本数字随最后一次 rebase 刷新（#96 L-3）；测试注释与断言同步（#95 L-4）。
5. **P3 — neoforge/ 4 Low**：spectator 收紧记 DECISIONS、事务回滚 gametest 用例、transport 重建成本观测、material() 调用点盘点。

## 4. CI 基线结论（t2/t7/t11 采信链）

main 早期红 = Gradle wrapper-validation + 9 个 legacy SHA-pin（EOL 假设）；根因修复 = #96 的 315c2093（legacy 检出 autocrlf=true）+ PR #158（legacy-reference 解耦，CI run 33741089499 绿，verifier-senior 独立 APPROVED）。当前 main CI 绿。

## 5. 落盘与提交

- CLAIMS.md 补注 13 PR 追溯审计 PASS（本轮随本报告一并提交 main）。
- 本报告 + NEOFORGE_MODULE_AUDIT + PR94_95 + PR96 审计报告一并提交 main（文档直推例外条款；worktree 模式，未触碰主工作区暂存文件）。

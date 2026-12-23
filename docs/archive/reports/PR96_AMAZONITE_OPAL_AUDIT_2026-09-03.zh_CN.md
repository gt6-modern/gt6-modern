# PR #96 追溯审计报告（verifier-b2，2026-09-03）

- **PR**: #96 "T127G: add Amazonite and Opal random gem materials"（MERGED，merge commit `603ffead`，分支 `agent/codex-sol/gem-amazonite-opal`，111 文件 +2263/−89）
- **结论**: **PASS（追溯性通过）**，附 2 条过程性发现（ci.yml 越权项、PR 正文账本数字过期）

## 1. 宝石批本体（Amazonite + Opal）legacy 核对

| 项 | Legacy（pinned `3703e403`） | PR 实现 | 判定 |
|---|---|---|---|
| Opal | `MT.java` L1431: id 8312, SET_OPAL, (0,0,255,127), RANDOM_SMALL_GEM_ORE, SiO2 1U | `AmazoniteOpalMaterials.OPAL` 逐字一致 + 注释引用 | ✅ |
| Amazonite | `MT.java` L1429: id 8417, SET_LAPIS, (71,241,170,255), Al2O3 5U/SiO2 18U/K 2U/O 1U | `AMAZONITE` 四组分逐字一致 | ✅ |
| 热属性 | valgemelec 无 `.heat()` → 默认 | `ThermalProperties(1000,3000)` | ✅ |
| 小矿位置 | L878 loop，id 升序 | opal 插在 peridot(8311) 与 amethyst(8313) 之间；amazonite 在 onyx_black(8416) 后、hawk_s_eye 前——与 legacy id 序吻合（实测 MT id 表） | ✅ |
| 兜底表 | L879 `StoneLayer.RANDOM_SMALL_GEM_ORES` | `RandomSmallGemOres` 同位追加，selector 种子迹线测试同步 | ✅ |
| 目录规模 | — | 96 definitions（58 gems），测试锁定 | ✅ |

## 2. 账本与文档数字

- 合并态账本 221 条：MIGRATED_NOW **77** / DEFERRED-MATERIAL **6** / MACHINE 2 / INTENTIONAL_DROP 5 / STRUCTURE 1 / PHASE_13 130（77+6+2+5+1+130=221 ✅），恰 2 行翻转 fm-amazonite、fm-opal（DEFERRED→MIGRATED_NOW），JSON 实测确认。
- 生成器脚本 `Assert-Count` 同步更新，`T127gAventurineBAdjudicationTest` 等 4 个既有账本测试适配。

## 3. ci.yml 变更（越权项）与 315c2093 CRLF 修复正确性

- **事实**: 材料批 PR 携带 `.github/workflows/ci.yml` 修改（commit `315c2093` "ci: preserve reviewed legacy source bytes"），PR 正文**未披露**该变更 → 违反 AGENTS「只实现当前任务」的 scope discipline（medium 过程发现）。
- **技术正确性**: ✅ 修复合理。migration 生成器确实对 legacy 源文件做**原始字节** SHA-256（如 `HandlerRecipeRuleAuditGenerator` L83 `sha256(Files.readAllBytes(sourceFile))`），Linux CI 默认 LF 检出与 Windows 评审工作树 CRLF 字节不符 → 基线 SHA-pin 失败。修复只在 legacy 独立检出步骤内设 `GIT_CONFIG_* core.autocrlf=true`，用 `git rev-parse HEAD:legacy-reference` 取 gitlink SHA 后按 pinned commit 检出，主仓保持 LF——作用域精确。
- **效果实证**: 分支 CI 18:19 failure（修复前）→ 18:32（315c2093 后）**success**；main 自合并起连续 green。修复有效且非投机。

## 4. 发现（不阻塞追溯结论）

1. **M-1 (medium, 过程)**: ci.yml 越权变更未在 PR 正文披露。缓解：修复真实基线红、作用域严格限于 legacy 检出、CI 实证转绿。后续 PR 须在正文逐文件披露 scope 外改动。
2. **L-3 (low, 披露)**: PR 正文账本数字（219 total / 32 migrated / 45 deferred-material / 7 machine / 129 phase-13）与合并态账本（221 / 77 / 6 / 2 / 130）不符——系正文基于 rebase 前快照、合并前与 main 同步刷新了派生账本所致。合并态数字正确且测试锁定，但正文数字未随最后一次刷新更新。

## 5. 判定

材料切片本体与账本/文档全部核验一致，测试锁定充分；ci.yml 越权项经技术核实为有效的基线修复而非投机加固。**追溯审计通过**。

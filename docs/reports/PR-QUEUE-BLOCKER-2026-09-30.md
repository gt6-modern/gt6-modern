# PR 队列阻塞点盘点（2026-09-30）

- 观测：`main` 侧共 **13 个 open PR**，**APPROVE = 0、CHANGES_REQUESTED = 0**，全部只有 `COMMENTED` 级 review。
- 按 `AGENTS.md:L82`，代码变更**只能经 PR 且需至少一位独立审查**（自审不算）；`CLAIMS.md:L131` 的既有先例进一步说明交付形态是 **OPEN Ready**，历史上是**拿到 owner 批准**后才合并。

## 逐 PR 状态（approvals / changes / commented）

| PR | 分支 | A | C | M |
|---|---|---|---|---|
| #331 | e02-machine-attachments（E02 S2） | 0 | 0 | 10 |
| #332 | issue-309-legacy-guard | 0 | 0 | 2 |
| #333 | issue-324-loot-decode | 0 | 0 | 3 |
| #334 | issue-311-chance-zero-semantics | 0 | 0 | 2 |
| #335 | issue-312-form-vocabulary-alias | 0 | 0 | 3 |
| #336 | issue-313-juicer-model-wiring | 0 | 0 | 2 |
| #337 | issue-317-cup-policy-dual-basis | 0 | 0 | 2 |
| #338 | issue-319-census-path-resolution | 0 | 0 | 2 |
| #339 | issue-325-gametest-baseline-npe | 0 | 0 | 2 |
| #341 | p12-e06-energy-storage-conversion（他人线） | 0 | 0 | 5 |
| #343 | e02-recipe-model-boundary（E02 S3） | 0 | 0 | 1 |
| #345 | e02-form-key-authority（E02 S4） | 0 | 0 | 1 |
| #346 | e02-tick-budget-reset（E02 S5） | 0 | 0 | 0 |

## 结论

1. **队列的瓶颈不是「没人评审」，而是「没有 APPROVE 状态」**：#333/#335/#339/#341/#343/#345 等都已有实质 review 评论（含 Codex 与我方独立复审），但没有任何一条挂 `APPROVE`。
2. 我已对 **mydanyi 的 8 个 PR（#332–#339）** 提交了逐条独立复审（`COMMENTED`，含 legacy 仲裁与 `git grep` 证据）。**这不构成合并门槛**——按规则仍需 **owner 批准**。
3. **Codex 复审已恢复**（此前 `usage limits` 为误报、不扣额度）：已对 #331/#343/#345/#346 重新触发 `@codex review`，等自动复审结果。
4. 我方 4 个 PR（#331/#343/#345/#346）**保持 open、不自行合并**；#331 的最新 head `178e9d0e9` 已另发评论请求人工补看（该轮含 3 个 P1 修复，且此前独立复核只覆盖旧 head `de7f79ea7`）。

## 待 owner 动作

- 对**可合并**的 PR 给出 `APPROVE`（我方复审结论：#338/#334/#336/#337 建议合并；#332/#333/#339 有条件合并；#335 需修改）。
- 或明确指示哪些 PR 可合、由谁合。
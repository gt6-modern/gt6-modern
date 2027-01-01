# AGENTS.md — GT6 Modern

## Mission

Port GregTech 6 gameplay semantics from Minecraft 1.7.10 to Minecraft 1.21.1 on NeoForge, using Java 21.

This is a **behavioral port and architectural modernization**, not a source-level mechanical port.

The legacy GT6 source tree is a read-only behavioral specification. Do **not** copy the entire legacy source tree into the modern project and attempt to fix compiler errors.

## Fixed baseline

- Target Minecraft: **1.21.1**
- Mod loader/API: **NeoForge, 1.21.1 line**
- Java: **21**
- Legacy reference repository: `GregTech6/gregtech6`
- Legacy reference commit: `3703e40308c8c030763fd6297dea8b210d2a77b1`
- Legacy source license: LGPL-3.0-or-later
- GT6 Modern project license: AGPL-3.0-or-later
- Most legacy assets: CC0 1.0
- Assets containing the GregTech logo or derivatives: CC BY-NC 4.0

Pin the exact NeoForge/Gradle dependency versions chosen during T000 and record them in the repository. Do not silently upgrade them during unrelated tasks.

## Local machine overlay (`AGENTS.local.md`)

`AGENTS.local.md` at the repository root holds **this machine only** instructions: local build routes, container/proxy setup, background-job handling, and the gate commands that work here.

- It is **git-ignored and must never be committed**.
- It is **subordinate** to this file: it may refine how to run the work locally, but cannot relax the mission, licenses, architecture boundary, or review/merge gates. On conflict, this file wins.
- Content useful to another checkout belongs in `AGENTS.md` or `docs/`, not in the overlay.

## Source-of-truth hierarchy

When sources disagree, use this order:

1. The active delivery package's scope and acceptance criteria in `docs/plans/PROJECT-DELIVERY-2026-10-03.md`, with the retained behavioral requirements in `docs/reference/PORTING_PLAN.md`.
2. Explicit decisions already recorded in `docs/reference/DECISIONS.md`.
3. Verified behavior of the pinned GT6 legacy source.
4. Current NeoForge 1.21.1 APIs and official documentation.
5. A new assumption, only when unavoidable; record it in `docs/reference/DECISIONS.md`.

Do not guess legacy behavior when the source can be inspected.

## Current task and claim entry point

The Owner-approved plan effective 2026-10-03 is
[`docs/plans/PROJECT-DELIVERY-2026-10-03.md`](docs/plans/PROJECT-DELIVERY-2026-10-03.md).
As of the 2026-12-30 adjustment (D219), the 18 defined delivery packages are
**B00–B13** (fourteen base-content implementation packages; **B11** vanilla
cross-version content compatibility and **B12** GT6M gameplay-age
reclassification are two-phase packages: research/decision first, code only
after review and a registered write window; **B13** is integration and Phase 12
closure, formerly B11), **B14** mandatory mod compatibility (still runtime-soft),
**B15** material primary-colour baking and resource closeout, **B16** audio
resource closeout, and **B19** release hardening. **B17–B18** are reserved and
have no rows or claims. **MP01** is the Owner-approved
independent later real-multiplayer acceptance task (2026-10-18), outside
implementation-package completion; see the active plan for its boundary.
Claim work only in the current
board at the top of [`docs/coordination/CLAIMS.md`](docs/coordination/CLAIMS.md).
The board file holds only the claim rules and the 18 defined package rows plus
MP01; a row links to its batch-window file under `docs/coordination/windows/`.
Do not inline a path list in a board table cell: batch-scope registrations and exact
path lists go in the package's window file, and the board row links to it.
Historical references keep old numbers: old B11→B13, old B12→B14, old B13→B19.

The old forty `P12-*` packages, 32–50 package-count rule, 3/5/10-task batches,
and micro-slices are historical evidence, not additional claimable tasks.
There is no repository-wide numeric cap on ACTIVE implementation packages.
Before claiming, verify dependencies, the package's accountable owner, exact
write scope, existing worktrees, branches, PRs and shared-file ownership.
Existing in-flight work is preserved and mapped to its new package; do not
cancel it, take over another owner's work, or create a duplicate claim.
Resolve overlapping writes and agree shared-file ownership before implementation.

A package includes its own recipes, UI, assets/text, persistence and tests.
Work in a package is organized into **functional batches**: a batch is a
coherent, independently verifiable functional slice (for example one machine
family's acquisition, processing, UI/text and tests), not a single recipe,
diagnostic report, test file or ledger update. A batch is registered once in
the package's window; ordinary work inside that registered scope needs no
separate scope PR. Deliver a batch in one PR to `main`, or at most a few PRs
when the diff is too large to review at once. Do not open standalone scope,
evidence, test-only or board-bookkeeping PRs for individual slices; include
that material with the relevant product PR or batch closeout. Urgent build or
CI fixes may use a small standalone PR. Delivery of a batch or stage does not
complete the package: its full acceptance boundary must be independently
reviewed, merged and verified on `main` before closure. Code PR and
independent review requirements below remain in force.

## Architecture boundary

The repository is divided conceptually into:

- `core`: pure Java 21 domain/gameplay logic.
- `neoforge`: Minecraft/NeoForge platform integration.
- `legacy-reference`: read-only pinned GT6 source, excluded from compilation.
- optional compatibility packages/modules later.

### `core` MUST NOT import

- `net.minecraft.*`
- `net.neoforged.*`
- any client/render classes
- JEI/EMI/Jade/AE2 or other mod APIs

If behavior can be expressed without Minecraft types, put it in `core`.

Examples:
- materials
- ore/material forms
- recipes and matching
- processing state machines
- energy/heat/rotation math
- transfer/network graph math
- invariant checking

### `neoforge` owns

- registries
- blocks/items
- BlockEntities
- ItemStack adapters
- tags
- fluids
- menus/screens
- custom payload networking
- Data Components
- world generation
- resource/data generation
- rendering
- Minecraft save integration

## Branch and PR discipline

- Code changes are developed on the package's long-lived integration branch
  (`agent/<owner>/<Bxx-name>`; one per package). Short-lived sub-branches and
  worktrees merge back into that branch. The package branch is an integration
  branch, not the delivery baseline: `main` remains the only accepted truth.
  Sync `main` into the package branch regularly, and after every squash/rebase
  merge re-sync it before continuing. Automatic deletion on merge must remain
  disabled so merging a batch PR never deletes the package branch; retire the
  branch manually after the package closes. Integrate into `main` **only via pull
  request**, with **at least one independent review** (self-review does not
  count); open one batch PR per registered batch. Package-branch pushes run the
  fast CI lane; main integration still requires the required checks against an
  up-to-date `main`. Shared entries and cross-package interfaces still go to
  `main` early under the single-writer rule; other packages consume them after
  they reach `main`, never from another package's branch. See
  `docs/coordination/CLAIMS.md` for the claim protocol (first-come,
  first-served, claim before starting work).
- For documentation and governance changes, follow [GOVERNANCE.md](GOVERNANCE.md) and the applicable branch rules. Check the target and publication authorization before pushing.

## Self-review before handoff

Read [CONTRIBUTING.md](CONTRIBUTING.md) or [CONTRIBUTING.zh-CN.md](CONTRIBUTING.zh-CN.md). AI is a tool. The human contributor owns the change even when switching models. Before requesting human review, committing, pushing or publishing, inspect the full diff against the target branch, staged and unstaged changes, new files, messages and attachments. Apply the relevant checks to issues, PRs, discussions and replies too.

- **Repository hygiene.** Account for every changed file. Exclude local settings, backups, stray patches and debug output. Keep required generated assets, their PXL sources, manifests and provenance together.
- **Documentation hygiene.** Update the existing source of truth. Keep personal plans, transcripts and verification logs out of public guides. Confirm limitations before listing them as known issues. Keep required decisions, claim windows, parity records and acceptance evidence in their designated locations.
- **Defensive programming.** Identify the real failure each check handles. Avoid redundant validation and silent fallbacks. Preserve server authority, payload validation and recovery paths. Before adding or tightening security restrictions, explain the risk, proposal, affected workflows and compatibility impact to maintainers. Wait for explicit approval before implementation.
- **Scope.** Use the smallest change that meets current requirements. Reuse existing logic within the core and NeoForge boundaries. Avoid speculative dependencies, abstractions, options and unrelated refactors.
- **Commit hygiene.** Keep each commit focused and describe the affected component and behavior. Preserve human authors, co-authors, sign-offs, licenses and provenance. Omit tool prefixes, AI signatures and generated notices. Never sign for anyone else.
- **Comments.** Explain constraints and trade-offs. Remove stale or redundant narration. Keep legacy references and explanations of intentional behavior differences.
- **Redaction.** Inspect patch headers, text, logs, screenshots and attachments. Remove secrets, identifying details, private paths and internal addresses. Preserve relevant versions, reproduction steps and sanitized evidence.
- **Directory layout.** Before adding or moving files, locate similar files and follow the same directory and naming conventions. Keep root files limited to project entry points, licenses and repository-wide configuration.
  - Keep domain logic in `core/` and platform integration in `neoforge/`, with tests in each module. Keep `legacy-reference/` read-only. Follow [the docs map](docs/README.md) and include a `README.md` in every new directory under `docs/`.
  - Create subdirectories within the agreed scope only for distinct purposes. Avoid parallel trees, redundant nesting and personal or AI workspaces. Before creating a top-level directory, including a hidden one, explain its purpose and why existing paths do not fit. Wait for explicit maintainer approval.
  - After moving or renaming files or directories, search for the old paths. Update and verify affected imports, Gradle tasks, resource IDs, manifests and documentation. Report layout changes in the PR.

Fix issues introduced by the task, inspect the result and rerun affected checks after revisions. Report actual results, skipped checks and unresolved findings. In a review-only task, report findings without editing. Self-review does not replace independent review or authorize publication.

## Mandatory scope-control skill

For **every task governed by this repository**, immediately after reading this `AGENTS.md` and before substantive planning, delegation, file edits, external writes, reviews, or merges, the active agent MUST automatically load/read and follow the complete installed `stop-that-shit:stop-that-shit` skill. Do not wait for the user to name it again. If the host supports command-style invocation, use `$stop-that-shit <mode> -- <active request>`; otherwise, completely reading and applying the skill's `SKILL.md` counts as the required invocation.

1. Classify the task mode first: `review`, `answer`, and `monitor` are read-only unless the user authorizes a change; `change` limits already-authorized actions to the requested result and its necessary consequences. A mode never grants file writes, external writes, destructive actions, merges, or any other permission; authorization still comes only from the active system/developer/user instructions and repository gates.
2. Before adding any work, apply the Stop Ladder:
   - Did the user request it?
   - Is it necessary to complete the requested result?
   - What reachable evidence proves that need?
   - Would omitting it fail the current task?
3. If the answer remains no, do not do that work. Do not add speculative refactors, dependencies, compatibility layers, hashing, subagents, repeated audit loops, or unrelated cleanup.
4. When the requested result has enough evidence, report the result and stop. This scope rule does not weaken acceptance tests, independent review, safety requirements, or explicit user instructions.

If the skill is not installed or cannot be loaded, state that briefly and apply the same mode rules and Stop Ladder manually; skill unavailability is not permission to broaden scope.

## Mandatory working method

For every task:

1. Read this `AGENTS.md`.
2. Read the active package in `docs/plans/PROJECT-DELIVERY-2026-10-03.md`, the current claim board in `docs/coordination/CLAIMS.md`, and its retained behavioral requirements in `docs/reference/PORTING_PLAN.md`.
3. Read relevant parts of:
   - `docs/architecture/ARCHITECTURE.md`
   - `docs/reference/LEGACY_MAPPING.md`
   - `docs/reference/DECISIONS.md`
   - `docs/reference/PARITY_MATRIX.md`
   - `docs/architecture/LOCALIZATION.md` whenever the task has player-visible text
4. Inspect repository status before editing.
5. Inspect every legacy GT6 file/symbol named by the task.
6. If the task names only a subsystem, search the pinned legacy source and identify the exact symbols before implementing.
7. Write a short implementation note in your response describing:
   - legacy behavior/invariants found;
   - what belongs in `core`;
   - what belongs in `neoforge`;
   - any intentional difference.
8. Implement **only the active task**.
9. Add/update tests.
10. Run all acceptance commands for the active task.
11. Run:
    - `./gradlew test`
    - `./gradlew build`
12. Update migration/decision/parity docs when relevant.
13. Produce the completion report defined below.
14. **STOP. Do not begin the next task.**

## Scope discipline

Never implement future tasks merely because they are nearby or convenient.

Small supporting code is allowed only when strictly required to satisfy the active task's acceptance criteria. If it materially belongs to a future task, add a TODO/reference to that task instead.

Do not perform broad refactors during an unrelated task.

## Legacy migration classification

Every legacy subsystem/symbol inspected should eventually be classified in `docs/reference/LEGACY_MAPPING.md` as one of:

- `KEEP_LOGIC`: mostly pure behavior can be retained/adapted.
- `TRANSLATE_MODEL`: semantics retained, representation redesigned.
- `REWRITE_PLATFORM`: old Minecraft/Forge integration must be reimplemented.
- `DROP_PENDING`: intentionally omitted for now.
- `INTENTIONAL_CHANGE`: behavior deliberately differs; link a decision ID.

Do not mass-copy old classes just to preserve class names.

## Behavioral compatibility policy

Preserve:
- gameplay rules
- material relationships
- processing ratios
- machine state behavior
- energy/heat/rotation semantics
- recipes and progression where technically meaningful
- edge cases that materially affect gameplay

Do not automatically preserve:
- obsolete Forge APIs
- implementation bugs
- raw 1.7.10 NBT layouts
- old rendering architecture
- old registration architecture
- obsolete cross-mod hacks
- class/package names with no public compatibility value

Every intentional gameplay difference must be recorded in `docs/reference/DECISIONS.md`.

## Testing rules

Prefer deterministic unit tests for `core`.

For platform code, add the narrowest practical test:
- unit test for adapters/serialization;
- GameTest or equivalent integration test where appropriate;
- dedicated-server smoke test for server-side features;
- resource/data generation verification for generated content.

Every non-doc functional-stage PR states its verification cost in three lines (`new @Test: N`, `new assertions: M`, `full test/build time: T`; add one sentence when a stage adds no test and fixes no defect). A PR that changes a generator or its inputs states the generated-file impact count from its own git diff (`origin/main...HEAD`), split into expected / to-confirm with a one-line reason. Details: `docs/workflow/CONVENTIONS.md` §6.

Critical invariant areas must have tests before expansion:
- no item/fluid/energy duplication
- no accidental loss except explicitly designed loss
- save/reload mid-process
- chunk unload/reload
- multiplayer server authority
- deterministic recipe matching
- bounded transfer per tick
- network graph attach/detach behavior

Failure injection: a PR that fixes a crash or dirty output caused by catalogue or
registry data (a missing form, an unresolvable id, an unregistered block) must also
add the failure-injection test that drives the production path with that broken
input and asserts graceful degradation. A fix without the injection test is not
complete (issue #395).

## Performance rules

Do not:
- scan an entire world every tick;
- rebuild an entire transport network every tick;
- perform client-only work on a dedicated server;
- allocate large temporary collections in hot per-tick loops without justification.

Transport networks must eventually use incremental dirty-region/topology updates.

Performance optimizations that change behavior require tests and a decision record.

## Persistence rules

All newly designed persistent schemas must be explicitly versionable.

Do not promise 1.7.10 world/save compatibility in v0.x.

Do not blindly reproduce legacy raw NBT structures. Model the modern semantic state and serialize that state.

## Networking rules

The server is authoritative.

Clients may request actions but must not authoritatively:
- create items/fluids/energy;
- complete recipes;
- mutate machine inventories;
- alter transport-network state.

Validate packet/payload input.

## Rendering rules

Do not recreate the old `IIcon`/1.7.10 rendering stack.

Prefer:
1. JSON/blockstate/model/resource-driven rendering;
2. baked/model-data techniques where appropriate;
3. dynamic custom rendering only for genuinely dynamic visuals.

Keep gameplay logic independent of rendering.

## Compatibility rules

Do not add JEI/EMI/Jade/AE2/etc. as core dependencies before the compatibility phase.

Compatibility code must be isolated under a clearly named package/module such as `compat.<modid>` and use optional/soft dependency boundaries.

## Localization rules

Localization is a foundation requirement.

Before implementing player-visible text, read `docs/architecture/LOCALIZATION.md`.

Rules:
- `core` contains semantic state only, never localized UI strings or Minecraft `Component`s;
- every normal player-visible string uses a stable translation key;
- translated text must never be used as an ID, recipe key, material key, machine key or persisted value;
- use Minecraft's standard locale/resource-pack system;
- `en_us` is the canonical fallback/catalog;
- `zh_cn` is a first-class validation language;
- arbitrary other locales must work without gameplay-code changes;
- prefer complete parameterized translations over concatenating localized fragments;
- client-facing translations are resolved on the client, not baked into dedicated-server state;
- do not cache final resolved strings across language/resource reload;
- translation-only resource packs must not require a Java addon;
- old/community `GregTech.lang` files are migration inputs, not the runtime localization architecture.

Any task that introduces player-visible text must add/update translation keys in that same task.

## Asset rules

Initial development should use newly created placeholder/basic assets.

Do not import the GregTech logo into the starter implementation.

Before importing any legacy asset, verify and record its license/provenance.

For implemented GT6 content with a direct visual match, prefer the pinned
legacy repository's verified non-logo CC0 art over Minecraft built-in
placeholders. Keep each imported path traceable in `docs/assets/ASSET_PROVENANCE.md`.

### Delivery gating before any asset work (#497)

Before importing or improving assets for a catalogue row, verify that row's
terminal disposition and its `PARITY_MATRIX` classification.

A catalogue row whose `resolution` is not `MIGRATED` — in particular
`DROP_PENDING` / `PHASE_13_COMPAT` — **is not a delivery target**. Art being
available, or already packaged, is not a reason to do the work. Presentation
effort spent on such a row is not progress and will be rejected in review even
when the geometry, tint and occlusion are technically correct.

This rule exists because it has already failed once: `buildcraft_compat`
10071–10075 carried complete art and a placeholder-free model while their only
behavioural contract was a BuildCraft API that does not exist on 1.21.1, and
several review rounds went into making a machine look right before anyone asked
whether it should exist (D188, #495, #496). The machine catalogue records the
answer in its `resolution` column; consult it first.

The same question applies in review: a finding about a row's *appearance* is
only actionable when that row is actually a delivery target.

### 像素源格式（PXL）

- 自有与已导入的像素美术以 PXL 为**源格式**入库（`neoforge/src/main/pxl/`），
  `.png` 是**入库的编译产物**。源、产物与 targets 清单都必须提交。
- 等价判据是**逐像素**相等：`alpha != 0` 处 RGBA 四通道全等；`alpha == 0` 处只比 alpha，
  RGB 视作 don't-care（PXL 的透明 slot 0 恒为 `00000000`，见 D192）。PNG 字节由编译器与平台
  决定，不构成契约；texel 升级或跨平台重编译导致字节变化允许，像素变化不允许。
- 增量：`.pxl` 未变化时不得重新翻译；必须重编译时先比对像素，等价则不落盘。
- `textures/**/legacy/**` 是外部项目参考集：**不转换、不修改**，保持逐字节原样
  与既有字节锁。需要改动其像素的诉求一律另立资产，不得就地改写。
- 「物质 × 形态」美术不得 per-material 复制文件：一形态一掩膜，物质颜色由
  `Material` 主色在**渲染期**施加（`item_layers` / `tintindex`）；族间确有差异者
  以显式 `<shape>_v<n>` 记录，分隔符用下划线——`@` 不是合法 `ResourceLocation`
  字符（见本文件 Resource paths 小节）。编译期烘色的产物数
  按全物质笛卡尔积不可控，默认不做。
- 锁：`legacy/**` 保持字节锁。PXL 承载产物的真实机制是：每轮 `check` 先做**增量**
  编译（未变化的 `.pxl` 不会被重新翻译），再由 `:neoforge:verifyPxl` 按
  `neoforge/src/main/pxl/targets.tsv` 核对清单中的全部入库产物。每个产物都按
  D192 与对应源的编译结果逐像素比较。期望值另存于锁表
  `docs/evidence/data/PXL-PIXEL-LOCK.tsv`（每产物一行 `out` / 宽 / 高 / 像素
  SHA-256，由 `tools/pxl/PxlPixelLock.java` 生成，见 D194）。该表当前**没有自动
  消费者**（无 Gradle 任务、测试或 `qa/` 脚本读取它），过期是静默的，只能靠重跑
  生成器维持。

### Resource paths and form names (hard constraint)

A `ResourceLocation` (namespace and path) may contain **only lowercase letters,
digits, underscores, dots and hyphens**; a path may additionally contain forward
slashes. Uppercase is **not discouraged, it is illegal** and throws
`ResourceLocationException: Non [a-z0-9/._-] character in path of location`.
See the NeoForge *Resource Locations* documentation. This applies to every
logical id: registry names, model/texture references, and recipe/data ids.

Consequences for this repository:

- Resource paths under `assets/`, `data/` and `src/generated` resolve from a
  `ResourceLocation`, so they **must be all lowercase**.
- Use **`snake_case`** for resource paths and form names. The authority for the
  form vocabulary is `form-item-block-catalog.tsv`.
- Do not write camelCase into a path (for example `plateGem` must be
  `plate_gem`). It may appear to work on a case-insensitive filesystem, but it
  fails to resolve on Linux servers and case-sensitive CI.
- When a legacy name must be preserved for provenance, keep the traceability
  record in `docs/assets/ASSET_PROVENANCE.md` and use a lowercase path in the
  tree; do not mirror the legacy capitalisation into an id.

## Completion report format

At the end of every task, report exactly these sections:

### Task
`Bxx — name` (include mapped historical `Txxx`/`P12-*` references where relevant)

### Changed
Files/modules and the behavior implemented.

### Legacy references
Exact legacy paths/classes/symbols inspected.

### Behavior preserved
Concrete legacy semantics carried forward.

### Intentional differences
List differences, or `None`.

### Validation
Commands/tests run and their results.

### Documentation updated
Which of `LEGACY_MAPPING.md`, `DECISIONS.md`, `PARITY_MATRIX.md` changed.

### Test reachability
For every production class this task added or changed, name the test class **and the test method** that covers it — a filename alone is not enough. Use identifier-boundary matching, not bare substring, and do not count a class that merely appears in an import or as a parameter type. When the class has **10 or more public methods or the file is 200 lines or longer**, list the covering test per public method. List every uncovered class or method individually with the reason or the declared exemption; a pure datagen provider covered by the double-run zero-diff check, and a record/DTO with no testable behavior, are accepted exemptions. "Tests exist and pass" is not the same as "this class is reachable from a test". See `docs/workflow/CONVENTIONS.md` §9.1.

### Duplication
State whether this task introduced a **structural clone** — a second implementation of an existing capability where each copy is 100 lines or more, or where the duplicated body carries state, persistence, networking or registration logic. If it did, reference the `DECISIONS.md` entry that records why the duplication is necessary and what the convergence condition is. Mechanical small helpers (under 30 lines of stateless factory/constructor code) and `RuleCatalog` row tables are not blockers; record them only. Existing duplication is not retroactively in scope, and the bounded coexistence of the three transport lanes stays governed by D159. See `docs/workflow/CONVENTIONS.md` §9.2. Also state whether any production class you added exceeds 800 lines (generated artifacts exempt); if so, give the split plan or the governing issue. See §9.4.

### Risks / TODO
Only unresolved items relevant to the completed task.

### Next task
Name the next task from the plan, but **do not implement it**.

Then stop.

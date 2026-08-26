# PR #7 integration/fix report — T127G-W-I2 Nether bedrock ores

## Scope and integration state

- Original PR branch: `agent/dsh-glm/t127g-w-i2`; original head:
  `57de148ee5c724239efde8665a99de4d41b24c89`.
- Fetched current `origin/main` and merged
  `c625bb52b9e58da5daf4091cbf7e1a97f88805f3` with
  `git merge --no-ff --no-commit origin/main`. No force operation, main checkout,
  PR creation, or PR merge was performed.
- Resolved eight integration conflicts: `docs/DECISIONS.md`,
  `docs/PARITY_MATRIX.md`, the three reviewed-content generated ledgers,
  `assets/gt6modern/lang/coverage/zh_cn.json`,
  `GeneratedStarterResourcesTest`, and `Gt6ItemStateAuditTest`. The resolution
  retained main's accepted W-I1 and F2b behavior together with W-I2.
- Audited automatically merged `WORLDGEN_MODEL`, `Gt6Blocks`, `Gt6BlocksTest`,
  the global translation/resource tests, and the generated resource tree. The
  exact final implementation index tree before adding this report was
  `eb601f0424191b99ec8b20cdbce34fa2fbbfafe5`; no unmerged or unstaged paths
  remained.

## Finding disposition

### Important findings

- **I-1 — FIXED/PRESERVED.** The integrated tree keeps W-I1's final accepted
  Netherrack small-ore semantics: repository-root resource plumbing, scripted
  x→y→z random draws, fixed-seed total `6,975`, Y attempts through 249 with
  exact-Netherrack host rejection, catalog identity, and the recursive protected
  vanilla-Nether-feature guard. The PR #7 narrow resource checks remain additive
  and do not replace those guards.
- **I-2 — FIXED.** All 38 normal and 39 small exact-Netherrack carriers use
  strength/resistance `0.5F/0.5F`, matching pinned `Loader_Ores.java:L63/L71`.
  Tests derive and lock the complete two sets, distinguish stone/deepslate
  `3F/3F` normal and `1F/1F` small sentinels, and therefore reject a generic
  property mutation.
- **I-3 — FIXED.** `qa/client-log-policy.sh` is an executable fail-closed policy.
  It permits only the exact reviewed vanilla
  `BlockStateModelLoader` warning shape and rejects GT6-related exception/fatal/
  mod-loading failures in either message ordering. Nine executable fixtures cover
  the benign case and malicious exception variants; `run-acceptance.sh` sources
  the policy and runs fixture preflight before the live client lane.
- **I-4 — FIXED.** The NeoForge identity test now locks
  `assertSame(NetherBedrockOres.catalog(),
  Gt6BedrockOreCatalogs.find(id).orElseThrow())` and exactly 39 definitions.
  Live Nether audit then exposed a second direct runtime issue: the audit resolver
  only queried large-vein catalogs even though the required lane names the bedrock
  catalog. `Gt6WorldgenAudit.resolvePlannedVeinCatalog` now resolves both code-owned
  registries fail-closed. Large veins retain planned region identities; bedrock
  catalogs are validated and measured through the bounded placed-block scan. A
  runtime-path test accepts the registered 39-entry Nether catalog and rejects an
  unknown catalog. This is a direct prerequisite for the mandated W-I2 audit, not
  a scope expansion.

### Authorized minor findings

- **M-1 — FIXED.** Package-static placement seams and mutation-sensitive tests
  lock Nether water level 31 and floor-only anchor `minBuildHeight`, independent
  of the supplied modern sea level.
- **M-2 — FIXED.** Feature/model documentation describes deepslate for Overworld
  ORE payloads and exact-Netherrack normal carriers for W-I2 Nether ORE payloads;
  D100 cites the pinned assignment at L195-L196; the resolver test name describes
  the deliberately widened carrier set.
- **M-3 — FIXED.** The item-state explanation records
  `6,159 + 30 + 84 - 5 overlapping IDs = 6,268` for D100 and the integrated F2b
  increment to 6,272. Texture/carrying comments identify their D099/D100 sources.

## Legacy and generated closure

- Pinned legacy source was read from worktree
  `3703e40308c8c030763fd6297dea8b210d2a77b1`; exact
  `gregapi/data/MT.java` SHA-256:
  `926ac79117433c88f94db1793396fa7a6ced7e4247947a4e8e55dca8bce040b7`.
  A fresh remote Git clone had normalized these files to LF and would have changed
  20,276 inventory hashes, so it was rejected as an environment artifact and
  replaced by the pinned working-tree bytes before any generator evidence was
  accepted.
- Adjudication generation ran twice with identical SHA-256
  `ce678267dca0d23aa20f66d0297e6584e0661db9f33b40fa4221f144da406aaa`:
  217 records (`DEFERRED-MACHINE` 12, `DEFERRED-MATERIAL` 48,
  `MIGRATED_NOW` 13, `PHASE_13_COMPAT` 144).
- Separate generate and verify calls for T128 passed with digest
  `338a2fe80cae52a1042095129073406e69ee0b16c6dd450a5ca43656b21dd187`.
  The exact legacy-backed verify chain also passed: T120
  `fa221400106b964e14cd3ebf1371bff63c93fe80070a4289231af3b734232d63`,
  T127A `11b1c799714bd6d3a41e4ac5dcee12657138082409094c886bdabedc6c2852b4b`,
  T127B `4e1bb63b679959b5614ce94fd473d48786c7975cc23142169d50a2ff7035d445f`,
  T127C `65145df10357a6cfb9fd15bdac3f9391841ee39dd1447dfe23399b3614b3f57d8`,
  T127D `1a87a55d1e416b3122326e384f085634449606e3277d81ae0d6a5211bd42f463e`,
  T127E `a07f8511de7a074404c55f27e701c6bceb7eaf7622573714495b5e19fd53a7b1c`,
  and T127F
  `bfcbdbd23d6972314105bc4ba9f8e20fb4acd55d675a2dd255ef10b9ccb3feb2e`.
- `./gradlew :neoforge:runData` used a fresh output tree twice: first pass
  `written: 17332`, second independent pass `written: 0`. The reviewed-content
  generator and verifier ran as separate Gradle calls; reviewed digest remained
  `4bef7a6c143ca38839a75a7ee55989524d43ea85556c04887c91baa36589a074`.
- Final measured totals: locale coverage 6,283; item states 6,272; reviewed
  manifest payload digest
  `c17d7e5750a47f12b9ecc18c1d583835a5b8ec03e83da87a5729d5663ce71f63`.
  Generator synchronization changed only the expected shared reviewed-content
  files plus the integrated F2b generated resources. The late runtime-audit fix
  is Java/test-only and produced no generated-resource delta.

## Focused and exact-final validation

- Core focused tests covering Nether material/catalog/small-ore/audit semantics
  passed; migration ledger and localization tool tests passed.
- NeoForge focused coverage passed for resource manifests, exact-Netherrack
  carriers/resolution, registry/catalog identity, feature floor/water selection,
  generated resources, item state, and the audit request/runtime resolver. The
  final runtime resolver command was:
  `./gradlew :neoforge:test --tests
  org.gt6modern.neoforge.worldgen.audit.Gt6WorldgenAuditTest --tests
  org.gt6modern.neoforge.worldgen.Gt6WorldgenTest --no-daemon --console=plain`.
- `qa/tests/client-log-policy-test.sh` passed all nine fixtures locally and in the
  isolated builder.
- Exact-final command:
  `./gradlew --rerun-tasks test build --no-daemon --console=plain` — **PASS** in
  1m05s; 48/48 tasks executed. JUnit XML totals: 629 tests (core 330,
  migration 54, localization 3, NeoForge 242), zero failures/errors. Final normal
  NeoForge JAR SHA-256:
  `ada19cc83b61bd554106ebff3c847d9033be712c227677111031adb23a7f7463`.
- `git diff --check` and `git diff --cached --check` — PASS; no conflict markers,
  unstaged changes, or generated output drift.

## Runtime acceptance and audits

- The normal builder image completed build/datagen and every dedicated-server,
  save/restart, transport, cover, and filter phase, but could not start the client:
  exit 127, `xvfb-run` absent. No package/image/host modification was made.
- With controller authorization, the existing
  `local/gt6-modern-visual-qa:java21` image
  (`sha256:b1748fc0d74d91ce739423177565b616703d96188e415acdd7f48fced305085e`)
  ran an isolated `--rm`, 4-CPU/12-GiB acceptance container with
  `GT6_ACCEPTANCE_CLIENT_SECONDS=300`. The exact-final result was **PASS** from
  `2026-08-26T08:00:50Z` through `08:08:46Z`: build/tests, datagen, two real
  dedicated-server starts, save/restart persistence, and the 300-second headless
  client all passed. It measured core 330/NeoForge 242, retained progress 21/384,
  and JAR SHA
  `ada19cc83b61bd554106ebff3c847d9033be712c227677111031adb23a7f7463`.
  The repository policy independently rescanned the retained client log as clean.
  The `--rm` container disappeared; no preserved container was started or changed.
- Worldgen audit parameters were seed `602214076000`, chunks 64–76 (169 chunks),
  `-Dmax.bg.threads=1`, and two deterministic worlds per lane. All final-tree
  lanes passed:
  - Overworld: both digests
    `1e5c265f5ae7f5f4fd044399f837f6cb1be6296a3cddfba12fbd996961ebb09b`,
    353,587 GT6 blocks, zero tracked vanilla.
  - Nether W-I2: both digests
    `142d5af58b8b74922643f29849b5ae0abd5b80d849aeb6be3701ba21acc96fe2`,
    3,924 GT6 blocks, zero tracked vanilla.
  - Same-head modifier-absent baseline: both digests
    `c8d54d5c626870c1f3a8a3a523974138dbac3e41270156e61a08475aa1550539`,
    3,548 GT6 blocks, zero tracked vanilla.
- Exact final-minus-baseline aggregate delta is +82
  `netherrack_nether_quartz_ore`, +295
  `netherrack_small_nether_quartz_ore`, and -1
  `netherrack_small_cinnabar_ore`. Bucket deltas are +81/+1 normal quartz,
  +291/+4 small quartz, and -1 small cinnabar. The fresh digests supersede the
  brief's comparison candidates; the block-level causal delta is unchanged.

## Submission

- This report is included in the merge commit
  `fix(worldgen): integrate and verify Nether bedrock parity`; the exact object ID
  is recorded in the controller handoff after Git creates it.
- Push target is the existing `origin/agent/dsh-glm/t127g-w-i2` branch by normal,
  non-force push. No main or PR merge action is part of this submission.

## 自评

### 1. 合规清单

- ✅ Re-read the repository governance, workflow/conventions, PR #7 review, and
  controller brief before integrating.
- ✅ Merged the measured latest main into the original PR branch and preserved
  accepted W-I1, F2b, and W-I2 semantics across every conflict/shared surface.
- ✅ Disposed all four Important and all three explicitly authorized Minor
  findings with focused, mutation-sensitive coverage.
- ✅ Recomputed generated counts/digests through generators, used a zero-write
  second datagen pass, ran exact-final full build, live acceptance, and A/B
  Overworld/Nether/baseline audits in bounded disposable containers.
- ✅ Did not checkout/push main, force-push, open/merge the PR, install/pull/build
  images, or start/modify preserved containers.

### 2. 偏离与原因

- The fresh remote legacy clone normalized pinned bytes to LF and produced 20,276
  false inventory changes. It was discarded and replaced with the exact pinned
  working-tree bytes before rerunning the entire migration chain.
- The builder image lacked `xvfb-run`, so its otherwise-passing acceptance exited
  127 before client startup. After read-only image inventory and explicit
  controller authorization, the existing visual-QA image provided the required
  headless runtime without any image or host mutation.
- The mandated Nether command exposed that the original PR's dimension-parametric
  audit parsed a bedrock catalog ID but only resolved the large-vein registry. The
  smallest fail-closed dual-registry seam and direct runtime test were added, then
  all affected audits and exact-final gates were rerun.

### 3. 已知风险点

- The audit's `catalog` environment variable now deliberately spans two distinct
  code-owned catalog types. Bedrock placement has no large-vein region identity,
  so its evidence is the exact bounded block scan; future catalog types need an
  explicit resolver branch and tests rather than permissive fallback.
- The accepted client log contains the narrowly allowlisted vanilla fluid
  blockstate warnings. The executable policy is intentionally exact; message-shape
  changes in a future Minecraft/NeoForge update will fail acceptance until reviewed.

### 4. 改进建议

- Replace the untyped `GT6_WORLDGEN_AUDIT_CATALOG` switch with an explicit audit
  catalog kind in the request/report schema, preserving backward compatibility for
  current large-vein and bedrock lanes.
- Add a CI lane for the exact documented Nether audit command and the
  modifier-absent baseline. That would have caught the cross-registry runtime gap
  before PR review instead of during integration acceptance.

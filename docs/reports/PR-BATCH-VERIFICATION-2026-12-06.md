# PR 批次合并态验证（2026-12-06）

## 范围

**基线**：`main` = `5d0cdbcbf`；快照时间 2026-12-06（UTC），来源为本会话的 GitHub API 查询 `list_pull_requests(state=open, perPage=100)`，返回 70 项，编号 #615–#684。

本仓库当时有 **70 个由同一代理提交、尚未合并的开放 PR**（#615–#684；随后增至 73 个，见文末最终验证）。它们绝大多数只新增测试文件，因此单个 PR 的 CI 绿灯不能回答一个更关键的问题：**把它们一起合入 `main` 后，整包测试是否仍然通过？**

本报告记录一次在真实构建环境中的整批验证，以及由此发现的两个问题。

## 方法

1. 通过 GitHub API 取得每个开放 PR 的文件清单，只取 `core/src/test/` 下**新增**的测试文件（共 66 个），以及少数 PR 同时修改的产品文件：
   - #615 `KineticEnergyBuffer.java`、`PacketEnergyBuffer.java`
   - #621 `SolidFuels.java`
   - #663 `FoodFluidRuleCatalog.java`
2. 把这些文件写入 `wslc` 构建容器（`gt6-builder:21-jdk-node`，JDK 21）中挂载的仓库副本。
3. 运行整包测试：
   ```
   GRADLE_USER_HOME=/tmp/gradle-home ./gradlew --console=plain --no-daemon --rerun-tasks :core:test
   ```
   `--rerun-tasks` 是必要的：9p 挂载下 Gradle 可能不感知源文件 mtime 变化而误报 `up-to-date`。

## 首轮结果（当时 66 个 PR 的测试文件）

> 这是第一批快照；随 PR 增加后的**最终**数值见文末「全部 73 个开放 PR 的合并态验证（最终）」。

| 阶段 | tests | failures | errors |
| --- | --- | --- | --- |
| 首跑（全部改动就位） | 2722 | 5 | 0 |
| 修复 #663 的计数断言后 | 2722 | 0 | 0 |

首跑（容器内，2026-12-06 UTC）的 5 个失败全部是同一条断言差异：`expected: <343> but was: <340>`，分布在 4 个既有测试类中。

## 发现 1：#663 合并会打断 `main`

#663 修正了 `FoodFluidRuleCatalog` 对 **legacy 源** `legacy-reference/src/main/java/gregtech/loaders/c/Loader_Recipes_Food.java:603` 的建模：该行在源实现中位于四水循环（L581-602）**之外**，只注册一次 mineralsoda，而当前 `main` 把它当作循环内第 4 条。修正后流体配方总数从 **343** 变为 **340**。（`FoodFluidRuleCatalog.java` 本身只有 103 行，这里的 603 是 legacy 行号。）但下列既有断言仍写 343：

- `core/src/test/java/org/gt6modern/core/machine/BasicProcessingConfigTest.java:249`
- `core/src/test/java/org/gt6modern/core/recipe/ChemFluidRecipeBatchTest.java:41,330`
- `core/src/test/java/org/gt6modern/core/recipe/FluidProcessingRecipeTest.java:85`
- `core/src/test/java/org/gt6modern/core/recipe/PotionsFluidRecipeBatchTest.java:97`

若 #663 单独合并，`main` 会在这 4 个类上失败。本会话已通过 GitHub API 在 #663 分支把这 5 处断言改为 340，并在该 PR 留言说明；该改动属于 PR 分支状态，**无法从本地 checkout 复核**。

## 发现 2：同文件冲突与重复 PR

按文件状态审计 70 个 PR（`added` / `modified`）后发现两个问题。

### 2a. #674 是**陈旧分支**：合并会与 `main` 冲突，按分支版本解决会丢测试

`main`（`5d0cdbcbf`）的 `LegacyMaterialParserRejectionTest.java` 已有 6 个 `@Test` 方法：
`aValidMinimalDeclarationParses`、`unterminatedDeclarationIsRejected`、`unsupportedDeclarationShapeIsRejected`、`duplicateCanonicalSymbolIsRejected`、`unresolvedBareSymbolIsRejected`、`unresolvableAliasIsRejected`。

#674 分支的**最初快照**只有 3 个 `@Test` 方法（该快照把文件记为 `added`），而该文件现已存在于 `main`，因此合并会形成 **add/add 冲突**；若冲突解决时取分支版本，就会丢弃 `main` 上的多个用例（不是“直接合并静默删除”）。

处理：按并集重建该分支文件。**当前分支 head = `56ddc20938ea27543130549a4f51dea58aaf7e38`**（2026-12-06 23:20:08 UTC），文件含 **22 个 `@Test` 方法**：`main` 的上述 6 个全部保留，另加 16 个分支独有的拒绝/正例用例（完整名单见分支文件 `56ddc209…` 中的 `void` 声明）。

容器内 `--rerun-tasks :migration-tools:test --tests '*LegacyMaterialParserRejectionTest'` → **tests=22 failures=0 errors=0**（XML 时间戳 2026-12-06 23:18:26 UTC，`/tmp/gt6` 树）。

### 2b. #669 与 #674 修改同一文件

#669 分支有 10 个 `@Test` 方法（`main` 的 6 个 + 4 个新增）。它与 #674 的最初快照只共享 `unterminatedDeclarationIsRejected` 一个方法名；与并集重建后的 #674 则全部重合，因此作为重复载体关闭（关闭动作由本会话通过 GitHub API 完成，本地无法复核）。

### 2c. #671 重复覆盖

`main` 上已有 `OtherFusionProcessingRecipesTest`（`core/src/test/java/org/gt6modern/core/recipe/rule/OtherFusionProcessingRecipesTest.java:12-40`，逐行断言 18 条配方、selector、时长、specialValue、流体、物品输出、0 每刻能耗、production profile），#671 只是同一文件的高重叠改写；本会话通过 GitHub API 关闭了它（同样无法从本地复核）。

## 附：跨 PR 文件重叠审计（一次性方法）

两个 PR 各自绿灯、但修改同一个文件时，合并才会暴露冲突（#669/#674 即此类）。检查方法不需要自研工具：

```bash
# 1) 取每个开放 PR 的变更文件（GitHub CLI）
for n in $(gh pr list --state open --json number --jq '.[].number'); do
  gh pr view "$n" --json files --jq ".files[] | \"$n\t\(.path)\""
done > /tmp/pr-files.tsv

# 2) 找出被两个及以上 PR 触碰的路径
cut -f2 /tmp/pr-files.tsv | sort | uniq -d
```

2026-12-07 复测（当前 73 个开放 PR）：**73 个 PR、93 个不同路径、0 个重叠路径**。此前用同一方法发现 #669 与 #674 修改同一文件（已在 #674 内合并处理并关闭 #669）。
## 附：可离线运行的 QA 脚本核查

容器内（JDK 21，`git 2.53.0`、`libjson-perl` 安装后）：

| 脚本 | 结果 |
| --- | --- |
| `qa/test-repository-attributes.sh` | **PASS**（需真实 `.git`，在挂载仓库 `/work` 上运行；4 项断言全通过） |
| `qa/verify-pass-marker-order.js` | **PASS**（exit 0） |
| `qa/verify-attestation-withdrawal.js` | **PASS**（exit 0） |
| `qa/test-worldgen-audit-driver-contract.sh` | **部分**：sh 侧全部通过；ps1 侧无法运行（容器无 `pwsh`），其失败均为 `env: 'pwsh': No such file or directory` |
| `qa/run-acceptance.sh` | 未运行：需要真实 Minecraft 客户端/服务端与 RCON 会话 |
| `qa/tests/test_gametest_gate.py` | **83 tests OK**（Windows：`skipped=8`；5 个 `RunnerTests` 依赖 shebang `gradlew`，已由 PR #690 显式跳过） |
| `qa/tests/test_known_red_gate.py` / `test_repair_staging_paths.py` | **PASS**（随 discover 一并运行） |
| `qa/tests/client-log-policy-test.sh` | **PASS**（容器，exit 0） |
| `qa/tests/phase5-powered-chain-test.sh` | **PASS**（容器，exit 0；stderr 的 "unknown processing phase" 是夹具输出，非失败） |
| `qa/tests/canonical-json-test.ps1` | **PASS**（Windows PowerShell 7.7.0） |

环境备注：`/tmp` ext4 副本不含 `.git`，依赖 git 元数据的脚本必须在挂载仓库上跑；`.gitattributes` 也需随副本复制，否则该脚本以 `cp: cannot stat` 失败。
## 附：工具模块全量测试（首次在容器内跑通）

前置：`legacy-reference` 是 Windows junction，容器无法穿越；把其目标目录打包为 `.legacy.tar`（60,055,175 字节）后在 ext4 树内解压为真实目录。

| 模块 | tests | failures | errors | 说明 |
| --- | --- | --- | --- | --- |
| `:migration-tools:test` | **401** | 0 | 0 | `BUILD SUCCESSFUL in 2m 37s`；需要 legacy 源 + `migration/generated` 数据 |
| `:localization-tools:test` | **3** | 0 | 0 | `BUILD SUCCESSFUL in 8s` |

此前这些测试的失败均为环境缺失（缺 `git`、缺 `legacy-reference`、缺 `migration/generated` 数据），不是代码缺陷。
## 附：全部 73 个开放 PR 的合并态验证（最终）

把 73 个开放 PR 的全部源码/测试/文档改动落地，并在容器内重新生成 datagen 产物后，四个模块同时 `--rerun-tasks`：

| 模块 | tests | failures | errors | suites |
| --- | --- | --- | --- | --- |
| `:core:test` | **2711** | 0 | 0 | 502 |
| `:neoforge:test` | **2749** | 0 | 0 | 570 |
| `:migration-tools:test` | **423** | 0 | 0 | 119 |
| `:localization-tools:test` | **3** | 0 | 0 | 2 |
| **合计** | **5886** | **0** | **0** | — |

`BUILD SUCCESSFUL in 8m 7s`。

验证过程中发现并修复的两处合并阻塞：
1. #663 的 L603 语义修正使流体配方总数 343→340，`main` 上 4 个测试类的 5 处断言需同步（已在 #663 内更新）；
2. #663 同时需要 datagen 产物更新：新增 `f05_food_l603.json`、删除 4 个带水后缀的 L603 文件（已用 `:neoforge:runData` 生成并推送到该 PR）。
## 环境限制（未验证部分）

- **neoforge 侧无法编译**：本机（宿主与容器）均无法访问 `maven.neoforged.net`。宿主：`Invoke-WebRequest -Uri https://maven.neoforged.net/releases/net/neoforged/neoform-runtime/2.0.24/neoform-runtime-2.0.24.pom -Method Head -TimeoutSec 20` → `The SSL connection could not be established`；容器：`curl -sS -m 10 -o /dev/null -w '%{http_code}' <同一 URL>` → `curl: (28) Connection timed out after 10002 milliseconds`、`HTTP=000`。因此 #602、#605 等 neoforge 测试改动仍未编译验证。
- **`legacy-reference` 是 Windows junction**（`LinkType=Junction`，目标 `E:\gt6-modern-out\.tmp\gregtech6-legacy`）：容器内 `ls` 该路径返回 `Operation not permitted`，直接把它挂到 `/work/legacy-reference` 也被 runc 拒绝（`openat2 … operation not permitted`）。workaround 为宿主机 `tar -C <target> -cf .legacy.tar .`（**60,055,175 字节**）后在容器内解压为真实目录；容器镜像 `gt6-builder:21-jdk-node`、`openjdk 21.0.11`。本报告只对 #674 涉及的单个测试类做了验证。

## 复现要点

```
# 容器内
cd /work
GRADLE_USER_HOME=/tmp/gradle-home ./gradlew --no-daemon --rerun-tasks :core:test
# 汇总
cd core/build/test-results/test
grep -h '<testsuite ' *.xml | sed -n 's/.* tests="\([0-9]*\)".*/\1/p' | awk '{s+=$1} END{print s}'
```

## 结论

68 个当前开放的 PR（关闭 #669/#671 后）在整批合入的形态下，`core` 全量测试为 **2722 通过、0 失败**；其中 #663 需要随 PR 一起更新 4 个既有测试类的 5 处计数断言，否则合并即红。

![](https://img.shields.io/badge/powered_by-dsh-4D6BFE?style=flat-square&logo=deepseek&logoColor=white)
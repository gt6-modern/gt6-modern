# GT6 Modern Handoff

更新时间：2026-09-05

## 2026-09-05 状态更新

以下为 2026-09-01 以后 `main` 上发生的关键事件（旧章节内容保留为历史，不再重写）：

- 2026-09-01：PR #56（T127H-VISUAL，2026-08-30 认领）已合并（`d908c914`），CLAIMS 行已收口 DONE。
- 2026-09-03：P12-F02（矿石处理完整链）已认领（`e93993d2`，agent/codex-sol/p12-f02-ore-processing，见 CLAIMS.md）。
- 2026-09-04：PR #159（P12-E03 basic processing 共享运行时）已合并（merge `b1d0fa8c`），CLAIMS 中 P12-E03 行已收口为 DONE。
- 2026-09-04：PR #160（captain qa assertion fix）已合并（`7a372a72`）。
- 2026-09-05：全仓审查的修复批次以拆分 PR 提交：#163（移除同义反复测试与恒等 biome 重载、恢复 tag 绑定、不变量补测）、#164（dead API 清理）、#165（worldgen 种子族去重）、#166（本文档与 CI/README/CLAIMS 勘误）、#167（qa/migration 修复）。状态以 GitHub PR 页为准；并入 main 的批次以真实 merge commit 为准，不在本文件预记提交号。
- 本文下方 2026-08-31 重基线小节中「第一波最多再启动两个包」「P12-E03 未收口」「T127H-VISUAL 占用 ACTIVE 名额」等表述已因上述合并失效；当前活跃认领与包状态以 `docs/COORDINATION/CLAIMS.md` 与 `docs/PLANS/PHASE12-capability-packages.md` 为准。

## 2026-08-31 会话：Phase 12 有限能力包重基线

- 认领广播已在 `main@7bda550f`：`GOV-PHASE12-CAPABILITY-REBASELINE`；实际文档变更分支为 `agent/codex-sol/gov-phase12-capability-rebaseline`。
- `docs/PLANS/PHASE12-capability-packages.md` 把 T127E–T129 冻结为 40 个能力包：当前 `COMPLETE_ON_MAIN` 6、`PARTIAL` 24、`OPEN` 3、`GATED` 7。另单列 T120–T127D 共 11 个已完成基础设施/目录边界及其不可外推范围。
- 新认领只能使用固定 `P12-*` ID；全仓同时最多 3 包 ACTIVE；每包一个写 owner、一个最终分支、一个 Ready PR。十个 agent 在 2–3 个包内承担实现、旧版核对、测试、验证、修复和集成角色，不再机械生成十个项目任务。
- 历史 133 条 CLAIMS 保留为审计轨迹。语义账本 29,119 条是覆盖证据，不是项目任务；当前 24,939 pending 不得按几十 key 一个任务继续切分。
- 工期重基线：旧微切片方式按近期约 64 key/任务外推还会生成约 390 个任务、39 轮十任务批次，只做账本切片的理论下限也约 8 个工作周，实际 Phase 12 可能继续拖 4–8 个月且无固定分母。新能力包方式预计 T129 为 8–12 周，T145/1.0 总计 12–20 周，前提与统计口径见能力包计划。
- 旧 `T127H-VISUAL` ACTIVE 行映射 P12-H06 并占 1 个 ACTIVE 名额；它结束前，第一波最多再从 P12-E03（basic processing）、P12-F02（矿石处理链）、P12-H02（资产视觉族整合）中启动两个。P12-R02 不得抢在运行时能力前强制关闭账本。

## 2026-08-23 会话：T127F 全六批完成（子 agent 驱动，批 F 收口）

- **多角色工作流落盘（`ab59c0d`，T127G 起生效）**：`docs/WORKFLOW/` 下 WORKFLOW.md（循环框架+核心规则）、CONVENTIONS.md（代码规范+实测反模式）、roles/{implementer,verifier,fixer}.md（常设角色模板；验收门/调试者为触发式角色）。要点：简报逐批手写不模板化、实现者自评=结构化披露非自我验证、verifier 强制文档数字实测核对、修复循环≤5 轮熔断、实现者改进建议回流修订流程文件本身。控制者每任务按此协议分派。
- T127F 配方迁移收口：40 条运行时配方（4 Crusher + 23 化学流体 + 12 Autoclave generalized + 1 Bronze starter），1,709 条调用点穷尽仲裁（账本 007/008/009，migratable-not-yet-selected 均为 0），vanilla 改写清单 delete 82 / modify 38 / add 91（D084）。
- 批 F 新增 `ProgressionReachabilityChecker`（tools/migration，离线闭包，确定性 tracked report `migration/generated/progression-report.json`，接入 check）：40 条中 4 可达（Crusher）/ 36 不可达（no-producer 主因，化学切片内有真实 unreachable-producer 依赖链）/ 4 死端 / 0 环。
- 收口报告：`docs/reports/T127F_RECIPES_REPORT_2026-08-23.zh_CN.md`；新决策 D085（Food/Potions 304+352 调用点延后至 T127H）、D086（R1 动态域 705 行延后至规则 DSL 批，账本计数为工作面证据）。
- 本批 HEAD：批 F 收口提交（2cf7fb6 之后，见 `git log`）；批执行状态见入库计划 `docs/PLANS/T127F-recipes-plan.md`（每任务审查记录为会话本地 SDD 文件，不入库）。遗留 Minor 清单汇总于收口报告 §6。
- **T127G 前置**：无硬阻塞。建议随 T127G 材料批评估煤系材料（Coal/CoalCoke/Lignite 系）入目录——解锁 CokeOven 39 行静态迁移（收口报告 §4.1）；世界生成本体从 4/41 大矿脉继续。最终宽范围审查裁定必须带入的两条注意事项：
  - a) **仲裁脚本硬编码材料映射需随材料批强制重跑**：007/008/009 三个 ps1 脚本内嵌材料/形态映射表与 core 目录非单一来源——任何材料批（含煤系）落地后必须重跑三脚本并同步账本/锁计数测试，否则 CokeOven 39 行等解锁不会被账本反映。
  - b) **非 Windows CI 启用前必须先修 `ProgressionReachabilityChecker` 的两项确定性/防御缺口**：① `System.lineSeparator()` 使 tracked 报告跨 OS 判 stale（同问题存在于其余生成器，重生成 churn 大）；② `load` 对 `kind:"materials"` 内容批会误抛异常（当前 batch-001 无 kind 不触发；`ReviewedContentGenerator` 已支持该 kind）。

## 2026-08-22 会话：T127F 启动（子 agent 驱动）

- 提交 `453eec5`（能量壳加固+机器物品/创造栏/翻译）与 `05c8e2c`（物品管连接 GameTest + T127F 勘察报告）；本机 `gradle test build` 全绿后提交。
- DSH 升级检查：本机 0.1.1-rc.2 = npm 最新，无需升级。
- T127F 勘察报告：`docs/reports/T127F_RECCE_2026-08-22.zh_CN.md`（旧配方体系符号、规模、6 批建议、风险 R1-R7）。
- T127F 计划：`docs/PLANS/T127F-recipes-plan.md`（6 批 A-F）；批执行状态账本为会话本地 SDD 文件，不入库。
- 批 A（core 值模型扩展）提交 `70100a7`（DONE，审查中）；批 B 简报已备：`task-2-brief.md`。
- 本机构建备注：wrapper 被沙箱拒写用户目录，直连 `C:\Users\huang\.gradle\wrapper\dists\gradle-9.2.1-bin\2t0n5ozlw9xmuyvbp7dnzaxug\gradle-9.2.1\bin\gradle.bat`，或重定向 `GRADLE_USER_HOME` 到工作区 `.tmp`。

## 历史快照：2026-08-21 目标与状态（已被顶部 2026-08-31 重基线取代）

> 以下旧路径、HEAD、工作树和“下一任务”只保留为历史证据，不得作为当前执行入口。

把 GregTech 6 从 Minecraft 1.7.10 以“行为迁移、架构现代化”的方式完整迁移到 Minecraft 1.21.1 + NeoForge + Java 21。

最终目标不是只实现少量代表性机器，而是在 Phase 12 内完成全部 GT6 基础内容：材料、形态、物品、方块、流体、机器、多方块、配方、进度链、能源、运输、覆板、世界生成、美术和中英文文本；之后由 T128 逐项关闭语义清单，并让 T129 的完整出口门禁通过。Phase 13 只处理可选外部模组兼容，不能用来延后 GT6 自有基础内容。

固定基线：

- Minecraft 1.21.1
- NeoForge 21.1 系列（不要在无关任务中升级）
- Java 21
- 固定旧版参考：`GregTech6/gregtech6@3703e40308c8c030763fd6297dea8b210d2a77b1`
- GT6 Modern 项目许可证：`AGPL-3.0-or-later`
- 只读 GT6 上游参考许可证：`LGPL-3.0-or-later`
- 当时本地项目：`E:\src\gt6-modern`（历史会话工作区 `C:\Users\45928\Documents\Codex\2026-08-16\new-chat-2\work\gt6-modern`）
- 当时分支：`main`
- 当时 HEAD：`da2fc44`（`Record full acceptance and WSL Docker validation for T127E`）
- `legacy-reference` 子模块已本地初始化（只读参考），检出 pin `3703e403` 与文档一致
- 当时工作树**未提交**：T127E 机器能量壳加固 + 机器物品注册/翻译/创造栏（26 个改动文件 + 新增 `MachineBlockItem`、`Gt6CreativeTabs`、`MachineBlockAssetsProviderTest`，详见下方 2026-08-21 会话记录）；构建产物（`.vscode/`、`core/bin/`、`neoforge/bin/`、`tools/*/bin/`、`tmp_out_energy/`）不入库

必须首先阅读根目录 `AGENTS.md`。它要求一次只完成一个任务、完整验证、更新文档、提交，然后停止在下一任务之前。

## 历史快照：2026-08-21 Current Progress

### 已完成的基础和纵向切片

此前 Phase 0–11 已建立并验证：

- Java 21/NeoForge 多模块工程以及 `core`/`neoforge` 边界；
- 固定只读 `legacy-reference`；
- 基础材料、形态、配方、蒸汽机、动能粉碎机、KU 能源链；
- 流体、真实物品/流体管路、覆板、多人服务器权威和保存重启；
- GT6 自有铜/铁/金/锡矿块和首批确定性大矿脉；
- 中文文本、机器方向/状态模型、能量状态视觉和自动图形验证；
- T120 旧版候选清单、T128 语义账本基础设施和 T129 失败关闭门禁。

这些纵向切片证明架构和验收方法可行，不代表全部 GT6 内容已迁移。

### Phase 12 已完成部分

按顺序完成并提交：

- `b9f925d` — T127A：完整材料语义目录；
- `33c18da` — T127B：完整形态、物品和方块身份目录；
- `7c99ad0` — T127C：完整基础流体、别名和固定容器目录；
- `4f5159f` — T127D：公共能源、运输和覆板地基。

### 2026-08-21 会话：T127E 完整机器与多方块目录（第一阶段完成）

- 提交 `316b4a6` — `Complete T127E machine and multiblock catalog`（含 `.gitignore` 的 `**/bin/` 清理）。
- 新增 `LegacyMachineCatalogGenerator`：从固定旧版 loader 解析 **1,354 个活跃机器注册变体**，归入 26 个行为族（无 unknown），输出 `machine-catalog.json` + `-summary.json` + core TSV + `resolutions/006-t127e-machines.json`。
- T128 语义账本：`machines` 255/255、`multitile_registrations` 1,354/1,354、`energy_transport` 82/82 全部终态（全局 4,171 终态 / 1,290 部分 / 23,658 未审核）；T127D 的 54 条机器类 PARTIALLY_MIGRATED 移交 T127E。
- core：`MachineFamily`/`MachineCatalog`/`MachineCatalogEntry` + `EnergyMachineState`（守恒/显式溢出损失/暂停/快照）+ `StarterRecipeMaps` 扩至 68 个 recipe map。
- neoforge：`MachineBlock`/`MachineBlockEntity`（能量族壳、native packet 能力、schema-1 NBT）、每族 BlockEntityType、`MachineBlockAssetsProvider` 生成 1,354 机器 block 的 blockstate/model（loot 由 self-drop）。
- 验证：`check`/全模块 `test`/`build` 通过；两次 `runData`（13,661 文件，第二次 zero writes）；T127D digest 因 54 条移交变化（`7e7b6fb7`）。
- 完整自动验收（WSL Docker 容器）通过：`qa/run-acceptance.sh` 全绿（build/datagen/专服世界场景 Phase5-9+保存重启/xvfb 客户端）；Core 151、NeoForge 167 测试；JAR SHA-256 `7febe4d769db7be01925517fc7c56bc9ff1bda659c1e25b9d884ed9778210250`。
- 重要：远端构建器 `192.168.88.9` 不可达（用户确认"那是别处的"）；改用本机 WSL Docker（`eclipse-temurin:21-jdk` 容器 `gt6-acceptance`）执行验收。容器内验收跑 `/acceptance-ws` 副本（避开 Windows 挂载的 build 目录删除锁问题），Gradle 缓存 `GRADLE_USER_HOME=/root/.gradle-fresh`，`acceptance-ws` 的 JSON/TSV 需先 `sed -i 's/\r$//'` 归一化行尾（Windows CRLF vs Linux LF）。
- 未做：完整 GUI（T127F/H）、multiblock 形成校验、basic_processing 全族物品/流体能力接入。

### 2026-08-21 会话（后续）：机器能量壳加固（未提交）

在 T127E 验收提交（`da2fc44`）之后的工作树加固，**尚未提交**：

- `EnergyMachineState`：发射时损耗从缓冲扣除；缓冲不足以覆盖发射+损耗时按比例缩减（`emit + loss == stored`，无赤字）；生产溢出跨 tick 累加（此前为覆盖）；`receivePacket` 对 size×amount 溢出安全拒绝；新增 `returnUndelivered`（probe/commit 竞态下退回未送达单位，上限为容量，超出部分记为显式 `overflowDiscarded`）。
- `MachineBlockEntity`：每 tick 先 probe（simulate 探测相邻 `NATIVE_PACKET_ENERGY` 需求）→ 核心 tick → 按序提交整包 → 未送达退回；`probeDemand`/`emitToReceivers` 提为包级静态方法以便测试；存档 schema 版本不匹配改为「警告 + 跳过」，不再让区块加载失败。
- `MachineCatalog.loadDefault()` 单例缓存（双重检查锁）；`MachineBlock` CODEC 构造器语义文档化；`MachineBlockAssetsProvider.blockstateJson` 提为包内静态以支持回归测试。
- 测试：`EnergyMachineStateTest` 15、`MachineCatalogTest` 4、`MachineBlockEntityTest` 10（含 unsupported-schema 跳过、probe→commit 一致、真实持久化内容断言——原 HEAT 包对 RU 发射壳被拒导致断言空转，已改为按壳自身 `energyType()` 发包）、新增 `MachineBlockAssetsProviderTest`（blockstate object-map 格式回归，对应 `d9c9eee` 修复）。
- 文档：`docs/DECISIONS.md` 新增 D076；`docs/topics/ENERGY_MODEL.md` 新增「T127E energy-family machine shells」章节；`docs/topics/ARCHITECTURE.md` 第 8 节补充；T127E 报告追加第 5 节。
- 验证：本机 `./gradlew test`（Core 162 / NeoForge 175，零失败零错误）与 `./gradlew build`（六个确定性 verify 门禁全过）均通过。
- 未做：提交（需 `-c user.name=Codex -c user.email=codex@local.invalid`）；完整验收 `qa/run-acceptance.sh` 未重跑，建议与 T127F 一并覆盖。

同一未提交批次后续补充（机器物品与翻译）：

- `MachineBlockItem`：为 1,354 个机器方块注册 BlockItem（名称 = 26 族翻译键 + legacyId，占位粒度，T127H 完善）；`Gt6CreativeTabs`：单「main」标签页聚合全部 ~2,800 物品（后续按族拆分）；`Gt6ItemStateAudit` 将机器物品声明为 `STATELESS_MACHINE_BLOCK`。
- `StarterTranslations` 新增 26 族中英文机器名称 + `itemGroup.gt6modern`（en_us/zh_cn 各 +27 键，5078→5105）；同步重生成 `migration/generated/` 的 localization QA 三个生成物（`community-translation-reconciliation.json`、`localization-qa.json`、`reviewed-content-manifest.json`），`verifyReviewedContent` 重跑通过。
- 已知限制（已在 `docs/topics/ENERGY_MODEL.md` 记录）：壳的 inbound capability 写入 `PacketEnergyBuffer`，而发射状态机跟踪独立的 `EnergyMachineState` 缓冲；两账本尚未桥接——转换器/电池/充电器类机器接收的能量不会进入发射状态机，receive-to-convert 属 T127F 接线。

### 2026-08-20 会话：许可证整理 + 子模块初始化

- `1fa7c98` — 删除捆绑的第三方许可证文本（`LICENSE.GPL-3.0`、`LICENSE.LESSER`、`LICENSES/CC0-1.0.txt`、`LICENSES/CC-BY-NC-4.0.txt`），根目录只剩 `LICENSE`（AGPL-3.0）；同步更新 README、THIRD_PARTY_NOTICES、D074、T002、PARITY_MATRIX 共 5 处引用。
- 本地执行 `git submodule update --init --recursive` 初始化 `legacy-reference`（只读参考），确认检出 `3703e40308c8c030763fd6297dea8b210d2a77b1`（Fixed #159），旧版 `src/` 源码树可直接在本机 `rg` 查证。

T127D 当前成果：

- EU、RU、KU、HU 四个互不折叠的原生能源家族；
- 1,096 个运输定义和真实 Block/BlockItem/BlockEntity 注册；
- 52 个 RU 转轴、480 条 EU 裸线、150 条 EU 线缆、126 种物品管、280 种流体管、6 条红石线、1 条激光线、1 条物流线；
- 83 个覆板/侧挂件定义，77 个有物品入口，覆盖全部 51 个具体旧版 Cover 类；
- 280/280 种流体管都有正数耐温上限；
- 1,096 个运输物品模型位于正确的 `models/item/transport/...` 路径；
- 完整报告：`docs/reports/T127D_ENERGY_TRANSPORT_COVERS_REPORT_2026-08-18.zh_CN.md`。

### 当前诚实账本

`migration/generated/semantic-coverage-summary.json` 当前记录：

- 总候选：29,119；
- 终态：2,520；
- 部分迁移：1,344；
- 未审核：25,255；
- 待关闭：26,599；
- `complete: false`；
- 聚合摘要：`aebf1e782e38eb7c648872e8a0e577eabb3c2b60f2a3ba13f051980893c8cae0`。

重要：8.65% 是候选账本覆盖率，不是可直接解释为游戏完成度的百分比。

### 最后一次完整验证

最后完整验收于 2026-08-18 通过：

- `./gradlew test build`；
- Core 143 个测试；
- NeoForge 164 个测试；
- 两次确定性 Datagen；
- `bash qa/run-acceptance.sh`；
- 真实专用服务器首次启动、RCON 场景、保存重启；
- 蒸汽、KU、物品管、流体管、覆板和过滤器世界场景；
- 55 秒 Xvfb 无界面客户端资源加载；
- 测试 JAR SHA-256：`21fcae3f42dc527248d2ea27212db474b11dd9ad66f3c1bba0a1def1d39a47d4`。

2026-08-20 的许可证整理只改动文档并删除文本文件，未重跑完整验收；下一次完整验收（T127E）一并覆盖。

## What Worked

### 工作方式

1. 每个任务先读 `AGENTS.md`、`docs/PORTING_PLAN.md` 的当前任务，以及相关的架构、决策、映射、相等性和本地化文档。
2. 用 `rg` 搜索固定旧版源码，先确认旧符号和行为，再实现；不要凭记忆猜测。
3. 把无 Minecraft 类型的行为放在 `core`，把注册、NBT、能力、BlockEntity、菜单、网络和资源生成放在 `neoforge`。
4. 先生成确定性目录和审核分辨批次，再让运行时加载目录；不要直接把 T120 原始候选变成注册。
5. 每个机器/网络批次都加入无复制/无意外丢失、保存重载、区块生命周期和服务器权威测试。
6. 完整执行单元测试、构建、Datagen、专服和客户端验收，然后更新 `DECISIONS.md`、`LEGACY_MAPPING.md`、`PARITY_MATRIX.md` 及任务报告。

### 许可证整理（2026-08-20）

1. 项目自有代码确认全部 `AGPL-3.0-or-later`：根 `LICENSE` 为 AGPLv3 全文，`gradle.properties` 的 `mod_license` 注入 `neoforge.mods.toml`，409/409 Java 文件 SPDX 头一致。
2. 第三方许可证文本全部指向只读子模块自带文件（`legacy-reference/LICENSE`、`LICENSE.assets`、`COPYING.assets`、`LICENSE.logos`、`COPYING.logos`），根目录不再捆绑任何副本。
3. 删除文本的同时逐处同步文档引用（README、THIRD_PARTY_NOTICES、DECISIONS D074、PORTING_PLAN T002、PARITY_MATRIX），grep 确认零残留。

### 远端编译环境

本机不适合承担完整 Java/NeoForge 构建，继续使用远端 Ubuntu Docker 构建器：

2026-08-21 实测：本机可完成单元级验证——`./gradlew test` 与 `./gradlew build`（`--no-daemon`，命中配置缓存，约 1 分钟）本地通过；JDK 21 工具链在 `C:\Program Files\BellSoft\LibericaJDK-21`（Gradle toolchain 自动发现）。完整验收（两次确定性 Datagen、真实专服、Xvfb 客户端）仍需 WSL Docker 容器 `gt6-acceptance`。

- 主机：`192.168.88.9`
- SSH 用户：`danyi`
- 远端项目：`/home/danyi/gt6-modern`
- 构建器目录：`/home/danyi/gt6-modern-builder`
- 容器：`gt6-modern-builder`
- Gradle 缓存卷：`gt6-modern-gradle-cache`
- 最后确认限制：16 CPU、32 GiB
- 最后确认重启策略：`unless-stopped`
- 不暴露构建端口

密码不写入本文、仓库、脚本或提交。需要登录时由用户在新会话中另行授权。若使用临时 SSH 公钥，结束后必须同时删除本地私钥和远端 `authorized_keys` 条目。

同步本地改动到 `/home/danyi/gt6-modern` 后，可在容器内运行：

```bash
sudo docker exec gt6-modern-builder ./gradlew test build --console=plain
sudo docker exec gt6-modern-builder bash qa/run-acceptance.sh
```

构建前不要对远端目录执行 `git reset --hard` 或清理命令；先只读检查，避免覆盖未同步改动。

### 自动验收

- `qa/run-acceptance.sh` 使用 `neoforge/build/acceptance` 隔离目录，不读写日常测试世界。
- 用户的正式测试端口是 25575；自动验收不要占用 25565 或 25575。
- `qa/run-visual-qa.sh` 用于图形截图和像素/状态断言。
- Datagen 应连续运行两次并比较聚合哈希；完成后必须确认跟踪资源没有陈旧文件。

## What Didn't Work

- 不要把“目录已完整”说成“所有具体行为已完整”。T127B 的许多物品/方块仍是 `PARTIALLY_MIGRATED`；T127D 的通用运输运行时是限制和事务预留层，只有青铜流体管和黄铜物品管已有端到端物理路由基准。全部机器端点必须在 T127E 逐个接入并测试。
- 不要再使用旧的节点数或 `65/76` 算法宣告项目接近完成。只有 T128/T129 语义门禁可以宣告 Phase 12 完成。
- 不要一次 Gradle 调用同时请求 `generateEnergyTransportCoverCatalog` 和对应 `verify...`，任务图没有强制生成先于验证，可能先执行验证而报告陈旧文件。生成和验证使用两个独立调用。
- 不要依赖 `Set.copyOf` 的迭代顺序生成 JSON。跨 JVM 可能产生不同字段数组顺序；序列化前显式排序。
- NeoForge 模型生成器遇到含 `/` 的注册路径时不会自动补 `item/`。运输物品模型必须显式使用 `item/transport/...`，客户端实际读取路径必须进入测试。
- 新增大量翻译后，`verifyReviewedContent` 可能提示 `community-translation-reconciliation.json` 陈旧。先运行 `:migration-tools:generateReviewedContent`，同步全部生成输出，再单独验证。
- 不要仅凭单元测试宣告客户端资源正确。T127D 的错误物品模型路径只有 55 秒真实客户端加载发现。
- 不要把原版/旧版高度统一平移到负 Y。世界生成在 T127G 必须按每种矿脉重新划分浅层、深层和跨层特征。
- 不要禁用原版熔炉或改原版普通掉落来强迫 GT6 加工链。已决定用机器效率、副产物、批处理和能耗优势吸引玩家。
- 不要开始 Phase 13 或增加硬依赖式 JEI/EMI/Jade/FE 兼容，直到 T129 通过。
- 本仓库没有配置 git 身份（`user.name`/`user.email` 均为空），直接 `git commit` 报 `Author identity unknown`。提交需带 `-c user.name=Codex -c user.email=codex@local.invalid`（沿用历史提交身份）。
- CC BY-NC 文本已随整理删除。将来若导入 GT6 logo 或衍生资产，必须先恢复该文本并走 `docs/topics/ASSET_PROVENANCE.md` 导入政策第 6 条（需项目所有者决策）。
- 机器壳测试的包类型必须取自被测壳自身（`nativeEnergyHandler(null).energyType()`）。向 RU 发射壳发 HEAT 包会被整包拒绝，持久化断言会「通过但不测任何内容」。
- 单元测试调用包级辅助方法（如 `registries()`）时记得带括号；裸标识符 `registries` 是编译错误，别把「改完代码」当「验证过」——每次改动后实际运行 `./gradlew test`。

## 历史快照：2026-08-21 Next Steps（不得作为当前任务入口）

### 第一步：提交当前未提交的机器能量壳加固

- 审阅 `git diff` 后按仓库身份提交，例如：`git -c user.name=Codex -c user.email=codex@local.invalid commit -m "Harden machine energy shells; register machine items, creative tab and translations"`。
- 提交前确认 `:migration-tools:generateReviewedContent` 已同步（本次翻译键 5078→5105 已重生成 3 个生成物并重跑 `check` 通过）；提交后如需完整验收，在本机 `./gradlew test build` 之上再跑 WSL Docker 的 `qa/run-acceptance.sh`。

### 当时的唯一任务：T127F — Complete recipes and progression（历史）

目标是迁移全部 GT6 自有机器、发电机、储能设备和多方块结构，不接受只做少量代表性机器后宣告完成。

建议执行顺序：

1. 再次确认 `git status --short` 和 HEAD `1fa7c98`；阅读 `AGENTS.md`、T127E 计划、D073 及当前映射/相等性文档。`legacy-reference` 已本地初始化，可直接 `rg` 查证旧版符号。
2. 从 T120 清单和固定旧版源码建立完整机器/多方块审计，至少覆盖当前 `machines` 类别 255 条、`multitile_registrations` 的相关未关闭项，以及 T127D 留给 T127E 的 54 条能源/运输部分迁移项。
3. 按真实行为族分组机器：库存、流体槽、能源输入输出、加工状态、发电/转换、存储、单方块和多方块。每一来源项必须有明确现代目标或有证据的终态决策。
4. 先设计确定性机器目录和审核分辨批次，再注册运行时。机器身份、能力和参数放入目录；不要生成一套复制粘贴类层次。
5. `core` 实现机器状态机、能量/流体/物品守恒、配方消费者边界和多方块验证；`neoforge` 实现 Block/Item/BlockEntity、能力、菜单/屏幕、网络、NBT、区块和服务器权威。
6. 把 T127D 的 EU/RU/KU/HU、运输和覆板端点接入每个真实机器族。通用运输预留不等于完成，必须加入世界级生产者/消费者传输测试。
7. 每个机器族至少验证：错误输入不吞物、输出阻塞不丢失、能量不足暂停、保存/重载不重复、区块卸载/重载、多人快速交互、未来 schema 失败关闭。
8. 只在出现真实消费者后抽取共享 GUI/状态抽象；不要预先搭建无消费者的“大而全”框架。
9. T127F 才负责完整配方和进度图，但 T127E 必须提供所有机器所需的真实配方消费接口和最小可验证数据，不得用空壳机器冒充完成。
10. 重新生成机器分辨批次和语义账本，确保机器相关 `UNREVIEWED`/`PARTIALLY_MIGRATED` 按实际证据推进，绝不能只改数字。
11. 连续执行两次 Datagen、`./gradlew test`、`./gradlew build`、专服保存重启、适用的世界场景和图形客户端验证。
12. 更新决策、旧版映射、相等性矩阵、本地化及 T127E 中文报告；创建单独提交，然后按 `AGENTS.md` 停在 T127F 之前。

### T127E 之后仍必须完成

- T127F：全部基础合成、机器配方和完整生存进度链；
- T127G：其余大矿脉、小矿、基岩矿、流体泉、岩层、岩石、植物、树木、战利品等世界内容；
- T127H：完整非 Logo 美术、模型、动画、声音、来源记录和中英文文本；
- T128：29,119 条语义清单逐项终态关闭；
- T129：零 `UNREVIEWED`、零 `PARTIALLY_MIGRATED` 的完整 Phase 12 出口验收。

完成 T129 前，不能宣告“全部迁移完成”。

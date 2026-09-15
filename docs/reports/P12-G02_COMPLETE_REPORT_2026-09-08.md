# P12-G02 交付报告

### Task

P12-G02 — 完整 Overworld 矿脉勘探、宿主和开采包。

状态：**DELIVERABLE**，不是 `COMPLETE_ON_MAIN`。分支
`agent/codex/ten-g02`，开发基线 `1243eebd`；本报告生成时未提交、未推送、未合并。
控制者负责最终窄复核和 PR。所有构建、游戏测试和自然生成均由独立验证者在
`192.168.88.9` 既有 Docker builder 的 `/batch/g02` 执行；没有本机 Gradle。

### Changed

- 保留并核对现有 31 条大矿脉、99 条小矿定义；小矿由 38 条固定注册和完整
  61 个 GEN_GEMS 材料组成。简报的 96 和部分旧注释已过时，未为凑数新增条目。
- `StarterOreBlockFamilies`、普通块/物品注册及全部生成消费者接入 87 种大矿脉
  角色材料的 174 个 gravel/sand 普通载体；普通矿注册由 928 增至 1102。
  stone/deepslate 和既有 small 四宿主身份不变。
- `OreVeinIndicatorPlanner` 和真实大矿脉 feature 接通指示石；恢复全部 31 条
  源注册的 indicator 开关，接受自然岩石/矿石接触。材料标记复用既有
  `StoneLayerIndicatorRockBlock/Entity`，普通回退复用 `SurfaceRockBlock`。
- `CustomWorldgenReloadListener`、原子 `CustomWorldgenRuntime` 以及大、小矿目录
  消费者接通服务端数据包 `data/gt6modern/worldgen/custom_slots.tsv`。
- 增加完整载体、实际玩家开采、真实配置消费、正常地形自然标记保存采收测试；
  数量断言改为完整身份/标签/翻译集合核对，未删除验收门。
- 正式 datagen 返回 787 个资源差异；必要派生链另外返回 4 个文件：视觉族清单、
  社区翻译对账、localization-qa、reviewed-content-manifest。未更改全局 semantic ledger。

### Legacy references

固定提交：`3703e40308c8c030763fd6297dea8b210d2a77b1`。

- `src/main/java/gregtech/loaders/a/Loader_Worldgen.java`，大矿脉注册 L886–916；
  小矿固定注册 L800–835、L848、L875 和 GEN_GEMS 循环 L878。
- `src/main/java/gregapi/worldgen/WorldgenOresLarge.java`，构造配置与 `generate`
  L94–109 指示石、L112 起矿石放置。
- `src/main/java/gregapi/util/UT.java`，`Code.select` L1468–1476：首参数是回退，
  不是第五个等概率材料角色。
- `src/main/java/gregtech/loaders/a/Loader_Ores.java`，普通 gravel/sand L65–66、
  small 对应项 L73–74；`gregapi/util/WD.java` 的 `setOre/setSmallOre` 宿主路径。

上述为观察行为后的独立实现；没有复制整套旧类或导入新资产。

### Behavior preserved

每次 1–3 个区块内位置尝试；按 baseY+25 向 baseY-10 扫描，液体/阻挡终止，
有效不透明接触与上方可替换条件控制放置。1/3 普通石，另外 2/3 从 top、bottom、
between、spread 四角色选择，缺失角色回退普通石。保留现有矿脉选择/矿石随机流、
沉积宿主重力/铲具/强度、既有版本化材料载荷与初始化失败回滚。

配置先整体校验再发布；资源删除清空自定义项，错误/超限/读取失败保留旧快照。
既有区块不被重生成。D055 四种 starter 替代材料及 D092 掉落/高度规则不变。

### Intentional differences

D138 记录已批准差异：指示石采用矿脉身份与区块派生的独立稳定随机流，不承诺
旧全局调用序；扫描裁剪到现代有符号构建高度。运行自定义项限定为标准高度内、
biome-agnostic Overworld 且具有实际四宿主载体；其它维度、biome 范围和 G03
bedrock 执行明确拒绝，不把无法执行的配置当成有效。未新增存档迁移或改变旧落物。

### Validation

以下时间均为 2026-09-08 UTC。原始证据位于项目根
`.tmp/ten-tasks-20260908/`，主控和实现者均已核对结果。

| 验证 | 结果 |
|---|---|
| Carrier 行为 RED → GREEN | 首 RED 缺少 `gravel_apatite_ore`；最终注册/物品/全集 11 项通过 |
| Marker 行为 RED → GREEN | 真实 feature 已生成矿石但无标记；独立 full-chunk fixture 最终 1 required 通过 |
| Shipped flag/contact | 实际 apatite 标记开关、圆石和铜矿接触先失败；最终 planner 4 + shipped 3、payload/contact 2 项通过 |
| 自定义配置 | 真实 Y=200 planner 首 RED；最终 6 项通过，含资源缺失/超限/I/O 失败对两类目录的原子效果；真实默认 feature 1 required 通过 |
| 完整四宿主开采 | 每个实际目录材料使用 `ServerPlayerGameMode.destroyBlock`，正确工具下精确 1 个对应载体；1 required 通过 |
| `:neoforge:runData` 两次 | 24s/28s，21648 个总产物，第二次 written=0；787 个实际变化资源 |
| 正式派生链 | `node qa/derive-visual-families.js` 后 `--check` fresh：9 族/3882 块/0 跳过；`generateReviewedContent` 两次同摘要 `05b122a02d3255b8b353a527c81c80788e7a5eab6cd311833f1f2fb666db385e`，verify 通过 |
| 最终 `test build` | BUILD SUCCESSFUL，32s；XML 合计 1446，失败/错误/跳过均 0 |
| 独立源码/资源审查 | 冻结整包 0 Critical / 0 Important；787 JSON、174 载体资源链和自然测试均已读审；后期 3 测试/4 派生文件与报告由 root 窄复核 |

完整构建的缓存口径：最终 core 615 为 UP-TO-DATE，首轮完整构建中已 fresh GREEN；
NeoForge 602 最终 fresh；migration 226 最终 FROM-CACHE，首轮已 fresh GREEN；
localization 3 最终 UP-TO-DATE、首轮 FROM-CACHE。受 4 份永久文档影响的
`HintsBaseDisplayAuditTest` 在最终完整构建前强制 fresh，通过且未重复计入 1446。
证据：`g02-full-test-build-final.log`、`g02-full-final-evidence.tar.gz`。
本最终报告及审计通过后的候选状态文字更新晚于上述运行；没有生产或测试逻辑
变化，最终文本由 root 窄复核，不声称新报告本身参加了此前 1446 项运行。

首轮完整构建**不是通过**：3 处旧数量断言和视觉族清单 freshness 失败，另有
reviewed 翻译对账过时。对应测试改为精确标签成员、完整注册/声明 ID 且无重复、
材料状态归属集合及双语言键/全部矿石名称；4 个派生文件由正式生成器更新，
仅 8 行增加/8 行删除，没有手写生成 JSON。

正常地形自然生命周期：用普通 `runAcceptanceServer` 加
`neoforge.enableGameTest=true`，不使用固定平坦地形的 GameTestServer。
干净 r2 世界，seed `602214076000`，chunk 窗口 64..76；自然产生的煤标记
`(1024,31,1067)`、金标记 `(1047,-14,1100)` 与默认大矿脉坐标/材料关联。
没有 setBlock、手动 feature 或 new BE 制造来源。14:29:07 明确 PASS 日志确认
保存后真实 `!hasChunkAt` 卸载、不同 BE 实例重载且同材料、重复右键/破坏仍各
只返 1 个对应 `rock_gt`。首轮因默认成功报告不可观测不计 PASS；仅加测试成功
日志后在另一干净世界重跑。14:29:08 正常 stop，14:29:09 全维度保存，runner
exit 0。证据：`g02-normal-lifecycle-server-r2.log` 与 RCON 日志；r2 世界保留在
远端 `neoforge/build/g02-natural-lifecycle-20260908-r2/server/world`。
这是实际区块卸载重载，不是操作系统重启声明，也不是自然采到全部目录材料。

最后的 `qa/run-worldgen-audit.sh` 既有不变量两跑于 14:42:11 PASS：同 seed，
Overworld `gt6_replacement` 默认目录，两个独立干净世界各 169 区块。两摘要均为
`f48be079b8d274c052ae2c44ff347ad9f2dc38110090f8f3b74346ed64c5ae03`，
逐 block/Y/biome 桶和总量差均 0；原版被跟踪目标矿 0，审计 GT6 矿石 326438。
生成+扫描 26.573s/26.923s，单区块最大 1.870s/1.964s，均在原门限内。
旧 surface-rock 统计两次均为 85，**不包含通用材料标记 BE 载荷**；后者由上面的
独立自然生命周期和 core 测试证明，不能混算。原始 JSON、两份 server log、CSV
和 surface 观察保留在 `g02-final-audit/report/`；专服均正常停止，无残留进程，
世界保留远端。没有声称实际图形客户端/Amulet 验收。

#### PR #199 迁移记录收口

发布后的窄检查发现 `mc-custom-slot-templates` 仍保留“运行时未实现”的旧裁定。
本次仅更新该源裁定、四项既有测试和正式生成物：总条目仍为 221，已迁移 81，
待机器实现 1；树产品仍保持本分支未实现，不提前计入独立 G06 的成果。
四个旧数值断言先实际失败，正式生成两次内容一致，随后 8 项相关测试通过。
最终 `test build` 成功（46 秒），1,446 项零失败、零错误、零跳过；本轮 migration
226 项重新执行，其余沿原候选已验证结果复用，所有源校验重新执行通过。
没有修改玩法或全局语义账本，也没有重复运行未变化的自然世界测试。
五个源/测试文件的独立窄审查未发现 Critical / Important 问题。

### Documentation updated

更新 `LEGACY_MAPPING.md`、D138、`PARITY_MATRIX.md` 和
`docs/topics/CUSTOM_WORLDGEN.md`；本报告记录 DELIVERABLE 候选，不覆盖主分支
完成状态。计划与完整逐阶段证据另见临时 `g02-implementation-plan.md`、
`g02-report.md`、`g02-runtime-validation-report.md`。

### Risks / TODO

无剩余已知 G02 行为缺陷。发布仍需 root 对后期测试、4 个派生文件及最终报告
窄复核，再按授权提交/PR；不自动合并。与并行 G04 集成时，同一 ore tag 若加入
独立岩层矿载体，精确标签测试应合并其权威目录而非放宽检查；不由本包抢写 G04。

WORKFLOW 自评（披露，不替代独立审查）：

1. 合规：源全集、四宿主/消费者、RED 后生产、真实矿采收、配置原子性、自然保存
   生命周期、双 datagen、完整构建、同种子两次窗口审计和独立读审均有明确证据。
   无本机重构建、无跨包写入、无提前提交/合并。
2. 偏离与原因：最初方案误以为需扩展 SurfaceRock 载荷，调查发现既有通用 BE 后
   经 root 批准复用；首次 normal 测试缺成功记录而重跑，未把无错误当成功。
3. 风险点：自然样本不是所有材料的自然发现；旧 surface 统计不覆盖通用材料标记；
   G04 共享标签最终集成需保持精确身份集合。这些边界已披露。
4. 改进建议：简报直接列出现有通用材料标记与当前 99 小矿目录；正常地形测试从
   首轮启用显式成功记录，避免把固定平坦 GameTestServer 当自然世界。

### Next task

控制者完成当前 G02 候选的最终窄复核与 PR 交付；本实现者不开始下一功能包，
不自行提交、推送或合并。

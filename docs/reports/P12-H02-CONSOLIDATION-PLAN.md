# P12-H02 视觉族资产整合计划

- 任务：T-H02-1（P12-H02-ASSET-VISUAL-FAMILIES，认领分支 `agent/agents-steam/p12-h02-visual-consolidation` @ main `edf03c432`）
- 性质：只读盘点 + 整合计划；不改资产与生产代码。
- 旧版基线：`legacy-reference@3703e403`；资产默认许可 CC0 1.0（logo 为 CC BY-NC 4.0，禁止导入）。
- 日期：2026-09-09；修订 r2（2026-09-09，t19：按 t16 复审 findings R1–R3 更正 PR 合并状态、manifest 总数与 #56 基线）

## 1. 资产 PR 盘点（t20 复审更正：#134–#153 全部已合并）

**更正（R1, blocker）**：初版误按 CLAIMS 行内陈旧状态把 #134–#153 记为 OPEN/关闭未合并。已逐头验证：20 个 PR 头提交（#134 `df7ba1ed` … #153 `b603da1a`）经 `git merge-base --is-ancestor` 全部为 `origin/main` 祖先（2026-08-31 合并）。**当前不存在 OPEN 资产 PR**；H02 的整合对象是「对已合并 resolution047/batch6 内容做族级吸收与复核」，不是合并开放 PR。

### 1.1 已合并裁定批次（resolution047 / batch7，PR #144–#153）

| PR 批次 | 内容 | 状态 | H02 处置 |
|---|---|---|---|
| #144–#153（batch7，T128-ASSET-FLUID-RENDER-A…J，10 片，各 65 keys/33 targets） | shared sprite/tint **裁定**切片（resolution047，共 650 key/330 targets），只裁 `MODERN_REPLACEMENT`，不声称逐纹理或最终视觉验收 | 已合并（2026-08-31），头均为 main 祖先 | B1 改为对已合并裁定内容做**族级吸收与复核**：把 10 片裁定映射到 liquid-fallback 族逐纹理映射表，复核族覆盖完整性；发现缺口按整批（非微片）补裁定重生成 |

### 1.2 已合并资产闭合审计批次（batch6，PR #134–#143）

| PR 批次 | 内容 | 状态 | H02 处置 |
|---|---|---|---|
| #134–#143（batch6，T128-ASSET-*，10 片） | byte-identical 资产闭合审计：ore masks（#134）、steam engine（#135）、glowtus（#136）、crushedTiny（#137）、colored clay（#138）、processed form（#139）、cover blocks（#140）、material base（#141）、cover items（#142）、machine crusher（#143）；独立审查均 0C/0I/0M | 已合并（2026-08-31），头均为 main 祖先 | 各片结论已进 main；族批次（B2–B6）直接引用其审计结论做**族级复核**（main 现状 diff 验证仍成立），不再重复逐片交付 |

### 1.3 基线管线与规则来源

- **PR #56（merged d908c914）/ T127H-VISUAL→P12-H06**：`qa/derive-visual-families.js` 从 datagen blockstates 确定性推导视觉族 + manifest（`docs/reports/screenshots/visual-families-manifest.json`，双跑字节一致，`--check` 锁）+ `qa/run-visual-qa.sh` 截图产线。这是 H02 的族分类权威与 H06 的验收通道。
- **T110/T111/T127 batch 001（已在 main）**：`METALLIC/COPPER/SHINY` 三模板 × 材料形态的 base/overlay + 颜色映射生成规则；`StarterMaterialTextureCatalog` 是材料纹理族生成规则的代码落点。
- `docs/topics/ASSET_PROVENANCE.md`：每次资产进入资源目录的必填 provenance 记录。

## 2. 视觉族现状（manifest 实测 @ edf03c432）

`qa/derive-visual-families.js` 当前推导 **9 族 / 3,708 方块成员**，全部 `pending-real-client`（更正 R2：初版误写 4,708，实测逐族求和 2703+947+27+13+9+2+2+4+1 = 3,708。更正 R3：PR #56 基线为 9 族/3,433 成员；CLAIMS 行内"8 族/795"是 T127H-VISUAL 初建期的旧分母，不能作 #56 基线引用。H02 批次验收前须先重跑 `node qa/derive-visual-families.js --check` 刷新基线并让 reviewer 确认族划分不漂移）：

| 族 | members | 对应 H02 整合面 |
|---|---|---|
| plain-cube | 2703 | 材料宿主方块（ore/stone host、colored clay 等） |
| custom-element-cutout | 947 | 材料物品图标（item material base/overlay 生成规则） |
| cross-plant | 27 | bedrock indicator 花（17 张已导入） |
| rotated-multi-variant | 13 | ore 变体/旋转宿主 |
| liquid-fallback | 9 | 世界流体共享 sprite/tint（#144–#153 对象） |
| machine-oriented | 2 | crusher、bronze steam engine（+未来 E03 机器族贴图） |
| multipart-connection | 2 | 管道/cover 多部件 |
| single-variant | 4 | 特殊单方块（glowtus 等归属见成员表） |
| top-bottom-side | 1 | 个别方块 |

物品纹理现状：`item/material/{metallic,copper,shiny}` 68 PNG 已在 main（T110/T127F/T127G/P12-F02 增量）；方块纹理：ore masks 3、clay 4、glowtus 16、indicator 花 17、machine crusher 24+2 anim、steam engine 16、cover 族 33、fluid 2。全部 provenance 已记录。

## 3. 整合批次设计（每批 = 一个视觉族 = 一个 Ready PR）

按「同族同规则、一批一 PR、账本一次重生成」组织，禁止再按几十 key 分片：

| 批次 | 视觉族/对象 | 来源 PR | 交付物 | 顺序理由 |
|---|---|---|---|---|
| **B0 族基线刷新** | 全部 | #56 管线 | 重跑 derive 脚本提交新 manifest 基线（9 族/新成员数），reviewer 确认族划分 | 后续所有批次的验收分母 |
| **B1 流体共享 sprite/tint 族**（liquid-fallback + block/fluid） | 9 世界流体 + 共享贴图规则 | #144–#153（已合并） | 对已合并 resolution047 十片裁定做族级吸收与复核：liquid-fallback 族逐纹理映射表 + 族覆盖完整性复核；缺口按整批（非微片）补裁定重生成，provenance 若引入新 PNG 同步登记 | 已合并内容零合并风险，先做族级复核可立即暴露真缺口 |
| **B2 材料物品图标族**（custom-element-cutout，item 侧） | metallic/copper/shiny base+overlay 生成规则覆盖剩余形态 | #141/#139/#137 吸收 | `StarterMaterialTextureCatalog` 规则扩展 + 缺口 PNG 按既有 SHA-256 对流程导入 + provenance 行 | 规则已在 main，增量可控 |
| **B3 材料方块宿主族**（plain-cube + rotated-multi-variant，block 侧） | ore masks、colored clay、stone host | #134/#138 吸收 | 同上；host-aware 染色规则与 worldgen 目录对齐 | 依赖 B2 的模板规则 |
| **B4 机器呈现族**（machine-oriented） | crusher、bronze steam engine 既有；为 E03 已交付 247 行 basic machines 评估 `basicmachines/*` 贴图导入清单（只列清单，导入随 E10 GUI 门） | #135/#143 吸收 | 既有资产 provenance 复核 + E03 机器贴图导入清单（不实现） | 依赖 E03 语义面（已收官） |
| **B5 世界装饰/植物族**（cross-plant + single-variant） | glowtus、indicator 花、剩余单方块 | #136 吸收 | 缺口收口 + provenance | 独立，可与 B3 并行 |
| **B6 多部件/cover 族**（multipart-connection） | cover base/state 贴图、管道 | #140/#142 吸收 | cover 族 provenance 复核 + 缺口清单 | 依赖 cover 行为线（D047 已合并） |

非资产 PR（#154/#155 政策类、#161/#195–#199 运行时类）不并入 H02 批次，仅在其 resolutions 批次号规划中登记避让。

## 4. 每批验收门（统一契约）

1. **族内完整性**：批次覆盖 `derive-visual-families.js` 该族当前全部成员或明确记录缺口与所属后续包；不允许族外顺手改。
2. **provenance 同步**：任何新 PNG 进入资源目录的同一变更内登记 `ASSET_PROVENANCE.md`（路径/来源/revision/许可/SHA 对）；仅非 logo CC0。
3. **字节锁**：逐文件 source/destination SHA-256 对与既有 T110/T111 流程一致；`--check` 类测试锁定。
4. **账本纪律**：每批一次整批 resolution/账本重生成，双跑 SHA 一致；批号避让 §1.1 注明的在途非资产 PR（#161/#195–#199）。
5. **生成零漂移**：`runData` 第二跑 `written: 0`；manifest `--check` 字节一致。
6. **构建门**：focused 资源测试 + 完整 `./gradlew test build` 绿。
7. **H06 衔接**：批次合并后，该族在 manifest 中仍是 `pending-real-client`，但 `qa/run-visual-qa.sh` 产线的族代表截图变为可在 Linux 主机一次性补拍；H02 全部批次合并后 H06 的剩余工作收敛为「9 张族代表 PNG + 资源重载/缺纹理证据」，不再有资产缺口阻塞。

## 5. 风险与边界

- manifest 族面从 PR #56 基线（9 族/3,433）涨到当前 9 族/3,708：B0 必须先与 reviewer 对齐族划分与分母，否则后续批次验收不可判。
- batch6/resolution047 内容虽已合并，但距多个合并周期，族级复核以「main 现状 diff」为准，不依赖 CLAIMS 行内陈旧状态文案（初版盘点即因信了陈旧文案而误判 PR 状态，见 §1 更正）。
- H02 补裁定重生成与 F/G 域在途 PR（#161/#195–#199）共享账本批次空间，需避让（见 §4.4）。
- 本计划只读盘点，未动任何资产/账本/生成器。

## 6. 附带勘误（reviewer Nit，已随本分支 r1 提交落实）

`docs/reports/P12-E03-SLICE-DESIGN.md` §1.4 示例「点火类（如 Smelter）」不准确：已核实 pinned legacy `Loader_MultiTileEntities.java`——`NBT_NEEDS_IGNITION, T` 仅出现在 Burner Mixer（L1595–1598）与 Coke Oven（多方块，L1193）；Smelter（L1431–1434 行注册）使用的是 `NBT_CHEAP_OVERCLOCKING`。§1.4 已修正为「点火类（如 BurnMixer）」并注明两者区别；与 DECISIONS D132 的示例一致，不改变任何结论。

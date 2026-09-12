# T-H06-1 首批真实客户端截图证据（2026-09-10）

- 分支/基线：agent/agents-steam/p12-h06-real-client（main a7ad07337 + 本批截图）
- 环境：JDK21（BellSoft Liberica 21.0.2）、`runVisualQaClient`（VisualQA，1280x720，quickPlayMultiplayer → 本地 `acceptanceServer` 超平坦世界，offline 模式）、RCON 25596 驱动 `tp`/`setblock`/`reload`；截屏 = HWND_TOPMOST + GDI CopyFromScreen（详见 P12-H06-REAL-CLIENT-PLAN.md）。

## 已产出 9 族代表截图（docs/reports/screenshots/real-client/）

| family | 代表方块 | 文件 |
|---|---|---|
| cross-plant | bedrock_indicator_alpine_catchfly | cross-plant.png |
| custom-element-cutout | alexandrite_ore | custom-element-cutout.png |
| liquid-fallback | gas_natural_gas | liquid-fallback.png |
| machine-oriented | bronze_steam_engine | machine-oriented.png |
| multipart-connection | brass_item_pipe | multipart-connection.png |
| plain-cube | asphalt | plain-cube.png |
| rotatable-pillar | bluemahoe_beam[axis=y] | rotatable-pillar.png |
| single-variant | machine/fluid_tank/32077 | single-variant.png |
| top-bottom-side | fluid_spring_indicator_grass | top-bottom-side.png |

均于真实世界（本地服务器超平坦世界）出生展示墙定点截取，1280x720。

## 资源重载证据（RCON /reload 前后）

- 前：`ModelManager` 缺失纹理告警 5 条。
- /reload 后：同为 5 条，集合逐条比对 **完全一致，无新增**。

## 已知占位缺口（如实列出，不冒充通过）

1. `gt6modern:form_ore_basalt#` 与 `#inventory` —— 模型引用 vanilla `minecraft:block/basalt`（G04 basalt 族占位）。
2. `gt6modern:nether_rock_indicator#variant=ancient_debris_rock` / `ancient_debris_raw_ore` / `basalt_rock` —— 引用 vanilla ancient_debris/basalt（下界指示器占位）。
3. `SoundEngine`：`item.goat_horn.play`、`entity.goat.screaming.horn_break` 缺失音效（vanilla 资产不在 dev 资源加载路径，与 H02 无关）。

以上缺口均为既有占位/引用问题，属于后续内容批次的待办，不属于本批视觉验收通过范围。
---

# T-H06-3 B2 图标线视觉验证扩展（2026-09-11）

## 新增截图（docs/reports/screenshots/real-client/）

| 文件 | 内容 | manifest/产线归属 |
|---|---|---|
| b2-buckets-row.png | 10 个代表性流体桶物品实体（steam/aerotheum/aqua_regia/ammonia/applesmoothie/argon/bbqsauce/bawls/air/buoybell），可见桶剪影 + bucket_fill 内容层与各族流体 tint 着色 | B2-B 流体桶双层模型（681 个 `<fluid>_bucket` 抽样） |
| b2-bottles-row.png | 10 个 standalone_multi_item_bottles 容器物品实体（#0/1/2/3/4/5/6/7/10/20），bottle 剪影 + bottle_fill 内容层 tint | B2-B 容器 tint 层（152 个 standalone_multi_item_bottles_* 抽样） |
| b2-bucket-tint-close.png | 桶排近景：不同流体 tint 颜色差异清晰可辨（teal/magenta/purple/dark-green 等） | 同上，tint 层颜色正确性证据 |
| b2-shape-blocks-row.png | 15 形状模板对应形状方块墙一排（blockDust/blockGem/blockIngot/blockPlate/blockRaw 等确定性纹理） | B2-A 材料形态图标/形状模板（15 PNG）+ C1 形状方块 |
| b2-shapes-close.png | 形状方块近景（blockDust/blockGem 颗粒纹理、blockIngot 立体、crate 纹理可见） | 同上 |

物品以 `summon minecraft:item` 实体摆放（PickupDelay:32747s + Age:-32768s 永不拾取/过期），`tp ... facing` 定点视角。

## 资源重载证据（RCON /reload 前后）

- 前：缺失纹理 5 条（form_ore_basalt ×2、nether_rock_indicator ×3 —— 已知占位缺口，见上节）。
- /reload 后：仍为同 5 条，**集合一致，无新增缺失**。

## 已知占位缺口（延续 t46，不冒充通过）

1. `gt6modern:form_ore_basalt`（2 模型）引用 vanilla basalt。
2. `gt6modern:nether_rock_indicator`（3 variant）引用 vanilla ancient_debris/basalt。
3. dev 环境 vanilla 音效缺失（goat_horn 等），与本批无关。

## 方法与运行时

同 P12-H06-REAL-CLIENT-PLAN.md：`runVisualQaClient`（VisualQA，1280x720，quickPlayMultiplayer → 本地 `acceptanceServer`）+ RCON 25596 驱动 + HWND_TOPMOST CopyFromScreen 截屏。本轮经验：物品实体用 `Age:-32768s` 永不过期；服务器重启后需重新 summon；`tp ... facing` 俯仰以脚位基准计算，定点俯仰用显式 `yaw pitch` 参数更可控。
---

# T-H06-4 H06 B2 图标线视觉验证扩展（2026-09-12）

## 方法

延续 t46 验证管线：`runVisualQaClient`（VisualQA，1280x720，quickPlayMultiplayer → 本地 `acceptanceServer`）+ RCON 25596 驱动 `tp`/`setblock`/`summon` + `SwitchToThisWindow`/`AppActivate` 置顶 + `keybd_event` F2 截图（利用 `AttachThreadInput` 绕过前台锁）。

## 新增截图（docs/reports/screenshots/real-client/）

| 文件 | 内容 | manifest/产线归属 |
|---|---|---|
| b2-buckets-row.png | C1-first 金属形状方块墙 + 10 代表性流体桶物品实体 | B2-B 流体桶双层模型（681 抽样）；C1-first 金属形状 13 张 CC0 纹理 |
| b2-bottles-row.png | 10 个 standalone_multi_item_bottles 容器物品实体 + 形状方块墙 | B2-B 容器 tint 层（152 个 standalone_multi_item_bottles_* 抽样） |
| b2-bucket-tint-close.png | 桶排近景：不同流体 tint 颜色差异清晰可辨（teal/magenta/purple/dark-green 等） | 同上，tint 层颜色正确性证据 |
| b2-shape-blocks-row.png | 形状方块墙广角（blockDust/blockGem/blockIngot/blockPlate/blockRaw/crate 等 15 形状模板纹理） | B2-A 材料形态图标/形状模板（15 PNG）+ C1-first |
| b2-shapes-close.png | 形状方块近景（blockDust/blockGem 颗粒纹理、blockIngot 立体、crate 纹理可见） | 同上 |

## 资源重载证据（RCON /reload 前后）

- 前：`ModelManager` 缺失纹理告警 5 条（form_ore_basalt ×2、nether_rock_indicator ×3 —— 已知占位缺口，见下）。
- /reload 后：同为 5 条，集合一致，**无新增缺失**。

## 已知占位缺口（如实列出，不冒充通过）

1. `gt6modern:form_ore_basalt`（2 模型）引用 vanilla basalt。
2. `gt6modern:nether_rock_indicator`（3 variant）引用 vanilla ancient_debris/basalt。
3. dev 环境 vanilla 音效缺失（goat_horn 等），与 H02 无关。

## 本批附带的 datagen 产物

- `processing_recipes/sluice/` 下 16 个 json 由合并后 rule catalog datagen 补齐（与 main 316 口径一致）。后续根据 F 域线裁定归属。
---

# T-H06-5 H06 截图批次 3——C1 三批纹理 + 三光照对比（2026-09-12）

## 方法

- 分支 agent/agents-steam/p12-h06-real-client，rebase 到 main 3b593c581（含 #229 E06 battery + #230 F03 chem）
- acceptanceServer 超平坦世界（RCON 25596 驱动）
- runVisualQaClient（VisualQA，1280x720，静音 options.txt soundCategory_master:0.0）
- 截屏：SwitchToThisWindow + keybd_event F2（绕过前台锁）

## 新增截图

| 文件 | 内容 |
|---|---|
| c1-metallic-noon.png | C1-first 金属形状方块墙正午（blockDust/Gem/Ingot/Plate/Raw 等 13 张 CC0 metallic 纹理） |
| c1-crate-noon.png | crate 系列（form_crate_gt_* ×6 + form_crate_gt64_* ×6 = 12 块）正午 |
| c1-form-ore-noon.png | form_ore host 方块（72 块使用 vanilla stone 纹理）正午 |
| lighting-noon.png | 正午光照全景 |
| lighting-night.png | 夜晚光照（无 NV，月亮自然光） |
| lighting-night-nv.png | 夜晚+夜视（infinite night_vision） |

以上截图均以 F2 截取（MC 内建截图功能），1280x720，保存于客户端 screenshots/ 后复制到本目录。

## 三光照对比结论

- 正午：全亮，色温正常，纹理细节清晰可见。
- 夜晚（无 NV）：月亮光照显著变暗但不至于全黑（1.21.1 光照引擎修复了旧版全黑问题）；方块轮廓可辨但纹理细节难以区分。
- 夜晚+夜视：夜视效果使场景接近全亮，但色温偏绿。三种光照条件下均无额外缺失纹理出现。

## 资源重载证据（RCON /reload 前后）

- 前：缺失纹理集合 = 1 条 gt6modern 命名空间告警（已知占位缺口，form_ore_basalt/nether_rock_indicator）。
- /reload 后：同为 1 条，**无新增缺失**。

## 已知占位缺口（延续之前批次）

1. `gt6modern:form_ore_basalt`（2 模型）
2. `gt6modern:nether_rock_indicator`（3 variant）
3. C1-third stones 9 张 + generic_block 5 项 **不在本分支**（issue-183 未合并入 main）——待该分支合并后补充验证。

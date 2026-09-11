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

# B10 real-client en_us / zh_cn and resource-reload evidence (2026-12-29)

## Task

B10 — public material presentation and text. Official real-client acceptance run for D216,
executed on **main `58eea4b5b177ab0203247369e1d3c3d1c12c580a`** (contains D216 `bf45b0e38` and the
D216 status docs commit). This closes the "en_us/zh_cn and resource reload" acceptance item; it
is not by itself the full B10 completion claim.

## Environment

- wslc container `gt6-locale-d216` (`gt6-builder:21-jdk-node`, Ubuntu 26.04, JDK 21, Node).
- Tree: `git archive` of main `58eea4b5b` extracted to `/root/gt6`; the container's
  `git rev-parse HEAD` hook reports `58eea4b5b177ab0203247369e1d3c3d1c12c580a`.
- Dedicated server `:neoforge:runAcceptanceServer` on a **fresh world** (RCON 25596, game port
  25576, `GRADLE_USER_HOME=/tmp/gradle-home`).
- Xvfb `:99` 1280×720 + openbox + llvmpipe (`LIBGL_ALWAYS_SOFTWARE=1`, `GALLIUM_DRIVER=llvmpipe`).
- Command: `./qa/run-localization-qa.sh` invoked directly (the committed `100755` executable
  bit is exercised), logging to `/root/locale-final.log` and the lane report directory.

## Result

`[GT6 localization QA] PASS`, `EXIT=0`. The lane report `summary.txt` (15 lines, ending
`status=passed`) is stored verbatim as
`docs/evidence/data/B10-LOCALIZATION-RELOAD-SUMMARY-2026-12-29.txt`:

```
locale=en_us key=block.gt6modern.bronze_steam_engine before_reload=passed resolved=Bronze Steam Engine
locale=en_us key=item.gt6modern.bronze_ingot before_reload=passed resolved=Bronze Ingot
locale=en_us key=block.gt6modern.brass_item_pipe before_reload=passed resolved=Brass Item Pipe
locale=en_us key=block.gt6modern.bronze_steam_engine after_reload=passed resolved=Bronze Steam Engine
locale=en_us key=item.gt6modern.bronze_ingot after_reload=passed resolved=Bronze Ingot
locale=en_us key=block.gt6modern.brass_item_pipe after_reload=passed resolved=Brass Item Pipe
locale=en_us resource_reload=passed reload_count=2
locale=zh_cn key=block.gt6modern.bronze_steam_engine before_reload=passed resolved=青铜蒸汽机
locale=zh_cn key=item.gt6modern.bronze_ingot before_reload=passed resolved=青铜锭
locale=zh_cn key=block.gt6modern.brass_item_pipe before_reload=passed resolved=黄铜物品管道
locale=zh_cn key=block.gt6modern.bronze_steam_engine after_reload=passed resolved=青铜蒸汽机
locale=zh_cn key=item.gt6modern.bronze_ingot after_reload=passed resolved=青铜锭
locale=zh_cn key=block.gt6modern.brass_item_pipe after_reload=passed resolved=黄铜物品管道
locale=zh_cn resource_reload=passed reload_count=2
status=passed
```

`docs/evidence/data/B10-LOCALIZATION-RELOAD-LINES-2026-12-29.txt` records the two
`Reloading ResourceManager` lines per locale (startup + real F3+T reload):

```
[21:43:35] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
[21:44:01] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
[21:44:54] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
[21:45:21] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
```

- `en_us` client (`options.txt lang:en_us`): Bronze Steam Engine / Bronze Ingot / Brass Item
  Pipe resolved by the real client before the reload and again after the F3+T reload;
  `Reloading ResourceManager` count 1 → 2 (21:43:35 → 21:44:01); no missing `gt6modern`
  model/texture reported.
- `zh_cn` client (`options.txt lang:zh_cn`): 青铜蒸汽机 / 青铜锭 / 黄铜物品管道 resolved before
  and after the F3+T reload; `Reloading ResourceManager` count 1 → 2 (21:44:54 → 21:45:21);
  no missing `gt6modern` model/texture reported.
- Expected text was read from the committed generated `lang/en_us.json` / `lang/zh_cn.json`;
  the client resolved server `tellraw {"translate": …}` messages itself. `[CHAT]` messages
  were compared as complete message text, not as prefixes.

## Files

- `docs/evidence/data/B10-LOCALIZATION-RELOAD-SUMMARY-2026-12-29.txt`
- `docs/evidence/data/B10-LOCALIZATION-RELOAD-LINES-2026-12-29.txt`
- this report; D216 stage report / decision / window / CLAIMS updated to point here.

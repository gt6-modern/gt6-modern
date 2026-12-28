# B10 en_us / zh_cn and resource-reload real-client acceptance (2026-12-29, D216)

## Task

B10 — public material presentation and text. Stage branch
`agent/captain/b10-localization-reload-20261229`, base `main` `41be0c869`; **merged to main as
`bf45b0e38` via PR #1052** (squash). Decision **D216**. Not a B10 completion claim.

## Problem

B10 acceptance requires `en_us`/`zh_cn` and resource reload. Existing evidence was static:
`LocalizationResourcesTest` checks the committed catalogs, a resources-only `en_ud` locale and
`Component.translate` in the JUnit JVM; the real-client visual lane runs under `lang:zh_cn`
but never exercises `en_us`, never proves a key resolves on the actual client, and never
performs a resource reload.

## Change

New `qa/run-localization-qa.sh`:

- Requires the same running dedicated server, RCON defaults and `GRADLE_USER_HOME` cache setup as
  `qa/run-visual-qa.sh`.
- For each locale (`en_us`, then `zh_cn`) creates a fresh client directory from
  `qa/visual/options.txt` with `lang:<locale>`, starts `:neoforge:runVisualQaClient`
  (`--quickPlayMultiplayer`), waits for the Minecraft window and `VisualQA` join, raises the
  window with `alt+F10`.
- Expected strings are read from the committed generated `lang/en_us.json` / `lang/zh_cn.json`
  for `block.gt6modern.bronze_steam_engine`, `item.gt6modern.bronze_ingot` and
  `block.gt6modern.brass_item_pipe` (distinct values, no placeholders, no tabs); the script does
  not hard-code translations.
- For each key sends server `tellraw VisualQA {"translate":"<key>"}` so the client resolves the
  translation key itself; requires the count of exact `[CHAT] <expected text>` occurrences in the
  client log to increase.
- Presses `F3+T` (`xdotool keydown F3`, `t`, `keyup F3`), requires the client's
  `Reloading ResourceManager` count to increase, sleeps 8 s, rejects any
  `missing model/texture … gt6modern[:/]`, `unable to load model … gt6modern[:/]`,
  `using missing texture … gt6modern[:/]` line, then re-sends the three keys and requires each
  resolved text count to increase again.
- Writes `report/summary.txt` (`locale=… key=… before_reload=passed resolved=…`,
  `after_reload=passed`, `resource_reload=passed reload_count=2`, `status=passed`),
  `report/reload-lines.txt`, `report/expected.tsv`; prints `pass` only when both locales finish.

## Validation

### Official evidence on main `58eea4b5b` (merged D216)

PASS, `EXIT=0`, `status=passed`, `./qa/run-localization-qa.sh` executed directly (mode 100755
exercised): en_us + zh_cn three keys before/after F3+T, `Reloading ResourceManager` 1→2 per
locale, no missing gt6modern resource. Raw summary and reload lines:
`docs/evidence/data/B10-LOCALIZATION-RELOAD-SUMMARY-2026-12-29.txt` and
`docs/evidence/data/B10-LOCALIZATION-RELOAD-LINES-2026-12-29.txt`. Report:
`docs/evidence/reports/B10-LOCALIZATION-RELOAD-EVIDENCE-2026-12-29.md`.

### Probe on main `41be0c869` tree + the new script

Environment: wslc container `gt6-locale-d216` (`gt6-builder:21-jdk-node`), Xvfb `:99`,
openbox, llvmpipe, dedicated server `:neoforge:runAcceptanceServer` (RCON 25596, port 25576),
`GRADLE_USER_HOME=/tmp/gradle-home`, fresh world.

Result: `[GT6 localization QA] PASS`, `EXIT=0`, `status=passed`.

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

Review-round re-run after the five CodeRabbit fixes (executable bit, whole-line `[CHAT]`
comparison, Xvfb startup guard, recursive client process-tree stop, duplication record): the
lane passed again end to end in the same container with the same 14 summary lines ending
`status=passed` and `EXIT=0`; `[CHAT]` counts now compare the complete message text after the
`[CHAT] ` marker.

`reload-lines.txt` (two `Reloading ResourceManager` lines per locale, startup + F3+T):

```
[20:38:13] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
[20:38:41] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
[20:39:38] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
[20:40:03] [Render thread/INFO] [minecraft/ReloadableResourceManager]: Reloading ResourceManager: vanilla, mod_resources, mod/gt6modern, mod/neoforge
```

### Full gate (working tree)

`test build :migration-tools:verifyGeneratedArtifacts`: BUILD SUCCESSFUL in 13m 48s, 61 actionable
tasks (9 executed, 52 up-to-date).

- `:neoforge:test` 614 suites / 3,173 tests, 0 failures / 0 errors; `:core:test` 514 / 2,986;
  `:migration-tools:test` 153 / 467; `:localization-tools:test` 2 / 3.
- `:neoforge:verifyPackagedData` 9,610 packaged loot tables match; `:neoforge:verifyPxl` 4,877
  committed artifacts pixel-identical; `:migration-tools:verifyGeneratedArtifacts` passed.

## Test reachability

- `qa/run-localization-qa.sh` — exercised end-to-end by the probe and by the official run on
  merged main `58eea4b5b` (both locales, before and after F3+T, 3 keys each; direct `./`
  execution exercises the executable mode); static checks: `bash -n`.
- No Java production class changed. Existing static coverage retained:
  `LocalizationResourcesTest` (`retrieverStaticGuidanceAndSampleFeedbackAreRealBilingualCatalogKeys`,
  `bootstrapLocalesArePackagedAndDistinct`, `thirdLocaleCanBeAddedAsResourcesOnly`,
  `theSameComponentResolvesInTheSelectedClientLanguage`, …), `TranslationSplitGovernanceTest`,
  `StarterMachineVariantTranslationTest`.

## Duplication

The client launch/close state machine (`stop_client` / `cleanup`: Alt+F4 key, 30 s poll, forced
stop, `client_pid` / `window_id` reset) exists in both `qa/run-visual-qa.sh` and
`qa/run-localization-qa.sh`. This stateful lifecycle duplication is recorded in D216 with its
convergence condition: both lanes stay standalone for this stage because the visual lane is an
evidence-attested lane (editing it requires a fresh capture) and this lane is a separate
acceptance harness; when a third lane needs the same lifecycle, or when the visual lane is next
modified for its own reasons, extract the launch/close helper into `qa/lib/` and have both lanes
source it. The localization lane adds logic that the visual lane does not have
(`kill_process_tree` for the Gradle client's descendant tree, the Xvfb startup guard and the
whole-line chat counter). The reusable pieces `qa/visual/options.txt`, `qa/rcon.pl` and the
`:neoforge:runVisualQaClient` Gradle task are shared rather than duplicated; no Java or
production code is duplicated.

## Risks / TODO

- The script assumes a running dedicated server and the same Gradle cache environment as the
  visual lane (documented in its header).
- Official real-client evidence was captured on merged main `58eea4b5b` (PASS, en_us + zh_cn,
  F3+T reload 1→2 each) and committed in
  `docs/evidence/reports/B10-LOCALIZATION-RELOAD-EVIDENCE-2026-12-29.md` with raw
  `docs/evidence/data/B10-LOCALIZATION-RELOAD-SUMMARY-2026-12-29.txt`.
- Remaining placeholder rows (#416-class), #393 phase 2 and closeout remain open.

## Files

- `qa/run-localization-qa.sh` (new), `docs/reference/DECISIONS.md` (D216),
  `docs/coordination/windows/B10.md`, `docs/coordination/CLAIMS.md`, this report.

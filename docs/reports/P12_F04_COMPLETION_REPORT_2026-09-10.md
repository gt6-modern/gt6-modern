# P12-F04 completion report

## Task

Status: **PARTIAL — under review, changes requested (2026-09-11)**. The original 2026-09-10 completion claim below is preserved as a historical snapshot of the b49 candidate and is **not** current-head acceptance. Not all review findings are resolved.

Original claim: Complete `P12-F04`, the reviewed forming/native/material-rule package, in the atomic E04 + F04 runnable publication built on the F05 `b4079dc` baseline. Preserve source identity and conditional availability; publish the required NeoForge carriers and generated resources without inventing unavailable legacy inventory identities. E04 and F04 retain separate capability ownership, source denominators and completion reports even though they are submitted in one PR.

## 2026-09-11 review followup

- Published `75783dc9a` scope: capacity/dimensions/faucet corrections — full gate GREEN.
- This followup includes EmptySlot, manual worn-break, per-item output chances, fixed Vanilla F04 domain registration, and native Lava corrections.
- First 4 GameTests GREEN; per-item output-chance RED 2/2, then final combined 6/6 GameTests GREEN in 3m6s.
- The original full 763-test gate had 3 legitimate fixture collisions (test gravel input matched the real `source_0681` gravel→flint mortar recipes); the barrier fixture preserves rollback/cache checks, and the final test build is GREEN in 7m56s (56 tasks: 9 executed, 47 up-to-date).
- Closed: 15 ordinary other/wood catalog families are registered and pass 15 first-real-materializable representative exact-ID probes (representative probe coverage, not every recipe/machine execution). The easy billet rolling suggestion was a false premise against pinned legacy (rolling 32/3 = 10); unchanged.
- The Validation section below is the 2026-09-10 historical snapshot, not current head acceptance.

## Changed

- Added the reviewed forming and fixed-machine rule catalogs and their normal runtime publication hooks.
- Added native crafting/furnace editing with component-exact ingredients, staged resolution before mutation, source-shaped collision/removal policy, buffered same-output publication, source tool roles/remainders, selector configurations, and reload-domain staging.
- Added colored full blocks and slabs, six legacy grass variants, three colored panel families, basalt bricks, and their registration/data-generation support.
- Added the finite source-derived material/form carriers required by the owned recipes, including colored slabs, grass variants, crystallisation boules, dye/fibre and petrified-wood forms.
- Added source-derived material-rule generation for late `setGenerifying` assignments and restored exact Basic Processing map aliases (`steamcracking`, `cryomixer`, and `pressurewasher`).
- Added source metadata for the eight reviewed `CR.REV` recovery compositions, including durability-scaled chainmail material amounts. This is metadata only; no generic modern shredder consumer was added.

Source accounting is kept per independently reviewed denominator rather than collapsed into one misleading total:

- Native crafting/furnace: 240 source identities = 225 typed executable definitions + 8 external-mod-only + 7 deprecated legacy double-slab identities. Mutually exclusive default-false branches remain separately recorded in the source ledger.
- Vanilla Processing: 373 source identities = 330 executable + 32 external/API-gated + 7 deprecated double-slab + 3 Witchery-only + 1 unavailable volcanic-lava identity.
- Late specialty: 36 selected source lines produce 193 typed recipes.
- Other mid/bath: 33 active machine calls; its colored/grass subset resolves only through the six approved slab families and six grass variants.

## Legacy references

All source parity is pinned to legacy commit `3703e40308c8c030763fd6297dea8b210d2a77b1`. Principal reviewed sources include `Loader_Recipes_Vanilla.java`, `Loader_Recipes_Other.java`, `Loader_Recipes_Handlers.java`, `LoaderUnificationTargets.java`, `LoaderOreDictReRegistrations.java`, `Loader_MultiTileEntities.java`, `BlockGrass.java`, `Textures.java`, and the material declarations/late mutations in `MT.java`.

## Behavior preserved

- Native source rules retain their source order, default-enabled conditional branches, real removed-result probes, component/state identity, tool damage and remainders, and source-specific collision behavior.
- The Native source ledger retains 225 typed executable definitions, eight external-mod-only identities, and seven deprecated legacy double-slab identities. Default-disabled mutually exclusive branches remain explicit source accounting rather than runtime recipes.
- Colored blocks/slabs preserve 16 colors through placement, pick, drop, codec and slab merging; grass preserves variants 0..5 and drops dirt.
- Three colored panel families preserve their 16-value block/item state through placement, pick, drop and codec. The test proves state persistence, not fully tinted rendering.
- Deprecated double-slab source identities remain separately documented and are not silently projected to two modern half-slabs.

## Intentional differences

- Legacy metadata is represented by typed components/block states.
- External-mod-only inputs remain conditional/unpublished when their real carrier is absent.
- Legacy inventory-only double slabs have no modern obtainable carrier and are retained as deprecated source identities.
- `CR.REV` material composition parity is queryable metadata; a modern recycling executor is still a downstream task.

## Validation

- Native definitions/source/material-group/publication/editing gates: 36/36 GREEN in the final focused bundle (`21F21D82F07740E38F093EEE495D18B3597EAE2E30A8501C8B0396B2C8E66DB4`).
- Colored nine-carrier formal generation, two stable data runs, unit 3/3 and actual 3/3 GREEN (`B1A4E6CDAA7677C765598FB567B66CE97AFABC40032FEF0BE4BF9B0B3A8C99E3`).
- Grass data generation is byte-stable and actual 1/1 GREEN (`A42B4982F2575E83B5FAC3F27A0A13E4C13524131B5E2040029045ED5D25D89A`).
- Machine-color platform RED then actual 1/1 GREEN; SourceShapeless serializer/remainder regression 3/3 GREEN (`3E87AF36B8CA45134A09B0C45562960D3458EA404444672E6E11F64A17818F24`).
- Late-specialty core/source tests 2/2 GREEN, asserting 193 recipes and 36 source lines (`CA7AEC83B4EE5B25411FD034CBDDCDBEE8163A95DA3D1C1FD9C424890C2FC006`).
- Independent F04 publication generation: 12/12 generator/verify tasks GREEN; second data run wrote zero; generated paths were byte-stable (`5AC1E26AC55FD2FC9464A95FB89C6E050A11A9740B812A618DCC4CA63602632F`).
- F04 stacked compile on F05/E04 plus the approved common interfaces is GREEN; the shared-three incremental compile is GREEN (`31595D3C09B151BF41760D815FF404404CBD40C7C36501232DDD238E1B983A77`, `B8755C5A575AFBE7CA9A41278E71E527DDF378AD7518DA795961EDE37AE4A27C`).
- The generic/starter material bridge passed the complete NeoForge unit suite, 779/779 with no failures, errors or skips (`6C6D708917FD45992B9DC5B1E04823894472DFFDC31C5BEE501494712C3FF3E7`).
- The first joint actual run completed all 206 required tests with 202 passing and four Anvil-input regressions. After the focused bridge repair, the repeated joint game run passed all 206/206 required tests with zero skips (`D82F444C823F6D77DB241B4CF0FC1529915B6E68ABCC129683D6CF0DBD4ECFB9`).
- Final joint `test build`: 620 suites / 2,134 tests GREEN, 0 failures/errors/skips (core 1,074, NeoForge 759, migration 298, localization 3). The final warm verification completed in 4 minutes 58 seconds with 56 tasks (21 executed, 35 up-to-date). Raw SHA-256 `8023EAA43ECE15457B58EA32689C1DB8564BB57981334B8E599AD8A3F1F795A4`; evidence SHA-256 `BE17FA578A33456A8C57FF143B75149BA843A2F75BC07C2EFD1099B8DCE9E728`. These gates are Codex-side evidence, not user acceptance or merged production confirmation.

## Documentation updated

This report is to be committed as `docs/reports/P12_F04_COMPLETION_REPORT_2026-09-10.md`. The same PR updates `docs/topics/ASSET_PROVENANCE.md` with the following reviewed CC0 mappings:

- Five exact iconset copies: legacy `assets/gregtech/textures/blocks/iconsets/{ASPHALT,CFOAM_HARDENED,CONCRETE,CONCRETE_REINFORCED,GLASS_CLEAR}.png` to `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/standalone/iconsets/{asphalt,cfoam_hardened,concrete,concrete_reinforced,glass_clear}.png`.
- One exact basalt-brick copy: legacy `assets/gregtech/textures/blocks/stones/gt.stone.basalt/BRICKS.png` to `neoforge/src/main/resources/assets/gt6modern/textures/block/legacy/stone_hosts/gt.stone.basalt/bricks.png`.
- Twelve generated exact grass copies: legacy `assets/gregtech/textures/blocks/iconsets/GRASSBLOCK_{TOP,SIDE}_{MEDIUM,LIGHT,DARK,NORMAL,YELLOW,BROWN}.png` to `neoforge/src/generated/resources/assets/gt6modern/textures/block/legacy/grass/{top,side}_{medium,light,dark,normal,yellow,brown}.png`.

All source assets are pinned to `3703e40308c8c030763fd6297dea8b210d2a77b1`, remain byte-identical apart from normalized destination names, contain no logo content, and use the legacy repository's default CC0 1.0 asset terms (`LICENSE.assets` / `COPYING.assets`).

## Risks / TODO

- Preserve the E04/F04 atomic publication boundary and the separately reviewed source denominators when responding to review feedback.
- Keep F08's managed-domain/bootstrap remainder after the F04 stacked layer; do not replace the method-level `NativeRecipeEdits` union with an older whole file.
- A downstream owner must connect the eight recovery-composition records to a modern recycling consumer before runtime recycling parity can be claimed.

## Next task

After all gates are green, create the already authorized atomic E04 + F04 review PR on top of F05 `b4079dc`. Leave it open for independent review and do not merge it automatically. F08 remains a separate successor PR and keeps its remaining dynamic-domain and book-registry implementation.

## 2026-09-11 F04 ordinary publication status (review followup)

- 15 ordinary standard-profile families are wired in `FormingRecipeBootstrap` via `registerDomain` (Coke `additional24` only); runtime 15 first-real-materializable representative exact-ID probes passed (representative probe coverage, not every recipe or machine execution).
- Fusion (`OtherFusionProcessingRecipes`) is intentionally nonstandard (`specialValueIsStartupEnergy`, production 8192 EU/t) and has no dedicated startup-energy/production consumer; the ordinary index excludes it by design. Consumer OPEN — F04 is not complete.
- Final PR207 combined evidence on 192.168.88.9 Docker: 33/33 required focused GameTests GREEN 4m33s; full test build GREEN 18m27s (56 tasks: 46 executed, 3 from cache, 7 up-to-date); 2,145 tests (core 1,081 + NeoForge 763 + migration 298 + localization 3), 0 fail/error/skip. Logs `pr207-final-games.log` and `pr207-final-full.log` under `/home/danyi/gt6-ten-tasks-20260908/pr-review-20260911/`. This focused 33 is distinct from the historical 206 gate and is not user/client/full-source acceptance. PR208's separate integration gate (2,236 tests + 3 GameTests) is not E04/F04 coverage.

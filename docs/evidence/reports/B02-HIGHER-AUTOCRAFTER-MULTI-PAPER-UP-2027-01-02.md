# B02 higher electric Autocrafter multi-paper external UP admission — 2027-01-02

Functional batch [#1302](https://github.com/gt6-modern/gt6-modern/pull/1302) after merged #1300, same long-lived B02 branch. B02 remains ACTIVE.

## Legacy source and actual diagnostic RED

[RecipeMapAutocrafting L159–163](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/recipes/maps/RecipeMapAutocrafting.java#L159-L163) checks membership in every blueprint cell before static fallback; [MultiTileEntityBasicMachine L549–553](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregapi/tileentity/machines/MultiTileEntityBasicMachine.java#L549-L553) checks recipe admission for a physical external slot. Existing ordinary GUI, typed native grid, ordinary runtime, container returns and supported single-cell external admission were previously accepted; this batch verifies real UP capability per source cell, not simultaneous powered input-to-output chain.

Initial test-only draft had a compiler namespace typo; the corrected draft exact `837ac3b867ce761492c38649023573ddc08ee6ed` / tree `85f274b6de578d4127c0bd0719300cef8db37264` produced the actual native baseline: four previously accepted higher single-paper controls and LV distinct3 multi-paper all PASS, all four higher multi-paper targets SOURCE_MULTI_EXTERNAL_ADMISSION_RED on real source-table-produced typed paper, actual source counts 2/3/6/9. Each matched cell was rejected despite held paper; absent, removed and wrong-item contrasts rejected, no simulation/actual debit, original physical items and paper recovered exactly, zero energy/output. Focus161/28 XML all zero F/E/S; nine saved native markers, driver/queue deliberate10, server0. All nine original raw regions independently verified, 73-file archive byte-compared SHA-256 `0bee02e776a7630c31cd88b600240b03b952c018da984802e612cb21939a3d88`.

## Bounded product actual acceptance

Exact product remote `15bf64285caf2ce6b02c9e72a43979bc08900026` / tree `b478de2a8dd950137e07510d19a412bf9a3c7112` (local `78b39d64f57a3efeeb16d882fdca4e977f5ffd20`). Higher external matcher now uses the existing validated typed native parser, count-one cells and bounded 1–9 positions; exact item and components. Existing LV matcher and actual native static fallback unchanged; malformed/count>1/ten-cell invalid higher templates reject. Actual integrated main `8831c8c3bf4043fad18f1d1a6ece9ddea297583b` with both own claim rows preserved. [Codex](https://github.com/gt6-modern/gt6-modern/pull/1302#issuecomment-8298730471) and [CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53247352951) success; focus161/28 XML zero F/E/S.

Actual 52/52 dedicated-server cases saved lime at 04:50:11–13 UTC, driver/server/queue0. All 47 prior accepted controls plus new LV positive and four higher exact target witnesses. Each target was a real actual source program with supplied registered machine and physical owner. Each matching source item was admitted in both simulation and actual UP insertion, one item per tested slot, simulation zero debit, absent/removed/incorrect rejected, exact original owner stack/paper and no energy/output.

| Actual machine | Native recipe / cells | Held matches admitted | Absent / removed rejected |
|---|---|---:|---:|
| MV 20342 | stick / 2 | 2 | 2 / 2 |
| HV 20343 | stone shovel / 3 | 3 | 3 / 3 |
| EV 20344 | oak fence / 6 | 6 | 6 / 6 |
| IV 20345 | cake / 9 | 9 | 9 / 9 |

All 20 higher held matches admitted, no wrong item admitted, exact physical recovery; LV distinct3 control green. Original 52 raw regions independently checksum/size/marker verified, 287-file archive byte-verified SHA-256 `dcc408a5fa518487a41d4ea56f53f088fce3c0d2570dee196b397de693c40a94`. The prior review request to deliver diagnostics with their actual product is answered by this single PR and actual product receipt; original inline thread resolved. [Actual review reply](https://github.com/gt6-modern/gt6-modern/pull/1302#discussion_r5120753211).

## Exact current-main full verification

Exact integrated main `8831c8c3bf4043fad18f1d1a6ece9ddea297583b`, product `15bf6428` / tree `b478de2a`, all three B02 owned executable/test blobs equal. Both official data generation passes exited 0 and 51,075 generated files have byte-identical before/after manifests. Forced reviewed-content verifier passed. Seven fresh groups: light 3,518/704 XML, machine 1,606/204, data 627/163, client 129/47, other 620/140, recipe 140/56, worldgen 212/51 = **6,852 tests / 1,365 distinct XML zero failures/errors/skips**. Full/build exit0 at 05:22:52 UTC. Independent seven checkpoint XML parse and 55 original files byte-verified archive SHA-256 `544bed1958d1ae65173082bfa5ee279471015b10535ec80201b72663019ad36d`. Build 46 tasks, PXL 4,879, packaged loot tables 9,610, both JAR exact bytes and ZIP CRC independently verified; sources SHA-256 `678e11b70fe32bf61df2891c0e56ccd032ddecbbf980f588c350ef3c0e0576d6`, binary SHA-256 `e640c47313127192db4218367d2df3208413ab4ea1544f0035122f1c6f540057`, original dual-JAR archive SHA-256 `7baad40a731419a0a18b18a8aab0c565bc9bc8039ceaf688c03f2eeca4403f4c`. Final four-document head requires latest Codex/CI before merge.

Simultaneous external paid feed-to-output, USB blueprint, all external faces/transport networks, special/mod-specific recipes and whole B02 remain separate.

Before merge, actual main advanced to `dce12ed28cb93884a87e5ac159fbae3dbe98bb13` via B06 documentation-only #1304 (four docs paths). Integrated these exact docs, preserved B02 and B06 claim rows, and independently verified no tracked non-doc file differs from the fully tested product tree `b478de2a8dd950137e07510d19a412bf9a3c7112`. Prior native and full receipts remain exact executable/data/test input evidence; this new documentation-only tree separately requires latest Codex/CI.

# B03 earned crystal charger LU runtime, T0–T5 ordinary and large — 2027-01-02

Functional batch [#1303](https://github.com/gt6-modern/gt6-modern/pull/1303) on the same long-lived B03 branch after the actual merged #1301 source and placement batch. B03 remains ACTIVE. This verifies the already implemented bounded native runtime; no product deficit was observed within these named cases.

## Pinned rule and actual boundaries

[Loader_MultiTileEntities L969–972](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L969-L972) defines 4-slot ordinary and 16-slot large crystal chargers, legacy tiers and LU; L1079–1093 defines the energy crystals. The pinned legacy battery box base implements low/high natural scan and front emission. Test inputs use the actual acquired and placed host through a survival workbench; the actual designated supplied native cell starts empty, receives eight actual LU packets and is recovered as charged loot. Real final-slot item capability simulation and real insertion/extraction are observed. Wrong EU and invalid slot are rejected; source transfers, charge retention, low/high natural tick paths, front-only natural output, lateral zero, and exact recovery are checked. These are supplied registered cells, not manufacturing witnesses.

Initial exact native candidate `543a2ff18a4d7d5a508b0f1b8786ee44a3fb6e3b` / tree `22230265` passed twelve actual cases (six earned-placement controls plus six named T0/T2/T5 ordinary red and large cyan cases), 124 focused checks / 29 XML zero failures/errors/skips, all three exits 0. Native original archive SHA-256 `8d7ace3bfff5ed327192ddd0a92b4d8317b7d10809f8bc9c5a32b06780aab897`.

## All twelve named lower-tier hosts

Expanded exact native head `c7a7eefab0dfeb6c9331a6752eda8a7b7a5b63dd` / tree `b272d492276abfd082adfbc6b4fd3fbbcc9432b5` (local `c374d20573a5c848685a0cf99d7de72d53ca2b31`). Focus 124 / 29 XML zero failures/errors/skips. All 24 distinct saved dedicated-server markers PASS (twelve earlier real source/placement controls and twelve actual natural runtime cases). Driver exit 0 at 05:39:55 UTC, server and queue 0 at 05:39:56 UTC. Every saved region byte size and SHA, native color and named marker independently verified; all 148 original evidence file bytes compared to archive SHA-256 `42ac7d7fc61d86743f6b2b0ec94901030b342ca7b47f3508e2647a53ffd7e1d0`.

| Registered host | Final slot | Actual paid LU | Recovered cell LU | Retained box LU | Natural front LU |
|---|---:|---:|---:|---:|---:|
| 10130 | 3 | 7,776 | 64 | 7,544 | 168 |
| 10131 | 3 | 31,552 | 640 | 30,240 | 672 |
| 10132 | 3 | 123,648 | 2,560 | 118,400 | 2,688 |
| 10133 | 3 | 501,760 | 10,240 | 480,768 | 10,752 |
| 10134 | 3 | 1,990,656 | 40,960 | 1,906,688 | 43,008 |
| 10135 | 3 | 8,159,232 | 163,840 | 7,823,360 | 172,032 |
| 10140 | 15 | 31,024 | 128 | 30,728 | 168 |
| 10141 | 15 | 123,648 | 640 | 122,336 | 672 |
| 10142 | 15 | 494,592 | 2,560 | 489,344 | 2,688 |
| 10143 | 15 | 1,976,320 | 10,240 | 1,955,328 | 10,752 |
| 10144 | 15 | 7,938,048 | 40,960 | 7,854,080 | 43,008 |
| 10145 | 15 | 31,784,960 | 327,680 | 31,285,248 | 172,032 |

All named ledgers conserve actual paid LU exactly. Wrong energy family, wrong side and simulation debit zero; no lateral natural output or repeat recovery. Ordinary T0–T5 used their designated red energium cells; large T0–T5 used their designated cyan energium cells. Not all cell/host combinations, higher tiers, actual cell manufacture, arbitrary external network or whole package acceptance.

## Integrated acceptance

Exact integrated main `3809613149b81d8c9c5722ffdd2976647be8382a`, remote head `18aa2d09068b8ec339877ce2f4b063d754271d77` / tree `0d1d223aead9c08cdde67f45ea6190775ba7f6f7` (local `e4f8e725f95dbf26c1c83a482ac174bfb1e4508b`). Both claim rows preserved and the B03 native product class blob is identical to the earlier actual source; exact [Codex](https://github.com/gt6-modern/gt6-modern/pull/1303#issuecomment-8300045907) and [CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53255537085) passed.

Both official data generation runs exit 0 with byte-identical 51,075-resource manifests; forced reviewed-content verification passed. Seven fresh groups: light 3,518/704 XML, machine 1,606/204, data 627/163, client 129/47, other 620/140, recipe 140/56, worldgen 212/51. **6,852 tests / 1,365 distinct JUnit XML, zero failures/errors/skips**, full exit 0 at 06:05:04 UTC. Independently parsed all seven original XML checkpoints and byte-verified 55 original evidence files; full archive SHA-256 `42ea58298ad172da9b8fb167c35b445c73fdd9060c0de178ed822705c4ddab4c`. Build 46 tasks, 4,879 PXL artifacts, 9,610 packaged loot tables. Source JAR `31dc15fd9a48727700b1e7274a8b6c4324a149446aa4a7e1d26661753cd5e9ac`, binary JAR `85b0b3fdc2d4852a225f45a14b687b838c91c40cacc8347bfee346ac1be9304b`; both exact SHA/ZIP CRC and original byte archive verified, SHA-256 `02985f937688bd86ab0872889978f0025ac1d989af21ef22203951779bca2db2`.

Main advanced during tests to `9afeb92a2a7d47e7386de405e6c906b606961420` (#1305 B06 decisions and documentation only). Independently compared exact upstream trees: five documentation files, zero executable, generated-resource or test-input changes. The final documentation integration preserves B06's new decisions and evidence, the B03 tested non-document tree exactly, and requires its own latest Codex and required CI before merge.

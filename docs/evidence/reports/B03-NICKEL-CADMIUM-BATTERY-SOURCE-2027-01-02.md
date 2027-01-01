# B03 ordinary nickel-cadmium battery workbench acquisition 14020–14024 — 2027-01-02

Functional batch [#1290](https://github.com/gt6-modern/gt6-modern/pull/1290), continuing ordinary alkaline #1289, same B03 development branch. B03 remains ACTIVE; supplied filled-cell assembly is distinct from cell filling and charge/discharge.

## Source contract and actual initial diagnosis

[Loader L1044–1048](https://github.com/GregTech6/gregtech6/blob/3703e40308c8c030763fd6297dea8b210d2a77b1/src/main/java/gregtech/loaders/b/Loader_MultiTileEntities.java#L1044-L1048) defines five ordinary rechargeable nickel-cadmium assemblies 14020–14024 with exact filled NiCd cell20005 (empty20004 distinct), BatteryAlloy plates, width-one insulated cable per tier, higher circuit gates and four lower-tier wirecutter positions. MV accepts each independent copper/annealed position. Legacy nominal capacity is V × 4,000.

Exact diagnosis `ade2b9eb71895cf26e06e52b64396a87c054f0a3` / tree `89101ec5dab8849203ff9a3a0eb03918a9323b9b`: initial actual dedicated server failed before any case dispatched because existing native recipe publication exceeded the default 60-second startup watchdog. That is not a source RED. A retry with identical mod source and local finite 300-second QA watchdog (existing repository QA precedent) recorded eight terminal native markers: two standalone and one separated alkaline positive PASS; all five NiCd targets actual SOURCE_ACQUISITION_RED. Exactly 16 lawful recipes absent/no debit, 32 wrong no preview/debit, 12 genuine paid heater/lathe controls including two standalone; no unexpected recipe preview. Driver10 intentional, server0. Independently verified 59 files and eight saved region bytes SHA-256 `ea7f9e18985ae5ecc02d1effff590f5f4b7eba1f5cad94e2664ccdb1c808a741`. Historical failed-start raw SHA-256 `761ab5918a327f702c5d7dbaea8f693b55c081f098dfc8e25a6dffeaaf8e5385`.

## Product and actual corrected workbench/placement

Exact product `b47842e96a6b1b6b0fe8f88d7e17d71b6e82c83b` / tree `a80ffe4fa446930079c0014d3a53b76650761559` synchronized actual main d6117521. Extend existing ordinary battery recipe helper with five source patterns only, supplied filled NiCd component. No new runtime class, registry identity, energy algorithm or chemistry.

| Target | Lawful actual paid | Wrong exact no debit | Actual earned capacity (EU) |
|---|---:|---:|---:|
| ULV 14020 | 1 | 6 | 32,000 |
| LV 14021 | 1 | 6 | 128,000 |
| MV 14022 | 7 | 7 | 512,000 |
| HV 14023 | 4 | 7 | 2,048,000 |
| EV 14024 | 3 | 6 | 8,192,000 |
| Total | 16 | 32 | — |

All 14 actual distinct saved native limes: the original five exact source witnesses, two standalone controls, separate alkaline ULV source control, six exact paid survival placements (five tiers plus both annealed MV/high circuit). Total 12 genuine paid independent heater/lathe controls for the target diagnosis, output exact one per payment, no free repeat. Lower four use wirecutter 400 durability, EV none. Real earned stack spent on exact block ID, direction, capacity as above and energy0. No claim of filling or active charge/discharge. Driver/server/queue0 at 19:16:57 UTC.

Actual focus 120 tests/28 original JUnit XML, zero failures/errors/skips. Official generation 51,048→51,053 with exactly five newly generated NiCd recipe files, no changes to existing generated files; second complete official manifest byte-identical to first SHA-256 `59c960c694d694b572e0ee02eac69bc68ff7d1a789de3022849563d62216664b`. 105 raw files and 14 decoded native region identities independently verified, raw archive SHA-256 `b61831169e5ef2536362888dacf88814ab369937291526fe8dd99ec122aa5312`. [Product exact Codex](https://github.com/gt6-modern/gt6-modern/pull/1290#issuecomment-8288741477) clean and [CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53185571436) passed.

## Full regression and current-main integration

Historical exact b47842e9/a80ffe4f complete fresh suites: light3518/704, machine1605/204, data623/162, client129/47, other620/140, recipe140/56, worldgen211/51 = **6,846 tests / 1,364 original JUnit XML**, zero failures/errors/skips. Forced reviewed-content verification, build46 tasks, 4,879 PXL, both original JAR SHA and ZIP CRC; exit0 at 19:52:50 UTC. Main JAR SHA-256 `3fcde5de2f708b2ad7a36bc622b980736933987b9a9db65afa6251759a86ff83`, sources `52caa7f51c06512c05e5644a00ae9ffffe2c091238426df8b069043202235241`. Independently verified 48 original files archive SHA-256 `ba34ae6f7457b35239777dd3b3a7505c61728398da5826b12f3819db3183a97e`; dual JAR archive SHA-256 `a2990be385767deffecaaf550af7ea36ba50f7b07095367eda24b92712b65a40`.

Actual main advanced through B06 #1291 and #1293 to `0e0ff089c4d040c6e1efe50b082e281e0c7dcfca`. Synchronized current-main exact remote `c3e49d7f9b85fea814859ea9448c84eeeb1efa2e` / tree `11a1d20fdef83bc258ebb74332f0cdf9ed47e776`; 31 B03 paths byte-identical. Two official generation passes all 51,053 unchanged, manifest SHA-256 `59c960c694d694b572e0ee02eac69bc68ff7d1a789de3022849563d62216664b`; forced verifier passes. [Current integration Codex](https://github.com/gt6-modern/gt6-modern/pull/1290#issuecomment-8289734950) clean and [CI](https://github.com/gt6-modern/gt6-modern/actions/runs/53191806855) passed. Actual integrated combined focus **269 tests / 54 original JUnit XML** zero failures/errors/skips (B03 recipe providers, related B02 machinery and B06 Bumble/sky-window tests). Build 46 tasks (10 executed), 4,879 PXL verified, both JAR original bytes and ZIP CRC verified, integration exit0 20:08:50 UTC. Main JAR SHA-256 `6c471532eb6bd520b2b68bb12ea522cb36c1686478317ef9bfdf384f85421657`, sources `81e69b12140b86b0cad962807fa251c51b5e9d86ef163e2369f488b91a3d0047`. Independently checked 25-file raw archive SHA-256 `b0e43d59aa4569ca09f7e87758c2a860181217b29339830ee5e96125f1e258a4`; dual JAR archive SHA-256 `5a0b46583ac2ead4e68b1ebe2a64fc7f0dd2a8e81d27e4b4eba695048ddcd897`. This is current main incremental integration verification, not a second 6,846-case full regression. Original native and full receipts remain distinct.

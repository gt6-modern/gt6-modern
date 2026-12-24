# B02 steel finishing and wash machines — 2026-12-24

Diagnostic scope [#883](https://github.com/gt6-modern/gt6-modern/pull/883),
product scope [#884](https://github.com/gt6-modern/gt6-modern/pull/884),
product [#885](https://github.com/gt6-modern/gt6-modern/pull/885).
Legacy source pinned at `3703e40308c8c030763fd6297dea8b210d2a77b1`,
Loader_MultiTileEntities.java lines 1331, 1465, 1590, 1616.
The diagnostic on `095c215f` ran four actual Bronze controls successfully,
but all four corresponding legal Steel workbench shapes had no preview/no
debit. [Baseline receipt](https://github.com/gt6-modern/gt6-modern/pull/883#issuecomment-8024165631).

## Source scope and official data

The four changes are Steel acquisition for 20082 centrifuge, 20292 sluice,
20512 sanding machine, and 20552 pressure washer. Preserve source empty
slots, material groups and paid tools; in particular washer's medium pipe
and StainlessSteel rotor, and the existing sandstone tag. Existing Bronze
recipes, the 26 boiler recipes, machine/runtime/energy rules, and existing
generated outputs remain unchanged. Official dual runData exited 0/0: final
Git changes were only the four new generated recipes; the second run wrote
0. Focused Java source/provider tests: 5 migration + 35 B02 + 3 B03, 43
passing with zero failures/errors/skips.

## Real paid acquisition and processing

First dedicated-server candidate `1961537d8c78ded70638877e053bab217e54f761`,
tree `f4cc0c70867717f344785c13543b093d4b60ec8a`:
eight legal Bronze/Steel paid workbench shapes, six deliberately invalid
material/pipe/sandstone controls with no preview and no debit, plus separate
paid Sander and Washer actual native cases passed. [First native receipt](https://github.com/gt6-modern/gt6-modern/pull/885#issuecomment-8026379731).
The first ore-chain case exposed an overly narrow assertion of no secondary
outputs after real Sluice processing; its saved world showed one purified
copper and an allowed optional tiny purified copper, with 900 mB consumed.
Only the test's optional source-declared byproduct checks were corrected;
no product runtime change or weakened primary/debit/once assertions.
The exact retry `7ad790cbac35f6011f3a038f378a8c965730fb8c`,
tree `5f7e562a37e675f22416ab75c446e0c9b20732ee`, passed.
[Retry receipt](https://github.com/gt6-modern/gt6-modern/pull/885#issuecomment-8027663909).
All four scoped named native cases have actual PASS witnesses on these
unchanged product sources.

| Paid machine | Actual paid input / supply | Observed real result |
| --- | --- | --- |
| 20512 sanding machine | Copper ingot; 256 ticks × 16 RU = 4,096 paid/used | 1 copper stick and 2 small copper dust (one allowed random outcome) |
| 20552 pressure washer | Cherry log, 200 mB water; 64 × 16 RU = 1,024 paid/used | 1 beam_2 variant 3 and 1 bark dust |
| 20292 sluice | Crushed copper, 900 mB water; 144 × 16 RU = 2,304 paid/used | 1 purified crushed copper, no optional residues in retry; 900 mB sluicejuice |
| 20082 centrifuge | The above actual purified copper; 144 × 16 RU = 2,304 paid/used | 9 tiny centrifuged copper, 1 cobaltite and 2 gold tiny optional byproducts |

The retry dispatched one named test on an actual independent dedicated
server, driver and server exit codes 0/0. Saved native lime marker SHA256
`2171d2f5994503cd661ed8bcacdfbf1209991cee0448acf9a84f03b648329ac9`;
saved region SHA256
`1b33bb366ac53dec00a024b27f6329ee5b55e69e97b0250d4efabd4fedaf4986`.
The first run's two independent machining cases and the invalid/control
case were not changed in the assertion correction.

## Full combined Java and build gate

Actual clean integrated validation commit `f4023ac7e06e595759bb8768f3c34b323992fdae`,
tree `3399d7cdd0fded6445a94bc027d10318708a9cd5`: 6,407 tests,
zero failures/errors/skips, no duplicate NeoForge test classes:

| Gradle stage | Tests | JUnit XML classes |
| --- | ---: | ---: |
| Core (same valid inputs up-to-date) | 2,938 | 509 |
| Migration | 434 | 121 |
| Localization | 3 | 2 |
| NeoForge machine | 1,488 | 185 |
| NeoForge data | 499 | 115 |
| NeoForge client | 128 | 46 |
| NeoForge other | 571 | 134 |
| NeoForge recipe | 138 | 55 |
| NeoForge worldgen | 208 | 51 |

Both memory-heavy groups genuinely executed in isolation with successful
Gradle exits and exact, non-overlapping JUnit XML class union. Actual
`build -x test` (tests already completed; existing verified Minecraft
artifacts reused) exited 0 at 10:26:43 UTC, 45 tasks (10 executed,
35 up-to-date), validated 9,610 packaged loot tables, 4,872 PXL
artifacts and 32,115 translations. Both produced JARs passed ZIP CRC:

- Runtime 39,616,292 bytes SHA256 `240b9a4b5b6914a3a5673edebd4d797c782cff9af89c2e474495bf0afae64354`
- Sources 32,763,953 bytes SHA256 `37d7d88316928d5fa174b9965fabe303c68ee28d0e2d405c79739e5bc3cc5c56`

Current main added scope-only coordination documents #887/#889; those
do not change any tested Java or generated recipe. Full gate
[receipt](https://github.com/gt6-modern/gt6-modern/pull/885#issuecomment-8029730895).

## Boundaries

Tools, legal assembly components, external raw inputs and power are supplied
fixtures; this demonstrates real paid acquisition and processing, not a
from-zero survival progression, MP01 multiplayer, or complete B02 signoff.
Random secondary outputs are source-bounded rather than forced.

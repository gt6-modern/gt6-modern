# B03 gas burning box paid fuel runtime — 2026-12-25

Scope [#906](https://github.com/gt6-modern/gt6-modern/pull/906), based on the fixed repository source 3703e40308c8c030763fd6297dea8b210d2a77b1. The actual dedicated baseline [#905](https://github.com/gt6-modern/gt6-modern/pull/905#issuecomment-8040888328) recorded four registered gas hosts 1602/1604/1652/1659 with no world fuel port and no methane paid, but cold HU 84/84/84/112 and further 16-tick HU 192/192/192/256, with a real paid liquid positive control. This is evidence of the original unpaid heat defect, not a claim about all hosts separately observed.

## Source and implementation

Legacy MultiTileEntityGeneratorGas extends MultiTileEntityGeneratorLiquid, selects FM.Burn gas inputs, inherits paid fuel, energy, ignition, extinguishing, hazard, storage, and rate logic, and handles an off request while burning by setting burning false and cooldown zero. On does not ignite. Loader source rows 649–659 / 663–673 specify the 22 active regular/dense IDs 1602–1612 and 1652–1662. Explicit lead and bismuth commented entries are not registered. The existing liquid state/runtime now uses the exact paired family definitions and phase. Gas identity and class must both match before fluid capability binding. Source BURN is retained, not changed to GAS fuel map. The existing stored schema/identity and paid heat round-trip rules remain; generic unpaid buffer state does not become gas fuel. Solid and HOT routing are unchanged. This product does not add survival acquisition recipes or upstream methane.

## Dedicated native evidence

Exact product tree f57baac681ef303768987c8b99841bb7fa6aed73 (local 78e5d07475e61552a2af5e8302ebe6b0b648e055, remote 3b6f0c696030eee60390787b62b80702dd6ec7a4): [native receipt](https://github.com/gt6-modern/gt6-modern/pull/908#issuecomment-8042671245), five saved lime markers; launcher/driver/server exit 0, completed 18:31:23 UTC. Actual registered gas representative hosts produced zero cold HU over 7 natural ticks, had world fluid capability on all six sides, accepted actual methane tank payment with simulation purity and rejected diesel and water. After paid front ignition (wrong-face ignition no wear), the following 16 natural ticks witnessed:

| Host | Paid methane mB | HU paid | HU delivered above | HU retained | Wrong receiver HU |
| --- | ---: | ---: | ---: | ---: | ---: |
| 1602 | 5 | 1152 | 360 | 792 | 0 |
| 1604 | 5 | 1075 | 480 | 595 | 0 |
| 1652 | 10 | 2304 | 1440 | 864 | 0 |
| 1659 | 60 | 18432 | 15360 | 3072 | 0 |

Actual off control stopped immediately; a reconstructed host retained state, and an on command did not reignite or emit further heat through eight natural ticks. Actual 1402 liquid control rejected methane and paid 2 mB diesel for 480 HU = 360 delivered +120 retained, wrong receiver zero. The three prior liquid-native regression cases also passed. Native marker and saved region hashes are in the linked receipt. External methane, diesel and boiler are fixtures; acquisition and complete B03/MP01 are not proven.

## Full Java regression and build

[Exact full receipt](https://github.com/gt6-modern/gt6-modern/pull/908#issuecomment-8044331389): 6,490 Java tests on f57baac6, zero failures/errors/skips. 3,415 light (core 2,972 and migration 440 executed, locale 3 unchanged up-to-date); six freshly executed NeoForge groups 1,526 machine / 504 data / 128 client / 571 other / 138 recipe / 208 worldgen = 3,075 tests, 589 unique XML classes and no duplicates. Build exit 0 at 19:40:11 UTC, 6m41s, 45 tasks (31 executed, 14 up-to-date). Both JAR ZIP CRC PASS: source 32,826,648 bytes SHA256 f6c1936ac3044f94a7363e6339a15b14a2cd6375f7fc4b2bcd6db48fafcfc1f1; runtime 39,746,525 bytes SHA256 969c107ec35a0102d5023ffad679086d6d36c2b0c0cbe6fcec004a326da97528.

Public main 09eeb14b1cc796850513a6beabf8e07bc31abc2b includes coordination-only scope updates; synchronize current CLAIMS/B02 window and this evidence plus append-only mapping/parity. Three touched Java comments corrected to describe fluid and gas-only control; no executable logic or resource changes relative to verified product. Latest exact-head Codex and required CI remain necessary.

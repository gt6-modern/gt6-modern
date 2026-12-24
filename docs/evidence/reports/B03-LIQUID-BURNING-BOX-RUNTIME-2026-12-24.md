# Liquid burning box paid fuel runtime — 2026-12-24

Scope #897, actual main fc48e569452fe7150dcc215675f4d7936a3ab254 at scope merge. Candidate #898. [Actual red baseline](https://github.com/gt6-modern/gt6-modern/pull/895#issuecomment-8034339614) on local f9fb0a9a/tree 53d54f2: four registered generic MachineBlock/MachineBlockEntity hosts (1402,1404,1452,1459) lacked south fluid capability, paid zero diesel, but real upper boilers gained 252/252/252/336 HU. Wrong receivers stayed at zero. Distinct real coal control 1102 paid coal and gained 360 HU. Native red marker and exit0 separately recorded. Generic MachineBlockEntity production fallback input>0?input:16 and tickEnergyEmission(tick(true,demand)) explain observed unpaid output; no liquid fuel source-owned state was bound.

## Source boundary
Legacy GeneratorLiquid, pinned loader L619–629, 633–643: exact 11 active ordinary +11 dense, no commented Pb/Bi variants. Rates/efficiencies pinned for each; BURN liquid fuel only, tank 10×rate, front ignition/extinguishing and horizontal facing; energy <=source-rate packet to UP, unconditional debiting of *already paid* heat, refill while below twice rate, 100-tick cooldown, insufficient remaining fluid discarded per source, no normal drain while burning/cooldown, source tap independent, stored energy retained through extinguish, contact heat, existing cover policy. Source WD.oxygen depends on old optional Galacticraft integration, not installed in current base environment; ordinary collision/liquid checks implemented. No B04 pipe/cover products or upstream diesel creation claimed. Runtime is a distinct fuel state, not HOT, gas or solid surrogate.

## Review
Initial r1 source b7594085/tree 8f88410b; actual focused 5 core +1 migration +4 NeoForge all passed. Codex flagged untranslated magnifier message and client hardness desync. Both fixed on exact r2 local caba3a5b34ece136c910fba0a0ecbbb557ec2c77 / tree 86bc847c080071455fcf41e88c884080d7e20955, remote b9aa098f. Existing en_us/zh_cn parameterized fluid keys, synchronized active blockstate for both-side hardness, actual native visual assertions. Both threads resolved, [exact Codex clean](https://github.com/gt6-modern/gt6-modern/pull/898#issuecomment-8035001677), [initial/current focused receipt](https://github.com/gt6-modern/gt6-modern/pull/898#issuecomment-8035032406), latest CI 51597674429 success on r2. Focused affected NeoForge 4 / zero failures/errors/skips after fix, core/source inputs unchanged.

Full light actual r2 [receipt](https://github.com/gt6-modern/gt6-modern/pull/898#issuecomment-8035487254) 2,971 core (510 XML), 437 migration (124 XML), 3 locale (2 XML) = 3,411, zero failure/error/skip, Gradle exit0. Core/migration executed and locale unchanged up-to-date.

### Capability publication recovery and actual dedicated acceptance

The first exact r3 native run produced three saved red markers despite exit 0. [Red receipt](https://github.com/gt6-modern/gt6-modern/pull/898#issuecomment-8036703144): newly owned liquid source state was not exposed via world FLUID_HANDLER. Pinned current registration code registered item handler only for BURNING_BOX_GENERATOR, fluid only for BOILER_TANK. Scope #900 approved exact two extra registration/test paths. r4 local 43e8e851a225e354b362d17477174ce53f35aec4 / tree cf0ab09e1e42cbd9c970c20c6123ae414b02aa15, remote 48344fa2, current merged B02 #896 and scope #900 integrated. Explicit predicate admits only the 22 exact source liquid identities. Focused actual runtime + capability 6/6 passes and exact [Codex](https://github.com/gt6-modern/gt6-modern/pull/898#issuecomment-8036951011), CI 51608702789 success.

[Actual dedicated acceptance receipt](https://github.com/gt6-modern/gt6-modern/pull/898#issuecomment-8037176382): all three previous red tests now saved lime PASS, launcher / driver / server exit 0 at 15:02:17 UTC. Empty-fuel HU before ignition zero for all four, wrong receiver HU zero. Actual paid diesel and heat at 16 natural server ticks:

| ID | Paid diesel mB | Paid HU | Upper delivered HU | Retained HU |
| --- | ---: | ---: | ---: | ---: |
| 1402 | 2 | 480 | 360 | 120 |
| 1404 | 3 | 672 | 480 | 192 |
| 1452 | 7 | 1,680 | 1,440 | 240 |
| 1459 | 55 | 17,600 | 15,360 | 2,240 |

Actual liquid-only capacity/fill and simulation, water/gas rejection, wrong-side ignition, front paid igniter, source rate, normal drain lock, NBT reconstruction, paid extinguisher ten uses, and held heat/no further output after extinguish all verified. Tap/funnel exact delta: 17 mB paid fill, 7 refund, 5 tapped, 2 refunded to source, 7 remains; blocked solid mouth consumed zero, actual carpet and chest front fire with subsequent paid fuel verified. Native marker and region SHA-256 hashes in receipt. Four representative native hosts, not all 22 separately tested. No direct fixture fuel injection bypass; diesel is a supplied real fluid fixture.

## Complete r4 regression and build

[Full exact receipt](https://github.com/gt6-modern/gt6-modern/pull/898#issuecomment-8039213455): 6,482 Java regression tests, no failures/errors/skips; light 3,412 (core 2,971 and locale 3 unchanged up-to-date, migration 438 freshly executed). Six NeoForge groups all actually executed, 1,522 machine / 503 data / 128 client / 571 other / 138 recipe / 208 worldgen = 3,070 tests, 588 unique XML classes, no duplicates. Both heavy groups serialized to preserve memory. All exit codes zero. Full build after split tests exit 0 at 16:17:45 UTC, 45 tasks (31 executed, 14 up-to-date), 7m42s; catalog, architecture, 32,115 translations, 9,610 packaged loot table and 4,872 PXL artifact checks passed.

Both JARs passed ZIP CRC: sources 32,808,391 bytes SHA-256 `e355963b6c09a574eca47bfb0d47e998bb5634e0c1265c84f6cab9bfa5e17df9`; runtime 39,708,359 bytes SHA-256 `e29769542d4b89609eed83a96b458afe93cf26390681f8057df02f5018a0f3ae`. Current public main 70dec716144746f0d100b8beb3517adb6219514d (tree 54574588d9b994e88337802214d95dd95aa59e8c) contains the later #902 and #903 coordination scopes; synchronizing only those documents plus this evidence/append-only references does not change the verified r4 source or product bytes. Final evidence head still requires latest Codex and CI.

## Remaining
This is runtime and actual paid fuel verification, not crafting acquisition. All 22 source registrations and unit parity are covered; representative actual native hosts must be explicitly named and not represented as 22 independent native tests. Legacy dense arsenic pipe acquisition not assumed; separately mapped and will require legitimate source/provider diagnostic. Manual client visual and MP01 are separate.
